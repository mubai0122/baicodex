/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 */

package b.ai.agent.run

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.agent.run.aux.ask.StartPick

// Pure decision logic behind the launch-time session pick, no database access needed.
@RunWith(AndroidJUnit4::class)
class StartPickTest {

    // Unknown stored values must fall back to remember instead of crashing the launcher
    @Test
    fun modeClampsUnknownToRemember() {
        assertEquals(StartPick.REMEMBER, StartPick.mode(StartPick.REMEMBER))
        assertEquals(StartPick.LATEST, StartPick.mode(StartPick.LATEST))
        assertEquals(StartPick.NEW, StartPick.mode(StartPick.NEW))
        assertEquals(StartPick.REMEMBER, StartPick.mode(-1))
        assertEquals(StartPick.REMEMBER, StartPick.mode(99))
    }

    // The dropdown must offer exactly the three documented modes in that order
    @Test
    fun allListsThreeModes() {
        assertEquals(listOf(StartPick.REMEMBER, StartPick.LATEST, StartPick.NEW), StartPick.ALL)
    }

    // Remember mode returns the stored id when the session still exists
    @Test
    fun rememberReturnsLiveSession() {
        val id = StartPick.remembered(StartPick.REMEMBER, "s-1") { it == "s-1" }
        assertEquals("s-1", id)
    }

    // A deleted session must not be reopened
    @Test
    fun rememberSkipsDeletedSession() {
        assertNull(StartPick.remembered(StartPick.REMEMBER, "s-gone") { false })
    }

    // Blank or whitespace-only ids carry no pick
    @Test
    fun rememberIgnoresEmptyId() {
        assertNull(StartPick.remembered(StartPick.REMEMBER, "", { true }))
        assertNull(StartPick.remembered(StartPick.REMEMBER, "   ", { true }))
    }

    // Latest and new modes never consult the remembered id
    @Test
    fun otherModesIgnoreRememberedId() {
        assertNull(StartPick.remembered(StartPick.LATEST, "s-1") { true })
        assertNull(StartPick.remembered(StartPick.NEW, "s-1") { true })
    }

    // An ordinary chat is the only kind the launcher may land on
    @Test
    fun onlyPlainChatsAreStartable() {
        assertTrue(StartPick.startable(archived = false, priv = ""))
    }

    // Archived chats wait for the archive password, so the launcher never picks them
    @Test
    fun archivedChatsAreNotStartable() {
        assertFalse(StartPick.startable(archived = true, priv = ""))
    }

    // Private chats are gated by their own entry, the launcher must skip them as well
    @Test
    fun privateChatsAreNotStartable() {
        assertFalse(StartPick.startable(archived = false, priv = "vault"))
        assertFalse(StartPick.startable(archived = true, priv = "vault"))
    }
}