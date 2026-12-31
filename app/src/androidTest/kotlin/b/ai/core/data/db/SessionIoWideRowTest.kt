/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-29 03:10:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Instrumented tests for imported sessions that carry oversized messages.
 *
 * An imported file can hold a body far past the CursorWindow limit. The import path writes
 * through Repo.append, so the stored row has to come back clamped and readable.
 */

package b.ai.core.data.db

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.File
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SessionIoWideRowTest {
    private val ctx: Context = ApplicationProvider.getApplicationContext()
    private val name = "test_session_io_wide.db"
    private var helper: Db? = null
    private var prev: Db? = null
    private lateinit var file: File

    // One million CJK chars is three megabytes in UTF-8
    private val huge: String = "巨".repeat(1_000_000)

    @Before
    fun setUp() {
        ctx.deleteDatabase(name)
        helper = Db(ctx, name)
        prev = Repo.swapHelperForTest(helper)
        file = File(ctx.cacheDir, "session-io-wide.json")
    }

    @After
    fun tearDown() {
        Repo.swapHelperForTest(prev)
        helper?.close()
        ctx.deleteDatabase(name)
        file.delete()
    }

    // Build the smallest export file that still carries one huge message
    private fun writeFile() {
        val msgs = JSONArray().put(JSONObject().put("role", "user").put("content", huge))
        val sessions = JSONArray().put(
            JSONObject()
                .put("title", "导入的大消息")
                .put("category", "默认")
                .put("messages", msgs),
        )
        file.writeText(JSONObject().put("v", 1).put("sessions", sessions).toString())
    }

    // The import must succeed and report the one message it wrote
    @Test
    fun importHandlesHugeBody() {
        writeFile()
        val msg = SessionIo.import(file)
        assertTrue(msg.startsWith("已导入 1 个会话、1 条消息"))
    }

    // The imported row is clamped on write, so reading it back never touches the window limit
    @Test
    fun importedHugeBodyIsClampedOnWrite() {
        writeFile()
        SessionIo.import(file)
        val sid = Repo.sessions().firstOrNull { it.title.startsWith("导入的大消息") }?.id
        assertTrue(sid != null)
        val rows = Repo.messages(sid!!)
        assertEquals(1, rows.size)
        assertTrue(rows[0].content.length < 200_000)
        assertTrue(rows[0].content.endsWith("…已截断"))
    }
}
