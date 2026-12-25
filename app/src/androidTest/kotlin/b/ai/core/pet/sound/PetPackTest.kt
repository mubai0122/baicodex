/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-22
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * PetPackTest.kt — guards the ported sound pack catalog and the rua gif roll.
 *
 * The reference widget ships two press/release sound sets, preset event prompts and a rua gif
 * ticket weight; this test pins those mappings and the weighted roll boundary.
 */

package b.ai.core.pet.sound

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PetPackTest {

    @Test
    fun defaultSetIsDuck() {
        assertEquals("duck", PetPack.DEFAULT_SET)
        assertEquals("duck", PetPack.setOf("duck").key)
    }

    @Test
    fun unknownOrBlankKeyFallsBackToDuck() {
        assertEquals("duck", PetPack.setOf(null).key)
        assertEquals("duck", PetPack.setOf("").key)
        assertEquals("duck", PetPack.setOf("nope").key)
    }

    @Test
    fun fx1ResolvesItsOwnSamples() {
        val s = PetPack.setOf("fx1")
        assertEquals("pet_press_fx1", s.press)
        assertEquals("pet_release_fx1", s.release)
    }

    @Test
    fun everySetHasDistinctPressAndReleaseSamples() {
        for (s in PetPack.SETS) {
            assertNotEquals(s.press, s.release)
        }
    }

    @Test
    fun setKeysAreUnique() {
        val keys = PetPack.SETS.map { it.key }
        assertEquals(keys.size, keys.toSet().size)
    }

    @Test
    fun samplesIncludeEverySetAndEvent() {
        val samples = PetPack.samples()
        for (s in PetPack.SETS) {
            assertTrue(samples.contains(s.press))
            assertTrue(samples.contains(s.release))
        }
        for (e in PetEvent.values()) {
            assertTrue(samples.contains(e.sample))
        }
    }

    @Test
    fun eventSamplesMatchBundledRawNames() {
        assertEquals("pet_cost", PetEvent.COST.sample)
        assertEquals("pet_ask", PetEvent.ASK.sample)
        assertEquals("pet_approve", PetEvent.APPROVE.sample)
        assertEquals("pet_exp_orb", PetEvent.EXP_ORB.sample)
        assertEquals("pet_task_end", PetEvent.TASK_END.sample)
    }

    @Test
    fun askAndApproveSoundOffByDefault() {
        assertTrue(PetPack.defaultOff(PetEvent.ASK))
        assertTrue(PetPack.defaultOff(PetEvent.APPROVE))
        assertFalse(PetPack.defaultOff(PetEvent.COST))
        assertFalse(PetPack.defaultOff(PetEvent.TASK_END))
    }

    @Test
    fun ruaRollMatchesReferenceWeight() {
        // 10 of 28 tickets means anything under 10/28 keeps the gif
        assertTrue(PetPack.shouldRua(0.0))
        assertTrue(PetPack.shouldRua(0.357))
        assertFalse(PetPack.shouldRua(0.358))
        assertFalse(PetPack.shouldRua(0.999))
    }

    @Test
    fun ruaRollHandlesOutOfRangeInput() {
        assertTrue(PetPack.shouldRua(-1.0))
        assertFalse(PetPack.shouldRua(2.0))
    }

}