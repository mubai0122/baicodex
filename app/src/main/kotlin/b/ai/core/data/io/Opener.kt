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

/**
 * 本文件作用：把附件交给外部应用打开（MT 管理器、压缩包工具等）。
 * 私有目录里的文件走 FileProvider 换成 content:// 再发 ACTION_VIEW；
 * 大文件附件本身就是 content:// 引用，直接透传，不复制也不额外授权。
 */

package b.ai.core.data.io

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import java.io.File

object Opener {
    /** FileProvider 授权名：与 AndroidManifest 里声明的保持一致 */
    private const val AUTHORITY = "%s.fileprovider"

    /**
     * 用外部应用（含 MT 管理器）打开一个附件路径。
     * @return null 表示已拉起选择器；否则返回失败原因（给 UI 直接提示）
     */
    fun open(ctx: Context, path: String): String? {
        val uri: Uri = if (path.startsWith("content://")) {
            //引用型附件：授权已在选文件时持久化过，直接给出去
            Uri.parse(path)
        } else {
            val f = File(path)
            if (!f.exists() || !f.isFile) return "文件不存在：$path"
            runCatching {
                FileProvider.getUriForFile(ctx, AUTHORITY.format(ctx.packageName), f)
            }.getOrNull() ?: return "无法生成共享链接（请确认文件在应用目录内）：$path"
        }
        val mime = mimeOf(ctx, uri, path)
        val view = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mime)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            //选择器会丢掉授权，必须用 ClipData 显式带上，否则外部应用打不开
            clipData = ClipData.newRawUri("", uri)
        }
        val chooser = Intent.createChooser(view, "用其他应用打开").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return runCatching { ctx.startActivity(chooser) }.exceptionOrNull()?.let {
            "没有可用的打开方式：${it.message}"
        }
    } //打开附件

    /** MIME：content:// 先问 provider，拿不到再按扩展名猜，兜底成通用二进制 */
    private fun mimeOf(ctx: Context, uri: Uri, path: String): String {
        if (path.startsWith("content://")) {
            runCatching { ctx.contentResolver.getType(uri) }.getOrNull()
                ?.takeIf { it.isNotBlank() }?.let { return it }
        }
        val name = Attach.nameOf(path)
        val ext = name.substringAfterLast('.', "").lowercase()
        if (ext == "apk") return "application/vnd.android.package-archive"
        return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "application/octet-stream"
    } //推断 MIME

    /**
     * 分享文件：ACTION_SEND + FileProvider 换成 content://，选择器必须带 ClipData 授权。
     * @return null 表示已拉起分享面板；否则返回失败原因
     */
    fun share(ctx: Context, path: String): String? {
        val f = File(path)
        if (!f.exists() || !f.isFile) return "文件不存在：${f.name}"
        val uri = runCatching {
            FileProvider.getUriForFile(ctx, AUTHORITY.format(ctx.packageName), f)
        }.getOrNull() ?: return "无法生成共享链接（请确认文件在应用目录内）"
        val send = Intent(Intent.ACTION_SEND).apply {
            type = mimeOf(ctx, uri, path)
            putExtra(Intent.EXTRA_STREAM, uri)
            //选择器会丢掉授权，必须显式带上，否则对方收到的是打不开的链接
            clipData = ClipData.newRawUri("", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(send, "分享到").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return runCatching { ctx.startActivity(chooser) }.exceptionOrNull()?.let {
            "拉起分享面板失败：${it.message}"
        }
    } //分享文件

    /**
     * 打开某个目录：交给外部文件管理器（MT 管理器 / 系统文件）。
     * 用 resource/folder 这个私有目录类型，能接的才接；接不了就返回失败原因给 UI 提示。
     */
    fun openDir(ctx: Context, path: String): String? {
        val f = File(path)
        if (!f.isDirectory) return "目录不存在：$path"
        val uri = runCatching {
            FileProvider.getUriForFile(ctx, AUTHORITY.format(ctx.packageName), f)
        }.getOrNull() ?: return "无法生成目录链接（请确认该目录在应用可共享范围内）"
        val view = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "resource/folder")
            clipData = ClipData.newRawUri("", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { ctx.startActivity(view) }.exceptionOrNull()?.let {
            "没有能打开目录的应用：${it.message}"
        }
    } //打开目录
} //外部打开