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
 * Bluetooth radio switch.
 *
 * BluetoothAdapter.enable / disable are hidden APIs an ordinary app cannot call,
 * and from Android 12 even reading isEnabled needs the BLUETOOTH_CONNECT runtime
 * permission. What stays open is the shell service: `cmd bluetooth_manager
 * enable|disable` on Android 9 and later, `svc bluetooth enable|disable` on
 * builds that keep the old service wrapper.
 *
 * The state is read from Settings.Global.bluetooth_on instead of the adapter, so
 * the answer needs no runtime permission and stays correct even when the process
 * has never been granted Bluetooth access.
 */
package b.ai.device.sys.hw.bt

import b.ai.device.sys.hw.HwOut
import b.ai.device.sys.hw.Log
import b.ai.device.sys.hw.Priv

object Bt {
    /** True when Settings.Global.bluetooth_on is 1; null when unreadable. */
    private fun flag(): Int? = Priv.get("global", "bluetooth_on")?.toIntOrNull()

    fun on(): HwOut = flip(true)

    fun off(): HwOut = flip(false)

    private fun flip(enable: Boolean): HwOut {
        val want = if (enable) 1 else 0
        val word = if (enable) "打开" else "关闭"
        if (flag() == want) return Log.done("蓝牙已经处于${word}状态", "bluetooth_on=$want")
        val verb = if (enable) "enable" else "disable"
        val trail = StringBuilder()
        for (c in listOf("cmd bluetooth_manager $verb", "svc bluetooth $verb")) {
            val r = Priv.exec(c, 20_000L)
            trail.append(if (trail.isEmpty()) "" else " -> ").append(r.trail)
            if (settle(want)) return Log.done("蓝牙已$word", "bluetooth_on=$want")
            if (!r.ok) continue
        }
        return Log.fail(
            "${word}蓝牙",
            trail.toString() + " -> 读回校验",
            "写完后读回 bluetooth_on=" + (flag()?.toString() ?: "读不到"),
            "蓝牙开关需要 root 或 Shizuku；部分 ROM 会把蓝牙开关交给系统设置页独占"
        )
    } //toggle with verify

    /** Poll the global flag for up to about two seconds. */
    private fun settle(want: Int): Boolean {
        repeat(20) {
            if (flag() == want) return true
            runCatching { Thread.sleep(100L) }
        }
        return flag() == want
    } //settle poll

    fun state(): HwOut {
        val v = flag()
        if (v == null) return Log.fail("读取蓝牙开关", "settings get global bluetooth_on", null, "需要 root 或 Shizuku 才能读到蓝牙状态")
        return Log.done(if (v == 1) "蓝牙已开启" else "蓝牙已关闭", "bluetooth_on=$v")
    } //read state
} //bluetooth switch