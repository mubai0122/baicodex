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

// Sentence splitter for the Waifu reply style, where one reply is sent as a burst of short
// bubbles. Pure functions only, no Compose or Android dependency, so every rule below can be
// asserted without a device.
package b.ai.core.pet.say

/** Waifu mode: cuts a whole reply into small fragments and sends them one by one like a person */
object Waifu {
    /** Single fragment cap for the legacy engine; longer sentences are re-cut at commas */
    private const val MAX = 72

    /** End of sentence punctuation; the mark stays on the fragment before the cut */
    private val SENT = Regex("[。！？!?…~\n]")

    /** In-sentence pause used to break an over-long sentence */
    private val COMMA = Regex("[，,、；;：:]")

    /** Single fragment cap for the realistic engine: smaller, so every bubble stays short */
    private const val REAL_MAX = 26

    /** Fence open and close line: three or more backticks or tildes with an optional language tag */
    private val FENCE = Regex("^\\s*(`{3,}|~{3,})")

    /** A table row: a line that starts and ends with a pipe */
    private val TABLE = Regex("^\\s*\\|.*\\|\\s*$")

    /** Display math delimiters. Escaped dollars because Kotlin would read "$" as a template */
    private const val MATH_DOLLAR = "\$\$"
    private const val MATH_OPEN = "\\["
    private const val MATH_CLOSE = "\\]"

    /**
     * Count non overlapping occurrences of a literal token.
     *
     * The math block detection needs a parity count rather than a plain contains: a line like
     * "$$x$$" carries two delimiters and therefore opens and closes on the very same line, while
     * contains would wrongly leave the block open forever.
     */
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
    } //count token

    /** True when the line carries an odd number of display math delimiters, so the state flips */
    private fun mathFlips(line: String): Boolean {
        val n = countOf(line, MATH_DOLLAR) + countOf(line, MATH_OPEN) + countOf(line, MATH_CLOSE)
        return n % 2 == 1
    } //math parity

    /**
     * A stretch of text the splitter must emit as one fragment and never cut.
     *
     * @param text exact text to emit, delimiters included
     * @param kind what produced it, so a failing test names the offending block type
     */
    data class Atom(val text: String, val kind: Kind) {
        enum class Kind { FENCE, TABLE, MATH, PROSE }
    }

    /** Line spans that must stay intact: fenced code, table blocks and display math. */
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
                // Inside display math the delimiter parity is the only thing that can close it,
                // a line that looks like a fence is literal content there
                if (mathFlips(line)) {
                    ranges.add(mathStart..lineEnd)
                    inMath = false
                }
            } else if (fenceStart >= 0) {
                // Inside a fence only its own marker or a longer one closes it
                if (fence != null && fence[0] == fenceMark[0] && fence.length >= fenceMark.length) {
                    ranges.add(fenceStart..lineEnd)
                    fenceStart = -1
                    fenceMark = ""
                }
            } else if (fence != null) {
                fenceStart = lineStart
                fenceMark = fence
                // A fence opening also terminates a table run that ended right before it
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
                // Display math: an odd delimiter count opens or closes the block on this line
                if (mathFlips(line)) {
                    inMath = true
                    mathStart = lineStart
                }
            }
            cursor = lineEnd + 1
        }
        // An unterminated fence or math block still has to be protected: a streaming reply reaches
        // this code with the closing marker not written yet, and cutting inside it is the whole bug
        if (fenceStart >= 0) ranges.add(fenceStart..s.length)
        if (inMath) ranges.add(mathStart..s.length)
        if (tableStart >= 0) ranges.add(tableStart..tableEnd)
        return ranges
    } //protected line spans

    /**
     * Break the reply into atoms: prose runs that may be cut, and protected blocks that may not.
     *
     * Concatenating every atom text in order gives back the original string, which is the
     * invariant that keeps this lossless while streaming.
     */
    fun atoms(text: String): List<Atom> {
        val ranges = protectedRanges(text)
        if (ranges.isEmpty()) return listOf(Atom(text, Atom.Kind.PROSE))
        // Ranges can overlap when a line both closes a fence and looks like a table row, so they
        // are merged before the walk; skipping this produced duplicated fragments in an early cut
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
            // Classify by the first line of the span: a multi line table body does not match the
            // anchored TABLE regex as a whole string and would otherwise fall through to MATH
            val first = body.substringBefore('\n')
            val kind = when {
                FENCE.find(first) != null -> Atom.Kind.FENCE
                TABLE.matches(first) -> Atom.Kind.TABLE
                else -> Atom.Kind.MATH
            }
            out.add(Atom(body, kind))
            at = minOf(r.last + 1, text.length)
        }
        if (at < text.length) out.add(Atom(text.substring(at), Atom.Kind.PROSE))
        return out
    } //atoms

    /** Cut at a separator regex, keeping the separator on the fragment before the cut */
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
    } //cut on punctuation

    /** Legacy engine: split at sentence punctuation, re-break over-long sentences at commas */
    fun split(text: String): List<String> {
        val out = ArrayList<String>()
        cut(text, SENT).forEach { raw ->
            val s = raw.trim()
            if (s.isEmpty()) return@forEach
            if (s.length <= MAX) {
                out.add(s)
                return@forEach
            }
            // Too long: merge comma pieces greedily so each fragment stays under MAX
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
    } //legacy split

    /** Pause between two fragments: characters times typing speed, clamped to 150ms..5s */
    fun gapMs(s: String, msPerChar: Int = 45): Long =
        (s.length.toLong() * msPerChar.toLong()).coerceIn(150L, 5000L) //gap between fragments

    /**
     * Realistic engine: short fragments, commas count as break points.
     *
     * Unlike [split] fragments are never merged back, and a piece that still runs long after the
     * comma pass is hard-cut at [REAL_MAX].
     */
    fun splitReal(text: String): List<String> {
        val out = ArrayList<String>()
        cut(text, SENT).forEach { raw ->
            val s = raw.trim()
            if (s.isEmpty()) return@forEach
            if (s.length <= REAL_MAX) {
                out.add(s)
                return@forEach
            }
            // Long sentence: break at every comma, never merge, hard-cut only what has no comma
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
    } //realistic split

    /**
     * Guarded realistic engine: [splitReal] on the prose runs, protected blocks emitted untouched.
     *
     * A code fence, a table block or a display math block becomes exactly one fragment. This is the
     * mode the default setting points at, because cutting a code block into three bubbles makes the
     * reply unusable while one long bubble is merely less pretty.
     */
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
    } //guarded split

    /**
     * Single entry point for every caller: maps the configured mode onto one of the engines.
     *
     * 0 = no splitting, 1 = legacy, 2 = realistic, everything else = guarded realistic.
     */
    fun splitBy(mode: Int, text: String): List<String> = when (mode) {
        0 -> listOf(text)
        1 -> split(text)
        2 -> splitReal(text)
        else -> splitSafe(text)
    } //split by mode
} //Waifu splitter
