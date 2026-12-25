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
 * Decision matrix of the quick permission gate: one verdict per tool call
 * plus the permanence rule for the confirm dialog.
 */

package b.ai.agent.tool

import org.junit.Assert.assertEquals
import org.junit.Test

class PermPolicyTest {

    private val allow = PermPolicy.Decision.ALLOW
    private val deny = PermPolicy.Decision.DENY
    private val ask = PermPolicy.Decision.ASK

    @Test
    fun modeOfFallsBackToFollow() {
        assertEquals(PermQuick.FOLLOW, PermQuick.of("follow"))
        assertEquals(PermQuick.ASK_ALL, PermQuick.of("ask_all"))
        assertEquals(PermQuick.OPEN, PermQuick.of("open"))
        assertEquals(PermQuick.DENY, PermQuick.of("deny"))
        assertEquals(PermQuick.FOLLOW, PermQuick.of("nope"))
        assertEquals(PermQuick.FOLLOW, PermQuick.of(null))
    }

    @Test
    fun followKeepsClassicChain() {
        assertEquals(allow, PermPolicy.decision(PermQuick.FOLLOW, "allow", alwaysConfirm = false, highRisk = false))
        // A stored allow never rides past an always confirm tool
        assertEquals(ask, PermPolicy.decision(PermQuick.FOLLOW, "allow", alwaysConfirm = true, highRisk = true))
        assertEquals(deny, PermPolicy.decision(PermQuick.FOLLOW, "deny", alwaysConfirm = false, highRisk = true))
        assertEquals(ask, PermPolicy.decision(PermQuick.FOLLOW, "ask", alwaysConfirm = false, highRisk = true))
    }

    @Test
    fun askAllAsksEveryCall() {
        listOf("allow", "ask", "deny").forEach { policy ->
            assertEquals(ask, PermPolicy.decision(PermQuick.ASK_ALL, policy, alwaysConfirm = false, highRisk = false))
        }
        assertEquals(ask, PermPolicy.decision(PermQuick.ASK_ALL, "allow", alwaysConfirm = true, highRisk = true))
    }

    @Test
    fun openAllowsButStillGatesHighRisk() {
        assertEquals(allow, PermPolicy.decision(PermQuick.OPEN, "ask", alwaysConfirm = false, highRisk = false))
        assertEquals(allow, PermPolicy.decision(PermQuick.OPEN, "deny", alwaysConfirm = false, highRisk = false))
        assertEquals(ask, PermPolicy.decision(PermQuick.OPEN, "allow", alwaysConfirm = false, highRisk = true))
        assertEquals(ask, PermPolicy.decision(PermQuick.OPEN, "allow", alwaysConfirm = true, highRisk = false))
    }

    @Test
    fun denyBlocksEverything() {
        listOf("allow", "ask", "deny").forEach { policy ->
            assertEquals(deny, PermPolicy.decision(PermQuick.DENY, policy, alwaysConfirm = false, highRisk = false))
        }
        assertEquals(deny, PermPolicy.decision(PermQuick.DENY, "allow", alwaysConfirm = true, highRisk = true))
    }

    @Test
    fun quickModesGrantNoPermanentAnswer() {
        assertEquals(true, PermPolicy.alwaysAsk(PermQuick.ASK_ALL, alwaysConfirm = false, highRisk = false))
        assertEquals(true, PermPolicy.alwaysAsk(PermQuick.OPEN, alwaysConfirm = false, highRisk = true))
        assertEquals(false, PermPolicy.alwaysAsk(PermQuick.OPEN, alwaysConfirm = false, highRisk = false))
        assertEquals(false, PermPolicy.alwaysAsk(PermQuick.FOLLOW, alwaysConfirm = false, highRisk = true))
        assertEquals(true, PermPolicy.alwaysAsk(PermQuick.FOLLOW, alwaysConfirm = true, highRisk = true))
    }
}