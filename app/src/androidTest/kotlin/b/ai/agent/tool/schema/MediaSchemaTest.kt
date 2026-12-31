/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-17
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

// Instrumented tests for the render_media tool surface.
// A tool the model cannot see the schema of is a tool it will not call correctly, so the
// registration has to be verified from the outside: whole definitions list, by name.
package b.ai.agent.tool

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.agent.tool.schema.mediaSchema
import b.ai.agent.tool.schema.params

@RunWith(AndroidJUnit4::class)
class MediaSchemaTest {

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

    @Test
    fun renderMediaIsRegistered() {
        assertNotNull("render_media must appear in the tool surface", def(Tools.RENDER_MEDIA))
    }

    @Test
    fun formatIsTheOnlyRequiredParameter() {
        val params = def(Tools.RENDER_MEDIA)?.optJSONObject("parameters")
        assertNotNull(params)
        val required = params!!.optJSONArray("required")
        assertNotNull("render_media needs a required list", required)
        assertEquals(1, required!!.length())
        assertEquals("format", required.optString(0))
    }

    @Test
    fun everyDocumentedParameterExists() {
        val p = props(Tools.RENDER_MEDIA)
        assertNotNull(p)
        listOf("format", "width", "height", "fps", "script", "ops", "out", "font").forEach {
            assertTrue("render_media is missing the $it property", p!!.has(it))
        }
        assertEquals("array", p!!.optJSONObject("ops")?.optString("type"))
    }

    @Test
    fun descriptionNamesTheOpVocabulary() {
        val d = def(Tools.RENDER_MEDIA)?.optString("description").orEmpty()
        // A model with no other documentation must be able to write a script from this text
        listOf("clear", "rect", "round_rect", "circle", "ring", "line", "polygon",
            "gradient_linear", "gradient_radial", "blur", "rotate", "text", "frame",
            "audio", "tone", "echo", "master").forEach {
            assertTrue("description should document the $it op", d.contains(it))
        }
    }

    @Test
    fun descriptionExplainsColoursFramesAndAudio() {
        val d = def(Tools.RENDER_MEDIA)?.optString("description").orEmpty()
        assertTrue("must mention the hex colour spelling", d.contains("#RRGGBB"))
        assertTrue("must explain the frame op", d.contains("frame"))
        assertTrue("must explain mp4 muxing the audio track", d.contains("mp4"))
    }

    @Test
    fun toolIsCallableInPlanMode() {
        // Writing an artifact to disk must never happen silently in plan mode
        assertTrue(Tools.PLAN_OFF.contains(Tools.RENDER_MEDIA))
    }

    @Test
    fun toolHasAHumanLabel() {
        val label = Tools.label(Tools.RENDER_MEDIA)
        assertTrue("label must not fall back to the raw name", label.isNotBlank())
        assertFalse(label == Tools.RENDER_MEDIA)
    }

    @Test
    fun toolAppearsInTheEnabledList() {
        assertTrue(
            "render_media must be offered on every build so the model gets an explanation" +
                " instead of a missing tool",
            Tools.all.contains(Tools.RENDER_MEDIA)
        )
    }

    @Test
    fun mediaSchemaIsAlsoUsableDirectly() {
        // Guards the schema helper itself: an empty array in must produce one entry out
        val arr = JSONArray()
        mediaSchema(arr)
        assertEquals(1, arr.length())
        val f = arr.optJSONObject(0)?.optJSONObject("function")
        assertNotNull(f)
        assertEquals(Tools.RENDER_MEDIA, f!!.optString("name"))
    }
}