/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-17
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

// Instrumented tests for the tool and skill entries of the slash panel.
package b.ai.ui.screen.chat.at

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The slash panel has to offer the same picks the @ panel does, and selecting one has to insert a
 * token the mention resolver understands.
 */
@RunWith(AndroidJUnit4::class)
class SlashPickTest {

    private val labels = mapOf(
        "read_file" to "读取文件",
        "flash_module" to "刷模块",
        "tool_help" to "查工具用法"
    )
    private val skills = listOf("思维导图" to "画导图", "writer" to "写稿")

    @Test
    fun emptyTokenListsEverything() {
        val picks = slashPicks("", labels, skills)
        assertEquals(labels.size + skills.size, picks.size)
    }

    @Test
    fun pickInsertsAnAtTokenThatTheResolverUnderstands() {
        val pick = slashPicks("flash", labels, skills).first { it.name == "flash_module" }
        assertEquals("@flash_module ", pick.insert)
    }

    @Test
    fun tokenFiltersByToolNameAndLabel() {
        assertEquals(listOf("read_file"), slashPicks("read", labels, skills).map { it.name })
        assertEquals(listOf("read_file"), slashPicks("读取", labels, skills).map { it.name })
    }

    @Test
    fun tokenFiltersSkillsToo() {
        val picks = slashPicks("思维", labels, skills)
        assertEquals(listOf("思维导图"), picks.map { it.name })
        // The row label must be the display name, which is what the @ panel also inserts
        assertEquals("思维导图", picks.first().label)
        assertEquals("@思维导图 ", picks.first().insert)
    }

    @Test
    fun matchingIsCaseInsensitive() {
        assertEquals(listOf("read_file"), slashPicks("READ", labels, skills).map { it.name })
    }

    @Test
    fun unmatchedTokenReturnsNothingRatherThanEverything() {
        assertTrue(slashPicks("zzz_no_such_thing", labels, skills).isEmpty())
    }

    @Test
    fun picksAreCappedSoThePanelStaysScrollable() {
        val many = (1..40).associate { "tool_$it" to "工具$it" }
        assertTrue(slashPicks("", many, emptyList()).size <= 24)
        assertTrue(slashPicks("", emptyMap(), List(30) { "s$it" to "d$it" }).size <= 12)
    }

    @Test
    fun labelIsTheDescriptionShownOnTheRow() {
        val pick = slashPicks("flash", labels, skills).first { it.name == "flash_module" }
        assertEquals("刷模块", pick.label)
    }
}