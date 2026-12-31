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
 * Instrumented tests for the directory backed preview origin.
 *
 * file:// pages cannot fetch a sibling .glb, so the preview loads on a synthetic https origin and
 * answers asset requests through previewResponse. These tests pin the base url shape, the mime
 * table and the directory jail.
 */

package b.ai.ui.widget.view

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class PreviewBaseUrlTest {

    @Test
    fun directoryOfTheFileBecomesTheBaseUrl() {
        assertEquals(
            "https://preview.local/sdcard/a/b/",
            previewBaseUrl("/sdcard/a/b/index.html")
        )
    }

    @Test
    fun nestedRelativePathKeepsEverySegment() {
        assertEquals(
            "https://preview.local/sdcard/proj/web/pages/",
            previewBaseUrl("/sdcard/proj/web/pages/demo.html")
        )
    }

    @Test
    fun spacesAndCjkArePercentEncodedButSlashesStay() {
        // Uri.encode must escape the space and the CJK segment while keeping the path separators
        val base = previewBaseUrl("/sdcard/我的 项目/index.html")
        assertEquals("https://preview.local/sdcard/%E6%88%91%E7%9A%84%20%E9%A1%B9%E7%9B%AE/", base)
    }

    @Test
    fun pathWithoutDirectoryYieldsNull() {
        // A bare file name has no directory to use as base, so callers must fall back to plain html
        assertNull(previewBaseUrl("index.html"))
        assertNull(previewBaseUrl(""))
    }

    @Test
    fun rootLevelFileStillGetsRootBaseUrl() {
        assertEquals("https://preview.local/", previewBaseUrl("/index.html"))
    }

    @Test
    fun mimeTableCoversModelAssets() {
        // A glb served as octet-stream still loads, but the right type lets the loader pick the path
        assertEquals("model/gltf-binary", previewMime("robot.glb"))
        assertEquals("model/gltf+json", previewMime("robot.gltf"))
        assertEquals("text/javascript", previewMime("three.module.js"))
        assertEquals("image/png", previewMime("tex.PNG"))
        assertEquals("application/octet-stream", previewMime("unknown.bin"))
        assertEquals("application/octet-stream", previewMime("noext"))
    }

    @Test
    fun siblingAssetIsServedFromTheDirectory() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val dir = File(ctx.cacheDir, "preview-test").apply { mkdirs() }
        val glb = File(dir, "robot.glb").apply { writeBytes(ByteArray(16) { it.toByte() }) }
        val base = previewBaseUrl(File(dir, "index.html").absolutePath)
        val res = previewResponse(base + "robot.glb", base)
        assertNotNull("sibling glb must resolve", res)
        assertEquals(200, res!!.statusCode)
        assertEquals("model/gltf-binary", res.mimeType)
        res.data?.close()
        glb.delete()
    }

    @Test
    fun requestOutsideThePreviewDirectoryIsRefused() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val dir = File(ctx.cacheDir, "preview-jail").apply { mkdirs() }
        val secret = File(ctx.cacheDir, "preview-secret.txt").apply { writeText("nope") }
        val base = previewBaseUrl(File(dir, "index.html").absolutePath)
        // Walk up with .. : canonical path lands outside root and must be a 404
        val res = previewResponse("https://preview.local${dir.parent}/preview-secret.txt", base)
        assertNotNull(res)
        assertEquals(404, res!!.statusCode)
        // A foreign host is not ours at all, the caller falls back to the default WebView behaviour
        assertNull(previewResponse("https://example.com/preview-secret.txt", base))
        // An unknown path on our origin answers 404 instead of letting the WebView hit DNS
        val unknown = previewResponse("https://preview.local/x.glb", null)
        assertNotNull(unknown)
        assertEquals(404, unknown!!.statusCode)
        secret.delete()
    }
}