/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-14 11:20:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * System location switch.
 *
 * The switch is the global secure setting location_mode, not a per app
 * permission: 0 is fully off, 1 sensors only, 2 battery saving, 3 high accuracy.
 * A normal app cannot write it (it needs WRITE_SECURE_SETTINGS), so the write
 * goes through the privilege router. Android 12 adds `cmd location
 * set-location-enabled`, which is the same flag with a clearer error message and
 * is tried first; the raw settings write is the fallback for older or stripped
 * builds.
 *
 * Every write is read back. Some ROMs run a location keeper that restores the
 * previous mode seconds after a shell write, so a zero exit code is not proof.
 */
package b.ai.device.sys.hw.loc

import b.ai.device.sys.hw.HwOut
import b.ai.device.sys.hw.Log
import b.ai.device.sys.hw.Priv

object Loc {
    /** High accuracy mode is the only value worth writing when turning the switch on. */
    private const val ACCURATE = "3"

    /** Fully off. */
    private const val OFF = "0"

    /** Read location_mode through the privilege layer; -1 when unreadable. */
    private fun mode(): Int = Priv.get("secure", "location_mode")?.toIntOrNull() ?: -1

    /** Human readable mode name for the read-back line and for the model. */
    private fun modeText(m: Int): String = when (m) {
        0 -> "已关闭"
        1 -> "仅设备（GPS）"
        2 -> "省电（网络）"
        3 -> "高精度"
        else -> "未知"
    } //mode text

    fun on(): HwOut = flip(true)

    fun off(): HwOut = flip(false)

    /**
     * Toggle the switch then verify.
     *
     * `cmd location` is the documented entry point and the settings write is the
     * compatibility path; both are attempted until one reports success, and the
     * final answer always comes from the read-back, never from the exit code.
     */
    private fun flip(enable: Boolean): HwOut {
        val want = if (enable) ACCURATE else OFF
        val word = if (enable) "打开" else "关闭"
        if (mode().toString() == want) return Log.done("定位已经处于${word}状态", modeText(mode()))
        val trail = StringBuilder()
        val cmds = if (enable) {
            listOf("cmd location set-location-enabled true", "settings put secure location_mode $want")
        } else {
            listOf("cmd location set-location-enabled false", "settings put secure location_mode $want")
        }
        for (c in cmds) {
            val r = Priv.exec(c, 20_000L)
            trail.append(if (trail.isEmpty()) "" else " -> ").append(r.trail)
            if (settle(want)) return Log.done("定位已$word", modeText(mode()))
            if (!r.ok) continue
        }
        return Log.fail(
            "${word}定位开关",
            trail.toString() + " -> 读回校验",
            "写完后读回 location_mode=" + mode() + "（${modeText(mode())}）",
            "定位开关只能由 root 或 Shizuku 修改；部分 ROM 会在写入后立刻恢复原值"
        )
    } //toggle with verify

    /** Poll location_mode for up to about two seconds. */
    private fun settle(want: String): Boolean {
        repeat(20) {
            if (mode().toString() == want) return true
            runCatching { Thread.sleep(100L) }
        }
        return mode().toString() == want
    } //settle poll

    fun state(): HwOut {
        val m = mode()
        if (m < 0) {
            return Log.fail("读取定位开关", "settings get secure location_mode", null, "可能需要 root 或 Shizuku 才能读到")
        }
        return Log.done("定位当前" + modeText(m), "location_mode=$m")
    } //read state
} //location switch