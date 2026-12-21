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

package b.ai.ui.screen.settings.kit

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.App
import b.ai.R
import b.ai.device.rev.RevConf
import b.ai.device.rev.RevEnv
import b.ai.device.shell.local.Linux
import b.ai.ui.glass.GlassPerf
import b.ai.ui.screen.settings.core.SeLinkCard
import b.ai.ui.screen.settings.core.SeNav
import b.ai.ui.screen.settings.core.seChildren
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.AccentBlueSoft
import b.ai.ui.theme.DangerRed
import b.ai.ui.theme.OkGreen
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.widget.GhostButton
import b.ai.ui.widget.SeCard
import b.ai.ui.widget.SectionTitle
import b.ai.ui.widget.SelectField
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Second level page: enable state of the reverse engineering kit plus the entry to its config
 * page. Keyed on the navigation stack so coming back from the config page re-reads the config.
 */
fun LazyListScope.revHubSec() {
    item {
        val topId = SeNav.top?.id
        val depth = SeNav.stack.size
        val cfg = remember(topId, depth) { RevConf.load() }
        val installed = remember(topId, depth) { RevEnv.installed() }
        SectionTitle(stringResource(R.string.se_hub_rev), stringResource(R.string.se_pg_rev_sub))
        SeCard {
            Text(
                stringResource(if (cfg.enabled) R.string.rev_state_on else R.string.rev_state_off),
                fontSize = 14.sp,
                color = if (cfg.enabled) OkGreen else TextSecondary
            )
            Text(
                stringResource(R.string.rev_installed_count, installed.size, RevEnv.DEPS.size),
                fontSize = 11.sp,
                color = TextSecondary
            )
        }
        Spacer(Modifier.height(8.dp))
        SeLinkCard(seChildren("ext_rev")) { GlassPerf.switched(); SeNav.push(it) }
    }
} //逆向工具二级页

/** Third level page: the configuration body is the whole page. */
fun LazyListScope.revConfSec() {
    item { RevConfBody() }
} //逆向工具配置页

/** Configuration body: switch first, then mirror, then the three downloadable dependencies. */
@Composable
internal fun RevConfBody() {
    var tick by remember { mutableIntStateOf(0) }
    var msg by remember { mutableStateOf("") }
    var msgOk by remember { mutableStateOf(false) }
    //Dependency id currently being installed or removed, empty when idle
    var busy by remember { mutableStateOf("") }
    //True when the running job is an uninstall, false when it is an install
    var busyRemove by remember { mutableStateOf(false) }
    var present by remember { mutableStateOf<Map<String, Boolean>>(emptyMap()) }
    var probed by remember { mutableStateOf(false) }
    var envOk by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val c = remember(tick) { RevConf.load() }
    var enabled by remember(tick) { mutableStateOf(c.enabled) }
    var mirror by remember(tick) { mutableStateOf(c.mirror) }

    //Presence probe lives on the IO thread; every dependency check touches the rootfs
    LaunchedEffect(tick) {
        val (p, env) = withContext(Dispatchers.IO) {
            RevEnv.DEPS.associate { it.id to it.present() } to Linux.installed()
        }
        present = p
        probed = true
        envOk = env
    }

    /** Persist the current form and show the outcome; returns true on success. */
    fun save(next: RevConf.Cfg): Boolean {
        val err = RevConf.save(next)
        msg = if (err.isEmpty()) App.self.getString(R.string.qqb_save_ok) else err
        msgOk = err.isEmpty()
        tick++
        return err.isEmpty()
    }

    /** Run install or uninstall for one dependency on the IO thread and report the full result. */
    fun job(id: String, remove: Boolean) {
        if (busy.isNotEmpty()) return
        if (!envOk) {
            msg = App.self.getString(R.string.rev_need_linux)
            msgOk = false
            return
        }
        busy = id
        busyRemove = remove
        msg = ""
        scope.launch {
            val r = withContext(Dispatchers.IO) {
                if (remove) RevEnv.uninstall(id) else RevEnv.install(id)
            }
            val after = withContext(Dispatchers.IO) {
                RevEnv.DEPS.associate { it.id to it.present() }
            }
            present = after
            busy = ""
            val done = if (remove) after[id] != true else after[id] == true
            msg = buildString {
                when {
                    done && remove -> append(App.self.getString(R.string.rev_uninstall_ok, id))
                    done -> append(App.self.getString(R.string.rev_install_ok, id))
                    remove -> append(App.self.getString(R.string.rev_uninstall_fail, id, r.code))
                    else -> append(App.self.getString(R.string.rev_install_fail, id, r.code))
                }
                val detail = RevEnv.tail(r.out)
                if (!done && detail.isNotEmpty()) append('\n').append(detail)
            }
            msgOk = done
        }
    }

    Column(Modifier.fillMaxWidth()) {
        SectionTitle(stringResource(R.string.se_hub_rev), stringResource(R.string.se_pg_rev_sub))
        SeCard {
            CapSwitch(stringResource(R.string.rev_on), stringResource(R.string.rev_on_sub), enabled) { on ->
                enabled = on
                save(RevConf.Cfg(on, mirror))
            }
        }
        //Everything below belongs to the kit, so it collapses while the kit is switched off
        FollowBlock(enabled) {
            Spacer(Modifier.height(8.dp))
            SeCard {
                SelectField(
                    label = stringResource(R.string.rev_mirror),
                    value = if (mirror == RevConf.MIRROR_OFFICIAL) stringResource(R.string.rev_mirror_official)
                    else stringResource(R.string.rev_mirror_tuna),
                    options = listOf(RevConf.MIRROR_TUNA, RevConf.MIRROR_OFFICIAL),
                    desc = stringResource(R.string.rev_mirror_sub),
                    optionLabel = {
                        if (it == RevConf.MIRROR_OFFICIAL) stringResource(R.string.rev_mirror_official)
                        else stringResource(R.string.rev_mirror_tuna)
                    },
                    isSelected = { it == mirror },
                    onSelect = { m ->
                        mirror = m
                        save(RevConf.Cfg(enabled, m))
                    }
                )
            }
            Spacer(Modifier.height(10.dp))
            SectionTitle(stringResource(R.string.rev_deps), stringResource(R.string.rev_deps_sub))
            SeCard {
                RevEnv.DEPS.forEachIndexed { index, d ->
                    if (index > 0) Spacer(Modifier.height(10.dp))
                    val ok = present[d.id] == true
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(d.name, fontSize = 14.sp, color = TextPrimary)
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    if (ok) stringResource(R.string.m3d_state_installed)
                                    else stringResource(R.string.m3d_state_missing),
                                    fontSize = 11.sp,
                                    color = if (ok) OkGreen else TextSecondary
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(d.sizeText, fontSize = 10.sp, color = TextSecondary)
                            }
                            Text(d.hint, fontSize = 11.sp, color = TextSecondary)
                        }
                        Spacer(Modifier.width(8.dp))
                        val label = when {
                            busy == d.id && busyRemove -> stringResource(R.string.m3d_uninstalling)
                            busy == d.id -> stringResource(R.string.m3d_installing)
                            ok -> stringResource(R.string.m3d_uninstall)
                            else -> stringResource(R.string.m3d_install)
                        }
                        GhostButton(label, modifier = Modifier.height(34.dp)) {
                            job(d.id, remove = ok)
                        }
                    }
                }
                if (busy.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                        color = AccentBlue,
                        trackColor = AccentBlueSoft
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        stringResource(
                            if (busyRemove) R.string.m3d_uninstalling_now else R.string.m3d_installing_now,
                            busy
                        ),
                        fontSize = 11.sp,
                        color = TextSecondary
                    )
                }
                if (msg.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Text(msg, fontSize = 11.sp, color = if (msgOk) OkGreen else DangerRed)
                }
                if (probed && !envOk) {
                    Spacer(Modifier.height(10.dp))
                    Text(stringResource(R.string.rev_need_linux), fontSize = 11.sp, color = DangerRed)
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(stringResource(R.string.rev_tip), fontSize = 11.sp, color = TextSecondary)
        }
    }
} //逆向工具配置页正文
