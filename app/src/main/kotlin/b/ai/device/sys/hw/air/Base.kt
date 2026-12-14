/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-14 11:24:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Airplane mode switch.
 *
 * There is no public API for this: ConnectivityManager.setAirplaneMode is system
 * only, and the broadcast driven flag is a secure global setting. Android 11
 * adds `cmd connectivity airplane-mode enable|disable`, which is the cleanest
 * path and is tried first; older builds only accept `settings put global
 * airplane_mode_on` followed by a CONNECTIVITY_CHANGE broadcast, which the shell
 * cannot send with the right receiver permission on every ROM, so that path is
 * reported as unverified instead of silently claimed.
 *
 * The answer always comes from reading airplane_mode_on back.
 */
package b.ai.device.sys.hw.air

import b.ai.device.sys.hw.HwOut
import b.ai.device.sys.hw.Log
import b.ai.device.sys.hw.Priv

object Air {
    private fun flag(): Int? = Priv.get("global", "airplane_mode_on")?.toIntOrNull()

    fun on(): HwOut = flip(true)

    fun off(): HwOut = flip(false)

    private fun flip(enable: Boolean): HwOut {
        val want = if (enable) 1 else 0
        val word = if (enable) "打开" else "关闭"
        if (flag() == want) return Log.done("飞行模式已经处于${word}状态", "airplane_mode_on=$want")
        val verb = if (enable) "enable" else "disable"
        val trail = StringBuilder()
        val cmds = listOf(
            "cmd connectivity airplane-mode $verb",
            "settings put global airplane_mode_on $want"
        )
        for (c in cmds) {
            val r = Priv.exec(c, 20_000L)
            trail.append(if (trail.isEmpty()) "" else " -> ").append(r.trail)
            if (settle(want)) return Log.done("飞行模式已$word", "airplane_mode_on=$want")
            if (!r.ok) continue
        }
        return Log.fail(
            "${word}飞行模式",
            trail.toString() + " -> 读回校验",
            "写完后读回 airplane_mode_on=" + (flag()?.toString() ?: "读不到"),
            "飞行模式需要 root 或 Shizuku；写完没生效时通常是系统要求用户确认一次，可从下拉通知栏手动切换"
        )
    } //toggle with verify

    /** Poll the global flag for up to about three seconds; radio switch is slow. */
    private fun settle(want: Int): Boolean {
        repeat(30) {
            if (flag() == want) return true
            runCatching { Thread.sleep(100L) }
        }
        return flag() == want
    } //settle poll

    fun state(): HwOut {
        val v = flag()
        if (v == null) return Log.fail("读取飞行模式", "settings get global airplane_mode_on", null, "需要 root 或 Shizuku 才能读到")
        return Log.done(if (v == 1) "飞行模式已开启" else "飞行模式已关闭", "airplane_mode_on=$v")
    } //read state
} //airplane mode