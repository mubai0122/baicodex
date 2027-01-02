/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:07
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.core.media.img

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import b.ai.core.data.io.store.Layout
import java.io.File
import java.io.FileOutputStream

object Images {
    private const val MAX_SIDE = 1280
    private const val MAX_W = 1080
    private const val MAX_PX = 16_000_000L
    private const val MODEL_SIDE = 2048
    private const val DECODE_CAP = 4096
    private const val QUALITY = 85

    private fun dir(ctx: Context): File = Layout.dir(ctx, Layout.CHAT).apply { mkdirs() }

    fun importFrom(ctx: Context, uri: Uri): String? {
        val bmp = decodeSampled(ctx, uri) ?: return null
        val scaled = fit(bmp)
        val f = File(dir(ctx), "img-${System.currentTimeMillis()}-${(0..999).random()}.jpg")
        val ok = runCatching {
            FileOutputStream(f).use { scaled.compress(Bitmap.CompressFormat.JPEG, QUALITY, it) }
        }
            .getOrDefault(false)
        if (scaled !== bmp) scaled.recycle()
        bmp.recycle()
        return if (ok) f.absolutePath else null
    }

    private fun decodeSampled(ctx: Context, uri: Uri): Bitmap? {
        val cr = ctx.contentResolver
        val bound =
            runCatching {
                cr.openInputStream(uri)?.use { input ->
                    BitmapFactory.Options()
                        .apply { inJustDecodeBounds = true }
                        .also {
                            BitmapFactory.decodeStream(input, null, it)
                        }
                }
            }
                .getOrNull() ?: return null
        val w = bound.outWidth
        val h = bound.outHeight
        if (w <= 0 || h <= 0) return null

        val key = if (isLong(w, h)) minOf(w, h) else maxOf(w, h)
        var s = 1
        while (key / (s * 2) >= DECODE_CAP) s *= 2
        val opt = BitmapFactory.Options().apply { inSampleSize = s }
        return runCatching {
            cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opt) }
        }
            .getOrNull()
    }

    private fun isLong(w: Int, h: Int): Boolean = w > 0 && h > w * 3

    private fun fit(src: Bitmap): Bitmap {
        val w = src.width
        val h = src.height
        if (w <= 0 || h <= 0) return src
        var tw = w
        var th = h
        if (isLong(w, h)) {
            if (w > MAX_W) {
                tw = MAX_W
                th = (h.toLong() * tw / w).toInt().coerceAtLeast(1)
            }

            val px = tw.toLong() * th
            if (px > MAX_PX) {
                val r = Math.sqrt(MAX_PX.toDouble() / px)
                tw = (tw * r).toInt().coerceAtLeast(1)
                th = (h.toLong() * tw / w).toInt().coerceAtLeast(1)
            }
        } else if (maxOf(w, h) > MAX_SIDE) {
            val r = MAX_SIDE.toFloat() / maxOf(w, h)
            tw = (w * r).toInt().coerceAtLeast(1)
            th = (h * r).toInt().coerceAtLeast(1)
        }
        if (tw == w && th == h) return src
        return Bitmap.createScaledBitmap(src, tw, th, true)
    }

    fun dataUrl(path: String): String? {
        val f = File(path)
        if (!f.isFile) return null
        val src = modelCopy(f)
        val bytes = runCatching { src.readBytes() }.getOrNull() ?: return null
        // The header has to match the bytes, anthropic and gemini reject a png labelled as jpeg
        return "data:" + mimeOf(src, bytes) + ";base64," + Base64.encodeToString(bytes, Base64.NO_WRAP)
    }

    // Reads the real picture type off the magic bytes first, the extension is only a fallback
    private fun mimeOf(f: File, bytes: ByteArray): String {
        if (bytes.size >= 8 &&
            bytes[0] == 0x89.toByte() &&
            bytes[1] == 0x50.toByte() &&
            bytes[2] == 0x4E.toByte() &&
            bytes[3] == 0x47.toByte()
        ) {
            return "image/png"
        }
        if (bytes.size >= 3 &&
            bytes[0] == 0xFF.toByte() &&
            bytes[1] == 0xD8.toByte() &&
            bytes[2] == 0xFF.toByte()
        ) {
            return "image/jpeg"
        }
        if (bytes.size >= 6) {
            val head = String(bytes, 0, 6, Charsets.US_ASCII)
            if (head == "GIF87a" || head == "GIF89a") return "image/gif"
        }
        if (bytes.size >= 12) {
            val riff = String(bytes, 0, 4, Charsets.US_ASCII)
            val webp = String(bytes, 8, 4, Charsets.US_ASCII)
            if (riff == "RIFF" && webp == "WEBP") return "image/webp"
        }
        // A file the magic bytes do not recognise falls back to the extension, then jpeg
        return when (f.extension.lowercase()) {
            "png" -> "image/png"
            "gif" -> "image/gif"
            "webp" -> "image/webp"
            "bmp" -> "image/bmp"
            else -> "image/jpeg"
        }
    }

    private fun modelCopy(src: File): File {
        val dim = sizeOf(src.absolutePath) ?: return src
        val w = dim.first
        val h = dim.second
        if (maxOf(w, h) <= MODEL_SIDE) return src
        val out = File(src.parentFile, "model-" + src.name)
        if (out.isFile && out.length() > 0 && out.lastModified() >= src.lastModified()) return out
        val bmp = decodeFileSampled(src, maxOf(w, h)) ?: return src
        val r = MODEL_SIDE.toFloat() / maxOf(bmp.width, bmp.height)
        val small =
            runCatching {
                Bitmap.createScaledBitmap(
                    bmp,
                    (bmp.width * r).toInt().coerceAtLeast(1),
                    (bmp.height * r).toInt().coerceAtLeast(1),
                    true,
                )
            }
                .getOrNull() ?: bmp
        val ok = runCatching {
            FileOutputStream(out).use { small.compress(Bitmap.CompressFormat.JPEG, QUALITY, it) }
        }
            .getOrDefault(false)
        if (small !== bmp) small.recycle()
        bmp.recycle()
        return if (ok) out else src
    }

    private fun decodeFileSampled(f: File, big: Int): Bitmap? {
        var s = 1
        while (big / (s * 2) >= DECODE_CAP) s *= 2
        return runCatching {
            BitmapFactory.decodeFile(
                f.absolutePath,
                BitmapFactory.Options().apply { inSampleSize = s },
            )
        }
            .getOrNull()
    }

    fun delete(path: String) {
        val f = File(path)
        runCatching { f.takeIf { it.isFile }?.delete() }

        runCatching {
            f.parentFile?.let { File(it, "model-" + f.name).takeIf { g -> g.isFile }?.delete() }
        }
    }

    private val thumbs =
        object : LinkedHashMap<String, ImageBitmap>(64, 0.75f, true) {
            override fun removeEldestEntry(
                eldest: MutableMap.MutableEntry<String, ImageBitmap>?,
            ): Boolean = size > 64
        }

    fun thumb(path: String, side: Int = 156): ImageBitmap? {
        val p = path.trim()
        if (p.isEmpty()) return null
        val key = p + "@" + side
        thumbs[key]?.let {
            return it
        }
        val out = runCatching {
            val bound = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(p, bound)
            if (bound.outWidth <= 0 || bound.outHeight <= 0) return null
            var s = 1
            while (minOf(bound.outWidth, bound.outHeight) / (s * 2) >= side) s *= 2
            BitmapFactory.decodeFile(p, BitmapFactory.Options().apply { inSampleSize = s })
                ?.asImageBitmap()
        }
            .getOrNull()
        if (out != null) thumbs[key] = out
        return out
    }

    private val sizes =
        object : LinkedHashMap<String, Pair<Int, Int>>(64, 0.75f, true) {
            override fun removeEldestEntry(
                eldest: MutableMap.MutableEntry<String, Pair<Int, Int>>?,
            ): Boolean = size > 64
        }

    fun sizeOf(path: String): Pair<Int, Int>? {
        val p = path.trim()
        if (p.isEmpty()) return null
        sizes[p]?.let {
            return it
        }
        val bound =
            runCatching {
                BitmapFactory.Options()
                    .apply { inJustDecodeBounds = true }
                    .also { BitmapFactory.decodeFile(p, it) }
            }
                .getOrNull() ?: return null
        if (bound.outWidth <= 0 || bound.outHeight <= 0) return null
        val r = bound.outWidth to bound.outHeight
        sizes[p] = r
        return r
    }

    fun big(path: String, side: Int): ImageBitmap? = thumb(path, side)

    fun view(path: String, maxSide: Int = 2560): ImageBitmap? {
        if (!File(path).isFile) return null
        val bound = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        runCatching { BitmapFactory.decodeFile(path, bound) }
        val w = bound.outWidth
        val h = bound.outHeight
        if (w <= 0 || h <= 0) return null
        val longest = maxOf(w, h)
        var sample = 1
        while (longest / (sample * 2) >= maxSide) sample *= 2
        val px = (w / sample).toLong() * (h / sample)
        val o =
            BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig =
                    if (px <= 4_000_000L) Bitmap.Config.ARGB_8888 else Bitmap.Config.RGB_565
            }
        return runCatching { BitmapFactory.decodeFile(path, o)?.asImageBitmap() }.getOrNull()
    }
}