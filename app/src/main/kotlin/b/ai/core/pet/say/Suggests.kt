/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-17
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.core.pet.say

/**
 * Splits the trailing ```options block out of a reply body.
 *
 * The model ends a finished answer with a fenced block tagged `options`, one question per line:
 *
 * ```
 * answer text
 * ```options
 * 这个问题再展开讲讲
 * 给一个最小可跑的例子
 * ```
 * ```
 *
 * The block is protocol, not content: it must never reach the bubble, so this parser removes it
 * from the body and returns the lines separately. Kept as pure functions with no Android
 * dependency so the whole rule set is assertable without a device.
 *
 * Only a block at the very end counts. A mid-reply `options` fence is a code sample the user asked
 * for, and stripping that would silently delete part of the answer.
 */
object Suggests {
    /** Hard cap: three chips fit on one row above the composer, more turns into a second wall */
    const val MAX = 3

    /** Single suggestion cap, long enough for a real question and short enough for a chip */
    const val MAX_LEN = 60

    /** Fence tag that marks the protocol block */
    private const val TAG = "options"

    /** Result of one parse: body without the block, plus the suggestions it carried */
    data class Parsed(val body: String, val suggests: List<String>)

    /**
     * Find the trailing options fence, if any.
     *
     * Returns the index where the block starts, or -1. The scan walks from the end because only the
     * last block counts and a reply may legitimately contain other fences above it.
     */
    private fun openingAt(text: String): Int {
        val lines = text.split("\n")
        // A closing fence is the last non blank line, so the block is the run just above it
        var end = lines.lastIndex
        while (end >= 0 && lines[end].isBlank()) end--
        if (end < 0) return -1
        if (!isFence(lines[end])) return -1
        // Walk up to the opening fence. Any fence met on the way ends the scan: it is either a
        // closing delimiter of an unrelated block or an opener carrying a different tag, and in
        // both cases the run above `end` is not the options block
        var i = end - 1
        while (i >= 0) {
            if (hasFence(lines[i])) return if (tagOf(lines[i]) == TAG) i else -1
            i--
        }
        return -1
    } //trailing options block

    /** Fence run of three or more identical backticks or tildes, null when the line has none */
    private fun runOf(line: String): Char? {
        val t = line.trim()
        if (t.length < 3) return null
        val c = t[0]
        if (c != '`' && c != '~') return null
        val n = t.takeWhile { it == c }.length
        return if (n >= 3) c else null
    } //fence run

    /** True when the line opens or closes a fence, whether or not it carries a language tag */
    private fun hasFence(line: String): Boolean = runOf(line) != null

    /** True when the line is a bare delimiter, the only shape a closing fence may take */
    private fun isFence(line: String): Boolean {
        val c = runOf(line) ?: return false
        return line.trim().all { it == c }
    } //fence delimiter

    /** Language tag of a fence line, lowercased; empty when the fence carries none */
    private fun tagOf(line: String): String {
        val c = runOf(line) ?: return ""
        return line.trim().trim(c).trim().lowercase()
    } //fence tag

    /**
     * Split a reply into its body and its suggestions.
     *
     * The body keeps everything above the block, trailing blank lines trimmed. Lines that are
     * blank, that start with a list marker or that run past [MAX_LEN] are dropped rather than
     * truncated: a half question is worse than no question.
     */
    fun parse(text: String): Parsed {
        val at = openingAt(text)
        if (at < 0) return Parsed(text, emptyList())
        val lines = text.split("\n")
        // Everything above the opening fence is the real answer
        val body = lines.take(at).joinToString("\n").trimEnd()
        // Everything between the opening fence and its closing fence is one suggestion per line
        var close = lines.lastIndex
        while (close > at && lines[close].isBlank()) close--
        val items = ArrayList<String>(MAX)
        for (i in (at + 1) until close) {
            if (items.size >= MAX) break
            val line = clean(lines[i])
            if (line.isNotEmpty()) items.add(line)
        }
        // A block with nothing usable inside is not protocol, so the body goes back untouched
        if (items.isEmpty()) return Parsed(text, emptyList())
        return Parsed(body, items)
    } //parse body and suggestions

    /** Strip list markers and surrounding whitespace, then drop anything unusable */
    private fun clean(raw: String): String {
        var s = raw.trim()
        // Models mix list styles even when told not to; strip the marker rather than the line
        listOf("- ", "* ", "• ").forEach { m ->
            if (s.startsWith(m)) s = s.removePrefix(m).trim()
        }
        // Ordered markers: "1. " / "1) " / "1、"
        val ordered = Regex("^\\d{1,2}\\s*[.)、]\\s*")
        s = ordered.replace(s, "").trim()
        s = s.trim('"', '\'', '「', '」', '『', '』')
        if (s.isEmpty() || s.length > MAX_LEN) return ""
        return s
    } //clean one line
} //follow-up suggestions