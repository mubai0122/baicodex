/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:06
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.core.data.db.stat

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class StatDb(c: Context, name: String = "bai_stat.db") :
    SQLiteOpenHelper(c.applicationContext, name, null, 3) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS usage(" +
                "_id INTEGER PRIMARY KEY AUTOINCREMENT,at INTEGER NOT NULL," +
                "provider TEXT NOT NULL DEFAULT '',model TEXT NOT NULL DEFAULT ''," +
                "session_id TEXT NOT NULL DEFAULT ''," +
                "prompt INTEGER NOT NULL DEFAULT 0,cached INTEGER NOT NULL DEFAULT 0," +
                "completion INTEGER NOT NULL DEFAULT 0," +
                "ms INTEGER NOT NULL DEFAULT 0,first_ms INTEGER NOT NULL DEFAULT 0," +
                "ok INTEGER NOT NULL DEFAULT 1,code INTEGER NOT NULL DEFAULT 0," +
                "retry INTEGER NOT NULL DEFAULT 0,src TEXT NOT NULL DEFAULT ''," +
                "cache_write INTEGER NOT NULL DEFAULT 0)",
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_usage_at ON usage(at)")
        db.execSQL("CREATE TABLE IF NOT EXISTS flag(k TEXT PRIMARY KEY,v TEXT)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            addCol(db, "ms", "INTEGER NOT NULL DEFAULT 0")
            addCol(db, "first_ms", "INTEGER NOT NULL DEFAULT 0")
            addCol(db, "ok", "INTEGER NOT NULL DEFAULT 1")
            addCol(db, "code", "INTEGER NOT NULL DEFAULT 0")
            addCol(db, "retry", "INTEGER NOT NULL DEFAULT 0")
            addCol(db, "src", "TEXT NOT NULL DEFAULT ''")
        }
        // v3: prompt cache write tokens reported by providers such as Anthropic
        if (oldVersion < 3) {
            addCol(db, "cache_write", "INTEGER NOT NULL DEFAULT 0")
        }
    }

    private fun addCol(db: SQLiteDatabase, name: String, decl: String) {
        val has = runCatching {
            db.rawQuery("PRAGMA table_info(usage)", null).use { c ->
                var found = false
                while (c.moveToNext()) {
                    if (c.getString(1) == name) {
                        found = true
                        break
                    }
                }
                found
            }
        }
            .getOrDefault(false)
        if (!has) runCatching { db.execSQL("ALTER TABLE usage ADD COLUMN $name $decl") }
    }

    fun adopt(main: SQLiteDatabase): Int {
        val w = writableDatabase
        if (flag(w, "adopted") != null) return 0
        if (!hasTable(main, "usage")) {
            setFlag(w, "adopted", "empty")
            return 0
        }
        val rows = ArrayList<Array<Any>>()
        runCatching {
            main
                .rawQuery(
                    "SELECT at,provider,model,session_id,prompt,cached,completion FROM usage",
                    null,
                )
                .use { c ->
                    while (c.moveToNext()) {
                        rows.add(
                            arrayOf(
                                c.getLong(0),
                                c.getString(1) ?: "",
                                c.getString(2) ?: "",
                                c.getString(3) ?: "",
                                c.getLong(4),
                                c.getLong(5),
                                c.getLong(6),
                            ),
                        )
                    }
                }
        }
        val before = count(w)
        runCatching {
            w.beginTransaction()
            rows.forEach {
                w.execSQL(
                    "INSERT INTO usage(at,provider,model,session_id,prompt,cached,completion) VALUES(?,?,?,?,?,?,?)",
                    it,
                )
            }
            w.setTransactionSuccessful()
        }
        runCatching { w.endTransaction() }
        val moved = count(w) - before
        if (moved == rows.size.toLong()) {
            runCatching { main.execSQL("DROP TABLE usage") }
            setFlag(w, "adopted", rows.size.toString())
        } else {
            setFlag(w, "adopted", "mismatch:$moved/${rows.size}")
        }
        return moved.toInt()
    }

    private fun hasTable(db: SQLiteDatabase, name: String): Boolean = runCatching {
        db.rawQuery("SELECT name FROM sqlite_master WHERE type='table' AND name=?", arrayOf(name))
            .use { it.moveToFirst() }
    }
        .getOrDefault(false)

    private fun count(db: SQLiteDatabase): Long = runCatching {
        db.rawQuery("SELECT COUNT(*) FROM usage", null).use {
            if (it.moveToFirst()) it.getLong(0) else 0L
        }
    }
        .getOrDefault(0L)

    private fun flag(db: SQLiteDatabase, k: String): String? = runCatching {
        db.rawQuery("SELECT v FROM flag WHERE k=?", arrayOf(k)).use {
            if (it.moveToFirst()) it.getString(0) else null
        }
    }
        .getOrNull()

    private fun setFlag(db: SQLiteDatabase, k: String, v: String) {
        runCatching {
            db.execSQL("INSERT OR REPLACE INTO flag(k,v) VALUES(?,?)", arrayOf<Any>(k, v))
        }
    }
}