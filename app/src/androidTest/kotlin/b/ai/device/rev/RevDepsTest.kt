/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-21
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * File: RevDepsTest.kt
 * Purpose: Pins the reverse engineering dependency table: the three tools keep their canonical
 * order, every tool carries at least one rootfs probe, jadx is fetched from the SourceForge
 * mirror with the GitHub release as fallback, and the pure helpers (mirror switch, tail, lookup)
 * behave as the settings page expects.
 */

package b.ai.device.rev

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RevDepsTest {

    // The dependency ids keep the order the settings page renders them in
    @Test
    fun depsKeepCanonicalOrder() {
        assertEquals(listOf("jadx", "apktool", "radare2"), RevEnv.DEPS.map { it.id })
        assertEquals(RevEnv.DEPS.size, RevEnv.IDS.size)
    }

    // Every dependency must be detectable and carry both an install and an uninstall command
    @Test
    fun everyDepHasProbesSizeAndCommands() {
        RevEnv.DEPS.forEach { d ->
            assertTrue("${d.id} needs at least one probe", d.probes.isNotEmpty())
            d.probes.forEach { p ->
                assertTrue("${d.id} probe must be a rootfs relative path: $p", !p.startsWith("/"))
            }
            assertTrue("${d.id} needs a size hint", d.sizeText.isNotBlank())
            assertTrue("${d.id} needs an install command", d.installCmd.isNotBlank())
            assertTrue("${d.id} needs an uninstall command", d.uninstallCmd.isNotBlank())
            assertTrue("${d.id} needs a hint", d.hint.isNotBlank())
        }
    }

    // jadx has no Ubuntu noble package, so it must come from the mirror zip with a GitHub fallback
    @Test
    fun jadxUsesMirrorThenFallback() {
        val d = RevEnv.dep(RevEnv.JADX)
        assertNotNull(d)
        val cmd = d!!.installCmd
        assertTrue("jadx must try the SourceForge mirror first", cmd.contains(RevEnv.JADX_URL_SF))
        assertTrue("jadx must fall back to the GitHub release", cmd.contains(RevEnv.JADX_URL_GH))
        assertTrue("mirror url must come before the fallback", cmd.indexOf(RevEnv.JADX_URL_SF) < cmd.indexOf(RevEnv.JADX_URL_GH))
        assertTrue("jadx must be linked into /usr/local/bin", cmd.contains("/usr/local/bin/jadx"))
        assertTrue("jadx must install a JRE when java is missing", cmd.contains("openjdk-17-jre-headless"))
        assertTrue("jadx uninstall must drop /opt/jadx", d.uninstallCmd.contains("/opt/jadx"))
    }

    // apktool and radare2 come from the Ubuntu archive, no zip download
    @Test
    fun aptToolsInstallFromArchive() {
        listOf(RevEnv.APKTOOL, RevEnv.RADARE2).forEach { id ->
            val d = RevEnv.dep(id)!!
            assertTrue("$id must install through apt-get", d.installCmd.contains("apt-get install"))
            assertTrue("$id must install the package named after its id", d.installCmd.contains(id))
            assertTrue("$id uninstall must purge the package", d.uninstallCmd.contains("apt-get remove"))
            assertTrue("$id uninstall must purge the package", d.uninstallCmd.contains("--purge"))
        }
    }

    // The mirror switch rewrites the Ubuntu sources file to the selected host
    @Test
    fun mirrorCmdSwitchesHost() {
        val tuna = RevEnv.mirrorCmd(RevConf.MIRROR_TUNA)
        val official = RevEnv.mirrorCmd(RevConf.MIRROR_OFFICIAL)
        assertTrue(tuna.contains("mirrors.tuna.tsinghua.edu.cn/ubuntu-ports/"))
        assertTrue(official.contains("http://ports.ubuntu.com/ubuntu-ports/"))
        assertTrue(tuna.contains("ubuntu.sources"))
        assertTrue(tuna.contains("sed -i -E"))
        assertTrue("unknown mirror ids fall back to tuna", RevEnv.mirrorCmd("bogus") == tuna)
    }

    // Unknown ids resolve to null instead of throwing
    @Test
    fun unknownDepIsNull() {
        assertNull(RevEnv.dep("ghidra"))
        assertNull(RevEnv.dep(""))
    }

    // tail keeps the last N non blank lines and marks how many were dropped
    @Test
    fun tailKeepsLastLinesWithMarker() {
        val out = (1..30).joinToString("\n") { "line $it" } + "\n\n"
        val t = RevEnv.tail(out, 5)
        assertTrue(t.startsWith("… 25 lines skipped"))
        assertTrue(t.endsWith("line 30"))
        assertTrue("earlier lines must be dropped", !t.contains("line 25\nline 26") || !t.contains("line 1\n"))
        assertEquals("a line\ntwo", RevEnv.tail("a line\n\ntwo\n", 24))
    }

    // installed() only ever reports ids from the canonical list
    @Test
    fun installedIsSubsetOfIds() {
        assertTrue(RevEnv.IDS.containsAll(RevEnv.installed()))
    }
}