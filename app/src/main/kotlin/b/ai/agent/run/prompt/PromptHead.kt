/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-31 00:00:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */
/**
 * Assembles the leading blocks of the system prompt.
 *
 * The base identity always comes first, then the user's extra prompt and the persona card in the
 * order the user picked. Kept as a pure function so the ordering can be asserted without touching
 * the settings store.
 */
package b.ai.agent.run.prompt
// Identity block followed by the extra prompt and the persona card, order 1 puts the extra prompt first
internal fun promptHead(identity: String, persona: String, custom: String, order: Int): String =
    buildString {
        val base = identity.trim()
        if (base.isNotEmpty()) append(base).append("\n\n")
        val extra = custom.trim()
        val card = persona.trim()
        if (order == 1) {
            if (extra.isNotEmpty()) append(extra).append("\n\n")
            if (card.isNotEmpty()) append(card).append("\n\n")
        } else {
            if (card.isNotEmpty()) append(card).append("\n\n")
            if (extra.isNotEmpty()) append(extra).append("\n\n")
        }
    }