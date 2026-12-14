/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-12
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Instrumented tests for the six runtime knobs a sub-agent preset now carries:
 * pinned model, round budget, temperature, thinking effort, per-call timeout and
 * queue weight. Every knob defaults to "follow the session"; these cases pin the
 * clamping rules in add(), the copy semantics of duplicate() and the timeout
 * override that lets a preset beat both the global setting and the model value.
 */

package b.ai.agent.sub

import androidx.test.platform.app.InstrumentationRegistry
import b.ai.agent.tool.Tools
import b.ai.core.cfg.app.Cfg
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class AgentPresetKnobsTest {

    private val created = ArrayList<String>()

    @Before
    fun setUp() {
        AgentPresets.init(InstrumentationRegistry.getInstrumentation().targetContext)
    }

    @After
    fun tearDown() {
        // Only drop what this suite created, the seeded presets must survive
        created.forEach { AgentPresets.remove(it) }
    }

    // A brand new preset must behave exactly like the generic sub-agent
    @Test
    fun defaultsFollowTheSession() {
        val p = add()
        assertEquals(ModelRef.FOLLOW, p!!.modelRef)
        assertEquals(0, p.rounds)
        assertEquals(-1f, p.temperature, 0f)
        assertEquals("", p.thinkEffort)
        assertEquals(0, p.timeoutSec)
        assertEquals("", p.weight)
        assertFalse(p.pinned)
    }

    // Every knob is clamped on write, so the UI can never persist an unusable value
    @Test
    fun knobsAreClampedOnAdd() {
        val p = add(rounds = 999, temperature = 5f, timeoutSec = 999999, weight = "urgent")
        assertEquals(SubAgents.MAX_ROUNDS, p!!.rounds)
        assertEquals(2f, p.temperature, 0f)
        assertEquals(86400, p.timeoutSec)
        assertEquals("an unknown weight is dropped", "", p.weight)
    }

    // A negative temperature is the "follow" sentinel and must stay negative
    @Test
    fun negativeTemperatureStaysFollow() {
        val p = add(temperature = -0.5f)
        assertEquals(-1f, p!!.temperature, 0f)
    }

    // Only the two documented weights survive, and they round trip
    @Test
    fun weightAcceptsKnownValues() {
        assertEquals("high", add(weight = "high")!!.weight)
        assertEquals("low", add(weight = "low")!!.weight)
    }

    // A pinned model turns the preset into a self-contained endpoint
    @Test
    fun pinnedModelIsDetected() {
        val p = add(modelRef = ModelRef.of("some-profile", "some-model"))
        assertTrue(p!!.pinned)
        assertEquals("some-profile", ModelRef.profileId(p.modelRef))
        assertEquals("some-model", ModelRef.model(p.modelRef))
    }

    // Editing a preset must persist the knobs, not just the text fields
    @Test
    fun updateKeepsKnobs() {
        val p = add()!!
        AgentPresets.update(
            p.copy(rounds = 9, temperature = 0.3f, thinkEffort = "low", timeoutSec = 120, weight = "high")
        )
        val back = AgentPresets.byId(p.id)!!
        assertEquals(9, back.rounds)
        assertEquals(0.3f, back.temperature, 0.0001f)
        assertEquals("low", back.thinkEffort)
        assertEquals(120, back.timeoutSec)
        assertEquals("high", back.weight)
    }

    // Duplicate must copy every knob, otherwise a tuned preset loses its tuning on copy
    @Test
    fun duplicateCopiesKnobs() {
        val src = add(rounds = 3, temperature = 0.7f, thinkEffort = "medium", timeoutSec = 60, weight = "low")!!
        val copy = AgentPresets.duplicate(src.id)!!
        created += copy.id
        assertEquals(src.rounds, copy.rounds)
        assertEquals(src.temperature, copy.temperature, 0.0001f)
        assertEquals(src.thinkEffort, copy.thinkEffort)
        assertEquals(src.timeoutSec, copy.timeoutSec)
        assertEquals(src.weight, copy.weight)
        assertEquals(src.modelRef, copy.modelRef)
    }

    // A blank name is refused, matching the sheet's own validation
    @Test
    fun blankNameIsRefused() {
        assertNull(AgentPresets.add("  ", "", listOf(Tools.READ), "", false))
    }

    // A preset timeout must win over both the global default and the model value
    @Test
    fun presetTimeoutBeatsGlobalAndModel() {
        val secBefore = Cfg.toolTimeoutSec
        val followBefore = Cfg.toolTimeoutFollowAi
        try {
            val pin = 60
            // This is exactly what exec() builds before handing the args to the watchdog
            val runArgs = JSONObject().put(Tools.TIMEOUT_PIN_KEY, pin)
            // Follow flag off, global 180: the pin still wins because it is a user decision
            Cfg.toolTimeoutSec = 180
            Cfg.toolTimeoutFollowAi = false
            assertEquals(pin, Tools.timeoutFor(runArgs))
            // Follow flag on, global 180: the pin still wins
            Cfg.toolTimeoutFollowAi = true
            assertEquals(pin, Tools.timeoutFor(runArgs))
            // Global unlimited: the pin still wins
            Cfg.toolTimeoutSec = 0
            assertEquals(pin, Tools.timeoutFor(runArgs))
            // The knob itself never reaches the tool implementation
            assertFalse(Tools.stripTimeout(runArgs).has(Tools.TIMEOUT_PIN_KEY))
        } finally {
            Cfg.toolTimeoutSec = secBefore
            Cfg.toolTimeoutFollowAi = followBefore
        }
    }

    // Without a pin the old three way rule still applies
    @Test
    fun noPinKeepsGlobalRules() {
        val secBefore = Cfg.toolTimeoutSec
        val followBefore = Cfg.toolTimeoutFollowAi
        try {
            Cfg.toolTimeoutSec = 180
            Cfg.toolTimeoutFollowAi = false
            assertEquals(180, Tools.timeoutFor(JSONObject().put(Tools.TIMEOUT_KEY, 60)))
            Cfg.toolTimeoutFollowAi = true
            assertEquals(60, Tools.timeoutFor(JSONObject().put(Tools.TIMEOUT_KEY, 60)))
            assertEquals(180, Tools.timeoutFor(JSONObject()))
        } finally {
            Cfg.toolTimeoutSec = secBefore
            Cfg.toolTimeoutFollowAi = followBefore
        }
    }

    // Helper: create one preset and remember it for cleanup
    private fun add(
        rounds: Int = 0,
        temperature: Float = -1f,
        thinkEffort: String = "",
        timeoutSec: Int = 0,
        weight: String = "",
        modelRef: String = ModelRef.FOLLOW
    ): AgentPreset? {
        val name = "knob-" + System.nanoTime()
        val p = AgentPresets.add(
            name, "test", listOf(Tools.READ), "", false,
            modelRef, rounds, temperature, thinkEffort, timeoutSec, weight
        )
        if (p != null) created += p.id
        return p
    }
}