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

package b.ai.agent.run.prompt

import b.ai.agent.run.PROMPT_EN
import b.ai.agent.run.PROMPT_FR
import b.ai.agent.run.PROMPT_JA
import b.ai.agent.run.PROMPT_TW
import b.ai.agent.run.PROMPT_ZH
import b.ai.core.cfg.app.Cfg
import b.ai.core.cfg.app.lang.Lang

object PromptI18n {

    fun tag(): String {
        val raw = Cfg.lang.trim()
        val src = if (raw.isBlank()) Lang.systemTag() else raw
        return when {
            src.startsWith("zh") &&
                (src.contains("TW") ||
                    src.contains("HK") ||
                    src.contains("MO") ||
                    src.contains("Hant")) -> "zh-TW"
            src.startsWith("zh") -> "zh-CN"
            src.startsWith("en") -> "en"
            src.startsWith("ja") -> "ja"
            src.startsWith("fr") -> "fr"
            src.startsWith("ru") -> "en"
            else -> "zh-CN"
        }
    }

    private fun table(tag: String): Map<String, String> =
        when (tag) {
            "en" -> PROMPT_EN
            "ja" -> PROMPT_JA
            "fr" -> PROMPT_FR
            "zh-TW" -> PROMPT_TW
            else -> PROMPT_ZH
        }

    fun pick(key: String, zh: String = ""): String {
        val hit = table(tag())[key]
        if (!hit.isNullOrBlank()) return hit
        return zh
    }

    fun template(key: String, zh: String = ""): String = pick(key, zh)

    fun entries(): Map<String, String> = table(tag())

    fun render(tpl: String, vars: Map<String, String>): String {
        var s = tpl
        vars.forEach { (k, v) -> s = s.replace("{$k}", v) }
        return s
    }

    fun coverage(): String {
        val tag = tag()
        return "prompt language: $tag, entries=${table(tag).size}"
    }
}