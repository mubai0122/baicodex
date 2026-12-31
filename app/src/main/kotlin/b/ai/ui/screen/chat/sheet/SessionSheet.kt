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

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.App
import b.ai.R
import b.ai.agent.run.Agent
import b.ai.core.cfg.io.AskDrafts
import b.ai.core.cfg.io.Drafts
import b.ai.core.cfg.io.Paths
import b.ai.core.data.db.Repo
import b.ai.core.data.db.SessionIo
import b.ai.core.misc.time.Dates
import b.ai.core.model.chat.SessionRow
import b.ai.ui.dialog.ScrimCard
import b.ai.ui.glass.fx.glassScrollState
import b.ai.ui.glass.fx.liquidBg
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
import b.ai.ui.theme.BorderGray
import b.ai.ui.theme.DangerRed
import b.ai.ui.theme.DangerRedSoft
import b.ai.ui.theme.SurfaceMuted
import b.ai.ui.theme.SurfaceWhite
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.widget.base.Field
import b.ai.ui.widget.base.GhostButton
import b.ai.ui.widget.base.PrimaryButton
import b.ai.ui.widget.base.Tag
import java.io.File
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal fun ts(t: Long): String =
    if (t <= 0L) "" else Dates.of("MM-dd HH:mm", Locale.getDefault()).format(Date(t))

private class SessMarks(
    val drafted: Set<String>,
    val queued: Map<String, Int>,
    val asked: Set<String> = emptySet(),
)

private fun scanMarks(): SessMarks {
    val files = runCatching { File(Paths.base(), "drafts").listFiles() }.getOrNull()
    val drafted = HashSet<String>()
    files?.forEach { f ->
        if (!f.name.endsWith(".prkcovs")) return@forEach
        val sid = f.name.removeSuffix(".prkcovs")
        if (!Drafts.load(sid).empty()) drafted.add(sid)
    }
    return SessMarks(drafted, Drafts.queuedCounts(), AskDrafts.pendingSids().toSet())
}

@Composable
fun SessionSheet(onClose: () -> Unit) {
    // The sheet opens empty and fills in once the query runs off the main thread
    var list by remember { mutableStateOf(emptyList<SessionRow>()) }

    var marks by remember { mutableStateOf(SessMarks(emptySet(), emptyMap())) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) {
        marks = withContext(Dispatchers.IO) { scanMarks() }
        list = withContext(Dispatchers.IO) { Repo.sessions() }
    }
    var editing by remember { mutableStateOf<SessionRow?>(null) }
    var draft by remember { mutableStateOf("") }
    var arming by remember { mutableStateOf<String?>(null) }

    var managing by remember { mutableStateOf(false) }
    val picked = remember { mutableStateListOf<String>() }
    var wipeArm by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf("") }
    val ctx = LocalContext.current

    val picker =
        rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if (uri == null) return@rememberLauncherForActivityResult
            val txt = runCatching {
                ctx.contentResolver.openInputStream(uri)?.use {
                    it.readBytes().toString(Charsets.UTF_8)
                }
            }
                .getOrNull()
            if (txt == null) {
                note = App.self.getString(R.string.ia_sess_no_file)
            } else {
                // Parsing the file writes into the database, so it runs off the main thread
                scope.launch {
                    val tmp = java.io.File(ctx.cacheDir, "session-import.json")
                    val msg =
                        withContext(Dispatchers.IO) {
                            runCatching { tmp.writeText(txt) }
                            SessionIo.import(tmp).also { runCatching { tmp.delete() } }
                        }
                    note = msg
                    list = withContext(Dispatchers.IO) { Repo.sessions() }
                }
            }
        }

    fun reload() {
        // Every refresh reads the session table, keep it on the IO dispatcher
        scope.launch {
            list = withContext(Dispatchers.IO) { Repo.sessions() }
            marks = withContext(Dispatchers.IO) { scanMarks() }
        }
    }

    ScrimCard(onDismiss = onClose) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.ss_title),
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary,
            )
            Spacer(Modifier.width(6.dp))
            Text("${list.size}", fontSize = 11.sp, color = TextSecondary)
            Spacer(Modifier.weight(1f))
            Text(
                if (managing) stringResource(R.string.tx_769d88e4)
                else stringResource(R.string.tx_08b55fea),
                fontSize = 12.sp,
                color = AccentBlue,
                modifier =
                    Modifier.liquidBg(RoundedCornerShape(9.dp), tint = AccentBlueSoft)
                        .clickable {
                            managing = !managing
                            if (!managing) {
                                picked.clear()
                                wipeArm = false
                            }
                        }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                stringResource(R.string.ss_close),
                fontSize = 12.sp,
                color = AccentBlue,
                modifier =
                    Modifier.liquidBg(RoundedCornerShape(9.dp), tint = AccentBlueSoft)
                        .clickable { onClose() }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
            )
        }
        Spacer(Modifier.height(8.dp))

        val target = editing
        if (target != null) {
            Text(
                stringResource(R.string.ss_rename, target.title),
                fontSize = 12.sp,
                color = TextSecondary,
            )
            Spacer(Modifier.height(6.dp))

            Field("", draft, { draft = it })
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                GhostButton(stringResource(R.string.ss_cancel)) { editing = null }
                Spacer(Modifier.width(10.dp))
                PrimaryButton(stringResource(R.string.ss_save)) {
                    Agent.renameSession(target.id, draft)
                    editing = null
                    reload()
                }
            }
        } else {
            Column(
                Modifier.fillMaxWidth()
                    .weight(1f, fill = false)
                    .heightIn(max = 400.dp)
                    .verticalScroll(glassScrollState()),
            ) {
                if (list.isEmpty()) {
                    Text(stringResource(R.string.ss_empty), fontSize = 12.sp, color = TextSecondary)
                }

                val ordered =
                    remember(list, marks) {
                        val (hot, rest) = list.partition { marks.queued.containsKey(it.id) }
                        val (cold, plain) = rest.partition { it.id in marks.drafted }
                        hot + cold + plain
                    }
                ordered.forEach { s ->
                    val current = s.id == Agent.sessionId
                    Column(
                        Modifier.fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .liquidBg(
                                RoundedCornerShape(16.dp),
                                tint = if (current) AccentBlueSoft else SurfaceWhite,
                            )
                            .border(
                                1.dp,
                                if (current) AccentBlue else BorderGray,
                                RoundedCornerShape(16.dp),
                            )
                            .clickable {
                                if (managing) {
                                    if (picked.contains(s.id)) picked.remove(s.id)
                                    else picked.add(s.id)
                                } else {
                                    Agent.openSession(s.id)
                                    onClose()
                                }
                            }
                            .padding(10.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                s.title.ifBlank { stringResource(R.string.ag_new_session) },
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (current) AccentBlue else TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            if (s.pinned) {
                                Spacer(Modifier.width(4.dp))
                                Icon(
                                    Icons.Filled.PushPin,
                                    contentDescription = stringResource(R.string.dw_pinned),
                                    tint = AccentBlue,
                                    modifier = Modifier.size(11.dp),
                                )
                            }
                            if (current) {
                                Spacer(Modifier.width(6.dp))
                                Tag(stringResource(R.string.ss_current))
                            }

                            marks.queued[s.id]?.let { n ->
                                Spacer(Modifier.width(6.dp))
                                Tag(stringResource(R.string.ss_queued_tag, n))
                            }
                            if (s.id in marks.drafted) {
                                Spacer(Modifier.width(6.dp))
                                Tag(
                                    stringResource(R.string.ss_draft_tag),
                                    fg = TextSecondary,
                                    bg = SurfaceMuted,
                                )
                            }

                            if (s.id in marks.asked) {
                                Spacer(Modifier.width(6.dp))
                                Tag(
                                    stringResource(R.string.ss_ask_tag),
                                    fg = AccentBlue,
                                    bg = SurfaceMuted,
                                )
                            }
                            Spacer(Modifier.weight(1f))
                            Text(
                                stringResource(R.string.ss_count, s.count),
                                fontSize = 10.sp,
                                color = TextSecondary,
                            )
                        }
                        if (s.preview.isNotBlank()) {
                            Text(
                                s.preview.replace("\n", " ").take(70),
                                fontSize = 10.sp,
                                color = TextSecondary,
                                maxLines = 1,
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(ts(s.updatedAt), fontSize = 10.sp, color = TextSecondary)
                            Spacer(Modifier.weight(1f))
                            if (managing) {
                                Text(
                                    if (picked.contains(s.id)) stringResource(R.string.tx_7bf54e28)
                                    else stringResource(R.string.tx_55dc6ec0),
                                    fontSize = 10.sp,
                                    color =
                                        if (picked.contains(s.id)) AccentBlue else TextSecondary,
                                )
                            } else {
                                Text(
                                    stringResource(R.string.ss_rename_btn),
                                    fontSize = 10.sp,
                                    color = TextSecondary,
                                    modifier =
                                        Modifier.liquidBg(
                                                RoundedCornerShape(8.dp),
                                                tint = SurfaceMuted,
                                            )
                                            .clickable {
                                                editing = s
                                                draft = s.title
                                            }
                                            .padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                val armed = arming == s.id

                                val armedBg by
                                    animateColorAsState(
                                        targetValue = if (armed) DangerRed else DangerRedSoft,
                                        animationSpec = tween(160),
                                        label = "delChipBg",
                                    )
                                val armedInk by
                                    animateColorAsState(
                                        targetValue = if (armed) Color.White else DangerRed,
                                        animationSpec = tween(160),
                                        label = "delChipInk",
                                    )
                                Text(
                                    if (armed) stringResource(R.string.ss_del_confirm)
                                    else stringResource(R.string.ss_del),
                                    fontSize = 10.sp,
                                    color = armedInk,
                                    modifier =
                                        Modifier.liquidBg(RoundedCornerShape(9.dp), tint = armedBg)
                                            .clickable {
                                                if (armed) {
                                                    Agent.deleteSession(s.id)
                                                    arming = null
                                                    reload()
                                                } else {
                                                    arming = s.id
                                                }
                                            }
                                            .padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                }
            }
            if (note.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(note, fontSize = 10.sp, color = TextSecondary)
            }
            Spacer(Modifier.height(12.dp))
            if (managing) {

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    Text(
                        stringResource(R.string.tx_829cb2a2, picked.size),
                        fontSize = 10.sp,
                        color = TextSecondary,
                    )
                    Spacer(Modifier.weight(1f))
                    GhostButton(stringResource(R.string.tx_27c2101a)) {
                        picker.launch("application/json")
                    }
                    Spacer(Modifier.width(10.dp))
                    GhostButton(stringResource(R.string.tx_462400c7)) {
                        // Export reads every message of every picked session, run it off the main thread
                        val ids = picked.toList()
                        scope.launch {
                            val (f, msg) = withContext(Dispatchers.IO) { SessionIo.export(ids) }
                            note = msg
                            if (f != null) picked.clear()
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    GhostButton(
                        if (wipeArm) stringResource(R.string.tx_b90649bb, picked.size)
                        else stringResource(R.string.tx_cd0b9aca),
                    ) {
                        if (!wipeArm) {
                            wipeArm = true
                        } else {
                            picked.forEach { Agent.deleteSession(it) }
                            note = b.ai.App.self.getString(R.string.tx_2cf379fe, picked.size)
                            picked.clear()
                            wipeArm = false
                            reload()
                        }
                    }
                }
            } else {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    GhostButton(stringResource(R.string.tx_27c2101a)) {
                        picker.launch("application/json")
                    }
                    Spacer(Modifier.width(10.dp))
                    GhostButton(stringResource(R.string.ss_new)) {
                        Agent.newSession()
                        reload()
                        onClose()
                    }
                }
            }
        }
    }
}