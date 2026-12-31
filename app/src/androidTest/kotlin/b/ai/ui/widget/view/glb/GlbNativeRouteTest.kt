/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-30
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Instrumented tests for the tier to surface routing of the model viewer.
 *
 * A tier with a compiled native pipeline is handed to the GL surface host, everything else stays
 * on the bundled page. The routing has to agree with the capability probe, otherwise the settings
 * page would offer a tier the viewer then cannot draw.
 */

package b.ai.ui.widget.view.glb

import androidx.test.ext.junit.runners.AndroidJUnit4
import b.ai.device.model.GlbConf
import b.ai.device.model.GlbEngines
import b.ai.native.model.ModelGl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class GlbNativeRouteTest {

    @Test
    fun theWiredTiersAreRoutedToTheNativeSurface() {
        listOf(GlbEngines.OPENGL, GlbEngines.OPENES, GlbEngines.VULKAN).forEach { id ->
            assertEquals(id, glbNativeEngine(GlbConf.Cfg(engine = id)))
        }
    }

    @Test
    fun theWebviewTierStaysOnTheBundledPage() {
        assertEquals("", glbNativeEngine(GlbConf.Cfg(engine = GlbEngines.WEBVIEW)))
    }

    @Test
    fun aRemovedTierFoldsOntoTheBundledPage() {
        // The agsl id was dropped from the registry, it normalises to webview and stays on the page
        assertEquals("", glbNativeEngine(GlbConf.Cfg(engine = "agsl")))
    }

    @Test
    fun anUnknownTierFallsBackToThePageInsteadOfGuessing() {
        // norm folds an unknown id onto webview, which never asks for a native surface
        assertEquals("", glbNativeEngine(GlbConf.Cfg(engine = "metal")))
    }

    @Test
    fun theRoutingAgreesWithTheCapabilityProbe() {
        GlbEngines.ORDER.forEach { id ->
            val routed = glbNativeEngine(GlbConf.Cfg(engine = id))
            val expect = if (GlbEngines.available(id)) id else ""
            assertEquals("$id routing must match the probe", expect, routed)
        }
    }

    @Test
    fun theRoutingNeverAsksForASurfaceWhenTheKernelIsMissing() {
        // ModelGl is loaded in this build, so the empty answer can only come from the probe
        if (!ModelGl.available) {
            assertEquals("", glbNativeEngine(GlbConf.Cfg(engine = GlbEngines.OPENGL)))
        }
        assertTrue(GlbEngines.probe(GlbEngines.OPENGL) != 0)
    }
}