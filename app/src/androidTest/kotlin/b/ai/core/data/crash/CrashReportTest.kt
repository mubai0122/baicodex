/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-13 21:10:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Instrumented tests for the crash snapshot store.
 *
 * The store is the only thing standing between a dead process and a lost bug report,
 * so these cases pin the parts that must not regress: the snapshot body sections,
 * the pending/acknowledged rotation, pruning, the shareable zip and the fact that
 * the installed handler still forwards to the previous one.
 */

package b.ai.core.data.crash

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean
import java.util.zip.ZipFile

@RunWith(AndroidJUnit4::class)
class CrashReportTest {

    private lateinit var sandbox: File

    @Before
    fun setUp() {
        sandbox = File(
            InstrumentationRegistry.getInstrumentation().targetContext.cacheDir,
            "crash-test-" + System.nanoTime()
        ).also { it.mkdirs() }
        // Redirect the store away from the real snapshot dir for the whole case
        CrashReport.dirOverride = sandbox
        CrashReport.prefill = null
    }

    @After
    fun tearDown() {
        CrashReport.dirOverride = null
        CrashReport.prefill = null
        runCatching { sandbox.deleteRecursively() }
    }

    /** A throwable with a nested cause, so the flattening path is exercised */
    private fun nested(): Throwable =
        IllegalStateException("outer", RuntimeException("middle", NullPointerException("inner")))

    @Test
    fun writeLeavesAllReportSections() {
        val dir = CrashReport.write(Thread.currentThread(), nested())
        assertNotNull("write must produce a snapshot directory", dir)
        val body = File(dir!!, CrashReport.BODY)
        assertTrue("body file must exist", body.isFile)
        val text = body.readText()
        // Every section header is what the maintainer greps for first
        listOf("== stack ==", "== device ==", "== environment ==", "== logs ==").forEach {
            assertTrue("missing section: $it", text.contains(it))
        }
        // Whole cause chain must be flattened, not just the outer exception
        assertTrue(text.contains("IllegalStateException: outer"))
        assertTrue(text.contains("caused by: java.lang.RuntimeException: middle"))
        assertTrue(text.contains("caused by: java.lang.NullPointerException: inner"))
        // Environment block carries the app identity and the snapshot path
        assertTrue(text.contains("snapshot"))
        assertTrue(text.contains(dir.name))
    }

    @Test
    fun pendingRotationFollowsAck() {
        assertNull("empty store has nothing pending", CrashReport.pending())
        val dir = CrashReport.write(Thread.currentThread(), RuntimeException("boom"))
        assertNotNull(dir)
        assertEquals("newest snapshot is pending", dir, CrashReport.pending())
        CrashReport.ack(dir!!)
        // Acked snapshots drop out of the pending list even though the folder stays on disk
        assertNull("acked snapshot must not come back", CrashReport.pending())
        assertTrue("ack keeps the body for manual forwarding", File(dir, CrashReport.BODY + ".done").isFile)
    }

    @Test
    fun pruneKeepsNewestOnly() {
        repeat(CrashReport.KEEP + 2) { i ->
            val dir = CrashReport.write(Thread.currentThread(), RuntimeException("boom-$i"))
            assertNotNull(dir)
            // The timestamp has millisecond precision; sleep so names stay unique
            Thread.sleep(2)
        }
        val left = CrashReport.snapshots()
        assertEquals("only KEEP snapshots survive", CrashReport.KEEP, left.size)
    }

    @Test
    fun zipContainsTheSnapshotBody() {
        val dir = CrashReport.write(Thread.currentThread(), RuntimeException("zip me"))!!
        val zip = CrashReport.zip(dir)
        assertNotNull("zip must be produced", zip)
        ZipFile(zip!!).use { z ->
            val entry = z.getEntry(CrashReport.BODY)
            assertNotNull("zip must carry the body file", entry)
            val head = z.getInputStream(entry).bufferedReader().readText()
            assertTrue("zipped body keeps the stack section", head.contains("== stack =="))
        }
        runCatching { zip.delete() }
    }

    @Test
    fun installForwardsToPreviousHandler() {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        val forwarded = AtomicBoolean(false)
        try {
            Thread.setDefaultUncaughtExceptionHandler { _, _ -> forwarded.set(true) }
            CrashReport.install()
            val handler = Thread.getDefaultUncaughtExceptionHandler()
            assertNotNull(handler)
            // The installed wrapper records a snapshot and then hands the crash on
            handler!!.uncaughtException(Thread.currentThread(), RuntimeException("hooked"))
            assertTrue("crash must still reach the previous handler", forwarded.get())
            assertTrue("a snapshot must be written", CrashReport.snapshots().isNotEmpty())
        } finally {
            Thread.setDefaultUncaughtExceptionHandler(previous)
        }
    }

    @Test
    fun ackRemovesPendingButKeepsDir() {
        val dir = CrashReport.write(Thread.currentThread(), RuntimeException("keep"))!!
        CrashReport.ack(dir)
        assertFalse("body renamed, original name gone", File(dir, CrashReport.BODY).isFile)
        assertTrue("directory is still there for the recording app", dir.isDirectory)
    }
}