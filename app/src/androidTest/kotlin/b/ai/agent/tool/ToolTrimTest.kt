/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-31
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Pins the trimmed tool entry produced by partial injection.
 *
 * A tool switched off in partial mode is not dropped from the request any more. It still
 * reaches the model as a name plus a one line summary with an empty parameter table, so the
 * model knows the capability exists and looks the real parameters up with tool_help. The
 * full lookup table keeps every parameter, otherwise tool_help could not answer for it.
 */

package b.ai.agent.tool

import androidx.test.core.app.ApplicationProvider
import b.ai.core.cfg.app.AgentMode
import b.ai.core.cfg.app.Cfg
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class ToolTrimTest {

    private var modeBefore = AgentMode.STANDARD
    private var injectBefore = Cfg.INJECT_ALL
    private val restored = LinkedHashMap<String, Boolean>()

    @Before
    fun setUp() {
        Cfg.init(ApplicationProvider.getApplicationContext())
        modeBefore = Cfg.agentMode
        injectBefore = Cfg.toolInjectMode
        Cfg.agentMode = AgentMode.STANDARD
    }

    @After
    fun tearDown() {
        Cfg.agentMode = modeBefore
        Cfg.toolInjectMode = injectBefore
        restored.forEach { (tool, on) -> Cfg.setToolInjectSchema(tool, on) }
    }

    // Function object of one tool in a given table
    private fun fnOf(arr: org.json.JSONArray, name: String): JSONObject? {
        for (i in 0 until arr.length()) {
            val f = arr.optJSONObject(i)?.optJSONObject("function") ?: continue
            if (f.optString("name") == name) return f
        }
        return null
    }

    // Number of parameters a function object declares
    private fun propCount(f: JSONObject?): Int =
        f?.optJSONObject("parameters")?.optJSONObject("properties")?.length() ?: 0

    // A switched off tool keeps a summary and loses the parameters
    @Test
    fun switchedOffToolKeepsASummaryOnly() {
        Cfg.toolInjectMode = Cfg.INJECT_PARTIAL
        Cfg.setToolInjectSchema(Tools.TODO, false)
        restored[Tools.TODO] = false
        val fn = fnOf(Tools.definitions(), Tools.TODO)
        assertTrue("a switched off tool must still be sent", fn != null)
        assertTrue("a trimmed tool must carry a summary", fn!!.optString("description").isNotBlank())
        assertEquals("a trimmed tool must expose no parameter", 0, propCount(fn))
        // The lookup table keeps the real parameters so tool_help can still answer
        assertTrue(
            "tool_help must keep the parameters",
            propCount(fnOf(Tools.allDefinitions(), Tools.TODO)) > 0,
        )
    }

    // The trimmed summary is a single short line, not the whole long description
    @Test
    fun trimmedSummaryStaysShort() {
        Cfg.toolInjectMode = Cfg.INJECT_PARTIAL
        Cfg.setToolInjectSchema(Tools.READ, false)
        restored[Tools.READ] = false
        val brief = fnOf(Tools.definitions(), Tools.READ)!!.optString("description")
        val full = fnOf(Tools.allDefinitions(), Tools.READ)!!.optString("description")
        assertTrue("the trimmed summary must be shorter than the full text", brief.length < full.length)
        assertFalse("the trimmed summary must stay on one line", brief.contains("\n"))
        assertTrue("the trimmed summary must stay short", brief.length < 90)
    }

    // Trimming is partial only, names mode drops the switched off tools entirely
    @Test
    fun namesModeStillDropsInsteadOfTrimming() {
        Cfg.toolInjectMode = Cfg.INJECT_NAMES
        assertFalse("placeholders are not trimmed", Tools.briefed(Tools.TODO))
        assertEquals("only tool_help is sent", null, fnOf(Tools.definitions(), Tools.TODO))
        assertTrue("tool_help always ships", fnOf(Tools.definitions(), Tools.HELP) != null)
    }

    // All mode trims nothing, every entry keeps its parameter table
    @Test
    fun allModeNeverTrims() {
        Cfg.toolInjectMode = Cfg.INJECT_ALL
        assertFalse("all mode trims nothing", Tools.briefed(Tools.TODO))
        assertTrue(propCount(fnOf(Tools.definitions(), Tools.TODO)) > 0)
    }

    // The trimmed entry stays a legal call, otherwise the model sees a dead definition
    @Test
    fun trimmedEntryIsStillCallable() {
        Cfg.toolInjectMode = Cfg.INJECT_PARTIAL
        val arr = Tools.definitions()
        for (i in 0 until arr.length()) {
            val n = arr.optJSONObject(i)?.optJSONObject("function")?.optString("name").orEmpty()
            if (n.isEmpty()) continue
            assertTrue("trimmed but not callable: " + n, Tools.allowed(n))
        }
    }

    // A trimmed entry carries no timeout knob either, the parameter table stays empty
    @Test
    fun trimmedEntryHasNoTimeoutKnob() {
        Cfg.toolInjectMode = Cfg.INJECT_PARTIAL
        Cfg.setToolInjectSchema(Tools.TODO, false)
        restored[Tools.TODO] = false
        val params = fnOf(Tools.definitions(), Tools.TODO)!!.optJSONObject("parameters")
        val props = params?.optJSONObject("properties")
        assertEquals("a trimmed entry must declare no parameter", 0, props?.length() ?: 0)
    }
}
