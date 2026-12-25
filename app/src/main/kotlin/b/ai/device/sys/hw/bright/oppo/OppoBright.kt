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

package b.ai.device.sys.hw.bright.oppo

import b.ai.device.sys.hw.bright.BaseBright

class OppoBright : BaseBright() {
    override fun set(percent: Int): b.ai.device.sys.hw.HwOut {

        auto(false)
        return super.set(percent)
    }

    override fun hint(): String = "ColorOS 的「舒适显示」会在环境光变化时改写亮度：先关闭自动亮度再调，或改用 root / Shizuku 写入"
}
