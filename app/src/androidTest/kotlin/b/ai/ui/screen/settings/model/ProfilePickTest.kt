/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-27
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.screen.settings.model

import b.ai.core.data.profile.ModelProfile
import b.ai.core.model.chat.Provider
import b.ai.core.plugin.skill.Providers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pins the first level of the two level profile picker: entries are keyed by base url, so two
 * self hosted endpoints stay apart while all configs of one endpoint collapse into one row.
 * Also pins the naming rules and the list capsule text.
 */
class ProfilePickTest {

    private val catalog: List<Provider> =
        listOf(
            Provider("deepseek", "DeepSeek", "https://api.deepseek.com/v1"),
            Provider("openai", "OpenAI", "https://api.openai.com/v1"),
            Provider("custom", "自定义", "", custom = true),
        )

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

    // Configs on the same endpoint collapse into a single entry, in saved order
    @Test
    fun configsOnTheSameBaseUrlShareOneEntry() {
        val out =
            pickerEntries(
                listOf(
                    profile("p1", "deepseek", "https://api.deepseek.com/v1", "deepseek-chat"),
                    profile("p2", "deepseek", "https://api.deepseek.com/v1/", "deepseek-reasoner"),
                ),
                catalog,
            )
        assertEquals(1, out.size)
        assertEquals(listOf("p1", "p2"), out.first().profiles.map { it.id })
    }

    // Two endpoints under the custom id stay two entries, the url is the class
    @Test
    fun differentBaseUrlsStayApart() {
        val out =
            pickerEntries(
                listOf(
                    profile("p1", "custom", "https://one.example.com/v1"),
                    profile("p2", "custom", "https://two.example.com/v1"),
                ),
                catalog,
            )
        assertEquals(2, out.size)
        assertEquals(
            listOf("one.example.com", "two.example.com"),
            out.map { it.provider.name },
        )
    }

    // A catalog endpoint borrows the catalog name instead of showing its host
    @Test
    fun catalogEndpointsBorrowTheCatalogName() {
        val out = pickerEntries(listOf(profile("p1", "custom", "https://api.deepseek.com/v1")), catalog)
        assertEquals("DeepSeek", out.first().provider.name)
    }

    // A url that matches nothing in the catalog keeps its own row, named after the host
    @Test
    fun unknownEndpointsFallBackToTheirHost() {
        val out =
            pickerEntries(listOf(profile("p1", "deepseek", "https://alt.example.com:8443/v1")), catalog)
        assertEquals("alt.example.com", out.first().provider.name)
        assertEquals("https://alt.example.com:8443/v1", out.first().baseUrl)
    }

    // The local provider has no url, it groups by provider id and keeps its catalog name
    @Test
    fun theLocalProviderGroupsByItsId() {
        val out =
            pickerEntries(
                listOf(
                    profile("p1", Providers.LOCAL, ""),
                    profile("p2", Providers.LOCAL, ""),
                ),
                catalog,
            )
        assertEquals(1, out.size)
        assertEquals("本地模型", out.first().provider.name)
    }

    // No config means no entry at all, the level reads empty instead of showing the catalog
    @Test
    fun noProfilesLeaveNoEntries() {
        assertTrue(pickerEntries(emptyList(), catalog).isEmpty())
    }

    // The list capsule carries the config name alone, never the provider or the url
    @Test
    fun theCapsuleShowsTheConfigName() {
        val text =
            profileCapsule(profile("p1", "deepseek", "https://api.deepseek.com/v1", "deepseek-chat"))
        assertEquals("deepseek-chat", text)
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
        assertEquals("主力对话", profileCapsule(named))
    }

    // Without a config the capsule falls back to the generic custom label
    @Test
    fun theCapsuleFallsBackWithoutAConfig() {
        assertEquals("自定义", profileCapsule(null))
    }
} //profile picker level tests