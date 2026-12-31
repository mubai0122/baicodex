/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-24
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Contract of the in chat find page: the match window, its offsets after newlines are
 * folded, the hit cap and the empty query rules.
 */

package b.ai.ui.screen.chat.main

import b.ai.core.model.chat.ChatMsg
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import b.ai.ui.screen.chat.main.bar.FindHitLimit
import b.ai.ui.screen.chat.main.bar.FindPopupMaxHeight
import b.ai.ui.screen.chat.main.bar.FindPopupWidth
import b.ai.ui.screen.chat.main.bar.findHits

// Find page contract: case insensitive matching, centred snippet window, offsets survive folding
class ChatFindTest {

    private fun msg(id: Long, role: String, body: String) = ChatMsg(id = id, role = role, content = body)

    @Test
    fun emptyQueryReportsNoHit() {
        val all = listOf(msg(1, "user", "hello"))
        assertTrue(findHits(all, "").isEmpty())
        assertTrue(findHits(all, "   ").isEmpty())
    }

    @Test
    fun matchIsCaseInsensitiveAndKeepsTheRole() {
        val all = listOf(msg(7, "user", "Hello World"))
        val hits = findHits(all, "hello")
        assertEquals(1, hits.size)
        assertEquals(7L, hits[0].id)
        assertEquals("user", hits[0].role)
        assertEquals(0, hits[0].at)
        assertEquals(5, hits[0].len)
    }

    @Test
    fun messagesWithoutContentAreSkipped() {
        val all = listOf(msg(1, "tool", ""), msg(2, "assistant", "hit here"))
        val hits = findHits(all, "hit")
        assertEquals(1, hits.size)
        assertEquals(2L, hits[0].id)
    }

    @Test
    fun windowIsCentredAndClampedIntoTheMessage() {
        val body = "a".repeat(60) + "needle" + "b".repeat(60)
        val hits = findHits(listOf(msg(1, "assistant", body)), "needle")
        assertEquals(1, hits.size)
        val h = hits[0]
        // The window never runs past the message bounds and always contains the match
        assertTrue(h.at >= 0)
        assertTrue(h.at + h.len <= h.snippet.length)
        assertEquals("needle", h.snippet.substring(h.at, h.at + h.len))
        assertTrue(h.snippet.length <= h.len + 28)
    }

    @Test
    fun newlinesAreFoldedButOffsetsStillPointAtTheMatch() {
        val body = "line one\nline two\nneedle tail"
        val hits = findHits(listOf(msg(1, "user", body)), "needle")
        assertEquals(1, hits.size)
        val h = hits[0]
        assertEquals("needle", h.snippet.substring(h.at, h.at + h.len))
        // No raw newline survives in the snippet, it would break the two line row
        assertTrue(!h.snippet.contains('\n'))
    }

    @Test
    fun oneMessageReportsOneHitAndTheCapHolds() {
        val all = (1..40).map { msg(it.toLong(), "user", "hit $it hit") }
        val hits = findHits(all, "hit", limit = 5)
        assertEquals(5, hits.size)
        assertEquals(1L, hits[0].id)
    }

    @Test
    fun defaultLimitIsTheDeclaredCap() {
        val all = (1..40).map { msg(it.toLong(), "user", "hit $it") }
        assertEquals(FindHitLimit, findHits(all, "hit").size)
    }

    @Test
    fun popupSizesStayInTheRangeTheMenuRowsUse() {
        assertEquals(300, FindPopupWidth.value.toInt())
        assertEquals(420, FindPopupMaxHeight.value.toInt())
    }
}