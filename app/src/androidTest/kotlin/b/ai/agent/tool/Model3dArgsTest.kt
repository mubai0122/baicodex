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
 * File: Model3dArgsTest.kt
 * Purpose: Pins the argument normalisation of the model3d tool, its schema shape and the
 * registration invariants the tool loop relies on: listed, labelled, blocked in plan mode
 * and always confirmed because writing a model file cannot be undone.
 */

package b.ai.agent.tool

import b.ai.core.cfg.app.AgentMode
import b.ai.device.model.Model3dConf
import b.ai.device.model.Model3dEnv
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import b.ai.agent.tool.exec.model3d
import b.ai.agent.tool.exec.modelEngine
import b.ai.agent.tool.exec.modelFormat
import b.ai.agent.tool.schema.model3dSchema
import b.ai.agent.tool.schema.params

class Model3dArgsTest {

    // Engine ids are case and whitespace insensitive, anything else is rejected
    @Test
    fun engineNormalisationIsCaseInsensitive() {
        assertEquals(Model3dEnv.MESH, modelEngine(" MESH "))
        assertEquals(Model3dEnv.BLENDER, modelEngine("Blender"))
        assertEquals(Model3dEnv.OPENSCAD, modelEngine("openscad"))
        assertEquals(Model3dEnv.CADQUERY, modelEngine("CadQuery"))
        assertNull(modelEngine(""))
        assertNull(modelEngine("freecad"))
    }

    // Format defaults to the first one the engine declares and rejects unknown extensions
    @Test
    fun formatFallsBackToFirstAndRejectsUnknown() {
        assertEquals("stl", modelFormat("", Model3dEnv.MESH))
        assertEquals("obj", modelFormat("OBJ", Model3dEnv.MESH))
        assertNull(modelFormat("step", Model3dEnv.MESH))
        assertEquals("step", modelFormat("step", Model3dEnv.CADQUERY))
        assertNull(modelFormat("glb", Model3dEnv.CADQUERY))
        assertEquals("3mf", modelFormat("3mf", Model3dEnv.OPENSCAD))
        assertNull(modelFormat("stl", "no-such-engine"))
    }

    // Every engine in the canonical list has a hint, a size label and at least one format
    @Test
    fun engineTableIsConsistent() {
        assertEquals(listOf("mesh", "blender", "openscad", "cadquery"), Model3dEnv.IDS)
        assertEquals(listOf("blender", "openscad", "cadquery"), Model3dEnv.OPTIONAL)
        for (id in Model3dEnv.IDS) {
            val e = Model3dEnv.engine(id)
            assertNotNull(e)
            assertTrue(e!!.formats.isNotEmpty())
            assertTrue(e.sizeText.isNotBlank())
            //Only the built-in mesh needs no probe and no install command
            if (id == Model3dEnv.MESH) assertTrue(e.probes.isEmpty() && e.installCmd.isEmpty())
            else assertTrue(e.probes.isNotEmpty() && e.installCmd.isNotBlank())
        }
        assertNull(Model3dEnv.engine("freecad"))
    }

    // The mirror rewrite touches only the URIs line and picks the right host per mirror id
    @Test
    fun mirrorCommandTargetsOnlyTheUrisLine() {
        val tuna = Model3dEnv.mirrorCmd(Model3dConf.MIRROR_TUNA)
        assertTrue(tuna.contains("mirrors.tuna.tsinghua.edu.cn/ubuntu-ports/"))
        assertTrue(tuna.contains("s#^URIs: .*#URIs:"))
        assertTrue(tuna.contains("ubuntu.sources"))
        val official = Model3dEnv.mirrorCmd(Model3dConf.MIRROR_OFFICIAL)
        assertTrue(official.contains("ports.ubuntu.com/ubuntu-ports/"))
        //Any unknown mirror id falls back to tuna, the same default the config uses
        assertEquals(tuna, Model3dEnv.mirrorCmd("unknown"))
    }

    // The schema emits the tool once with the action field and the modelling arguments
    @Test
    fun schemaDeclaresTheTool() {
        val arr = JSONArray()
        model3dSchema(arr)
        assertEquals(1, arr.length())
        val f = arr.getJSONObject(0).getJSONObject("function")
        assertEquals(Tools.MODEL3D, f.getString("name"))
        val params = f.getJSONObject("parameters")
        val props = params.getJSONObject("properties")
        assertTrue(props.has("action"))
        assertTrue(props.has("engine"))
        assertTrue(props.has("script"))
        assertTrue(props.has("ops"))
        assertTrue(props.has("format"))
        assertTrue(props.has("out"))
        val required = params.getJSONArray("required")
        assertEquals("action", required.getString(0))
    }

    // Only installed engines can be offered as the default, in canonical order
    @Test
    fun choosableKeepsInstalledEnginesInCanonicalOrder() {
        assertEquals(emptyList<String>(), Model3dEnv.choosable(emptyList()))
        assertEquals(listOf("mesh"), Model3dEnv.choosable(listOf("mesh")))
        assertEquals(listOf("mesh", "openscad"), Model3dEnv.choosable(listOf("openscad", "mesh")))
        assertEquals(
            listOf("mesh", "blender", "openscad", "cadquery"),
            Model3dEnv.choosable(listOf("cadquery", "openscad", "blender", "mesh")),
        )
        // Unknown ids never leak into the picker
        assertEquals(listOf("mesh"), Model3dEnv.choosable(listOf("mesh", "freecad")))
    }

    // The tail helper trims blank lines and states how many were dropped when the output is long
    @Test
    fun tailTrimsBlankLinesAndMarksSkippedOnes() {
        assertEquals("", Model3dEnv.tail(""))
        assertEquals("", Model3dEnv.tail("   \n\n  \n"))
        assertEquals("a\nb", Model3dEnv.tail(" a \n\nb\n"))
        val many = (1..40).joinToString("\n") { "line $it" }
        val cut = Model3dEnv.tail(many)
        assertTrue(cut.startsWith("… 16 lines skipped\n"))
        assertTrue(cut.endsWith("line 40"))
        assertTrue(!cut.contains("line 15"))
        assertEquals("line 40", cut.lines().last())
        // A custom window keeps exactly that many lines
        val small = Model3dEnv.tail(many, 5)
        assertTrue(small.startsWith("… 35 lines skipped\n"))
        assertEquals(6, small.lines().size)
    }

    // The CadQuery probe is a plain venv marker, not the bin/python symlink chain into the guest root
    @Test
    fun cadQueryProbeIsAPlainFile() {
        val probes = Model3dEnv.engine(Model3dEnv.CADQUERY)!!.probes
        assertEquals(listOf("root/cqenv/pyvenv.cfg"), probes)
    }

    // Removing the engine that is currently the default falls back to the built-in mesh
    @Test
    fun fallbackDefaultOnlyReplacesTheRemovedEngine() {
        assertEquals(Model3dEnv.MESH, Model3dEnv.fallbackDefault(Model3dEnv.BLENDER, Model3dEnv.BLENDER))
        assertEquals(Model3dEnv.BLENDER, Model3dEnv.fallbackDefault(Model3dEnv.BLENDER, Model3dEnv.OPENSCAD))
        assertEquals(Model3dEnv.MESH, Model3dEnv.fallbackDefault(Model3dEnv.MESH, Model3dEnv.MESH))
    }

    // Uninstalling an unknown engine or the built-in mesh is refused without touching the rootfs
    @Test
    fun uninstallRejectsUnknownAndMesh() {
        val unknown = Model3dEnv.uninstall("freecad")
        assertEquals(-1, unknown.code)
        assertTrue(unknown.out.contains("freecad"))
        val mesh = Model3dEnv.uninstall(Model3dEnv.MESH)
        assertEquals(-1, mesh.code)
        assertTrue(mesh.out.isNotBlank())
    }

    // Registration: listed, labelled, blocked in plan mode, ordinary risk and not force confirmed
    @Test
    fun toolIsRegisteredAndGuarded() {
        assertTrue(Tools.all.contains(Tools.MODEL3D))
        assertEquals("3D 建模", Tools.label(Tools.MODEL3D))
        assertEquals("model3d is high risk, not the extreme module flash", ToolRisk.HIGH, Tools.risk(Tools.MODEL3D))
        assertTrue("model3d may reuse an earlier allow", !Tools.alwaysConfirm(Tools.MODEL3D))
        val before = Tools.modeSrc
        try {
            Tools.modeSrc = { AgentMode.PLAN }
            assertTrue(!Tools.allowed(Tools.MODEL3D))
            Tools.modeSrc = { AgentMode.STANDARD }
            assertTrue(Tools.allowed(Tools.MODEL3D))
        } finally {
            Tools.modeSrc = before
        }
    }
}