/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-14 08:26:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * System clock alarms and timers.
 *
 * This writes into the user's clock app, not into the app's own task scheduler.
 * The two are unrelated: b.ai.device.sys.alarm.Alarms schedules Agent prompts with
 * AlarmManager, while this one hands an intent to the vendor clock so the alarm
 * shows up in the user's alarm list and survives reboots.
 *
 * AlarmClock.ACTION_SET_ALARM is a public contract every clock app implements,
 * and it only needs the normal permission com.android.alarm.permission.SET_ALARM.
 * EXTRA_SKIP_UI=true makes the clock accept the alarm without a confirmation
 * screen. ACTION_SET_TIMER takes a duration in seconds and works the same way.
 *
 * The vendor split exists because some clock packages ship without declaring the
 * intent filter in their manifest (they answer only their own private actions),
 * and because a few ROMs ship two clock apps where the wrong one is default.
 * resolveActivity is the check: when it returns null the ROM-specific fallback
 * package list is tried before giving up.
 */
package b.ai.device.sys.hw.alarm

import android.content.Context
import android.content.Intent
import android.provider.AlarmClock
import b.ai.App
import b.ai.device.sys.hw.HwOut
import b.ai.device.sys.hw.Log
import b.ai.device.sys.hw.Vendor

/** One clock implementation. Vendor files override only the package fallbacks. */
interface AlarmImpl {
    /** Alarm at an absolute wall clock time; days is a list of 1..7 with 1 = Monday. */
    fun setAlarm(hour: Int, minute: Int, label: String, days: List<Int>, skipUi: Boolean): HwOut

    /** Countdown timer in seconds. */
    fun setTimer(seconds: Int, label: String, skipUi: Boolean): HwOut

    /** Open the clock app's own alarm screen. */
    fun open(): HwOut
} //alarm contract

/** Base clock control: pure intents, no privilege needed. */
open class BaseAlarm : AlarmImpl {
    protected val ctx: Context get() = App.self

    /** Extra clock packages worth trying when the intent filter is missing. */
    protected open fun fallbackPackages(): List<String> = emptyList()

    /**
     * Launch one intent, preferring a resolved target.
     *
     * resolveActivity returning null means no app declares the filter, which on
     * some ROMs is a declared-filter problem rather than a missing app. The
     * fallback list covers exactly those builds.
     */
    protected fun fire(i: Intent, what: String): HwOut {
        val pm = ctx.packageManager
        val hits = runCatching { pm.queryIntentActivities(i, 0) }.getOrDefault(emptyList())
        val hasDefault = runCatching { i.resolveActivity(pm) != null }.getOrDefault(false)
        if (hasDefault || hits.isNotEmpty()) {
            val r = runCatching {
                ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
            if (r.isSuccess) return Log.done(what, "已交给系统时钟")
            return Log.fail(what, "startActivity（已有可处理的时钟应用）", describe(r.exceptionOrNull()), "时钟应用可能被禁用，先在系统设置里启用")
        }
        //No declared handler: try each known package explicitly
        for (pkg in fallbackPackages()) {
            val explicit = Intent(i).setPackage(pkg)
            val ok = runCatching {
                ctx.startActivity(explicit.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }.isSuccess
            if (ok) return Log.done(what, "已交给 $pkg")
        }
        return Log.fail(
            what,
            "resolveActivity 为空，兜底包 " + fallbackPackages().joinToString("/").ifEmpty { "无" },
            "系统里没有应用声明 " + i.action + " 的接收能力",
            "这台设备可能被精简掉了时钟应用，或时钟不支持该 Intent；可以改用应用内的定时任务工具"
        )
    } //fire intent

    override fun setAlarm(hour: Int, minute: Int, label: String, days: List<Int>, skipUi: Boolean): HwOut {
        if (hour !in 0..23 || minute !in 0..59) {
            return Log.fail(
                "设置系统闹钟",
                "参数校验",
                "hour=$hour minute=$minute 越界",
                "小时取 0..23，分钟取 0..59"
            )
        }
        val bad = days.filter { it !in 1..7 }
        if (bad.isNotEmpty()) {
            return Log.fail("设置系统闹钟", "参数校验", "days 里出现 ${bad.joinToString()} 越界", "星期取 1..7，1 表示周一")
        }
        val i = Intent(AlarmClock.ACTION_SET_ALARM)
            .putExtra(AlarmClock.EXTRA_HOUR, hour)
            .putExtra(AlarmClock.EXTRA_MINUTES, minute)
            .putExtra(AlarmClock.EXTRA_SKIP_UI, skipUi)
        if (label.isNotBlank()) i.putExtra(AlarmClock.EXTRA_MESSAGE, label)
        if (days.isNotEmpty()) {
            i.putIntegerArrayListExtra(AlarmClock.EXTRA_DAYS, ArrayList(days.toSortedSet()))
        }
        val when_ = String.format("%02d:%02d", hour, minute)
        val rep = when {
            days.isEmpty() -> "仅一次"
            days.toSortedSet() == setOf(1, 2, 3, 4, 5, 6, 7) -> "每天"
            days.toSortedSet() == setOf(1, 2, 3, 4, 5) -> "工作日"
            days.toSortedSet() == setOf(6, 7) -> "周末"
            else -> "每周 " + days.sorted().joinToString(",")
        }
        return fire(i, "已设置闹钟 $when_（$rep）" + if (label.isNotBlank()) "，标签「$label」" else "")
    } //set alarm

    override fun setTimer(seconds: Int, label: String, skipUi: Boolean): HwOut {
        if (seconds !in 1..86_400) {
            return Log.fail(
                "设置倒计时",
                "参数校验",
                "seconds=$seconds 越界",
                "倒计时长度取 1..86400 秒（最长 24 小时）"
            )
        }
        val i = Intent(AlarmClock.ACTION_SET_TIMER)
            .putExtra(AlarmClock.EXTRA_LENGTH, seconds)
            .putExtra(AlarmClock.EXTRA_SKIP_UI, skipUi)
        if (label.isNotBlank()) i.putExtra(AlarmClock.EXTRA_MESSAGE, label)
        val h = seconds / 3600
        val m = (seconds % 3600) / 60
        val s = seconds % 60
        val d = buildString {
            if (h > 0) append(h).append(" 小时 ")
            if (m > 0) append(m).append(" 分 ")
            if (s > 0 || isEmpty()) append(s).append(" 秒")
        }.trim()
        return fire(i, "已开始倒计时 $d" + if (label.isNotBlank()) "，标签「$label」" else "")
    } //set timer

    override fun open(): HwOut {
        val i = Intent(AlarmClock.ACTION_SHOW_ALARMS)
        return fire(i, "已打开时钟应用的闹钟页")
    } //open clock

    protected fun describe(e: Throwable?): String = when (e) {
        null -> "原因未知"
        is android.content.ActivityNotFoundException -> "ActivityNotFoundException：没有应用能处理这个 Intent"
        else -> e.javaClass.simpleName + "：" + (e.message ?: "")
    } //error text
} //base alarm

/** Facade: pick the vendor implementation for the current ROM. */
object ClockAlarm {
    val impl: AlarmImpl by lazy {
        when {
            Vendor.isMi -> b.ai.device.sys.hw.alarm.mi.MiAlarm()
            Vendor.isOppo -> b.ai.device.sys.hw.alarm.oppo.OppoAlarm()
            Vendor.isVivo -> b.ai.device.sys.hw.alarm.vivo.VivoAlarm()
            Vendor.isHuawei || Vendor.isHonor -> b.ai.device.sys.hw.alarm.honor.HonorAlarm()
            Vendor.isSamsung -> b.ai.device.sys.hw.alarm.samsung.SamsungAlarm()
            else -> BaseAlarm()
        }
    } //vendor impl

    fun setAlarm(hour: Int, minute: Int, label: String, days: List<Int>, skipUi: Boolean): HwOut =
        impl.setAlarm(hour, minute, label, days, skipUi)

    fun setTimer(seconds: Int, label: String, skipUi: Boolean): HwOut =
        impl.setTimer(seconds, label, skipUi)

    fun open(): HwOut = impl.open()

    val name: String get() = impl.javaClass.simpleName
} //alarm facade