/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-22
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.input

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.R
import b.ai.core.cfg.app.Cfg
import b.ai.ui.gesture.HorizontalDragGate
import b.ai.ui.theme.ChargeAuroraEnd
import b.ai.ui.theme.ChargeAuroraInk
import b.ai.ui.theme.ChargeAuroraMid
import b.ai.ui.theme.ChargeAuroraStart
import b.ai.ui.theme.ChargeEnd
import b.ai.ui.theme.ChargeInk
import b.ai.ui.theme.ChargeMid
import b.ai.ui.theme.ChargeStart
import b.ai.ui.theme.ChargeSunsetEnd
import b.ai.ui.theme.ChargeSunsetInk
import b.ai.ui.theme.ChargeSunsetMid
import b.ai.ui.theme.ChargeSunsetStart
import b.ai.ui.theme.OnAccent
import b.ai.ui.theme.ScrimBlack
import b.ai.ui.theme.SurfaceMuted
import b.ai.ui.theme.TextSecondary
import b.ai.ui.widget.base.tap
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val EnergyStart = 1f / 3f
private const val EnergyEnd = 2f / 3f
internal const val ChargeStarCount = 22
private const val GoldenRatio = 0.6180339887f
private const val StarMinBrightness = 0.5f
private const val StarSweepSeconds = 1.2f
internal const val ChargeMotionFast = "fast"
internal const val ChargeMotionSmooth = "smooth"
internal const val ChargeMotionQuick = "quick"
internal const val ChargeMotionFull = "full"
internal const val ChargeTicksHighlight = "highlight"
internal const val ChargeTicksDim = "dim"
internal const val ChargeTicksHidden = "hidden"
internal const val ChargeTapSmooth = "smooth"
internal const val ChargeTapInstant = "instant"

internal data class ChargePalette(val start: Color, val mid: Color, val end: Color, val ink: Color)

internal val DefaultChargePalette = ChargePalette(ChargeStart, ChargeMid, ChargeEnd, ChargeInk)

// The 2x usage tier pushes the star sweep at twice the speed and deepens the star ink
internal const val FastChargeBoost = 2f

internal fun chargeClockBoost(fast: Boolean): Float = if (fast) FastChargeBoost else 1f

internal fun chargeStarColor(fast: Boolean, palette: ChargePalette): Color =
    if (fast) lerp(palette.ink, ScrimBlack, 0.35f) else OnAccent

// The fast bolt stays gray while off and borrows the charge palette hues while on
internal fun fastBoltGradient(on: Boolean, palette: ChargePalette): List<Color> =
    if (on) listOf(palette.start, palette.mid, palette.ink)
    else listOf(TextSecondary, TextSecondary, TextSecondary)

// Soft capsule behind the active bolt so the on state reads at a glance
internal fun fastBoltPill(on: Boolean, palette: ChargePalette): Color =
    if (on) palette.ink.copy(alpha = 0.16f) else Color.Transparent

// The short usage hint shown after a tap uses the same themed ink as the bolt
internal fun fastBoltHintColor(on: Boolean, palette: ChargePalette): Color =
    if (on) palette.ink else TextSecondary

internal const val FastBoltFlashMs = 900L

// Bolt silhouette of the inline fast toggle, drawn into the given box
internal fun fastBoltPath(w: Float, h: Float): Path =
    Path().apply {
        moveTo(w * 0.58f, 0f)
        lineTo(w * 0.10f, h * 0.58f)
        lineTo(w * 0.44f, h * 0.58f)
        lineTo(w * 0.34f, h)
        lineTo(w * 0.90f, h * 0.40f)
        lineTo(w * 0.56f, h * 0.40f)
        close()
    }

internal fun chargePaletteOf(name: String): ChargePalette =
    when (name) {
        "aurora" ->
            ChargePalette(ChargeAuroraStart, ChargeAuroraMid, ChargeAuroraEnd, ChargeAuroraInk)
        "sunset" ->
            ChargePalette(ChargeSunsetStart, ChargeSunsetMid, ChargeSunsetEnd, ChargeSunsetInk)
        else -> DefaultChargePalette
    }

internal enum class ChargeShape {
    Dot,
    Diamond,
    Spark,
}

internal fun chargeShapeOf(name: String): ChargeShape =
    when (name) {
        "diamond" -> ChargeShape.Diamond
        "spark" -> ChargeShape.Spark
        else -> ChargeShape.Dot
    }

internal fun chargeEnergy(pct: Float): Float =
    ((pct.coerceIn(0f, 1f) - EnergyStart) / (1f - EnergyStart)).coerceIn(0f, 1f)

internal fun chargeSpeed(pct: Float): Float = (3f * pct.coerceIn(0f, 1f) - 1f).coerceIn(0.55f, 2f)

internal fun chargeStarVisible(pct: Float, total: Int = ChargeStarCount): Int =
    (chargeEnergy(pct) * total).roundToInt().coerceIn(0, total)

internal fun chargeStarHash01(index: Int, salt: Int): Float {
    val value = ((index + 1).toLong() * salt.toLong() * 2654435761L) and 0xFFFFFFFFL
    return ((value shr 8) % 1000L) / 1000f
}

internal fun chargeStarBrightness(index: Int): Float =
    StarMinBrightness + (1f - StarMinBrightness) * chargeStarHash01(index, 61)

internal fun chargeColorAt(pct: Float, palette: ChargePalette = DefaultChargePalette): Color {
    val t = pct.coerceIn(0f, 1f)
    return when {
        t <= EnergyStart -> palette.start
        t <= EnergyEnd ->
            lerp(palette.start, palette.mid, (t - EnergyStart) / (EnergyEnd - EnergyStart))
        else -> lerp(palette.mid, palette.end, (t - EnergyEnd) / (1f - EnergyEnd))
    }
}

internal fun chargeInkAt(pct: Float, palette: ChargePalette = DefaultChargePalette): Color =
    lerp(palette.start, palette.ink, chargeEnergy(pct))

internal fun chargeKnobLeft(pct: Float, width: Float, knobPx: Float): Float =
    ((width - knobPx).coerceAtLeast(0f) * pct.coerceIn(0f, 1f))

// The top tier turns violet: label and knob borrow the palette ink on the last step
internal fun chargeTopInk(atTop: Boolean, fallback: Color, palette: ChargePalette): Color =
    if (atTop) palette.ink else fallback

// Knob fill switches to the violet ink on the top tier so the last step stands apart
internal fun chargeKnobFill(atTop: Boolean, palette: ChargePalette): Color =
    if (atTop) palette.ink else OnAccent

// The top step is reached when the rounded index hits the last level of the ladder
internal fun chargeAtTop(pct: Float, count: Int): Boolean {
    val c = count.coerceAtLeast(2)
    return (pct.coerceIn(0f, 1f) * (c - 1)).roundToInt() >= c - 1
}

internal fun chargeStarPhase(index: Int): Float = ((index + 1) * GoldenRatio) % 1f

internal fun chargeSnapRatio(pct: Float, count: Int, motion: String): Float {
    val c = count.coerceAtLeast(2)
    val t = pct.coerceIn(0f, 1f)
    if (motion != ChargeMotionFast && motion != ChargeMotionSmooth) return t
    return (t * (c - 1)).roundToInt() / (c - 1).toFloat()
}

internal fun chargeTapRatio(pct: Float, count: Int): Float {
    val c = count.coerceAtLeast(2)
    return (pct.coerceIn(0f, 1f) * (c - 1)).roundToInt() / (c - 1).toFloat()
}

internal data class ChargeTapMove(val from: Float, val to: Float, val index: Int)

internal fun chargeTapMove(current: Float, pct: Float, count: Int): ChargeTapMove {
    val c = count.coerceAtLeast(2)
    val to = chargeTapRatio(pct, c)
    return ChargeTapMove(
        current.coerceIn(0f, 1f),
        to,
        (to * (c - 1)).roundToInt().coerceIn(0, c - 1),
    )
}

@Composable
internal fun CodexChargeSlider(
    levels: List<String>,
    index: Int,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    fastOn: Boolean = false,
    onFastToggle: (() -> Unit)? = null,
    onIndex: (Int) -> Unit,
) {
    val count = levels.size.coerceAtLeast(2)
    val span = (count - 1).toFloat()
    fun ratioOf(i: Int): Float = i.coerceIn(0, count - 1) / span
    val scope = rememberCoroutineScope()
    val dragTag = remember { Any() }
    val settle = remember(count) { Animatable(ratioOf(index)) }
    var rawDrag by remember(count) { mutableFloatStateOf(ratioOf(index)) }
    var dragging by remember { mutableStateOf(false) }
    var settling by remember { mutableStateOf(false) }
    val motion = Cfg.chargeMotion
    val smoothRatio by
        animateFloatAsState(
            targetValue = chargeSnapRatio(rawDrag, count, ChargeMotionSmooth),
            animationSpec = spring(dampingRatio = 1f, stiffness = Spring.StiffnessMediumLow),
            label = "charge-smooth",
        )
    val liveDrag =
        when (motion) {
            ChargeMotionFast -> chargeSnapRatio(rawDrag, count, motion)
            ChargeMotionSmooth -> smoothRatio
            else -> rawDrag
        }
    val ratio = if (dragging) liveDrag else settle.value
    val knobDp = 24.dp
    val knobPx = with(LocalDensity.current) { knobDp.toPx() }
    var barPx by remember { mutableIntStateOf(0) }
    LaunchedEffect(index, count) {
        if (!dragging && !settling) settle.animateTo(ratioOf(index), ChargeSpring)
    }

    var clock by remember { mutableFloatStateOf(0f) }
    val liveRatio = rememberUpdatedState(ratio)
    val liveFast = rememberUpdatedState(fastOn)
    LaunchedEffect(Unit) {
        // Extreme performance mode parks the star sweep, the frame loop would otherwise keep
        // the slider repainting every frame for a purely decorative clock
        if (Cfg.seNewPerf) return@LaunchedEffect
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                if (last != 0L) {
                    val dt = (now - last) / 1_000_000_000f
                    // The 2x tier sweeps the stars faster, the live flag keeps the old frames smooth
                    clock += dt * chargeSpeed(liveRatio.value) * chargeClockBoost(liveFast.value) /
                        StarSweepSeconds
                }
                last = now
            }
        }
    }

    val palette = chargePaletteOf(Cfg.chargePalette)
    val ticks = Cfg.chargeTicks
    val shape = chargeShapeOf(Cfg.chargeShape)
    val burstOn = Cfg.chargeBurst
    val energy = chargeEnergy(ratio)
    val atTop = chargeAtTop(ratio, count)
    val burst = remember { Animatable(0f) }
    LaunchedEffect(atTop, burstOn) {
        if (atTop && burstOn) {
            burst.snapTo(0f)
            burst.animateTo(1f, tween(520))
        } else if (!burstOn) {
            burst.snapTo(1f)
        }
    }

    val tapSpring = spring<Float>(dampingRatio = 1f, stiffness = Spring.StiffnessMediumLow)

    fun settleTo(target: Float? = null) {
        val m = Cfg.chargeMotion
        val from =
            if (!dragging) settle.value
            else
                when (m) {
                    ChargeMotionFast,
                    ChargeMotionSmooth -> chargeSnapRatio(rawDrag, count, m)
                    else -> rawDrag
                }
        val aim = target ?: from
        val v = (aim * span).roundToInt().coerceIn(0, count - 1)
        if (v != index) onIndex(v)
        val spec =
            when {
                target != null -> tapSpring
                m == ChargeMotionQuick ->
                    spring<Float>(dampingRatio = 1f, stiffness = Spring.StiffnessMedium)
                else -> ChargeSpring
            }
        settling = true
        dragging = false
        scope.launch {
            settle.snapTo(from)
            settle.animateTo(ratioOf(v), spec)
            settling = false
        }
    }

    Column(modifier.fillMaxWidth().alpha(if (enabled) 1f else 0.35f)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.ip_strength), fontSize = 10.sp, color = TextSecondary)
            Spacer(Modifier.weight(1f))
            // The bolt lives inline with the effort label, the way the Codex composer nests it in the picker
            if (onFastToggle != null) {
                FastInlineBolt(on = fastOn, enabled = enabled, palette = palette, onClick = onFastToggle)
                Spacer(Modifier.width(6.dp))
            }
            Text(
                levels[(ratio * span).roundToInt().coerceIn(0, count - 1)].uppercase(),
                fontSize = 10.sp,
                color = chargeTopInk(atTop, chargeInkAt(ratio, palette), palette),
                fontWeight = FontWeight.Bold,
            )
        }
        Spacer(Modifier.height(4.dp))
        Box(
            Modifier.fillMaxWidth()
                .height(knobDp)
                .onSizeChanged { barPx = it.width }
                .pointerInput(enabled, count) {
                    if (!enabled) return@pointerInput
                    try {
                        detectHorizontalDragGestures(
                            onDragStart = { off ->
                                HorizontalDragGate.claim(dragTag)
                                rawDrag = (off.x / size.width.toFloat()).coerceIn(0f, 1f)
                                dragging = true
                            },
                            onDragEnd = {
                                HorizontalDragGate.release(dragTag)
                                settleTo()
                            },
                            onDragCancel = {
                                HorizontalDragGate.release(dragTag)
                                settleTo()
                            },
                        ) { change, _ ->
                            change.consume()
                            rawDrag = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                        }
                    } finally {
                        HorizontalDragGate.release(dragTag)
                    }
                }
                .pointerInput(enabled, count) {
                    if (!enabled) return@pointerInput
                    detectTapGestures { off ->
                        val r = chargeTapRatio(off.x / size.width.toFloat(), count)
                        val v = (r * span).roundToInt().coerceIn(0, count - 1)
                        if (Cfg.chargeTap == ChargeTapInstant) {
                            scope.launch {
                                dragging = true
                                settling = true
                                settle.snapTo(r)
                                if (v != index) onIndex(v)
                                dragging = false
                                settling = false
                            }
                        } else {
                            dragging = false
                            settleTo(
                                chargeTapMove(settle.value, off.x / size.width.toFloat(), count).to,
                            )
                        }
                    }
                },
        ) {
            Box(Modifier.matchParentSize().background(SurfaceMuted, CircleShape))
            Canvas(Modifier.matchParentSize()) {
                drawCodexCharge(
                    pct = ratio,
                    span = span,
                    count = count,
                    energy = energy,
                    clock = clock,
                    knobPx = knobPx,
                    burst = burst.value,
                    atTop = atTop,
                    palette = palette,
                    ticks = ticks,
                    shape = shape,
                    burstOn = burstOn,
                    meteorOn = Cfg.chargeMeteor,
                    depthOn = Cfg.chargeDepth,
                    twinkleOn = Cfg.chargeTwinkle,
                    fast = fastOn,
                )
            }
            Box(
                Modifier.align(Alignment.CenterStart)
                    .offset {
                        IntOffset(chargeKnobLeft(ratio, barPx.toFloat(), knobPx).roundToInt(), 0)
                    }
                    .size(knobDp)
                    .background(chargeKnobFill(atTop, palette), CircleShape)
                    .then(
                        if (atTop) Modifier.border(2.dp, palette.ink.copy(alpha = 0.45f), CircleShape)
                        else Modifier
                    ),
            )
        }
    }
}

// Inline bolt that mirrors the Codex composer toggle: gray when off, themed gradient when on
@Composable
private fun FastInlineBolt(
    on: Boolean,
    enabled: Boolean,
    palette: ChargePalette,
    onClick: () -> Unit,
) {
    var flash by remember { mutableStateOf(false) }
    LaunchedEffect(flash) {
        if (flash) {
            delay(FastBoltFlashMs)
            flash = false
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        // Reserved slot so the usage hint never shifts the effort label
        Text(
            "×2",
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            color = fastBoltHintColor(on, palette),
            modifier = Modifier.width(16.dp).alpha(if (flash) 1f else 0f),
        )
        Box(
            Modifier.size(22.dp)
                .alpha(if (enabled) 1f else 0.4f)
                .background(fastBoltPill(on, palette), RoundedCornerShape(7.dp))
                .tap(enabled = enabled) {
                    flash = true
                    onClick()
                },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.size(width = 11.dp, height = 15.dp)) {
                val path = fastBoltPath(size.width, size.height)
                val colors = fastBoltGradient(on, palette)
                // A live gradient brush is what separates the active tier from the plain gray bolt
                if (on) drawPath(path, Brush.linearGradient(colors)) else drawPath(path, colors.last())
            }
        }
    }
}

private fun DrawScope.drawCodexCharge(
    pct: Float,
    span: Float,
    count: Int,
    energy: Float,
    clock: Float,
    knobPx: Float,
    burst: Float,
    atTop: Boolean,
    palette: ChargePalette,
    ticks: String,
    shape: ChargeShape,
    burstOn: Boolean,
    meteorOn: Boolean,
    depthOn: Boolean,
    twinkleOn: Boolean,
    fast: Boolean = false,
) {
    val h = size.height
    val w = size.width
    val r = h / 2f
    val p = pct.coerceIn(0f, 1f)
    val knobLeft = chargeKnobLeft(p, w, knobPx)
    val fillW = (knobLeft + knobPx / 2f).coerceIn(r, w)

    if (energy > 0f) {
        for (i in 1..3) {
            val grow = 2.dp.toPx() * i
            drawRoundRect(
                color = palette.ink.copy(alpha = 0.10f * energy / i),
                topLeft = Offset(-grow, -grow),
                size = Size(w + grow * 2f, h + grow * 2f),
                cornerRadius = CornerRadius(r + grow, r + grow),
            )
        }
    }

    if (fillW > 0f) {
        val pill =
            Path().apply {
                addRoundRect(RoundRect(Rect(0f, 0f, w, h), CornerRadius(r, r)))
            }
        clipPath(pill) {
            drawRect(
                brush =
                    Brush.horizontalGradient(
                        colors = listOf(palette.start, chargeColorAt(p, palette)),
                        startX = 0f,
                        endX = fillW,
                    ),
                topLeft = Offset.Zero,
                size = Size(fillW, h),
            )
        }
    }

    if (ticks != ChargeTicksHidden) {
        val reachedFloor = (p * span).roundToInt()
        for (i in 0 until count) {
            val x = chargeKnobLeft(i / span, w, knobPx) + knobPx / 2f
            val lit = i <= reachedFloor
            val c =
                if (ticks == ChargeTicksHighlight && lit) OnAccent else OnAccent.copy(alpha = 0.35f)
            drawCircle(color = c, radius = 1.5.dp.toPx(), center = Offset(x, r))
        }
    }

    if (depthOn) {
        val visible = chargeStarVisible(p)
        for (i in 0 until visible) {
            val frac = ((clock * 0.55f + chargeStarPhase(i) * 1.37f) % 1f + 1f) % 1f
            val x = fillW * (1f - frac)
            val y = r * 0.6f + (h - r * 1.2f) * chargeStarHash01(i, 91)
            val edge = (frac / 0.1f).coerceAtMost(1f) * ((1f - frac) / 0.1f).coerceAtMost(1f)
            drawCircle(
                color = OnAccent.copy(alpha = 0.42f * edge),
                radius = 0.8.dp.toPx(),
                center = Offset(x.coerceIn(0f, fillW), y),
            )
        }
    }

    val visible = chargeStarVisible(p)
    // The 2x tier swaps the white star ink for a deeper tone so the sweep reads stronger
    val starInk = chargeStarColor(fast, palette)
    for (i in 0 until visible) {
        val phase = chargeStarPhase(i)
        val frac = (clock + phase) % 1f
        val x = fillW * (1f - frac)
        val yFrac = chargeStarHash01(i, 37)
        val y = r * 0.5f + (h - r) * yFrac
        var bright = chargeStarBrightness(i)
        var scale = 1f
        if (twinkleOn) {
            val tw = 0.72f + 0.28f * sin((frac * 2f + phase) * (2f * PI.toFloat()))
            bright *= tw
            scale = 0.8f + 0.4f * tw
        }
        val edge = (frac / 0.08f).coerceAtMost(1f) * ((1f - frac) / 0.08f).coerceAtMost(1f)
        drawChargeStar(
            center = Offset(x.coerceIn(0f, fillW), y),
            radius = 1.5.dp.toPx() * bright * scale * (if (fast) 1.15f else 1f),
            color = starInk.copy(alpha = (bright * (if (fast) 1.15f else 1f)).coerceIn(0f, 1f) * edge),
            shape = shape,
        )
    }

    if (meteorOn) {
        for (k in 0 until 2) {
            val mt = ((clock / 5f) + k * 0.43f) % 1f
            if (mt < 0.22f) {
                val f = mt / 0.22f
                val x = fillW * (1f - f)
                val y = r * 0.7f + (h - r * 1.4f) * chargeStarHash01(k, 113)
                val len = 7.dp.toPx()
                drawLine(
                    color = starInk.copy(alpha = (1f - f) * 0.9f),
                    start = Offset((x + len).coerceAtMost(fillW), y),
                    end = Offset(x, y),
                    strokeWidth = 1.4.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
        }
    }

    if (burstOn && atTop && burst < 1f) {
        val center = Offset(knobLeft + knobPx / 2f, r)
        val grow = knobPx * (0.5f + 1.1f * burst)
        val alpha = (1f - burst) * 0.9f
        for (i in 0 until 10) {
            val angle = i * (2f * PI.toFloat() / 10f) + chargeStarHash01(i, 17) * 0.6f
            val d = grow * (0.8f + 0.4f * chargeStarHash01(i, 23))
            drawCircle(
                color = OnAccent.copy(alpha = alpha),
                radius = 1.2.dp.toPx(),
                center = Offset(center.x + cos(angle) * d, center.y + sin(angle) * d),
            )
        }
    }

    val knobCenter = Offset(knobLeft + knobPx / 2f, r)
    drawCircle(
        color = ScrimBlack.copy(alpha = 0.22f),
        radius = knobPx / 2f,
        center = Offset(knobCenter.x, knobCenter.y + 1.2.dp.toPx()),
    )
    if (energy > 0f) {
        drawCircle(
            color = palette.ink.copy(alpha = 0.35f * energy),
            radius = knobPx / 2f + 4.dp.toPx() * energy,
            center = knobCenter,
        )
    }
}

private fun DrawScope.drawChargeStar(
    center: Offset,
    radius: Float,
    color: Color,
    shape: ChargeShape,
) {
    when (shape) {
        ChargeShape.Dot -> drawCircle(color = color, radius = radius, center = center)
        ChargeShape.Diamond -> {
            val path = Path()
            path.moveTo(center.x, center.y - radius)
            path.lineTo(center.x + radius, center.y)
            path.lineTo(center.x, center.y + radius)
            path.lineTo(center.x - radius, center.y)
            path.close()
            drawPath(path, color)
        }
        ChargeShape.Spark -> {
            val path = Path()
            val inner = radius * 0.36f
            for (i in 0 until 8) {
                val ang = i * (PI.toFloat() / 4f) - (PI.toFloat() / 2f)
                val rr = if (i % 2 == 0) radius else inner
                val x = center.x + cos(ang) * rr
                val y = center.y + sin(ang) * rr
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            drawPath(path, color)
        }
    }
}

private val ChargeSpring = spring<Float>(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium)