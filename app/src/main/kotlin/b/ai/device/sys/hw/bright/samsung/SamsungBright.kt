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
 * Brightness on One UI.
 *
 * One UI keeps the AOSP scale but runs a separate "adaptive brightness" service
 * that owns the key while enabled, and its outdoor visibility booster can push
 * the panel brighter than the stored value suggests. Reading back therefore has
 * to compare against the stored key, not the panel output, which the base class
 * already does. Only the advice differs.
 */
package b.ai.device.sys.hw.bright.samsung

import b.ai.device.sys.hw.bright.BaseBright

/** One UI brightness override. */
class SamsungBright : BaseBright() {
    override fun hint(): String =
        "One UI 的「自适应亮度」会覆盖手动值：先在快捷面板关掉自适应亮度；仍需「修改系统设置」权限或 root / Shizuku"
} //samsung brightness