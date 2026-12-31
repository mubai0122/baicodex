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

package b.ai.core.media.wall

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import b.ai.core.data.io.store.Layout
import b.ai.core.misc.state.MainStateMap
import b.ai.native.media.Blur
import java.io.BufferedOutputStream
import java.io.DataOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

object Wallpaper {

    private const val LONG_SIDE = 1600

    private const val WORK_W = 720

    private const val PV_W = 128

    private const val CACHE_VER = 2

    @Volatile private var app: Context? = null

    private fun dir(ctx: Context): File =
        Layout.dir(ctx, Layout.WALL).apply { runCatching { mkdirs() } }

    private val stamps = HashMap<String, Int>()

    private fun stamp(path: String): Int =
        synchronized(stamps) {
            stamps.getOrPut(path) {
                val f = File(path)
                val fp = runCatching { "${f.length()}@${f.lastModified()}" }.getOrDefault("0@0")
                val h = "$path#$fp#$CACHE_VER".hashCode()
                if (h < 0) -h else h
            }
        }

    private fun bgFile(ctx: Context, path: String, blur: Int): File =
        File(dir(ctx), "bg_${stamp(path)}_$blur.jpg")

    private fun pvFile(ctx: Context, path: String): File = File(dir(ctx), "pv_${stamp(path)}.raw")

    private var cacheKey = ""
    private var cacheImg: ImageBitmap? = null

    private val ready = MainStateMap<String, ImageBitmap>()
    private val working = java.util.Collections.synchronizedSet(HashSet<String>())
    private val io = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val pvCache = HashMap<String, ImageBitmap?>()

    fun warm(ctx: Context, path: String, blur: Int) {
        app = ctx.applicationContext
        if (path.isBlank()) return
        preview(path)
        cached(path, blur)
    }

    fun cached(path: String, blur: Int): ImageBitmap? {
        if (path.isBlank()) return null
        val b = blur.coerceIn(0, 100)
        val key = "$path#$b"
        ready[key]?.let {
            return it
        }
        if (!working.add(key)) return null
        val ctx = app
        io.launch {
            val img = runCatching {
                if (ctx == null) compute(path, b) else load(ctx, path, b)
            }
                .getOrNull()
            if (img != null) ready[key] = img
            working.remove(key)
        }
        return null
    }

    fun preview(path: String): ImageBitmap? {
        if (path.isBlank()) return null
        val ctx = app ?: return null
        val f = pvFile(ctx, path)
        synchronized(pvCache) { if (pvCache.containsKey(f.name)) return pvCache[f.name] }
        val img = runCatching { readPv(f) }.getOrNull()
        synchronized(pvCache) { pvCache[f.name] = img }
        return img
    }

    fun import(ctx: Context, uri: Uri): String? {
        app = ctx.applicationContext
        val src =
            runCatching {
                ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
            }
                .getOrNull() ?: return null
        val long = max(src.width, src.height)
        val scaled =
            if (long > LONG_SIDE) {
                val k = LONG_SIDE.toFloat() / long
                Bitmap.createScaledBitmap(
                    src,
                    (src.width * k).toInt(),
                    (src.height * k).toInt(),
                    true,
                )
            } else src
        val f = File(dir(ctx), "bg.jpg")
        runCatching {
            FileOutputStream(f).use { scaled.compress(Bitmap.CompressFormat.JPEG, 88, it) }
        }

        cacheKey = ""
        cacheImg = null
        ready.clear()
        synchronized(pvCache) { pvCache.clear() }
        synchronized(stamps) { stamps.clear() }
        runCatching { savePv(ctx, f.absolutePath, scaled) }
        if (scaled !== src) scaled.recycle()
        src.recycle()
        purge(ctx, setOf(pvFile(ctx, f.absolutePath).name))
        return f.absolutePath
    }

    private fun purge(ctx: Context, keep: Set<String>) {
        runCatching {
            dir(ctx).listFiles()?.forEach { f ->
                if (f.isFile && f.name != "bg.jpg" && f.name !in keep) f.delete()
            }
        }
    }

    private fun load(ctx: Context, path: String, blur: Int): ImageBitmap? {
        val key = "$path#$blur"
        synchronized(this) { if (key == cacheKey) return cacheImg }
        val f = bgFile(ctx, path, blur)
        if (f.length() > 0L) {
            val hit = runCatching { BitmapFactory.decodeFile(f.absolutePath) }.getOrNull()
            if (hit != null) {
                val img = hit.asImageBitmap()
                synchronized(this) {
                    cacheKey = key
                    cacheImg = img
                }
                return img
            }
            runCatching { f.delete() }
        }
        val bmp = computeBmp(path, blur) ?: return null
        runCatching { saveBg(ctx, path, blur, bmp) }
        val img = bmp.asImageBitmap()
        synchronized(this) {
            cacheKey = key
            cacheImg = img
        }
        return img
    }

    private fun computeBmp(path: String, blur: Int): Bitmap? {
        val src = runCatching { BitmapFactory.decodeFile(path) }.getOrNull() ?: return null
        val w = minOf(src.width, WORK_W)
        val h = (src.height * (w.toFloat() / src.width)).toInt().coerceAtLeast(1)
        val small = if (w < src.width) Bitmap.createScaledBitmap(src, w, h, true) else src
        if (small !== src) src.recycle()
        if (blur <= 0) return small
        val pix = IntArray(small.width * small.height)
        small.getPixels(pix, 0, small.width, 0, 0, small.width, small.height)
        Blur.box2(pix, small.width, small.height, radius(small.width, blur))
        val out = Bitmap.createBitmap(small.width, small.height, Bitmap.Config.ARGB_8888)
        out.setPixels(pix, 0, small.width, 0, 0, small.width, small.height)
        small.recycle()
        return out
    }

    private fun compute(path: String, blur: Int): ImageBitmap? {
        val key = "$path#$blur"
        synchronized(this) { if (key == cacheKey) return cacheImg }
        val bmp = computeBmp(path, blur) ?: return null
        val img = bmp.asImageBitmap()
        synchronized(this) {
            cacheKey = key
            cacheImg = img
        }
        return img
    }

    private fun radius(w: Int, blur: Int): Int =
        (blur / 100f * 40f * (w / WORK_W.toFloat())).toInt().coerceAtLeast(1)

    private fun saveBg(ctx: Context, path: String, blur: Int, bmp: Bitmap) {
        runCatching {
            FileOutputStream(bgFile(ctx, path, blur)).use {
                bmp.compress(Bitmap.CompressFormat.JPEG, 88, it)
            }
        }
        savePv(ctx, path, bmp)
    }

    private fun savePv(ctx: Context, path: String, bmp: Bitmap) {
        val w = PV_W.coerceAtMost(bmp.width).coerceAtLeast(8)
        val h = (bmp.height * (w.toFloat() / bmp.width)).toInt().coerceAtLeast(8)
        val small = Bitmap.createScaledBitmap(bmp, w, h, true)
        val pix = IntArray(w * h)
        small.getPixels(pix, 0, w, 0, 0, w, h)
        if (small !== bmp) small.recycle()
        val f = pvFile(ctx, path)
        runCatching {
            DataOutputStream(BufferedOutputStream(FileOutputStream(f), 64 * 1024)).use { o ->
                o.writeInt(w)
                o.writeInt(h)
                for (p in pix) o.writeInt(p)
            }
        }
        val keep = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        keep.setPixels(pix, 0, w, 0, 0, w, h)
        synchronized(pvCache) { pvCache[f.name] = keep.asImageBitmap() }
    }

    private fun readPv(f: File): ImageBitmap? {
        if (f.length() <= 0L) return null
        runCatching {
            val all = f.readBytes()
            if (all.size < 8) return null
            val buf = java.nio.ByteBuffer.wrap(all).order(java.nio.ByteOrder.BIG_ENDIAN)
            val w = buf.int
            val h = buf.int
            if (w !in 1..4096 || h !in 1..4096) return null
            val need = w * h * 4
            if (all.size - 8 < need) return null
            val pix = IntArray(w * h)
            buf.asIntBuffer().get(pix)
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            bmp.setPixels(pix, 0, w, 0, 0, w, h)
            return bmp.asImageBitmap()
        }
        return null
    }
}
