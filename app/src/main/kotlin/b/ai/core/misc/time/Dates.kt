/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-14 13:10:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.core.misc.time

import java.text.SimpleDateFormat
import java.util.Locale

object Dates {

    private const val LEGAL = "GyYMLdkKhHmsSEDFwWazZXu"

    const val FALLBACK = "yyyy-MM-dd HH:mm:ss"

    fun of(pattern: String, locale: Locale = Locale.US): SimpleDateFormat {
        val raw = pattern.ifBlank { FALLBACK }
        val attempt = runCatching { SimpleDateFormat(raw, locale) }
        attempt.getOrNull()?.let {
            return it
        }

        val cleaned = clean(raw)
        runCatching { SimpleDateFormat(cleaned, locale) }
            .getOrNull()
            ?.let {
                return it
            }

        return runCatching { SimpleDateFormat(FALLBACK, locale) }
            .recoverCatching { SimpleDateFormat(FALLBACK, Locale.US) }
            .getOrElse { SimpleDateFormat(FALLBACK) }
    }

    fun clean(pattern: String): String {
        val sb = StringBuilder(pattern.length)
        var inQuote = false
        for (c in pattern) {

            if (c == '\'') {
                inQuote = !inQuote
                sb.append(c)
                continue
            }

            if (inQuote) {
                sb.append(c)
                continue
            }

            if (!c.isAsciiLetter()) {
                sb.append(c)
                continue
            }
            if (LEGAL.indexOf(c) >= 0) {
                sb.append(c)
                continue
            }

            MAP[c]?.let { sb.append(it) }
        }
        val out = sb.toString().trim()

        return if (out.any { it.isAsciiLetter() }) out.ifBlank { FALLBACK } else FALLBACK
    }

    private val MAP: Map<Char, Char> =
        mapOf(
            'b' to 'a',
            'B' to 'a',
            'e' to 'E',
            'c' to 'E',
        )

    private fun Char.isAsciiLetter(): Boolean = this in 'a'..'z' || this in 'A'..'Z'
}
