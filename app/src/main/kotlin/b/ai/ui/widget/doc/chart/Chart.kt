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

package b.ai.ui.widget.doc.chart

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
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
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.R
import b.ai.core.cfg.app.Cfg
import b.ai.ui.theme.ChartAxis
import b.ai.ui.theme.ChartGrid
import b.ai.ui.theme.ChartInk
import b.ai.ui.theme.MmLink
import b.ai.ui.theme.MmNodeBg
import b.ai.ui.theme.MmNodeBorder
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.chartSeriesColors
import kotlin.math.max
import kotlin.math.roundToInt

private const val TICKS = 4

internal fun seriesColor(i: Int): Color {
    val wheel = chartSeriesColors()
    return wheel[i % wheel.size]
}

private val PLOT_H = 200.dp

private val CHART_PITCH = 52.dp

private val CHART_PAD_L = 40.dp

private val CHART_PAD_R = 8.dp

internal fun chartCanvasWidth(viewport: Dp, count: Int, cols: Int): Dp {
    val n = count.coerceAtLeast(1)
    val gutters = CHART_PAD_L + CHART_PAD_R
    if (cols !in 1..100) return CHART_PITCH * n + gutters

    val usable = (viewport - gutters).coerceAtLeast(1.dp)
    val shown = minOf(cols, n)
    return gutters + (usable / shown.toFloat()) * n
}

private val FLOW_TEXT_W = 120.dp

private val FLOW_GAP_Y = 26.dp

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

    val scroll = Cfg.mdChartScroll
    val cols = Cfg.mdChartCols
    Column(Modifier.fillMaxWidth()) {
        if (scroll) {

            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val plotW = chartCanvasWidth(maxWidth, spec.count, cols)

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
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

@Composable
private fun ChartBody(
    spec: ChartSpec,
    color: Color,
    measurer: TextMeasurer,
    labelStyle: TextStyle,
    fixedW: Dp?,
    layer: GraphicsLayer,
) {
    Column(
        Modifier.then(if (fixedW != null) Modifier.width(fixedW) else Modifier.fillMaxWidth())
            .snapshotLayer(layer),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (spec.title.isNotBlank()) {
            Text(
                spec.title,
                fontSize = (Cfg.mdFont * 0.95f).sp,
                fontWeight = FontWeight.SemiBold,
                color = color,
                modifier = Modifier.padding(bottom = 2.dp, start = 4.dp),
            )
        }
        Canvas(Modifier.fillMaxWidth().height(PLOT_H)) {
            drawChart(spec, measurer, labelStyle)
        }

        Row(
            modifier = Modifier.padding(start = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            spec.series.forEachIndexed { i, s ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(7.dp).background(seriesColor(i), CircleShape),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(s.name, fontSize = 10.sp, color = ChartInk)
                }
            }
        }
    }
}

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

    val all = spec.series.flatMap { it.values }
    val maxV = max(all.maxOrNull() ?: 1.0, 0.0)
    val minV = kotlin.math.min(all.minOrNull() ?: 0.0, 0.0)
    val span = if (maxV - minV < 1e-6) 1.0 else maxV - minV
    fun yOf(v: Double): Float = padT + plotH - (((v - minV) / span) * plotH).toFloat()

    for (t in 0..TICKS) {
        val y = padT + plotH * t / TICKS
        drawLine(ChartGrid, Offset(padL, y), Offset(size.width - padR, y), strokeWidth = 1f)
        val v = maxV - span * t / TICKS
        val txt = fmt(v)
        val laid = measurer.measure(AnnotatedString(txt), style = labelStyle)
        drawText(laid, topLeft = Offset(padL - laid.size.width - 5f, y - laid.size.height / 2f))
    }

    drawLine(
        ChartAxis,
        Offset(padL, padT + plotH),
        Offset(size.width - padR, padT + plotH),
        strokeWidth = 1.2f,
    )
    val slot = plotW / n

    for (i in 0 until n) {
        val raw = spec.labels.getOrNull(i) ?: (i + 1).toString()
        val laid =
            measurer.measure(
                AnnotatedString(raw),
                style = labelStyle.copy(textAlign = TextAlign.Center),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                constraints = Constraints(maxWidth = slot.toInt().coerceAtLeast(1)),
            )
        drawText(
            laid,
            topLeft = Offset(padL + slot * i + (slot - laid.size.width) / 2f, padT + plotH + 4f),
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
                        size = Size(barW, h),
                    )
                }
            }
        }
        ChartKind.Line -> {
            spec.series.forEachIndexed { si, s ->
                val col = seriesColor(si)
                val pts =
                    s.values.mapIndexed { i, v ->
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
        }
    }
}

private fun fmt(v: Double): String {
    val a = kotlin.math.abs(v)
    return when {
        a >= 1000 ->
            (v / 1000.0).let {
                if (kotlin.math.abs(it - it.roundToInt()) < 0.05) "${it.roundToInt()}k"
                else String.format("%.1fk", it)
            }
        a >= 10 || a == 0.0 -> v.roundToInt().toString()
        else -> String.format("%.1f", v)
    }
}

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
            Modifier.fillMaxWidth().snapshotLayer(layer),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (spec.title.isNotBlank()) {
                Text(
                    spec.title,
                    fontSize = (Cfg.mdFont * 0.95f).sp,
                    fontWeight = FontWeight.SemiBold,
                    color = color,
                )
            }
            spec.events.forEachIndexed { i, e ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                    Text(
                        e.at.ifBlank { (i + 1).toString() },
                        modifier = Modifier.width(64.dp),
                        fontSize = (Cfg.mdFont * 0.8f).sp,
                        color = ChartInk,
                        textAlign = TextAlign.End,
                        maxLines = 2,
                    )

                    Column(
                        modifier = Modifier.width(18.dp).padding(top = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(Modifier.size(6.dp).background(seriesColor(0), CircleShape))
                    }
                    Text(
                        e.what,
                        modifier = Modifier.weight(1f),
                        fontSize = Cfg.mdFont.sp,
                        color = color,
                    )
                }
            }
        }
        DiagramBar(
            kind = DiagramKind.Timeline,
            copies = listOf(CopyAction(stringResource(R.string.md_copy_code)) { src }),
            snapshot = { DiagramExport.snapshot(layer) },
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

/** One laid out flow node, all metrics in px. */
private class FlowBox(
    val node: FlowNode,
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float,
    val text: TextLayoutResult,
)

/** One measured edge label anchored at its on curve midpoint, in px. */
private class FlowLabel(
    val text: TextLayoutResult,
    val cx: Float,
    val cy: Float,
)

/** Whole flow layout: boxes, labels and the natural size in px. */
private class FlowLayout(
    val boxes: List<FlowBox>,
    val labels: List<FlowLabel>,
    val width: Float,
    val height: Float,
)

@Composable
internal fun FlowView(src: String, color: Color) {
    val spec = remember(src) { ChartParse.flow(src) }
    if (spec == null) {
        DiagramFallback(src)
        return
    }
    val measurer = rememberTextMeasurer()
    val layer: GraphicsLayer = rememberGraphicsLayer()
    val density = LocalDensity.current
    val fs = (Cfg.mdFont * 0.82f).sp
    val nodeStyle = TextStyle(fontSize = fs, color = TextPrimary, textAlign = TextAlign.Center)
    val labelStyle = TextStyle(fontSize = (Cfg.mdFont * 0.7f).sp, color = ChartInk)
    val layers = remember(spec) { ChartParse.layers(spec) }
    val links = remember(spec) { ChartParse.links(spec) }
    val flow =
        remember(spec, fs, density, links) {
            flowLayout(spec, layers, links, measurer, density, nodeStyle, labelStyle)
        }
    var availW by remember { mutableStateOf(0f) }
    val scale =
        if (availW > 1f && flow.width > availW) (availW / flow.width).coerceIn(0.35f, 1f) else 1f
    Column(Modifier.fillMaxWidth()) {
        Column(
            Modifier.fillMaxWidth().snapshotLayer(layer),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (spec.title.isNotBlank()) {
                Text(
                    spec.title,
                    fontSize = (Cfg.mdFont * 0.95f).sp,
                    fontWeight = FontWeight.SemiBold,
                    color = color,
                )
            }
            Canvas(
                Modifier.fillMaxWidth()
                    // Layout metrics are measured in px, so convert them back to dp once
                    .height(with(density) { (flow.height * scale).toDp() })
                    .onSizeChanged { availW = it.width.toFloat() },
            ) {
                // Scaled drawing is centered inside whatever width the row ended up with
                val offX = ((size.width - flow.width * scale) / 2f).coerceAtLeast(0f)
                drawFlow(flow, links, scale, Offset(offX, 0f))
            }
        }
        DiagramBar(
            kind = DiagramKind.Flow,
            copies = listOf(CopyAction(stringResource(R.string.md_copy_code)) { src }),
            snapshot = { DiagramExport.snapshot(layer) },
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

/** Left coordinate of every flow node plus the width of the whole tree, all in px. */
internal class FlowCols(val xs: Map<Int, Float>, val width: Float)

/**
 * Tidy tree pass over the column axis: a node is centered on the block its children
 * occupy, and the children block is centered back under the node when the node is wider.
 * Every edge therefore leaves its parent center and lands on a child center.
 */
internal fun flowColumns(
    ids: List<Int>,
    parentOf: Map<Int, Int>,
    widthOf: Map<Int, Float>,
    gapX: Float,
): FlowCols {
    val kids = HashMap<Int, MutableList<Int>>()
    val roots = ArrayList<Int>()
    ids.forEach { id ->
        val p = parentOf[id]
        if (p == null || p == id || !widthOf.containsKey(p)) roots.add(id)
        else kids.getOrPut(p) { ArrayList() }.add(id)
    }

    // Subtree width, guarded against cycles by never re-entering an open node
    val swCache = HashMap<Int, Float>()
    val open = HashSet<Int>()
    fun sw(id: Int): Float =
        swCache.getOrPut(id) {
            val own = widthOf[id] ?: 0f
            if (!open.add(id)) return@getOrPut own
            val ks = kids[id].orEmpty()
            val block =
                if (ks.isEmpty()) 0f
                else ks.fold(0f) { acc, c -> acc + sw(c) } + gapX * (ks.size - 1)
            open.remove(id)
            maxOf(own, block)
        }

    val xs = HashMap<Int, Float>()
    val done = HashSet<Int>()
    fun place(id: Int, left: Float) {
        if (!done.add(id)) return
        val own = widthOf[id] ?: 0f
        val block = sw(id)
        // Node sits on the block center, children block too, so the two centers match
        xs[id] = left + (block - own) / 2f
        val ks = kids[id].orEmpty()
        if (ks.isEmpty()) return
        val total = ks.fold(0f) { acc, c -> acc + sw(c) } + gapX * (ks.size - 1)
        var cx = left + (block - total) / 2f
        ks.forEach { c ->
            place(c, cx)
            cx += sw(c) + gapX
        }
    }

    var cursor = 0f
    roots.forEach { r ->
        place(r, cursor)
        cursor += sw(r) + gapX
    }
    // Nodes stuck inside a cycle that no root reaches get their own column band
    ids.forEach { id ->
        if (done.contains(id)) return@forEach
        place(id, cursor)
        cursor += sw(id) + gapX
    }
    return FlowCols(xs, (cursor - gapX).coerceAtLeast(1f))
}

/**
 * Lay the flow out as a tree: every node is centered over the block occupied by its
 * children, so a chain of single children stays on one vertical axis instead of being
 * re-centered per row. Metrics are all px, matching what the text measurer returns.
 */
private fun flowLayout(
    spec: FlowSpec,
    layers: Map<Int, Int>,
    links: List<FlowLink>,
    measurer: TextMeasurer,
    density: Density,
    style: TextStyle,
    labelStyle: TextStyle,
): FlowLayout {
    val maxTextW = with(density) { FLOW_TEXT_W.toPx() }.toInt()
    val padX = with(density) { 10.dp.toPx() }
    val padY = with(density) { 7.dp.toPx() }
    val gapX = with(density) { 18.dp.toPx() }
    val gapY = with(density) { FLOW_GAP_Y.toPx() }

    val texts =
        spec.nodes.associateWith { n ->
            measurer.measure(
                AnnotatedString(n.text.ifEmpty { " " }),
                style = style,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                constraints = Constraints(maxWidth = maxTextW),
            )
        }
    fun boxW(n: FlowNode) = (texts[n]?.size?.width ?: 40) + padX * 2
    fun boxH(n: FlowNode) = (texts[n]?.size?.height ?: 16) + padY * 2

    // Row top positions come from the layered depth, one row per layer
    val rowHeights = HashMap<Int, Float>()
    spec.nodes.forEach { n ->
        val lv = layers[n.id] ?: 0
        rowHeights[lv] = maxOf(rowHeights[lv] ?: 0f, boxH(n))
    }
    val rowTop = HashMap<Int, Float>()
    var cursorY = 0f
    rowHeights.keys.sorted().forEach { lv ->
        rowTop[lv] = cursorY
        cursorY += (rowHeights[lv] ?: 0f) + gapY
    }

    // Primary parent: first declared edge into the node, so diamonds and cycles stay stable
    val parentOf = HashMap<Int, Int>()
    links.forEach { l -> if (!parentOf.containsKey(l.to.id)) parentOf[l.to.id] = l.from.id }
    val cols =
        flowColumns(
            ids = spec.nodes.map { it.id },
            parentOf = parentOf,
            widthOf = spec.nodes.associate { it.id to boxW(it) },
            gapX = gapX,
        )

    val placed = LinkedHashMap<Int, FlowBox>()
    spec.nodes.forEach { n ->
        val w = boxW(n)
        val h = boxH(n)
        val lv = layers[n.id] ?: 0
        val top = (rowTop[lv] ?: 0f) + ((rowHeights[lv] ?: h) - h) / 2f
        placed[n.id] = FlowBox(n, cols.xs[n.id] ?: 0f, top, w, h, texts[n]!!)
    }

    val boxes = placed.values.toList()
    val labels = ArrayList<FlowLabel>()
    links.forEach { l ->
        if (l.label.isBlank()) return@forEach
        val a = placed[l.from.id] ?: return@forEach
        val b = placed[l.to.id] ?: return@forEach
        val laid =
            measurer.measure(
                AnnotatedString(l.label),
                style = labelStyle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                constraints = Constraints(maxWidth = maxTextW),
            )
        // The cubic used by the renderer passes through the midpoint of both ends
        labels.add(
            FlowLabel(
                laid,
                (a.x + a.w / 2f + b.x + b.w / 2f) / 2f,
                (a.y + a.h + b.y) / 2f,
            ),
        )
    }

    // Normalize so the drawing origin sits at zero and covers labels too
    val minX =
        (boxes.minOfOrNull { it.x } ?: 0f).let { bx ->
            labels.minOfOrNull { it.cx - it.text.size.width / 2f }?.let { minOf(bx, it) } ?: bx
        }
    val maxX =
        (boxes.maxOfOrNull { it.x + it.w } ?: 0f).let { bx ->
            labels.maxOfOrNull { it.cx + it.text.size.width / 2f }?.let { maxOf(bx, it) } ?: bx
        }
    val maxY =
        (boxes.maxOfOrNull { it.y + it.h } ?: 0f).let { by ->
            labels.maxOfOrNull { it.cy + it.text.size.height / 2f }?.let { maxOf(by, it) } ?: by
        }
    val shifted =
        boxes.map { FlowBox(it.node, it.x - minX, it.y, it.w, it.h, it.text) }
    val shiftedLabels =
        labels.map { FlowLabel(it.text, it.cx - minX, it.cy) }
    return FlowLayout(shifted, shiftedLabels, (maxX - minX).coerceAtLeast(1f), maxY)
}

private fun DrawScope.drawFlow(
    flow: FlowLayout,
    links: List<FlowLink>,
    scale: Float,
    origin: Offset,
) {
    val byId = flow.boxes.associateBy { it.node.id }
    // Stroke widths are matched to the scaled geometry so thin links stay visible
    val linkW = 1.4.dp.toPx() / scale
    val outlineW = 1.dp.toPx() / scale
    val head = 5.dp.toPx() / scale
    val corner = CornerRadius(6.dp.toPx() / scale, 6.dp.toPx() / scale)
    withTransform(
        {
            translate(origin.x, origin.y)
            scale(scale, scale, pivot = Offset.Zero)
        },
    ) {
        links.forEach { l ->
            val a = byId[l.from.id] ?: return@forEach
            val b = byId[l.to.id] ?: return@forEach
            val start = Offset(a.x + a.w / 2f, a.y + a.h)
            val end = Offset(b.x + b.w / 2f, b.y)
            val mid = (start.y + end.y) / 2f
            val path = Path()
            path.moveTo(start.x, start.y)
            path.cubicTo(start.x, mid, end.x, mid, end.x, end.y)
            drawPath(path, MmLink, style = Stroke(width = linkW, cap = StrokeCap.Round))

            val arrow = Path()
            arrow.moveTo(end.x, end.y)
            arrow.lineTo(end.x - head, end.y - head)
            arrow.lineTo(end.x + head, end.y - head)
            arrow.close()
            drawPath(arrow, MmLink)
        }
        flow.labels.forEach { lb ->
            drawText(lb.text, topLeft = Offset(lb.cx - lb.text.size.width / 2f, lb.cy - lb.text.size.height / 2f))
        }
        flow.boxes.forEach { b ->
            drawRoundRect(
                MmNodeBg,
                topLeft = Offset(b.x, b.y),
                size = Size(b.w, b.h),
                cornerRadius = corner,
            )
            drawRoundRect(
                MmNodeBorder,
                topLeft = Offset(b.x, b.y),
                size = Size(b.w, b.h),
                cornerRadius = corner,
                style = Stroke(width = outlineW),
            )
            drawText(
                b.text,
                topLeft =
                    Offset(
                        b.x + (b.w - b.text.size.width) / 2f,
                        b.y + (b.h - b.text.size.height) / 2f,
                    ),
            )
        }
    }
}