/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-19
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * File: PromptCiteTest.kt
 * Purpose: The citation format only worked because the tool description mentioned it, which the
 * model may never read. The search fragment in the system prompt must now teach it too, in every
 * shipped language, without contradicting the marked up numbers the renderer turns into chips.
 */

package b.ai.prompt

import b.ai.agent.run.prompt.PromptStore
import org.junit.Assert.assertTrue
import org.junit.Test

class PromptCiteTest : PromptTestBase() {

    private val langs = listOf("zh-CN", "zh-TW", "en", "ja", "fr")

    // Each language must spell out the bracketed marker and the sentence end position
    @Test
    fun everyLanguageCarriesTheCitationRule() {
        langs.forEach { lang ->
            useLang(lang)
            val t = PromptStore.searchOn
            assertTrue("$lang: search fragment should show a numbered marker", t.contains("[1]"))
            assertTrue(
                "$lang: search fragment should say the marker goes at the sentence end",
                t.contains("句末") || t.contains("末尾") || t.contains("end of the sentence") ||
                    t.contains("fin de cette phrase")
            )
        }
    }

    // The rule must also tell the model not to invent a source it never retrieved
    @Test
    fun everyLanguageForbidsInventedSources() {
        langs.forEach { lang ->
            useLang(lang)
            val t = PromptStore.searchOn
            assertTrue(
                "$lang: search fragment should forbid making a citation up",
                t.contains("编造") || t.contains("編造") || t.contains("でっち上げ") ||
                    t.contains("invent") || t.contains("inventer")
            )
        }
    }

    // The tool itself must still be named, otherwise the fragment stops triggering searches
    @Test
    fun everyLanguageKeepsTheToolName() {
        langs.forEach { lang ->
            useLang(lang)
            assertTrue("$lang: web_search missing from the search fragment", PromptStore.searchOn.contains("web_search"))
        }
    }
} //search citation prompt tests