/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-28
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Guards the provider whitelist that gates the native search switch.
 *
 * The switch in settings is hidden unless the provider is on this list, so a venue that gained a
 * search rule also has to be whitelisted here or the feature stays unreachable.
 */

package b.ai.core.data.profile

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ProfilesNativeSearchTest {

    // The venues that already shipped a search rule keep their place on the list
    @Test
    fun legacyVenuesStayWhitelisted() {
        listOf("openai", "deepseek", "moonshot", "dashscope", "zhipu", "mimo", "vbai")
            .forEach { assertTrue(it, Profiles.supportsNativeSearch(it)) }
    }

    // Volcengine Ark and xAI gained rules, so the switch has to open for them too
    @Test
    fun arkAndXaiAreWhitelisted() {
        listOf("doubao", "volcengine", "volces", "xai", "grok")
            .forEach { assertTrue(it, Profiles.supportsNativeSearch(it)) }
    }

    @Test
    fun venuesWithoutSearchRulesStayOut() {
        listOf("openrouter", "siliconflow", "groq", "together", "local", "custom", "")
            .forEach { assertFalse(it, Profiles.supportsNativeSearch(it)) }
    }
}