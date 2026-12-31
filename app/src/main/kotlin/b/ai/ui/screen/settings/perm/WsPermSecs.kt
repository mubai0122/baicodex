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

package b.ai.ui.screen.settings.perm

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.filled.List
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.App
import b.ai.R
import b.ai.core.cfg.app.Cfg
import b.ai.core.model.chat.WorkMode
import b.ai.device.fs.Workspace
import b.ai.device.shell.root.Root
import b.ai.device.shell.root.Shiz
import b.ai.device.sys.a11y.AutoA11y
import b.ai.device.sys.keep.BgKeep
import b.ai.device.sys.probe.Router
import b.ai.ui.glass.fx.liquidBg
import b.ai.ui.screen.settings.about.*
import b.ai.ui.screen.settings.about.cfg.*
import b.ai.ui.screen.settings.about.upd.*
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
import b.ai.ui.screen.settings.ui.*
import b.ai.ui.screen.settings.ui.sec.*
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.DangerRed
import b.ai.ui.theme.DangerRedSoft
import b.ai.ui.theme.OkGreen
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.widget.base.ChoiceRow
import b.ai.ui.widget.base.GhostButton
import b.ai.ui.widget.base.set.SeCard
import b.ai.ui.widget.base.set.SeSwitch
import b.ai.ui.widget.base.set.SeSwitchDefaults
import b.ai.ui.widget.base.SectionTitle
import b.ai.ui.widget.base.set.seSecIconOfText
import b.ai.ui.widget.base.set.seSecIconOn
import b.ai.ui.widget.kit.sheet.WsPurge
import b.ai.ui.widget.base.tap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import b.ai.ui.screen.settings.perm.a11y.A11yQuietCard
import b.ai.ui.screen.settings.perm.a11y.BgKeepCard

@Composable
internal fun WsSection() {
    var list by remember { mutableStateOf<List<Workspace.WsInfo>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var tip by remember { mutableStateOf("") }

    var confirm by remember { mutableStateOf<String?>(null) }

    var legacy by remember { mutableStateOf(0) }
    var migrating by remember { mutableStateOf(false) }
    var prog by remember { mutableStateOf("") }
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    suspend fun reload(force: Boolean = false) {
        loading = true
        list =
            withContext(Dispatchers.IO) {
                runCatching { Workspace.listAll(force) }.getOrDefault(emptyList())
            }
        legacy =
            withContext(Dispatchers.IO) {
                runCatching { Workspace.legacyDirs().size }.getOrDefault(0)
            }
        loading = false
    }
    LaunchedEffect(Unit) { reload() }

    LaunchedEffect(WsPurge.ver) { if (WsPurge.ver > 0) reload() }

    SeCard {
        if (legacy > 0 || migrating) {
            Text(stringResource(R.string.ws_mig_t), fontSize = 13.sp, color = TextPrimary)
            Text(stringResource(R.string.ws_mig_d), fontSize = 10.sp, color = TextSecondary)
            if (prog.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(prog, fontSize = 10.sp, color = AccentBlue)
            }
            Spacer(Modifier.height(8.dp))
            GhostButton(
                stringResource(R.string.ws_mig_btn, legacy),
                modifier = Modifier.height(36.dp),
            ) {
                if (migrating) return@GhostButton
                migrating = true
                prog = ""
                scope.launch {
                    val err =
                        withContext(Dispatchers.IO) {
                            runCatching {
                                Workspace.migrate { i, total, name, files, bytes ->
                                    scope.launch {
                                        prog =
                                            ctx.getString(
                                                R.string.ws_mig_step,
                                                i,
                                                total,
                                                name,
                                                files,
                                                Workspace.human(bytes),
                                            )
                                    }
                                }
                            }
                                .getOrElse { "copy:$it" }
                        }
                    migrating = false
                    prog =
                        when (err) {
                            null -> ctx.getString(R.string.ws_mig_done, legacy)
                            "none" -> ctx.getString(R.string.ws_mig_none)
                            else ->
                                ctx.getString(
                                    R.string.ws_mig_fail,
                                    err.orEmpty().removePrefix("copy:"),
                                )
                        }
                    reload()
                }
            }
            Spacer(Modifier.height(10.dp))
        }
        when {
            loading ->
                Text(stringResource(R.string.se_133), fontSize = 11.sp, color = TextSecondary)
            list.isEmpty() ->
                Text(
                    stringResource(R.string.se_134),
                    fontSize = 11.sp,
                    color = TextSecondary,
                )
        }
        list.forEach { w ->
            Row(
                Modifier.fillMaxWidth().padding(vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        w.name +
                            (if (w.isDefault) stringResource(R.string.ws_badge_def) else "") +
                            (if (w.current) stringResource(R.string.se_135) else ""),
                        fontSize = 13.sp,
                        color = if (w.current) AccentBlue else TextPrimary,
                        maxLines = 1,
                    )
                    Text(
                        stringResource(R.string.se2_ws_files, w.files, Workspace.human(w.bytes)) +
                            (if (w.unbound) stringResource(R.string.se_137)
                            else stringResource(R.string.se2_ws_bound)) +
                            w.sessions.take(2).joinToString("、") +
                            (if (w.sessions.size > 2)
                                stringResource(R.string.se2_ws_more, w.sessions.size)
                            else ""),
                        fontSize = 10.sp,
                        color = TextSecondary,
                        maxLines = 1,
                    )
                    Text(w.path, fontSize = 9.sp, color = TextSecondary, maxLines = 1)
                }
                if (confirm == w.path) {
                    Text(
                        stringResource(R.string.se_140),
                        fontSize = 11.sp,
                        color = DangerRed,
                        modifier =
                            Modifier.background(DangerRedSoft, RoundedCornerShape(8.dp))
                                .tap {
                                    scope.launch {
                                        val err =
                                            withContext(Dispatchers.IO) {
                                                Workspace.delete(ctx, w.path)
                                            }
                                        tip = err ?: ctx.getString(R.string.se2_ws_deleted, w.name)
                                        confirm = null
                                        reload()
                                    }
                                }
                                .padding(horizontal = 9.dp, vertical = 5.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        stringResource(R.string.se_142),
                        fontSize = 11.sp,
                        color = TextSecondary,
                        modifier =
                            Modifier.liquidBg(RoundedCornerShape(8.dp), gate = 0.dp)
                                .tap { confirm = null }
                                .padding(horizontal = 9.dp, vertical = 5.dp),
                    )
                } else if (w.unbound && !w.current && w.exists && !w.isDefault) {
                    Text(
                        stringResource(R.string.se_143),
                        fontSize = 11.sp,
                        color = DangerRed,
                        modifier =
                            Modifier.background(DangerRedSoft, RoundedCornerShape(8.dp))
                                .tap { confirm = w.path }
                                .padding(horizontal = 9.dp, vertical = 5.dp),
                    )
                }
            }
        }
        if (tip.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(tip, fontSize = 10.sp, color = TextSecondary)
        }
        Spacer(Modifier.height(8.dp))

        val idle = list.count { it.unbound && !it.current && it.exists && !it.isDefault }
        if (idle > 0) {
            GhostButton(
                stringResource(R.string.wsq_btn, idle),
                modifier = Modifier.height(38.dp),
            ) {
                WsPurge.open = true
            }
            Spacer(Modifier.height(8.dp))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            GhostButton(stringResource(R.string.se_144), modifier = Modifier.height(38.dp)) {
                scope.launch { reload(true) }
            }
            Spacer(Modifier.width(8.dp))
            Text(
                stringResource(R.string.se_145),
                fontSize = 10.sp,
                color = TextSecondary,
            )
        }
    }
}

internal fun LazyListScope.permTab() {
    item {
        SectionTitle(stringResource(R.string.se_025), stringResource(R.string.se_146), icon = seSecIconOn(Cfg.seNewPrefix, R.string.se_025))
        SeCard {
            val ctx = LocalContext.current
            val scope = rememberCoroutineScope()

            var blocked by remember { mutableStateOf<String?>(null) }
            var checking by remember { mutableStateOf<WorkMode?>(null) }

            fun commit(m: WorkMode) {
                blocked = null
                Cfg.workMode = m
                Router.reset()
                Router.probeAsync()
            }
            WorkMode.entries.forEach { m ->
                ChoiceRow(
                    stringResource(m.labelRes),
                    stringResource(m.descRes),
                    Cfg.workMode == m,
                ) {
                    if (checking != null) return@ChoiceRow
                    when (m) {
                        WorkMode.NORMAL -> commit(m)

                        else -> {
                            checking = m
                            scope.launch {
                                val err =
                                    withContext(Dispatchers.IO) {
                                        when (m) {
                                            WorkMode.SHIZUKU ->
                                                Shiz.probe(ctx).takeIf { !it.ok }?.desc
                                            WorkMode.ROOT -> Root.probe().takeIf { !it.ok }?.desc
                                            else -> null
                                        }
                                    }
                                checking = null
                                if (err == null) commit(m)
                                else
                                    blocked =
                                        App.self.getString(
                                            R.string.b6_cannot_switch,
                                            ctx.getString(m.labelRes),
                                            err ?: "",
                                        )
                            }
                        }
                    }
                }
            }

            if (checking != null) {
                Spacer(Modifier.height(6.dp))
                Text(
                    App.self.getString(
                        R.string.b6_checking_channel,
                        ctx.getString(checking!!.labelRes),
                    ),
                    fontSize = 11.sp,
                    color = TextSecondary,
                )
            }
            if (blocked != null) {
                Spacer(Modifier.height(6.dp))
                Text(blocked!!, fontSize = 11.sp, color = DangerRed)
            }
        }
    }

    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.se_027), stringResource(R.string.se_147), icon = seSecIconOn(Cfg.seNewPrefix, R.string.se_027))

        SeCard { PermList() }
    }

    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.se_029), icon = seSecIconOn(Cfg.seNewPrefix, R.string.se_029))

        SeCard { A11yQuietCard() }
    }

    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.se_hw_perm), stringResource(R.string.se_hw_perm_d), icon = seSecIconOn(Cfg.seNewPrefix, R.string.se_hw_perm))

        SeCard { HwPermBlock() }
    }

    if (BgKeep.available()) {
        item {
            Spacer(Modifier.height(14.dp))
            SectionTitle(
                stringResource(R.string.bgkeep_title),
                stringResource(R.string.bgkeep_desc),
                icon = seSecIconOn(Cfg.seNewPrefix, R.string.bgkeep_title),
            )
            SeCard { BgKeepCard() }
        }
    }

    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle("Shizuku", stringResource(R.string.tx_bd7451f2), icon = seSecIconOfText(Cfg.seNewPrefix, "Shizuku"))
        SeCard {
            val ctx = LocalContext.current
            var st by remember { mutableStateOf(Shiz.probe(ctx)) }
            var msg by remember { mutableStateOf<String?>(null) }
            var note by remember { mutableStateOf<String?>(null) }
            Text(st.desc, fontSize = 12.sp, color = if (st.ok) OkGreen else TextSecondary)
            if (msg != null) {
                Spacer(Modifier.height(6.dp))
                Text(msg!!, fontSize = 11.sp, color = DangerRed)
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GhostButton(stringResource(R.string.tx_f515f8fb)) { st = Shiz.probe(ctx) }
                GhostButton(stringResource(R.string.tx_5e34a485)) {
                    Shiz.ask { r ->
                        msg =
                            when (r) {
                                Shiz.Perm.GRANTED -> null
                                Shiz.Perm.NEVER_ASK -> ctx.getString(R.string.shiz_manual)
                                Shiz.Perm.NO_SERVICE -> ctx.getString(R.string.shiz_no_service)
                                Shiz.Perm.ERROR -> ctx.getString(R.string.shiz_timeout)
                                else -> ctx.getString(R.string.shiz_denied)
                            }
                        st = Shiz.probe(ctx)
                    }
                }
                GhostButton(stringResource(R.string.shiz_open_app)) {
                    Shiz.openManager(ctx)
                    st = Shiz.probe(ctx)
                }
            }
            Spacer(Modifier.height(10.dp))

            CapSwitch(
                stringResource(R.string.se_337),
                when {
                    !Cfg.autoA11y -> stringResource(R.string.se_338)
                    !st.ok -> stringResource(R.string.se_339)
                    else -> stringResource(R.string.se_340)
                },
                Cfg.autoA11y,
            ) { on ->
                Cfg.autoA11y = on
                if (on) {
                    msg = null
                    note = null
                    Thread(
                            {
                                val ok = b.ai.device.sys.a11y.AutoA11y.run(ctx)
                                val doneText = ctx.getString(R.string.se_357)
                                val failText = ctx.getString(R.string.se_363)
                                st = Shiz.probe(ctx)
                                if (ok) note = doneText else msg = failText
                            },
                            "auto-a11y",
                        )
                        .apply { isDaemon = true }
                        .start()
                } else {
                    note = null
                }
            }
            if (note != null) {
                Spacer(Modifier.height(6.dp))
                Text(note!!, fontSize = 11.sp, color = OkGreen)
            }
        }
    }

    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.se_029), icon = seSecIconOn(Cfg.seNewPrefix, R.string.se_029))
        SeCard {
            val ctx = LocalContext.current

            var zone by remember { mutableStateOf(Router.dataZone(ctx)) }
            var zoneOk by remember { mutableStateOf(Router.zoneOk()) }
            var probing by remember { mutableStateOf(Router.isProbing) }

            var pending by remember { mutableStateOf(false) }
            var note by remember { mutableStateOf<String?>(null) }
            LaunchedEffect(Unit) {
                while (true) {
                    zone = Router.dataZone(ctx)
                    zoneOk = Router.zoneOk()
                    probing = Router.isProbing
                    if (pending && !probing) {
                        pending = false
                        note =
                            if (Router.zoneOk())
                                App.self.getString(
                                    R.string.b6_check_done,
                                    Router.dataZone(ctx).orEmpty(),
                                )
                            else Router.dataZone(ctx)
                    }
                    delay(300)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.se_157), fontSize = 14.sp, color = TextPrimary)
                    Text(
                        stringResource(R.string.se_zone_cur, zone),
                        fontSize = 11.sp,
                        color = if (zoneOk) OkGreen else TextSecondary,
                    )
                    if (probing) {
                        Text(
                            App.self.getString(R.string.b4_checking),
                            fontSize = 10.sp,
                            color = AccentBlue,
                        )
                    }
                }
                SeSwitch(
                    checked = Cfg.zeroWidth,
                    onCheckedChange = { on ->
                        Cfg.zeroWidth = on

                        if (on) {
                            note = null
                            pending = true
                            Router.reprobe()
                        }
                    },
                    colors = SeSwitchDefaults.colors(checkedTrackColor = AccentBlue),
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                stringResource(R.string.se_160) + stringResource(R.string.se_161),
                fontSize = 11.sp,
                color = TextSecondary,
            )
            if (note != null) {
                Spacer(Modifier.height(6.dp))
                Text(note!!, fontSize = 11.sp, color = if (zoneOk) OkGreen else DangerRed)
            }
            Spacer(Modifier.height(8.dp))

            GhostButton(
                if (probing) App.self.getString(R.string.b4_checking)
                else stringResource(R.string.se_162),
                modifier = Modifier.height(38.dp),
            ) {
                note = null
                pending = true
                Router.reprobe()
            }
        }
    }
}
