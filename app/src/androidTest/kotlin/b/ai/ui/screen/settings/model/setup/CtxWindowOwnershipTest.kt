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
 * Pins the ownership of the context window settings after the duplicated section was dropped.
 *
 * The window selects now live inside the model edit form alone, so the model config page must
 * no longer index the removed section title or the removed default window select, while the
 * form keeps its own per profile select. The compaction page keeps only the threshold, the
 * trigger and the usage numbers.
 */

package b.ai.ui.screen.settings.model.setup

import androidx.test.ext.junit.runners.AndroidJUnit4
import b.ai.R
import b.ai.ui.screen.settings.chat.CTX_MAX_CHOICES
import b.ai.ui.screen.settings.chat.CTX_WIN_CHOICES
import b.ai.ui.screen.settings.core.SeTextByPage
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CtxWindowOwnershipTest {

    // The duplicated section left the page, only the edit form still owns the window selects
    @Test
    fun windowSectionLeftTheModelPage() {
        val ids = SeTextByPage["model_cfg"].orEmpty()
        assertFalse("se_ctx_win_t must leave model_cfg", ids.contains(R.string.se_ctx_win_t))
        assertFalse("se_ctx_win_d must leave model_cfg", ids.contains(R.string.se_ctx_win_d))
        assertFalse("se_094 must leave model_cfg", ids.contains(R.string.se_094))
        assertFalse("se2_ctx_own must leave model_cfg", ids.contains(R.string.se2_ctx_own))
    }

    // The edit form still carries the per profile window select the page used to repeat
    @Test
    fun windowSelectStaysInTheEditForm() {
        val ids = SeTextByPage["model_cfg"].orEmpty()
        assertTrue("per profile window select missing", ids.contains(R.string.ms_ctx_total))
        assertTrue("per profile window hint missing", ids.contains(R.string.ms_ctx_total_tip))
        assertTrue("max window select missing", ids.contains(R.string.se_ctx_max))
    }

    // The compaction page must no longer carry the two window selects
    @Test
    fun windowSettingsLeftTheCompactionPage() {
        val chatCtx = SeTextByPage["chat_ctx"].orEmpty()
        assertFalse("se_094 must leave chat_ctx", chatCtx.contains(R.string.se_094))
        assertFalse("se_ctx_max must leave chat_ctx", chatCtx.contains(R.string.se_ctx_max))
    }

    // The compaction page keeps its own strings, so the split never empties it
    @Test
    fun compactionPageKeepsItsOwnStrings() {
        val chatCtx = SeTextByPage["chat_ctx"].orEmpty()
        assertTrue(chatCtx.contains(R.string.se_092))
        assertTrue(chatCtx.contains(R.string.se_cmp_mode))
        assertTrue(chatCtx.contains(R.string.se_cmp_cnt_label))
    }

    // Both window choice lists stay shared between the model form and the model page
    @Test
    fun bothChoiceListsStaySharedWithTheModelForm() {
        assertTrue(CTX_WIN_CHOICES.isNotEmpty())
        assertTrue(CTX_MAX_CHOICES.isNotEmpty())
        assertTrue(CTX_MAX_CHOICES.contains(200_000))
    }
}