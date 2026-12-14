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
 * Brightness on OriginOS / FuntouchOS.
 *
 * vivo keeps the AOSP 0..255 scale. The difference is that OriginOS runs a
 * "eye protection" service which caps the maximum brightness while enabled and
 * silently clamps any write above that cap, so a write can succeed yet land on a
 * lower value than requested. The verification in the base class reports the
 * mismatch; this override adds the specific cause to the advice.
 */
package b.ai.device.sys.hw.bright.vivo

import b.ai.device.sys.hw.bright.BaseBright

/** OriginOS brightness override. */
class VivoBright : BaseBright() {
    override fun hint(): String =
        "OriginOS 的护眼模式会压低亮度上限：关掉护眼 / 深色护眼后重试；仍需「修改系统设置」权限或 root / Shizuku"
} //vivo brightness