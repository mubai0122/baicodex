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
// Instrumented tests for the eased motion rules of the thinking area
package b.ai.ui.screen.chat.main

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.ui.screen.chat.main.menu.ThinkPinSlackDp
import b.ai.ui.screen.chat.main.menu.ThinkPreviewMs
import b.ai.ui.screen.chat.main.menu.ThinkPreviewRiseDp
import b.ai.ui.screen.chat.main.menu.ThinkPreviewStep
import b.ai.ui.screen.chat.main.menu.ThinkScrollEase
import b.ai.ui.screen.chat.main.menu.thinkPinnedToTail
import b.ai.ui.screen.chat.main.menu.thinkPreviewOffset
import b.ai.ui.screen.chat.main.menu.thinkPreviewSnap
import b.ai.ui.screen.chat.main.menu.thinkScrollSpec
import b.ai.ui.screen.chat.main.menu.thinkShouldFollow

/** Pins the curve, the pin rule and the preview drift of the think scroll. */
@RunWith(AndroidJUnit4::class)
class ThinkScrollTest {

    // The shared curve is the literal ease out bezier of the lattice reference
    @Test
    fun curveIsTheReferenceBezier() {
        assertTrue(ThinkScrollEase.transform(0f) == 0f)
        assertEquals(1f, ThinkScrollEase.transform(1f), 0.0001f)
        // An ease out curve is already far along at the half way point
        assertTrue(ThinkScrollEase.transform(0.5f) > 0.7f)
    }

    // The body scroll window stays short enough to read as a roll and not a slide
    @Test
    fun bodyWindowStaysShort() {
        assertEquals(260, ThinkPreviewMs)
        assertEquals(ThinkPreviewMs, thinkScrollSpec().durationMillis)
        assertEquals(200, thinkScrollSpec(200).durationMillis)
    }

    // The spec carries the shared curve whichever window it is given
    @Test
    fun specAlwaysCarriesTheSharedCurve() {
        assertEquals(ThinkScrollEase, thinkScrollSpec(120).easing)
        assertEquals(120, thinkScrollSpec(120).durationMillis)
    }

    // A body parked on its tail counts as pinned, one scrolled away does not
    @Test
    fun pinRuleUsesTheSlack() {
        assertTrue(thinkPinnedToTail(1000, 1000, 12))
        assertTrue(thinkPinnedToTail(990, 1000, 12))
        assertFalse(thinkPinnedToTail(960, 1000, 12))
    }

    // The slack stays tiny so a manual scroll away always wins
    @Test
    fun slackStaysSmall() {
        assertTrue(ThinkPinSlackDp < 12f)
        assertTrue(ThinkPinSlackDp > 0f)
    }

    // Only an expanded and pinned body follows the growing thought
    @Test
    fun followNeedsAnOpenPinnedBody() {
        assertTrue(thinkShouldFollow(open = true, pinned = true))
        assertFalse(thinkShouldFollow(open = false, pinned = true))
        assertFalse(thinkShouldFollow(open = true, pinned = false))
        assertFalse(thinkShouldFollow(open = false, pinned = false))
    }

    // A fresh chunk adds a step to the drift and the drift never leaves the unit interval
    @Test
    fun driftAccumulatesAndStaysBounded() {
        assertEquals(ThinkPreviewStep, thinkPreviewSnap(0f), 0.0001f)
        assertEquals(1f, thinkPreviewSnap(0.9f), 0f)
        assertEquals(1f, thinkPreviewSnap(2f), 0f)
        assertEquals(0f, thinkPreviewSnap(-3f), 0f)
    }

    // The preview offset is the rise scaled by the drift and capped at the full rise
    @Test
    fun previewOffsetScalesTheRise() {
        assertEquals(0f, thinkPreviewOffset(0f, 21f), 0f)
        assertEquals(21f, thinkPreviewOffset(1f, 21f), 0f)
        assertEquals(10.5f, thinkPreviewOffset(0.5f, 21f), 0.0001f)
        assertEquals(21f, thinkPreviewOffset(9f, 21f), 0f)
        assertEquals(0f, thinkPreviewOffset(-4f, 21f), 0f)
    }

    // The preview rise stays a few density independent pixels so it never reads as a jump
    @Test
    fun previewRiseStaysSubtle() {
        assertTrue(ThinkPreviewRiseDp > 0f)
        assertTrue(ThinkPreviewRiseDp <= 10f)
    }
}