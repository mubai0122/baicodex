/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:06
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.core.data.profile

import android.content.Context
import b.ai.core.cfg.io.Prefs
import b.ai.core.data.usage.Price
import b.ai.core.misc.state.MainState
import org.json.JSONObject

object Prices {
    private val cache = MainState<Map<String, Price>>(emptyMap())
    private var sp: Prefs? = null

    val all: Map<String, Price>
        get() = cache.value

    fun init(c: Context) {
        if (sp != null) return
        val p = Prefs.get(c)
        sp = p
        cache.value = runCatching { parse(p.getString("prices", "")) }.getOrDefault(emptyMap())
    }

    private fun parse(raw: String?): Map<String, Price> {
        if (raw.isNullOrBlank()) return emptyMap()
        val o = JSONObject(raw)
        val out = LinkedHashMap<String, Price>()
        o.keys().forEach { k ->
            val v = o.optJSONObject(k) ?: return@forEach
            out[k] =
                Price(
                    v.optDouble("in", 0.0).toFloat(),
                    v.optDouble("out", 0.0).toFloat(),
                    v.optDouble("cache", 0.0).toFloat(),
                )
        }
        return out
    }

    private fun dump(m: Map<String, Price>): String {
        val o = JSONObject()
        m.forEach { (k, v) ->
            o.put(
                k,
                JSONObject()
                    .put("in", v.inP.toDouble())
                    .put("out", v.outP.toDouble())
                    .put("cache", v.cacheP.toDouble()),
            )
        }
        return o.toString()
    }

    fun get(model: String): Price? = cache.value[model]

    fun of(model: String): Price = get(model) ?: Price()

    val anyCustom: Boolean
        get() = cache.value.values.any { it.on }

    fun put(model: String, p: Price) {
        val m = LinkedHashMap(cache.value)
        if (p.on) m[model] = p else m.remove(model)
        cache.value = m
        sp?.edit()?.putString("prices", dump(m))?.apply()
    }

    fun remove(model: String) = put(model, Price())
}
