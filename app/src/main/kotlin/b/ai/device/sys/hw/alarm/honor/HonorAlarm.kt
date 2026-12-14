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
 * HarmonyOS / EMUI clock, shared by Huawei and Honor.
 *
 * Huawei ships com.android.deskclock and keeps a private
 * com.huawei.deskclock alias on some builds. Honor after the split uses the same
 * deskclock package under the com.hihonor prefix on newer releases.
 */
package b.ai.device.sys.hw.alarm.honor

import b.ai.device.sys.hw.alarm.BaseAlarm

/** Huawei and Honor clock package names. */
class HonorAlarm : BaseAlarm() {
    override fun fallbackPackages(): List<String> = listOf(
        "com.android.deskclock",
        "com.huawei.deskclock",
        "com.hihonor.deskclock"
    ) //vendor clocks
} //honor alarm