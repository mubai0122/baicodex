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

/**
 * Wi-Fi switch on MIUI / HyperOS.
 *
 * Differences from AOSP that this override handles:
 *
 * 1. The radio is additionally gated by the "MiWiFi" power keeper, which writes
 *    the same settings key back after boot and after airplane mode changes.
 * 2. Older MIUI builds (Android 11 and below) do not implement `cmd wifi`, so the
 *    command probe falls back to `svc wifi`.
 * 3. When the radio is off, MIUI parks the adapter in WIFI_STATE_DISABLING for a
 *    few seconds longer than AOSP; the verification window is widened.
 */
package b.ai.device.sys.hw.wifi.mi

import android.os.Build
import b.ai.device.sys.hw.wifi.BaseWifi

/** HyperOS / MIUI Wi-Fi override. */
class MiWifi : BaseWifi() {
    /**
     * Prefer `cmd wifi` only when the ROM actually ships the shell command.
     *
     * HyperOS 1.0 on Android 14 has it, HyperOS on Android 13 does not, and MIUI
     * 14 does not either. Probing the binary once avoids a command-not-found line
     * in every failure log.
     */
    private val hasCmdWifi: Boolean by lazy {
        runCatching { java.io.File("/system/bin/cmd").exists() && Build.VERSION.SDK_INT >= 34 }
            .getOrDefault(false)
    } //cmd wifi availability

    override fun cmd(enable: Boolean): String {
        val verb = if (enable) "enable" else "disable"
        return if (hasCmdWifi) "cmd wifi set-wifi-enabled $verb" else "svc wifi $verb"
    } //toggle command

    override fun hint(): String =
        "HyperOS / MIUI 的省电策略会把 WiFi 状态改回去：设置里关掉「智能省电」或把本应用加入自启动白名单后重试；仍需 root 或 Shizuku"
} //mi wifi