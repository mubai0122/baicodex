/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-23
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Compact title row behaviour: the short model label and the budget ring placement.
 */

package b.ai.ui.screen.chat.main

import org.junit.Assert.assertEquals
import org.junit.Test

class TopBarLabelTest {

    @Test
    fun modelKeepsOnlyFirstHyphenField() {
        assertEquals("deepseek", shortModelLabel("deepseek-flash"))
        assertEquals("gpt", shortModelLabel("gpt-4o-mini"))
        assertEquals("qwen3", shortModelLabel("qwen3-max"))
    }

    @Test
    fun modelWithoutHyphenStaysWhole() {
        assertEquals("claude", shortModelLabel("claude"))
        assertEquals("deepseek", shortModelLabel("deepseek"))
    }

    @Test
    fun blankOrLeadingHyphenKeepsOriginal() {
        assertEquals("", shortModelLabel(""))
        assertEquals("-x", shortModelLabel("-x"))
    }

    @Test
    fun surroundingSpacesAreTrimmed() {
        assertEquals("deepseek", shortModelLabel("  deepseek-flash "))
    }

    @Test
    fun ringLeavesInputBarInMinimalTitleBarMode() {
        assertEquals(false, ringOnInputBar(minimalInput = true, minimalBar = true))
        assertEquals(true, ringOnInputBar(minimalInput = true, minimalBar = false))
        assertEquals(false, ringOnInputBar(minimalInput = false, minimalBar = true))
        assertEquals(false, ringOnInputBar(minimalInput = false, minimalBar = false))
    }
}