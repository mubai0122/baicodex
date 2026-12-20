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
 * Pins the compatibility hints shown before a flash.
 *
 * The rules are advisory by design, so what has to stay true is narrower than for install():
 * every manager keeps its own description, a modern module never produces a warning, and each
 * known mismatch is reported on exactly the managers where it applies. A hint leaking onto the
 * wrong manager would train the model to ignore the whole list.
 */

package b.ai.device.sys.mod

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class ModCompatTest {

    private lateinit var root: File

    @Before
    fun setUp() {
        root = File(System.getProperty("java.io.tmpdir"), "bai-mod-compat-${System.nanoTime()}").apply { mkdirs() }
    }

    @After
    fun tearDown() {
        runCatching { root.deleteRecursively() }
    }

    private fun ctx(kind: ModKind) = ModCtx(kind, "/data/adb/fake", "/data/adb/modules", "/data/adb/modules_update")

    private fun prop(id: String = "demo", desc: String = "a plain module") =
        ModProp(id, "Demo", "1.0", 1L, "tester", desc)

    // Build an archive with exactly the entries a case needs, so layout detection runs on bytes
    private fun zip(name: String, vararg entries: String): String {
        val f = File(root, name)
        ZipOutputStream(f.outputStream()).use { z ->
            entries.forEach {
                z.putNextEntry(ZipEntry(it))
                z.write("\n".toByteArray())
                z.closeEntry()
            }
        }
        return f.absolutePath
    }

    // A modern module is what all three managers accept, so it must produce no warning at all
    @Test
    fun modernModuleHasNoNotes() {
        val z = zip("modern.zip", "module.prop", "customize.sh", "system/app/X.apk")
        for (kind in ModKind.values()) {
            assertEquals("unexpected note on $kind", emptyList<String>(), Mod.compat(ctx(kind), z, prop()))
        }
    }

    // A recovery-only package ships META-INF and no customize.sh, which command line installers skip
    @Test
    fun legacyRecoveryPackageIsReported() {
        val z = zip("legacy.zip", "META-INF/com/google/android/update-binary", "module.prop")
        val notes = Mod.compat(ctx(ModKind.MAGISK), z, prop())
        assertEquals(1, notes.size)
        assertTrue(notes[0].contains("META-INF"))
        assertTrue(notes[0].contains("customize.sh"))
    }

    // An archive with no install script at all is suspicious but still worth telling apart
    @Test
    fun archiveWithoutAnyInstallerIsReported() {
        val z = zip("bare.zip", "module.prop", "system/build.prop")
        val notes = Mod.compat(ctx(ModKind.KERNEL_SU), z, prop())
        assertEquals(1, notes.size)
        assertTrue(notes[0].contains("customize.sh"))
        assertTrue(notes[0].contains("META-INF"))
    }

    // Zygisk dependent modules can not work on KernelSU or APatch without a provider
    @Test
    fun zygiskDependentModuleWarnsOnNonMagisk() {
        val z = zip("x.zip", "module.prop", "customize.sh")
        val dependent = prop(desc = "requires zygisk to hook zygote")
        for (kind in listOf(ModKind.KERNEL_SU, ModKind.APATCH)) {
            val notes = Mod.compat(ctx(kind), z, dependent)
            assertTrue("expected a zygisk note on $kind", notes.any { it.contains("ZygiskNext") })
        }
        // Magisk has its own Zygisk, so the same module needs no note there
        assertEquals(emptyList<String>(), Mod.compat(ctx(ModKind.MAGISK), z, dependent))
    }

    // The provider itself must not be told it needs a provider
    @Test
    fun zygiskProviderIsNotReportedAsDependent() {
        val z = zip("zn.zip", "module.prop", "customize.sh")
        val provider = prop(id = "zygisksu", desc = "Zygisk provider for KernelSU")
        assertTrue(Mod.compat(ctx(ModKind.KERNEL_SU), z, provider).isEmpty())
    }

    // Installed on Magisk, the provider conflicts with the built-in Zygisk toggle
    @Test
    fun zygiskProviderOnMagiskWarnsAboutBuiltIn() {
        val z = zip("zn2.zip", "module.prop", "customize.sh")
        val notes = Mod.compat(ctx(ModKind.MAGISK), z, prop(id = "zygisksu"))
        assertEquals(1, notes.size)
        assertTrue(notes[0].contains("Zygisk"))
    }

    // A missing archive is reported instead of throwing, because the model may pass a stale path
    @Test
    fun unreadableArchiveIsReported() {
        val notes = Mod.compat(ctx(ModKind.MAGISK), File(root, "ghost.zip").absolutePath, prop())
        assertEquals(1, notes.size)
        assertTrue(notes[0].contains("读不到"))
    }

    // Legacy layout and a zygisk dependency can both fire, so the list has to accumulate
    @Test
    fun notesAccumulate() {
        val z = zip("both.zip", "META-INF/com/google/android/update-binary", "module.prop")
        val notes = Mod.compat(ctx(ModKind.APATCH), z, prop(desc = "needs zygisk"))
        assertEquals(2, notes.size)
    }

    // Each manager keeps its own module ecosystem description, and none of them is blank
    @Test
    fun ecosystemDescribesEachManager() {
        val seen = HashSet<String>()
        for (kind in ModKind.values()) {
            val text = Mod.ecosystem(ctx(kind))
            assertTrue(text.contains(kind.label))
            assertTrue("blank description for $kind", text.length > 20)
            seen.add(text)
        }
        assertEquals(ModKind.values().size, seen.size)
    }

    // KernelSU and APatch have no built in Zygisk, which is the fact the whole hint list rests on
    @Test
    fun onlyMagiskClaimsBuiltInZygisk() {
        assertTrue(Mod.ecosystem(ctx(ModKind.MAGISK)).contains("内置 Zygisk"))
        for (kind in listOf(ModKind.KERNEL_SU, ModKind.APATCH)) {
            val text = Mod.ecosystem(ctx(kind))
            assertFalse("$kind must not claim built in Zygisk", text.contains("支持内置 Zygisk"))
        }
    }
}
