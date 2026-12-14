/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-14 11:28:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * NFC: state query and settings entry.
 *
 * There is deliberately no on / off action. Android offers no public way to flip
 * the NFC radio: NfcAdapter.enable / disable were removed for third party apps
 * and the secure setting nfc_on is not writable even from the shell on most
 * builds without a reboot level hook. What remains honest is reading whether the
 * device has NFC at all, whether it is enabled, and opening the system NFC page
 * so the user can flip it themselves.
 *
 * "If the device has it" is taken literally: a phone without an NFC controller
 * gets an explicit capability missing answer, never a fake success.
 */
package b.ai.device.sys.hw.nfc

import android.content.Context
import android.content.Intent
import android.nfc.NfcAdapter
import android.provider.Settings
import b.ai.App
import b.ai.device.sys.hw.HwOut
import b.ai.device.sys.hw.Log

object Nfc {
    /** True when the hardware exposes an NFC controller. */
    private fun present(): Boolean = runCatching {
        App.self.getSystemService(Context.NFC_SERVICE) is NfcAdapter
    }.getOrDefault(false)

    fun state(): HwOut {
        if (!present()) {
            return Log.fail(
                "读取 NFC 状态",
                "Context.NFC_SERVICE",
                "本机没有 NFC 控制器",
                "这是硬件能力缺失，换机才能解决；其余硬件动作不受影响"
            )
        }
        val on = runCatching { NfcAdapter.getDefaultAdapter(App.self)?.isEnabled == true }.getOrDefault(false)
        return Log.done(if (on) "NFC 已开启" else "NFC 已关闭", "NfcAdapter.isEnabled")
    } //read state

    /**
     * Open the system NFC page.
     *
     * The action is used instead of a manual activity guess so the OEM page wins;
     * when the action is unavailable the wireless settings page is the fallback.
     */
    fun open(): HwOut {
        if (!present()) {
            return Log.fail(
                "打开 NFC 设置",
                "Context.NFC_SERVICE",
                "本机没有 NFC 控制器",
                "这是硬件能力缺失，没有可打开的 NFC 设置页"
            )
        }
        val ctx = App.self
        val tries = listOf(
            Intent(Settings.ACTION_NFC_SETTINGS),
            Intent(Settings.ACTION_WIRELESS_SETTINGS)
        )
        for (i in tries) {
            val ok = runCatching {
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                ctx.startActivity(i)
                true
            }.getOrDefault(false)
            if (ok) return Log.done("已打开 NFC 设置页", i.action)
        }
        return Log.fail(
            "打开 NFC 设置",
            "Settings.ACTION_NFC_SETTINGS -> ACTION_WIRELESS_SETTINGS",
            "两个设置页都没有可处理的应用",
            "请在系统设置里手动搜索 NFC"
        )
    } //open nfc settings
} //nfc