/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-14 07:20:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.widget.doc.chart

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.R
import b.ai.core.cfg.io.Paths
import b.ai.core.misc.time.Dates
import b.ai.ui.glass.fx.liquidBg
import b.ai.ui.theme.DangerRed
import b.ai.ui.theme.MmCanvasBg
import b.ai.ui.theme.OkGreen
import b.ai.ui.theme.TextSecondary
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import b.ai.ui.widget.base.tap

internal enum class DiagramKind(val slug: String) {
    MindMap("mindmap"),
    Story("story"),
    Chart("chart"),
    Timeline("timeline"),
    Flow("flow"),
}

internal enum class ExportState {
    Idle,
    Busy,
    Done,
    Failed,
}

internal data class CopyAction(val label: String, val value: () -> String)

internal object DiagramExport {

    private fun stamp(): SimpleDateFormat = Dates.of("yyyyMMdd-HHmmss-SSS", Locale.US)

    fun dir(kind: DiagramKind): File =
        File(File(Paths.ensure(), "export"), kind.slug).also { runCatching { it.mkdirs() } }

    fun savePng(kind: DiagramKind, bmp: Bitmap): String? {
        val stage = File(dir(kind), "${kind.slug}-${stamp().format(Date())}.png")
        val ok = runCatching {
            stage.outputStream().use { out -> bmp.compress(Bitmap.CompressFormat.PNG, 100, out) }
            stage.length() > 0
        }
            .getOrDefault(false)
        return if (ok) stage.absolutePath else null
    }

    fun flatten(src: Bitmap): Bitmap {

        val soft =
            if (src.config == Bitmap.Config.HARDWARE) src.copy(Bitmap.Config.ARGB_8888, false)
            else src
        val out = Bitmap.createBitmap(soft.width, soft.height, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(out)
        canvas.drawColor(MmCanvasBg.toArgb())
        canvas.drawBitmap(soft, 0f, 0f, null)

        if (soft !== src) runCatching { soft.recycle() }
        return out
    }

    suspend fun snapshot(layer: GraphicsLayer): Bitmap? = runCatching {
        layer.toImageBitmap().asAndroidBitmap()
    }
        .getOrNull()

    fun copy(ctx: Context, text: String) {
        val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        cm.setPrimaryClip(ClipData.newPlainText("bai", text))
    }
}

internal fun Modifier.snapshotLayer(layer: GraphicsLayer): Modifier = drawWithContent {
    val w = size.width.roundToInt()
    val h = size.height.roundToInt()
    if (w > 0 && h > 0) {
        layer.record(IntSize(w, h)) {
            this@drawWithContent.drawContent()
        }
        drawLayer(layer)
    } else {
        drawContent()
    }
}

@Composable
internal fun DiagramBar(
    kind: DiagramKind,
    copies: List<CopyAction>,
    snapshot: suspend () -> Bitmap?,
    modifier: Modifier = Modifier,
    tint: Color = TextSecondary,
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var exp by remember { mutableStateOf(ExportState.Idle) }

    val copyState = remember(copies.size) { List(copies.size) { mutableStateOf(ExportState.Idle) } }

    fun reset(setter: (ExportState) -> Unit) {
        scope.launch {
            kotlinx.coroutines.delay(1800)
            setter(ExportState.Idle)
        }
    }
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DiagramChip(
            label =
                when (exp) {
                    ExportState.Busy -> stringResource(R.string.md_diag_busy)
                    ExportState.Done -> stringResource(R.string.md_diag_saved)
                    ExportState.Failed -> stringResource(R.string.md_diag_fail)
                    ExportState.Idle -> stringResource(R.string.md_diag_image)
                },
            color =
                when (exp) {
                    ExportState.Done -> OkGreen
                    ExportState.Failed -> DangerRed
                    else -> tint
                },
        ) {
            if (exp == ExportState.Busy) return@DiagramChip
            exp = ExportState.Busy
            scope.launch {
                val bmp = runCatching { snapshot() }.getOrNull()?.let { DiagramExport.flatten(it) }
                val path = if (bmp != null) DiagramExport.savePng(kind, bmp) else null
                exp = if (path != null) ExportState.Done else ExportState.Failed
                reset { exp = it }
            }
        }
        copies.forEachIndexed { i, action ->
            val st = copyState[i]
            DiagramChip(
                label =
                    if (st.value == ExportState.Done) stringResource(R.string.md_copied)
                    else action.label,
                color = if (st.value == ExportState.Done) OkGreen else tint,
            ) {
                DiagramExport.copy(ctx, action.value())
                st.value = ExportState.Done
                reset { st.value = it }
            }
        }
    }
}

@Composable
private fun DiagramChip(label: String, color: Color, onClick: () -> Unit) {
    Box(
        Modifier.liquidBg(RoundedCornerShape(6.dp))
            .tap { onClick() }
            .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        Text(label, fontSize = 10.sp, color = color)
    }
}

@Composable
internal fun DiagramFallback(src: String) {
    Box(
        Modifier.padding(vertical = 4.dp),
    ) {
        Text(
            src,
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp,
            color = TextSecondary,
        )
    }
}
