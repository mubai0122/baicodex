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
 * Instrumented tests for the native crash writer.
 *
 * The handler cannot be exercised by raising a real signal inside the test process: it restores
 * the default action and lets the kernel kill the process, which would take the test runner with
 * it. These cases pin what is observable without dying: the shared writer path, the snapshot
 * shape the JVM store has to read, the rotation, and the signal name table behind the header.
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
class NativeCrashTest {

    private lateinit var sandbox: File

    @Before
    fun setUp() {
        sandbox = File(
            InstrumentationRegistry.getInstrumentation().targetContext.cacheDir,
            "native-crash-test-" + System.nanoTime()
        ).also { it.mkdirs() }
        CrashReport.dirOverride = sandbox
        CrashReport.prefill = null
    }

    @After
    fun tearDown() {
        CrashReport.dirOverride = null
        CrashReport.prefill = null
        runCatching { sandbox.deleteRecursively() }
    }

    /** Arms the writer over the sandbox, the same call App makes at boot */
    private fun arm(): Boolean = NativeCrash.install(sandbox.absolutePath, CrashReport.header())

    /** Snapshot directories the writer left behind, oldest first */
    private fun snapshots(): List<File> =
        sandbox.listFiles()
            ?.filter { it.isDirectory && File(it, "crash.txt").isFile }
            ?.sortedBy { it.name } ?: emptyList()

    @Test
    fun installArmsTheWriter() {
        assertTrue("libbaicodex.so must load for the crash tests", NativeCrash.available)
        assertTrue("install must arm the signal handlers", arm())
    }

    @Test
    fun headerCarriesTheDeviceBlock() {
        val text = CrashReport.header()
        // The native snapshot prints this verbatim, so it has to match the JVM device block
        listOf("model      :", "brand      :", "android    :", "abis       :", "fingerprint:")
            .forEach { assertTrue("header lost the device line: $it", text.contains(it)) }
        assertTrue("header must carry the app identity", text.contains("package    :"))
        assertFalse("no snapshot path before a directory exists", text.contains("snapshot   :"))
    }

    @Test
    fun recordWritesASnapshotTheJvmStoreCanRead() {
        assertTrue(arm())
        val dir = NativeCrash.record(11, "test-thread", "deliberate probe")
        assertTrue("writer must report what it wrote", dir.isNotEmpty())
        val body = File(dir, "crash.txt")
        assertTrue("snapshot body must exist", body.isFile)
        val text = body.readText()
        // The dialog greps for these markers, a native fault has to match a JVM one
        assertTrue("missing kind marker", text.contains("kind      : native"))
        assertTrue("missing signal name", text.contains("signal    : SIGSEGV (11)"))
        assertTrue("missing thread line", text.contains("thread    : test-thread"))
        assertTrue("missing detail line", text.contains("detail    : deliberate probe"))
        assertTrue("missing stack section", text.contains("== stack =="))
        assertTrue("missing device section", text.contains("== device =="))
    }

    @Test
    fun aNativeSnapshotIsPickedUpAsPending() {
        assertTrue(arm())
        val dir = NativeCrash.record(6, "test-thread", "abort probe")
        assertTrue(dir.isNotEmpty())
        // The store must find a native folder through the same path the JVM snapshots use
        assertEquals(File(dir).name, CrashReport.pending()?.name)
    }

    @Test
    fun aNativeSnapshotCanBeAcknowledgedAndZipped() {
        assertTrue(arm())
        val dir = File(NativeCrash.record(7, "test-thread", "bus probe"))
        val zip = CrashReport.zip(dir)
        assertNotNull("the shareable zip must accept a native snapshot", zip)
        CrashReport.ack(dir)
        assertTrue("acked body keeps the done suffix", File(dir, CrashReport.BODY + ".done").isFile)
        assertNull("pending rotation must let go of the acked snapshot", CrashReport.pending())
        runCatching { zip?.delete() }
    }

    @Test
    fun rotationKeepsTheNewestNativeSnapshots() {
        assertTrue(arm())
        repeat(CrashReport.KEEP + 2) { i ->
            // Millisecond names are what separate two snapshots inside the same second
            assertTrue(NativeCrash.record(11, "test-thread", "rotation $i").isNotEmpty())
            Thread.sleep(3)
        }
        assertEquals("only KEEP snapshots survive", CrashReport.KEEP, snapshots().size)
    }

    @Test
    fun snapshotNamesSortAsTimestamps() {
        assertTrue(arm())
        assertTrue(NativeCrash.record(11, "test-thread", "first").isNotEmpty())
        Thread.sleep(5)
        assertTrue(NativeCrash.record(11, "test-thread", "second").isNotEmpty())
        val names = snapshots().map { it.name }
        assertEquals("two snapshots must not collide", 2, names.size)
        // The JVM store sorts and prunes by name, so a native name has to be a plain timestamp
        val shape = Regex("\\d{8}-\\d{6}-\\d{3}")
        names.forEach { name ->
            assertTrue("unexpected snapshot name shape: $name", shape.matches(name))
        }
    }

    @Test
    fun signalNamesCoverTheCapturedSet() {
        // Every hooked signal must have a readable name, that name goes into the header line
        mapOf(
            11 to "SIGSEGV",
            6 to "SIGABRT",
            8 to "SIGFPE",
            4 to "SIGILL",
            7 to "SIGBUS",
            5 to "SIGTRAP",
        ).forEach { (sig, name) ->
            assertEquals("wrong name for signal $sig", name, NativeCrash.signalName(sig))
        }
        assertEquals("an unknown signal must not break the header", "SIG?",
            NativeCrash.signalName(9999))
        assertEquals("the Rust panic id has its own marker", "RUST_PANIC",
            NativeCrash.signalName(NativeCrash.KIND_RUST_PANIC))
    }

    @Test
    fun aRustPanicTextLandsInTheSameStore() {
        assertTrue(arm())
        val dir = NativeCrash.record(NativeCrash.KIND_RUST_PANIC, "rust-thread", "panic probe")
        assertTrue("the panic sink must write a snapshot", dir.isNotEmpty())
        val text = File(dir, "crash.txt").readText()
        assertTrue("the panic marker must be in the body", text.contains("RUST_PANIC"))
        assertTrue("the panic text must be in the body", text.contains("panic probe"))
    }
}