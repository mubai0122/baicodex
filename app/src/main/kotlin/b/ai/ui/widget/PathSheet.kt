/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-06
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * 本文件作用：聊天正文里点到本地路径时弹出的「打开方式」面板。
 * 提供四条出路：交给外部应用（ACTION_VIEW 选择器）、内置预览（html/svg 走 WebView，纯文本走卡内滚动）、
 * 分享（ACTION_SEND + FileProvider）、复制路径；文件不存在时只保留可用的动作并给出提示。
 */

package b.ai.ui.widget

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.webkit.MimeTypeMap
import android.widget.Toast
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import b.ai.core.data.io.Opener
import b.ai.ui.dialog.ScrimCard
import b.ai.ui.glass.glassScrollState
import b.ai.ui.glass.liquidBg
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.AccentBlueSoft
import b.ai.ui.theme.DangerRed
import b.ai.ui.theme.SurfaceMuted
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.App
import b.ai.R
import java.io.File

/** 内置预览能接的类型：html/svg 交给 WebView，其余纯文本在卡片内滚动 */
private fun previewKindOf(path: String): String? {
    val ext = path.substringAfterLast('.', "").lowercase()
    return when (ext) {
        "svg" -> "svg"
        "html", "htm", "xhtml" -> "html"
        "txt", "md", "markdown", "json", "xml", "yaml", "yml", "log", "csv", "ini", "conf",
        "properties", "toml", "kt", "kts", "java", "py", "js", "ts", "tsx", "css", "sh",
        "rs", "c", "h", "cpp", "gradle" -> "text"
        else -> null
    }
} //可预览类型

/** MIME：先按扩展名查系统表，apk 单独处理，兜底成二进制流 */
private fun mimeOfPath(path: String): String {
    val ext = path.substringAfterLast('.', "").lowercase()
    if (ext == "apk") return "application/vnd.android.package-archive"
    if (ext.isEmpty()) return "application/octet-stream"
    return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "application/octet-stream"
} //推断 MIME

/** 外部存储与私有目录都走 FileProvider 换 content://，拿不到就返回 null */
private fun sharedUri(ctx: Context, path: String): Uri? = runCatching {
    FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", File(path))
}.getOrNull()

/** 分享：文件走 EXTRA_STREAM，选择器必须用 ClipData 带上读授权 */
private fun shareFile(ctx: Context, path: String) {
    val uri = sharedUri(ctx, path) ?: run {
        Toast.makeText(ctx, App.self.getString(R.string.ps_share_fail), Toast.LENGTH_SHORT).show()
        return
    }
    val send = Intent(Intent.ACTION_SEND).apply {
        type = mimeOfPath(path)
        putExtra(Intent.EXTRA_STREAM, uri)
        clipData = ClipData.newRawUri("", uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    runCatching {
        ctx.startActivity(Intent.createChooser(send, App.self.getString(R.string.ps_share)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }.onFailure { Toast.makeText(ctx, App.self.getString(R.string.ps_share_none), Toast.LENGTH_SHORT).show() }
} //分享文件

/** 复制到剪贴板并说明结果，避免点了像没反应 */
private fun copyText(ctx: Context, text: String, done: String) {
    val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    cm.setPrimaryClip(ClipData.newPlainText("bai", text))
    Toast.makeText(ctx, done, Toast.LENGTH_SHORT).show()
} //复制文本

/**
 * 路径面板本体：一个 Dialog 承载全部状态（动作列表 ↔ 文本预览），不再叠第二层窗口。
 * @param path 正文里被点中的绝对路径（可能已失效，卡片会显示「文件不存在」并只保留复制类动作）
 */
@Composable
fun PathSheet(path: String, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val exists = remember(path) { File(path).let { it.exists() && it.isFile } }
    val name = remember(path) { path.substringAfterLast('/').ifBlank { path } }
    val dir = remember(path) { path.substringBeforeLast('/', "") }
    val kind = remember(path) { previewKindOf(path) }
    //文本预览态：null = 还在动作列表；非 null = 正在卡片内看正文
    var body by remember(path) { mutableStateOf<String?>(null) }
    //html / svg 交给现成的全屏 WebView 预览
    var doc by remember(path) { mutableStateOf<String?>(null) }
    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        //Dialog 的根必须自己铺满：ScrimCard 内部是 fillMaxSize 的居中盒
        Box(Modifier.fillMaxSize()) {
            ScrimCard(onDismiss = onClose) {
                val text = body
                if (text != null) {
                    //文本预览态：同一张卡片切内容，返回键先退回动作列表
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            name,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        Box(
                            Modifier
                                .size(28.dp)
                                .liquidBg(CircleShape, tint = SurfaceMuted)
                                .tap { body = null },
                            contentAlignment = Alignment.Center
                        ) { Text("✕", fontSize = 13.sp, color = TextSecondary) }
                    }
                    Spacer(Modifier.height(10.dp))
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(max = 400.dp)
                            .liquidBg(RoundedCornerShape(12.dp), tint = SurfaceMuted)
                            .verticalScroll(glassScrollState())
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            lineHeight = 18.sp,
                            color = TextPrimary
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.fillMaxWidth()) {
                        Text(
                            App.self.getString(R.string.ps_copy_all),
                            fontSize = 12.5.sp,
                            color = TextPrimary,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            modifier = Modifier
                                .weight(1f)
                                .liquidBg(RoundedCornerShape(10.dp), tint = SurfaceMuted)
                                .tap { copyText(ctx, text, App.self.getString(R.string.ps_copied_all)) }
                                .padding(vertical = 10.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            App.self.getString(R.string.ps_open_with),
                            fontSize = 12.5.sp,
                            color = b.ai.ui.theme.OnAccent,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            modifier = Modifier
                                .weight(1f)
                                .liquidBg(RoundedCornerShape(10.dp), tint = AccentBlue)
                                .tap { Opener.open(ctx, path)?.let { Toast.makeText(ctx, it, Toast.LENGTH_SHORT).show() } }
                                .padding(vertical = 10.dp)
                        )
                    }
                    return@ScrimCard
                }
                //标题行：文件名 + 右上角关闭
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        name,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Box(
                        Modifier
                            .size(28.dp)
                            .liquidBg(CircleShape, tint = SurfaceMuted)
                            .tap { onClose() },
                        contentAlignment = Alignment.Center
                    ) { Text("✕", fontSize = 13.sp, color = TextSecondary) }
                }
                //完整路径：长路径折两行截断，标题里已经有文件名了，这里给的是所在位置
                Spacer(Modifier.height(6.dp))
                Text(
                    path,
                    fontSize = 10.5.sp,
                    color = TextSecondary,
                    fontFamily = FontFamily.Monospace,
                    lineHeight = 15.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (!exists) {
                    Spacer(Modifier.height(5.dp))
                    Text(App.self.getString(R.string.ps_gone), fontSize = 10.5.sp, color = DangerRed)
                }
                Spacer(Modifier.height(12.dp))
                PathAct(
                    icon = { c -> IcExport(c, 17.dp) },
                    title = App.self.getString(R.string.ps_open_with),
                    sub = App.self.getString(R.string.ps_open_with_sub),
                    enabled = exists
                ) {
                    Opener.open(ctx, path)?.let { Toast.makeText(ctx, it, Toast.LENGTH_SHORT).show() }
                }
                Spacer(Modifier.height(8.dp))
                PathAct(
                    icon = { c -> IcCode(c, 17.dp) },
                    title = App.self.getString(R.string.ps_inline_preview),
                    sub = when (kind) {
                        "html" -> App.self.getString(R.string.ps_preview_page)
                        "svg" -> App.self.getString(R.string.ps_preview_image)
                        "text" -> App.self.getString(R.string.ps_preview_text)
                        else -> App.self.getString(R.string.ps_preview_unsupported)
                    },
                    enabled = exists && kind != null
                ) {
                    if (kind == "text") {
                        val t = runCatching { File(path).readText() }.getOrNull()
                        if (t == null) {
                            Toast.makeText(ctx, App.self.getString(R.string.ps_read_fail), Toast.LENGTH_SHORT).show()
                        } else {
                            body = t
                        }
                    } else {
                        val t = runCatching { File(path).readText() }.getOrNull()
                        if (t == null) {
                            Toast.makeText(ctx, App.self.getString(R.string.ps_read_fail), Toast.LENGTH_SHORT).show()
                        } else {
                            doc = t
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                PathAct(
                    icon = { c -> IcSend(c, 17.dp) },
                    title = App.self.getString(R.string.ps_share),
                    sub = App.self.getString(R.string.ps_share_sub),
                    enabled = exists
                ) { shareFile(ctx, path) }
                Spacer(Modifier.height(8.dp))
                PathAct(
                    icon = { c -> IcCopy(c, 15.dp) },
                    title = App.self.getString(R.string.ps_copy_path),
                    sub = if (dir.isEmpty()) App.self.getString(R.string.ps_copy_path_sub) else App.self.getString(R.string.b6_path_with_dir, dir),
                    enabled = true
                ) { copyText(ctx, path, App.self.getString(R.string.ps_path_copied)) }
            }
        }
    }
    //全屏预览挂在外层：自带的 Dialog 会盖在路径卡片之上，关掉就回到卡片
    val d = doc
    if (d != null) PreviewFullscreen(d, kind ?: "html") { doc = null }
} //路径面板

/** 面板里的一行动作：左侧圆形图标槽 + 标题 / 说明，禁用态整体降到次要色 */
@Composable
private fun PathAct(
    icon: @Composable (Color) -> Unit,
    title: String,
    sub: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .liquidBg(RoundedCornerShape(12.dp), tint = SurfaceMuted)
            .tap(enabled = enabled) { onClick() }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(30.dp)
                .liquidBg(CircleShape, tint = AccentBlueSoft),
            contentAlignment = Alignment.Center
        ) { icon(if (enabled) AccentBlue else TextSecondary) }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                title,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (enabled) TextPrimary else TextSecondary
            )
            Spacer(Modifier.height(2.dp))
            Text(sub, fontSize = 10.5.sp, color = TextSecondary, lineHeight = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
} //动作行