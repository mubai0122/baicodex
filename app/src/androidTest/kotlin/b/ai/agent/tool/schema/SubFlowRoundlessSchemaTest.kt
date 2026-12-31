/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-16
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Pins the round budget removal on the model facing side.
 *
 * The sub-agent and workflow loops no longer carry a round limit, so the tool schemas
 * must stop advertising a `rounds` parameter. If one of them ever comes back, the model
 * would start tuning a knob that the runtime ignores, which is exactly the mismatch
 * these cases are here to catch.
 */

package b.ai.agent.tool

import org.json.JSONObject
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Test
import b.ai.agent.tool.schema.params

class SubFlowRoundlessSchemaTest {

    /** Pull one function definition out of the whole tool surface by name */
    private fun definition(name: String): JSONObject? {
        val arr = Tools.allDefinitions()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val f = o.optJSONObject("function") ?: continue
            if (f.optString("name") == name) return f
        }
        return null
    } // one function or null

    /** Parameters table of one tool, null when the tool is missing or has no parameters */
    private fun params(name: String): JSONObject? =
        definition(name)?.optJSONObject("parameters")?.optJSONObject("properties")

    // The sub-agent dispatch must not offer a round budget any more
    @Test
    fun subAgentSchemaDropsRounds() {
        val p = params(Tools.SUB)
        assertNotNull("subagent_run must still be defined", p)
        assertFalse("subagent_run must not expose a rounds parameter", p!!.has("rounds"))
        // The tasks array is the real payload and has to survive the cleanup
        assertNotNull("subagent_run still needs its tasks property", p.optJSONObject("tasks"))
    }

    // Same for the workflow runner: no per-step round budget in the schema
    @Test
    fun flowRunSchemaDropsRounds() {
        val p = params(Tools.FLOW_RUN)
        assertNotNull("flow_run must still be defined", p)
        assertFalse("flow_run must not expose a rounds parameter", p!!.has("rounds"))
        assertNotNull("flow_run still needs its steps property", p.optJSONObject("steps"))
    }

    // Nothing on the whole surface may name the retired knob
    @Test
    fun noToolAdvertisesRoundsAnyMore() {
        val arr = Tools.allDefinitions()
        val offenders = ArrayList<String>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val f = o.optJSONObject("function") ?: continue
            val props = f.optJSONObject("parameters")?.optJSONObject("properties") ?: continue
            if (props.has("rounds")) offenders.add(f.optString("name"))
        }
        assertFalse("these tools still advertise rounds: $offenders", offenders.isNotEmpty())
    } // no leftover knob
}
