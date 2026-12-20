/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-18
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * One monotonic counter for "the user started a new turn".
 *
 * Follow-up chips belong to the turn that produced them, so they must stop being tappable the
 * moment another turn starts, whether that turn came from a chip, the composer, a task alarm or a
 * notice action. Every send funnels through the per-session channel, which is the only place that
 * bumps this counter, so the UI can compare a row against it without watching the whole message
 * list. Living here instead of in the chat list keeps the dependency direction one way: the UI
 * reads the agent, never the other way round.
 */

package b.ai.agent.run

import androidx.compose.runtime.mutableIntStateOf

object TurnSeq {

    /** How many sends happened in this process; 0 means no turn has started yet. */
    val value = mutableIntStateOf(0)

    /** Count one send. Called by the per-session channel before the new user message is stored. */
    fun bump() {
        value.intValue += 1
    }
}