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
 * Rotation override for ColorOS / OxygenOS.
 *
 * ColorOS exposes rotation through its own "orientation" service on top of the
 * AOSP keys. The AOSP keys are the source of truth for the sensor, but ColorOS
 * also derives the current orientation from the display window manager, so a
 * locked landscape app can survive the settings write. The base implementation is
 * correct here; only the advice text differs.
 */
package b.ai.device.sys.hw.rotate.oppo

import b.ai.device.sys.hw.rotate.BaseRotate

/** ColorOS rotate override. */
class OppoRotate : BaseRotate() {
    override fun hint(): String =
        "ColorOS 的方向锁与「应用强制横屏」分开管：先关掉该应用的强制横屏，再重试；仍需「修改系统设置」权限或 root / Shizuku"
} //oppo rotate