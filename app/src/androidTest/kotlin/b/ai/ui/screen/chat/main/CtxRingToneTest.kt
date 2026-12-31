/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-23
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Budget ring colour policy: the ink follows the background tone, darker on light
 * grounds and lighter on very dark ones.
 */

package b.ai.ui.screen.chat.main

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertTrue
import org.junit.Test
import b.ai.ui.screen.chat.main.input.lumOf
import b.ai.ui.screen.chat.main.input.ringToneOn

class CtxRingToneTest {

    @Test
    fun lightBackgroundGoesDarker() {
        val bg = Color(0xFFF4F5F7)
        assertTrue(lumOf(ringToneOn(bg)) < lumOf(bg))
    }

    @Test
    fun veryDarkBackgroundGoesLighter() {
        val bg = Color(0xFF121417)
        assertTrue(lumOf(ringToneOn(bg)) > lumOf(bg))
    }

    @Test
    fun midToneStillGoesDarker() {
        // Only truly dark grounds flip to the lighter rule
        val bg = Color(0xFF7A8089)
        assertTrue(lumOf(ringToneOn(bg)) < lumOf(bg))
    }

    @Test
    fun shiftStaysSubtle() {
        // A bit darker or lighter, never a jump to pure black or white
        assertTrue(lumOf(ringToneOn(Color(0xFFF4F5F7))) > 0.6f)
        assertTrue(lumOf(ringToneOn(Color(0xFF121417))) < 0.35f)
    }
}