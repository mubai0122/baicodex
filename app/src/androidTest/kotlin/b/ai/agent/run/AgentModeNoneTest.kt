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

// Instrumented tests for the "none" agent mode that disables every prompt injection.
package b.ai.agent.run

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import b.ai.R
import b.ai.agent.tool.Tools
import b.ai.core.cfg.app.AgentMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AgentModeNoneTest {

    // The new mode must sit at the very end so it renders last in the mode sheet
    @Test
    fun noneIsTheLastEntry() {
        assertEquals(AgentMode.NONE, AgentMode.entries.last())
    }

    // The persisted id and lookup must round trip
    @Test
    fun noneIdRoundTrips() {
        assertEquals("none", AgentMode.NONE.id)
        assertEquals(AgentMode.NONE, AgentMode.of("none"))
    }

    // Unknown ids still fall back to standard, the new mode must not disturb that
    @Test
    fun unknownIdStillFallsBackToStandard() {
        assertEquals(AgentMode.STANDARD, AgentMode.of(null))
        assertEquals(AgentMode.STANDARD, AgentMode.of("bogus"))
    }

    // Only the none mode turns injection off
    @Test
    fun onlyNoneDisablesInjection() {
        assertTrue(AgentMode.NONE.noInject)
        for (m in AgentMode.entries) {
            if (m != AgentMode.NONE) assertFalse("$m must keep injection on", m.noInject)
        }
    }

    // Tool availability stays fully open in none mode, only the system prompt drops the list
    @Test
    fun noneModeKeepsEveryToolAllowed() {
        val before = Tools.modeSrc
        try {
            Tools.modeSrc = { AgentMode.NONE }
            for (t in Tools.all) {
                assertTrue("$t must stay allowed in none mode", Tools.allowed(t))
            }
        } finally {
            Tools.modeSrc = before
        }
    }

    // The label, description and explanation strings must exist for the new mode
    @Test
    fun noneModeStringsArePresent() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        assertTrue(ctx.getString(R.string.mode_none).isNotBlank())
        assertTrue(ctx.getString(R.string.mode_none_desc).isNotBlank())
        assertTrue(ctx.getString(R.string.mode_none_tip).isNotBlank())
    }
}
