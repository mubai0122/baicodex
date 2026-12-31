/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-08
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.widget.doc.md

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DataObject
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Image as ImageIcon
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.TextSnippet
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.AccentBlueSoft
import b.ai.ui.theme.LocalAiFont
import b.ai.ui.widget.base.tap

internal val CHIP_H = 20.dp
internal val CHIP_ICON = 12.dp
internal val CHIP_GAP = 3.dp
internal val CHIP_PAD_H = 5.dp
internal val CHIP_RADIUS = 6.dp

internal val CHIP_SLACK = 2.dp

internal val CHIP_GAP_X = 3.dp

internal val CHIP_GAP_Y = 1.dp

internal val CHIP_FORCE_GAP_Y = 3.dp

internal fun chipSlotW(textW: Dp): Dp =
    textW + CHIP_PAD_H * 2 + CHIP_ICON + CHIP_GAP + CHIP_SLACK + CHIP_GAP_X * 2

internal fun chipSlotH(): Dp = CHIP_H + CHIP_GAP_Y * 2

internal fun pathChipSlotH(): Dp = CHIP_H + CHIP_FORCE_GAP_Y * 2

internal val ChipStyle =
    TextStyle(fontSize = 10.sp, lineHeight = 12.sp, fontWeight = FontWeight.Medium)

internal fun chipStyleOf(family: FontFamily): TextStyle = ChipStyle.copy(fontFamily = family)

internal class ChipSink(
    val meter: TextMeasurer,
    val density: Density,
    val style: TextStyle = ChipStyle,
) {
    val slots = LinkedHashMap<String, InlineTextContent>()
}

internal fun chipLabel(path: String): String {
    val name = path.substringAfterLast('/').ifBlank { path }
    return if (name.length > 24) name.take(22) + "…" else name
}

internal fun fileIconOf(path: String): ImageVector {
    val ext = path.substringAfterLast('.', "").lowercase()
    return when (ext) {
        "apk",
        "apks",
        "xapk" -> Icons.Rounded.Android
        "zip",
        "rar",
        "7z",
        "tar",
        "gz",
        "tgz",
        "xz",
        "bz2",
        "zst" -> Icons.Rounded.FolderZip
        "pdf" -> Icons.Rounded.PictureAsPdf
        "png",
        "jpg",
        "jpeg",
        "webp",
        "gif",
        "bmp",
        "svg",
        "heic",
        "heif",
        "ico" -> Icons.Rounded.ImageIcon
        "mp4",
        "mkv",
        "mov",
        "avi",
        "webm",
        "3gp",
        "flv",
        "m4v" -> Icons.Rounded.Movie
        "mp3",
        "wav",
        "flac",
        "ogg",
        "m4a",
        "aac",
        "opus",
        "amr" -> Icons.Rounded.MusicNote
        "json",
        "xml",
        "yaml",
        "yml",
        "toml",
        "ini",
        "conf",
        "properties" -> Icons.Rounded.DataObject
        "csv",
        "tsv",
        "xls",
        "xlsx" -> Icons.Rounded.TableChart
        "kt",
        "kts",
        "java",
        "py",
        "js",
        "ts",
        "tsx",
        "jsx",
        "css",
        "sh",
        "rs",
        "c",
        "h",
        "cpp",
        "hpp",
        "go",
        "gradle",
        "html",
        "htm",
        "sql",
        "lua",
        "rb",
        "php" -> Icons.Rounded.Code
        "md",
        "markdown",
        "txt",
        "log",
        "rtf",
        "text" -> Icons.Rounded.TextSnippet
        else -> Icons.Rounded.Description
    }
}

private fun loadApkIcon(ctx: Context, path: String): ImageBitmap? = runCatching {
    val pm = ctx.packageManager
    val info = pm.getPackageArchiveInfo(path, 0) ?: return@runCatching null
    val ai = info.applicationInfo ?: return@runCatching null

    ai.sourceDir = path
    ai.publicSourceDir = path
    val drawable = ai.loadIcon(pm) ?: return@runCatching null
    drawableToBitmap(drawable, (24 * ctx.resources.displayMetrics.density).toInt().coerceAtLeast(8))
        ?.asImageBitmap()
}
    .getOrNull()

private fun drawableToBitmap(d: Drawable, fallbackPx: Int): Bitmap? {
    val w = d.intrinsicWidth.takeIf { it > 0 } ?: fallbackPx
    val h = d.intrinsicHeight.takeIf { it > 0 } ?: fallbackPx
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    d.setBounds(0, 0, w, h)
    d.draw(canvas)
    return bmp
}

@Composable
internal fun rememberFileIcon(path: String): ImageBitmap? {
    val ctx = LocalContext.current
    if (!path.endsWith(".apk", ignoreCase = true)) return null
    return remember(path) { loadApkIcon(ctx, path) }
}

internal fun pathChipSlot(
    path: String,
    label: String,
    sink: ChipSink,
    onClick: () -> Unit,
): InlineTextContent {
    val textPx =
        sink.meter
            .measure(
                text = AnnotatedString(label),
                style = sink.style,
                maxLines = 1,
                softWrap = false,
            )
            .size
            .width

    val widthDp = with(sink.density) { textPx.toDp() }.let { chipSlotW(it) }
    val w = with(sink.density) { widthDp.toSp() }

    val h = with(sink.density) { pathChipSlotH().toSp() }
    return InlineTextContent(Placeholder(w, h, PlaceholderVerticalAlign.Center)) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            PathChip(path, label, onClick)
        }
    }
}

@Composable
internal fun PathChip(path: String, label: String, onClick: () -> Unit) {
    val apk = rememberFileIcon(path)
    val style = chipStyleOf(LocalAiFont.current)
    Row(
        Modifier.height(CHIP_H)
            .background(AccentBlueSoft, RoundedCornerShape(CHIP_RADIUS))
            .tap { onClick() }
            .padding(horizontal = CHIP_PAD_H),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (apk != null) {

            Image(
                apk,
                contentDescription = null,
                modifier = Modifier.size(CHIP_ICON),
                contentScale = ContentScale.Fit,
            )
        } else {
            Icon(
                fileIconOf(path),
                contentDescription = null,
                tint = AccentBlue,
                modifier = Modifier.size(CHIP_ICON),
            )
        }
        Spacer(Modifier.width(CHIP_GAP))
        Text(label, style = style, color = AccentBlue, maxLines = 1, softWrap = false)
    }
}
