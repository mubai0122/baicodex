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
 * Instrumented tests for the four sentence split modes.
 *
 * The guarded mode exists because the old engine cut straight through code fences, so a single
 * code block arrived as three broken bubbles. These cases pin down the protection rules, the
 * lossless atom walk and the mode dispatch that the settings picker drives.
 */

package b.ai.core.pet.say

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import b.ai.core.pet.say.pool.Waifu

class WaifuSplitTest {

    /** A reply body worth splitting; every sentence is short enough to stay one fragment */
    private val plain = "今天天气不错。我们出去走走吧。顺便买个西瓜。"

    /** Fenced code with a short line inside, long enough that the realistic engine would cut it */
    private val fenced = "先看代码：\n```kotlin\nval a = 1\nval b = 2\nval c = 3\n```\n以上就这些了。"

    /** A two column table followed by prose */
    private val tabled = "看下表：\n| 名称 | 数量 |\n| --- | --- |\n| 苹果 | 3 |\n| 香蕉 | 5 |\n就是这样。"

    /** A display math block in the bracket form */
    private val mathBlock = "公式如下：\n\\[\na = b + c\n\\]\n推导完成。"

    @Test
    fun noSplitKeepsWholeReply() {
        val out = Waifu.splitBy(0, plain)
        assertEquals(1, out.size)
        assertEquals(plain, out[0])
    }

    @Test
    fun legacyModeBreaksAtSentences() {
        val out = Waifu.splitBy(1, plain)
        assertEquals(listOf("今天天气不错。", "我们出去走走吧。", "顺便买个西瓜。"), out)
    }

    @Test
    fun realisticModeAlsoBreaksAtCommas() {
        // Long enough to pass the 26 char cap, so the comma pass has to kick in
        val text = "这一句话确实有点太长了，所以要在这里断开一次，然后再接着继续往下说下去。"
        val out = Waifu.splitBy(2, text)
        assertTrue("comma pass must produce more than one fragment", out.size >= 2)
        assertTrue(out.all { it.length <= 26 })
    }

    @Test
    fun guardedModeSplitsProseLikeRealistic() {
        assertEquals(Waifu.splitReal(plain), Waifu.splitSafe(plain))
    }

    @Test
    fun fencedBlockStaysOneFragment() {
        val out = Waifu.splitSafe(fenced)
        val block = out.singleOrNull { it.contains("```") }
        assertTrue("code fence must survive as exactly one fragment", block != null)
        assertTrue(block!!.contains("val a = 1"))
        assertTrue(block.contains("val c = 3"))
    }

    @Test
    fun tableBlockStaysOneFragment() {
        val out = Waifu.splitSafe(tabled)
        val block = out.singleOrNull { it.contains("| 苹果 |") }
        assertTrue("table must survive as exactly one fragment", block != null)
        assertTrue(block!!.contains("| 香蕉 | 5 |"))
    }

    @Test
    fun mathBlockStaysOneFragment() {
        val out = Waifu.splitSafe(mathBlock)
        val block = out.singleOrNull { it.contains("a = b + c") }
        assertTrue("display math must survive as exactly one fragment", block != null)
        assertTrue(block!!.contains("\\["))
        assertTrue(block.contains("\\]"))
    }

    @Test
    fun unterminatedFenceIsStillProtected() {
        // A streaming reply reaches the splitter with the closing fence not written yet
        val partial = "看代码：\n```kotlin\nval a = 1\nval b = 2"
        val out = Waifu.splitSafe(partial)
        val block = out.singleOrNull { it.contains("val a = 1") }
        assertTrue("an open fence must not be cut", block != null)
        assertTrue(block!!.contains("val b = 2"))
    }

    @Test
    fun singleLineDollarMathIsBalanced() {
        // Two delimiters on one line must not leave the block open for the rest of the reply
        val text = "答案是 \$\$x + y\$\$ 。后面还有一句。还有第二句。"
        val atoms = Waifu.atoms(text)
        assertFalse(atoms.any { it.kind == Waifu.Atom.Kind.MATH && it.text.length > 40 })
    }

    @Test
    fun tildeFenceIsRecognised() {
        val text = "看：\n~~~\na\nb\n~~~\n结束。"
        val atoms = Waifu.atoms(text)
        assertTrue(atoms.any { it.kind == Waifu.Atom.Kind.FENCE })
    }

    @Test
    fun atomsReassembleOriginalText() {
        val text = "开场。\n```\ncode\n```\n中间。\n| a | b |\n| --- | --- |\n收尾。"
        assertEquals(text, Waifu.atoms(text).joinToString("") { it.text })
    }

    @Test
    fun plainTextYieldsSingleProseAtom() {
        val atoms = Waifu.atoms(plain)
        assertEquals(1, atoms.size)
        assertEquals(Waifu.Atom.Kind.PROSE, atoms[0].kind)
        assertEquals(plain, atoms[0].text)
    }

    @Test
    fun guardedModeNeverEmitsEmptyFragment() {
        val out = Waifu.splitSafe("```\n\n```")
        assertTrue(out.all { it.isNotBlank() })
    }

    @Test
    fun blankInputStillReturnsOneFragment() {
        assertEquals(1, Waifu.splitBy(3, "   ").size)
    }

    @Test
    fun gapIsClampedBetween150And5000() {
        assertEquals(150L, Waifu.gapMs("a"))
        assertEquals(5000L, Waifu.gapMs("x".repeat(400)))
    }
}