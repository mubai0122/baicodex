/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-13 22:45:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

// Instrumented tests for the edit target that rides along with a session draft.
package b.ai.core.cfg.io

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/** Covers draft persistence of the message id being rewritten by "edit and resend". */
@RunWith(AndroidJUnit4::class)
class DraftsEditTest {
    private lateinit var root: File

    @Before
    fun setUp() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        root = File(ctx.cacheDir, "drafts-test").apply { deleteRecursively(); mkdirs() }
        // Point the draft store at a scratch directory so real user drafts stay untouched
        Paths.baseOverride = root
        Drafts.clear(SID)
    }

    @After
    fun tearDown() {
        Drafts.clear(SID)
        Paths.baseOverride = null
        root.deleteRecursively()
    }

    @Test
    fun editIdSurvivesASaveAndLoadRoundTrip() {
        Drafts.save(SID, "重写这条", editId = 42L)
        val d = Drafts.load(SID)
        assertEquals("重写这条", d.text)
        assertEquals(42L, d.editId)
    }

    @Test
    fun plainDraftCarriesNoEditTarget() {
        Drafts.save(SID, "普通草稿")
        assertEquals(0L, Drafts.load(SID).editId)
    }

    @Test
    fun switchingTheSwitchOffDropsTheStoredEditTarget() {
        val before = b.ai.core.cfg.app.Cfg.draftKeepEdit
        try {
            Drafts.save(SID, "重写这条", editId = 7L)
            // Turning it off must also hide a target that is already on disk
            b.ai.core.cfg.app.Cfg.draftKeepEdit = false
            assertEquals(0L, Drafts.load(SID).editId)
        } finally {
            b.ai.core.cfg.app.Cfg.draftKeepEdit = before
        }
    }

    @Test
    fun editOnlyDraftIsNotTreatedAsEmpty() {
        // The message id alone is still a draft, it must not be pruned as blank
        Drafts.save(SID, "", editId = 11L)
        val d = Drafts.load(SID)
        assertEquals(11L, d.editId)
        assertTrue(File(root, "drafts/$SID.prkcovs").isFile)
    }

    private companion object {
        const val SID = "drafts-edit-test"
    }
}