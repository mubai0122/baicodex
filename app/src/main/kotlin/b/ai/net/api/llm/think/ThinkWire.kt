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

package b.ai.net.api.llm.think

import b.ai.core.misc.state.MainStateMap
import org.json.JSONObject

internal object ThinkWire {

    val FIELDS =
        setOf(
            "thinking",
            "enable_thinking",
            "reasoning",
            "reasoning_effort",
            "thinking_budget",
            "include_thoughts",
        )

    const val NONE = "none"

    private val PARAM_HINTS =
        listOf(
            "unsupported",
            "not support",
            "unknown",
            "unrecognized",
            "invalid",
            "unexpected",
            "extra",
            "mandatory",
            "cannot be disabled",
            "不支持",
            "无法",
            "不允许",
            "未知",
            "无效",
        )

    private val rejected = java.util.Collections.synchronizedSet(HashSet<String>())

    private val forcedKeys: MainStateMap<String, Boolean> = MainStateMap()

    fun key(base: String, model: String): String = base.lowercase() + "|" + model.lowercase()

    fun skip(key: String): Boolean = rejected.contains(key)

    fun reject(key: String) {
        rejected.add(key)
    }

    fun reset() {
        rejected.clear()
        forcedKeys.clear()
    }

    fun forced(base: String, model: String): Boolean = forcedKeys[key(base, model)] == true

    // Persistent reason mode: the endpoint owns the budget, so every thinking field has to go
    // away instead of carrying a tier. Anything already placed on the body is dropped as well.
    fun omit(body: JSONObject) {
        FIELDS.forEach { body.remove(it) }
    }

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
        caps: ThinkCaps.Caps? = null,
        persistent: Boolean = false,
    ): Boolean {
        // Persistent mode carries no tier at all, so no rule and no default may write one
        if (persistent) {
            omit(body)
            return true
        }
        if (openRouter) return applyOpenRouter(body, think, effort, forced, lowest, caps)
        if (ThinkRules.apply(body, model, think, level)) return true
        if (!allowDefault) return false

        val value =
            when {
                think -> effort
                forced -> lowest.ifBlank { NONE }
                else -> NONE
            }
        body.put("reasoning_effort", value)
        return true
    }

    fun applyResponses(
        body: JSONObject,
        think: Boolean,
        effort: String,
        forced: Boolean = false,
        lowest: String = NONE,
        openRouter: Boolean = false,
        caps: ThinkCaps.Caps? = null,
        persistent: Boolean = false,
    ) {
        // Persistent mode on the responses protocol also omits the reasoning object entirely
        if (persistent) {
            omit(body)
            return
        }
        if (openRouter) {
            applyOpenRouter(body, think, effort, forced, lowest, caps)
            return
        }
        val value =
            when {
                think -> effort
                forced -> lowest.ifBlank { NONE }
                else -> NONE
            }
        body.put("reasoning", JSONObject().put("effort", value))
    }

    private fun applyOpenRouter(
        body: JSONObject,
        think: Boolean,
        effort: String,
        forced: Boolean,
        lowest: String,
        caps: ThinkCaps.Caps?,
    ): Boolean {
        body.remove("reasoning_effort")
        val want =
            when {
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

    fun rejectedBy(msg: String, body: JSONObject): Boolean {
        if (FIELDS.none { body.has(it) }) return false
        val m = msg.lowercase()
        if (!m.contains("http400") && !m.contains("http422")) return false
        if (FIELDS.none { m.contains(it) }) return false
        return PARAM_HINTS.any { m.contains(it) }
    }
}