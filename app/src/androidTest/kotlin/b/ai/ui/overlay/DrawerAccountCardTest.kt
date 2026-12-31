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
 * Contract of the drawer GitHub account row.
 *
 * The row is a plain squircle card and the glass moved down to the expanded panel, so its corner
 * only has to stay inside the session row family and its padding has to leave room for the avatar
 * and the menu button without pushing them apart. Both numbers live in [accountCardMetrics] so the
 * look can be asserted without building Compose.
 */

package b.ai.ui.overlay

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import b.ai.ui.overlay.drawer.accountCardMetrics

class DrawerAccountCardTest {

    // The corner stays a panel corner, never a pill and never a sharp rectangle
    @Test
    fun cornerStaysWithinThePanelRange() {
        val card = accountCardMetrics()
        assertTrue("corner must stay above 0dp", card.radiusDp > 0f)
        assertTrue("corner must stay below the session row corner", card.radiusDp <= 16f)
    }

    // The row keeps the same padding on both sides so the avatar and the menu stay aligned
    @Test
    fun paddingIsSymmetric() {
        val card = accountCardMetrics()
        assertEquals(10f, card.padH, 0.001f)
        assertEquals(8f, card.padV, 0.001f)
    }

    // The plain card clips its content, so the horizontal padding has to stay above zero
    @Test
    fun plainCardKeepsItsInnerPadding() {
        val card = accountCardMetrics()
        assertTrue("the avatar would touch the card edge", card.padH > 0f)
        assertTrue("the avatar would touch the card top", card.padV > 0f)
    }

    // The radius reads as a panel corner next to the 16dp session rows
    @Test
    fun cornerMatchesTheSessionRowFamily() {
        assertEquals(14f, accountCardMetrics().radiusDp, 0.001f)
    }
}