/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-29 11:10:02
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.core.data.io

import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.File
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.core.data.io.backup.BackupCrypt
import b.ai.core.data.io.backup.CfgBox

/**
 * Pins the guarded export container: the header magic is the only format marker, the two
 * gates are checked in a fixed order and any edit of the payload breaks the stored hash.
 */
@RunWith(AndroidJUnit4::class)
class CfgBoxTest {

    private lateinit var root: File
    private lateinit var plain: File

    @Before
    fun setUp() {
        root = File(System.getProperty("java.io.tmpdir"), "baicodex-box-${System.nanoTime()}")
        root.mkdirs()
        plain = File(root, "payload.zip")
        plain.writeText("baicodex configuration payload ".repeat(64))
    }

    @After
    fun tearDown() {
        runCatching { root.deleteRecursively() }
    }

    private fun sealTo(name: String, opts: CfgBox.Opts): File {
        val out = File(root, name)
        out.outputStream().use { CfgBox.seal(plain, it, opts) }
        return out
    }

    // The magic is what marks a guarded export, nothing else in the flow reads a version byte
    @Test
    fun headerStartsWithTheExportMagic() {
        val f = sealTo("a.baicodex", CfgBox.Opts())
        val head = ByteArray(CfgBox.MAGIC.length)
        f.inputStream().use { it.read(head) }
        assertEquals(CfgBox.MAGIC, String(head, Charsets.US_ASCII))
        assertTrue(CfgBox.isBox(f))
        assertTrue(f.length() > CfgBox.HEAD)
        assertFalse(CfgBox.needsPass(f))
        assertFalse(CfgBox.boundDev(f))
    }

    // A plain zip and a legacy sealed backup are both rejected as boxes
    @Test
    fun foreignFilesAreNotBoxes() {
        val zip = File(root, "plain.zip")
        zip.writeBytes(byteArrayOf(0x50, 0x4B, 0x03, 0x04, 1, 2, 3, 4))
        assertFalse(CfgBox.isBox(zip))
        val legacy = File(root, "legacy.baicodex")
        legacy.outputStream().use { BackupCrypt.seal(plain, it) }
        assertFalse(CfgBox.isBox(legacy))
    }

    // Without any gate the round trip still restores the exact bytes
    @Test
    fun noGateRoundTrip() {
        val f = sealTo("b.baicodex", CfgBox.Opts())
        val dst = File(root, "b.out")
        assertEquals(CfgBox.Res.OK, CfgBox.open(f, dst, ""))
        assertEquals(plain.readText(), dst.readText())
    }

    // The password gate demands a password first and refuses a wrong one
    @Test
    fun passwordGateRunsFirst() {
        val f = sealTo("c.baicodex", CfgBox.Opts(pass = "s3cret", device = false))
        assertTrue(CfgBox.needsPass(f))
        val dst = File(root, "c.out")
        assertEquals(CfgBox.Res.NEED_PASS, CfgBox.open(f, dst, ""))
        assertEquals(CfgBox.Res.PASS_BAD, CfgBox.open(f, dst, "wrong"))
        assertEquals(CfgBox.Res.OK, CfgBox.open(f, dst, "s3cret"))
        assertEquals(plain.readText(), dst.readText())
    }

    // The device gate accepts the tag of the running device and rejects a foreign one
    @Test
    fun deviceGateBindsTheRunningDevice() {
        val f = sealTo("d.baicodex", CfgBox.Opts(pass = "", device = true))
        assertTrue(CfgBox.boundDev(f))
        assertFalse(CfgBox.needsPass(f))
        val dst = File(root, "d.out")
        assertEquals(CfgBox.Res.OK, CfgBox.open(f, dst, ""))
        // Rewrite the stored tag to another device, the header check must catch it
        val bytes = f.readBytes()
        val at = CfgBox.MAGIC.length + 2 + 16
        bytes[at] = ((bytes[at].toInt() and 0xFF) xor 0x55).toByte()
        val moved = File(root, "d2.baicodex")
        moved.writeBytes(bytes)
        assertEquals(CfgBox.Res.DEVICE, CfgBox.open(moved, File(root, "d2.out"), ""))
    }

    // Both gates at once still resolve the password before the device tag
    @Test
    fun bothGatesRunPasswordThenDevice() {
        val f = sealTo("e.baicodex", CfgBox.Opts(pass = "pw", device = true))
        assertTrue(CfgBox.needsPass(f))
        assertTrue(CfgBox.boundDev(f))
        val dst = File(root, "e.out")
        assertEquals(CfgBox.Res.NEED_PASS, CfgBox.open(f, dst, ""))
        assertEquals(CfgBox.Res.PASS_BAD, CfgBox.open(f, dst, "nope"))
        assertEquals(CfgBox.Res.OK, CfgBox.open(f, dst, "pw"))
    }

    // Any single flipped byte in the payload breaks the hash and leaves no output behind
    @Test
    fun tamperedPayloadIsRefused() {
        val f = sealTo("g.baicodex", CfgBox.Opts(pass = "pw", device = false))
        val bytes = f.readBytes()
        val at = bytes.size - 8
        bytes[at] = ((bytes[at].toInt() and 0xFF) xor 0x01).toByte()
        val bad = File(root, "g2.baicodex")
        bad.writeBytes(bytes)
        val dst = File(root, "g2.out")
        assertEquals(CfgBox.Res.BAD, CfgBox.open(bad, dst, "pw"))
        assertFalse(dst.exists())
    }

    // The header carries the payload hash, so a swap of the stored hash also fails
    @Test
    fun storedHashIsVerified() {
        val f = sealTo("h.baicodex", CfgBox.Opts())
        val bytes = f.readBytes()
        val at = CfgBox.HEAD - 1
        bytes[at] = ((bytes[at].toInt() and 0xFF) xor 0xFF).toByte()
        val bad = File(root, "h2.baicodex")
        bad.writeBytes(bytes)
        assertEquals(CfgBox.Res.BAD, CfgBox.open(bad, File(root, "h2.out"), ""))
    }

    // A short file can never pass as a box, the header probe reports it as foreign
    @Test
    fun truncatedFileIsNotABox() {
        val f = File(root, "t.baicodex")
        f.writeBytes(CfgBox.MAGIC.toByteArray(Charsets.US_ASCII))
        assertFalse(CfgBox.isBox(f))
        assertEquals(CfgBox.Res.BAD, CfgBox.open(f, File(root, "t.out"), ""))
    }

    // An empty password is the same as no password gate at all
    @Test
    fun emptyPasswordMeansNoGate() {
        val f = sealTo("i.baicodex", CfgBox.Opts(pass = "", device = false))
        val opts = CfgBox.Opts(pass = "", device = false)
        assertFalse(opts.any)
        assertTrue(CfgBox.Opts(pass = "x", device = false).any)
        assertTrue(CfgBox.Opts(pass = "", device = true).any)
        assertFalse(CfgBox.needsPass(f))
    }

    // Pins the exported file name helper so the stamp keeps several exports apart
    @Test
    fun exportNameCarriesTheStamp() {
        val a = b.ai.ui.screen.settings.about.cfg.cfgExportName(1_700_000_000_000L)
        val b = b.ai.ui.screen.settings.about.cfg.cfgExportName(1_700_000_000_001L)
        assertTrue(a.startsWith("Baicodex-backup-"))
        assertTrue(a.endsWith(".baicodex"))
        assertTrue(a != b)
    }
}