/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-27
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Pins the two level risk model of the whole tool surface: the root module flash is the
 * single extreme tool that asks on every call, everything else is high risk and still
 * follows the stored policy.
 */

package b.ai.agent.tool

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ToolRiskTest {

    // Only the root module flash may be extreme
    @Test
    fun moduleFlashIsTheSingleExtremeTool() {
        assertEquals(ToolRisk.EXTREME, Tools.risk(Tools.MOD))
        assertTrue(Tools.alwaysConfirm(Tools.MOD))
    }

    // Shell style tools are high risk, never extreme: a stored allow still applies to them
    @Test
    fun shellStyleToolsArePlainHighRisk() {
        listOf(Tools.SHELL, Tools.LINUX, Tools.SSH_SUDO, Tools.SSH_EXEC, Tools.JS, Tools.DELETE)
            .forEach { name ->
                assertEquals("$name must be high risk", ToolRisk.HIGH, Tools.risk(name))
                assertFalse("$name must not force a re-confirm", Tools.alwaysConfirm(name))
            }
    }

    // Read only tools are high risk too, the level no longer depends on the side effect
    @Test
    fun readOnlyToolsAreHighRiskAsWell() {
        listOf(Tools.READ, Tools.HELP, Tools.FX, Tools.WORLD_TIME, Tools.CHAT_CONTEXT, Tools.DEVICE)
            .forEach { name ->
                assertEquals("$name must be high risk", ToolRisk.HIGH, Tools.risk(name))
                assertFalse("$name must not force a re-confirm", Tools.alwaysConfirm(name))
            }
    }

    // The whole surface has to be covered, with no tool left unclassified
    @Test
    fun everyRegisteredToolIsClassified() {
        assertTrue("surface looks empty", Tools.all.size > 10)
        Tools.all.forEach { name ->
            val extreme = Tools.risk(name) == ToolRisk.EXTREME
            assertEquals("alwaysConfirm must follow the extreme level", extreme, Tools.alwaysConfirm(name))
        }
        // Module flashing is only registered when a manager is present, so allow both shapes
        val extreme = Tools.all.filter { Tools.risk(it) == ToolRisk.EXTREME }
        assertEquals("only the module flash may be extreme", if (Tools.MOD in Tools.all) listOf(Tools.MOD) else emptyList(), extreme)
    }
}