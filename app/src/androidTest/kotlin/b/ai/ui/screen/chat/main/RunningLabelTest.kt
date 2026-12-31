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

// Instrumented tests for the second line of the running tool card and dialog.
package b.ai.ui.screen.chat.main

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.ui.screen.chat.main.input.runningLabel

/**
 * The running line switches between two states and nothing else.
 *
 * Once the call arguments have arrived the card must digest them, because that is the only thing
 * that says what the step is doing. Before that it must report progress instead of rendering an
 * empty digest, which previously produced a blank second line.
 */
@RunWith(AndroidJUnit4::class)
class RunningLabelTest {

    @Test
    fun argsWinOverProgress() {
        val out = runningLabel("""{"command":"ls -la"}""", "Running", "12 characters received")
        assertEquals("ls -la · Running", out)
    }

    @Test
    fun blankArgsFallBackToProgress() {
        val out = runningLabel("", "Running", "12 characters received")
        assertEquals("12 characters received", out)
    }

    @Test
    fun whitespaceArgsFallBackToProgress() {
        val out = runningLabel("   \n  ", "Running", "0 characters received")
        assertEquals("0 characters received", out)
    }

    @Test
    fun brokenJsonStillYieldsOneLine() {
        // Half streamed JSON must not throw: the card renders on every chunk
        val out = runningLabel("""{"command":"ls""", "Running", "9 characters received")
        assertEquals("""{"command":"ls · Running""", out)
    }

    @Test
    fun digestPicksFirstKnownKey() {
        // path wins because it appears first in the lookup order, not because it comes first in JSON
        val out = runningLabel("""{"path":"/sdcard/a.txt","command":"cat /sdcard/a.txt"}""", "Running", "")
        assertEquals("/sdcard/a.txt · Running", out)
    }

    @Test
    fun digestIsCappedAtEightyChars() {
        val long = "x".repeat(200)
        val out = runningLabel("""{"command":"$long"}""", "Running", "")
        assertTrue(out.length <= 80 + " · Running".length)
    }

    @Test
    fun unknownKeysFallBackToRawText() {
        val out = runningLabel("""{"zzz":"hello"}""", "Running", "")
        assertEquals("""{"zzz":"hello"} · Running""", out)
    }

    @Test
    fun newlinesAreFlattened() {
        val out = runningLabel("""{"command":"a\nb"}""", "Running", "")
        assertTrue(!out.contains('\n'))
    }
} //running line tests