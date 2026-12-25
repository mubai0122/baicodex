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
import b.ai.agent.run.PROMPT_ZH
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PromptTableTest : PromptTestBase() {

    // Every shipped language table, keyed by its runtime tag. Chinese is included
    // because its bodies were migrated out of this source tree as well, so the
    // generated table is now the only carrier of the Chinese prompt text.
    private val tables: Map<String, Map<String, String>> = mapOf(
        "en" to PROMPT_EN,
        "tw" to PROMPT_TW,
        "ja" to PROMPT_JA,
        "fr" to PROMPT_FR,
        "zh" to PROMPT_ZH
    )

    // Entry count of a complete table, matching the source prompt store
    private val expectedSize = 129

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
        // otherwise render() silently drops the substituted value. A table may also
        // carry its own extra slots as long as the caller substitutes them, which is
        // why the check is "baseline is a subset of the translated slots".
        val baseline = PROMPT_EN.mapValues { (_, v) -> slots(v) }
        tables.forEach { (tag, table) ->
            table.forEach { (key, value) ->
                val expected = baseline[key] ?: emptySet<String>()
                val actual = slots(value)
                assertEquals("placeholder drift on $key in $tag", emptySet<String>(), expected - actual)
                val extra = actual - expected
                assertEquals("unexpected placeholder on $key in $tag", emptySet<String>(), extra - RUNTIME_SLOTS)
            }
        }
    }

    // Slots the runtime substitutes for everyone, not only for the Chinese table
    private val RUNTIME_SLOTS: Set<String> = setOf(
        "acc", "bad", "budget", "day", "fresh", "index", "keep", "level", "limit",
        "ms", "name", "names", "n", "parts", "path", "pos", "reason", "rules",
        "stop", "time", "tree", "words"
    )

    // Collect the {name} slots of one fragment
    private fun slots(text: String): Set<String> =
        SLOT.findAll(text).map { it.groupValues[1] }.toSet()

    private companion object {
        // Brackets avoid brace escaping pitfalls in the Android ICU regex engine
        val SLOT = Regex("[{]([a-zA-Z0-9_]+)[}]")
    }
}