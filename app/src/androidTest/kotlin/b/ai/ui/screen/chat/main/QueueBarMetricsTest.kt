/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-21
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Instrumented tests for the queue bar metrics.
 *
 * The per row actions used to be 18dp / 20dp taps, which is well below the comfortable
 * fingertip target and made the send-now button feel dead. The bar itself now draws with the
 * same helper as the input container, so its corner radius comes from that shared source.
 */

package b.ai.ui.screen.chat.main

import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.ui.screen.chat.main.input.QueueHitDp
import b.ai.ui.screen.chat.main.input.inputCornerRadius

@RunWith(AndroidJUnit4::class)
class QueueBarMetricsTest {

    @Test
    fun hitTargetOfQueueActionsIsAtLeastTwentyEightDp() {
        // 28dp is the smallest target that reliably catches a fingertip on a dense row
        assertTrue("queue action hit target must be >= 28dp, was $QueueHitDp", QueueHitDp >= 28)
    }

    @Test
    fun inputSurfaceRadiusIsTheSharedOne() {
        // The queue bar draws through inputSurface, so this radius is what both surfaces use
        assertEquals(24.dp, inputCornerRadius(minimal = false))
        assertEquals(20.dp, inputCornerRadius(minimal = true))
    }
}