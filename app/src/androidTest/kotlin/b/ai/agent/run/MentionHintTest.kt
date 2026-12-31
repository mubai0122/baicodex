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

// Instrumented tests for the @ pick hint injected into the request body.
package b.ai.agent.run

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.agent.run.aux.MentionCatalog
import b.ai.agent.run.aux.MentionRef
import b.ai.agent.run.aux.hasMention
import b.ai.agent.run.aux.mentionHint
import b.ai.agent.run.aux.mentionTokens
import b.ai.agent.run.aux.resolveMention

/**
 * Covers the resolution rules and the wording the model depends on.
 *
 * The catalog is built by hand here on purpose: these rules must hold for any combination of tools
 * and skills, not only for whatever the device happens to have installed.
 */
@RunWith(AndroidJUnit4::class)
class MentionHintTest {

    private val cat = MentionCatalog(
        tools = listOf("read_file", "flash_module", "tool_help"),
        toolLabels = mapOf("read_file" to "读取文件", "flash_module" to "刷模块"),
        skills = listOf("思维导图"),
        skillIds = mapOf("思维导图" to "mindmap"),
        mcp = listOf("mcp.github.create_issue")
    )

    @Test
    fun tokenScanSkipsPlainTextAndDeduplicates() {
        val toks = mentionTokens("@read_file 看看，然后 @read_file 再来一次，邮箱 a@b.c 不算")
        assertEquals(listOf("read_file"), toks)
    }

    @Test
    fun exactToolNameWinsOverLabel() {
        val r = resolveMention("read_file", cat)
        assertEquals(MentionRef.Kind.TOOL, r.kind)
        assertEquals("read_file", r.name)
        assertEquals("读取文件", r.label)
    }

    @Test
    fun labelResolvesToTheToolName() {
        val r = resolveMention("刷模块", cat)
        assertEquals(MentionRef.Kind.TOOL, r.kind)
        assertEquals("flash_module", r.name)
    }

    @Test
    fun skillResolvesByIdAndByName() {
        assertEquals("mindmap", resolveMention("思维导图", cat).name)
        assertEquals("mindmap", resolveMention("mindmap", cat).name)
        assertEquals(MentionRef.Kind.SKILL, resolveMention("mindmap", cat).kind)
    }

    @Test
    fun mcpFullNameResolvesLast() {
        val r = resolveMention("mcp.github.create_issue", cat)
        assertEquals(MentionRef.Kind.MCP, r.kind)
        assertEquals("mcp.github.create_issue", r.name)
    }

    @Test
    fun unknownTokenReportsNoneAndKeepsItsName() {
        val r = resolveMention("no_such_tool", cat)
        assertEquals(MentionRef.Kind.NONE, r.kind)
        assertEquals("", r.name)
        assertEquals("no_such_tool", r.token)
    }

    @Test
    fun hintTellsTheModelToQueryToolHelpBeforeCalling() {
        val hint = mentionHint("@flash_module 帮我刷一下", cat)
        assertTrue(hint.contains("flash_module"))
        // The whole point of the pick is that parameters are looked up, not guessed
        assertTrue(hint.contains("tool_help"))
    }

    @Test
    fun hintTellsTheModelToReadSkillBodyFirst() {
        val hint = mentionHint("@思维导图 画一个", cat)
        assertTrue(hint.contains("skill_read"))
        assertTrue(hint.contains("mindmap"))
    }

    @Test
    fun hintListsUnknownTokensAndForbidsInventingThem() {
        val hint = mentionHint("@flash_modul 拼错了", cat)
        assertTrue(hint.contains("@flash_modul"))
        // Must not silently drop it, and must not let the model fabricate a same named tool
        assertTrue(hint.contains("不要假设") || hint.contains("不要"))
    }

    @Test
    fun unknownAndKnownAreReportedSeparately() {
        val hint = mentionHint("@read_file 和 @nope_tool", cat)
        assertTrue(hint.contains("read_file"))
        assertTrue(hint.contains("@nope_tool"))
    }

    @Test
    fun hintIsEmptyWhenNothingIsMentioned() {
        assertEquals("", mentionHint("就是普通一句话，没有提及", cat))
        assertEquals("", mentionHint("", cat))
    }

    @Test
    fun hasMentionIgnoresTokensThatResolveToNothing() {
        assertTrue(hasMention("@read_file", cat))
        assertFalse(hasMention("@ghost", cat))
        assertFalse(hasMention("没有提及", cat))
    }

    @Test
    fun tokenIsCappedSoLongTextIsNotSwallowed() {
        // A token ends at whitespace; a long camel-case name must still be picked up whole
        val long = "a".repeat(40)
        assertEquals(listOf(long), mentionTokens("@$long "))
    }

    // A catalog carrying enabled search providers must resolve @tavily to the SEARCH kind
    @Test
    fun enabledSearchProviderResolvesToSearchKind() {
        val c = MentionCatalog(searches = listOf("tavily", "bing"), searchLabels = mapOf("tavily" to "Tavily"))
        val r = resolveMention("tavily", c)
        assertEquals(MentionRef.Kind.SEARCH, r.kind)
        assertEquals("tavily", r.name)
        assertEquals("Tavily", r.label)
        // Matching is case insensitive so the model may type @Tavily
        assertEquals(MentionRef.Kind.SEARCH, resolveMention("Tavily", c).kind)
    }

    // The hint must tell the model which web_search parameter carries the picked provider
    @Test
    fun hintPinsWebSearchToThePickedProvider() {
        val c = MentionCatalog(searches = listOf("tavily"), searchLabels = mapOf("tavily" to "Tavily"))
        val hint = mentionHint("@tavily 查一下 kotlin 文档", c)
        assertTrue(hint.contains("web_search"))
        assertTrue(hint.contains("provider"))
        assertTrue(hint.contains("tavily"))
        assertTrue(hint.contains("只查这一个"))
    }

    // A provider the user did not enable is not in the catalog, so it reports as unknown
    @Test
    fun disabledSearchProviderIsUnknown() {
        val c = MentionCatalog(searches = listOf("bing"))
        assertEquals(MentionRef.Kind.NONE, resolveMention("tavily", c).kind)
    }
} //mention hint tests