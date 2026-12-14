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
 * Brightness on ColorOS / OxygenOS.
 *
 * ColorOS keeps the AOSP 0..255 range, but its "comfortable brightness" service
 * rewrites the key whenever the ambient sensor reports a change, so a manual
 * write can be reverted within a second unless auto brightness is off first.
 * This override disables the auto mode before writing the manual value.
 */
package b.ai.device.sys.hw.bright.oppo

import b.ai.device.sys.hw.bright.BaseBright

/** ColorOS brightness override. */
class OppoBright : BaseBright() {
    override fun set(percent: Int): b.ai.device.sys.hw.HwOut {
        //Turn the comfort controller off first, otherwise the write is reverted
        auto(false)
        return super.set(percent)
    } //set with auto off

    override fun hint(): String =
        "ColorOS 的「舒适显示」会在环境光变化时改写亮度：先关闭自动亮度再调，或改用 root / Shizuku 写入"
} //oppo brightness