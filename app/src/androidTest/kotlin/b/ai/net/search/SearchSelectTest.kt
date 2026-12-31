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
 * File: SearchSelectTest.kt
 * Purpose: Pins the multi select search provider state: active order, default fallback,
 * legacy single value compatibility and the credential readiness check.
 */

package b.ai.net.search

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import b.ai.core.cfg.app.Cfg
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.net.search.agg.Search

@RunWith(AndroidJUnit4::class)
class SearchSelectTest {

    private var idsBefore = ""
    private var defBefore = ""
    private var oneBefore = ""
    private var tavilyBefore = ""

    @Before
    fun setUp() {
        Cfg.init(InstrumentationRegistry.getInstrumentation().targetContext)
        idsBefore = Cfg.searchProviders
        defBefore = Cfg.searchDefault
        oneBefore = Cfg.searchProvider
        tavilyBefore = Cfg.searchCfg("tavily", "key")
        Cfg.searchProviders = ""
        Cfg.searchDefault = ""
        Cfg.searchProvider = ""
    }

    @After
    fun tearDown() {
        Cfg.searchProviders = idsBefore
        Cfg.searchDefault = defBefore
        Cfg.searchProvider = oneBefore
        Cfg.setSearchCfg("tavily", "key", tavilyBefore)
    }

    // An empty multi select list must fall back to the legacy single value
    @Test
    fun emptyMultiFallsBackToLegacySingleValue() {
        Cfg.searchProvider = "bing"
        assertEquals(listOf("bing"), Search.activeIds)
        assertEquals("bing", Search.selected?.id)
    }

    // Unknown ids are filtered out instead of leaking a provider that does not exist
    @Test
    fun unknownIdsAreFiltered() {
        Cfg.searchProviders = "bing,ghost,tavily"
        assertEquals(listOf("bing", "tavily"), Search.activeIds)
    }

    // Selection order is preserved so the primary order stays deterministic
    @Test
    fun orderIsPreservedAndDuplicatesDropped() {
        Cfg.searchProviders = "tavily,bing,tavily"
        assertEquals(listOf("tavily", "bing"), Search.activeIds)
    }

    // The explicit default wins only while it is still active
    @Test
    fun defaultWinsWhileActive() {
        Cfg.searchProviders = "bing,tavily"
        Cfg.searchDefault = "tavily"
        assertEquals("tavily", Search.selected?.id)
        Cfg.searchDefault = "ghost"
        assertEquals("bing", Search.selected?.id)
    }

    // Toggling the default provider off must move the default to a surviving provider
    @Test
    fun turningDefaultOffMovesTheDefault() {
        Cfg.searchProviders = "bing,tavily"
        Cfg.searchDefault = "bing"
        Search.setActive("bing", false)
        assertEquals("tavily", Cfg.searchDefault)
        assertEquals(listOf("tavily"), Search.activeIds)
    }

    // Turning the last provider off leaves nothing selectable
    @Test
    fun turningEverythingOffLeavesNoSelection() {
        Cfg.searchProviders = "bing"
        Search.setActive("bing", false)
        assertTrue(Search.activeIds.isEmpty())
        assertNull(Search.selected)
    }

    // Enabling a provider when no default exists promotes the first one to default
    @Test
    fun firstEnabledProviderBecomesDefault() {
        Search.setActive("bing", true)
        assertEquals("bing", Cfg.searchDefault)
        Search.setActive("tavily", true)
        assertEquals("bing", Cfg.searchDefault)
    }

    // A provider with blank credentials is not runnable; a keyless one always is
    @Test
    fun readinessFollowsCredentialFields() {
        Cfg.searchProviders = "tavily,bing"
        Cfg.setSearchCfg("tavily", "key", "")
        assertFalse(Search.ready(Search.byId("tavily")))
        assertTrue(Search.ready(Search.byId("bing")))
        assertEquals(listOf("bing"), Search.runnable.map { it.id })
        Cfg.setSearchCfg("tavily", "key", "tvly-test")
        assertTrue(Search.ready(Search.byId("tavily")))
        assertEquals(2, Search.runnable.size)
    }

    // The missing field helper returns the first blank credential so the settings page can point at it
    @Test
    fun missingPointsAtTheFirstBlankField() {
        val google = Search.byId("google")!!
        Cfg.setSearchCfg("google", "key", "AIza-test")
        Cfg.setSearchCfg("google", "cx", "")
        assertEquals("cx", Search.missing(google)?.id)
        Cfg.setSearchCfg("google", "cx", "abc")
        assertNull(Search.missing(google))
    }
} //search provider selection tests