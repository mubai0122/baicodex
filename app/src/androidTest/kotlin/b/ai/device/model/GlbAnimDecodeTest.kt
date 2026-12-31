/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-31
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Instrumented tests for the animation strip of the native model decoder.
 *
 * Clip parsing runs before a surface exists, so the playback snapshot of the pipeline already
 * reports what the loader kept: the clip count, the name and the duration. Every fixture is
 * written byte by byte so the container layout of the animation accessors stays readable.
 */

package b.ai.device.model

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import b.ai.native.model.ModelGl
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

@RunWith(AndroidJUnit4::class)
class GlbAnimDecodeTest {

    private val ctx = InstrumentationRegistry.getInstrumentation().targetContext

    // Binary chunk layout: positions at 0, indices at 36, key times at 44, key values at 52
    private val timesOffset = 44
    private val valuesOffset = 52
    private val binSize = 76

    // One triangle, the smallest mesh an animation channel can drive
    private val positions = floatArrayOf(0f, 0f, 0f, 1f, 0f, 0f, 0f, 1f, 0f)
    private val indices = shortArrayOf(0, 1, 2)

    // Two keys, a zero second and a one second key, so the clip duration is one second
    private val times = floatArrayOf(0f, 1f)
    private val translations = floatArrayOf(0f, 0f, 0f, 1f, 0f, 0f)

    // Binary chunk of the fixture, the index block is padded up to the key time block
    private fun binChunk(): ByteArray {
        val body = ByteBuffer.allocate(binSize).order(ByteOrder.LITTLE_ENDIAN)
        for (p in positions) body.putFloat(p)
        for (i in indices) body.putShort(i)
        // The index block ends at 42, two filler bytes align the key times to the four byte grid
        body.putShort(0)
        for (t in times) body.putFloat(t)
        for (v in translations) body.putFloat(v)
        return body.array()
    }

    // Gltf json of the fixture, the animation section is spliced in by the caller. A morph
    // target list only appears when the fixture drives a weights channel, because the channel
    // validation of the parser counts one value per target.
    private fun gltfJson(animations: String, morph: Boolean = false): String {
        val target = if (morph) ""","targets":[{"POSITION":0}]""" else ""
        val targets = if (morph) ""","weights":[0]""" else ""
        return """{"asset":{"version":"2.0"},"scene":0,"scenes":[{"nodes":[0]}],""" +
            """"nodes":[{"mesh":0}],""" +
            """"meshes":[{"primitives":[{"attributes":{"POSITION":0},"indices":1$target}]$targets}],""" +
            """"bufferViews":[""" +
            """{"buffer":0,"byteOffset":0,"byteLength":36},""" +
            """{"buffer":0,"byteOffset":36,"byteLength":6},""" +
            """{"buffer":0,"byteOffset":$timesOffset,"byteLength":8},""" +
            """{"buffer":0,"byteOffset":$valuesOffset,"byteLength":24}],""" +
            """"accessors":[""" +
            """{"bufferView":0,"componentType":5126,"count":3,"type":"VEC3",""" +
            """"min":[0,0,0],"max":[1,1,0]},""" +
            """{"bufferView":1,"componentType":5123,"count":3,"type":"SCALAR"},""" +
            """{"bufferView":2,"componentType":5126,"count":2,"type":"SCALAR",""" +
            """"min":[0],"max":[1]},""" +
            """{"bufferView":3,"componentType":5126,"count":2,"type":"VEC3"}],""" +
            """"buffers":[{"byteLength":$binSize}]""" +
            animations + targets + "}"
    }

    // Pads a chunk with the filler byte up to the four byte boundary glb requires
    private fun pad(bytes: ByteArray, filler: Byte): ByteArray {
        val extra = (4 - bytes.size % 4) % 4
        return bytes + ByteArray(extra) { filler }
    }

    // Wraps json and the binary chunk into a container, the bin chunk is always present
    private fun assemble(json: String, bin: ByteArray): ByteArray {
        val jsonBytes = pad(json.toByteArray(Charsets.UTF_8), ' '.code.toByte())
        val head = ByteBuffer.allocate(20).order(ByteOrder.LITTLE_ENDIAN)
        head.putInt(0x46546C67)
        head.putInt(2)
        head.putInt(12 + 8 + jsonBytes.size + 8 + bin.size)
        head.putInt(jsonBytes.size)
        head.putInt(0x4E4F534A)
        val mid = ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN)
        mid.putInt(bin.size)
        mid.putInt(0x004E4942)
        return head.array() + jsonBytes + mid.array() + bin
    }

    // Writes one fixture glb with the given animation section and returns the file
    private fun glb(name: String, animations: String, morph: Boolean = false): File {
        val f = File(ctx.cacheDir, name)
        f.writeBytes(assemble(gltfJson(animations, morph), binChunk()))
        return f
    }

    // Opens a model and reads its playback snapshot while the file is still on disk
    private fun animOf(file: File, engine: String = GlbEngines.OPENGL): JSONObject {
        val h = ModelGl.open(file.absolutePath, engine, 42, 135)
        try {
            return JSONObject(ModelGl.animInfo(h))
        } finally {
            ModelGl.close(h)
        }
    }

    // One clip with a translation channel, the name and the last key time define the timeline
    private val oneClip =
        ""","animations":[{"name":"spin","channels":[""" +
            """{"sampler":0,"target":{"node":0,"path":"translation"}}],""" +
            """"samplers":[{"input":2,"output":3,"interpolation":"LINEAR"}]}]"""

    @Test
    fun anEmbeddedClipIsReportedWithItsNameAndDuration() {
        val f = glb("anim.glb", oneClip)
        try {
            val o = animOf(f)
            assertEquals(1, o.optInt("clips"))
            assertEquals("spin", o.optString("name"))
            assertEquals(1f, o.optDouble("duration", 0.0).toFloat(), 0.001f)
            // Nothing has drawn yet, the playhead sits at the first frame and is not running
            assertEquals(0f, o.optDouble("time", -1.0).toFloat(), 0.001f)
            assertFalse(o.optBoolean("playing", true))
        } finally {
            f.delete()
        }
    }

    @Test
    fun theVulkanTierReportsTheSameClip() {
        val f = glb("animvk.glb", oneClip)
        try {
            val o = animOf(f, "vulkan")
            assertEquals(1, o.optInt("clips"))
            assertEquals(1f, o.optDouble("duration", 0.0).toFloat(), 0.001f)
        } finally {
            f.delete()
        }
    }

    @Test
    fun aTwoClipFileReportsBothClips() {
        // The second clip drives the scale path of the same node over the same key accessors
        val two = oneClip.removeSuffix("]") +
            """,{"name":"grow","channels":[""" +
            """{"sampler":0,"target":{"node":0,"path":"scale"}}],""" +
            """"samplers":[{"input":2,"output":3,"interpolation":"LINEAR"}]}]"""
        val f = glb("two.glb", two)
        try {
            val o = animOf(f)
            assertEquals(2, o.optInt("clips"))
            // The previewer plays the first clip of the file
            assertEquals("spin", o.optString("name"))
        } finally {
            f.delete()
        }
    }

    @Test
    fun aMorphOnlyChannelLeavesNoPlayableClip() {
        // A weights channel carries one value per morph target, the loader drops it as unusable
        val morph = ""","animations":[{"name":"blink","channels":[""" +
            """{"sampler":0,"target":{"node":0,"path":"weights"}}],""" +
            """"samplers":[{"input":2,"output":3,"interpolation":"LINEAR"}]}]"""
        val f = glb("morph.glb", morph, morph = true)
        try {
            val o = animOf(f)
            assertEquals(0, o.optInt("clips"))
            assertEquals("", o.optString("name"))
            assertEquals(0f, o.optDouble("duration", -1.0).toFloat(), 0.001f)
        } finally {
            f.delete()
        }
    }

    @Test
    fun anAnimationFreeModelReportsZeroClips() {
        val f = glb("still.glb", "")
        try {
            val o = animOf(f)
            assertEquals(0, o.optInt("clips"))
            assertFalse(o.optBoolean("playing", true))
        } finally {
            f.delete()
        }
    }

    @Test
    fun aClosedHandleReportsAnEmptyClipAndIgnoresControl() {
        // The host relies on the no-op contract so a missing kernel never crashes the timeline
        val o = JSONObject(ModelGl.animInfo(0L))
        assertEquals(0, o.optInt("clips"))
        assertFalse(o.optBoolean("playing", true))
        ModelGl.anim(0L, true, true, 0.5f)
    }
}