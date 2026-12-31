/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-31 00:00:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */
/**
 * Pins the leading block order of the system prompt.
 *
 * The base identity has to stay ahead of both the extra prompt and the persona card, while the
 * two trailing blocks keep following the stored order preference.
 */
package b.ai.agent.run
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import b.ai.agent.run.prompt.promptHead
class PromptHeadTest {
    private val id = "identity block"
    private val card = "persona card"
    private val extra = "extra prompt"
    @Test
    fun identityAlwaysLeads() {
        val out = promptHead(id, card, extra, 0)
        assertTrue("identity must come first", out.startsWith(id))
    }
    @Test
    fun orderZeroPutsTheCardBeforeTheExtraPrompt() {
        val out = promptHead(id, card, extra, 0)
        assertTrue(out.indexOf(id) < out.indexOf(card))
        assertTrue(out.indexOf(card) < out.indexOf(extra))
    }
    @Test
    fun orderOnePutsTheExtraPromptBeforeTheCard() {
        val out = promptHead(id, card, extra, 1)
        assertTrue(out.indexOf(id) < out.indexOf(extra))
        assertTrue(out.indexOf(extra) < out.indexOf(card))
    }
    @Test
    fun blankIdentityLeavesNoLeadingGap() {
        val out = promptHead("   ", card, extra, 0)
        assertTrue("output must start with the card", out.startsWith(card))
        assertEquals(false, out.startsWith("\n"))
    }
    @Test
    fun blankPersonaAndExtraKeepOnlyTheIdentity() {
        assertEquals("$id\n\n", promptHead(id, "", "", 0))
    }
    @Test
    fun allBlankYieldsAnEmptyString() {
        assertEquals("", promptHead("", "", "", 0))
    }
    @Test
    fun blocksAreSeparatedByOneBlankLine() {
        assertTrue(promptHead(id, card, extra, 0).contains("$id\n\n$card"))
    }
    @Test
    fun tableCarriesTheIdentityKey() {
        // The identity block lives in the generated tables, a missing key would blank the head
        assertTrue("identity.base missing from the zh table", PROMPT_ZH["identity.base"].orEmpty().isNotBlank())
        assertTrue("identity.base missing from the en table", PROMPT_EN["identity.base"].orEmpty().isNotBlank())
        val text = PROMPT_EN["identity.base"].orEmpty()
        assertTrue("identity must name the app", text.contains("Baicodex"))
        assertTrue("identity must name the platform", text.contains("Android"))
    }
}