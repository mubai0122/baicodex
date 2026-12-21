/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-21
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Pins the id extraction used by the tool detail card.
 *
 * The card turns printed message ids into jump chips, so the parser has to read exactly the
 * shape the two history tools print. These assertions feed it literal samples of that output
 * instead of building it through the exec side, which keeps the contract visible in one place.
 */

package b.ai.ui.screen.chat.dialog

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ChatJumpTest {

    @Test
    fun searchHitsYieldOneTargetPerMessage() {
        val out = """
            找到 2 条包含「抽屉」的消息（用户 1 / 助手 1）：
            - [12-21 08:54] 修复侧边抽屉 · 用户（id=413 session=7b1e2c9a-1111-2222-3333-444455556666）
              有时候点三点进设置抽屉不关
            - [12-21 08:55] 修复侧边抽屉 · 助手（AI）（id=414 session=7b1e2c9a-1111-2222-3333-444455556666）
              根因是守卫看的是 targetValue
        """.trimIndent()
        val jumps = chatJumpTargets(out)
        assertEquals(2, jumps.size)
        assertEquals(413L, jumps[0].id)
        assertEquals(414L, jumps[1].id)
        // Both hits come from the same session, so every chip must carry that session id
        assertEquals("7b1e2c9a-1111-2222-3333-444455556666", jumps[0].sessionId)
        assertEquals(jumps[0].sessionId, jumps[1].sessionId)
    }

    @Test
    fun contextRowsAllShareTheHeaderSession() {
        val out = """
            会话「修复抽屉」（session=7b1e2c9a-1111-2222-3333-444455556666），锚点 id=414 的前 1 / 后 1 条：

              12-21 08:54 用户（id=413）
                有时候点三点进设置抽屉不关

            ▶ 12-21 08:55 助手（AI）（id=414）
                根因是守卫看的是 targetValue
        """.trimIndent()
        val jumps = chatJumpTargets(out)
        assertEquals(listOf(413L, 414L), jumps.map { it.id })
        assertTrue(jumps.all { it.sessionId == "7b1e2c9a-1111-2222-3333-444455556666" })
    }

    @Test
    fun aRepeatedIdIsOfferedOnlyOnce() {
        // 锚点 id appears both in the header line and on the row itself
        val out = "锚点 id=77 的前 1 / 后 0 条：\n▶ 12-21 09:00 用户（id=77）\n  正文"
        val jumps = chatJumpTargets(out)
        assertEquals(1, jumps.size)
        assertEquals(77L, jumps[0].id)
    }

    @Test
    fun missingSessionStaysEmptyForTheCallerToFill() {
        val jumps = chatJumpTargets("- [12-21 09:00] 某会话 · 用户（id=9）\n  正文")
        assertEquals(1, jumps.size)
        // An empty session means "the session already on screen", decided by the caller
        assertEquals("", jumps[0].sessionId)
    }

    @Test
    fun zeroAndGarbageIdsAreIgnored() {
        val out = "id=0 id=abc id= id=12"
        assertEquals(listOf(12L), chatJumpTargets(out).map { it.id })
    }

    @Test
    fun blankOutputHasNoTargets() {
        assertTrue(chatJumpTargets("").isEmpty())
        assertTrue(chatJumpTargets("   \n  ").isEmpty())
    }

    @Test
    fun onlyTheTwoHistoryToolsOfferJumps() {
        assertTrue(isChatHistoryTool("chat_search"))
        assertTrue(isChatHistoryTool("chat_context"))
        // A shell dump is full of "id=" lines and must never grow jump chips
        assertFalse(isChatHistoryTool("exec_shell"))
        assertFalse(isChatHistoryTool("read_file"))
        assertFalse(isChatHistoryTool(null))
    }
} //解析可跳转目标测试