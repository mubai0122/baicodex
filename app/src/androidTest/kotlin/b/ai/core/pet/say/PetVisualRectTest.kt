/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-22 15:05:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Instrumented tests for the visible pet rectangle used to place the speech bubble.
 */

package b.ai.core.pet.say

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.core.pet.say.seq.bubbleSpot
import b.ai.core.pet.say.seq.petVisualRect

@RunWith(AndroidJUnit4::class)
class PetVisualRectTest {

    @Test
    fun letterboxedSpriteIsMappedToTheVisibleBox() {
        // 640x360 frame inside a 120dp square box: drawn 120 x 67.5, vertical offset 26.25
        val v = petVisualRect(0, 0, 120, 640, 360, 0.1f, 0.2f, 0.9f, 0.8f)
        assertEquals(12, v.x)
        assertEquals(96, v.w)
        assertEquals(40, v.top)
        assertEquals(80, v.bottom)
    }

    @Test
    fun fullFrameKeepsWholeDrawnArea() {
        val v = petVisualRect(10, 20, 120, 640, 360, 0f, 0f, 1f, 1f)
        assertEquals(10, v.x)
        assertEquals(120, v.w)
        assertEquals(46, v.top)
        assertEquals(114, v.bottom)
    }

    @Test
    fun degenerateFrameFallsBackToTheWholeBox() {
        val v = petVisualRect(5, 7, 100, 0, 0, 0f, 0f, 1f, 1f)
        assertEquals(5, v.x)
        assertEquals(100, v.w)
        assertEquals(7, v.top)
        assertEquals(107, v.bottom)
    }

    @Test
    fun bubbleSitsDirectlyAboveTheVisibleCharacter() {
        val pet = petVisualRect(100, 400, 120, 640, 360, 0.2f, 0.1f, 0.8f, 0.9f)
        val spot = bubbleSpot(pet.x, pet.w, pet.top, pet.bottom, 160, 60, 1080, 2400, 6)
        assertEquals(false, spot.below)
        assertEquals(pet.top - 60 - 6, spot.y)
        // Bubble horizontal center follows the visible character, not the window box
        assertEquals(pet.x + pet.w / 2 - 80, spot.x)
        assertTrue(spot.y + 60 <= pet.top)
    }
}