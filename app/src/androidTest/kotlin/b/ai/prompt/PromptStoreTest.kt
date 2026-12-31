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
 * End to end check of the prompt store under every supported language. Each
 * getter is resolved once per language so a fragment that lost its translation
 * shows up as Chinese text leaking into an English or French system prompt.
 */

package b.ai.prompt

import b.ai.agent.run.prompt.PromptI18n
import b.ai.agent.run.prompt.PromptStore
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PromptStoreTest : PromptTestBase() {

    // Every getter paired with its name, so a failure names the broken fragment
    private val fragments: List<Pair<String, () -> String>> = listOf(
        "modePlan" to { PromptStore.modePlan },
        "modeStandard" to { PromptStore.modeStandard },
        "modeCode" to { PromptStore.modeCode },
        "modeMinimal" to { PromptStore.modeMinimal },
        "modeCreator" to { PromptStore.modeCreator },
        "planChain" to { PromptStore.planChain },
        "planDag" to { PromptStore.planDag },
        "planComplex" to { PromptStore.planComplex },
        "planNoParallel" to { PromptStore.planNoParallel },
        "planDagSilent" to { PromptStore.planDagSilent },
        "planSilent" to { PromptStore.planSilent },
        "planStop" to { PromptStore.planStop },
        "planExtraLabel" to { PromptStore.planExtraLabel },
        "planFullBridge" to { PromptStore.planFullBridge },
        "planFullConfirm" to { PromptStore.planFullConfirm },
        "planFullDual" to { PromptStore.planFullDual },
        "planFullBackup" to { PromptStore.planFullBackup },
        "planFullPriority" to { PromptStore.planFullPriority },
        "rulesBound" to { PromptStore.rulesBound },
        "rulesAbs" to { PromptStore.rulesAbs },
        "ruleMask" to { PromptStore.ruleMask },
        "care" to { PromptStore.care },
        "searchOn" to { PromptStore.searchOn },
        "searchOff" to { PromptStore.searchOff },
        "noTool" to { PromptStore.noTool },
        "noVision" to { PromptStore.noVision },
        "wsNone" to { PromptStore.wsNone },
        "toolHint" to { PromptStore.toolHint },
        "screenStep" to { PromptStore.screenStep },
        "summaryTpl" to { PromptStore.summaryTpl },
        "title" to { PromptStore.title },
        "memOrganizer" to { PromptStore.memOrganizer },
        "subAgent" to { PromptStore.subAgent },
        "memScan" to { PromptStore.memScan },
        // Rendered with a placeholder directory: this checks the template itself
        "choreo" to { PromptStore.choreo("/sdcard/proj/.baicodex/choreography") }
    )

    // Languages whose copy must be free of Han characters
    private val hanFree = listOf("en", "fr")

    // Languages that legitimately use Han characters
    private val hanAllowed = listOf("zh-CN", "zh-TW", "ja")

    @Test
    fun everyFragmentIsNonBlankInEveryLanguage() {
        listOf("zh-CN", "zh-TW", "en", "ja", "fr").forEach { lang ->
            useLang(lang)
            val blank = fragments.filter { it.second().isBlank() }.map { it.first }
            assertTrue("blank fragments under $lang: $blank", blank.isEmpty())
        }
    }

    @Test
    fun latinLanguagesCarryNoChineseResidue() {
        hanFree.forEach { lang ->
            useLang(lang)
            val leaked = fragments.filter { hasHan(it.second()) }.map { it.first }
            assertTrue("chinese left in $lang fragments: $leaked", leaked.isEmpty())
        }
    }

    @Test
    fun asianLanguagesKeepHanText() {
        hanAllowed.forEach { lang ->
            useLang(lang)
            val missing = fragments.filter { !hasHan(it.second()) }.map { it.first }
            assertTrue("$lang fragments lost their Han text: $missing", missing.isEmpty())
        }
    }

    @Test
    fun translationsActuallyDifferFromChinese() {
        useLang("zh-CN")
        val zh = fragments.associate { it.first to it.second() }
        useLang("en")
        val same = fragments.filter { it.second() == zh[it.first] }.map { it.first }
        assertTrue("fragments not translated to en: $same", same.isEmpty())
    }

    @Test
    fun chineseVariantsAreMostlyDistinct() {
        // Some fragments are legitimately identical across both scripts, for
        // example the separator tokens, so the check is that most of them differ
        useLang("zh-CN")
        val simplified = fragments.associate { it.first to it.second() }
        useLang("zh-TW")
        val identical = fragments.filter { it.second() == simplified[it.first] }.map { it.first }
        assertTrue("zh-TW never translated: $identical", identical.size < fragments.size / 2)
    }

    @Test
    fun planLimitRendersTheSubtaskCap() {
        useLang("en")
        val text = PromptStore.planLimit(3)
        assertTrue("cap missing from $text", text.contains("3"))
        assertFalse("placeholder left in $text", text.contains("{n}"))
        assertEqualsEmpty(PromptStore.planLimit(0))
    }

    @Test
    fun wsBoundFillsPathIndexAndTree() {
        useLang("en")
        val text = PromptStore.wsBound("/sdcard/proj", ".index.txt", "- src")
        assertTrue("path missing", text.contains("/sdcard/proj"))
        assertTrue("index missing", text.contains(".index.txt"))
        assertTrue("tree missing", text.contains("- src"))
        assertFalse("placeholder left in $text", text.contains("{"))
    }

    @Test
    fun wsBoundWithoutTreeDropsTheTreeHeading() {
        useLang("en")
        val text = PromptStore.wsBound("/sdcard/proj", ".index.txt", "")
        assertTrue("path missing", text.contains("/sdcard/proj"))
        assertFalse("tree heading left in $text", text.contains("{tree}"))
    }

    @Test
    fun optimizerInjectsTheCallerRules() {
        useLang("en")
        val text = PromptStore.optimizer("keep it short")
        assertTrue("rules missing", text.contains("keep it short"))
        assertFalse("placeholder left in $text", text.contains("{rules}"))
    }

    @Test
    fun toolStampTimeUsesSecondsAboveOneThousand() {
        useLang("en")
        val slow = PromptStore.toolStampTime(1234L)
        assertTrue("seconds format missing in $slow", slow.contains("1.234 s"))
        // Below one second the raw millisecond count reads better than 0.012 s
        val fast = PromptStore.toolStampTime(12L)
        assertTrue("millisecond format missing in $fast", fast.contains("12 ms"))
        assertEqualsEmpty(PromptStore.toolStampTime(0L))
    }

    @Test
    fun toolStampJoinsEveryPart() {
        useLang("en")
        val stamp = PromptStore.toolStamp(listOf("took 1.000 s", "battery 80%"))
        assertTrue("time part missing in $stamp", stamp.contains("took 1.000 s"))
        assertTrue("battery part missing in $stamp", stamp.contains("battery 80%"))
        assertFalse("placeholder left in $stamp", stamp.contains("{"))
        // A blank part must not leave a dangling separator behind
        val single = PromptStore.toolStamp(listOf("took 1.000 s", ""))
        assertFalse("dangling separator in $single", single.contains(";"))
        assertEqualsEmpty(PromptStore.toolStamp(emptyList()))
    }

    @Test
    fun toolStampIsTranslated() {
        useLang("zh-CN")
        val zh = PromptStore.toolStamp(listOf(PromptStore.toolStampTime(500L)))
        assertTrue("chinese time word missing in $zh", zh.contains("耗时"))
        useLang("en")
        val en = PromptStore.toolStamp(listOf(PromptStore.toolStampTime(500L)))
        assertTrue("english time word missing in $en", en.contains("took"))
        assertFalse("chinese leaked into english stamp: $en", hasHan(en))
        useLang("fr")
        val fr = PromptStore.toolStamp(listOf(PromptStore.toolStampTime(500L)))
        assertFalse("chinese leaked into french stamp: $fr", hasHan(fr))
    }

    @Test
    fun diagnoseReportsTheTableCoverage() {
        useLang("en")
        val report = PromptStore.diagnose()
        assertTrue("coverage line missing: $report", report.contains("prompt language: en"))
        assertTrue("entry count missing: $report", report.contains("表内条目：121 条"))
        assertTrue("blank entry reported: $report", report.contains("空值：0 条"))
    }

    @Test
    fun summaryMergeNoteFillsPassCounters() {
        listOf("zh-CN", "en", "ja", "fr", "zh-TW").forEach { lang ->
            useLang(lang)
            val note = PromptI18n.render(
                PromptI18n.pick("sum.merge"),
                mapOf("i" to "2", "n" to "3")
            )
            assertTrue("pass counters missing in $lang: $note", note.contains("2") && note.contains("3"))
            assertFalse("placeholder left in $lang: $note", note.contains("{"))
        }
    }

    @Test
    fun summaryStatLineIsTranslated() {
        useLang("zh-CN")
        val zh = PromptI18n.render(
            PromptI18n.pick("sum.stat"),
            mapOf("turns" to "5", "calls" to "9", "top" to "exec_shell 3次", "skill" to "")
        )
        assertTrue("Chinese stat line lost its marker: $zh", zh.contains("本次统计"))
        assertTrue("counters missing: $zh", zh.contains("5") && zh.contains("9"))
        useLang("en")
        val en = PromptI18n.render(
            PromptI18n.pick("sum.stat"),
            mapOf("turns" to "5", "calls" to "9", "top" to "exec_shell", "skill" to "")
        )
        assertFalse("Chinese leaked into the English stat line: $en", hasHan(en))
        assertTrue("counters missing: $en", en.contains("5") && en.contains("9"))
    }

    @Test
    fun personalityPromptsComeFromTheTables() {
        // Both questionnaire and portrait instructions used to be literals in UserPref
        val keys = listOf("pref.q.sys", "pref.q.user", "pref.sum.sys")
        listOf("zh-CN", "en", "ja", "fr", "zh-TW").forEach { lang ->
            useLang(lang)
            keys.forEach { key ->
                assertTrue("$key is blank under $lang", PromptI18n.pick(key).isNotBlank())
            }
        }
    }

    // Assert a fragment is intentionally empty
    private fun assertEqualsEmpty(text: String) {
        assertTrue("expected empty fragment but got $text", text.isEmpty())
    }
}