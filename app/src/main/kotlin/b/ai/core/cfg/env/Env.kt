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
import b.ai.agent.run.PromptI18n
import b.ai.core.cfg.app.Cfg
import b.ai.core.data.usage.Usage
import b.ai.core.place.geo.Place
import b.ai.core.task.hook.Noti
import b.ai.net.api.llm.text

import android.content.Context
import android.os.BatteryManager
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 系统提示里的环境注入：时间 / 电量 / 位置，缺权限时如实写缺失，不编数据。
 *
 * 分两段拼，这是 prompt 缓存的关键：
 * - [stable]：只含日期（yyyy-MM-dd + 星期），一天之内一字不变 → 拼在 system 最末
 * - [live]：时分 / 电量 / 位置 / 用量 / 通知，每轮都在变 → 拼在请求体最后
 * 若把分钟级时间塞进 system 中段，每次请求的前缀都会分叉，服务端自动缓存全部失效，
 * 长会话每一轮都按原价重算输入。动态内容越靠后，能命中的前缀越长。
 */
object Env {
    /**
     * Date locale for the prompt: the weekday name must match the prompt
     * language, otherwise an English prompt carries a Chinese weekday.
     */
    private fun loc(): Locale = when (PromptI18n.tag()) {
        "en" -> Locale.US
        "ja" -> Locale.JAPAN
        "fr" -> Locale.FRANCE
        else -> Locale.CHINA
    } // prompt date locale

    /** 稳定段：只有日期与星期，同一天内完全相同，放 system 里不会破缓存 */
    fun stable(): String {
        if (!Cfg.injectTime) return ""
        val day = SimpleDateFormat("yyyy-MM-dd EEEE", loc()).format(Date())
        // The date line lives inside the system prompt, so it follows the prompt language
        val tpl = PromptI18n.pick("label.envdate")
        return PromptI18n.render(tpl, mapOf("day" to day))
    } //稳定环境段：进 system

    /** 实时段：分钟级时间与设备状态，全部挂在请求体末尾，变的是尾巴、前缀照样命中 */
    fun live(c: Context): String {
        val parts = ArrayList<String>(6)
        if (Cfg.injectTime) {
            parts.add(PromptI18n.pick("label.time") + SimpleDateFormat("HH:mm", loc()).format(Date()))
        }
        if (Cfg.injectBattery) parts.add(battery(c))
        if (Cfg.injectPlace) parts.add(place(c))
        if (Cfg.injectUsage) parts.add(used(c))
        if (Cfg.injectNoti) parts.add(Noti.brief(c, Cfg.notiLimit))
        //设备信息：机型与系统版本已经在 system 里（受 inject_device 控制），这里补 screen/内存这类会变或太长的
        if (Cfg.injectDevice) parts.add(device(c))
        // Personal profile: kept with the live block so the cached system prefix never changes
        if (Cfg.prefInject) {
            val pref = runCatching { b.ai.core.cfg.pref.UserPref.brief() }.getOrDefault("")
            if (pref.isNotBlank()) parts.add(PromptI18n.pick("label.pref") + pref)
        }
        //全关或一项都没拼出来：请求里一个字都不多
        if (parts.isEmpty()) return ""
        // The template body only exists in the prompt tables, this tree keeps no fallback
        val tpl = PromptI18n.pick("env.block")
        return tpl.replace("{parts}", parts.joinToString(PromptI18n.pick("sep.semi")))
    } //实时环境段：进请求体尾部

    /** 今日使用时长：没授权就如实写缺失，不编数字 */
    private fun used(c: Context): String {
        if (!Usage.allow(c)) {
            return PromptI18n.pick("usage.noauth")
        }
        val (min, apps) = Usage.today(c)
        if (min <= 0) return PromptI18n.pick("usage.none")
        val top = if (apps.isEmpty()) "" else apps.joinToString(
            PromptI18n.pick("sep.comma"),
            prefix = PromptI18n.pick("usage.lp"),
            postfix = PromptI18n.pick("usage.rp")
        ) { it.name + " " + Usage.hm(it.minutes) }
        val head = PromptI18n.render(
            PromptI18n.pick("usage.head"),
            mapOf("time" to Usage.hm(min))
        )
        return head + top
    } //今日使用时长

    fun hasPlacePerm(c: Context): Boolean = Place.hasCoarse(c)

    fun hasFinePerm(c: Context): Boolean = Place.hasFine(c)

    /**
     * Battery level for a tool result stamp. Public so the agent can append the
     * same wording that the live environment block uses, keeping the two in sync.
     */
    fun batteryLine(c: Context): String = battery(c)

    private fun battery(c: Context): String {
        val head = PromptI18n.pick("label.battery")
        val bm = c.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        if (bm == null) return head + PromptI18n.pick("label.readfail")
        val pct = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY).coerceIn(0, 100)
        val charge = if (bm.isCharging) {
            PromptI18n.pick("label.charging")
        } else {
            PromptI18n.pick("label.discharging")
        }
        return head + "$pct%" + charge
    } //电量与充电状态

    /** 设备与资源信息：屏幕、内存、ABI、CPU 核数；读不到就不写，不编数据 */
    private fun device(c: Context): String {
        val sb = StringBuilder(PromptI18n.pick("label.devblock"))
        runCatching {
            val dm = c.resources.displayMetrics
            sb.append(PromptI18n.pick("label.screen")).append(dm.widthPixels).append('x').append(dm.heightPixels)
            sb.append(" @").append(dm.densityDpi).append("dpi")
        }
        val am = c.getSystemService(Context.ACTIVITY_SERVICE) as? android.app.ActivityManager
        if (am != null) {
            val mi = android.app.ActivityManager.MemoryInfo()
            am.getMemoryInfo(mi)
            sb.append(PromptI18n.pick("label.mem")).append(mi.availMem / 1024 / 1024).append("M/")
                .append(mi.totalMem / 1024 / 1024).append("M")
        }
        val abi = android.os.Build.SUPPORTED_ABIS.firstOrNull() ?: PromptI18n.pick("label.unknown")
        sb.append(PromptI18n.pick("label.abi")).append(abi)
        sb.append(PromptI18n.pick("label.cpu"))
            .append(Runtime.getRuntime().availableProcessors())
            .append(PromptI18n.pick("label.core"))
        return sb.toString()
    } //设备信息

    private fun place(c: Context): String = Place.describe(c) //位置
} //环境注入