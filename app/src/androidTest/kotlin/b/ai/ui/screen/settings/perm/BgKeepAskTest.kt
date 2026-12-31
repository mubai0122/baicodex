/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-19
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Instrumented tests for the countdown lengths of the background authorization dialogs.
 *
 * Each number is a product decision (2s to grant, 3s to revoke, 2s to switch recents hiding off),
 * so it is pinned here rather than left to drift inside a composable.
 */

package b.ai.ui.screen.settings.perm

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.ui.screen.settings.perm.a11y.bgAskSeconds

@RunWith(AndroidJUnit4::class)
class BgKeepAskTest {

    @Test
    fun grantWaitsTwoSeconds() {
        assertEquals(2, bgAskSeconds("grant"))
    }

    @Test
    fun revokeWaitsThreeSeconds() {
        assertEquals(3, bgAskSeconds("revoke"))
    }

    @Test
    fun hideOffWaitsTwoSeconds() {
        assertEquals(2, bgAskSeconds("hideOff"))
    }

    @Test
    fun unknownKindFallsBackToTheShorterWait() {
        assertEquals(2, bgAskSeconds("somethingElse"))
    }
}