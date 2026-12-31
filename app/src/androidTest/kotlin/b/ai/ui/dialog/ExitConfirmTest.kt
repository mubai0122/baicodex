/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-15 04:40:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Instrumented tests for the back-press exit confirmation gate.
 *
 * The gate decides whether a back press at the current screen arms the exit card. Getting
 * it wrong is either annoying (card never appears) or destructive (the app quits while the
 * user is navigating a secondary page), so every branch is pinned here.
 */

package b.ai.ui.dialog

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.ui.dialog.fatal.armExitConfirm

@RunWith(AndroidJUnit4::class)
class ExitConfirmTest {

    @Test
    fun armedAtChatRootWithConfirmOn() {
        assertTrue("chat root must arm the card", armExitConfirm("chat", true, false))
    }

    @Test
    fun neverArmedWhenConfirmIsOff() {
        assertFalse("off keeps the old instant exit", armExitConfirm("chat", false, false))
    }

    @Test
    fun neverArmedOnSecondaryPages() {
        // Settings and the other secondary routes already have their own back handling
        listOf("settings", "pet", "workspace", "plugins", "dsh").forEach { screen ->
            assertFalse("$screen must not arm the card", armExitConfirm(screen, true, false))
        }
    }

    @Test
    fun neverArmedWhileAnOverlayOwnsTheBackPress() {
        // A dialog or panel on screen must consume the back press first
        assertFalse("overlay wins the back press", armExitConfirm("chat", true, true))
    }

    @Test
    fun gateTableCoveresEveryCombination() {
        // Exhaustive: only the single armed combination is true
        val rows = 0..1
        rows.forEach { s ->
            rows.forEach { c ->
                rows.forEach { b ->
                    val got = armExitConfirm("chat", c == 1, b == 1)
                    val want = c == 1 && b == 0
                    assertTrue("chat/$c/$b expected $want", got == want)
                }
            }
        }
    }
}
