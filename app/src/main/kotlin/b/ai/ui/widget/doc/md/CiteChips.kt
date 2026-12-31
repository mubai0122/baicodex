/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-19
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.widget.doc.md

import android.graphics.Bitmap
import android.graphics.BitmapFactory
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
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.font.FontWeight
import b.ai.native.net.Net
import b.ai.net.search.agg.SearchHit
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.AccentBlueSoft
import b.ai.ui.theme.LocalAiFont
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import b.ai.ui.widget.base.tap

private const val CITE_ICON_PX = 48

private const val CITE_TITLE_MAX = 18

internal object CiteIcon {

    private val mem = HashMap<String, ImageBitmap?>()

    fun cached(host: String): ImageBitmap? = if (mem.containsKey(host)) mem[host] else null

    fun ensure(host: String): ImageBitmap? {
        if (host.isBlank()) return null
        mem[host]?.let {
            return it
        }
        if (mem.containsKey(host)) return null
        val urls =
            listOf(
                "https://$host/favicon.ico",
                "https://www.google.com/s2/favicons?sz=64&domain=$host",
                "https://api.iowen.cn/favicon/$host.png",
            )
        var out: ImageBitmap? = null
        for (u in urls) {
            val bytes = runCatching { Net.fetch(u, 6000) }.getOrNull() ?: continue
            val bmp =
                runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size) }.getOrNull()
                    ?: continue
            out = square(bmp)?.asImageBitmap()
            if (out != null) break
        }
        mem[host] = out
        return out
    }

    private fun square(src: Bitmap): Bitmap? {
        val s = minOf(src.width, src.height)
        if (s <= 0) return null
        val crop =
            runCatching {
                Bitmap.createBitmap(src, (src.width - s) / 2, (src.height - s) / 2, s, s)
            }
                .getOrNull() ?: return null
        return if (s > CITE_ICON_PX)
            Bitmap.createScaledBitmap(crop, CITE_ICON_PX, CITE_ICON_PX, true)
        else crop
    }
}

internal fun citeLabel(index: Int, hit: SearchHit): String {
    val raw = hit.title.trim().ifBlank { hit.host }.ifBlank { hit.source }
    val cut = if (raw.length > CITE_TITLE_MAX) raw.take(CITE_TITLE_MAX - 1).trimEnd() + "…" else raw
    return "$index $cut"
}

internal fun citeChipSlot(index: Int, hit: SearchHit, sink: ChipSink): InlineTextContent {
    val label = citeLabel(index, hit)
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
    val h = with(sink.density) { chipSlotH().toSp() }
    return InlineTextContent(Placeholder(w, h, PlaceholderVerticalAlign.Center)) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CiteChip(index, hit)
        }
    }
}

@Composable
internal fun CiteChip(index: Int, hit: SearchHit) {
    val host = hit.host
    var img by remember(host) { mutableStateOf(CiteIcon.cached(host)) }
    var preview by remember(hit.url) { mutableStateOf(false) }

    val style = chipStyleOf(LocalAiFont.current)
    LaunchedEffect(host) {
        if (img == null) img = withContext(Dispatchers.IO) { CiteIcon.ensure(host) }
    }
    if (preview) UrlFullscreen(hit.url) { preview = false }
    Row(
        Modifier.height(CHIP_H)
            .background(AccentBlueSoft, RoundedCornerShape(CHIP_RADIUS))
            .tap { preview = true }
            .padding(horizontal = CHIP_PAD_H),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val bmp = img
        if (bmp != null) {
            Image(
                bitmap = bmp,
                contentDescription = null,
                modifier = Modifier.size(CHIP_ICON),
                contentScale = ContentScale.Fit,
            )
        } else {
            Icon(
                Icons.Rounded.Language,
                contentDescription = null,
                tint = AccentBlue,
                modifier = Modifier.size(CHIP_ICON),
            )
        }
        Spacer(Modifier.width(CHIP_GAP))
        Text(
            citeLabel(index, hit),
            style = style.copy(fontWeight = FontWeight.Medium),
            color = AccentBlue,
            maxLines = 1,
            softWrap = false,
        )
    }
}
