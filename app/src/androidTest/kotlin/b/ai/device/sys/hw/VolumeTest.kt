/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-14 10:13:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Instrumented tests for volume control.
 *
 * Volume is the one capability that could be set and set back without harm, but
 * a test that misses its restore step leaves the device silent, so only the pure
 * lookup and the rejection paths are asserted. streamOf is the whole mapping
 * table the model depends on, and ringer validation happens before AudioManager
 * is touched.
 */

package b.ai.device.sys.hw

import android.media.AudioManager
import androidx.test.ext.junit.runners.AndroidJUnit4
import b.ai.device.sys.hw.volume.Volume
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class VolumeTest {

    @Test
    fun knownStreamsMapToTheirOwnId() {
        assertEquals("music" to AudioManager.STREAM_MUSIC, Volume.streamOf("music"))
        assertEquals("ring" to AudioManager.STREAM_RING, Volume.streamOf("ring"))
        assertEquals("alarm" to AudioManager.STREAM_ALARM, Volume.streamOf("alarm"))
        assertEquals("notification" to AudioManager.STREAM_NOTIFICATION, Volume.streamOf("notification"))
        assertEquals("call" to AudioManager.STREAM_VOICE_CALL, Volume.streamOf("call"))
        assertEquals("system" to AudioManager.STREAM_SYSTEM, Volume.streamOf("system"))
    } //stream table

    @Test
    fun unknownStreamFallsBackToMusic() {
        //A typo from the model must degrade to music instead of failing the call
        assertEquals("music" to AudioManager.STREAM_MUSIC, Volume.streamOf("loudness"))
        assertEquals("music" to AudioManager.STREAM_MUSIC, Volume.streamOf(""))
        assertEquals("music" to AudioManager.STREAM_MUSIC, Volume.streamOf("  "))
    } //stream fallback

    @Test
    fun streamNameIsCaseInsensitive() {
        assertEquals("music", Volume.streamOf("  MUSIC  ").first)
    } //case insensitive

    @Test
    fun ringerRejectsUnknownMode() {
        val r = Volume.ringer("loud")
        assertFalse(r.ok)
        assertTrue(r.text.contains("silent"))
        assertTrue(r.text.contains("vibrate"))
        assertTrue(r.text.contains("normal"))
    } //ringer validation

    @Test
    fun stateReportsEveryReadableStream() {
        val r = Volume.state()
        assertTrue(r.text.isNotBlank())
        if (r.ok) assertTrue(r.text.startsWith("当前音量"))
    } //volume state

    @Test
    fun ringerAcceptsTheThreeDocumentedModes() {
        //Only validation is asserted: an accepted mode would change the device
        listOf("silent", "vibrate", "normal", "SILENT").forEach { m ->
            val err = Volume.ringer(m).text
            assertFalse("mode=$m 不应被参数校验拦下", err.contains("不是 silent / vibrate / normal"))
        }
    } //accepted modes
} //volume tests