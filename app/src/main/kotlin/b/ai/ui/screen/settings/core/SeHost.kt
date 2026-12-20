/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-15 06:10:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */


package b.ai.ui.screen.settings.core

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import b.ai.agent.persona.Persona
import b.ai.core.plugin.skill.Skill
import b.ai.core.plugin.skill.SkillPack
import b.ai.net.mcp.McpServer
import b.ai.ui.screen.stat.StatUi
import b.ai.ui.widget.PickItem

@Stable
internal class SeHost {
    var onBack: () -> Unit = {}
    var onOpenFeedback: () -> Unit = {}
    var onOpenPet: () -> Unit = {}
    var onOpenStars: () -> Unit = {}
    var onOpenMemory: () -> Unit = {}
    var onOpenDsh: () -> Unit = {}
    var onOpenChatMsg: (String, Long) -> Unit = { _, _ -> }
    var tab by mutableIntStateOf(0)
    var rewardOpen by mutableStateOf(false)
    var dsImportOpen by mutableStateOf(false)
    var grokImportOpen by mutableStateOf(false)
    var shareImportOpen by mutableStateOf(false)
    var taskDraft by mutableStateOf(false)
    var flowDraft by mutableStateOf(false)
    var a2aDraft by mutableStateOf(false)
    var triggerDraft by mutableStateOf(false)
    var draft by mutableStateOf<Skill?>(null)
    var personaDraft by mutableStateOf<Persona?>(null)
    var mcpDraft by mutableStateOf<McpServer?>(null)
    var packDraft by mutableStateOf<SkillPack?>(null)
    var pick by mutableStateOf<Pair<String, List<PickItem>>?>(null)
    var find by mutableStateOf(false)
    var fq by mutableStateOf("")
    var searchHits: List<SeHit> = emptyList()
    var locate by mutableStateOf("")
    var locateTip by mutableStateOf("")
    var locateSeq by mutableIntStateOf(0)
    var listTop by mutableFloatStateOf(0f)
    var listH by mutableFloatStateOf(0f)
    var stats by mutableStateOf(0 to 0)
    val statUi = StatUi()
    var pageScroll by mutableStateOf<LazyListState?>(null)
} //shared settings state