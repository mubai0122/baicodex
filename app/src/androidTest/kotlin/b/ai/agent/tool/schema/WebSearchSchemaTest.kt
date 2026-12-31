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

/**
 * File: WebSearchSchemaTest.kt
 * Purpose: Pins the web_search parameter table against the real Tavily API surface. The model
 * only learns the parameters from this schema, so a missing or misnamed field means the filter
 * can never be used, and a wrong count limit means the request itself gets rejected.
 */

package b.ai.agent.tool

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import b.ai.core.cfg.app.Cfg
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.agent.tool.exec.net.search

@RunWith(AndroidJUnit4::class)
class WebSearchSchemaTest {

    private var providerBefore = ""
    private var providersBefore = ""
    private var defaultBefore = ""

    @Before
    fun setUp() {
        Cfg.init(InstrumentationRegistry.getInstrumentation().targetContext)
        providerBefore = Cfg.searchProvider
        providersBefore = Cfg.searchProviders
        defaultBefore = Cfg.searchDefault
        // web_search is only advertised once a provider is enabled, so turn one on for the case
        Cfg.searchProviders = "bing"
        Cfg.searchDefault = "bing"
        Cfg.searchProvider = "bing"
    }

    // Restore the user settings so the suite never leaves a provider switched on
    @After
    fun tearDown() {
        Cfg.searchProvider = providerBefore
        Cfg.searchProviders = providersBefore
        Cfg.searchDefault = defaultBefore
    }

    /** Pull the function definition of one tool out of the whole surface. */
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

    // The Tavily domain filters must be reachable from the schema, spelled as documented
    @Test
    fun domainFiltersAreAdvertised() {
        val p = props(Tools.WEB_SEARCH)
        assertNotNull("web_search must exist while a provider is enabled", p)
        assertTrue("include_domains missing", p!!.has("include_domains"))
        assertTrue("exclude_domains missing", p.has("exclude_domains"))
        assertEquals("string", p.optJSONObject("include_domains")?.optString("type"))
        assertEquals("string", p.optJSONObject("exclude_domains")?.optString("type"))
    }

    // time_range is a real Tavily knob, so the model has to be told its four values
    @Test
    fun timeRangeIsAdvertisedWithItsBuckets() {
        val p = props(Tools.WEB_SEARCH)
        assertNotNull(p)
        val d = p!!.optJSONObject("time_range")?.optString("description").orEmpty()
        listOf("day", "week", "month", "year").forEach {
            assertTrue("time_range description should name $it", d.contains(it))
        }
    }

    // max_results documents the provider real cap of 20, not the old 10
    @Test
    fun maxResultsMatchesTheProviderCap() {
        val p = props(Tools.WEB_SEARCH)
        assertNotNull(p)
        val d = p!!.optJSONObject("max_results")?.optString("description").orEmpty()
        assertTrue("max_results should advertise the 1-20 range", d.contains("1-20"))
    }

    // No leftover or misspelled key may sneak into the property table
    @Test
    fun everyAdvertisedSearchParameterIsKnown() {
        val p = props(Tools.WEB_SEARCH)
        assertNotNull(p)
        val known = setOf(
            "action", "query", "provider", "max_results", "topic", "days", "search_depth",
            "time_range", "include_domains", "exclude_domains", "urls", "url", "max_depth",
            "max_chars", "out"
        )
        val names = p!!.keys().asSequence().toSet()
        assertEquals("unexpected web_search properties: ${names - known}", emptySet<String>(), names - known)
    }
} //web search schema tests