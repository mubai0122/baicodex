/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:15
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.native.calc

object Calc {
    val available: Boolean by lazy {
        runCatching { nativeAvailable() }.getOrDefault(false)
    }

    val kindLong: Int by lazy { if (available) nativeKindLong() else 0 }
    val kindNormal: Int by lazy { if (available) nativeKindNormal() else 1 }
    val maxRetry: Int by lazy { if (available) nativeRetryMax().takeIf { it > 0 } ?: 5 else 5 }

    fun normalize(raw: String): String =
        if (available) nativeNormalize(raw) ?: raw.trim()
        else raw.trim().replace(Regex("\\s+"), " ").take(500)

    fun dedup(text: String): String =
        if (available) nativeDedup(text) ?: text
        else text.lowercase().filter { it.isLetterOrDigit() }

    fun rank(itemsJson: String, query: String, nowMs: Long, limit: Int): String =
        if (available) nativeRank(itemsJson, query, nowMs, limit) ?: "[]" else "[]"

    fun compose(itemsJson: String, mode: String, limit: Int, nowMs: Long, query: String): String =
        if (available) nativeCompose(itemsJson, mode, limit, nowMs, query) ?: "" else ""

    fun stats(itemsJson: String, nowMs: Long): String =
        if (available) nativeStats(itemsJson, nowMs) ?: "{}" else "{}"

    fun sliderFrac(value: Float, min: Float, max: Float): Float =
        if (available) nativeSliderFrac(value, min, max) else fallbackFrac(value, min, max)

    fun sliderX(frac: Float, trackW: Float, thumbW: Float): Float =
        if (available) nativeSliderX(frac, trackW, thumbW) else fallbackX(frac, trackW, thumbW)

    fun sliderValue(
        x: Float,
        trackW: Float,
        thumbW: Float,
        min: Float,
        max: Float,
        step: Float,
    ): Float =
        if (available) nativeSliderValue(x, trackW, thumbW, min, max, step)
        else fallbackValue(x, trackW, thumbW, min, max, step)

    fun retryClassify(httpCode: Int, msg: String): Int =
        if (available) nativeRetryClassify(httpCode, msg) else 0

    fun retryAllow(attempt: Int, kind: Int): Boolean =
        if (available) nativeRetryAllow(attempt, kind) == 1 else kind > 0 && attempt in 1..maxRetry

    fun retryDelay(kind: Int, attempt: Int): Long =
        if (available) nativeRetryDelay(kind, attempt).takeIf { it > 0 } ?: 0L else 0L

    private fun fallbackFrac(value: Float, min: Float, max: Float): Float {
        val span = if (max - min > 0f) max - min else 1f
        return ((value - min) / span).coerceIn(0f, 1f)
    }

    private fun fallbackX(frac: Float, trackW: Float, thumbW: Float): Float {
        val usable = (trackW - thumbW).coerceAtLeast(0f)
        return thumbW / 2f + frac.coerceIn(0f, 1f) * usable
    }

    private fun fallbackValue(
        x: Float,
        trackW: Float,
        thumbW: Float,
        min: Float,
        max: Float,
        step: Float,
    ): Float {
        if (trackW <= 0f) return min
        val span = if (max - min > 0f) max - min else 1f
        val usable = (trackW - thumbW).coerceAtLeast(1f)
        val f = ((x - thumbW / 2f) / usable).coerceIn(0f, 1f)
        var v = min + f * span
        if (step > 0f) v = min + Math.round((v - min) / step) * step
        return v.coerceIn(min, max)
    }

    private external fun nativeAvailable(): Boolean

    private external fun nativeNormalize(raw: String): String?

    private external fun nativeDedup(raw: String): String?

    private external fun nativeRank(
        itemsJson: String,
        query: String,
        nowMs: Long,
        limit: Int,
    ): String?

    private external fun nativeCompose(
        itemsJson: String,
        mode: String,
        limit: Int,
        nowMs: Long,
        query: String,
    ): String?

    private external fun nativeStats(itemsJson: String, nowMs: Long): String?

    private external fun nativeKindLong(): Int

    private external fun nativeKindNormal(): Int

    private external fun nativeSliderFrac(value: Float, min: Float, max: Float): Float

    private external fun nativeSliderX(frac: Float, trackW: Float, thumbW: Float): Float

    private external fun nativeSliderValue(
        x: Float,
        trackW: Float,
        thumbW: Float,
        min: Float,
        max: Float,
        step: Float,
    ): Float

    private external fun nativeRetryClassify(httpCode: Int, msg: String): Int

    private external fun nativeRetryAllow(attempt: Int, kind: Int): Int

    private external fun nativeRetryDelay(kind: Int, attempt: Int): Long

    private external fun nativeRetryMax(): Int
}
