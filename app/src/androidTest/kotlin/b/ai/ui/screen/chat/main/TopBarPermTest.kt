/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-22
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Contract of the quick permission page: row order and the id to mode mapping.
 */

package b.ai.ui.screen.chat.main

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.QuestionMark
import androidx.compose.material.icons.filled.Settings
import org.junit.Assert.assertEquals
import org.junit.Test
import b.ai.ui.screen.chat.main.bar.ShieldOutline
import b.ai.ui.screen.chat.main.bar.permMenuIconOf
import b.ai.ui.screen.chat.main.bar.permMenuLabelRes
import b.ai.ui.screen.chat.main.bar.permQuickIds
import b.ai.ui.screen.chat.main.bar.permQuickModeOf

class TopBarPermTest {

    @Test
    fun rowsShowFourModesInAgreedOrder() {
        assertEquals(listOf("follow", "ask_all", "open", "deny"), permQuickIds)
    }

    @Test
    fun modeIdsMapToThemselves() {
        permQuickIds.forEach {
            assertEquals(it, permQuickModeOf(it))
        }
    }

    @Test
    fun unknownModeFallsBackToFollow() {
        assertEquals("follow", permQuickModeOf("nope"))
        assertEquals("follow", permQuickModeOf(""))
    }

    // Following settings shows the plain permission title, not the mode name
    @Test
    fun followModeUsesPlainPermissionTitle() {
        assertEquals(b.ai.R.string.top_menu_permission, permMenuLabelRes("follow"))
    }

    // Any active override names the mode actually in force in the menu row
    @Test
    fun overrideModesUseTheirOwnNames() {
        assertEquals(b.ai.R.string.perm_quick_ask, permMenuLabelRes("ask_all"))
        assertEquals(b.ai.R.string.perm_quick_open, permMenuLabelRes("open"))
        assertEquals(b.ai.R.string.perm_quick_deny, permMenuLabelRes("deny"))
    }

    // An unknown stored value must not invent a label
    @Test
    fun unknownModeFallsBackToPermissionTitle() {
        assertEquals(b.ai.R.string.top_menu_permission, permMenuLabelRes("nope"))
        assertEquals(b.ai.R.string.top_menu_permission, permMenuLabelRes(""))
    }
    // The menu row glyph follows the mode in force, matching the quick picker glyphs
    @Test
    fun menuIconFollowsTheModeInForce() {
        assertEquals(ShieldOutline, permMenuIconOf("follow"))
        assertEquals(ShieldOutline, permMenuIconOf("nope"))
        assertEquals(
            androidx.compose.material.icons.Icons.Filled.QuestionMark,
            permMenuIconOf("ask_all"),
        )
        assertEquals(
            androidx.compose.material.icons.Icons.Filled.CheckCircle,
            permMenuIconOf("open"),
        )
        assertEquals(androidx.compose.material.icons.Icons.Filled.Cancel, permMenuIconOf("deny"))
    }
    // Every mode gets its own glyph so the row never looks the same for two modes
    @Test
    fun everyModeHasADistinctGlyph() {
        val icons = listOf("follow", "ask_all", "open", "deny").map { permMenuIconOf(it) }
        assertEquals(4, icons.toSet().size)
    }
}