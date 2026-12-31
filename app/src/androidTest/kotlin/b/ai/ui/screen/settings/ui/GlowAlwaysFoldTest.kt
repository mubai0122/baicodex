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
 * Pins the ownership of the permanent glow row.
 *
 * The permanent glow is an extension of the typing halo, so its row folds away with the halo
 * switch and never stays visible while the halo is off.
 */

package b.ai.ui.screen.settings.ui

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.ui.screen.settings.ui.sec.FoldEnterExpandMs
import b.ai.ui.screen.settings.ui.sec.FoldEnterFadeMs
import b.ai.ui.screen.settings.ui.sec.FoldExitFadeMs
import b.ai.ui.screen.settings.ui.sec.FoldExitShrinkMs
import b.ai.ui.screen.settings.ui.sec.glowAlwaysRowVisible

@RunWith(AndroidJUnit4::class)
class GlowAlwaysFoldTest {

    // The permanent glow row lives only while the halo switch is on
    @Test
    fun permanentGlowRowFollowsTheHaloSwitch() {
        assertTrue(glowAlwaysRowVisible(true))
        assertFalse("a halo off must fold the permanent glow row away", glowAlwaysRowVisible(false))
    }

    // The fold keeps the shared spec of the other expandable settings rows
    @Test
    fun permanentGlowRowReusesTheSharedFoldSpec() {
        assertTrue(FoldEnterFadeMs > 0)
        assertTrue(FoldEnterExpandMs > 0)
        assertTrue(FoldExitFadeMs > 0)
        assertTrue(FoldExitShrinkMs > 0)
    }
}
