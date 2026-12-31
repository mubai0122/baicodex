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

package b.ai.ui.input

import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.dp
import kotlin.math.exp

// Charge each keystroke pushes into the light, the reference prompt bar adds a fixed slice per key
internal const val GlowChargePerKey = 0.38f

// How fast the charge bleeds away while typing pauses
internal const val GlowDecayRate = 3.2f

// The visible light eases after the charge instead of jumping, the reference uses the same constant
internal const val GlowEase = 12f

// Ambient clock rate of the fluted glass: slow while calm, quicker while the light is charged
internal const val GlowClockBase = 0.52f

internal const val GlowClockGain = 0.82f

// The reference shader runs its own clock three quarters slower than the frame clock
internal const val GlowTimeScale = 0.75f

internal const val GlowMaxCharge = 1f

// Below this the charge is treated as spent so a paused light settles back to calm
internal const val GlowFloor = 0.002f

// Height of the light band measured from the bottom edge of the card
internal const val GlowLightBandDp = 100f

// Longest step one frame may take, the reference clamps its requestAnimationFrame delta to 50 ms
internal const val GlowMaxStep = 0.05f


// One keystroke adds a slice of charge, capped at the maximum the light can hold
internal fun glowAfterKey(charge: Float, boost: Float = 1f): Float =
    (charge.coerceIn(0f, GlowMaxCharge) + GlowChargePerKey * boost).coerceIn(0f, GlowMaxCharge)

// Exponential bleed off, a non positive step leaves the charge untouched
internal fun glowDecay(charge: Float, dtSeconds: Float): Float {
    val c = charge.coerceIn(0f, GlowMaxCharge)
    if (dtSeconds <= 0f) return c
    val next = c * exp(-GlowDecayRate * dtSeconds)
    return if (next < GlowFloor) 0f else next
}

// The visible light follows the charge with an exponential ease, the reference uses 1 - exp(-12 dt)
internal fun glowRelax(charge: Float, energy: Float, dtSeconds: Float): Float {
    val target = charge.coerceIn(0f, GlowMaxCharge)
    val current = energy.coerceIn(0f, GlowMaxCharge)
    if (dtSeconds <= 0f) return current
    val k = 1f - exp(-GlowEase * dtSeconds)
    return (current + (target - current) * k).coerceIn(0f, GlowMaxCharge)
}

// Ambient time multiplier, the flutes drift faster the more light the card holds
internal fun glowClockScale(energy: Float): Float =
    GlowClockBase + energy.coerceIn(0f, GlowMaxCharge) * GlowClockGain

// Advances the ambient clock by one frame, a non positive step leaves it alone
internal fun glowClockStep(clock: Float, dtSeconds: Float, energy: Float): Float =
    if (dtSeconds <= 0f) clock else clock + dtSeconds * glowClockScale(energy)

// Shader time of the ambient clock, the fragment shader scales the clock down by a quarter
internal fun glowTimeOf(clock: Float): Float = clock * GlowTimeScale

// The light is an extension of the new slider style, so the parent switch owns it and turning the
// parent off turns the light off as well without touching the stored child preference
internal fun glowEnabled(newCharge: Boolean, glowPref: Boolean): Boolean = newCharge && glowPref

// The light only wakes on the top effort tier, the reference prompt bar does the same on its
// maxed slider and lets the light bleed out on the step below it
internal fun glowEffortAtMax(think: Boolean, labels: List<String>, effort: String): Boolean {
    if (!think || labels.size < 2) return false
    return labels.last().equals(effort.trim(), ignoreCase = true)
}

// Full gate of the composer light: the two switches plus either the top effort tier or the
// permanent glow. The permanent glow skips the tier check but still follows the think switch
internal fun glowArmed(
    newCharge: Boolean,
    glowPref: Boolean,
    atMax: Boolean,
    always: Boolean = false,
    think: Boolean = false,
): Boolean = glowEnabled(newCharge, glowPref) && (atMax || (always && think))

// Live charge of the composer light, driven frame by frame while the composer is on screen
@Stable
internal class ComposerGlowState {

    var charge by mutableFloatStateOf(0f)
        internal set

    var energy by mutableFloatStateOf(0f)
        internal set

    var clock by mutableFloatStateOf(0f)
        internal set

    // A keystroke pushes charge into the light
    fun bump(boost: Float = 1f) {
        charge = glowAfterKey(charge, boost)
    }

    // One frame of the reference loop: charge bleeds, the light eases after it, then time advances
    fun frame(dtSeconds: Float) {
        if (dtSeconds <= 0f) return
        // The reference clamps the requestAnimationFrame delta so a stalled frame never jumps
        val dt = dtSeconds.coerceAtMost(GlowMaxStep)
        charge = glowDecay(charge, dt)
        energy = glowRelax(charge, energy, dt)
        clock = glowClockStep(clock, dt, energy)
    }

    // Park the light so turning the switch back on starts from a cold card
    fun reset() {
        charge = 0f
        energy = 0f
        clock = 0f
    }
}

@Composable
internal fun rememberComposerGlow(enabled: Boolean): ComposerGlowState {
    val state = remember { ComposerGlowState() }
    LaunchedEffect(enabled) {
        if (!enabled) {
            state.reset()
            return@LaunchedEffect
        }
        // The reference keeps the requestAnimationFrame loop alive while the light is armed, so the
        // flutes keep drifting even when nobody is typing
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                if (last != 0L) state.frame((now - last) / 1_000_000_000f)
                last = now
            }
        }
    }
    return state
}

// Fluted glass light of the reference prompt bar, ported from its WebGL fragment shader
private const val GlowFragmentShader =
    """
uniform float2 uSize;
uniform float uTime;
uniform float uPower;
uniform float3 uAccent;

float glowGrain(float2 p) {
    return fract(52.982 * fract(dot(p, float2(0.06711, 0.00584))));
}

half4 main(float2 fragCoord) {
    float2 uv = float2(fragCoord.x / max(uSize.x, 1.0), 1.0 - fragCoord.y / max(uSize.y, 1.0));
    float t = uTime;
    float x = uv.x;
    float y = uv.y;
    float edge = pow(abs(x * 2.0 - 1.0), 3.0);
    float z = y / (0.27 + edge * 0.5 + uPower * 0.10);
    float flute = fract(uv.x * 64.0 + y * (2.9 * x - 1.45)) - 0.5;
    float lens = flute / sqrt(0.35 - flute * flute);
    float a = x * 7.0 + 1.25 * sin(x * 3.2 + t) + 0.15 * lens;
    float v = z * 2.3 - a - 0.95 * sin(1.7 * a - t - z) + sin(t) * 2.2;
    float f = 0.5 + 0.5 * cos(v * 2.0);
    float shine = pow(f, 7.0) * (0.4 + 0.3 * cos(a + 1.6 * t));
    float light = 0.23 + f * 0.72 + shine + 0.085 * lens;
    light *= exp(-z * 1.72) * (1.4 + uPower * 0.84);
    float bloom = smoothstep(0.64, 2.1, light);
    float3 c = mix(uAccent * float3(0.58, 0.32, 0.9), uAccent, smoothstep(0.0, 0.6, light));
    c = mix(c, float3(0.88, 0.82, 1.0), bloom);
    float alpha = (1.0 - exp(-light * 1.35)) * (1.0 - smoothstep(0.18, 0.79, y));
    alpha *= 1.0 - 0.56 * smoothstep(0.055, 0.25, y);
    alpha += (glowGrain(fragCoord.xy) - 0.5) * 0.12 * smoothstep(0.0, 0.18, alpha);
    alpha = clamp(alpha, 0.0, 1.0);
    return half4(half3(c * alpha), half(alpha));
}
"""

// RuntimeShader needs API 33, older devices fall back to the plain bottom gradient of the reference
@Composable
private fun rememberGlowShader(): RuntimeShader? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return null
    return remember { runCatching { RuntimeShader(GlowFragmentShader) }.getOrNull() }
}

// Wraps the shared runtime shader so the draw pass can push the frame uniforms into it
private class GlowShaderBrush(private val shader: RuntimeShader) : ShaderBrush() {

    override fun createShader(size: Size): Shader = shader
}

// Paints the fluted glass light on the bottom band of the composer card. The modifier must sit
// inside the card background so the light lands above the card face and under the text
@Composable
internal fun Modifier.composerGlow(
    glow: ComposerGlowState,
    palette: ChargePalette,
): Modifier {
    val shader = rememberGlowShader()
    if (shader == null) {
        return Modifier.drawWithCache {
            val ink = palette.ink
            onDrawBehind {
                val e = glow.energy.coerceIn(0f, GlowMaxCharge)
                if (e <= 0f) return@onDrawBehind
                val band = minOf(size.height, GlowLightBandDp.dp.toPx())
                val top = size.height - band
                // Reference fallback: a plain gradient from transparent to the accent tint
                drawRect(
                    brush =
                        Brush.verticalGradient(
                            0f to Color.Transparent,
                            0.6f to Color.Transparent,
                            1f to ink.copy(alpha = 0.18f * e),
                            startY = top,
                            endY = size.height,
                        ),
                    topLeft = Offset(0f, top),
                    size = Size(size.width, band),
                )
            }
        }
    }
    return Modifier.drawWithCache {
        val brush = GlowShaderBrush(shader)
        onDrawBehind {
            val band = minOf(size.height, GlowLightBandDp.dp.toPx())
            val top = size.height - band
            val ink = palette.ink
            shader.setFloatUniform("uSize", size.width, band)
            shader.setFloatUniform("uTime", glowTimeOf(glow.clock))
            shader.setFloatUniform("uPower", glow.energy.coerceIn(0f, GlowMaxCharge))
            shader.setFloatUniform("uAccent", ink.red, ink.green, ink.blue)
            // A shader works in canvas space, so the band is shifted to the origin before the draw
            // and fragCoord then spans exactly the band that uSize describes
            translate(top = top) { drawRect(brush = brush, size = Size(size.width, band)) }
        }
    }
}