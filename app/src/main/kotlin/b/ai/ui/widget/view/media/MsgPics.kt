/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:26
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.widget.view.media

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.webkit.MimeTypeMap
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import b.ai.R
import b.ai.core.media.img.Images
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.OnAccent
import b.ai.ui.theme.ScrimBlack
import b.ai.ui.theme.SurfaceMuted
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import java.io.File
import b.ai.ui.widget.base.tap

object MsgPics {

    private val EXTS = arrayOf("png", "jpg", "jpeg", "webp", "gif", "bmp", "heic", "avif")

    private val MD = Regex("""!\[[^\]]*]\(\s*<?([^)\s>]+)>?\s*\)""")

    private val RAW =
        Regex(
            """(file://)?(/(?:storage|sdcard|data|mnt)/[^\s"'<>()\[\]，。；：、,;]+\.(?:png|jpg|jpeg|webp|gif|bmp|heic|avif))""",
            RegexOption.IGNORE_CASE,
        )

    fun scan(text: String, limit: Int = 6): List<String> {
        if (text.isBlank()) return emptyList()

        if (EXTS.none { text.contains(it, ignoreCase = true) }) return emptyList()
        val out = ArrayList<String>(4)
        val seen = HashSet<String>()

        for (r in listOf(MD, RAW)) {
            r.findAll(text).forEach { m ->
                if (out.size >= limit) return@forEach

                val raw = (if (r === MD) m.groupValues[1] else m.groupValues[2]).trim()
                if (raw.isEmpty()) return@forEach
                val p =
                    if (raw.startsWith("file://")) Uri.parse(raw).path ?: return@forEach else raw
                val f = File(p)

                if (!f.isFile || f.length() <= 0L) return@forEach
                if (seen.add(f.absolutePath)) out.add(f.absolutePath)
            }
        }
        return out
    }

    fun sizeText(len: Long): String =
        when {
            len >= 1 shl 20 -> String.format(java.util.Locale.US, "%.1f MB", len / 1048576f)
            len >= 1 shl 10 -> String.format(java.util.Locale.US, "%.0f KB", len / 1024f)
            else -> "$len B"
        }

    fun openFile(ctx: Context, path: String) {
        val f = File(path)
        val ext = f.extension.lowercase()
        val mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "image/*"
        val ok = runCatching {
            val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", f)
            val i =
                Intent(Intent.ACTION_VIEW)
                    .setDataAndType(uri, mime)
                    .addFlags(
                        Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK,
                    )
            ctx.startActivity(i)
        }
            .isSuccess
        if (!ok) Toast.makeText(ctx, R.string.tx_pic_openfail, Toast.LENGTH_SHORT).show()
    }

    fun copyPath(ctx: Context, path: String) {
        runCatching {
            val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cm.setPrimaryClip(ClipData.newPlainText("path", path))
        }
        Toast.makeText(ctx, ctx.getString(R.string.tx_pic_copied) + "\n" + path, Toast.LENGTH_LONG)
            .show()
    }
}

@Composable
fun MsgPicCards(paths: List<String>, onOpen: (String) -> Unit) {
    if (paths.isEmpty()) return
    val ctx = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        paths.forEach { p ->
            val f = remember(p) { File(p) }

            val bmp = remember(p) { Images.thumb(p, 240) }
            Row(
                Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(SurfaceMuted)
                    .padding(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    Modifier.size(64.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(ScrimBlack.copy(alpha = 0.25f))
                        .tap { onOpen(p) },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    if (bmp != null) {
                        Image(
                            bitmap = bmp,
                            contentDescription = f.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(64.dp),
                        )
                    } else {
                        Text("IMG", fontSize = 10.sp, color = TextSecondary)
                    }
                }
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        f.name,
                        fontSize = 12.sp,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        MsgPics.sizeText(f.length()),
                        fontSize = 10.sp,
                        color = TextSecondary,
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        MiniBtn(stringResource(R.string.tx_pic_view)) { onOpen(p) }

                        MiniBtn(stringResource(R.string.tx_pic_locate)) { MsgPics.copyPath(ctx, p) }

                        MiniBtn(stringResource(R.string.tx_pic_open)) { MsgPics.openFile(ctx, p) }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniBtn(text: String, onClick: () -> Unit) {
    Row(
        Modifier.clip(RoundedCornerShape(7.dp))
            .background(OnAccent.copy(alpha = 0.10f))
            .tap { onClick() }
            .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        Text(text, fontSize = 10.sp, color = AccentBlue)
    }
}
