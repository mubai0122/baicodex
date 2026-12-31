/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-16 06:45:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

// Instrumented tests for the answer text and the restored panel view of ask_user.
package b.ai.agent.run

import androidx.test.ext.junit.runners.AndroidJUnit4
import b.ai.core.cfg.io.AskDrafts
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.agent.run.aux.ask.AskDrop
import b.ai.agent.run.aux.ask.AskText
import b.ai.agent.run.aux.ask.toView

/**
 * Covers the two paths an answer may take: the text the model reads, and the view the sheet
 * rebuilds from disk after a process death.
 */
@RunWith(AndroidJUnit4::class)
class AskFlowTest {

    @Test
    fun answerTextListsEveryQuestionInOrder() {
        val qs = listOf(q("先做哪一个"), q("要不要一起改配置"))
        val text = AskText.of(qs, listOf("A 方案", "不要"))
        assertEquals("用户的选择：\n1. 先做哪一个 → A 方案\n2. 要不要一起改配置 → 不要\n", text)
    }

    @Test
    fun blankAnswerRendersAsNotChosen() {
        val text = AskText.of(listOf(q("先做哪一个")), listOf(""))
        // A skipped question must stay visible, otherwise the model cannot tell it was skipped
        assertTrue(text.contains("（未选）"))
    }

    @Test
    fun shortAnswerListDoesNotThrow() {
        val text = AskText.of(listOf(q("a"), q("b")), listOf("只有第一个"))
        assertTrue(text.contains("1. a → 只有第一个"))
        assertTrue(text.contains("2. b → （未选）"))
    }

    @Test
    fun restoredPanelRebuildsEveryQuestionField() {
        val panel = AskDrafts.Panel(
            id = "nonce-1",
            questions = listOf(
                AskDrafts.Q("先做哪一个", listOf("A", "B"), multi = true, other = false, must = true),
                AskDrafts.Q("补充说明", listOf("要", "不要"), multi = false, other = true, must = false)
            ),
            page = 1
        )
        val v = panel.toView()
        assertEquals("nonce-1", v.id)
        assertEquals(2, v.questions.size)
        assertEquals("先做哪一个", v.questions[0].title)
        assertEquals(listOf("A", "B"), v.questions[0].options)
        assertTrue(v.questions[0].multi)
        assertFalse(v.questions[0].other)
        assertTrue(v.questions[0].must)
        assertTrue(v.questions[1].other)
        assertEquals(1, v.page)
    }

    @Test
    fun restoredPanelKeepsTheTicksOfEveryQuestion() {
        val panel = AskDrafts.Panel(
            id = "nonce-2",
            questions = listOf(
                AskDrafts.Q("a", listOf("A", "B"), false, true, false, picked = listOf(1)),
                AskDrafts.Q("b", listOf("C", "D"), true, true, false, picked = listOf(0, 1), custom = "自己写", customOn = true)
            )
        )
        val v = panel.toView()
        assertEquals(listOf(1), v.picked[0])
        assertEquals(listOf(0, 1), v.picked[1])
        assertEquals("自己写", v.custom[1])
        assertTrue(v.customOn[1])
    }

    @Test
    fun answerDropCarriesTheQuestionsSoTheTextCanBeRebuilt() {
        val qs = listOf(q("先做哪一个"))
        val drop = AskDrop("nonce-3", qs, listOf("B 方案"))
        assertEquals("用户的选择：\n1. 先做哪一个 → B 方案\n", AskText.of(drop.questions, drop.answers))
    }

    @Test
    fun restoredPanelWithoutTicksStartsEveryPageBlank() {
        // A panel saved the moment the question was raised carries no ticks yet: the sheet must
        // open with every question blank rather than reusing whatever the previous one had
        val panel = AskDrafts.Panel(
            id = "nonce-4",
            questions = listOf(
                AskDrafts.Q("a", listOf("A", "B"), false, true, false),
                AskDrafts.Q("b", listOf("C"), true, false, true)
            )
        )
        val v = panel.toView()
        assertEquals(listOf(emptyList<Int>(), emptyList<Int>()), v.picked)
        assertEquals(listOf("", ""), v.custom)
        assertEquals(listOf(false, false), v.customOn)
        assertEquals(0, v.page)
    }

    private fun q(title: String, must: Boolean = false) =
        AskQuestion(title = title, options = listOf("A", "B"), multi = false, other = true, must = must)
}