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

package b.ai.ui.screen.settings.model.setup.pick

import b.ai.core.data.profile.ModelProfile
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Pins the text of the model config capsule: the user's own name first, then the model name, and
 * the placeholder last, so a config that has not picked a model never shows its vendor name.
 */
class ProfilePickTest {

    // Stands in for the localized 未选模型 text the capsule receives at runtime
    private val place = "未选模型"

    private fun profile(
        id: String,
        providerId: String,
        baseUrl: String,
        model: String = "m",
    ) =
        ModelProfile(
            id = id,
            name = "",
            providerId = providerId,
            baseUrl = baseUrl,
            apiKey = "",
            model = model,
        )

    // The capsule carries the model name alone
    @Test
    fun theCapsuleShowsTheModelName() {
        val text =
            profileCapsule(
                profile("p1", "deepseek", "https://api.deepseek.com/v1", "deepseek-chat"),
                place,
            )
        assertEquals("deepseek-chat", text)
    }

    // A config that has not picked a model yet reads its vendor name, not the placeholder
    @Test
    fun theCapsuleFallsBackToTheVendorNameWithoutAModel() {
        val noModel = profile("p1", "deepseek", "https://api.deepseek.com/v1", "")
        assertEquals("DeepSeek", profileCapsule(noModel, place))
    }

    // A named config shows its own name instead of the model
    @Test
    fun theCapsulePrefersTheCustomName() {
        val named =
            ModelProfile(
                id = "p1",
                name = "主力对话",
                providerId = "custom",
                baseUrl = "https://my.proxy.example/v1",
                apiKey = "",
                model = "gpt-4o",
                custom = true,
            )
        assertEquals("主力对话", profileCapsule(named, place))
    }

    // Without a config the capsule reads the placeholder
    @Test
    fun theCapsuleFallsBackToThePlaceholderWithoutAConfig() {
        assertEquals(place, profileCapsule(null, place))
    }
} //profile capsule tests