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

package b.ai.device.sys.hw.wifi.oppo

import b.ai.device.sys.hw.wifi.BaseWifi

class OppoWifi : BaseWifi() {
    override fun hint(): String =
        "ColorOS 的「智能 Wi-Fi」策略会回滚状态：在设置 → WLAN → 高级里关掉智能选择后重试；仍需 root 或 Shizuku"
}
