/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-22 01:45:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

// Instrumented tests for the visibility rule of the chat scroll keys.
package b.ai.ui.screen.chat.main

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Pins the gating predicate so the streaming follow scroll can never flash the keys. */
@RunWith(AndroidJUnit4::class)
class JumpKeyTest {

    // Away from bottom with auto-follow off: the user owns the viewport, the keys should show
    @Test
    fun awayFromBottomWithFollowOffShowsKeys() {
        assertTrue(jumpKeyWanted(atBottom = false, follow = false))
    }

    // At the bottom the keys must stay hidden regardless of the follow flag
    @Test
    fun atBottomNeverShowsKeys() {
        assertFalse(jumpKeyWanted(atBottom = true, follow = true))
        assertFalse(jumpKeyWanted(atBottom = true, follow = false))
    }

    // While auto-follow is on, a transient canScrollForward between content growth and the next
    // follow scroll must not reveal the keys
    @Test
    fun transientAwayDuringFollowStaysHidden() {
        assertFalse(jumpKeyWanted(atBottom = false, follow = true))
    }
}