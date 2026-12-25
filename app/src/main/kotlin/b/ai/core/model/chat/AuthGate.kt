/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-25 01:20:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.core.model.chat

// Every password of this app is a six digit PIN typed on the glass keypad
internal const val PinLength = 6

/** Pure PIN editing rules shared by the keypad and the tests */
internal object PinCode {

    fun isDigits(s: String): Boolean = s.isNotEmpty() && s.all { it in '0'..'9' }

    // A usable PIN is exactly six digits, anything else is refused before hashing
    fun accepts(s: String): Boolean = s.length == PinLength && isDigits(s)

    // Appends one typed digit; the value is capped at the PIN length and non digits are dropped
    fun append(cur: String, digit: Char): String {
        if (cur.length >= PinLength || digit !in '0'..'9') return cur
        return cur + digit
    }

    fun dropLast(cur: String): String = if (cur.isEmpty()) cur else cur.dropLast(1)

    // Progress of the dot row, 0..PinLength
    fun filled(cur: String): Int = cur.count { it in '0'..'9' }.coerceAtMost(PinLength)
}

/**
 * Archive password gate rules. The archive switch turns the gate on, but only a stored hash makes
 * it effective: a switch with no password never locks anything. When active the archive group and
 * every archived chat ask for the PIN unless a grant from a previous entry is still valid.
 */
internal object ArchGate {

    // Cache keys used for the password hash and the switch
    fun active(on: Boolean, hash: String): Boolean = on && hash.isNotBlank()

    fun needsAsk(on: Boolean, hash: String, granted: Boolean): Boolean = active(on, hash) && !granted

    // A grant with hours 0 lives until the app leaves the foreground; otherwise it expires on time
    fun grantValid(at: Long, hours: Int, now: Long): Boolean {
        if (hours <= 0) return true
        return now - at <= hours * 3_600_000L
    }

    // Remaining milliseconds of a timed grant, 0 when exit policy or already expired
    fun grantLeft(at: Long, hours: Int, now: Long): Long {
        if (hours <= 0) return Long.MAX_VALUE
        val left = hours * 3_600_000L - (now - at)
        return if (left < 0L) 0L else left
    }

    // Cancelling the archive dialog only falls back when it was hiding the chat on screen; the
    // group ask has nothing masked behind it, so dropping it must leave the screen untouched
    fun cancelFallsBack(ask: String?, sid: String?, groupAsk: String): Boolean =
        ask != null && ask != groupAsk && ask == sid
}