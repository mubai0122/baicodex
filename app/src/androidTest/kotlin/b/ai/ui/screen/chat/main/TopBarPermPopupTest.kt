/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-23
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Presentation contract of the quick permission popup: hollow shield glyph,
 * wide popup without scrolling and the slide direction of the page swap.
 */

package b.ai.ui.screen.chat.main

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test
import b.ai.ui.screen.chat.main.bar.PermPopupMaxHeight
import b.ai.ui.screen.chat.main.bar.PermPopupWidth
import b.ai.ui.screen.chat.main.bar.ShieldOutline

class TopBarPermPopupTest {

    @Test
    fun shieldGlyphIsTheHollowLibraryIcon() {
        assertEquals(Icons.Outlined.Shield, ShieldOutline)
    }

    @Test
    fun popupWidthAndHeightListAllFourModes() {
        assertEquals(300.dp, PermPopupWidth)
        assertEquals(360.dp, PermPopupMaxHeight)
    }
}