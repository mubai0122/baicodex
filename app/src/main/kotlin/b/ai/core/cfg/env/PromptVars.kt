/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:04
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.core.cfg.env

import android.content.Context
import android.os.BatteryManager
import b.ai.App
import b.ai.agent.tool.Tools
import b.ai.core.cfg.app.Cfg
import b.ai.core.misc.time.Dates
import java.util.Date
import java.util.Locale

object PromptVars {

    data class Var(val token: String, val label: String, val note: String)

    val ALL =
        listOf(
            Var("{time}", "时间", "14:05"),
            Var("{date}", "日期", "2026-11-20"),
            Var("{weekday}", "星期", "星期五"),
            Var("{datetime}", "日期时间", "2026-11-20 14:05"),
            Var("{battery}", "电量", "82%（未充电）"),
            Var("{model}", "模型名", "当前模型"),
            Var("{mode}", "运行模式", "标准模式"),
            Var("{app}", "应用版本", "1.19.0"),
        )

    private val KEYS = ALL.map { it.token.removeSurrounding("{", "}") }

    fun fill(text: String, c: Context? = null): String {
        if (!text.contains('{')) return text
        val ctx = c ?: App.self
        var out = text
        KEYS.forEach { k ->
            val token = "{$k}"
            if (!out.contains(token)) return@forEach
            out = out.replace(token, value(k, ctx))
        }
        return out
    }

    private fun value(key: String, c: Context): String {
        val now = Date()
        return when (key) {
            "time" -> fmt("HH:mm", now)
            "date" -> fmt("yyyy-MM-dd", now)
            "weekday" -> fmt("EEEE", now)
            "datetime" -> fmt("yyyy-MM-dd HH:mm", now)
            "battery" -> battery(c)
            "model" -> Cfg.model.ifBlank { "未选模型" }
            "mode" -> Tools.modeNow().id
            "app" -> b.ai.net.api.update.Update.clientVersion()
            else -> ""
        }
    }

    private fun fmt(p: String, d: Date): String = Dates.of(p, Locale.CHINA).format(d)

    private fun battery(c: Context): String {
        val bm = c.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager ?: return "电量未知"
        val pct = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY).coerceIn(0, 100)
        return "$pct%" + if (bm.isCharging) "（充电中）" else "（未充电）"
    }
}
