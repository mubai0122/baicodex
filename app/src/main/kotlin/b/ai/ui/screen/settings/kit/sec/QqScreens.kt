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

package b.ai.ui.screen.settings.kit.sec

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.App
import b.ai.R
import b.ai.core.cfg.app.Cfg
import b.ai.net.qq.QqApi
import b.ai.net.qq.QqConf
import b.ai.ui.glass.fx.GlassPerf
import b.ai.ui.screen.settings.core.ui.SeLinkCard
import b.ai.ui.screen.settings.core.SeNav
import b.ai.ui.screen.settings.core.seChildren
import b.ai.ui.theme.DangerRed
import b.ai.ui.theme.OkGreen
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.widget.base.Field
import b.ai.ui.widget.base.GhostButton
import b.ai.ui.widget.base.set.SeCard
import b.ai.ui.widget.base.set.SeSwitch
import b.ai.ui.widget.base.set.SeSwitchDefaults
import b.ai.ui.widget.base.SectionTitle
import b.ai.ui.widget.base.set.seSecIconOn
import b.ai.ui.widget.base.SelectField
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import b.ai.ui.screen.settings.kit.CapSwitch
import b.ai.ui.screen.settings.kit.FollowBlock
import b.ai.ui.screen.settings.kit.switchHaptic

fun LazyListScope.toolsetSec() {
    item {
        SectionTitle(stringResource(R.string.se_hub_tool), stringResource(R.string.se_hub_tool_sub), icon = seSecIconOn(Cfg.seNewPrefix, R.string.se_hub_tool))
        SeLinkCard(seChildren("ext_toolset")) {
            GlassPerf.switched()
            SeNav.push(it)
        }
    }
}

fun LazyListScope.qqHubSec() {
    item {
        val topId = SeNav.top?.id
        val depth = SeNav.stack.size
        val c = remember(topId, depth) { QqConf.load() }
        SectionTitle(stringResource(R.string.se_hub_qq), stringResource(R.string.se_pg_qq_sub), icon = seSecIconOn(Cfg.seNewPrefix, R.string.se_hub_qq))
        SeCard {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(
                            if (c.enabled) R.string.qqb_state_on else R.string.qqb_state_off,
                        ),
                        fontSize = 14.sp,
                        color = if (c.enabled) OkGreen else TextSecondary,
                    )
                    Text(
                        if (c.appId.isBlank()) stringResource(R.string.qqb_need_id)
                        else "AppID ${c.appId.take(4)}****${c.appId.takeLast(2)}",
                        fontSize = 11.sp,
                        color = if (c.appId.isBlank()) DangerRed else TextSecondary,
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        SeLinkCard(seChildren("ext_qqbot")) {
            GlassPerf.switched()
            SeNav.push(it)
        }
    }
}

fun LazyListScope.qqConfSec() {
    item { QqConfBody() }
}

@Composable
internal fun QqConfBody() {
    var tick by remember { mutableStateOf(0) }
    var msg by remember { mutableStateOf("") }
    var msgOk by remember { mutableStateOf(false) }
    var testing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val c = remember(tick) { QqConf.load() }
    var appId by remember(tick) { mutableStateOf(c.appId) }
    var secret by remember(tick) { mutableStateOf(c.appSecret) }
    var sandbox by remember(tick) { mutableStateOf(c.sandbox) }
    var markdown by remember(tick) { mutableStateOf(c.markdown) }
    var c2c by remember(tick) { mutableStateOf(c.c2cOn) }
    var group by remember(tick) { mutableStateOf(c.groupOn) }
    var guild by remember(tick) { mutableStateOf(c.guildOn) }
    var timeout by remember(tick) { mutableStateOf(c.timeoutMs) }
    var enabled by remember(tick) { mutableStateOf(c.enabled) }

    val save: () -> String = {
        val next = QqConf.Cfg(enabled, appId, secret, sandbox, markdown, c2c, group, guild, timeout)
        QqConf.save(next)
    }

    Column(Modifier.fillMaxWidth()) {
        SectionTitle(stringResource(R.string.se_hub_qq), stringResource(R.string.se_pg_qq_sub), icon = seSecIconOn(Cfg.seNewPrefix, R.string.se_hub_qq))
        SeCard {
            val haptic = switchHaptic()
            Row(
                Modifier.fillMaxWidth().padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.qqb_on), fontSize = 14.sp, color = TextPrimary)
                    Text(
                        stringResource(R.string.qqb_on_sub),
                        fontSize = 11.sp,
                        color = TextSecondary,
                    )
                }
                SeSwitch(
                    checked = enabled,
                    onCheckedChange = { on ->
                        haptic()
                        enabled = on
                        val err =
                            QqConf.save(
                                QqConf.Cfg(
                                    on,
                                    appId,
                                    secret,
                                    sandbox,
                                    markdown,
                                    c2c,
                                    group,
                                    guild,
                                    timeout,
                                ),
                            )
                        msg = if (err.isEmpty()) App.self.getString(R.string.qqb_save_ok) else err
                        msgOk = err.isEmpty()
                        tick++
                    },
                    colors = SeSwitchDefaults.colors(checkedTrackColor = b.ai.ui.theme.AccentBlue),
                )
            }
        }

        FollowBlock(enabled) {
            Spacer(Modifier.height(8.dp))
            SeCard {
                Field(
                    label = stringResource(R.string.qqb_appid),
                    value = appId,
                    onValueChange = { appId = it.filter { ch -> ch.isDigit() } },
                    placeholder = stringResource(R.string.qqb_appid_ph),
                )
                Field(
                    label = stringResource(R.string.qqb_secret),
                    value = secret,
                    onValueChange = { secret = it.trim() },
                    placeholder = stringResource(R.string.qqb_secret_ph),
                    secret = true,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(R.string.qqb_secret_note),
                    fontSize = 11.sp,
                    color = TextSecondary,
                )
                Spacer(Modifier.height(10.dp))
                Row {
                    GhostButton(
                        stringResource(R.string.qqb_save),
                        modifier = Modifier.height(38.dp),
                    ) {
                        val err = save()
                        msg = if (err.isEmpty()) App.self.getString(R.string.qqb_save_ok) else err
                        msgOk = err.isEmpty()
                        tick++
                    }
                    Spacer(Modifier.width(8.dp))
                    GhostButton(
                        if (testing) stringResource(R.string.qqb_testing)
                        else stringResource(R.string.qqb_test),
                        modifier = Modifier.height(38.dp),
                    ) {
                        if (testing) return@GhostButton

                        val err = save()
                        if (err.isNotEmpty()) {
                            msg = err
                            msgOk = false
                            return@GhostButton
                        }
                        testing = true
                        scope.launch {
                            val cur = QqConf.load()
                            val cfg =
                                QqConf.Cfg(
                                    cur.enabled,
                                    cur.appId,
                                    cur.appSecret,
                                    sandbox,
                                    cur.markdown,
                                    cur.c2cOn,
                                    cur.groupOn,
                                    cur.guildOn,
                                    cur.timeoutMs,
                                )
                            val r = withContext(Dispatchers.IO) { QqApi.token(cfg, force = true) }
                            testing = false
                            msg =
                                if (r.ok)
                                    App.self.getString(R.string.qqb_test_ok) + "（${r.text.length}）"
                                else r.text
                            msgOk = r.ok
                        }
                    }
                }
                if (msg.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text(msg, fontSize = 11.sp, color = if (msgOk) OkGreen else DangerRed)
                }
            }
            Spacer(Modifier.height(8.dp))
            SeCard {
                CapSwitch(
                    stringResource(R.string.qqb_sandbox),
                    stringResource(R.string.qqb_sandbox_sub),
                    sandbox,
                ) {
                    sandbox = it
                }
                Spacer(Modifier.height(6.dp))
                CapSwitch(
                    stringResource(R.string.qqb_markdown),
                    stringResource(R.string.qqb_markdown_sub),
                    markdown,
                ) {
                    markdown = it
                }
            }
            Spacer(Modifier.height(8.dp))
            SectionTitle(stringResource(R.string.qqb_ch), stringResource(R.string.qqb_ch_note), icon = seSecIconOn(Cfg.seNewPrefix, R.string.qqb_ch))
            SeCard {
                CapSwitch(
                    stringResource(R.string.qqb_c2c),
                    stringResource(R.string.qqb_c2c_sub),
                    c2c,
                ) {
                    c2c = it
                }
                Spacer(Modifier.height(6.dp))
                CapSwitch(
                    stringResource(R.string.qqb_group),
                    stringResource(R.string.qqb_group_sub),
                    group,
                ) {
                    group = it
                }
                Spacer(Modifier.height(6.dp))
                CapSwitch(
                    stringResource(R.string.qqb_guild),
                    stringResource(R.string.qqb_guild_sub),
                    guild,
                ) {
                    guild = it
                }
            }
            Spacer(Modifier.height(8.dp))
            SeCard {
                SelectField(
                    stringResource(R.string.qqb_to),
                    stringResource(R.string.qqb_to_sec, timeout / 1000),
                    listOf(5_000, 10_000, 15_000, 30_000, 60_000),
                    optionLabel = { stringResource(R.string.qqb_to_sec, it / 1000) },
                    isSelected = { timeout == it },
                    onSelect = {
                        timeout = it
                        save()
                    },
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(stringResource(R.string.qqb_tip), fontSize = 11.sp, color = TextSecondary)
        }
    }
}
