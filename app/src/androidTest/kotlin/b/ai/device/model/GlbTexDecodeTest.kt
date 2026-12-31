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
 * Instrumented tests for the base colour texture reader of the native model decoder.
 *
 * Image decoding runs on the CPU before any surface exists, so a glb with an embedded png or a
 * gltf pointing at a base64 uri can be checked through the info snapshot alone. Each fixture is
 * built byte by byte in the test so the container layout stays visible instead of shipping blobs.
 */

package b.ai.device.model

import android.graphics.Bitmap
import android.graphics.Color
import android.util.Base64
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import b.ai.native.model.ModelGl
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

@RunWith(AndroidJUnit4::class)
class GlbTexDecodeTest {

    private val ctx = InstrumentationRegistry.getInstrumentation().targetContext

    // Binary chunk layout: positions at 0, uvs at 36, indices at 60, the image blob at 68
    private val uvOffset = 36
    private val idxOffset = 60
    private val imageOffset = 68

    // One triangle with uvs, the smallest primitive a texture can be attached to
    private val positions = floatArrayOf(0f, 0f, 0f, 1f, 0f, 0f, 0f, 1f, 0f)
    private val uvs = floatArrayOf(0f, 0f, 1f, 0f, 0f, 1f)
    private val indices = shortArrayOf(0, 1, 2)

    // Encodes a solid colour square as png, the platform encoder is the only png source here
    private fun png(): ByteArray {
        val bmp = Bitmap.createBitmap(2, 2, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(Color.rgb(200, 40, 40))
        val out = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        return out.toByteArray()
    }

    // Pads a chunk with the filler byte up to the four byte boundary glb requires
    private fun pad(bytes: ByteArray, filler: Byte): ByteArray {
        val extra = (4 - bytes.size % 4) % 4
        return bytes + ByteArray(extra) { filler }
    }

    // Gltf json of the fixture, the image section only appears when a texture is requested
    private fun gltfJson(imageLen: Int, textured: Boolean): String {
        val views = mutableListOf(
            """{"buffer":0,"byteOffset":0,"byteLength":36}""",
            """{"buffer":0,"byteOffset":$uvOffset,"byteLength":24}""",
            """{"buffer":0,"byteOffset":$idxOffset,"byteLength":6}""",
        )
        val pbr = StringBuilder("""{"baseColorFactor":[1,1,1,1]""")
        val parts = StringBuilder()
        // The texture list is only emitted when the primitive actually samples one
        if (textured) {
            views.add("""{"buffer":0,"byteOffset":$imageOffset,"byteLength":$imageLen}""")
            pbr.append(""","baseColorTexture":{"index":0}""")
            parts.append(""","textures":[{"source":0,"sampler":0}]""")
            parts.append(""","samplers":[{"wrapS":33071,"wrapT":33071}]""")
            parts.append(""","images":[{"bufferView":3,"mimeType":"image/png"}]""")
        }
        pbr.append("}")
        val body = binChunk(if (textured) ByteArray(imageLen) else ByteArray(0), textured)
        return """{"asset":{"version":"2.0"},"scene":0,"scenes":[{"nodes":[0]}],""" +
            """"nodes":[{"mesh":0}],""" +
            """"meshes":[{"primitives":[{"attributes":{"POSITION":0,"TEXCOORD_0":1},""" +
            """"indices":2,"material":0}]}],""" +
            """"materials":[{"pbrMetallicRoughness":$pbr$parts}],""" +
            """"bufferViews":[${views.joinToString(",")}],""" +
            """"accessors":[""" +
            """{"bufferView":0,"componentType":5126,"count":3,"type":"VEC3",""" +
            """"min":[0,0,0],"max":[1,1,0]},""" +
            """{"bufferView":1,"componentType":5126,"count":3,"type":"VEC2"},""" +
            """{"bufferView":2,"componentType":5123,"count":3,"type":"SCALAR"}],""" +
            """"buffers":[{"byteLength":${body.size}}]}"""
    }

    // Binary chunk: positions, uvs, indices, then the optional image blob
    private fun binChunk(image: ByteArray, textured: Boolean): ByteArray {
        val body = ByteBuffer.allocate(imageOffset).order(ByteOrder.LITTLE_ENDIAN)
        for (p in positions) body.putFloat(p)
        for (u in uvs) body.putFloat(u)
        for (i in indices) body.putShort(i)
        // The index block ends at 66, two filler bytes keep the image blob aligned
        body.putShort(0)
        val head = body.array()
        return pad(if (textured) head + image else head, 0)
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

    // Builds one glb on disk, the image blob is only embedded when a texture is requested
    private fun glb(name: String, image: ByteArray, textured: Boolean): File {
        val f = File(ctx.cacheDir, name)
        f.writeBytes(assemble(gltfJson(image.size, textured), binChunk(image, textured)))
        return f
    }

    // Opens a model and reads its info snapshot while the file is still on disk
    private fun infoOf(file: File, engine: String = GlbEngines.OPENGL): JSONObject {
        val h = ModelGl.open(file.absolutePath, engine, 42, 135)
        try {
            return JSONObject(ModelGl.info(h))
        } finally {
            ModelGl.close(h)
        }
    }

    @Test
    fun anEmbeddedPngIsDecodedIntoOneTexture() {
        val f = glb("tex.glb", png(), true)
        try {
            val info = infoOf(f)
            assertEquals(1, info.optInt("tris"))
            assertEquals(1, info.optInt("parts"))
            assertEquals(1, info.optInt("texs"))
            assertEquals("", info.optString("err"))
        } finally {
            f.delete()
        }
    }

    @Test
    fun theVulkanTierReportsTheSameTextureCount() {
        val f = glb("texvk.glb", png(), true)
        try {
            val info = infoOf(f, "vulkan")
            assertEquals("vulkan", info.optString("engine"))
            assertEquals(1, info.optInt("texs"))
        } finally {
            f.delete()
        }
    }

    @Test
    fun aGltfWithADataUriImageIsDecodedAsWell() {
        // The gltf form keeps the pixel source out of the container, the payload is a data uri
        val bin = binChunk(ByteArray(0), false)
        val uri = "data:image/png;base64," + Base64.encodeToString(png(), Base64.NO_WRAP)
        val json = gltfJson(0, false)
            .replace(
                """"buffers":[{"byteLength":${bin.size}}]""",
                """"buffers":[{"byteLength":${bin.size},"uri":"data:application/octet-stream;base64,""" +
                    Base64.encodeToString(bin, Base64.NO_WRAP) + """}],""" +
                    """"images":[{"uri":"$uri"}],""" +
                    """"textures":[{"source":0}],"samplers":[{"wrapS":10497,"wrapT":10497}]"""
            )
            .replace(
                """"baseColorFactor":[1,1,1,1]""",
                """"baseColorFactor":[1,1,1,1],"baseColorTexture":{"index":0}"""
            )
        val f = File(ctx.cacheDir, "tex.gltf")
        f.writeText(json)
        try {
            val info = infoOf(f)
            assertEquals(1, info.optInt("tris"))
            assertEquals(1, info.optInt("texs"))
            assertEquals("", info.optString("err"))
        } finally {
            f.delete()
        }
    }

    @Test
    fun aModelWithoutTextureReportsZeroTextures() {
        val f = glb("flat.glb", ByteArray(0), false)
        try {
            val info = infoOf(f)
            assertEquals(1, info.optInt("tris"))
            assertEquals(0, info.optInt("texs"))
            assertEquals("", info.optString("err"))
        } finally {
            f.delete()
        }
    }

    @Test
    fun anUndecodableImageKeepsThePrimitiveAndDropsTheTexture() {
        // Garbage behind an image/png mime type drops the texture instead of the whole model
        val f = glb("badtex.glb", "not an image at all".toByteArray(), true)
        try {
            val info = infoOf(f)
            assertEquals("", info.optString("err"))
            assertEquals(1, info.optInt("tris"))
            assertEquals(0, info.optInt("texs"))
        } finally {
            f.delete()
        }
    }
}