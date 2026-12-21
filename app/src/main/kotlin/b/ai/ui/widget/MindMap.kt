/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-06 08:12:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.widget

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import b.ai.R
import b.ai.core.cfg.app.Cfg
import b.ai.ui.glass.liquidBg
import b.ai.ui.theme.MmCanvasBg
import b.ai.ui.theme.MmLink
import b.ai.ui.theme.MmNodeBg
import b.ai.ui.theme.MmNodeBorder
import b.ai.ui.theme.MmRootBg
import b.ai.ui.theme.MmRootInk
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary

/**
 * Mind map renderer for ```mindmap fenced blocks.
 *
 * Design notes:
 *  - Pure Canvas drawing, no extra dependency (no mermaid / mindmap lib).
 *  - Two accepted source syntaxes, freely mixable: ATX headings (`#` x1..6) and
 *    indented list items (`- ` / `* ` / `+ `). A list line's depth is 1 + indent/2,
 *    so `- a` is level 1 and `  - b` is level 2.
 *  - Layout runs in two passes: measure every node text once, then position.
 *    Vertical layout reserves subtree width bottom-up and centers parents on top
 *    of their children span; horizontal layout walks depth layers with a running
 *    x offset and centers parents on their children span vertically.
 *  - Collapsing is a single-source-of-truth `Set<Int>`; no `animateContentSize`
 *    is stacked on top, so height never double-measures.
 *  - Inline instances fit the whole map into the available width and [Cfg.mmMaxH] so nothing
 *    is ever clipped; a zoomed in inline map can be dragged with one finger, while a map at
 *    fit scale lets the chat list keep the drag so scrolling is never swallowed.
 *    The full screen dialog opens fitted, then pinch / drag / double tap to reset.
 */

/** Hard caps: a runaway model output must not freeze the UI thread. */
private const val MM_MAX_NODES = 400

/** Maximum node text width in dp before wrapping to a second line. */
private val MM_MAX_TEXT_W = 180.dp

/** Lines allowed inside one node before ellipsizing. */
private const val MM_MAX_LINES = 2

/** Parsed mind map node: children order is document order. */
private class MmNode(val id: Int, val text: String) {
    val children = ArrayList<MmNode>()
}//MmNode

/** One positioned node box in layout pixel space. */
private class MmBox(
    val node: MmNode,
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float,
    val depth: Int,
    val text: TextLayoutResult,
    val pad: Float
)//MmBox

/** Full layout result: boxes plus parent->child index pairs and total extent. */
private class MmLayout(
    val boxes: List<MmBox>,
    val edges: List<Pair<Int, Int>>,
    val width: Float,
    val height: Float,
    val horizontal: Boolean
)//MmLayout

/** Heading line: `#` x1..6 followed by the node text. */
private val mmHead = Regex("^(#{1,6})\\s+(.*)$")

/** Indented list line: leading spaces then a bullet. */
private val mmList = Regex("^(\\s*)[-*+]\\s+(.*)$")

/**
 * Parse the fenced block body into a single root node.
 * Callers only need the root; a synthetic wrapper is created when the document
 * has more than one top level entry (extra roots become children of the first).
 */
private fun parseMmTree(src: String): MmNode? {
    // Pass 1: collect raw (depth, text) pairs before the tree is known.
    val raws = ArrayList<Pair<Int, String>>()
    val counter = intArrayOf(0)
    src.replace("\r\n", "\n").split("\n").forEach { line ->
        val t = line.trim()
        if (t.isEmpty()) return@forEach
        val h = mmHead.find(t)
        if (h != null) {
            raws.add((h.groupValues[1].length - 1) to h.groupValues[2].trim())
            return@forEach
        }
        val l = mmList.find(line)
        if (l != null) {
            raws.add((1 + l.groupValues[1].length / 2) to l.groupValues[2].trim())
            return@forEach
        }
        // Continuation line: glue it onto the previous node text instead of dropping it.
        if (raws.isNotEmpty()) {
            val last = raws.removeAt(raws.size - 1)
            raws.add(last.first to (last.second + " " + t))
        }
    }//forEach line
    if (raws.isEmpty()) return null
    // Normalize so the shallowest entry becomes level 0 (models usually indent everything).
    val base = raws.minOf { it.first }
    // Pass 2: stack based parent resolution; depth is clamped to parentDepth + 1 so
    // a jumped indent never produces an orphan layer.
    val synthetic = MmNode(-1, "")
    val stack = ArrayList<Pair<Int, MmNode>>()   // depth -> node
    stack.add(-1 to synthetic)
    for ((rawDepth, text) in raws) {
        // Hard cap: stop early instead of walking the rest of a runaway document.
        if (counter[0] >= MM_MAX_NODES) break
        val d = rawDepth - base
        while (stack.size > 1 && stack.last().first >= d) stack.removeAt(stack.size - 1)
        val parentDepth = stack.last().first
        val parent = stack.last().second
        val node = MmNode(counter[0]++, text)
        parent.children.add(node)
        stack.add((parentDepth + 1) to node)
    }//for raw
    val roots = synthetic.children
    if (roots.isEmpty()) return null
    if (roots.size == 1) return roots[0]
    // Multiple top level entries: fold the extras under the first one.
    val root = roots[0]
    for (i in 1 until roots.size) root.children.add(roots[i])
    return root
}//parseMmTree

/**
 * Default fold state: everything expanded. The map used to fold every node below
 * level 1, which is why the settings preview only showed a stub of the tree.
 * Users fold what they do not need by tapping a node.
 */
private fun mmDefaultCollapsed(root: MmNode): Set<Int> = emptySet()

/**
 * Two pass layout.
 *
 * @param collapsed ids currently folded; folded nodes hide their whole subtree.
 */
private fun mmLayout(
    root: MmNode,
    collapsed: Set<Int>,
    horizontal: Boolean,
    gapX: Float,
    gapY: Float,
    pad: Float,
    radiusPx: Float,
    measurer: TextMeasurer,
    normalStyle: TextStyle,
    rootStyle: TextStyle,
    maxTextW: Int
): MmLayout {
    // Node box sizes are measured once and reused by both passes.
    val sizeCache = HashMap<Int, Pair<Float, Float>>()
    val textCache = HashMap<Int, TextLayoutResult>()
    fun textOf(n: MmNode): TextLayoutResult = textCache.getOrPut(n.id) {
        measurer.measure(
            AnnotatedString(n.text),
            style = if (n === root) rootStyle else normalStyle,
            maxLines = MM_MAX_LINES,
            overflow = TextOverflow.Ellipsis,
            constraints = Constraints(maxWidth = maxTextW)
        )
    }//textOf
    fun sizeOf(n: MmNode): Pair<Float, Float> = sizeCache.getOrPut(n.id) {
        val r = textOf(n)
        (r.size.width.toFloat() + pad * 2f) to (r.size.height.toFloat() + pad * 2f)
    }//sizeOf
    fun kids(n: MmNode): List<MmNode> = if (collapsed.contains(n.id)) emptyList() else n.children

    val boxes = ArrayList<MmBox>()
    val edges = ArrayList<Pair<Int, Int>>()

    if (horizontal) {
        // Vertical extent of a subtree, used to center a parent on its children block.
        val shMap = HashMap<Int, Float>()
        fun sh(n: MmNode): Float = shMap.getOrPut(n.id) {
            val kidsL = kids(n)
            val own = sizeOf(n).second
            if (kidsL.isEmpty()) own else maxOf(own, kidsL.fold(0f) { a, c -> a + sh(c) } + gapY * (kidsL.size - 1))
        }//sh
        // Widest node per depth decides the layer width.
        val layerW = HashMap<Int, Float>()
        fun scan(n: MmNode, d: Int) {
            layerW[d] = maxOf(layerW[d] ?: 0f, sizeOf(n).first)
            kids(n).forEach { scan(it, d + 1) }
        }//scan
        scan(root, 0)
        val maxDepth = layerW.keys.maxOrNull() ?: 0
        val layerX = HashMap<Int, Float>()
        var acc = 0f
        for (d in 0..maxDepth) {
            layerX[d] = acc
            acc += (layerW[d] ?: 0f) + gapX
        }//for depth
        fun place(n: MmNode, top: Float, d: Int): Int {
            val (w, h) = sizeOf(n)
            val sub = sh(n)
            val y = top + (sub - h) / 2f
            boxes.add(MmBox(n, layerX[d] ?: 0f, y, w, h, d, textOf(n), pad))
            val idx = boxes.size - 1
            var cy = top
            kids(n).forEach { c ->
                val ci = place(c, cy, d + 1)
                edges.add(idx to ci)
                cy += sh(c) + gapY
            }//forEach child
            return idx
        }//place
        place(root, 0f, 0)
        val totalW = acc - gapX
        val totalH = shMap[root.id] ?: 0f
        return MmLayout(boxes, edges, totalW, totalH, true)
    }

    // Vertical (top-down) layout: reserve subtree width, then center parents above children.
    val swMap = HashMap<Int, Float>()
    fun sw(n: MmNode): Float = swMap.getOrPut(n.id) {
        val kidsL = kids(n)
        val own = sizeOf(n).first
        if (kidsL.isEmpty()) own else maxOf(own, kidsL.fold(0f) { a, c -> a + sw(c) } + gapX * (kidsL.size - 1))
    }//sw
    fun place(n: MmNode, left: Float, top: Float, d: Int): Int {
        val (w, h) = sizeOf(n)
        val sub = sw(n)
        val x = left + (sub - w) / 2f
        boxes.add(MmBox(n, x, top, w, h, d, textOf(n), pad))
        val idx = boxes.size - 1
        var cx = left
        kids(n).forEach { c ->
            val ci = place(c, cx, top + h + gapY, d + 1)
            edges.add(idx to ci)
            cx += sw(c) + gapX
        }//forEach child
        return idx
    }//place
    place(root, 0f, 0f, 0)
    val totalW = swMap[root.id] ?: 0f
    val totalH = boxes.maxOfOrNull { it.y + it.h } ?: 0f
    return MmLayout(boxes, edges, totalW, totalH, false)
}//mmLayout

/** Connection anchors: bottom-center -> top-center vertically, right-center -> left-center horizontally. */
private fun mmAnchors(horizontal: Boolean, p: MmBox, c: MmBox): Pair<Offset, Offset> =
    if (horizontal) {
        Offset(p.x + p.w, p.y + p.h / 2f) to Offset(c.x, c.y + c.h / 2f)
    } else {
        Offset(p.x + p.w / 2f, p.y + p.h) to Offset(c.x + c.w / 2f, c.y)
    }//if horizontal

/** Paint connectors then node faces then node text, all in layout pixel space. */
private fun DrawScope.drawMindMap(
    layout: MmLayout,
    scale: Float,
    radius: Float,
    link: Int,
    origin: Offset = Offset.Zero
) {
    val lineW = 1.4.dp.toPx()
    val outlineW = 0.8.dp.toPx()
    withTransform({
        translate(origin.x, origin.y)
        // DrawTransform.scale pivots around the canvas center by default, which drags the whole
        // map toward the bottom right and pushes its far edge out of the clip rect. Pinning the
        // pivot to the origin keeps every drawn point at origin + scale * point, the same
        // convention the fit offset and the hit test are computed with
        scale(scale, scale, pivot = Offset.Zero)
    }) {
        val stroke = Stroke(width = lineW, cap = StrokeCap.Round)
        layout.edges.forEach { (pi, ci) ->
            val p = layout.boxes[pi]
            val c = layout.boxes[ci]
            val (a, b) = mmAnchors(layout.horizontal, p, c)
            when (link) {
                0 -> drawLine(MmLink, a, b, strokeWidth = lineW, cap = StrokeCap.Round)
                1 -> {
                    // Orthogonal elbow: two axis-aligned segments meet at the middle.
                    val path = Path()
                    path.moveTo(a.x, a.y)
                    if (layout.horizontal) {
                        val mx = (a.x + b.x) / 2f
                        path.lineTo(mx, a.y)
                        path.lineTo(mx, b.y)
                    } else {
                        val my = (a.y + b.y) / 2f
                        path.lineTo(a.x, my)
                        path.lineTo(b.x, my)
                    }
                    path.lineTo(b.x, b.y)
                    drawPath(path, MmLink, style = stroke)
                }//orthogonal
                else -> {
                    // Cubic bezier with vertical / horizontal tangents at both ends.
                    val path = Path()
                    path.moveTo(a.x, a.y)
                    if (layout.horizontal) {
                        val mx = (a.x + b.x) / 2f
                        path.cubicTo(mx, a.y, mx, b.y, b.x, b.y)
                    } else {
                        val my = (a.y + b.y) / 2f
                        path.cubicTo(a.x, my, b.x, my, b.x, b.y)
                    }
                    drawPath(path, MmLink, style = stroke)
                }//bezier
            }//when link style
        }//forEach edge
        layout.boxes.forEach { b ->
            val corner = CornerRadius(radius, radius)
            val face = if (b.depth == 0) MmRootBg else MmNodeBg
            drawRoundRect(face, topLeft = Offset(b.x, b.y), size = Size(b.w, b.h), cornerRadius = corner)
            drawRoundRect(
                MmNodeBorder,
                topLeft = Offset(b.x, b.y),
                size = Size(b.w, b.h),
                cornerRadius = corner,
                style = Stroke(width = outlineW)
            )
            drawText(b.text, topLeft = Offset(b.x + b.pad, b.y + b.pad))
        }//forEach box
    }//withTransform
}//drawMindMap

/** Hit test in layout space: returns the node id under the given point, if any. */
private fun mmHit(layout: MmLayout, x: Float, y: Float): Int? =
    layout.boxes.firstOrNull { x >= it.x && x <= it.x + it.w && y >= it.y && y <= it.y + it.h }?.node?.id

/**
 * Scale that fits the whole map into the inline box: width and height are both honored and
 * the map is never scaled up. The old 0.2 floor is what used to clip large maps, so there is
 * intentionally no floor here; only a degenerate zero size falls back to 1.
 */
internal fun mmFitScale(mapW: Float, mapH: Float, availW: Float, maxH: Float): Float {
    if (mapW <= 0f || mapH <= 0f || availW <= 0f || maxH <= 0f) return 1f
    return minOf(1f, availW / mapW, maxH / mapH)
}//mmFitScale

/**
 * Keeps a pan offset sane: content smaller than the view is centered on that axis, larger
 * content is clamped so its edge never leaves a gap.
 */
internal fun mmClampOff(off: Offset, viewW: Float, viewH: Float, contentW: Float, contentH: Float): Offset {
    if (viewW <= 0f || viewH <= 0f) return off
    val x = if (contentW <= viewW) (viewW - contentW) / 2f else off.x.coerceIn(viewW - contentW, 0f)
    val y = if (contentH <= viewH) (viewH - contentH) / 2f else off.y.coerceIn(viewH - contentH, 0f)
    return Offset(x, y)
}//mmClampOff

/**
 * Left edge that centers a map of [mapW] drawn at [scale] inside [availW].
 * The draw transform is origin anchored, so the drawn span is exactly
 * [offX, offX + mapW * scale], which the fit scale keeps inside the box.
 */
internal fun mmFitOffX(availW: Float, mapW: Float, scale: Float): Float =
    (availW - mapW * scale) / 2f

/**
 * Public entry: render a ```mindmap fenced block body.
 * Falls back to a plain monospace dump when the body has no parsable node,
 * so information is never silently swallowed.
 */
@Composable
internal fun MindMapView(src: String, color: Color) {
    val root = remember(src) { parseMmTree(src) }
    if (root == null) {
        Text(src, fontSize = Cfg.mmFont.sp, color = TextSecondary)
        return
    }//if empty
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    // Config values are read as state so changing them re-lays out the map live.
    val gapX = with(density) { Cfg.mmGapX.dp.toPx() }
    val gapY = with(density) { Cfg.mmGapY.dp.toPx() }
    val pad = with(density) { Cfg.mmPad.dp.toPx() }
    val radius = with(density) { Cfg.mmRadius.dp.toPx() }
    val maxH = with(density) { Cfg.mmMaxH.dp.toPx() }
    val maxTextW = with(density) { MM_MAX_TEXT_W.toPx() }.toInt()
    val horizontal = Cfg.mmLayout == 1
    val link = Cfg.mmLink
    val fsValue = Cfg.mmFont
    val normalStyle = TextStyle(
        fontSize = fsValue.sp,
        lineHeight = (fsValue * 1.35f).sp,
        color = if (color == Color.Unspecified) TextPrimary else color
    )//normalStyle
    val rootStyle = normalStyle.copy(color = MmRootInk, fontWeight = FontWeight.SemiBold)

    var collapsed by remember(src) { mutableStateOf(mmDefaultCollapsed(root)) }
    val layout = remember(src, collapsed, horizontal, link, gapX, gapY, pad, maxTextW, normalStyle) {
        mmLayout(root, collapsed, horizontal, gapX, gapY, pad, radius, measurer, normalStyle, rootStyle, maxTextW)
    }//layout

    // Available width is measured rather than queried so the first frame already
    // has a sane estimate and does not flash at full natural size.
    val screenW = with(density) { LocalConfiguration.current.screenWidthDp.dp.toPx() }
    var availW by remember { mutableStateOf((screenW - with(density) { 32.dp.toPx() }).coerceAtLeast(1f)) }
    // Fit both axes and never scale up: the whole map stays visible inline, so no row is ever
    // pushed behind the clip edge and the old 0.2 floor no longer cuts large maps off.
    val scale = mmFitScale(layout.width, layout.height, availW, maxH)
    val shownH = (layout.height * scale).coerceAtMost(maxH)
    // Inline zoom and pan; starts at the fitted scale so opening the map always shows all of it.
    // Keyed on the scale too: resizing the box or moving the height slider must snap the view
    // back to the new fit instead of keeping the previous, now too large, zoom
    var zoom by remember(layout, scale) { mutableStateOf(scale) }
    var off by remember(layout, scale) {
        mutableStateOf(Offset(mmFitOffX(availW, layout.width, scale), 0f))
    }
    // Fitted view, reused by double tap and by the initial state
    val centered: () -> Offset = { Offset(mmFitOffX(availW, layout.width, scale), 0f) }
    var full by remember { mutableStateOf(false) }

    val toggle: (Int) -> Unit = { id ->
        val node = layout.boxes.firstOrNull { it.node.id == id }?.node
        if (node != null && node.children.isNotEmpty()) {
            collapsed = if (collapsed.contains(id)) collapsed - id else collapsed + id
        }//if foldable
    }//toggle

    // The frame is recorded while drawing so the export button can snapshot it later
    val layer: GraphicsLayer = rememberGraphicsLayer()
    Column(Modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth()) {
            Canvas(
                Modifier
                    .fillMaxWidth()
                    .height(with(density) { shownH.toDp() })
                    .clipToBounds()
                    .snapshotLayer(layer)
                    .onSizeChanged { availW = it.width.toFloat().coerceAtLeast(1f) }
                    .pointerInput(layout, scale, availW) {
                        detectTapGestures(
                            // Double tap returns to the fitted view, same as the full screen dialog
                            onDoubleTap = {
                                zoom = scale
                                off = centered()
                            },
                            onTap = { pos ->
                                val id = mmHit(layout, (pos.x - off.x) / zoom, (pos.y - off.y) / zoom)
                                if (id != null) toggle(id)
                            }
                        )//detectTapGestures
                    }
                    .pointerInput(layout, scale) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            var active = true
                            while (active) {
                                val ev = awaitPointerEvent()
                                active = ev.changes.any { it.pressed }
                                val pinch = ev.changes.count { it.pressed } >= 2
                                // At fit scale a single finger belongs to the chat list, so only a
                                // zoomed in map eats drags; two fingers always pinch to zoom
                                if (!pinch && zoom <= scale * 1.02f) continue
                                val gz = ev.calculateZoom()
                                val gp = ev.calculatePan()
                                if (pinch) {
                                    val c = ev.calculateCentroid(useCurrent = true)
                                    val nz = (zoom * gz).coerceIn(scale, 4f)
                                    // Pin the content point under the fingers, then apply the pan
                                    off = c + gp - (c - off) * (nz / zoom)
                                    zoom = nz
                                } else if (gp != Offset.Zero) {
                                    off += gp
                                }
                                off = mmClampOff(
                                    off,
                                    size.width.toFloat(),
                                    size.height.toFloat(),
                                    layout.width * zoom,
                                    layout.height * zoom
                                )
                                ev.changes.forEach { it.consume() }
                            }//while active
                        }//awaitEachGesture
                    }
            ) {
                drawMindMap(layout, zoom, radius, link, off)
            }//Canvas
            // Full screen entry: always visible so the map can be inspected without zooming the chat.
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(2.dp)
                    .size(24.dp)
                    .liquidBg(RoundedCornerShape(8.dp), gate = 0.dp)
                    .tap { full = true },
                contentAlignment = Alignment.Center
            ) {
                IcExpand(TextSecondary, side = 11.dp)
            }//full screen button
        }//Box
        DiagramBar(
            kind = DiagramKind.MindMap,
            copies = listOf(CopyAction(stringResource(R.string.md_copy_code)) { src }),
            snapshot = { DiagramExport.snapshot(layer) },
            modifier = Modifier.padding(top = 4.dp)
        )
    }//Column
    if (full) {
        MmFullscreen(layout, radius, link, onToggle = toggle) { full = false }
    }//if full
}//MindMapView

/**
 * Full screen viewer: pinch to zoom, drag to pan, double tap to fit the whole map
 * back into the screen, single tap on a node folds or unfolds it.
 */
@Composable
private fun MmFullscreen(
    layout: MmLayout,
    radius: Float,
    link: Int,
    onToggle: (Int) -> Unit,
    onClose: () -> Unit
) {
    val density = LocalDensity.current
    val cfg = LocalConfiguration.current
    val sw = with(density) { cfg.screenWidthDp.dp.toPx() }
    val sh = with(density) { cfg.screenHeightDp.dp.toPx() }
    val contentW = layout.width.coerceAtLeast(1f)
    val contentH = layout.height.coerceAtLeast(1f)
    // Open fitted to the screen so nothing is cut off before the first pinch. No enlargement
    // boost here: anything above the fitted scale would clip the far edge on open, which is
    // exactly what the user should never see before touching the map
    val fit = minOf(
        (sw - with(density) { 24.dp.toPx() }) / contentW,
        (sh - with(density) { 96.dp.toPx() }) / contentH
    ).coerceIn(0.1f, 1f)
    val home = remember(layout, sw, sh, fit) {
        Offset((sw - contentW * fit) / 2f, (sh - contentH * fit) / 2f)
    }
    var zoom by remember(layout) { mutableStateOf(fit) }
    var off by remember(layout) { mutableStateOf(home) }

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Box(Modifier.fillMaxSize().background(MmCanvasBg)) {
            Canvas(
                Modifier
                    .fillMaxSize()
                    .clipToBounds()
                    // Tap gestures read zoom / off through the delegated state, so the
                    // detector never has to restart mid gesture
                    .pointerInput(layout) {
                        detectTapGestures(
                            // Double tap returns to the fitted view
                            onDoubleTap = {
                                zoom = fit
                                off = home
                            },
                            onTap = { pos ->
                                val id = mmHit(layout, (pos.x - off.x) / zoom, (pos.y - off.y) / zoom)
                                if (id != null) onToggle(id)
                            }
                        )
                    }
                    .pointerInput(layout) {
                        detectTransformGestures { centroid, pan, gestureZoom, _ ->
                            val nz = (zoom * gestureZoom).coerceIn(0.1f, 4f)
                            // Pin the point under the fingers while scaling, then apply pan
                            off = centroid + pan - (centroid - off) * (nz / zoom)
                            zoom = nz
                        }
                    }
            ) {
                drawMindMap(layout, zoom, radius, link, off)
            }
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(10.dp)
                    .size(38.dp)
                    .liquidBg(RoundedCornerShape(12.dp), gate = 0.dp)
                    .tap { onClose() },
                contentAlignment = Alignment.Center
            ) {
                IcClose(TextPrimary, side = 16.dp)
            }
        }
    }
}//MmFullscreen