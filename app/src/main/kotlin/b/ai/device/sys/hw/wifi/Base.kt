/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-14 08:12:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.device.sys.hw.wifi

import android.content.Context
import android.net.wifi.WifiManager
import android.os.Build
import b.ai.App
import b.ai.device.sys.hw.HwOut
import b.ai.device.sys.hw.Log
import b.ai.device.sys.hw.Priv
import b.ai.device.sys.hw.Vendor

interface WifiImpl {
    fun on(): HwOut

    fun off(): HwOut

    fun state(): HwOut
}

open class BaseWifi : WifiImpl {
    protected val ctx: Context
        get() = App.self

    private val wm: WifiManager?
        get() = ctx.getSystemService(Context.WIFI_SERVICE) as? WifiManager

    protected fun radioOn(): Boolean = runCatching { wm?.isWifiEnabled == true }.getOrDefault(false)

    fun radioOnNow(): Boolean = radioOn()

    protected fun stateText(): String =
        when {
            radioOn() -> "已开启"
            else -> "已关闭"
        }

    protected open fun cmd(enable: Boolean): String {
        val verb = if (enable) "enable" else "disable"

        return if (Build.VERSION.SDK_INT >= 34) "cmd wifi set-wifi-enabled $verb"
        else "svc wifi $verb"
    }

    override fun on(): HwOut = flip(true)

    override fun off(): HwOut = flip(false)

    protected open fun flip(enable: Boolean): HwOut {
        val want = if (enable) "打开" else "关闭"
        if (radioOn() == enable)
            return Log.done("WiFi 已经处于${if (enable) "开启" else "关闭"}状态", stateText())
        val r = Priv.exec(cmd(enable), 20_000L)
        val settled = settle(enable)
        if (settled) return Log.done("WiFi 已$want", stateText())
        if (!r.ok) {
            return Log.fail(
                "${want}WiFi",
                r.trail,
                r.res.out.trim().ifEmpty { "命令退出码 ${r.res.code}" },
                hint(),
            )
        }
        return Log.fail(
            "${want}WiFi",
            r.trail + " -> 读回校验",
            "命令返回成功但状态仍是${stateText()}",
            hint(),
        )
    }

    private fun settle(enable: Boolean): Boolean {
        repeat(20) {
            if (radioOn() == enable) return true
            runCatching { Thread.sleep(100L) }
        }
        return radioOn() == enable
    }

    override fun state(): HwOut = Log.done("WiFi 当前${stateText()}", "适配器状态")

    protected open fun hint(): String =
        "开关 WiFi 需要 root 或 Shizuku：普通应用从 Android 10 起被系统禁止修改 WiFi 状态"
}

object Wifi {
    val impl: WifiImpl by lazy {
        when {
            Vendor.isMi -> b.ai.device.sys.hw.wifi.mi.MiWifi()
            Vendor.isOppo -> b.ai.device.sys.hw.wifi.oppo.OppoWifi()
            else -> BaseWifi()
        }
    }

    fun on(): HwOut = impl.on()

    fun off(): HwOut = impl.off()

    fun state(): HwOut = impl.state()

    val name: String
        get() = impl.javaClass.simpleName
}
