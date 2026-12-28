/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-27
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */
/**
 * Contract of the per session rail geometry store.
 *
 * Every chat owns one line in the anchor map, so moving the rail in one session must never move
 * it in another and a malformed line must never break the map of the remaining sessions.
 */
package b.ai.agent.plan
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import b.ai.core.cfg.app.Cfg
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
@RunWith(AndroidJUnit4::class)
class PlanRailGeoTest {
    private var before = ""
    @Before
    fun setUp() {
        Cfg.init(ApplicationProvider.getApplicationContext())
        before = Cfg.planRailAnchors
        Cfg.planRailAnchors = ""
    }
    @After
    fun tearDown() {
        Cfg.planRailAnchors = before
    }
    // A chat that never moved its rail falls back to the left edge and the middle height
    @Test
    fun missingSessionFallsBackToTheDefaultAnchor() {
        val a = PlanRailGeo.get("s-unknown")
        assertEquals(0, a.side)
        assertEquals(0.5f, a.y, 0.001f)
        assertEquals(0, PlanRailGeo.get("").side)
    }
    // Two chats keep two independent anchors, writing one never disturbs the other
    @Test
    fun anchorsStayIndependentPerSession() {
        PlanRailGeo.put("s-a", 1, 0.2f)
        PlanRailGeo.put("s-b", 0, 0.9f)
        assertEquals(1, PlanRailGeo.get("s-a").side)
        assertEquals(0.2f, PlanRailGeo.get("s-a").y, 0.001f)
        assertEquals(0, PlanRailGeo.get("s-b").side)
        assertEquals(0.9f, PlanRailGeo.get("s-b").y, 0.001f)
        // Moving the first chat again leaves the second one untouched
        PlanRailGeo.put("s-a", 0, 0.7f)
        assertEquals(0.7f, PlanRailGeo.get("s-a").y, 0.001f)
        assertEquals(0.9f, PlanRailGeo.get("s-b").y, 0.001f)
        assertEquals(2, PlanRailGeo.parse(Cfg.planRailAnchors).size)
    }
    // A session without an id cannot own a line, so the map stays clean for the anonymous rail
    @Test
    fun emptySessionIsNeverStored() {
        PlanRailGeo.put("", 1, 0.1f)
        assertTrue(Cfg.planRailAnchors.isEmpty())
        assertEquals(0, PlanRailGeo.get("").side)
    }
    // Malformed lines are dropped, the well formed neighbours still load
    @Test
    fun malformedLinesAreDroppedWithoutBreakingTheMap() {
        val map =
            PlanRailGeo.parse(
                "s-good|1|0.4\nbroken\n|0|0.5\ns-badside|x|0.5\ns-noy\ns-wide|1|0.2|9",
            )
        assertEquals(1, map.size)
        assertEquals(1, map["s-good"]?.side)
        assertEquals(0.4f, map["s-good"]?.y ?: -1f, 0.001f)
        assertFalse(map.containsKey("s-wide"))
    }
    // Values outside their range are clamped on the way in and on the way out
    @Test
    fun outOfRangeValuesAreClamped() {
        PlanRailGeo.put("s-clamp", 7, 4.2f)
        assertEquals(1, PlanRailGeo.get("s-clamp").side)
        assertEquals(1f, PlanRailGeo.get("s-clamp").y, 0.001f)
        PlanRailGeo.put("s-clamp", -3, -8f)
        assertEquals(0, PlanRailGeo.get("s-clamp").side)
        assertEquals(0f, PlanRailGeo.get("s-clamp").y, 0.001f)
    }
    // The encoded text is what the store hands back, one line per session in the shape sid|side|y
    @Test
    fun encodeUsesOneLinePerSession() {
        val raw = PlanRailGeo.encode(mapOf("s-1" to RailAnchor(1, 0.25f), "s-2" to RailAnchor(0, 0.75f)))
        assertEquals("s-1|1|0.25\ns-2|0|0.75", raw)
        assertEquals(2, PlanRailGeo.parse(raw).size)
    }
}