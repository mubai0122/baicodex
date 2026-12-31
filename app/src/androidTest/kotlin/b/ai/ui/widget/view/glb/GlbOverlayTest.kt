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
 * Instrumented tests for the compass and the zoom pad overlays of the model viewer.
 *
 * The heading is wrapped out of a raw orbit yaw that the page and the native pipeline report as
 * radians, and the zoom step is the factor both tiers multiply the camera distance by. Both are
 * pinned here because a sign or wrap mistake still renders a plausible looking badge.
 */
package b.ai.ui.widget.view.glb

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
@RunWith(AndroidJUnit4::class)
class GlbOverlayTest {
    @Test
    fun headingStartsAtZeroLookingDownPositiveZ() {
        assertEquals(0, glbHeadingDeg(0f))
    }
    @Test
    fun headingIsNinetyLookingDownPositiveX() {
        // The orbit yaw grows from +z towards +x, the same way a compass heading does
        assertEquals(90, glbHeadingDeg((Math.PI / 2).toFloat()))
        assertEquals(180, glbHeadingDeg(Math.PI.toFloat()))
        assertEquals(270, glbHeadingDeg((Math.PI * 1.5).toFloat()))
    }
    @Test
    fun negativeYawWrapsIntoOneTurn() {
        assertEquals(270, glbHeadingDeg((-Math.PI / 2).toFloat()))
        assertEquals(359, glbHeadingDeg((-1.0 * Math.PI / 180).toFloat()))
    }
    @Test
    fun yawBeyondOneTurnWrapsBack() {
        // Three full turns plus a quarter must still read ninety
        val yaw = (Math.PI * 6 + Math.PI / 2).toFloat()
        assertEquals(90, glbHeadingDeg(yaw))
        assertEquals(0, glbHeadingDeg((Math.PI * 2).toFloat()))
    }
    @Test
    fun badYawNeverReachesTheBadge() {
        assertEquals(0, glbHeadingDeg(Float.NaN))
        assertEquals(0, glbHeadingDeg(Float.POSITIVE_INFINITY))
        assertEquals(0, glbHeadingDeg(5000f))
    }
    @Test
    fun compassSideCoversAllFourQuadrants() {
        assertEquals("N", glbHeadingSide(0))
        assertEquals("N", glbHeadingSide(350))
        assertEquals("E", glbHeadingSide(90))
        assertEquals("S", glbHeadingSide(180))
        assertEquals("W", glbHeadingSide(270))
        assertEquals("N", glbHeadingSide(44))
        assertEquals("E", glbHeadingSide(45))
    }
    @Test
    fun compassSideWrapsNegativeDegrees() {
        assertEquals("W", glbHeadingSide(-90))
        assertEquals("N", glbHeadingSide(-1))
    }
    @Test
    fun compassLabelPadsTheDegreeSoTheBadgeKeepsItsWidth() {
        val north = glbCompassLabel(0f)
        assertTrue(north.startsWith("N"))
        assertTrue("degree is padded to three digits", north.contains("000"))
        val east = glbCompassLabel((Math.PI / 2).toFloat())
        assertTrue(east.startsWith("E"))
        assertTrue(east.contains("090"))
        assertTrue(east.endsWith("°"))
    }
    @Test
    fun zoomInMovesTheCameraCloser() {
        // A factor below one is a shorter camera distance, which reads as zooming in
        val f = glbZoomFactor(true)
        assertTrue(f < 1f)
        assertEquals(GLB_ZOOM_STEP, f, 0.0001f)
    }
    @Test
    fun zoomOutIsTheInverseOfZoomIn() {
        val f = glbZoomFactor(false)
        assertTrue(f > 1f)
        assertEquals(1f, glbZoomFactor(true) * glbZoomFactor(false), 0.001f)
    }
    @Test
    fun zoomStepFallsBackOnBadInput() {
        assertEquals(GLB_ZOOM_STEP, glbZoomFactor(true, 0f), 0.0001f)
        assertEquals(GLB_ZOOM_STEP, glbZoomFactor(true, 4f), 0.0001f)
        assertEquals(GLB_ZOOM_STEP, glbZoomFactor(true, -1f), 0.0001f)
    }
    @Test
    fun viewSnapshotParsesBothTiers() {
        val s = parseGlbView("{\"yaw\":0.62,\"pitch\":0.42,\"dist\":3.5,\"frames\":128}")
        assertEquals(0.62f, s.yaw, 0.0001f)
        assertEquals(0.42f, s.pitch, 0.0001f)
        assertEquals(3.5f, s.dist, 0.0001f)
        assertEquals(128L, s.frames)
    }
    @Test
    fun brokenViewSnapshotDegradesToZero() {
        assertEquals(GlbViewState(), parseGlbView(null))
        assertEquals(GlbViewState(), parseGlbView(""))
        assertEquals(GlbViewState(), parseGlbView("{not json"))
        // A missing frame counter on a partial answer must not keep the last value
        val partial = parseGlbView("{\"yaw\":1.0}")
        assertEquals(1.0f, partial.yaw, 0.0001f)
        assertEquals(0L, partial.frames)
    }
}