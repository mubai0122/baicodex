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
 * Instrumented tests for the bundled gltf viewer page and its shared render stage.
 *
 * The page has to survive a WebView compositor that drops gpu texture layers, so the stage keeps
 * an opaque gl context, hides the gl canvas behind a plain 2d mirror and copies every rendered
 * frame into that mirror. The stage is shared with the stl page, so the source is read as the
 * three assets one page load really runs: boot, stage and the gltf entry script.
 */

package b.ai.ui.widget.view.glb

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.ui.widget.view.previewAssetUrl
import b.ai.ui.widget.view.previewResponse

@RunWith(AndroidJUnit4::class)
class GlbViewerPageTest {

    // Reads one bundled asset through the same route the WebView uses
    private fun asset(path: String): String {
        val res = previewResponse(previewAssetUrl(path), null)
        if (res == null) throw AssertionError("asset must be served: $path")
        return res.data!!.bufferedReader().use { it.readText() }
    }

    // Boot, stage and the gltf entry script concatenated, the three files one page load runs
    private fun page(): String =
        asset("preview/core/boot.js") + "\n" + asset("preview/core/stage.js") + "\n" +
            asset("preview/glb/viewer.js") + "\n" + asset(GLB_VIEWER_ASSET)

    @Test
    fun htmlPageBootsTheSharedStageAndItsOwnEntryScript() {
        val html = asset(GLB_VIEWER_ASSET)
        assertTrue(html.contains("<script src=\"../core/boot.js\"></script>"))
        assertTrue(html.contains("<script type=\"module\" src=\"./viewer.js\"></script>"))
        assertTrue(html.contains("<div id=\"hint\">"))
    }

    @Test
    fun rendererAsksForAnOpaqueContext() {
        // A transparent gl surface is what makes the compositor drop the layer on this platform
        assertTrue(page().contains("new THREE.WebGLRenderer({ antialias: OPT.aa, alpha: false })"))
    }

    @Test
    fun bootOptionsComeFromTheHostSettingsQuery() {
        val html = page()
        // Every rendering knob is injected by the settings page so nothing stays hard coded
        assertTrue(html.contains("new URLSearchParams(location.search)"))
        assertTrue(html.contains("renderer.setPixelRatio(Math.min(window.devicePixelRatio, OPT.dpr))"))
        assertTrue(html.contains("scene.background = new THREE.Color('#' + OPT.bg)"))
        assertTrue(html.contains("new THREE.PerspectiveCamera(OPT.fov,"))
        assertTrue(html.contains("(OPT.dist / 100)"))
        assertTrue(html.contains("document.documentElement.style.background = '#' + OPT.bg"))
    }

    @Test
    fun engineTierIsReadFromTheQueryAndOnlyReported() {
        val html = page()
        assertTrue(html.contains("engine: (Q.get('engine') || 'webview').toLowerCase()"))
        // The tier never changes the drawing path, it is logged and exposed on both probes
        assertTrue(html.contains("engine: OPT.engine,"))
        assertFalse(html.contains("OPT.engine === 'vulkan'"))
    }

    @Test
    fun playbackDefaultsFollowTheHostQuery() {
        val html = page()
        assertTrue(html.contains("animPlaying = OPT.play"))
        assertTrue(html.contains("if (OPT.loop)"))
    }

    @Test
    fun mirrorCanvasKeepsTheOpaquePixelFormat() {
        val html = page()
        assertTrue(html.contains("stage.getContext('2d', { alpha: false })"))
    }

    @Test
    fun everyFrameIsCopiedIntoTheVisibleMirror() {
        val html = page()
        assertTrue(html.contains("stageCtx.drawImage(renderer.domElement, 0, 0)"))
    }

    @Test
    fun glCanvasIsHiddenWhileTheMirrorIsVisible() {
        val html = page()
        assertTrue(html.contains("renderer.domElement.style.display = 'none'"))
        assertTrue(html.contains("document.body.appendChild(stage)"))
    }

    @Test
    fun missingMirrorFallsBackToTheGlCanvas() {
        val html = page()
        // Without a 2d context the page must still show something instead of an empty screen
        assertTrue(html.contains("const mirrorOk = !!stageCtx"))
        assertTrue(html.contains("mirrorOk ? stage : renderer.domElement"))
    }

    @Test
    fun probesReportTheMirrorState() {
        val html = page()
        assertTrue(html.contains("mirror: mirrorOk"))
        assertTrue(html.contains("glHidden: renderer.domElement.style.display === 'none'"))
        assertTrue(html.contains("window.GlbStage = function ()"))
    }

    @Test
    fun pageDrivesAnAnimationMixerOnlyWhenClipsExist() {
        val html = page()
        // A model without clips must keep mixer null so the host hides its timeline
        assertTrue(html.contains("mixer = new THREE.AnimationMixer(root)"))
        assertTrue(html.contains("const clips = (gltf && gltf.animations) || []"))
        assertTrue(html.contains("if (animClipCount > 0)"))
    }

    @Test
    fun playbackAndSeekAreExposedToTheHost() {
        val html = page()
        assertTrue(html.contains("play: function (on)"))
        assertTrue(html.contains("seek: function (f)"))
        assertTrue(html.contains("window.GlbAnim = function ()"))
    }

    @Test
    fun gltfEntryPageOnlyOwnsTheGltfParser() {
        val js = asset("preview/glb/viewer.js")
        assertTrue(js.contains("import { GLTFLoader } from '../vendor/GLTFLoader.js'"))
        assertTrue(js.contains("page=gltf"))
        assertTrue(js.contains("mountRoot(gltf.scene)"))
        assertTrue(js.contains("bindClips(clips)"))
        assertTrue(js.contains("notifyReady()"))
        // The stl parser must stay out of this page, the host routes stl elsewhere
        assertFalse(js.contains("stlParseBinary"))
        assertFalse(js.contains("STL_GREY"))
    }

    @Test
    fun bootScriptNamesEveryFailureOnScreen() {
        val boot = asset("preview/core/boot.js")
        // A module that never starts or a script that throws must never leave a blank page
        assertTrue(boot.contains("ViewingError"))
        assertTrue(boot.contains("StartingError"))
        assertTrue(boot.contains("if (window.__glbModule) return;"))
    }
}