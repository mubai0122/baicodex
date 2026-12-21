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
 * OriginOS / Funtouch OS media adapter.
 *
 * Vivo follows the standard shell path, so the base command order is kept as is. Kept as a
 * separate file so a future OriginOS specific fix only touches this class.
 */
package b.ai.device.sys.hw.media.vivo

import b.ai.device.sys.hw.media.BaseMedia

/** OriginOS / Funtouch media controller; currently identical to the base order. */
class VivoMedia : BaseMedia() //vivo media
