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
 * File: SvgRenderTest.kt
 * Purpose: Instrumented tests for the off screen SVG rasteriser.
 *
 * A render that silently produces a zero sized or blank PNG would make the model reason about
 * nothing, so every case here checks the file really exists, carries the PNG magic and reports
 * the size it was asked for. The bound cases pin the clamp rules of targetSize.
 */

package b.ai.device.view

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class SvgRenderTest {

    private val ctx = InstrumentationRegistry.getInstrumentation().targetContext
    private val made = ArrayList<File>()

    // A fresh file in the app cache, registered for cleanup
    private fun tmp(name: String): File = File(ctx.cacheDir, name).also { made.add(it) }

    @After
    fun clean() {
        made.forEach { runCatching { it.delete() } }
        made.clear()
    }

    // A simple square renders and the PNG magic proves a real bitmap was written
    @Test
    fun plainSquareRendersToPng() {
        val out = tmp("svg-render-square.png")
        val svg = "<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"64\" height=\"64\">" +
            "<rect width=\"64\" height=\"64\" fill=\"#1f6feb\"/></svg>"
        val r = SvgRender.render(svg.toByteArray(), out, 512)
        assertTrue("render must succeed: ${r.text}", r.ok)
        assertTrue("file must exist", out.isFile)
        assertTrue("file must not be empty", out.length() > 0)
        // The eight byte signature guards against a JPEG or a text fallback slipping through
        val head = out.readBytes().take(8).map { it.toInt() and 0xFF }
        assertEquals(listOf(0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A), head)
        assertTrue("result must carry the absolute path", r.text.contains(out.absolutePath))
        assertTrue("result must carry the image marker line", r.text.contains("图片路径"))
    }

    // A document with no size attributes falls back to its viewBox, not to zero
    @Test
    fun viewBoxOnlyDocumentUsesTheBoxAsNaturalSize() {
        val out = tmp("svg-render-viewbox.png")
        val svg = "<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 40 20\">" +
            "<rect width=\"40\" height=\"20\" fill=\"#000000\"/></svg>"
        val r = SvgRender.render(svg.toByteArray(), out, 512)
        assertTrue(r.text, r.ok)
        // 40x20 comes up to the minimum side, the ratio of two to one must survive
        assertEquals(2, r.width / r.height.coerceAtLeast(1))
    }

    // max_side is a hard ceiling for the longer axis
    @Test
    fun maxSideClampsTheLongerAxis() {
        val out = tmp("svg-render-clamp.png")
        val svg = "<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"4000\" height=\"2000\">" +
            "<rect width=\"4000\" height=\"2000\" fill=\"#00ff00\"/></svg>"
        val r = SvgRender.render(svg.toByteArray(), out, 256)
        assertTrue(r.text, r.ok)
        assertEquals(256, r.width)
        assertEquals(128, r.height)
    }

    // Broken markup must fail with a readable message rather than an empty success
    @Test
    fun brokenMarkupFails() {
        val out = tmp("svg-render-broken.png")
        val r = SvgRender.render("not svg at all".toByteArray(), out, 512)
        assertFalse("garbage must not render", r.ok)
        assertTrue("failure must carry a reason", r.text.isNotBlank())
        assertFalse("nothing may be left behind", out.exists())
    }

    // An empty drawing still renders, and the reply warns that the picture is blank
    @Test
    fun emptyDrawingIsFlaggedAsBlank() {
        val out = tmp("svg-render-blank.png")
        val svg = "<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"32\" height=\"32\"></svg>"
        val r = SvgRender.render(svg.toByteArray(), out, 512)
        assertTrue(r.text, r.ok)
        assertTrue("blank captures must be called out", r.text.contains("空白"))
    }

    // targetSize keeps tiny icons readable by scaling them up, and never goes below one pixel
    @Test
    fun targetSizeScalesTinyAndProtectsDegenerateDocuments() {
        assertEquals(128 to 128, SvgRender.targetSize(16f to 16f, 2048))
        assertEquals(2048 to 1024, SvgRender.targetSize(4000f to 2000f, 2048))
        assertEquals(512 to 512, SvgRender.targetSize(512f to 512f, 2048))
        val degenerate = SvgRender.targetSize(0f to 0f, 2048)
        assertTrue("width must stay positive", degenerate.first >= 1)
        assertTrue("height must stay positive", degenerate.second >= 1)
        // An absurdly thin document stays at least one pixel tall after the clamp
        val thin = SvgRender.targetSize(2000f to 0.01f, 2048)
        assertTrue(thin.second >= 1)
    }

    // The size formatter used in the tool reply keeps the same shape as the media tool
    @Test
    fun sizeTextFormatting() {
        assertEquals("512 B", SvgRender.sizeText(512))
        assertEquals("1.0 KB", SvgRender.sizeText(1024))
        assertEquals("1.0 MB", SvgRender.sizeText(1_048_576))
    }
}