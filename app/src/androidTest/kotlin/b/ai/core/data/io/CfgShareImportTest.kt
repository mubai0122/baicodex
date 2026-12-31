/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-29 15:55:00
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
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.core.data.io.backup.CfgShare

/**
 * Pins the import half of the settings share: the group map is flattened back into plain
 * preference values, a foreign key never lands in the store and the archive reader returns
 * every entry of the zip as text.
 */
@RunWith(AndroidJUnit4::class)
class CfgShareImportTest {

    private fun doc(vararg groups: Pair<String, JSONObject>): String {
        val root = JSONObject()
        groups.forEach { (id, sub) -> root.put(id, sub) }
        return root.toString()
    }

    // The export layout flattens back into one flat key value table
    @Test
    fun parseShareFlattensEveryGroup() {
        val look = JSONObject().put("glass_bar", true).put("card_alpha", 80)
        val type = JSONObject().put("md_font", 16)
        val text = doc("look" to look, "type" to type)
        val values = CfgShare.parseShare(text)
        assertEquals(true, values["glass_bar"])
        assertEquals(80, values["card_alpha"])
        assertEquals(16, values["md_font"])
        assertEquals(3, values.size)
    }

    // A key the group does not own is dropped, an unknown group is skipped as a whole
    @Test
    fun parseShareDropsForeignKeysAndGroups() {
        val look = JSONObject().put("glass_bar", true).put("api_key", "secret")
        val text = doc("look" to look, "unknown" to JSONObject().put("x", 1))
        val values = CfgShare.parseShare(text)
        assertEquals(setOf("glass_bar"), values.keys)
        assertFalse(values.containsKey("api_key"))
    }

    // A fractional number comes back as float so the float setter keeps its type
    @Test
    fun parseShareKeepsFloatValuesNarrow() {
        val look = JSONObject().put("glass_bar", 0.25)
        val values = CfgShare.parseShare(doc("look" to look))
        assertTrue(values["glass_bar"] is Float)
        assertEquals(0.25f, values["glass_bar"])
    }

    // Broken json never throws, it just yields an empty table
    @Test
    fun parseShareToleratesBrokenJson() {
        assertTrue(CfgShare.parseShare("{not json").isEmpty())
        assertTrue(CfgShare.parseShare("{}").isEmpty())
    }

    // The archive reader returns every file of the zip as text and skips directories
    @Test
    fun readEntriesReturnsEveryFileAsText() {
        val bytes =
            ByteArrayOutputStream()
                .also { out ->
                    ZipOutputStream(out).use { z ->
                        z.putNextEntry(ZipEntry("share.json"))
                        z.write("{}".toByteArray(Charsets.UTF_8))
                        z.closeEntry()
                        z.putNextEntry(ZipEntry("prompt.md"))
                        z.write("提示词".toByteArray(Charsets.UTF_8))
                        z.closeEntry()
                        z.putNextEntry(ZipEntry("dir/"))
                        z.closeEntry()
                    }
                }
                .toByteArray()
        val files = CfgShare.readEntries(ByteArrayInputStream(bytes))
        assertEquals(setOf("share.json", "prompt.md"), files.keys)
        assertEquals("提示词", files["prompt.md"])
    }
}