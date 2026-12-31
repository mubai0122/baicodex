/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-14 08:10:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

// Instrumented tests for the story fence dialect.
package b.ai.ui.widget.doc.story

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Covers the line kind detection plus the plain text form used by the copy button. */
@RunWith(AndroidJUnit4::class)
class StoryParseTest {

    @Test
    fun dialogueSplitsOnEitherColon() {
        assertEquals("A" to "你好", StoryParse.dialogue("A: 你好"))
        assertEquals("A" to "你好", StoryParse.dialogue("A：你好"))
    }

    @Test
    fun narrationWithColonIsNotDialogue() {
        // The colon is far inside the line, so the prefix is too long to be a speaker
        assertNull(StoryParse.dialogue("他沉默了很久，然后慢慢地说：你好"))
        // A speaker name never carries sentence punctuation
        assertNull(StoryParse.dialogue("等等，你先说：我听着"))
        // A short Han prefix without punctuation is a legitimate speaker name
        assertEquals("他说" to "你好", StoryParse.dialogue("他说：你好"))
    }

    @Test
    fun bracketedLineIsAStageDirection() {
        assertTrue(StoryParse.aside("（他推开门）"))
        assertTrue(StoryParse.aside("(door slams)"))
        assertTrue(StoryParse.aside("【灯灭】"))
        assertTrue(!StoryParse.aside("（没闭合"))
    }

    @Test
    fun parseClassifiesEveryLineKind() {
        val src = """
            # 第一幕
            小林：你来晚了。
            A: I know.
            （窗外的雨声）
            街灯忽明忽暗。
            ---
            ## 第二幕
            旁白一句话。
        """.trimIndent()
        val lines = StoryParse.parse(src)
        assertTrue(lines[0] is StoryLine.Scene)
        assertEquals(1, (lines[0] as StoryLine.Scene).level)
        assertEquals("第一幕", (lines[0] as StoryLine.Scene).title)
        assertTrue(lines[1] is StoryLine.Say)
        assertEquals("小林", (lines[1] as StoryLine.Say).who)
        assertTrue(lines[2] is StoryLine.Say)
        assertTrue(lines[3] is StoryLine.Aside)
        assertTrue(lines[4] is StoryLine.Narration)
        assertTrue(lines[5] is StoryLine.Break)
        assertTrue(lines[6] is StoryLine.Scene)
        assertEquals(2, (lines[6] as StoryLine.Scene).level)
    }

    @Test
    fun blankLinesAreDropped() {
        val lines = StoryParse.parse("A: hi\n\n\nB: yo")
        assertEquals(2, lines.size)
    }

    @Test
    fun plainTextKeepsSpeakersAndDropsMarkers() {
        val src = "# 第一幕\nA: hi\n---\n（雨声）\n他在门口站住。"
        val plain = StoryParse.plain(StoryParse.parse(src))
        // A scene break collapses into one blank line, which is what a novel draft wants
        assertEquals("第一幕\nA：hi\n\n（雨声）\n他在门口站住。", plain)
    }

    @Test
    fun emptySourceProducesNothing() {
        assertTrue(StoryParse.parse("").isEmpty())
        assertEquals("", StoryParse.plain(emptyList()))
    }
}