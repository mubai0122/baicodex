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
 * Per model reasoning capabilities read from the provider catalog.
 *
 * OpenRouter publishes, for every model in `GET /api/v1/models`, whether reasoning can be
 * disabled and which effort tiers the model accepts (`reasoning.mandatory`,
 * `reasoning.supported_efforts`, `reasoning.default_effort`). Sending a tier the model does
 * not list, or a disable value on a mandatory model, is a hard 400. The client reads that
 * catalog lazily and remembers the result in memory so both the slider table and the wire
 * payload only ever use tiers the model actually takes.
 */

package b.ai.net.api.llm

import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap

internal object ThinkCaps {

    /** One model's reasoning capability as published by the provider catalog. */
    class Caps(
        val efforts: List<String>,
        val mandatory: Boolean,
        val defaultEffort: String,
        val defaultEnabled: Boolean,
        val hasReasoning: Boolean
    ) {
        /** True when the model takes any reasoning control at all. */
        val usable: Boolean get() = hasReasoning || efforts.isNotEmpty()
    }

    // Escalation order used to pick a tier the model actually accepts
    private val RANK = listOf("none", "minimal", "low", "medium", "high", "xhigh", "max")

    // Catalog entries keyed by normalized base url plus lowercased model id
    private val cache = ConcurrentHashMap<String, Caps>()

    // Last catalog fetch per base url, so a missing model cannot hammer the endpoint
    private val fetchedAt = ConcurrentHashMap<String, Long>()

    private const val REFRESH_MS = 5 * 60 * 1000L

    private val REASONING_PARAMS = setOf("reasoning", "include_reasoning", "reasoning_effort")

    private fun normBase(base: String): String = base.trim().trimEnd('/').lowercase()

    private fun key(base: String, model: String): String =
        normBase(base) + "|" + model.trim().lowercase()

    /** True for endpoints hosted by openrouter.ai. */
    fun isOpenRouter(base: String): Boolean = normBase(base).contains("openrouter.ai")

    /** Remember the capabilities parsed from one catalog response. */
    fun learn(base: String, map: Map<String, Caps>) {
        val b = normBase(base)
        map.forEach { (model, caps) -> cache[key(b, model)] = caps }
        fetchedAt[b] = System.currentTimeMillis()
    }

    /** Capabilities for [model] on [base], or null when the catalog has not been read yet. */
    fun get(base: String, model: String): Caps? = cache[key(base, model)]

    /**
     * Claim one catalog refresh for [base]. Returns false when a refresh already happened
     * within [REFRESH_MS], so per-request lookups never pay a network call more than once
     * every few minutes.
     */
    fun claimFetch(base: String, now: Long = System.currentTimeMillis()): Boolean {
        val b = normBase(base)
        val last = fetchedAt[b] ?: 0L
        if (now - last < REFRESH_MS) return false
        fetchedAt[b] = now
        return true
    }

    /** Drop all cached capabilities, used by tests. */
    fun reset() {
        cache.clear()
        fetchedAt.clear()
    }

    /** Parse the `/models` JSON body into model id to capability entries. */
    fun parse(raw: String): Map<String, Caps> {
        val out = HashMap<String, Caps>()
        val obj = runCatching { JSONObject(raw) }.getOrNull() ?: return out
        val arr = obj.optJSONArray("data") ?: obj.optJSONArray("models") ?: return out
        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            val id = item.optString("id").ifBlank {
                item.optString("slug").ifBlank { item.optString("name") }
            }
            if (id.isBlank()) continue
            out[id.lowercase()] = capsOf(item)
        }
        return out
    }

    private fun capsOf(item: JSONObject): Caps {
        val params = item.optJSONArray("supported_parameters") ?: JSONArray()
        var hasReasoning = false
        for (i in 0 until params.length()) {
            if (params.optString(i) in REASONING_PARAMS) hasReasoning = true
        }
        val r = item.optJSONObject("reasoning")
        val effortsRaw = r?.optJSONArray("supported_efforts") ?: JSONArray()
        val efforts = ArrayList<String>()
        for (i in 0 until effortsRaw.length()) {
            val e = effortsRaw.optString(i).trim().lowercase()
            if (e.isNotEmpty()) efforts += e
        }
        // Ascending order keeps the slider consistent with the rest of the effort tables
        val ordered = efforts.distinct().sortedBy { rankOf(it) }
        return Caps(
            efforts = ordered,
            mandatory = r?.optBoolean("mandatory", false) ?: false,
            defaultEffort = r?.optString("default_effort", "").orEmpty().trim().lowercase(),
            defaultEnabled = r?.optBoolean("default_enabled", false) ?: false,
            hasReasoning = hasReasoning || r != null || ordered.isNotEmpty()
        )
    }

    private fun rankOf(e: String): Int = RANK.indexOf(e).let { if (it < 0) 99 else it }

    /**
     * Clamp [want] to a tier [caps] accepts.
     *
     * An unsupported tier is a 400 on this vendor, so an unknown value moves to the first
     * tier at or above the wanted rank and falls back to the highest tier the model lists.
     */
    fun clamp(caps: Caps?, want: String): String {
        val w = want.trim().lowercase()
        val list = caps?.efforts.orEmpty()
        if (list.isEmpty()) return w
        if (w in list) return w
        val wantRank = RANK.indexOf(w).let { if (it < 0) RANK.indexOf("medium") else it }
        val up = list.firstOrNull { rankOf(it) >= wantRank }
        return up ?: list.last()
    }

    /** The lowest tier the model accepts, used when a mandatory model cannot be switched off. */
    fun lowest(caps: Caps?, fallback: String): String {
        val list = caps?.efforts.orEmpty()
        if (list.isEmpty()) return fallback
        return list.minByOrNull { rankOf(it) } ?: fallback
    }

    /** Capabilities as a slider table for [Effort], in escalation order. */
    fun levels(caps: Caps?): List<ThinkRules.Level> =
        caps?.efforts.orEmpty().map { ThinkRules.Level(label = it, value = it) }
}
