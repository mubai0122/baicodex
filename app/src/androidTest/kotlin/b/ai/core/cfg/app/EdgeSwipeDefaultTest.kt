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
 * Guards the shipped default of the global edge swipe back switch.
 *
 * Most devices deliver system back progress on their own, so the app side edge swipe has to ship
 * off. A device that never gets progress from the system has to turn it on by hand in the
 * navigation section of the appearance page.
 */

package b.ai.core.cfg.app

import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class EdgeSwipeDefaultTest {

    private var saved = false

    @Before
    fun setUp() {
        Cfg.init(ApplicationProvider.getApplicationContext())
        saved = Cfg.edgeSwipe
    }

    // Put the user setting back so the run leaves the app untouched
    @After
    fun tearDown() {
        Cfg.edgeSwipe = saved
    }

    // A fresh install must not take over the left edge on its own
    @Test
    fun theEdgeSwipeSwitchShipsOff() {
        assertFalse("edge_swipe must default to off", Cfg.GestureDefaults.EdgeSwipe)
    }

    // The switch can still be turned on for devices without system back progress
    @Test
    fun theEdgeSwipeSwitchStillToggles() {
        Cfg.edgeSwipe = true
        assertTrue(Cfg.edgeSwipe)
        Cfg.edgeSwipe = false
        assertFalse(Cfg.edgeSwipe)
    }
}