/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-30
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Instrumented tests for the render engine tier entry inside the settings.
 *
 * The tier picker is a section at the bottom of the rendering and layout page instead of a page
 * of its own, so it has no navigation entry of its own any more while every one of its strings
 * still has to land in that page's generated search index. Picking a tier is saved silently,
 * which means the saved hint must stay out of that index.
 */

package b.ai.ui.screen.settings.core

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import b.ai.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.ui.screen.settings.core.se.SeSearch

@RunWith(AndroidJUnit4::class)
class SeEngineEntryTest {
    private lateinit var ctx: Context

    @Before
    fun setUp() {
        ctx = InstrumentationRegistry.getInstrumentation().targetContext
    }

    // The tier picker lost its own page, it is a section of the rendering and layout page now
    @Test
    fun engineTierHasNoSettingsPageOfItsOwn() {
        assertTrue(SePages.none { it.id == "ui_m3dr" })
        assertNull(sePage("ui_m3dr"))
    }

    // Every string of the tier section must be indexed under the rendering and layout page
    @Test
    fun engineTierStringsAreIndexedOnTheRenderingPage() {
        val res = SeTextByPage["ui_md"].orEmpty()
        assertTrue(R.string.m3dr_engine in res)
        assertTrue(R.string.m3dr_engine_d in res)
        assertTrue(R.string.m3dr_nowebview in res)
        assertTrue(R.string.m3dr_webview_d in res)
        assertTrue(R.string.m3dr_vulkan in res)
        assertTrue(R.string.m3dr_vulkan_d in res)
    }

    // The agsl tier was dropped from the registry, so its two strings must be gone as well
    @Test
    fun removedAgsltTierHasNoStringsLeft() {
        assertEquals(0, ctx.resources.getIdentifier("m3dr_agsl", "string", ctx.packageName))
        assertEquals(0, ctx.resources.getIdentifier("m3dr_agsl_d", "string", ctx.packageName))
    }

    // A query for the model formats must reach the rendering and layout page
    @Test
    fun searchByModelFormatReachesTheRenderingPage() {
        val hits = SeSearch.search(ctx, "glb")
        assertTrue("expected a ui_md hit for glb", hits.any { it.pageId == "ui_md" })
    }

    // A query for one tier label must reach the rendering and layout page as well
    @Test
    fun searchByTierLabelReachesTheRenderingPage() {
        val hits = SeSearch.search(ctx, "Vulkan")
        assertTrue("expected a ui_md hit for Vulkan", hits.any { it.pageId == "ui_md" })
    }

    // A pick is saved silently, so the saved hint must not be indexed on that page
    @Test
    fun savedHintIsNotIndexedOnTheRenderingPage() {
        assertFalse(R.string.glb_conf_saved in SeTextByPage["ui_md"].orEmpty())
    }

    // The rendering page keeps its own markdown strings next to the new tier section
    @Test
    fun renderingPageStillOwnsItsMarkdownStrings() {
        val res = SeTextByPage["ui_md"].orEmpty()
        assertTrue(R.string.md_md_blocks in res)
        assertTrue(R.string.tx_5a3701e9 in res)
    }
}