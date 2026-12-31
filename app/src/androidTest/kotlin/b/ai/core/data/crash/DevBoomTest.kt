/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-14 04:55:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Instrumented tests for the deliberate crash used by the developer panel.
 *
 * The trigger itself can never be called from a test, it would kill the instrumentation
 * process. What is testable is the payload: the throwable must carry a readable chain and
 * a stack that points at the dev panel, because that is what the maintainer reads in the
 * snapshot. A malformed payload would make every preview report useless.
 */

package b.ai.core.data.crash

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DevBoomTest {

    @Test
    fun crashCarriesAReadableMessage() {
        val e = DevBoom.crash()
        assertTrue("message names the origin", e.message!!.contains("Developer triggered crash"))
        assertNotNull("a nested cause must exist", e.cause)
        assertNotNull("the cause chain is two levels deep", e.cause?.cause)
    }

    @Test
    fun crashFlattensIntoTheReportBody() {
        val e = DevBoom.crash()
        val text = CrashReport.buildText(
            Thread.currentThread(),
            e,
            System.currentTimeMillis(),
            java.io.File("/tmp/dev-boom")
        )
        // Build the body the same way the uncaught handler does and check the chain
        assertTrue(text.contains("IllegalStateException: Developer triggered crash"))
        assertTrue(text.contains("caused by: java.lang.RuntimeException"))
        assertTrue(text.contains("caused by: java.lang.ArithmeticException"))
    }

    @Test
    fun stackPointsAtTheDeveloperPanel() {
        val frames = DevBoom.crash().stackTrace
        assertEquals("exactly the two readable frames", 2, frames.size)
        assertEquals("b.ai.core.data.crash.DevBoom", frames[0].className)
        assertEquals("crash", frames[0].methodName)
        assertEquals("b.ai.ui.screen.settings.agent.dev.DevToolsPage", frames[1].className)
        assertEquals("onClick", frames[1].methodName)
    }

    @Test
    fun delayIsShortEnoughToFeelInstant() {
        // Above a couple of seconds the user would think the button did nothing
        assertTrue("delay stays under 2s", DevBoom.DELAY_MS in 1L..2000L)
    }
}