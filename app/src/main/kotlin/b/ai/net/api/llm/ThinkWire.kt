/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-18
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Protocol-level thinking control.
 *
 * The model name never decides whether thinking is sent. A user-authored rule ([ThinkRules])
 * still wins when it matches, because it carries the exact field a vendor wants; everything
 * else falls back to the standard field of the protocol in use:
 *  - chat: `reasoning_effort` with `"none"` for off,
 *  - responses: `reasoning.effort` with `"none"` for off.
 *
 * Some relays reject those fields outright. [rejectedBy] spots that specific error and the
 * client retries the request once without any thinking field, remembering the endpoint so
 * later turns do not pay the 400 again.
 */

package b.ai.net.api.llm

import androidx.compose.runtime.mutableStateMapOf
import b.ai.core.misc.state.MainStateMap
import org.json.JSONObject

internal object ThinkWire {

    /** Every field name that carries thinking control on either protocol. */
    val FIELDS = setOf(
        "thinking", "enable_thinking", "reasoning", "reasoning_effort",
        "thinking_budget", "include_thoughts"
    )

    /** Value that asks the server to skip reasoning on both standard protocols. */
    const val NONE = "none"

    /** Error wording that means the parameter was refused, not that the request was wrong. */
    private val PARAM_HINTS = listOf(
        "unsupported", "not support", "unknown", "unrecognized", "invalid",
        "unexpected", "extra", "mandatory", "cannot be disabled",
        "不支持", "无法", "不允许", "未知", "无效"
    )

    /** Endpoints already known to reject thinking fields, keyed by base url and model. */
    private val rejected = java.util.Collections.synchronizedSet(HashSet<String>())

    /**
     * Endpoints whose server keeps reasoning even when the switch is off.
     *
     * Some models (GLM-5.3 and friends) are built to always think and reject any disable
     * value. That cannot be fixed on the wire, so instead of silently pretending the switch
     * worked, the endpoint is remembered here: later requests ask for the lowest effort tier
     * and the UI says the model cannot be turned off.
     */
    private val forcedKeys: MainStateMap<String, Boolean> = MainStateMap()

    /** Stable key for one endpoint plus model pair. */
    fun key(base: String, model: String): String = base.lowercase() + "|" + model.lowercase()

    /** True when [key] already refused a thinking field and should be sent without them. */
    fun skip(key: String): Boolean = rejected.contains(key)

    /** Remember that [key] refuses thinking fields. */
    fun reject(key: String) {
        rejected.add(key)
    }

    /** Drop every remembered rejection, used by tests. */
    fun reset() {
        rejected.clear()
        forcedKeys.clear()
    }

    /** True when the server behind [base]/[model] keeps thinking even with the switch closed. */
    fun forced(base: String, model: String): Boolean = forcedKeys[key(base, model)] == true

    /**
     * Record what one finished reply tells about the endpoint.
     *
     * A reply that still carries reasoning while the switch was off proves the model cannot
     * be turned off; a reply with no reasoning on the same request proves it can, so a stale
     * flag is cleared.
     */
    fun observe(base: String, model: String, think: Boolean, reply: JSONObject) {
        if (think) return
        val k = key(base, model)
        val reason = reply.optString("reasoning_content").ifBlank { reply.optString("reasoning") }
        if (reason.isNotBlank()) {
            forcedKeys[k] = true
        } else {
            forcedKeys.remove(k)
        }
    }

    /**
     * Write thinking control for the chat protocol.
     *
     * A matched user rule wins. Otherwise, when [allowDefault] is on, the standard
     * `reasoning_effort` field is always written, with `"none"` on a closed switch so the
     * server really stops reasoning instead of the UI hiding a trace that still happens.
     *
     * @return true when this function touched [body]
     */
    fun applyChat(
        body: JSONObject,
        model: String,
        think: Boolean,
        level: Int,
        effort: String,
        allowDefault: Boolean,
        forced: Boolean = false,
        lowest: String = NONE,
        openRouter: Boolean = false,
        caps: ThinkCaps.Caps? = null
    ): Boolean {
        if (openRouter) return applyOpenRouter(body, think, effort, forced, lowest, caps)
        if (ThinkRules.apply(body, model, think, level)) return true
        if (!allowDefault) return false
        // A mandatory-thinking model rejects every disable value; asking for its lowest tier is
        // the closest honest result to an "off" switch.
        val value = when {
            think -> effort
            forced -> lowest.ifBlank { NONE }
            else -> NONE
        }
        body.put("reasoning_effort", value)
        return true
    }

    /** Write thinking control for the responses protocol, whose standard field is nested. */
    fun applyResponses(
        body: JSONObject,
        think: Boolean,
        effort: String,
        forced: Boolean = false,
        lowest: String = NONE,
        openRouter: Boolean = false,
        caps: ThinkCaps.Caps? = null
    ) {
        if (openRouter) {
            applyOpenRouter(body, think, effort, forced, lowest, caps)
            return
        }
        val value = when {
            think -> effort
            forced -> lowest.ifBlank { NONE }
            else -> NONE
        }
        body.put("reasoning", JSONObject().put("effort", value))
    }

    /**
     * Write thinking control for an OpenRouter endpoint.
     *
     * OpenRouter unifies reasoning under one top-level `reasoning` object on both protocols.
     * Vendor specific fields (`thinking`, `enable_thinking`) and a bare `reasoning_effort` are
     * rejected or dropped, and a disable value on a mandatory-reasoning model is a hard 400
     * ("Reasoning is mandatory for this endpoint and cannot be disabled"). The only safe way to
     * switch reasoning off is therefore to leave the field out; when the model still reasons
     * (marked mandatory by the catalog or learned from a reply), the lowest tier the model
     * accepts is sent instead, which is the closest honest form of "off".
     *
     * @return true when this function touched [body]
     */
    private fun applyOpenRouter(
        body: JSONObject,
        think: Boolean,
        effort: String,
        forced: Boolean,
        lowest: String,
        caps: ThinkCaps.Caps?
    ): Boolean {
        body.remove("reasoning_effort")
        val want = when {
            think -> effort
            forced || caps?.mandatory == true -> ThinkCaps.lowest(caps, lowest)
            else -> ""
        }
        if (want.isBlank()) {
            body.remove("reasoning")
            return true
        }
        body.put("reasoning", JSONObject().put("effort", ThinkCaps.clamp(caps, want)))
        return true
    }

    /**
     * True when [msg] is a server refusing a thinking field that [body] carries.
     *
     * Both the status and the field name must be visible in the error; a generic failure or a
     * body without thinking fields never triggers the strip-and-retry path.
     */
    fun rejectedBy(msg: String, body: JSONObject): Boolean {
        if (FIELDS.none { body.has(it) }) return false
        val m = msg.lowercase()
        if (!m.contains("http400") && !m.contains("http422")) return false
        if (FIELDS.none { m.contains(it) }) return false
        return PARAM_HINTS.any { m.contains(it) }
    }
}