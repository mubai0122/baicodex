/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-28
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Shatter and reassemble text effect.
 *
 * Ported from the reference page: every glyph starts scattered around its own slot with a
 * random offset, rotation and scale plus a small blur, then flies back into place. The whole
 * timeline lives in one clock state that is read inside the graphics layer block only, so the
 * animation runs in the draw phase and never recomposes the glyph row on each frame.
 */

package b.ai.ui.widget.view.fx

import android.os.Build
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import kotlin.random.Random

// One glyph and its random start pose, mirroring the reference keyframes
internal data class ShatterPiece(
    val ch: Char,
    val tx: Float,
    val ty: Float,
    val rot: Float,
    val scale: Float,
    val delayMs: Int,
)

// Resolved pose of a glyph at one normalized progress point
internal data class ShatterPose(
    val alpha: Float,
    val tx: Float,
    val ty: Float,
    val rot: Float,
    val scale: Float,
    val blur: Float,
)

internal const val ShatterDurationMs = 1100

internal const val ShatterMaxDelayMs = 300

// The reference reaches full opacity at 70 percent of the slide while the blur is already gone
internal const val ShatterFadeCut = 0.7f

// Reference easing: cubic-bezier(0.23, 1, 0.32, 1)
internal val ShatterEase: Easing = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)

// Burst offsets and per glyph delay, kept pure so the spread stays pinned by a test
internal fun shatterPieces(
    text: String,
    rnd: Random,
    spreadX: Float = 120f,
    spreadY: Float = 100f,
): List<ShatterPiece> =
    text.map { ch ->
        ShatterPiece(
            ch = ch,
            tx = (rnd.nextFloat() * 2f - 1f) * spreadX,
            ty = (rnd.nextFloat() * 2f - 1f) * spreadY,
            rot = (rnd.nextFloat() * 2f - 1f) * 25f,
            scale = 0.4f + rnd.nextFloat() * 1.2f,
            delayMs = (rnd.nextFloat() * ShatterMaxDelayMs).toInt(),
        )
    }

// Progress of one glyph: zero until its own delay passes, one once it has landed
internal fun shatterProgress(
    elapsedMs: Long,
    piece: ShatterPiece,
    durationMs: Int = ShatterDurationMs,
): Float = ((elapsedMs - piece.delayMs).toFloat() / durationMs).coerceIn(0f, 1f)

// Pose of one glyph at progress p, split into the transform leg and the fade leg
internal fun shatterPose(p: Float, piece: ShatterPiece, blurStart: Float): ShatterPose {
    val t = ShatterEase.transform(p.coerceIn(0f, 1f))
    val fade = ShatterEase.transform((p / ShatterFadeCut).coerceAtMost(1f))
    val alpha =
        if (p <= ShatterFadeCut) 0.9f * fade
        else 0.9f + 0.1f * ((p - ShatterFadeCut) / (1f - ShatterFadeCut))
    return ShatterPose(
        alpha = alpha.coerceIn(0f, 1f),
        tx = piece.tx * (1f - t),
        ty = piece.ty * (1f - t),
        rot = piece.rot * (1f - t),
        scale = piece.scale + (1f - piece.scale) * t,
        blur = blurStart * (1f - fade),
    )
}

/**
 * Renders [text] glyph by glyph and plays the shatter and reassemble slide once per [replayKey].
 *
 * A new [replayKey] also regenerates the random poses, so a replay never repeats the previous run.
 */
@Composable
internal fun ShatterText(
    text: String,
    fontSize: TextUnit,
    color: Color,
    modifier: Modifier = Modifier,
    fontWeight: FontWeight? = null,
    startDelayMs: Int = 0,
    replayKey: Any? = null,
    blurStart: Float = 6f,
) {
    val seed = replayKey.hashCode() * 31 + text.hashCode()
    val pieces = remember(text, replayKey) { shatterPieces(text, Random(seed)) }
    var elapsed by remember(replayKey) { mutableLongStateOf(0L) }

    // One clock for the whole row, it stops as soon as the last glyph has landed
    LaunchedEffect(text, replayKey) {
        val startedAt = withFrameNanos { it }
        elapsed = 0L
        while (true) {
            val now = withFrameNanos { it }
            val ms = (now - startedAt) / 1_000_000L - startDelayMs
            elapsed = ms.coerceAtLeast(0L)
            if (ms >= ShatterDurationMs + ShatterMaxDelayMs) break
        }
    }

    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        pieces.forEach { piece ->
            Box {
                Text(
                    piece.ch.toString(),
                    fontSize = fontSize,
                    color = color,
                    fontWeight = fontWeight,
                    modifier = Modifier.graphicsLayer {
                        val pose = shatterPose(shatterProgress(elapsed, piece), piece, blurStart)
                        alpha = pose.alpha
                        translationX = pose.tx
                        translationY = pose.ty
                        rotationZ = pose.rot
                        scaleX = pose.scale
                        scaleY = pose.scale
                        // Blur needs a runtime render effect, so it only exists from Android 12 up
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            renderEffect =
                                if (pose.blur > 0.05f)
                                    BlurEffect(pose.blur * density, pose.blur * density, TileMode.Decal)
                                else null
                        }
                    },
                )
            }
        }
    }
}