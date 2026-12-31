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
 * Instrumented tests for the stored 3d preview configuration.
 *
 * The settings page writes these fields and the viewer page reads them as a query string, so
 * the clamping rules and the exact query keys are pinned here. A value the page would refuse
 * must never leave this store, otherwise the settings page and the page would disagree on the
 * same file.
 */

package b.ai.device.model

import androidx.test.ext.junit.runners.AndroidJUnit4
import b.ai.core.cfg.io.Store
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class GlbConfTest {

    private val original: String? = Store.read("glb.json")

    // Restores the store so the tests never leave a hand edited preview behind
    @After
    fun restore() {
        if (original.isNullOrBlank()) Store.write("glb.json", "") else Store.write("glb.json", original)
    }

    @Test
    fun defaultsMatchTheSettingsPageStartingValues() {
        val d = GlbConf.Cfg()
        assertEquals(GlbConf.BG_DEFAULT, d.bg)
        assertEquals(236, d.drawerW)
        assertEquals(72, d.drawerH)
        assertTrue(d.antialias)
        assertEquals(2, d.dpr)
        assertEquals(42, d.fov)
        assertEquals(135, d.dist)
        assertTrue(d.autoPlay)
        assertTrue(d.loop)
        assertEquals(500, d.pollMs)
        assertTrue(d.exitConfirm)
    }

    @Test
    fun drawerHeightNeverReachesTheFullScreen() {
        // The cap is what keeps the drawer clear of the top bar and the gesture bar
        assertEquals(92, GlbConf.DRAWER_H_MAX)
        val saved = GlbConf.save(GlbConf.Cfg(drawerH = 100))
        assertEquals("", saved)
        assertEquals(GlbConf.DRAWER_H_MAX, GlbConf.load().drawerH)
    }

    @Test
    fun outOfRangeValuesAreClampedOnSave() {
        GlbConf.save(
            GlbConf.Cfg(
                drawerW = 999,
                drawerH = 1,
                dpr = 9,
                fov = 5,
                dist = 900,
                clipPos = -40,
                explode = 400,
                pollMs = 5,
            ),
        )
        val c = GlbConf.load()
        assertEquals(GlbConf.DRAWER_W_MAX, c.drawerW)
        assertEquals(GlbConf.DRAWER_H_MIN, c.drawerH)
        assertEquals(GlbConf.DPR_MAX, c.dpr)
        assertEquals(GlbConf.FOV_MIN, c.fov)
        assertEquals(GlbConf.DIST_MAX, c.dist)
        assertEquals(0, c.clipPos)
        assertEquals(100, c.explode)
        assertEquals(GlbConf.POLL_MIN, c.pollMs)
    }

    @Test
    fun everyFieldSurvivesASaveLoadRoundTrip() {
        val want =
            GlbConf.Cfg(
                bg = 0xFF000000.toInt(),
                drawerW = 264,
                drawerH = 60,
                antialias = false,
                dpr = 3,
                fov = 70,
                dist = 180,
                grid = true,
                axes = true,
                plane = true,
                wire = true,
                flat = true,
                clip = true,
                clipPos = 25,
                explode = 75,
                autoPlay = false,
                loop = false,
                pollMs = 1200,
                exitConfirm = false,
            )
        assertEquals("", GlbConf.save(want))
        assertEquals(want, GlbConf.load())
    }

    @Test
    fun opaqueToneIsEnforced() {
        // A transparent tone would bring the white screen bug straight back
        GlbConf.save(GlbConf.Cfg(bg = 0x00123456))
        assertEquals(0xFF123456.toInt(), GlbConf.load().bg)
    }

    @Test
    fun malformedStoredJsonFallsBackToDefaults() {
        // save first so the in memory cache is dropped before the broken file is read back
        GlbConf.save(GlbConf.Cfg())
        Store.write("glb.json", "{not json at all")
        val c = GlbConf.load()
        assertEquals(GlbConf.Cfg(), c)
    }

    @Test
    fun pageQueryCarriesEveryBootOption() {
        val q = GlbConf.pageQuery(GlbConf.Cfg(bg = 0xFF0A0B0C.toInt(), antialias = false, loop = false))
        assertTrue(q.contains("bg=0a0b0c"))
        assertTrue(q.contains("fov=42"))
        assertTrue(q.contains("dist=135"))
        assertTrue(q.contains("dpr=2"))
        assertTrue(q.contains("aa=0"))
        assertTrue(q.contains("play=1"))
        assertTrue(q.contains("loop=0"))
        assertTrue(q.contains("engine=webview"))
        assertTrue(q.startsWith("?"))
    }

    @Test
    fun pageQueryClampsValuesItWasHanded() {
        val q = GlbConf.pageQuery(GlbConf.Cfg(fov = 400, dpr = 0))
        assertTrue(q.contains("fov=" + GlbConf.FOV_MAX))
        assertTrue(q.contains("dpr=" + GlbConf.DPR_MIN))
    }

    @Test
    fun gridDivisionStaysEvenAndInRange() {
        // An odd division would put a grid line off the origin, so the store rounds down to even
        GlbConf.save(GlbConf.Cfg(gridDiv = 13))
        assertEquals(12, GlbConf.load().gridDiv)
        GlbConf.save(GlbConf.Cfg(gridDiv = 1))
        assertEquals(GlbConf.GRID_MIN, GlbConf.load().gridDiv)
        GlbConf.save(GlbConf.Cfg(gridDiv = 999))
        assertEquals(GlbConf.GRID_MAX, GlbConf.load().gridDiv)
    }
    @Test
    fun pageQueryCarriesTheOverlaySwitches() {
        val q =
            GlbConf.pageQuery(
                GlbConf.Cfg(gridDiv = 18, compass = true, zoomPad = true, perfPanel = true),
            )
        assertTrue(q.contains("gridDiv=18"))
        assertTrue(q.contains("compass=1"))
        assertTrue(q.contains("zoomPad=1"))
        assertTrue(q.contains("perf=1"))
        val off = GlbConf.pageQuery(GlbConf.Cfg())
        assertTrue(off.contains("compass=0") && off.contains("zoomPad=0") && off.contains("perf=0"))
    }
    @Test
    fun drawerSeedFollowsTheStoredSwitches() {
        val c =
            GlbConf.Cfg(
                grid = true,
                axes = true,
                plane = true,
                wire = true,
                flat = true,
                clip = true,
                clipPos = 80,
                explode = 20,
            )
        val seed = GlbConf.defaultTools(c)
        assertTrue(seed.grid && seed.axes && seed.plane && seed.wire && seed.flat && seed.clip)
        assertEquals(0.8f, seed.clipPos, 0.001f)
        assertEquals(0.2f, seed.explode, 0.001f)
    }

    @Test
    fun storedFileKeepsTheStableKeyNames() {
        // A renamed key would silently reset that field on the next boot
        GlbConf.save(GlbConf.Cfg())
        val o = JSONObject(Store.read("glb.json")!!)
        assertEquals(
            setOf(
                "bg",
                "drawerW",
                "drawerH",
                "antialias",
                "dpr",
                "fov",
                "dist",
                "grid",
                "axes",
                "plane",
                "wire",
                "flat",
                "clip",
                "clipPos",
                "explode",
                "autoPlay",
                "loop",
                "pollMs",
                "exitConfirm",
                "engine",
                "gridDiv",
                "compass",
                "zoomPad",
                "perfPanel",
            ),
            o.keys().asSequence().toSet(),
        )
        assertFalse(o.isNull("bg"))
    }
}