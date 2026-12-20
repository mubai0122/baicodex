/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-14 07:50:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Renderers for the `chart`, `timeline` and `flow` fenced blocks.
 *
 *  - [ChartView] draws a bar or line chart on a Canvas: four grid lines, value labels on
 *    the left, category labels below, legend above.
 *  - [TimelineView] draws a vertical time axis with one row per event, using Compose
 *    layout instead of a canvas so long event text wraps naturally.
 *  - [FlowView] draws a layered flowchart: nodes are rounded boxes placed by longest path
 *    layer, edges are cubic curves with an arrow head, the whole graph scales down to
 *    the available width like the mind map does.
 *
 * All three share [DiagramBar] for export and copy, so the export path never diverges.
 */

package b.ai.ui.widget

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.R
import b.ai.core.cfg.app.Cfg
import b.ai.ui.theme.ChartAxis
import b.ai.ui.theme.ChartGrid
import b.ai.ui.theme.ChartInk
import b.ai.ui.theme.chartSeriesColors
import b.ai.ui.theme.MmLink
import b.ai.ui.theme.MmNodeBg
import b.ai.ui.theme.MmNodeBorder
import b.ai.ui.theme.TextPrimary
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import kotlin.math.max
import kotlin.math.roundToInt

/** Grid line count of the value axis. */
private const val TICKS = 4

/**
 * Colour of one series by index.
 *
 * The wheel comes from [chartSeriesColors], which returns the fixed palette or a themed one, so every
 * call site automatically follows the `mdChartTint` setting without extra plumbing.
 */
internal fun seriesColor(i: Int): Color {
    val wheel = chartSeriesColors()
    return wheel[i % wheel.size]
}

/** Plot height of a chart block. */
private val PLOT_H = 200.dp

/** Per-category pitch in scroll mode: about seven points fit one screen width. */
private val CHART_PITCH = 52.dp

/** Left gutter reserved for the value labels, used when the canvas width is fixed. */
private val CHART_PAD_L = 40.dp

/** Right gutter of the plot area. */
private val CHART_PAD_R = 8.dp

/**
 * Canvas width of a scrollable chart.
 *
 * @param viewport visible width of the block
 * @param count total number of categories
 * @param cols 0 = adaptive (fixed [CHART_PITCH], about seven points in one screen), 1..100 = how
 *        many categories must fit the viewport at first, the rest scroll sideways
 */
internal fun chartCanvasWidth(viewport: Dp, count: Int, cols: Int): Dp {
    val n = count.coerceAtLeast(1)
    val gutters = CHART_PAD_L + CHART_PAD_R
    if (cols !in 1..100) return CHART_PITCH * n + gutters
    // Manual mode: the requested visible count divides the usable width, so those slots fill the
    // screen exactly and any extra categories live in the horizontal scroller
    val usable = (viewport - gutters).coerceAtLeast(1.dp)
    val shown = minOf(cols, n)
    return gutters + (usable / shown.toFloat()) * n
}

/** Node text width cap inside a flow chart box. */
private val FLOW_TEXT_W = 120.dp

/** Flow chart line spacing between layers. */
private const val FLOW_GAP_Y = 26

/**
 * Bar / line chart. Falls back to the raw body when the fence declares no series.
 */
@Composable
internal fun ChartView(src: String, color: Color) {
    val spec = remember(src) { ChartParse.chart(src) }
    if (spec == null) {
        DiagramFallback(src)
        return
    }
    val measurer = rememberTextMeasurer()
    val layer: GraphicsLayer = rememberGraphicsLayer()
    val labelStyle = TextStyle(fontSize = (Cfg.mdFont * 0.72f).sp, color = ChartInk)
    // Scroll mode keeps a per-category pitch so a long series stays readable; the
    // integral mode squeezes every point into the block width instead.
    val scroll = Cfg.mdChartScroll
    val cols = Cfg.mdChartCols
    Column(Modifier.fillMaxWidth()) {
        if (scroll) {
            // The width depends on the real viewport so a manual visible count can size its slots
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val plotW = chartCanvasWidth(maxWidth, spec.count, cols)
                // The scroller is outside the recorded node, so the snapshot captures the whole
                // chart at its natural width instead of only the visible slice.
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                    ChartBody(spec, color, measurer, labelStyle, plotW, layer)
                }
            }
        } else {
            ChartBody(spec, color, measurer, labelStyle, null, layer)
        }
        DiagramBar(
            kind = DiagramKind.Chart,
            copies = listOf(CopyAction(stringResource(R.string.md_copy_code)) { src }),
            snapshot = { DiagramExport.snapshot(layer) },
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}//ChartView

/**
 * Plot body: title, canvas and legend as one recorded unit.
 *
 * @param fixedW null means fill the block width, otherwise the canvas keeps this width and
 * the caller wraps it in a horizontal scroller.
 */
@Composable
private fun ChartBody(
    spec: ChartSpec,
    color: Color,
    measurer: TextMeasurer,
    labelStyle: TextStyle,
    fixedW: Dp?,
    layer: GraphicsLayer
) {
    Column(
        Modifier
            .then(if (fixedW != null) Modifier.width(fixedW) else Modifier.fillMaxWidth())
            .snapshotLayer(layer),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (spec.title.isNotBlank()) {
            Text(
                spec.title,
                fontSize = (Cfg.mdFont * 0.95f).sp,
                fontWeight = FontWeight.SemiBold,
                color = color,
                modifier = Modifier.padding(bottom = 2.dp, start = 4.dp)
            )
        }
        Canvas(Modifier.fillMaxWidth().height(PLOT_H)) {
            drawChart(spec, measurer, labelStyle)
        }
        // Legend: one dot plus series name, wrapped by Row spacing when narrow
        Row(
            modifier = Modifier.padding(start = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            spec.series.forEachIndexed { i, s ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(7.dp)
                            .background(seriesColor(i), CircleShape)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(s.name, fontSize = 10.sp, color = ChartInk)
                }
            }
        }
    }
}//ChartBody

/** Paint the plot area: grid, axis labels, then bars or lines. */
private fun DrawScope.drawChart(spec: ChartSpec, measurer: TextMeasurer, labelStyle: TextStyle) {
    val n = spec.count
    if (n <= 0) return
    val padL = 40.dp.toPx()
    val padR = 8.dp.toPx()
    val padT = 10.dp.toPx()
    val padB = 22.dp.toPx()
    val plotW = size.width - padL - padR
    val plotH = size.height - padT - padB
    if (plotW <= 1f || plotH <= 1f) return
    // Value range always includes zero so bars are read against the same baseline
    val all = spec.series.flatMap { it.values }
    val maxV = max(all.maxOrNull() ?: 1.0, 0.0)
    val minV = kotlin.math.min(all.minOrNull() ?: 0.0, 0.0)
    val span = if (maxV - minV < 1e-6) 1.0 else maxV - minV
    fun yOf(v: Double): Float = padT + plotH - (((v - minV) / span) * plotH).toFloat()
    // Grid plus value labels on the left edge
    for (t in 0..TICKS) {
        val y = padT + plotH * t / TICKS
        drawLine(ChartGrid, Offset(padL, y), Offset(size.width - padR, y), strokeWidth = 1f)
        val v = maxV - span * t / TICKS
        val txt = fmt(v)
        val laid = measurer.measure(AnnotatedString(txt), style = labelStyle)
        drawText(laid, topLeft = Offset(padL - laid.size.width - 5f, y - laid.size.height / 2f))
    }
    // Baseline
    drawLine(ChartAxis, Offset(padL, padT + plotH), Offset(size.width - padR, padT + plotH), strokeWidth = 1.2f)
    val slot = plotW / n
    // Category labels: truncated so they never collide with the next slot
    for (i in 0 until n) {
        val raw = spec.labels.getOrNull(i) ?: (i + 1).toString()
        val laid = measurer.measure(
            AnnotatedString(raw),
            style = labelStyle.copy(textAlign = TextAlign.Center),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            constraints = Constraints(maxWidth = slot.toInt().coerceAtLeast(1))
        )
        drawText(
            laid,
            topLeft = Offset(padL + slot * i + (slot - laid.size.width) / 2f, padT + plotH + 4f)
        )
    }
    when (spec.kind) {
        ChartKind.Bar -> {
            val group = slot * 0.72f
            val barW = (group / spec.series.size).coerceAtLeast(1f) * 0.82f
            spec.series.forEachIndexed { si, s ->
                val col = seriesColor(si)
                s.values.forEachIndexed { i, v ->
                    val left = padL + slot * i + (slot - group) / 2f + barW * si * 1.18f
                    val zero = yOf(0.0)
                    val top = yOf(v)
                    val h = kotlin.math.abs(zero - top).coerceAtLeast(1f)
                    drawRect(
                        col,
                        topLeft = Offset(left, kotlin.math.min(zero, top)),
                        size = Size(barW, h)
                    )
                }
            }
        }//bar
        ChartKind.Line -> {
            spec.series.forEachIndexed { si, s ->
                val col = seriesColor(si)
                val pts = s.values.mapIndexed { i, v ->
                    Offset(padL + slot * (i + 0.5f), yOf(v))
                }
                if (pts.size > 1) {
                    val path = Path()
                    path.moveTo(pts[0].x, pts[0].y)
                    for (k in 1 until pts.size) path.lineTo(pts[k].x, pts[k].y)
                    drawPath(path, col, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
                }
                pts.forEach { p -> drawCircle(col, radius = 2.6.dp.toPx(), center = p) }
            }
        }//line
    }
}//drawChart

/** Compact number formatting: keeps one decimal only when it adds information. */
private fun fmt(v: Double): String {
    val a = kotlin.math.abs(v)
    return when {
        a >= 1000 -> (v / 1000.0).let { if (kotlin.math.abs(it - it.roundToInt()) < 0.05) "${it.roundToInt()}k" else String.format("%.1fk", it) }
        a >= 10 || a == 0.0 -> v.roundToInt().toString()
        else -> String.format("%.1f", v)
    }
}//fmt

/**
 * Vertical timeline. Each event is a row: the `when` part on the left of the axis, the
 * event body on the right. Rows are Compose nodes so long bodies wrap without clipping.
 */
@Composable
internal fun TimelineView(src: String, color: Color) {
    val spec = remember(src) { ChartParse.timeline(src) }
    if (spec == null) {
        DiagramFallback(src)
        return
    }
    val layer: GraphicsLayer = rememberGraphicsLayer()
    Column(Modifier.fillMaxWidth()) {
        Column(
            Modifier
                .fillMaxWidth()
                .snapshotLayer(layer),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (spec.title.isNotBlank()) {
                Text(
                    spec.title,
                    fontSize = (Cfg.mdFont * 0.95f).sp,
                    fontWeight = FontWeight.SemiBold,
                    color = color
                )
            }
            spec.events.forEachIndexed { i, e ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                    // When column: right aligned so the axis edge stays straight
                    Text(
                        e.at.ifBlank { (i + 1).toString() },
                        modifier = Modifier.width(64.dp),
                        fontSize = (Cfg.mdFont * 0.8f).sp,
                        color = ChartInk,
                        textAlign = TextAlign.End,
                        maxLines = 2
                    )
                    // Axis: dot plus the vertical connector, height follows the row
                    Column(
                        modifier = Modifier
                            .width(18.dp)
                            .padding(top = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(Modifier.size(6.dp).background(seriesColor(0), CircleShape))
                    }
                    Text(
                        e.what,
                        modifier = Modifier.weight(1f),
                        fontSize = Cfg.mdFont.sp,
                        color = color
                    )
                }
            }
        }
        DiagramBar(
            kind = DiagramKind.Timeline,
            copies = listOf(CopyAction(stringResource(R.string.md_copy_code)) { src }),
            snapshot = { DiagramExport.snapshot(layer) },
            modifier = Modifier.padding(top = 6.dp)
        )
    }
}//TimelineView

/** One laid out flow chart node in natural pixel space. */
private class FlowBox(
    val node: FlowNode,
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float,
    val text: TextLayoutResult
)

/**
 * Layered flow chart: nodes are ordered into layers by longest path, each layer is a row,
 * every row is centred, and the whole graph scales down to the available width.
 */
@Composable
internal fun FlowView(src: String, color: Color) {
    val spec = remember(src) { ChartParse.flow(src) }
    if (spec == null) {
        DiagramFallback(src)
        return
    }
    val measurer = rememberTextMeasurer()
    val layer: GraphicsLayer = rememberGraphicsLayer()
    val fs = (Cfg.mdFont * 0.82f).sp
    val nodeStyle = TextStyle(fontSize = fs, color = TextPrimary, textAlign = TextAlign.Center)
    val layers = remember(spec) { ChartParse.layers(spec) }
    val links = remember(spec) { ChartParse.links(spec) }
    val boxes = remember(spec, fs) {
        flowLayout(spec, layers, measurer, nodeStyle)
    }
    var availW by remember { mutableStateOf(0f) }
    val naturalW = boxes.maxOfOrNull { it.x + it.w } ?: 1f
    val naturalH = boxes.maxOfOrNull { it.y + it.h } ?: 1f
    val scale = if (availW > 1f && naturalW > availW) (availW / naturalW).coerceIn(0.35f, 1f) else 1f
    Column(Modifier.fillMaxWidth()) {
        Column(
            Modifier
                .fillMaxWidth()
                .snapshotLayer(layer),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (spec.title.isNotBlank()) {
                Text(
                    spec.title,
                    fontSize = (Cfg.mdFont * 0.95f).sp,
                    fontWeight = FontWeight.SemiBold,
                    color = color
                )
            }
            Canvas(
                Modifier
                    .fillMaxWidth()
                    .height((naturalH * scale).dp)
                    .onSizeChanged { availW = it.width.toFloat() }
            ) {
                drawFlow(boxes, links, scale)
            }
        }
        DiagramBar(
            kind = DiagramKind.Flow,
            copies = listOf(CopyAction(stringResource(R.string.md_copy_code)) { src }),
            snapshot = { DiagramExport.snapshot(layer) },
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}//FlowView

/** Position every node box: rows by layer, centred, with a fixed vertical gap. */
private fun flowLayout(
    spec: FlowSpec,
    layers: Map<Int, Int>,
    measurer: TextMeasurer,
    style: TextStyle
): List<FlowBox> {
    val maxTextW = FLOW_TEXT_W.value.toInt() * 3
    val padX = 10f
    val padY = 7f
    // Measure once per node and reuse for both sizing and drawing
    val texts = spec.nodes.associateWith { n ->
        measurer.measure(
            AnnotatedString(n.text.ifEmpty { " " }),
            style = style,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            constraints = Constraints(maxWidth = maxTextW)
        )
    }//texts
    val rows = spec.nodes.groupBy { layers[it.id] ?: 0 }.toSortedMap()
    val rowH = rows.values.maxOfOrNull { ns -> ns.maxOfOrNull { (texts[it]?.size?.height ?: 16) + padY * 2 } ?: 0f } ?: 0f
    val gapX = 14f
    val out = ArrayList<FlowBox>()
    var y = 0f
    rows.forEach { (_, ns) ->
        val widths = ns.map { (texts[it]?.size?.width ?: 40) + padX * 2 }
        val total = widths.sum() + gapX * (ns.size - 1).coerceAtLeast(0)
        var x = -total / 2f
        ns.forEachIndexed { i, n ->
            val laid = texts[n]
            if (laid != null) out.add(FlowBox(n, x, y, widths[i], rowH, laid))
            x += widths[i] + gapX
        }
        y += rowH + FLOW_GAP_Y
    }//forEach row
    // Shift so the leftmost box starts at x = 0, keeping the canvas origin sane
    val minX = out.minOfOrNull { it.x } ?: 0f
    return out.map { FlowBox(it.node, it.x - minX, it.y, it.w, it.h, it.text) }
}//flowLayout

/** Paint edges first, then node faces, then node text. */
private fun DrawScope.drawFlow(boxes: List<FlowBox>, links: List<FlowLink>, scale: Float) {
    val byId = boxes.associateBy { it.node.id }
    boxes.firstOrNull()?.let {
        // Canvas top-left origin plus the scale used for the height calculation
        withTransformScale(scale) {
            links.forEach { l ->
                val a = byId[l.from.id] ?: return@forEach
                val b = byId[l.to.id] ?: return@forEach
                val start = Offset(a.x + a.w / 2f, a.y + a.h)
                val end = Offset(b.x + b.w / 2f, b.y)
                val mid = (start.y + end.y) / 2f
                val path = Path()
                path.moveTo(start.x, start.y)
                path.cubicTo(start.x, mid, end.x, mid, end.x, end.y)
                drawPath(path, MmLink, style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round))
                // Arrow head pointing down into the target box
                val head = 5.dp.toPx()
                val arrow = Path()
                arrow.moveTo(end.x, end.y)
                arrow.lineTo(end.x - head, end.y - head)
                arrow.lineTo(end.x + head, end.y - head)
                arrow.close()
                drawPath(arrow, MmLink)
                // Edge labels are skipped on purpose: the curve midpoint is narrow and a
                // label there would overlap the arrow head on short edges
            }//forEach link
            boxes.forEach { b ->
                val corner = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                drawRoundRect(
                    MmNodeBg,
                    topLeft = Offset(b.x, b.y),
                    size = Size(b.w, b.h),
                    cornerRadius = corner
                )
                drawRoundRect(
                    MmNodeBorder,
                    topLeft = Offset(b.x, b.y),
                    size = Size(b.w, b.h),
                    cornerRadius = corner,
                    style = Stroke(width = 1.dp.toPx())
                )
                drawText(
                    b.text,
                    topLeft = Offset(b.x + (b.w - b.text.size.width) / 2f, b.y + (b.h - b.text.size.height) / 2f)
                )
            }//forEach box
        }//withTransform
    }
}//drawFlow

/** Apply the flow chart scale around the origin. */
private inline fun DrawScope.withTransformScale(scale: Float, crossinline block: DrawScope.() -> Unit) {
    withTransform({
        scale(scale, scale, pivot = Offset.Zero)
    }) { block() }
}//withTransformScale