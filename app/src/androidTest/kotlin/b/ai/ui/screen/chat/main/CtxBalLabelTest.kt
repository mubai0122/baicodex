/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-24 04:30:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */
/**
 * Balance capsule label contract: the queried number keeps full strength while the cooldown
 * countdown is dimmed, and the busy or empty states fall back to their placeholder text.
 */
package b.ai.ui.screen.chat.main
import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import b.ai.ui.screen.chat.main.input.balCapsuleLabel
import b.ai.ui.screen.chat.main.input.balCountdownTone
class CtxBalLabelTest {
    // The countdown tone is translucent over the queried number it trails
    @Test
    fun countdownToneIsDimmerThanPrimary() {
        val base = Color(0xFF112233)
        assertTrue(balCountdownTone(base).alpha < base.alpha)
    }
    // While cooling down the label reads value, separator then countdown
    @Test
    fun cooldownLabelKeepsTheNumberAndDimsTheCountdown() {
        val s =
            balCapsuleLabel(
                value = "12.5",
                leftSec = 9,
                busy = false,
                loading = "…",
                tapText = "tap",
                cd = "9 s",
                tone = Color(0x88112233),
            )
        assertEquals("12.5 · 9 s", s.text)
    }
    // Without a stored value the label falls back to the tap hint
    @Test
    fun emptyValueShowsTheTapHint() {
        val s =
            balCapsuleLabel(
                value = "",
                leftSec = 0,
                busy = false,
                loading = "…",
                tapText = "tap",
                cd = "",
                tone = Color.White,
            )
        assertEquals("tap", s.text)
    }
    // A running query shows the loading placeholder instead of a stale number
    @Test
    fun busyShowsTheLoadingText() {
        val s =
            balCapsuleLabel(
                value = "12.5",
                leftSec = 0,
                busy = true,
                loading = "…",
                tapText = "tap",
                cd = "",
                tone = Color.White,
            )
        assertEquals("…", s.text)
    }
}