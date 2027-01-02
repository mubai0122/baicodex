/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2027-01-01
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.device.sys.done

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The finish reminder is only useful when the answer is not already on screen, so the gate refuses
 * a foreground run and a switched off user. The note slot is per session, two chats that finish in
 * a row must not overwrite each other in the shade.
 */
@RunWith(AndroidJUnit4::class)
class DoneNoteGateTest {

    // A background finish with the switch on is the one case that posts
    @Test
    fun backgroundRunWithTheSwitchOnPosts() {
        assertTrue(doneNoteAllowed(enabled = true, appVisible = false))
    }

    // A run the user is watching must stay quiet, they can see the answer already
    @Test
    fun foregroundRunStaysQuiet() {
        assertFalse(doneNoteAllowed(enabled = true, appVisible = true))
    }

    // The switch off wins over any visibility state
    @Test
    fun switchOffSilencesBothStates() {
        assertFalse(doneNoteAllowed(enabled = false, appVisible = false))
        assertFalse(doneNoteAllowed(enabled = false, appVisible = true))
    }

    // The same session keeps one slot so a second finish replaces its own reminder
    @Test
    fun sameSessionKeepsOneSlot() {
        assertEquals(DoneNote.noteId("session-a"), DoneNote.noteId("session-a"))
    }

    // Two sessions landing on the same slot would hide one of the reminders
    @Test
    fun differentSessionsGetDifferentSlots() {
        assertNotEquals(DoneNote.noteId("session-a"), DoneNote.noteId("session-b"))
    }

    // The built notification carries the chat name as its title and the finish text as its body
    @Test
    fun builtNotificationCarriesTheChatName() {
        val c = ApplicationProvider.getApplicationContext<android.content.Context>()
        val n = DoneNote.build(c, "重构下载模块", c.getString(b.ai.R.string.island_done), "s1")
        val title = n.extras.getCharSequence(android.app.Notification.EXTRA_TITLE)?.toString()
        val text = n.extras.getCharSequence(android.app.Notification.EXTRA_TEXT)?.toString()
        assertEquals("重构下载模块", title)
        assertEquals(c.getString(b.ai.R.string.island_done), text)
    }
}