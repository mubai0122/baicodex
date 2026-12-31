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

package b.ai.ui.widget.kit.sheet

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import b.ai.App
import b.ai.R
import b.ai.core.data.io.store.Opener
import b.ai.ui.dialog.ScrimCard
import b.ai.ui.glass.fx.glassScrollState
import b.ai.ui.glass.fx.liquidBg
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.AccentBlueSoft
import b.ai.ui.theme.DangerRed
import b.ai.ui.theme.SurfaceMuted
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import b.ai.ui.widget.view.glb.GlbViewerDialog
import b.ai.ui.widget.view.media.ImgViewerDialog
import b.ai.ui.widget.view.media.MediaViewerDialog
import b.ai.ui.widget.view.previewBaseUrl
import b.ai.ui.widget.view.previewFileUrl
import b.ai.ui.widget.doc.md.PreviewFullscreen
import b.ai.ui.widget.doc.md.UrlFullscreen
import b.ai.ui.widget.base.IcCode
import b.ai.ui.widget.base.IcCopy
import b.ai.ui.widget.base.IcExport
import b.ai.ui.widget.base.IcSend
import b.ai.ui.widget.base.tap

internal fun previewKindOf(path: String): String? {
    val ext = path.substringAfterLast('.', "").lowercase()
    return when (ext) {
        "glb",
        "gltf",
        // An stl rides the same three.js viewer, the page picks its own parser from the bytes
        "stl" -> "model"
        "svg" -> "svg"
        "html",
        "htm",
        "xhtml" -> "html"
        "png",
        "jpg",
        "jpeg",
        "gif",
        "webp",
        "bmp" -> "image"
        "mp4",
        "m4v",
        "mov",
        "webm",
        "mkv",
        "3gp",
        "ts" -> "video"
        "wav",
        "mp3",
        "m4a",
        "aac",
        "ogg",
        "opus",
        "flac",
        "amr" -> "audio"
        "txt",
        "md",
        "markdown",
        "json",
        "xml",
        "yaml",
        "yml",
        "log",
        "csv",
        "ini",
        "conf",
        "properties",
        "toml",
        "kt",
        "kts",
        "java",
        "py",
        "js",
        "ts",
        "tsx",
        "css",
        "sh",
        "rs",
        "c",
        "h",
        "cpp",
        "gradle" -> "text"
        else -> null
    }
}

internal const val TEXT_PREVIEW_CAP = 200_000

internal fun readTextHead(file: File, cap: Int): Pair<String, Boolean> {
    val sb = StringBuilder(minOf(file.length(), cap.toLong()).coerceAtLeast(0L).toInt())
    var cut = false
    file.bufferedReader(Charsets.UTF_8).use { r ->
        val buf = CharArray(8192)
        while (true) {
            val n = r.read(buf)
            if (n < 0) break
            val room = cap - sb.length
            if (room <= 0) {
                cut = true
                break
            }
            if (n > room) {
                sb.append(buf, 0, room)
                cut = true
                break
            }
            sb.append(buf, 0, n)
        }
    }
    return sb.toString() to cut
}

private fun mimeOfPath(path: String): String {
    val ext = path.substringAfterLast('.', "").lowercase()
    if (ext == "apk") return "application/vnd.android.package-archive"
    if (ext.isEmpty()) return "application/octet-stream"
    return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "application/octet-stream"
}

private fun sharedUri(ctx: Context, path: String): Uri? = runCatching {
    FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", File(path))
}
    .getOrNull()

private fun shareFile(ctx: Context, path: String) {
    val uri =
        sharedUri(ctx, path)
            ?: run {
                Toast.makeText(ctx, App.self.getString(R.string.ps_share_fail), Toast.LENGTH_SHORT)
                    .show()
                return
            }
    val send =
        Intent(Intent.ACTION_SEND).apply {
            type = mimeOfPath(path)
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newRawUri("", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    runCatching {
        ctx.startActivity(
            Intent.createChooser(send, App.self.getString(R.string.ps_share))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
        .onFailure {
            Toast.makeText(ctx, App.self.getString(R.string.ps_share_none), Toast.LENGTH_SHORT)
                .show()
        }
}

private fun copyText(ctx: Context, text: String, done: String) {
    val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    cm.setPrimaryClip(ClipData.newPlainText("bai", text))
    Toast.makeText(ctx, done, Toast.LENGTH_SHORT).show()
}

@Composable
fun PathSheet(path: String, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val exists = remember(path) { File(path).let { it.exists() && it.isFile } }
    val name = remember(path) { path.substringAfterLast('/').ifBlank { path } }
    val dir = remember(path) { path.substringBeforeLast('/', "") }
    val kind = remember(path) { previewKindOf(path) }

    var body by remember(path) { mutableStateOf<String?>(null) }

    var bodyCut by remember(path) { mutableStateOf(false) }

    var doc by remember(path) { mutableStateOf<String?>(null) }

    var page by remember(path) { mutableStateOf<String?>(null) }

    var img by remember(path) { mutableStateOf<String?>(null) }
    var media by remember(path) { mutableStateOf<String?>(null) }
    // Model preview hands the path to the glb viewer dialog instead of loading it here
    var model by remember(path) { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    Dialog(
        onDismissRequest = {
            when {
                img != null -> img = null
                media != null -> media = null
                model != null -> model = null
                page != null -> page = null
                else -> onClose()
            }
        },
        properties =
            DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Box(Modifier.fillMaxSize()) {
            ScrimCard(onDismiss = onClose) {
                val text = body
                if (text != null) {

                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            name,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(8.dp))
                        Box(
                            Modifier.size(28.dp).liquidBg(CircleShape, tint = SurfaceMuted).tap {
                                body = null
                            },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("✕", fontSize = 13.sp, color = TextSecondary)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Column(
                        Modifier.fillMaxWidth()
                            .heightIn(max = 400.dp)
                            .liquidBg(RoundedCornerShape(12.dp), tint = SurfaceMuted)
                            .verticalScroll(glassScrollState())
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                    ) {
                        Text(
                            text,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            lineHeight = 18.sp,
                            color = TextPrimary,
                        )
                        if (bodyCut) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                App.self.getString(R.string.ps_text_truncated, TEXT_PREVIEW_CAP),
                                fontSize = 10.5.sp,
                                color = TextSecondary,
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.fillMaxWidth()) {
                        Text(
                            App.self.getString(R.string.ps_copy_all),
                            fontSize = 12.5.sp,
                            color = TextPrimary,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            modifier =
                                Modifier.weight(1f)
                                    .liquidBg(RoundedCornerShape(10.dp), tint = SurfaceMuted)
                                    .tap {
                                        copyText(
                                            ctx,
                                            text,
                                            App.self.getString(R.string.ps_copied_all),
                                        )
                                    }
                                    .padding(vertical = 10.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            App.self.getString(R.string.ps_open_with),
                            fontSize = 12.5.sp,
                            color = b.ai.ui.theme.OnAccent,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            modifier =
                                Modifier.weight(1f)
                                    .liquidBg(RoundedCornerShape(10.dp), tint = AccentBlue)
                                    .tap {
                                        Opener.open(ctx, path)?.let {
                                            Toast.makeText(ctx, it, Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                    .padding(vertical = 10.dp),
                        )
                    }
                    return@ScrimCard
                }

                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        name,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    Box(
                        Modifier.size(28.dp).liquidBg(CircleShape, tint = SurfaceMuted).tap {
                            onClose()
                        },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("✕", fontSize = 13.sp, color = TextSecondary)
                    }
                }

                Spacer(Modifier.height(6.dp))
                Text(
                    path,
                    fontSize = 10.5.sp,
                    color = TextSecondary,
                    fontFamily = FontFamily.Monospace,
                    lineHeight = 15.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!exists) {
                    Spacer(Modifier.height(5.dp))
                    Text(
                        App.self.getString(R.string.ps_gone),
                        fontSize = 10.5.sp,
                        color = DangerRed,
                    )
                }
                Spacer(Modifier.height(12.dp))
                PathAct(
                    icon = { c -> IcExport(c, 17.dp) },
                    title = App.self.getString(R.string.ps_open_with),
                    sub = App.self.getString(R.string.ps_open_with_sub),
                    enabled = exists,
                ) {
                    Opener.open(ctx, path)?.let {
                        Toast.makeText(ctx, it, Toast.LENGTH_SHORT).show()
                    }
                }
                Spacer(Modifier.height(8.dp))
                PathAct(
                    icon = { c -> IcCode(c, 17.dp) },
                    title = App.self.getString(R.string.ps_inline_preview),
                    sub =
                        when (kind) {
                            "html" -> App.self.getString(R.string.ps_preview_page)
                            "svg",
                            "image" -> App.self.getString(R.string.ps_preview_image)
                            "video" -> App.self.getString(R.string.ps_preview_video)
                            "audio" -> App.self.getString(R.string.ps_preview_audio)
                            "text" -> App.self.getString(R.string.ps_preview_text)
                            "model" -> App.self.getString(R.string.ps_preview_model)
                            else -> App.self.getString(R.string.ps_preview_unsupported)
                        },
                    enabled = exists && kind != null,
                ) {
                    val fail = {
                        Toast.makeText(
                                ctx,
                                App.self.getString(R.string.ps_read_fail),
                                Toast.LENGTH_SHORT,
                            )
                            .show()
                    }
                    when (kind) {
                        "text" ->
                            scope.launch {
                                val r =
                                    withContext(Dispatchers.IO) {
                                        runCatching { readTextHead(File(path), TEXT_PREVIEW_CAP) }
                                            .getOrNull()
                                    }
                                if (r == null) fail()
                                else {
                                    body = r.first
                                    bodyCut = r.second
                                }
                            }
                        "svg" ->
                            scope.launch {
                                val t =
                                    withContext(Dispatchers.IO) {
                                        runCatching { File(path).readText() }.getOrNull()
                                    }
                                if (t == null) fail() else doc = t
                            }
                        "html" -> {

                            val u = previewFileUrl(path)
                            if (u != null) page = u
                            else
                                scope.launch {
                                    val t =
                                        withContext(Dispatchers.IO) {
                                            runCatching { File(path).readText() }.getOrNull()
                                        }
                                    if (t == null) fail() else doc = t
                                }
                        }
                        "image" -> img = path
                        "video",
                        "audio" -> media = path
                        // Model files open the dedicated three.js viewer instead of an inline load
                        "model" -> model = path
                    }
                }
                Spacer(Modifier.height(8.dp))
                PathAct(
                    icon = { c -> IcSend(c, 17.dp) },
                    title = App.self.getString(R.string.ps_share),
                    sub = App.self.getString(R.string.ps_share_sub),
                    enabled = exists,
                ) {
                    shareFile(ctx, path)
                }
                Spacer(Modifier.height(8.dp))
                PathAct(
                    icon = { c -> IcCopy(c, 15.dp) },
                    title = App.self.getString(R.string.ps_copy_path),
                    sub =
                        if (dir.isEmpty()) App.self.getString(R.string.ps_copy_path_sub)
                        else App.self.getString(R.string.b6_path_with_dir, dir),
                    enabled = true,
                ) {
                    copyText(ctx, path, App.self.getString(R.string.ps_path_copied))
                }
            }

            img?.let { p -> ImgViewerDialog(p) { img = null } }
            media?.let { p -> MediaViewerDialog(p) { media = null } }
            model?.let { p -> GlbViewerDialog(p) { model = null } }
        }
    }

    page?.let { u ->
        val base = remember(path, u) { previewBaseUrl(path) }
        UrlFullscreen(u, interceptBase = base, onClose = { page = null })
    }

    val d = doc
    if (d != null) {

        val base = remember(path, d) { previewBaseUrl(path) }
        PreviewFullscreen(d, kind ?: "html", onClose = { doc = null }, baseUrl = base)
    }
}

@Composable
private fun PathAct(
    icon: @Composable (Color) -> Unit,
    title: String,
    sub: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth()
            .liquidBg(RoundedCornerShape(12.dp), tint = SurfaceMuted)
            .tap(enabled = enabled) { onClick() }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(30.dp).liquidBg(CircleShape, tint = AccentBlueSoft),
            contentAlignment = Alignment.Center,
        ) {
            icon(if (enabled) AccentBlue else TextSecondary)
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                title,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (enabled) TextPrimary else TextSecondary,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                sub,
                fontSize = 10.5.sp,
                color = TextSecondary,
                lineHeight = 14.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}