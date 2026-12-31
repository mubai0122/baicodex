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
 * Pins the panel shadow switch used by the onboarding flow.
 *
 * Onboarding sets `LocalPanelShadow = false`, so every card there must reach glassPanel with a
 * null shadow; glassPanel skips its shadow node entirely on null and paints a drop shadow on any
 * non null value.
 */

package b.ai.ui.glass

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import b.ai.ui.glass.panel.panelShadowOf

class PanelShadowTest {

    // The page default keeps the regular shadow shared with every other glass panel
    @Test
    fun enabledPageKeepsTheRegularShadow() {
        assertNotNull("shadow must stay on when the page allows it", panelShadowOf(true))
    }

    // The onboarding flow turns the switch off, so the panel must get no shadow at all
    @Test
    fun disabledPageDropsTheShadow() {
        assertNull("shadow must be dropped when the page turns it off", panelShadowOf(false))
    }
}
