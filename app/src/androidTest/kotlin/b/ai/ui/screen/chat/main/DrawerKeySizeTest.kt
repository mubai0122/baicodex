/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-22
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Instrumented tests for the chat top bar drawer key sizing.
 *
 * The drawer key was shrunk to sixty percent of its former size and then raised to 130 percent of
 * that: a 44dp glass circle, a 28dp glyph and a 56dp touch box at a 0.78 scale factor. The tests
 * pin both the resulting numbers and the invariants that keep the button usable (glyph still fits
 * inside the circle, touch box still wider than it).
 */

package b.ai.ui.screen.chat.main

import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import b.ai.ui.screen.chat.main.bar.DrawerKeyHitSize
import b.ai.ui.screen.chat.main.bar.DrawerKeyIconSize
import b.ai.ui.screen.chat.main.bar.DrawerKeyScale
import b.ai.ui.screen.chat.main.bar.DrawerKeySize

@RunWith(AndroidJUnit4::class)
class DrawerKeySizeTest {

    @Test
    fun drawerKeyScaleIsSeventyEightPercent() {
        // 0.6f raised by 130 percent
        assertEquals(0.78f, DrawerKeyScale, 1e-6f)
    }

    @Test
    fun libraryDefaultCircleIsStillFortyFourDp() {
        // The scale constant is derived from this library default, so guard the assumption
        assertEquals(44f, GlassTopAppBarDefaults.ButtonSize.value, 1e-4f)
    }

    @Test
    fun circleGrowsToThirtyFourPointThreeTwoDp() {
        assertEquals(34.32f, DrawerKeySize.value, 0.01f)
    }

    @Test
    fun glyphGrowsToTwentyOnePointEightFourDp() {
        assertEquals(21.84f, DrawerKeyIconSize.value, 0.01f)
    }

    @Test
    fun touchBoxGrowsToFortyThreePointSixEightDp() {
        assertEquals(43.68f, DrawerKeyHitSize.value, 0.01f)
    }

    @Test
    fun touchBoxStaysWiderThanCircle() {
        assertTrue("hit box must be wider than the circle", DrawerKeyHitSize > DrawerKeySize)
    }

    @Test
    fun glyphStillFitsInsideCircle() {
        assertTrue("glyph must fit inside the circle", DrawerKeyIconSize < DrawerKeySize)
    }

    @Test
    fun everyDimensionKeepsTheSameProportionToTheOriginal() {
        // 44 / 28 / 56 all scale by the same factor, so ratios are preserved
        assertEquals(44f / 28f, (DrawerKeySize.value) / (DrawerKeyIconSize.value), 1e-3f)
        assertEquals(56f / 44f, (DrawerKeyHitSize.value) / (DrawerKeySize.value), 1e-3f)
        // And the scaled values stay inside a sane dp range for a top bar control
        assertTrue(DrawerKeyHitSize >= 24.dp)
        assertTrue(DrawerKeyHitSize <= 48.dp)
    }
}