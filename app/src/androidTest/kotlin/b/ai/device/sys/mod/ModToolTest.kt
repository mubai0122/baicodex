/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-17
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Pins the module flashing contract that the rest of the app relies on.
 *
 * Three properties are load bearing and each one is covered here: the tool is always high risk
 * and always confirmed (a stored allow must never silence the dialog), module.prop parsing
 * survives the fields real archives actually contain, and the archive lookup degrades to a
 * reason instead of throwing. install() and cancel() are deliberately not exercised with a real
 * manager: they would write to /data/adb on the test device.
 */

package b.ai.device.sys.mod

import androidx.test.core.app.ApplicationProvider
import b.ai.agent.tool.ToolRisk
import b.ai.agent.tool.Tools
import b.ai.core.cfg.app.AgentMode
import b.ai.core.cfg.app.Cfg
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class ModToolTest {

    private var modeBefore = AgentMode.STANDARD
    private lateinit var root: File

    @Before
    fun setUp() {
        Cfg.init(ApplicationProvider.getApplicationContext())
        modeBefore = Cfg.agentMode
        root = File(System.getProperty("java.io.tmpdir"), "bai-mod-${System.nanoTime()}").apply { mkdirs() }
    }

    @After
    fun tearDown() {
        Cfg.agentMode = modeBefore
        runCatching { root.deleteRecursively() }
    }

    // Build a module zip on disk with the given module.prop body, so inspect() runs on real bytes
    private fun zip(dir: File, name: String, prop: String?, ageMs: Long = 0L): File {
        val f = File(dir, name)
        ZipOutputStream(f.outputStream()).use { z ->
            if (prop != null) {
                z.putNextEntry(ZipEntry("module.prop"))
                z.write(prop.toByteArray())
                z.closeEntry()
            }
            z.putNextEntry(ZipEntry("install.sh"))
            z.write("#!/system/bin/sh\n".toByteArray())
            z.closeEntry()
        }
        if (ageMs != 0L) f.setLastModified(System.currentTimeMillis() - ageMs)
        return f
    }

    private val fullProp = """
        id=example_mod
        name=Example Module
        version=v1.2.3
        versionCode=123
        author=Tester
        description=A module written by the test
    """.trimIndent()

    // Registration: present in all, labelled, high risk and gated out of plan mode
    @Test
    fun toolIsRegisteredAsHighRisk() {
        assertTrue(Tools.MOD in Tools.all || !Mod.available())
        assertEquals("刷入模块", Tools.label(Tools.MOD))
        // The root module flash is the single extreme risk tool
        assertEquals(ToolRisk.EXTREME, Tools.risk(Tools.MOD))
        assertTrue(Tools.alwaysConfirm(Tools.MOD))
    }

    // Plan mode must never reach a flash, because a module only swaps in at boot
    @Test
    fun planModeBlocksFlashing() {
        Cfg.agentMode = AgentMode.PLAN
        assertFalse(Tools.allowed(Tools.MOD))
        Cfg.agentMode = AgentMode.STANDARD
        assertTrue(Tools.allowed(Tools.MOD))
    }

    // The every call confirmation rule is what stops a stored allow from silencing the dialog
    @Test
    fun flashingAlwaysAsksAgain() {
        assertTrue(Tools.alwaysConfirm(Tools.MOD))
        assertFalse(Tools.alwaysConfirm(Tools.SHELL))
        assertFalse(Tools.alwaysConfirm(Tools.READ))
    }

    // Parsing must pick the six fields and drop comments and unknown keys
    @Test
    fun parsesModuleProp() {
        val p = Mod.parseProp(
            """
            # leading comment
            id=demo
            name=Demo
            version=1.0
            versionCode=7
            author=me
            description=first line
            unknownKey=ignored
            """.trimIndent()
        )
        assertEquals("demo", p.id)
        assertEquals("Demo", p.name)
        assertEquals("1.0", p.version)
        assertEquals(7L, p.versionCode)
        assertEquals("me", p.author)
        assertEquals("first line", p.desc)
        assertTrue(p.brief.contains("Demo"))
        assertTrue(p.brief.contains("1.0"))
    }

    // A prop without versionCode must not fail the parse, it just loses the optional field
    @Test
    fun missingVersionCodeFallsBackToZero() {
        val p = Mod.parseProp("id=a\nname=A\nversion=1")
        assertEquals(0L, p.versionCode)
        assertFalse(p.brief.contains("versionCode"))
    }

    // Reading the archive never extracts it and never invents metadata
    @Test
    fun inspectsArchiveWithoutExtracting() {
        val zip = zip(root, "ok.zip", fullProp)
        val (prop, why) = Mod.inspect(zip.absolutePath)
        assertEquals("", why)
        assertEquals("example_mod", prop?.id)
        assertEquals("v1.2.3", prop?.version)
        assertEquals(123L, prop?.versionCode)
        // nothing was written next to the archive
        assertEquals(1, root.listFiles().orEmpty().count { it.name.endsWith(".zip") })
    }

    // An archive without module.prop is rejected with a reason, not a null pointer
    @Test
    fun rejectsArchiveWithoutProp() {
        val zip = zip(root, "noprop.zip", null)
        val (prop, why) = Mod.inspect(zip.absolutePath)
        assertNull(prop)
        assertTrue(why.contains("module.prop"))
    }

    // An id is mandatory because it names the staging directory
    @Test
    fun rejectsPropWithoutId() {
        val zip = zip(root, "noid.zip", "name=No Id\nversion=1")
        val (prop, why) = Mod.inspect(zip.absolutePath)
        assertNull(prop)
        assertTrue(why.contains("id"))
    }

    @Test
    fun rejectsMissingFile() {
        val (prop, why) = Mod.inspect(File(root, "ghost.zip").absolutePath)
        assertNull(prop)
        assertTrue(why.contains("找不到"))
    }

    // A directory resolves to its newest zip, which is the freshly downloaded one
    @Test
    fun resolvesDirectoryToNewestZip() {
        zip(root, "old.zip", fullProp, ageMs = 60_000L)
        zip(root, "new.zip", fullProp.replace("example_mod", "newer_mod"))
        val (path, why) = Mod.resolve(root.absolutePath)
        assertEquals("", why)
        assertTrue(path.endsWith("new.zip"))
    }

    // A resolved archive must still be a real file, so a directory without zips is a reason
    @Test
    fun emptyDirectoryHasNoZip() {
        val (path, why) = Mod.resolve(root.absolutePath)
        assertEquals("", path)
        assertTrue(why.contains("没有 zip"))
    }

    // A bare name is looked up in the search directories; an unknown one has to be reported
    @Test
    fun unknownBareNameIsReported() {
        val (path, why) = Mod.resolve("definitely-not-here-${System.nanoTime()}.zip")
        assertEquals("", path)
        assertTrue(why.contains("找不到"))
    }

    // cancel() refuses a blank id before touching the device
    @Test
    fun cancelRejectsBlankId() {
        val ctx = ModCtx(ModKind.MAGISK, "/data/adb/magisk/magisk", "/data/adb/modules", "/data/adb/modules_update")
        assertTrue(Mod.cancel(ctx, " ").contains("id 为空"))
    }

    // version() must not throw when the binary is absent, it just returns an empty string
    @Test
    fun versionOfMissingBinaryIsEmpty() {
        val ctx = ModCtx(ModKind.MAGISK, File(root, "no-such-bin").absolutePath, "/x", "/y")
        assertEquals("", Mod.version(ctx))
    }

    // Detection is path based, so a device without any manager reports unavailable
    @Test
    fun detectionUsesKnownPaths() {
        // The test device may or may not be rooted; either way the answer must be consistent
        assertEquals(Mod.binPath() != null, Mod.available())
    }
}