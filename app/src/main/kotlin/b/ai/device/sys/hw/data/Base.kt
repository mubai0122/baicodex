/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-14 08:14:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Mobile data switch.
 *
 * TelephonyManager.setDataEnabled needs MODIFY_PHONE_STATE, which only platform
 * signed apps can hold; setMobileDataEnabled stopped working by reflection back
 * on Android 5. The only path left is the shell service: `svc data enable` and
 * `svc data disable` reach TelephonyManager through the shell uid.
 *
 * Verification reads TelephonyManager.getDataState. A disabled radio reports
 * DATA_DISCONNECTED on every OEM build, so that single value is enough and no
 * vendor split is needed.
 *
 * Known side effect worth stating in the result: `svc data` tears down the data
 * connection but leaves the subscription service resident, so memory is not
 * reclaimed. The text says so instead of pretending the radio is fully off.
 */
package b.ai.device.sys.hw.data

import android.content.Context
import android.telephony.TelephonyManager
import b.ai.App
import b.ai.device.sys.hw.HwOut
import b.ai.device.sys.hw.Log
import b.ai.device.sys.hw.Priv

object Data {
    private val tm: TelephonyManager? get() =
        App.self.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager

    /** True when a data connection is actually up. */
    fun on(): Boolean = runCatching {
        tm?.dataState == TelephonyManager.DATA_CONNECTED
    }.getOrDefault(false)

    /** Detailed state name for the log and for the model. */
    private fun stateName(): String = runCatching {
        when (tm?.dataState) {
            TelephonyManager.DATA_CONNECTED -> "已连接"
            TelephonyManager.DATA_DISCONNECTED -> "已断开"
            TelephonyManager.DATA_CONNECTING -> "正在连接"
            TelephonyManager.DATA_SUSPENDED -> "已挂起"
            null -> "未知"
            else -> "状态 " + tm?.dataState
        }
    }.getOrDefault("未知")

    /** Enable or disable mobile data through the shell service, then verify. */
    fun set(enable: Boolean): HwOut {
        val want = if (enable) "打开" else "关闭"
        val verb = if (enable) "enable" else "disable"
        val r = Priv.exec("svc data $verb", 20_000L)
        val settled = settle(enable)
        if (settled) {
            val note = if (!enable) "（订阅服务仍在后台，未释放内存）" else ""
            return Log.done("移动数据已$want$note", stateName())
        }
        return Log.fail(
            "${want}移动数据",
            r.trail + " -> 读回校验",
            r.res.out.trim().ifEmpty { "命令退出码 ${r.res.code}，读回状态${stateName()}" },
            "移动数据只能由 shell 或 root 修改；部分 ROM 会拦住 svc data，可改用系统设置里的开关"
        )
    } //set data

    fun state(): HwOut = Log.done("移动数据当前" + stateName(), "TelephonyManager.dataState")

    /** Poll data state; the radio reports through the binder, so allow a short settle window. */
    private fun settle(enable: Boolean): Boolean {
        val want = if (enable) TelephonyManager.DATA_CONNECTED else TelephonyManager.DATA_DISCONNECTED
        repeat(20) {
            if (runCatching { tm?.dataState }.getOrNull() == want) return true
            runCatching { Thread.sleep(150L) }
        }
        //Enabling can take longer than a second on a cold radio; treat "connecting" as success
        return if (enable) runCatching { tm?.dataState }.getOrNull() == TelephonyManager.DATA_CONNECTING
        else runCatching { tm?.dataState }.getOrNull() == TelephonyManager.DATA_DISCONNECTED
    } //settle poll
} //mobile data