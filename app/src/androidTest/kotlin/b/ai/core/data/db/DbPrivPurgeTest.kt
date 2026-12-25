/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-23 08:15:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Instrumented tests for the temporary private chat purge.
 *
 * The purge runs once per app start and must remove temp sessions together with their messages
 * while leaving normal and vault chats, and the messages that belong to them, untouched.
 */

package b.ai.core.data.db

import android.content.ContentValues
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DbPrivPurgeTest {
    private val ctx: Context = ApplicationProvider.getApplicationContext()
    private val name = "test_priv_purge.db"

    @Before
    fun setUp() {
        ctx.deleteDatabase(name)
    }

    @After
    fun tearDown() {
        ctx.deleteDatabase(name)
    }

    // Insert one session row tagged with the given privacy value, empty means a normal chat
    private fun seedSession(db: android.database.sqlite.SQLiteDatabase, id: String, priv: String) {
        db.insert(
            "session",
            null,
            ContentValues().apply {
                put("id", id)
                put("title", id)
                put("category", "默认")
                put("priv", priv.ifEmpty { null })
                put("created_at", 1L)
                put("updated_at", 1L)
            },
        )
    }

    // Insert one message row so the purge can be checked for orphaned children too
    private fun seedMessage(db: android.database.sqlite.SQLiteDatabase, sessionId: String) {
        db.insert(
            "message",
            null,
            ContentValues().apply {
                put("session_id", sessionId)
                put("role", "user")
                put("content", "hello")
                put("created_at", 1L)
            },
        )
    }

    private fun count(db: android.database.sqlite.SQLiteDatabase, sql: String): Int =
        db.rawQuery(sql, null).use { c -> if (c.moveToFirst()) c.getInt(0) else 0 }

    // Temp rows and their messages go, normal and vault rows stay
    @Test
    fun purgeDropsTempOnly() {
        Db(ctx, name).use { helper ->
            val db = helper.writableDatabase
            seedSession(db, "n1", "")
            seedSession(db, "t1", "temp")
            seedSession(db, "v1", "vault")
            listOf("n1", "t1", "v1").forEach { seedMessage(db, it) }

            helper.purgeTemporary(db)

            assertEquals(0, count(db, "SELECT COUNT(*) FROM session WHERE priv='temp'"))
            assertEquals(1, count(db, "SELECT COUNT(*) FROM session WHERE id='n1'"))
            assertEquals(1, count(db, "SELECT COUNT(*) FROM session WHERE id='v1'"))
            assertEquals(1, count(db, "SELECT COUNT(*) FROM message WHERE session_id='n1'"))
            assertEquals(1, count(db, "SELECT COUNT(*) FROM message WHERE session_id='v1'"))
        }
    }

    // No message of a purged session may survive as an orphan
    @Test
    fun purgeLeavesNoOrphanMessages() {
        Db(ctx, name).use { helper ->
            val db = helper.writableDatabase
            seedSession(db, "t1", "temp")
            seedMessage(db, "t1")
            seedMessage(db, "t1")

            helper.purgeTemporary(db)

            assertEquals(0, count(db, "SELECT COUNT(*) FROM message WHERE session_id='t1'"))
            assertEquals(0, count(db, "SELECT COUNT(*) FROM session"))
        }
    }

    // Running the purge on an empty database must not throw
    @Test
    fun purgeOnEmptyDatabaseIsSafe() {
        Db(ctx, name).use { helper ->
            val db = helper.writableDatabase
            helper.purgeTemporary(db)
            assertTrue(db.isOpen)
        }
    }

    // A temp row written through the normal insert path is what the purge looks for
    @Test
    fun tempRowIsDetectedByItsTag() {
        Db(ctx, name).use { helper ->
            val db = helper.writableDatabase
            seedSession(db, "t1", "temp")
            val tagged =
                db.rawQuery("SELECT priv FROM session WHERE id='t1'", null).use { c ->
                    if (c.moveToFirst()) c.getString(0) else null
                }
            assertEquals("temp", tagged)
        }
    }
} //temporary private chat purge tests