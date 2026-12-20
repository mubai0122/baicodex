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
 * Instrumented tests for the dialog entrance settle gate.
 *
 * ScrimCard and BottomSheetCard turn real glass on only after the entrance animation has landed.
 * A wrong threshold either leaves the card flat forever (gate never flips) or turns blur back on
 * while the card is still moving, which is exactly the jank this gate exists to remove.
 */

package b.ai.ui.dialog

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DialogEntranceTest {

    @Test
    fun notSettledAtTheStartOfTheAnimation() {
        // The animation begins at 0f, the gate must stay shut
        assertFalse("start of entrance must not count as settled", entranceSettled(0f))
        assertFalse("mid slope is still animating", entranceSettled(0.5f))
        assertFalse("almost there is still animating", entranceSettled(0.99f))
    }

    @Test
    fun settledOnceTheAnimationLands() {
        // The spring may overshoot slightly above 1f, both ends of the landing must open the gate
        assertTrue("exact target must open the gate", entranceSettled(1f))
        assertTrue("spring overshoot must also open the gate", entranceSettled(1.02f))
    }

    @Test
    fun thresholdSitsJustBelowTheTarget() {
        // Pin the boundary so a future tweak cannot silently move it above the animation target
        assertFalse("just below target is still moving", entranceSettled(0.9989f))
        assertTrue("at target is settled", entranceSettled(0.999f))
    }
}