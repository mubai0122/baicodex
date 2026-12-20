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

/**
 * Shared export layer for every rendered diagram block.
 *
 * One code path serves mind map, story, chart, timeline and flow:
 *  - the renderer wraps its content in [snapshotLayer], which records the frame into a
 *    Compose [GraphicsLayer] while still drawing it normally, so nothing looks different;
 *  - the export button awaits `GraphicsLayer.toImageBitmap()`, writes the PNG under
 *    `baicode/export/<slug>/` and reports the result on the button itself;
 *  - copy buttons write plain text to the clipboard through [DiagramExport.copy], which is
 *    the only clipboard writer the diagram code uses so there is no fourth copy helper.
 */

package b.ai.ui.widget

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
import b.ai.ui.glass.liquidBg
import b.ai.ui.theme.DangerRed
import b.ai.ui.theme.MmCanvasBg
import b.ai.ui.theme.OkGreen
import b.ai.ui.theme.TextSecondary
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/** Diagram families; the enum name doubles as the export sub directory. */
internal enum class DiagramKind(val slug: String) {
    MindMap("mindmap"),
    Story("story"),
    Chart("chart"),
    Timeline("timeline"),
    Flow("flow")
}

/** State of one export or copy button. */
internal enum class ExportState { Idle, Busy, Done, Failed }

/** One copy button: label plus the text it puts on the clipboard. */
internal data class CopyAction(val label: String, val value: () -> String)

internal object DiagramExport {

    /** Timestamp width used by the file name; milliseconds keep two clicks apart. */
    private fun stamp(): SimpleDateFormat = Dates.of("yyyyMMdd-HHmmss-SSS", Locale.US)

    /** Export directory of one family, created on demand. */
    fun dir(kind: DiagramKind): File =
        File(File(Paths.ensure(), "export"), kind.slug).also { runCatching { it.mkdirs() } }

    /**
     * Write one PNG and return its path, or null when nothing usable was produced.
     * The file name carries the family name so a shared folder stays sortable.
     */
    fun savePng(kind: DiagramKind, bmp: Bitmap): String? {
        val stage = File(dir(kind), "${kind.slug}-${stamp().format(Date())}.png")
        val ok = runCatching {
            stage.outputStream().use { out -> bmp.compress(Bitmap.CompressFormat.PNG, 100, out) }
            stage.length() > 0
        }.getOrDefault(false)
        return if (ok) stage.absolutePath else null
    } //savePng

    /**
     * Composite a snapshot onto an opaque page colour.
     *
     * A GraphicsLayer keeps transparency wherever the recorded node drew nothing, so a light
     * diagram exported from dark mode came out as near invisible text on a transparent sheet.
     * Painting the shared canvas colour underneath makes every export readable in any viewer.
     *
     * GraphicsLayer.toImageBitmap hands back a hardware backed bitmap on every accelerated
     * device, and a software Canvas refuses to draw one: BaseCanvas.throwIfHwBitmapInSwMode
     * throws IllegalArgumentException "Software rendering doesn't support hardware bitmaps".
     * Copying it into an ARGB_8888 bitmap first is the supported conversion and also gives the
     * destination the exact config compress(PNG) wants.
     */
    fun flatten(src: Bitmap): Bitmap {
        // Hardware configs must be materialized before any software Canvas touches them
        val soft = if (src.config == Bitmap.Config.HARDWARE) src.copy(Bitmap.Config.ARGB_8888, false) else src
        val out = Bitmap.createBitmap(soft.width, soft.height, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(out)
        canvas.drawColor(MmCanvasBg.toArgb())
        canvas.drawBitmap(soft, 0f, 0f, null)
        // The intermediate copy is only needed as a source, release it right away
        if (soft !== src) runCatching { soft.recycle() }
        return out
    } //flatten

    /**
     * Snapshot one recorded layer into a plain software bitmap.
     *
     * Single place that calls [GraphicsLayer.toImageBitmap], so every renderer and the
     * regression test share exactly one conversion path instead of five copies.
     */
    suspend fun snapshot(layer: GraphicsLayer): Bitmap? =
        runCatching { layer.toImageBitmap().asAndroidBitmap() }.getOrNull()

    /** Copy plain text to the clipboard. */
    fun copy(ctx: Context, text: String) {
        val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        cm.setPrimaryClip(ClipData.newPlainText("bai", text))
    } //copy
}

/**
 * Record this node into [layer] while drawing it, which is what makes the export
 * button able to snapshot the exact frame the user sees without a second renderer.
 * A zero sized node is skipped so the layer never holds a degenerate bitmap.
 *
 * The record call must be the DrawScope scoped one, not the member function on
 * GraphicsLayer. The member function builds its own CanvasDrawScope, so the block runs
 * against a fresh canvas while drawContent still paints into the on screen canvas: the
 * layer stayed empty and every export came out as a flat page colour. Only the scoped
 * version is overridden by LayoutNodeDrawScope, which retargets the canvas into the
 * layer before running the block.
 */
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
}//snapshotLayer

/**
 * Button strip every diagram block shares: one export button plus one copy button per
 * entry in [copies]. Each button owns its own state so a successful copy never makes
 * the export button claim success as well.
 */
@Composable
internal fun DiagramBar(
    kind: DiagramKind,
    copies: List<CopyAction>,
    snapshot: suspend () -> Bitmap?,
    modifier: Modifier = Modifier,
    tint: Color = TextSecondary
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var exp by remember { mutableStateOf(ExportState.Idle) }
    // One state slot per copy button, index aligned with the copies list
    val copyState = remember(copies.size) { List(copies.size) { mutableStateOf(ExportState.Idle) } }
    // Quick reset so a second click shows feedback again instead of a stale label
    fun reset(setter: (ExportState) -> Unit) {
        scope.launch {
            kotlinx.coroutines.delay(1800)
            setter(ExportState.Idle)
        }
    }//reset
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        DiagramChip(
            label = when (exp) {
                ExportState.Busy -> stringResource(R.string.md_diag_busy)
                ExportState.Done -> stringResource(R.string.md_diag_saved)
                ExportState.Failed -> stringResource(R.string.md_diag_fail)
                ExportState.Idle -> stringResource(R.string.md_diag_image)
            },
            color = when (exp) {
                ExportState.Done -> OkGreen
                ExportState.Failed -> DangerRed
                else -> tint
            }
        ) {
            if (exp == ExportState.Busy) return@DiagramChip
            exp = ExportState.Busy
            scope.launch {
                val bmp = runCatching { snapshot() }.getOrNull()?.let { DiagramExport.flatten(it) }
                val path = if (bmp != null) DiagramExport.savePng(kind, bmp) else null
                exp = if (path != null) ExportState.Done else ExportState.Failed
                reset { exp = it }
            }
        }//export button
        copies.forEachIndexed { i, action ->
            val st = copyState[i]
            DiagramChip(
                label = if (st.value == ExportState.Done) stringResource(R.string.md_copied) else action.label,
                color = if (st.value == ExportState.Done) OkGreen else tint
            ) {
                DiagramExport.copy(ctx, action.value())
                st.value = ExportState.Done
                reset { st.value = it }
            }
        }//forEach copy
    }
}//DiagramBar

/** Small glass pill shared by every diagram button. */
@Composable
private fun DiagramChip(label: String, color: Color, onClick: () -> Unit) {
    Box(
        Modifier
            .liquidBg(RoundedCornerShape(6.dp))
            .tap { onClick() }
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(label, fontSize = 10.sp, color = color)
    }
}//DiagramChip

/** Shown when a fence cannot be parsed: the raw body, never a silent blank. */
@Composable
internal fun DiagramFallback(src: String) {
    Box(
        Modifier
            .padding(vertical = 4.dp)
    ) {
        Text(
            src,
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp,
            color = TextSecondary
        )
    }
}//DiagramFallback