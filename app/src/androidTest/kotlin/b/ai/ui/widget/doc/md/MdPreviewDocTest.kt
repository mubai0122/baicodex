/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-24
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Instrumented tests for the html and svg preview documents.
 *
 * A transparent WebView background pushes Chromium onto the alpha surface path where its gpu
 * layers get dropped on some builds, so both the view background and the document itself must
 * paint an opaque tone. These assertions pin that invariant for every preview mode.
 */

package b.ai.ui.widget.doc.md

import androidx.test.ext.junit.runners.AndroidJUnit4
import b.ai.ui.theme.CodeBlockBgArgb
import b.ai.ui.theme.MdPreviewBgArgb
import b.ai.ui.theme.MdPreviewBgDarkArgb
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MdPreviewDocTest {

    @Test
    fun everyPreviewSurfaceIsOpaque() {
        // An alpha channel below 0xff would put the page back on the alpha compositing path
        val inline = previewSurfaceArgb(transparent = true, kind = "html")
        val svg = previewSurfaceArgb(transparent = false, kind = "svg")
        val html = previewSurfaceArgb(transparent = false, kind = "html")
        for (argb in listOf(inline, svg, html)) {
            assertEquals("alpha must be 0xff", 0xFF, (argb ushr 24) and 0xFF)
        }
    }

    @Test
    fun inlinePreviewUsesTheCodeCardTone() {
        assertEquals(CodeBlockBgArgb, previewSurfaceArgb(transparent = true, kind = "html"))
    }

    @Test
    fun svgPreviewUsesTheDarkTone() {
        assertEquals(MdPreviewBgDarkArgb, previewSurfaceArgb(transparent = false, kind = "svg"))
    }

    @Test
    fun fullscreenHtmlUsesTheLightTone() {
        assertEquals(MdPreviewBgArgb, previewSurfaceArgb(transparent = false, kind = "html"))
    }

    @Test
    fun htmlDocumentNeverPaintsTransparent() {
        val doc = previewDoc("<p>hi</p>", "html", MdPreviewBgArgb)
        assertTrue("document must wrap the fragment", doc.contains("<html"))
        assertTrue("body must carry the surface tone", doc.contains("background:#F7F8FA"))
        assertFalse("transparent background is forbidden", doc.contains("transparent"))
    }

    @Test
    fun existingHeadKeepsItsOwnMarkup() {
        val src = "<html><head><title>t</title></head><body><b>x</b></body></html>"
        val doc = previewDoc(src, "html", CodeBlockBgArgb)
        // The style tag lands right after the opening head so the author markup stays intact
        assertTrue(doc.contains("background:#F3F4F6"))
        assertTrue(doc.contains("<title>t</title>"))
        assertTrue(doc.contains("<b>x</b>"))
        assertEquals(1, Regex("<head").findAll(doc).count())
    }

    @Test
    fun svgDocumentPaintsItsOwnSurface() {
        val doc = previewDoc("<svg viewBox=\"0 0 1 1\"></svg>", "svg", MdPreviewBgDarkArgb)
        assertTrue(doc.contains("background:#141518"))
        assertTrue(doc.contains("svg{display:block"))
        assertFalse(doc.contains("transparent"))
    }
}
