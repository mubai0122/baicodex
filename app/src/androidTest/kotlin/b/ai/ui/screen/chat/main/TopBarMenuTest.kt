/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-24
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Contract of the chat top bar overflow menu: the row ids in order, the action each
 * row maps to, the slide direction of the page swap and the popup page enum.
 */

package b.ai.ui.screen.chat.main

import org.junit.Assert.assertEquals
import org.junit.Test
import b.ai.ui.screen.chat.main.bar.MenuPage
import b.ai.ui.screen.chat.main.bar.TopBarMenuAction
import b.ai.ui.screen.chat.main.bar.pageSlideDir
import b.ai.ui.screen.chat.main.bar.topBarMenuActionOf
import b.ai.ui.screen.chat.main.bar.topBarMenuIds

// Overflow menu contract: eight rows in the agreed order, each wired to its own action
class TopBarMenuTest {

    @Test
    fun menuShowsAllRowsInAgreedOrder() {
        assertEquals(
            listOf(
                "new_chat",
                "workspace",
                "permission",
                "terminal",
                "pin",
                "lock",
                "share",
                "find",
                "home",
                "archive",
                "delete",
            ),
            topBarMenuIds
        )
    }

    @Test
    fun everyRowIdMapsToItsOwnAction() {
        assertEquals(TopBarMenuAction.NewChat, topBarMenuActionOf("new_chat"))
        assertEquals(TopBarMenuAction.Workspace, topBarMenuActionOf("workspace"))
        assertEquals(TopBarMenuAction.Permission, topBarMenuActionOf("permission"))
        assertEquals(TopBarMenuAction.Terminal, topBarMenuActionOf("terminal"))
        assertEquals(TopBarMenuAction.Pin, topBarMenuActionOf("pin"))
        assertEquals(TopBarMenuAction.Lock, topBarMenuActionOf("lock"))
        assertEquals(TopBarMenuAction.Share, topBarMenuActionOf("share"))
        assertEquals(TopBarMenuAction.Find, topBarMenuActionOf("find"))
        assertEquals(TopBarMenuAction.Home, topBarMenuActionOf("home"))
        assertEquals(TopBarMenuAction.Archive, topBarMenuActionOf("archive"))
        assertEquals(TopBarMenuAction.Delete, topBarMenuActionOf("delete"))
    }

    @Test
    fun unknownRowFallsBackToPending() {
        assertEquals(TopBarMenuAction.Pending, topBarMenuActionOf("nope"))
    }

    // The three shortcuts kept from the old menu stay reachable through the overflow menu
    @Test
    fun shortcutRowsStayedInTheMenu() {
        listOf("workspace", "permission", "terminal").forEach {
            assertEquals(true, it in topBarMenuIds)
        }
    }

    @Test
    fun subPagesPushInFromTheRightAndRowsComeBackFromTheLeft() {
        assertEquals(-1, pageSlideDir(MenuPage.Rows))
        assertEquals(1, pageSlideDir(MenuPage.Find))
        assertEquals(1, pageSlideDir(MenuPage.Perm))
    }

    @Test
    fun menuPageHasTheStatesItNeeds() {
        assertEquals(
            listOf(MenuPage.Rows, MenuPage.Find, MenuPage.Perm),
            MenuPage.entries.toList(),
        )
    }
}