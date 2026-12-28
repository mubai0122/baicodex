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
 * Plan rail drag geometry and edge snap contract.
 *
 * The rail is dragged horizontally across the chat width and settles on one of the two edges,
 * so the travel has to collapse safely on a narrow viewport, the drag never leaves the screen
 * and the snap favours a flick over the nearest edge rule.
 */
package b.ai.ui.screen.chat.main
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import b.ai.agent.plan.PlanRailGeo
import b.ai.core.cfg.app.Cfg
import b.ai.core.cfg.io.Prefs
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
@RunWith(AndroidJUnit4::class)
class PlanRailTest {
    private var anchorsBefore = ""
    @Before
    fun setUp() {
        Cfg.init(ApplicationProvider.getApplicationContext())
        anchorsBefore = Cfg.planRailAnchors
    }
    @After
    fun tearDown() {
        Cfg.planRailAnchors = anchorsBefore
    }
    // A 1080 wide chat holding a 216 wide panel leaves 864 px of free travel
    @Test
    fun travelIsTheWidthTheContentDoesNotUse() {
        assertEquals(864f, planRailTravel(1080, 216), 0.001f)
        assertEquals(0f, planRailX(0f, 1080, 216), 0.001f)
        assertEquals(864f, planRailX(1f, 1080, 216), 0.001f)
        assertEquals(432f, planRailX(0.5f, 1080, 216), 0.001f)
    }
    // A viewport narrower than the panel must not produce negative travel or an off screen x
    @Test
    fun narrowViewportNeverLeavesTheScreen() {
        assertEquals(0f, planRailTravel(120, 216), 0.001f)
        assertEquals(0f, planRailX(1f, 120, 216), 0.001f)
        assertEquals(0f, planRailDragTo(0.4f, 500f, 120, 216), 0.001f)
    }
    // Dragging right by half the travel moves the rail from the left edge to the middle
    @Test
    fun dragMovesTheRailByTheFractionOfTheTravel() {
        assertEquals(0.25f, planRailDragTo(0f, 216f, 1080, 216), 0.001f)
        assertEquals(1f, planRailDragTo(0.9f, 9999f, 1080, 216), 0.001f)
        assertEquals(0f, planRailDragTo(0.1f, -9999f, 1080, 216), 0.001f)
    }
    // The nearest edge wins unless a flick is faster than the threshold
    @Test
    fun snapPrefersTheNearestEdgeAndHonoursAFlick() {
        assertEquals(0, planRailSnap(0.2f, 0f))
        assertEquals(1, planRailSnap(0.8f, 0f))
        assertEquals(1, planRailSnap(0.5f, 0f))
        assertEquals(1, planRailSnap(0.1f, PLAN_RAIL_FLICK))
        assertEquals(0, planRailSnap(0.9f, -PLAN_RAIL_FLICK))
    }
    // The chosen edge is remembered for that chat, so a restart docks the rail where it was left
    @Test
    fun chosenEdgeIsPersistedInPrefs() {
        PlanRailGeo.put("s-edge", 1, 0.5f)
        val p = Prefs.get(ApplicationProvider.getApplicationContext())
        assertTrue(p.getString("plan_rail_anchors", "").orEmpty().contains("s-edge|1|"))
        assertEquals(1, PlanRailGeo.get("s-edge").side)
        PlanRailGeo.put("s-edge", 0, 0.5f)
        assertEquals(0, PlanRailGeo.get("s-edge").side)
    }
    // The input bar inset lifts the travel, the rail stop and the drop trigger clear of the composer
    @Test
    fun bottomInsetLiftsTheZoneAboveTheInputBar() {
        assertEquals(500f, planRailYTravel(1000, 300, 200), 0.001f)
        assertEquals(0f, planRailYTravel(1000, 900, 200), 0.001f)
        assertEquals(500f, planRailTop(1f, 1000, 300, 200), 0.001f)
        assertEquals(250f, planRailTop(0.5f, 1000, 300, 200), 0.001f)
        assertEquals(1f, planRailYDragTo(0.9f, 9999f, 1000, 300, 200), 0.001f)
        assertEquals(744, planRailZoneTop(1000, 56, 200))
        assertTrue(planRailInZone(700f, 100, 1000, 56, 200))
        assertFalse(planRailInZone(600f, 100, 1000, 56, 200))
        // A zone taller than the space left must not push its own top edge off the screen
        assertEquals(0, planRailZoneTop(100, 56, 400))
    }
    // Out of range values are clamped instead of escaping the two edges
    @Test
    fun sideIsClampedToTheTwoEdges() {
        assertEquals(1, PlanRailGeo.parse("s|9|0.5")["s"]?.side)
        assertEquals(0, PlanRailGeo.parse("s|-4|0.5")["s"]?.side)
        assertTrue(PLAN_RAIL_FLICK > 0f)
    }
    // Vertical travel is the height the rail does not use, zero when the content fills the box
    @Test
    fun verticalTravelIsTheHeightTheCardDoesNotUse() {
        assertEquals(700f, planRailYTravel(1000, 300), 0.001f)
        assertEquals(0f, planRailYTravel(300, 300), 0.001f)
        assertEquals(0f, planRailYTravel(200, 300), 0.001f)
        assertEquals(0f, planRailTop(1f, 300, 300), 0.001f)
        assertEquals(700f, planRailTop(1f, 1000, 300), 0.001f)
        assertEquals(350f, planRailTop(0.5f, 1000, 300), 0.001f)
    }
    // Dragging down moves the rail by the fraction of the vertical travel and clamps at the ends
    @Test
    fun verticalDragFollowsTheSameFractionRule() {
        assertEquals(0.25f, planRailYDragTo(0f, 175f, 1000, 300), 0.001f)
        assertEquals(1f, planRailYDragTo(0.9f, 9999f, 1000, 300), 0.001f)
        assertEquals(0f, planRailYDragTo(0.1f, -9999f, 1000, 300), 0.001f)
        assertEquals(0f, planRailYDragTo(0.4f, 500f, 300, 300), 0.001f)
    }
    // The drop zone starts at the bottom and the rail counts as inside once its centre reaches it
    @Test
    fun dropZoneSitsAtTheBottomAndCatchesTheRailCentre() {
        assertEquals(944, planRailZoneTop(1000, 56))
        assertEquals(0, planRailZoneTop(40, 56))
        assertTrue(planRailInZone(900f, 100, 1000, 56))
        assertFalse(planRailInZone(800f, 100, 1000, 56))
        assertFalse(planRailInZone(900f, 0, 1000, 56))
        assertFalse(planRailInZone(900f, 100, 0, 56))
    }
    // The vertical position is remembered per chat too, so a restart keeps the rail where it sat
    @Test
    fun verticalPositionIsPersistedInPrefs() {
        PlanRailGeo.put("s-y", 0, 0.25f)
        assertEquals(0.25f, PlanRailGeo.get("s-y").y, 0.001f)
        assertEquals(0.25f, PlanRailGeo.parse(Cfg.planRailAnchors)["s-y"]?.y ?: -1f, 0.001f)
        // Out of range values are clamped instead of escaping the container
        PlanRailGeo.put("s-y", 0, 5f)
        assertEquals(1f, PlanRailGeo.get("s-y").y, 0.001f)
        PlanRailGeo.put("s-y", 0, -3f)
        assertEquals(0f, PlanRailGeo.get("s-y").y, 0.001f)
    }
}