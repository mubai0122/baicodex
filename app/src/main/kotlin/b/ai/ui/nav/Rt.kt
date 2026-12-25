/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-08 23:40:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.nav

import top.yukonga.miuix.kmp.nav.core.NavKey

sealed interface Rt : NavKey {
    val id: String

    data object Setup : Rt {
        override val id = "setup"
    }

    data object Chat : Rt {
        override val id = "chat"
    }

    data object Settings : Rt {
        override val id = "settings"
    }

    data object Pet : Rt {
        override val id = "pet"
    }

    data object Workspace : Rt {
        override val id = "workspace"
    }

    data object Terminal : Rt {
        override val id = "terminal"
    }

    data object Feedback : Rt {
        override val id = "feedback"
    }

    data object FbDetail : Rt {
        override val id = "fb_detail"
    }

    data object Plugins : Rt {
        override val id = "plugins"
    }

    data object Dsh : Rt {
        override val id = "dsh"
    }

    companion object {

        fun of(id: String): Rt =
            when (id) {
                "setup" -> Setup
                "settings" -> Settings
                "pet" -> Pet
                "workspace" -> Workspace
                "terminal" -> Terminal
                "feedback" -> Feedback
                "fb_detail" -> FbDetail
                "plugins" -> Plugins
                "dsh" -> Dsh
                else -> Chat
            }
    }
}

fun navDepth(id: String): Int =
    when (id) {
        "setup" -> -1
        "chat" -> 0
        "settings" -> 1
        "pet",
        "workspace",
        "terminal",
        "plugins",
        "feedback" -> 2
        "fb_detail" -> 3
        else -> 1
    }
