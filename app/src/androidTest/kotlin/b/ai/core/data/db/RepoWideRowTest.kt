/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-29 01:40:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Instrumented tests for oversized message rows.
 *
 * A one row body of a couple of megabytes used to overflow the CursorWindow and make every
 * history read throw SQLiteBlobTooBigException. These cases plant such rows straight into the
 * database, bypassing the write clamp, and then check that every read path still returns data.
 */

package b.ai.core.data.db

import android.content.ContentValues
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import b.ai.core.model.chat.ChatMsg
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RepoWideRowTest {
    private val ctx: Context = ApplicationProvider.getApplicationContext()
    private val name = "test_wide_row.db"
    private var helper: Db? = null
    private var prev: Db? = null

    // Three megabytes of CJK text is far past the window limit in bytes and in characters
    private val huge: String = "巨".repeat(1_000_000)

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

    // Plant one row straight into the table so the write clamp is skipped on purpose
    private fun plant(sid: String, role: String, content: String, starred: Int = 0): Long {
        var id = 0L
        helper!!.writableDatabase
            .insert(
                "message",
                null,
                ContentValues().apply {
                    put("session_id", sid)
                    put("role", role)
                    put("content", content)
                    put("reasoning", huge)
                    put("starred", starred)
                    put("created_at", 1L)
                },
            )
            .let { id = it }
        helper!!.writableDatabase
            .execSQL("UPDATE message SET parent_id=0 WHERE _id=?", arrayOf<Any>(id))
        return id
    }

    // A huge body must not break the session list, its preview is clamped in SQLite
    @Test
    fun sessionsSurviveHugeBody() {
        val sid = Repo.newSession("big").id
        plant(sid, "tool", huge)
        val rows = Repo.sessions().filter { it.id == sid }
        assertEquals(1, rows.size)
        assertTrue(rows[0].preview.length <= 200)
        assertEquals(1, rows[0].count)
    }

    // History has to come back, with the clamped body flagged as cut
    @Test
    fun messagesSurviveHugeBody() {
        val sid = Repo.newSession("big").id
        val id = plant(sid, "tool", huge)
        val list = Repo.messages(sid)
        assertEquals(1, list.size)
        assertEquals(id, list[0].id)
        assertTrue(list[0].content.endsWith("…已截断"))
        assertTrue(list[0].reasoning.endsWith("…已截断"))
        assertTrue(list[0].content.length < 200_000)
    }

    // Searches only need the lead plus the window around the keyword, never the whole body
    @Test
    fun searchSurvivesHugeBody() {
        val sid = Repo.newSession("big").id
        plant(sid, "assistant", "开头" + huge + "结尾关键词")
        val hits = Repo.searchMessages("结尾关键词", 5, sid)
        assertEquals(1, hits.size)
        assertTrue(hits[0].content.length < 1_500)
        assertTrue(hits[0].content.contains("结尾关键词"))
    }

    // A starred huge message still lists, the excerpt being clamped in SQLite
    @Test
    fun starredSurviveHugeBody() {
        val sid = Repo.newSession("big").id
        val id = plant(sid, "assistant", huge, starred = 1)
        val hit = Repo.starred().firstOrNull { it.msg.id == id }
        assertTrue(hit != null)
        assertTrue(hit!!.msg.content.length <= 400)
        assertTrue(hit.msg.reasoning.length <= 200)
    }

    // The context window around a huge neighbour must read too, the neighbour is clamped
    @Test
    fun contextAroundSurvivesHugeBody() {
        val sid = Repo.newSession("big").id
        val big = plant(sid, "tool", huge)
        val after = Repo.append(sid, ChatMsg(role = "assistant", content = "tail", parentId = big))
        val rows = Repo.contextAround(after.id, 2, 2)
        assertEquals(2, rows.size)
        assertEquals(big, rows[0].msg.id)
        assertTrue(rows[0].msg.content.endsWith("…已截断"))
    }

    // The counters are summed inside SQLite, so no body ever enters the cursor window
    @Test
    fun statsSurviveHugeBody() {
        val sid = Repo.newSession("big").id
        plant(sid, "assistant", huge, starred = 0)
        plant(sid, "tool", huge, starred = 0)
        val st = Repo.stats(sid)
        assertEquals(2, st.first)
        assertEquals(2 * huge.length, st.second)
    }

    // The write path clamps a huge message before it reaches the table
    @Test
    fun appendClampsHugeBodyOnWrite() {
        val sid = Repo.newSession("big").id
        val saved =
            Repo.append(sid, ChatMsg(role = "tool", content = huge, reasoning = huge, toolName = "x"))
        assertTrue(saved.content.endsWith("…已截断"))
        assertTrue(saved.content.length < 200_000)
        assertTrue(saved.truncated)
        val stored = helper!!.readableDatabase.rawQuery(
            "SELECT length(CAST(content AS BLOB)) FROM message WHERE _id=?",
            arrayOf(saved.id.toString()),
        )
        stored.use { c ->
            assertTrue(c.moveToFirst())
            assertTrue(c.getInt(0) <= 512_000)
        }
    }
}