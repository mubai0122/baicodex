/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-18
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Instrumented tests for the keyboard tracking holder.
 *
 * ImeTrack exists to keep the ime height out of snapshot state. A regression here (turning the
 * fields into mutableStateOf) would re-compose the whole chat screen on every keyboard frame, so
 * the read/write contract is pinned here.
 */

package b.ai.ui.overlay

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.ui.overlay.ime.ImeTrack

@RunWith(AndroidJUnit4::class)
class ImeTrackTest {

    @Test
    fun trackStartsIdleWithNoKeyboard() {
        val track = ImeTrack()
        assertEquals("a fresh track has no keyboard", 0, track.rawPx)
        assertTrue("a fresh track is settled", track.settled)
    }

    @Test
    fun trackFieldsArePlainStorage() {
        // Plain fields are the whole point: snapshot state here re-composed the screen every frame
        val track = ImeTrack()
        track.rawPx = 1024
        track.settled = false
        assertEquals("raw px round trips", 1024, track.rawPx)
        assertFalse("settled round trips", track.settled)
    }
}