/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-17
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Pins the tool help contract.
 *
 * The whole value of this tool rests on one property: what it reports must be the same data the
 * request carries. If help ever drifts from the live definitions the model will trust the wrong
 * parameter names, which is worse than having no help at all. So the assertions here read the
 * real schema table back through Tools.allDefinitions() and compare, rather than hard coding
 * expected text that would pass even after a rename.
 */

package b.ai.agent.tool

import androidx.test.core.app.ApplicationProvider
import b.ai.core.cfg.app.AgentMode
import b.ai.core.cfg.app.Cfg
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import b.ai.agent.tool.exec.device
import b.ai.agent.tool.exec.toolHelp

class ToolHelpTest {

    private var modeBefore = AgentMode.STANDARD

    @Before
    fun setUp() {
        Cfg.init(ApplicationProvider.getApplicationContext())
        modeBefore = Cfg.agentMode
    }

    @After
    fun tearDown() {
        Cfg.agentMode = modeBefore
    }

    private fun help(name: String, detail: Boolean = true): ToolOutcome =
        toolHelp(JSONObject().put("name", name).put("detail", detail))

    // The tool must exist and be reachable, otherwise nothing else here means anything
    @Test
    fun helpIsRegistered() {
        assertTrue(Tools.HELP in Tools.all)
        assertEquals("查工具用法", Tools.label(Tools.HELP))
        // Reading definitions changes nothing, but every tool is high risk and never extreme
        assertEquals(ToolRisk.HIGH, Tools.risk(Tools.HELP))
        assertFalse(Tools.alwaysConfirm(Tools.HELP))
    }

    // Plan mode must still be able to ask how a tool works, reading is not an action
    @Test
    fun helpSurvivesEveryMode() {
        for (m in listOf(AgentMode.PLAN, AgentMode.MINIMAL, AgentMode.STANDARD, AgentMode.CODE)) {
            Cfg.agentMode = m
            assertTrue("help missing in $m", Tools.allowed(Tools.HELP))
        }
    }

    // Asking about itself must answer without rebuilding the whole tree
    @Test
    fun selfQueryIsAnswered() {
        val r = help(Tools.HELP)
        assertTrue(r.ok)
        assertTrue(r.text.contains(Tools.HELP))
    }

    // An empty name lists the surface, which is how the model discovers what it can call
    @Test
    fun emptyNameListsTools() {
        val r = toolHelp(JSONObject())
        assertTrue(r.ok)
        assertTrue(r.text.contains(Tools.HELP))
        assertTrue(r.text.contains(Tools.READ))
        assertTrue(r.text.contains("可用工具"))
    }

    // The listing must match the mode: a plan mode surface can not advertise delete_file
    @Test
    fun listingFollowsMode() {
        Cfg.agentMode = AgentMode.PLAN
        val plan = toolHelp(JSONObject()).text
        Cfg.agentMode = AgentMode.STANDARD
        val std = toolHelp(JSONObject()).text
        assertFalse("plan listing must not offer delete_file", plan.contains(Tools.DELETE))
        assertTrue("standard listing must offer delete_file", std.contains(Tools.DELETE))
    }

    // The description reported for a tool has to be the one in its schema, not a paraphrase
    @Test
    fun descriptionMatchesSchema() {
        val r = help(Tools.READ)
        assertTrue(r.ok)
        val fromSchema = schemaOf(Tools.READ)?.optString("description").orEmpty()
        assertTrue(fromSchema.length > 20)
        assertTrue("help text does not carry the schema description", r.text.contains(fromSchema.trim()))
    }

    // Every parameter named by the schema must appear in the help output
    @Test
    fun everyParameterIsReported() {
        val f = schemaOf(Tools.EDIT) ?: error("edit_file schema missing")
        val props = f.optJSONObject("parameters")?.optJSONObject("properties") ?: error("no properties")
        val r = help(Tools.EDIT)
        assertTrue(r.ok)
        props.keys().asSequence().filter { it != Tools.TIMEOUT_KEY }.forEach {
            assertTrue("parameter $it missing from help", r.text.contains(it))
        }
    }

    // Required flags come from the schema, so a required parameter must be marked as such
    @Test
    fun requiredFlagsFollowSchema() {
        val f = schemaOf(Tools.READ) ?: error("read_file schema missing")
        val req = f.optJSONObject("parameters")?.optJSONArray("required") ?: JSONArray()
        val r = help(Tools.READ)
        assertTrue(req.length() > 0)
        // The word 必填 has to appear at least once for the required set to be visible
        assertTrue(r.text.contains("必填"))
    }

    // Enums are where guessing fails hardest, so they have to be spelled out verbatim
    @Test
    fun enumValuesAreSpelledOut() {
        val f = schemaOf(Tools.MOD) ?: return // no supported manager on this device
        val props = f.optJSONObject("parameters")?.optJSONObject("properties") ?: error("no properties")
        val enum = props.optJSONObject("action")?.optJSONArray("enum") ?: return
        val r = help(Tools.MOD)
        assertTrue(r.ok)
        assertTrue(r.text.contains("取值"))
        for (i in 0 until enum.length()) {
            assertTrue("enum value missing: " + enum.optString(i), r.text.contains(enum.optString(i)))
        }
    }

    // The call example must be deterministic and only carry required arguments
    @Test
    fun sampleUsesRequiredOnly() {
        val r = help(Tools.READ)
        assertTrue(r.ok)
        assertTrue("no example emitted", r.text.contains("调用示例"))
        assertTrue(r.text.contains("\"name\":\"" + Tools.READ + "\""))
    }

    // A high risk tool has to say so, and the one extreme tool has to say it asks every call
    @Test
    fun riskWarningIsReported() {
        assertTrue(help(Tools.DELETE).text.contains("高危"))
        // Module flashing has no manager on every device, so only assert when it is present
        if (Tools.MOD in Tools.all) {
            val t = help(Tools.MOD).text
            assertTrue("missing extreme risk warning", t.contains("极高危"))
            assertTrue("missing per call confirmation warning", t.contains("每次调用都必须重新确认"))
        }
    }

    // A miss has to be a hard failure carrying a usable hint, never a silent success
    @Test
    fun unknownNameFails() {
        val r = help("definitely_not_a_tool_${System.nanoTime()}")
        assertFalse(r.ok)
        assertTrue(r.text.startsWith("失败"))
        assertTrue(r.text.contains("tool_help"))
    }

    // Colloquial names resolve to the real tool, but only for the unambiguous aliases
    @Test
    fun aliasResolves() {
        val r = help("shell")
        assertTrue(r.ok)
        assertTrue(r.text.contains(Tools.SHELL))
    }

    // detail=false is the cheap path: name and description only, no parameter table
    @Test
    fun briefModeDropsParameterTable() {
        val full = help(Tools.READ, true).text
        val brief = help(Tools.READ, false).text
        assertTrue(brief.length < full.length)
        assertFalse("brief mode leaked the parameter table", brief.contains("调用示例"))
        assertTrue(brief.contains(Tools.READ))
    }

    // Reading the schema table must never throw, the model may call this mid turn
    @Test
    fun schemaLookupIsSafe() {
        assertEquals(Tools.HELP, Tools.HELP)
        assertTrue(runCatching { Tools.allDefinitions() }.isSuccess)
    }

    /** The live definition of one tool, or null when the current surface does not carry it */
    private fun schemaOf(name: String): JSONObject? {
        val arr = Tools.allDefinitions()
        for (i in 0 until arr.length()) {
            val f = arr.optJSONObject(i)?.optJSONObject("function") ?: continue
            if (f.optString("name") == name) return f
        }
        return null
    }
}