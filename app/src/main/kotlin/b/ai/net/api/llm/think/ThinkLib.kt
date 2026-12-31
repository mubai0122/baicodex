/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-28
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Single flag that gates the one time "thinking library can be updated" prompt.
 *
 * The prompt is driven by one stored int only: zero means the build still has to ask, one means
 * the user already answered, no matter which button was picked. Nothing is derived from the
 * stored table, so the flag is the whole state.
 */

package b.ai.net.api.llm.think

import b.ai.core.cfg.app.Cfg

object ThinkLib {

    const val ASKED = 1

    // True while the stored flag is not one, which is the only condition the prompt needs
    fun pending(): Boolean = Cfg.thinkLibAck != ASKED

    // Any answer, update or later, closes the prompt for good
    fun ack() {
        Cfg.thinkLibAck = ASKED
    }

    // Update path: the same call the settings page runs, so the stored table goes back to builtins.
    // Returns how many built in rules are in force after the restore, which the prompt reports
    fun apply(): Int {
        ThinkRules.reset()
        ack()
        return ThinkRules.list().size
    }
}