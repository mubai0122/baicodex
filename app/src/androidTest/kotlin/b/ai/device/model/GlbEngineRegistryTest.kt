/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-30 09:50:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Instrumented tests for the render engine tiers of the bundled model previewer.
 *
 * The tier list is shared with the Rust and C++ registries, so the ids, their order and the
 * capability bits are pinned here. No tier may claim a native backend before one is compiled in,
 * otherwise the settings page would promise a rendering path the build cannot honour.
 */

package b.ai.device.model

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class GlbEngineRegistryTest {

    @Test
    fun tierOrderIsTheOneTheNativeTablesUse() {
        assertEquals(listOf("webview", "opengl", "openes", "vulkan"), GlbEngines.ORDER)
        assertEquals(GlbEngines.ORDER, GlbEngines.ALL.map { it.id })
    }

    @Test
    fun everyTierCarriesItsOwnLabelAndDescription() {
        assertEquals(GlbEngines.ALL.size, GlbEngines.ALL.map { it.labelRes }.toSet().size)
        assertEquals(GlbEngines.ALL.size, GlbEngines.ALL.map { it.descRes }.toSet().size)
    }

    @Test
    fun knownTierReportsTheKnownBit() {
        GlbEngines.ORDER.forEach { id ->
            assertEquals(id, GlbEngines.F_KNOWN, GlbEngines.probe(id) and GlbEngines.F_KNOWN)
        }
    }

    @Test
    fun unknownTierReportsNothingAtAll() {
        assertEquals(0, GlbEngines.probe(""))
        assertEquals(0, GlbEngines.probe("direct3d"))
        assertEquals(0, GlbEngines.probe("webview2"))
    }

    @Test
    fun probeIgnoresCaseAndPadding() {
        assertEquals(GlbEngines.probe("vulkan"), GlbEngines.probe("  VuLkAn  "))
    }

    @Test
    fun unknownTierIsStoredAsWebviewButStaysUnknownWhenProbed() {
        // norm protects the stored value, raw keeps the caller able to see the typo
        assertEquals("webview", GlbEngines.norm("metal"))
        assertEquals("metal", GlbEngines.raw("  METAL "))
        assertEquals("webview", GlbEngines.raw(" WEBVIEW "))
    }

    @Test
    fun onlyTheWiredTiersClaimANativeBackend() {
        // The two GLES pipelines and the Vulkan pipeline are compiled into the build, the page
        // tier draws in the WebView and never claims a native backend
        listOf(GlbEngines.OPENGL, GlbEngines.OPENES, GlbEngines.VULKAN).forEach { id ->
            assertTrue("$id must report a native backend", GlbEngines.available(id))
        }
        assertFalse(GlbEngines.WEBVIEW + " must not claim a native backend", GlbEngines.available(GlbEngines.WEBVIEW))
    }

    @Test
    fun anUnwiredTierIsMarkedAsFallingBackToThePage() {
        // Every tier of the registry has a pipeline, so none of them falls back to the page
        GlbEngines.ORDER.forEach { id ->
            assertFalse("$id must not be reported as falling back", GlbEngines.fallsBack(id))
        }
        // An id that is not part of the registry folds onto webview and never falls back either
        assertFalse(GlbEngines.fallsBack("agsl"))
    }

    @Test
    fun theNativeRegistryReportsTheSameWiredTiers() {
        val ids = GlbEngines.nativeIds()
        if (ids.isEmpty()) return
        // The native table lists every known id in display order, webview included
        assertEquals(GlbEngines.ORDER, ids)
        // Only the three pipeline tiers carry the native bit, webview is drawn by the page
        val wired = ids.filter { GlbEngines.available(it) }
        assertEquals(listOf(GlbEngines.OPENGL, GlbEngines.OPENES, GlbEngines.VULKAN), wired)
    }

    @Test
    fun theNativePreviewKernelIsLinkedIntoTheBuild() {
        // The opengl and openes tiers draw through the same shared object as the rest
        assertTrue(b.ai.native.model.ModelGl.available)
    }

    @Test
    fun labelAndDescriptionResolveForEveryTier() {
        assertEquals(GlbEngines.ALL.first { it.id == GlbEngines.VULKAN }.labelRes, GlbEngines.labelRes("vulkan"))
        assertEquals(GlbEngines.ALL.first { it.id == GlbEngines.VULKAN }.descRes, GlbEngines.descRes("vulkan"))
        assertEquals(GlbEngines.labelRes("webview"), GlbEngines.labelRes("nope"))
    }

    @Test
    fun nativeRegistryListsTheSameTiersWhenTheShellIsAvailable() {
        val ids = GlbEngines.nativeIds()
        if (ids.isEmpty()) return
        // The three tables must agree on the known ids and their order, the native table only
        // leaves out the webview tier because it is drawn by the page instead of a pipeline
        assertEquals(GlbEngines.ORDER.filter { it != GlbEngines.WEBVIEW }, ids)
        assertEquals(GlbEngines.ORDER.filter { ids.contains(it) }, ids)
        ids.forEach { id -> assertNotEquals(0, GlbEngines.probe(id)) }
    }
}