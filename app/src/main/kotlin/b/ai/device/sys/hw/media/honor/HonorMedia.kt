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
 * MagicOS / EMUI media adapter, shared by HONOR and Huawei devices.
 *
 * Both ROMs expose the standard shell path, so the base command order is kept. Vendor detection
 * tests HONOR before HUAWEI because several Honor builds still report a huawei brand string.
 */
package b.ai.device.sys.hw.media.honor

import b.ai.device.sys.hw.media.BaseMedia

/** MagicOS / EMUI media controller; currently identical to the base order. */
class HonorMedia : BaseMedia() //honor media
