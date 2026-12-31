/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-29
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Pins the in-memory mirror of the tool injection preference.
 *
 * The mode falls back to all for any value that is not one of the three known keys, and a
 * per tool switch falls back to the base set before it was ever written. Both fallbacks keep a
 * bad stored value from silently shrinking the tool surface.
 */

package b.ai.core.cfg

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import b.ai.agent.tool.Tools
import b.ai.core.cfg.app.Cfg
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CfgToolInjectMirrorTest {

    private var modeBefore = Cfg.INJECT_ALL
    private val restored = LinkedHashMap<String, Boolean>()

    @Before
    fun setUp() {
        Cfg.init(ApplicationProvider.getApplicationContext())
        modeBefore = Cfg.toolInjectMode
    }

    @After
    fun tearDown() {
        Cfg.toolInjectMode = modeBefore
        restored.forEach { (tool, on) -> Cfg.setToolInjectSchema(tool, on) }
    }

    // Every supported key round trips through the mirror
    @Test
    fun knownModesRoundTrip() {
        Cfg.injectModes.forEach { key ->
            Cfg.toolInjectMode = key
            assertEquals(key, Cfg.toolInjectMode)
        }
    }

    // Anything else folds back to all instead of leaking into the request
    @Test
    fun unknownModeFallsBackToAll() {
        Cfg.toolInjectMode = "everything"
        assertEquals(Cfg.INJECT_ALL, Cfg.toolInjectMode)
    }

    // A tool never written before has to follow the shipped base set
    @Test
    fun unwrittenToolFollowsTheBaseSet() {
        assertTrue(Tools.READ in Cfg.injectBase)
        assertTrue(Tools.ASK in Cfg.injectBase)
        assertFalse(Tools.TODO in Cfg.injectBase)
        assertEquals(Tools.READ in Cfg.injectBase, Cfg.toolInjectSchema(Tools.READ))
    }

    // An explicit choice has to override the base set in both directions
    @Test
    fun explicitChoiceOverridesTheBaseSet() {
        val before = Cfg.toolInjectSchema(Tools.TODO)
        restored[Tools.TODO] = before
        Cfg.setToolInjectSchema(Tools.TODO, true)
        assertTrue(Cfg.toolInjectSchema(Tools.TODO))
        Cfg.setToolInjectSchema(Tools.TODO, false)
        assertFalse(Cfg.toolInjectSchema(Tools.TODO))
    }

    // The base set must only name tools that really exist, otherwise a typo injects nothing
    @Test
    fun baseSetNamesOnlyRealTools() {
        val all = Tools.all.toSet()
        Cfg.injectBase.forEach {
            assertTrue("inject base names an unknown tool: " + it, it in all || it == Tools.LINUX)
        }
    }
}