/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-22
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * File: SvgRender.kt
 * Purpose: Rasterises SVG source into a PNG off screen with androidsvg, no WebView involved.
 *
 * The renderer never trusts the document size: a drawing may declare no width or height at all
 * and only carry a viewBox, in which case the viewBox becomes the natural size. The output is
 * always painted over an opaque background because androidsvg has no background option and a
 * transparent result would be indistinguishable from an empty capture.
 */

package b.ai.device.view

import android.graphics.Bitmap
import android.graphics.Canvas
import com.caverock.androidsvg.SVG
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.roundToInt

internal object SvgRender {

    // Longest side kept on the produced bitmap, the vision models never need more
    const val MAX_SIDE = 2048

    // A drawing smaller than this is scaled up so tiny icons stay readable for the model
    const val MIN_SIDE = 128

    // Opaque white backdrop painted before the drawing, transparent output is useless
    const val BG = 0xFFFFFFFF.toInt()

    // Result of one rasterisation, the caller turns this into the tool reply
    data class Out(
        val ok: Boolean,
        val text: String,
        val width: Int = 0,
        val height: Int = 0,
        val bytes: Long = 0L,
    )

    // Natural document size in SVG user units, falling back to the viewBox then to a sane default
    fun naturalSize(svg: SVG): Pair<Float, Float> {
        val box = runCatching { svg.documentViewBox }.getOrNull()
        val w = svg.documentWidth.takeIf { it > 0f } ?: box?.width()?.takeIf { it > 0f } ?: 0f
        val h = svg.documentHeight.takeIf { it > 0f } ?: box?.height()?.takeIf { it > 0f } ?: 0f
        if (w > 0f && h > 0f) return w to h
        // One axis may be missing while the other is present, keep the aspect ratio then
        if (w > 0f) return w to w
        if (h > 0f) return h to h
        return DEFAULT_SIDE to DEFAULT_SIDE
    }

    private const val DEFAULT_SIDE = 512f

    // Picks the bitmap size for one document, never above maxSide and never absurdly small
    fun targetSize(natural: Pair<Float, Float>, maxSide: Int = MAX_SIDE): Pair<Int, Int> {
        val dw = natural.first
        val dh = natural.second
        val maxDim = maxOf(dw, dh).coerceAtLeast(1f)
        val minDim = minOf(dw, dh).coerceAtLeast(1f)
        var scale = 1f
        if (maxDim > maxSide) scale = maxSide / maxDim
        else if (maxDim < MIN_SIDE) scale = (MIN_SIDE / maxDim).coerceAtMost(8f)
        val w = (dw * scale).roundToInt().coerceIn(1, maxSide)
        val h = (dh * scale).roundToInt().coerceIn(1, maxSide)
        // Both axes stay at least one pixel even for a degenerate one by zero document
        return w to h
    }

    // Renders the given SVG bytes into a PNG file, the caller owns the target path
    fun render(bytes: ByteArray, target: File, maxSide: Int = MAX_SIDE): Out {
        val svg =
            runCatching { SVG.getFromInputStream(ByteArrayInputStream(bytes)) }.getOrNull()
                ?: return Out(false, "SVG 解析失败：这串内容不是合法的 SVG 源码")
        val size = targetSize(naturalSize(svg), maxSide)
        val w = size.first
        val h = size.second
        svg.setDocumentWidth(w.toFloat())
        svg.setDocumentHeight(h.toFloat())
        val bmp =
            runCatching { Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888) }.getOrNull()
                ?: return Out(false, "画布分配失败：$w x $h 太大，内存不够")
        return bmp.use {
            val c = Canvas(bmp)
            // androidsvg has no background option, so the backdrop is painted by hand first
            c.drawColor(BG)
            val drawn = runCatching { svg.renderToCanvas(c) }
            drawn.exceptionOrNull()?.let { e ->
                return Out(false, "渲染失败：" + (e.message ?: e.javaClass.simpleName))
            }
            target.parentFile?.mkdirs()
            val wrote =
                runCatching {
                    FileOutputStream(target).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
                }
                    .getOrDefault(false)
            if (!wrote) return Out(false, "写文件失败：" + target.absolutePath)
            val blank = blankness(bmp)
            val text =
                buildString {
                    append("已渲染 SVG 为 PNG：").append(w).append("x").append(h)
                    append("，").append(sizeText(target.length()))
                    if (blank) append("（画面几乎是空白，源文件可能没有可见内容）")
                    append("\n图片路径: ").append(target.absolutePath)
                }
            Out(true, text, w, h, target.length())
        }
    }

    // True when a coarse sample of the bitmap only ever sees the backdrop colour
    private fun blankness(bmp: Bitmap): Boolean {
        val stepX = (bmp.width / 16).coerceAtLeast(1)
        val stepY = (bmp.height / 16).coerceAtLeast(1)
        var x = stepX / 2
        var total = 0
        var same = 0
        while (x < bmp.width) {
            var y = stepY / 2
            while (y < bmp.height) {
                val c = runCatching { bmp.getPixel(x, y) }.getOrDefault(BG)
                total++
                if (c == BG) same++
                y += stepY
            }
            x += stepX
        }
        return total > 0 && same == total
    }

    // Human readable size used in the tool reply
    fun sizeText(bytes: Long): String =
        when {
            bytes >= 1_048_576 -> String.format("%.1f MB", bytes / 1_048_576.0)
            bytes >= 1024 -> String.format("%.1f KB", bytes / 1024.0)
            else -> "$bytes B"
        }

    // Drains the bitmap after a render, keeps the allocation sites symmetrical
    private inline fun <T> Bitmap.use(block: (Bitmap) -> T): T =
        try {
            block(this)
        } finally {
            recycle()
        }
}
