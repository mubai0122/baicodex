/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-22
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Guards the pinned live preview block on the slider configuration page.
 *
 * Covers the two pure decisions the preview makes: which level labels it feeds the real slider and
 * how much top padding it needs while the floating settings bar is collapsed.
 */

package b.ai.ui.screen.settings.ui

import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import b.ai.ui.screen.settings.core.ui.SeNewBarCollapsed
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.ui.screen.settings.ui.sec.FoldEnterExpandMs
import b.ai.ui.screen.settings.ui.sec.FoldEnterFadeMs
import b.ai.ui.screen.settings.ui.sec.FoldExitFadeMs
import b.ai.ui.screen.settings.ui.sec.FoldExitShrinkMs
import b.ai.ui.screen.settings.ui.sec.chargeCfgRowVisible
import b.ai.ui.screen.settings.ui.sec.chargePreviewLevels
import b.ai.ui.screen.settings.ui.sec.chargePreviewPad

@RunWith(AndroidJUnit4::class)
class ChargePreviewTest {

    @Test
    fun previewUsesModelLabelsWhenShowable() {
        val labels = listOf("low", "high", "max")
        assertEquals(labels, chargePreviewLevels(true, labels))
    }

    @Test
    fun previewFallsBackWhenTableNotShowable() {
        assertEquals(listOf("low", "medium", "high"), chargePreviewLevels(false, listOf("high")))
    }

    @Test
    fun previewFallsBackWhenSingleLevel() {
        assertEquals(listOf("low", "medium", "high"), chargePreviewLevels(true, listOf("medium")))
    }

    @Test
    fun previewFallsBackWhenEmpty() {
        assertEquals(listOf("low", "medium", "high"), chargePreviewLevels(true, emptyList()))
    }

    @Test
    fun fallbackAlwaysHasTwoLevelsForSlider() {
        assertEquals(true, chargePreviewLevels(false, emptyList()).size >= 2)
    }

    @Test
    fun previewPadZeroAtRest() {
        assertEquals(0.dp, chargePreviewPad(true, false))
    }

    @Test
    fun previewPadMatchesCollapsedBar() {
        assertEquals(SeNewBarCollapsed, chargePreviewPad(true, true))
        assertNotEquals(0.dp, chargePreviewPad(true, true))
    }

    @Test
    fun previewPadZeroWithoutNewUi() {
        assertEquals(0.dp, chargePreviewPad(false, true))
    }

    // The slider config row under the charge switch folds with the shared row motion
    @Test
    fun foldSpecMatchesTheOtherExpandableRows() {
        assertEquals(180, FoldEnterFadeMs)
        assertEquals(220, FoldEnterExpandMs)
        assertEquals(80, FoldExitFadeMs)
        assertEquals(160, FoldExitShrinkMs)
        assertTrue("the row grows slower than it fades in", FoldEnterExpandMs > FoldEnterFadeMs)
        assertTrue("the row shrinks slower than it fades out", FoldExitShrinkMs > FoldExitFadeMs)
    }

    // The slider config row follows the charge switch on both edges of the toggle
    @Test
    fun sliderConfigRowFollowsTheChargeSwitch() {
        assertFalse(chargeCfgRowVisible(false))
        assertTrue(chargeCfgRowVisible(true))
    }
}