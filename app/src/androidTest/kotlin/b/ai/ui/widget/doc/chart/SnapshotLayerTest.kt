/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-14 22:10:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Proves that [snapshotLayer] actually captures pixels on the current Compose version.
 *
 * Every diagram export funnels through this modifier, so when exported PNGs came out as a
 * single flat colour the question was whether the recorder produced nothing or the
 * compositing step dropped it. These cases answer that with a bare coloured box: a blank
 * layer here means the modifier is wrong, not the callers.
 */

package b.ai.ui.widget.doc.chart

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.atomic.AtomicReference
import b.ai.ui.widget.SnapshotHostActivity

@RunWith(AndroidJUnit4::class)
class SnapshotLayerTest {

    /** Distinct colours sampled on a coarse grid; one value means a blank capture. */
    private fun colours(bmp: Bitmap): Set<Int> {
        val out = HashSet<Int>()
        for (y in 0 until bmp.height step 2) {
            for (x in 0 until bmp.width step 2) out.add(bmp.getPixel(x, y))
        }
        return out
    }

    /** Wait for the layer to hold a recorded frame, or fail with the observed size. */
    private fun awaitRecorded(layer: GraphicsLayer) {
        repeat(200) {
            val size = layer.size
            if (size.width > 0 && size.height > 0) return
            Thread.sleep(25)
        }
        throw AssertionError("layer never recorded a frame, size=${layer.size}")
    }

    /**
     * Launch the host, wait for one frame, then run the production export path:
     * [DiagramExport.snapshot] followed by [DiagramExport.flatten]. Sampling the raw
     * snapshot is impossible because toImageBitmap returns Config.HARDWARE.
     */
    private fun capture(content: @Composable (GraphicsLayer) -> Unit): Bitmap {
        val slot = AtomicReference<GraphicsLayer>()
        SnapshotHostActivity.pending = {
            val layer = rememberGraphicsLayer()
            slot.set(layer)
            content(layer)
        }
        val scenario = ActivityScenario.launch(SnapshotHostActivity::class.java)
        try {
            val layer = slot.get()
            requireNotNull(layer) { "content never composed" }
            awaitRecorded(layer)
            val raw = runBlocking { DiagramExport.snapshot(layer) }
            requireNotNull(raw) { "snapshot() returned null for ${layer.size}" }
            return DiagramExport.flatten(raw)
        } finally {
            scenario.close()
        }
    } //capture

    @Test
    fun snapshotLayerCapturesSolidColour() {
        val bmp = capture { layer ->
            Box(Modifier.size(60.dp).snapshotLayer(layer).background(Color.Red))
        }
        assertEquals(Bitmap.Config.ARGB_8888, bmp.config)
        // A working recorder yields the box colour at the centre, not the page colour
        val centre = bmp.getPixel(bmp.width / 2, bmp.height / 2)
        assertEquals("centre pixel is not the box colour", Color.Red.toArgb(), centre)
    }

    @Test
    fun snapshotLayerCapturesChildContent() {
        val bmp = capture { layer ->
            Column(Modifier.size(160.dp, 80.dp).snapshotLayer(layer).background(Color.White)) {
                Text("snapshot probe", color = Color.Black, fontSize = 20.sp)
            }
        }
        // More than one colour means the child text reached the layer as well
        val distinct = colours(bmp)
        assertTrue("layer only holds ${distinct.size} colour(s)", distinct.size > 1)
    }

    @Test
    fun blankNodeStillProducesPageColour() {
        // Nothing is drawn at all, so flatten must leave only the opaque page colour
        val bmp = capture { layer ->
            Box(Modifier.size(40.dp).snapshotLayer(layer))
        }
        assertEquals(1, colours(bmp).size)
    }
}