/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-15 06:20:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.screen.settings.core

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.R
import b.ai.core.cfg.app.Cfg
import b.ai.ui.glass.fx.GlassPerf
import b.ai.ui.glass.panel.backdropPageInset
import b.ai.ui.glass.panel.drawPageBg
import b.ai.ui.glass.fx.glassLazyListState
import b.ai.ui.glass.fx.liquidBg
import b.ai.ui.screen.settings.about.*
import b.ai.ui.screen.settings.about.cfg.*
import b.ai.ui.screen.settings.about.upd.*
import b.ai.ui.screen.settings.agent.*
import b.ai.ui.screen.settings.agent.dev.*
import b.ai.ui.screen.settings.agent.dsh.*
import b.ai.ui.screen.settings.agent.sec.*
import b.ai.ui.screen.settings.chat.*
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
import b.ai.ui.screen.stat.statTab
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.widget.base.LocalPicker
import b.ai.ui.widget.base.SectionTitle
import b.ai.ui.widget.base.set.seSecIconOn
import b.ai.ui.widget.base.tap
import b.ai.ui.screen.settings.core.se.SeHit
import b.ai.ui.screen.settings.core.se.SeHost
import b.ai.ui.screen.settings.core.se.SeLocate
import b.ai.ui.screen.settings.core.ui.LocatePill
import b.ai.ui.screen.settings.core.ui.SeLinkCard
import b.ai.ui.screen.settings.core.ui.SeNewBarExpanded
import b.ai.ui.screen.settings.core.ui.seCatHome

@Composable
internal fun SeBody(host: SeHost, page: SePage?) {
    val view = LocalView.current
    val scroll = glassLazyListState()
    val barPadPx =
        if (b.ai.core.cfg.app.Cfg.seNewUi) with(LocalDensity.current) { SeNewBarExpanded.toPx() }
        else 0f

    val isTop = SeNav.stack.lastOrNull() === (page ?: SeHome)
    LaunchedEffect(isTop) { if (isTop) host.pageScroll = scroll }

    // The model editor is opened on demand, so leaving its page folds it back
    LaunchedEffect(page?.id) { if (page?.id != "model_cfg") ModelEditUi.close() }

    LaunchedEffect(page?.id, host.tab, host.locateSeq) {
        GlassPerf.switched()
        scroll.scrollToItem(0)
        val key = host.locate
        if (key.isNotBlank() && SeNav.stack.lastOrNull() === (page ?: SeHome)) {
            withFrameNanos {}
            val ok =
                if (host.listH > 0f) {
                    SeLocate.scroll(view, scroll, key, host.listTop + barPadPx, host.listH)
                } else false
            host.locateTip = if (ok) "" else key
            host.locate = ""
        }
    }

    CompositionLocalProvider(LocalPicker provides { t, l -> host.pick = t to l }) {
        Box(Modifier.fillMaxSize().sePageBg()) {
            LazyColumn(
                Modifier.fillMaxSize()
                    .padding(start = 16.dp, end = 16.dp, top = 4.dp)
                    .onGloballyPositioned { c ->
                        val b = c.boundsInRoot()
                        val loc = IntArray(2)
                        view.getLocationOnScreen(loc)
                        host.listTop = b.top + loc[1]
                        host.listH = b.height
                    },
                state = scroll,
                contentPadding =
                    PaddingValues(
                        top =
                            if (b.ai.core.cfg.app.Cfg.seNewUi && !host.find) SeNewBarExpanded + 4.dp
                            else 4.dp,
                        bottom = 86.dp,
                    ),
            ) {
                if (host.locateTip.isNotBlank()) {
                    item("locate") { LocatePill(host.locateTip) { host.locateTip = "" } }
                }
                when {
                    host.find && host.fq.isNotBlank() -> SeSearchResults(host, host.searchHits)
                    host.find ->
                        item {
                            Text(
                                stringResource(R.string.se_063),
                                fontSize = 11.sp,
                                color = TextSecondary,
                                modifier = Modifier.padding(vertical = 10.dp),
                            )
                        }
                    else -> SeSections(host, page)
                }
            }
        }
    }
}

@Composable
private fun Modifier.sePageBg(): Modifier {
    val density = LocalDensity.current
    val bottomPx = backdropPageInset().second
    var topPx by remember { mutableFloatStateOf(0f) }
    return onGloballyPositioned { topPx = it.positionInRoot().y }
        .drawBehind {
            drawPageBg(density, offsetY = -topPx, fullHeight = size.height + topPx + bottomPx)
        }
}

private fun androidx.compose.foundation.lazy.LazyListScope.SeSearchResults(
    host: SeHost,
    hits: List<SeHit>,
) {
    if (hits.isEmpty()) {
        item {
            Text(
                stringResource(R.string.tx_7725233f, host.fq.trim()),
                fontSize = 12.sp,
                color = TextSecondary,
                modifier = Modifier.padding(vertical = 10.dp),
            )
        }
        return
    }
    items(hits) { e ->
        Row(
            Modifier.fillMaxWidth()
                .padding(vertical = 3.dp)
                .liquidBg(RoundedCornerShape(12.dp), gate = 0.dp)
                .tap {
                    GlassPerf.switched()
                    host.find = false
                    host.fq = ""
                    host.locateTip = ""
                    host.locate = e.label
                    host.locateSeq++
                    val pid = e.pageId ?: seDefaultPage(e.cat)?.id
                    val pg = pid?.let { sePage(it) }
                    if (pg != null) {
                        host.tab = pg.cat
                        SeNav.clear()
                        SeNav.push(pg)
                    } else {
                        host.tab = e.cat
                    }
                }
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    e.label,
                    fontSize = 13.sp,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                stringResource(
                    R.string.se_tab_jump,
                    stringResource(SettingsTabs.getOrElse(e.cat) { SettingsTabs[0] }.labelRes),
                ),
                fontSize = 10.sp,
                color = TextSecondary,
            )
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.SeSections(host: SeHost, page: SePage?) {
    val tab = host.tab
    val pages = sePagesOf(tab)
    val directId = if (page == null && pages.size == 1 && pages[0].direct) pages[0].id else null
    val key = page?.id ?: directId
    val openSub: (SePage) -> Unit = { p ->
        GlassPerf.switched()
        SeNav.push(p)
    }

    when (key) {
        null -> seCatHome(SettingsTabs[tab].labelRes, "", pages, openSub)
        "model_cfg" -> modelCfgSec(host.onOpenMemory)
        "model_param" -> modelParamSec()
        "model_think" -> modelThinkSec()
        "model_orch" -> modelOrchSec()
        "model_subagent" -> modelSubAgentSec()
        "model_mm" -> modelMmSec()
        "model_voice" -> modelVoiceSec()
        "model_mem" -> modelMemSec(host.onOpenMemory)
        "model_local" -> modelLocalSec()
        "chat_ctx" -> chatCtxSec(host.stats)
        "chat_prompt" -> chatPromptSec()
        "chat_inout" -> chatInOutSec()
        "chat_session" ->
            chatSessionSec(
                host.stats,
                { host.dsImportOpen = true },
                { host.grokImportOpen = true },
                { host.shareImportOpen = true },
            )
        "chat_star" -> chatStarSec(host.onOpenChatMsg)
        "chat_perm" -> chatPermSec()
        "ui_look" -> uiLookSec()
        "ui_md" -> mdSec()
        "ui_person" -> uiPersonSec(host.onOpenPet)
        "ui_nav" -> uiNavSec()
        "ui_emoji" -> emojiSec()
        "ui_charge" -> chargeCfgSec(host)
        "ext_auto" ->
            extAutoSec(
                onNewTask = { host.taskDraft = true },
                onNewFlow = { host.flowDraft = true },
                onNewTrigger = { host.triggerDraft = true },
            )
        "ext_agent" ->
            extAgentSec(
                onEdit = { host.draft = it },
                onEditPersona = { host.personaDraft = it },
                onEditPack = { host.packDraft = it },
            )
        "ext_link" ->
            extLinkSec(
                onOpenA2a = { host.a2aDraft = true },
                onEditMcp = { host.mcpDraft = it },
            )
        "ext_tool" -> extToolSec()
        "ext_ws" -> extWsSec()
        "ext_linux" -> extLinuxSec()
        "ext_dsh" -> extDshSec(host.onOpenDsh)
        "ext_dsh_plug" -> extDshSec(host.onOpenDsh)
        "ext_hub" ->
            item {
                SectionTitle(stringResource(R.string.se_hub), stringResource(R.string.se_hub_sub), icon = seSecIconOn(Cfg.seNewPrefix, R.string.se_hub))
                SeLinkCard(seChildren("ext_hub")) {
                    GlassPerf.switched()
                    SeNav.push(it)
                }
            }
        "ext_mi" -> miHubSec()
        "ext_mi_login" -> miLoginSec()
        "ext_mi_dev" -> miDevSec()
        "ext_mi_ch" -> miChSec()
        "ext_music" -> musicSec()
        "ext_lan" -> lanSec()
        "ext_box" -> extPlanSec(R.string.se_hub_box, R.string.se_pg_box_sub, EX_BOX_PLAN)
        "ext_log" -> logSec()
        "ext_toolset" -> toolsetSec()
        "ext_tooltest" -> toolTestSec()
        "ext_qqbot" -> qqHubSec()
        "ext_qqbot_conf" -> qqConfSec()
        "ext_modeling" -> modelingHubSec()
        "ext_modeling_conf" -> modelingConfSec()
        "ext_glb_conf" -> glbConfSec()
        "ext_rev" -> revHubSec()
        "ext_rev_conf" -> revConfSec()
        "stat" -> statTab(host.statUi)
        "about" ->
            aboutTab(
                host.onOpenFeedback,
                { host.rewardOpen = true },
                { SeNav.push(sePage("about_upd")!!) },
                { SeNav.push(sePage("about_reset")!!) },
            )
        "about_upd" -> aboutUpdSec()
        "about_reset" -> cfgResetSec()
        else -> seCatHome(SettingsTabs[tab].labelRes, "", pages, openSub)
    }
}