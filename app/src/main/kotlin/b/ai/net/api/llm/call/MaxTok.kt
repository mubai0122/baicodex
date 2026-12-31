/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-29
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Output token cap policy shared by the three request shapes.
 *
 * A cap is written only when the user set one, so an unset value leaves the field out of a
 * chat or responses body entirely and the upstream model decides its own length. The anthropic
 * messages api refuses a body that carries no max_tokens at all, so there an unset value
 * becomes the output ceiling published for that model family instead of a small constant that
 * truncates every long answer.
 */

package b.ai.net.api.llm.call

internal object MaxTok {

    // Ceiling for a model family that is not in the table
    const val FALLBACK = 8192

    // Ceiling used after a venue rejects the value guessed from the model name
    const val SAFE = 8192

    // Output ceiling of 4.6 and later, the 4.5 line stops at half of it
    private const val BIG = 128_000

    private const val MID = 64_000

    // Smallest budget extended thinking accepts
    const val BUDGET_MIN = 1024

    // Thinking budget written when the user did not raise the cap by hand
    private const val BUDGET_MAX = 4096

    // The tier word comes first, as in claude-opus-4-6
    private val FAMILY = Regex("""(?:opus|sonnet|haiku)[-_.](\d{1,2})(?:[-_.](\d{1,2}))?(?!\d)""")

    // Some relays flip the order, as in claude-4-6-sonnet
    private val FLIPPED =
        Regex("""claude[-_.](\d{1,2})(?:[-_.](\d{1,2}))?[-_.](?:opus|sonnet|haiku)""")

    // What a chat or responses body writes, 0 means the field is left out entirely.
    // Max mode is documented to the user as sending no cap at all, so it must never write one.
    fun effective(set: Int, maxMode: Boolean): Int {
        if (maxMode) return 0
        return set.coerceAtLeast(0)
    }

    // Anthropic output ceiling of one model name, unknown families keep the safe fallback
    fun anthropicCeiling(model: String): Int {
        val name = model.trim().lowercase()
        val hit = FAMILY.find(name) ?: FLIPPED.find(name) ?: return FALLBACK
        val major = hit.groupValues[1].toIntOrNull() ?: return FALLBACK
        val minor = hit.groupValues[2].toIntOrNull() ?: 0
        val gen = major * 10 + minor
        return when {
            gen >= 46 -> BIG
            gen == 45 -> MID
            else -> FALLBACK
        }
    }

    // The value an anthropic body has to carry, an explicit cap always wins
    fun anthropic(set: Int, maxMode: Boolean, model: String, blocked: Boolean = false): Int {
        val v = effective(set, maxMode)
        if (v > 0) return v
        return if (blocked) SAFE else anthropicCeiling(model)
    }

    // The venue refused the guessed ceiling and named the field, so step down to a safe value
    fun anthropicRejected(msg: String): Boolean {
        val m = msg.lowercase()
        if (!m.contains("http 400") && !m.contains("http400")) return false
        return m.contains("max_tokens")
    }

    // Thinking budget stays strictly below max_tokens or the api rejects the request
    fun budget(maxTok: Int): Int {
        val n = if (maxTok > 0) maxTok else FALLBACK
        // A tiny cap leaves no legal room, the clamp wins so the api sees the true complaint
        return minOf(BUDGET_MAX, maxOf(BUDGET_MIN, n / 2)).coerceAtMost((n - 1).coerceAtLeast(0))
    }
}