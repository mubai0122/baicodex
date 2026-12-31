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
 * Pins what the shared page background layer records.
 *
 * The page layer that feeds the glass buttons and the new top bar is captured by a node that hosts
 * the very widgets sampling it. Recording the content subtree would turn the layer into its own
 * ancestor, so hwui would walk that cycle in prepareTreeImpl until the render thread stack
 * overflows. Both answers are pinned here so drawContent never comes back into that block.
 */

package b.ai.ui.glass

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.ui.glass.fx.pageBgLayerRecipe
import b.ai.ui.glass.panel.pageBg

@RunWith(AndroidJUnit4::class)
class PageBgLayerTest {

    // The layer must keep the page background, otherwise the glass has nothing to blur
    @Test
    fun layerRecordsThePageBackground() {
        assertTrue("the page layer must record the page background", pageBgLayerRecipe().pageBg)
    }

    // The subtree stays out of the layer, this is the fix for the render thread stack overflow
    @Test
    fun layerNeverRecordsItsOwnSubtree() {
        assertFalse("recording the content subtree cycles the layer", pageBgLayerRecipe().content)
    }
}
