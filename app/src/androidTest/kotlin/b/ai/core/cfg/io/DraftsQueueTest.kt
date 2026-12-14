/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-14 00:20:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

// Instrumented tests for the per-session send queue that survives a process death.
package b.ai.core.cfg.io

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/** Covers queue persistence: order is kept, empty queues leave no file behind, sessions stay isolated. */
@RunWith(AndroidJUnit4::class)
class DraftsQueueTest {
    private lateinit var root: File

    @Before
    fun setUp() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        root = File(ctx.cacheDir, "drafts-queue-test").apply { deleteRecursively(); mkdirs() }
        // Keep the real drafts directory out of reach of these tests
        Paths.baseOverride = root
        Drafts.clearQueue(SID)
        Drafts.clearQueue(OTHER)
    }

    @After
    fun tearDown() {
        Drafts.clearQueue(SID)
        Drafts.clearQueue(OTHER)
        Paths.baseOverride = null
        root.deleteRecursively()
    }

    @Test
    fun queueSurvivesARoundTripInTheOriginalOrder() {
        val rows = listOf(
            Drafts.QueuedRow(1L, "第一条", emptyList(), emptyList()),
            Drafts.QueuedRow(2L, "第二条", listOf("/tmp/a.jpg"), emptyList()),
            Drafts.QueuedRow(3L, "", emptyList(), listOf("/tmp/b.pdf"))
        )
        Drafts.saveQueue(SID, rows)
        val back = Drafts.loadQueue(SID)
        assertEquals(rows, back)
    }

    @Test
    fun emptyQueueRemovesTheFile() {
        Drafts.saveQueue(SID, listOf(Drafts.QueuedRow(1L, "等着发")))
        assertTrue(queueFile(SID).isFile)
        // Clearing the last entry must not leave an empty file that keeps reporting a badge
        Drafts.saveQueue(SID, emptyList())
        assertFalse(queueFile(SID).isFile)
        assertTrue(Drafts.loadQueue(SID).isEmpty())
    }

    @Test
    fun blankRowsAreDroppedOnLoad() {
        // A row with no text and no attachments is noise and must not be restored as a ghost entry
        Drafts.saveQueue(SID, listOf(Drafts.QueuedRow(7L, "  "), Drafts.QueuedRow(8L, "真内容")))
        val back = Drafts.loadQueue(SID)
        assertEquals(1, back.size)
        assertEquals(8L, back.first().id)
    }

    @Test
    fun queuesAreKeptPerSession() {
        Drafts.saveQueue(SID, listOf(Drafts.QueuedRow(1L, "a")))
        Drafts.saveQueue(OTHER, listOf(Drafts.QueuedRow(1L, "b"), Drafts.QueuedRow(2L, "c")))
        assertEquals(1, Drafts.loadQueue(SID).size)
        assertEquals(2, Drafts.loadQueue(OTHER).size)
        val counts = Drafts.queuedCounts()
        assertEquals(1, counts[SID])
        assertEquals(2, counts[OTHER])
    }

    @Test
    fun brokenFileLoadsAsEmptyInsteadOfCrashing() {
        queueFile(SID).writeText("{not json at all")
        assertTrue(Drafts.loadQueue(SID).isEmpty())
        // A corrupt file must not keep a session marked as having pending sends
        assertFalse(Drafts.queuedCounts().containsKey(SID))
    }

    private fun queueFile(sid: String): File =
        File(root, "drafts/$sid.queue.json").also { it.parentFile?.mkdirs() }

    private companion object {
        const val SID = "drafts-queue-test"
        const val OTHER = "drafts-queue-test-other"
    }
}