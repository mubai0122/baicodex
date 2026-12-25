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

    fun decision(
        quick: PermQuick,
        policy: String,
        alwaysConfirm: Boolean,
        highRisk: Boolean,
    ): Decision =
        when (quick) {
            PermQuick.DENY -> Decision.DENY
            PermQuick.ASK_ALL -> Decision.ASK
            PermQuick.OPEN -> if (highRisk || alwaysConfirm) Decision.ASK else Decision.ALLOW
            PermQuick.FOLLOW ->
                when {
                    policy == "deny" -> Decision.DENY
                    policy == "allow" && !alwaysConfirm -> Decision.ALLOW
                    else -> Decision.ASK
                }
        }

    fun alwaysAsk(quick: PermQuick, alwaysConfirm: Boolean, highRisk: Boolean): Boolean =
        when (quick) {
            PermQuick.ASK_ALL -> true
            PermQuick.OPEN -> highRisk || alwaysConfirm
            else -> alwaysConfirm
        }
}
