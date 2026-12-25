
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
 * Instrumented tests for the bundled 3d viewer page itself.
 *
 * The page has to survive a WebView compositor that drops gpu texture layers, so the viewer
 * keeps an opaque gl context, hides the gl canvas behind a plain 2d mirror and copies every
 * rendered frame into that mirror. These assertions pin those invariants inside the packaged
 * asset, not in a source file the build might no longer ship.
 */

package b.ai.ui.widget

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class GlbViewerPageTest {

    // Reads the page straight out of the assets route the WebView actually loads
    private fun page(): String {
        val res = previewResponse(previewAssetUrl(GLB_VIEWER_ASSET), null)
        if (res == null) throw AssertionError("viewer page must be served")
        return res.data!!.bufferedReader().use { it.readText() }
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
}