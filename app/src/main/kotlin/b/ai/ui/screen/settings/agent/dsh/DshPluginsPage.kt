/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-12
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.screen.settings.agent.dsh

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.R
import b.ai.core.cfg.app.Cfg
import b.ai.core.dsh.sdk.DshCore
import b.ai.core.dsh.pack.DshInstall
import b.ai.core.dsh.pack.DshPlugin
import b.ai.core.dsh.pack.DshPlugins
import b.ai.core.dsh.sdk.DshSdk
import b.ai.ui.screen.settings.about.*
import b.ai.ui.screen.settings.about.cfg.*
import b.ai.ui.screen.settings.about.upd.*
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
import b.ai.ui.theme.DangerRed
import b.ai.ui.theme.OkGreen
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.widget.base.GhostButton
import b.ai.ui.widget.base.PrimaryButton
import b.ai.ui.widget.base.set.SeCard
import b.ai.ui.widget.base.set.SeSwitch
import b.ai.ui.widget.base.set.SeSwitchDefaults
import b.ai.ui.widget.base.SectionTitle
import b.ai.ui.widget.base.set.seSecIconOfKind
import b.ai.ui.widget.base.set.seSecIconOn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun kindName(kind: String): String =
    when (kind) {
        "tool" -> stringResource(R.string.dh_kind_tool)
        "skill" -> stringResource(R.string.dh_kind_skill)
        "web" -> stringResource(R.string.dh_kind_web)
        "mcp" -> "MCP"
        "cmd" -> stringResource(R.string.dh_kind_cmd)
        "office" -> stringResource(R.string.dh_kind_office)
        "agent" -> stringResource(R.string.dh_kind_agent)
        else -> stringResource(R.string.dh_kind_core)
    }

internal val KIND_ORDER = listOf("tool", "skill", "web", "mcp", "cmd", "office", "agent", "core")

@Composable
fun DshPluginsPage() {
    DshInstalledContent()
}

@Composable
fun DshInstalledContent(installToken: Int = 0, onNeedRestart: (Boolean) -> Unit = {}) {
    val ctx = LocalContext.current
    val haptic = switchHaptic()
    Column(Modifier.fillMaxWidth()) {
        val scope = rememberCoroutineScope()
        var loading by remember { mutableStateOf(true) }
        var items by remember { mutableStateOf<List<DshPlugin>>(emptyList()) }
        var err by remember { mutableStateOf("") }
        var showCore by remember { mutableStateOf(false) }
        var needRestart by remember { mutableStateOf(false) }
        var busyId by remember { mutableStateOf("") }
        var initBusy by remember { mutableStateOf(false) }
        var initLog by remember { mutableStateOf("") }

        suspend fun reload() {
            loading = true
            val r = withContext(Dispatchers.IO) { DshPlugins.list() }
            r.onSuccess { list ->
                    items =
                        list.sortedWith(
                            compareBy(
                                { KIND_ORDER.indexOf(it.kind).let { i -> if (i < 0) 9 else i } },
                                { it.id },
                            ),
                        )
                    err = ""
                }
                .onFailure { err = it.message ?: ctx.getString(R.string.dh_read_list_failed) }
            loading = false
        }

        LaunchedEffect(installToken) { reload() }

        LaunchedEffect(needRestart) { onNeedRestart(needRestart) }

        val shown = items.filter { showCore || it.capable }
        val enabledCount = shown.count { !it.disabled }

        SectionTitle(
            stringResource(R.string.dh_plugins_title),
            stringResource(R.string.dh_plugins_sub, DshPlugins.PROFILE),
            icon = seSecIconOn(Cfg.seNewPrefix, R.string.dh_plugins_title),
        )
        SeCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        if (loading) stringResource(R.string.dh_reading)
                        else stringResource(R.string.dh_plugins_count, shown.size, enabledCount),
                        fontSize = 13.sp,
                        color = TextPrimary,
                        fontWeight = FontWeight.Medium,
                    )
                    Text(
                        when {
                            err.isNotBlank() -> err
                            !DshPlugins.ready() -> stringResource(R.string.dh_plugins_not_init)
                            needRestart -> stringResource(R.string.dh_need_restart_short)
                            else ->
                                stringResource(
                                    R.string.dh_core_state,
                                    if (DshSdk.isRunning()) stringResource(R.string.dh_core_running)
                                    else stringResource(R.string.dh_not_started),
                                )
                        },
                        fontSize = 10.sp,
                        color =
                            if (err.isNotBlank()) DangerRed
                            else if (needRestart) AccentBlue else TextSecondary,
                    )
                }
                GhostButton(
                    stringResource(R.string.dh_refresh),
                    modifier = Modifier.height(32.dp),
                ) {
                    scope.launch { reload() }
                }
            }
            if (needRestart) {
                Spacer(Modifier.height(8.dp))
                PrimaryButton(
                    stringResource(R.string.dh_restart_core),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    scope.launch {
                        withContext(Dispatchers.IO) {
                            runCatching {
                                DshSdk.stop()
                                DshSdk.start()
                            }
                        }
                        needRestart = false
                        reload()
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            CapSwitch(
                stringResource(R.string.dh_show_core),
                stringResource(R.string.dh_show_core_sub),
                showCore,
            ) {
                showCore = it
            }
        }

        if (!loading && err.isBlank() && !DshPlugins.ready()) {
            Spacer(Modifier.height(10.dp))
            SeCard {
                Text(
                    stringResource(R.string.dh_init_title),
                    fontSize = 13.sp,
                    color = TextPrimary,
                    fontWeight = FontWeight.Medium,
                )
                Spacer(Modifier.height(4.dp))
                Text(stringResource(R.string.dh_init_body), fontSize = 11.sp, color = TextSecondary)
                if (initLog.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(initLog, fontSize = 9.sp, color = AccentBlue)
                }
                Spacer(Modifier.height(10.dp))
                PrimaryButton(
                    if (initBusy) stringResource(R.string.dh_init_running)
                    else stringResource(R.string.dh_init_btn),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    if (initBusy) return@PrimaryButton
                    initBusy = true
                    initLog = ""
                    scope.launch {
                        val r =
                            withContext(Dispatchers.IO) {
                                DshInstall.ensurePnpm().mapCatching {
                                    val ok = DshCore.start { line ->
                                        initLog = (initLog + line + "\n").takeLast(400)
                                    }
                                    if (!ok)
                                        throw IllegalStateException(
                                            DshCore.lastErrorOr("start failed"),
                                        )
                                }
                            }
                        initLog =
                            r.fold(
                                onSuccess = { ctx.getString(R.string.dh_init_done) },
                                onFailure = {
                                    (it.message ?: ctx.getString(R.string.dh_init_failed)).take(400)
                                },
                            )
                        initBusy = false
                        reload()
                    }
                }
            }
        }

        shown
            .groupBy { it.kind }
            .forEach { (kind, group) ->
                Spacer(Modifier.height(12.dp))
                SectionTitle(
                    kindName(kind),
                    stringResource(
                        R.string.dh_kind_count,
                        group.count { !it.disabled },
                        group.size,
                    ),
                    icon = seSecIconOfKind(Cfg.seNewPrefix, kind),
                )
                group.forEach { p ->
                    SeCard(Modifier.padding(bottom = 6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    p.short.ifBlank { p.id },
                                    fontSize = 13.sp,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Medium,
                                )
                                Text(
                                    buildString {
                                        append("id: ").append(p.id)
                                        if (p.bundle != "user") append("  ·  ").append(p.bundle)
                                        p.condition?.let {
                                            append("  ·  ")
                                                .append(stringResource(R.string.dh_cond_prefix))
                                                .append(it.take(40))
                                        }
                                    },
                                    fontSize = 9.sp,
                                    color = TextSecondary,
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            if (busyId == p.id) {
                                Text("…", fontSize = 13.sp, color = AccentBlue)
                            } else {
                                SeSwitch(
                                    checked = !p.disabled,
                                    onCheckedChange = { on ->
                                        haptic()
                                        busyId = p.id
                                        scope.launch {
                                            val r =
                                                withContext(Dispatchers.IO) {
                                                    DshPlugins.setEnabled(p.id, on)
                                                }
                                            if (r.isSuccess) {
                                                needRestart = true
                                                reload()
                                            } else {
                                                err =
                                                    r.exceptionOrNull()?.message
                                                        ?: ctx.getString(R.string.dh_write_failed)
                                            }
                                            busyId = ""
                                        }
                                    },
                                    colors =
                                        SeSwitchDefaults.colors(checkedTrackColor = AccentBlue),
                                )
                            }
                        }
                        if (p.condition != null) {
                            Text(
                                stringResource(R.string.dh_cap_hint),
                                fontSize = 9.sp,
                                color = OkGreen,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        }
                    }
                }
            }

        if (!loading && shown.isEmpty() && err.isBlank()) {
            Spacer(Modifier.height(12.dp))
            SeCard {
                Text(
                    stringResource(R.string.b4_no_plugin_rows),
                    fontSize = 12.sp,
                    color = TextSecondary,
                )
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}
