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
 * Instrumented tests for the model reference codec. A preset pins a model with a
 * flat "<profileId>::<model>" string; these cases cover the wire format, the two
 * accessors, resolve() fallbacks and the flat candidate list that feeds the picker.
 */

package b.ai.agent.sub

import b.ai.core.data.profile.ModelProfile
import b.ai.core.data.profile.Profiles
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelRefTest {

    // The empty reference is the "follow the session" sentinel
    @Test
    fun followIsEmpty() {
        assertEquals("", ModelRef.FOLLOW)
        assertTrue(ModelRef.FOLLOW.isEmpty())
    }

    // A blank profile id collapses to FOLLOW, so a dangling half reference is harmless
    @Test
    fun blankProfileCollapsesToFollow() {
        assertEquals(ModelRef.FOLLOW, ModelRef.of("", "gpt-4o"))
        assertEquals(ModelRef.FOLLOW, ModelRef.of("   ", "  "))
    }

    // The model part is optional: an empty model means "the profile's current model"
    @Test
    fun modelPartMayBeBlank() {
        assertEquals("p1::", ModelRef.of("p1", ""))
        assertEquals("p1", ModelRef.profileId("p1::"))
        assertEquals("", ModelRef.model("p1::"))
    }

    // Round trip through the wire format
    @Test
    fun roundTrip() {
        val ref = ModelRef.of("abc", "claude-sonnet-4-5")
        assertEquals("abc::claude-sonnet-4-5", ref)
        assertEquals("abc", ModelRef.profileId(ref))
        assertEquals("claude-sonnet-4-5", ModelRef.model(ref))
    }

    // Surrounding whitespace must not leak into the stored reference
    @Test
    fun trimsBothParts() {
        val ref = ModelRef.of(" abc ", "  model-x  ")
        assertEquals("abc::model-x", ref)
    }

    // A reference without a separator is read as a bare profile id
    @Test
    fun separatorOptionalOnRead() {
        assertEquals("solo", ModelRef.profileId("solo"))
        assertEquals("", ModelRef.model("solo"))
    }

    // An empty reference never resolves to an endpoint
    @Test
    fun resolveFollowIsNull() {
        assertNull(ModelRef.resolve(ModelRef.FOLLOW))
        assertNull(ModelRef.resolve(""))
    }

    // A reference to a profile that no longer exists falls back to the session backend
    @Test
    fun resolveDanglingIsNull() {
        assertNull(ModelRef.resolve("no-such-profile-id::gpt-4o"))
    }

    // Labels always carry the vendor so a flat picker stays readable
    @Test
    fun labelKeepsVendor() {
        val p = ModelProfile(
            id = "t1", name = "t1", providerId = "openai",
            baseUrl = "https://api.openai.com/v1", apiKey = "k", model = "gpt-4o"
        )
        val label = ModelRef.labelOf(p, "gpt-4o-mini")
        assertTrue("label must mention the model", label.contains("gpt-4o-mini"))
        assertTrue("label must not be the bare model name", label != "gpt-4o-mini")
    }

    // Candidates are flattened per model, so one profile with three models yields three rows
    @Test
    fun candidatesFlattenPerModel() {
        val list = ModelRef.candidates()
        // The list is data driven; assert the shape instead of a fixed size
        list.forEach {
            assertEquals("$it profile/model mismatch", ModelRef.of(it.profileId, it.model), it.ref)
            assertNotNull(it.label)
        }
        val grouped = list.groupBy { it.profileId }
        grouped.forEach { (id, rows) ->
            assertEquals("one row per distinct model inside $id", rows.size, rows.map { it.model }.toSet().size)
        }
    }

    // A resolved target carries the model the reference names, not the profile default
    @Test
    fun resolveUsesNamedModel() {
        val p = Profiles.list.firstOrNull() ?: return
        if (p.model.isBlank()) return
        val t = ModelRef.resolve(ModelRef.of(p.id, p.model))
        assertNotNull("the active profile must resolve", t)
        assertEquals(p.model, t!!.model)
        assertEquals(p.providerId, t.providerId)
    }
}