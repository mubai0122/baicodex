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

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.R
import b.ai.core.data.io.store.Attach
import b.ai.core.media.img.Images
import b.ai.ui.gesture.HorizontalDragGate
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.AccentBlueSoft
import b.ai.ui.theme.DangerRed
import b.ai.ui.theme.OnAccent
import b.ai.ui.theme.ScrimBlack
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.widget.base.IcFile
import b.ai.ui.widget.base.tap

@Composable
fun ImgThumbs(
    images: List<String>,
    size: Dp = 52.dp,
    maxWidth: Dp = Dp.Unspecified,
    corner: Dp = 9.dp,
    onRemove: ((String) -> Unit)? = null,
    onOpen: ((String) -> Unit)? = null,
) {
    if (images.isEmpty()) return
    val target = (size.value * 3).toInt()
    Row(
        Modifier.then(
                if (maxWidth != Dp.Unspecified) Modifier.widthIn(max = maxWidth) else Modifier,
            )
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        images.forEach { p ->
            val bmp = remember(p, target) { Images.thumb(p, target) }
            Box(Modifier.size(size)) {
                Box(
                    Modifier.fillMaxSize()
                        .clip(RoundedCornerShape(corner))
                        .background(AccentBlueSoft)
                        .then(if (onOpen != null) Modifier.tap { onOpen(p) } else Modifier),
                    contentAlignment = Alignment.Center,
                ) {
                    if (bmp != null) {
                        Image(
                            bitmap = bmp,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {

                        Text(
                            stringResource(R.string.th_image),
                            fontSize = 10.sp,
                            color = TextSecondary,
                        )
                    }
                }
                if (onRemove != null) {
                    Box(
                        Modifier.align(Alignment.TopEnd)
                            .offset(x = 5.dp, y = (-5).dp)
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(DangerRed)
                            .tap { onRemove(p) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("×", fontSize = 11.sp, color = OnAccent)
                    }
                }
            }
        }
    }
}

@Composable
fun FileChips(
    files: List<String>,
    onRemove: ((String) -> Unit)? = null,
    onOpen: ((String) -> Unit)? = null,
) {
    if (files.isEmpty()) return
    Row(
        Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        files.forEach { p ->
            val name = remember(p) { Attach.nameOf(p) }
            Row(
                Modifier.height(30.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(AccentBlueSoft)
                    .then(if (onOpen != null) Modifier.tap { onOpen(p) } else Modifier)
                    .padding(start = 8.dp, end = if (onRemove != null) 4.dp else 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IcFile(AccentBlue, side = 13.dp)
                Spacer(Modifier.width(5.dp))
                Text(
                    name,
                    fontSize = 10.sp,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 150.dp),
                )
                if (onRemove != null) {
                    Spacer(Modifier.width(4.dp))
                    Box(
                        Modifier.size(16.dp).clip(CircleShape).tap { onRemove(p) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("×", fontSize = 12.sp, color = TextSecondary)
                    }
                }
            }
        }
    }
}

// Depth of the deck behind the front picture. Capped so a twenty picture message still reads as a stack
internal fun stackLayers(count: Int): Int = (count - 1).coerceIn(0, 3)

// Step of one deck layer in dp: deeper cards peek out further to the right and down
internal fun stackShiftDp(layer: Int, step: Dp = 8.dp): Dp = step * layer

// Footprint of one picture. A single picture keeps its aspect ratio, extra ones share a common cell
internal fun imgBoxDp(
    sz: Pair<Int, Int>?,
    single: Boolean,
    maxWidth: Dp = 240.dp,
    maxHeight: Dp = 340.dp,
): Pair<Dp, Dp> {
    if (sz == null || sz.second <= 0) {
        val s = if (single) maxWidth else 150.dp
        return s to s
    }
    val ar = sz.first.toFloat() / sz.second.toFloat()
    val long = ar < 0.4f
    if (long) return if (single) maxWidth to maxHeight else 90.dp to 150.dp
    if (single) {
        var w = maxWidth.value
        var h = w / ar
        if (h > maxHeight.value) {
            h = maxHeight.value
            w = h * ar
        }
        return Dp(w) to Dp(h)
    }
    var h = 150f
    var w = h * ar
    if (w > maxWidth.value) {
        w = maxWidth.value
        h = w / ar
    }
    return Dp(w) to Dp(h)
}

// Front picture of a deck keeps the first picture ratio inside the width left after the peek span
internal fun stackFrontDp(
    sz: Pair<Int, Int>?,
    maxWidth: Dp = 240.dp,
    maxHeight: Dp = 340.dp,
    layers: Int = 0,
    step: Dp = 8.dp,
): Pair<Dp, Dp> {
    val span = step * layers
    val room = (maxWidth - span).coerceAtLeast(60.dp)
    val (w, h) = imgBoxDp(sz, single = true, maxWidth = room, maxHeight = maxHeight)
    return w to minOf(h, maxHeight)
}

// Rotating the lead picture keeps the rest of the order and wraps around both ways
internal fun rotateLead(images: List<String>, lead: Int): List<String> {
    if (images.size < 2) return images
    val n = ((lead % images.size) + images.size) % images.size
    return if (n == 0) images else images.drop(n) + images.take(n)
}

// Source index of the picture shown at a position of the rotated deck
internal fun leadIndexOf(lead: Int, position: Int, count: Int): Int {
    if (count <= 0) return 0
    return (((lead + position) % count) + count) % count
}

// A horizontal drag past the threshold moves the lead one picture, left drags forward
internal fun swipeStep(dragPx: Float, thresholdPx: Float): Int =
    when {
        dragPx <= -thresholdPx -> 1
        dragPx >= thresholdPx -> -1
        else -> 0
    }

// Rounded picture cell with the optional 长图 badge. Shared by the single view and the expanded row
@Composable
private fun PicCard(
    path: String,
    width: Dp,
    height: Dp,
    corner: Dp,
    long: Boolean,
    onTap: () -> Unit,
) {
    val density = LocalDensity.current
    val sidePx =
        (maxOf(width.value, height.value) * density.density * 1.2f).toInt().coerceAtLeast(96)
    val bmp = remember(path, sidePx) { Images.big(path, sidePx) }
    Box(
        Modifier.width(width)
            .height(height)
            .clip(RoundedCornerShape(corner))
            .background(AccentBlueSoft)
            .tap { onTap() },
        contentAlignment = Alignment.Center,
    ) {
        if (bmp != null) {
            Image(
                bitmap = bmp,
                contentDescription = null,
                contentScale = if (long) ContentScale.Crop else ContentScale.Fit,
                alignment = Alignment.TopCenter,
                modifier = Modifier.fillMaxSize(),
            )

            // The 长图 badge stays bottom end so it never collides with the expand capsule
            if (long) {
                Box(
                    Modifier.align(Alignment.BottomEnd)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(ScrimBlack.copy(alpha = 0.45f))
                        .padding(horizontal = 5.dp, vertical = 2.dp),
                ) {
                    Text(stringResource(R.string.th_long), fontSize = 9.sp, color = OnAccent)
                }
            }
        } else {
            Text(stringResource(R.string.th_image), fontSize = 12.sp, color = TextSecondary)
        }
    }
}

// Chat bubble picture area. One picture keeps the old large view, several become a WeChat style stack
@Composable
fun ImgFull(
    images: List<String>,
    maxWidth: Dp = 240.dp,
    maxHeight: Dp = 340.dp,
    corner: Dp = 10.dp,
    stretch: Boolean = false,
    onOpen: ((List<String>, Int) -> Unit)? = null,
) {
    if (images.isEmpty()) return
    if (images.size == 1) {
        val p = images.first()
        val sz = remember(p) { Images.sizeOf(p) }
        val dim = remember(p, maxWidth, maxHeight) { imgBoxDp(sz, true, maxWidth, maxHeight) }
        val long = sz != null && sz.second > 0 && sz.first.toFloat() / sz.second.toFloat() < 0.4f
        PicCard(p, dim.first, dim.second, corner, long) { onOpen?.invoke(images, 0) }
        return
    }
    if (!stretch) {
        ImgStack(images, maxWidth, maxHeight, corner, onOpen)
        return
    }
    // The stack spans the whole bubble width and parks itself bottom end, so it reads as one block
    BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.BottomEnd) {
        val room = this.maxWidth
        ImgStack(images, room, maxHeight, corner, onOpen)
    }
}

// Stacked deck of a multi picture message: peeking back cards, a count badge and an expand capsule
@Composable
internal fun ImgStack(
    images: List<String>,
    maxWidth: Dp = 240.dp,
    maxHeight: Dp = 340.dp,
    corner: Dp = 10.dp,
    onOpen: ((List<String>, Int) -> Unit)? = null,
) {
    if (images.size < 2) return
    var open by remember(images.size) { mutableStateOf(false) }

    // Which picture leads the deck, swiping sideways rotates it and keeps the rest of the order
    var lead by remember(images.size) { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val layers = stackLayers(images.size)
    val ordered = remember(images, lead) { rotateLead(images, lead) }
    val front = ordered.first()
    val frontSize = remember(front) { Images.sizeOf(front) }
    // The front picture drives the footprint with its own ratio, the peek span is taken off the width
    val dim = remember(front, maxWidth, maxHeight, layers) {
        stackFrontDp(frontSize, maxWidth, maxHeight, layers)
    }
    val long = frontSize != null && frontSize.second > 0 &&
        frontSize.first.toFloat() / frontSize.second.toFloat() < 0.4f
    val swipePx = with(density) { 36.dp.toPx() }

    // The deck spreads and folds while the grid swaps in, so the change reads as one motion
    val spread by
        animateDpAsState(
            targetValue = if (open) 0.dp else 8.dp,
            animationSpec = spring(dampingRatio = 0.7f, stiffness = 700f),
            label = "stackSpread",
        )

    Column(Modifier.widthIn(max = maxWidth), horizontalAlignment = Alignment.End) {
        AnimatedContent(
            targetState = open,
            transitionSpec = { fadeIn(tween(170)) togetherWith fadeOut(tween(120)) },
            label = "imgStack",
        ) { expanded ->
            if (expanded) {
                Row(
                    Modifier.widthIn(max = maxWidth).horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ordered.forEachIndexed { i, p ->
                        val sz = remember(p) { Images.sizeOf(p) }
                        val cell = remember(p, maxWidth, maxHeight) {
                            imgBoxDp(sz, false, maxWidth, maxHeight)
                        }
                        val cellLong = sz != null && sz.second > 0 &&
                            sz.first.toFloat() / sz.second.toFloat() < 0.4f
                        PicCard(p, cell.first, cell.second, corner, cellLong) {
                            onOpen?.invoke(images, leadIndexOf(lead, i, images.size))
                        }
                    }
                }
            } else {
                Box(
                    Modifier.size(dim.first + spread * layers, dim.second + spread * layers)
                        // A sideways drag promotes the next picture and blocks the drawer edge swipe
                        .pointerInput(images.size) {
                            val tag = Any()
                            var drag = 0f
                            try {
                                detectHorizontalDragGestures(
                                    onDragStart = {
                                        drag = 0f
                                        HorizontalDragGate.claim(tag)
                                    },
                                    onDragEnd = {
                                        HorizontalDragGate.release(tag)
                                        drag = 0f
                                    },
                                    onDragCancel = {
                                        HorizontalDragGate.release(tag)
                                        drag = 0f
                                    },
                                    onHorizontalDrag = { change, delta ->
                                        change.consume()
                                        drag += delta
                                        val step = swipeStep(drag, swipePx)
                                        if (step != 0) {
                                            lead =
                                                ((lead + step) % images.size + images.size) %
                                                    images.size
                                            drag = 0f
                                        }
                                    },
                                )
                            } finally {
                                HorizontalDragGate.release(tag)
                            }
                        }
                ) {
                    // Back cards are real thumbnails at the front footprint, deepest first
                    for (l in layers downTo 1) {
                        if (l >= ordered.size) continue
                        val shift = spread * l
                        val side =
                            (maxOf(dim.first.value, dim.second.value) * density.density * 1.2f)
                                .toInt()
                                .coerceAtLeast(96)
                        val back = ordered[l]
                        val bmp = remember(back, side) { Images.big(back, side) }
                        Box(
                            Modifier.offset(x = shift, y = shift)
                                .size(dim.first, dim.second)
                                .clip(RoundedCornerShape(corner))
                                .background(AccentBlueSoft),
                        ) {
                            if (bmp != null) {
                                Image(
                                    bitmap = bmp,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                    }
                    PicCard(front, dim.first, dim.second, corner, long) {
                        onOpen?.invoke(images, lead)
                    }
                    // Count badge sits on the front picture so the capsule stays free below the deck
                    Box(
                        Modifier.align(Alignment.BottomEnd)
                            .padding((spread * layers) + 6.dp)
                            .clip(RoundedCornerShape(50))
                            .background(ScrimBlack.copy(alpha = 0.55f))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    ) {
                        Text(
                            stringResource(R.string.th_count, images.size),
                            fontSize = 10.sp,
                            color = OnAccent,
                        )
                    }
                }
            }
        }

        // Expand capsule sits under the deck, clear of the front picture and its badge
        Box(Modifier.padding(top = 6.dp)) {
            Row(
                Modifier.clip(RoundedCornerShape(50))
                    .background(AccentBlueSoft)
                    .tap { open = !open }
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(if (open) R.string.cs_collapse else R.string.cs_expand),
                    fontSize = 11.sp,
                    color = AccentBlue,
                )
            }
        }
    }
}