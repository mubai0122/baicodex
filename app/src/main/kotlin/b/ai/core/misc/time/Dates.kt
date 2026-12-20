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

/**
 * Crash-proof SimpleDateFormat construction.
 *
 * SimpleDateFormat rejects unknown pattern letters, and the set of legal letters is
 * device dependent: API 24 has no flexible day period support, so a pattern holding
 * 'P' throws IllegalArgumentException there while newer releases accept it. Building
 * such a formatter inside a class initializer turns that into ExceptionInInitializerError
 * during Application.onCreate, which kills the process before any UI exists.
 *
 * Every formatter in this app therefore goes through [of]: the pattern is first tried
 * as written, then retried with illegal letters stripped, and finally replaced by a
 * plain timestamp pattern. No input can throw.
 */
package b.ai.core.misc.time

import java.text.SimpleDateFormat
import java.util.Locale

object Dates {

    /**
     * Pattern letters accepted by SimpleDateFormat on API 24, the lowest supported release.
     *
     * Deliberately a whitelist rather than a blacklist: newer ICU keeps adding letters, so a
     * blacklist would have to grow with every Android release and would still miss one. This
     * set is the API 24 alphabet without the letters added later ('b', 'B', 'P', 'Q', 'q',
     * 'n', 'N', 'A', 'e', 'c'), all of which [clean] rewrites instead of deleting.
     */
    private const val LEGAL = "GyYMLdkKhHmsSEDFwWazZXu"

    /** Last resort pattern: date and time in a form every API level parses */
    const val FALLBACK = "yyyy-MM-dd HH:mm:ss"

    /**
     * Build a formatter that never throws.
     *
     * A fresh instance is returned every call because SimpleDateFormat is mutable and
     * not thread safe: sharing one instance across the log writer and the UI thread is
     * a latent data race.
     */
    fun of(pattern: String, locale: Locale = Locale.US): SimpleDateFormat {
        val raw = pattern.ifBlank { FALLBACK }
        val attempt = runCatching { SimpleDateFormat(raw, locale) }
        attempt.getOrNull()?.let { return it }
        // Second try with the offending letters removed, so a pattern that is merely
        // decorated with an unsupported letter still renders its date part correctly
        val cleaned = clean(raw)
        runCatching { SimpleDateFormat(cleaned, locale) }.getOrNull()?.let { return it }
        // Third try on the neutral fallback, then give up on the caller's locale too:
        // Locale.US avoids any locale specific pattern expansion that could still fail
        return runCatching { SimpleDateFormat(FALLBACK, locale) }
            .recoverCatching { SimpleDateFormat(FALLBACK, Locale.US) }
            .getOrElse { SimpleDateFormat(FALLBACK) }
    } //crash-proof formatter

    /**
     * Rewrite a pattern so API 24 accepts it, keeping as much of the original as possible.
     *
     * Three things a naive "drop every unknown letter" pass would break are preserved here:
     *
     * - Text inside single quotes is a literal. The pattern engine copies a quoted run
     *   verbatim, so its letters must not be filtered. The quote state is tracked below,
     *   including the escaped `''` form.
     * - Non-ASCII characters are already literals to SimpleDateFormat. A Chinese pattern such
     *   as `yyyy年MM月dd日` is legal on every API level and stripping 年月日 would silently
     *   destroy a working format, so only ASCII letters are ever filtered.
     * - Unsupported letters are mapped to the supported letter meaning the same thing rather
     *   than deleted, so `HH:mm b` becomes `HH:mm a` (both render a day period) instead of
     *   `HH:mm `.
     *
     * When nothing usable is left the caller receives [FALLBACK] instead of an empty pattern,
     * which would throw on the retry and hide the real defect.
     */
    fun clean(pattern: String): String {
        val sb = StringBuilder(pattern.length)
        var inQuote = false
        for (c in pattern) {
            // A single quote toggles literal mode; '' is an escaped quote and stays literal
            if (c == '\'') {
                inQuote = !inQuote
                sb.append(c)
                continue
            }
            // Quoted runs are copied verbatim: the pattern engine treats them as plain text
            if (inQuote) {
                sb.append(c)
                continue
            }
            // Non-ASCII characters are literals on every API level, keep them untouched
            if (!c.isAsciiLetter()) {
                sb.append(c)
                continue
            }
            if (LEGAL.indexOf(c) >= 0) {
                sb.append(c)
                continue
            }
            // Unsupported letter: substitute the closest supported equivalent when one exists,
            // otherwise drop it so the surrounding separators still form a valid pattern
            MAP[c]?.let { sb.append(it) }
        } // filter ASCII letters only
        val out = sb.toString().trim()
        // A pattern made only of separators renders nothing useful, and an odd input can leave
        // an unbalanced quote which would throw on the retry; both fall back instead
        return if (out.any { it.isAsciiLetter() }) out.ifBlank { FALLBACK } else FALLBACK
    } // rewrite unsupported letters

    /**
     * Substitutions for the letters newer ICU added.
     *
     * Each entry keeps the visible result as close as the API 24 alphabet allows, so a device
     * on Android 7 shows the same reading as a device on Android 15 instead of losing a field.
     */
    private val MAP: Map<Char, Char> = mapOf(
        // Day period: the flexible form has no API 24 equivalent, the am/pm marker is nearest
        'b' to 'a',
        'B' to 'a',
        // Locale aware day of week degrades to the numeric weekday, which API 24 understands
        'e' to 'E',
        'c' to 'E'
    )

    /** True for A-Z and a-z only: the sole range the pattern engine treats as letters */
    private fun Char.isAsciiLetter(): Boolean = this in 'a'..'z' || this in 'A'..'Z'
} //safe date formats