/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-01 14:05:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Hard failure rules for model tool calls: truncated or malformed arguments are
 * always reported as failures and never executed.
 *
 * Background: when arguments are cut at the output limit they become broken JSON.
 * The old code silently degraded a parse failure into an empty object, which meant
 * running tools with wrong arguments (write_file writing empty content,
 * delete_file hitting a default path). Both the protocol layer (LlmClient) and the
 * execution layer (Agent) share these rules.
 *
 * Every user visible string goes through the string resources, so the failure text
 * follows the app language instead of leaking Chinese into a French or English UI.
 */

package b.ai.net.api.llm

import b.ai.App
import b.ai.R
import org.json.JSONArray
import org.json.JSONObject

object CallGuard {
    /**
     * Validates the tool calls of one model turn.
     * @param calls normalized tool_calls, each function.arguments is a JSON string
     * @param truncated upstream explicitly reported the generation was cut
     * @param why truncation reason, appended so the user knows which limit to raise
     * @return null when everything is valid, otherwise the failure reason
     */
    fun check(calls: JSONArray?, truncated: Boolean, why: String = ""): String? {
        val n = calls?.length() ?: 0
        // Only report a truncation failure when this turn really carries tool calls:
        // a truncated plain text answer is normal and must not fail the whole turn.
        if (truncated && n > 0) {
            return tx(R.string.cg_trunc_title) +
                (if (why.isNotBlank()) tx(R.string.cg_trunc_why, why) else "") +
                tx(R.string.cg_trunc_body, n) + "\n" +
                tx(R.string.cg_trunc_hint)
        } //truncated
        if (calls == null) return null
        for (i in 0 until calls.length()) {
            val fn = calls.optJSONObject(i)?.optJSONObject("function") ?: continue
            val name = fn.optString("name").ifBlank { "?" }
            val a = fn.optString("arguments", "").trim()
            if (a.isEmpty()) continue //no-arg tool: an empty string is valid
            if (runCatching { JSONObject(a) }.isFailure) {
                return tx(R.string.cg_bad_title, name) + tx(R.string.cg_bad_body, a.take(300))
            } //broken arguments
        } //one by one
        return null
    } //tool call hard validation

    /** Whether a single arguments string can be executed safely. */
    fun argsOk(args: String): Boolean = runCatching { JSONObject(args) }.isSuccess

    /** Reply text for one call with broken arguments: carries the raw snippet so the model can fix itself. */
    fun badArgsText(name: String, args: String): String =
        tx(R.string.cg_bad_args, name, args.take(300))

    /** Resolve one string resource; an unresolved resource returns empty instead of throwing. */
    private fun tx(id: Int, vararg args: Any): String = try {
        App.self.getString(id, *args)
    } catch (e: Exception) {
        ""
    } //localized text
} //tool call hard failure rules