/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-30 00:00:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Pins the pure helpers behind the restore defaults page, the tick toggling, the selected count,
 * the progress fraction and the select all switch, plus the shipped group table itself.
 */

package b.ai.ui.screen.settings.about

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.ui.screen.settings.about.cfg.cfgResetAllPicked
import b.ai.ui.screen.settings.about.cfg.cfgResetPlan
import b.ai.ui.screen.settings.about.cfg.cfgResetProgress
import b.ai.ui.screen.settings.about.cfg.cfgResetSelectedCount
import b.ai.ui.screen.settings.about.cfg.cfgResetToggle

@RunWith(AndroidJUnit4::class)
class CfgResetLogicTest {

    private val groups =
        listOf(
            CfgResetGroup("a", 0, listOf("k1", "k2")),
            CfgResetGroup("b", 0, listOf("k2", "k3")),
            CfgResetGroup("c", 0, listOf("k4")),
        )

    // The plan keeps the group order and drops the key shared by two groups
    @Test
    fun planFlattensInGroupOrderWithoutDuplicates() {
        assertEquals(listOf("k1", "k2", "k4"), cfgResetPlan(groups, setOf("a", "c")))
        assertEquals(listOf("k2", "k3"), cfgResetPlan(groups, setOf("b")))
        assertEquals(listOf("k1", "k2", "k3", "k4"), cfgResetPlan(groups, setOf("a", "b", "c")))
    }

    // An empty or unknown ticked set restores nothing
    @Test
    fun planIsEmptyWithoutKnownGroups() {
        assertTrue(cfgResetPlan(groups, emptySet()).isEmpty())
        assertTrue(cfgResetPlan(groups, setOf("nope")).isEmpty())
        assertTrue(cfgResetPlan(emptyList(), setOf("a")).isEmpty())
    }

    // The counter follows the deduplicated plan, never the raw group sum
    @Test
    fun selectedCountMatchesThePlan() {
        assertEquals(0, cfgResetSelectedCount(groups, emptySet()))
        assertEquals(2, cfgResetSelectedCount(groups, setOf("a")))
        assertEquals(3, cfgResetSelectedCount(groups, setOf("a", "b")))
        assertEquals(4, cfgResetSelectedCount(groups, setOf("a", "b", "c")))
    }

    // The progress fraction is clamped and never divides by zero
    @Test
    fun progressIsClampedAndSafeAtZeroTotal() {
        assertEquals(0f, cfgResetProgress(0, 0), 0.0001f)
        assertEquals(0f, cfgResetProgress(3, 0), 0.0001f)
        assertEquals(0.5f, cfgResetProgress(5, 10), 0.0001f)
        assertEquals(1f, cfgResetProgress(10, 10), 0.0001f)
        assertEquals(1f, cfgResetProgress(99, 10), 0.0001f)
        assertEquals(0f, cfgResetProgress(-3, 10), 0.0001f)
    }

    // The select all switch lights only when every group is ticked
    @Test
    fun allPickedNeedsEveryGroup() {
        assertFalse(cfgResetAllPicked(groups, emptySet()))
        assertFalse(cfgResetAllPicked(groups, setOf("a", "b")))
        assertTrue(cfgResetAllPicked(groups, setOf("a", "b", "c")))
        assertFalse(cfgResetAllPicked(emptyList(), emptySet()))
    }

    // Toggling adds a missing id and removes a present one
    @Test
    fun toggleAddsAndRemovesOneId() {
        assertEquals(setOf("a"), cfgResetToggle(emptySet(), "a"))
        assertEquals(emptySet<String>(), cfgResetToggle(setOf("a"), "a"))
        assertEquals(setOf("a", "b"), cfgResetToggle(setOf("a"), "b"))
    }

    // The shipped table must stay non empty, id unique and key sets non empty
    @Test
    fun shippedGroupsAreWellFormed() {
        assertTrue(CfgResetGroups.isNotEmpty())
        assertEquals(CfgResetGroups.size, CfgResetGroups.map { it.id }.toSet().size)
        assertTrue("every group needs a title", CfgResetGroups.none { it.titleRes == 0 })

        CfgResetGroups.forEach { g ->
            assertTrue("group ${g.id} has no keys", g.keys.isNotEmpty())
            assertTrue("group ${g.id} has a blank key", g.keys.none { it.isBlank() })
            assertEquals("group ${g.id} repeats a key", g.keys.size, g.keys.toSet().size)
        }
    }

    // Selecting every shipped group must restore a sizeable part of the settings
    @Test
    fun shippedSelectAllCoversEveryGroup() {
        val all = CfgResetGroups.map { it.id }.toSet()
        assertTrue(cfgResetAllPicked(CfgResetGroups, all))
        val plan = cfgResetPlan(CfgResetGroups, all)
        assertEquals(plan.size, plan.toSet().size)
        assertTrue("expected a large restore plan", plan.size > 200)
        assertEquals(plan.size, cfgResetSelectedCount(CfgResetGroups, all))
    }
}