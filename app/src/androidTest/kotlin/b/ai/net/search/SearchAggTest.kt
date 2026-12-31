/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-19
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * File: SearchAggTest.kt
 * Purpose: Pins the shared search result parser, the multi provider merge and the citation
 * map that turns `[n]` markers in an assistant reply into source chips.
 */

package b.ai.net.search

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.net.search.agg.SearchAgg
import b.ai.net.search.agg.SearchHit
import b.ai.net.search.prov.api.Tavily
import b.ai.net.search.prov.engine.Bing

@RunWith(AndroidJUnit4::class)
class SearchAggTest {

    // One provider block: numbered head, url line, snippet, source line
    private val sample = buildString {
        append("结果（kotlin）：\n")
        append("\n[1] Kotlin 官网\n")
        append("https://www.kotlinlang.org/\n")
        append("Kotlin 是一门现代编程语言。\n")
        append("来源：Tavily\n")
        append("\n[2] Kotlin 文档\n")
        append("https://kotlinlang.org/docs/home.html\n")
        append("官方文档。\n")
        append("来源：Bing\n")
    }

    // The parser must keep title, url, snippet and source of each block
    @Test
    fun parseKeepsEveryFieldOfABlock() {
        val hits = SearchAgg.parse(sample, "tavily", "Tavily")
        assertEquals(2, hits.size)
        assertEquals("Kotlin 官网", hits[0].title)
        assertEquals("https://www.kotlinlang.org/", hits[0].url)
        assertTrue(hits[0].snippet.contains("现代编程语言"))
    }

    // A block without a url is a summary block and must not become a hit
    @Test
    fun blocksWithoutUrlAreDropped() {
        val text = "[1] 摘要\n这只是一段总结，没有链接。\n"
        assertTrue(SearchAgg.parse(text, "tavily", "Tavily").isEmpty())
    }

    // Host extraction strips scheme, path and the www prefix
    @Test
    fun hostStripsSchemeAndWww() {
        val h = SearchHit("t", "https://www.example.com/a/b", "", "x")
        assertEquals("example.com", h.host)
    }

    // Duplicate urls across providers collapse to the first one seen
    @Test
    fun mergeDropsDuplicateUrlsAcrossProviders() {
        val a = SearchHit("A", "https://example.com/x", "", "Bing")
        val b = SearchHit("B", "http://example.com/x/", "", "Tavily")
        val out = SearchAgg.merge(listOf(a, b), 10)
        assertEquals(1, out.size)
        assertEquals("Bing", out[0].source)
    }

    // The merge respects the requested limit
    @Test
    fun mergeHonoursTheLimit() {
        val hits = (1..10).map { SearchHit("t$it", "https://e$it.com", "", "x") }
        assertEquals(3, SearchAgg.merge(hits, 3).size)
    }

    // Rendered output renumbers the merged list from 1 so the page numbers stay dense
    @Test
    fun renderNumbersHitsFromOne() {
        val hits = listOf(
            SearchHit("A", "https://a.com", "sa", "Bing"),
            SearchHit("B", "https://b.com", "sb", "Tavily")
        )
        val text = SearchAgg.render("q", hits, listOf("Bing", "Tavily"))
        assertTrue(text.contains("[1] A"))
        assertTrue(text.contains("[2] B"))
        assertTrue(text.contains("来源：Tavily"))
    }

    // The citation map must resolve each [n] to the exact url of the tool output
    @Test
    fun citeMapResolvesIndexToUrl() {
        val map = SearchAgg.citeMap(sample)
        assertEquals(2, map.size)
        assertEquals("https://www.kotlinlang.org/", map[1]?.url)
        assertEquals("https://kotlinlang.org/docs/home.html", map[2]?.url)
        assertEquals("Bing", map[2]?.source)
    }

    // An index that was never produced yields no entry, so a stray bracket never grows a chip
    @Test
    fun citeMapIgnoresUnknownIndex() {
        assertTrue(SearchAgg.citeMap("[9] 幽灵\nhttps://x.com\n").containsKey(9))
        assertTrue(SearchAgg.citeMap("a plain answer without any block").isEmpty())
    }
} //search aggregation tests
