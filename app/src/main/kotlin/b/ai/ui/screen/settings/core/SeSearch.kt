/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-12
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.screen.settings.core

import android.content.Context
import android.icu.text.Transliterator
import java.text.Normalizer

internal data class SeHit(
    val label: String,
    val hint: String,
    val pageId: String?,
    val cat: Int,
    val score: Int = 9
)

/**
 * Settings search over the generated page index plus the hand written entry list.
 *
 * Match policy: split the query on whitespace and CJK punctuation, then require every token to
 * land in the entry's label or hint. Each token may match literally or by pinyin full word /
 * initial letters. Descriptions count as searchable text too, so a setting whose title says
 * nothing about what the user typed is still found through its summary line.
 */
internal object SeSearch {
    private val han: Transliterator? = runCatching { Transliterator.getInstance("Han-Latin") }.getOrNull()
    private val marks = Regex("\\p{M}+")
    private val splitRe = Regex("[^a-z0-9]+")

    // Whitespace plus the punctuation people actually type between keywords
    private val querySplit = Regex("[\\s，,、；;：:！!？?。.]+")

    // Runtime templates such as "已导入 %1$s" carry no stable searchable text
    private val formatArg = Regex("""%\d*\$?[sdfxXo]|%%""")

    // Paragraph sized strings stay searchable but rank last, very long ones are skipped
    private const val SHORT_LABEL = 36
    private const val HARD_LIMIT = 400

    internal data class Py(val full: String, val head: String)
    private val memo = java.util.concurrent.ConcurrentHashMap<String, Py>()

    internal fun py(text: String): Py {
        memo[text]?.let { return it }
        val v = pyOf(text)
        if (memo.size < 4096) memo[text] = v
        return v
    }

    // Transliterate Han to Latin, strip the tone marks, then keep both the full and the head letters
    private fun pyOf(text: String): Py {
        val t = han ?: return Py("", "")
        val raw = runCatching { t.transliterate(text) }.getOrNull().orEmpty()
        if (raw.isBlank()) return Py("", "")
        val plain = Normalizer.normalize(raw, Normalizer.Form.NFD).replace(marks, "")
        val words = plain.lowercase().split(splitRe).filter { it.isNotBlank() }
        return Py(words.joinToString(""), words.map { it.first() }.joinToString(""))
    }

    // Best rank for one token against one string, -1 when the string does not contain it
    internal fun hit(text: String, key: String, kpy: Py?): Int {
        if (text.isBlank()) return -1
        if (text.equals(key, true)) return 0
        if (text.startsWith(key, true)) return 1
        if (text.contains(key, true)) return 2
        if (kpy == null || kpy.full.isBlank()) return -1
        val t = py(text)
        if (t.full.isBlank()) return -1
        if (t.full.startsWith(kpy.full) || t.full.contains(kpy.full)) return 4
        // An ascii query such as qdsdk is the head initials of the Han label
        if (kpy.full.length >= 2 && t.head.startsWith(kpy.full)) return 4
        return -1
    }

    // Strings with a format placeholder or beyond the hard limit cannot be shown as a hit label
    private fun usable(text: String): Boolean =
        text.isNotBlank() && text.length <= HARD_LIMIT && !formatArg.containsMatchIn(text)

    // Every token must hit the label or the hint, the worst token decides the combined rank
    private fun scoreOf(label: String, hint: String, tokens: List<Pair<String, Py?>>): Int {
        var total = 0
        for ((tok, kpy) in tokens) {
            var best = oneToken(label, hint, tok, kpy)
            // People type run together keywords such as 默认会话, so an even length Han token that misses
            // as one substring is retried as 2 char chunks, every chunk must hit the same entry
            if (best < 0 && tok.length >= 4 && tok.length % 2 == 0 && tok.any { it.code > 127 }) {
                val chunks = tok.chunked(2)
                var acc = 0
                var ok = true
                for (c in chunks) {
                    val s = oneToken(label, hint, c, null)
                    if (s < 0) { ok = false; break }
                    acc += s
                }
                if (ok) best = acc
            }
            if (best < 0) return -1
            total += best
        }
        // Descriptions are useful but should sort below short titles
        return total + if (label.length > SHORT_LABEL) 3 else 0
    }

    // Single token rank against the label and hint pair
    private fun oneToken(label: String, hint: String, tok: String, kpy: Py?): Int {
        val a = hit(label, tok, kpy)
        val b = if (hint.isBlank()) -1 else hit(hint, tok, kpy)
        return when {
            a >= 0 && b >= 0 -> minOf(a, b + 2)
            a >= 0 -> a
            b >= 0 -> b + 2
            else -> -1
        }
    }

    internal fun search(ctx: Context, q: String, limit: Int = 60): List<SeHit> {
        val tokens = q.trim().split(querySplit).filter { it.isNotBlank() }
        if (tokens.isEmpty()) return emptyList()
        val tk = tokens.map { it to if (it.all { c -> c.code < 128 }) py(it) else null }
        val out = ArrayList<SeHit>()

        fun add(h: SeHit) {
            if (out.any { it.label == h.label && it.pageId == h.pageId }) return
            out.add(h)
        }

        for (e in SettingIndex) {
            val label = ctx.getString(e.labelRes)
            // Both the resource hint and the hand written keyword hint are searchable, a page
            // entry carries hintRes for display and hintRaw for synonyms so neither can be lost
            val hint = listOf(
                if (e.hintRes != 0) ctx.getString(e.hintRes) else "",
                e.hintRaw
            ).filter { it.isNotBlank() }.joinToString(" ")
            val s = scoreOf(label, hint, tk)
            if (s >= 0) {
                add(SeHit(label, hint, e.pageId, tabIndex(e.tabRes), s)) // hand written index
            }
        }

        for ((pid, res) in SeTextByPage) {
            val page = sePage(pid) ?: continue
            val pageName = ctx.getString(page.titleRes)
            val sub = if (page.subRes != 0) ctx.getString(page.subRes) else ""
            val ps = scoreOf(pageName, sub, tk)
            if (ps >= 0) add(SeHit(pageName, sub, pid, page.cat, ps))
            for (r in res) {
                val txt = runCatching { ctx.getString(r) }.getOrNull().orEmpty()
                if (!usable(txt)) continue
                val s = scoreOf(txt, pageName, tk)
                if (s >= 0) add(SeHit(txt, pageName, pid, page.cat, s + 1)) // generated page text
            }
        }
        return out.sortedWith(compareBy({ it.score }, { it.label.length })).take(limit)
    }
}