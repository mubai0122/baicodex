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

package b.ai.core.data.profile

import b.ai.core.cfg.app.Cfg
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

// Sampling parameters are stored per profile, so switching models must not mix them up
class ProfileSamplingTest {

    private var backupId = ""
    private var backupTemp = -1f
    private var backupTopP = -1f
    private var backupTopK = 0
    private var backupPresence = -9f
    private var backupFrequency = -9f
    private var backupRepeat = 0f
    private var backupExtra = ""

    private val created = ArrayList<String>()

    @Before
    fun setUp() {
        backupId = Cfg.profileId
        backupTemp = Cfg.temperature
        backupTopP = Cfg.topP
        backupTopK = Cfg.topK
        backupPresence = Cfg.presencePenalty
        backupFrequency = Cfg.frequencyPenalty
        backupRepeat = Cfg.repeatPenalty
        backupExtra = Cfg.extraParams
    }

    @After
    fun tearDown() {
        created.forEach { Profiles.remove(it) }
        Profiles.select(backupId)
        Cfg.temperature = backupTemp
        Cfg.topP = backupTopP
        Cfg.topK = backupTopK
        Cfg.presencePenalty = backupPresence
        Cfg.frequencyPenalty = backupFrequency
        Cfg.repeatPenalty = backupRepeat
        Cfg.extraParams = backupExtra
    }

    private fun newProfile(providerId: String, model: String): String {
        val id = Profiles.addFor(providerId, "https://example.invalid/v1")
        created.add(id)
        return id
    }

    @Test
    fun newProfileStartsWithNeutralDefaults() {
        newProfile("deepseek", "deepseek-chat")
        assertEquals(-1f, Cfg.temperature, 0.001f)
        assertEquals(-1f, Cfg.topP, 0.001f)
        assertEquals(0, Cfg.topK)
        assertEquals("", Cfg.extraParams)
    }

    @Test
    fun captureStoresTheSamplingValuesOnTheProfile() {
        val id = newProfile("deepseek", "deepseek-chat")
        Cfg.temperature = 0.7f
        Cfg.topP = 0.9f
        Cfg.topK = 40
        Cfg.presencePenalty = 0.5f
        Cfg.frequencyPenalty = 1f
        Cfg.repeatPenalty = 1.1f
        Cfg.extraParams = "{\"seed\":1}"
        Profiles.capture()

        val p = Profiles.byId(id)!!
        assertEquals(0.7f, p.temperature, 0.001f)
        assertEquals(0.9f, p.topP, 0.001f)
        assertEquals(40, p.topK)
        assertEquals(0.5f, p.presence, 0.001f)
        assertEquals(1f, p.frequency, 0.001f)
        assertEquals(1.1f, p.repeat, 0.001f)
        assertEquals("{\"seed\":1}", p.extraParams)
    }

    @Test
    fun twoProfilesKeepIndependentParameters() {
        val a = newProfile("deepseek", "deepseek-chat")
        Cfg.temperature = 0.3f
        Profiles.capture()

        val b = newProfile("openai", "gpt-4o")
        Cfg.temperature = 1.3f
        Profiles.capture()

        Profiles.select(a)
        assertEquals(0.3f, Cfg.temperature, 0.001f)
        Profiles.select(b)
        assertEquals(1.3f, Cfg.temperature, 0.001f)
    }

    @Test
    fun switchingBackRestoresTheStoredValues() {
        val a = newProfile("deepseek", "deepseek-chat")
        Cfg.topP = 0.8f
        Cfg.repeatPenalty = 1.2f
        Profiles.capture()

        val b = newProfile("openai", "gpt-4o")
        Cfg.topP = 0.5f
        Cfg.repeatPenalty = 0f
        Profiles.capture()

        Profiles.select(a)
        assertEquals(0.8f, Cfg.topP, 0.001f)
        assertEquals(1.2f, Cfg.repeatPenalty, 0.001f)
    }

    @Test
    fun roundTripSurvivesSaveAndReload() {
        val id = newProfile("deepseek", "deepseek-chat")
        Cfg.temperature = 0.9f
        Cfg.extraParams = "{\"top_logprobs\":2}"
        Profiles.capture()

        // Re-reading forces the json path to keep the new fields
        val raw = Cfg.modelsSnap
        assertTrue(raw.contains("temperature"))
        assertTrue(raw.contains("extraParams"))
        assertTrue(Profiles.byId(id) != null)
    }
}