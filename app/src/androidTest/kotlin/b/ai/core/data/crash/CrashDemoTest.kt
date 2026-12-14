/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-14 04:10:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Instrumented tests for the developer crash card preview.
 *
 * The preview exists so the crash card can be inspected without killing the process.
 * The risk it introduces is leaking into the real crash flow: a demo folder that shows
 * up as pending, an ack marker pointing at a demo id, or demo folders growing forever.
 * These cases pin exactly that boundary.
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

@RunWith(AndroidJUnit4::class)
class CrashDemoTest {

    private lateinit var sandbox: File

    @Before
    fun setUp() {
        sandbox = File(
            InstrumentationRegistry.getInstrumentation().targetContext.cacheDir,
            "crash-demo-test-" + System.nanoTime()
        ).also { it.mkdirs() }
        CrashReport.dirOverride = sandbox
        CrashReport.prefill = null
    }

    @After
    fun tearDown() {
        CrashReport.dirOverride = null
        runCatching { sandbox.deleteRecursively() }
    }

    @Test
    fun demoWritesAReadableSnapshot() {
        val dir = CrashReport.demo()
        assertNotNull("demo must produce a snapshot directory", dir)
        val body = File(dir!!, CrashReport.BODY)
        assertTrue("demo body must exist", body.isFile)
        val text = body.readText()
        // The card only shows the title, but the snapshot has to be complete anyway
        listOf("== stack ==", "== device ==", "== environment ==", "== logs ==").forEach {
            assertTrue("missing section: $it", text.contains(it))
        }
        assertTrue("demo crash carries its own message", text.contains("Developer preview crash"))
        assertTrue("nested cause chain is flattened", text.contains("caused by: java.lang.ArithmeticException"))
    }

    @Test
    fun demoLivesOutsideThePendingList() {
        val dir = CrashReport.demo()!!
        // A real pending list must stay empty: the preview must never greet the next launch
        assertNull("demo snapshot must not be pending", CrashReport.pending())
        assertEquals("demo folders are not snapshots", 0, CrashReport.snapshots().size)
        assertTrue("demo root keeps the folder", dir.absolutePath.startsWith(CrashReport.demoRoot().absolutePath))
        assertTrue("isDemo must recognise its own folder", CrashReport.isDemo(dir))
    }

    @Test
    fun ackOnADemoDeletesItInsteadOfMarking() {
        val dir = CrashReport.demo()!!
        CrashReport.ack(dir)
        assertFalse("demo folder is removed", dir.isDirectory)
        // No ack marker may be written, otherwise the next real crash id comparison breaks
        assertFalse("ack marker must stay untouched", File(CrashReport.root(), "ack.tmp").isFile)
    }

    @Test
    fun demoAreaKeepsOnlyTheNewestFolders() {
        repeat(CrashReport.KEEP + 2) {
            assertNotNull(CrashReport.demo())
            // Timestamps have millisecond precision, keep the folder names unique
            Thread.sleep(2)
        }
        val left = CrashReport.demoRoot().listFiles()?.filter { it.isDirectory } ?: emptyList()
        assertEquals("demo area is pruned like the real one", CrashReport.KEEP, left.size)
    }

    @Test
    fun realSnapshotIsNotTreatedAsDemo() {
        val dir = CrashReport.write(Thread.currentThread(), RuntimeException("real"))!!
        assertFalse("a real snapshot is not a demo", CrashReport.isDemo(dir))
        CrashReport.ack(dir)
        // Real acks still rotate through the marker file
        assertTrue("real ack keeps the body", File(dir, CrashReport.BODY + ".done").isFile)
        assertNull("real ack clears pending", CrashReport.pending())
    }
}
