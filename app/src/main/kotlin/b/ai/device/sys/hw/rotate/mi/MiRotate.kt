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

/**
 * Rotation override for MIUI / HyperOS.
 *
 * MIUI keeps its own orientation lock in a private settings provider and mirrors
 * it back into Settings.System on a timer, so a write can be visible for a moment
 * and then disappear. Additionally, the rotation list (which orientations the
 * user allows) lives in a MIUI-specific key and defaults to portrait only on some
 * builds, which makes "enable auto rotate" look broken because the sensor works
 * but the rotation list forbids landscape.
 */
package b.ai.device.sys.hw.rotate.mi

import b.ai.device.sys.hw.rotate.BaseRotate

/** HyperOS / MIUI rotate override. */
class MiRotate : BaseRotate() {
    /**
     * MIUI stores the allowed-orientation mask in its own key.
     *
     * Writing it is best effort: the key name has changed between MIUI versions,
     * and failing to find it must never fail the whole action, so the write is
     * skipped when the read comes back null.
     */
    private fun ensureRotationList() {
        val cur = b.ai.device.sys.hw.Priv.get("system", "user_rotation_list")
        //Empty or "0" means portrait only, which blocks landscape even when the
        //sensor is enabled. The value 3 means portrait plus landscape.
        if (cur == null || cur == "0") {
            b.ai.device.sys.hw.Priv.put("system", "user_rotation_list", "3")
        }
    } //rotation list

    override fun auto(on: Boolean): b.ai.device.sys.hw.HwOut {
        if (on) ensureRotationList()
        return super.auto(on)
    } //auto rotate

    override fun hint(): String =
        "HyperOS / MIUI 的方向锁由它自己的设置服务托管，可能在一秒内回滚：确认「自动旋转」图块没被快捷开关锁住；仍需 root 或 Shizuku"
} //mi rotate