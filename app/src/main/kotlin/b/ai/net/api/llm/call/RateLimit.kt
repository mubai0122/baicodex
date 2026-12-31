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

package b.ai.net.api.llm.call

import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject

data class RateSpec(
    val on: Boolean = false,
    val rpm: Int = 0,
    val tpm: Int = 0,
) {

    val active: Boolean
        get() = on && (rpm > 0 || tpm > 0)

    val gapMs: Long
        get() = if (rpm <= 0) 0L else (60_000L + rpm - 1) / rpm

    val tps: Double
        get() = if (tpm <= 0) 0.0 else tpm / 60.0

    companion object {

        val NONE = RateSpec()
    }
}

internal fun ratePlanWait(
    reqStarts: List<Long>,
    tokenUse: List<Pair<Long, Long>>,
    now: Long,
    spec: RateSpec,
    estTokens: Int,
): Long {
    if (!spec.active) return 0L
    var wait = 0L
    if (spec.rpm > 0 && reqStarts.size >= spec.rpm) {

        wait = maxOf(wait, reqStarts.first() + 60_000L - now)
    }
    if (spec.tpm > 0) {
        val used = tokenUse.sumOf { it.second }
        if (used + estTokens > spec.tpm) {

            var acc = used
            var readyAt = now + 60_000L
            for ((at, n) in tokenUse) {
                acc -= n
                if (acc + estTokens <= spec.tpm) {
                    readyAt = at + 60_000L
                    break
                }
            }
            wait = maxOf(wait, readyAt - now)
        }
    }
    return wait.coerceAtLeast(0L)
}

object RateLimit {
    private const val WINDOW_MS = 60_000L
    private const val STEP_MS = 100L

    private class Bucket {

        val reqs = ArrayDeque<Long>()

        val toks = ArrayDeque<Pair<Long, Long>>()
    }

    private val map = HashMap<String, Bucket>()
    private val lock = Any()

    fun clear() = synchronized(lock) { map.clear() }

    fun usage(key: String): Pair<Int, Int> =
        synchronized(lock) {
            val b = map[key] ?: return 0 to 0
            prune(b, System.currentTimeMillis())
            b.reqs.size to b.toks.sumOf { it.second }.toInt()
        }

    private fun prune(b: Bucket, now: Long) {
        while (b.reqs.isNotEmpty() && b.reqs.first() <= now - WINDOW_MS) b.reqs.removeFirst()
        while (b.toks.isNotEmpty() && b.toks.first().first <= now - WINDOW_MS) b.toks.removeFirst()
    }

    fun keyOf(profileId: String, model: String): String =
        "${profileId.ifBlank { "global" }}|${model.ifBlank { "default" }}"

    class Permit
    internal constructor(
        internal val key: String,
        internal val at: Long,
        internal val reserved: Long,
    ) {
        val isNone: Boolean
            get() = key.isEmpty()

        companion object {

            val NONE = Permit("", 0L, 0L)
        }
    }

    suspend fun await(
        key: String,
        spec: RateSpec,
        estTokens: Int,
        stopped: () -> Boolean = { false },
    ): Permit {
        if (!spec.active) return Permit.NONE
        while (true) {
            if (stopped()) return Permit.NONE
            var wait = 0L
            var permit: Permit? = null
            synchronized(lock) {
                val b = map.getOrPut(key) { Bucket() }
                val now = System.currentTimeMillis()
                prune(b, now)
                wait = ratePlanWait(b.reqs.toList(), b.toks.toList(), now, spec, estTokens)
                if (wait <= 0L) {
                    b.reqs.addLast(now)

                    val res = if (spec.tpm > 0) estTokens.coerceAtLeast(1).toLong() else 0L
                    if (res > 0L) b.toks.addLast(now to res)
                    permit = Permit(key, now, res)
                }
            }
            permit?.let {
                return it
            }
            delay(minOf(wait, STEP_MS))
        }
        @Suppress("UNREACHABLE_CODE")
        return Permit.NONE
    }

    fun settle(permit: Permit, actualTokens: Int) {
        if (permit.isNone || permit.reserved <= 0L) return
        synchronized(lock) {
            val b = map[permit.key] ?: return
            val now = System.currentTimeMillis()
            prune(b, now)
            val idx = b.toks.indexOfFirst { it.first == permit.at && it.second == permit.reserved }
            when {
                idx >= 0 && actualTokens > 0 -> b.toks[idx] = permit.at to actualTokens.toLong()
                idx >= 0 -> b.toks.removeAt(idx)

                actualTokens > 0 && permit.at > now - WINDOW_MS ->
                    b.toks.addLast(permit.at to actualTokens.toLong())
            }
        }
    }

    fun estimate(payload: JSONArray): Int = (payload.toString().length / 1.8).toInt()

    fun tokensOf(resp: JSONObject): Int {
        val u = resp.optJSONObject("usage")
        val p = u?.optInt("prompt_tokens", 0) ?: 0
        val c = u?.optInt("completion_tokens", 0) ?: 0
        if (p + c > 0) return p + c
        val body = resp.optString("content", "") + resp.optString("reasoning_content", "")
        return (body.length / 1.8).toInt()
    }
}
