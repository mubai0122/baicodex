/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2027-01-02
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Contract of the extreme performance composer face.
 *
 * Once the glass sampling passes are dropped the composer keeps the rounded rectangle corner of
 * the glass body and the hairline outline, so it never degenerates into a capsule or a bare blur.
 */

package b.ai.ui.screen.chat.main

import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import b.ai.ui.screen.chat.main.input.inputCornerRadius
import b.ai.ui.screen.chat.main.input.inputFlatBorder
import b.ai.ui.screen.chat.main.input.inputFlatRadius
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class InputFlatShapeTest {

    // The flat blurred composer keeps the rounded rectangle corner of the glass body
    @Test
    fun flatRadiusMatchesTheGlassCorner() {
        assertEquals(24.dp, inputFlatRadius(minimal = false))
        assertEquals(20.dp, inputFlatRadius(minimal = true))
        assertEquals(inputCornerRadius(false), inputFlatRadius(false))
        assertEquals(inputCornerRadius(true), inputFlatRadius(true))
    }

    // The flat radius must never reach the pill radius of the flat fallback
    @Test
    fun flatRadiusIsNeverThePillHalfHeight() {
        assertEquals(false, inputFlatRadius(false).value >= 50f)
        assertEquals(false, inputFlatRadius(true).value >= 50f)
    }

    // The normal composer keeps its one dp hairline, minimal keeps none of it
    @Test
    fun flatBorderFollowsTheMinimalSwitch() {
        assertEquals(1.dp, inputFlatBorder(minimal = false))
        assertEquals(0.dp, inputFlatBorder(minimal = true))
    }
}