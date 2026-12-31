/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-21 09:05:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Instrumented tests for the AI concurrent summary model resolver. Covers the blank reference
 * following the session endpoint, a dangling reference falling back instead of half resolving,
 * the pinned reference resolving its named model and the storage round trip.
 */

package b.ai.core.model.chat

import b.ai.agent.sub.ModelRef
import b.ai.core.cfg.app.Cfg
import b.ai.core.data.profile.Profiles
import b.ai.core.plugin.skill.Providers
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import b.ai.core.model.chat.aux.AiSumModel

class AiSumModelTest {

    // Blank reference means follow the session: nothing is pinned and nothing resolves
    @Test
    fun blankRefFollowsSession() {
        val saved = Cfg.aiSumRef
        try {
            AiSumModel.setRef(ModelRef.FOLLOW)
            assertEquals("", AiSumModel.ref())
            assertNull(AiSumModel.target())
            assertFalse(AiSumModel.pinned())
            assertNull(AiSumModel.label())
        } finally {
            Cfg.aiSumRef = saved
        }
    }

    // With no pin the resolved tuple is the live session endpoint, field by field
    @Test
    fun connFallsBackToSession() {
        val saved = Cfg.aiSumRef
        try {
            AiSumModel.setRef(ModelRef.FOLLOW)
            assertArrayEquals(
                arrayOf(Cfg.baseUrl, Cfg.apiKey, Cfg.providerId, Cfg.model, Cfg.modelProtocol),
                AiSumModel.conn()
            )
        } finally {
            Cfg.aiSumRef = saved
        }
    }

    // A dangling reference behaves like follow instead of crashing or half resolving
    @Test
    fun danglingRefFallsBackToSession() {
        val saved = Cfg.aiSumRef
        try {
            AiSumModel.setRef("no-such-profile-id::gpt-4o")
            assertNull(AiSumModel.target())
            assertFalse(AiSumModel.pinned())
            assertEquals(Cfg.model, AiSumModel.conn()[3])
        } finally {
            Cfg.aiSumRef = saved
        }
    }

    // setRef trims the input and the value survives a read back
    @Test
    fun setRefTrimsAndRoundTrips() {
        val saved = Cfg.aiSumRef
        try {
            AiSumModel.setRef("  p1::gpt-4o  ")
            assertEquals("p1::gpt-4o", AiSumModel.ref())
            assertEquals("p1", ModelRef.profileId(AiSumModel.ref()))
            assertEquals("gpt-4o", ModelRef.model(AiSumModel.ref()))
        } finally {
            Cfg.aiSumRef = saved
        }
    }

    // A pinned reference resolves to the profile endpoint and the named model
    @Test
    fun pinnedResolvesNamedModel() {
        val p = Profiles.list.firstOrNull { it.model.isNotBlank() } ?: return
        val saved = Cfg.aiSumRef
        try {
            AiSumModel.setRef(ModelRef.of(p.id, p.model))
            val t = AiSumModel.target()
            assertNotNull("the pinned profile must resolve", t)
            assertEquals(p.model, t!!.model)
            assertEquals(p.providerId, t.providerId)
            assertEquals(p.baseUrl, AiSumModel.conn()[0])
            assertTrue(AiSumModel.pinned())
            assertNotNull(AiSumModel.label())
        } finally {
            Cfg.aiSumRef = saved
        }
    }

    // The auth style follows the resolved provider, both pinned and following the session
    @Test
    fun authFollowsResolvedProvider() {
        val p = Profiles.list.firstOrNull { it.model.isNotBlank() } ?: return
        val saved = Cfg.aiSumRef
        try {
            AiSumModel.setRef(ModelRef.FOLLOW)
            assertEquals(Providers.byId(Cfg.providerId).auth, AiSumModel.auth())
            AiSumModel.setRef(ModelRef.of(p.id, p.model))
            assertEquals(Providers.byId(p.providerId).auth, AiSumModel.auth())
        } finally {
            Cfg.aiSumRef = saved
        }
    }
}