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

/**
 * Persisted ask_user panels.
 *
 * A question raised by the model lives in memory only: `Agent.ask` points at the pending
 * AskReq and the whole turn is parked on its deferred. Killing the process, or cancelling
 * the turn, drops that object and the user loses both the question and anything already
 * ticked in it. This store closes that hole by writing one JSON file per session while the
 * sheet is open, so the panel can be rebuilt on the next launch.
 *
 * Two outcomes are possible once the panel comes back, and they differ by whether the
 * original turn is still alive:
 *
 * - The turn is still parked on its deferred (backgrounded for a few minutes, process
 *   intact): the answer completes that deferred and the model resumes where it stopped.
 * - The turn is gone (process restarted, or the user stopped it): the answer becomes a
 *   normal user message and starts a fresh turn, so the model still receives it.
 *
 * Files live next to the chat drafts at `drafts/<sid>.ask.json` and share their expiry
 * window, because a stale question is worse than no question.
 */
package b.ai.core.cfg.io

import b.ai.core.cfg.app.Cfg
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

object AskDrafts {

    /** 待答问题目录：与聊天草稿同一个 drafts/ */
    private fun dir(): File = File(Paths.base(), "drafts")

    private fun file(sid: String): File = File(dir(), "$sid.ask.json")

    /**
     * One question as the sheet needs to rebuild it.
     *
     * @param picked selected option indexes, restored as the ticked chips
     * @param custom text typed into the "fill it myself" field
     * @param customOn whether that custom row is expanded
     */
    data class Q(
        val title: String,
        val options: List<String>,
        val multi: Boolean,
        val other: Boolean,
        val must: Boolean,
        val picked: List<Int> = emptyList(),
        val custom: String = "",
        val customOn: Boolean = false
    )

    /**
     * One pending panel: the questions plus where the user was standing in it.
     *
     * @param id nonce of the raising turn, used to decide whether the live AskReq matches
     * @param page the page the sheet was showing
     */
    data class Panel(
        val id: String,
        val questions: List<Q>,
        val page: Int = 0,
        val at: Long = 0L
    ) {
        /** A panel without questions cannot be rendered, treat it as absent */
        fun empty(): Boolean = questions.isEmpty()
    }

    /** Read back the panel of one session; missing, expired or broken all mean absent */
    fun load(sid: String): Panel? {
        if (sid.isBlank()) return null
        val f = file(sid)
        if (!f.isFile) return null
        val p = runCatching {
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
                        customOn = q.optBoolean("custom_on", false)
                    )
                )
            }
            Panel(
                id = o.optString("id"),
                questions = qs,
                page = o.optInt("page", 0),
                at = o.optLong("at")
            )
        }.getOrNull() ?: return null
        if (p.empty()) {
            runCatching { f.delete() }
            return null
        }
        // Expiry mirrors the chat drafts: the same switch decides how long a question may wait
        val days = Cfg.draftDays
        if (days > 0 && p.at > 0 && System.currentTimeMillis() - p.at > days * 86_400_000L) {
            runCatching { f.delete() }
            return null
        }
        // The switch may have been turned off after the panel was written
        if (!Cfg.askDraft) {
            runCatching { f.delete() }
            return null
        }
        // A restored page index can point past the end if the model changed the question list
        return if (p.page in p.questions.indices) p else p.copy(page = 0)
    } //读待答问题

    /** Persist one panel; called on every edit so a kill mid answer loses nothing */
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
                    .put("custom_on", q.customOn)
            )
        }
        val o = JSONObject()
            .put("id", panel.id)
            .put("questions", arr)
            .put("page", panel.page)
            .put("at", if (panel.at > 0L) panel.at else System.currentTimeMillis())
        runCatching {
            dir().mkdirs()
            f.writeText(o.toString())
        }
    } //写待答问题

    /** Drop the panel: called once it is answered, skipped or abandoned */
    fun clear(sid: String) {
        if (sid.isBlank()) return
        runCatching { file(sid).delete() }
    } //删待答问题

    /** Session ids holding a persisted panel, used by the session list badge */
    fun pendingSids(): List<String> {
        val files = runCatching { dir().listFiles { f -> f.name.endsWith(".ask.json") } }.getOrNull()
            ?: return emptyList()
        return files.mapNotNull { f ->
            val sid = f.name.removeSuffix(".ask.json")
            if (load(sid) == null) null else sid
        }
    } //有未答问题的会话

    private fun strings(a: JSONArray?): List<String> {
        if (a == null) return emptyList()
        return (0 until a.length()).mapNotNull { a.optString(it).ifBlank { null } }
    } //JSON 数组 → 字符串列表

    private fun ints(a: JSONArray?): List<Int> {
        if (a == null) return emptyList()
        return (0 until a.length()).map { a.optInt(it) }.filter { it >= 0 }
    } //JSON 数组 → 下标列表
} //待答问题草稿