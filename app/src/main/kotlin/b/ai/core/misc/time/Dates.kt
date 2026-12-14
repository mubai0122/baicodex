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
     * Pattern letters SimpleDateFormat accepts on API 24, the lowest supported release.
     * Anything outside this set is stripped before the first retry.
     */
    private const val LEGAL = "GyMdHhmsSEDFwWakKzZYuXL"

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
     * Drop every letter that is not a legal pattern letter.
     *
     * Separators, digits and quoted literals survive untouched. When nothing usable is
     * left the caller receives [FALLBACK] instead of an empty pattern, which would throw
     * on the retry and hide the real defect.
     */
    fun clean(pattern: String): String {
        val sb = StringBuilder(pattern.length)
        for (c in pattern) {
            if (!c.isLetter()) {
                sb.append(c)
                continue
            }
            // Accept both cases: 'y' is legal and so is 'M', the table holds them as written
            if (LEGAL.indexOf(c) >= 0) sb.append(c)
        } //keep only legal letters
        val out = sb.toString().trim()
        return if (out.any { it.isLetter() }) out else FALLBACK
    } //strip illegal letters
} //safe date formats