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
 * File: SearchArgsTest.kt
 * Purpose: Pins the normalisation of the optional search arguments, which are the exact shapes
 * the Tavily API documents: bare domain arrays, the four time range buckets and a 1..20 cap.
 */

package b.ai.net.search

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.net.search.agg.SearchArgs

@RunWith(AndroidJUnit4::class)
class SearchArgsTest {

    // Commas, spaces and full urls all collapse into bare hosts, one per entry
    @Test
    fun domainsAreCleanedIntoBareHosts() {
        assertEquals(
            listOf("github.com", "docs.python.org", "arxiv.org"),
            SearchArgs.domains("GitHub.com, https://www.docs.python.org/3/ ; arxiv.org?x=1")
        )
    }

    // The same host written twice must land once, otherwise Tavily weights it doubly
    @Test
    fun duplicatedDomainsCollapse() {
        assertEquals(listOf("zhihu.com"), SearchArgs.domains("zhihu.com, ZHIHU.com, http://zhihu.com"))
    }

    // Blank or punctuation only input must yield nothing rather than an empty entry
    @Test
    fun blankInputYieldsNoDomains() {
        assertTrue(SearchArgs.domains("").isEmpty())
        assertTrue(SearchArgs.domains(" , ; ").isEmpty())
    }

    // The list is capped so one hallucinated column of domains cannot blow up the request
    @Test
    fun domainListIsCapped() {
        val many = (1..40).joinToString(",") { "host$it.com" }
        assertEquals(20, SearchArgs.domains(many).size)
    }

    // Only the four documented buckets survive, anything else is dropped
    @Test
    fun onlyValidTimeRangesSurvive() {
        assertEquals("day", SearchArgs.timeRange("Day"))
        assertEquals("week", SearchArgs.timeRange(" week "))
        assertEquals("month", SearchArgs.timeRange("month"))
        assertEquals("year", SearchArgs.timeRange("year"))
        assertEquals("", SearchArgs.timeRange("decade"))
        assertEquals("", SearchArgs.timeRange(""))
    }

    // Result count follows the provider range 1..20
    @Test
    fun resultCountIsClampedToOneThroughTwenty() {
        assertEquals(1, SearchArgs.resultCount(0))
        assertEquals(20, SearchArgs.resultCount(99))
        assertEquals(7, SearchArgs.resultCount(7))
    }
} //search argument normalisation tests