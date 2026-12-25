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

package b.ai.device.sys.hw.wifi.mi

import android.os.Build
import b.ai.device.sys.hw.wifi.BaseWifi

class MiWifi : BaseWifi() {

    private val hasCmdWifi: Boolean by lazy {
        runCatching { java.io.File("/system/bin/cmd").exists() && Build.VERSION.SDK_INT >= 34 }
            .getOrDefault(false)
    }

    override fun cmd(enable: Boolean): String {
        val verb = if (enable) "enable" else "disable"
        return if (hasCmdWifi) "cmd wifi set-wifi-enabled $verb" else "svc wifi $verb"
    }

    override fun hint(): String =
        "HyperOS / MIUI 的省电策略会把 WiFi 状态改回去：设置里关掉「智能省电」或把本应用加入自启动白名单后重试；仍需 root 或 Shizuku"
}
