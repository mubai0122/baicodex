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

package b.ai.device.sys.hw.loc

import b.ai.device.sys.hw.HwOut
import b.ai.device.sys.hw.Log
import b.ai.device.sys.hw.Priv

object Loc {

    private const val ACCURATE = "3"

    private const val OFF = "0"

    private fun mode(): Int = Priv.get("secure", "location_mode")?.toIntOrNull() ?: -1

    private fun modeText(m: Int): String =
        when (m) {
            0 -> "已关闭"
            1 -> "仅设备（GPS）"
            2 -> "省电（网络）"
            3 -> "高精度"
            else -> "未知"
        }

    fun on(): HwOut = flip(true)

    fun off(): HwOut = flip(false)

    private fun flip(enable: Boolean): HwOut {
        val want = if (enable) ACCURATE else OFF
        val word = if (enable) "打开" else "关闭"
        if (mode().toString() == want) return Log.done("定位已经处于${word}状态", modeText(mode()))
        val trail = StringBuilder()
        val cmds =
            if (enable) {
                listOf(
                    "cmd location set-location-enabled true",
                    "settings put secure location_mode $want",
                )
            } else {
                listOf(
                    "cmd location set-location-enabled false",
                    "settings put secure location_mode $want",
                )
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
            "定位开关只能由 root 或 Shizuku 修改；部分 ROM 会在写入后立刻恢复原值",
        )
    }

    private fun settle(want: String): Boolean {
        repeat(20) {
            if (mode().toString() == want) return true
            runCatching { Thread.sleep(100L) }
        }
        return mode().toString() == want
    }

    fun state(): HwOut {
        val m = mode()
        if (m < 0) {
            return Log.fail(
                "读取定位开关",
                "settings get secure location_mode",
                null,
                "可能需要 root 或 Shizuku 才能读到",
            )
        }
        return Log.done("定位当前" + modeText(m), "location_mode=$m")
    }
}
