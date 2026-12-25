/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:26
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.widget

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import b.ai.R
import b.ai.core.media.img.Images
import b.ai.ui.theme.ScrimBlack

object ImgView {
    val path = mutableStateOf<String?>(null)

    fun open(p: String) {
        path.value = p
    }

    fun close() {
        path.value = null
    }
}

@Composable
fun ImgViewerDialog(path: String, onClose: () -> Unit) {

    val bmp = remember(path) { Images.view(path) }

    var scale by remember(path) { mutableFloatStateOf(1f) }
    var offX by remember(path) { mutableFloatStateOf(0f) }
    var offY by remember(path) { mutableFloatStateOf(0f) }
    var box by remember { mutableStateOf(IntSize.Zero) }

    BackHandler { onClose() }
    Box(
        Modifier.fillMaxSize()
            .background(ScrimBlack)
            .onSizeChanged { box = it }
            .pointerInput(path, box) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)

                    var moved = false
                    while (true) {
                        val e = awaitPointerEvent()
                        val zoom = e.calculateZoom()
                        val pan = e.calculatePan()
                        if (zoom != 1f || pan.getDistance() > 2f) {
                            moved = true
                            val ns = (scale * zoom).coerceIn(1f, 6f)
                            val k = ns / scale

                            val c = e.calculateCentroid(useCurrent = false)
                            val cx = box.width / 2f
                            val cy = box.height / 2f
                            val nx = (offX + pan.x) + (c.x - cx - offX) * (1f - k)
                            val ny = (offY + pan.y) + (c.y - cy - offY) * (1f - k)
                            val cl = clampPan(nx, ny, ns, box, bmp)
                            scale = ns
                            offX = cl.x
                            offY = cl.y

                            e.changes.forEach { if (it.pressed) it.consume() }
                        }
                        if (e.changes.none { it.pressed }) break
                    }

                    if (!moved) onClose()
                }
            },
    ) {
        if (bmp != null) {
            Image(
                bitmap = bmp,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier =
                    Modifier.fillMaxSize().graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = offX
                        translationY = offY
                    },
            )
        }

        Row(Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(8.dp)) {
            Box(Modifier.size(48.dp).tap { onClose() }, contentAlignment = Alignment.Center) {
                CircleIconBox(
                    Icons.Filled.Close,
                    desc = stringResource(R.string.tx_b15d9127),
                    size = 32.dp,
                ) {
                    onClose()
                }
            }
        }
    }
}

private fun clampPan(x: Float, y: Float, scale: Float, box: IntSize, bmp: ImageBitmap?): Offset {
    if (box.width <= 0 || box.height <= 0) return Offset.Zero
    val bw = (bmp?.width ?: 1).toFloat()
    val bh = (bmp?.height ?: 1).toFloat()
    val boxW = box.width.toFloat()
    val boxH = box.height.toFloat()

    val fit = minOf(boxW / bw, boxH / bh)
    val mx = ((bw * fit * scale - boxW) / 2f).coerceAtLeast(0f)
    val my = ((bh * fit * scale - boxH) / 2f).coerceAtLeast(0f)
    return Offset(x.coerceIn(-mx, mx), y.coerceIn(-my, my))
}
