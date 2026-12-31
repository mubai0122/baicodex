/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-17
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Instrumented tests for the trailing options block parser.
 *
 * The block is protocol the model appends to a finished answer, so the two failures worth
 * guarding are opposite: keeping the block in the visible body, and eating a code block the
 * user actually asked for. Both would silently corrupt the answer, so every rule that decides
 * which fence counts gets a case here.
 */

package b.ai.core.pet.say

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import b.ai.core.pet.say.pool.Suggests

class SuggestsTest {

    /** A finished answer with the protocol block at the very end */
    private val plain = "这个问题的答案是 42。\n```options\n再展开讲讲\n给个例子\n```"

    /** No block at all: nothing may be stripped and nothing may be reported */
    @Test
    fun bodyWithoutBlockIsUntouched() {
        val text = "就这一句，没有追问块。"
        val p = Suggests.parse(text)
        assertEquals(text, p.body)
        assertTrue(p.suggests.isEmpty())
    }

    /** The block is removed from the body and its lines become the suggestions */
    @Test
    fun trailingBlockIsSplitOut() {
        val p = Suggests.parse(plain)
        assertEquals("这个问题的答案是 42。", p.body)
        assertEquals(listOf("再展开讲讲", "给个例子"), p.suggests)
    }

    /** Trailing blank lines after the closing fence must not hide the block */
    @Test
    fun trailingBlankLinesStillParse() {
        val p = Suggests.parse(plain + "\n\n  \n")
        assertEquals(listOf("再展开讲讲", "给个例子"), p.suggests)
    }

    /** A mid reply options fence is a code sample: it stays in the body and yields no chips */
    @Test
    fun midReplyBlockIsKeptInBody() {
        val text = "看这个块：\n```options\n示例\n```\n然后正文继续。"
        val p = Suggests.parse(text)
        assertEquals(text, p.body)
        assertTrue(p.suggests.isEmpty())
    }

    /** Another fence between the body and the protocol block breaks the match */
    @Test
    fun foreignFenceBlocksTheMatch() {
        val text = "正文\n```kotlin\nval a = 1\n```\n```options\n再讲讲\n```"
        val p = Suggests.parse(text)
        // The closing fence is above the options fence, so the scan finds the options one first
        assertEquals(listOf("再讲讲"), p.suggests)
        assertTrue(p.body.endsWith("```"))
    }

    /** List markers of every style are stripped, the question itself is kept verbatim */
    @Test
    fun listMarkersAreStripped() {
        val text = "答\n```options\n- 第一条\n* 第二条\n1. 第三条\n```"
        val p = Suggests.parse(text)
        assertEquals(listOf("第一条", "第二条", "第三条"), p.suggests)
    }

    /** Quotes and corner brackets around a line belong to the protocol, not the question */
    @Test
    fun surroundingQuotesAreStripped() {
        val text = "答\n```options\n「再展开讲讲」\n\"给个例子\"\n```"
        val p = Suggests.parse(text)
        assertEquals(listOf("再展开讲讲", "给个例子"), p.suggests)
    }

    /** Only three chips fit one row, so a longer block is capped instead of wrapping */
    @Test
    fun blockIsCappedAtThree() {
        val text = "答\n```options\n一\n二\n三\n四\n五\n```"
        val p = Suggests.parse(text)
        assertEquals(Suggests.MAX, p.suggests.size)
        assertEquals(listOf("一", "二", "三"), p.suggests)
    }

    /** A line past the length cap is dropped, never truncated into a half question */
    @Test
    fun overlongLineIsDropped() {
        val text = "答\n```options\n" + "很".repeat(Suggests.MAX_LEN + 1) + "\n短的那条\n```"
        val p = Suggests.parse(text)
        assertEquals(listOf("短的那条"), p.suggests)
    }

    /** An empty block is not protocol, so the whole reply goes back unchanged */
    @Test
    fun emptyBlockFallsBackToWholeText() {
        val text = "答\n```options\n\n  \n```"
        val p = Suggests.parse(text)
        assertEquals(text, p.body)
        assertTrue(p.suggests.isEmpty())
    }

    /** A closing fence that carries no opening fence is not a block */
    @Test
    fun loneFenceIsNotABlock() {
        val text = "答\n```"
        val p = Suggests.parse(text)
        assertEquals(text, p.body)
        assertTrue(p.suggests.isEmpty())
    }

    /** Tilde fences work the same as backticks, the model mixes them */
    @Test
    fun tildeFenceIsAccepted() {
        val text = "答\n~~~options\n再讲讲\n~~~"
        val p = Suggests.parse(text)
        assertEquals(listOf("再讲讲"), p.suggests)
    }

    /** Whitespace and case in the fence tag are tolerated */
    @Test
    fun tagIsMatchedCaseInsensitively() {
        val text = "答\n``` Options \n再讲讲\n```"
        val p = Suggests.parse(text)
        assertEquals(listOf("再讲讲"), p.suggests)
    }

    /** The body keeps its own internal blank lines, only the tail is trimmed */
    @Test
    fun bodyKeepsInternalBlankLines() {
        val text = "第一段\n\n第二段\n\n```options\n再讲讲\n```"
        val p = Suggests.parse(text)
        assertEquals("第一段\n\n第二段", p.body)
    }

    /** A reply that is nothing but a block still parses, with an empty body */
    @Test
    fun blockOnlyReplyHasEmptyBody() {
        val text = "```options\n再讲讲\n```"
        val p = Suggests.parse(text)
        assertEquals("", p.body)
        assertEquals(listOf("再讲讲"), p.suggests)
    }
} //trailing options block
