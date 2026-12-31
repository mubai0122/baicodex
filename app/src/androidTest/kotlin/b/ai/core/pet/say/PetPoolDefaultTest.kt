/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-22 15:40:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Instrumented tests for the merged shared default speech pool.
 */

package b.ai.core.pet.say

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.core.pet.say.pool.PetPool

@RunWith(AndroidJUnit4::class)
class PetPoolDefaultTest {

    @Test
    fun defaultSeedKeepsWhaleLinesAndAddsShopLines() {
        val whale = PetPool.SEED.map { it.text }
        val shop = PetPool.ROLE_SEED.map { it.text }
        assertEquals(whale.size + shop.size, PetPool.DEFAULT_SEED.size)
        for (t in whale) assertTrue("whale line lost: $t", t in PetPool.DEFAULT_SEED.map { it.text })
        for (t in shop) assertTrue("shop line missing: $t", t in PetPool.DEFAULT_SEED.map { it.text })
    }

    @Test
    fun defaultSeedHasNoDuplicateLines() {
        val texts = PetPool.DEFAULT_SEED.map { it.text }
        assertEquals(texts.size, texts.toSet().size)
        assertTrue(texts.none { it.isBlank() })
    }

    @Test
    fun shopLinesKeepAFactoryWeight() {
        assertEquals(3, PetPool.weightOf(PetPool.ROLE_SEED.first().text, PetPool.DEFAULT_SEED))
        assertEquals(1, PetPool.weightOf("我自己的台词", PetPool.DEFAULT_SEED))
    }

    @Test
    fun mergeMissingKeepsUserLinesAndAppendsOnlyTheAbsentOnes() {
        val mine = listOf("我的第一句", PetPool.SEED.first().text, "我的第二句")
        val merged = PetPool.mergeMissing(mine)
        // User order is kept, the already present factory line is not duplicated
        assertEquals(mine, merged.take(3))
        assertEquals(mine.size + PetPool.DEFAULT_SEED.size - 1, merged.size)
        assertEquals(merged.size, merged.toSet().size)
        // An empty list yields the whole factory pool
        assertEquals(PetPool.DEFAULT_SEED.map { it.text }, PetPool.mergeMissing(emptyList()))
    }

    @Test
    fun untouchedOldSeedIsDetectedForUpgrade() {
        val old = PetPool.SEED.map { it.text }
        assertTrue(PetPool.isOldSeed(old))
        assertFalse(PetPool.isOldSeed(PetPool.DEFAULT_SEED.map { it.text }))
        // A user edited file is never treated as the old factory seed
        assertFalse(PetPool.isOldSeed(old + "我自己的台词"))
        assertFalse(PetPool.isOldSeed(emptyList()))
    }
}