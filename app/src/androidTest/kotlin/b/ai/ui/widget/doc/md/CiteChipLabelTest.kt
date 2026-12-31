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
 * File: CiteChipLabelTest.kt
 * Purpose: Pins the citation chip label: the reader recognizes a page by its title, not by its
 * host, but a title can be a whole sentence and must be shortened so it never fills a line.
 */

package b.ai.ui.widget.doc.md

import androidx.test.ext.junit.runners.AndroidJUnit4
import b.ai.net.search.agg.SearchHit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CiteChipLabelTest {

    private fun hit(title: String, url: String = "https://www.example.com/page") =
        SearchHit(title = title, url = url, snippet = "", source = "Tavily")

    // The label shows the page title, never the bare host
    @Test
    fun labelUsesThePageTitle() {
        val label = citeLabel(3, hit("Kotlin 官方文档"))
        assertEquals("3 Kotlin 官方文档", label)
        assertFalse(label.contains("example.com"))
    }

    // A long title is cut and marked with an ellipsis so one chip cannot fill a line
    @Test
    fun longTitleIsTruncated() {
        val long = "这是一个非常非常长的网页标题".repeat(6)
        val label = citeLabel(1, hit(long))
        assertTrue(label.endsWith("…"))
        assertTrue(label.length <= 20)
    }

    // A hit without a title falls back to the host so the chip is still readable
    @Test
    fun blankTitleFallsBackToHost() {
        val label = citeLabel(2, hit("  "))
        assertEquals("2 example.com", label)
    }

    // A blank title and a non-url hit fall back to the provider name
    @Test
    fun nonUrlHitFallsBackToSource() {
        val label = citeLabel(4, SearchHit("", "", "", "Bing"))
        assertEquals("4 Bing", label)
    }
} //引用角标文案