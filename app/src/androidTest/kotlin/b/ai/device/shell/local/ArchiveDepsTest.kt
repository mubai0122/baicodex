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
 * Instrumented tests for the bundled archive tooling inside the built-in Ubuntu rootfs.
 *
 * The host side zip/unzip only speaks the zip format, so rar and 7z archives depend on the
 * guest packages listed in [Linux.DEPS]; the same two binaries must also show up in
 * [Linux.depReport] so the dependency check can spot a rootfs installed before this change.
 */

package b.ai.device.shell.local

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ArchiveDepsTest {

    @Test
    fun depsListBundlesRarAnd7zPackages() {
        // unrar extracts rar archives, p7zip-full ships the 7z binary, p7zip-rar bridges rar support
        assertTrue("unrar must be in the apt dependency list", "unrar" in Linux.DEPS)
        assertTrue("p7zip-full must be in the apt dependency list", "p7zip-full" in Linux.DEPS)
        assertTrue("p7zip-rar must be in the apt dependency list", "p7zip-rar" in Linux.DEPS)
    }

    @Test
    fun depsListHasNoDuplicates() {
        // apt-get only warns on duplicates, but a duplicated entry usually means a broken merge
        assertEqualsSize(Linux.DEPS.size, Linux.DEPS.toSet().size)
    }

    @Test
    fun depReportProbesArchiveBinaries() {
        // depReport reads the real filesystem, so only the shape of the report is asserted here
        val keys = Linux.depReport().map { it.first }
        assertTrue("depReport must probe 7z", "7z" in keys)
        assertTrue("depReport must probe unrar", "unrar" in keys)
    }

    private fun assertEqualsSize(expected: Int, actual: Int) {
        org.junit.Assert.assertEquals("duplicated package entries in Linux.DEPS", expected, actual)
    }
}
