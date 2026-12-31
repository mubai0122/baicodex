/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-30
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Instrumented tests for the native model decoder behind the wired render tiers.
 *
 * Decoding runs without a GL surface, so the tests only need a file on disk. Every rejection path
 * has to leave a readable reason in the info snapshot instead of an empty scene, because the host
 * shows that reason when the WebView page takes the model over.
 */

package b.ai.device.model

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import b.ai.native.model.ModelGl
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class GlbNativeParseTest {

    private val ctx = InstrumentationRegistry.getInstrumentation().targetContext

    // One triangle ascii stl, the smallest model the stl reader accepts
    private val asciiStl =
        """solid tri
facet normal 0 0 1
outer loop
vertex 0 0 0
vertex 1 0 0
vertex 0 1 0
endloop
endfacet
endsolid tri
"""

    private fun write(name: String, text: String): File {
        val f = File(ctx.cacheDir, name)
        f.writeText(text)
        return f
    }

    @Test
    fun asciiStlIsDecodedIntoOneTriangle() {
        val f = write("tri.stl", asciiStl)
        val h = ModelGl.open(f.absolutePath, GlbEngines.OPENGL, 42, 135)
        try {
            assertTrue(h != 0L)
            val info = JSONObject(ModelGl.info(h))
            assertEquals(1, info.optInt("tris"))
            assertEquals(1, info.optInt("parts"))
            assertEquals("", info.optString("err"))
        } finally {
            ModelGl.close(h)
            f.delete()
        }
    }

    @Test
    fun binaryStlIsDecodedIntoTheSameTriangleCount() {
        val facets = 2
        val buf = java.nio.ByteBuffer.allocate(84 + facets * 50).order(java.nio.ByteOrder.LITTLE_ENDIAN)
        // The facet count lives at offset 80 of the 84 byte header
        buf.position(80)
        buf.putInt(facets)
        for (i in 0 until facets) {
            buf.putFloat(0f).putFloat(0f).putFloat(1f)
            buf.putFloat(0f).putFloat(0f).putFloat(0f)
            buf.putFloat(1f).putFloat(0f).putFloat(0f)
            buf.putFloat(0f).putFloat(1f).putFloat(0f)
            buf.putShort(0)
        }
        val f = File(ctx.cacheDir, "two.stl")
        f.writeBytes(buf.array())
        val h = ModelGl.open(f.absolutePath, GlbEngines.OPENES, 42, 135)
        try {
            val info = JSONObject(ModelGl.info(h))
            assertEquals(2, info.optInt("tris"))
            assertEquals("openes", info.optString("engine"))
        } finally {
            ModelGl.close(h)
            f.delete()
        }
    }

    @Test
    fun anUnreadableFileReportsItsReasonInsteadOfAnEmptyScene() {
        val f = write("broken.stl", "this is not a model")
        val h = ModelGl.open(f.absolutePath, GlbEngines.OPENGL, 42, 135)
        try {
            val info = JSONObject(ModelGl.info(h))
            assertEquals(false, info.optBoolean("ok"))
            assertTrue(info.optString("err").isNotEmpty())
            assertEquals(0, info.optInt("tris"))
        } finally {
            ModelGl.close(h)
            f.delete()
        }
    }

    @Test
    fun anUnknownExtensionIsRejectedWithItsOwnMessage() {
        val f = write("model.ply", asciiStl)
        val h = ModelGl.open(f.absolutePath, GlbEngines.OPENGL, 42, 135)
        try {
            val info = JSONObject(ModelGl.info(h))
            assertEquals(false, info.optBoolean("ok"))
            assertTrue(info.optString("err").isNotEmpty())
        } finally {
            ModelGl.close(h)
            f.delete()
        }
    }

    @Test
    fun theTierDecidesTheContextThatIsRequested() {
        val f = write("tri2.stl", asciiStl)
        // The vulkan tier has its own pipeline now, the scene reports that backend
        val vk = ModelGl.open(f.absolutePath, "vulkan", 42, 135)
        try {
            assertEquals("vulkan", JSONObject(ModelGl.info(vk)).optString("engine"))
        } finally {
            ModelGl.close(vk)
        }
        // An id without a backend folds onto the GLES pipeline
        val gl = ModelGl.open(f.absolutePath, "metal", 42, 135)
        try {
            assertEquals("opengl", JSONObject(ModelGl.info(gl)).optString("engine"))
        } finally {
            ModelGl.close(gl)
            f.delete()
        }
    }

    @Test
    fun theVulkanTierDecodesAndReportsTheSameGeometry() {
        val f = write("tri3.stl", asciiStl)
        val h = ModelGl.open(f.absolutePath, "vulkan", 42, 135)
        try {
            val info = JSONObject(ModelGl.info(h))
            assertEquals(1, info.optInt("tris"))
            assertEquals(1, info.optInt("parts"))
            // The model decodes before any surface exists, the err field stays empty
            assertEquals("", info.optString("err"))
        } finally {
            ModelGl.close(h)
            f.delete()
        }
    }

    @Test
    fun aZeroHandleIsRejectedByEveryCall() {
        // The host relies on the no-op contract so a missing kernel never crashes the viewer
        assertEquals("场景不可用", ModelGl.attach(0L, android.view.Surface(android.graphics.SurfaceTexture(0)), 10, 10))
        ModelGl.close(0L)
        ModelGl.detach(0L)
        ModelGl.resize(0L, 10, 10)
        ModelGl.orbit(0L, 1f, 1f)
        ModelGl.zoom(0L, 1.1f)
        ModelGl.reset(0L)
        assertEquals("", ModelGl.info(0L))
    }
}