/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-22 10:40:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * PetPoolTest.kt — guards the speech pool ported from the reference whale widget.
 *
 * The widget ships 50 weighted entries; two of them share one text so the ported pool holds 49
 * unique lines with 167 tickets. The weighted draw, the plain text mapping and the legacy seed
 * used for the upgrade are all pinned here.
 */

package b.ai.core.pet.say

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.core.pet.say.pool.PetLine
import b.ai.core.pet.say.pool.PetPool

@RunWith(AndroidJUnit4::class)
class PetPoolTest {

    @Test
    fun poolHoldsFortyNineUniqueLines() {
        assertEquals(49, PetPool.SEED.size)
        assertEquals(49, PetPool.SEED.map { it.text }.toSet().size)
    }

    @Test
    fun ticketsSumToTheReferenceTotal() {
        assertEquals(167, PetPool.total(PetPool.SEED))
        assertEquals(167, PetPool.SEED.sumOf { it.weight })
    }

    @Test
    fun heavyLinesKeepTheirMergedTickets() {
        // 好模型 and 好女孩 weigh 10 each, the two 哦鲸鲸 entries merge to 11
        assertEquals(10, PetPool.weightOf("好模型...↓"))
        assertEquals(10, PetPool.weightOf("好女孩...↓"))
        assertEquals(11, PetPool.weightOf("哦鲸鲸..."))
        assertEquals(1, PetPool.weightOf("你知道吗？我删过作者的库哦..."))
        assertEquals(3, PetPool.weightOf("没吃饱喵"))
    }

    @Test
    fun userLinesWeighASingleTicket() {
        assertEquals(1, PetPool.weightOf("我自己的台词"))
        assertEquals(1, PetPool.weightOf(""))
    }

    @Test
    fun weightedDrawFollowsTicketOrder() {
        val pool = PetPool.SEED
        assertEquals("好模型...↓", PetPool.pickWeighted(pool, 0.0).text)
        // Ticket 10 is the first ticket of 好女孩, 10/167 = 0.0599
        assertEquals("好女孩...↓", PetPool.pickWeighted(pool, 10.0 / 167).text)
        // Ticket 20 is the first ticket of 哦鲸鲸, 20/167 = 0.1197
        assertEquals("哦鲸鲸...", PetPool.pickWeighted(pool, 20.0 / 167).text)
        // The low end of the top edge still lands on the last line
        assertEquals(pool.last().text, PetPool.pickWeighted(pool, 0.999999).text)
    }

    @Test
    fun weightedDrawClampsOutOfRangeRolls() {
        assertEquals(PetPool.SEED.first().text, PetPool.pickWeighted(PetPool.SEED, -3.0).text)
        assertEquals(PetPool.SEED.last().text, PetPool.pickWeighted(PetPool.SEED, 9.0).text)
    }

    @Test
    fun emptyPoolDrawsAnEmptyLine() {
        assertEquals("", PetPool.pickWeighted(emptyList(), 0.5).text)
        assertEquals(0, PetPool.total(emptyList()))
    }

    @Test
    fun nonPositiveWeightCountsAsOneTicket() {
        val pool = listOf(PetLine("a", 0), PetLine("b", -5))
        assertEquals(2, PetPool.total(pool))
        assertEquals("a", PetPool.pickWeighted(pool, 0.1).text)
        assertEquals("b", PetPool.pickWeighted(pool, 0.9).text)
    }

    @Test
    fun weightedMappingKeepsFactoryTicketsAndWeighsUserLinesOnce() {
        val rows = listOf("哦鲸鲸...", "我自己的台词")
        val pool = PetPool.weighted(rows)
        assertEquals(2, pool.size)
        assertEquals(11, pool[0].weight)
        assertEquals(1, pool[1].weight)
    }

    @Test
    fun everyLegacySeedLineIsGoneFromTheFactoryPool() {
        val texts = PetPool.SEED.map { it.text }.toSet()
        val kept = PetPool.LEGACY.filter { it in texts }
        // Only 哦鲸鲸... survived, the four rewritten lines and the old dsh spelling are dropped
        assertEquals(listOf("哦鲸鲸..."), kept)
        assertFalse(texts.contains("你再点！😡"))
        assertFalse(texts.contains("饿饿，饭饭，Token!"))
    }

    @Test
    fun legacySeedHoldsSixLines() {
        assertEquals(6, PetPool.LEGACY.size)
        assertEquals(6, PetPool.LEGACY.toSet().size)
    }

    @Test
    fun poolLinesAreNeverBlank() {
        assertTrue(PetPool.SEED.all { it.text.isNotBlank() })
        assertTrue(PetPool.SEED.all { it.weight >= 1 })
    }
}
