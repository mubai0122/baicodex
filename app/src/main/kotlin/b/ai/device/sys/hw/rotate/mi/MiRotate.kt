/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-14 08:16:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.device.sys.hw.rotate.mi

import b.ai.device.sys.hw.rotate.BaseRotate

class MiRotate : BaseRotate() {

    private fun ensureRotationList() {
        val cur = b.ai.device.sys.hw.Priv.get("system", "user_rotation_list")

        if (cur == null || cur == "0") {
            b.ai.device.sys.hw.Priv.put("system", "user_rotation_list", "3")
        }
    }

    override fun auto(on: Boolean): b.ai.device.sys.hw.HwOut {
        if (on) ensureRotationList()
        return super.auto(on)
    }

    override fun hint(): String =
        "HyperOS / MIUI 的方向锁由它自己的设置服务托管，可能在一秒内回滚：确认「自动旋转」图块没被快捷开关锁住；仍需 root 或 Shizuku"
}
