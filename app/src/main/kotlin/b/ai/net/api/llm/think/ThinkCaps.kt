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

package b.ai.net.api.llm.think

import java.util.concurrent.ConcurrentHashMap
import org.json.JSONArray
import org.json.JSONObject

internal object ThinkCaps {

    class Caps(
        val efforts: List<String>,
        val mandatory: Boolean,
        val defaultEffort: String,
        val defaultEnabled: Boolean,
        val hasReasoning: Boolean,
    ) {

        val usable: Boolean
            get() = hasReasoning || efforts.isNotEmpty()
    }

    private val RANK = listOf("none", "minimal", "low", "medium", "high", "xhigh", "max")

    private val cache = ConcurrentHashMap<String, Caps>()

    // Venue proof: an effort tier this endpoint already accepted for the model, learned at runtime
    private val proven = ConcurrentHashMap<String, MutableSet<String>>()

    private val fetchedAt = ConcurrentHashMap<String, Long>()

    // Bases whose catalog carried no reasoning metadata at all, so they are not refetched
    private val barren = java.util.Collections.synchronizedSet(HashSet<String>())

    private const val REFRESH_MS = 5 * 60 * 1000L

    private val REASONING_PARAMS = setOf("reasoning", "include_reasoning", "reasoning_effort")

    // Endpoint and path suffixes are stripped so the same venue always maps to one cache key
    private fun normBase(base: String): String =
        base.trim()
            .trimEnd('/')
            .lowercase()
            .removeSuffix("/chat/completions")
            .removeSuffix("/responses")
            .trimEnd('/')

    private fun key(base: String, model: String): String =
        normBase(base) + "|" + model.trim().lowercase()

    fun isOpenRouter(base: String): Boolean = normBase(base).contains("openrouter.ai")

    fun learn(base: String, map: Map<String, Caps>) {
        val b = normBase(base)
        map.forEach { (model, caps) -> cache[key(b, model)] = caps }
        fetchedAt[b] = System.currentTimeMillis()
        // A catalog without a single effort ladder tells us nothing, so stop probing that venue
        if (map.values.none { it.efforts.isNotEmpty() }) barren.add(b) else barren.remove(b)
    }

    fun get(base: String, model: String): Caps? = cache[key(base, model)]

    // Remember a tier the endpoint really accepted, so a relay without any catalog metadata still
    // ends up with a ladder taken from live evidence instead of a guessed one
    fun noteAccepted(base: String, model: String, effort: String) {
        val e = effort.trim().lowercase()
        if (e.isEmpty() || e == "none") return
        proven.computeIfAbsent(key(base, model)) { ConcurrentHashMap.newKeySet() }.add(e)
    }

    fun provenEfforts(base: String, model: String): List<String> =
        proven[key(base, model)].orEmpty().distinct().sortedBy { rankOf(it) }

    // A catalog that publishes no ladder at all is not worth probing again
    fun isBarren(base: String): Boolean = barren.contains(normBase(base))

    // Tiers the endpoint itself published for the model, the strongest evidence available
    fun published(base: String, model: String): List<String> =
        cache[key(base, model)]?.efforts.orEmpty()

    // Caps rebuilt from the tiers this venue already accepted live, null when it accepted none
    fun proofCaps(base: String, model: String): Caps? {
        val live = provenEfforts(base, model)
        if (live.isEmpty()) return null
        val hit = cache[key(base, model)]
        return Caps(
            efforts = live,
            mandatory = hit?.mandatory ?: false,
            defaultEffort = hit?.defaultEffort.orEmpty(),
            defaultEnabled = hit?.defaultEnabled ?: false,
            hasReasoning = true,
        )
    }

    // Caps the wire layer may clamp against: the published ladder when there is one, else the ladder
    // rebuilt from the tiers this venue already accepted live
    fun resolved(base: String, model: String): Caps? {
        val hit = cache[key(base, model)]
        if (hit != null && hit.efforts.isNotEmpty()) return hit
        return proofCaps(base, model) ?: hit
    }

    // Combined ladder for a model: the tiers a venue publishes win outright, otherwise the family
    // ladder is extended by the tiers this venue already accepted live, both in escalation order
    fun ladder(base: String, model: String, family: List<String> = emptyList()): List<String> {
        val pub = published(base, model)
        if (pub.isNotEmpty()) return pub
        val live = provenEfforts(base, model)
        if (live.isEmpty()) return family
        return (family + live)
            .map { it.trim().lowercase() }
            .filter { it.isNotEmpty() }
            .distinct()
            .sortedBy { rankOf(it) }
    }

    fun claimFetch(base: String, now: Long = System.currentTimeMillis()): Boolean {
        val b = normBase(base)
        if (barren.contains(b)) return false
        val last = fetchedAt[b] ?: 0L
        if (now - last < REFRESH_MS) return false
        fetchedAt[b] = now
        return true
    }

    fun reset() {
        cache.clear()
        fetchedAt.clear()
        barren.clear()
        proven.clear()
    }

    fun parse(raw: String): Map<String, Caps> {
        val out = HashMap<String, Caps>()
        val obj = runCatching { JSONObject(raw) }.getOrNull() ?: return out
        val arr = obj.optJSONArray("data") ?: obj.optJSONArray("models") ?: return out
        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            val id =
                item.optString("id").ifBlank {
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

        val ordered = efforts.distinct().sortedBy { rankOf(it) }
        return Caps(
            efforts = ordered,
            mandatory = r?.optBoolean("mandatory", false) ?: false,
            defaultEffort = r?.optString("default_effort", "").orEmpty().trim().lowercase(),
            defaultEnabled = r?.optBoolean("default_enabled", false) ?: false,
            hasReasoning = hasReasoning || r != null || ordered.isNotEmpty(),
        )
    }

    private fun rankOf(e: String): Int = RANK.indexOf(e).let { if (it < 0) 99 else it }

    fun clamp(caps: Caps?, want: String): String {
        val w = want.trim().lowercase()
        val list = caps?.efforts.orEmpty()
        if (list.isEmpty()) return w
        if (w in list) return w
        val wantRank = RANK.indexOf(w).let { if (it < 0) RANK.indexOf("medium") else it }
        val up = list.firstOrNull { rankOf(it) >= wantRank }
        return up ?: list.last()
    }

    fun lowest(caps: Caps?, fallback: String): String {
        val list = caps?.efforts.orEmpty()
        if (list.isEmpty()) return fallback
        return list.minByOrNull { rankOf(it) } ?: fallback
    }

    fun levels(caps: Caps?): List<ThinkRules.Level> =
        caps?.efforts.orEmpty().map { ThinkRules.Level(label = it, value = it) }
}