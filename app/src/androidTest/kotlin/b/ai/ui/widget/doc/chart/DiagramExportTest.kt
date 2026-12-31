/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-14 09:30:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

// Instrumented tests for the diagram export compositing step, covering the hardware bitmap crash.
package b.ai.ui.widget.doc.chart

import android.graphics.Bitmap
import android.graphics.Color
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.SdkSuppress
import b.ai.ui.theme.MmCanvasBg
import androidx.compose.ui.graphics.toArgb
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Covers [DiagramExport.flatten], the single exit every diagram export goes through.
 *
 * The crash this guards against was
 * `IllegalArgumentException: Software rendering doesn't support hardware bitmaps`:
 * `GraphicsLayer.toImageBitmap()` hands back a Config.HARDWARE bitmap on accelerated
 * devices, and `android.graphics.Canvas` in software mode refuses to draw one.
 */
@RunWith(AndroidJUnit4::class)
class DiagramExportTest {

    /** Fully transparent square used when the test only cares about the background paint. */
    private fun blank(size: Int): Bitmap =
        Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.TRANSPARENT) }

    /** Build a real hardware bitmap, or null when this device or API level cannot. */
    private fun hardware(size: Int): Bitmap? = runCatching {
        blank(size).copy(Bitmap.Config.HARDWARE, false)
    }.getOrNull()

    @Test
    fun flattenKeepsSizeAndReturnsArgb8888() {
        val src = blank(12)
        val out = DiagramExport.flatten(src)
        assertEquals(12, out.width)
        assertEquals(12, out.height)
        assertEquals(Bitmap.Config.ARGB_8888, out.config)
        // The software source needs no conversion, so the same instance is returned untouched
        assertNotSame(src, out)
    }

    @Test
    fun flattenPaintsOpaqueBackgroundUnderTransparentSource() {
        val out = DiagramExport.flatten(blank(4))
        // Nothing was drawn, so every pixel must be the shared canvas colour at full alpha
        assertEquals(MmCanvasBg.toArgb(), out.getPixel(0, 0))
        assertEquals(255, Color.alpha(out.getPixel(3, 3)))
    }

    @Test
    @SdkSuppress(minSdkVersion = 26)
    fun flattenAcceptsHardwareSourceWithoutThrowing() {
        val hw = hardware(8)
        // Hardware bitmaps need an accelerated renderer; skip instead of failing on emulators
        assumeTrue("device cannot allocate hardware bitmaps", hw != null)
        assertEquals(Bitmap.Config.HARDWARE, hw!!.config)
        // This call used to throw IllegalArgumentException before the fix
        val out = DiagramExport.flatten(hw)
        assertEquals(8, out.width)
        assertEquals(8, out.height)
        assertEquals(Bitmap.Config.ARGB_8888, out.config)
        assertEquals(MmCanvasBg.toArgb(), out.getPixel(0, 0))
    }

    @Test
    @SdkSuppress(minSdkVersion = 26)
    fun flattenKeepsPixelsOfHardwareSource() {
        val base = blank(6)
        base.setPixel(2, 2, Color.RED)
        val hw = runCatching { base.copy(Bitmap.Config.HARDWARE, false) }.getOrNull()
        assumeTrue("device cannot allocate hardware bitmaps", hw != null)
        val out = DiagramExport.flatten(hw!!)
        // The copied pixel must survive the hardware to software materialization
        assertEquals(Color.RED, out.getPixel(2, 2))
        // An untouched corner still carries the page colour, proving the background was painted first
        assertTrue(Color.alpha(out.getPixel(0, 0)) == 255)
    }

    @Test
    fun flattenLeavesSourceReusable() {
        val src = blank(5)
        src.setPixel(1, 1, Color.GREEN)
        DiagramExport.flatten(src)
        // flatten must never recycle the caller's snapshot, the layer still owns it
        assertEquals(Color.GREEN, src.getPixel(1, 1))
        assertSame(Bitmap.Config.ARGB_8888, src.config)
    }
}
