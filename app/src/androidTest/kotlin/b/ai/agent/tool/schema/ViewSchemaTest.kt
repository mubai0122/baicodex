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

/**
 * File: ViewSchemaTest.kt
 * Purpose: Pins the svg_view argument table against the live tool surface.
 *
 * The model learns every field from this schema alone, so a renamed or missing key means the
 * render can never be steered the way the description promises. The assertions read the real
 * surface back, so a rename can not silently pass.
 */

package b.ai.agent.tool

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.agent.tool.schema.view.viewSchema

@RunWith(AndroidJUnit4::class)
class ViewSchemaTest {

    /** Pull the function object of one tool out of the whole surface. */
    private fun def(name: String): JSONObject? {
        val arr = Tools.allDefinitions()
        for (i in 0 until arr.length()) {
            val f = arr.optJSONObject(i)?.optJSONObject("function") ?: continue
            if (f.optString("name") == name) return f
        }
        return null
    }

    /** Property table of one tool. */
    private fun props(name: String): JSONObject? =
        def(name)?.optJSONObject("parameters")?.optJSONObject("properties")

    // The tool has to be visible in the surface, with the label settings shows
    @Test
    fun viewIsRegistered() {
        assertNotNull("svg_view must appear in the tool surface", def(Tools.VIEW))
        assertEquals("渲染并查看", Tools.label(Tools.VIEW))
    }

    // path is the only mandatory field, every other knob has a working default
    @Test
    fun pathIsTheOnlyRequiredParameter() {
        val params = def(Tools.VIEW)?.optJSONObject("parameters")
        assertNotNull(params)
        val required = params!!.optJSONArray("required")
        assertNotNull("svg_view needs a required list", required)
        assertEquals(1, required!!.length())
        assertEquals("path", required.optString(0))
    }

    // Every argument read by the executor must be advertised, none may be left implicit
    @Test
    fun everyExecutorArgumentIsAdvertised() {
        val p = props(Tools.VIEW)
        assertNotNull(p)
        listOf("path", "action", "mode", "max_side", "tall", "wait_ms", "out").forEach {
            assertTrue("svg_view is missing the $it property", p!!.has(it))
        }
        assertEquals("string", p!!.optJSONObject("path")?.optString("type"))
        assertEquals("boolean", p.optJSONObject("tall")?.optString("type"))
        assertEquals("integer", p.optJSONObject("max_side")?.optString("type"))
        assertEquals("integer", p.optJSONObject("wait_ms")?.optString("type"))
    }

    // The two enums have to be spelled out verbatim, guessing the value would fail the call
    @Test
    fun enumsAreSpelledOut() {
        val p = props(Tools.VIEW)!!
        val action = p.optJSONObject("action")?.optJSONArray("enum")
        val mode = p.optJSONObject("mode")?.optJSONArray("enum")
        assertNotNull("action enum missing", action)
        assertNotNull("mode enum missing", mode)
        assertEquals(listOf("svg", "html"), action!!.strings())
        assertEquals(listOf("phone", "pc"), mode!!.strings())
    }

    // The description has to say what comes back: a picture the reply must be based on
    @Test
    fun descriptionTellsTheModelToLookAtThePicture() {
        val d = def(Tools.VIEW)?.optString("description").orEmpty()
        assertTrue("description must be substantial", d.length > 20)
        listOf("PNG", "图片", "溢出", "重叠").forEach {
            assertTrue("description should mention $it", d.contains(it))
        }
    }

    // The html only knobs have to say they are html only, otherwise the model sets mode on an svg
    @Test
    fun htmlOnlyKnobsAreMarkedAsSuch() {
        val p = props(Tools.VIEW)!!
        listOf("mode", "tall", "wait_ms").forEach {
            val d = p.optJSONObject(it)?.optString("description").orEmpty()
            assertTrue("$it must say it is html only", d.contains("html"))
        }
        val svgOnly = p.optJSONObject("max_side")?.optString("description").orEmpty()
        assertTrue("max_side must say it is svg only", svgOnly.contains("svg"))
    }

    // The schema builder itself emits exactly one definition and never throws
    @Test
    fun builderEmitsOneDefinition() {
        val arr = JSONArray()
        viewSchema(arr)
        assertEquals(1, arr.length())
        assertEquals(Tools.VIEW, arr.getJSONObject(0).getJSONObject("function").getString("name"))
    }

    /** Read a JSON array of strings into a plain list for equality checks. */
    private fun JSONArray.strings(): List<String> = (0 until length()).map { optString(it) }
}