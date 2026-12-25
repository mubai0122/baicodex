/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-24
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Instrumented tests for the glb viewer tool state and the bundled asset origin.
 *
 * The drawer owns the switches and serialises them into one json payload the page applies, so the
 * payload keys and their clamping are pinned here together with the assets route that serves the
 * viewer page without touching the network.
 */

package b.ai.ui.widget

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class GlbToolsJsonTest {

    @Test
    fun defaultToolsTurnEveryHelperOff() {
        val o = JSONObject(glbToolsJson(GlbTools()))
        assertFalse(o.getBoolean("grid"))
        assertFalse(o.getBoolean("axes"))
        assertFalse(o.getBoolean("plane"))
        assertFalse(o.getBoolean("wire"))
        assertFalse(o.getBoolean("clip"))
        assertFalse(o.getBoolean("flat"))
        assertEquals(0.0, o.getDouble("explode"), 0.0001)
        assertEquals(0.5, o.getDouble("clipPos"), 0.0001)
    }

    @Test
    fun switchesSurviveTheRoundTrip() {
        val t = GlbTools(grid = true, axes = true, plane = true, wire = true, clip = true, flat = true)
        val o = JSONObject(glbToolsJson(t))
        listOf("grid", "axes", "plane", "wire", "clip", "flat").forEach {
            assertTrue("$it must stay on", o.getBoolean(it))
        }
    }

    @Test
    fun payloadCarriesExactlyTheKeysThePageReads() {
        val o = JSONObject(glbToolsJson(GlbTools()))
        assertEquals(
            setOf("grid", "axes", "plane", "wire", "clip", "clipPos", "explode", "flat"),
            o.keys().asSequence().toSet(),
        )
    }

    @Test
    fun sliderValuesAreClampedToUnitRange() {
        val low = JSONObject(glbToolsJson(GlbTools(clipPos = -2f, explode = -1f)))
        assertEquals(0.0, low.getDouble("clipPos"), 0.0001)
        assertEquals(0.0, low.getDouble("explode"), 0.0001)
        val high = JSONObject(glbToolsJson(GlbTools(clipPos = 3f, explode = 9f)))
        assertEquals(1.0, high.getDouble("clipPos"), 0.0001)
        assertEquals(1.0, high.getDouble("explode"), 0.0001)
    }

    @Test
    fun viewerPageIsServedFromTheBundledAssets() {
        val res = previewResponse(previewAssetUrl(GLB_VIEWER_ASSET), null)
        assertNotNull("bundled viewer page must answer", res)
        assertEquals(200, res!!.statusCode)
        assertEquals("text/html", res.mimeType)
        res.data?.close()
    }

    @Test
    fun assetRouteRejectsTraversal() {
        val res = previewResponse("https://preview.local${PREVIEW_ASSET_PREFIX}../secret", null)
        assertNotNull(res)
        assertEquals(404, res!!.statusCode)
    }

    @Test
    fun missingAssetAnswersNotFound() {
        val res = previewResponse(previewAssetUrl("preview/glb/nope.html"), null)
        assertNotNull(res)
        assertEquals(404, res!!.statusCode)
    }
}
