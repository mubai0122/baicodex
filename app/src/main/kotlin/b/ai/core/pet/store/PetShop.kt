/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-22 13:00:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.core.pet.store

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.drawable.AnimationDrawable
import android.graphics.drawable.BitmapDrawable
import b.ai.core.cfg.app.Cfg
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import org.json.JSONObject

object PetShop {

    const val ROOT = "https://raw.githubusercontent.com/hunmer/aboutme-pets/main/"

    data class Item(
        val id: String,
        val name: String,
        val desc: String,
        val cover: String,
        val manifest: String,
        val actions: String,
    )

    data class Anim(
        val id: String,
        val name: String,
        val category: String,
        val webp: String,
        val fw: Int,
        val fh: Int,
        val cols: Int,
        val rows: Int,
        val frameCount: Int,
        val fps: Int,
    )

    fun dir(ctx: Context, id: String): File = File(File(ctx.filesDir, "petstore"), id)

    private fun shopFile(ctx: Context): File = File(File(ctx.filesDir, "petstore"), "pets.json")

    internal fun encPath(path: String): String =
        path.split('/').joinToString("/") { URLEncoder.encode(it, "UTF-8").replace("+", "%20") }

    internal fun parseShop(text: String): List<Item> {
        val out = ArrayList<Item>()
        runCatching {
            val arr = JSONObject(text).optJSONArray("pets") ?: return out
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val id = o.optString("id")
                if (id.isBlank()) continue
                out +=
                    Item(
                        id = id,
                        name = o.optString("name"),
                        desc = o.optString("description"),
                        cover = o.optString("cover"),
                        manifest = o.optString("manifest"),
                        actions = o.optString("actions"),
                    )
            }
        }
            .onFailure {
                return emptyList()
            }
        return out
    }

    internal fun parseAnims(text: String): List<Anim> {
        val out = ArrayList<Anim>()
        runCatching {
            val arr = JSONObject(text).optJSONArray("animations") ?: return out
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val webp = o.optJSONObject("sources")?.optString("webp").orEmpty()
                val ss = o.optJSONObject("spritesheet") ?: continue
                out +=
                    Anim(
                        id = o.optString("id"),
                        name = o.optString("name"),
                        category = o.optString("category"),
                        webp = webp,
                        fw = ss.optInt("frameWidth", 0),
                        fh = ss.optInt("frameHeight", 0),
                        cols = ss.optInt("columns", 1).coerceAtLeast(1),
                        rows = ss.optInt("rows", 1).coerceAtLeast(1),
                        frameCount = ss.optInt("frameCount", 1).coerceAtLeast(1),
                        fps = ss.optInt("fps", 12).coerceAtLeast(1),
                    )
            }
        }
            .onFailure {
                return emptyList()
            }
        return out.filter { it.webp.isNotBlank() && it.fw > 0 && it.fh > 0 }
    }

    fun cached(ctx: Context): List<Item> {
        val f = shopFile(ctx)
        if (!f.isFile || f.length() <= 0L) return emptyList()
        return parseShop(runCatching { f.readText() }.getOrDefault(""))
    }

    fun installed(ctx: Context, id: String): Boolean {
        if (id.isBlank()) return false
        if (!File(dir(ctx, id), "manifest.json").isFile) return false
        val a = idleAnim(ctx, id) ?: return false
        return animReady(ctx, id, a)
    }

    fun animReady(ctx: Context, id: String, anim: Anim): Boolean {
        val f = webpFile(ctx, id, anim)
        return f.isFile && f.length() > 0L
    }

    private fun fetch(url: String, onBytes: ((Long, Long) -> Unit)? = null): ByteArray? =
        runCatching {
            val c = URL(url).openConnection() as HttpURLConnection
            c.connectTimeout = 15000
            c.readTimeout = 20000
            c.instanceFollowRedirects = true
            try {
                if (c.responseCode !in 200..299) null
                else
                    c.inputStream.use { input ->
                        val total = c.contentLengthLong
                        val out = java.io.ByteArrayOutputStream()
                        val buf = ByteArray(32 * 1024)
                        var got = 0L
                        while (true) {
                            val n = input.read(buf)
                            if (n < 0) break
                            out.write(buf, 0, n)
                            got += n
                            onBytes?.invoke(got, total)
                        }
                        out.toByteArray()
                    }
            } finally {
                c.disconnect()
            }
        }
        .getOrNull()

    suspend fun refresh(ctx: Context, force: Boolean = false): List<Item> = withContextIo {
        val file = shopFile(ctx)
        if (!force && file.isFile && file.length() > 0L)
            return@withContextIo parseShop(file.readText())
        val body = fetch(ROOT + "pets.json")
        if (body == null) {
            return@withContextIo if (file.isFile) parseShop(file.readText()) else emptyList()
        }
        file.parentFile?.mkdirs()
        file.writeBytes(body)
        parseShop(String(body))
    }

    suspend fun install(
        ctx: Context,
        item: Item,
        onProgress: ((Float) -> Unit)? = null,
    ): Boolean = withContextIo {
        val base = dir(ctx, item.id)
        base.mkdirs()

        File(base, "manifest.json").delete()
        onProgress?.invoke(0f)
        val m = fetch(ROOT + encPath(item.manifest)) ?: return@withContextIo false
        File(base, "manifest.json").writeBytes(m)
        onProgress?.invoke(0.03f)
        val a = fetch(ROOT + encPath(item.actions))
        if (a != null) File(base, "actions.json").writeBytes(a)
        onProgress?.invoke(0.05f)
        val anims = parseAnims(String(m))
        val idle =
            anims.firstOrNull { it.category.contains("待机") }
                ?: anims.firstOrNull()
                ?: return@withContextIo false
        val sheet = ensure(ctx, item, idle) { p -> onProgress?.invoke(0.05f + p * 0.95f) }
        if (sheet == null) return@withContextIo false
        onProgress?.invoke(1f)
        true
    }

    suspend fun ensure(
        ctx: Context,
        item: Item,
        anim: Anim,
        onProgress: ((Float) -> Unit)? = null,
    ): File? = withContextIo {
        val f = webpFile(ctx, item.id, anim)
        if (f.isFile && f.length() > 0L) {
            onProgress?.invoke(1f)
            return@withContextIo f
        }
        val prefix = item.manifest.substringBeforeLast('/', "")
        val url = ROOT + encPath((if (prefix.isEmpty()) "" else "$prefix/") + anim.webp)

        val tmp = File(f.path + ".part")
        val body =
            fetch(url) { got, total ->
                if (total > 0L) onProgress?.invoke((got.toFloat() / total).coerceIn(0f, 1f))
            }
        if (body == null) return@withContextIo null
        f.parentFile?.mkdirs()
        tmp.writeBytes(body)
        if (!tmp.renameTo(f)) {
            tmp.delete()
            return@withContextIo null
        }
        onProgress?.invoke(1f)
        f
    }

    fun webpFile(ctx: Context, id: String, anim: Anim): File = File(dir(ctx, id), anim.webp)

    fun allAnims(ctx: Context, id: String): List<Anim> {
        val base = dir(ctx, id)
        val out = ArrayList<Anim>()
        for (name in listOf("manifest.json", "actions.json")) {
            val f = File(base, name)
            if (f.isFile) out += parseAnims(runCatching { f.readText() }.getOrDefault(""))
        }
        return out
    }

    fun idleAnim(ctx: Context, id: String): Anim? {
        val all = allAnims(ctx, id)
        return all.firstOrNull { it.category.contains("待机") } ?: all.firstOrNull()
    }

    fun idleReady(ctx: Context, id: String): Pair<Anim, File>? {
        if (!installed(ctx, id)) return null
        val a = idleAnim(ctx, id) ?: return null
        val f = webpFile(ctx, id, a)
        return if (f.isFile && f.length() > 0L) a to f else null
    }

    fun pickAnim(ctx: Context, avoid: String? = null, rnd: Double = Math.random()): Anim? {
        val id = Cfg.petRoleId
        if (id.isBlank() || !installed(ctx, id)) return null
        val all = allAnims(ctx, id)
        if (all.isEmpty()) return null
        val idle = all.firstOrNull { it.category.contains("待机") } ?: all.first()
        if (Cfg.petAnimRandom) {
            val pool = all.filter { it.id != avoid && animReady(ctx, id, it) }
            if (pool.isNotEmpty()) {
                val idx = (rnd * pool.size).toInt().coerceIn(0, pool.size - 1)
                return pool[idx]
            }
            return idle
        }
        val wanted = all.firstOrNull { it.id == Cfg.petAnimId && animReady(ctx, id, it) }
        return wanted ?: idle
    }

    private val boundCache = HashMap<String, FloatArray>()

    fun spriteBounds(ctx: Context, id: String, anim: Anim): FloatArray? {
        val f = webpFile(ctx, id, anim)
        if (!f.isFile || f.length() <= 0L) return null
        val key = f.path + ":" + f.lastModified() + ":" + f.length()
        boundCache[key]?.let {
            return it
        }
        val out = runCatching {
            val heads = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(f.path, heads)
            var sample = 1
            while (maxOf(heads.outWidth, heads.outHeight) / (sample * 2) >= 1024) sample *= 2
            val bmp =
                BitmapFactory.decodeFile(
                    f.path,
                    BitmapFactory.Options().apply { inSampleSize = sample },
                ) ?: return null
            val w = bmp.width
            val h = bmp.height
            if (w <= 0 || h <= 0) return null
            val px = IntArray(w * h)
            bmp.getPixels(px, 0, w, 0, 0, w, h)
            bmp.recycle()
            var l = w
            var t = h
            var r = -1
            var b = -1
            for (y in 0 until h) {
                val row = y * w
                for (x in 0 until w) {

                    if ((px[row + x] ushr 24) > 16) {
                        if (x < l) l = x
                        if (x > r) r = x
                        if (y < t) t = y
                        if (y > b) b = y
                    }
                }
            }
            if (r < 0) null
            else
                floatArrayOf(
                    l.toFloat() / w,
                    t.toFloat() / h,
                    (r + 1).toFloat() / w,
                    (b + 1).toFloat() / h,
                )
        }
            .getOrNull()
        if (out != null) {
            if (boundCache.size > 32) boundCache.clear()
            boundCache[key] = out
        }
        return out
    }

    fun animDrawable(ctx: Context, id: String, anim: Anim): AnimationDrawable? {
        if (id.isBlank() || !animReady(ctx, id, anim)) return null
        val file = webpFile(ctx, id, anim)
        val bmp = BitmapFactory.decodeFile(file.path) ?: return null
        val dur = (1000 / anim.fps).coerceAtLeast(16)
        val d = AnimationDrawable()
        val res = ctx.resources
        for (i in 0 until anim.frameCount) {
            val x = (i % anim.cols) * anim.fw
            val y = (i / anim.cols) * anim.fh
            if (x + anim.fw > bmp.width || y + anim.fh > bmp.height) break
            val cut = android.graphics.Bitmap.createBitmap(bmp, x, y, anim.fw, anim.fh)
            d.addFrame(BitmapDrawable(res, cut), dur)
        }
        if (d.numberOfFrames == 0) return null
        d.isOneShot = false
        return d
    }

    fun idleDrawable(ctx: Context): AnimationDrawable? {
        val anim = pickAnim(ctx) ?: return null
        return animDrawable(ctx, Cfg.petRoleId, anim)
    }

    private suspend fun <T> withContextIo(block: suspend () -> T): T =
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { block() }
}
