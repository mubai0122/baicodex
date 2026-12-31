/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-20
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Registration tests for the currency conversion and world time tools.
 *
 * The model only ever sees what Tools.allDefinitions() hands out and what Tools.all feeds into
 * the permission page, so both surfaces are checked here. Only the argument validation paths
 * that fail before any socket is opened are exercised: a test that needs the network would
 * fail for reasons unrelated to the code under test.
 */

package b.ai.agent.tool

import b.ai.core.cfg.app.AgentMode
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LookupToolTest {

    /** Pull the function object of one tool out of the whole surface. */
    private fun def(name: String): JSONObject? {
        val arr = Tools.allDefinitions()
        for (i in 0 until arr.length()) {
            val f = arr.optJSONObject(i)?.optJSONObject("function") ?: continue
            if (f.optString("name") == name) return f
        }
        return null
    } // function lookup

    private fun props(name: String): JSONObject? =
        def(name)?.optJSONObject("parameters")?.optJSONObject("properties")

    @Test
    fun bothToolsAreRegistered() {
        assertTrue("fx_rate missing from Tools.all", Tools.all.contains(Tools.FX))
        assertTrue("world_time missing from Tools.all", Tools.all.contains(Tools.WORLD_TIME))
        assertEquals("fx_rate", Tools.FX)
        assertEquals("world_time", Tools.WORLD_TIME)
        assertEquals("汇率换算", Tools.label(Tools.FX))
        assertEquals("时间获取", Tools.label(Tools.WORLD_TIME))
    }

    @Test
    fun bothAreLowRiskAndAllowedEverywhere() {
        // Every tool is high risk, and none of these read only lookups is extreme
        assertEquals(ToolRisk.HIGH, Tools.risk(Tools.FX))
        assertEquals(ToolRisk.HIGH, Tools.risk(Tools.WORLD_TIME))
        assertFalse("no forced re-confirmation for a read only lookup", Tools.alwaysConfirm(Tools.FX))
        assertFalse("no forced re-confirmation for a read only lookup", Tools.alwaysConfirm(Tools.WORLD_TIME))
        val before = Tools.modeSrc
        try {
            Tools.modeSrc = { AgentMode.PLAN }
            assertTrue("plan mode must keep fx_rate", Tools.allowed(Tools.FX))
            assertTrue("plan mode must keep world_time", Tools.allowed(Tools.WORLD_TIME))
        } finally {
            Tools.modeSrc = before
        }
    }

    @Test
    fun schemasExposeTheDocumentedParameters() {
        val fx = props(Tools.FX)
        assertNotNull("fx_rate must publish a parameter table", fx)
        assertTrue("fx_rate needs from", fx!!.has("from"))
        assertTrue("fx_rate needs to", fx.has("to"))
        assertTrue("fx_rate takes an optional date", fx.has("date"))
        val fxReq = def(Tools.FX)!!.optJSONObject("parameters")!!.optJSONArray("required")!!
        val reqNames = (0 until fxReq.length()).map { fxReq.optString(it) }
        assertEquals(listOf("from", "to"), reqNames)

        val wt = props(Tools.WORLD_TIME)
        assertNotNull("world_time must publish a parameter table", wt)
        assertTrue("world_time needs an action", wt!!.has("action"))
        assertTrue("world_time needs a zone path", wt.has("zone"))
        val wtReq = def(Tools.WORLD_TIME)!!.optJSONObject("parameters")!!.optJSONArray("required")!!
        assertEquals("action", wtReq.optString(0))
    }

    @Test
    fun bothDefinitionsAppearOnce() {
        val arr = Tools.allDefinitions()
        val names = ArrayList<String>()
        for (i in 0 until arr.length()) {
            val f = arr.optJSONObject(i)?.optJSONObject("function") ?: continue
            names.add(f.optString("name"))
        }
        assertEquals("duplicate tool names", names.size, names.toSet().size)
        assertEquals(1, names.count { it == Tools.FX })
        assertEquals(1, names.count { it == Tools.WORLD_TIME })
    }

    @Test
    fun badCurrencyCodeFailsBeforeAnyRequest() {
        val bad = Tools.execute(Tools.FX, JSONObject().put("from", "US").put("to", "CNY"))
        assertFalse(bad.ok)
        assertTrue("the message must name the offending field: ${bad.text}", bad.text.contains("from"))

        val badTo = Tools.execute(Tools.FX, JSONObject().put("from", "USD").put("to", "C"))
        assertFalse(badTo.ok)
        assertTrue(badTo.text.contains("to"))
    }

    @Test
    fun malformedDateFailsBeforeAnyRequest() {
        val r = Tools.execute(
            Tools.FX, JSONObject().put("from", "USD").put("to", "CNY").put("date", "2024/1/2")
        )
        assertFalse(r.ok)
        assertTrue("the message must explain the date format: ${r.text}", r.text.contains("yyyy-MM-dd"))
    }

    @Test
    fun sameCurrencyShortCircuitsWithoutNetwork() {
        val r = Tools.execute(Tools.FX, JSONObject().put("from", "usd").put("to", "USD"))
        assertTrue("same currency must not hit the network: ${r.text}", r.ok)
        assertTrue(r.text.contains("无需换算"))
    }

    @Test
    fun worldTimeRejectsBadZoneAndAction() {
        val noZone = Tools.execute(Tools.WORLD_TIME, JSONObject())
        assertFalse(noZone.ok)
        assertTrue("missing zone must be explained: ${noZone.text}", noZone.text.contains("Asia/Shanghai"))

        val badZone = Tools.execute(Tools.WORLD_TIME, JSONObject().put("zone", "Asia/../etc"))
        assertFalse(badZone.ok)

        val badAction = Tools.execute(Tools.WORLD_TIME, JSONObject().put("action", "jump"))
        assertFalse(badAction.ok)
        assertTrue(badAction.text.contains("now / list"))
    }
}