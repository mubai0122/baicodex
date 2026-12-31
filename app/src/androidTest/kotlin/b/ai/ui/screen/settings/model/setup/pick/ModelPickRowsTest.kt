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
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pins the two level pickers behind the model config page: the capsule lists the saved configs
 * with their base urls, the plus button lists preset vendors only, so creating a config never
 * mixes into the config list.
 */
class ModelPickRowsTest {

    private val place = "未选模型"

    private fun profile(
        id: String,
        providerId: String,
        baseUrl: String,
        model: String = "m",
        name: String = "",
        custom: Boolean = false,
    ) =
        ModelProfile(
            id = id,
            name = name,
            providerId = providerId,
            baseUrl = baseUrl,
            apiKey = "",
            model = model,
            custom = custom,
        )

    // Every saved config is a row, in the saved order, never a vendor without a config
    @Test
    fun everySavedConfigIsARowInSavedOrder() {
        val rows =
            configRows(
                listOf(
                    profile("p1", "deepseek", "https://api.deepseek.com/v1", "deepseek-chat"),
                    profile("p2", "custom", "https://my.proxy.example/v1", "gpt-4o"),
                ),
                place,
            )
        assertEquals(listOf("p1", "p2"), rows.map { it.profile.id })
    }

    // A row carries the capsule text on the first line and the base url on the second
    @Test
    fun aRowCarriesTitleAndBaseUrl() {
        val row =
            configRows(
                listOf(profile("p1", "deepseek", "https://api.deepseek.com/v1", "deepseek-chat")),
                place,
            )
                .first()
        assertEquals("deepseek-chat", row.title)
        assertEquals("https://api.deepseek.com/v1", row.base)
    }

    // A named config shows its own name on the row and keeps the url as the subtitle
    @Test
    fun aNamedConfigShowsItsOwnName() {
        val row =
            configRows(
                listOf(
                    profile(
                        "p1",
                        "custom",
                        "https://my.proxy.example/v1",
                        "gpt-4o",
                        name = "主力对话",
                        custom = true,
                    ),
                ),
                place,
            )
                .first()
        assertEquals("主力对话", row.title)
    }

    // A config without a model reads its vendor name, so a fresh config is never nameless
    @Test
    fun aConfigWithoutAModelReadsItsVendorName() {
        val row =
            configRows(listOf(profile("p1", "deepseek", "https://api.deepseek.com/v1", "")), place)
                .first()
        assertEquals("DeepSeek", row.title)
    }

    // No config means no row at all instead of an empty vendor list
    @Test
    fun noConfigsLeaveNoRows() {
        assertTrue(configRows(emptyList(), place).isEmpty())
    }

    // The base url subtitle is trimmed so a stray space never shows up in the picker
    @Test
    fun theBaseUrlSubtitleIsTrimmed() {
        val row =
            configRows(
                listOf(profile("p1", "deepseek", "  https://api.deepseek.com/v1  ")),
                place,
            )
                .first()
        assertEquals("https://api.deepseek.com/v1", row.base)
    }

    // A brand new config is named after its vendor, not after the model
    @Test
    fun aNewConfigIsNamedAfterItsVendor() {
        assertEquals("DeepSeek", defaultConfigName("deepseek"))
        assertEquals("OpenAI", defaultConfigName("openai"))
    }

    // An unknown vendor id falls back to the custom provider name instead of a blank
    @Test
    fun anUnknownVendorFallsBackToTheCustomName() {
        assertEquals("自定义", defaultConfigName("no-such-vendor"))
    }
} //config picker row tests