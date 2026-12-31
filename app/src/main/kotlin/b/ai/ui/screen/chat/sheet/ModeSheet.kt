/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:21
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.screen.chat.sheet

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.R
import b.ai.agent.run.Agent
import b.ai.core.cfg.app.AgentMode
import b.ai.core.cfg.app.Cfg
import b.ai.ui.glass.fx.liquidBg
import b.ai.ui.input.SheetHead
import b.ai.ui.input.SheetShell
import b.ai.ui.screen.chat.at.*
import b.ai.ui.screen.chat.dialog.*
import b.ai.ui.screen.chat.list.*
import b.ai.ui.screen.chat.list.diff.*
import b.ai.ui.screen.chat.list.fold.*
import b.ai.ui.screen.chat.main.*
import b.ai.ui.screen.chat.main.bar.*
import b.ai.ui.screen.chat.main.input.*
import b.ai.ui.screen.chat.main.menu.*
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.AccentBlueSoft
import b.ai.ui.theme.SurfaceMuted
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.widget.base.IcInfo
import b.ai.ui.widget.base.tap

@Composable
internal fun ModeCard(onClose: () -> Unit) {
    SheetShell {
        SheetHead(stringResource(R.string.mode_title), onClose)

        Column(Modifier.fillMaxWidth()) {
            AgentMode.entries.forEach { m ->
                val on = Cfg.agentMode == m

                var tipOn by remember(m) { mutableStateOf(false) }
                Column(
                    Modifier.fillMaxWidth()
                        .padding(vertical = 3.dp)
                        .liquidBg(
                            RoundedCornerShape(12.dp),
                            tint = if (on) b.ai.ui.theme.AccentBlueSoft else SurfaceMuted,
                        )
                        .tap {
                            Agent.setAgentMode(m)
                            onClose()
                        }
                        .padding(horizontal = 11.dp, vertical = 9.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    stringResource(m.labelRes),
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (on) AccentBlue else TextPrimary,
                                )
                                if (m.noInject) {

                                    Spacer(Modifier.width(5.dp))
                                    Box(
                                        Modifier.size(18.dp).tap { tipOn = !tipOn },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        IcInfo(TextSecondary, side = 14.dp)
                                    }
                                }
                            }
                            Text(
                                stringResource(m.descRes),
                                fontSize = 10.5.sp,
                                color = TextSecondary,
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        if (on) {
                            Icon(
                                Icons.Filled.Check,
                                contentDescription = null,
                                tint = AccentBlue,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }

                    if (m.noInject && tipOn) {
                        Text(
                            stringResource(R.string.mode_none_tip),
                            fontSize = 10.5.sp,
                            color = TextSecondary,
                            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                        )
                    }
                }
            }
        }
    }
}
