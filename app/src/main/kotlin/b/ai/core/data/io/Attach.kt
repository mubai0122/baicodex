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

package b.ai.core.data.io

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import b.ai.core.cfg.app.Cfg
import java.io.File

/**
 * 任意文件附件。
 *
 * 小文件（<= Cfg.attachCopyMax MB）复制进私有目录，模型可以直接按路径读；
 * 大文件只做「持久授权 + 引用」：返回 content:// 字符串，零复制、零额外占用，选完立刻出现在输入框。
 * 以前无条件复制：1GB 的 APK 要拷好几分钟、还白白多占一份空间，用户看到的就是「卡住 + 存储变多」。
 */
object Attach {
    /** 复制阈值：配置按 MB 存，这里换算成字节 */
    private fun limitBytes(): Long = Cfg.attachCopyMax.coerceIn(1, 4096).toLong() * 1024L * 1024L

    /**
     * 导入一个选中的文件。
     * @return 小文件返回私有目录绝对路径；大文件返回已持久授权的 content:// URI；失败返回 null
     */
    fun importFrom(ctx: Context, uri: Uri): String? {
        val size = querySize(ctx, uri)
        //体积已知且超阈值：直接引用原文件，一次字节都不拷
        if (size != null && size > limitBytes()) return refUri(ctx, uri)
        val name = queryName(ctx, uri) ?: "file-${System.currentTimeMillis()}"
        val dir = Layout.dir(ctx, Layout.ATTACH).apply { mkdirs() }
        val safe = name.replace('/', '_').take(80)
        val direct = File(dir, safe)
        val target = if (direct.exists()) File(dir, "${System.currentTimeMillis()}-$safe") else direct
        val copied = runCatching {
            ctx.contentResolver.openInputStream(uri)?.use { ins ->
                target.outputStream().use { out -> ins.copyTo(out) }
            }
            target.length()
        }.getOrNull()
        //复制失败 / 中断：把半截文件删掉，不然它会一直占着空间
        if (copied == null) {
            runCatching { target.delete() }
            return null
        } //复制失败清理
        //体积未知的来源：拷完才发现超阈值，一样退回引用，别留一份大副本
        if (copied > limitBytes()) {
            runCatching { target.delete() }
            return refUri(ctx, uri)
        } //超大则改引用
        return target.absolutePath
    } //导入附件

    /** 持久授权 + 转成 content:// 引用；授权失败（少见）就退回普通 URI 串 */
    private fun refUri(ctx: Context, uri: Uri): String {
        runCatching {
            ctx.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return uri.toString()
    } //引用原文件

    /** 显示名：content:// 取最后一段解码，普通路径取文件名 */
    fun nameOf(path: String): String {
        if (path.startsWith("content://")) {
            val seg = Uri.parse(path).lastPathSegment.orEmpty()
            return Uri.decode(seg.substringAfterLast('/')).ifBlank { "附件" }
        }
        return path.substringAfterLast('/')
    } //附件显示名

    /** 查体积：拿不到就返回 null（交给复制后兜底判断） */
    private fun querySize(ctx: Context, uri: Uri): Long? = runCatching {
        ctx.contentResolver.query(uri, null, null, null, null)?.use { c ->
            if (!c.moveToFirst()) return@use null
            val i = c.getColumnIndex(OpenableColumns.SIZE)
            if (i < 0 || c.isNull(i)) null else c.getLong(i)
        }
    }.getOrNull()

    private fun queryName(ctx: Context, uri: Uri): String? = runCatching {
        ctx.contentResolver.query(uri, null, null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                val i = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (i >= 0) c.getString(i) else null
            } else null
        }
    }.getOrNull()
} //文件附件
