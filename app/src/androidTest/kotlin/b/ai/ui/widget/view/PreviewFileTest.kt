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
 * Instrumented tests for the delivered file preview.
 *
 * Covers the two changes: large HTML is addressed on the synthetic preview origin so the WebView
 * streams it from disk instead of loading a many megabyte String, and the built-in preview kinds
 * now include images, video and audio. Also pins the bounded text reader used by the text card.
 */

package b.ai.ui.widget.view

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import b.ai.ui.widget.kit.sheet.previewKindOf
import b.ai.ui.widget.kit.sheet.readTextHead

@RunWith(AndroidJUnit4::class)
class PreviewFileTest {

    @Test
    fun fileUrlSitsInsideTheDirectoryBase() {
        assertEquals(
            "https://preview.local/sdcard/a/b/index.html",
            previewFileUrl("/sdcard/a/b/index.html")
        )
    }

    @Test
    fun fileUrlEncodesSpacesAndCjkInTheName() {
        val url = previewFileUrl("/sdcard/项目/my page.html")
        assertNotNull(url)
        assertTrue("dir keeps slashes", url!!.contains("/sdcard/%E9%A1%B9%E7%9B%AE/"))
        assertTrue("name is percent encoded", url.endsWith("/my%20page.html"))
    }

    @Test
    fun fileUrlIsNullWhenThereIsNoDirectory() {
        assertNull(previewFileUrl("index.html"))
        assertNull(previewFileUrl(""))
    }

    @Test
    fun documentIsServedFromDiskOnTheSyntheticOrigin() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val dir = File(ctx.cacheDir, "preview-doc").apply { mkdirs() }
        val html = File(dir, "page.html").apply { writeText("<html><body>hello</body></html>") }
        val url = previewFileUrl(html.absolutePath)!!
        val base = previewBaseUrl(html.absolutePath)
        val res = previewResponse(url, base)
        assertNotNull("document url must resolve through the interceptor", res)
        assertEquals(200, res!!.statusCode)
        assertEquals("text/html", res.mimeType)
        val body = res.data!!.bufferedReader(Charsets.UTF_8).use { it.readText() }
        assertEquals("<html><body>hello</body></html>", body)
        html.delete()
    }

    @Test
    fun previewKindsCoverMediaAndDocuments() {
        assertEquals("html", previewKindOf("/sdcard/a/index.HTML"))
        assertEquals("svg", previewKindOf("/sdcard/a/logo.svg"))
        assertEquals("image", previewKindOf("/sdcard/a/pic.jpg"))
        assertEquals("image", previewKindOf("/sdcard/a/shot.PNG"))
        assertEquals("image", previewKindOf("/sdcard/a/anim.webp"))
        assertEquals("video", previewKindOf("/sdcard/a/clip.mp4"))
        assertEquals("video", previewKindOf("/sdcard/a/clip.mkv"))
        assertEquals("audio", previewKindOf("/sdcard/a/song.mp3"))
        assertEquals("audio", previewKindOf("/sdcard/a/voice.m4a"))
        assertEquals("text", previewKindOf("/sdcard/a/main.kt"))
        // An stl rides the model viewer along with glb and gltf
        assertEquals("model", previewKindOf("/sdcard/a/part.STL"))
        assertNull(previewKindOf("/sdcard/a/archive.zip"))
        assertNull(previewKindOf("/sdcard/a/apk.apk"))
    }

    // The synthetic origin answers an stl request with its own model mime
    @Test
    fun previewMimeCoversStl() {
        assertEquals("model/stl", previewMime("part.stl"))
        assertEquals("model/stl", previewMime("PART.STL"))
        assertEquals("model/gltf-binary", previewMime("part.glb"))
    }

    @Test
    fun shortTextIsReturnedWhole() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val f = File(ctx.cacheDir, "short.txt").apply { writeText("hello baicodex") }
        val (text, cut) = readTextHead(f, 1000)
        assertEquals("hello baicodex", text)
        assertFalse(cut)
        f.delete()
    }

    @Test
    fun longTextStopsAtTheCapAndFlagsTheCut() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val f = File(ctx.cacheDir, "long.txt").apply { writeText("a".repeat(5000)) }
        val (text, cut) = readTextHead(f, 1200)
        assertEquals(1200, text.length)
        assertTrue("must report the cut so the card can show a hint", cut)
        assertTrue(text.all { it == 'a' })
        f.delete()
    }

    @Test
    fun textExactlyAtTheCapIsNotFlagged() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val f = File(ctx.cacheDir, "exact.txt").apply { writeText("b".repeat(100)) }
        val (text, cut) = readTextHead(f, 100)
        assertEquals(100, text.length)
        assertFalse("a file that fits the cap was not truncated", cut)
        f.delete()
    }
}