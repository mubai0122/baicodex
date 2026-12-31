/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-24
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Instrumented tests for the glb animation metadata and timeline helpers.
 *
 * The drawer shows its timeline only when the page reports at least one clip, so the json parsing
 * has to degrade to a hidden timeline on any malformed answer, and the slider fraction plus the
 * seconds readout must stay inside their own range while the clip ticks.
 */

package b.ai.ui.widget.view.glb

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class GlbAnimTest {

    @Test
    fun missingPayloadHidesTheTimeline() {
        assertEquals(0, parseGlbAnim(null).clips)
        assertEquals(0, parseGlbAnim("").clips)
        assertEquals(0, parseGlbAnim("{ not json").clips)
    }

    @Test
    fun clipMetadataSurvivesTheRoundTrip() {
        val a = parseGlbAnim("""{"clips":2,"name":"Walk","duration":1.5}""")
        assertEquals(2, a.clips)
        assertEquals("Walk", a.name)
        assertEquals(1.5f, a.duration, 0.0001f)
    }

    @Test
    fun stateDefaultsToPausedAtZero() {
        val s = parseGlbAnimState("""{"clips":1,"name":"Walk","duration":2.0}""")
        assertEquals(0f, s.time, 0.0001f)
        assertFalse(s.playing)
    }

    @Test
    fun stateCarriesThePlaybackPosition() {
        val s = parseGlbAnimState("""{"clips":1,"name":"Idle","duration":4.0,"time":1.25,"playing":true}""")
        assertEquals(1, s.clips)
        assertEquals("Idle", s.name)
        assertEquals(4f, s.duration, 0.0001f)
        assertEquals(1.25f, s.time, 0.0001f)
        assertTrue(s.playing)
    }

    @Test
    fun malformedStateDegradesToZeroedSnapshot() {
        val s = parseGlbAnimState("garbage")
        assertEquals(0, s.clips)
        assertEquals(0f, s.time, 0.0001f)
        assertFalse(s.playing)
    }

    @Test
    fun jsStringLiteralIsUnwrapped() {
        assertEquals("""{"clips":1}""", glbJsString(""""{"clips":1}""""))
        assertEquals("", glbJsString("null"))
        assertEquals("", glbJsString(null))
        assertEquals("", glbJsString("[1,2]"))
    }

    @Test
    fun timelineFractionStaysInsideUnitRange() {
        assertEquals(0f, glbTimelineFrac(0f, 0f), 0.0001f)
        assertEquals(0.5f, glbTimelineFrac(1f, 2f), 0.0001f)
        assertEquals(1f, glbTimelineFrac(9f, 2f), 0.0001f)
        assertEquals(0f, glbTimelineFrac(-1f, 2f), 0.0001f)
    }

    @Test
    fun timeLabelPrintsSecondsWithOneDecimal() {
        assertEquals("1.0 / 2.0s", glbTimeLabel(1f, 2f))
        assertEquals("2.0 / 2.0s", glbTimeLabel(5f, 2f))
        assertEquals("0.0 / 0.0s", glbTimeLabel(-1f, 0f))
    }

    @Test
    fun clipEndOnlyMatchesWhenThePlayheadReachedTheLastFrame() {
        assertTrue(glbAtClipEnd(2f, 2f))
        // The polled timestamp lags the exact duration by a few milliseconds
        assertTrue(glbAtClipEnd(1.99f, 2f))
        assertFalse(glbAtClipEnd(1.5f, 2f))
        // A model without a clip never counts as parked on an end frame
        assertFalse(glbAtClipEnd(0f, 0f))
        assertFalse(glbAtClipEnd(5f, -1f))
    }
}