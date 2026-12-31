/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:20
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.screen.chat.dialog

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.R
import b.ai.agent.tool.Tools
import b.ai.core.model.chat.ChatMsg
import b.ai.net.api.llm.text
import b.ai.ui.dialog.ScrimCard
import b.ai.ui.glass.fx.glassScrollState
import b.ai.ui.glass.fx.liquidBg
import b.ai.ui.screen.chat.at.*
import b.ai.ui.screen.chat.list.*
import b.ai.ui.screen.chat.list.diff.*
import b.ai.ui.screen.chat.list.fold.*
import b.ai.ui.screen.chat.main.*
import b.ai.ui.screen.chat.main.bar.*
import b.ai.ui.screen.chat.main.input.*
import b.ai.ui.screen.chat.main.menu.*
import b.ai.ui.screen.chat.sheet.*
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.DangerRed
import b.ai.ui.theme.DangerRedSoft
import b.ai.ui.theme.OkGreen
import b.ai.ui.theme.OnAccent
import b.ai.ui.theme.SurfaceMuted
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.theme.WarnAmber
import b.ai.ui.theme.WarnAmberSoft
import b.ai.ui.widget.base.Tag
import b.ai.ui.widget.base.tap

object ToolUi {
    var demo by mutableStateOf<ChatMsg?>(null)
}

@Composable
internal fun ToolDetailDialog(
    m: ChatMsg,
    onClose: () -> Unit,
    onFeedback: () -> Unit = {},
    onJump: (ChatJump) -> Unit = {},
) {
    val ctx = LocalContext.current
    val state = remember(m.id, m.isError, m.truncated, m.content) { ToolReport.stateOf(m) }

    val reportable = state != ToolState.OK
    var shareErr by remember(m.id) { mutableStateOf("") }
    val args = remember(m.id, m.toolCallId) { argsOf(m) }

    val split = remember(m.id, m.content) { splitDiff(m.content) }

    val outLines =
        remember(split) {
            val ls = split.first.split("\n")
            if (ls.isNotEmpty() && ls.last().isEmpty()) ls.dropLast(1) else ls
        }

    val jumps =
        remember(m.id, m.toolName, split.first) {
            if (isChatHistoryTool(m.toolName)) chatJumpTargets(split.first) else emptyList()
        }
    var copied by remember(m.id) { mutableStateOf(false) }
    ScrimCard(onDismiss = onClose) {
        Column(Modifier.weight(1f, fill = true).verticalScroll(glassScrollState())) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    Tools.label(m.toolName ?: ""),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                )
                Spacer(Modifier.width(8.dp))
                when (state) {
                    ToolState.ERROR ->
                        Tag(stringResource(R.string.cs_fail), DangerRed, DangerRedSoft)
                    ToolState.TRUNCATED ->
                        Tag(stringResource(R.string.cs_trunc), WarnAmber, WarnAmberSoft)
                    ToolState.OK -> Tag(stringResource(R.string.cs_done), OkGreen, SurfaceMuted)
                }
            }
            Spacer(Modifier.height(10.dp))
            if (!args.isNullOrBlank()) {
                Text(stringResource(R.string.cs_params), fontSize = 11.sp, color = TextSecondary)
                Spacer(Modifier.height(4.dp))
                Box(
                    Modifier.fillMaxWidth()
                        .heightIn(max = 160.dp)
                        .liquidBg(RoundedCornerShape(10.dp), tint = SurfaceMuted)
                        .padding(10.dp)
                        .verticalScroll(glassScrollState()),
                ) {
                    Text(
                        prettyJson(args),
                        fontSize = 11.sp,
                        color = TextPrimary,
                        fontFamily = FontFamily.Monospace,
                    )
                }
                Spacer(Modifier.height(10.dp))
            }

            Text(
                stringResource(R.string.cs_out_stat, outLines.size, split.first.length),
                fontSize = 11.sp,
                color = TextSecondary,
            )

            if (jumps.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    jumps.take(24).forEach { j ->
                        Box(
                            Modifier.liquidBg(RoundedCornerShape(8.dp), tint = AccentBlue)
                                .tap { onJump(j) }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        ) {
                            Text(
                                stringResource(R.string.cs_jump_to, j.id),
                                fontSize = 11.sp,
                                color = OnAccent,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            Box(
                Modifier.fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .liquidBg(RoundedCornerShape(10.dp), tint = SurfaceMuted)
                    .padding(10.dp)
                    .verticalScroll(glassScrollState()),
            ) {
                Column {
                    if (split.first.isBlank()) {
                        Text(
                            stringResource(R.string.cs_no_output),
                            fontSize = 11.sp,
                            color = if (m.isError) DangerRed else TextPrimary,
                            fontFamily = FontFamily.Monospace,
                        )
                    } else {

                        NumberedOutput(
                            text = split.first,
                            highlight = isShellTool(m.toolName) || m.isError,
                        )
                    }
                    if (split.second.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        DiffView(split.second, scroll = false, file = diffFileOf(args))
                    }
                }
            }

            if (m.toolMs > 0) {
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(R.string.cs_elapsed) + msText(m.toolMs),
                    fontSize = 11.sp,
                    color = TextSecondary,
                    fontFamily = FontFamily.Monospace,
                )
            }
        }

        if (reportable && shareErr.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(shareErr, fontSize = 11.sp, color = DangerRed)
        }
        Spacer(Modifier.height(12.dp))

        if (reportable) {
            Row(
                Modifier.fillMaxWidth().height(46.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ToolBtn(
                    stringResource(R.string.cs_share_log),
                    Modifier.weight(1f),
                    primary = true,
                ) {
                    shareErr = ToolReport.share(ctx, m).orEmpty()
                }
                ToolBtn(
                    stringResource(R.string.cs_report),
                    Modifier.weight(1f),
                    primary = true,
                ) {
                    ToolReport.toFeedback(m)
                    onFeedback()
                }
            }
            Spacer(Modifier.height(8.dp))
        }

        Row(
            Modifier.fillMaxWidth().height(46.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                Modifier.weight(1f)
                    .fillMaxHeight()
                    .liquidBg(RoundedCornerShape(10.dp), tint = SurfaceMuted)
                    .tap {
                        runCatching {
                            val cm =
                                ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("bai", split.first))
                        }
                        copied = true
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    if (copied) stringResource(R.string.cs_copied)
                    else stringResource(R.string.cs_copy_output),
                    fontSize = 12.sp,
                    color = TextSecondary,
                    maxLines = 1,
                )
            }
            Box(
                Modifier.weight(1f)
                    .fillMaxHeight()
                    .liquidBg(RoundedCornerShape(10.dp), tint = AccentBlue)
                    .tap { onClose() },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    stringResource(R.string.cs_close),
                    fontSize = 12.sp,
                    color = OnAccent,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun ToolBtn(
    text: String,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    onClick: () -> Unit,
) {
    Box(
        modifier =
            modifier
                .fillMaxHeight()
                .liquidBg(
                    RoundedCornerShape(10.dp),
                    tint = if (primary) AccentBlue else SurfaceMuted,
                )
                .tap { onClick() }
                .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            fontSize = 12.sp,
            color = if (primary) OnAccent else TextPrimary,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            maxLines = 1,
        )
    }
}