/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:06
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.core.data.io.store

import android.content.Context
import java.io.File

object Layout {
    const val VER = 3
    private const val MARK = ".layout"
    const val DATA = "data"
    const val CFG = "data/configs"
    const val PREFS = "data/prefs"
    const val USER = "data/user"
    const val COMPRESS = "data/compress"
    const val STAT = "data/statistics"
    const val KERNEL = "data/kernel"
    const val IMG = "img"
    const val WALL = "img/wall"
    const val AVATAR = "img/avatars"
    const val CHAT = "img/imgs"
    const val FACE = "img/faces"
    const val BRAND = "img/brands"
    const val SHOT = "img/shots"
    const val CACHE = "cache"
    const val ATTACH = "cache/attach"
    const val APK = "cache/update"

    private val DIRS =
        listOf(
            CFG,
            PREFS,
            USER,
            COMPRESS,
            STAT,
            KERNEL,
            WALL,
            AVATAR,
            CHAT,
            FACE,
            BRAND,
            SHOT,
            ATTACH,
            APK,
        )

    private fun root(ctx: Context): File = ctx.filesDir

    fun dir(ctx: Context, name: String): File =
        File(root(ctx), name).also { runCatching { it.mkdirs() } }

    fun file(ctx: Context, name: String, sub: String): File = File(dir(ctx, name), sub)

    fun migrate(ctx: Context) {
        val mark = File(root(ctx), MARK)
        if (mark.isFile && mark.readText().trim() == VER.toString()) return
        listOf(
                "configs" to CFG,
                "js" to "$USER/js",
                "linux" to "$USER/linux",
                "noti" to "$USER/noti",
                "attach" to ATTACH,
                "update" to APK,
                "restore" to "$COMPRESS/restore",
                "wall" to WALL,
                "avatars" to AVATAR,
                "imgs" to CHAT,
                "faces" to FACE,
                "brands" to BRAND,
                "shots" to SHOT,
            )
            .forEach { (old, now) -> runCatching { move(ctx, old, now) } }
        DIRS.forEach { dir(ctx, it) }
        runCatching { mark.writeText(VER.toString()) }
    }

    private fun move(ctx: Context, old: String, now: String) {
        val src = File(root(ctx), old)
        if (!src.isDirectory) return
        val dst = dir(ctx, now)
        src.listFiles()?.forEach { f ->
            val t = File(dst, f.name)
            if (t.exists()) return@forEach
            runCatching {
                if (!f.renameTo(t)) f.copyRecursively(t, overwrite = false)
            }
        }
        runCatching { if (src.listFiles()?.isEmpty() == true) src.delete() }
    }
}
