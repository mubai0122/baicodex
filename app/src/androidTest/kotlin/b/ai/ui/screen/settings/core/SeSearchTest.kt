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

package b.ai.ui.screen.settings.core

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.ui.screen.settings.core.se.SeSearch

/**
 * Regression tests for the settings search.
 *
 * These pin the two rules that kept settings unfindable: a query may hold several keywords
 * which must all land in the same entry, and a long description is searchable text instead of
 * being filtered out by a short label rule. The index coverage check keeps the generator from
 * silently dropping the pages that hang off objects, dialogs or helper composables.
 */
@RunWith(AndroidJUnit4::class)
class SeSearchTest {

    private lateinit var ctx: Context

    @Before
    fun setUp() {
        ctx = InstrumentationRegistry.getInstrumentation().targetContext
    }

    // The session launch setting added last round must be findable by its own title
    @Test
    fun launchSettingIsFoundByTitle() {
        val hits = SeSearch.search(ctx, "启动时打开")
        assertTrue("expected a hit for the launch setting", hits.any { it.label == "启动时打开" })
    }

    // Two keywords separated by a space must both match the same entry
    @Test
    fun spacedKeywordsMatchTheSameEntry() {
        val hits = SeSearch.search(ctx, "会话 启动")
        assertTrue("spaced keywords must still hit", hits.isNotEmpty())
        assertTrue(hits.any { it.pageId == "chat_session" })
    }

    // A keyword pair that only appears inside a sentence long description must still match
    @Test
    fun longDescriptionIsSearchable() {
        val hits = SeSearch.search(ctx, "记住 会话")
        assertTrue("a 40+ char description must stay searchable", hits.isNotEmpty())
    }

    // Pinyin typed on a latin keyboard must reach the same entry
    @Test
    fun pinyinQueryMatchesChineseLabel() {
        val hits = SeSearch.search(ctx, "qidong")
        assertTrue("pinyin should hit the launch entry", hits.any { it.label.contains("启动") })
    }

    // Pinyin initials work for two or more characters
    @Test
    fun pinyinInitialsMatchChineseLabel() {
        val hits = SeSearch.search(ctx, "qdsdk")
        assertTrue("initials should hit the launch entry", hits.any { it.label.contains("启动") })
    }

    // A page that had no entry at all before must now surface its section strings
    @Test
    fun subAgentPageStringsAreIndexed() {
        val hits = SeSearch.search(ctx, "只读")
        assertTrue("sub agent strings must be searchable", hits.any { it.pageId == "model_subagent" })
    }

    // Every settings page registered in the navigation table must have generated text
    @Test
    fun everySettingsPageHasIndexedText() {
        val missing = SePages.filter { it.id !in SeTextByPage }.map { it.id }
        assertTrue("pages missing from the generated index: $missing", missing.isEmpty())
    }

    // The index must not contain format templates that can never be displayed as a hit
    @Test
    fun formatTemplatesAreNotIndexed() {
        val template = Regex("""%\d*\$?[sdfxXo]""")
        val leaked = SeTextByPage.values.flatten()
            .map { ctx.getString(it) }
            .filter { template.containsMatchIn(it) }
        assertFalse("format templates leaked into the index: $leaked", leaked.isNotEmpty())
    }

    // A query that shares no keyword with any entry must return nothing
    @Test
    fun nonsenseQueryReturnsNoHits() {
        assertTrue(SeSearch.search(ctx, "zzzzqqq").isEmpty())
    }

    // Run together Han keywords without a space must fall back to two char chunks
    @Test
    fun runTogetherHanKeywordsStillMatch() {
        val hits = SeSearch.search(ctx, "默认会话")
        assertTrue("run together keywords must still hit", hits.isNotEmpty())
    }

    // A page entry keeps both its resource subtitle and its raw keyword hint searchable
    @Test
    fun pageEntryResourceHintAndRawHintAreBothUsed() {
        val hits = SeSearch.search(ctx, "MCP 添加")
        assertTrue("raw page hints must stay searchable", hits.any { it.pageId == "ext_link" })
    }

    // Keywords that only live in the hand written page hints must reach the page
    @Test
    fun pageHintsCoverTheLaunchSetting() {
        val hits = SeSearch.search(ctx, "会话 启动")
        assertTrue(hits.any { it.pageId == "chat_session" })
    }
}