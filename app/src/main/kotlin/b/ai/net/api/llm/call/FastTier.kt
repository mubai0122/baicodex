/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-27
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.net.api.llm.call

import b.ai.core.cfg.app.Cfg
import org.json.JSONObject

/**
 * Writes the 2x usage tier onto a request for the models that list one.
 *
 * Only the GPT 6 Astra line carries a fast tier: gpt-6.3-astra and gpt-6-astra accept
 * service_tier=fast and bill the same request at twice the standard rate. Older Astra
 * releases and every other model reject the field, and a relay that still refuses it is
 * remembered per venue so later requests from that venue stay clean.
 */
internal object FastTier {

    const val TIER = "fast"

    private val rejected = java.util.Collections.synchronizedSet(HashSet<String>())

    fun apply(body: JSONObject, model: String): Boolean {
        if (!fastTierSend(model, Cfg.fastTier, blocked(model))) return false
        body.put("service_tier", TIER)
        return true
    }

    fun blocked(model: String): Boolean = rejected.contains(key(model))

    fun reject(model: String) {
        rejected.add(key(model))
    }

    fun reset() {
        rejected.clear()
    }

    // The block stays per venue, so another endpoint serving the same model is still tried
    private fun key(model: String): String = Cfg.baseUrl.lowercase() + "|" + model.lowercase()

    fun noteReject(msg: String, body: JSONObject, model: String): Boolean {
        if (!fastTierRejected(msg, body)) return false
        reject(model)
        return true
    }
}

// Every GPT-6 variant that publishes the fast service tier, narrowest names first
private val FAST_MODELS =
    listOf(
        "gpt-6.3-astra",
        "gpt-6.2-astra",
        "gpt-6.2-sol",
        "gpt-6.1-sol",
        "gpt-6.1-terra",
        "gpt-6-astra",
        "gpt-6-sol",
        "gpt-6-luna",
    )

/** Models that accept the 2x fast service tier: the eight GPT-6 variants that publish it */
internal fun fastTierSupported(model: String): Boolean {
    val m = model.trim().lowercase()
    if (m.isBlank()) return false
    return FAST_MODELS.any { m.contains(it) }
}

/** Whether the service tier field has to be written on this request right now */
internal fun fastTierSend(model: String, on: Boolean, blocked: Boolean): Boolean =
    on && !blocked && fastTierSupported(model)

/** Whether an HTTP failure is the venue refusing the service tier field on the body */
internal fun fastTierRejected(msg: String, body: JSONObject): Boolean {
    if (!body.has("service_tier")) return false
    val m = msg.lowercase()
    if (!m.contains("http400") && !m.contains("http422")) return false
    return m.contains("service_tier")
}