/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-12
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Instrumented tests for the backup tool: registration (list / label / risk / plan-mode gating
 * / definition payload) and the real disk round trip list -> show -> restore. The workspace is
 * redirected to a scratch directory so no user file is ever touched.
 */

package b.ai.agent.tool

import b.ai.core.cfg.app.AgentMode
import b.ai.core.cfg.app.Cfg
import b.ai.core.data.backup.Backups
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import b.ai.agent.tool.exec.device.backup
import b.ai.agent.tool.schema.fn

class BackupToolTest {

    private var wsBefore = ""
    private var manualBefore = false
    private lateinit var root: File

    @Before
    fun setUp() {
        // Redirect the workspace to a scratch directory: backups live under it, nothing real is touched.
        wsBefore = Cfg.sessionWorkspace
        manualBefore = Cfg.sessionWsManual
        root = File(System.getProperty("java.io.tmpdir"), "bai-bk-${System.nanoTime()}").apply { mkdirs() }
        Cfg.sessionWorkspace = root.absolutePath
        Cfg.sessionWsManual = true
    }

    @After
    fun tearDown() {
        Cfg.sessionWorkspace = wsBefore
        Cfg.sessionWsManual = manualBefore
        runCatching { root.deleteRecursively() }
    }

    // The tool must be registered, labelled and treated as high risk.
    @Test
    fun toolIsRegistered() {
        assertTrue("backup missing from Tools.all", Tools.all.contains(Tools.BACKUP))
        assertEquals("backup", Tools.BACKUP)
        // Every tool is high risk, and only the root module flash is extreme
        assertEquals(ToolRisk.HIGH, Tools.risk(Tools.BACKUP))
        assertFalse("backup may reuse a stored allow", Tools.alwaysConfirm(Tools.BACKUP))
        assertTrue("label must not fall back to the raw name", Tools.label(Tools.BACKUP) != Tools.BACKUP)
    }

    // Listing an empty workspace is a normal answer, not a failure.
    @Test
    fun emptyListIsNotAnError() {
        val r = Tools.execute(Tools.BACKUP, JSONObject().put("action", "list"))
        assertTrue(r.ok)
        assertTrue(r.text.contains("还没有任何备份"))
    }

    // A snapshot written by the engine must be listable and readable through the tool.
    @Test
    fun listAndShowRoundTrip() {
        val target = File(root, "note.txt")
        target.writeText("line one\n")
        // This is exactly what edit_file does before changing a file.
        Backups.onEdit(target.absolutePath, "line one\n", "line one\nline two\n")

        val list = Tools.execute(Tools.BACKUP, JSONObject().put("action", "list"))
        assertTrue(list.ok)
        assertTrue("list must show the snapshot path", list.text.contains("note.txt"))
        assertTrue("list must show the kind", list.text.contains(Backups.KIND_EDIT))

        val show = Tools.execute(
            Tools.BACKUP, JSONObject().put("action", "show").put("path", target.absolutePath)
        )
        assertTrue("show failed: ${show.text}", show.ok)
        assertTrue("show must return the snapshot body", show.text.contains("line one"))
    }

    // Restore must write the snapshot content back onto the original path.
    @Test
    fun restoreWritesSnapshotBack() {
        val target = File(root, "restore.txt")
        target.writeText("original\n")
        Backups.onEdit(target.absolutePath, "original\n", "changed\n")
        target.writeText("changed\n")

        val r = Tools.execute(
            Tools.BACKUP, JSONObject().put("action", "restore").put("path", target.absolutePath)
        )
        assertTrue("restore failed: ${r.text}", r.ok)
        assertEquals("original\n", target.readText())
    }

    // Restore by explicit id must hit the same snapshot as restore by path.
    @Test
    fun restoreByIdMatchesPathLookup() {
        val target = File(root, "byid.txt")
        target.writeText("v1\n")
        Backups.onEdit(target.absolutePath, "v1\n", "v2\n")
        val entry = Backups.list(Backups.KIND_EDIT, 10).first { it.path == target.absolutePath }

        target.writeText("v9\n")
        val r = Tools.execute(
            Tools.BACKUP, JSONObject().put("action", "restore").put("id", entry.dir.name)
        )
        assertTrue("restore by id failed: ${r.text}", r.ok)
        assertEquals("v1\n", target.readText())
    }

    // Unknown action and unknown id must fail with actionable text.
    @Test
    fun badActionAndUnknownIdFail() {
        val bad = Tools.execute(Tools.BACKUP, JSONObject().put("action", "nuke"))
        assertFalse(bad.ok)
        assertTrue(bad.text.contains("list / show / restore"))

        val miss = Tools.execute(
            Tools.BACKUP, JSONObject().put("action", "show").put("id", "no-such-id")
        )
        assertFalse(miss.ok)
        assertTrue(miss.text.contains("没找到对应快照"))
    }

    // The backup definition must appear exactly once and document the restore action.
    @Test
    fun definitionIsPresentOnce() {
        val arr = Tools.allDefinitions()
        val names = ArrayList<String>()
        var hits = 0
        for (i in 0 until arr.length()) {
            val fn = arr.getJSONObject(i).getJSONObject("function")
            val name = fn.optString("name")
            names.add(name)
            if (name == Tools.BACKUP) {
                hits++
                assertTrue("description must mention restore", fn.optString("description").contains("restore"))
                val props = fn.getJSONObject("parameters").getJSONObject("properties")
                assertTrue("missing action param", props.has("action"))
                assertTrue("missing id param", props.has("id"))
                assertTrue("missing path param", props.has("path"))
            }
        }
        assertEquals("backup defined more than once", 1, hits)
        assertEquals("duplicate tool names", names.size, names.toSet().size)
    }

    // Plan mode forbids on-disk changes, so the tool must disappear there.
    @Test
    fun planModeBlocksBackup() {
        val before = Tools.modeSrc
        try {
            Tools.modeSrc = { AgentMode.PLAN }
            assertFalse("plan mode must block backup", Tools.allowed(Tools.BACKUP))
            Tools.modeSrc = { AgentMode.STANDARD }
            assertTrue("standard mode must allow backup", Tools.allowed(Tools.BACKUP))
        } finally {
            Tools.modeSrc = before
        }
    }
}