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
 * Pins the quota card of the model config page against the generated settings index.
 *
 * The card only renders for the three coding tool vendors, so the settings search has to reach
 * its strings through the generated index. A missing entry would make the quota bars invisible
 * to the search without any compile error, so the coverage is asserted here.
 */

package b.ai.ui.screen.settings.model.card.prov

import androidx.test.ext.junit.runners.AndroidJUnit4
import b.ai.R
import b.ai.core.model.quota.Quota
import b.ai.ui.screen.settings.core.SeTextByPage
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class QuotaCardIndexTest {

    // The card title and subtitle are searchable on the model page
    @Test
    fun quotaCardStringsAreIndexedOnTheModelPage() {
        val ids = SeTextByPage["model_cfg"].orEmpty()
        assertTrue("quota title missing", ids.contains(R.string.qb_title))
        assertTrue("quota subtitle missing", ids.contains(R.string.qb_sub))
        assertTrue("quota loading text missing", ids.contains(R.string.qb_loading))
        assertTrue("quota empty reset text missing", ids.contains(R.string.qb_reset_none))
    }

    // The format templates stay out of the index, they are never plain searchable text
    @Test
    fun formatTemplatesStayOutOfTheIndex() {
        val ids = SeTextByPage["model_cfg"].orEmpty()
        assertFalse("qb_used is a template", ids.contains(R.string.qb_used))
        assertFalse("qb_reset is a template", ids.contains(R.string.qb_reset))
        assertFalse("qb_plan is a template", ids.contains(R.string.qb_plan))
    }

    // Every window label of the three vendors stays reachable, the card swaps them at runtime
    @Test
    fun everyWindowLabelIsIndexed() {
        val ids = SeTextByPage["model_cfg"].orEmpty()
        listOf(
                R.string.qb_win_h5,
                R.string.qb_win_d7,
                R.string.qb_win_rolling,
                R.string.qb_win_weekly,
                R.string.qb_win_monthly,
            )
            .forEach { assertTrue("window label ${ids.size} missing", ids.contains(it)) }
    }

    // The failure hints belong to the card too, a login hint must not fall out of the index
    @Test
    fun failureHintsAreIndexed() {
        val ids = SeTextByPage["model_cfg"].orEmpty()
        assertTrue("login hint missing", ids.contains(R.string.qb_fail_login))
        assertTrue("rate hint missing", ids.contains(R.string.qb_fail_rate))
    }

    // Only the three coding tool vendors own a quota endpoint, the rest stay untouched
    @Test
    fun onlyTheCodingToolVendorsOwnQuota() {
        assertTrue(Quota.supports("codex"))
        assertTrue(Quota.supports("claudecode"))
        assertTrue(Quota.supports("opencode"))
        assertFalse("a plain api vendor must stay out", Quota.supports("deepseek"))
        assertFalse("the local runtime must stay out", Quota.supports("local"))
    }
}