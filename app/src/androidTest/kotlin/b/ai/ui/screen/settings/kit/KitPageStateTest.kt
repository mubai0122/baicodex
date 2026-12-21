/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-21
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * File: KitPageStateTest.kt
 * Purpose: Pins the settings state wiring of the tool pages: the hub pages recompute their
 * remember key on every navigation step so returning from the config page re-reads the stored
 * config, the hub children link straight to their config page, and the new engine state
 * strings stay in the generated search index.
 */

package b.ai.ui.screen.settings.kit

import b.ai.R
import b.ai.ui.screen.settings.core.SeNav
import b.ai.ui.screen.settings.core.SeTextByPage
import b.ai.ui.screen.settings.core.seChildren
import b.ai.ui.screen.settings.core.sePage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class KitPageStateTest {

    @Before
    fun resetStack() {
        SeNav.clear()
    }

    // The remember key (top id, stack size) changes on the way in and on the way back
    private fun assertRoundTripRefreshes(hubId: String, confId: String) {
        val hub = sePage(hubId)!!
        val conf = sePage(confId)!!
        SeNav.push(hub)
        val atHub = SeNav.top?.id to SeNav.stack.size
        SeNav.push(conf)
        val atConf = SeNav.top?.id to SeNav.stack.size
        assertNotEquals("pushing the config page must change the key", atHub, atConf)
        SeNav.pop()
        val back = SeNav.top?.id to SeNav.stack.size
        assertNotEquals("popping must change the key again so remember reloads", atConf, back)
        assertEquals(hubId, SeNav.top?.id)
    }

    // Modeling hub refreshes its enabled state when coming back from the config page
    @Test
    fun modelingHubKeyChangesOnRoundTrip() {
        assertRoundTripRefreshes("ext_modeling", "ext_modeling_conf")
    }

    // QQ bot hub refreshes its enabled state and appId when coming back from the config page
    @Test
    fun qqHubKeyChangesOnRoundTrip() {
        assertRoundTripRefreshes("ext_qqbot", "ext_qqbot_conf")
    }

    // Reverse kit hub refreshes its enabled state and installed count when coming back
    @Test
    fun revHubKeyChangesOnRoundTrip() {
        assertRoundTripRefreshes("ext_rev", "ext_rev_conf")
    }

    // Both hubs hang off the toolset page and only link to their own config page
    @Test
    fun hubsLinkToTheirConfigPage() {
        assertEquals(listOf("ext_modeling_conf"), seChildren("ext_modeling").map { it.id })
        assertEquals(listOf("ext_qqbot_conf"), seChildren("ext_qqbot").map { it.id })
        assertEquals(listOf("ext_rev_conf"), seChildren("ext_rev").map { it.id })
        assertEquals("ext_toolset", sePage("ext_modeling")?.parent)
        assertEquals("ext_toolset", sePage("ext_qqbot")?.parent)
        assertEquals("ext_toolset", sePage("ext_rev")?.parent)
        assertEquals("ext_rev", sePage("ext_rev_conf")?.parent)
    }

    // The reverse kit state and dependency strings stay searchable on its pages
    @Test
    fun revStateStringsAreIndexed() {
        val hub = SeTextByPage["ext_rev"].orEmpty()
        val conf = SeTextByPage["ext_rev_conf"].orEmpty()
        assertTrue(R.string.se_hub_rev in hub)
        assertTrue(R.string.rev_state_on in hub)
        assertTrue(R.string.rev_state_off in hub)
        assertTrue(R.string.rev_deps in conf)
        assertTrue(R.string.rev_mirror in conf)
        assertTrue(R.string.rev_need_linux in conf)
        assertTrue(R.string.rev_tip in conf)
    }

    // The engine state and install/uninstall strings stay searchable on the modeling pages
    @Test
    fun modelingStateStringsAreIndexed() {
        val hub = SeTextByPage["ext_modeling"].orEmpty()
        val conf = SeTextByPage["ext_modeling_conf"].orEmpty()
        assertTrue(R.string.m3d_state_on in hub)
        assertTrue(R.string.m3d_state_off in hub)
        assertTrue(R.string.m3d_uninstall in conf)
        assertTrue(R.string.m3d_uninstalling in conf)
        assertTrue(R.string.m3d_need_engine in conf)
        assertTrue(R.string.m3d_default_missing in conf)
    }

    // The QQ hub state strings stay searchable
    @Test
    fun qqHubStateStringsAreIndexed() {
        val hub = SeTextByPage["ext_qqbot"].orEmpty()
        assertTrue(R.string.qqb_state_on in hub)
        assertTrue(R.string.qqb_state_off in hub)
        assertTrue(R.string.qqb_need_id in hub)
    }
}