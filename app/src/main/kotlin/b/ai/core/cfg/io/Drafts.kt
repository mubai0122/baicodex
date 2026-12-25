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

package b.ai.core.cfg.io

import b.ai.core.cfg.app.Cfg
import java.io.File
import org.json.JSONArray
import org.json.JSONObject

object Drafts {

    private fun dir(): File = File(Paths.base(), "drafts")

    private fun file(sid: String): File = File(dir(), "$sid.prkcovs")

    data class Draft(
        val text: String = "",
        val images: List<String> = emptyList(),
        val files: List<String> = emptyList(),
        val at: Long = 0L,
        val editId: Long = 0L,
    ) {

        fun empty(): Boolean = text.isBlank() && images.isEmpty() && files.isEmpty()
    }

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
                editId = o.optLong("edit_id"),
            )
        }
            .getOrElse { Draft() }

        val days = Cfg.draftDays
        if (days > 0 && d.at > 0 && System.currentTimeMillis() - d.at > days * 86_400_000L) {
            runCatching { f.delete() }
            return Draft()
        }
        val imgs = if (Cfg.draftKeepImg) d.images.filter { File(it).isFile } else emptyList()
        val fs = d.files.filter { File(it).isFile }

        val eid = if (Cfg.draftKeepEdit) d.editId else 0L
        return Draft(d.text, imgs, fs, d.at, eid)
    }

    fun save(
        sid: String,
        text: String,
        images: List<String> = emptyList(),
        files: List<String> = emptyList(),
        editId: Long = 0L,
    ) {
        if (sid.isBlank()) return
        val f = file(sid)
        val keepImgs = if (Cfg.draftKeepImg) images else emptyList()

        val keepEdit = if (Cfg.draftKeepEdit) editId else 0L
        if (text.isBlank() && keepImgs.isEmpty() && files.isEmpty() && keepEdit == 0L) {
            runCatching { f.delete() }
            return
        }
        val o =
            JSONObject()
                .put("text", text)
                .put("images", JSONArray(keepImgs))
                .put("files", JSONArray(files))
                .put("at", System.currentTimeMillis())
                .put("edit_id", keepEdit)
        runCatching {
            dir().mkdirs()
            f.writeText(o.toString())
        }
    }

    fun clear(sid: String) {
        if (sid.isBlank()) return
        runCatching { file(sid).delete() }
    }

    data class QueuedRow(
        val id: Long = 0L,
        val text: String = "",
        val images: List<String> = emptyList(),
        val files: List<String> = emptyList(),
    )

    private fun queueFile(sid: String): File = File(dir(), "$sid.queue.json")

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

                if (text.isBlank() && imgs.isEmpty() && fs.isEmpty()) return@mapNotNull null
                QueuedRow(o.optLong("id"), text, imgs, fs)
            }
        }
            .getOrElse { emptyList() }
    }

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
                    .put("files", JSONArray(r.files)),
            )
        }
        runCatching {
            dir().mkdirs()
            f.writeText(arr.toString())
        }
    }

    fun clearQueue(sid: String) {
        if (sid.isBlank()) return
        runCatching { queueFile(sid).delete() }
    }

    fun queuedSids(): List<String> = queuedCounts().keys.toList()

    fun queuedCounts(): Map<String, Int> {
        val files = runCatching {
            dir().listFiles { f -> f.name.endsWith(".queue.json") }
        }
            .getOrNull()
        if (files == null) return emptyMap()
        val out = LinkedHashMap<String, Int>()
        files.forEach { f ->
            val sid = f.name.removeSuffix(".queue.json")
            val n = loadQueue(sid).size
            if (n > 0) out[sid] = n
        }
        return out
    }

    fun sweep() {
        val days = Cfg.draftDays
        if (days <= 0) return
        val limit = days * 86_400_000L
        val now = System.currentTimeMillis()
        runCatching {
            dir().listFiles()?.forEach { f ->
                if (now - f.lastModified() > limit) runCatching { f.delete() }
            }
        }
    }

    private fun strList(a: JSONArray?): List<String> {
        if (a == null) return emptyList()
        return (0 until a.length()).mapNotNull { a.optString(it).ifBlank { null } }
    }
}
