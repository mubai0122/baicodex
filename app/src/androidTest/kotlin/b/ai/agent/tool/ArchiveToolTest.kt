/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2027-01-01
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.agent.tool

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import b.ai.agent.tool.exec.archive.ARCHIVE_EXT
import b.ai.agent.tool.exec.archive.archiveOp
import b.ai.agent.tool.exec.archive.formatOf
import b.ai.agent.tool.exec.archive.stripExt
import b.ai.core.cfg.app.AgentMode
import b.ai.core.cfg.app.Cfg
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The archive tool is the only way the model can open rar or 7z packages, so its registration, its
 * plan mode gate and its extension table all have to stay in sync with the executor.
 *
 * The pure helpers are asserted directly, the executor is only driven through argument errors so
 * the case never needs a real 7-Zip binary on the test device.
 */
@RunWith(AndroidJUnit4::class)
class ArchiveToolTest {

    private var modeBefore = AgentMode.STANDARD

    @Before
    fun setUp() {
        Cfg.init(ApplicationProvider.getApplicationContext())
        modeBefore = Cfg.agentMode
        Cfg.agentMode = AgentMode.STANDARD
    }

    // Restore the mode the run started with, the gate tests switch it around
    @After
    fun tearDown() {
        Cfg.agentMode = modeBefore
    }

    // The tool must be reachable and spelled as the schema advertises
    @Test
    fun archiveIsRegistered() {
        assertTrue("archive_op must be in Tools.all", Tools.ARCHIVE in Tools.all)
        assertEquals("压缩/解压", Tools.label(Tools.ARCHIVE))
        assertEquals("archive_op", Tools.ARCHIVE)
    }

    // Writing a package mutates the file system, so plan mode must refuse it just like zip does
    @Test
    fun archiveIsBlockedInPlanMode() {
        assertTrue("archive_op must sit in PLAN_OFF", Tools.ARCHIVE in Tools.PLAN_OFF)
        Cfg.agentMode = AgentMode.PLAN
        assertFalse("plan mode must refuse archive_op", Tools.allowed(Tools.ARCHIVE))
        assertFalse("plan mode must refuse zip as well", Tools.allowed(Tools.ZIP))
    }

    // The schema is only useful when it is actually handed to the model
    @Test
    fun archiveSchemaIsPublished() {
        val arr = Tools.allDefinitions()
        var found = false
        for (i in 0 until arr.length()) {
            val f = arr.optJSONObject(i)?.optJSONObject("function") ?: continue
            if (f.optString("name") != Tools.ARCHIVE) continue
            found = true
            val props = f.optJSONObject("parameters")?.optJSONObject("properties")
            assertTrue("password must be advertised", props?.has("password") == true)
            assertTrue("action must be advertised", props?.has("action") == true)
            assertTrue("paths must be advertised", props?.has("paths") == true)
        }
        assertTrue("archive_op definition missing", found)
    }

    // Every output extension the tool documents maps to a concrete 7-Zip format switch
    @Test
    fun outputExtensionPicksTheFormat() {
        assertEquals("zip", formatOf("/sdcard/out.zip"))
        assertEquals("7z", formatOf("/sdcard/out.7z"))
        assertEquals("gzip", formatOf("/sdcard/out.tar.gz"))
        assertEquals("gzip", formatOf("/sdcard/out.TGZ"))
        assertEquals("bzip2", formatOf("/sdcard/out.tar.bz2"))
        assertEquals("xz", formatOf("/sdcard/out.tar.xz"))
        assertEquals("tar", formatOf("/sdcard/out.tar"))
    }

    // An unknown extension leaves the decision to 7-Zip instead of forcing a wrong format
    @Test
    fun unknownExtensionLeavesTheFormatOpen() {
        assertEquals("", formatOf("/sdcard/out.bin"))
    }

    // The default output name strips the longest known extension, otherwise it would keep a stub
    @Test
    fun longExtensionIsStrippedFirst() {
        assertEquals("/sdcard/pack", stripExt("/sdcard/pack.tar.gz"))
        assertEquals("/sdcard/pack", stripExt("/sdcard/pack.7z"))
        assertEquals("/sdcard/keep.me", stripExt("/sdcard/keep.me"))
    }

    // The extension table must cover the formats the schema text promises
    @Test
    fun extensionTableCoversTheDocumentedFormats() {
        listOf(".zip", ".rar", ".7z", ".tar", ".tar.gz", ".tar.bz2", ".tar.xz", ".gz", ".bz2", ".xz")
            .forEach { ext ->
                assertTrue("$ext missing from the archive table", ext in ARCHIVE_EXT)
            }
        // Longer extensions must come first so a .tar.gz is never matched as a bare .gz
        assertTrue(
            "the two part extensions must precede the short ones",
            ARCHIVE_EXT.indexOf(".tar.gz") < ARCHIVE_EXT.indexOf(".gz"),
        )
    }

    // Every action that needs an argument must answer with a clear refusal instead of crashing
    @Test
    fun missingArgumentsAreRefused() {
        val list = archiveOp(JSONObject().put("action", "list"))
        assertFalse("list without a path must fail", list.ok)
        assertTrue(list.text.isNotBlank())
        val create = archiveOp(JSONObject().put("action", "create"))
        assertFalse("create without paths must fail", create.ok)
        assertTrue(create.text.isNotBlank())
    }

    // An unknown action falls back to extract and then complains about the missing path
    @Test
    fun unknownActionFallsBackToExtract() {
        val r = archiveOp(JSONObject().put("action", "sparkle"))
        assertFalse("an unknown action must not silently succeed", r.ok)
        assertTrue("the message must mention the missing path or the binary", r.text.isNotBlank())
    }
}