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

package b.ai.ui.screen.settings.model.setup.pick

import b.ai.core.data.profile.ModelProfile
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Pins the display name of a model config: the user's own name first, then the model name, then
 * the vendor name, so a config created for a vendor reads as that vendor until a model is picked.
 * The label property keeps its vendor fallback for the places that need a non empty name.
 */
class ModelDisplayNameTest {

    private fun profile(
        model: String,
        name: String = "",
        providerId: String = "deepseek",
        custom: Boolean = false,
    ) = ModelProfile(
        id = "p1",
        name = name,
        providerId = providerId,
        baseUrl = "https://api.deepseek.com/v1",
        apiKey = "",
        model = model,
        custom = custom,
    )

    // A config with a model shows the model name alone
    @Test
    fun theModelNameWins() {
        assertEquals("deepseek-chat", profile("deepseek-chat").displayName)
    }

    // A config without a model reads as its vendor, so a fresh config never shows a placeholder
    @Test
    fun noModelFallsBackToTheVendorName() {
        assertEquals("DeepSeek", profile("").displayName)
        assertEquals("DeepSeek", profile("   ").displayName)
    }

    // A vendor outside the catalog has no name to fall back to, so the display name stays blank
    @Test
    fun anUnknownVendorYieldsABlankDisplayName() {
        assertEquals("", profile("", providerId = "no-such-vendor").displayName)
    }

    // A user named config keeps its own name even before a model is picked
    @Test
    fun theCustomNameWinsOverTheModel() {
        val named = profile("deepseek-chat", name = "主力对话", custom = true)
        assertEquals("主力对话", named.displayName)
    }

    // A name left over from a vendor fallback is not a user name, the model still shows up
    @Test
    fun aNameWithoutTheCustomFlagIsIgnored() {
        val stale = profile("deepseek-chat", name = "DeepSeek", custom = false)
        assertEquals("deepseek-chat", stale.displayName)
    }

    // The label keeps the vendor fallback, the callers that need a non empty name rely on it
    @Test
    fun theLabelKeepsTheVendorFallback() {
        assertEquals("DeepSeek", profile("").label)
        assertEquals("deepseek-chat", profile("deepseek-chat").label)
    }

    // A custom named config still labels itself with the user's name
    @Test
    fun theLabelPrefersTheCustomName() {
        assertEquals("主力对话", profile("", name = "主力对话", custom = true).label)
    }
}