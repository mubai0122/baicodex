/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:05
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.core.data.db

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class Db(c: Context, name: String = "bai.db") :
    SQLiteOpenHelper(c.applicationContext, name, null, 21) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS session(" +
                "id TEXT PRIMARY KEY,title TEXT NOT NULL,category TEXT NOT NULL DEFAULT '',descr TEXT," +
                "pinned INTEGER NOT NULL DEFAULT 0," +
                "persona TEXT,workspace TEXT,profile TEXT,head_id INTEGER," +
                "mode TEXT," +
                "perm_quick TEXT," +
                "archived INTEGER NOT NULL DEFAULT 0," +
                "locked INTEGER NOT NULL DEFAULT 0," +
                "lock_hash TEXT," +
                "lock_policy INTEGER NOT NULL DEFAULT 0," +
                "priv TEXT," +
                "created_at INTEGER NOT NULL,updated_at INTEGER NOT NULL)",
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS message(" +
                "_id INTEGER PRIMARY KEY AUTOINCREMENT,session_id TEXT NOT NULL," +
                "role TEXT NOT NULL,content TEXT NOT NULL DEFAULT '',reasoning TEXT," +
                "tool_calls TEXT," +
                "tool_call_id TEXT,tool_name TEXT,error INTEGER NOT NULL DEFAULT 0," +
                "images TEXT,meta TEXT,parent_id INTEGER," +
                "starred INTEGER NOT NULL DEFAULT 0,files TEXT," +
                "tool_ms INTEGER NOT NULL DEFAULT 0," +
                "err_kind TEXT,truncated INTEGER NOT NULL DEFAULT 0," +
                "suggests TEXT," +
                "created_at INTEGER NOT NULL)",
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_msg_session ON message(session_id,_id)")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_msg_parent ON message(session_id,parent_id)")
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS memory(" +
                "_id INTEGER PRIMARY KEY AUTOINCREMENT,text TEXT NOT NULL," +
                "session_id TEXT,created_at INTEGER NOT NULL)",
        )
        createUsage(db)
    }

    private fun createUsage(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS usage(" +
                "_id INTEGER PRIMARY KEY AUTOINCREMENT,at INTEGER NOT NULL," +
                "provider TEXT NOT NULL DEFAULT '',model TEXT NOT NULL DEFAULT ''," +
                "session_id TEXT NOT NULL DEFAULT ''," +
                "prompt INTEGER NOT NULL DEFAULT 0,cached INTEGER NOT NULL DEFAULT 0," +
                "completion INTEGER NOT NULL DEFAULT 0)",
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_usage_at ON usage(at)")
    }

    private fun backfillUsage(db: SQLiteDatabase) {
        val rows = ArrayList<RawMeta>()
        db.rawQuery(
                "SELECT created_at,session_id,meta FROM message WHERE meta IS NOT NULL AND meta!=''",
                null,
            )
            .use { c ->
                while (c.moveToNext()) {
                    rows.add(RawMeta(c.getLong(0), c.getString(1) ?: "", c.getString(2) ?: ""))
                }
            }
        rows.forEach { r ->
            val o = runCatching { org.json.JSONObject(r.meta) }.getOrNull() ?: return@forEach
            val p = o.optInt("promptTokens", 0)
            val cp = o.optInt("completionTokens", 0)
            if (p + cp <= 0) return@forEach
            db.execSQL(
                "INSERT INTO usage(at,provider,model,session_id,prompt,cached,completion) VALUES(?,?,?,?,?,?,?)",
                arrayOf<Any>(
                    r.at,
                    o.optString("provider"),
                    o.optString("model"),
                    r.sid,
                    p,
                    o.optInt("cachedTokens", 0).coerceIn(0, p),
                    cp,
                ),
            )
        }
    }

    private class RawMeta(val at: Long, val sid: String, val meta: String)

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            runCatching { db.execSQL("ALTER TABLE message ADD COLUMN reasoning TEXT") }
        }
        if (oldVersion < 3) {
            runCatching { db.execSQL("ALTER TABLE message ADD COLUMN images TEXT") }
        }
        if (oldVersion < 4) {
            runCatching { db.execSQL("ALTER TABLE message ADD COLUMN meta TEXT") }
        }
        if (oldVersion < 5) {
            runCatching { db.execSQL("ALTER TABLE session ADD COLUMN descr TEXT") }
        }
        if (oldVersion < 6) {
            runCatching {
                db.execSQL("ALTER TABLE session ADD COLUMN pinned INTEGER NOT NULL DEFAULT 0")
            }
        }
        if (oldVersion < 7) {
            runCatching { db.execSQL("ALTER TABLE session ADD COLUMN persona TEXT") }
            runCatching { db.execSQL("ALTER TABLE session ADD COLUMN workspace TEXT") }
        }
        if (oldVersion < 8) {
            runCatching { createUsage(db) }
            runCatching { backfillUsage(db) }
        }
        if (oldVersion < 9) {
            runCatching {
                db.execSQL("ALTER TABLE message ADD COLUMN starred INTEGER NOT NULL DEFAULT 0")
            }
        }
        if (oldVersion < 10) {
            runCatching { sanitizeUsage(db) }
        }
        if (oldVersion < 11) {
            runCatching { db.execSQL("ALTER TABLE message ADD COLUMN parent_id INTEGER") }
            runCatching { db.execSQL("ALTER TABLE session ADD COLUMN head_id INTEGER") }
            runCatching {
                db.execSQL(
                    "UPDATE message SET parent_id=IFNULL((" +
                        "SELECT MAX(p._id) FROM message p " +
                        "WHERE p.session_id=message.session_id AND p._id<message._id),0)",
                )
            }
            runCatching {
                db.execSQL(
                    "UPDATE session SET head_id=(SELECT MAX(_id) FROM message WHERE session_id=session.id)",
                )
            }
            runCatching {
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS idx_msg_parent ON message(session_id,parent_id)",
                )
            }
        }
        if (oldVersion < 12) {
            runCatching {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS memory(" +
                        "_id INTEGER PRIMARY KEY AUTOINCREMENT,text TEXT NOT NULL," +
                        "session_id TEXT,created_at INTEGER NOT NULL)",
                )
            }
        }
        if (oldVersion < 13) {
            runCatching { db.execSQL("ALTER TABLE message ADD COLUMN files TEXT") }
        }
        if (oldVersion < 14) {
            runCatching {
                db.execSQL("ALTER TABLE message ADD COLUMN tool_ms INTEGER NOT NULL DEFAULT 0")
            }
        }
        if (oldVersion < 15) {
            runCatching { db.execSQL("ALTER TABLE message ADD COLUMN err_kind TEXT") }
        }
        if (oldVersion < 16) {
            runCatching { db.execSQL("ALTER TABLE session ADD COLUMN profile TEXT") }
        }
        if (oldVersion < 17) {
            runCatching { db.execSQL("ALTER TABLE session ADD COLUMN mode TEXT") }
        }
        if (oldVersion < 18) {
            runCatching {
                db.execSQL("ALTER TABLE message ADD COLUMN truncated INTEGER NOT NULL DEFAULT 0")
            }
        }
        if (oldVersion < 19) {
            runCatching { db.execSQL("ALTER TABLE message ADD COLUMN suggests TEXT") }
        }
        if (oldVersion < 20) {
            runCatching { db.execSQL("ALTER TABLE session ADD COLUMN perm_quick TEXT") }
        }
        if (oldVersion < 21) {
            runCatching {
                db.execSQL("ALTER TABLE session ADD COLUMN archived INTEGER NOT NULL DEFAULT 0")
            }
            runCatching {
                db.execSQL("ALTER TABLE session ADD COLUMN locked INTEGER NOT NULL DEFAULT 0")
            }
            runCatching { db.execSQL("ALTER TABLE session ADD COLUMN lock_hash TEXT") }
            runCatching {
                db.execSQL("ALTER TABLE session ADD COLUMN lock_policy INTEGER NOT NULL DEFAULT 0")
            }
            runCatching { db.execSQL("ALTER TABLE session ADD COLUMN priv TEXT") }
        }
    }

    fun purgeTemporary(db: SQLiteDatabase) {
        runCatching {
            db.execSQL(
                "DELETE FROM message WHERE session_id IN (SELECT id FROM session WHERE priv='temp')",
            )
            db.execSQL("DELETE FROM session WHERE priv='temp'")
        }
    }

    private fun sanitizeUsage(db: SQLiteDatabase) {
        val now = System.currentTimeMillis()
        db.execSQL("DELETE FROM usage WHERE session_id NOT LIKE '%-%-%-%-%'")
        db.execSQL("DELETE FROM usage WHERE at <= 0 OR at > ?", arrayOf<Any>(now + 86_400_000L))
        db.execSQL(
            "DELETE FROM usage WHERE prompt < 0 OR completion < 0 OR prompt + completion <= 0",
        )
        db.execSQL("DELETE FROM usage WHERE prompt > 5000000 OR completion > 5000000")
        db.execSQL("UPDATE usage SET cached = MAX(0, MIN(cached, prompt))")
    }
}
