/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-27
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Long press must only open the action menu and never touch the clipboard.
 *
 * The old code copied the message right inside the press handler, so on HarmonyOS 4 / API 29 a
 * long press silently replaced whatever the user had on the clipboard. These cases pin the press
 * path down: it dispatches the message to the menu, it leaves a sentinel clip untouched, and the
 * explicit 复制 entry inside the menu is still the one that writes.
 */

package b.ai.ui.screen.chat.list

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import b.ai.core.model.chat.ChatMsg
import b.ai.ui.screen.chat.dialog.copyText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.ui.screen.chat.list.fold.MsgLongPress

@RunWith(AndroidJUnit4::class)
class MsgLongPressTest {

    private val ctx: Context = InstrumentationRegistry.getInstrumentation().targetContext

    private fun msg(content: String, role: String = "assistant") = ChatMsg(role = role, content = content)

    // Reads the raw clip text, or null when the platform blocks the read
    private fun clipText(): String? {
        val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return null
        return cm.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(ctx)?.toString()
    }

    // Plants a sentinel clip and reports whether this build lets the test read it back
    private fun plantSentinel(value: String): Boolean {
        val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return false
        cm.setPrimaryClip(ClipData.newPlainText("bai", value))
        return clipText() == value
    }

    @Test
    fun longPressHandsThePressedMessageToTheMenu() {
        val m = msg("hello from the assistant")
        var opened: ChatMsg? = null
        MsgLongPress.fire(m) { opened = it }
        assertEquals("the pressed message reaches the menu", m, opened)
    }

    @Test
    fun blankMessageStillOpensTheMenu() {
        val m = msg("", role = "user")
        var opened: ChatMsg? = null
        MsgLongPress.fire(m) { opened = it }
        assertEquals("a blank message must not be swallowed", m, opened)
    }

    @Test
    fun longPressNeverOverwritesTheClipboard() {
        val sentinel = "sentinel-${System.nanoTime()}"
        assumeTrue("clipboard read blocked on this build", plantSentinel(sentinel))
        val m = msg("this text must not be auto copied")
        MsgLongPress.fire(m) {}
        assertEquals("long press must leave the clipboard alone", sentinel, clipText())
    }

    @Test
    fun menuCopyIsStillTheExplicitWriter() {
        val sentinel = "sentinel-${System.nanoTime()}"
        assumeTrue("clipboard read blocked on this build", plantSentinel(sentinel))
        copyText(ctx, "chosen by the user")
        assertEquals("the menu copy entry writes the message", "chosen by the user", clipText())
    }

    @Test
    fun postedMessageIdAndRoleSurviveTheDispatch() {
        val m = ChatMsg(id = 42L, role = "user", content = "ping", starred = true)
        var opened: ChatMsg? = null
        MsgLongPress.fire(m) { opened = it }
        val got = opened
        assertTrue("menu receives the same instance", got === m)
        assertEquals(42L, got?.id)
        assertEquals("user", got?.role)
    }
}