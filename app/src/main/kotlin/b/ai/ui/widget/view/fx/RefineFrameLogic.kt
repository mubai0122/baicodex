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
 * Pure logic of the RefineFrame reveal ported from the React Bits component.
 *
 * The frame holds a box of the finished aspect while the job runs, drives a reveal amount from
 * zero to one per stage and lays a drifting mist over the picture until the develop finishes.
 * Everything that decides a stage value, a step of the reveal or a mist position is a pure
 * function here so the widget only reads them inside the draw pass.
 */

package b.ai.ui.widget.view.fx

internal const val RefineQueued = "queued"
internal const val RefineGenerating = "generating"
internal const val RefineRefining = "refining"
internal const val RefineComplete = "complete"
internal const val RefineError = "error"

// Visual state of one stage, mirrored from the reference stage table
internal data class RefineStage(
    val blur: Float,
    val sat: Float,
    val scale: Float,
    val opacity: Float,
)

// Reference stages of the reveal, blur and desaturation drop as the job progresses
private val RefineStages: Map<String, RefineStage> =
    mapOf(
        RefineQueued to RefineStage(blur = 24f, sat = 0.6f, scale = 1.04f, opacity = 0.55f),
        RefineGenerating to RefineStage(blur = 12f, sat = 0.8f, scale = 1.02f, opacity = 0.85f),
        RefineRefining to RefineStage(blur = 6f, sat = 0.92f, scale = 1.01f, opacity = 0.95f),
        RefineComplete to RefineStage(blur = 0f, sat = 1f, scale = 1f, opacity = 1f),
        RefineError to RefineStage(blur = 2f, sat = 0.5f, scale = 1f, opacity = 0.28f),
    )

// Reveal amount every stage walks towards, one means the picture is fully developed
private val RefineTargets: Map<String, Float> =
    mapOf(
        RefineQueued to 0f,
        RefineGenerating to 0.47f,
        RefineRefining to 0.75f,
        RefineComplete to 1f,
        RefineError to 0f,
    )

// Stages that count as a live job, they keep the ambient clock running
private val RefineActive = setOf(RefineQueued, RefineGenerating, RefineRefining)

// Share of the reveal the reference advances per stage duration unit
internal const val RefineRevealUnits = 9f

// The reveal never takes more than this many milliseconds for one frame of the reference loop
internal const val RefineMaxStepMs = 64

// Default stage duration of the reference component
internal const val RefineStageMs = 400

// Mist blobs drawn over the picture while it develops
internal const val RefineMistBlobs = 14

// Stage of one status, an unknown status falls back to the generating look
internal fun refineStage(status: String): RefineStage =
    RefineStages[status] ?: RefineStages.getValue(RefineGenerating)

// Reveal amount of one status, an unknown status parks the picture at zero
internal fun refineTarget(status: String): Float = RefineTargets[status] ?: 0f

// A live job keeps the ambient clock and the reveal loop running
internal fun refineActive(status: String): Boolean = status in RefineActive

// The picture is still developing while the reveal has not reached its end yet
internal fun refineDeveloping(status: String, amount: Float, hasPicture: Boolean): Boolean =
    hasPicture && amount < 1f && status != RefineError

// A finished job that is still developing reads as refining again, like the reference does
internal fun refineDisplayStatus(status: String, developing: Boolean): String =
    if (status == RefineComplete && developing) RefineRefining else status

// One frame of the reveal, the amount walks towards the target of its stage and never overshoots
internal fun refineAmount(
    amount: Float,
    status: String,
    dtMs: Long,
    stageDurationMs: Int = RefineStageMs,
): Float {
    val target = refineTarget(status)
    val step = dtMs.coerceAtMost(RefineMaxStepMs.toLong()).toFloat()
    val span = maxOf(1f, stageDurationMs * RefineRevealUnits)
    return minOf(target, amount.coerceAtLeast(0f) + step / span)
}

// Reference smooth step, a clamped cubic between the two edges
internal fun refineSmooth(from: Float, to: Float, value: Float): Float {
    if (to == from) return if (value < from) 0f else 1f
    val t = ((value - from) / (to - from)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

// Share of the mist that still hides the picture, the reference mixes a uniform dissolve with
// the corner sweep of its shader and fades both out as the reveal closes
internal fun refineRemaining(progress: Float, sweep: Boolean, wave: Float): Float {
    val p = progress.coerceIn(0f, 1f)
    val unresolved = 1f - refineSmooth(0.75f, 1f, p)
    val drift = wave - (p - 0.67f) * 1.74f
    val veil = refineSmooth(-0.3f, 0.28f, drift)
    val flat = 1f - refineSmooth(0.18f, 1f, p)
    val mixed = if (sweep) veil else flat
    return (0.22f + 0.78f * mixed) * unresolved
}

// Wave of the reference shader on one picture space point, the corner sweep rides on it
internal fun refineWave(px: Float, py: Float, u: Float, v: Float, time: Float, mist: Float, silk: Float): Float {
    val t = time * 0.32f
    return (u - 0.5f) * 0.38f +
        (v - 0.5f) * -0.66f +
        0.10f * kotlin.math.sin(px * 5.1f + t * 1.6f) +
        0.23f * mist +
        0.064f * silk
}

// Deterministic hash of the reference noise, kept in one place so the blobs move the same way
internal fun refineHash(x: Float, y: Float): Float {
    var qx = x * 0.1031f
    var qy = y * 0.1030f
    var qz = x * 0.0973f
    val f = { v: Float -> v - kotlin.math.floor(v) }
    qx = f(qx)
    qy = f(qy)
    qz = f(qz)
    val d = qx * (qy + 33.33f) + qy * (qz + 33.33f) + qz * (qx + 33.33f)
    qx += d
    qy += d
    qz += d
    return f((qx + qy) * qz)
}

// Centre of one mist blob in unit picture space, the index and the clock place it
internal fun refineBlob(index: Int, time: Float): Pair<Float, Float> {
    val seed = refineHash(index * 1.37f, index * 0.71f + 3.1f)
    val bob = refineHash(index * 0.53f + 7.7f, index * 1.19f)
    val angle = seed * 6.2831853f + time * (0.12f + bob * 0.16f)
    val radius = 0.18f + bob * 0.34f
    return (0.5f + kotlin.math.cos(angle) * radius) to
        (0.5f + kotlin.math.sin(angle) * radius * 0.72f)
}

// Radius of one mist blob in unit picture space, the reference clouds keep drifting sizes
internal fun refineBlobSize(index: Int): Float {
    val seed = refineHash(index * 2.11f + 0.5f, index * 0.37f + 9.2f)
    return 0.26f + seed * 0.3f
}

// Opacity of one mist blob, a blob near the middle of the sweep is denser than the ones behind it
internal fun refineBlobAlpha(index: Int, remaining: Float): Float {
    val seed = refineHash(index * 3.03f + 1.7f, index * 0.91f)
    return (0.10f + seed * 0.16f) * remaining.coerceIn(0f, 1f)
}

// Aspect of a requested picture size such as 1024x1536 or the settings ratio 16:9, a blank or
// malformed value keeps the fallback so the reserved box never collapses
internal fun refineAspectOf(size: String, fallback: Float): Float {
    val trimmed = size.trim().lowercase()
    val cut = trimmed.indexOfFirst { it == 'x' || it == '*' || it == ':' }
    if (cut <= 0) return fallback
    val w = trimmed.substring(0, cut).trim().toFloatOrNull() ?: return fallback
    val h = trimmed.substring(cut + 1).trim().toFloatOrNull() ?: return fallback
    if (w <= 0f || h <= 0f) return fallback
    return w / h
}

// Prompt of one generate_image call, empty while the arguments are still streaming in
internal fun refinePromptOf(args: String?): String {
    if (args.isNullOrBlank()) return ""
    val o = runCatching { org.json.JSONObject(args) }.getOrNull() ?: return ""
    return o.optString("prompt").trim()
}

// Requested size of one generate_image call, blank when the tool leaves it to the settings
internal fun refineSizeOf(args: String?): String {
    if (args.isNullOrBlank()) return ""
    val o = runCatching { org.json.JSONObject(args) }.getOrNull() ?: return ""
    return o.optString("size").trim()
}

// Chip of the status overlay fades out a while after the job finished, zero hides it at once
internal fun refineChipAlpha(displayStatus: String, sinceCompleteMs: Long, hideAfterMs: Int): Float {
    if (displayStatus != RefineComplete || hideAfterMs <= 0) return 1f
    val left = hideAfterMs - sinceCompleteMs
    return if (left <= 0L) 0f else (left / 200f).coerceIn(0f, 1f)
}