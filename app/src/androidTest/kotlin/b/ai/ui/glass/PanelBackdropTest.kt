/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-28
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Pins what the onboarding panel layer records.
 *
 * The node that captures the panel backdrop also hosts the cards that sample it, so recording
 * the content subtree turns the layer into its own ancestor and the render thread dies on a
 * stack overflow inside prepareTreeImpl. Both answers are pinned here so nobody puts drawContent
 * back into the recording block by accident.
 */

package b.ai.ui.glass

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import b.ai.ui.glass.panel.panelLayerRecordsContent
import b.ai.ui.glass.panel.panelLayerRecordsPageBg

class PanelBackdropTest {

    // The layer must keep the page background, otherwise the glass has nothing to blur
    @Test
    fun layerRecordsThePageBackground() {
        assertTrue("the panel layer must record the page background", panelLayerRecordsPageBg())
    }

    // The subtree stays out of the layer, this is the fix for the render thread stack overflow
    @Test
    fun layerNeverRecordsItsOwnSubtree() {
        assertFalse("recording the content subtree cycles the layer", panelLayerRecordsContent())
    }
}
