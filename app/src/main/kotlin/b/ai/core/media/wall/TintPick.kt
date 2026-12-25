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

package b.ai.core.media.wall

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import b.ai.core.cfg.app.Cfg
import java.io.File
import kotlin.math.max

object TintPick {

    private const val SAMPLE = 64

    private const val BUCKETS = 12

    fun refresh(ctx: Context): Int {
        val seed = seedFrom(Cfg.bgImg).takeIf { it != 0 } ?: systemSeed(ctx)
        if (seed != 0) Cfg.wallTintSeed = seed
        return seed
    }

    fun seedFrom(path: String): Int {
        if (path.isBlank()) return 0
        val f = File(path)
        if (!f.isFile || f.length() <= 0L) return 0

        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, o)
        if (o.outWidth <= 0 || o.outHeight <= 0) return 0
        var sample = 1
        while (max(o.outWidth, o.outHeight) / (sample * 2) >= SAMPLE) sample *= 2
        val bmp =
            runCatching {
                BitmapFactory.decodeFile(
                    path,
                    BitmapFactory.Options().apply { inSampleSize = sample },
                )
            }
                .getOrNull() ?: return 0
        val seed = seedOf(bmp)

        runCatching { if (!bmp.isRecycled) bmp.recycle() }
        return seed
    }

    fun systemSeed(ctx: Context): Int {
        val d = runCatching { WallpaperManager.getInstance(ctx).drawable }.getOrNull() ?: return 0
        val bmp =
            (d as? BitmapDrawable)?.bitmap
                ?: runCatching {
                    val w = max(1, d.intrinsicWidth)
                    val h = max(1, d.intrinsicHeight)
                    val side = SAMPLE
                    val k = side.toFloat() / max(w, h)
                    val out =
                        Bitmap.createBitmap(
                            max(1, (w * k).toInt()),
                            max(1, (h * k).toInt()),
                            Bitmap.Config.ARGB_8888,
                        )
                    val c = Canvas(out)
                    d.setBounds(0, 0, c.width, c.height)
                    d.draw(c)
                    out
                }
                    .getOrNull()
                ?: return 0
        return seedOf(bmp)
    }

    private var tonePath = ""
    private var toneCache = 0

    fun toneFrom(path: String): Int {
        if (path.isBlank()) return 0
        if (path == tonePath) return toneCache
        val f = File(path)
        if (!f.isFile || f.length() <= 0L) return 0

        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, o)
        if (o.outWidth <= 0 || o.outHeight <= 0) return 0
        var sample = 1
        while (max(o.outWidth, o.outHeight) / (sample * 2) >= SAMPLE) sample *= 2
        val bmp =
            runCatching {
                BitmapFactory.decodeFile(
                    path,
                    BitmapFactory.Options().apply { inSampleSize = sample },
                )
            }
                .getOrNull() ?: return 0
        val tone = toneOf(bmp)
        runCatching { if (!bmp.isRecycled) bmp.recycle() }
        tonePath = path
        toneCache = tone
        return tone
    }

    fun toneOf(src: Bitmap): Int {
        if (src.width <= 0 || src.height <= 0) return 0
        val small = Bitmap.createScaledBitmap(src, SAMPLE, SAMPLE, false)
        val px = IntArray(SAMPLE * SAMPLE)
        small.getPixels(px, 0, SAMPLE, 0, 0, SAMPLE, SAMPLE)
        var r = 0L
        var g = 0L
        var b = 0L
        var n = 0
        for (c in px) {
            if ((c ushr 24) < 200) continue
            r += (c shr 16) and 0xFF
            g += (c shr 8) and 0xFF
            b += c and 0xFF
            n++
        }
        if (n == 0) return 0
        return android.graphics.Color.rgb((r / n).toInt(), (g / n).toInt(), (b / n).toInt())
    }

    fun seedOf(src: Bitmap): Int {
        if (src.width <= 0 || src.height <= 0) return 0
        val small = Bitmap.createScaledBitmap(src, SAMPLE, SAMPLE, false)
        val px = IntArray(SAMPLE * SAMPLE)
        small.getPixels(px, 0, SAMPLE, 0, 0, SAMPLE, SAMPLE)
        val sumW = DoubleArray(BUCKETS)
        val sumR = DoubleArray(BUCKETS)
        val sumG = DoubleArray(BUCKETS)
        val sumB = DoubleArray(BUCKETS)
        val hsv = FloatArray(3)
        var total = 0.0
        for (c in px) {

            if ((c ushr 24) < 200) continue
            android.graphics.Color.colorToHSV(c, hsv)
            if (hsv[2] < 0.14f || hsv[2] > 0.95f) continue
            if (hsv[1] < 0.18f) continue
            val w = (hsv[1] * hsv[1]).toDouble()
            val b = (hsv[0] / (360f / BUCKETS)).toInt().coerceIn(0, BUCKETS - 1)
            sumW[b] += w
            sumR[b] += ((c shr 16) and 0xFF) * w
            sumG[b] += ((c shr 8) and 0xFF) * w
            sumB[b] += (c and 0xFF) * w
            total += w
        }

        if (total <= 0.0) return 0
        var best = 0
        for (i in 1 until BUCKETS) if (sumW[i] > sumW[best]) best = i
        val w = sumW[best]
        if (w <= 0.0) return 0
        val r = (sumR[best] / w).toInt().coerceIn(0, 255)
        val g = (sumG[best] / w).toInt().coerceIn(0, 255)
        val b = (sumB[best] / w).toInt().coerceIn(0, 255)

        android.graphics.Color.colorToHSV(android.graphics.Color.rgb(r, g, b), hsv)
        hsv[1] = (hsv[1] * 1.15f).coerceAtMost(1f)
        hsv[2] = hsv[2].coerceIn(0.35f, 0.85f)
        return android.graphics.Color.HSVToColor(hsv)
    }
}
