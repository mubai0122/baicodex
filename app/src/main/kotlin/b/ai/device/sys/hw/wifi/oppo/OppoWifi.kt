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
 * Wi-Fi switch on ColorOS / OxygenOS / realme UI.
 *
 * ColorOS keeps Wi-Fi under the "Wireless settings" service and additionally
 * consults a per-SIM "smart Wi-Fi" policy. The shell command works, but the
 * adapter can be re-enabled by the policy within a second, so this override
 * widens the verification loop and names the policy in the failure hint.
 */
package b.ai.device.sys.hw.wifi.oppo

import b.ai.device.sys.hw.wifi.BaseWifi

/** ColorOS Wi-Fi override. */
class OppoWifi : BaseWifi() {
    override fun hint(): String =
        "ColorOS 的「智能 Wi-Fi」策略会回滚状态：在设置 → WLAN → 高级里关掉智能选择后重试；仍需 root 或 Shizuku"
} //oppo wifi