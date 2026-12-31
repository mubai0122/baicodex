/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-29 14:24:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Pins the shared opacity math behind the card face. The rating star row is an inner card face and
 * has to fade with the card opacity setting, which it only does when it goes through the same
 * multiplier every other card uses.
 */
package b.ai.ui.theme

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CardFaceAlphaTest {

    // A fully opaque card keeps the base alpha untouched
    @Test
    fun fullCardAlphaKeepsTheBase() {
        assertEquals(1f, cardFaceAlpha(1f, 100), 0.0001f)
        assertEquals(0.5f, cardFaceAlpha(0.5f, 100), 0.0001f)
    }

    // Half the card opacity halves the inner row as well
    @Test
    fun cardAlphaScalesTheBase() {
        assertEquals(0.5f, cardFaceAlpha(1f, 50), 0.0001f)
        assertEquals(0.25f, cardFaceAlpha(0.5f, 50), 0.0001f)
    }

    // The setting is stored as a percentage and never leaves its range
    @Test
    fun outOfRangeValuesAreClamped() {
        assertEquals(0f, cardFaceAlpha(1f, 0), 0.0001f)
        assertEquals(0f, cardFaceAlpha(1f, -20), 0.0001f)
        assertEquals(1f, cardFaceAlpha(1f, 400), 0.0001f)
    }

    // An already translucent base can never exceed full opacity after the multiplier
    @Test
    fun resultNeverEscapesTheAlphaRange() {
        listOf(-1, 0, 33, 100, 250).forEach { pct ->
            val a = cardFaceAlpha(0.9f, pct)
            assertEquals(a.coerceIn(0f, 1f), a, 0.0001f)
        }
    }
}