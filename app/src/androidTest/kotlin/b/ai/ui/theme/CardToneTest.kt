/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-17
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Instrumented tests for the whole-round card depth ladder.
 *
 * The card face, the recessed well and the lifted quote have to stay three distinct values in both
 * light and dark mode; the bug this guards against is every layer collapsing onto the same fill, so
 * the whole card reads as one flat wall of text.
 */

package b.ai.ui.theme

import androidx.compose.ui.graphics.luminance
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.After
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CardToneTest {

    private var dark = false

    @After
    fun restore() {
        DarkColors = dark
    }

    @Test
    fun lightCardHasThreeDistinctTones() {
        dark = DarkColors
        DarkColors = false
        assertNotEquals(SurfaceWhite, CardWell)
        assertNotEquals(SurfaceWhite, CardQuote)
        assertNotEquals(CardWell, CardQuote)
    }

    @Test
    fun darkCardHasThreeDistinctTones() {
        dark = DarkColors
        DarkColors = true
        assertNotEquals(SurfaceWhite, CardWell)
        assertNotEquals(SurfaceWhite, CardQuote)
        assertNotEquals(CardWell, CardQuote)
    }

    @Test
    fun wellIsDarkerThanCardFaceInLightMode() {
        dark = DarkColors
        DarkColors = false
        assertTrue("well must sit below the card face", CardWell.luminance() < SurfaceWhite.luminance())
    }

    @Test
    fun wellIsDarkerThanCardFaceInDarkMode() {
        dark = DarkColors
        DarkColors = true
        assertTrue("well must sink below the card face", CardWell.luminance() < SurfaceWhite.luminance())
    }

    @Test
    fun quoteIsVisiblyApartFromWell() {
        dark = DarkColors
        listOf(false, true).forEach { d ->
            DarkColors = d
            // The quote is tinted and the well is greyscale, so their luminance order flips between
            // themes. What has to hold in both is a visible colour distance, not a fixed direction
            val dist = maxOf(
                kotlin.math.abs(CardQuote.red - CardWell.red),
                kotlin.math.abs(CardQuote.green - CardWell.green),
                kotlin.math.abs(CardQuote.blue - CardWell.blue)
            )
            assertTrue("quote and well must be visibly apart, distance was $dist", dist > 0.04f)
        }
    }

    @Test
    fun dividerIsFaintButVisible() {
        dark = DarkColors
        listOf(false, true).forEach { d ->
            DarkColors = d
            assertTrue("divider needs some alpha", CardDivider.alpha > 0f)
            assertTrue("divider must stay faint", CardDivider.alpha < 0.6f)
        }
    }
}