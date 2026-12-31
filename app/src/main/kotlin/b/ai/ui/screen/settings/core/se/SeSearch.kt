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

package b.ai.ui.screen.settings.core.se

import android.content.Context
import android.icu.text.Transliterator
import java.text.Normalizer
import b.ai.ui.screen.settings.core.SeTextByPage
import b.ai.ui.screen.settings.core.SettingIndex
import b.ai.ui.screen.settings.core.sePage
import b.ai.ui.screen.settings.core.tabIndex

internal data class SeHit(
    val label: String,
    val hint: String,
    val pageId: String?,
    val cat: Int,
    val score: Int = 9,
)

internal object SeSearch {
    private val han: Transliterator? = runCatching {
        Transliterator.getInstance("Han-Latin")
    }
        .getOrNull()
    private val marks = Regex("\\p{M}+")
    private val splitRe = Regex("[^a-z0-9]+")

    private val querySplit = Regex("[\\s，,、；;：:！!？?。.]+")

    private val formatArg = Regex("""%\d*\$?[sdfxXo]|%%""")

    private const val SHORT_LABEL = 36
    private const val HARD_LIMIT = 400

    internal data class Py(val full: String, val head: String)

    private val memo = java.util.concurrent.ConcurrentHashMap<String, Py>()

    internal fun py(text: String): Py {
        memo[text]?.let {
            return it
        }
        val v = pyOf(text)
        if (memo.size < 4096) memo[text] = v
        return v
    }

    private fun pyOf(text: String): Py {
        val t = han ?: return Py("", "")
        val raw = runCatching { t.transliterate(text) }.getOrNull().orEmpty()
        if (raw.isBlank()) return Py("", "")
        val plain = Normalizer.normalize(raw, Normalizer.Form.NFD).replace(marks, "")
        val words = plain.lowercase().split(splitRe).filter { it.isNotBlank() }
        return Py(words.joinToString(""), words.map { it.first() }.joinToString(""))
    }

    internal fun hit(text: String, key: String, kpy: Py?): Int {
        if (text.isBlank()) return -1
        if (text.equals(key, true)) return 0
        if (text.startsWith(key, true)) return 1
        if (text.contains(key, true)) return 2
        if (kpy == null || kpy.full.isBlank()) return -1
        val t = py(text)
        if (t.full.isBlank()) return -1
        if (t.full.startsWith(kpy.full) || t.full.contains(kpy.full)) return 4

        if (kpy.full.length >= 2 && t.head.startsWith(kpy.full)) return 4
        return -1
    }

    private fun usable(text: String): Boolean =
        text.isNotBlank() && text.length <= HARD_LIMIT && !formatArg.containsMatchIn(text)

    private fun scoreOf(label: String, hint: String, tokens: List<Pair<String, Py?>>): Int {
        var total = 0
        for ((tok, kpy) in tokens) {
            var best = oneToken(label, hint, tok, kpy)

            if (best < 0 && tok.length >= 4 && tok.length % 2 == 0 && tok.any { it.code > 127 }) {
                val chunks = tok.chunked(2)
                var acc = 0
                var ok = true
                for (c in chunks) {
                    val s = oneToken(label, hint, c, null)
                    if (s < 0) {
                        ok = false
                        break
                    }
                    acc += s
                }
                if (ok) best = acc
            }
            if (best < 0) return -1
            total += best
        }

        return total + if (label.length > SHORT_LABEL) 3 else 0
    }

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

            val hint =
                listOf(
                        if (e.hintRes != 0) ctx.getString(e.hintRes) else "",
                        e.hintRaw,
                    )
                    .filter { it.isNotBlank() }
                    .joinToString(" ")
            val s = scoreOf(label, hint, tk)
            if (s >= 0) {
                add(SeHit(label, hint, e.pageId, tabIndex(e.tabRes), s))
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
                if (s >= 0) add(SeHit(txt, pageName, pid, page.cat, s + 1))
            }
        }
        return out.sortedWith(compareBy({ it.score }, { it.label.length })).take(limit)
    }
}
