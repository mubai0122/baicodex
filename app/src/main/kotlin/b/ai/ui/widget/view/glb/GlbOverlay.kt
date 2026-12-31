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
 * Stage overlays the viewer draws over the render surface.
 *
 * The compass turns the orbit yaw the page or the native pipeline reports into a heading, the
 * zoom pad steps the camera through the same call the drawer pinch uses. Both sides of the math
 * are pure functions here so the reader of the stage sees the same number the host prints.
 */
package b.ai.ui.widget.view.glb

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.R
import b.ai.ui.glass.fx.liquidBg
import b.ai.ui.theme.SurfaceCard
import b.ai.ui.theme.TextPrimary
import kotlin.math.abs
import kotlin.math.roundToInt
import org.json.JSONObject
import b.ai.ui.widget.base.tap

// One step of the zoom buttons, the page multiplies the camera distance by this
internal const val GLB_ZOOM_STEP = 0.85f
// Accepted yaw range of the reported camera, wider than any orbit can reach
private const val YAW_LIMIT = 1000f

// Heading in whole degrees for a yaw in radians. The orbit yaw is measured from the +z axis
// towards +x, and a compass reads 0 at +z and grows towards +x, so the yaw maps straight to the
// heading. A negative result is wrapped back into one turn.
internal fun glbHeadingDeg(yawRad: Float): Int {
    if (yawRad.isNaN() || abs(yawRad) > YAW_LIMIT) return 0
    val deg = yawRad * 180f / Math.PI.toFloat()
    val wrapped = ((deg % 360f) + 360f) % 360f
    return wrapped.roundToInt() % 360
}

// Points of the compass the readout shows next to the degree, empty for an unknown heading
internal fun glbHeadingSide(deg: Int): String =
    when (((deg % 360) + 360) % 360) {
        in 315..360, in 0..44 -> "N"
        in 45..134 -> "E"
        in 135..224 -> "S"
        else -> "W"
    }

// Short label of the compass badge, the degree is padded so the badge never changes width
internal fun glbCompassLabel(yawRad: Float): String {
    val deg = glbHeadingDeg(yawRad)
    return glbHeadingSide(deg) + " " + deg.toString().padStart(3, '0') + "°"
}

// Camera distance multiplier of one zoom button press, a bad value becomes a no op
internal fun glbZoomFactor(inward: Boolean, step: Float = GLB_ZOOM_STEP): Float {
    val s = if (step > 0.05f && step < 1f) step else GLB_ZOOM_STEP
    return if (inward) s else 1f / s
}

// Reading of one camera poll: the orbit angles and the frame counter the panel needs
internal data class GlbViewState(
    val yaw: Float = 0f,
    val pitch: Float = 0f,
    val dist: Float = 0f,
    val frames: Long = 0L,
)

// Parses the camera snapshot the page and the native pipeline both report
internal fun parseGlbView(raw: String?): GlbViewState {
    if (raw.isNullOrBlank()) return GlbViewState()
    return runCatching {
        val o = org.json.JSONObject(raw)
        GlbViewState(
            yaw = o.optDouble("yaw", 0.0).toFloat(),
            pitch = o.optDouble("pitch", 0.0).toFloat(),
            dist = o.optDouble("dist", 0.0).toFloat(),
            frames = o.optLong("frames", 0L),
        )
    }
        .getOrDefault(GlbViewState())
}

// Compass badge, hidden by the viewer unless its stored switch is on
@Composable
internal fun GlbCompass(state: GlbViewState, modifier: Modifier = Modifier) {
    Box(
        modifier
            .liquidBg(RoundedCornerShape(10.dp), tint = SurfaceCard, gate = 0.dp)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            glbCompassLabel(state.yaw),
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary,
        )
    }
}

// Two step buttons on the stage, the viewer hides them unless their stored switch is on
@Composable
internal fun GlbZoomPad(onZoom: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        GlbZoomButton(stringResource(R.string.glb_zoom_in)) { onZoom(true) }
        Box(Modifier.size(8.dp))
        GlbZoomButton(stringResource(R.string.glb_zoom_out)) { onZoom(false) }
    }
}

// One round button of the zoom pad, filled while pressed is not needed for a single tap step
@Composable
private fun GlbZoomButton(label: String, onClick: () -> Unit) {
    Box(
        Modifier.size(40.dp)
            .liquidBg(CircleShape, tint = SurfaceCard, gate = 0.dp)
            .tap { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Text(label, fontSize = 11.sp, color = TextPrimary)
    }
}