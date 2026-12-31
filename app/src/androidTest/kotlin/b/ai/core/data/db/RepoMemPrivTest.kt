/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-23 08:20:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Instrumented tests for the memory only private chat path of the repository.
 *
 * These cases never touch SQLite on purpose: a MEM chat must live and die inside the process, so
 * the test asserts the id prefix, the message round trip and that delete drops everything. The
 * repository is deliberately used without init to prove no database helper is needed.
 */

package b.ai.core.data.db

import androidx.test.ext.junit.runners.AndroidJUnit4
import b.ai.core.model.chat.ChatMsg
import b.ai.core.model.chat.opt.PrivMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RepoMemPrivTest {

    // A memory chat is tagged with the mem id and never reports a normal mode
    @Test
    fun newMemorySessionIsTaggedMem() {
        val row = Repo.newPrivateSession(PrivMode.MEM)
        try {
            assertTrue(row.id.startsWith("mem-"))
            assertEquals(PrivMode.MEM.id, row.priv)
            assertTrue(Repo.isMemorySession(row.id))
            assertEquals(PrivMode.MEM, Repo.privOf(row.id))
        } finally {
            Repo.deleteSession(row.id)
        }
    }

    // Messages appended to a memory chat come back in order with sequential ids
    @Test
    fun memoryChatRoundTripsMessages() {
        val row = Repo.newPrivateSession(PrivMode.MEM)
        try {
            assertEquals(0 to 0, Repo.stats(row.id))
            val a = Repo.append(row.id, ChatMsg(role = "user", content = "ping"))
            val b = Repo.append(row.id, ChatMsg(role = "assistant", content = "pong"))
            assertEquals(1L, a.id)
            assertEquals(2L, b.id)
            assertEquals(1L, b.parentId)
            val back = Repo.messages(row.id)
            assertEquals(listOf("ping", "pong"), back.map { it.content })
            assertEquals(2, Repo.stats(row.id).first)
            assertEquals(8, Repo.stats(row.id).second)
        } finally {
            Repo.deleteSession(row.id)
        }
    }

    // Deleting a memory chat drops the row and every message, so the process holds nothing after
    @Test
    fun deleteMemoryChatClearsEverything() {
        val row = Repo.newPrivateSession(PrivMode.MEM)
        Repo.append(row.id, ChatMsg(role = "user", content = "secret"))
        Repo.deleteSession(row.id)
        assertFalse(Repo.isMemorySession(row.id))
        assertTrue(Repo.messages(row.id).isEmpty())
        assertEquals(0 to 0, Repo.stats(row.id))
        assertEquals(PrivMode.NORMAL, Repo.privOf(row.id))
    }

    // Two memory chats never share a message list
    @Test
    fun memoryChatsAreIsolated() {
        val one = Repo.newPrivateSession(PrivMode.MEM)
        val two = Repo.newPrivateSession(PrivMode.MEM)
        try {
            Repo.append(one.id, ChatMsg(role = "user", content = "only in one"))
            assertNotNull(one.id)
            assertTrue(Repo.messages(two.id).isEmpty())
            assertEquals(1, Repo.stats(one.id).first)
            assertEquals(0, Repo.stats(two.id).first)
        } finally {
            Repo.deleteSession(one.id)
            Repo.deleteSession(two.id)
        }
    }

    // Rewriting the privacy tag of a memory chat is a no op, the mode stays memory
    @Test
    fun setPrivOnMemoryChatIsIgnored() {
        val row = Repo.newPrivateSession(PrivMode.MEM)
        try {
            Repo.setPriv(row.id, PrivMode.VAULT)
            assertEquals(PrivMode.MEM, Repo.privOf(row.id))
        } finally {
            Repo.deleteSession(row.id)
        }
    }
} //memory private chat repository tests