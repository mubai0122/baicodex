/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-30
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * RefineFrame, the image generation frame ported from the React Bits component.
 *
 * The frame reserves the box of the finished picture while the job runs, walks its reveal amount
 * towards the stage target and lays a drifting mist over the bitmap until the develop finishes.
 * The reference drives a WebGL shader, Android draws the same mist out of radial blobs on the
 * frame clock, and every value is read inside the draw pass so no frame recomposes the box.
 */

package b.ai.ui.widget.view.fx

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.R
import b.ai.ui.HiRefresh
import b.ai.ui.theme.TextPrimary
import kotlin.math.max
import kotlin.math.roundToInt
import b.ai.ui.widget.base.IcTick
import b.ai.ui.widget.base.tap

// Corner of the frame, the reference keeps a soft sixteen on its three hundred wide card
internal val RefineRadius = 16.dp

// Height of the status chip and of the retry pill of the reference stylesheet
internal val RefineChipHeight = 30.dp

internal val RefineRetryHeight = 32.dp

// Corner of the status chip and the retry pill of the reference stylesheet
internal const val RefineChipRadius = 10

// The reference blur is tuned to a three hundred wide box, the frame scales it with the same share
internal const val RefineBlurShare = 0.5f

// Clock of the reveal, amount, mist time and the chip timer all live on the frame clock
@Stable
private class RefineState {

    var amount by mutableFloatStateOf(0f)

    var time by mutableFloatStateOf(0f)

    var showing by mutableLongStateOf(0L)

    // One frame of the reference loop, the step is clamped so a stalled frame never jumps
    fun advance(dtMs: Long, status: String, stageMs: Int) {
        val dt = dtMs.coerceIn(0L, RefineMaxStepMs.toLong())
        if (dt <= 0L) return
        time += dt / 1000f
        amount = refineAmount(amount, status, dt, stageMs)
        if (status == RefineComplete && amount >= 1f) showing += dt
    }

    // Park the reveal so a queued job starts from a clean mist
    fun reset() {
        amount = 0f
        time = 0f
        showing = 0L
    }
}

// Image generation frame: a reserved aspect box, a misted develop and a small status chip
@Composable
internal fun RefineFrame(
    status: String,
    modifier: Modifier = Modifier,
    picture: ImageBitmap? = null,
    aspect: Float = 4f / 3f,
    radius: Dp = RefineRadius,
    face: Color = TextPrimary,
    background: Color = TextPrimary.copy(alpha = 0.06f),
    stageDurationMs: Int = RefineStageMs,
    sweep: Boolean = true,
    showStatus: Boolean = true,
    hideAfterMs: Int = 1200,
    onRetry: (() -> Unit)? = null,
) {
    val state = remember { RefineState() }
    val shape = RoundedCornerShape(radius)
    val stage = remember(status) { refineStage(status) }
    val developing = refineDeveloping(status, state.amount, picture != null)
    val display = refineDisplayStatus(status, developing)
    // A live stage or a picture that still develops keeps the loop on the frame clock
    val ticking = refineActive(display) || (picture != null && state.amount < 1f)

    // A queued job restarts the reveal from a clean mist, like the reference does
    LaunchedEffect(status) {
        if (status == RefineQueued) state.reset() else if (status != RefineComplete) state.showing = 0L
    }

    LaunchedEffect(ticking, status, stageDurationMs) {
        if (!ticking) return@LaunchedEffect
        val tag = HiRefresh.tag("refine")
        HiRefresh.hold(tag, true)
        try {
            var last = 0L
            while (true) {
                withFrameNanos { now ->
                    val dt = if (last == 0L) 0L else (now - last) / 1_000_000L
                    last = now
                    state.advance(dt, status, stageDurationMs)
                }
            }
        } finally {
            HiRefresh.hold(tag, false)
        }
    }

    // The stage look eases after the reveal with the shared ease out curve of the reference,
    // a developing frame reads as a fully focused picture and hands the stages over to the mist
    val eased by
        animateFloatAsState(
            targetValue = if (developing) 1f else 0f,
            animationSpec = tween(stageDurationMs, easing = LatticeEaseOut),
            label = "refineMedia",
        )
    val blurDp = (stage.blur * RefineBlurShare * (1f - eased)).dp
    val sat = 1f - (1f - stage.sat) * (1f - eased)
    val zoom = 1f + (stage.scale - 1f) * (1f - eased)
    val mediaAlpha = 1f - (1f - stage.opacity) * (1f - eased)

    Box(modifier.fillMaxWidth().aspectRatio(max(0.01f, aspect)).clip(shape).background(background)) {
        if (picture != null) {
            Image(
                bitmap = picture,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                colorFilter = ColorFilter.colorMatrix(refineSaturation(sat)),
                modifier =
                    Modifier.fillMaxSize()
                        .graphicsLayer {
                            alpha = mediaAlpha
                            scaleX = zoom
                            scaleY = zoom
                            transformOrigin = TransformOrigin.Center
                        }
                        .then(if (blurDp.value > 0.05f) Modifier.blur(blurDp) else Modifier),
            )
        }
        // Mist keeps covering the picture until the reveal closes, read only inside the draw pass
        if (picture != null && state.amount < 1f) {
            val progress = state.amount
            val time = state.time
            Canvas(Modifier.fillMaxSize()) {
                // The sweep branch of the reference rides on the shader wave, the centre point is
                // enough here because the blobs already drift across the whole box
                val wave = refineWave(0.5f, 0.5f, 0.5f, 0.5f, time, 0.5f, 0f)
                val remaining = refineRemaining(progress, sweep, wave)
                if (remaining <= 0f) return@Canvas
                for (i in 0 until RefineMistBlobs) {
                    val alpha = refineBlobAlpha(i, remaining)
                    if (alpha <= 0.001f) continue
                    val (bx, by) = refineBlob(i, time)
                    val dot = refineBlobSize(i) * max(size.width, size.height)
                    val center = Offset(bx * size.width, by * size.height)
                    drawCircle(
                        brush =
                            Brush.radialGradient(
                                listOf(
                                    background.copy(alpha = alpha),
                                    background.copy(alpha = 0f),
                                ),
                                center = center,
                                radius = dot,
                            ),
                        radius = dot,
                        center = center,
                    )
                }
            }
        }
        // A hairline keeps the reserved box readable while a job has no picture yet
        Box(Modifier.fillMaxSize().border(1.dp, face.copy(alpha = 0.06f), shape))
        if (showStatus) RefineChip(display, state.showing, hideAfterMs, background, face)
        if (status == RefineError && onRetry != null) RefineRetry(face, onRetry)
    }
}

// Status chip of the frame, it fades away a while after the job finished
@Composable
private fun BoxScope.RefineChip(
    display: String,
    showingMs: Long,
    hideAfterMs: Int,
    background: Color,
    face: Color,
) {
    val alpha = refineChipAlpha(display, showingMs, hideAfterMs)
    if (alpha <= 0f) return
    Row(
        Modifier.align(Alignment.BottomStart)
            .padding(start = 10.dp, bottom = 10.dp)
            .height(RefineChipHeight)
            .clip(RoundedCornerShape(RefineChipRadius.dp))
            .background(background.copy(alpha = 0.84f * alpha))
            .padding(start = 8.dp, end = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RefineMark(display, face)
        Spacer(Modifier.size(6.dp))
        Text(
            refineLabel(display),
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = face.copy(alpha = alpha),
            maxLines = 1,
        )
    }
}

// Retry pill of the failed stage, it sits in the middle of the reserved box
@Composable
private fun BoxScope.RefineRetry(face: Color, onRetry: () -> Unit) {
    Row(
        Modifier.align(Alignment.Center)
            .height(RefineRetryHeight)
            .clip(RoundedCornerShape(RefineChipRadius.dp))
            .background(face.copy(alpha = 0.14f))
            .tap { onRetry() }
            .padding(start = 12.dp, end = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RefineMark(RefineError, face)
        Spacer(Modifier.size(6.dp))
        Text(
            stringResource(R.string.rf_retry),
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = face,
        )
    }
}

// Stage text of the chip, the reference labels Queued, Generating, Refining, Ready and Failed
@Composable
private fun refineLabel(status: String): String =
    when (status) {
        RefineQueued -> stringResource(R.string.rf_queued)
        RefineRefining -> stringResource(R.string.rf_refining)
        RefineComplete -> stringResource(R.string.rf_complete)
        RefineError -> stringResource(R.string.rf_error)
        else -> stringResource(R.string.rf_generating)
    }

// Mark of the chip, the tick of the reference once ready and a turning arc while working
@Composable
private fun RefineMark(status: String, face: Color) {
    if (status == RefineComplete) {
        IcTick(face, side = 15.dp, stroke = 2.5.dp)
        return
    }
    RefineSpinner(face)
}

// Spinner of the live stages, one arc turning at the reference speed of one point one seconds
@Composable
private fun RefineSpinner(face: Color) {
    val spin = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        while (true) {
            spin.snapTo(0f)
            spin.animateTo(1f, tween(1100, easing = LinearEasing))
        }
    }
    Canvas(Modifier.size(15.dp)) {
        val stroke = Stroke(width = 2.2.dp.toPx())
        drawArc(
            color = face.copy(alpha = 0.26f),
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            style = stroke,
        )
        drawArc(
            color = face,
            startAngle = spin.value * 360f,
            sweepAngle = 120f,
            useCenter = false,
            style = stroke,
        )
    }
}

// Saturation matrix of one stage, zero is grey and one leaves the picture untouched
internal fun refineSaturation(sat: Float): ColorMatrix {
    val s = sat.coerceIn(0f, 1f)
    val lr = 0.2126f
    val lg = 0.7152f
    val lb = 0.0722f
    return ColorMatrix(
        floatArrayOf(
            lr + (1f - lr) * s,
            lg - lg * s,
            lb - lb * s,
            0f,
            0f,
            lr - lr * s,
            lg + (1f - lg) * s,
            lb - lb * s,
            0f,
            0f,
            lr - lr * s,
            lg - lg * s,
            lb + (1f - lb) * s,
            0f,
            0f,
            0f,
            0f,
            0f,
            1f,
            0f,
        ),
    )
}

// Height of the reserved box for a given width and reference aspect, never under one pixel
internal fun refineBoxHeight(width: Float, aspect: Float): Int =
    (width / max(0.01f, aspect)).roundToInt().coerceAtLeast(1)