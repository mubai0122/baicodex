/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-19
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * File: MenuFaceTest.kt
 * Purpose: The session menu is a floating popup: it must stay fully opaque no matter where the
 * global "card opacity" slider sits, otherwise only its drop shadow ring is left on screen.
 */

package b.ai.ui.overlay

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import b.ai.core.cfg.app.Cfg
import b.ai.ui.theme.SurfaceCard
import b.ai.ui.theme.cardFace
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.ui.overlay.drawer.menuFace

@RunWith(AndroidJUnit4::class)
class MenuFaceTest {

    private var saved = 100

    @Before
    fun setUp() {
        Cfg.init(InstrumentationRegistry.getInstrumentation().targetContext)
        saved = Cfg.cardAlpha
    }

    // Restore the user setting so the suite never changes what the app shows afterwards
    @After
    fun tearDown() {
        Cfg.cardAlpha = saved
    }

    // At the default slider position the menu face is the plain surface card
    @Test
    fun menuFaceMatchesTheSurfaceCardAtFullOpacity() {
        assertEquals(1f, menuFace().alpha)
        assertEquals(SurfaceCard.copy(alpha = 1f), menuFace())
    }

    // A low slider must not touch the menu: the settings card fades, the menu does not
    @Test
    fun menuFaceIgnoresTheCardOpacitySlider() {
        Cfg.cardAlpha = 0
        assertEquals("the menu must stay opaque at a zero slider", 1f, menuFace().alpha)
        assertEquals("the settings card still follows the slider", 0f, cardFace(SurfaceCard).alpha)
    }

    // Half opacity: the two faces must disagree, which is the whole point of the split
    @Test
    fun halfOpacityKeepsTheMenuOpaque() {
        Cfg.cardAlpha = 50
        assertEquals(1f, menuFace().alpha)
        assertEquals(0.5f, cardFace(SurfaceCard).alpha)
    }
} //menu face opacity tests