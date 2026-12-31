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

package b.ai.core.pet.say.pool

object Suggests {

    const val MAX = 3

    const val MAX_LEN = 60

    private const val TAG = "options"

    data class Parsed(val body: String, val suggests: List<String>)

    private fun openingAt(text: String): Int {
        val lines = text.split("\n")

        var end = lines.lastIndex
        while (end >= 0 && lines[end].isBlank()) end--
        if (end < 0) return -1
        if (!isFence(lines[end])) return -1

        var i = end - 1
        while (i >= 0) {
            if (hasFence(lines[i])) return if (tagOf(lines[i]) == TAG) i else -1
            i--
        }
        return -1
    }

    private fun runOf(line: String): Char? {
        val t = line.trim()
        if (t.length < 3) return null
        val c = t[0]
        if (c != '`' && c != '~') return null
        val n = t.takeWhile { it == c }.length
        return if (n >= 3) c else null
    }

    private fun hasFence(line: String): Boolean = runOf(line) != null

    private fun isFence(line: String): Boolean {
        val c = runOf(line) ?: return false
        return line.trim().all { it == c }
    }

    private fun tagOf(line: String): String {
        val c = runOf(line) ?: return ""
        return line.trim().trim(c).trim().lowercase()
    }

    fun parse(text: String): Parsed {
        val at = openingAt(text)
        if (at < 0) return Parsed(text, emptyList())
        val lines = text.split("\n")

        val body = lines.take(at).joinToString("\n").trimEnd()

        var close = lines.lastIndex
        while (close > at && lines[close].isBlank()) close--
        val items = ArrayList<String>(MAX)
        for (i in (at + 1) until close) {
            if (items.size >= MAX) break
            val line = clean(lines[i])
            if (line.isNotEmpty()) items.add(line)
        }

        if (items.isEmpty()) return Parsed(text, emptyList())
        return Parsed(body, items)
    }

    private fun clean(raw: String): String {
        var s = raw.trim()

        listOf("- ", "* ", "• ").forEach { m ->
            if (s.startsWith(m)) s = s.removePrefix(m).trim()
        }

        val ordered = Regex("^\\d{1,2}\\s*[.)、]\\s*")
        s = ordered.replace(s, "").trim()
        s = s.trim('"', '\'', '「', '」', '『', '』')
        if (s.isEmpty() || s.length > MAX_LEN) return ""
        return s
    }
}
