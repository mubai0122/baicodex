/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-14 08:10:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.device.sys.hw

import android.os.Build
import b.ai.device.sys.island.Rom
import b.ai.device.sys.island.Vendor as Island

object Vendor {

    val rom: Rom
        get() = Island.rom

    val build: String by lazy {
        (Build.DISPLAY +
                " " +
                runCatching { systemProp("ro.build.version.incremental") }.getOrDefault(""))
            .trim()
    }

    private fun systemProp(k: String): String = runCatching {
        Class.forName("android.os.SystemProperties")
    }
        .map { it.getMethod("get", String::class.java).invoke(null, k) as? String ?: "" }
        .getOrDefault("")

    val isMi: Boolean
        get() = rom == Rom.MI

    val isOppo: Boolean
        get() = rom == Rom.OPPO

    val isVivo: Boolean
        get() = rom == Rom.VIVO

    val isHuawei: Boolean
        get() = rom == Rom.HUAWEI

    val isHonor: Boolean
        get() = rom == Rom.HONOR

    val isSamsung: Boolean
        get() = rom == Rom.SAMSUNG

    val isPlain: Boolean
        get() = rom == Rom.PLAIN

    val rollsBack: Boolean
        get() = isMi || isOppo || isVivo
}
