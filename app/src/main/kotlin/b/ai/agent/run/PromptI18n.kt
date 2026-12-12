/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This file resolves the prompt injection language and serves the translated
 * copy of every system prompt fragment. Chinese stays the source of truth: it
 * lives in the Kotlin fallbacks and in the build time seeds, while the other
 * four languages are shipped as static tables here.
 */

package b.ai.agent.run

import b.ai.core.cfg.app.Cfg
import b.ai.core.cfg.app.Lang

object PromptI18n {

    /**
     * Language actually used for prompt injection.
     * The user setting wins; an empty setting follows the system locale.
     */
    fun tag(): String {
        val raw = Cfg.lang.trim()
        val src = if (raw.isBlank()) Lang.systemTag() else raw
        return when {
            // A traditional tag may carry a region (zh-TW) or only a script (zh-Hant),
            // both must land on the traditional table
            src.startsWith("zh") && (src.contains("TW") || src.contains("HK") || src.contains("MO") ||
                src.contains("Hant")) -> "zh-TW"
            src.startsWith("zh") -> "zh-CN"
            src.startsWith("en") -> "en"
            src.startsWith("ja") -> "ja"
            src.startsWith("fr") -> "fr"
            // Russian UI reuses the English prompt table until a Russian one ships.
            src.startsWith("ru") -> "en"
            else -> "zh-CN"
        }
    } // resolved prompt language

    /** Table for the given tag; Chinese returns empty because it needs no lookup */
    private fun table(tag: String): Map<String, String> = when (tag) {
        "en" -> PROMPT_EN
        "ja" -> PROMPT_JA
        "fr" -> PROMPT_FR
        "zh-TW" -> PROMPT_TW
        else -> emptyMap()
    } // language table

    /**
     * Localised fragment: returns the Chinese expression when the chosen language
     * is Chinese, otherwise the translated entry. A missing entry falls back to
     * Chinese so a new key can never blank out a prompt segment.
     */
    fun pick(key: String, zh: String): String {
        val tag = tag()
        if (tag == "zh-CN") return zh
        return table(tag)[key]?.takeIf { it.isNotBlank() } ?: zh
    } // localised text

    /** Template lookup for fragments that carry {name} placeholders */
    fun template(key: String, zh: String): String = pick(key, zh)

    /** Fill {name} placeholders */
    fun render(tpl: String, vars: Map<String, String>): String {
        var s = tpl
        vars.forEach { (k, v) -> s = s.replace("{$k}", v) }
        return s
    } // placeholder rendering

    /** Diagnostics: key count available for the active language */
    fun coverage(): String {
        val tag = tag()
        return "prompt language: $tag, entries=${table(tag).size}"
    } // coverage line
} // prompt localisation router
