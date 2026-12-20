/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-15
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.agent.tool

import b.ai.core.cfg.app.Cfg
import b.ai.core.model.chat.Route
import b.ai.device.fs.FileOps
import b.ai.native.script.Dsl

data class ToolOutcome(val ok: Boolean, val text: String, val route: Route)

internal fun ToolOutcome.governed(): ToolOutcome {
    if (!Dsl.ready) return this
    val tok = Cfg.toolBudgetTokens
    if (tok <= 0) return this
    val cap = if (tok >= Int.MAX_VALUE / 18) Int.MAX_VALUE else tok * 18 / 10
    val r = Dsl.govern(text, cap)
    if (!r.startsWith("OK\n")) return this
    return ToolOutcome(ok, r.substring(3), route)
}

internal fun FileOps.Out.toOutcome() = ToolOutcome(ok, text, route)
