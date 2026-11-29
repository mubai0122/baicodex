/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-30
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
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
} //外部打开
