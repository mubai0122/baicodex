/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-14 09:12:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * One UI clock.
 *
 * Samsung ships com.sec.android.app.clockpackage which implements the standard
 * alarm contract, so only the package name needs to be listed as a fallback.
 */
package b.ai.device.sys.hw.alarm.samsung

import b.ai.device.sys.hw.alarm.BaseAlarm

/** One UI clock package name. */
class SamsungAlarm : BaseAlarm() {
    override fun fallbackPackages(): List<String> = listOf(
        "com.sec.android.app.clockpackage",
        "com.android.deskclock"
    ) //vendor clocks
} //samsung alarm