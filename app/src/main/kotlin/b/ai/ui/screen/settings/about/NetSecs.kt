/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:23
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.screen.settings.about

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.MainActivity
import b.ai.R
import b.ai.core.cfg.app.Cfg
import b.ai.core.plugin.skill.Skill
import b.ai.core.plugin.skill.Skills
import b.ai.device.sys.host.SecureWin
import b.ai.native.security.Guard
import b.ai.native.security.Mask
import b.ai.net.api.llm.text
import b.ai.net.doc.MaskRules
import b.ai.net.mcp.Mcp
import b.ai.net.mcp.McpServer
import b.ai.ui.dialog.perm.GuardBusyDialog
import b.ai.ui.dialog.perm.GuardOffDialog
import b.ai.ui.dialog.perm.GuardProgressDialog
import b.ai.ui.dialog.perm.GuardWarnDialog
import b.ai.ui.dialog.HostInOverlay
import b.ai.ui.dialog.perm.MaskWarnDialog
import b.ai.ui.dialog.ScrimCard
import b.ai.ui.dialog.SimpleDialog
import b.ai.ui.dialog.perm.guardStateText
import b.ai.ui.glass.fx.glassScrollState
import b.ai.ui.glass.fx.liquidBg
import b.ai.ui.screen.settings.agent.*
import b.ai.ui.screen.settings.agent.dev.*
import b.ai.ui.screen.settings.agent.dsh.*
import b.ai.ui.screen.settings.agent.sec.*
import b.ai.ui.screen.settings.chat.*
import b.ai.ui.screen.settings.core.*
import b.ai.ui.screen.settings.core.se.*
import b.ai.ui.screen.settings.core.ui.*
import b.ai.ui.screen.settings.ia.*
import b.ai.ui.screen.settings.ia.hub.*
import b.ai.ui.screen.settings.ia.term.*
import b.ai.ui.screen.settings.kit.*
import b.ai.ui.screen.settings.kit.sec.*
import b.ai.ui.screen.settings.model.card.prov.*
import b.ai.ui.screen.settings.model.card.sec.*
import b.ai.ui.screen.settings.model.local.*
import b.ai.ui.screen.settings.model.local.dlg.*
import b.ai.ui.screen.settings.model.setup.*
import b.ai.ui.screen.settings.model.setup.pick.*
import b.ai.ui.screen.settings.perm.*
import b.ai.ui.screen.settings.perm.a11y.*
import b.ai.ui.screen.settings.ui.*
import b.ai.ui.screen.settings.ui.sec.*
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.AccentBlueSoft
import b.ai.ui.theme.DangerRed
import b.ai.ui.theme.DangerRedSoft
import b.ai.ui.theme.OkGreen
import b.ai.ui.theme.OnAccent
import b.ai.ui.theme.SurfaceMuted
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.widget.base.Field
import b.ai.ui.widget.base.GhostButton
import b.ai.ui.widget.base.IcLink
import b.ai.ui.widget.base.set.SeCard
import b.ai.ui.widget.base.set.SeSwitch
import b.ai.ui.widget.base.set.SeSwitchDefaults
import b.ai.ui.widget.base.SectionTitle
import b.ai.ui.widget.base.set.seSecIconOn
import b.ai.ui.widget.base.tap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun GuardSection() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var on by remember { mutableStateOf(Guard.on) }
    var mode by remember { mutableStateOf(0) }
    var tip by remember { mutableStateOf("") }
    var step by remember { mutableIntStateOf(1) }
    SeCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.se_gd_title), fontSize = 14.sp, color = TextPrimary)
                Text(
                    guardStateText(),
                    fontSize = 11.sp,
                    color = if (on && !Guard.ready) DangerRed else TextSecondary,
                )
            }
            SeSwitch(
                checked = on,
                onCheckedChange = { want -> if (want != on) mode = if (want) 1 else 2 },
                colors = SeSwitchDefaults.colors(checkedTrackColor = AccentBlue),
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.se_gd_note),
            fontSize = 11.sp,
            color = TextSecondary,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            stringResource(R.string.se_gd_covers),
            fontSize = 10.sp,
            color = TextSecondary,
        )
        if (tip.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(tip, fontSize = 11.sp, color = TextSecondary)
        }
    }
    HostInOverlay(mode != 0) {
        when (mode) {
            1 ->
                GuardWarnDialog(
                    cost =
                        if (Guard.lastCostMs > 0)
                            String.format(
                                stringResource(R.string.tx_1da7adbb),
                                Guard.lastCostMs / 1000f,
                            )
                        else stringResource(R.string.tx_09e4e337),
                    device = Guard.deviceName(),
                    onCancel = { mode = 0 },
                    onConfirm = {
                        step = 1
                        mode = 3
                        scope.launch {
                            val done =
                                withContext(Dispatchers.IO) {
                                    runCatching { Guard.enable { step = it } }.getOrDefault(false)
                                }
                            on = Guard.on
                            mode = 0
                            if (done) {
                                tip = ctx.getString(R.string.se_gd_tip_on)
                            } else {
                                Toast.makeText(ctx, R.string.se_gd_fail, Toast.LENGTH_LONG).show()
                            }
                        }
                    },
                )
            2 ->
                GuardOffDialog(
                    onCancel = { mode = 0 },
                    onConfirm = {
                        mode = 5
                        scope.launch {
                            withContext(Dispatchers.IO) { runCatching { Guard.disable() } }
                            on = false
                            mode = 4
                        }
                    },
                )
            3 -> GuardProgressDialog(step)
            5 -> GuardBusyDialog(stringResource(R.string.se_gd_busy))
            4 ->
                SimpleDialog(
                    stringResource(R.string.se_gd_cleared_title),
                    stringResource(R.string.se_gd_cleared_body),
                    onClose = { android.os.Process.killProcess(android.os.Process.myPid()) },
                )
        }
    }
}

@Composable
internal fun ProtectSection() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var mask by remember { mutableStateOf(Cfg.maskOut) }
    var shot by remember { mutableStateOf(Cfg.noShot) }
    var warn by remember { mutableStateOf(false) }
    var tip by remember { mutableStateOf("") }
    var shape by remember { mutableIntStateOf(Mask.shape()) }
    SeCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.se_pt_mask_t), fontSize = 14.sp, color = TextPrimary)
                Text(
                    if (mask) stringResource(R.string.se_pt_mask_on)
                    else stringResource(R.string.se_pt_mask_off),
                    fontSize = 11.sp,
                    color = if (mask) AccentBlue else TextSecondary,
                )
            }
            SeSwitch(
                checked = mask,
                onCheckedChange = { want ->
                    if (want != mask) {
                        if (want) {
                            warn = true
                        } else {
                            Cfg.maskOut = false
                            mask = false
                            tip = ""
                        }
                    }
                },
                colors = SeSwitchDefaults.colors(checkedTrackColor = AccentBlue),
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.se_pt_mask_note), fontSize = 11.sp, color = TextSecondary)
        Spacer(Modifier.height(6.dp))
        Text(stringResource(R.string.se_pt_mask_stream), fontSize = 10.sp, color = TextSecondary)
        if (mask) {
            Spacer(Modifier.height(6.dp))
            Text(
                stringResource(R.string.se_pt_mask_rules, (shape shr 8) and 0xFF, shape and 0xFF),
                fontSize = 10.sp,
                color = TextSecondary,
            )
        }
        if (tip.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(tip, fontSize = 11.sp, color = TextSecondary)
        }
    }
    Spacer(Modifier.height(10.dp))
    SeCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.se_pt_shot_t), fontSize = 14.sp, color = TextPrimary)
                Text(
                    if (shot) stringResource(R.string.se_pt_shot_on)
                    else stringResource(R.string.se_pt_shot_off),
                    fontSize = 11.sp,
                    color = if (shot) AccentBlue else TextSecondary,
                )
            }
            SeSwitch(
                checked = shot,
                onCheckedChange = { want ->
                    Cfg.noShot = want
                    shot = want
                    (ctx as? MainActivity)?.applySecure(want)
                    SecureWin.apply()
                },
                colors = SeSwitchDefaults.colors(checkedTrackColor = AccentBlue),
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.se_pt_shot_note), fontSize = 11.sp, color = TextSecondary)
    }
    HostInOverlay(warn) {
        if (warn) {
            MaskWarnDialog(
                onCancel = { warn = false },
                onConfirm = {
                    warn = false
                    Cfg.maskOut = true
                    mask = true
                    tip = ""
                    scope.launch {
                        val done =
                            withContext(Dispatchers.IO) {
                                runCatching { MaskRules.sync(force = true) }.getOrDefault(false)
                            }
                        shape = Mask.shape()
                        tip =
                            ctx.getString(
                                if (done) R.string.se_pt_mask_ok else R.string.se_pt_mask_fail,
                            )
                    }
                },
            )
        }
    }
}

@Composable
internal fun LinkRow(label: String, value: String, enabled: Boolean = true, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().tap(enabled = enabled) { onClick() }.padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, fontSize = 13.sp, color = TextPrimary)
        Spacer(Modifier.weight(1f))
        IcLink(color = if (enabled) AccentBlue else TextSecondary, side = 13.dp)
        Spacer(Modifier.width(4.dp))
        Text(
            value,
            fontSize = 11.sp,
            color = if (enabled) AccentBlue else TextSecondary,
            maxLines = 1,
        )
    }
}

internal fun openUrl(ctx: Context, url: String) {
    runCatching {
        ctx.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
}

@Composable
internal fun McpSection(onEdit: (McpServer) -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf("") }
    var tip by remember { mutableStateOf("") }
    var tipOk by remember { mutableStateOf(false) }

    SectionTitle(stringResource(R.string.mcp_title), stringResource(R.string.mcp_sub), icon = seSecIconOn(Cfg.seNewPrefix, R.string.mcp_title))
    SeCard {
        val list = Mcp.list
        if (list.isEmpty()) {
            Text(stringResource(R.string.mcp_none), fontSize = 13.sp, color = TextPrimary)
            Spacer(Modifier.height(4.dp))
            Text(stringResource(R.string.mcp_none_sub), fontSize = 11.sp, color = TextSecondary)
        } else {
            list.forEach { s ->
                McpRow(
                    server = s,
                    count = Mcp.tools.count { it.serverId == s.id },
                    busy = busy == s.id,
                    onToggle = { Mcp.toggle(s.id, it) },
                    onRefresh = {
                        busy = s.id
                        tip = ""
                        scope.launch {
                            val n = withContext(Dispatchers.IO) { Mcp.refresh(s) }
                            val err = Mcp.lastError
                            busy = ""
                            tipOk = err.isEmpty() && n > 0
                            tip =
                                if (tipOk) ctx.getString(R.string.mcp_ok, s.name, n)
                                else
                                    ctx.getString(
                                        R.string.mcp_fail,
                                        s.name,
                                        err.ifBlank { ctx.getString(R.string.mcp_no_tool) },
                                    )
                        }
                    },
                    onEdit = { onEdit(s) },
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            GhostButton(stringResource(R.string.mcp_add), modifier = Modifier.height(38.dp)) {
                onEdit(McpServer(id = "", name = "", url = ""))
            }
            Spacer(Modifier.width(10.dp))
            Text(
                stringResource(R.string.mcp_count_all, Mcp.tools.size),
                fontSize = 10.sp,
                color = TextSecondary,
            )
        }
        if (tip.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(tip, fontSize = 10.sp, color = if (tipOk) OkGreen else DangerRed)
        }
    }
}

@Composable
internal fun McpRow(
    server: McpServer,
    count: Int,
    busy: Boolean,
    onToggle: (Boolean) -> Unit,
    onRefresh: () -> Unit,
    onEdit: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                server.name.ifBlank { server.url },
                fontSize = 13.sp,
                color = TextPrimary,
                maxLines = 1,
            )
            Text(
                stringResource(
                    R.string.mcp_row_sub,
                    if (server.kind == McpServer.KIND_REST) stringResource(R.string.mcp_kind_rest)
                    else stringResource(R.string.mcp_kind_mcp),
                    server.url,
                    count,
                ),
                fontSize = 10.sp,
                color = TextSecondary,
                maxLines = 1,
            )
        }
        PolicyChip(
            if (busy) stringResource(R.string.mcp_testing)
            else stringResource(R.string.mcp_refresh),
            busy,
        ) {
            if (!busy) onRefresh()
        }
        Spacer(Modifier.width(6.dp))
        PolicyChip(stringResource(R.string.mcp_edit), false) { onEdit() }
        Spacer(Modifier.width(6.dp))
        SeSwitch(
            checked = server.on,
            onCheckedChange = onToggle,
            colors = SeSwitchDefaults.colors(checkedTrackColor = AccentBlue),
        )
    }
}

@Composable
internal fun McpDialog(
    server: McpServer,
    onSave: (McpServer) -> Unit,
    onDelete: () -> Unit,
    onClose: () -> Unit,
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var name by remember(server.id) { mutableStateOf(server.name) }
    var url by remember(server.id) { mutableStateOf(server.url) }
    var token by remember(server.id) { mutableStateOf(server.token) }
    var kind by remember(server.id) { mutableStateOf(server.kind) }
    var tip by remember { mutableStateOf("") }
    var tipOk by remember { mutableStateOf(false) }
    var testing by remember { mutableStateOf(false) }

    ScrimCard(onDismiss = onClose) {
        Text(
            if (server.id.isBlank()) stringResource(R.string.mcp_new_title)
            else stringResource(R.string.mcp_edit_title),
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary,
        )
        Column(
            Modifier.weight(1f, fill = false)
                .heightIn(max = 340.dp)
                .verticalScroll(glassScrollState()),
        ) {
            Field(
                stringResource(R.string.mcp_name),
                name,
                { name = it },
                placeholder = stringResource(R.string.mcp_name_ph),
            )
            Field(
                stringResource(R.string.mcp_url),
                url,
                { url = it },
                placeholder = stringResource(R.string.mcp_url_ph),
            )
            Spacer(Modifier.height(10.dp))
            Text(stringResource(R.string.mcp_kind), fontSize = 12.sp, color = TextSecondary)
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                PolicyChip(stringResource(R.string.mcp_kind_mcp), kind == McpServer.KIND_MCP) {
                    kind = McpServer.KIND_MCP
                }
                Spacer(Modifier.width(6.dp))
                PolicyChip(stringResource(R.string.mcp_kind_rest), kind == McpServer.KIND_REST) {
                    kind = McpServer.KIND_REST
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(stringResource(R.string.mcp_kind_hint), fontSize = 10.sp, color = TextSecondary)
            Field(
                stringResource(R.string.mcp_token),
                token,
                { token = it },
                placeholder = stringResource(R.string.mcp_token_ph),
                secret = true,
            )
            Spacer(Modifier.height(8.dp))
            GhostButton(
                if (testing) stringResource(R.string.mcp_testing)
                else stringResource(R.string.mcp_test),
                modifier = Modifier.height(38.dp),
            ) {
                if (testing) return@GhostButton
                if (url.isBlank()) {
                    tipOk = false
                    tip = ctx.getString(R.string.mcp_need_url)
                    return@GhostButton
                }
                testing = true
                tip = ""
                scope.launch {
                    val tmp =
                        McpServer(
                            server.id.ifBlank { "tmp" },
                            name,
                            url.trim(),
                            token.trim(),
                            kind,
                            true,
                        )
                    val n = withContext(Dispatchers.IO) { Mcp.listTools(tmp).size }
                    val err = Mcp.lastError
                    testing = false
                    tipOk = err.isEmpty() && n > 0
                    tip =
                        if (tipOk) ctx.getString(R.string.mcp_test_ok, n)
                        else
                            ctx.getString(
                                R.string.mcp_test_fail,
                                err.ifBlank { ctx.getString(R.string.mcp_no_tool) },
                            )
                }
            }
            if (tip.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(tip, fontSize = 10.sp, color = if (tipOk) OkGreen else DangerRed)
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (server.id.isNotBlank()) {
                DialogButton(stringResource(R.string.se_143), DangerRed, DangerRedSoft) {
                    onDelete()
                }
            }
            DialogButton(stringResource(R.string.se_142), TextSecondary, SurfaceMuted) { onClose() }
            DialogButton(stringResource(R.string.se_264), OnAccent, AccentBlue) {
                if (url.isBlank()) {
                    tipOk = false
                    tip = ctx.getString(R.string.mcp_need_url)
                } else {
                    onSave(
                        server.copy(
                            name = name.trim().ifBlank { url.trim() },
                            url = url.trim(),
                            token = token.trim(),
                            kind = kind,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
internal fun androidx.compose.foundation.layout.RowScope.DialogButton(
    text: String,
    fg: androidx.compose.ui.graphics.Color,
    bg: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
) {
    Text(
        text,
        fontSize = 12.sp,
        color = fg,
        textAlign = TextAlign.Center,
        modifier =
            Modifier.weight(1f)
                .background(bg, RoundedCornerShape(10.dp))
                .tap { onClick() }
                .padding(vertical = 11.dp),
    )
}

@Composable
internal fun SkillRow(s: Skill, onEdit: () -> Unit) {
    val ctx = LocalContext.current
    Row(
        Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            val nm = Skills.displayName(ctx, s).ifBlank { ctx.getString(R.string.sk_unnamed) }
            Text(nm, fontSize = 13.sp, color = TextPrimary, maxLines = 1)
            Text(
                if (s.desc.isBlank()) stringResource(R.string.se2_skill_len, s.body.length)
                else Skills.displayDesc(ctx, s),
                fontSize = 10.sp,
                color = TextSecondary,
                maxLines = 1,
            )
        }
        SeSwitch(
            checked = s.on,
            onCheckedChange = { Skills.toggle(s.id, it) },
            colors = SeSwitchDefaults.colors(checkedTrackColor = AccentBlue),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            stringResource(R.string.se_256),
            fontSize = 11.sp,
            color = AccentBlue,
            modifier =
                Modifier.liquidBg(RoundedCornerShape(8.dp), tint = AccentBlueSoft, gate = 0.dp)
                    .tap { onEdit() }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
        )
    }
}

@Composable
internal fun SkillDialog(
    skill: Skill,
    onSave: (String, String, String) -> Unit,
    onDelete: () -> Unit,
    onClose: () -> Unit,
) {
    var name by remember(skill.id) { mutableStateOf(skill.name) }
    var desc by remember(skill.id) { mutableStateOf(skill.desc) }
    var body by remember(skill.id) { mutableStateOf(skill.body) }
    ScrimCard {
        Text(
            if (skill.id.isBlank()) stringResource(R.string.se_233)
            else stringResource(R.string.se_257),
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary,
        )
        Spacer(Modifier.height(4.dp))
        Column(
            Modifier.weight(1f, fill = false)
                .heightIn(max = 340.dp)
                .verticalScroll(glassScrollState()),
        ) {
            Field(
                stringResource(R.string.se_258),
                name,
                { name = it },
                placeholder = stringResource(R.string.se_259),
            )
            Field(
                stringResource(R.string.se_260),
                desc,
                { desc = it },
                placeholder = stringResource(R.string.se_261),
            )
            Field(
                stringResource(R.string.se_262),
                body,
                { body = it },
                placeholder = stringResource(R.string.se_263),
                singleLine = false,
                minLines = 6,
            )
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (skill.id.isNotBlank()) {
                Text(
                    stringResource(R.string.se_143),
                    fontSize = 12.sp,
                    color = DangerRed,
                    textAlign = TextAlign.Center,
                    modifier =
                        Modifier.weight(1f)
                            .background(DangerRedSoft, RoundedCornerShape(10.dp))
                            .tap { onDelete() }
                            .padding(vertical = 11.dp),
                )
            }
            Text(
                stringResource(R.string.se_142),
                fontSize = 12.sp,
                color = TextSecondary,
                textAlign = TextAlign.Center,
                modifier =
                    Modifier.weight(1f)
                        .liquidBg(RoundedCornerShape(10.dp), tint = SurfaceMuted, gate = 0.dp)
                        .tap { onClose() }
                        .padding(vertical = 11.dp),
            )
            Text(
                stringResource(R.string.se_264),
                fontSize = 12.sp,
                color = OnAccent,
                textAlign = TextAlign.Center,
                modifier =
                    Modifier.weight(1f)
                        .liquidBg(RoundedCornerShape(10.dp), tint = AccentBlue, gate = 0.dp)
                        .tap { onSave(name, desc, body) }
                        .padding(vertical = 11.dp),
            )
        }
    }
}
