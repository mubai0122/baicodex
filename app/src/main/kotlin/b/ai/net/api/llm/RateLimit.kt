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

/**
 * Per model rate limiting: RPM (requests per minute) and TPM (tokens per minute).
 *
 * The user enters the vendor quota as RPM / TPM; [RateSpec] converts that into the two numbers
 * this limiter actually works with: a minimum spacing between requests (60s / RPM) and a token
 * budget per sixty second window. Both windows slide, so a finished minute never leaves the
 * limiter idle for a whole new minute.
 *
 * Callers wait with [RateLimit.await] before sending and report the real usage with
 * [RateLimit.settle] afterwards. The limiter is process wide, keyed by profile AND model
 * ([RateLimit.keyOf]) so several models launched at the same time from one profile each get
 * their own window, and one model's concurrent requests correctly queue behind each other.
 */

package b.ai.net.api.llm

import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject

/** One model profile's rate limit configuration plus the converted internal rates. */
data class RateSpec(
    /** Master switch: off means neither window is enforced */
    val on: Boolean = false,
    /** Requests per minute, 0 = unlimited */
    val rpm: Int = 0,
    /** Tokens per minute, 0 = unlimited */
    val tpm: Int = 0
) {
    /** True when the switch is on and at least one of the two quotas is a positive number. */
    val active: Boolean get() = on && (rpm > 0 || tpm > 0)

    /** Converted rate: minimum spacing between two requests in ms (60s / RPM); 0 = unlimited. */
    val gapMs: Long get() = if (rpm <= 0) 0L else (60_000L + rpm - 1) / rpm

    /** Converted rate: token budget per second (TPM / 60); 0 = unlimited. */
    val tps: Double get() = if (tpm <= 0) 0.0 else tpm / 60.0

    companion object {
        /** No limit at all, used by backends that have no profile behind them. */
        val NONE = RateSpec()
    }
} //rate spec

/**
 * Pure planning step of the limiter, separated so the window arithmetic can be unit tested.
 *
 * @param reqStarts request start timestamps already inside the window, oldest first
 * @param tokenUse (timestamp, tokens) pairs already inside the window, oldest first
 * @return how many milliseconds the caller still has to wait; 0 means send now
 */
internal fun ratePlanWait(
    reqStarts: List<Long>,
    tokenUse: List<Pair<Long, Long>>,
    now: Long,
    spec: RateSpec,
    estTokens: Int
): Long {
    if (!spec.active) return 0L
    var wait = 0L
    if (spec.rpm > 0 && reqStarts.size >= spec.rpm) {
        // Oldest request has to fall out of the window before the next one may start
        wait = maxOf(wait, reqStarts.first() + 60_000L - now)
    }
    if (spec.tpm > 0) {
        val used = tokenUse.sumOf { it.second }
        if (used + estTokens > spec.tpm) {
            // Walk the window oldest first and drop tokens until the request fits again. When a
            // single request alone is bigger than TPM the whole window has to drain first.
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
} //plan wait

/** Sliding window limiter shared by every request path in the app. */
object RateLimit {
    private const val WINDOW_MS = 60_000L
    private const val STEP_MS = 100L

    private class Bucket {
        /** Request start timestamps inside the sliding minute, oldest first */
        val reqs = ArrayDeque<Long>()

        /** (timestamp, tokens) usage records inside the sliding minute, oldest first */
        val toks = ArrayDeque<Pair<Long, Long>>()
    } //one profile window

    private val map = HashMap<String, Bucket>()
    private val lock = Any()

    /** Drop everything (tests / settings changed). */
    fun clear() = synchronized(lock) { map.clear() }

    /** Current usage inside the window as (requests, tokens); mainly for tests and diagnostics. */
    fun usage(key: String): Pair<Int, Int> = synchronized(lock) {
        val b = map[key] ?: return 0 to 0
        prune(b, System.currentTimeMillis())
        b.reqs.size to b.toks.sumOf { it.second }.toInt()
    } //window usage

    private fun prune(b: Bucket, now: Long) {
        while (b.reqs.isNotEmpty() && b.reqs.first() <= now - WINDOW_MS) b.reqs.removeFirst()
        while (b.toks.isNotEmpty() && b.toks.first().first <= now - WINDOW_MS) b.toks.removeFirst()
    } //drop expired entries

    /**
     * Limiter key: one window per profile AND model.
     *
     * Several models can share one profile (multi model profiles / parallel sub-agents), and
     * launching two of them at once must not make them fight over the same quota: each model
     * gets its own RPM / TPM window. A blank profile id still yields a stable per-model key.
     */
    fun keyOf(profileId: String, model: String): String =
        "${profileId.ifBlank { "global" }}|${model.ifBlank { "default" }}" //one window per model

    /**
     * A reserved slot returned by [await]. [reserved] is the token estimate already counted into
     * the TPM window so concurrent callers see it while this request is still in flight; settle
     * replaces it with the real usage.
     */
    class Permit internal constructor(
        internal val key: String,
        internal val at: Long,
        internal val reserved: Long
    ) {
        val isNone: Boolean get() = key.isEmpty()

        companion object {
            /** No reservation: limiter was off / stopped. Settling it is a no-op. */
            val NONE = Permit("", 0L, 0L)
        }
    } //permit

    /**
     * Wait until one request of [estTokens] fits both windows of [key].
     *
     * Reserves the request slot AND the estimated tokens in the same critical section as the
     * check, so two concurrent callers (two models, or two runs of the same model) can never
     * both slip through the same slot or the same token budget. [stopped] is checked between
     * small sleeps so a cancelled run stops waiting right away.
     */
    suspend fun await(
        key: String,
        spec: RateSpec,
        estTokens: Int,
        stopped: () -> Boolean = { false }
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
                    // Reserve the estimated tokens up front: a concurrent request must already
                    // see them before this one completes and reports its real usage.
                    val res = if (spec.tpm > 0) estTokens.coerceAtLeast(1).toLong() else 0L
                    if (res > 0L) b.toks.addLast(now to res)
                    permit = Permit(key, now, res)
                }
            }
            permit?.let { return it }
            delay(minOf(wait, STEP_MS))
        }
        @Suppress("UNREACHABLE_CODE")
        return Permit.NONE
    } //await a permit

    /**
     * Replace the estimate reserved by [await] with the real usage of the finished request.
     * Passing 0 releases the reservation (failed attempt) without consuming budget.
     */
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
                // The reservation already slid out of the window: only keep the real number when
                // the request itself is still inside the current minute.
                actualTokens > 0 && permit.at > now - WINDOW_MS ->
                    b.toks.addLast(permit.at to actualTokens.toLong())
            }
        }
    } //settle real usage

    /** Rough token estimate for one request payload, used to reserve TPM budget up front. */
    fun estimate(payload: JSONArray): Int = (payload.toString().length / 1.8).toInt()

    /** Tokens a response consumed: the server reported usage when present, else a length guess. */
    fun tokensOf(resp: JSONObject): Int {
        val u = resp.optJSONObject("usage")
        val p = u?.optInt("prompt_tokens", 0) ?: 0
        val c = u?.optInt("completion_tokens", 0) ?: 0
        if (p + c > 0) return p + c
        val body = resp.optString("content", "") + resp.optString("reasoning_content", "")
        return (body.length / 1.8).toInt()
    } //response tokens
} //rate limiter