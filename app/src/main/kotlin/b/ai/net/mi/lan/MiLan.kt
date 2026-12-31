/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:18
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.net.mi.lan

import android.util.Log
import b.ai.native.miot.MiLanNative
import java.util.concurrent.atomic.AtomicInteger
import org.json.JSONArray
import org.json.JSONObject

object MiLan {
    private const val TAG = "bai.mi.lan"
    const val PORT = 54321

    private val seq = AtomicInteger((System.currentTimeMillis() % 100000).toInt())

    class Dev(val did: Long, var ip: String, var tokenHex: String = "") {
        var model: String = ""
        var name: String = ""
        var online: Boolean = false
        var offset: Long = 0L

        fun key(): String = did.toString()
    }

    fun discover(timeoutMs: Int = 2500): List<Dev> {
        val now = System.currentTimeMillis() / 1000
        val found = LinkedHashMap<Long, Dev>()
        for (line in MiLanNative.discover(timeoutMs)) {
            val part = line.split('|')
            if (part.size != 3) continue
            val did = part[0].toLongOrNull() ?: continue
            if (did <= 0) continue
            val ip = part[1]
            if (ip.isEmpty()) continue
            val stamp = part[2].toLongOrNull() ?: 0L
            val d = found.getOrPut(did) { Dev(did, ip) }
            d.ip = ip
            d.online = true
            d.offset = now - stamp
        }
        return found.values.toList()
    }

    fun call(dev: Dev, method: String, params: Any?, timeoutMs: Int = 4000): JSONObject? {
        if (dev.ip.isEmpty()) return null
        val id = seq.incrementAndGet()
        val msg = JSONObject().put("id", id).put("method", method)
        if (params != null) msg.put("params", params)
        val stamp = (System.currentTimeMillis() / 1000 - dev.offset).toInt()
        val r = MiLanNative.call(dev.ip, dev.did, dev.tokenHex, stamp, msg.toString(), timeoutMs)
        if (r == null) {
            Log.w(TAG, "没拿到回包: ${dev.did}")
            return null
        }
        dev.offset = System.currentTimeMillis() / 1000 - r.first
        val obj = runCatching { JSONObject(r.second) }.getOrNull() ?: return null
        if (obj.optInt("id", -1) != id) return null
        return obj
    }

    fun getProp(dev: Dev, siid: Int, piid: Int, timeoutMs: Int = 4000): Any? {
        val one = JSONObject().put("did", dev.did.toString()).put("siid", siid).put("piid", piid)
        val o = call(dev, "get_properties", JSONArray().put(one), timeoutMs) ?: return null
        val arr = o.optJSONArray("result") ?: return null
        val r = arr.optJSONObject(0) ?: return null
        if (r.optInt("code", -1) != 0) return null
        return if (r.has("value")) r.opt("value") else null
    }

    fun setProp(dev: Dev, siid: Int, piid: Int, value: Any, timeoutMs: Int = 4000): String? {
        val one =
            JSONObject()
                .put("did", dev.did.toString())
                .put("siid", siid)
                .put("piid", piid)
                .put("value", value)
        val o =
            call(dev, "set_properties", JSONArray().put(one), timeoutMs)
                ?: return "设备没回包（离线 / token 不对 / 不在同一网段）"
        val r =
            o.optJSONArray("result")?.optJSONObject(0)
                ?: o.optJSONObject("result")
                ?: return "回包格式不对"
        val code = r.optInt("code", -1)
        return if (code == 0) null else "设备拒绝，code=$code"
    }

    fun action(
        dev: Dev,
        siid: Int,
        aiid: Int,
        args: List<Any> = emptyList(),
        timeoutMs: Int = 4000,
    ): JSONObject? {
        val arr = JSONArray()
        args.forEach { arr.put(it) }
        val p =
            JSONObject()
                .put("did", dev.did.toString())
                .put("siid", siid)
                .put("aiid", aiid)
                .put("in", arr)
        val o = call(dev, "action", p, timeoutMs) ?: return null
        return o.optJSONObject("result") ?: o
    }

    fun alive(dev: Dev, timeoutMs: Int = 1200): Boolean {
        if (dev.ip.isEmpty()) return false
        val stamp = MiLanNative.alive(dev.ip, dev.did, timeoutMs)
        if (stamp <= 0L) return false
        dev.offset = System.currentTimeMillis() / 1000 - stamp
        dev.online = true
        return true
    }
}
