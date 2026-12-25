/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-23 02:40:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Verifies the v19 to v20 upgrade adds the per session quick permission column and
 * keeps legacy session rows readable with an empty value, which means follow.
 */

package b.ai.core.data.db

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DbSessionPermUpgradeTest {
    private val ctx: Context = ApplicationProvider.getApplicationContext()
    private val name = "test_session_perm.db"

    @Before
    fun setUp() {
        ctx.deleteDatabase(name)
    }

    @After
    fun tearDown() {
        ctx.deleteDatabase(name)
    }

    // Build a v19 session table without perm_quick, then reopen through Db to trigger onUpgrade
    @Test
    fun upgradeAddsPermQuickColumn() {
        val file = ctx.getDatabasePath(name)
        file.parentFile?.mkdirs()
        SQLiteDatabase.openOrCreateDatabase(file, null).use { db ->
            db.execSQL(
                "CREATE TABLE session(" +
                    "id TEXT PRIMARY KEY,title TEXT NOT NULL,category TEXT NOT NULL DEFAULT '',descr TEXT," +
                    "pinned INTEGER NOT NULL DEFAULT 0," +
                    "persona TEXT,workspace TEXT,profile TEXT,head_id INTEGER," +
                    "mode TEXT," +
                    "created_at INTEGER NOT NULL,updated_at INTEGER NOT NULL)"
            )
            db.execSQL(
                "INSERT INTO session(id,title,category,mode,created_at,updated_at) " +
                    "VALUES('s1','legacy','默认','plan',1,1)"
            )
            db.version = 19
        }

        Db(ctx, name).use { helper ->
            val db = helper.writableDatabase
            val cols = HashSet<String>()
            db.rawQuery("PRAGMA table_info(session)", null).use { c ->
                while (c.moveToNext()) cols.add(c.getString(1))
            }
            assertTrue("missing column perm_quick", "perm_quick" in cols)
            // The legacy row survives and reports an empty quick mode, which the caller reads as follow
            db.rawQuery("SELECT title,mode,perm_quick FROM session WHERE id='s1'", null).use { c ->
                assertTrue(c.moveToFirst())
                assertEquals("legacy", c.getString(0))
                assertEquals("plan", c.getString(1))
                assertEquals(null, c.getString(2))
            }
        }
    }

    // Writing the quick mode for one row must not touch any other row
    @Test
    fun permQuickWriteIsPerRow() {
        Db(ctx, name).use { helper ->
            val db = helper.writableDatabase
            listOf("a", "b").forEach { id ->
                db.insert("session", null, ContentValues().apply {
                    put("id", id)
                    put("title", id)
                    put("category", "默认")
                    put("created_at", 1L)
                    put("updated_at", 1L)
                })
            }
            db.update(
                "session",
                ContentValues().apply { put("perm_quick", "open") },
                "id=?", arrayOf("a")
            )
            db.rawQuery("SELECT id,IFNULL(perm_quick,'') FROM session ORDER BY id", null).use { c ->
                assertTrue(c.moveToFirst())
                assertEquals("a", c.getString(0))
                assertEquals("open", c.getString(1))
                assertTrue(c.moveToNext())
                assertEquals("b", c.getString(0))
                assertEquals("", c.getString(1))
            }
        }
    }
} //session quick permission upgrade tests
