/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-29
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Contract of the page background band.
 *
 * The page background has to reach past its own node so the wallpaper covers the status and the
 * navigation bar strips. Every layer that paints the background shares [pageBandOf], otherwise the
 * wallpaper would cover the scrim of the root node and leave the navigation bar strip unwashed,
 * which reads as a visible seam above the gesture bar.
 */

package b.ai.ui.glass

import org.junit.Assert.assertEquals
import org.junit.Test
import b.ai.ui.glass.panel.pageBandOf

class PageBandTest {

    // A plain page without insets paints exactly its own bounds
    @Test
    fun plainPageKeepsTheNodeBounds() {
        val band = pageBandOf(offsetY = 0f, fullHeight = 2640f, nodeHeight = 2640f)
        assertEquals(0f, band.top, 0.001f)
        assertEquals(2640f, band.height, 0.001f)
    }

    // A page below the status bar shifts the band up so the wallpaper still reaches the screen top
    @Test
    fun statusInsetMovesTheBandAboveTheNode() {
        val band = pageBandOf(offsetY = -135f, fullHeight = 2640f, nodeHeight = 2449f)
        assertEquals(-135f, band.top, 0.001f)
        assertEquals(2640f, band.height, 0.001f)
    }

    // The compensated height is what covers the navigation bar strip below the node
    @Test
    fun navigationInsetExtendsTheBandBelowTheNode() {
        val band = pageBandOf(offsetY = -135f, fullHeight = 2696f, nodeHeight = 2505f)
        assertEquals(2696f, band.height, 0.001f)
    }

    // Scroll capture slides the band up by a phase shift, the band still has to reach the node
    // bottom so the closing wash covers the strip right above the gesture bar
    @Test
    fun captureShiftKeepsTheNodeBottomInsideTheBand() {
        val band = pageBandOf(offsetY = -220f, fullHeight = 2640f, nodeHeight = 2640f)
        assertEquals(-220f, band.top, 0.001f)
        assertEquals(2860f, band.height, 0.001f)
    }

    // A band can never collapse, a zero height would drop every background layer
    @Test
    fun bandNeverCollapsesToZeroHeight() {
        assertEquals(1f, pageBandOf(offsetY = 0f, fullHeight = 0f, nodeHeight = 0f).height, 0.001f)
    }
}