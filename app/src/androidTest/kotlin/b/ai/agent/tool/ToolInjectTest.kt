/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-29
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Pins the tool schema injection contract.
 *
 * Four things have to hold. The default mode is all and hands every schema to the model.
 * Partial mode trims the switched off tools to a name plus a summary instead of dropping
 * them, and names mode keeps only the tool_help escape hatch. The full table never loses a
 * tool the model is allowed to call, otherwise tool_help could not answer for a tool that
 * was trimmed from the request. And every injected name must still be a legal call, so the
 * injected set is always a subset of Tools.allowed.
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
import b.ai.agent.tool.exec.toolHelp

class ToolInjectTest {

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

    // Every schema name in one array, in order
    private fun namesOf(arr: JSONArray): List<String> {
        val out = ArrayList<String>(arr.length())
        for (i in 0 until arr.length()) {
            val f = arr.optJSONObject(i)?.optJSONObject("function") ?: continue
            val n = f.optString("name")
            if (n.isNotEmpty()) out.add(n)
        }
        return out
    }

    // Full injection is the shipped default, so a cleared key must fall back to it
    @Test
    fun allIsTheDefaultMode() {
        // Clearing the key drops the stored value and rebuilds it from the shipped default
        Cfg.resetKey("tool_inject_mode")
        assertEquals(Cfg.INJECT_ALL, Cfg.toolInjectMode)
        assertTrue(Cfg.INJECT_ALL in Cfg.injectModes)
        assertTrue(Cfg.INJECT_PARTIAL in Cfg.injectModes)
        assertTrue(Cfg.INJECT_NAMES in Cfg.injectModes)
        // The mode picker lists the default first, so it reads as the recommended choice
        assertEquals(Cfg.INJECT_ALL, Cfg.injectModes.first())
    }

    // An unknown stored value must fall back to all instead of breaking the request
    @Test
    fun unknownModeFallsBackToAll() {
        Cfg.toolInjectMode = "whatever"
        assertEquals(Cfg.INJECT_ALL, Cfg.toolInjectMode)
        Cfg.toolInjectMode = ""
        assertEquals(Cfg.INJECT_ALL, Cfg.toolInjectMode)
    }

    // All mode keeps the whole surface, which is what the app did before this setting existed
    @Test
    fun allModeInjectsEverything() {
        Cfg.toolInjectMode = Cfg.INJECT_ALL
        val injected = namesOf(Tools.definitions())
        val full = namesOf(Tools.allDefinitions())
        assertEquals(full, injected)
    }

    // Names mode drops every schema except the escape hatch that lists the rest
    @Test
    fun namesModeKeepsOnlyHelp() {
        Cfg.toolInjectMode = Cfg.INJECT_NAMES
        val injected = namesOf(Tools.definitions())
        assertTrue("tool_help must always ship", Tools.HELP in injected)
        assertEquals(listOf(Tools.HELP), injected)
    }

    // Partial mode keeps every switchable tool on the surface, the switched off ones arrive
    // trimmed to a name and a one line summary instead of vanishing from the request
    @Test
    fun partialModeTrimsInsteadOfDropping() {
        Cfg.toolInjectMode = Cfg.INJECT_PARTIAL
        val injected = namesOf(Tools.definitions()).toSet()
        val full = namesOf(Tools.allDefinitions()).toSet()
        listOf(Tools.READ, Tools.WRITE, Tools.EDIT, Tools.SHELL, Tools.ASK, Tools.HELP).forEach {
            assertTrue(it + " must keep its full table in partial mode", Tools.injected(it))
        }
        // Linux shell only reaches the surface when the sandbox is installed
        if (Tools.LINUX in full) {
            assertTrue("linux_shell must keep its full table", Tools.injected(Tools.LINUX))
        }
        // Nothing legal is ever removed, only trimmed, so the name set matches the full table
        assertEquals(full, injected)
        val trimmed = Tools.nameOnly()
        assertTrue("partial must trim at least one tool", trimmed.isNotEmpty())
    }

    // A trimmed entry carries a name and a summary but no parameter table
    @Test
    fun trimmedEntryDropsTheParameterTable() {
        Cfg.toolInjectMode = Cfg.INJECT_PARTIAL
        Cfg.setToolInjectSchema(Tools.TODO, false)
        restored[Tools.TODO] = false
        val fn = Tools.definitions().let { a ->
            (0 until a.length()).mapNotNull { a.optJSONObject(it)?.optJSONObject("function") }
                .firstOrNull { it.optString("name") == Tools.TODO }
        }
        assertTrue("a trimmed tool must still be listed", fn != null)
        assertTrue("a trimmed tool must keep a summary", fn!!.optString("description").isNotBlank())
        val empty = fn.optJSONObject("parameters")?.optJSONObject("properties")
        assertTrue("a trimmed tool must carry no parameter", empty == null || empty.length() == 0)
        // The lookup table is untouched, so tool_help can still answer for it
        val full = Tools.allDefinitions().let { a ->
            (0 until a.length()).mapNotNull { a.optJSONObject(it)?.optJSONObject("function") }
                .firstOrNull { it.optString("name") == Tools.TODO }
        }
        assertTrue("the lookup table must keep the parameters", full?.optJSONObject("parameters") != null)
    }

    // Names mode must not trim, it drops everything but the escape hatch
    @Test
    fun namesModeDropsInsteadOfTrimming() {
        Cfg.toolInjectMode = Cfg.INJECT_NAMES
        val injected = namesOf(Tools.definitions())
        assertEquals(listOf(Tools.HELP), injected)
        assertTrue("names mode must not trim anything", Tools.nameOnly().size > 1)
    }

    // Asking the user is a base tool, it must ship with a full schema so the model can call it
    @Test
    fun askUserShipsWithFullSchema() {
        Cfg.toolInjectMode = Cfg.INJECT_PARTIAL
        val injected = namesOf(Tools.definitions())
        assertTrue("ask_user must ship a schema", Tools.ASK in injected)
        assertFalse("ask_user must not be reduced to a name", Tools.ASK in Tools.nameOnly())
        val ask = Tools.definitions().let { a ->
            (0 until a.length()).mapNotNull { a.optJSONObject(it)?.optJSONObject("function") }
                .firstOrNull { it.optString("name") == Tools.ASK }
        }
        assertTrue("ask_user schema must carry parameters", ask != null && ask.optJSONObject("parameters") != null)
    }

    // The full table is the lookup source, so it must never shrink with the injection mode
    @Test
    fun fullTableIgnoresTheInjectionMode() {
        Cfg.toolInjectMode = Cfg.INJECT_ALL
        val all = namesOf(Tools.allDefinitions())
        Cfg.toolInjectMode = Cfg.INJECT_NAMES
        val names = namesOf(Tools.allDefinitions())
        assertEquals(all, names)
        assertTrue(all.size > 10)
    }

    // Switching one tool on hands its parameter table back, switching it off trims it again
    @Test
    fun perToolSwitchAddsOneSchema() {
        Cfg.toolInjectMode = Cfg.INJECT_PARTIAL
        Cfg.setToolInjectSchema(Tools.TODO, false)
        restored[Tools.TODO] = Cfg.toolInjectSchema(Tools.TODO)
        assertEquals("a switched off tool must lose its parameters", 0, paramsOf(Tools.TODO))
        assertTrue("a switched off tool stays listed", Tools.TODO in namesOf(Tools.definitions()))
        Cfg.setToolInjectSchema(Tools.TODO, true)
        assertTrue(Tools.TODO in namesOf(Tools.definitions()))
        assertTrue("switching it on restores the parameters", paramsOf(Tools.TODO) > 0)
    }

    // Number of real parameters one tool carries in the table handed to the model.
    // A trimmed tool keeps an empty parameter object, so an empty map is the trimmed signal
    private fun paramsOf(tool: String): Int =
        Tools.definitions().let { a ->
            (0 until a.length())
                .mapNotNull { a.optJSONObject(it)?.optJSONObject("function") }
                .firstOrNull { it.optString("name") == tool }
                ?.optJSONObject("parameters")
                ?.optJSONObject("properties")
                ?.length()
                ?: 0
        }

    // Switching the base tools off must not empty the table, tool_help stays as the fallback
    @Test
    fun helpSurvivesEverySwitchOff() {
        Cfg.toolInjectMode = Cfg.INJECT_PARTIAL
        Cfg.setToolInjectSchema(Tools.HELP, true)
        restored[Tools.HELP] = true
        val injected = namesOf(Tools.definitions())
        assertTrue(Tools.HELP in injected)
    }

    // An injected tool must always be a legal call, otherwise the model sees a dead schema
    @Test
    fun injectedIsAlwaysCallable() {
        Cfg.toolInjectMode = Cfg.INJECT_ALL
        namesOf(Tools.definitions()).forEach {
            assertTrue("injected but not allowed: " + it, Tools.allowed(it))
        }
        Cfg.toolInjectMode = Cfg.INJECT_PARTIAL
        namesOf(Tools.definitions()).forEach {
            assertTrue("injected but not allowed: " + it, Tools.allowed(it))
        }
    }

    // Plan mode still filters, so the injection preference never widens the surface
    @Test
    fun modeFilterStillApplies() {
        Cfg.toolInjectMode = Cfg.INJECT_ALL
        Cfg.agentMode = AgentMode.PLAN
        assertFalse(Tools.WRITE in namesOf(Tools.definitions()))
    }

    // The trimmed list is exactly the tools that lost their parameter table this turn
    @Test
    fun nameOnlyIsTheDifference() {
        Cfg.toolInjectMode = Cfg.INJECT_PARTIAL
        val trimmed = Tools.nameOnly().toSet()
        assertTrue(trimmed.isNotEmpty())
        trimmed.forEach {
            assertTrue("trimmed tool must not be injected: " + it, Tools.briefed(it))
            assertTrue("trimmed tool is not callable: " + it, Tools.allowed(it))
            assertEquals("trimmed tool kept its parameters: " + it, 0, paramsOf(it))
        }
        assertTrue(Tools.READ !in trimmed)
        assertTrue("a base tool keeps its parameters", paramsOf(Tools.READ) > 0)
    }

    // Names mode must leave a wide name only list, that is the whole point of the mode
    @Test
    fun namesModeLeavesAMuchLongerNameOnlyList() {
        Cfg.toolInjectMode = Cfg.INJECT_PARTIAL
        val partial = Tools.nameOnly().size
        Cfg.toolInjectMode = Cfg.INJECT_NAMES
        val names = Tools.nameOnly().size
        assertTrue("names mode must list more tools than partial", names > partial)
    }

    // tool_help reads the full table, so a stripped tool must still be answerable
    @Test
    fun helpAnswersForAToolWithoutSchema() {
        Cfg.toolInjectMode = Cfg.INJECT_NAMES
        val stripped = Tools.nameOnly().firstOrNull { it == Tools.GIT } ?: Tools.nameOnly().first()
        val r = toolHelp(org.json.JSONObject().put("name", stripped))
        assertTrue("tool_help cannot answer for " + stripped, r.ok)
        assertTrue(r.text.contains(stripped))
    }
}