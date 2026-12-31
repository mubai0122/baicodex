/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-22
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Pins the model id split used by list rows: the vendor prefix and the model part have to stay
 * intact so a long id is never shown as just `nvidia/` again.
 */

package b.ai.ui.widget.base

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ModelNameTest {

    // Vendor prefix is split off, the model part keeps its suffix untouched
    @Test
    fun splitsVendorAndModel() {
        val p = modelNameOf("nvidia/nemotron-3.5-super-vl:free")
        assertEquals("nvidia", p.vendor)
        assertEquals("nemotron-3.5-super-vl:free", p.name)
    }

    // Only the first slash separates the vendor, later slashes belong to the model name
    @Test
    fun splitsAtFirstSlashOnly() {
        val p = modelNameOf("a/b/c")
        assertEquals("a", p.vendor)
        assertEquals("b/c", p.name)
    }

    // Ids without a usable slash stay whole so nothing is lost
    @Test
    fun keepsPlainIdsWhole() {
        assertEquals(ModelName("", "deepseek-flash"), modelNameOf("deepseek-flash"))
        assertEquals(ModelName("", "/leading"), modelNameOf("/leading"))
        assertEquals(ModelName("", "trailing/"), modelNameOf("trailing/"))
        assertEquals(ModelName("", ""), modelNameOf(""))
    }
} //model name tests