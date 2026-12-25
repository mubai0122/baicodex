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
 * PetBookTest.kt — guards the whale pet ledger rules.
 *
 * Covers day keys in UTC+8, per-turn accumulation, the day cap, balance delta classification with
 * its float noise guard, and the budget and low balance predicates.
 */

package b.ai.core.pet.cost

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.TimeZone

@RunWith(AndroidJUnit4::class)
class PetBookTest {

    @Test
    fun dayKeyUsesUtcPlusEight() {
        // 2026-12-21 16:00 UTC is already 2026-12-22 in Beijing
        val ms = 1797868800000L
        assertEquals("2026-12-22", petDayOf(ms))
        // Epoch is 08:00 on the same day in Beijing
        assertEquals("1970-01-01", petDayOf(0L))
        assertEquals("1970-01-01", petDayOf(0L, TimeZone.getTimeZone("UTC")))
    }

    @Test
    fun turnsAccumulateOnTheSameDay() {
        var b = PetBook()
        b = petAddTurn(b, "2026-12-22", 0.02, 100L)
        b = petAddTurn(b, "2026-12-22", 0.03, 250L)
        val d = petToday(b, "2026-12-22")
        assertEquals(0.05, d.spent, 1e-9)
        assertEquals(350L, d.tokens)
        assertEquals(1, b.days.size)
    }

    @Test
    fun missingDayReadsAsZero() {
        val d = petToday(PetBook(), "2026-01-01")
        assertEquals(0.0, d.spent, 0.0)
        assertEquals(0L, d.tokens)
    }

    @Test
    fun negativeCostIsIgnored() {
        val b = petAddTurn(PetBook(), "2026-12-22", -1.0, -5L)
        assertEquals(0.0, petToday(b, "2026-12-22").spent, 0.0)
        assertEquals(0L, petToday(b, "2026-12-22").tokens)
    }

    @Test
    fun ledgerKeepsOnlyTheNewestDaysSorted() {
        var b = PetBook()
        for (i in 1..40) {
            val day = String.format("2026-01-%02d", i)
            b = petAddTurn(b, day, 1.0, 10L)
        }
        assertEquals(PetBookDays, b.days.size)
        assertEquals("2026-01-40", b.days.last().day)
        assertTrue(b.days.zipWithNext().all { (a, c) -> a.day < c.day })
    }

    @Test
    fun firstBalanceReadingOnlySetsTheReference() {
        val step = petFoldBalance(PetBook(), "2026-12-22", 10.0)
        assertEquals(BalNone, step.kind)
        assertEquals(0.0, step.delta, 0.0)
        assertEquals(10.0, step.book.lastBal, 0.0)
        assertEquals(0, step.book.days.size)
    }

    @Test
    fun balanceDropIsReportedAsSpending() {
        val b = PetBook(lastBal = 10.0)
        val step = petFoldBalance(b, "2026-12-22", 8.5)
        assertEquals(BalSpend, step.kind)
        assertEquals(1.5, step.delta, 1e-9)
        assertEquals(8.5, step.book.lastBal, 0.0)
    }

    @Test
    fun balanceRiseIsReportedAsIncome() {
        val b = PetBook(lastBal = 10.0)
        val step = petFoldBalance(b, "2026-12-22", 30.0)
        assertEquals(BalIncome, step.kind)
        assertEquals(20.0, step.delta, 1e-9)
        assertEquals(20.0, petToday(step.book, "2026-12-22").income, 1e-9)
        assertEquals(0.0, petToday(step.book, "2026-12-22").spent, 0.0)
    }

    @Test
    fun floatNoiseIsNotSpending() {
        val b = PetBook(lastBal = 10.0)
        val step = petFoldBalance(b, "2026-12-22", 10.001)
        assertEquals(BalNone, step.kind)
        assertEquals(0, step.book.days.size)
    }

    @Test
    fun budgetAndLowBalancePredicates() {
        val d = PetDay("2026-12-22", spent = 3.0)
        assertFalse(petOverBudget(d, 0.0))
        assertFalse(petOverBudget(d, 3.0))
        assertTrue(petOverBudget(d, 2.5))
        assertEquals(2.0, petBudgetLeft(d, 5.0), 1e-9)
        assertTrue(petBudgetLeft(d, 0.0).isNaN())
        assertFalse(petLowBalance(5.0, 0.0))
        assertTrue(petLowBalance(5.0, 10.0))
        assertFalse(petLowBalance(10.0, 10.0))
        assertFalse(petLowBalance(null, 10.0))
    }
}