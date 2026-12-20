/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-16 06:40:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

// Instrumented tests for the persisted ask_user panel that survives a process death.
package b.ai.core.cfg.io

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import b.ai.core.cfg.app.Cfg
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/** Covers panel round trip, tick restoration, expiry, switch handling and per session isolation. */
@RunWith(AndroidJUnit4::class)
class AskDraftTest {
    private lateinit var root: File

    @Before
    fun setUp() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        root = File(ctx.cacheDir, "ask-draft-test").apply { deleteRecursively(); mkdirs() }
        // Point the store at a scratch directory so real user panels stay untouched
        Paths.baseOverride = root
        AskDrafts.clear(SID)
        AskDrafts.clear(OTHER)
    }

    @After
    fun tearDown() {
        AskDrafts.clear(SID)
        AskDrafts.clear(OTHER)
        Paths.baseOverride = null
        root.deleteRecursively()
    }

    @Test
    fun panelSurvivesARoundTripWithItsTicks() {
        AskDrafts.save(SID, panel())
        val back = AskDrafts.load(SID)
        assertEquals(panel(), back)
    }

    @Test
    fun tickedOptionsAndCustomTextComeBack() {
        val p = panel().let { base ->
            base.copy(
                questions = base.questions.mapIndexed { i, q ->
                    if (i == 0) q.copy(picked = listOf(1, 2), custom = "自己写的", customOn = true) else q
                }
            )
        }
        AskDrafts.save(SID, p)
        val back = AskDrafts.load(SID)
        assertEquals(listOf(1, 2), back?.questions?.get(0)?.picked)
        assertEquals("自己写的", back?.questions?.get(0)?.custom)
        assertTrue(back?.questions?.get(0)?.customOn == true)
    }

    @Test
    fun pageOutOfRangeFallsBackToTheFirstPage() {
        // The model may hand over a shorter list than the stored page index expects
        AskDrafts.save(SID, panel().copy(page = 7))
        assertEquals(0, AskDrafts.load(SID)?.page)
    }

    @Test
    fun emptyPanelIsNotWritten() {
        AskDrafts.save(SID, AskDrafts.Panel(id = "x", questions = emptyList()))
        assertNull(AskDrafts.load(SID))
    }

    @Test
    fun switchOffHidesAPanelAlreadyOnDisk() {
        val before = Cfg.askDraft
        try {
            AskDrafts.save(SID, panel())
            assertTrue(askFile(SID).isFile)
            // Turning persistence off must also hide a panel that is already stored
            Cfg.askDraft = false
            assertNull(AskDrafts.load(SID))
            assertFalse(askFile(SID).isFile)
        } finally {
            Cfg.askDraft = before
        }
    }

    @Test
    fun expiredPanelIsDropped() {
        val before = Cfg.draftDays
        try {
            Cfg.draftDays = 1
            // A panel last touched two days ago is stale: asking it now would be confusing
            val old = System.currentTimeMillis() - 2 * 86_400_000L
            AskDrafts.save(SID, panel().copy(at = old))
            assertNull(AskDrafts.load(SID))
        } finally {
            Cfg.draftDays = before
        }
    }

    @Test
    fun brokenFileLoadsAsAbsent() {
        askFile(SID).writeText("{not json at all")
        assertNull(AskDrafts.load(SID))
    }

    @Test
    fun panelsAreKeptPerSession() {
        AskDrafts.save(SID, panel())
        AskDrafts.save(OTHER, panel().copy(id = "other"))
        assertEquals(2, AskDrafts.pendingSids().size)
        AskDrafts.clear(SID)
        assertEquals(listOf(OTHER), AskDrafts.pendingSids())
    }

    @Test
    fun everyEditRefreshesTheTimestampSoAStalePanelStaysAlive() {
        val before = Cfg.draftDays
        try {
            Cfg.draftDays = 1
            val old = System.currentTimeMillis() - 2 * 86_400_000L
            // A panel written long ago but edited now must not be thrown away: the edit is a
            // fresh sign of life, so save() restamps at = now when the caller passes 0
            AskDrafts.save(SID, panel().copy(at = old))
            AskDrafts.save(SID, panel().copy(at = 0L))
            assertEquals(panel().questions, AskDrafts.load(SID)?.questions)
        } finally {
            Cfg.draftDays = before
        }
    }

    @Test
    fun pendingSidsSkipsStalePanels() {
        val before = Cfg.draftDays
        try {
            Cfg.draftDays = 1
            val old = System.currentTimeMillis() - 2 * 86_400_000L
            AskDrafts.save(SID, panel())
            AskDrafts.save(OTHER, panel().copy(id = "stale", at = old))
            // The badge must not advertise a session whose question would be dropped on load
            assertEquals(listOf(SID), AskDrafts.pendingSids())
        } finally {
            Cfg.draftDays = before
        }
    }

    @Test
    fun clearingRemovesTheFile() {
        AskDrafts.save(SID, panel())
        assertTrue(askFile(SID).isFile)
        AskDrafts.clear(SID)
        assertFalse(askFile(SID).isFile)
        assertNull(AskDrafts.load(SID))
    }

    private fun askFile(sid: String): File = File(root, "drafts/$sid.ask.json")

    private fun panel(): AskDrafts.Panel = AskDrafts.Panel(
        id = "nonce-1",
        questions = listOf(
            AskDrafts.Q("先做哪一个", listOf("A 方案", "B 方案"), multi = false, other = true, must = true),
            AskDrafts.Q("要不要一起改配置", listOf("要", "不要"), multi = true, other = false, must = false)
        ),
        page = 1,
        at = 1_800_000_000_000L
    )

    private companion object {
        const val SID = "ask-draft-test"
        const val OTHER = "ask-draft-test-other"
    }
}