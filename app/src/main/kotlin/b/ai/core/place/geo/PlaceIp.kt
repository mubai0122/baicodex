/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-24
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Ip based location for the environment injection.
 *
 * The device location route needs a permission and a recent fix, an ip lookup only needs
 * the network. Both sources are kept exclusive by the settings page, so this object never
 * decides which route runs, it only turns the two answers into a province plus city name
 * and keeps the ip switches free of the ui layer so the parser stays testable.
 */

package b.ai.core.place.geo

import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.Charset
import org.json.JSONObject

internal object PlaceIp {
    private const val NET_MS = 5000
    private const val MAX_LEN = 32

    // Cache key inside the shared place bucket, the device route caches per coordinate key
    internal const val CACHE_KEY = "ip"

    // Pconline answers in GBK and carries the chinese province plus city, tried first
    private const val PC_URL = "https://whois.pconline.com.cn/ipJson.jsp?json=true"

    // ipinfo answers utf-8 json, used when the domestic endpoint is unreachable
    private const val IP_URL = "https://ipinfo.io/json"

    internal data class Modes(val ip: Boolean, val precise: Boolean, val geo: Boolean)

    // Turning the ip switch on clears both device location switches, the routes stay exclusive
    internal fun afterIpSwitch(on: Boolean, precise: Boolean, geo: Boolean): Modes =
        if (on) Modes(ip = true, precise = false, geo = false)
        else Modes(ip = false, precise = precise, geo = geo)

    // Turning a device switch on drops the ip switch so both sources never run together
    internal fun afterDeviceSwitch(precise: Boolean, geo: Boolean): Modes =
        Modes(ip = false, precise = precise, geo = geo)

    // Province plus city, blank when every endpoint failed
    internal fun lookup(): String =
        parsePconline(get(PC_URL, "GBK")).ifBlank { parseIpinfo(get(IP_URL, "UTF-8")) }

    // Pconline ships pro and city separately, addr is the fallback when the pair is empty
    internal fun parsePconline(raw: String): String {
        if (raw.isBlank()) return ""
        val o = runCatching { JSONObject(raw) }.getOrNull() ?: return ""
        val pair = join(listOf(o.optString("pro"), o.optString("city")))
        if (pair.isNotBlank()) return pair
        return join(listOf(o.optString("addr")))
    }

    // ipinfo ships the region and the city in latin script, the country code is noise
    internal fun parseIpinfo(raw: String): String {
        if (raw.isBlank()) return ""
        val o = runCatching { JSONObject(raw) }.getOrNull() ?: return ""
        return join(listOf(o.optString("region"), o.optString("city")))
    }

    // Same shape as Place.join, keeps the answer short and drops duplicated parts
    internal fun join(parts: List<String>): String {
        val sb = StringBuilder()
        for (raw in parts) {
            val p = raw.trim()
            if (p.isEmpty() || p == "中国" || p == "中华人民共和国") continue
            if (p.any { it in '0'..'9' }) continue
            if (sb.contains(p)) continue
            if (sb.length + p.length > MAX_LEN) break
            sb.append(p)
        }
        return sb.toString()
    }

    // Reads the body in the encoding the endpoint actually speaks, never assumes utf-8
    private fun get(url: String, charset: String): String = runCatching {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = NET_MS
        c.readTimeout = NET_MS
        c.instanceFollowRedirects = true
        c.setRequestProperty("User-Agent", Place.UA)
        c.setRequestProperty("Accept-Language", "zh-CN,zh;q=0.9")
        c.setRequestProperty("Accept-Encoding", "identity")
        try {
            if (c.responseCode !in 200..299) return ""
            c.inputStream.use { String(it.readBytes(), Charset.forName(charset)) }
        } finally {
            c.disconnect()
        }
    }
        .getOrDefault("")
}
