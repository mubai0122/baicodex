/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-23 07:30:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Glyph and tap rule of the top bar overflow key.
 *
 * A brand new chat with no message yet shows the message glyph instead of the overflow dots.
 * Tapping it turns the chat private, and the glyph becomes the privacy shield. Once a chat has
 * messages, or once privacy is on, the key is no longer the plain menu: the rule is plain data so
 * the contract can be asserted without composing.
 */
package b.ai.ui.screen.chat.main

/** What the top bar right key draws */
internal enum class TopBarGlyph {
    /** Three dots: opens the overflow menu */
    More,

    /** Message bubble: a fresh chat that can still be turned private */
    Sms,

    /** Privacy shield: the chat is private, tapping leaves privacy */
    Priv,
}

/**
 * Pick the glyph for the top bar key. Privacy wins over emptiness: a private chat keeps the shield
 * even while it is still empty, so the state never looks like a plain new chat.
 */
internal fun topBarGlyph(emptyChat: Boolean, privOn: Boolean): TopBarGlyph =
    when {
        privOn -> TopBarGlyph.Priv
        emptyChat -> TopBarGlyph.Sms
        else -> TopBarGlyph.More
    }

/** Only the plain dots key open the menu; the other two flip the privacy of the chat */
internal fun topBarKeyOpensMenu(glyph: TopBarGlyph): Boolean = glyph == TopBarGlyph.More

/** A glyph can be flipped to privacy only from a fresh empty chat */
internal fun topBarKeyTogglesPriv(glyph: TopBarGlyph): Boolean = glyph != TopBarGlyph.More