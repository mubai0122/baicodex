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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.R
import b.ai.agent.run.Agent
import b.ai.core.model.chat.ChatMsg
import b.ai.net.api.llm.text
import b.ai.ui.dialog.BottomSheetCard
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
import b.ai.ui.theme.AccentBlueSoft
import b.ai.ui.theme.OnAccent
import b.ai.ui.theme.SurfaceMuted
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.widget.base.IcCopy
import b.ai.ui.widget.base.tap
import b.ai.ui.widget.base.tapLong
import org.json.JSONObject

internal fun prettyJson(raw: String): String = runCatching {
    JSONObject(raw).toString(2)
}
    .getOrDefault(raw)

@Composable
internal fun SummaryMsg(m: ChatMsg, onLongPress: () -> Unit) {
    var open by remember(m.id) { mutableStateOf(false) }
    val body = m.content.replace(Regex("""\[\[upto:\d+]]"""), "").trim()
    Column(
        Modifier.fillMaxWidth()
            .liquidBg(bubbleShape(12.dp), tint = SurfaceMuted)
            .tapLong(onClick = { open = !open }, onLong = onLongPress)
            .padding(horizontal = bubblePadH(10.dp), vertical = bubblePadV(10.dp)),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.cs_summary),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = TextPrimary,
            )
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.cs_summary_done), fontSize = 10.sp, color = TextSecondary)
            Spacer(Modifier.weight(1f))
            Text(
                if (open) stringResource(R.string.cs_collapse)
                else stringResource(R.string.cs_expand),
                fontSize = 10.sp,
                color = TextSecondary,
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            if (open) body else body.take(110) + if (body.length > 110) "…" else "",
            fontSize = 11.sp,
            color = TextPrimary,
        )
    }
}

@Composable
internal fun SummaryMenuDialog(
    onRegen: () -> Unit,
    onRegenNote: () -> Unit,
    onCopy: () -> Unit,
    onClose: () -> Unit,
) {
    ScrimCard(onDismiss = onClose) {
        Text(
            stringResource(R.string.cs_summary),
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary,
        )
        Spacer(Modifier.height(4.dp))
        Text(stringResource(R.string.cs_sum_menu_desc), fontSize = 11.sp, color = TextSecondary)
        Spacer(Modifier.height(10.dp))
        MenuRow(
            stringResource(R.string.cs_sum_regen),
            stringResource(R.string.cs_sum_regen_desc),
            onRegen,
        )
        MenuRow(
            stringResource(R.string.cs_sum_note),
            stringResource(R.string.cs_sum_note_desc),
            onRegenNote,
        )
        MenuRow(
            stringResource(R.string.cs_copy_content),
            stringResource(R.string.cs_copy_content_desc),
            onCopy,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            stringResource(R.string.cs_cancel),
            fontSize = 12.sp,
            color = TextSecondary,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            modifier =
                Modifier.fillMaxWidth()
                    .liquidBg(RoundedCornerShape(10.dp), tint = SurfaceMuted)
                    .tap { onClose() }
                    .padding(vertical = 11.dp),
        )
    }
}

internal data class PromptReq(val m: ChatMsg, val edit: Boolean)

internal fun copyText(ctx: Context, text: String) {
    runCatching {
        val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("bai", text))
    }
}

@Composable
internal fun MsgMenuDialog(
    m: ChatMsg,
    onEdit: () -> Unit,
    onRegen: () -> Unit,
    onRegenWith: () -> Unit,
    onCopy: () -> Unit,
    onCopyPart: () -> Unit,
    onStar: () -> Unit,
    onSpeak: () -> Unit,
    onDelete: () -> Unit,
    onClose: () -> Unit,
) {

    var del by remember(m.id) { mutableStateOf(false) }

    BottomSheetCard(onDismiss = onClose, maxFrac = 0.82f) {
        Text(
            stringResource(R.string.cs_msg_ops),
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary,
        )
        Spacer(Modifier.height(10.dp))

        Row(
            Modifier.fillMaxWidth()
                .liquidBg(RoundedCornerShape(12.dp), tint = AccentBlueSoft)
                .tap { onCopy() }
                .padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IcCopy(AccentBlue, side = 17.dp, stroke = 1.6.dp)
            Spacer(Modifier.width(9.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.cs_copy_all),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = AccentBlue,
                )
                Text(
                    stringResource(R.string.cs_copy_content_desc),
                    fontSize = 10.sp,
                    color = TextSecondary,
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Column(Modifier.heightIn(max = 340.dp).verticalScroll(glassScrollState())) {
            if (m.role == "user") {
                MenuRow(
                    stringResource(R.string.cs_edit_resend),
                    stringResource(R.string.cs_edit_resend_desc),
                    onEdit,
                )
            } else {
                MenuRow(
                    stringResource(R.string.cs_regen),
                    stringResource(R.string.cs_regen_desc),
                    onRegen,
                )
                MenuRow(
                    stringResource(R.string.cs_regen_hint2),
                    stringResource(R.string.cs_regen_hint_desc2),
                    onRegenWith,
                )
            }

            MenuRow(stringResource(R.string.tx_fda7a982), stringResource(R.string.tx_cadff0ad)) {
                onCopyPart()
            }
            MenuRow(
                if (m.starred) stringResource(R.string.cs_star_off)
                else stringResource(R.string.cs_star),
                if (m.starred) stringResource(R.string.cs_star_off_desc)
                else stringResource(R.string.cs_star_desc),
                onStar,
            )
            if (m.content.isNotBlank()) {
                MenuRow(stringResource(R.string.cs_speak), stringResource(R.string.cs_speak_desc)) {
                    onSpeak()
                }
            }
            MenuRow(
                if (del) stringResource(R.string.cs_del_msg_confirm)
                else stringResource(R.string.cs_del_msg),
                stringResource(R.string.cs_del_msg_desc),
            ) {
                if (del) onDelete() else del = true
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.cs_cancel),
            fontSize = 12.sp,
            color = TextSecondary,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            modifier =
                Modifier.fillMaxWidth()
                    .liquidBg(RoundedCornerShape(10.dp), tint = SurfaceMuted)
                    .tap { onClose() }
                    .padding(vertical = 11.dp),
        )
    }
}

@Composable
internal fun MessageTextSheet(m: ChatMsg, onCopyAll: () -> Unit, onClose: () -> Unit) {
    BottomSheetCard(onDismiss = onClose, maxFrac = 0.86f) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.tx_841c2e0d),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                modifier = Modifier.weight(1f),
            )
            Text(
                stringResource(R.string.tx_2733a243),
                fontSize = 12.sp,
                color = AccentBlue,
                modifier =
                    Modifier.liquidBg(RoundedCornerShape(8.dp), tint = AccentBlueSoft, gate = 0.dp)
                        .tap { onCopyAll() }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(stringResource(R.string.tx_b768f17f), fontSize = 10.sp, color = TextSecondary)
        Spacer(Modifier.height(8.dp))
        Column(Modifier.heightIn(max = 420.dp).verticalScroll(glassScrollState())) {
            androidx.compose.foundation.text.selection.SelectionContainer {
                Text(
                    m.content.replace(Regex("""\[\[upto:\d+]]"""), "").trim(),
                    fontSize = 14.sp,
                    lineHeight = 23.sp,
                    color = TextPrimary,
                )
            }
        }
    }
}

@Composable
internal fun MenuRow(title: String, sub: String, onClick: () -> Unit) {
    Column(
        Modifier.fillMaxWidth()
            .padding(vertical = 3.dp)
            .liquidBg(RoundedCornerShape(10.dp), tint = SurfaceMuted)
            .tap { onClick() }
            .padding(horizontal = 12.dp, vertical = 9.dp),
    ) {
        Text(title, fontSize = 13.sp, color = TextPrimary)
        Text(sub, fontSize = 10.sp, color = TextSecondary)
    }
}

@Composable
internal fun PromptDialog(
    title: String,
    hint: String,
    initial: String,
    confirm: String,
    onClose: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var text by remember { mutableStateOf(initial) }
    ScrimCard(onDismiss = onClose) {
        Text(title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
        Spacer(Modifier.height(4.dp))
        Text(hint, fontSize = 11.sp, color = TextSecondary)
        Spacer(Modifier.height(10.dp))
        Box(
            Modifier.fillMaxWidth()
                .heightIn(min = 90.dp, max = 220.dp)
                .liquidBg(RoundedCornerShape(10.dp), tint = SurfaceMuted)
                .padding(10.dp),
        ) {
            BasicTextField(
                value = text,
                onValueChange = { text = it },
                textStyle =
                    androidx.compose.ui.text.TextStyle(fontSize = 13.sp, color = TextPrimary),
                cursorBrush = SolidColor(AccentBlue),
                modifier = Modifier.fillMaxWidth().verticalScroll(glassScrollState()),
            )
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                stringResource(R.string.cs_cancel),
                fontSize = 12.sp,
                color = TextSecondary,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier =
                    Modifier.weight(1f)
                        .liquidBg(RoundedCornerShape(10.dp), tint = SurfaceMuted)
                        .tap { onClose() }
                        .padding(vertical = 11.dp),
            )
            Text(
                confirm,
                fontSize = 12.sp,
                color = OnAccent,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier =
                    Modifier.weight(1f)
                        .liquidBg(
                            RoundedCornerShape(10.dp),
                            tint = if (text.isBlank()) SurfaceMuted else AccentBlue,
                        )
                        .tap { if (text.isNotBlank()) onConfirm(text.trim()) }
                        .padding(vertical = 11.dp),
            )
        }
    }
}

@Composable
internal fun ErrActions(m: ChatMsg, onFix: (String) -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        ErrChip(stringResource(R.string.cs_fail_retry), primary = true) { Agent.retryErr(m.id) }
        ErrChip(stringResource(R.string.cs_fail_again)) { Agent.resendErr(m.id) }
        if (m.errKind.isNotBlank())
            ErrChip(stringResource(R.string.cs_err_go_cfg)) { onFix(m.errKind) }
    }
}

@Composable
internal fun ErrChip(text: String, primary: Boolean = false, onClick: () -> Unit) {
    Text(
        text,
        fontSize = 11.sp,
        color = if (primary) OnAccent else TextPrimary,
        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        modifier =
            Modifier.liquidBg(
                    RoundedCornerShape(9.dp),
                    tint = if (primary) AccentBlue else SurfaceMuted,
                )
                .tap { onClick() }
                .padding(horizontal = 12.dp, vertical = 7.dp),
    )
}

enum class InfoPanel {
    None,
    Attach,
    Cfg,
    Skill,
    Tag,
    Model,
    Mode,
    Persona,
}
