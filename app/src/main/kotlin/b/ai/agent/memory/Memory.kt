/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:03
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.agent.memory

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import b.ai.agent.run.prompt.PromptI18n
import b.ai.core.data.db.Repo
import b.ai.core.misc.state.MainState
import b.ai.net.api.llm.text

data class MemRow(val id: Long, val text: String, val at: Long)

object Memory {
    var rows by MainState<List<MemRow>>(emptyList())
        private set

    fun init() {
        rows = runCatching { Repo.memoryList() }.getOrDefault(emptyList())
    }

    fun reload() {
        runCatching { Repo.memoryList() }.getOrNull()?.let { rows = it }
    }

    fun add(text: String, sessionId: String): Boolean {
        val t = text.trim().replace("\n", " ")
        if (t.isEmpty()) return false
        if (rows.any { it.text == t }) return false
        val ok = runCatching { Repo.memoryAdd(t.take(500), sessionId) }.getOrDefault(false)
        if (ok) reload()
        return ok
    }

    fun delete(id: Long) {
        runCatching { Repo.memoryDelete(id) }
        reload()
    }

    fun clear() {
        runCatching { Repo.memoryClear() }
        rows = emptyList()
    }

    fun prompt(limit: Int = 0): String {
        if (rows.isEmpty()) return ""
        val take = if (limit <= 0) rows.size else limit.coerceAtMost(rows.size)
        val head = PromptI18n.pick("mem.head")
        val sb = StringBuilder(head).append("\n")
        rows.take(take).forEach { sb.append("- ").append(it.text).append('\n') }
        if (take < rows.size) {
            val rest =
                PromptI18n.render(
                    PromptI18n.pick("mem.rest"),
                    mapOf("n" to (rows.size - take).toString()),
                )
            sb.append("- ").append(rest).append("\n")
        }
        return sb.toString()
    }

    private fun tokens(s: String): Set<String> {
        val out = LinkedHashSet<String>()
        Regex("[a-z0-9_]{2,}").findAll(s.lowercase()).forEach { out.add(it.value) }
        Regex("[\\u3400-\\u4dbf\\u4e00-\\u9fff]+").findAll(s).forEach { m ->
            val run = m.value
            if (run.length == 1) out.add(run)
            else for (i in 0 until run.length - 1) out.add(run.substring(i, i + 2))
        }
        return out
    }

    fun search(q: String, limit: Int = 20): List<MemRow> {
        val toks = tokens(q)
        if (toks.isEmpty() || rows.isEmpty()) return emptyList()
        val docs = rows.map { it to tokens(it.text) }
        val df = HashMap<String, Int>()
        docs.forEach { (_, set) -> set.forEach { df[it] = (df[it] ?: 0) + 1 } }
        val n = docs.size.toDouble()
        val now = System.currentTimeMillis()
        val hit = ArrayList<Pair<MemRow, Double>>()
        docs.forEach doc@{ (row, set) ->
            var s = 0.0
            var cover = 0
            toks.forEach { t ->
                if (set.contains(t)) {
                    s += Math.log(1.0 + n / (1.0 + (df[t] ?: 0)))
                    cover++
                }
            }
            if (s <= 0.0) return@doc
            s *= 1.0 + cover.toDouble() / toks.size
            s /= 1.0 + row.text.length / 200.0
            val days = (now - row.at) / 86400000.0
            s *= 1.0 + 0.25 * Math.exp(-days / 90.0)
            hit.add(row to s)
        }
        return hit.sortedByDescending { it.second }.take(limit.coerceIn(1, 50)).map { it.first }
    }
}
