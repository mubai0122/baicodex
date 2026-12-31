/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-22 01:30:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

// Instrumented tests for the v1 to v2 upgrade of the usage ledger schema.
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
import b.ai.core.data.db.stat.StatDb

/** Verifies the migration adds the health columns and keeps old rows readable. */
@RunWith(AndroidJUnit4::class)
class StatDbUpgradeTest {
    private val ctx: Context = ApplicationProvider.getApplicationContext()
    private val name = "test_stat_upgrade.db"

    @Before
    fun setUp() {
        ctx.deleteDatabase(name)
    }

    @After
    fun tearDown() {
        ctx.deleteDatabase(name)
    }

    // Create a v1 ledger with one legacy row, then reopen it through StatDb to trigger onUpgrade
    @Test
    fun upgradeAddsHealthColumnsAndKeepsLegacyRows() {
        val file = ctx.getDatabasePath(name)
        file.parentFile?.mkdirs()
        SQLiteDatabase.openOrCreateDatabase(file, null).use { db ->
            db.execSQL(
                "CREATE TABLE usage(" +
                    "_id INTEGER PRIMARY KEY AUTOINCREMENT,at INTEGER NOT NULL," +
                    "provider TEXT NOT NULL DEFAULT '',model TEXT NOT NULL DEFAULT ''," +
                    "session_id TEXT NOT NULL DEFAULT ''," +
                    "prompt INTEGER NOT NULL DEFAULT 0,cached INTEGER NOT NULL DEFAULT 0," +
                    "completion INTEGER NOT NULL DEFAULT 0)"
            )
            db.execSQL(
                "INSERT INTO usage(at,provider,model,session_id,prompt,cached,completion) " +
                    "VALUES(1700000000000,'p','m','s',100,20,30)"
            )
            db.version = 1
        }

        StatDb(ctx, name).use { helper ->
            val db = helper.writableDatabase
            // Every new column exists after the upgrade
            val cols = HashSet<String>()
            db.rawQuery("PRAGMA table_info(usage)", null).use { c ->
                while (c.moveToNext()) cols.add(c.getString(1))
            }
            listOf("ms", "first_ms", "ok", "code", "retry", "src").forEach {
                assertTrue("missing column $it", it in cols)
            }
            // The legacy row keeps its tokens and is treated as a successful request
            db.rawQuery("SELECT prompt,cached,completion,ok,ms,src FROM usage", null).use { c ->
                assertTrue(c.moveToFirst())
                assertEquals(100, c.getInt(0))
                assertEquals(20, c.getInt(1))
                assertEquals(30, c.getInt(2))
                assertEquals(1, c.getInt(3))
                assertEquals(0, c.getInt(4))
                assertEquals("", c.getString(5))
            }
            // A failed attempt with zero tokens can be written and read back
            db.insert("usage", null, ContentValues().apply {
                put("at", 1700000001000L)
                put("provider", "p")
                put("model", "m")
                put("session_id", "s")
                put("prompt", 0)
                put("cached", 0)
                put("completion", 0)
                put("ms", 800L)
                put("ok", 0)
                put("code", 429)
                put("retry", 1)
                put("src", "chat")
            })
            db.rawQuery("SELECT COUNT(*) FROM usage WHERE ok=0 AND code=429 AND retry=1", null).use { c ->
                assertTrue(c.moveToFirst())
                assertEquals(1, c.getInt(0))
            }
        }
    }
}
