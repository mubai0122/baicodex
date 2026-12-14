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
 * Shared fixture for the prompt instrumentation tests. Every case that touches
 * PromptI18n needs a deterministic Cfg.lang, and the user setting must be put
 * back afterwards so running the suite never changes the app language.
 */

package b.ai.prompt

import b.ai.core.cfg.app.Cfg
import org.junit.After
import org.junit.Before

abstract class PromptTestBase {

    private var original = ""

    // Snapshot the user setting before each case and restore it after
    @Before
    fun captureLang() {
        original = Cfg.lang
    }

    // Restore the snapshot so the suite leaves no trace in SharedPreferences
    @After
    fun restoreLang() {
        Cfg.lang = original
    }

    // Force the prompt router into one language for the rest of the case
    protected fun useLang(tag: String) {
        Cfg.lang = tag
    }

    // Any Han character means a missing translation leaked the Chinese source
    protected fun hasHan(text: String): Boolean = HAN.containsMatchIn(text)

    private companion object {
        val HAN = Regex("[\\u3400-\\u4dbf\\u4e00-\\u9fff\\uf900-\\ufaff]")
    }
}
