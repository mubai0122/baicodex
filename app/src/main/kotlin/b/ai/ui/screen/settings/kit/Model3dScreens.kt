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
import b.ai.R
import b.ai.device.model.Model3dConf
import b.ai.device.model.Model3dEnv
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

/** Localised display name of one engine id. */
@Composable
internal fun modelEngineName(id: String): String = stringResource(
    when (id) {
        Model3dEnv.BLENDER -> R.string.m3d_e_blender
        Model3dEnv.OPENSCAD -> R.string.m3d_e_openscad
        Model3dEnv.CADQUERY -> R.string.m3d_e_cadquery
        else -> R.string.m3d_e_mesh
    }
)

/** Localised one line hint of what one engine is good at. */
@Composable
private fun modelEngineHint(id: String): String = stringResource(
    when (id) {
        Model3dEnv.BLENDER -> R.string.m3d_e_blender_hint
        Model3dEnv.OPENSCAD -> R.string.m3d_e_openscad_hint
        Model3dEnv.CADQUERY -> R.string.m3d_e_cadquery_hint
        else -> R.string.m3d_e_mesh_hint
    }
)

/**
 * Second level page: enable state of the tool plus the entry to the config page.
 *
 * The state is keyed on the navigation stack, so coming back from the config page always
 * re-reads the stored config instead of showing what was loaded when the page was opened.
 */
fun LazyListScope.modelingHubSec() {
    item {
        val topId = SeNav.top?.id
        val depth = SeNav.stack.size
        val cfg = remember(topId, depth) { Model3dConf.load() }
        SectionTitle(stringResource(R.string.se_hub_model3d), stringResource(R.string.se_pg_model3d_sub))
        SeCard {
            Text(
                stringResource(if (cfg.enabled) R.string.m3d_state_on else R.string.m3d_state_off),
                fontSize = 14.sp,
                color = if (cfg.enabled) OkGreen else TextSecondary
            )
            Text(
                stringResource(R.string.m3d_def_engine) + " · " + modelEngineName(cfg.defaultEngine),
                fontSize = 11.sp,
                color = TextSecondary
            )
        }
        Spacer(Modifier.height(8.dp))
        SeLinkCard(seChildren("ext_modeling")) { GlassPerf.switched(); SeNav.push(it) }
    }
} //建模二级页

/** Third level page: the configuration body is the whole page, no extra status card on top. */
fun LazyListScope.modelingConfSec() {
    item { Model3dConfBody() }
} //建模配置页

/** Configuration body: switch first, then engines (install and uninstall), then the default engine pick. */
@Composable
internal fun Model3dConfBody() {
    var tick by remember { mutableIntStateOf(0) }
    var msg by remember { mutableStateOf("") }
    var msgOk by remember { mutableStateOf(false) }
    //Engine id currently being installed or removed, empty when idle
    var busy by remember { mutableStateOf("") }
    //True when the running job is an uninstall, false when it is an install
    var busyRemove by remember { mutableStateOf(false) }
    var present by remember { mutableStateOf<Map<String, Boolean>>(emptyMap()) }
    var probed by remember { mutableStateOf(false) }
    var envOk by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val c = remember(tick) { Model3dConf.load() }
    var enabled by remember(tick) { mutableStateOf(c.enabled) }
    var defEngine by remember(tick) { mutableStateOf(c.defaultEngine) }
    var mirror by remember(tick) { mutableStateOf(c.mirror) }

    //Presence probe lives on the IO thread; every engine check is a filesystem walk in the rootfs
    LaunchedEffect(tick) {
        val (p, env) = withContext(Dispatchers.IO) {
            Model3dEnv.ENGINES.associate { it.id to it.present() } to Linux.installed()
        }
        present = p
        probed = true
        envOk = env
    }

    /** Persist the current form and show the outcome; returns true on success. */
    fun save(next: Model3dConf.Cfg): Boolean {
        val err = Model3dConf.save(next)
        msg = if (err.isEmpty()) b.ai.App.self.getString(R.string.qqb_save_ok) else err
        msgOk = err.isEmpty()
        tick++
        return err.isEmpty()
    }

    /** Localised engine names captured before leaving the composition for a coroutine. */
    val names = Model3dEnv.IDS.associateWith { modelEngineName(it) }

    /** Run install or uninstall for one engine on the IO thread and report the full result. */
    fun job(id: String, remove: Boolean) {
        if (busy.isNotEmpty()) return
        if (!envOk) {
            msg = b.ai.App.self.getString(R.string.m3d_need_linux)
            msgOk = false
            return
        }
        busy = id
        busyRemove = remove
        msg = ""
        scope.launch {
            val r = withContext(Dispatchers.IO) {
                if (remove) Model3dEnv.uninstall(id) else Model3dEnv.install(id)
            }
            val after = withContext(Dispatchers.IO) {
                Model3dEnv.ENGINES.associate { it.id to it.present() }
            }
            present = after
            busy = ""
            val done = if (remove) after[id] != true else after[id] == true
            val ename = names[id] ?: id
            msg = buildString {
                when {
                    done && remove -> append(b.ai.App.self.getString(R.string.m3d_uninstall_ok, ename))
                    done -> append(b.ai.App.self.getString(R.string.m3d_install_ok, ename))
                    remove -> append(b.ai.App.self.getString(R.string.m3d_uninstall_fail, ename, r.code))
                    else -> append(b.ai.App.self.getString(R.string.m3d_install_fail, ename, r.code))
                }
                val detail = Model3dEnv.tail(r.out)
                if (!done && detail.isNotEmpty()) append('\n').append(detail)
            }
            msgOk = done
            //An uninstalled default engine can no longer be used, fall back to the built-in mesh
            if (done && remove) {
                val next = Model3dEnv.fallbackDefault(defEngine, id)
                if (next != defEngine) {
                    defEngine = next
                    save(Model3dConf.Cfg(enabled, next, mirror))
                }
            }
        }
    }

    Column(Modifier.fillMaxWidth()) {
        SectionTitle(stringResource(R.string.se_hub_model3d), stringResource(R.string.se_pg_model3d_sub))
        SeCard {
            CapSwitch(stringResource(R.string.m3d_on), stringResource(R.string.m3d_on_sub), enabled) { on ->
                enabled = on
                save(Model3dConf.Cfg(on, defEngine, mirror))
            }
        }
        //Everything below belongs to the tool, so it collapses away while the tool is switched off
        FollowBlock(enabled) {
            Spacer(Modifier.height(8.dp))
            SeCard {
                SelectField(
                    label = stringResource(R.string.m3d_mirror),
                    value = if (mirror == Model3dConf.MIRROR_OFFICIAL) stringResource(R.string.m3d_mirror_official)
                    else stringResource(R.string.m3d_mirror_tuna),
                    options = listOf(Model3dConf.MIRROR_TUNA, Model3dConf.MIRROR_OFFICIAL),
                    desc = stringResource(R.string.m3d_mirror_sub),
                    optionLabel = {
                        if (it == Model3dConf.MIRROR_OFFICIAL) stringResource(R.string.m3d_mirror_official)
                        else stringResource(R.string.m3d_mirror_tuna)
                    },
                    isSelected = { it == mirror },
                    onSelect = { m ->
                        mirror = m
                        save(Model3dConf.Cfg(enabled, defEngine, m))
                    }
                )
            }
            Spacer(Modifier.height(10.dp))
            SectionTitle(stringResource(R.string.m3d_engines), stringResource(R.string.m3d_engines_sub))
            SeCard {
                Model3dEnv.ENGINES.forEachIndexed { index, e ->
                    if (index > 0) Spacer(Modifier.height(10.dp))
                    val ok = present[e.id] == true
                    val optional = e.id != Model3dEnv.MESH
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(modelEngineName(e.id), fontSize = 14.sp, color = TextPrimary)
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    if (ok) stringResource(R.string.m3d_state_installed)
                                    else stringResource(R.string.m3d_state_missing),
                                    fontSize = 11.sp,
                                    color = if (ok) OkGreen else TextSecondary
                                )
                                if (optional) {
                                    Spacer(Modifier.width(6.dp))
                                    Text(e.sizeText, fontSize = 10.sp, color = TextSecondary)
                                }
                            }
                            Text(modelEngineHint(e.id), fontSize = 11.sp, color = TextSecondary)
                        }
                        if (optional) {
                            Spacer(Modifier.width(8.dp))
                            val label = when {
                                busy == e.id && busyRemove -> stringResource(R.string.m3d_uninstalling)
                                busy == e.id -> stringResource(R.string.m3d_installing)
                                ok -> stringResource(R.string.m3d_uninstall)
                                else -> stringResource(R.string.m3d_install)
                            }
                            GhostButton(label, modifier = Modifier.height(34.dp)) {
                                job(e.id, remove = ok)
                            }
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
                            names[busy] ?: busy
                        ),
                        fontSize = 11.sp,
                        color = TextSecondary
                    )
                }
                if (msg.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Text(msg, fontSize = 11.sp, color = if (msgOk) OkGreen else DangerRed)
                }
            }
            Spacer(Modifier.height(10.dp))
            val installedIds = present.filterValues { it }.keys
            val options = Model3dEnv.choosable(installedIds)
            SeCard {
                //The picker only offers installed engines; with no optional engine there is nothing to pick yet
                if (probed && options.size <= 1) {
                    Text(
                        stringResource(R.string.m3d_need_engine),
                        fontSize = 11.sp,
                        color = TextSecondary
                    )
                    Spacer(Modifier.height(6.dp))
                }
                SelectField(
                    label = stringResource(R.string.m3d_def_engine),
                    value = modelEngineName(defEngine),
                    options = options,
                    desc = if (probed && present[defEngine] != true) stringResource(R.string.m3d_default_missing)
                    else stringResource(R.string.m3d_def_engine_sub),
                    optionLabel = { modelEngineName(it) },
                    isSelected = { it == defEngine },
                    enabled = probed && options.size > 1,
                    onSelect = { id ->
                        defEngine = id
                        save(Model3dConf.Cfg(enabled, id, mirror))
                    }
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(stringResource(R.string.m3d_tip), fontSize = 11.sp, color = TextSecondary)
        }
    }
} //建模配置页正文