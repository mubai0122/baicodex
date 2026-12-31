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
 * A brand new chat with no message yet shows the chat bubble instead of the overflow dots.
 * Tapping it enters a temporary chat right away, with no picker and no encryption step, and the
 * glyph becomes the privacy shield. Once a chat has messages, or once it is temporary, the key is
 * no longer the plain menu: the rule is plain data so the contract can be asserted without
 * composing.
 */
package b.ai.ui.screen.chat.main.bar

import b.ai.core.model.chat.opt.PrivMode

/** What the top bar right key draws */
internal enum class TopBarGlyph {
    /** Three dots: opens the overflow menu */
    More,

    /** Chat bubble: a fresh chat that can still be turned temporary */
    Chat,

    /** Privacy shield: the chat is temporary, tapping leaves for a normal chat */
    Priv,
}

/**
 * Pick the glyph for the top bar key. Privacy wins over emptiness: a temporary chat keeps the
 * shield even while it is still empty, so the state never looks like a plain new chat.
 */
internal fun topBarGlyph(emptyChat: Boolean, privOn: Boolean): TopBarGlyph =
    when {
        privOn -> TopBarGlyph.Priv
        emptyChat -> TopBarGlyph.Chat
        else -> TopBarGlyph.More
    }

/** Only the plain dots key open the menu; the other two flip the chat between normal and temporary */
internal fun topBarKeyOpensMenu(glyph: TopBarGlyph): Boolean = glyph == TopBarGlyph.More

/** A glyph can be flipped to a temporary chat only from a fresh empty chat */
internal fun topBarKeyTogglesPriv(glyph: TopBarGlyph): Boolean = glyph != TopBarGlyph.More

/** The temporary notice sits under the title only while the chat really is a temporary one */
internal fun topBarShowsTempNote(mode: PrivMode): Boolean = mode == PrivMode.TEMP
