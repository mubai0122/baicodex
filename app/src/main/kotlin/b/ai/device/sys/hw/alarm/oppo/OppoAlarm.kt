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
 * ColorOS / realme UI clock.
 *
 * ColorOS uses com.coloros.alarmclock on China builds and com.android.deskclock
 * on global ones. The China build is the one that sometimes omits the standard
 * intent filter from its manifest.
 */
package b.ai.device.sys.hw.alarm.oppo

import b.ai.device.sys.hw.alarm.BaseAlarm

/** ColorOS clock package names. */
class OppoAlarm : BaseAlarm() {
    override fun fallbackPackages(): List<String> = listOf(
        "com.coloros.alarmclock",
        "com.android.deskclock",
        "com.oplus.alarmclock"
    ) //vendor clocks
} //oppo alarm