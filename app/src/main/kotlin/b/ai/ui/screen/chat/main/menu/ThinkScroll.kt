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
 * Eased motion of the thinking area, shared by the collapsed preview and the expanded body.
 *
 * The thought of a live answer grows on every frame, so the area that shows it rolls upward
 * instead of jumping. The curve is the same bezier the lattice loader uses for its tiles, the
 * spec below carries the single window the think area needs, and the predicates decide whether
 * a block is still parked on its tail.
 */

package b.ai.ui.screen.chat.main.menu

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import b.ai.ui.HiRefresh
import b.ai.ui.glass.fx.glassScrollState

// Reference ease out curve of the lattice loader, shared so both areas roll alike
internal val ThinkScrollEase: Easing = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)

// Window of the eased body scroll and of the collapsed preview drift
internal const val ThinkPreviewMs = 260

// Distance from the tail in dp under which an expanded block counts as parked on its tail
internal const val ThinkPinSlackDp = 6f

// Distance in dp a fresh preview line rises while it settles into its place
internal const val ThinkPreviewRiseDp = 7f

// Share of the rise distance one new chunk of thought adds to the preview drift
internal const val ThinkPreviewStep = 0.25f

// Motion spec of every eased scroll of the thinking area
internal fun thinkScrollSpec(ms: Int = ThinkPreviewMs): TweenSpec<Float> =
    tween(durationMillis = ms, easing = ThinkScrollEase)

// True while an expanded body still sits on the tail of its thought, slack absorbs rounding
internal fun thinkPinnedToTail(value: Int, max: Int, slackPx: Int): Boolean =
    max - value <= slackPx

// Only an expanded and parked block follows the tail, a scrolled away one keeps its position
internal fun thinkShouldFollow(open: Boolean, pinned: Boolean): Boolean = open && pinned

// The preview drift accumulates a step per chunk and never leaves the unit interval
internal fun thinkPreviewSnap(current: Float, step: Float = ThinkPreviewStep): Float =
    (current + step).coerceIn(0f, 1f)

// Pixel offset of a preview line, the argument is the drift left by the last animation
internal fun thinkPreviewOffset(drift: Float, risePx: Float): Float =
    risePx * drift.coerceIn(0f, 1f)

// Scroll state of an expanded think body, the tail is chased with the eased spec so the text
// rolls upward instead of jumping under a finger that is not touching it
@Composable
internal fun rememberThinkScroll(text: String, open: Boolean): ScrollState {
    val state = glassScrollState()
    val slack = with(LocalDensity.current) { (ThinkPinSlackDp * density).toInt() }
    // One hold per body instance, so a body going away can never release another one
    val tag = remember { HiRefresh.tag("think-scroll") }

    LaunchedEffect(text.length, open) {
        val pinned = thinkPinnedToTail(state.value, state.maxValue, slack)
        if (!thinkShouldFollow(open, pinned)) return@LaunchedEffect
        val left = state.maxValue - state.value
        if (left <= 0) return@LaunchedEffect
        HiRefresh.hold(tag, true)
        try {
            state.animateScrollBy(left.toFloat(), thinkScrollSpec())
        } finally {
            HiRefresh.hold(tag, false)
        }
    }
    DisposableEffect(tag) { onDispose { HiRefresh.hold(tag, false) } }
    return state
}