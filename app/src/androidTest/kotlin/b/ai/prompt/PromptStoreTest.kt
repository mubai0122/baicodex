/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * End to end check of the prompt store under every supported language. Each
 * getter is resolved once per language so a fragment that lost its translation
 * shows up as Chinese text leaking into an English or French system prompt.
 */

package b.ai.prompt

import b.ai.agent.run.PromptStore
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
        "memScan" to { PromptStore.memScan }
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
    fun chineseVariantsAreNotIdentical() {
        useLang("zh-CN")
        val simplified = fragments.associate { it.first to it.second() }
        useLang("zh-TW")
        val same = fragments.filter { it.second() == simplified[it.first] }.map { it.first }
        assertTrue("zh-TW still identical to zh-CN: $same", same.isEmpty())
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
    fun diagnoseReportsTheInjectedSeedCount() {
        useLang("en")
        val report = PromptStore.diagnose()
        assertTrue("coverage line missing: $report", report.contains("prompt language: en"))
        assertTrue("seed count missing: $report", report.contains("/25 条已注入"))
    }

    // Assert a fragment is intentionally empty
    private fun assertEqualsEmpty(text: String) {
        assertTrue("expected empty fragment but got $text", text.isEmpty())
    }
}