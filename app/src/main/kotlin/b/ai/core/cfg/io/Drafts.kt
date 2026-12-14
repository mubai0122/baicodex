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

// 会话草稿：每个会话一份 .prkcovs（JSON），存输入框文字与待发送的附件。
// 图片默认不落盘（隐私 + 体积），只有用户在设置里打开才一起存；超过有效期自动丢弃。
// 正在「编辑重发」时还会额外记下被改的那条消息 id，切走再回来仍是编辑态而不是变成新发一条。
// 发送队列另存 <sid>.queue.json，同样以会话为单位，切走 / 杀进程后都能拿回来。
package b.ai.core.cfg.io

import b.ai.core.cfg.app.Cfg
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

object Drafts {
    /** 草稿目录：数据根下 drafts/，每会话一个 <sid>.prkcovs */
    private fun dir(): File = File(Paths.base(), "drafts")

    private fun file(sid: String): File = File(dir(), "$sid.prkcovs")

    /** 一份草稿：文字 + 附件 + 写入时间 */
    data class Draft(
        val text: String = "",
        val images: List<String> = emptyList(),
        val files: List<String> = emptyList(),
        val at: Long = 0L,
        /** Message being rewritten: 0 means this is a normal draft, not an edit */
        val editId: Long = 0L
    ) {
        /** 全空就是没有草稿，调用方不用再判三遍 */
        fun empty(): Boolean = text.isBlank() && images.isEmpty() && files.isEmpty()
    } //草稿

    /**
     * 读草稿。文件不存在 / 过期 / 解析失败一律返回空草稿。
     * 图片持久化关着时，就算历史草稿里存了图也不还原（用户明确关掉的东西不能偷偷回来）。
     */
    fun load(sid: String): Draft {
        if (sid.isBlank()) return Draft()
        val f = file(sid)
        if (!f.isFile) return Draft()
        val d = runCatching {
            val o = JSONObject(f.readText())
            Draft(
                text = o.optString("text"),
                images = strList(o.optJSONArray("images")),
                files = strList(o.optJSONArray("files")),
                at = o.optLong("at"),
                editId = o.optLong("edit_id")
            )
        }.getOrElse { Draft() }
        //有效期：0 表示不过期；超过就删档
        val days = Cfg.draftDays
        if (days > 0 && d.at > 0 && System.currentTimeMillis() - d.at > days * 86_400_000L) {
            runCatching { f.delete() }
            return Draft()
        }
        val imgs = if (Cfg.draftKeepImg) d.images.filter { File(it).isFile } else emptyList()
        val fs = d.files.filter { File(it).isFile }
        // The persistence switch is off, so the stored edit target must not come back either
        val eid = if (Cfg.draftKeepEdit) d.editId else 0L
        return Draft(d.text, imgs, fs, d.at, eid)
    } //读草稿

    /**
     * 写草稿：全空就删档（省得目录里攒一堆空文件）。
     * 图片按 Cfg.draftKeepImg 决定要不要一起存；文件是路径引用，体积小，一直存。
     */
    fun save(
        sid: String,
        text: String,
        images: List<String> = emptyList(),
        files: List<String> = emptyList(),
        editId: Long = 0L
    ) {
        if (sid.isBlank()) return
        val f = file(sid)
        val keepImgs = if (Cfg.draftKeepImg) images else emptyList()
        // The switch decides whether the edit target survives; off means it is dropped on write
        val keepEdit = if (Cfg.draftKeepEdit) editId else 0L
        if (text.isBlank() && keepImgs.isEmpty() && files.isEmpty() && keepEdit == 0L) {
            runCatching { f.delete() }
            return
        }
        val o = JSONObject()
            .put("text", text)
            .put("images", JSONArray(keepImgs))
            .put("files", JSONArray(files))
            .put("at", System.currentTimeMillis())
            .put("edit_id", keepEdit)
        runCatching {
            dir().mkdirs()
            f.writeText(o.toString())
        }
    } //写草稿

    /** 清掉某个会话的草稿（发送成功后调用） */
    fun clear(sid: String) {
        if (sid.isBlank()) return
        runCatching { file(sid).delete() }
    } //删草稿

    /**
     * One row of a persisted send queue. The fields mirror the in-memory queue entry so the
     * caller can rebuild it without guessing; the id is kept so "send now" still works after a
     * restore that happened in another process lifetime.
     */
    data class QueuedRow(
        val id: Long = 0L,
        val text: String = "",
        val images: List<String> = emptyList(),
        val files: List<String> = emptyList()
    )

    private fun queueFile(sid: String): File = File(dir(), "$sid.queue.json")

    /** Read back the queue of one session, newest last; a missing or broken file means empty */
    fun loadQueue(sid: String): List<QueuedRow> {
        if (sid.isBlank()) return emptyList()
        val f = queueFile(sid)
        if (!f.isFile) return emptyList()
        return runCatching {
            val arr = JSONArray(f.readText())
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val text = o.optString("text")
                val imgs = strList(o.optJSONArray("images"))
                val fs = strList(o.optJSONArray("files"))
                // A fully blank row is noise, drop it instead of restoring an endless empty entry
                if (text.isBlank() && imgs.isEmpty() && fs.isEmpty()) return@mapNotNull null
                QueuedRow(o.optLong("id"), text, imgs, fs)
            }
        }.getOrElse { emptyList() }
    } //读队列

    /** Persist the queue of one session; an empty list removes the file */
    fun saveQueue(sid: String, rows: List<QueuedRow>) {
        if (sid.isBlank()) return
        val f = queueFile(sid)
        if (rows.isEmpty()) {
            runCatching { f.delete() }
            return
        }
        val arr = JSONArray()
        rows.forEach { r ->
            arr.put(
                JSONObject()
                    .put("id", r.id)
                    .put("text", r.text)
                    .put("images", JSONArray(r.images))
                    .put("files", JSONArray(r.files))
            )
        }
        runCatching {
            dir().mkdirs()
            f.writeText(arr.toString())
        }
    } //写队列

    /** Remove the persisted queue of one session */
    fun clearQueue(sid: String) {
        if (sid.isBlank()) return
        runCatching { queueFile(sid).delete() }
    } //删队列

    /** Session ids that currently hold a non-empty send queue, used by the session list badges */
    fun queuedSids(): List<String> = queuedCounts().keys.toList() //有队列的会话

    /**
     * Session id -> number of messages waiting in its queue. One directory scan plus one parse
     * per file, so the session sheet can badge every row without re-reading the directory per row.
     */
    fun queuedCounts(): Map<String, Int> {
        val files = runCatching { dir().listFiles { f -> f.name.endsWith(".queue.json") } }.getOrNull()
        if (files == null) return emptyMap()
        val out = LinkedHashMap<String, Int>()
        files.forEach { f ->
            val sid = f.name.removeSuffix(".queue.json")
            val n = loadQueue(sid).size
            if (n > 0) out[sid] = n
        }
        return out
    } //各会话队列条数

    /** 过期清理：顺手删掉所有超期文件，切会话时调一次就够 */
    fun sweep() {
        val days = Cfg.draftDays
        if (days <= 0) return
        val limit = days * 86_400_000L
        val now = System.currentTimeMillis()
        runCatching {
            dir().listFiles()?.forEach { f ->
                // Queue files follow the same expiry rule as drafts, otherwise they pile up forever
                if (now - f.lastModified() > limit) runCatching { f.delete() }
            }
        }
    } //清理过期

    private fun strList(a: JSONArray?): List<String> {
        if (a == null) return emptyList()
        return (0 until a.length()).mapNotNull { a.optString(it).ifBlank { null } }
    } //JSON 数组 → 字符串列表
} //会话草稿