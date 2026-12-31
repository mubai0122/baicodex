/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-30 09:55:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Instrumented tests for the model viewer page routing.
 *
 * Both entry pages share one rendering stage, so the host picks the page from the file extension
 * instead of sniffing the bytes inside a single page. The routing, the boot query and the missing
 * file guard are pinned here because they decide what the WebView is pointed at.
 */

package b.ai.ui.widget.view.glb

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import b.ai.device.model.GlbConf
import b.ai.device.model.GlbEngines
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import b.ai.ui.widget.view.previewAssetUrl

@RunWith(AndroidJUnit4::class)
class GlbViewerRouteTest {

    @Test
    fun glbAndGltfFilesLoadTheGltfPage() {
        assertEquals(GLB_VIEWER_ASSET, glbViewerAsset("/sdcard/robot.glb"))
        assertEquals(GLB_VIEWER_ASSET, glbViewerAsset("/sdcard/robot.gltf"))
        assertEquals(GLB_VIEWER_ASSET, glbViewerAsset("/sdcard/ROBOT.GLB"))
    }

    @Test
    fun stlFilesLoadTheStlPage() {
        assertEquals(STL_VIEWER_ASSET, glbViewerAsset("/sdcard/part.stl"))
        assertEquals(STL_VIEWER_ASSET, glbViewerAsset("/sdcard/PART.STL"))
    }

    @Test
    fun aPathWithoutAnExtensionStaysOnTheGltfPage() {
        assertEquals(GLB_VIEWER_ASSET, glbViewerAsset("/sdcard/model"))
        assertEquals(GLB_VIEWER_ASSET, glbViewerAsset(""))
    }

    @Test
    fun bootUrlCarriesTheChosenPageAndTheStoredOptions() {
        val url = glbViewerUrl("/sdcard/part.stl", GlbConf.Cfg())
        assertTrue(url.startsWith(previewAssetUrl(STL_VIEWER_ASSET)))
        assertTrue(url.contains("?bg="))
        assertTrue(url.contains("engine=${GlbEngines.WEBVIEW}"))
    }

    @Test
    fun bootQueryIsExactlyTheStoredQuery() {
        val cfg = GlbConf.Cfg(fov = 60, engine = GlbEngines.VULKAN)
        assertEquals(GlbConf.pageQuery(cfg), glbViewerQuery(cfg))
        // The tier rides the query even before a backend exists, the page only reports it
        assertTrue(glbViewerQuery(cfg).contains("engine=vulkan"))
    }

    @Test
    fun aMissingFileIsReportedInsteadOfOpeningABlankPage() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val gone = File(ctx.cacheDir, "no-such-model-${System.nanoTime()}.glb")
        assertTrue(glbViewerMissing(gone.absolutePath))
    }

    @Test
    fun anExistingFileIsNotReportedAsMissing() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val real = File.createTempFile("model", ".glb", ctx.cacheDir)
        real.writeBytes(ByteArray(8))
        assertFalse(glbViewerMissing(real.absolutePath))
        real.delete()
    }

    @Test
    fun aDirectoryIsNotAReadableModel() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        assertTrue(glbViewerMissing(ctx.cacheDir.absolutePath))
    }
}