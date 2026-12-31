/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-27
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.widget.base

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// Dropdown menu width must follow the screen, never take the whole width
class SelectMenuWidthTest {

    @Test
    fun phoneScreenTakesHalf() {
        assertEquals(150f, selectMenuWidth(300.dp).value, 0.5f)
    }

    @Test
    fun realPhoneScreenLeavesQuarterEachSide() {
        val screen = 347.dp
        val w = selectMenuWidth(screen)
        assertEquals(screen.value / 2f, w.value, 0.5f)
        // Both sides keep roughly a quarter of the screen
        assertTrue((screen - w).value / 2f >= screen.value * 0.24f)
    }

    @Test
    fun wideScreenIsCapped() {
        assertEquals(300f, selectMenuWidth(1200.dp).value, 0.01f)
    }

    @Test
    fun narrowScreenKeepsRoom() {
        val screen = 200.dp
        val w = selectMenuWidth(screen)
        assertTrue(w.value < screen.value)
        assertEquals(140f, w.value, 0.01f)
    }

    @Test
    fun extremelyNarrowScreenNeverOverflows() {
        val screen = 150.dp
        assertEquals(screen.value - 24f, selectMenuWidth(screen).value, 0.01f)
    }
}
