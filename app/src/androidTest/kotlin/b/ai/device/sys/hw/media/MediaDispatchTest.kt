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
 * Pins the media controller command plans and the pure action tables.
 *
 * The command order is the only vendor specific behaviour: Android 11/12 must try input first
 * (the Media3 empty package crash), Android 13+ may try the session command first, and MIUI /
 * HyperOS must always try the session command first because input injection sits behind a
 * developer switch there. A regression in either function would silently fail playback.
 */

package b.ai.device.sys.hw.media

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MediaDispatchTest {

    @Test
    fun sessionWordCoversEveryPlaybackAction() {
        assertEquals("play", mediaSessionWord("play"))
        assertEquals("pause", mediaSessionWord("pause"))
        assertEquals("play-pause", mediaSessionWord("toggle"))
        assertEquals("stop", mediaSessionWord("stop"))
        assertEquals("next", mediaSessionWord("next"))
        assertEquals("previous", mediaSessionWord("previous"))
        assertNull(mediaSessionWord("volume"))
        assertNull(mediaSessionWord(""))
    }

    @Test
    fun keyCodeCoversEveryPlaybackAction() {
        assertEquals("KEYCODE_MEDIA_PLAY", mediaKeyCode("play"))
        assertEquals("KEYCODE_MEDIA_PAUSE", mediaKeyCode("pause"))
        assertEquals("KEYCODE_MEDIA_PLAY_PAUSE", mediaKeyCode("toggle"))
        assertEquals("KEYCODE_MEDIA_STOP", mediaKeyCode("stop"))
        assertEquals("KEYCODE_MEDIA_NEXT", mediaKeyCode("next"))
        assertEquals("KEYCODE_MEDIA_PREVIOUS", mediaKeyCode("previous"))
        assertNull(mediaKeyCode("state"))
    }

    @Test
    fun basePlanUsesInputOnlyBeforeAndroid11() {
        assertEquals(listOf("input keyevent KEYCODE_MEDIA_NEXT"), baseDispatchCommands("next", 29))
    }

    @Test
    fun basePlanPutsInputFirstOnAndroid11And12() {
        val plan = baseDispatchCommands("play", 30)
        assertEquals(listOf("input keyevent KEYCODE_MEDIA_PLAY", "cmd media_session dispatch play"), plan)
        assertEquals(plan, baseDispatchCommands("play", 32))
    }

    @Test
    fun basePlanPutsSessionFirstFromAndroid13() {
        val plan = baseDispatchCommands("toggle", 33)
        assertEquals(listOf("cmd media_session dispatch play-pause", "input keyevent KEYCODE_MEDIA_PLAY_PAUSE"), plan)
    }

    @Test
    fun miPlanAlwaysPutsSessionFirstFromAndroid11() {
        assertEquals(listOf("cmd media_session dispatch next", "input keyevent KEYCODE_MEDIA_NEXT"), miDispatchCommands("next", 30))
        assertEquals(listOf("cmd media_session dispatch stop", "input keyevent KEYCODE_MEDIA_STOP"), miDispatchCommands("stop", 33))
    }

    @Test
    fun miPlanFallsBackToInputBeforeAndroid11() {
        assertEquals(listOf("input keyevent KEYCODE_MEDIA_PLAY"), miDispatchCommands("play", 29))
    }

    @Test
    fun unknownActionProducesNoCommands() {
        assertTrue(baseDispatchCommands("volume", 33).isEmpty())
        assertTrue(miDispatchCommands("volume", 33).isEmpty())
    }

    @Test
    fun appLevelActionsStayInSandbox() {
        assertTrue(Media.appLevel("volume"))
        assertTrue(Media.appLevel("volume_up"))
        assertTrue(Media.appLevel("volume_down"))
        assertTrue(Media.appLevel("state"))
        assertFalse(Media.appLevel("play"))
        assertFalse(Media.appLevel("next"))
        assertFalse(Media.appLevel("previous"))
    }

    @Test
    fun actionTableAndLabelsStayInSync() {
        assertEquals(10, Media.actions.size)
        assertEquals("上一首", Media.label("previous"))
        assertEquals("上一首", Media.label("prev"))
        assertTrue(Media.actions.containsAll(listOf("play", "pause", "stop", "next", "previous", "volume", "volume_up", "volume_down", "state")))
        // The label table must not drop an action the dispatcher accepts
        Media.actions.forEach { assertTrue("no label for $it", Media.label(it) != it) }
    }
} //media dispatch test