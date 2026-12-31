/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-14 08:05:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

// Instrumented tests for the per page gate of the ask sheet.
package b.ai.ui.dialog

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.ui.dialog.sheet.AskPage

/**
 * The next button used to advance with no check at all. These cases pin the rule the
 * user asked for: a page is answerable only with a picked option or real custom text,
 * while an open but empty custom field must not unlock it.
 */
@RunWith(AndroidJUnit4::class)
class AskPageTest {

    @Test
    fun pickedOptionUnlocksThePage() {
        assertTrue(AskPage.answered(listOf(0), ""))
        assertTrue(AskPage.answered(listOf(0, 2), ""))
    }

    @Test
    fun emptyCustomFieldDoesNotUnlock() {
        // Tapping "fill it myself" and typing nothing is the exact shape the user reported
        assertFalse(AskPage.answered(emptyList(), ""))
        assertFalse(AskPage.answered(emptyList(), "   "))
        assertFalse(AskPage.answered(emptyList(), "\n"))
    }

    @Test
    fun customTextWithoutOptionUnlocks() {
        assertTrue(AskPage.answered(emptyList(), "自填答案"))
    }

    @Test
    fun optionAndCustomBothPresentStillUnlocks() {
        assertTrue(AskPage.answered(listOf(1), "补充说明"))
    }
}