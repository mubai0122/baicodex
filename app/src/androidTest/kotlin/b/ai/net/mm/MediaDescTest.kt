/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-18
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Instrumented tests for the attachment describer used when the main model has no image input.
 *
 * The contract these lock down: every attachment class maps to the right content part shape,
 * unusable files are dropped instead of poisoning the request, and an empty attachment set
 * never reaches the network.
 */

package b.ai.net.mm

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import b.ai.net.mm.meta.MediaDesc

@RunWith(AndroidJUnit4::class)
class MediaDescTest {

    private lateinit var dir: File

    @Before
    fun setUp() {
        dir = File(
            InstrumentationRegistry.getInstrumentation().targetContext.cacheDir,
            "mediadesc-${System.nanoTime()}"
        ).apply { mkdirs() }
        MediaDesc.clear()
    }

    @After
    fun tearDown() {
        dir.deleteRecursively()
        MediaDesc.clear()
    }

    private fun sample(name: String, bytes: IntArray = intArrayOf(1, 2, 3)): String {
        val f = File(dir, name)
        f.writeBytes(bytes.map { it.toByte() }.toByteArray())
        return f.absolutePath
    }

    @Test
    fun extensionsMapToTheThreeMediaClasses() {
        assertEquals(MediaDesc.Kind.IMAGE, MediaDesc.kindOf("/x/a.JPG"))
        assertEquals(MediaDesc.Kind.IMAGE, MediaDesc.kindOf("/x/a.webp"))
        assertEquals(MediaDesc.Kind.AUDIO, MediaDesc.kindOf("/x/a.mp3"))
        assertEquals(MediaDesc.Kind.VIDEO, MediaDesc.kindOf("/x/a.mp4"))
        assertEquals(MediaDesc.Kind.OTHER, MediaDesc.kindOf("/x/a.txt"))
        assertEquals(MediaDesc.Kind.OTHER, MediaDesc.kindOf("/x/noext"))
    }

    @Test
    fun anImageBecomesAnImageUrlDataPart() {
        val p = MediaDesc.partOf(sample("a.jpg"))
        assertNotNull(p)
        assertEquals("image_url", p!!.optString("type"))
        val url = p.optJSONObject("image_url")!!.optString("url")
        assertTrue(url.startsWith("data:image/jpeg;base64,"))
    }

    @Test
    fun anAudioFileBecomesAnInputAudioPart() {
        val p = MediaDesc.partOf(sample("a.mp3"))
        assertNotNull(p)
        assertEquals("input_audio", p!!.optString("type"))
        val ia = p.optJSONObject("input_audio")!!
        assertEquals("mp3", ia.optString("format"))
        assertTrue(ia.optString("data").isNotEmpty())
    }

    @Test
    fun m4aAudioIsLabeledAsMp3ForTheWireFormat() {
        val p = MediaDesc.partOf(sample("a.m4a"))
        assertEquals("mp3", p!!.optJSONObject("input_audio")!!.optString("format"))
    }

    @Test
    fun aVideoBecomesAVideoUrlDataPart() {
        val p = MediaDesc.partOf(sample("a.mp4"))
        assertNotNull(p)
        assertEquals("video_url", p!!.optString("type"))
        assertTrue(p.optJSONObject("video_url")!!.optString("url").startsWith("data:video/mp4;base64,"))
    }

    @Test
    fun nonMediaMissingEmptyAndOversizedFilesAreRejected() {
        assertNull(MediaDesc.partOf(sample("a.txt")))
        assertNull(MediaDesc.partOf(File(dir, "missing.jpg").absolutePath))
        assertNull(MediaDesc.partOf(sample("empty.jpg", IntArray(0))))
        assertNull(MediaDesc.partOf(sample("big.jpg"), maxRaw = 1L))
    }

    @Test
    fun buildMessagesPutsOneTextHintFirstThenEveryUsablePart() {
        val msgs = MediaDesc.buildMessages(listOf(sample("a.jpg"), sample("b.mp3"), sample("c.txt")))
        assertNotNull(msgs)
        assertEquals(1, msgs!!.length())
        val content = msgs.getJSONObject(0).getJSONArray("content")
        assertEquals(3, content.length())
        assertEquals("text", content.getJSONObject(0).optString("type"))
        assertEquals("image_url", content.getJSONObject(1).optString("type"))
        assertEquals("input_audio", content.getJSONObject(2).optString("type"))
    }

    @Test
    fun buildMessagesReturnsNullWhenNothingCanBeEncoded() {
        assertNull(MediaDesc.buildMessages(listOf(File(dir, "missing.jpg").absolutePath)))
        assertNull(MediaDesc.buildMessages(listOf(sample("a.txt"))))
    }

    @Test
    fun describeReturnsNullForAnEmptyAttachmentSet() {
        assertNull(MediaDesc.describe(1L, emptyList(), emptyList()))
        assertNull(MediaDesc.describe(1L, emptyList(), listOf(sample("a.txt"))))
    }

    @Test
    fun contentOfReadsBothPlainAndArrayShapes() {
        assertEquals("hello", MediaDesc.contentOf(JSONObject().put("content", "hello")))
        val arr = JSONArray().put(JSONObject().put("type", "text").put("text", "he")).put(
            JSONObject().put("type", "text").put("text", "llo")
        )
        assertEquals("hello", MediaDesc.contentOf(JSONObject().put("content", arr)))
        assertNull(MediaDesc.contentOf(JSONObject().put("content", "   ")))
    }

    @Test
    fun aSavedDescriptionSurvivesAMemoryReload() {
        MediaDesc.save(41L, "一只猫在窗台上")
        assertTrue(MediaDesc.relayed(41L))
        assertEquals("一只猫在窗台上", MediaDesc.text(41L))
        MediaDesc.reload()
        assertTrue(MediaDesc.relayed(41L))
        assertEquals("一只猫在窗台上", MediaDesc.text(41L))
    }

    @Test
    fun clearDropsBothMemoryAndTheCacheFile() {
        MediaDesc.save(42L, "海边的日落")
        assertTrue(MediaDesc.relayed(42L))
        MediaDesc.clear()
        assertFalse(MediaDesc.relayed(42L))
        MediaDesc.reload()
        assertFalse(MediaDesc.relayed(42L))
    }
}