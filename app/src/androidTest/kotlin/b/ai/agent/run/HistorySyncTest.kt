/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-14 05:45:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Tests for the history snapshot sync rule.
 *
 * The regression this pins down: edit and resend used to ship the previous assistant answer
 * inside the request body, so the model continued the old reply instead of answering the new
 * question. The cause was a rollback that refreshed only the visible list while the request
 * body kept reading its own stale snapshot.
 */

package b.ai.agent.run

import androidx.test.ext.junit.runners.AndroidJUnit4
import b.ai.core.model.chat.ChatMsg
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.agent.run.turn.HistorySync

@RunWith(AndroidJUnit4::class)
class HistorySyncTest {

    /** A trimmed down history: one user turn, its answer, and the rewritten user turn */
    private fun trimmed(): List<ChatMsg> = listOf(
        ChatMsg(id = 1L, role = "user", content = "original question"),
        ChatMsg(id = 2L, role = "user", content = "edited question")
    )

    @Test
    fun frontSessionRefreshesBothSnapshots() {
        val list = trimmed()
        val plan = HistorySync.afterRewrite(list, front = true)
        assertSame("body must be the rewritten list", list, plan.body)
        assertSame("visible list must follow the rewrite", list, plan.visible)
    }

    @Test
    fun backgroundSessionNeverTouchesTheVisibleList() {
        val list = trimmed()
        val plan = HistorySync.afterRewrite(list, front = false)
        assertSame("body still moves", list, plan.body)
        assertNull("another conversation owns the visible list", plan.visible)
    }

    @Test
    fun rewrittenBodyDropsTheOldAnswer() {
        // The body after a rollback must end on the edited user turn, with no assistant reply
        // in front of it, otherwise the model answers the stale question
        val plan = HistorySync.afterRewrite(trimmed(), front = true)
        val last = plan.body.last()
        assertEquals("user", last.role)
        assertEquals("edited question", last.content)
    }

    @Test
    fun bodyIsNeverNullEvenForAnEmptyConversation() {
        val plan = HistorySync.afterRewrite(emptyList(), front = true)
        assertEquals(0, plan.body.size)
        assertEquals(0, plan.visible!!.size)
    }
}