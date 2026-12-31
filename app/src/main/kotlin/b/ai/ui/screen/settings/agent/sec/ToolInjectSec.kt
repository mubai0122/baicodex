/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-29
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Tool injection settings section.
 *
 * One card picks the injection mode, the second card lists every tool with a switch that
 * decides whether that tool ships its full parameter table while the mode is partial. The
 * list is paged the same way the permission list is, so a hundred tools do not all compose
 * on one frame.
 */

package b.ai.ui.screen.settings.agent.sec

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import b.ai.R
import b.ai.agent.tool.Tools
import b.ai.core.cfg.app.Cfg
import b.ai.ui.screen.settings.kit.CapSwitch
import b.ai.ui.screen.settings.kit.FollowBlock
import b.ai.ui.screen.settings.ui.sec.TOOL_PAGE
import b.ai.ui.widget.base.GhostButton
import b.ai.ui.widget.base.set.SeCard
import b.ai.ui.widget.base.SectionTitle
import b.ai.ui.widget.base.set.seSecIconOn
import b.ai.ui.widget.base.SelectField

internal fun LazyListScope.toolInjectSec() {
    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(
            stringResource(R.string.se_tool_inject),
            stringResource(R.string.se_tool_inject_sub),
            icon = seSecIconOn(Cfg.seNewPrefix, R.string.se_tool_inject),
        )
        val mode = Cfg.toolInjectMode
        SeCard {
            SelectField(
                stringResource(R.string.se_tool_inject),
                injectModeLabel(mode),
                Cfg.injectModes,
                optionLabel = { injectModeLabel(it) },
                isSelected = { it == mode },
                onSelect = { Cfg.toolInjectMode = it },
            )
        }
    }
    item {
        Spacer(Modifier.height(10.dp))
        val tools = Tools.all.filterNot { it.startsWith(Tools.MCP) }
        var more by remember { mutableStateOf(false) }
        SeCard {
            // The per tool switches only mean something while the mode is partial
            FollowBlock(Cfg.toolInjectMode == Cfg.INJECT_PARTIAL) {
                (if (more) tools else tools.take(TOOL_PAGE)).forEach { tool ->
                    CapSwitch(
                        Tools.label(tool),
                        stringResource(R.string.se_inject_tool_desc),
                        Cfg.toolInjectSchema(tool),
                    ) {
                        Cfg.setToolInjectSchema(tool, it)
                    }
                }
                if (!more && tools.size > TOOL_PAGE) {
                    Spacer(Modifier.height(6.dp))
                    GhostButton(stringResource(R.string.se_tools_more, tools.size - TOOL_PAGE)) {
                        more = true
                    }
                }
            }
        }
    }
}

// Label of one injection mode value
@Composable
private fun injectModeLabel(mode: String): String =
    when (mode) {
        Cfg.INJECT_ALL -> stringResource(R.string.se_inject_all)
        Cfg.INJECT_NAMES -> stringResource(R.string.se_inject_names)
        else -> stringResource(R.string.se_inject_partial)
    }