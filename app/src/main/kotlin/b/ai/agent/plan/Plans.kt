/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-26
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.agent.plan
import android.content.Context
import b.ai.core.cfg.app.Cfg
import b.ai.core.cfg.io.Prefs
import b.ai.core.misc.state.MainState
import org.json.JSONArray
import org.json.JSONObject
// Status token of one secondary plan entry
object PlanStatus {
    const val PENDING = "pending"
    const val DOING = "doing"
    const val DONE = "done"
    // Normalise a user supplied word onto one of the three tokens, empty when nothing matches
    fun parse(raw: String): String {
        val t = raw.trim().lowercase()
        if (t.isEmpty()) return ""
        return when {
            t == PENDING ||
                t.contains("待") ||
                t.contains("pend") ||
                t.contains("todo") ||
                t.contains("wait") -> PENDING
            t == DOING ||
                t.contains("进行") ||
                t.contains("doing") ||
                t.contains("progress") ||
                t.contains("active") -> DOING
            t == DONE ||
                t.contains("完成") ||
                t.contains("done") ||
                t.contains("finish") ||
                t.contains("complete") -> DONE
            else -> ""
        }
    }
    // Short label used in tool replies and fallback text
    fun name(token: String): String =
        when (token) {
            PENDING -> "待完成"
            DOING -> "进行中"
            DONE -> "已完成"
            else -> token
        }
}
// One secondary entry under a plan
data class PlanStep(
    val id: String,
    val title: String,
    val status: String = PlanStatus.PENDING,
    val at: Long = 0L,
) {
    val done: Boolean
        get() = status == PlanStatus.DONE
    val doing: Boolean
        get() = status == PlanStatus.DOING
}
// One first level plan together with its secondary entries
data class Plan(
    val id: String,
    val title: String,
    val steps: List<PlanStep> = emptyList(),
    val closed: Boolean = false,
    val at: Long = 0L,
    // Chat session this plan belongs to, empty for plans written before the binding existed
    val sessionId: String = "",
) {
    val total: Int
        get() = steps.size
    val doneCount: Int
        get() = steps.count { it.status == PlanStatus.DONE }
    // Aggregate status the rail paints on the first level row
    val status: String
        get() =
            when {
                steps.isEmpty() -> PlanStatus.PENDING
                steps.all { it.status == PlanStatus.DONE } -> PlanStatus.DONE
                steps.any { it.status == PlanStatus.DOING || it.status == PlanStatus.DONE } ->
                    PlanStatus.DOING
                else -> PlanStatus.PENDING
            }
}
object Plans {
    private const val KEY = "plans"
    private const val KEY_SEQ = "plan_seq"
    const val MAX_PLANS = 40
    const val MAX_STEPS = 24
    private val cache = MainState<List<Plan>>(emptyList())
    private var sp: Prefs? = null

    @Volatile private var seq = 0

    // Session the call belongs to, the main run overrides it while it holds the tool gate
    @Volatile var sidSrc: () -> String? = { b.ai.agent.run.Agent.curSid() }

    // Chat session every default argument reads, the rail paints exactly this session
    fun curSess(): String = sidSrc().orEmpty()

    val list: List<Plan>
        get() = cache.value
    // Plans written before the session binding carry no session id. The first chat that looks at
    // them claims them, so an upgraded install keeps showing its plans instead of an empty rail
    // while the same plan never appears in two chats at once.
    private fun claim(sess: String) {
        if (sess.isEmpty()) return
        if (cache.value.none { it.sessionId.isEmpty() }) return
        cache.value = cache.value.map { if (it.sessionId.isEmpty()) it.copy(sessionId = sess) else it }
        save()
    }
    // Plans of one chat session that are still open, the rail paints exactly these
    fun active(sess: String = curSess()): List<Plan> {
        claim(sess)
        return cache.value.filter { !it.closed && it.sessionId == sess }
    }
    // Rail hidden flag of one chat session, kept in prefs so a restart hides the same chats
    fun hidden(sess: String = curSess()): Boolean = sess.isNotEmpty() && sess in hiddenSet()
    fun hide(sess: String = curSess()) {
        if (sess.isEmpty()) return
        val set = hiddenSet()
        if (set.add(sess)) Cfg.planHiddenSids = set.joinToString("\n")
    }
    fun show(sess: String = curSess()) {
        if (sess.isEmpty()) return
        val set = hiddenSet()
        if (set.remove(sess)) Cfg.planHiddenSids = set.joinToString("\n")
    }
    private fun hiddenSet(): MutableSet<String> =
        Cfg.planHiddenSids.split('\n').filter { it.isNotBlank() }.toMutableSet()
    fun init(c: Context) {
        if (sp != null) return
        val p = Prefs.get(c)
        sp = p
        seq = runCatching { p.getString(KEY_SEQ, "0")?.toIntOrNull() ?: 0 }.getOrDefault(0)
        cache.value = runCatching { parse(p.getString(KEY, "")) }.getOrDefault(emptyList())
    }
    // Drop the in memory cache and read the store again, the restart path every test needs
    internal fun reload(c: Context) {
        sp = null
        cache.value = emptyList()
        init(c)
    }
    private fun parse(raw: String?): List<Plan> {
        if (raw.isNullOrBlank()) return emptyList()
        val arr = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
        val out = ArrayList<Plan>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val id = o.optString("id").trim()
            if (id.isEmpty()) continue
            out +=
                Plan(
                    id = id,
                    title = o.optString("title"),
                    steps = stepsFrom(o.optJSONArray("steps")),
                    closed = o.optBoolean("closed", false),
                    at = o.optLong("at", 0L),
                    sessionId = o.optString("sid").trim(),
                )
        }
        return out
    }
    private fun stepsFrom(arr: JSONArray?): List<PlanStep> {
        if (arr == null) return emptyList()
        val out = ArrayList<PlanStep>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val id = o.optString("id").trim()
            if (id.isEmpty()) continue
            val status = PlanStatus.parse(o.optString("status")).ifBlank { PlanStatus.PENDING }
            out +=
                PlanStep(
                    id = id,
                    title = o.optString("title"),
                    status = status,
                    at = o.optLong("at", 0L),
                )
        }
        return out
    }
    private fun save() {
        val arr = JSONArray()
        cache.value.forEach { p ->
            val steps = JSONArray()
            p.steps.forEach { s ->
                steps.put(
                    JSONObject()
                        .put("id", s.id)
                        .put("title", s.title)
                        .put("status", s.status)
                        .put("at", s.at),
                )
            }
            arr.put(
                JSONObject()
                    .put("id", p.id)
                    .put("title", p.title)
                    .put("closed", p.closed)
                    .put("at", p.at)
                    .put("sid", p.sessionId)
                    .put("steps", steps),
            )
        }
        sp?.edit()?.putString(KEY, arr.toString())?.putString(KEY_SEQ, seq.toString())?.apply()
    }
    private fun replace(p: Plan) {
        cache.value = cache.value.map { if (it.id == p.id) p else it }
        save()
    }
    fun byId(id: String): Plan? = cache.value.firstOrNull { it.id.equals(id.trim(), true) }
    fun stepOf(id: String): PlanStep? =
        cache.value.asSequence().flatMap { it.steps.asSequence() }.firstOrNull {
            it.id.equals(id.trim(), true)
        }
    // Create a plan and its secondary entries, every entry starts as pending.
    // The plan remembers the chat session that asked for it so other chats never see it.
    fun create(
        title: String,
        steps: List<String>,
        now: Long = System.currentTimeMillis(),
        sess: String = curSess(),
    ): Plan {
        seq += 1
        val id = "P" + seq
        val clean = steps.map { it.trim() }.filter { it.isNotEmpty() }.take(MAX_STEPS)
        val items =
            clean.mapIndexed { i, t ->
                PlanStep(id = id + "-" + (i + 1), title = t, status = PlanStatus.PENDING, at = now)
            }
        val plan =
            Plan(
                id = id,
                title = title.trim().ifBlank { "计划" + seq },
                steps = items,
                closed = false,
                at = now,
                sessionId = sess,
            )
        cache.value = (cache.value + plan).takeLast(MAX_PLANS)
        save()
        return plan
    }
    // Look a plan up inside one session only, cross session ids read as unknown
    fun byIdIn(id: String, sess: String = curSess()): Plan? =
        byId(id)?.takeIf { it.sessionId == sess }
    // Append one more secondary entry to an existing plan
    fun addStep(planId: String, title: String, now: Long = System.currentTimeMillis()): PlanStep? {
        val p = byId(planId) ?: return null
        val t = title.trim()
        if (t.isEmpty() || p.steps.size >= MAX_STEPS) return null
        val s =
            PlanStep(
                id = p.id + "-" + (p.steps.size + 1),
                title = t,
                status = PlanStatus.PENDING,
                at = now,
            )
        replace(p.copy(steps = p.steps + s))
        return s
    }
    // Apply a status to one entry, or to every entry when the id is the plan itself.
    // Returns the number of touched entries, zero when the plan has no entries, minus one
    // when the id is unknown.
    fun setStatus(id: String, status: String, sess: String = curSess()): Int {
        val key = id.trim()
        if (key.isEmpty()) return -1
        val plan = byIdIn(key, sess)
        if (plan != null) {
            if (plan.steps.isEmpty()) return 0
            replace(plan.copy(steps = plan.steps.map { it.copy(status = status) }))
            return plan.steps.size
        }
        val owner =
            cache.value.firstOrNull { p ->
                p.sessionId == sess && p.steps.any { it.id.equals(key, true) }
            } ?: return -1
        replace(
            owner.copy(
                steps =
                    owner.steps.map {
                        if (it.id.equals(key, true)) it.copy(status = status) else it
                    },
            ),
        )
        return 1
    }
    // Close or reopen a plan, closed plans keep their data but leave the rail
    fun close(id: String, closed: Boolean = true, sess: String = curSess()): Boolean {
        val p = byIdIn(id, sess) ?: return false
        if (p.closed == closed) return true
        replace(p.copy(closed = closed))
        return true
    }
    // Keyword search across plan ids, titles and secondary entries, one session only
    fun find(keyword: String, sess: String = curSess()): List<Plan> {
        val kw = keyword.trim().lowercase()
        val own = cache.value.filter { it.sessionId == sess }
        if (kw.isEmpty()) return own
        return own.filter { p ->
            p.id.lowercase().contains(kw) ||
                p.title.lowercase().contains(kw) ||
                p.steps.any { it.title.lowercase().contains(kw) || it.id.lowercase().contains(kw) }
        }
    }
    fun clear() {
        cache.value = emptyList()
        seq = 0
        save()
    }
}