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
 * Quick permission gate: turns the active quick mode plus the stored per tool policy
 * into one verdict per tool call, and decides whether the confirm dialog may offer
 * a permanent answer.
 */

package b.ai.agent.tool

enum class PermQuick(val key: String) {

    FOLLOW("follow"),
    ASK_ALL("ask_all"),
    OPEN("open"),
    DENY("deny");

    companion object {

        fun of(key: String?): PermQuick = values().firstOrNull { it.key == key } ?: FOLLOW
    }
}

object PermPolicy {

    enum class Decision {
        ALLOW,
        DENY,
        ASK,
    }

    // Every tool is high risk, so the level only matters through alwaysConfirm:
    // a high risk tool still follows the stored policy, an extreme one asks every call
    fun decision(
        quick: PermQuick,
        policy: String,
        alwaysConfirm: Boolean,
    ): Decision =
        when (quick) {
            PermQuick.DENY -> Decision.DENY
            PermQuick.ASK_ALL -> Decision.ASK
            PermQuick.OPEN -> if (alwaysConfirm) Decision.ASK else Decision.ALLOW
            PermQuick.FOLLOW ->
                when {
                    policy == "deny" -> Decision.DENY
                    policy == "allow" && !alwaysConfirm -> Decision.ALLOW
                    else -> Decision.ASK
                }
        }

    // Only an extreme tool, or a mode that never remembers an answer, hides the permanent buttons
    fun alwaysAsk(quick: PermQuick, alwaysConfirm: Boolean): Boolean =
        quick == PermQuick.ASK_ALL || alwaysConfirm
}