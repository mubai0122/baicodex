/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2027-01-01
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.agent.tool.schema

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import b.ai.agent.tool.Tools
import b.ai.core.cfg.app.AgentMode
import b.ai.core.cfg.app.Cfg
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * net_speed and the multi thread download knob are both new on the tool surface.
 *
 * A schema that forgets to advertise threads would silently keep every download single threaded,
 * and a speed tool that plan mode refuses could not be used for a read only measurement, so both
 * facts are asserted against the live definition table.
 */
@RunWith(AndroidJUnit4::class)
class NetSpeedSchemaTest {

    private var modeBefore = AgentMode.STANDARD
    private var providerBefore = ""
    private var providersBefore = ""
    private var defaultBefore = ""

    @Before
    fun setUp() {
        Cfg.init(ApplicationProvider.getApplicationContext())
        modeBefore = Cfg.agentMode
        providerBefore = Cfg.searchProvider
        providersBefore = Cfg.searchProviders
        defaultBefore = Cfg.searchDefault
        Cfg.agentMode = AgentMode.STANDARD
        // web_search is only advertised once a provider is enabled, the download case needs it
        Cfg.searchProviders = "bing"
        Cfg.searchDefault = "bing"
        Cfg.searchProvider = "bing"
    }

    @After
    fun tearDown() {
        Cfg.agentMode = modeBefore
        Cfg.searchProvider = providerBefore
        Cfg.searchProviders = providersBefore
        Cfg.searchDefault = defaultBefore
    }

    /** Pull one function definition out of the whole surface. */
    private fun def(name: String): JSONObject? {
        val arr = Tools.allDefinitions()
        for (i in 0 until arr.length()) {
            val f = arr.optJSONObject(i)?.optJSONObject("function") ?: continue
            if (f.optString("name") == name) return f
        }
        return null
    }

    /** Property table of one tool. */
    private fun props(name: String): JSONObject? =
        def(name)?.optJSONObject("parameters")?.optJSONObject("properties")

    // The speed tool must be registered, labelled and advertised
    @Test
    fun speedToolIsRegistered() {
        assertTrue("net_speed must be in Tools.all", Tools.SPEED in Tools.all)
        assertEquals("网络测速", Tools.label(Tools.SPEED))
        assertEquals("net_speed", Tools.SPEED)
        assertTrue("net_speed definition missing", def(Tools.SPEED) != null)
    }

    // A speed test only reads the network, so plan mode must keep it available
    @Test
    fun speedToolSurvivesPlanMode() {
        assertFalse("net_speed must not be in PLAN_OFF", Tools.SPEED in Tools.PLAN_OFF)
        Cfg.agentMode = AgentMode.PLAN
        assertTrue("plan mode must allow net_speed", Tools.allowed(Tools.SPEED))
    }

    // Every knob the executor reads must be visible to the model
    @Test
    fun speedPropertiesAreAdvertised() {
        val p = props(Tools.SPEED)
        assertTrue("action must be advertised", p?.has("action") == true)
        assertTrue("host must be advertised", p?.has("host") == true)
        assertTrue("port must be advertised", p?.has("port") == true)
        assertTrue("count must be advertised", p?.has("count") == true)
        assertTrue("seconds must be advertised", p?.has("seconds") == true)
        assertTrue("url must be advertised", p?.has("url") == true)
    }

    // The download action lives on the search tool, it must advertise the concurrency knob,
    // otherwise nobody ever passes it and every fetch silently stays single threaded
    @Test
    fun downloadAdvertisesTheThreadKnob() {
        val p = props(Tools.WEB_SEARCH)
        assertTrue("threads must be advertised on the download action", p?.has("threads") == true)
        val desc = def(Tools.WEB_SEARCH)?.optString("description").orEmpty()
        assertTrue("the description must mention the parallel fetch", desc.contains("并发"))
    }
}