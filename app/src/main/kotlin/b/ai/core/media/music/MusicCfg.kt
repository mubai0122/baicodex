/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:07
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.core.media.music

import b.ai.core.cfg.io.Paths
import b.ai.core.cfg.io.Store
import b.ai.core.cfg.secret.Secret
import java.io.File
import org.json.JSONArray
import org.json.JSONObject

object MusicCfg {
    private const val FILE = "music.json"

    val PLATS =
        linkedMapOf(
            "netease" to "网易云音乐",
            "qq" to "QQ 音乐",
            "kuwo" to "酷我音乐",
        )

    val QUALITIES = listOf("标准 128k", "高品 192k", "极高 320k", "无损")

    class Cfg(val order: List<String>, val on: Map<String, Boolean>, val quality: String)

    fun load(): Cfg {
        val raw = Store.read(FILE)
        val o = if (raw.isNullOrBlank()) null else runCatching { JSONObject(raw) }.getOrNull()
        val arr = o?.optJSONArray("order")
        val order = ArrayList<String>()
        if (arr != null) {
            for (i in 0 until arr.length()) {
                val id = arr.optString(i).trim()
                if (id.isEmpty() || id !in PLATS || id in order) continue
                order.add(id)
            }
        }
        PLATS.keys.forEach { if (it !in order) order.add(it) }
        val onObj = o?.optJSONObject("on")
        val on = LinkedHashMap<String, Boolean>()
        PLATS.keys.forEach { id ->
            on[id] = onObj?.optBoolean(id) ?: (id == "netease")
        }
        val q = o?.optString("quality")?.trim().orEmpty()
        return Cfg(order, on, if (q in QUALITIES) q else QUALITIES[2])
    }

    fun save(c: Cfg): String {
        val arr = JSONArray()
        c.order.filter { it in PLATS }.forEach { arr.put(it) }
        if (arr.length() == 0) return "至少要留一个平台"
        val onObj = JSONObject()
        c.on.forEach { (k, v) -> onObj.put(k, v) }
        val o =
            JSONObject()
                .put("order", arr)
                .put("on", onObj)
                .put("quality", if (c.quality in QUALITIES) c.quality else QUALITIES[2])
        return if (Store.write(FILE, o.toString())) "" else "配置写不进磁盘"
    }

    fun active(): String = load().let { c -> c.order.firstOrNull { c.on[it] == true } ?: "" }

    fun moveUp(id: String): String {
        val c = load()
        val o = ArrayList(c.order)
        val i = o.indexOf(id)
        if (i <= 0) return ""
        val t = o[i - 1]
        o[i - 1] = id
        o[i] = t
        return save(Cfg(o, c.on, c.quality))
    }

    private fun key(id: String) = "music_cookie_" + id

    fun cookie(id: String): String = if (id in PLATS) Secret.get(key(id)).trim() else ""

    fun setCookie(id: String, value: String): String {
        if (id !in PLATS) return "未知平台：$id"
        val v = value.trim().lineSequence().firstOrNull().orEmpty().trim()
        if (v.isEmpty()) return "cookie 是空的"
        if (v.length < 12) return "cookie 太短，至少要有 MUSIC_U / key 这类凭据"
        Secret.put(key(id), v)
        return ""
    }

    fun clearCookie(id: String) {
        if (id !in PLATS) return
        Secret.put(key(id), "")
    }

    fun cacheDir(): File = Paths.dir("music")

    fun cacheSize(): Long {
        val root = cacheDir()
        var sum = 0L
        root.walkTopDown().forEach {
            if (it.isFile) sum += runCatching { it.length() }.getOrDefault(0L)
        }
        return sum
    }

    fun clearCache(): Long {
        val root = cacheDir()
        var freed = 0L
        root
            .walkTopDown()
            .sortedByDescending { it.path.length }
            .forEach { f ->
                if (f == root) return@forEach
                if (f.isFile) {
                    val n = runCatching { f.length() }.getOrDefault(0L)
                    if (runCatching { f.delete() }.getOrDefault(false)) freed += n
                } else {
                    runCatching { f.delete() }
                }
            }
        return freed
    }

    fun sizeText(bytes: Long): String {
        if (bytes <= 0L) return "0 B"
        val units = listOf("B", "KB", "MB", "GB")
        var v = bytes.toDouble()
        var i = 0
        while (v >= 1024 && i < units.size - 1) {
            v /= 1024
            i++
        }
        return if (i == 0) "${bytes} B" else String.format("%.1f %s", v, units[i])
    }
}
