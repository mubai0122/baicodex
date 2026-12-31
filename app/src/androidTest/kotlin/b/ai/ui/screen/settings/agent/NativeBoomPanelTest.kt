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
 * Instrumented tests for the three native crash buttons on the developer panel.
 *
 * Only the pure parts are asserted: the labels the panel lists and the wording it prints before
 * the fault lands. The buttons themselves are never pressed, a fault takes the whole process down
 * with it, instrumentation included.
 */

package b.ai.ui.screen.settings.agent

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.ui.screen.settings.agent.dev.DevItem
import b.ai.ui.screen.settings.agent.dev.boomCppText
import b.ai.ui.screen.settings.agent.dev.boomJniText
import b.ai.ui.screen.settings.agent.dev.boomRustText
import b.ai.ui.screen.settings.agent.dev.devGroups
import b.ai.ui.screen.settings.agent.dev.nativeWriterState

@RunWith(AndroidJUnit4::class)
class NativeBoomPanelTest {

    /** The three native entries the panel must list next to the JVM one */
    private val keys = listOf("boomcpp", "boomrust", "boomjni")

    private fun nativeItems(): List<DevItem> {
        val items = devGroups().flatMap { it.second }
        return keys.map { key ->
            assertNotNull("dev panel lost the item: $key", items.firstOrNull { it.key == key })
            items.first { it.key == key }
        }
    }

    @Test
    fun thePanelListsAllThreeNativeButtons() {
        val items = nativeItems()
        assertEquals("three native crash entries must exist", 3, items.size)
        keys.forEach { key ->
            assertTrue("the panel would show two buttons with the same key: $key",
                devGroups().flatMap { it.second }.count { it.key == key } == 1)
        }
    }

    @Test
    fun theNativeButtonsAreLabelledByLanguage() {
        val labels = nativeItems().map { it.label }
        assertEquals("一键崩溃 C++", labels[0])
        assertEquals("一键崩溃 Rust", labels[1])
        assertEquals("一键崩溃 JNI", labels[2])
    }

    @Test
    fun theNativeButtonsSitNextToTheJvmOne() {
        val keys = devGroups().flatMap { it.second }.map { it.key }
        val jvm = keys.indexOf("boom")
        assertTrue("the JVM button must exist first", jvm >= 0)
        // The three natives follow the JVM entry so the whole crash group reads as one block
        assertEquals("the native buttons must follow the JVM one", this.keys, keys.subList(jvm + 1, jvm + 4))
    }

    @Test
    fun theWriterStateNamesTheLibraryAndTheSlots() {
        val state = nativeWriterState()
        assertTrue("state must name the library", state.contains("原生写入器："))
        assertTrue("state must print the slot counter", state.contains("信号槽 "))
        assertTrue("state must print the ceiling", state.contains("/${b.ai.core.data.crash.NativeCrash.SLOTS}"))
        assertTrue("state must report the Rust hook", state.contains("Rust 钩子 "))
    }

    @Test
    fun theCppWordingNamesTheSignalAndTheStack() {
        val text = boomCppText("state")
        assertTrue(text.contains("state"))
        assertTrue(text.contains("${b.ai.core.data.crash.NativeCrash.BOOM_DELAY_MS}ms"))
        assertTrue(text.contains("kind : native"))
        assertTrue(text.contains("SIGSEGV (11)"))
        assertTrue(text.contains("== stack =="))
    }

    @Test
    fun theRustWordingNamesThePanicMarker() {
        val text = boomRustText("state")
        assertTrue(text.contains("${b.ai.core.data.crash.NativeCrash.BOOM_DELAY_MS}ms"))
        assertTrue(text.contains("RUST_PANIC (-1)"))
        // A panic is followed by an abort, the wording has to say it stays one snapshot
        assertTrue(text.contains("只留一份"))
    }

    @Test
    fun theJniWordingNamesTheJniFrames() {
        val text = boomJniText("state")
        assertTrue(text.contains("${b.ai.core.data.crash.NativeCrash.BOOM_DELAY_MS}ms"))
        assertTrue(text.contains("JNI"))
        assertTrue(text.contains("SIGSEGV (11)"))
    }

    @Test
    fun everyNativeWordingTellsTheUserWhereToLook() {
        listOf(boomCppText("s"), boomRustText("s"), boomJniText("s")).forEach { text ->
            assertTrue("wording must point at the crash card", text.contains("上次崩溃"))
            assertTrue("wording must not end on a blank line", text == text.trim())
        }
    }
}
