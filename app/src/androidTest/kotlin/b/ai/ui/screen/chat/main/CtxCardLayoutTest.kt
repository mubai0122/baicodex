/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-24 05:10:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */
/**
 * Budget card placement and motion contract: the card flips below its anchor when there is no
 * room above, never climbs into the header row, and all its durations run slower than default.
 */
package b.ai.ui.screen.chat.main
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import b.ai.ui.screen.chat.main.input.CTX_IN_STIFFNESS
import b.ai.ui.screen.chat.main.input.ctxAnimMs
import b.ai.ui.screen.chat.main.input.ctxCardY
class CtxCardLayoutTest {
    // Enough room above the anchor keeps the card above it, one gap away
    @Test
    fun opensAboveTheAnchorWhenThereIsRoom() {
        assertEquals(294, ctxCardY(anchorY = 500, cardH = 200, gapPx = 6, minTop = 120))
    }
    // A cramped header flips the card below the anchor instead of clipping the top
    @Test
    fun flipsBelowTheAnchorWhenTheTopIsBlocked() {
        assertEquals(308, ctxCardY(anchorY = 302, cardH = 200, gapPx = 6, minTop = 120))
    }
    // The card never lands above the header line even when the anchor sits at the very top
    @Test
    fun neverClimbsIntoTheHeader() {
        assertTrue(ctxCardY(anchorY = 40, cardH = 200, gapPx = 6, minTop = 120) >= 120)
        assertEquals(120, ctxCardY(anchorY = 0, cardH = 0, gapPx = 0, minTop = 120))
    }
    // Slower motion means every scaled duration grows past its default
    @Test
    fun durationsRunSlowerThanDefault() {
        assertTrue(ctxAnimMs(260) > 260)
        assertEquals(306, ctxAnimMs(260))
        assertEquals(529, ctxAnimMs(450))
    }
    // The entry spring is eased below the stock medium low stiffness so the card rises calmer
    @Test
    fun entrySpringIsSofterThanTheDefault() {
        assertTrue(CTX_IN_STIFFNESS < androidx.compose.animation.core.Spring.StiffnessMediumLow)
        assertTrue(CTX_IN_STIFFNESS > 0f)
    }
}