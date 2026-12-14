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

/**
 * Brightness on MIUI / HyperOS.
 *
 * The documented history matters here. MIUI widened the brightness key to 1023,
 * 2047, 4095 and finally 8192 between Android P and S, and then returned to 255
 * on Android T to satisfy the public API contract. Some HyperOS devices still
 * carry an overlay that reports 4095 through
 * config_screenBrightnessSettingMaximum while the framework actually clamps at
 * 255; scaling a percentage against the overlay value then produces a raw value
 * far above the real maximum and the panel goes to full brightness.
 *
 * So the reflected PowerManager.BRIGHTNESS_ON is tried first, and the resource
 * overlay is only consulted when reflection yields nothing. Whichever value is
 * used, it is cross-checked against the currently stored raw value: if the stored
 * value already exceeds the candidate maximum the candidate is wrong and the
 * AOSP 255 range is used instead.
 */
package b.ai.device.sys.hw.bright.mi

import android.os.PowerManager
import b.ai.device.sys.hw.bright.BaseBright

/** HyperOS / MIUI brightness override. */
class MiBright : BaseBright() {
    /**
     * Pick the range that matches what this build actually stores.
     *
     * Three candidates are tried in order of trust: the reflected framework
     * constant, the overlay resource, and the AOSP default. Any candidate that
     * disagrees with the stored value is discarded.
     */
    override fun maxRaw(): Int {
        val stored = read()
        val reflected = runCatching {
            PowerManager::class.java.getField("BRIGHTNESS_ON").getInt(null)
        }.getOrNull()
        val overlay = runCatching {
            ctx.resources.getInteger(
                ctx.resources.getIdentifier("config_screenBrightnessSettingMaximum", "integer", "android")
            )
        }.getOrNull()
        val candidates = listOfNotNull(reflected, overlay)
            .filter { it in 2..8192 }
            .distinct()
        //A stored value above a candidate proves the candidate is too small
        val fit = candidates.firstOrNull { stored <= 0 || stored <= it }
        return fit ?: if (stored > 255) stored else 255
    } //range probe

    override fun hint(): String =
        "HyperOS 的亮度量程各机型不同（255 / 4095 / 8192）：本机已按实际量程换算，仍失败请确认「自动亮度」已关闭，且已授予修改系统设置或 root"
} //mi brightness