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

/**
 * 说明：导航目的地。每个页面一个 NavKey，id 与改造前的 screen 字符串一一对应，
 * 页面里的 screen == "xxx" 判断因此不需要改动。
 */

package b.ai.ui.nav

import top.yukonga.miuix.kmp.nav.core.NavKey

sealed interface Rt : NavKey {
    val id: String

    data object Setup : Rt { override val id = "setup" }
    data object Chat : Rt { override val id = "chat" }
    data object Settings : Rt { override val id = "settings" }
    data object Pet : Rt { override val id = "pet" }
    data object Workspace : Rt { override val id = "workspace" }
    data object Feedback : Rt { override val id = "feedback" }
    data object FbDetail : Rt { override val id = "fb_detail" }
    data object Plugins : Rt { override val id = "plugins" }
    data object Dsh : Rt { override val id = "dsh" }

    companion object {
        // 字符串到目的地的映射：只认下面这几个，其它一律落回聊天页
        fun of(id: String): Rt = when (id) {
            "setup" -> Setup
            "settings" -> Settings
            "pet" -> Pet
            "workspace" -> Workspace
            "feedback" -> Feedback
            "fb_detail" -> FbDetail
            "plugins" -> Plugins
            "dsh" -> Dsh
            else -> Chat
        }
    }
}

// 页面层级：数值越大越深，决定这次跳转是入栈、替换还是回退
fun navDepth(id: String): Int = when (id) {
    "setup" -> -1
    "chat" -> 0
    "settings" -> 1
    "pet", "workspace", "plugins", "feedback" -> 2
    "fb_detail" -> 3
    else -> 1
}
