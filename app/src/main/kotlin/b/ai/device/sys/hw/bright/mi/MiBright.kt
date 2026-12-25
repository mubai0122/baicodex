/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-14 08:20:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.device.sys.hw.bright.mi

import android.os.PowerManager
import b.ai.device.sys.hw.bright.BaseBright

class MiBright : BaseBright() {

    override fun maxRaw(): Int {
        val stored = read()
        val reflected = runCatching {
            PowerManager::class.java.getField("BRIGHTNESS_ON").getInt(null)
        }
            .getOrNull()
        val overlay = runCatching {
            ctx.resources.getInteger(
                ctx.resources.getIdentifier(
                    "config_screenBrightnessSettingMaximum",
                    "integer",
                    "android",
                ),
            )
        }
            .getOrNull()
        val candidates = listOfNotNull(reflected, overlay).filter { it in 2..8192 }.distinct()

        val fit = candidates.firstOrNull { stored <= 0 || stored <= it }
        return fit ?: if (stored > 255) stored else 255
    }

    override fun hint(): String =
        "HyperOS 的亮度量程各机型不同（255 / 4095 / 8192）：本机已按实际量程换算，仍失败请确认「自动亮度」已关闭，且已授予修改系统设置或 root"
}
