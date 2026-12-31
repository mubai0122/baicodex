/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-16
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Covers the choreography tool: registration and the protocol body.
 *
 * The tool is the second injection point of the comprehensive planning mode, so
 * the text it hands back is the whole contract the model works from. The
 * assertions run in Chinese because the Chinese table is the source of truth for
 * the protocol wording, and they check that every state the user spelled out is
 * still present verbatim.
 */

package b.ai.agent.orch

import b.ai.agent.run.prompt.PromptStore
import b.ai.agent.tool.exec.flow.Choreo
import b.ai.agent.tool.Tools
import b.ai.prompt.PromptTestBase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChoreoActivateTest : PromptTestBase() {

    // The directory used by every rendering case
    private val dir = "/sdcard/proj/.baicodex/choreography"

    @Test
    fun toolNameIsRegistered() {
        assertTrue("choreography missing from the tool list", Tools.CHOREO in Tools.all)
        assertEquals("启用编排", Tools.label(Tools.CHOREO))
    }

    @Test
    fun planModeBlocksTheTool() {
        // The tool writes plan files, so it belongs to the blocked set of plan mode
        assertTrue("choreography must stay blocked in plan mode", Tools.PLAN_OFF.contains(Tools.CHOREO))
    }

    @Test
    fun protocolNamesTheThreeMandatoryFiles() {
        useLang("zh-CN")
        val text = PromptStore.choreo(dir)
        listOf(Choreo.PLAN, Choreo.TASK, Choreo.KEY).forEach { name ->
            assertTrue("$name missing from the protocol", text.contains(name))
        }
    }

    @Test
    fun protocolFillsTheDirectoryPlaceholder() {
        useLang("zh-CN")
        val text = PromptStore.choreo(dir)
        assertTrue("directory missing from the protocol", text.contains(dir))
        assertFalse("placeholder left in the protocol", text.contains("{dir}"))
    }

    @Test
    fun protocolCarriesEveryStatusValue() {
        useLang("zh-CN")
        val text = PromptStore.choreo(dir)
        // The five states the user spelled out must survive in the injected text
        listOf("未完成", "正在进行中", "待测试", "已完成", "待修改").forEach { state ->
            assertTrue("state $state missing from the protocol", text.contains(state))
        }
        assertTrue("revision round is missing", text.contains("修改第"))
    }

    @Test
    fun protocolInsistsOnAllTasksAndWeightedKeyPoints() {
        useLang("zh-CN")
        val text = PromptStore.choreo(dir)
        assertTrue("task file does not demand every task", text.contains("所有"))
        assertTrue("key points are not ordered by weight", text.contains("权重"))
    }

    @Test
    fun protocolAsksForThePlanBeforeActing() {
        useLang("zh-CN")
        val text = PromptStore.choreo(dir)
        assertTrue("plan is not required before work starts", text.contains("先把"))
        assertTrue("completion is not ticked off", text.contains("[x]"))
    }
}