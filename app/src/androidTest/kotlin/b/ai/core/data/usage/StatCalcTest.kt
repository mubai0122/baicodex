/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-22 01:30:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

// Instrumented tests for the pure aggregation helpers of the usage statistics.
package b.ai.core.data.usage

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Covers pricing, range aggregation, period comparison and the JSON export. */
@RunWith(AndroidJUnit4::class)
class StatCalcTest {

    // Pricing: cached tokens are billed at the cache rate and saved money uses the input delta
    @Test
    fun priceCostAndSaved() {
        val p = Price(inP = 10f, outP = 20f, cacheP = 2f)
        assertEquals(6.8, p.cost(1_000_000, 400_000, 0), 1e-9)
        assertEquals(3.2, p.saved(400_000), 1e-9)
        // No saving when the cache rate is not cheaper than the input rate
        assertEquals(0.0, Price(inP = 2f, outP = 5f, cacheP = 2f).saved(100_000), 1e-9)
        // An unpriced model costs nothing and saves nothing
        val off = Price()
        assertFalse(off.on)
        assertEquals(0.0, off.cost(1_000_000, 1_000_000, 1_000_000), 1e-9)
    }

    // rangeModels only keeps the rows of the shown days and folds them per model
    @Test
    fun rangeModelsFiltersByShownDays() {
        val dm = listOf(
            DayModelUse("2026-12-01", "m1", 100, 0, 50, cost = 1.0, req = 2, fail = 1, retry = 1),
            DayModelUse("2026-12-02", "m1", 100, 20, 50, cost = 2.0, req = 1),
            DayModelUse("2026-12-02", "m2", 10, 0, 300, cost = 4.0, req = 1)
        )
        val shown = listOf(DayUse("2026-12-02", 0, 0))
        val rows = Stat.rangeModels(dm, shown)
        assertEquals(listOf("m2", "m1"), rows.map { it.name })
        val m1 = rows.first { it.name == "m1" }
        assertEquals(150L, m1.total)
        assertEquals(2.0, m1.cost, 1e-9)
        assertEquals(1, m1.req)
        // An empty range yields an empty table instead of throwing
        assertTrue(Stat.rangeModels(dm, emptyList()).isEmpty())
    }

    // prevDays returns the equally long window right before the shown one, or empty if too short
    @Test
    fun prevDaysWindow() {
        val days = (0 until 10).map { DayUse("d$it", it.toLong(), 0) }
        val shown = days.takeLast(3)
        val prev = Stat.prevDays(days, shown)
        assertEquals(listOf("d4", "d5", "d6"), prev.map { it.day })
        // The whole list shown leaves no room for a previous window
        assertTrue(Stat.prevDays(days, days).isEmpty())
        assertTrue(Stat.prevDays(days, emptyList()).isEmpty())
    }

    // Derived health metrics of a snapshot
    @Test
    fun snapshotDerivedMetrics() {
        val snap = StatSnap(
            totalCompletion = 800,
            totalReq = 100,
            totalFail = 10,
            totalRetry = 5,
            msCount = 10,
            msSum = 10_000,
            firstSum = 2_000
        )
        assertEquals(1_000L, snap.avgMs)
        assertEquals(200L, snap.avgFirst)
        // Decode window is total latency minus the wait for the first token
        assertEquals(100.0, snap.tokPerSec, 1e-9)
        assertEquals(0.1f, snap.errRate, 1e-6f)
        assertEquals(0.05f, snap.retryRate, 1e-6f)
    }

    // Export carries range bounds, totals and per-day / per-model rows
    @Test
    fun exportJsonShape() {
        val shown = listOf(
            DayUse("2026-12-01", 100, 50, cached = 40, cost = 1.5, saved = 0.2, req = 2, fail = 1, retry = 1, msSum = 500),
            DayUse("2026-12-02", 200, 60, cached = 100, cost = 2.5, saved = 0.6, req = 1, msSum = 400)
        )
        val models = listOf(
            ModelUse("m1", 300, 140, 110, cost = 4.0, saved = 0.8, req = 3, fail = 1, retry = 1, msSum = 900)
        )
        val json = JSONObject(Stat.exportJson(StatSnap(), shown, models, now = 1_760_000_000_000L))
        assertEquals(1_760_000_000_000L, json.getLong("generatedAt"))
        assertEquals("2026-12-01", json.getString("from"))
        assertEquals("2026-12-02", json.getString("to"))
        assertEquals(2, json.getInt("days"))
        val totals = json.getJSONObject("totals")
        assertEquals(300L, totals.getLong("prompt"))
        assertEquals(140L, totals.getLong("cached"))
        assertEquals(4.0, totals.getDouble("cost"), 1e-9)
        assertEquals(3, totals.getInt("requests"))
        assertEquals(1, totals.getInt("fails"))
        assertEquals(2, json.getJSONArray("daily").length())
        assertEquals(1, json.getJSONArray("models").length())
        val first = json.getJSONArray("daily").getJSONObject(0)
        assertEquals(250L, first.getLong("avgMs"))
    }
}
