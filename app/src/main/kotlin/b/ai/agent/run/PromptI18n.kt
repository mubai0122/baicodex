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

    /**
     * Table for the given tag. Chinese reads the generated table as well, because the
     * Chinese prompt bodies live in gradle/prompt.gradle.kts (kept out of git) and are
     * no longer compiled into this source tree as string literals.
     */
    private fun table(tag: String): Map<String, String> = when (tag) {
        "en" -> PROMPT_EN
        "ja" -> PROMPT_JA
        "fr" -> PROMPT_FR
        "zh-TW" -> PROMPT_TW
        else -> PROMPT_ZH
    } // language table

    /**
     * Localised fragment.
     *
     * The table is authoritative for every language, including Chinese. The second
     * argument is only a last resort used when a build ran without
     * gradle/prompt.gradle.kts, so it must stay empty in this source tree.
     */
    fun pick(key: String, zh: String = ""): String {
        val hit = table(tag())[key]
        if (!hit.isNullOrBlank()) return hit
        return zh
    } // localised text

    /** Template lookup for fragments that carry {name} placeholders */
    fun template(key: String, zh: String = ""): String = pick(key, zh)

    /** Whole table for the active language, used by the diagnostics panel */
    fun entries(): Map<String, String> = table(tag())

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