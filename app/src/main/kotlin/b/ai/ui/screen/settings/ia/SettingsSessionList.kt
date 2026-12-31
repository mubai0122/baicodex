/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-24 02:40:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.screen.settings.ia

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.App
import b.ai.R
import b.ai.core.cfg.app.Cfg
import b.ai.agent.memory.Memory
import b.ai.agent.run.Agent
import b.ai.agent.run.turn.SessionOps
import b.ai.core.data.db.SessionIo
import b.ai.core.misc.time.Dates
import b.ai.core.model.chat.SessionRow
import b.ai.ui.dialog.ScrimCard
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
import b.ai.ui.theme.BorderGray
import b.ai.ui.theme.DangerRed
import b.ai.ui.theme.DangerRedSoft
import b.ai.ui.theme.SurfaceMuted
import b.ai.ui.theme.SurfaceWhite
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.widget.base.GhostButton
import b.ai.ui.widget.base.LocalPicker
import b.ai.ui.widget.base.PickItem
import b.ai.ui.widget.base.PrimaryButton
import b.ai.ui.widget.base.set.SeCard
import b.ai.ui.widget.base.SectionTitle
import b.ai.ui.widget.base.set.seSecIconOn
import b.ai.ui.widget.base.Tag
import b.ai.ui.widget.base.tap
import java.io.File
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal fun sessTime(t: Long): String {
    if (t <= 0L) return ""
    return Dates.of("MM-dd HH:mm", Locale.getDefault()).format(Date(t))
}

fun LazyListScope.sessionListSec() {
    item {
        val ctx = LocalContext.current
        val scope = rememberCoroutineScope()
        val picker = LocalPicker.current
        var limit by remember { mutableStateOf(5) }
        var busy by remember { mutableStateOf("") }
        val rows = Agent.sessions
        val cur = Agent.sessionId

        var sel by remember { mutableStateOf(Agent.sessionId) }

        androidx.compose.runtime.LaunchedEffect(cur) { sel = cur }
        val sorted =
            remember(rows, cur) {
                rows.sortedWith(
                    compareByDescending<SessionRow> { it.id == cur }
                        .thenByDescending { it.pinned }
                        .thenByDescending { it.updatedAt },
                )
            }
        fun toast(msg: String) {
            Toast.makeText(ctx, msg, Toast.LENGTH_LONG).show()
        }

        val importLauncher =
            rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
                if (uri != null) {
                    // Reading the picked file and importing it both touch disk and the database
                    scope.launch {
                        val txt = withContext(Dispatchers.IO) {
                            runCatching {
                                    ctx.contentResolver.openInputStream(uri)?.use {
                                        it.readBytes().toString(Charsets.UTF_8)
                                    }
                                }
                                .getOrNull()
                        }
                        if (txt == null) {
                            toast(App.self.getString(R.string.ia_sess_no_file))
                        } else {
                            val tmp = File(ctx.cacheDir, "session-import.json")
                            val msg = withContext(Dispatchers.IO) {
                                runCatching { tmp.writeText(txt) }
                                SessionIo.import(tmp).also { runCatching { tmp.delete() } }
                            }
                            Agent.refreshSessions()
                            toast(msg)
                        }
                    }
                }
            }

        Spacer(Modifier.height(14.dp))
        SectionTitle(
            App.self.getString(R.string.ia_sess_list),
            App.self.getString(R.string.ia_sess_total, sorted.size),
            icon = seSecIconOn(Cfg.seNewPrefix, R.string.ia_sess_list),
        )
        SeCard {
            if (sorted.isEmpty()) {
                Text(
                    App.self.getString(R.string.ia_sess_empty),
                    fontSize = 12.sp,
                    color = TextSecondary,
                )
            }
            sorted.take(limit).forEachIndexed { i, s ->
                if (i > 0) {
                    Box(
                        Modifier.fillMaxWidth()
                            .height(1.dp)
                            .background(BorderGray.copy(alpha = 0.25f)),
                    )
                }
                SessionLine(
                    s = s,
                    current = s.id == sel,
                    busy = busy == s.id,
                    onOpen = {
                        sel = s.id
                        Agent.openSession(s.id)
                        Agent.refreshSessions()
                        toast(
                            App.self.getString(
                                R.string.ia_sess_switched,
                                s.title.ifBlank { App.self.getString(R.string.mdl_unnamed) },
                            ),
                        )
                    },
                    onMenu = {
                        val items =
                            listOf(
                                PickItem(App.self.getString(R.string.ia_rename), false) {
                                    SessionDialogs.draft = s.title
                                    SessionDialogs.rename = s
                                },
                                PickItem(App.self.getString(R.string.ia_sess_summarize), false) {
                                    if (busy.isBlank()) {
                                        busy = s.id
                                        scope.launch {
                                            val msg = runCatching {
                                                SessionOps.compact(s.id)
                                            }
                                                .getOrDefault(
                                                    App.self.getString(
                                                        R.string.ia_sess_compact_fail,
                                                    ),
                                                )
                                            busy = ""
                                            Agent.refreshSessions()
                                            toast(msg)
                                        }
                                    }
                                },
                                PickItem(App.self.getString(R.string.ia_sess_mem_all), false) {
                                    if (busy.isBlank()) {
                                        busy = s.id
                                        scope.launch {
                                            toast(App.self.getString(R.string.ia_sess_scan_start))
                                            val (org, msg) =
                                                runCatching { SessionOps.organizeMemory() }
                                                    .getOrDefault(
                                                        null to
                                                            App.self.getString(
                                                                R.string.ia_sess_mem_fail,
                                                            ),
                                                    )

                                            org?.lines?.forEach { line ->
                                                Memory.add(line, org.sessionId)
                                            }
                                            busy = ""
                                            Agent.refreshSessions()
                                            toast(msg)
                                        }
                                    }
                                },
                                PickItem(App.self.getString(R.string.ia_sess_export), false) {
                                    val fmts =
                                        SessionIo.Fmt.entries.map { fmt ->
                                            PickItem(fmt.label, false) {
                                                // Export walks the whole history, so it runs in a coroutine
                                                scope.launch {
                                                    val (f, msg) =
                                                        withContext(Dispatchers.IO) {
                                                            SessionIo.exportAs(listOf(s.id), fmt)
                                                        }
                                                    toast(msg)
                                                    if (f == null) Unit
                                                }
                                            }
                                        }
                                    picker(
                                        App.self.getString(R.string.ia_sess_export_fmt) +
                                            s.title.ifBlank {
                                                App.self.getString(R.string.mdl_unnamed)
                                            },
                                        fmts,
                                    )
                                },
                                PickItem(App.self.getString(R.string.ia_sess_delete_hard), false) {
                                    SessionDialogs.del = s
                                },
                            )
                        picker(
                            App.self.getString(R.string.ia_sess_actions_dot) +
                                s.title.ifBlank { App.self.getString(R.string.mdl_unnamed) },
                            items,
                        )
                    },
                )
            }

            if (sorted.size > limit) {
                Spacer(Modifier.height(8.dp))
                Text(
                    App.self.getString(R.string.ia_sess_show_more, sorted.size - limit),
                    fontSize = 12.sp,
                    color = AccentBlue,
                    textAlign = TextAlign.Center,
                    modifier =
                        Modifier.fillMaxWidth()
                            .liquidBg(RoundedCornerShape(10.dp), tint = AccentBlueSoft)
                            .clickable { limit += 5 }
                            .padding(vertical = 8.dp),
                )
            }
            if (busy.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    App.self.getString(R.string.ia_working),
                    fontSize = 11.sp,
                    color = TextSecondary,
                )
            }

            Spacer(Modifier.height(10.dp))
            Box(
                Modifier.fillMaxWidth().height(1.dp).background(BorderGray.copy(alpha = 0.25f)),
            )
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        App.self.getString(R.string.ia_sess_import),
                        fontSize = 13.sp,
                        color = TextPrimary,
                    )
                    Text(
                        App.self.getString(R.string.ia_sess_import_sub),
                        fontSize = 10.sp,
                        color = TextSecondary,
                    )
                }
                GhostButton(
                    App.self.getString(R.string.ia_pick_file),
                    modifier = Modifier.height(34.dp),
                ) {
                    importLauncher.launch("application/json")
                }
            }
        }
    }
}

object SessionDialogs {
    var rename by mutableStateOf<SessionRow?>(null)
    var del by mutableStateOf<SessionRow?>(null)
    var draft by mutableStateOf("")

    val open: Boolean
        get() = rename != null || del != null
}

@Composable
fun SessionDialogsHost() {
    val ctx = LocalContext.current
    val rn = SessionDialogs.rename
    if (rn != null) {
        ScrimCard(onDismiss = { SessionDialogs.rename = null }) {
            Text(
                App.self.getString(R.string.ia_sess_rename),
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary,
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = SessionDialogs.draft,
                onValueChange = { SessionDialogs.draft = it },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp),
                shape = RoundedCornerShape(12.dp),
            )
            Spacer(Modifier.height(12.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.End,
            ) {
                GhostButton(
                    App.self.getString(R.string.ia_cancel),
                    modifier = Modifier.height(36.dp),
                ) {
                    SessionDialogs.rename = null
                }
                Spacer(Modifier.width(10.dp))
                PrimaryButton(
                    App.self.getString(R.string.ia_save),
                    modifier = Modifier.height(36.dp),
                ) {
                    Agent.renameSession(rn.id, SessionDialogs.draft)
                    SessionDialogs.rename = null
                    Agent.refreshSessions()
                }
            }
        }
    }
    val dr = SessionDialogs.del
    if (dr != null) {
        ScrimCard(onDismiss = { SessionDialogs.del = null }) {
            Text(
                App.self.getString(R.string.ia_sess_delete),
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                App.self.getString(
                    R.string.ia_sess_delete_confirm,
                    dr.title.ifBlank { App.self.getString(R.string.mdl_unnamed) },
                    dr.count,
                ),
                fontSize = 12.sp,
                color = TextSecondary,
                lineHeight = 19.sp,
            )
            Spacer(Modifier.height(14.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.End,
            ) {
                GhostButton(
                    App.self.getString(R.string.ia_cancel),
                    modifier = Modifier.height(36.dp),
                ) {
                    SessionDialogs.del = null
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    App.self.getString(R.string.ia_delete),
                    fontSize = 13.sp,
                    color = DangerRed,
                    modifier =
                        Modifier.liquidBg(RoundedCornerShape(10.dp), tint = DangerRedSoft)
                            .tap {
                                Agent.deleteSession(dr.id)
                                SessionDialogs.del = null
                                Agent.refreshSessions()
                                Toast.makeText(
                                        ctx,
                                        App.self.getString(R.string.ia_deleted),
                                        Toast.LENGTH_LONG,
                                    )
                                    .show()
                            }
                            .padding(horizontal = 16.dp, vertical = 9.dp),
                )
            }
        }
    }
}

@Composable
internal fun SessionLine(
    s: SessionRow,
    current: Boolean,
    busy: Boolean,
    onOpen: () -> Unit,
    onMenu: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth()
            .padding(vertical = 4.dp)
            .liquidBg(
                RoundedCornerShape(12.dp),
                tint = if (current) AccentBlueSoft else SurfaceWhite,
                gate = 0.dp,
            )
            .then(
                if (current) Modifier.border(1.dp, AccentBlue, RoundedCornerShape(12.dp))
                else Modifier,
            )
            .clickable { onOpen() }
            .padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    s.title.ifBlank { App.self.getString(R.string.mdl_unnamed) },
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (current) AccentBlue else TextPrimary,
                    maxLines = 1,
                )
                if (current) {
                    Spacer(Modifier.width(6.dp))
                    Tag(App.self.getString(R.string.ia_current))
                }
                if (s.pinned) {
                    Spacer(Modifier.width(6.dp))
                    Tag(App.self.getString(R.string.ia_pinned))
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(sessTime(s.updatedAt), fontSize = 10.sp, color = TextSecondary)
                Spacer(Modifier.width(8.dp))
                Text(
                    App.self.getString(R.string.ia_sess_count, s.count),
                    fontSize = 10.sp,
                    color = TextSecondary,
                )
                if (busy) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        App.self.getString(R.string.ia_working),
                        fontSize = 10.sp,
                        color = AccentBlue,
                    )
                }
            }
        }
        Row(
            Modifier.liquidBg(RoundedCornerShape(9.dp), tint = SurfaceMuted)
                .clickable { onMenu() }
                .padding(6.dp),
        ) {
            Icon(
                Icons.Filled.MoreVert,
                contentDescription = App.self.getString(R.string.ia_sess_actions),
                tint = TextSecondary,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}