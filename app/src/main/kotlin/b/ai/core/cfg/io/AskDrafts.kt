/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-16 05:20:00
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

object AskDrafts {

    private fun dir(): File = File(Paths.base(), "drafts")

    private fun file(sid: String): File = File(dir(), "$sid.ask.json")

    data class Q(
        val title: String,
        val options: List<String>,
        val multi: Boolean,
        val other: Boolean,
        val must: Boolean,
        val picked: List<Int> = emptyList(),
        val custom: String = "",
        val customOn: Boolean = false,
    )

    data class Panel(
        val id: String,
        val questions: List<Q>,
        val page: Int = 0,
        val at: Long = 0L,
    ) {

        fun empty(): Boolean = questions.isEmpty()
    }

    fun load(sid: String): Panel? {
        if (sid.isBlank()) return null
        val f = file(sid)
        if (!f.isFile) return null
        val p =
            runCatching {
                val o = JSONObject(f.readText())
                val arr = o.optJSONArray("questions") ?: return null
                val qs = ArrayList<Q>(arr.length())
                for (i in 0 until arr.length()) {
                    val q = arr.optJSONObject(i) ?: continue
                    val title = q.optString("title").trim()
                    if (title.isEmpty()) continue
                    qs.add(
                        Q(
                            title = title,
                            options = strings(q.optJSONArray("options")),
                            multi = q.optBoolean("multi", false),
                            other = q.optBoolean("other", true),
                            must = q.optBoolean("must", false),
                            picked = ints(q.optJSONArray("picked")),
                            custom = q.optString("custom"),
                            customOn = q.optBoolean("custom_on", false),
                        ),
                    )
                }
                Panel(
                    id = o.optString("id"),
                    questions = qs,
                    page = o.optInt("page", 0),
                    at = o.optLong("at"),
                )
            }
                .getOrNull() ?: return null
        if (p.empty()) {
            runCatching { f.delete() }
            return null
        }

        val days = Cfg.draftDays
        if (days > 0 && p.at > 0 && System.currentTimeMillis() - p.at > days * 86_400_000L) {
            runCatching { f.delete() }
            return null
        }

        if (!Cfg.askDraft) {
            runCatching { f.delete() }
            return null
        }

        return if (p.page in p.questions.indices) p else p.copy(page = 0)
    }

    fun save(sid: String, panel: Panel) {
        if (sid.isBlank() || panel.empty()) return
        if (!Cfg.askDraft) return
        val f = file(sid)
        val arr = JSONArray()
        panel.questions.forEach { q ->
            arr.put(
                JSONObject()
                    .put("title", q.title)
                    .put("options", JSONArray(q.options))
                    .put("multi", q.multi)
                    .put("other", q.other)
                    .put("must", q.must)
                    .put("picked", JSONArray(q.picked))
                    .put("custom", q.custom)
                    .put("custom_on", q.customOn),
            )
        }
        val o =
            JSONObject()
                .put("id", panel.id)
                .put("questions", arr)
                .put("page", panel.page)
                .put("at", if (panel.at > 0L) panel.at else System.currentTimeMillis())
        runCatching {
            dir().mkdirs()
            f.writeText(o.toString())
        }
    }

    fun clear(sid: String) {
        if (sid.isBlank()) return
        runCatching { file(sid).delete() }
    }

    fun pendingSids(): List<String> {
        val files =
            runCatching { dir().listFiles { f -> f.name.endsWith(".ask.json") } }.getOrNull()
                ?: return emptyList()
        return files.mapNotNull { f ->
            val sid = f.name.removeSuffix(".ask.json")
            if (load(sid) == null) null else sid
        }
    }

    private fun strings(a: JSONArray?): List<String> {
        if (a == null) return emptyList()
        return (0 until a.length()).mapNotNull { a.optString(it).ifBlank { null } }
    }

    private fun ints(a: JSONArray?): List<Int> {
        if (a == null) return emptyList()
        return (0 until a.length()).map { a.optInt(it) }.filter { it >= 0 }
    }
}
