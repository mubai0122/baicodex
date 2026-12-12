/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:04
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.core.cfg.app

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

object Lang {
    val options = listOf(
        "" to "跟随系统",
        "zh-CN" to "简体中文",
        "zh-TW" to "繁體中文",
        "en" to "English",
        "ja" to "日本語",
        "fr" to "Français",
        "ru" to "Русский"
    )

    val codes = options.map { it.first }.filter { it.isNotEmpty() }

    fun wrap(base: Context): Context {
        val tag = Cfg.lang
        if (tag.isBlank()) return base
        val loc = runCatching { Locale.forLanguageTag(tag) }.getOrNull() ?: return base
        val cfg = Configuration(base.resources.configuration)
        cfg.setLocale(loc)
        cfg.setLayoutDirection(loc)
        return base.createConfigurationContext(cfg)
    } //换语言的 Context 包装

    fun systemTag(): String {
        val l = Locale.getDefault()
        val tag = l.language + if (l.country.isBlank()) "" else "-" + l.country
        return when {
            // Traditional Chinese arrives as a region tag from the system locale, but a
            // script tag is accepted too so a manual setting cannot slip through
            tag.startsWith("zh") && (tag.contains("TW") || tag.contains("HK") || tag.contains("MO") ||
                tag.contains("Hant")) -> "zh-TW"
            tag.startsWith("zh") -> "zh-CN"
            tag.startsWith("en") -> "en"
            tag.startsWith("ja") -> "ja"
            tag.startsWith("fr") -> "fr"
            tag.startsWith("ru") -> "ru"
            else -> "zh-CN"
        }
    } //系统语言映射
} //界面语言
