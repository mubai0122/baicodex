/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-30 08:50:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.core.data.io

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import b.ai.core.cfg.io.Paths
import java.io.File
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.core.data.io.backup.CfgShare

/**
 * Pins where the settings share archive lands: the folder sits under the external baicode
 * root instead of the private app files dir, so the user can pick the zip up in any file
 * manager. The scratch base override keeps the real export folder untouched.
 */
@RunWith(AndroidJUnit4::class)
class CfgShareDirTest {

    private val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
    private lateinit var root: File

    @Before
    fun setUp() {
        root = File(ctx.cacheDir, "cfgshare-dir-test").apply { deleteRecursively(); mkdirs() }
        Paths.baseOverride = root
    }

    @After
    fun tearDown() {
        Paths.baseOverride = null
        root.deleteRecursively()
    }

    // The folder name is a plain relative segment, never the old private data/export path
    @Test
    fun folderNameIsRelativeToTheExternalRoot() {
        assertEquals("config", CfgShare.DIR)
        assertTrue(CfgShare.DIR.contains("/").not())
    }

    // The resolved folder hangs right under the baicode root and is created on demand
    @Test
    fun dirResolvesUnderTheBaiocodeRoot() {
        val d = CfgShare.dir()
        assertTrue(d.isDirectory)
        assertEquals(File(root, CfgShare.DIR).absolutePath, d.absolutePath)
        assertEquals(Paths.dir(CfgShare.DIR).absolutePath, d.absolutePath)
    }

    // The exported archive is written into that folder, not into the app files dir
    @Test
    fun exportWritesIntoTheResolvedFolder() {
        val f = CfgShare.export(ctx, setOf(CfgShare.Grp.LOOK))
        assertNotNull(f)
        assertTrue(f!!.isFile)
        assertEquals(CfgShare.dir().absolutePath, f.parentFile?.absolutePath)
        assertTrue(f.absolutePath.startsWith(root.absolutePath))
        assertTrue(f.absolutePath.contains(ctx.filesDir.absolutePath).not())
    }
}
