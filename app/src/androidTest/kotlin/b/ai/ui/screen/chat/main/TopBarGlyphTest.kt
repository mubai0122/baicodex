/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-23 08:10:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Instrumented tests for the top bar right key glyph contract.
 *
 * The glyph is plain data so the rule can be asserted without composing the bar: privacy wins over
 * emptiness, only the dots key opens the menu, and the other two keys flip the chat between the
 * normal and the temporary state.
 */

package b.ai.ui.screen.chat.main

import androidx.test.ext.junit.runners.AndroidJUnit4
import b.ai.core.model.chat.opt.PrivMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.ui.screen.chat.main.bar.TopBarGlyph
import b.ai.ui.screen.chat.main.bar.topBarGlyph
import b.ai.ui.screen.chat.main.bar.topBarKeyOpensMenu
import b.ai.ui.screen.chat.main.bar.topBarKeyTogglesPriv
import b.ai.ui.screen.chat.main.bar.topBarShowsTempNote

@RunWith(AndroidJUnit4::class)
class TopBarGlyphTest {

    // A chat with messages keeps the plain overflow dots
    @Test
    fun chatWithMessagesShowsDots() {
        assertEquals(TopBarGlyph.More, topBarGlyph(emptyChat = false, privOn = false))
    }

    // A brand new empty chat shows the chat bubble so it can enter the temporary mode
    @Test
    fun emptyChatShowsChatGlyph() {
        assertEquals(TopBarGlyph.Chat, topBarGlyph(emptyChat = true, privOn = false))
    }

    // Privacy wins over emptiness, the shield stays even before the first message
    @Test
    fun privacyWinsOverEmptiness() {
        assertEquals(TopBarGlyph.Priv, topBarGlyph(emptyChat = true, privOn = true))
        assertEquals(TopBarGlyph.Priv, topBarGlyph(emptyChat = false, privOn = true))
    }

    // Only the dots key opens the overflow menu
    @Test
    fun onlyDotsOpenTheMenu() {
        assertTrue(topBarKeyOpensMenu(TopBarGlyph.More))
        assertFalse(topBarKeyOpensMenu(TopBarGlyph.Chat))
        assertFalse(topBarKeyOpensMenu(TopBarGlyph.Priv))
    }

    // The other two glyphs flip the temporary mode instead of opening the menu
    @Test
    fun chatAndShieldTogglePriv() {
        assertTrue(topBarKeyTogglesPriv(TopBarGlyph.Chat))
        assertTrue(topBarKeyTogglesPriv(TopBarGlyph.Priv))
        assertFalse(topBarKeyTogglesPriv(TopBarGlyph.More))
    }

    // The two decisions are always exclusive so a tap can never do both
    @Test
    fun openAndToggleAreExclusive() {
        TopBarGlyph.entries.forEach { g ->
            assertTrue(topBarKeyOpensMenu(g) != topBarKeyTogglesPriv(g))
        }
    }

    // The temporary notice is shown for the temporary chat only
    @Test
    fun tempNoteFollowsTheTemporaryMode() {
        assertTrue(topBarShowsTempNote(PrivMode.TEMP))
        assertFalse(topBarShowsTempNote(PrivMode.NORMAL))
        assertFalse(topBarShowsTempNote(PrivMode.VAULT))
        assertFalse(topBarShowsTempNote(PrivMode.MEM))
    }
} //top bar glyph tests
