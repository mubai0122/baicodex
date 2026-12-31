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
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import b.ai.core.cfg.app.Cfg
import java.io.File

object Attach {
    private fun limitBytes(): Long = Cfg.attachCopyMax.coerceIn(1, 4096).toLong() * 1024L * 1024L

    fun importFrom(ctx: Context, uri: Uri): String? {
        val size = querySize(ctx, uri)
        if (size != null && size > limitBytes()) return refUri(ctx, uri)
        val name = queryName(ctx, uri) ?: "file-${System.currentTimeMillis()}"
        val dir = Layout.dir(ctx, Layout.ATTACH).apply { mkdirs() }
        val safe = name.replace('/', '_').take(80)
        val direct = File(dir, safe)
        val target =
            if (direct.exists()) File(dir, "${System.currentTimeMillis()}-$safe") else direct
        val copied = runCatching {
            ctx.contentResolver.openInputStream(uri)?.use { ins ->
                target.outputStream().use { out -> ins.copyTo(out) }
            }
            target.length()
        }
            .getOrNull()
        if (copied == null) {
            runCatching { target.delete() }
            return null
        }
        if (copied > limitBytes()) {
            runCatching { target.delete() }
            return refUri(ctx, uri)
        }
        return target.absolutePath
    }

    private fun refUri(ctx: Context, uri: Uri): String {
        runCatching {
            ctx.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
        }
        return uri.toString()
    }

    fun nameOf(path: String): String {
        if (path.startsWith("content://")) {
            val seg = Uri.parse(path).lastPathSegment.orEmpty()
            return Uri.decode(seg.substringAfterLast('/')).ifBlank { "附件" }
        }
        return path.substringAfterLast('/')
    }

    private fun querySize(ctx: Context, uri: Uri): Long? = runCatching {
        ctx.contentResolver.query(uri, null, null, null, null)?.use { c ->
            if (!c.moveToFirst()) return@use null
            val i = c.getColumnIndex(OpenableColumns.SIZE)
            if (i < 0 || c.isNull(i)) null else c.getLong(i)
        }
    }
        .getOrNull()

    private fun queryName(ctx: Context, uri: Uri): String? = runCatching {
        ctx.contentResolver.query(uri, null, null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                val i = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (i >= 0) c.getString(i) else null
            } else null
        }
    }
        .getOrNull()
}
