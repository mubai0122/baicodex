/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-14 09:08:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.device.sys.hw.calendar.mi

import b.ai.device.sys.hw.calendar.BaseCalendar

class MiCalendar : BaseCalendar() {
    override fun fallbackPackages(): List<String> =
        listOf(
            "com.mi.calendar",
            "com.android.calendar",
            "com.xiaomi.calendar",
        )

    override fun hint(): String = "澎湃OS 的日历可能被停用：设置 → 应用 → 日历 → 启用；停用状态下 ACTION_INSERT 会解析不到处理者"
}
