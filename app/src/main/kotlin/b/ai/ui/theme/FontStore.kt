/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:25
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.theme

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import b.ai.App
import b.ai.R
import java.io.File

val LocalAiFont = compositionLocalOf<FontFamily> { FontFamily.Default }

val LocalUserFont = compositionLocalOf<FontFamily> { FontFamily.Default }

object FontStore {

    private val EXTS = setOf("ttf", "otf", "ttc")

    private val cache = HashMap<String, Pair<Long, FontFamily>>()

    fun dir(): File {
        val base = App.self.getExternalFilesDir(null) ?: App.self.filesDir
        return File(base, "fonts").apply { if (!isDirectory) mkdirs() }
    }

    fun files(): List<File> = runCatching {
        dir()
            .listFiles { f -> f.isFile && f.extension.lowercase() in EXTS }
            ?.sortedBy { it.name.lowercase() } ?: emptyList()
    }
        .getOrDefault(emptyList())

    fun import(ctx: Context, uri: Uri): File? = runCatching {
        val raw = name(ctx, uri) ?: "font_${System.currentTimeMillis()}.ttf"

        val safe = raw.replace(Regex("[^A-Za-z0-9._-]"), "_")
        if (safe.substringAfterLast('.', "").lowercase() !in EXTS) return null
        val out = File(dir(), safe)
        ctx.contentResolver.openInputStream(uri)?.use { ins ->
            out.outputStream().use { o -> ins.copyTo(o) }
        } ?: return null
        out
    }
        .getOrNull()

    private fun name(ctx: Context, uri: Uri): String? = runCatching {
        ctx.contentResolver.query(uri, null, null, null, null)?.use { c ->
            val i = c.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
            if (i >= 0 && c.moveToFirst()) c.getString(i) else null
        }
    }
        .getOrNull()

    @Synchronized
    fun family(path: String): FontFamily? {
        if (path.isBlank()) return null
        val f = File(path)
        if (!f.isFile) return null
        val hit = cache[f.absolutePath]
        if (hit != null && hit.first == f.lastModified()) return hit.second
        val fam = runCatching { FontFamily(Font(f)) }.getOrNull() ?: return null
        cache[f.absolutePath] = f.lastModified() to fam
        return fam
    }

    fun label(path: String): String {
        if (path.isBlank()) return b.ai.App.self.getString(R.string.tx_18c63459)
        return File(path).nameWithoutExtension
    }

    fun options(): List<String> = listOf("") + files().map { it.absolutePath }
}
