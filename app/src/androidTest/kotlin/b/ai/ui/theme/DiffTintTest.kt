/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-30
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Pins the depth of the capsule tints behind a changed diff run.
 *
 * The listing type of the rewrite panel is small, so the chip under a changed run is painted deeper
 * than the reference draft. The anchors below keep both alphas above that draft and keep the
 * addition and the removal visibly apart in both themes.
 */

package b.ai.ui.theme

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DiffTintTest {

    private var dark = false

    @After
    fun restore() {
        DarkColors = dark
    }

    // Both capsules sit deeper than the fifteen and thirteen percent reference draft
    @Test
    fun capsuleTintsAreDeeperThanTheDraft() {
        assertEquals(0.24f, DiffAddedTint.alpha, 1e-3f)
        assertEquals(0.22f, DiffRemovedTint.alpha, 1e-3f)
        assertTrue("the addition chip must be deeper than the draft", DiffAddedTint.alpha > 0.15f)
        assertTrue("the removal chip must be deeper than the draft", DiffRemovedTint.alpha > 0.13f)
        // A chip still has to stay translucent so the glyphs and the well show through
        assertTrue(DiffAddedTint.alpha < 0.5f)
        assertTrue(DiffRemovedTint.alpha < 0.5f)
    }

    // The two chips never collapse onto one colour in either theme
    @Test
    fun capsulesStayDistinctInBothThemes() {
        dark = DarkColors
        for (mode in listOf(false, true)) {
            DarkColors = mode
            assertNotEquals("add and remove chips must differ in dark=$mode", DiffAddedTint, DiffRemovedTint)
            assertNotEquals(DiffAddedInk, DiffRemovedInk)
        }
    }
}