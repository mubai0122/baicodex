/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-25
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Navigation contract of the privacy settings after they were flattened into the session page.
 *
 * The privacy entries are rendered inline on chat_session now, so no child page and no link card
 * remain; the session page itself stays a top level entry of the chat category.
 */

package b.ai.ui.screen.settings.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SePrivNavTest {

    // The privacy page is gone, its settings are flat on the session page now
    @Test
    fun privPageNoLongerExists() {
        assertNull(sePage("chat_priv"))
    }

    // No page may keep the removed privacy page as a child anymore
    @Test
    fun noPageListsPrivAsAChild() {
        assertFalse(SePages.any { it.parent == "chat_priv" })
        assertFalse(seChildren("chat_session").any { it.id == "chat_priv" })
    }

    // The session page stays visible in the category list
    @Test
    fun sessionPageStaysTopLevel() {
        assertTrue(sePagesOf(0).any { it.id == "chat_session" })
    }

    // The category of the session page is still chat
    @Test
    fun sessionPageKeepsItsCategory() {
        assertEquals(0, seCatOf("chat_session"))
    }
}