/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-25
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Search coverage of the archive password setting.
 *
 * The archive switch lives on the session page, so both its keywords and the generated text
 * index must point at chat_session, and the moved privacy page must stay indexed.
 */

package b.ai.ui.screen.settings.core

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.ui.screen.settings.core.se.SeSearch

@RunWith(AndroidJUnit4::class)
class SeArchSearchTest {

    private lateinit var ctx: Context

    @Before
    fun setUp() {
        ctx = InstrumentationRegistry.getInstrumentation().targetContext
    }

    // The archive password entry must be findable by its own Chinese keywords
    @Test
    fun archivePasswordSettingIsFound() {
        val hits = SeSearch.search(ctx, "归档密码")
        assertTrue("expected a hit for 归档密码", hits.any { it.pageId == "chat_session" })
    }

    // The English keyword of the same entry must reach the same page
    @Test
    fun archivePasswordEnglishKeywordMatches() {
        val hits = SeSearch.search(ctx, "archive")
        assertTrue("archive should hit chat_session", hits.any { it.pageId == "chat_session" })
    }

    // The removed privacy page must not leave a stale index bucket behind
    @Test
    fun removedPrivacyPageHasNoIndexBucket() {
        assertTrue("chat_priv must be gone from the index", SeTextByPage["chat_priv"] == null)
    }

    // The flattened privacy strings must land in the index of the session page
    @Test
    fun privacyStringsLandInSessionIndex() {
        val names = SeTextByPage["chat_session"].orEmpty().map { ctx.getString(it) }
        assertTrue("privacy title must be indexed on chat_session", names.any { it.contains("隐私") })
    }

    // The archive switch strings must land in the generated index of the session page
    @Test
    fun archiveStringsLandInSessionIndex() {
        val names = SeTextByPage["chat_session"].orEmpty().map { ctx.getString(it) }
        assertTrue("archive switch text must be indexed", names.any { it.contains("归档") })
    }
}