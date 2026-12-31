/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-22
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Guards the new render style switch and its gate.
 *
 * The switch ships off and only styles the white blocks inside a chat reply and the
 * follow-up suggestion chips. chatGlassActive() is the single pure predicate that gates the
 * glass face, so a regression in the switch or in any of the three runtime conditions shows up
 * here first.
 */

package b.ai.ui.glass

import androidx.test.core.app.ApplicationProvider
import b.ai.core.cfg.app.Cfg
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import b.ai.ui.glass.panel.chatGlassActive

class RenderStyleCfgTest {

    private var savedRender = true

    @Before
    fun setUp() {
        Cfg.init(ApplicationProvider.getApplicationContext())
        savedRender = Cfg.seNewRender
    }

    // Restore the user settings so the instrumentation run leaves the app untouched
    @After
    fun tearDown() {
        Cfg.seNewRender = savedRender
    }

    @Test
    fun theNewRenderStyleShipsOffByDefault() {
        assertFalse("the new render style must default to off", Cfg.seNewRender)
        assertFalse("the shipped constant must stay off", Cfg.SeDefaults.NewRender)
    }

    @Test
    fun theSwitchIsPersistedAcrossReads() {
        Cfg.seNewRender = false
        assertFalse("the value survives a write", Cfg.seNewRender)
        Cfg.seNewRender = true
        assertTrue("the value can be turned back on", Cfg.seNewRender)
    }

    @Test
    fun allFourConditionsTurnTheChatGlassOn() {
        assertTrue(
            "switch on plus backdrop plus shader plus heavy must glass the chat block",
            chatGlassActive(
                seNewRender = true,
                hasBackdrop = true,
                shaderSupported = true,
                heavy = true
            )
        )
    }

    @Test
    fun theSwitchOffKeepsTheFlatBlock() {
        assertFalse(
            "switch off keeps the flat tint even on a capable device",
            chatGlassActive(
                seNewRender = false,
                hasBackdrop = true,
                shaderSupported = true,
                heavy = true
            )
        )
    }

    @Test
    fun noBackdropKeepsTheFlatBlock() {
        assertFalse(
            "outside the chat page there is no sampling source",
            chatGlassActive(
                seNewRender = true,
                hasBackdrop = false,
                shaderSupported = true,
                heavy = true
            )
        )
    }

    @Test
    fun unsupportedShaderKeepsTheFlatBlock() {
        assertFalse(
            "pre API 31 devices have no runtime shader for the thin glass",
            chatGlassActive(
                seNewRender = true,
                hasBackdrop = true,
                shaderSupported = false,
                heavy = true
            )
        )
    }

    @Test
    fun aDialogOrDrawerDemotesTheGlassToFlat() {
        assertFalse(
            "an active overlay or drawer demotes chat blocks to the flat fallback",
            chatGlassActive(
                seNewRender = true,
                hasBackdrop = true,
                shaderSupported = true,
                heavy = false
            )
        )
    }
}