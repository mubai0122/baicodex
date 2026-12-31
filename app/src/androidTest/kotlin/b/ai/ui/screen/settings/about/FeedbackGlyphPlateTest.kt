/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-29 14:22:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Pins the feedback entry glyph plate. The envelope icon used to sit on a tinted plate that the
 * reward row never had, which made the two neighbour rows look unrelated. The plate now carries
 * no tint at all and keeps the shared geometry.
 */
package b.ai.ui.screen.settings.about

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FeedbackGlyphPlateTest {

    // The feedback glyph draws straight on the card face, so the plate tint stays empty
    @Test
    fun plateCarriesNoTint() {
        assertEquals(Color.Transparent, FeedbackGlyphPlate.tint)
        assertEquals(0f, FeedbackGlyphPlate.tint.alpha, 0.0001f)
    }

    // Geometry stays the shared 34dp square with the 10dp corner of both entry rows
    @Test
    fun plateKeepsTheSharedGeometry() {
        assertEquals(34.dp, FeedbackGlyphPlate.size)
        assertEquals(10.dp, FeedbackGlyphPlate.radius)
    }

    // A plate that is visible again would mean the extra background came back
    @Test
    fun plateStaysInvisible() {
        assertTrue(FeedbackGlyphPlate.tint.alpha < 0.01f)
    }
}
