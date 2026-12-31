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
 * Instrumented tests for the opt in chat diagnostics sink.
 *
 * The sink used to append to a file on every keyboard frame, which made the diagnostic code itself
 * the biggest source of jank. Writing must stay opt in: only a marker file next to the log enables
 * it, and a missing marker must leave the file untouched.
 */

package b.ai.ui.screen.chat.main

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.ui.screen.chat.main.input.DiagLog

@RunWith(AndroidJUnit4::class)
class DiagLogTest {

    // One fresh folder per test: the marker file sits next to the log, so sharing a folder would
    // let one test arm the sink for the next one
    private fun logFile(tag: String): File {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val dir = File(ctx.cacheDir, "diagtest_$tag").apply { deleteRecursively(); mkdirs() }
        return File(dir, "chatview.log")
    }

    @Test
    fun disabledWithoutMarkerAndWritesNothing() {
        val file = logFile("off")
        val log = DiagLog(file)
        assertFalse("no marker means opt in is off", log.enabled)
        log.line("frame dt=8ms")
        assertFalse("a disabled sink must not create the file", file.exists())
    }

    @Test
    fun enabledByMarkerAndAppendsOneLinePerCall() {
        val file = logFile("on")
        File(file.parentFile, "chatview.on").writeText("")
        val log = DiagLog(file)
        assertTrue("marker file must arm the sink", log.enabled)
        log.line("first")
        log.line("second")
        val lines = file.readLines()
        assertEquals("two calls write two lines", 2, lines.size)
        assertTrue("lines carry the payload", lines[1].endsWith(" second"))
    }

    @Test
    fun markerIsResolvedOnceSoHotPathIsAFieldRead() {
        val file = logFile("cached")
        val log = DiagLog(file)
        assertFalse("initially off", log.enabled)
        // Creating the marker after construction must not flip the cached flag
        File(file.parentFile, "chatview.on").writeText("")
        assertFalse("flag is a plain field, not re-checked per line", log.enabled)
    }
}