/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-20
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * File: RoundCitesTest.kt
 * Purpose: Pins the rule that a reply only draws citation chips from the search output of its
 * own round. A reply that never searched must stay plain text, and a search from an earlier
 * round must never leak its numbering into a later answer.
 */

package b.ai.net.search

import androidx.test.ext.junit.runners.AndroidJUnit4
import b.ai.agent.tool.Tools
import b.ai.core.model.chat.ChatMsg
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.net.search.agg.roundCites
import b.ai.net.search.prov.api.Tavily
import b.ai.net.search.prov.engine.Bing

@RunWith(AndroidJUnit4::class)
class RoundCitesTest {

    // One web_search tool output carrying two numbered hits
    private val hits = buildString {
        append("[1] Kotlin 官网\n")
        append("https://www.kotlinlang.org/\n")
        append("现代编程语言。\n")
        append("来源：Tavily\n")
        append("\n[2] Kotlin 文档\n")
        append("https://kotlinlang.org/docs/home.html\n")
        append("官方文档。\n")
        append("来源：Bing\n")
    }

    private fun user(id: Long) = ChatMsg(id = id, role = "user", content = "问点东西")

    private fun tool(id: Long, name: String = Tools.WEB_SEARCH, body: String = hits) =
        ChatMsg(id = id, role = "tool", content = body, toolName = name)

    private fun ai(id: Long, body: String = "回答 [1] 和 [2]") =
        ChatMsg(id = id, role = "assistant", content = body)

    // The round that ran the search feeds its own reply
    @Test
    fun replyOfTheSearchingRoundGetsItsCites() {
        val list = listOf(user(1), tool(2), ai(3))
        val map = roundCites(list, 3)
        assertEquals(setOf(1, 2), map.keys)
        assertEquals("Kotlin 官网", map[1]?.title)
    }

    // A reply whose round ran no search must render nothing, even if a search happened earlier
    @Test
    fun searchFromAnEarlierRoundDoesNotLeak() {
        val list = listOf(user(1), tool(2), ai(3), user(4), ai(5))
        assertTrue(roundCites(list, 5).isEmpty())
    }

    // Walking back stops at the user message that opened the round, never further
    @Test
    fun walkStopsAtTheRoundOpeningUserMessage() {
        val list = listOf(user(1), tool(2), ai(3), user(4), tool(5), ai(6))
        val map = roundCites(list, 6)
        assertEquals(2, map.size)
        // Same numbering from an earlier round must not overwrite the later one
        assertEquals("Kotlin 官网", map[1]?.title)
    }

    // Every search of the round is merged; a hit is shared across the steps of that round
    @Test
    fun allSearchesOfTheRoundMergeTogether() {
        val list = listOf(user(1), tool(2), ai(3), tool(4), ai(5))
        val map = roundCites(list, 5)
        assertEquals(setOf(1, 2), map.keys)
    }

    // Tool outputs of other tools never feed citation chips
    @Test
    fun otherToolsAreIgnored() {
        val list = listOf(user(1), tool(2, name = "read_file"), ai(3))
        assertTrue(roundCites(list, 3).isEmpty())
    }

    // An unknown message id resolves to nothing instead of throwing
    @Test
    fun unknownMessageGivesEmptyMap() {
        val list = listOf(user(1), tool(2), ai(3))
        assertTrue(roundCites(list, 999).isEmpty())
    }

    // A tool output with no parsable hit gives no chips
    @Test
    fun unparsableSearchOutputGivesNoChip() {
        val list = listOf(user(1), tool(2, body = "搜索失败：网络超时"), ai(3))
        assertTrue(roundCites(list, 3).isEmpty())
    }
} //搜索引用只认本轮
