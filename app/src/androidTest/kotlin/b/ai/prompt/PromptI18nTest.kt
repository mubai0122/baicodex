/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * Language routing of the prompt router. The tag resolution decides every
 * prompt fragment the model ever sees, so each accepted input form is pinned
 * down here: explicit settings, regional variants, unknown codes and the empty
 * setting that delegates to the system locale.
 */

package b.ai.prompt

import b.ai.agent.run.PromptI18n
import b.ai.core.cfg.app.Lang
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
        listOf("de", "ko", "ru-RU", "xx", "!!").forEach {
            assertEquals("fallback for setting $it", "zh-CN", route(it))
        }
    }

    @Test
    fun blankSettingFollowsSystemLocale() {
        useLang("")
        assertEquals(Lang.systemTag(), PromptI18n.tag())
    }

    @Test
    fun chineseNeverGoesThroughTheTable() {
        useLang("zh-CN")
        assertEquals("chinese must return the source text verbatim", SOURCE, PromptI18n.pick("title", SOURCE))
        assertTrue(PromptI18n.coverage().contains("entries=0"))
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
        assertEquals("prompt language: en, entries=109", PromptI18n.coverage())
        useLang("zh-TW")
        assertTrue(PromptI18n.coverage().contains("entries=109"))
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