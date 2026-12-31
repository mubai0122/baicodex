/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-29 12:41:03
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.core.data.io

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.core.data.io.backup.CfgShare

/**
 * Pins the settings share export: the three visual groups start ticked, the agent roles
 * and the extra system prompt start unticked, and a key only lands in one group.
 */
@RunWith(AndroidJUnit4::class)
class CfgShareTest {

    private val all =
        listOf(
            "glass_bar",
            "bg_style",
            "bubble_pad_h",
            "md_font",
            "mm_gapx",
            "edge_swipe",
            "scroll_jump_on",
            "sub_agents",
            "prompt_order",
            "prompt_opt_tone",
            "api_key",
            "model",
        )

    // Only the three visual groups are ticked when the sheet opens
    @Test
    fun defaultsTickTheThreeVisualGroups() {
        val on = CfgShare.Grp.entries.filter { it.on }.toSet()
        assertEquals(
            setOf(CfgShare.Grp.LOOK, CfgShare.Grp.GESTURE, CfgShare.Grp.TYPE),
            on,
        )
        assertFalse(CfgShare.Grp.ROLES.on)
        assertFalse(CfgShare.Grp.PROMPT.on)
    }

    // Exact keys and family prefixes both select their group
    @Test
    fun keysFollowExactAndPrefixRules() {
        val look = CfgShare.keys(all, setOf(CfgShare.Grp.LOOK))
        assertTrue(look.contains("glass_bar"))
        assertTrue(look.contains("bg_style"))
        assertTrue(look.contains("bubble_pad_h"))
        val type = CfgShare.keys(all, setOf(CfgShare.Grp.TYPE))
        assertEquals(listOf("md_font", "mm_gapx"), type)
        val gesture = CfgShare.keys(all, setOf(CfgShare.Grp.GESTURE))
        assertEquals(listOf("edge_swipe", "scroll_jump_on"), gesture)
    }

    // Secrets stay out of every group, the share never carries a credential
    @Test
    fun secretsNeverEnterAnyGroup() {
        val allGroups = CfgShare.Grp.entries.toSet()
        val keys = CfgShare.keys(all, allGroups)
        assertFalse(keys.contains("api_key"))
        assertFalse(keys.contains("model"))
    }

    // A key belongs to at most one group, so the archive never repeats it
    @Test
    fun groupsDoNotOverlap() {
        CfgShare.Grp.entries.forEach { g ->
            CfgShare.Grp.entries.forEach { o ->
                if (g != o) {
                    all.forEach { k ->
                        assertFalse(
                            "key $k is in both ${g.id} and ${o.id}",
                            CfgShare.owns(g, k) && CfgShare.owns(o, k),
                        )
                    }
                }
            }
        }
    }

    // The archive carries the roles and the prompt only when their group is ticked
    @Test
    fun archiveEntriesMatchThePickedGroups() {
        assertEquals(listOf("share.json"), CfgShare.entries(emptySet()))
        assertEquals(
            listOf("share.json"),
            CfgShare.entries(setOf(CfgShare.Grp.LOOK, CfgShare.Grp.TYPE)),
        )
        assertEquals(
            listOf("prompt.md", "roles.json", "share.json"),
            CfgShare.entries(setOf(CfgShare.Grp.ROLES, CfgShare.Grp.PROMPT)),
        )
    }

    // Every share group has its own label, no group shares a caption with another
    @Test
    fun everyGroupHasItsOwnLabel() {
        val labels = CfgShare.Grp.entries.map { b.ai.ui.screen.settings.about.cfg.cfgShareLabelRes(it) }
        assertEquals(labels.size, labels.toSet().size)
    }

    // The archive name carries the stamp and always ends as a zip
    @Test
    fun archiveNameCarriesTheStamp() {
        val a = CfgShare.zipName(1_700_000_000_000L)
        val b = CfgShare.zipName(1_700_000_000_001L)
        assertTrue(a.startsWith("Baicodex-settings-"))
        assertTrue(a.endsWith(".zip"))
        assertTrue(a != b)
    }
}