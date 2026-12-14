/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-14 11:26:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Wi-Fi hotspot (soft AP).
 *
 * TetheringManager.startTethering needs TETHER_PRIVILEGED, and the legacy
 * WifiManager.setWifiApEnabled reflection path was closed long ago. The shell
 * service keeps working: `cmd wifi start-softap <ssid> <wpa2|open> <password>`
 * and `cmd wifi stop-softap` reach the same code path as the settings page.
 *
 * Reading the state is the weak spot: no stable public surface reports it, so the
 * state is derived from `cmd wifi status` and falls back to "unknown" with an
 * explicit note rather than guessing. Starting a hotspot also needs a real SSID
 * and, for wpa2, a password of at least eight characters, so both are validated
 * before the command is attempted.
 */
package b.ai.device.sys.hw.spot

import b.ai.device.sys.hw.HwOut
import b.ai.device.sys.hw.Log
import b.ai.device.sys.hw.Priv

object Spot {
    /** Default SSID keeps the call usable with no arguments at all. */
    private const val DEFAULT_SSID = "Baicodex"

    fun on(ssid: String, password: String): HwOut {
        val name = ssid.trim().ifEmpty { DEFAULT_SSID }
        val safe = name.replace(Regex("[^A-Za-z0-9_-]"), "_").take(32)
        if (safe.isEmpty()) return Log.fail("打开热点", "参数校验", "ssid 清洗后为空", "ssid 至少给一个字母或数字")
        val pass = password.trim()
        //wpa2 needs 8..63 characters; an empty password means an open network
        if (pass.isNotEmpty() && pass.length < 8) {
            return Log.fail("打开热点", "参数校验", "password 长度 ${pass.length} 不足 8 位", "wpa2 密码至少 8 位，或留空开一个开放热点")
        }
        if (pass.length > 63) {
            return Log.fail("打开热点", "参数校验", "password 长度 ${pass.length} 超过 63 位", "wpa2 密码最长 63 位")
        }
        val mode = if (pass.isEmpty()) "open" else "wpa2"
        val cmd = "cmd wifi start-softap $safe $mode" + if (pass.isEmpty()) "" else " $pass"
        val r = Priv.exec(cmd, 30_000L)
        val st = read()
        if (st == 1) return Log.done("热点已开启", "ssid=$safe / $mode")
        if (!r.ok) {
            return Log.fail("打开热点", r.trail, r.res.out.trim().ifEmpty { "命令退出码 ${r.res.code}" }, hint())
        }
        return Log.fail("打开热点", r.trail + " -> 读回校验", "命令返回成功但读不到热点已开启", hint())
    } //start hotspot

    fun off(): HwOut {
        val r = Priv.exec("cmd wifi stop-softap", 20_000L)
        val st = read()
        if (st == 0) return Log.done("热点已关闭")
        if (!r.ok) {
            return Log.fail("关闭热点", r.trail, r.res.out.trim().ifEmpty { "命令退出码 ${r.res.code}" }, hint())
        }
        return Log.fail("关闭热点", r.trail + " -> 读回校验", "命令返回成功但热点状态仍不是关闭", hint())
    } //stop hotspot

    fun state(): HwOut {
        val st = read()
        return when (st) {
            1 -> Log.done("热点已开启", "cmd wifi status")
            0 -> Log.done("热点已关闭", "cmd wifi status")
            else -> Log.fail(
                "读取热点状态",
                "cmd wifi status",
                "输出里没有可判定的热点状态",
                "部分 ROM 不通过 cmd wifi 暴露热点状态，可在系统设置的热点页确认"
            )
        }
    } //read state

    /** 1 = on, 0 = off, -1 = undeterminable from the status output. */
    private fun read(): Int {
        val r = Priv.exec("cmd wifi status", 15_000L)
        if (!r.ok) return -1
        val t = r.res.out.lowercase()
        //Different builds word it differently, match the shapes that actually appear
        return when {
            t.contains("softap") && (t.contains("enabled") || t.contains("started")) -> 1
            t.contains("softap") && (t.contains("disabled") || t.contains("stopped")) -> 0
            t.contains("wifi ap enabled") -> 1
            else -> -1
        }
    } //hotspot state sniff

    private fun hint(): String =
        "热点需要 root 或 Shizuku；部分 ROM 会拒绝 cmd wifi start-softap，请在系统设置的热点页手动开启"
} //wifi hotspot