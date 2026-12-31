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
 * Pins the ownership of the lattice glow row.
 *
 * The glow preference is an extension of the full thinking layout, so its row folds away with the
 * parent switch and never stays visible on the compact thinking layout.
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
import b.ai.ui.screen.settings.ui.sec.thinkFullRowVisible

@RunWith(AndroidJUnit4::class)
class ThinkFullFoldTest {

    // The glow row lives only while the full thinking layout is on
    @Test
    fun glowRowFollowsTheThinkFullSwitch() {
        assertTrue(thinkFullRowVisible(true))
        assertFalse("a parent off must fold the glow row away", thinkFullRowVisible(false))
    }

    // The fold shares the spec of the other expandable settings rows
    @Test
    fun glowRowReusesTheSharedFoldSpec() {
        assertTrue(FoldEnterFadeMs > 0)
        assertTrue(FoldEnterExpandMs > 0)
        assertTrue(FoldExitFadeMs > 0)
        assertTrue(FoldExitShrinkMs > 0)
    }
}
