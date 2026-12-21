/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-22
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * ColorOS media adapter.
 *
 * ColorOS injects playback keys through the standard shell path, so the base command order
 * already matches. The class exists so a ColorOS specific quirk discovered later lands in its
 * own file instead of piling vendor branches into [b.ai.device.sys.hw.media.BaseMedia].
 */
package b.ai.device.sys.hw.media.oppo

import b.ai.device.sys.hw.media.BaseMedia

/** ColorOS media controller; currently identical to the base order. */
class OppoMedia : BaseMedia() //oppo media
