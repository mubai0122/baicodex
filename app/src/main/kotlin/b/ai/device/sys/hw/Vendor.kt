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

/**
 * Vendor identity for hardware routing.
 *
 * The ROM detection itself is shared with the island module, which already
 * probes the same Build fields. What this adds is the vendor capability query:
 * which capabilities need a vendor-specific path at all. A capability with no
 * override simply uses the base implementation, so adding a vendor means adding
 * a sub package and one branch here, never touching the shared logic.
 */
package b.ai.device.sys.hw

import android.os.Build
import b.ai.device.sys.island.Rom
import b.ai.device.sys.island.Vendor as Island

object Vendor {
    /** Detected ROM, cached by the island module for the process lifetime. */
    val rom: Rom get() = Island.rom

    /** ROM build number, the only reliable way to tell MIUI 14 from HyperOS 1.0. */
    val build: String by lazy {
        (Build.DISPLAY + " " + runCatching { systemProp("ro.build.version.incremental") }.getOrDefault("")).trim()
    } //rom build id

    private fun systemProp(k: String): String =
        runCatching { Class.forName("android.os.SystemProperties") }
            .map { it.getMethod("get", String::class.java).invoke(null, k) as? String ?: "" }
            .getOrDefault("")

    val isMi: Boolean get() = rom == Rom.MI

    val isOppo: Boolean get() = rom == Rom.OPPO

    val isVivo: Boolean get() = rom == Rom.VIVO

    val isHuawei: Boolean get() = rom == Rom.HUAWEI

    val isHonor: Boolean get() = rom == Rom.HONOR

    val isSamsung: Boolean get() = rom == Rom.SAMSUNG

    /** True on AOSP / Pixel / anything not matched by the vendor table. */
    val isPlain: Boolean get() = rom == Rom.PLAIN

    /**
     * Whether this ROM is known to reject or roll back plain shell writes.
     *
     * HyperOS and ColorOS both ship a power keeper that re-applies screen and
     * radio settings after a shell write, and both document that they treat
     * settings writes from shell as advisory. Actions guarded by this flag must
     * read the value back and report the rollback instead of claiming success.
     */
    val rollsBack: Boolean get() = isMi || isOppo || isVivo
} //vendor