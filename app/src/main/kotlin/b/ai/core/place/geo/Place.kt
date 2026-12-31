/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:09
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.core.place.geo

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.HandlerThread
import b.ai.App
import b.ai.agent.run.prompt.PromptI18n
import b.ai.core.cfg.app.Bai
import b.ai.core.cfg.app.Cfg
import b.ai.native.security.Vault
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import org.json.JSONArray
import org.json.JSONObject

object Place {
    private const val REC = "geo_rows"
    private const val TTL = 12 * 3600_000L
    private const val MAX = 20
    internal val UA: String
        get() = "Baicodex/" + b.ai.BuildConfig.VERSION_NAME + " (Android; +" + Bai.host + ")"

    private const val CUR_MS = 6000L
    private const val NET_MS = 5000
    private const val FRESH_MS = 120_000L

    private class Fix(val loc: Location, val fresh: Boolean)

    fun hasCoarse(c: Context): Boolean =
        c.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    fun hasFine(c: Context): Boolean =
        c.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    fun describe(c: Context): String {
        if (!hasCoarse(c)) return PromptI18n.pick("place.noauth")
        // The ip route also requires the coarse permission, so the gate above stays first
        if (Cfg.placeIp) return describeIp()
        val fix = locate(c) ?: return PromptI18n.pick("place.none")
        val lat = fix.loc.latitude
        val lon = fix.loc.longitude
        val pos = String.format(Locale.US, "%.5f,%.5f", lat, lon)
        val acc = fix.loc.accuracy.toInt().coerceAtLeast(0)
        val g = if (Cfg.placeGeo) name(lat, lon) else ""

        val fresh = if (fix.fresh) PromptI18n.pick("place.fresh") else ""
        return PromptI18n.render(
            PromptI18n.pick("place.one"),
            mapOf("name" to g, "pos" to pos, "acc" to acc.toString(), "fresh" to fresh),
        )
    }

    // Ip route: province plus city only, cached in the same bucket under its own key
    private fun describeIp(): String {
        val k = PlaceIp.CACHE_KEY
        val hit = load()[k]
        val name =
            if (hit != null && hit.second > System.currentTimeMillis() - TTL && hit.first.isNotBlank()) {
                hit.first
            } else {
                // The lookup blocks the caller for at most two short timeouts, the result is cached for twelve hours
                val got = PlaceIp.lookup()
                if (got.isNotBlank()) save(k, got)
                got
            }
        if (name.isBlank()) return PromptI18n.pick("place.none")
        return PromptI18n.render(PromptI18n.pick("place.ip"), mapOf("name" to name))
    }

    private fun locate(c: Context): Fix? {
        val lm = c.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        val provs =
            listOf(
                LocationManager.GPS_PROVIDER,
                LocationManager.NETWORK_PROVIDER,
                LocationManager.PASSIVE_PROVIDER,
            )
        if (Cfg.injectPrecise && hasFine(c)) {
            for (p in provs.dropLast(1)) {
                val got = runCatching { current(lm, p) }.getOrNull() ?: continue
                if (System.currentTimeMillis() - got.time < FRESH_MS) return Fix(got, true)
            }
        }
        val last =
            provs
                .mapNotNull { p -> runCatching { lm.getLastKnownLocation(p) }.getOrNull() }
                .maxByOrNull { it.time } ?: return null
        return Fix(last, false)
    }

    private fun current(lm: LocationManager, p: String): Location? {
        if (!runCatching { lm.isProviderEnabled(p) }.getOrDefault(false)) return null
        val latch = CountDownLatch(1)
        val out = java.util.concurrent.atomic.AtomicReference<Location?>(null)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val sig = CancellationSignal()
            val ex = Executors.newSingleThreadExecutor()
            runCatching {
                lm.getCurrentLocation(p, sig, ex) { l ->
                    out.set(l)
                    latch.countDown()
                }
            }
                .onFailure { latch.countDown() }
            latch.await(CUR_MS, TimeUnit.MILLISECONDS)
            runCatching { sig.cancel() }
            runCatching { ex.shutdownNow() }
        } else {
            val th = HandlerThread("place-cur")
            th.start()
            val li =
                object : LocationListener {
                    override fun onLocationChanged(l: Location) {
                        out.set(l)
                        latch.countDown()
                    }

                    override fun onProviderDisabled(provider: String) {
                        latch.countDown()
                    }

                    override fun onProviderEnabled(provider: String) = Unit

                    @Deprecated("低版本接口，仅做兜底")
                    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) =
                        Unit
                }
            runCatching { lm.requestLocationUpdates(p, 0L, 0f, li, th.looper) }
                .onFailure { latch.countDown() }
            latch.await(CUR_MS, TimeUnit.MILLISECONDS)
            runCatching { lm.removeUpdates(li) }
            runCatching { th.quitSafely() }
        }
        return out.get()
    }

    private fun name(lat: Double, lon: Double): String {
        val k = key(lat, lon)
        val hit = load()[k]
        if (hit != null && hit.second > System.currentTimeMillis() - TTL && hit.first.isNotBlank())
            return hit.first
        val got = osm(lat, lon).ifBlank { bigData(lat, lon) }.ifBlank { sysGeo(lat, lon) }
        if (got.isNotBlank()) save(k, got)
        return got
    }

    private fun bigData(lat: Double, lon: Double): String {
        val url =
            "https://api.bigdatacloud.net/data/reverse-geocode-client?latitude=" +
                lat +
                "&longitude=" +
                lon +
                "&localityLanguage=zh"
        repeat(2) {
            val raw = httpGet(url)
            if (raw.isBlank()) return@repeat
            val o = runCatching { JSONObject(raw) }.getOrNull() ?: return@repeat

            val adm = o.optJSONObject("localityInfo")?.optJSONArray("administrative")
            val chain = ArrayList<String>(4)
            if (adm != null) {
                for (i in 0 until adm.length()) {
                    val nm = adm.optJSONObject(i)?.optString("name").orEmpty()
                    if (nm.isNotBlank()) chain.add(nm)
                }
            }
            if (chain.isEmpty()) {
                chain.add(o.optString("principalSubdivision"))
                chain.add(o.optString("city"))
                chain.add(o.optString("locality"))
            }
            val s = join(chain.takeLast(4))
            if (s.isNotBlank()) return s
        }
        return ""
    }

    @Suppress("DEPRECATION")
    private fun sysGeo(lat: Double, lon: Double): String = runCatching {
        if (!Geocoder.isPresent()) return ""
        val list = Geocoder(App.self, Locale.CHINA).getFromLocation(lat, lon, 1).orEmpty()
        val a = list.firstOrNull() ?: return ""
        join(
            listOf(
                a.adminArea.orEmpty(),
                a.subAdminArea.orEmpty(),
                a.locality.orEmpty(),
                a.subLocality.orEmpty(),
                a.thoroughfare.orEmpty(),
            ),
        )
    }
        .getOrDefault("")

    private fun osm(lat: Double, lon: Double): String {
        val url =
            "https://nominatim.openstreetmap.org/reverse?format=jsonv2&lat=" +
                lat +
                "&lon=" +
                lon +
                "&accept-language=zh-CN&zoom=18&addressdetails=1"
        repeat(2) { n ->
            if (n > 0) Thread.sleep(1200)
            val raw = httpGet(url)
            if (raw.isBlank()) return@repeat
            val dn = runCatching { JSONObject(raw).optString("display_name") }.getOrDefault("")
            if (dn.isBlank()) return@repeat

            val parts =
                dn.split(",")
                    .map { it.trim() }
                    .filter { it.isNotEmpty() && it.none { ch -> ch in '0'..'9' } }
                    .filter { it != "中国" && !it.contains("功能区") && !it.contains("核心区") }
            val s = join(parts.reversed())
            if (s.isNotBlank()) return s
        }
        return ""
    }

    private fun httpGet(url: String): String = runCatching {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = NET_MS
        c.readTimeout = NET_MS
        c.instanceFollowRedirects = true
        c.setRequestProperty("User-Agent", UA)
        c.setRequestProperty("Accept-Language", "zh-CN,zh;q=0.9")
        c.setRequestProperty("Accept-Encoding", "identity")
        try {
            if (c.responseCode !in 200..299) return ""
            c.inputStream.use { it.readBytes().toString(Charsets.UTF_8) }
        } finally {
            c.disconnect()
        }
    }
        .getOrDefault("")

    private fun join(parts: List<String>): String {
        val sb = StringBuilder()
        for (raw in parts) {
            val p = raw.trim()
            if (p.isEmpty() || p == "中国" || p == "中华人民共和国") continue
            if (sb.contains(p)) continue
            if (sb.length + p.length > 32) break
            sb.append(p)
        }
        return sb.toString()
    }

    private fun key(lat: Double, lon: Double): String =
        String.format(Locale.US, "%.3f,%.3f", lat, lon)

    private fun load(): Map<String, Pair<String, Long>> {
        val raw = Vault.get(REC, Vault.PLACE)
        if (raw.isBlank()) return emptyMap()
        val arr = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyMap()
        val m = HashMap<String, Pair<String, Long>>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val k = o.optString("k")
            val t = o.optString("t")
            if (k.isBlank() || t.isBlank()) continue
            m[k] = t to o.optLong("ts")
        }
        return m
    }

    private fun save(k: String, t: String) {
        val m = HashMap(load())
        m[k] = t to System.currentTimeMillis()
        val rows = m.entries.sortedByDescending { it.value.second }.take(MAX)
        val arr = JSONArray()
        rows.forEach { e ->
            arr.put(
                JSONObject().put("k", e.key).put("t", e.value.first).put("ts", e.value.second),
            )
        }
        runCatching { Vault.put(REC, arr.toString(), Vault.PLACE) }
    }
}