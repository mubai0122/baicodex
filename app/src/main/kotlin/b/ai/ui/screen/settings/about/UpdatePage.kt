/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-09 18:40:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.screen.settings.about

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.App
import b.ai.R
import b.ai.core.cfg.app.Cfg
import b.ai.net.api.update.Update
import b.ai.net.api.update.UpdateGh
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.AccentBlueSoft
import b.ai.ui.theme.OkGreen
import b.ai.ui.theme.SurfaceMuted
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.widget.Field
import b.ai.ui.widget.GhostButton
import b.ai.ui.widget.MdText
import b.ai.ui.widget.SeCard
import b.ai.ui.widget.SectionTitle
import b.ai.ui.widget.tap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Version records page opened from the About screen.
 *
 * The source switch decides where the version list and changelog come from: the public GitHub
 * Releases API or the project's own History.php. The page stays a single flat column of cards and
 * the source toggle lives as a compact capsule in the top right corner.
 */
internal fun LazyListScope.aboutUpdSec() {
    item { UpdatePageBody() }
} //update page entry

@Composable
private fun UpdatePageBody() {
    // Mirror Cfg in a Compose state so the capsule switch instantly repaints
    var github by remember { mutableStateOf(Cfg.updSrc != "official") }
    var list by remember { mutableStateOf(UpdateGh.cached()) }
    var busy by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var err by remember { mutableStateOf("") }
    var showAll by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val errPrefix = stringResource(R.string.upd_err, "")

    // Load one page in the active source; GitHub keeps its disk cache, official always refetches
    suspend fun load(full: Boolean): List<UpdateGh.Rel> = withContext(Dispatchers.IO) {
        if (github) {
            runCatching { UpdateGh.fetch(full = full) }.getOrDefault(emptyList())
        } else {
            runCatching {
                Update.history().map { h ->
                    UpdateGh.Rel(
                        tag = if (h.version.startsWith("v")) h.version else "v" + h.version,
                        name = h.title.ifBlank { h.version },
                        date = h.date,
                        // Official rows carry subtitle + content, joined as one Markdown body
                        body = listOf(h.subtitle, h.content).filter { it.isNotBlank() }.joinToString("\n\n")
                    )
                }
            }.getOrDefault(emptyList())
        }
    }

    // First entry: reuse the GitHub cache when warm, otherwise pull the newest page
    LaunchedEffect(Unit) {
        if (github && list.isNotEmpty()) return@LaunchedEffect
        busy = true
        list = load(false)
        err = if (github) UpdateGh.lastError.let { if (it.isBlank()) "" else errPrefix + it } else ""
        busy = false
    }

    val shown = remember(list, query) { UpdateGh.search(list, query) }
    val ov = remember(list) { UpdateGh.overview(list) }

    // Reload shared by the refresh buttons and the source switch
    fun reload(full: Boolean) {
        if (busy) return
        busy = true
        scope.launch {
            list = load(full)
            err = if (github) UpdateGh.lastError.let { if (it.isBlank()) "" else errPrefix + it } else ""
            busy = false
        }
    }

    SectionTitle(stringResource(R.string.upd_page_t), stringResource(R.string.upd_page_d))

    // Search sits on top, the source capsule is pinned to the top right corner
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f)) {
            Field(
                label = "",
                value = query,
                onValueChange = { query = it },
                placeholder = stringResource(R.string.upd_search_h),
                singleLine = true
            )
        }
        Spacer(Modifier.width(8.dp))
        SourcePill(
            github = github,
            modifier = Modifier.padding(top = 10.dp)
        ) { on ->
            if (on != github) {
                github = on
                Cfg.updSrc = if (on) "github" else "official"
                list = emptyList()
                showAll = false
                reload(true)
            }
        }
    }

    Spacer(Modifier.height(12.dp))
    // Overview strip: totals plus the newest and oldest tag present in the list
    SeCard {
        Row(Modifier.fillMaxWidth()) {
            StatCell(stringResource(R.string.upd_ov_total), ov.total.toString(), Modifier.weight(1f))
            StatCell(stringResource(R.string.upd_ov_latest), ov.latest.ifBlank { "—" }, Modifier.weight(1f))
            StatCell(stringResource(R.string.upd_ov_oldest), ov.oldest.ifBlank { "—" }, Modifier.weight(1f))
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth()) {
            StatCell(
                stringResource(R.string.upd_ov_dl),
                if (ov.downloads > 0) ov.downloads.toString() else "—",
                Modifier.weight(1f)
            )
            StatCell(
                stringResource(R.string.upd_ov_size),
                if (ov.bytes > 0) sizeText(ov.bytes) else "—",
                Modifier.weight(1f)
            )
            Spacer(Modifier.weight(1f))
        }
    }

    Spacer(Modifier.height(12.dp))
    // Refresh: incremental by default, a full pull rewrites the GitHub cache from scratch
    SeCard {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GhostButton(
                if (busy) stringResource(R.string.upd_loading) else stringResource(R.string.upd_refresh),
                modifier = Modifier.height(38.dp)
            ) { reload(false) }
            GhostButton(stringResource(R.string.upd_full), modifier = Modifier.height(38.dp)) { reload(true) }
        }
        if (err.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(err, fontSize = 10.sp, color = TextSecondary)
        }
    }

    Spacer(Modifier.height(14.dp))
    SectionTitle(stringResource(R.string.upd_list_t), stringResource(R.string.upd_list_d, shown.size))
    if (shown.isEmpty()) {
        // Empty state stays inside a card so the page never looks broken
        SeCard {
            Text(
                if (busy) stringResource(R.string.upd_loading) else stringResource(R.string.upd_empty),
                fontSize = 12.sp,
                color = TextSecondary
            )
        }
    } else {
        // Only the first three versions render by default; the rest collapse behind one toggle
        val visible = if (showAll) shown else shown.take(3)
        visible.forEach { r ->
            SeCard { VersionCard(r) }
            Spacer(Modifier.height(10.dp))
        }
        if (shown.size > 3) {
            SeCard {
                Box(Modifier.fillMaxWidth().tap { showAll = !showAll }, contentAlignment = Alignment.Center) {
                    Text(
                        if (showAll) stringResource(R.string.cs_collapse)
                        else stringResource(R.string.se_tools_more, shown.size - 3),
                        fontSize = 12.sp,
                        color = AccentBlue
                    )
                }
            }
        }
    }
} //update page body

// One version record card: header line plus the Markdown-rendered changelog body
@Composable
private fun VersionCard(r: UpdateGh.Rel) {
    val cur = r.tag.removePrefix("v").removePrefix("V") == Update.clientVersion()
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            r.name.ifBlank { r.tag },
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary,
            modifier = Modifier.weight(1f)
        )
        // Mark the installed build so the reader can place themselves instantly
        if (cur) {
            Text(stringResource(R.string.upd_cur), fontSize = 10.sp, color = OkGreen)
        } else if (r.prerelease) {
            Text(stringResource(R.string.upd_pre), fontSize = 10.sp, color = AccentBlue)
        }
    }
    Text(
        listOf(
            r.tag,
            r.date,
            if (r.downloads > 0) r.downloads.toString() + " " + stringResource(R.string.upd_dl_unit) else ""
        ).filter { it.isNotBlank() }.joinToString(" · "),
        fontSize = 10.sp,
        color = TextSecondary
    )
    Spacer(Modifier.height(6.dp))
    if (r.body.isBlank()) {
        Text(stringResource(R.string.upd_no_body), fontSize = 11.sp, color = TextSecondary)
    } else {
        // flush drops the global Markdown side padding so it lines up with the card edge
        MdText(src = r.body, size = 11.sp, flush = true)
    }
    if (r.url.isNotBlank()) {
        Spacer(Modifier.height(6.dp))
        Text(
            stringResource(R.string.upd_open_gh),
            fontSize = 10.sp,
            color = AccentBlue,
            modifier = Modifier.tap { openUrl(App.self, r.url) }
        )
    }
} //one version card

// Compact capsule switch pinned to the top right; the selected half fades between accents
@Composable
private fun SourcePill(github: Boolean, modifier: Modifier = Modifier, onChange: (Boolean) -> Unit) {
    Row(
        modifier
            .clip(RoundedCornerShape(50))
            .background(SurfaceMuted)
            .padding(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SourceSegment(stringResource(R.string.upd_src_gh), selected = github) { onChange(true) }
        SourceSegment(stringResource(R.string.upd_src_off), selected = !github) { onChange(false) }
    }
} //source capsule

@Composable
private fun SourceSegment(text: String, selected: Boolean, onClick: () -> Unit) {
    val bg by animateColorAsState(
        if (selected) AccentBlueSoft else SurfaceMuted,
        tween(220),
        label = "srcBg"
    )
    val fg by animateColorAsState(
        if (selected) AccentBlue else TextSecondary,
        tween(220),
        label = "srcFg"
    )
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .tap { onClick() }
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(text, fontSize = 11.sp, color = fg, fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal)
    }
} //capsule half

// Small stat cell used by the overview strip
@Composable
private fun StatCell(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(label, fontSize = 10.sp, color = TextSecondary)
        Spacer(Modifier.height(2.dp))
        Text(value, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
    }
}