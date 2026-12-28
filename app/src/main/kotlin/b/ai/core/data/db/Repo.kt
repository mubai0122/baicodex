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

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import b.ai.agent.memory.MemRow
import b.ai.core.cfg.io.Paths
import b.ai.core.data.io.Backup
import b.ai.core.data.usage.RawDay
import b.ai.core.data.usage.RawDayModel
import b.ai.core.data.usage.RawGroup
import b.ai.core.data.usage.RawHour
import b.ai.core.misc.time.Dates
import b.ai.core.model.chat.ChatMsg
import b.ai.core.model.chat.MsgMeta
import b.ai.core.model.chat.PrivMode
import b.ai.core.model.chat.SessionRow
import b.ai.core.model.chat.StarHit
import b.ai.core.model.chat.ToolCall
import b.ai.native.security.Vault
import b.ai.net.api.llm.text
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import org.json.JSONArray
import org.json.JSONObject

object Repo {
    private var helper: Db? = null
    private var statHelper: StatDb? = null
    private val UUID_RE =
        Regex("^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$")

    // Never-saved private chats: rows and messages that exist only while the process lives
    private val memRows = LinkedHashMap<String, SessionRow>()
    private val memMsgs = HashMap<String, MutableList<ChatMsg>>()

    /** True when the id belongs to a never-saved private chat held in memory */
    fun isMemorySession(sessionId: String): Boolean = memMsgs.containsKey(sessionId)

    fun init(c: Context) {
        if (helper == null) helper = Db(c)
        if (statHelper == null) statHelper = StatDb(c)
    }

    // Test seam: point the repository at a throwaway helper and hand back the previous one
    internal fun swapHelperForTest(h: Db?): Db? {
        val prev = helper
        helper = h
        return prev
    }

    fun adoptUsage() {
        val h = statHelper ?: return
        runCatching { h.adopt(w()) }
    }

    private fun w() = helper!!.writableDatabase

    private fun r() = helper!!.readableDatabase

    private fun sw() = statHelper!!.writableDatabase

    private fun sr() = statHelper!!.readableDatabase

    fun checkpoint() {
        runCatching { w().rawQuery("PRAGMA wal_checkpoint(FULL)", null).use { it.moveToFirst() } }
        runCatching { sw().rawQuery("PRAGMA wal_checkpoint(FULL)", null).use { it.moveToFirst() } }
    }

    fun backupAll(ctx: Context): String? = runCatching {
        checkpoint()
        val dir = File(Paths.ensure(), "backup").also { runCatching { it.mkdirs() } }
        val stamp = Dates.of("yyyyMMdd-HHmmss", java.util.Locale.US).format(java.util.Date())
        val f = File(dir, "premigrate-$stamp" + b.ai.core.data.io.BackupCrypt.EXT)
        FileOutputStream(f).use { out -> if (Backup.export(ctx, out)) f.absolutePath else null }
    }
        .getOrNull()

    fun newSession(title: String = "", category: String = "默认"): SessionRow {
        val id = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        w().insert(
            "session",
            null,
            ContentValues().apply {
                put("id", id)
                put("title", title)
                put("category", category)
                put("descr", "")
                put("created_at", now)
                put("updated_at", now)
            },
        )
        return SessionRow(id, title, category)
    }

    /**
     * Start a private chat. [PrivMode.MEM] keeps the row in memory only, [PrivMode.TEMP] and
     * [PrivMode.VAULT] insert a row tagged with the mode, so the temporary one gets wiped on the
     * next start and the vault one waits behind its password.
     */
    fun newPrivateSession(mode: PrivMode): SessionRow {
        if (mode == PrivMode.MEM) {
            val id = "mem-" + UUID.randomUUID().toString()
            val row = SessionRow(id, "", "", priv = PrivMode.MEM.id)
            memRows[id] = row
            memMsgs[id] = ArrayList()
            return row
        }
        val id = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        w().insert(
            "session",
            null,
            ContentValues().apply {
                put("id", id)
                put("title", "")
                put("category", "")
                put("descr", "")
                put("priv", mode.id)
                put("created_at", now)
                put("updated_at", now)
            },
        )
        return SessionRow(id, "", "", priv = mode.id)
    }

    /** Privacy mode of a session; a never-saved row reports memory mode */
    fun privOf(sessionId: String): PrivMode {
        if (isMemorySession(sessionId)) return PrivMode.MEM
        return PrivMode.of(
            runCatching {
                    r().query(
                            "session",
                            arrayOf("priv"),
                            "id=?",
                            arrayOf(sessionId),
                            null,
                            null,
                            null,
                            "1",
                        )
                        .use { c -> if (c.moveToFirst()) c.getString(0) else null }
                }
                .getOrNull(),
        )
    }

    /** Rewrite the privacy mode of a stored session; memory rows ignore the write */
    fun setPriv(sessionId: String, mode: PrivMode) {
        if (isMemorySession(sessionId)) return
        w().update(
            "session",
            ContentValues().apply { put("priv", mode.id.ifEmpty { null }) },
            "id=?",
            arrayOf(sessionId),
        )
    }

    /** Wipe every temporary private chat plus its messages; called once per app start */
    fun purgeTemporary() {
        val h = helper ?: return
        runCatching { h.purgeTemporary(w()) }
    }

    fun blankSession(): SessionRow? {
        r().query(
                "session",
                arrayOf(
                    "id",
                    "title",
                    "category",
                    "descr",
                    "persona",
                    "workspace",
                    "profile",
                    "mode",
                    "perm_quick",
                    "archived",
                    "locked",
                    "lock_policy",
                    "priv",
                ),
                "NOT EXISTS(SELECT 1 FROM message x WHERE x.session_id=session.id AND x.role='user')" +
                    " AND IFNULL(priv,'')=''" +
                    " AND IFNULL(archived,0)=0",
                null,
                null,
                null,
                "updated_at DESC",
                "1",
            )
            .use { c ->
                if (c.moveToFirst()) {
                    return SessionRow(
                        c.getString(0),
                        c.getString(1),
                        c.getString(2),
                        descr = c.getString(3) ?: "",
                        persona = c.getString(4) ?: "",
                        workspace = c.getString(5) ?: "",
                        profile = c.getString(6) ?: "",
                        mode = c.getString(7) ?: "",
                        permQuick = c.getString(8) ?: "",
                        archived = c.getInt(9) == 1,
                        locked = c.getInt(10) == 1,
                        lockPolicy = c.getInt(11),
                        priv = c.getString(12) ?: "",
                    )
                }
            }
        return null
    }

    fun latestSession(): SessionRow? {
        r().query(
                "session",
                arrayOf(
                    "id",
                    "title",
                    "category",
                    "descr",
                    "persona",
                    "workspace",
                    "profile",
                    "mode",
                    "perm_quick",
                    "archived",
                    "locked",
                    "lock_policy",
                    "priv",
                ),
                "IFNULL(priv,'')='' AND IFNULL(archived,0)=0",
                null,
                null,
                null,
                "updated_at DESC",
                "1",
            )
            .use { c ->
                if (c.moveToFirst()) {
                    return SessionRow(
                        c.getString(0),
                        c.getString(1),
                        c.getString(2),
                        descr = c.getString(3) ?: "",
                        persona = c.getString(4) ?: "",
                        workspace = c.getString(5) ?: "",
                        profile = c.getString(6) ?: "",
                        mode = c.getString(7) ?: "",
                        permQuick = c.getString(8) ?: "",
                        archived = c.getInt(9) == 1,
                        locked = c.getInt(10) == 1,
                        lockPolicy = c.getInt(11),
                        priv = c.getString(12) ?: "",
                    )
                }
            }
        return null
    }

    fun session(id: String): SessionRow? {
        memRows[id]?.let { return it }
        r().query(
                "session",
                arrayOf(
                    "id",
                    "title",
                    "category",
                    "descr",
                    "persona",
                    "workspace",
                    "profile",
                    "mode",
                    "perm_quick",
                    "archived",
                    "locked",
                    "lock_policy",
                    "priv",
                ),
                "id=?",
                arrayOf(id),
                null,
                null,
                null,
                "1",
            )
            .use { c ->
                if (c.moveToFirst()) {
                    return SessionRow(
                        c.getString(0),
                        c.getString(1),
                        c.getString(2),
                        descr = c.getString(3) ?: "",
                        persona = c.getString(4) ?: "",
                        workspace = c.getString(5) ?: "",
                        profile = c.getString(6) ?: "",
                        mode = c.getString(7) ?: "",
                        permQuick = c.getString(8) ?: "",
                        archived = c.getInt(9) == 1,
                        locked = c.getInt(10) == 1,
                        lockPolicy = c.getInt(11),
                        priv = c.getString(12) ?: "",
                    )
                }
            }
        return null
    }

    fun setPersona(sessionId: String, personaId: String) {
        w().update(
            "session",
            ContentValues().apply { put("persona", personaId) },
            "id=?",
            arrayOf(sessionId),
        )
    }

    fun setWorkspace(sessionId: String, path: String) {
        w().update(
            "session",
            ContentValues().apply { put("workspace", path) },
            "id=?",
            arrayOf(sessionId),
        )
    }

    fun setMode(sessionId: String, mode: String) {
        w().update(
            "session",
            ContentValues().apply { put("mode", mode) },
            "id=?",
            arrayOf(sessionId),
        )
    }

    fun setPermQuick(sessionId: String, mode: String) {
        w().update(
            "session",
            ContentValues().apply { put("perm_quick", mode) },
            "id=?",
            arrayOf(sessionId),
        )
    }

    fun setProfile(sessionId: String, profileId: String) {
        w().update(
            "session",
            ContentValues().apply { put("profile", profileId) },
            "id=?",
            arrayOf(sessionId),
        )
    }

    fun remapWorkspace(old: String, new: String): Int {
        val v = ContentValues().apply { put("workspace", new) }
        return runCatching {
                w().update("session", v, "workspace=?", arrayOf(old))
            }
            .getOrDefault(0)
    }

    fun workspaceBindings(): Map<String, List<String>> {
        val out = LinkedHashMap<String, MutableList<String>>()
        r().query(
                "session",
                arrayOf("title", "workspace"),
                null,
                null,
                null,
                null,
                "updated_at DESC",
            )
            .use { c ->
                while (c.moveToNext()) {
                    val w = (c.getString(1) ?: "").trim().trimEnd('/')
                    if (w.isEmpty()) continue
                    out.getOrPut(w) { mutableListOf() }.add(c.getString(0) ?: "未命名会话")
                }
            }
        return out
    }

    fun touch(sessionId: String, title: String? = null) {
        val v = ContentValues().apply { put("updated_at", System.currentTimeMillis()) }
        if (title != null) v.put("title", title)
        w().update("session", v, "id=?", arrayOf(sessionId))
    }

    fun sessions(): List<SessionRow> {
        val out = ArrayList<SessionRow>()
        val sql =
            "SELECT s.id,s.title,s.category,s.descr,s.updated_at," +
                "IFNULL(m.content,''),IFNULL(g.cnt,0)," +
                "s.pinned,s.persona,s.workspace,s.profile," +
                "s.archived,s.locked,s.lock_policy,s.priv," +
                "CASE WHEN EXISTS(SELECT 1 FROM message x WHERE x.session_id=s.id AND x.role='user') THEN 1 ELSE 0 END AS used " +
                "FROM session s " +
                "LEFT JOIN (SELECT session_id,COUNT(1) cnt,MAX(_id) maxid FROM message GROUP BY session_id) g " +
                "ON g.session_id=s.id " +
                "LEFT JOIN message m ON m._id=g.maxid " +
                // Temporary private rows are excluded from the library: they only live for the
                // current run and vanish on the next start. Vault rows stay listed behind a lock.
                "WHERE IFNULL(s.priv,'')<>'temp' " +
                "ORDER BY used ASC, s.pinned DESC, s.updated_at DESC"
        r().rawQuery(sql, null).use { c ->
            while (c.moveToNext()) {
                out.add(
                    SessionRow(
                        id = c.getString(0),
                        title = c.getString(1),
                        category = c.getString(2),
                        descr = c.getString(3) ?: "",
                        updatedAt = c.getLong(4),
                        preview = c.getString(5) ?: "",
                        count = c.getInt(6),
                        pinned = c.getInt(7) == 1,
                        persona = c.getString(8) ?: "",
                        workspace = c.getString(9) ?: "",
                        profile = c.getString(10) ?: "",
                        archived = c.getInt(11) == 1,
                        locked = c.getInt(12) == 1,
                        lockPolicy = c.getInt(13),
                        priv = c.getString(14) ?: "",
                    ),
                )
            }
        }
        return out
    }

    fun setArchived(sessionId: String, on: Boolean) {
        w().update(
            "session",
            ContentValues().apply { put("archived", if (on) 1 else 0) },
            "id=?",
            arrayOf(sessionId),
        )
    }

    fun setLock(sessionId: String, hash: String?, policy: Int = 0) {
        w().update(
            "session",
            ContentValues().apply {
                put("locked", if (hash == null) 0 else 1)
                put("lock_hash", hash)
                put("lock_policy", if (hash == null) 0 else policy.coerceAtLeast(0))
            },
            "id=?",
            arrayOf(sessionId),
        )
    }

    fun lockHash(sessionId: String): String? =
        r().query(
                "session",
                arrayOf("lock_hash"),
                "id=?",
                arrayOf(sessionId),
                null,
                null,
                null,
                "1",
            )
            .use { c -> if (c.moveToFirst()) c.getString(0) else null }

    // Hours a verified unlock stays valid; 0 means the session relocks as soon as the app leaves
    fun lockPolicyOf(sessionId: String): Int =
        r().query(
                "session",
                arrayOf("lock_policy"),
                "id=?",
                arrayOf(sessionId),
                null,
                null,
                null,
                "1",
            )
            .use { c -> if (c.moveToFirst()) c.getInt(0) else 0 }

    fun renameSession(sessionId: String, title: String) {
        w().update(
            "session",
            ContentValues().apply {
                put("title", title)
                put("updated_at", System.currentTimeMillis())
            },
            "id=?",
            arrayOf(sessionId),
        )
    }

    fun setPinned(sessionId: String, on: Boolean) {
        w().update(
            "session",
            ContentValues().apply { put("pinned", if (on) 1 else 0) },
            "id=?",
            arrayOf(sessionId),
        )
    }

    fun setTitleDescr(sessionId: String, title: String, descr: String) {
        w().update(
            "session",
            ContentValues().apply {
                put("title", title)
                put("descr", descr)
            },
            "id=?",
            arrayOf(sessionId),
        )
    }

    fun deleteSession(sessionId: String) {
        if (memMsgs.remove(sessionId) != null) {
            memRows.remove(sessionId)
            return
        }
        Sums.drop(sessionId)
        w().delete("message", "session_id=?", arrayOf(sessionId))
        w().delete("session", "id=?", arrayOf(sessionId))
    }

    fun clearMessages(sessionId: String) {
        Sums.drop(sessionId)
        w().delete("message", "session_id=?", arrayOf(sessionId))
    }

    fun stats(sessionId: String): Pair<Int, Int> {
        memMsgs[sessionId]?.let { list ->
            return list.size to list.sumOf { it.content.length }
        }
        var count = 0
        var chars = 0
        r().query(
                "message",
                arrayOf("content"),
                "session_id=?",
                arrayOf(sessionId),
                null,
                null,
                null,
            )
            .use { c ->
                while (c.moveToNext()) {
                    count++
                    chars += (c.getString(0) ?: "").length
                }
            }
        return count to chars
    }

    fun searchSessionIds(q: String): Set<String> {
        val key = q.trim()
        if (key.isBlank()) return emptySet()
        val like = "%$key%"
        val out = HashSet<String>()
        // Private rows stay invisible to search: a temp or vault chat must not leak through hits
        r().rawQuery(
                "SELECT DISTINCT m.session_id FROM message m JOIN session s ON s.id = m.session_id " +
                    "WHERE m.content LIKE ? AND IFNULL(s.priv,'') = ''",
                arrayOf(like),
            )
            .use { c ->
                while (c.moveToNext()) out.add(c.getString(0))
            }
        r().rawQuery("SELECT id FROM session WHERE title LIKE ? AND IFNULL(priv,'') = ''", arrayOf(like))
            .use { c ->
                while (c.moveToNext()) out.add(c.getString(0))
            }
        runCatching {
            Vault.snapshot(Vault.SUM).forEach { (k, v) ->
                if (v.contains(key) && k.startsWith("sum:")) {
                    out.add(k.removePrefix("sum:").substringBeforeLast(':'))
                }
            }
        }
        return out
    }

    data class MsgHit(
        val id: Long,
        val sessionId: String,
        val title: String,
        val role: String,
        val content: String,
        val at: Long,
        val compressed: Boolean = false,
    )

    fun searchMessages(
        q: String,
        limit: Int = 20,
        sessionId: String = "",
        role: String = "",
        includeSummary: Boolean = false,
        atFrom: Long = 0L,
        atTo: Long = 0L,
    ): List<MsgHit> {
        val key = q.trim()
        if (key.isBlank()) return emptyList()
        val like = "%$key%"
        val cap = limit.coerceIn(1, 50)
        val sql =
            StringBuilder(
                "SELECT m.session_id, IFNULL(s.title,''), m.role, m.content, m.created_at, m._id " +
                    "FROM message m LEFT JOIN session s ON s.id = m.session_id WHERE m.content LIKE ?",
            )
        val args = ArrayList<String>(listOf(like))
        val r = role.trim().lowercase()
        if (r == "user" || r == "assistant") {
            sql.append(" AND m.role = ?")
            args.add(r)
        }
        if (!includeSummary) sql.append(" AND m.role <> 'summary'")
        // Private chats are only searchable from the session they belong to
        if (sessionId.isBlank()) sql.append(" AND IFNULL(s.priv,'') = ''")
        if (sessionId.isNotBlank()) {
            sql.append(" AND m.session_id = ?")
            args.add(sessionId)
        }
        val from = normMs(atFrom)
        val to = normMs(atTo)
        if (from > 0L) {
            sql.append(" AND m.created_at >= ?")
            args.add(from.toString())
        }
        if (to > 0L) {
            sql.append(" AND m.created_at <= ?")
            args.add(to.toString())
        }
        sql.append(" ORDER BY m.created_at DESC LIMIT ?")
        args.add(cap.toString())
        val out = ArrayList<MsgHit>()
        r().rawQuery(sql.toString(), args.toTypedArray()).use { c ->
            while (c.moveToNext()) {
                out.add(
                    MsgHit(
                        id = c.getLong(5),
                        sessionId = c.getString(0) ?: "",
                        title = c.getString(1) ?: "",
                        role = c.getString(2) ?: "",
                        content = c.getString(3) ?: "",
                        at = c.getLong(4),
                        compressed = (c.getString(2) ?: "") == "summary",
                    ),
                )
            }
        }
        return out
    }

    private fun normMs(v: Long): Long =
        if (v <= 0L) 0L else if (v < 100_000_000_000L) v * 1000 else v

    fun messages(sessionId: String): List<ChatMsg> {
        memMsgs[sessionId]?.let { return it.toList() }
        val out = ArrayList<ChatMsg>()
        val sql =
            "WITH RECURSIVE path(id) AS (" +
                "SELECT IFNULL((SELECT head_id FROM session WHERE id=?)," +
                "(SELECT IFNULL(MAX(_id),0) FROM message WHERE session_id=?)) " +
                "UNION ALL " +
                "SELECT IFNULL(m.parent_id,0) FROM message m JOIN path p ON m._id=p.id " +
                "WHERE IFNULL(m.parent_id,0)>0) " +
                "SELECT _id,role,content,tool_calls,tool_call_id,tool_name,error,reasoning,images,meta,starred," +
                "IFNULL(parent_id,0),files,IFNULL(tool_ms,0),IFNULL(err_kind,'')," +
                "IFNULL(truncated,0),suggests FROM message " +
                "WHERE _id IN (SELECT id FROM path WHERE id>0) ORDER BY _id ASC"
        r().rawQuery(sql, arrayOf(sessionId, sessionId)).use { c ->
            while (c.moveToNext()) out.add(rowOf(c, sessionId))
        }
        if (out.isEmpty()) return out
        val slots = branchSlots(sessionId)
        if (slots.isEmpty()) return out
        return out.map { m ->
            val slot = slots[m.id]
            if (slot == null) m else m.copy(bIdx = slot.first, bTotal = slot.second)
        }
    }

    private fun rowOf(c: Cursor, sessionId: String): ChatMsg {
        val role = c.getString(1)
        val raw = c.getString(2) ?: ""
        return ChatMsg(
            id = c.getLong(0),
            role = role,
            content = if (role == "summary") Sums.open(sessionId, raw) else raw,
            toolCalls = parseCalls(c.getString(3)),
            toolCallId = c.getString(4),
            toolName = c.getString(5),
            isError = c.getInt(6) == 1,
            reasoning = c.getString(7) ?: "",
            images = parseList(c.getString(8)),
            meta = parseMeta(c.getString(9)),
            starred = c.getInt(10) == 1,
            parentId = c.getLong(11),
            files = parseList(c.getString(12)),
            toolMs = c.getLong(13),
            errKind = c.getString(14) ?: "",
            truncated = c.getInt(15) == 1,
            suggests = parseList(c.getString(16)),
        )
    }

    fun sessionOfMessage(id: Long): String? = runCatching {
        r().rawQuery("SELECT session_id FROM message WHERE _id=?", arrayOf(id.toString())).use {
            if (it.moveToFirst()) it.getString(0) else null
        }
    }
        .getOrNull()

    private fun firstChild(id: Long): Long = runCatching {
        r().rawQuery(
                "SELECT IFNULL(MAX(_id),0) FROM message WHERE CAST(IFNULL(parent_id,0) AS INTEGER)=CAST(? AS INTEGER)",
                arrayOf(id.toString()),
            )
            .use { if (it.moveToFirst()) it.getLong(0) else 0L }
    }
        .getOrDefault(0L)

    data class CtxRow(val msg: ChatMsg, val at: Long)

    fun contextAround(msgId: Long, before: Int = 6, after: Int = 6): List<CtxRow> {
        val sid = sessionOfMessage(msgId) ?: return emptyList()
        val up = ArrayList<Long>()
        var cur = msgId
        var step = 0
        while (cur > 0L && step <= before.coerceAtLeast(0)) {
            up.add(cur)
            cur = parentOf(cur)
            step++
        }
        val down = ArrayList<Long>()
        var child = msgId
        var depth = 0
        while (depth < after.coerceAtLeast(0)) {
            val next = firstChild(child)
            if (next <= 0L) break
            down.add(next)
            child = next
            depth++
        }
        val ids = up.asReversed() + down
        val out = ArrayList<CtxRow>(ids.size)
        ids.forEach { id ->
            r().rawQuery(
                    "SELECT _id,role,content,tool_calls,tool_call_id,tool_name,error,reasoning,images,meta,starred," +
                        "IFNULL(parent_id,0),files,IFNULL(tool_ms,0),IFNULL(err_kind,'')," +
                        "IFNULL(truncated,0),suggests,IFNULL(created_at,0) FROM message WHERE _id=?",
                    arrayOf(id.toString()),
                )
                .use { c -> if (c.moveToFirst()) out.add(CtxRow(rowOf(c, sid), c.getLong(17))) }
        }
        return out
    }

    fun updateSummary(id: Long, text: String) {
        w().update(
            "message",
            ContentValues().apply { put("content", text) },
            "_id=?",
            arrayOf(id.toString()),
        )
    }

    fun setStarred(id: Long, on: Boolean) {
        w().update(
            "message",
            ContentValues().apply { put("starred", if (on) 1 else 0) },
            "_id=?",
            arrayOf(id.toString()),
        )
    }

    fun starred(limit: Int = 300): List<StarHit> {
        val out = ArrayList<StarHit>()
        val sql =
            "SELECT m._id,m.role,m.content,m.created_at,m.session_id,s.title,m.reasoning " +
                "FROM message m LEFT JOIN session s ON s.id=m.session_id " +
                "WHERE m.starred=1 ORDER BY m.created_at DESC LIMIT ?"
        r().rawQuery(sql, arrayOf(limit.toString())).use { c ->
            while (c.moveToNext()) {
                out.add(
                    StarHit(
                        msg =
                            ChatMsg(
                                id = c.getLong(0),
                                role = c.getString(1),
                                content = c.getString(2) ?: "",
                                reasoning = c.getString(6) ?: "",
                                starred = true,
                            ),
                        at = c.getLong(3),
                        sessionId = c.getString(4) ?: "",
                        title = c.getString(5) ?: "",
                    ),
                )
            }
        }
        return out
    }

    fun rollback(sessionId: String, fromId: Long) {
        val p = parentOf(fromId)
        setHead(sessionId, p)
        touch(sessionId)
    }

    fun headTo(sessionId: String, id: Long) {
        setHead(sessionId, id)
        touch(sessionId)
    }

    fun deleteFrom(sessionId: String, fromId: Long): Int {
        val ids = subtreeIds(sessionId, fromId)
        var n = 0
        ids.chunked(300).forEach { chunk ->
            n += w().delete("message", "_id IN (" + chunk.joinToString(",") + ")", null)
        }
        fixHead(sessionId)
        touch(sessionId)
        return n
    }

    /**
     * Delete exactly one message of the branch. Its children are re-parented to the grandparent so
     * the remaining history keeps a connected path from head to root.
     */
    fun deleteMessage(sessionId: String, id: Long) {
        memMsgs[sessionId]?.let { list ->
            val at = list.indexOfFirst { it.id == id }
            if (at < 0) return
            val parent = list.removeAt(at).parentId
            for (i in at until list.size) {
                if (list[i].parentId == id) list.set(i, list[i].copy(parentId = parent))
            }
            return
        }
        val parent = parentOf(id)
        // fixHead walks parentOf on the live row, so a deleted head must be re-pointed before it goes
        val headWas = headOf(sessionId) == id
        // Re-parent before the delete so children never point at a row that is about to vanish
        w().update(
            "message",
            ContentValues().apply { put("parent_id", parent) },
            "session_id=? AND CAST(IFNULL(parent_id,0) AS INTEGER)=CAST(? AS INTEGER)",
            arrayOf(sessionId, id.toString()),
        )
        w().delete("message", "_id=? AND session_id=?", arrayOf(id.toString(), sessionId))
        if (headWas) setHead(sessionId, parent) else fixHead(sessionId)
        touch(sessionId)
    }

    fun switchTo(sessionId: String, msgId: Long) {
        setHead(sessionId, deepestLeaf(sessionId, msgId))
        touch(sessionId)
    }

    fun siblings(sessionId: String, msgId: Long): List<Long> {
        val out = ArrayList<Long>()
        r().rawQuery(
                "SELECT _id FROM message WHERE session_id=? AND CAST(IFNULL(parent_id,0) AS INTEGER)=CAST(? AS INTEGER) ORDER BY _id",
                arrayOf(sessionId, parentOf(msgId).toString()),
            )
            .use { c -> while (c.moveToNext()) out.add(c.getLong(0)) }
        return out
    }

    private fun branchSlots(sessionId: String): Map<Long, Pair<Int, Int>> {
        val groups = HashMap<Long, ArrayList<Long>>()
        r().rawQuery(
                "SELECT _id,IFNULL(parent_id,0) FROM message WHERE session_id=? ORDER BY _id",
                arrayOf(sessionId),
            )
            .use { c ->
                while (c.moveToNext()) groups
                    .getOrPut(c.getLong(1)) { ArrayList() }
                    .add(c.getLong(0))
            }
        val out = HashMap<Long, Pair<Int, Int>>()
        groups.values.forEach { ids ->
            if (ids.size > 1) ids.forEachIndexed { i, id -> out[id] = (i + 1) to ids.size }
        }
        return out
    }

    private fun headOf(sessionId: String): Long {
        var h = 0L
        runCatching {
            r().rawQuery("SELECT IFNULL(head_id,0) FROM session WHERE id=?", arrayOf(sessionId))
                .use { c ->
                    if (c.moveToFirst()) h = c.getLong(0)
                }
        }
        if (h > 0L) return h
        return runCatching {
                r().rawQuery(
                        "SELECT IFNULL(MAX(_id),0) FROM message WHERE session_id=?",
                        arrayOf(sessionId),
                    )
                    .use {
                        if (it.moveToFirst()) it.getLong(0) else 0L
                    }
            }
            .getOrDefault(0L)
    }

    private fun setHead(sessionId: String, id: Long) {
        runCatching {
            w().update(
                "session",
                ContentValues().apply { put("head_id", id) },
                "id=?",
                arrayOf(sessionId),
            )
        }
    }

    private fun parentOf(id: Long): Long = runCatching {
        r().rawQuery("SELECT IFNULL(parent_id,0) FROM message WHERE _id=?", arrayOf(id.toString()))
            .use {
                if (it.moveToFirst()) it.getLong(0) else 0L
            }
    }
        .getOrDefault(0L)

    private fun subtreeIds(sessionId: String, root: Long): List<Long> {
        val out = ArrayList<Long>()
        out.add(root)
        var i = 0
        while (i < out.size) {
            val cur = out[i]
            i++
            r().rawQuery(
                    "SELECT _id FROM message WHERE session_id=? AND CAST(IFNULL(parent_id,0) AS INTEGER)=CAST(? AS INTEGER)",
                    arrayOf(sessionId, cur.toString()),
                )
                .use { c -> while (c.moveToNext()) out.add(c.getLong(0)) }
        }
        return out
    }

    private fun deepestLeaf(sessionId: String, from: Long): Long {
        var cur = from
        while (true) {
            val next = runCatching {
                r().rawQuery(
                        "SELECT IFNULL(MAX(_id),0) FROM message WHERE session_id=? AND CAST(IFNULL(parent_id,0) AS INTEGER)=CAST(? AS INTEGER)",
                        arrayOf(sessionId, cur.toString()),
                    )
                    .use { if (it.moveToFirst()) it.getLong(0) else 0L }
            }
                .getOrDefault(0L)
            if (next <= 0L) return cur
            cur = next
        }
    }

    private fun fixHead(sessionId: String) {
        var h = 0L
        runCatching {
            r().rawQuery("SELECT IFNULL(head_id,0) FROM session WHERE id=?", arrayOf(sessionId))
                .use { c ->
                    if (c.moveToFirst()) h = c.getLong(0)
                }
        }
        if (h <= 0L) return
        while (h > 0L) {
            val alive = runCatching {
                r().rawQuery("SELECT 1 FROM message WHERE _id=?", arrayOf(h.toString())).use {
                    it.moveToFirst()
                }
            }
                .getOrDefault(false)
            if (alive) break
            h = parentOf(h)
        }
        setHead(sessionId, h)
    }

    fun append(sessionId: String, m: ChatMsg): ChatMsg {
        memMsgs[sessionId]?.let { list ->
            // Ids stay monotonic after a middle row is dropped, so a later append never reuses one
            val id = (list.maxOfOrNull { it.id } ?: 0L) + 1L
            val parent = if (m.parentId > 0L) m.parentId else list.lastOrNull()?.id ?: 0L
            val saved = m.copy(id = id, parentId = parent)
            list.add(saved)
            return saved
        }
        val calls =
            if (m.toolCalls.isEmpty()) null
            else
                JSONArray()
                    .also { a ->
                        m.toolCalls.forEach { a.put(it.toJson()) }
                    }
                    ?.toString()
        val parent = if (m.parentId > 0L) m.parentId else headOf(sessionId)
        val id =
            w().insert(
                "message",
                null,
                ContentValues().apply {
                    put("session_id", sessionId)
                    put("role", m.role)
                    put("content", m.content)
                    put("reasoning", m.reasoning)
                    put("tool_calls", calls)
                    put("tool_call_id", m.toolCallId)
                    put("tool_name", m.toolName)
                    put("error", if (m.isError) 1 else 0)
                    put("images", if (m.images.isEmpty()) null else JSONArray(m.images).toString())
                    put("files", if (m.files.isEmpty()) null else JSONArray(m.files).toString())
                    put("tool_ms", m.toolMs)
                    put("err_kind", m.errKind.ifBlank { null })
                    put("truncated", if (m.truncated) 1 else 0)
                    put(
                        "suggests",
                        if (m.suggests.isEmpty()) null else JSONArray(m.suggests).toString(),
                    )
                    put("meta", m.meta?.toJson()?.toString())
                    put("parent_id", parent)
                    put("created_at", System.currentTimeMillis())
                },
            )
        setHead(sessionId, id)
        touch(sessionId)
        return m.copy(id = id, parentId = parent)
    }

    fun recordUsage(
        at: Long,
        provider: String,
        model: String,
        sessionId: String,
        prompt: Int,
        cached: Int,
        completion: Int,
        ms: Long = 0L,
        firstMs: Long = 0L,
        ok: Boolean = true,
        code: Int = 0,
        retry: Boolean = false,
        src: String = "",
        cacheWrite: Int = 0,
    ) {
        if (ok && prompt + completion <= 0) return
        if (prompt < 0 || completion < 0 || prompt > 5_000_000 || completion > 5_000_000) return
        val now = System.currentTimeMillis()
        val stamp = if (at in (now - 7L * 86_400_000L)..(now + 60_000L)) at else now
        val sid = if (UUID_RE.matches(sessionId)) sessionId else ""
        val dur = ms.coerceIn(0L, 86_400_000L)
        runCatching {
            sw()
                .insert(
                    "usage",
                    null,
                    ContentValues().apply {
                        put("at", stamp)
                        put("provider", provider)
                        put("model", model)
                        put("session_id", sid)
                        put("prompt", if (ok) prompt else 0)
                        put("cached", if (ok) cached.coerceIn(0, prompt) else 0)
                        // The write part of the cache is the rest of the prompt budget
                        put(
                            "cache_write",
                            if (ok) cacheWrite.coerceIn(0, (prompt - cached).coerceAtLeast(0)) else 0,
                        )
                        put("completion", if (ok) completion else 0)
                        put("ms", dur)
                        put("first_ms", if (ok) firstMs.coerceIn(0L, dur) else 0L)
                        put("ok", if (ok) 1 else 0)
                        put("code", code)
                        put("retry", if (retry) 1 else 0)
                        put("src", src)
                    },
                )
        }
    }

    fun usageTotals(): LongArray {
        val out = LongArray(4)
        sr()
            .rawQuery(
                "SELECT COUNT(*),IFNULL(SUM(prompt),0),IFNULL(SUM(MIN(cached,prompt)),0),IFNULL(SUM(completion),0) " +
                    "FROM usage WHERE prompt+completion>0",
                null,
            )
            .use { c ->
                if (c.moveToNext()) {
                    for (i in 0..3) out[i] = c.getLong(i)
                }
            }
        return out
    }

    fun usageHealth(): LongArray {
        val out = LongArray(6)
        runCatching {
            sr()
                .rawQuery(
                    "SELECT COUNT(*)," +
                        "IFNULL(SUM(CASE WHEN ok=0 THEN 1 ELSE 0 END),0)," +
                        "IFNULL(SUM(CASE WHEN retry>0 THEN 1 ELSE 0 END),0)," +
                        "IFNULL(SUM(CASE WHEN ok=1 AND ms>0 THEN 1 ELSE 0 END),0)," +
                        "IFNULL(SUM(CASE WHEN ok=1 AND ms>0 THEN ms ELSE 0 END),0)," +
                        "IFNULL(SUM(CASE WHEN ok=1 AND ms>0 THEN first_ms ELSE 0 END),0) " +
                        "FROM usage",
                    null,
                )
                .use { c ->
                    if (c.moveToNext()) {
                        for (i in 0..5) out[i] = c.getLong(i)
                    }
                }
        }
        return out
    }

    fun usageP95(): Long {
        var v = 0L
        runCatching {
            sr()
                .rawQuery(
                    "SELECT ms FROM usage WHERE ok=1 AND ms>0 ORDER BY ms LIMIT 1 OFFSET " +
                        "(SELECT COUNT(*)*95/100 FROM usage WHERE ok=1 AND ms>0)",
                    null,
                )
                .use { c -> if (c.moveToFirst()) v = c.getLong(0) }
        }
        return v
    }

    fun usageDaily(): List<RawDay> {
        val out = ArrayList<RawDay>()
        sr()
            .rawQuery(
                "SELECT strftime('%Y-%m-%d',at/1000,'unixepoch','localtime') d," +
                    "IFNULL(SUM(prompt),0),IFNULL(SUM(MIN(cached,prompt)),0),IFNULL(SUM(completion),0)," +
                    "COUNT(*),IFNULL(SUM(CASE WHEN ok=0 THEN 1 ELSE 0 END),0)," +
                    "IFNULL(SUM(CASE WHEN retry>0 THEN 1 ELSE 0 END),0)," +
                    "IFNULL(SUM(CASE WHEN ok=1 AND ms>0 THEN ms ELSE 0 END),0)," +
                    "IFNULL(SUM(CASE WHEN ok=1 AND ms>0 THEN first_ms ELSE 0 END),0) " +
                    "FROM usage WHERE at>0 AND (prompt+completion>0 OR ok=0) GROUP BY d ORDER BY d",
                null,
            )
            .use { c ->
                while (c.moveToNext()) out.add(
                    RawDay(
                        c.getString(0) ?: "",
                        c.getLong(1),
                        c.getLong(2),
                        c.getLong(3),
                        c.getInt(4),
                        c.getInt(5),
                        c.getInt(6),
                        c.getLong(7),
                        c.getLong(8),
                    ),
                )
            }
        return out
    }

    fun usageDayModel(): List<RawDayModel> {
        val out = ArrayList<RawDayModel>()
        sr()
            .rawQuery(
                "SELECT strftime('%Y-%m-%d',at/1000,'unixepoch','localtime') d,IFNULL(model,'') m," +
                    "IFNULL(SUM(prompt),0),IFNULL(SUM(MIN(cached,prompt)),0),IFNULL(SUM(completion),0)," +
                    "COUNT(*),IFNULL(SUM(CASE WHEN ok=0 THEN 1 ELSE 0 END),0)," +
                    "IFNULL(SUM(CASE WHEN retry>0 THEN 1 ELSE 0 END),0)," +
                    "IFNULL(SUM(CASE WHEN ok=1 AND ms>0 THEN ms ELSE 0 END),0)," +
                    "IFNULL(SUM(CASE WHEN ok=1 AND ms>0 THEN first_ms ELSE 0 END),0) " +
                    "FROM usage WHERE at>0 AND (prompt+completion>0 OR ok=0) GROUP BY d,m",
                null,
            )
            .use { c ->
                while (c.moveToNext()) {
                    out.add(
                        RawDayModel(
                            c.getString(0) ?: "",
                            c.getString(1) ?: "",
                            c.getLong(2),
                            c.getLong(3),
                            c.getLong(4),
                            c.getInt(5),
                            c.getInt(6),
                            c.getInt(7),
                            c.getLong(8),
                            c.getLong(9),
                        ),
                    )
                }
            }
        return out
    }

    private fun usageBy(dim: String): List<RawGroup> {
        val out = ArrayList<RawGroup>()
        sr()
            .rawQuery(
                "SELECT IFNULL($dim,'') k,IFNULL(model,'') m,COUNT(*),IFNULL(SUM(prompt),0)," +
                    "IFNULL(SUM(MIN(cached,prompt)),0),IFNULL(SUM(completion),0)," +
                    "IFNULL(SUM(CASE WHEN ok=0 THEN 1 ELSE 0 END),0)," +
                    "IFNULL(SUM(CASE WHEN retry>0 THEN 1 ELSE 0 END),0)," +
                    "IFNULL(SUM(CASE WHEN ok=1 AND ms>0 THEN ms ELSE 0 END),0)," +
                    "IFNULL(SUM(CASE WHEN ok=1 AND ms>0 THEN first_ms ELSE 0 END),0) " +
                    "FROM usage WHERE (prompt+completion>0 OR ok=0) GROUP BY k,m",
                null,
            )
            .use { c ->
                while (c.moveToNext()) {
                    out.add(
                        RawGroup(
                            c.getString(0) ?: "",
                            c.getString(1) ?: "",
                            c.getInt(2),
                            c.getLong(3),
                            c.getLong(4),
                            c.getLong(5),
                            c.getInt(6),
                            c.getInt(7),
                            c.getLong(8),
                            c.getLong(9),
                        ),
                    )
                }
            }
        return out
    }

    fun usageByProvider(): List<RawGroup> = usageBy("provider")

    fun usageBySrc(): List<RawGroup> = usageBy("src")

    fun usageBySession(): List<RawGroup> = usageBy("session_id")

    fun usageHours(): List<RawHour> {
        val out = ArrayList<RawHour>()
        runCatching {
            sr()
                .rawQuery(
                    "SELECT CAST(strftime('%H',at/1000,'unixepoch','localtime') AS INTEGER) h," +
                        "COUNT(*),IFNULL(SUM(prompt+completion),0) " +
                        "FROM usage WHERE prompt+completion>0 AND at>0 GROUP BY h ORDER BY h",
                    null,
                )
                .use { c ->
                    while (c.moveToNext()) out.add(RawHour(c.getInt(0), c.getInt(1), c.getLong(2)))
                }
        }
        return out
    }

    fun usageErrors(): List<Pair<Int, Int>> {
        val out = ArrayList<Pair<Int, Int>>()
        runCatching {
            sr()
                .rawQuery(
                    "SELECT code,COUNT(*) c FROM usage WHERE ok=0 GROUP BY code ORDER BY c DESC LIMIT 8",
                    null,
                )
                .use { c -> while (c.moveToNext()) out.add(c.getInt(0) to c.getInt(1)) }
        }
        return out
    }

    fun usageModels(): List<Pair<String, Long>> {
        val out = ArrayList<Pair<String, Long>>()
        sr()
            .rawQuery(
                "SELECT model,IFNULL(SUM(prompt+completion),0) t FROM usage WHERE prompt+completion>0 " +
                    "GROUP BY model ORDER BY t DESC LIMIT 20",
                null,
            )
            .use { c -> while (c.moveToNext()) out.add((c.getString(0) ?: "") to c.getLong(1)) }
        return out
    }

    // Returns prompt, completion, the cached part of prompt and the cache write part
    fun usageSession(sid: String): LongArray {
        val out = LongArray(4)
        if (sid.isBlank()) return out
        runCatching {
            sr()
                .rawQuery(
                    "SELECT IFNULL(SUM(prompt),0),IFNULL(SUM(completion),0)," +
                        "IFNULL(SUM(cached),0),IFNULL(SUM(cache_write),0) FROM usage " +
                        "WHERE session_id=? AND prompt+completion>0",
                    arrayOf(sid),
                )
                .use { c ->
                    if (c.moveToFirst()) {
                        out[0] = c.getLong(0)
                        out[1] = c.getLong(1)
                        out[2] = c.getLong(2)
                        out[3] = c.getLong(3)
                    }
                }
        }
        return out
    }

    fun eachUsageAt(
        block:
            (
                at: Long,
                provider: String,
                model: String,
                prompt: Long,
                cached: Long,
                completion: Long,
            ) -> Unit,
    ) {
        sr()
            .query(
                "usage",
                arrayOf("at", "provider", "model", "prompt", "cached", "completion"),
                null,
                null,
                null,
                null,
                "at ASC",
            )
            .use { c ->
                while (c.moveToNext()) {
                    block(
                        c.getLong(0),
                        c.getString(1) ?: "",
                        c.getString(2) ?: "",
                        c.getLong(3),
                        c.getLong(4),
                        c.getLong(5),
                    )
                }
            }
    }

    fun eachUsage(block: (at: Long, meta: String) -> Unit) {
        r().query(
                "message",
                arrayOf("created_at", "meta"),
                "meta IS NOT NULL AND meta != ''",
                null,
                null,
                null,
                "_id ASC",
            )
            .use { c ->
                while (c.moveToNext()) block(c.getLong(0), c.getString(1) ?: "")
            }
    }

    fun memoryList(): List<MemRow> {
        val out = ArrayList<MemRow>()
        r().query(
                "memory",
                arrayOf("_id", "text", "created_at"),
                null,
                null,
                null,
                null,
                "_id DESC",
            )
            .use { c ->
                while (c.moveToNext()) out.add(
                    MemRow(c.getLong(0), c.getString(1) ?: "", c.getLong(2)),
                )
            }
        return out
    }

    fun memoryAdd(text: String, sessionId: String): Boolean = runCatching {
        w().insert(
            "memory",
            null,
            ContentValues().apply {
                put("text", text)
                put("session_id", sessionId.ifBlank { null })
                put("created_at", System.currentTimeMillis())
            },
        ) > 0L
    }
        .getOrDefault(false)

    fun memoryDelete(id: Long) {
        w().delete("memory", "_id=?", arrayOf(id.toString()))
    }

    fun memoryClear() {
        w().delete("memory", null, null)
    }

    private fun parseList(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
                val arr = JSONArray(raw)
                (0 until arr.length()).mapNotNull {
                    arr.optString(it).takeIf { s -> s.isNotBlank() }
                }
            }
            .getOrDefault(emptyList())
    }

    private fun parseMeta(raw: String?): MsgMeta? {
        if (raw.isNullOrBlank()) return null
        return runCatching { MsgMeta.of(JSONObject(raw)) }.getOrNull()
    }

    private fun parseCalls(raw: String?): List<ToolCall> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
                val arr = JSONArray(raw)
                (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    ToolCall(o.optString("id"), o.optString("name"), o.optString("arguments"))
                }
            }
            .getOrDefault(emptyList())
    }
}