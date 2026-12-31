/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-27
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Multi picture bubbles became a WeChat style deck: the front picture carries the deck footprint
 * with the first picture ratio, a sideways drag rotates which picture leads, and the viewer opens
 * the whole group at the source index of the tapped picture.
 * These cases pin the deck depth, the cell sizing rules, the lead rotation and the viewer state.
 */

package b.ai.ui.widget.view.media

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ImgStackTest {

    // A single picture has no deck behind it, and twenty pictures still show only three layers
    @Test
    fun deckDepthIsCappedAtThreeLayers() {
        assertEquals(0, stackLayers(1))
        assertEquals(1, stackLayers(2))
        assertEquals(2, stackLayers(3))
        assertEquals(3, stackLayers(4))
        assertEquals(3, stackLayers(20))
    }

    // Each deeper layer peeks eight dp further out than the previous one
    @Test
    fun deeperLayersPeekFurtherOut() {
        assertEquals(0.dp, stackShiftDp(0))
        assertEquals(8.dp, stackShiftDp(1))
        assertEquals(16.dp, stackShiftDp(2))
        assertEquals(24.dp, stackShiftDp(3))
    }

    // A single landscape picture keeps the 240dp width and derives its height from the ratio
    @Test
    fun singlePictureKeepsItsAspectRatio() {
        val (w, h) = imgBoxDp(4000 to 3000, single = true)
        assertEquals(240.dp, w)
        assertEquals(180.dp, h)
    }

    // A very tall single picture is clamped by maxHeight and narrows instead of overflowing
    @Test
    fun singleTallPictureIsClampedByMaxHeight() {
        val (w, h) = imgBoxDp(1000 to 1700, single = true)
        assertEquals(340.dp, h)
        assertEquals(200.dp, w)
    }

    // A long single picture uses the full 240x340 cell
    @Test
    fun singleLongPictureUsesTheFullCell() {
        val (w, h) = imgBoxDp(400 to 2000, single = true)
        assertEquals(240.dp, w)
        assertEquals(340.dp, h)
    }

    // Extra pictures in the expanded row share a common 150dp tall cell, capped by maxWidth
    @Test
    fun multiPictureCellIsCappedByMaxWidth() {
        val (w, h) = imgBoxDp(4000 to 3000, single = false)
        assertEquals("the common cell is 150dp tall", 150.dp, h)
        assertEquals("the width follows the 4:3 ratio", 200.dp, w)

        val (w2, h2) = imgBoxDp(900 to 1200, single = false)
        assertEquals("a tall picture still uses the common 150dp height", 150.dp, h2)
        assertEquals(112.5f, w2.value, 0.01f)
        assertTrue("width follows the ratio", w2 < 240.dp)

        val (w3, h3) = imgBoxDp(4000 to 1000, single = false)
        assertEquals("a wide picture is capped by maxWidth", 240.dp, w3)
        assertEquals(60.dp, h3)
    }

    // Long pictures in a group shrink to a narrow 90x150 cell, an unknown size falls back to a square
    @Test
    fun multiPictureLongAndUnknownFallBack() {
        val (lw, lh) = imgBoxDp(300 to 1500, single = false)
        assertEquals(90.dp, lw)
        assertEquals(150.dp, lh)

        val (uw, uh) = imgBoxDp(null, single = false)
        assertEquals(150.dp, uw)
        assertEquals(150.dp, uh)

        val (usw, ush) = imgBoxDp(0 to 0, single = true)
        assertEquals(240.dp, usw)
        assertEquals(240.dp, ush)
    }

    // The deck front keeps the first picture ratio inside the width left after the peek span
    @Test
    fun deckFrontFollowsTheFirstPictureRatio() {
        val (w, h) = stackFrontDp(4000 to 3000, maxWidth = 300.dp, maxHeight = 340.dp, layers = 3)
        assertEquals("three peeks take 24dp off the width", 276.dp, w)
        assertEquals(207f, h.value, 0.01f)

        val (tw, th) = stackFrontDp(1000 to 1700, maxWidth = 300.dp, maxHeight = 340.dp, layers = 0)
        assertEquals("a tall front is clamped by maxHeight", 340.dp, th)
        assertEquals(200f, tw.value, 0.01f)
    }

    // Without peeking layers the deck front is exactly the single picture footprint
    @Test
    fun deckFrontWithoutLayersMatchesTheSingleCell() {
        val sz = 4000 to 3000
        assertEquals(
            imgBoxDp(sz, single = true, maxWidth = 260.dp, maxHeight = 340.dp),
            stackFrontDp(sz, maxWidth = 260.dp, maxHeight = 340.dp, layers = 0),
        )

        val (lw, lh) = stackFrontDp(400 to 2000, maxWidth = 260.dp, maxHeight = 340.dp, layers = 0)
        assertEquals("a long front keeps the full cell", 260.dp, lw)
        assertEquals(340.dp, lh)
    }

    // An unknown size becomes a square, and a narrow width never loses the minimum room to the peeks
    @Test
    fun deckFrontUnknownSizeAndNarrowRoom() {
        val (uw, uh) = stackFrontDp(null, maxWidth = 300.dp, layers = 2)
        assertEquals("an unknown front is square inside the shrunk width", 284.dp, uw)
        assertEquals(284.dp, uh)

        val (nw, nh) = stackFrontDp(4000 to 3000, maxWidth = 20.dp, maxHeight = 340.dp, layers = 3)
        assertEquals("the peeks never take the whole width", 60.dp, nw)
        assertEquals(45f, nh.value, 0.01f)
    }

    // Rotating the lead keeps the rest of the order and wraps around both ways
    @Test
    fun rotatingTheLeadKeepsTheRestOfTheOrder() {
        val paths = listOf("/a.png", "/b.png", "/c.png")
        assertEquals(paths, rotateLead(paths, 0))
        assertEquals(listOf("/b.png", "/c.png", "/a.png"), rotateLead(paths, 1))
        assertEquals(listOf("/c.png", "/a.png", "/b.png"), rotateLead(paths, 2))

        assertEquals("the rotation wraps past the last picture", listOf("/a.png", "/b.png", "/c.png"),
            rotateLead(paths, 3))
        assertEquals("a negative lead wraps to the last picture",
            listOf("/c.png", "/a.png", "/b.png"), rotateLead(paths, -1))
        assertEquals("a single picture never rotates", listOf("/a.png"), rotateLead(listOf("/a.png"), 2))
    }

    // The rotated position maps back to the source index so the viewer opens the right picture
    @Test
    fun rotatedPositionMapsToTheSourceIndex() {
        assertEquals(0, leadIndexOf(0, 0, 3))
        assertEquals(2, leadIndexOf(2, 0, 3))
        assertEquals("the picture after the lead wraps to the first one", 0, leadIndexOf(2, 1, 3))
        assertEquals(1, leadIndexOf(2, 2, 3))
        assertEquals("an empty group falls back to the first index", 0, leadIndexOf(3, 1, 0))
    }

    // A sideways drag past the threshold moves one picture, left drags forward and right drags back
    @Test
    fun swipeThresholdMovesOneStep() {
        assertEquals("a short drag keeps the current lead", 0, swipeStep(10f, 36f))
        assertEquals("a left drag past the threshold promotes the next picture", 1, swipeStep(-40f, 36f))
        assertEquals("a right drag past the threshold brings the previous picture back", -1,
            swipeStep(40f, 36f))
        assertEquals("the threshold itself already counts", 1, swipeStep(-36f, 36f))
        assertEquals(-1, swipeStep(36f, 36f))
    }

    // Tapping the second picture opens the whole group at index one, out of range indexes are clamped
    @Test
    fun viewerOpensTheGroupAtTheTappedIndex() {
        val paths = listOf("/a.png", "/b.png", "/c.png")
        ImgView.open(paths, 1)
        assertEquals(paths, ImgView.paths.value)
        assertEquals(1, ImgView.start.value)

        ImgView.open(paths, 99)
        assertEquals("an out of range index falls back to the last picture", 2, ImgView.start.value)

        ImgView.open(paths, -5)
        assertEquals("a negative index falls back to the first picture", 0, ImgView.start.value)
    }

    // The single path overload keeps working for callers that hold one picture
    @Test
    fun singlePathOpensAsAOneItemGroup() {
        ImgView.open("/only.png")
        assertEquals(listOf("/only.png"), ImgView.paths.value)
        assertEquals(0, ImgView.start.value)

        ImgView.close()
        assertTrue("closing clears the viewer so the overlay leaves", ImgView.paths.value.isEmpty())
        assertEquals(0, ImgView.start.value)
    }

    // An empty group is ignored instead of opening an empty pager
    @Test
    fun emptyGroupNeverOpensTheViewer() {
        ImgView.open("/seed.png")
        ImgView.open(emptyList(), 0)
        assertEquals(listOf("/seed.png"), ImgView.paths.value)
        ImgView.close()
    }
}
