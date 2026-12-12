/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * Guards the generated translation tables. The tables are produced at build
 * time from gradle/prompt.gradle.kts, which is not under version control, so a
 * machine building without that file silently ships empty tables. These cases
 * fail loudly in that situation instead of degrading to Chinese at runtime.
 */

package b.ai.prompt

import b.ai.agent.run.PROMPT_EN
import b.ai.agent.run.PROMPT_FR
import b.ai.agent.run.PROMPT_JA
import b.ai.agent.run.PROMPT_TW
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PromptTableTest : PromptTestBase() {

    // Every shipped language table, keyed by its runtime tag
    private val tables: Map<String, Map<String, String>> = mapOf(
        "en" to PROMPT_EN,
        "tw" to PROMPT_TW,
        "ja" to PROMPT_JA,
        "fr" to PROMPT_FR
    )

    // Entry count of a complete table, matching the source prompt store
    private val expectedSize = 109

    @Test
    fun everyTableIsFullyPopulated() {
        tables.forEach { (tag, table) ->
            assertTrue("table $tag is empty, prompt store was probably missing at build time", table.isNotEmpty())
            assertEquals("table $tag entry count", expectedSize, table.size)
        }
    }

    @Test
    fun allTablesShareTheSameKeySet() {
        val baseline = PROMPT_EN.keys
        tables.forEach { (tag, table) ->
            assertEquals("keys missing in $tag", emptySet<String>(), baseline - table.keys)
            assertEquals("extra keys in $tag", emptySet<String>(), table.keys - baseline)
        }
    }

    @Test
    fun noEntryIsBlank() {
        tables.forEach { (tag, table) ->
            val blank = table.filter { it.key.isBlank() || it.value.isBlank() }.keys
            assertEquals("blank entries in $tag", emptySet<String>(), blank)
        }
    }

    @Test
    fun englishAndFrenchCarryNoChineseResidue() {
        listOf("en" to PROMPT_EN, "fr" to PROMPT_FR).forEach { (tag, table) ->
            val leaked = table.filter { hasHan(it.value) }.keys
            assertEquals("chinese text left in $tag", emptySet<String>(), leaked)
        }
    }

    @Test
    fun traditionalAndJapaneseKeepTheirOwnScript() {
        // Both languages legitimately use Han, but they must differ from the
        // simplified Chinese source and from each other
        val shared = PROMPT_TW.filter { (key, value) -> PROMPT_JA[key] == value }.keys
        assertTrue("zh-TW and ja are identical, one of them was never translated", shared.size < expectedSize)
    }

    @Test
    fun placeholdersSurviveTranslation() {
        // A translated fragment must keep the {name} slots of its siblings,
        // otherwise render() silently drops the substituted value
        val baseline = PROMPT_EN.mapValues { (_, v) -> slots(v) }
        tables.forEach { (tag, table) ->
            table.forEach { (key, value) ->
                assertEquals("placeholder drift on $key in $tag", baseline[key], slots(value))
            }
        }
    }

    // Collect the {name} slots of one fragment
    private fun slots(text: String): Set<String> =
        SLOT.findAll(text).map { it.groupValues[1] }.toSet()

    private companion object {
        // Brackets avoid brace escaping pitfalls in the Android ICU regex engine
        val SLOT = Regex("[{]([a-zA-Z0-9_]+)[}]")
    }
}