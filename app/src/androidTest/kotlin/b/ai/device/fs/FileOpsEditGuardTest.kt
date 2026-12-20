/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-15 12:10:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

// Instrumented tests for the FileOps edit paths that overwrite what they just read.
package b.ai.device.fs

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import b.ai.core.cfg.app.Cfg
import b.ai.core.model.chat.WorkMode
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/** Guards that the new-file write guard never rejects edit and editAt on an existing file. */
@RunWith(AndroidJUnit4::class)
class FileOpsEditGuardTest {

    private lateinit var file: File
    private var prevMode: WorkMode = WorkMode.NORMAL

    @Before
    fun setUp() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        Cfg.init(ctx)
        // Sandbox route keeps the test inside the app private dir, no root needed
        prevMode = Cfg.workMode
        Cfg.workMode = WorkMode.NORMAL
        file = File(ctx.filesDir, "fileops_edit_guard_test.txt")
        file.delete()
        val out = FileOps.write(file.absolutePath, "alpha\nbeta\ngamma\n")
        assertTrue(out.text, out.ok)
    }

    @After
    fun tearDown() {
        file.delete()
        Cfg.workMode = prevMode
    }

    @Test
    fun writeRejectsExistingFile() {
        // write_file must keep its new-file signature, edit_file is the way to change content
        val out = FileOps.write(file.absolutePath, "overwrite\n")
        assertFalse(out.ok)
        assertTrue(out.text, out.text.contains("目标文件已存在"))
        assertEquals("alpha\nbeta\ngamma\n", file.readText())
    }

    @Test
    fun editOverwritesMatchedLines() {
        val out = FileOps.edit(file.absolutePath, "beta", "BETA")
        assertTrue(out.text, out.ok)
        assertEquals("alpha\nBETA\ngamma\n", file.readText())
    }

    @Test
    fun editAtInsertAddsLine() {
        val out = FileOps.editAt(file.absolutePath, "insert", 1, 1, true, "inserted\n")
        assertTrue(out.text, out.ok)
        assertEquals("alpha\ninserted\nbeta\ngamma\n", file.readText())
    }

    @Test
    fun editAtDeleteRemovesLine() {
        val out = FileOps.editAt(file.absolutePath, "delete", 2, 1, false, "")
        assertTrue(out.text, out.ok)
        assertEquals("alpha\ngamma\n", file.readText())
    }
}