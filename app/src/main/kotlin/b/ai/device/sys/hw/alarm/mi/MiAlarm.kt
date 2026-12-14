/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-14 09:10:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * HyperOS / MIUI clock.
 *
 * China builds ship com.android.deskclock as the clock app, global builds keep the
 * same package. Older MIUI releases install com.miui.deskclock instead, and a few
 * carrier builds keep both, where the stale one is disabled.
 */
package b.ai.device.sys.hw.alarm.mi

import b.ai.device.sys.hw.alarm.BaseAlarm

/** HyperOS clock package names. */
class MiAlarm : BaseAlarm() {
    override fun fallbackPackages(): List<String> = listOf(
        "com.android.deskclock",
        "com.miui.deskclock"
    ) //vendor clocks
} //mi alarm