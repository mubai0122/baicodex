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

// Single dispatch point for a chat message long press.
// The press only opens the action menu; copying is an explicit entry inside that menu.
// Auto copying here silently overwrote the clipboard on HarmonyOS 4 / API 29, so it is gone.
package b.ai.ui.screen.chat.list.fold

import b.ai.core.model.chat.ChatMsg

internal object MsgLongPress {

    // Opens the action menu for the pressed message and never touches the clipboard
    fun fire(m: ChatMsg, openMenu: (ChatMsg) -> Unit) {
        openMenu(m)
    }
}
