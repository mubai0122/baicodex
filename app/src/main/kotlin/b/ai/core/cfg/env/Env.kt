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
import b.ai.agent.run.prompt.PromptI18n
import b.ai.core.cfg.app.Cfg
import b.ai.core.data.usage.Usage
import b.ai.core.misc.time.Dates
import b.ai.core.place.geo.Place
import b.ai.core.task.hook.Noti
import java.util.Date
import java.util.Locale

object Env {

    private fun loc(): Locale =
        when (PromptI18n.tag()) {
            "en" -> Locale.US
            "ja" -> Locale.JAPAN
            "fr" -> Locale.FRANCE
            else -> Locale.CHINA
        }

    fun stable(): String {
        if (!Cfg.injectTime) return ""
        val day = Dates.of("yyyy-MM-dd EEEE", loc()).format(Date())

        val tpl = PromptI18n.pick("label.envdate")
        return PromptI18n.render(tpl, mapOf("day" to day))
    }

    fun live(c: Context): String {
        val parts = ArrayList<String>(6)
        if (Cfg.injectTime) {
            parts.add(PromptI18n.pick("label.time") + Dates.of("HH:mm", loc()).format(Date()))
        }
        if (Cfg.injectBattery) parts.add(battery(c))
        if (Cfg.injectPlace) parts.add(place(c))
        if (Cfg.injectUsage) parts.add(used(c))
        if (Cfg.injectNoti) parts.add(Noti.brief(c, Cfg.notiLimit))

        if (Cfg.injectDevice) parts.add(device(c))

        if (Cfg.prefInject) {
            val pref = runCatching { b.ai.core.cfg.pref.UserPref.brief() }.getOrDefault("")
            if (pref.isNotBlank()) parts.add(PromptI18n.pick("label.pref") + pref)
        }

        if (parts.isEmpty()) return ""

        val tpl = PromptI18n.pick("env.block")
        return tpl.replace("{parts}", parts.joinToString(PromptI18n.pick("sep.semi")))
    }

    private fun used(c: Context): String {
        if (!Usage.allow(c)) {
            return PromptI18n.pick("usage.noauth")
        }
        val (min, apps) = Usage.today(c)
        if (min <= 0) return PromptI18n.pick("usage.none")
        val top =
            if (apps.isEmpty()) ""
            else
                apps.joinToString(
                    PromptI18n.pick("sep.comma"),
                    prefix = PromptI18n.pick("usage.lp"),
                    postfix = PromptI18n.pick("usage.rp"),
                ) {
                    it.name + " " + Usage.hm(it.minutes)
                }
        val head =
            PromptI18n.render(
                PromptI18n.pick("usage.head"),
                mapOf("time" to Usage.hm(min)),
            )
        return head + top
    }

    fun hasPlacePerm(c: Context): Boolean = Place.hasCoarse(c)

    fun hasFinePerm(c: Context): Boolean = Place.hasFine(c)

    fun batteryLine(c: Context): String = battery(c)

    private fun battery(c: Context): String {
        val head = PromptI18n.pick("label.battery")
        val bm = c.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        if (bm == null) return head + PromptI18n.pick("label.readfail")
        val pct = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY).coerceIn(0, 100)
        val charge =
            if (bm.isCharging) {
                PromptI18n.pick("label.charging")
            } else {
                PromptI18n.pick("label.discharging")
            }
        return head + "$pct%" + charge
    }

    private fun device(c: Context): String {
        val sb = StringBuilder(PromptI18n.pick("label.devblock"))
        runCatching {
            val dm = c.resources.displayMetrics
            sb.append(PromptI18n.pick("label.screen"))
                .append(dm.widthPixels)
                .append('x')
                .append(dm.heightPixels)
            sb.append(" @").append(dm.densityDpi).append("dpi")
        }
        val am = c.getSystemService(Context.ACTIVITY_SERVICE) as? android.app.ActivityManager
        if (am != null) {
            val mi = android.app.ActivityManager.MemoryInfo()
            am.getMemoryInfo(mi)
            sb.append(PromptI18n.pick("label.mem"))
                .append(mi.availMem / 1024 / 1024)
                .append("M/")
                .append(mi.totalMem / 1024 / 1024)
                .append("M")
        }
        val abi = android.os.Build.SUPPORTED_ABIS.firstOrNull() ?: PromptI18n.pick("label.unknown")
        sb.append(PromptI18n.pick("label.abi")).append(abi)
        sb.append(PromptI18n.pick("label.cpu"))
            .append(Runtime.getRuntime().availableProcessors())
            .append(PromptI18n.pick("label.core"))
        return sb.toString()
    }

    private fun place(c: Context): String = Place.describe(c)
}
