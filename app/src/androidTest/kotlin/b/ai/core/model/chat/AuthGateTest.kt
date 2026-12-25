/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-25
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Instrumented tests for the PIN editing rules and the archive password gate.
 *
 * Every password prompt in the app is a six digit PIN, so accepts must be exact and the gate
 * must only open when the switch is on, a hash is stored and no grant still covers the entry.
 */

package b.ai.core.model.chat

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AuthGateTest {

    // The PIN length is fixed at six digits
    @Test
    fun pinLengthIsSix() {
        assertEquals(6, PinLength)
    }

    // Only digits of exactly six characters are accepted
    @Test
    fun acceptsOnlySixDigits() {
        assertTrue(PinCode.accepts("123456"))
        assertTrue(PinCode.accepts("000000"))
        assertFalse(PinCode.accepts("12345"))
        assertFalse(PinCode.accepts("1234567"))
        assertFalse(PinCode.accepts("12345a"))
        assertFalse(PinCode.accepts(""))
    }

    // isDigits refuses an empty string and any non digit character
    @Test
    fun isDigitsRefusesEmptyAndNonDigits() {
        assertTrue(PinCode.isDigits("0"))
        assertFalse(PinCode.isDigits(""))
        assertFalse(PinCode.isDigits("12 34"))
        assertFalse(PinCode.isDigits("12345-"))
    }

    // Appending stops at the PIN length and drops anything that is not a digit
    @Test
    fun appendCapsLengthAndDropsNonDigits() {
        assertEquals("12", PinCode.append("1", '2'))
        assertEquals("1", PinCode.append("1", 'x'))
        assertEquals("123456", PinCode.append("12345", '6'))
        assertEquals("123456", PinCode.append("123456", '7'))
    }

    // Drop last removes one character and is a no-op on an empty value
    @Test
    fun dropLastRemovesOneChar() {
        assertEquals("12345", PinCode.dropLast("123456"))
        assertEquals("", PinCode.dropLast("1"))
        assertEquals("", PinCode.dropLast(""))
    }

    // The dot row progress counts only digits and never exceeds the PIN length
    @Test
    fun filledCountsDigits() {
        assertEquals(0, PinCode.filled(""))
        assertEquals(3, PinCode.filled("123"))
        assertEquals(6, PinCode.filled("123456"))
        assertEquals(2, PinCode.filled("12ab"))
    }

    // The gate is active only when the switch is on and a hash was stored
    @Test
    fun gateIsActiveOnlyWithSwitchAndHash() {
        assertTrue(ArchGate.active(true, "12000:AAA:BBB"))
        assertFalse(ArchGate.active(false, "12000:AAA:BBB"))
        assertFalse(ArchGate.active(true, ""))
        assertFalse(ArchGate.active(true, "   "))
        assertFalse(ArchGate.active(false, ""))
    }

    // An active gate asks for the password unless a grant still covers the entry
    @Test
    fun needsAskDependsOnActiveAndGrant() {
        assertTrue(ArchGate.needsAsk(true, "h", false))
        assertFalse(ArchGate.needsAsk(true, "h", true))
        assertFalse(ArchGate.needsAsk(false, "h", false))
        assertFalse(ArchGate.needsAsk(true, "", false))
    }

    // An exit policy grant never expires by time, it is dropped when the app leaves instead
    @Test
    fun exitPolicyGrantNeverExpiresByTime() {
        assertTrue(ArchGate.grantValid(0L, 0, Long.MAX_VALUE / 2))
        assertTrue(ArchGate.grantValid(0L, -1, Long.MAX_VALUE / 2))
    }

    // A timed grant is valid right away, stale after the deadline and boundaries are inclusive
    @Test
    fun timedGrantExpiresAfterHours() {
        val at = 1_000_000L
        val hour = 3_600_000L
        assertTrue(ArchGate.grantValid(at, 1, at))
        assertTrue(ArchGate.grantValid(at, 1, at + hour))
        assertFalse(ArchGate.grantValid(at, 1, at + hour + 1))
        assertTrue(ArchGate.grantValid(at, 24, at + 24 * hour))
        assertFalse(ArchGate.grantValid(at, 24, at + 24 * hour + 1))
    }

    // Remaining time reports the full span for an exit grant and clamps an expired one to zero
    @Test
    fun grantLeftClampsExpiredToZero() {
        val at = 5_000L
        val hour = 3_600_000L
        assertEquals(Long.MAX_VALUE, ArchGate.grantLeft(at, 0, at + 999_999L))
        assertEquals(hour, ArchGate.grantLeft(at, 1, at))
        assertEquals(hour / 2, ArchGate.grantLeft(at, 1, at + hour / 2))
        assertEquals(0L, ArchGate.grantLeft(at, 1, at + hour + 1))
    }

    // Cancelling the resume gate must fall back, otherwise the chat on screen stays blank
    @Test
    fun cancelFallsBackOnlyForTheChatOnScreen() {
        assertTrue(ArchGate.cancelFallsBack("s-1", "s-1", "#arch_group"))
    }

    // The group ask masks nothing, so cancelling it leaves the screen untouched
    @Test
    fun cancelDoesNotFallBackForTheGroupAsk() {
        assertFalse(ArchGate.cancelFallsBack("#arch_group", "s-1", "#arch_group"))
        assertFalse(ArchGate.cancelFallsBack("#arch_group", null, "#arch_group"))
    }

    // A stale ask for another chat or no ask at all must not restart the session
    @Test
    fun cancelDoesNotFallBackForOtherAsks() {
        assertFalse(ArchGate.cancelFallsBack(null, "s-1", "#arch_group"))
        assertFalse(ArchGate.cancelFallsBack("s-2", "s-1", "#arch_group"))
        assertFalse(ArchGate.cancelFallsBack("s-1", null, "#arch_group"))
    }
}