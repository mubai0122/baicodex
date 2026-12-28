/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-27
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Risk level of a single tool call, consumed by the permission gate and the confirm dialog.
 */

package b.ai.agent.tool

enum class ToolRisk {

    // Dialog warns about the call, but the call still follows the stored policy and may reuse an allow
    HIGH,

    // Root module flash: confirmed on every call and never memorised as a permanent choice
    EXTREME,
}
