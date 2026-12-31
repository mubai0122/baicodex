/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-26 23:50:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Instrumented tests for deleting a single message from the branch.
 *
 * A session stores its history as a parent chain and only walks the connected path from head_id
 * back to the root, so removing one row must re-parent its children instead of dropping the whole
 * subtree. Each case seeds a throwaway database through the repository test seam and checks that
 * only the requested message disappears.
 */

package b.ai.core.data.db

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import b.ai.core.model.chat.ChatMsg
import b.ai.core.model.chat.opt.PrivMode
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RepoDeleteMessageTest {
    private val ctx: Context = ApplicationProvider.getApplicationContext()
    private val name = "test_delete_message.db"
    private var helper: Db? = null
    private var prev: Db? = null

    @Before
    fun setUp() {
        ctx.deleteDatabase(name)
        helper = Db(ctx, name)
        prev = Repo.swapHelperForTest(helper)
    }

    @After
    fun tearDown() {
        Repo.swapHelperForTest(prev)
        helper?.close()
        ctx.deleteDatabase(name)
    }

    // Append a normal session and return its id together with the stored rows
    private fun seed(vararg contents: String): Pair<String, List<ChatMsg>> {
        val sid = Repo.newSession("t").id
        val rows = contents.mapIndexed { i, text ->
            Repo.append(sid, ChatMsg(role = if (i % 2 == 0) "user" else "assistant", content = text))
        }
        return sid to rows
    }

    // Deleting a middle message keeps both the earlier and the later turns reachable
    @Test
    fun deleteMiddleMessageKeepsLaterTurns() {
        val (sid, rows) = seed("a", "b", "c", "d")
        Repo.deleteMessage(sid, rows[1].id)
        val left = Repo.messages(sid)
        assertEquals(listOf("a", "c", "d"), left.map { it.content })
        val c = left.first { it.content == "c" }
        val d = left.first { it.content == "d" }
        assertEquals(rows[0].id, c.parentId)
        assertEquals(rows[2].id, d.parentId)
    }

    // Deleting the very first message must not wipe the rest of the history
    @Test
    fun deleteFirstMessageKeepsWholeTail() {
        val (sid, rows) = seed("a", "b", "c")
        Repo.deleteMessage(sid, rows[0].id)
        val left = Repo.messages(sid)
        assertEquals(listOf("b", "c"), left.map { it.content })
        assertEquals(0L, left.first { it.content == "b" }.parentId)
        assertEquals(rows[1].id, left.first { it.content == "c" }.parentId)
    }

    // Deleting the head message moves the session head back to its parent
    @Test
    fun deleteHeadMessageMovesHeadBack() {
        val (sid, rows) = seed("a", "b", "c")
        Repo.deleteMessage(sid, rows[2].id)
        val left = Repo.messages(sid)
        assertEquals(listOf("a", "b"), left.map { it.content })
        assertEquals(rows[1].id, left.last().id)
    }

    // An id that is not part of the session leaves everything untouched
    @Test
    fun deleteUnknownMessageIsNoop() {
        val (sid, _) = seed("a", "b")
        Repo.deleteMessage(sid, 9999L)
        assertEquals(listOf("a", "b"), Repo.messages(sid).map { it.content })
    }

    // A memory private chat drops only the requested row and keeps the remaining chain valid
    @Test
    fun deleteMessageInMemoryChatKeepsRest() {
        val row = Repo.newPrivateSession(PrivMode.MEM)
        val first = Repo.append(row.id, ChatMsg(role = "user", content = "a"))
        val second = Repo.append(row.id, ChatMsg(role = "assistant", content = "b"))
        Repo.append(row.id, ChatMsg(role = "user", content = "c"))
        Repo.deleteMessage(row.id, first.id)
        val left = Repo.messages(row.id)
        assertEquals(listOf("b", "c"), left.map { it.content })
        assertEquals(0L, left.first { it.content == "b" }.parentId)
        assertEquals(second.id, left.first { it.content == "c" }.parentId)
        Repo.deleteSession(row.id)
    }
}