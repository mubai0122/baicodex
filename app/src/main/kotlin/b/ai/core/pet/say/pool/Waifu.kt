/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:09
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.core.pet.say.pool

object Waifu {

    private const val MAX = 72

    private val SENT = Regex("[。！？!?…~\n]")

    private val COMMA = Regex("[，,、；;：:]")

    private const val REAL_MAX = 26

    private val FENCE = Regex("^\\s*(`{3,}|~{3,})")

    private val TABLE = Regex("^\\s*\\|.*\\|\\s*$")

    private const val MATH_DOLLAR = "\$\$"
    private const val MATH_OPEN = "\\["
    private const val MATH_CLOSE = "\\]"

    private fun countOf(s: String, token: String): Int {
        var i = 0
        var n = 0
        while (i <= s.length - token.length) {
            val k = s.indexOf(token, i)
            if (k < 0) break
            n++
            i = k + token.length
        }
        return n
    }

    private fun mathFlips(line: String): Boolean {
        val n = countOf(line, MATH_DOLLAR) + countOf(line, MATH_OPEN) + countOf(line, MATH_CLOSE)
        return n % 2 == 1
    }

    data class Atom(val text: String, val kind: Kind) {
        enum class Kind {
            FENCE,
            TABLE,
            MATH,
            PROSE,
        }
    }

    private fun protectedRanges(s: String): List<IntRange> {
        val ranges = ArrayList<IntRange>()
        val lines = s.split("\n")
        var cursor = 0
        var fenceStart = -1
        var fenceMark = ""
        var tableStart = -1
        var tableEnd = -1
        var mathStart = -1
        var inMath = false
        for (line in lines) {
            val lineStart = cursor
            val lineEnd = cursor + line.length
            val fence = FENCE.find(line)?.groupValues?.get(1)
            if (inMath) {

                if (mathFlips(line)) {
                    ranges.add(mathStart..lineEnd)
                    inMath = false
                }
            } else if (fenceStart >= 0) {

                if (fence != null && fence[0] == fenceMark[0] && fence.length >= fenceMark.length) {
                    ranges.add(fenceStart..lineEnd)
                    fenceStart = -1
                    fenceMark = ""
                }
            } else if (fence != null) {
                fenceStart = lineStart
                fenceMark = fence

                if (tableStart >= 0) {
                    ranges.add(tableStart..tableEnd)
                    tableStart = -1
                }
            } else {
                val isTable = TABLE.matches(line)
                if (isTable && tableStart < 0) tableStart = lineStart
                if (isTable) tableEnd = lineEnd
                if (!isTable && tableStart >= 0) {
                    ranges.add(tableStart..tableEnd)
                    tableStart = -1
                }

                if (mathFlips(line)) {
                    inMath = true
                    mathStart = lineStart
                }
            }
            cursor = lineEnd + 1
        }

        if (fenceStart >= 0) ranges.add(fenceStart..s.length)
        if (inMath) ranges.add(mathStart..s.length)
        if (tableStart >= 0) ranges.add(tableStart..tableEnd)
        return ranges
    }

    fun atoms(text: String): List<Atom> {
        val ranges = protectedRanges(text)
        if (ranges.isEmpty()) return listOf(Atom(text, Atom.Kind.PROSE))

        val merged = ArrayList<IntRange>()
        for (r in ranges.sortedBy { it.first }) {
            val last = merged.lastOrNull()
            if (last != null && r.first <= last.last + 1) {
                merged[merged.lastIndex] = last.first..maxOf(last.last, r.last)
            } else {
                merged.add(r)
            }
        }
        val out = ArrayList<Atom>()
        var at = 0
        for (r in merged) {
            if (r.first > at) out.add(Atom(text.substring(at, r.first), Atom.Kind.PROSE))
            val body = text.substring(r.first, minOf(r.last + 1, text.length))

            val first = body.substringBefore('\n')
            val kind =
                when {
                    FENCE.find(first) != null -> Atom.Kind.FENCE
                    TABLE.matches(first) -> Atom.Kind.TABLE
                    else -> Atom.Kind.MATH
                }
            out.add(Atom(body, kind))
            at = minOf(r.last + 1, text.length)
        }
        if (at < text.length) out.add(Atom(text.substring(at), Atom.Kind.PROSE))
        return out
    }

    private fun cut(s: String, sep: Regex): List<String> {
        val out = ArrayList<String>()
        var last = 0
        sep.findAll(s).forEach { m ->
            val end = m.range.last + 1
            if (end > last) {
                out.add(s.substring(last, end))
                last = end
            }
        }
        if (last < s.length) out.add(s.substring(last))
        return out
    }

    fun split(text: String): List<String> {
        val out = ArrayList<String>()
        cut(text, SENT).forEach { raw ->
            val s = raw.trim()
            if (s.isEmpty()) return@forEach
            if (s.length <= MAX) {
                out.add(s)
                return@forEach
            }

            val buf = StringBuilder()
            cut(s, COMMA).forEach { piece ->
                if (buf.isNotEmpty() && buf.length + piece.length > MAX) {
                    out.add(buf.toString().trim())
                    buf.setLength(0)
                }
                buf.append(piece)
            }
            if (buf.isNotBlank()) out.add(buf.toString().trim())
        }
        val clean = out.filter { it.isNotBlank() }
        return clean.ifEmpty { listOf(text.trim()) }
    }

    fun gapMs(s: String, msPerChar: Int = 45): Long =
        (s.length.toLong() * msPerChar.toLong()).coerceIn(150L, 5000L)

    fun splitReal(text: String): List<String> {
        val out = ArrayList<String>()
        cut(text, SENT).forEach { raw ->
            val s = raw.trim()
            if (s.isEmpty()) return@forEach
            if (s.length <= REAL_MAX) {
                out.add(s)
                return@forEach
            }

            cut(s, COMMA).forEach { piece ->
                val t = piece.trim()
                if (t.isEmpty()) return@forEach
                if (t.length <= REAL_MAX) {
                    out.add(t)
                } else {
                    t.chunked(REAL_MAX).forEach { c -> if (c.isNotBlank()) out.add(c.trim()) }
                }
            }
        }
        val clean = out.filter { it.isNotBlank() }
        return clean.ifEmpty { listOf(text.trim()) }
    }

    fun splitSafe(text: String): List<String> {
        val out = ArrayList<String>()
        atoms(text).forEach { a ->
            if (a.kind == Atom.Kind.PROSE) {
                out.addAll(splitReal(a.text))
            } else {
                val t = a.text.trim()
                if (t.isNotEmpty()) out.add(t)
            }
        }
        val clean = out.filter { it.isNotBlank() }
        return clean.ifEmpty { listOf(text.trim()) }
    }

    fun splitBy(mode: Int, text: String): List<String> =
        when (mode) {
            0 -> listOf(text)
            1 -> split(text)
            2 -> splitReal(text)
            else -> splitSafe(text)
        }
}
