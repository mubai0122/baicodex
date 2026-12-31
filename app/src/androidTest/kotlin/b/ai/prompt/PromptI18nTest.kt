/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-12
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Language routing of the prompt router. The tag resolution decides every
 * prompt fragment the model ever sees, so each accepted input form is pinned
 * down here: explicit settings, regional variants, unknown codes and the empty
 * setting that delegates to the system locale.
 */

package b.ai.prompt

import b.ai.agent.run.PROMPT_ZH
import b.ai.agent.run.prompt.PromptI18n
import b.ai.core.cfg.app.lang.Lang
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PromptI18nTest : PromptTestBase() {

    @Test
    fun simplifiedChineseSettingStaysChinese() {
        listOf("zh-CN", "zh", "zh-Hans", "zh-Hans-CN", "zh_CN").forEach {
            useLang(it)
            assertEquals("tag for setting $it", "zh-CN", PromptI18n.tag())
        }
    }

    @Test
    fun traditionalChineseSettingIsDetected() {
        listOf("zh-TW", "zh-HK", "zh-MO").forEach {
            useLang(it)
            assertEquals("tag for setting $it", "zh-TW", PromptI18n.tag())
        }
    }

    @Test
    fun scriptSubtagAlsoSelectsTraditional() {
        // A BCP 47 script tag carries no region, so it must be matched on Hant
        listOf("zh-Hant", "zh-Hant-TW", "zh-Hant-HK").forEach {
            useLang(it)
            assertEquals("tag for setting $it", "zh-TW", PromptI18n.tag())
        }
    }

    @Test
    fun simplifiedScriptSubtagStaysSimplified() {
        listOf("zh-Hans", "zh-Hans-CN").forEach {
            useLang(it)
            assertEquals("tag for setting $it", "zh-CN", PromptI18n.tag())
        }
    }

    @Test
    fun otherLanguagesPassThrough() {
        assertEquals("en", route("en"))
        assertEquals("en", route("en-US"))
        assertEquals("en", route("en-GB"))
        assertEquals("ja", route("ja"))
        assertEquals("ja", route("ja-JP"))
        assertEquals("fr", route("fr"))
        assertEquals("fr", route("fr-FR"))
    }

    @Test
    fun unknownLanguageFallsBackToChinese() {
        listOf("de", "ko", "xx", "!!").forEach {
            assertEquals("fallback for setting $it", "zh-CN", route(it))
        }
    }

    @Test
    fun russianReusesTheEnglishTable() {
        // The Russian UI ships before a Russian prompt table does, so the router
        // deliberately lands on English instead of degrading to Chinese
        listOf("ru", "ru-RU").forEach {
            assertEquals("routing for setting $it", "en", route(it))
        }
    }

    @Test
    fun blankSettingFollowsSystemLocale() {
        useLang("")
        assertEquals(Lang.systemTag(), PromptI18n.tag())
    }

    @Test
    fun chineseAlsoResolvesThroughTheTable() {
        // Chinese is no longer short circuited: its bodies were moved out of the
        // source tree, so the generated table is the only place they exist
        useLang("zh-CN")
        assertEquals("chinese must come from the generated table", PROMPT_ZH["title"], PromptI18n.pick("title", SOURCE))
        assertTrue(PromptI18n.coverage().contains("entries=131"))
    }

    @Test
    fun emptySourceOnlyMattersWhenTheKeyIsMissing() {
        // The source tree carries no prompt text, so a hit must win over the
        // (now always empty) fallback argument
        useLang("zh-CN")
        assertEquals(PROMPT_ZH["title"], PromptI18n.pick("title", ""))
        useLang("en")
        assertEquals(false, PromptI18n.pick("title", "").isBlank())
    }

    @Test
    fun translationReplacesTheSourceText() {
        useLang("en")
        val text = PromptI18n.pick("title", SOURCE)
        assertEquals(false, text == SOURCE)
        assertEquals(false, hasHan(text))
    }

    @Test
    fun missingKeyFallsBackToTheSourceText() {
        useLang("en")
        assertEquals("no such entry must not blank out a fragment", SOURCE, PromptI18n.pick(NO_SUCH_KEY, SOURCE))
    }

    @Test
    fun blankSourceWithMissingKeyStaysBlank() {
        useLang("en")
        assertEquals("", PromptI18n.pick(NO_SUCH_KEY, ""))
    }

    @Test
    fun renderFillsEveryPlaceholder() {
        assertEquals("read a.txt then run ls", PromptI18n.render("read {file} then run {cmd}", mapOf("file" to "a.txt", "cmd" to "ls")))
    }

    @Test
    fun renderKeepsUnknownPlaceholders() {
        assertEquals("keep {gone} as is", PromptI18n.render("keep {gone} as is", mapOf("other" to "x")))
    }

    @Test
    fun coverageReportsTheActiveTable() {
        useLang("en")
        assertEquals("prompt language: en, entries=131", PromptI18n.coverage())
        useLang("zh-TW")
        assertTrue(PromptI18n.coverage().contains("entries=131"))
    }

    // Resolve the tag for one raw setting
    private fun route(setting: String): String {
        useLang(setting)
        return PromptI18n.tag()
    }

    private companion object {
        const val SOURCE = "你是会话命名助手。"
        const val NO_SUCH_KEY = "no.such.key"
    }
}