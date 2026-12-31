/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-30
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.core.data.io.store

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import java.io.File

object Opener {
    private const val AUTHORITY = "%s.fileprovider"

    fun open(ctx: Context, path: String): String? {
        val uri: Uri =
            if (path.startsWith("content://")) {
                Uri.parse(path)
            } else {
                val f = File(path)
                if (!f.exists() || !f.isFile) return "文件不存在：$path"
                runCatching {
                    FileProvider.getUriForFile(ctx, AUTHORITY.format(ctx.packageName), f)
                }
                    .getOrNull() ?: return "无法生成共享链接（请确认文件在应用目录内）：$path"
            }
        val mime = mimeOf(ctx, uri, path)
        val view =
            Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mime)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                clipData = ClipData.newRawUri("", uri)
            }
        val chooser =
            Intent.createChooser(view, "用其他应用打开").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        return runCatching { ctx.startActivity(chooser) }
            .exceptionOrNull()
            ?.let {
                "没有可用的打开方式：${it.message}"
            }
    }

    private fun mimeOf(ctx: Context, uri: Uri, path: String): String {
        if (path.startsWith("content://")) {
            runCatching { ctx.contentResolver.getType(uri) }
                .getOrNull()
                ?.takeIf { it.isNotBlank() }
                ?.let {
                    return it
                }
        }
        val name = Attach.nameOf(path)
        val ext = name.substringAfterLast('.', "").lowercase()
        if (ext == "apk") return "application/vnd.android.package-archive"
        return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
            ?: "application/octet-stream"
    }

    fun share(ctx: Context, path: String): String? {
        val f = File(path)
        if (!f.exists() || !f.isFile) return "文件不存在：${f.name}"
        val uri =
            runCatching {
                FileProvider.getUriForFile(ctx, AUTHORITY.format(ctx.packageName), f)
            }
                .getOrNull() ?: return "无法生成共享链接（请确认文件在应用目录内）"
        val send =
            Intent(Intent.ACTION_SEND).apply {
                type = mimeOf(ctx, uri, path)
                putExtra(Intent.EXTRA_STREAM, uri)
                clipData = ClipData.newRawUri("", uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        val chooser =
            Intent.createChooser(send, "分享到").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        return runCatching { ctx.startActivity(chooser) }
            .exceptionOrNull()
            ?.let {
                "拉起分享面板失败：${it.message}"
            }
    }

    fun openDir(ctx: Context, path: String): String? {
        val f = File(path)
        if (!f.isDirectory) return "目录不存在：$path"
        val uri =
            runCatching {
                FileProvider.getUriForFile(ctx, AUTHORITY.format(ctx.packageName), f)
            }
                .getOrNull() ?: return "无法生成目录链接（请确认该目录在应用可共享范围内）"
        val view =
            Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "resource/folder")
                clipData = ClipData.newRawUri("", uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        return runCatching { ctx.startActivity(view) }
            .exceptionOrNull()
            ?.let {
                "没有能打开目录的应用：${it.message}"
            }
    }
}
