/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-30
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Instrumented tests for the slot diagnostics behind the three native crash buttons.
 *
 * The buttons themselves cannot run here: each one faults on purpose and the kernel then kills
 * the process, instrumentation included. What can be pinned is the diagnostic the panel prints
 * before the fault, because that string is the only thing telling the maintainer whether a
 * missing snapshot came from a missing library or from a stolen signal slot.
 */

package b.ai.core.data.crash

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class NativeBoomTest {

    private lateinit var sandbox: File

    @Before
    fun setUp() {
        sandbox = File(
            InstrumentationRegistry.getInstrumentation().targetContext.cacheDir,
            "native-boom-test-" + System.nanoTime()
        ).also { it.mkdirs() }
        CrashReport.dirOverride = sandbox
        CrashReport.prefill = null
    }

    @After
    fun tearDown() {
        CrashReport.dirOverride = null
        CrashReport.prefill = null
        runCatching { sandbox.deleteRecursively() }
    }

    @Test
    fun sixSlotsMatchTheHookedFatalSet() {
        // crash.cpp hooks exactly six fatal signals, the panel prints this number as the ceiling
        assertEquals("the writer must report six slots", 6, NativeCrash.SLOTS)
    }

    @Test
    fun armedSlotsStaysInsideTheCeiling() {
        val armed = NativeCrash.armedSlots()
        assertTrue("armed count must never exceed the ceiling", armed in 0..NativeCrash.SLOTS)
    }

    @Test
    fun onlyOurHandlersAreCountedAfterInstall() {
        assertTrue("libbaicodex.so must load for the crash tests", NativeCrash.available)
        assertTrue(arm())
        // Every slot has to be ours right after install, the test process installs nothing else
        assertEquals(
            "each of the six fatal signals must carry our handler",
            NativeCrash.SLOTS,
            NativeCrash.armedSlots(),
        )
    }

    @Test
    fun installIsIdempotentForTheSlotCount() {
        assertTrue(arm())
        // A second install replaces our own actions, it must not leave a half armed table behind
        assertTrue(arm())
        assertEquals(NativeCrash.SLOTS, NativeCrash.armedSlots())
    }

    @Test
    fun boomDelayIsShortEnoughToFeelInstant() {
        // Above a couple of seconds the log line would sit on screen long and the user would retry
        assertTrue("delay stays under 2s", NativeCrash.BOOM_DELAY_MS in 1L..2000L)
    }

    @Test
    fun everyBoomButtonHasItsOwnDelayEntry() {
        // The three entry points exist as public API with the shared default, a missing one would
        // only surface as a link error at the first press on a device
        val entries = NativeCrash::class.java.declaredMethods
            .filter { it.name == "boomCpp" || it.name == "boomJni" || it.name == "boomRust" }
        assertEquals("all three fault entries must be reachable", 3, entries.size)
        // Not calling them on purpose: each one kills the instrumentation process
        assertEquals(NativeCrash.SLOTS, run { assertTrue(arm()); NativeCrash.armedSlots() })
    }

    /** Arms the writer over the sandbox, the same call App makes at boot */
    private fun arm(): Boolean = NativeCrash.install(sandbox.absolutePath, CrashReport.header())
}