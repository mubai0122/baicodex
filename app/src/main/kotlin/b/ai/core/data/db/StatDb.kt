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

package b.ai.core.data.db

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/**
 * Usage ledger kept in its own database so the statistics screen never competes with the
 * conversation database for locks.
 *
 * Schema versions:
 *  - v1: at / provider / model / session_id / prompt / cached / completion
 *  - v2: adds latency and health columns (ms / first_ms / ok / code / retry / src) so the
 *        dashboard can show latency, error rate, retries and the feature that spent the tokens
 */
class StatDb(c: Context, name: String = "bai_stat.db") : SQLiteOpenHelper(c.applicationContext, name, null, 2) {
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
                "retry INTEGER NOT NULL DEFAULT 0,src TEXT NOT NULL DEFAULT '')"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_usage_at ON usage(at)")
        db.execSQL("CREATE TABLE IF NOT EXISTS flag(k TEXT PRIMARY KEY,v TEXT)")
    } //建账本

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // v2 adds the latency and health columns; old rows keep the defaults (ok=1, others 0)
        if (oldVersion < 2) {
            addCol(db, "ms", "INTEGER NOT NULL DEFAULT 0")
            addCol(db, "first_ms", "INTEGER NOT NULL DEFAULT 0")
            addCol(db, "ok", "INTEGER NOT NULL DEFAULT 1")
            addCol(db, "code", "INTEGER NOT NULL DEFAULT 0")
            addCol(db, "retry", "INTEGER NOT NULL DEFAULT 0")
            addCol(db, "src", "TEXT NOT NULL DEFAULT ''")
        }
    } //版本迁移

    // Add one column unless a previous interrupted upgrade already created it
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
        }.getOrDefault(false)
        if (!has) runCatching { db.execSQL("ALTER TABLE usage ADD COLUMN $name $decl") }
    } //加列

    /** 老账搬家：主库里那张 usage 表整表搬到统计库，条数对上才删老表，搬不动就两边都留着 */
    fun adopt(main: SQLiteDatabase): Int {
        val w = writableDatabase
        //搬过就不再搬：上次失败留下的老表也不再重复插，避免账本翻倍
        if (flag(w, "adopted") != null) return 0
        if (!hasTable(main, "usage")) {
            setFlag(w, "adopted", "empty")
            return 0
        }
        val rows = ArrayList<Array<Any>>()
        runCatching {
            main.rawQuery("SELECT at,provider,model,session_id,prompt,cached,completion FROM usage", null).use { c ->
                while (c.moveToNext()) {
                    rows.add(
                        arrayOf(
                            c.getLong(0), c.getString(1) ?: "", c.getString(2) ?: "", c.getString(3) ?: "",
                            c.getLong(4), c.getLong(5), c.getLong(6)
                        )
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
                    it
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
    } //老账搬家

    private fun hasTable(db: SQLiteDatabase, name: String): Boolean = runCatching {
        db.rawQuery("SELECT name FROM sqlite_master WHERE type='table' AND name=?", arrayOf(name)).use { it.moveToFirst() }
    }.getOrDefault(false) //查表在不在

    private fun count(db: SQLiteDatabase): Long = runCatching {
        db.rawQuery("SELECT COUNT(*) FROM usage", null).use { if (it.moveToFirst()) it.getLong(0) else 0L }
    }.getOrDefault(0L) //账本条数

    private fun flag(db: SQLiteDatabase, k: String): String? = runCatching {
        db.rawQuery("SELECT v FROM flag WHERE k=?", arrayOf(k)).use { if (it.moveToFirst()) it.getString(0) else null }
    }.getOrNull() //读标记

    private fun setFlag(db: SQLiteDatabase, k: String, v: String) {
        runCatching { db.execSQL("INSERT OR REPLACE INTO flag(k,v) VALUES(?,?)", arrayOf<Any>(k, v)) }
    } //写标记
} //用量账本独立库