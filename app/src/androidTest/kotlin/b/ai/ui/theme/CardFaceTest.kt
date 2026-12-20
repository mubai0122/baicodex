/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-16
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Guards the card opacity plumbing.
 *
 * The settings page card used to pass the raw SurfaceCard colour straight to the miuix Card,
 * so the card opacity slider reached the chat cards but never the settings cards. The fix
 * funnels every card face through cardFace(), and this suite pins that contract down so a
 * container can not quietly start ignoring the slider again.
 */

package b.ai.ui.theme

import androidx.test.core.app.ApplicationProvider
import b.ai.core.cfg.app.Cfg
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import kotlin.math.abs

class CardFaceTest {

    private var saved = 100

    @Before
    fun setUp() {
        Cfg.init(ApplicationProvider.getApplicationContext())
        saved = Cfg.cardAlpha
    }

    // Restore the user setting so a test run never changes what the app shows afterwards
    @After
    fun tearDown() {
        Cfg.cardAlpha = saved
    }

    private fun assertClose(expected: Float, actual: Float, message: String) {
        assertTrue("$message: expected $expected but was $actual", abs(expected - actual) < 0.005f)
    }

    @Test
    fun fullOpacityKeepsTheFaceOpaque() {
        Cfg.cardAlpha = 100
        assertClose(1f, cardAlphaK(), "100% maps to a factor of 1")
        assertClose(1f, cardFace(SurfaceCard).alpha, "the face stays fully opaque")
    }

    @Test
    fun halfOpacityHalvesTheFaceAlpha() {
        Cfg.cardAlpha = 50
        assertClose(0.5f, cardAlphaK(), "50% maps to a factor of 0.5")
        assertClose(0.5f, cardFace(SurfaceCard).alpha, "the face alpha follows the slider")
    }

    @Test
    fun zeroOpacityLeavesNoFill() {
        Cfg.cardAlpha = 0
        assertClose(0f, cardAlphaK(), "0% maps to a factor of 0")
        assertClose(0f, cardFace(SurfaceCard).alpha, "the face is fully transparent")
    }

    @Test
    fun theSliderIsClampedBeforeItIsDivided() {
        // mem() stores whatever is written, so an out of range value must not produce
        // an alpha above 1 or below 0
        Cfg.cardAlpha = 250
        assertClose(1f, cardAlphaK(), "an oversized value clamps to 1")
        Cfg.cardAlpha = -40
        assertClose(0f, cardAlphaK(), "a negative value clamps to 0")
    }

    @Test
    fun theThemeTintSurvivesTheOpacityConversion() {
        Cfg.cardAlpha = 30
        val base = SurfaceCard
        val face = cardFace(base)
        // Only the alpha may change: scaling alpha through the colour components would
        // wash the tint out and every card would drift towards black
        assertClose(base.red, face.red, "red channel untouched")
        assertClose(base.green, face.green, "green channel untouched")
        assertClose(base.blue, face.blue, "blue channel untouched")
        assertClose(0.3f, face.alpha, "alpha actually moved")
    }

    @Test
    fun theSettingsCardAndTheChatCardShareOneConversion() {
        // SeCard feeds SurfaceCard, CardBox feeds SurfaceWhite, and both must land on the same
        // alpha for the same slider position, otherwise the two page families disagree
        Cfg.cardAlpha = 40
        assertClose(cardFace(SurfaceCard).alpha, cardFace(SurfaceWhite).alpha, "one shared factor")
    }
}