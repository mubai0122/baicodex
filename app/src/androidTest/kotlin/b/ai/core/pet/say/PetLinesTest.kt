/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-22 10:50:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * PetLinesTest.kt — guards the pet/lines.txt store and the one off upgrade path.
 *
 * The store is redirected to a scratch folder so the real user file stays untouched. Covers
 * first run seeding, the old six line seed upgrade, keeping edited files, import and weights.
 */

package b.ai.core.pet.say

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import b.ai.core.cfg.io.Paths
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import b.ai.core.pet.say.pool.PetLines
import b.ai.core.pet.say.pool.PetPool

@RunWith(AndroidJUnit4::class)
class PetLinesTest {

    private lateinit var root: File

    @Before
    fun setUp() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        root = File(ctx.cacheDir, "pet-lines-test").apply { deleteRecursively(); mkdirs() }
        // Point the data root at a scratch folder so the real lines.txt stays untouched
        Paths.baseOverride = root
    }

    @After
    fun tearDown() {
        Paths.baseOverride = null
        root.deleteRecursively()
    }

    @Test
    fun firstRunSeedsThePortedPool() {
        val lines = PetLines.all()
        // The first run writes the whole shared pool, whale lines plus shop pack lines
        assertEquals(PetPool.DEFAULT_SEED.size, lines.size)
        assertEquals(PetPool.DEFAULT_SEED.map { it.text }, lines)
        assertTrue(File(PetLines.path()).isFile)
    }

    @Test
    fun legacySeedIsUpgradedOnce() {
        val f = File(root, "pet/lines.txt")
        f.parentFile?.mkdirs()
        f.writeText(PetPool.LEGACY.joinToString("\n") + "\n")
        val lines = PetLines.all()
        assertEquals(PetPool.DEFAULT_SEED.size, lines.size)
        // The upgrade is written back, a second read does not repeat it
        assertEquals(PetPool.DEFAULT_SEED.size, f.readLines().size)
        assertEquals(lines, PetLines.all())
    }

    @Test
    fun editedFileKeepsUserLinesAndGetsMissingFactoryLines() {
        val f = File(root, "pet/lines.txt")
        f.parentFile?.mkdirs()
        f.writeText("自定义台词\n另一句\n")
        val lines = PetLines.all()
        // The user lines stay on top, every missing factory line is appended once
        assertEquals("自定义台词", lines[0])
        assertEquals("另一句", lines[1])
        assertEquals(2 + PetPool.DEFAULT_SEED.size, lines.size)
        assertTrue(lines.contains("好模型...↓"))
        assertTrue(lines.contains("主人，今天也要好好干活哦～"))
        // The merged result is written back so the next read is stable
        assertEquals(lines, f.readLines())
        assertEquals(lines, PetLines.all())
    }

    @Test
    fun missingFactoryLinesAreOnlyAppendedOncePerRevision() {
        val f = File(root, "pet/lines.txt")
        f.parentFile?.mkdirs()
        f.writeText("自定义台词\n")
        assertTrue(PetLines.all().size > 1)
        // Removing factory lines afterwards sticks, the merge does not run again
        val keep = listOf("自定义台词")
        PetLines.save(keep)
        assertEquals(keep, PetLines.all())
        assertEquals("自定义台词", f.readText().trim())
    }

    @Test
    fun aPartlyEditedFactoryFileGetsTheRestBack() {
        val f = File(root, "pet/lines.txt")
        f.parentFile?.mkdirs()
        // Keep a single whale line, drop the others: the old seed check must miss and merge instead
        f.writeText(PetPool.SEED.first().text + "\n")
        val lines = PetLines.all()
        assertEquals(PetPool.DEFAULT_SEED.size, lines.size)
        assertEquals(PetPool.SEED.first().text, lines[0])
        assertTrue(lines.contains("好女孩...↓"))
    }

    @Test
    fun poolKeepsFactoryTicketsForPortedLines() {
        val pool = PetLines.pool()
        assertEquals(PetPool.DEFAULT_SEED.size, pool.size)
        assertEquals(PetPool.total(PetPool.DEFAULT_SEED), PetPool.total(pool))
        assertEquals(11, pool.first { it.text == "哦鲸鲸..." }.weight)
        assertEquals(3, pool.first { it.text == "主人，今天也要好好干活哦～" }.weight)
    }

    @Test
    fun saveDropsBlankRowsAndTrims() {
        PetLines.save(listOf("  a  ", "", "   ", "b"))
        val f = File(root, "pet/lines.txt")
        assertEquals("a\nb", f.readText().trim())
    }

    @Test
    fun saveAnEmptyListKeepsTheStoreEmpty() {
        PetLines.save(emptyList())
        assertEquals("", File(root, "pet/lines.txt").readText())
        // An empty file reads back as the factory pool
        assertEquals(PetPool.DEFAULT_SEED.size, PetLines.all().size)
    }

    @Test
    fun importCountsTheLinesFromAnExternalFile() {
        val src = File(root, "Download/台词.txt")
        src.parentFile?.mkdirs()
        src.writeText("one\n\ntwo\n")
        assertEquals(2, PetLines.import(src))
        assertEquals(listOf("one", "two"), PetLines.all())
    }

    @Test
    fun importRejectsMissingOrEmptyFiles() {
        assertEquals(-1, PetLines.import(File(root, "nope.txt")))
        val src = File(root, "blank.txt").apply { writeText("  \n\n") }
        assertEquals(-1, PetLines.import(src))
    }

    @Test
    fun pickDrawsALineFromThePool() {
        val t = PetLines.pick()
        assertTrue(t.isNotBlank())
        assertTrue(PetPool.DEFAULT_SEED.map { it.text }.contains(t))
    }

    @Test
    fun pickAvoidsRepeatingTheLastLine() {
        PetLines.save(listOf("a", "b", "c"))
        val a = PetLines.pick()
        val b = PetLines.pick()
        assertTrue(a != b)
    }
}