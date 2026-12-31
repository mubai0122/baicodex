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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import b.ai.agent.persona.Personas
import b.ai.core.cfg.app.Cfg
import b.ai.core.data.io.store.Layout
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap

object Avatar {

    private const val SIDE = 256
    private const val QUALITY = 90

    private fun dir(ctx: Context): File = Layout.dir(ctx, Layout.AVATAR).apply { mkdirs() }

    fun importFrom(ctx: Context, uri: Uri): String? {
        val bmp =
            runCatching {
                ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
            }
                .getOrNull() ?: return null
        val scaled = cropSquare(bmp)
        val f = File(dir(ctx), "av-${System.currentTimeMillis()}-${(0..999).random()}.jpg")
        val ok = runCatching {
            FileOutputStream(f).use { scaled.compress(Bitmap.CompressFormat.JPEG, QUALITY, it) }
        }
            .getOrDefault(false)
        if (scaled !== bmp) scaled.recycle()
        bmp.recycle()
        return if (ok) f.absolutePath else null
    }

    private fun cropSquare(src: Bitmap): Bitmap {
        val side = minOf(src.width, src.height)
        val x = (src.width - side) / 2
        val y = (src.height - side) / 2
        val cut = Bitmap.createBitmap(src, x, y, side, side)
        return if (side <= SIDE) cut else Bitmap.createScaledBitmap(cut, SIDE, SIDE, true)
    }

    private val cache = ConcurrentHashMap<String, ImageBitmap>()

    fun bitmap(path: String): ImageBitmap? {
        val p = path.trim()
        if (p.isEmpty()) return null
        cache[p]?.let {
            return it
        }

        val bmp = runCatching { BitmapFactory.decodeFile(p) }.getOrNull() ?: return null
        val out = bmp.asImageBitmap()
        cache[p] = out
        return out
    }

    fun forget(path: String) {
        cache.remove(path.trim())
    }

    fun aiPath(): String =
        when (Cfg.avatarAiMode) {
            "custom" -> Cfg.avatarAi.trim()
            else -> Personas.current()?.avatar?.trim().orEmpty()
        }
}
