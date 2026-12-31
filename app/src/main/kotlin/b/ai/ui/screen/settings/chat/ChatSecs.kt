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

package b.ai.ui.screen.settings.chat

import android.Manifest
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.App
import b.ai.R
import b.ai.agent.run.Agent
import b.ai.agent.run.aux.ask.StartPick
import b.ai.core.cfg.app.Cfg
import b.ai.core.cfg.env.Env
import b.ai.core.data.db.Repo
import b.ai.core.data.profile.Profiles
import b.ai.core.model.chat.opt.PrivAccessChoices
import b.ai.core.model.chat.opt.PrivMode
import b.ai.core.place.geo.PlaceIp
import b.ai.core.task.hook.Noti
import b.ai.ui.dialog.perm.PermAsk
import b.ai.ui.glass.fx.liquidBg
import b.ai.ui.screen.settings.about.*
import b.ai.ui.screen.settings.about.cfg.*
import b.ai.ui.screen.settings.about.upd.*
import b.ai.ui.screen.settings.agent.*
import b.ai.ui.screen.settings.agent.dev.*
import b.ai.ui.screen.settings.agent.dsh.*
import b.ai.ui.screen.settings.agent.sec.*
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
import b.ai.ui.theme.SurfaceWhite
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
import b.ai.ui.widget.base.tap
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val SUM_VARS =
    listOf(
        "{level}" to App.self.getString(R.string.cs2_sum_name_key),
        "{words}" to App.self.getString(R.string.cs2_sum_words_key),
        "{limit}" to App.self.getString(R.string.cs2_sum_words_whole_key),
        "{keep}" to App.self.getString(R.string.cs2_sum_keep_key),
        "{budget}" to App.self.getString(R.string.cs2_sum_ctx_key),
    )

@Composable
private fun ctxModeLabel(mode: Int): String =
    stringResource(
        when (mode) {
            Cfg.CTX_MODE_USAGE -> R.string.se_cmp_usage
            Cfg.CTX_MODE_COUNT -> R.string.se_cmp_count
            else -> R.string.se_cmp_both
        },
    )

// Shared with the model config page now that the window belongs to the model category
internal val CTX_WIN_CHOICES = listOf(32_000, 64_000, 128_000, 256_000, 512_000, 1_000_000)

// 200k is the default of the max window, so it has to be selectable
internal val CTX_MAX_CHOICES = listOf(64_000, 128_000, 200_000, 256_000, 512_000, 1_000_000)

internal fun LazyListScope.chatCtxSec(stats: Pair<Int, Int>) {
    item {
        SectionTitle(stringResource(R.string.se_090), stringResource(R.string.se_091), icon = seSecIconOn(Cfg.seNewPrefix, R.string.se_090))
        SeCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.se_092), fontSize = 14.sp, color = TextPrimary)
                    Text(
                        stringResource(R.string.se2_cur_msgs, stats.first, stats.second),
                        fontSize = 11.sp,
                        color = TextSecondary,
                    )
                }
                SeSwitch(
                    checked = Cfg.ctxAuto,
                    onCheckedChange = { Cfg.ctxAuto = it },
                    colors = SeSwitchDefaults.colors(checkedTrackColor = AccentBlue),
                )
            }
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.se_ctx_bg), fontSize = 14.sp, color = TextPrimary)
                    Text(
                        stringResource(R.string.se_ctx_bg_note),
                        fontSize = 11.sp,
                        color = TextSecondary,
                    )
                }
                SeSwitch(
                    checked = Cfg.ctxBg,
                    onCheckedChange = { Cfg.ctxBg = it },
                    enabled = Cfg.ctxAuto,
                    colors = SeSwitchDefaults.colors(checkedTrackColor = AccentBlue),
                )
            }
            Spacer(Modifier.height(10.dp))
            GlassSlider(
                stringResource(R.string.se2_pct, Cfg.ctxPct),
                stringResource(R.string.se2_ktok, Cfg.ctxTokenBudget / 1000),
                Cfg.ctxPct.toFloat(),
                10f..99f,
                1f,
                enabled = Cfg.ctxMode != Cfg.CTX_MODE_COUNT,
            ) {
                Cfg.ctxPct = it.toInt()
            }
            Text(
                stringResource(R.string.se_097),
                fontSize = 10.sp,
                color = TextSecondary,
            )
            Spacer(Modifier.height(8.dp))
            SelectField(
                stringResource(R.string.se_cmp_mode),
                ctxModeLabel(Cfg.ctxMode),
                listOf(Cfg.CTX_MODE_BOTH, Cfg.CTX_MODE_USAGE, Cfg.CTX_MODE_COUNT),
                optionLabel = { ctxModeLabel(it) },
                isSelected = { Cfg.ctxMode == it },
                onSelect = { Cfg.ctxMode = it },
            )
            Text(
                stringResource(R.string.se_cmp_mode_note),
                fontSize = 10.sp,
                color = TextSecondary,
            )
            Spacer(Modifier.height(8.dp))
            SelectField(
                stringResource(R.string.se_098),
                stringResource(R.string.se2_n_items, Cfg.ctxKeep),
                listOf(4, 8, 16),
                optionLabel = { stringResource(R.string.se2_n_items, it) },
                isSelected = { Cfg.ctxKeep == it },
                onSelect = { Cfg.ctxKeep = it },
            )
            Spacer(Modifier.height(8.dp))
            GlassSlider(
                stringResource(R.string.se_cmp_cnt_label),
                if (Cfg.ctxCountUnlimited) stringResource(R.string.se_cmp_nolimit)
                else stringResource(R.string.se2_n_items, Cfg.ctxMsgCount),
                Cfg.ctxMsgCount.toFloat(),
                Cfg.CTX_COUNT_MIN.toFloat()..Cfg.CTX_COUNT_MAX.toFloat(),
                10f,
                enabled = Cfg.ctxMode != Cfg.CTX_MODE_USAGE,
            ) {
                Cfg.ctxMsgCount = it.roundToInt()
            }
            Text(
                stringResource(R.string.se_cmp_cnt_note),
                fontSize = 10.sp,
                color = TextSecondary,
            )
            Spacer(Modifier.height(8.dp))
            SelectField(
                stringResource(R.string.ctx_resend_t),
                stringResource(
                    if (Cfg.ctxResendLive) R.string.ctx_resend_live
                    else R.string.ctx_resend_inherit,
                ),
                listOf(false, true),
                optionLabel = {
                    stringResource(
                        if (it) R.string.ctx_resend_live else R.string.ctx_resend_inherit,
                    )
                },
                isSelected = { Cfg.ctxResendLive == it },
                onSelect = { Cfg.ctxResendLive = it },
            )
            Text(
                stringResource(R.string.ctx_resend_note),
                fontSize = 10.sp,
                color = TextSecondary,
            )
            Spacer(Modifier.height(8.dp))
            SelectField(
                stringResource(R.string.tx_ecc33185),
                b.ai.core.model.chat.aux.Sum.levelName(Cfg.summaryLevel),
                listOf(0, 1, 2),
                optionLabel = { b.ai.core.model.chat.aux.Sum.levelName(it) },
                isSelected = { Cfg.summaryLevel == it },
                onSelect = { Cfg.summaryLevel = it },
            )
            Spacer(Modifier.height(8.dp))
            // Both dropdowns name the model, an empty config reads the placeholder not the vendor
            val sumProfiles = Profiles.list
            val sumNoModel = App.self.getString(R.string.ms_no_model)
            val sumCur = sumProfiles.firstOrNull { it.id == Cfg.summaryProfileId }
            SelectField(
                stringResource(R.string.tx_637321f6),
                sumCur?.let { profileCapsule(it, sumNoModel) }
                    ?: App.self.getString(R.string.tx_929ea71b),
                listOf("") + sumProfiles.map { it.id },
                optionLabel = { id ->
                    sumProfiles.firstOrNull { it.id == id }?.let { profileCapsule(it, sumNoModel) }
                        ?: App.self.getString(R.string.tx_929ea71b)
                },
                isSelected = { it == Cfg.summaryProfileId },
                onSelect = { Cfg.summaryProfileId = it },
            )
            Spacer(Modifier.height(8.dp))
            val titleCur = sumProfiles.firstOrNull { it.id == Cfg.titleProfileId }
            SelectField(
                stringResource(R.string.tx_3c70a377),
                titleCur?.let { profileCapsule(it, sumNoModel) }
                    ?: App.self.getString(R.string.tx_929ea71b),
                listOf("") + sumProfiles.map { it.id },
                optionLabel = { id ->
                    sumProfiles.firstOrNull { it.id == id }?.let { profileCapsule(it, sumNoModel) }
                        ?: App.self.getString(R.string.tx_929ea71b)
                },
                isSelected = { it == Cfg.titleProfileId },
                onSelect = { Cfg.titleProfileId = it },
            )
            Spacer(Modifier.height(10.dp))
            Field(
                label = stringResource(R.string.se_sum_prompt),
                value = Cfg.summaryPrompt,
                onValueChange = { Cfg.summaryPrompt = it },
                placeholder = App.self.getString(R.string.cs2_sum_extra_ph),
                singleLine = false,
                minLines = 3,
            )
            Spacer(Modifier.height(6.dp))
            Spacer(Modifier.height(12.dp))
            Text(App.self.getString(R.string.cs2_sum_vars), fontSize = 11.sp, color = TextSecondary)
            Spacer(Modifier.height(4.dp))
            Column(Modifier.fillMaxWidth()) {
                SUM_VARS.forEach { (v, desc) ->
                    Row(
                        Modifier.fillMaxWidth()
                            .tap {
                                val cur = Cfg.summaryPrompt
                                Cfg.summaryPrompt =
                                    when {
                                        cur.isBlank() -> v
                                        cur.last().isWhitespace() -> cur + v
                                        else -> cur + " " + v
                                    }
                            }
                            .padding(vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            v,
                            fontSize = 11.sp,
                            color = AccentBlue,
                            modifier =
                                Modifier.liquidBg(
                                        RoundedCornerShape(8.dp),
                                        tint = AccentBlueSoft,
                                        gate = 0.dp,
                                    )
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            desc,
                            fontSize = 10.sp,
                            color = TextSecondary,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

private const val MEM_MAX = 100f

// The ip route and the two device location switches stay exclusive, the helper routes every write through one place
private fun applyIpMode(on: Boolean) {
    val next = PlaceIp.afterIpSwitch(on, Cfg.injectPrecise, Cfg.placeGeo)
    Cfg.placeIp = next.ip
    Cfg.injectPrecise = next.precise
    Cfg.placeGeo = next.geo
}

// Any device location switch turned on drops the ip route, omitted arguments keep their current value
private fun applyDeviceMode(precise: Boolean = Cfg.injectPrecise, geo: Boolean = Cfg.placeGeo) {
    val next = PlaceIp.afterDeviceSwitch(precise, geo)
    Cfg.placeIp = next.ip
    Cfg.injectPrecise = next.precise
    Cfg.placeGeo = next.geo
}

@Composable
internal fun InjectBlock() {
    Spacer(Modifier.height(14.dp))
    SectionTitle(stringResource(R.string.se_017), stringResource(R.string.se_104), icon = seSecIconOn(Cfg.seNewPrefix, R.string.se_017))
    SeCard {
        val ctx = LocalContext.current
        val locPerm =
            rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
                Cfg.injectPlace = it
            }
        val finePerm =
            rememberLauncherForActivityResult(
                ActivityResultContracts.RequestMultiplePermissions(),
            ) { m ->
                applyDeviceMode(precise = m[Manifest.permission.ACCESS_FINE_LOCATION] == true)
            }
        val ipPerm =
            rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
                applyIpMode(ok)
            }
        CapSwitch(
            stringResource(R.string.cs2_inj_time),
            App.self.getString(R.string.cs2_inj_time_sub),
            Cfg.injectTime,
        ) {
            Cfg.injectTime = it
        }
        Spacer(Modifier.height(6.dp))
        CapSwitch(
            stringResource(R.string.cs2_inj_batt),
            App.self.getString(R.string.cs2_inj_batt_sub),
            Cfg.injectBattery,
        ) {
            Cfg.injectBattery = it
        }
        Spacer(Modifier.height(6.dp))
        CapSwitch(
            stringResource(R.string.cs2_inj_place),
            App.self.getString(R.string.cs2_inj_place_sub),
            Cfg.injectPlace,
        ) { on ->
            if (on && !Env.hasPlacePerm(ctx)) {
                locPerm.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
            } else {
                Cfg.injectPlace = on
            }
        }
        FollowBlock(Cfg.injectPlace) {
            Spacer(Modifier.height(6.dp))
            CapSwitch(
                stringResource(R.string.se_372),
                stringResource(R.string.se_373),
                Cfg.placeIp,
            ) { on ->
                if (on && !Env.hasPlacePerm(ctx)) {
                    ipPerm.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                } else {
                    applyIpMode(on)
                }
            }
            Spacer(Modifier.height(6.dp))
            CapSwitch(
                stringResource(R.string.se_366),
                when {
                    !Cfg.injectPrecise -> stringResource(R.string.se_368)
                    Env.hasFinePerm(ctx) -> stringResource(R.string.se_367)
                    else -> stringResource(R.string.se_114)
                },
                Cfg.injectPrecise,
                enabled = !Cfg.placeIp,
            ) { on ->
                if (on && !Env.hasFinePerm(ctx)) {
                    finePerm.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION,
                        ),
                    )
                } else {
                    applyDeviceMode(precise = on)
                }
            }
            Spacer(Modifier.height(6.dp))
            CapSwitch(
                stringResource(R.string.se_369),
                if (Cfg.placeGeo) stringResource(R.string.se_370)
                else stringResource(R.string.se_371),
                Cfg.placeGeo,
                enabled = !Cfg.placeIp,
            ) {
                applyDeviceMode(geo = it)
            }
        }
        Spacer(Modifier.height(6.dp))
        CapSwitch(
            stringResource(R.string.tk_notice),
            App.self.getString(R.string.cs2_inj_noti_sub),
            Cfg.injectNoti,
        ) { on ->
            if (on && !b.ai.core.task.hook.Noti.allow(ctx)) {
                Cfg.injectNoti = true
                PermAsk.kind.value = "noti"
            } else {
                Cfg.injectNoti = on
            }
        }
        FollowBlock(Cfg.injectNoti) {
            Spacer(Modifier.height(6.dp))
            NotiLimitRow()
        }
        Spacer(Modifier.height(6.dp))
        CapSwitch(
            stringResource(R.string.se_116),
            App.self.getString(R.string.cs2_inj_usage_sub),
            Cfg.injectUsage,
        ) { on ->
            if (on && !b.ai.core.data.usage.Usage.allow(ctx)) {
                Cfg.injectUsage = true
                PermAsk.kind.value = "usage"
            } else {
                Cfg.injectUsage = on
            }
        }
        Spacer(Modifier.height(6.dp))
        CapSwitch(
            stringResource(R.string.tx_1aed6ccf),
            App.self.getString(R.string.cs2_inj_dev_sub),
            Cfg.injectDevice,
        ) {
            Cfg.injectDevice = it
        }
        Spacer(Modifier.height(6.dp))
        CapSwitch(
            stringResource(R.string.tx_44e4d7a3),
            App.self.getString(R.string.cs2_inj_mem_sub),
            Cfg.injectMem,
        ) {
            Cfg.injectMem = it
        }
        FollowBlock(Cfg.injectMem) {
            Spacer(Modifier.height(8.dp))
            GlassSlider(
                stringResource(R.string.cs2_inj_mem_n),
                if (Cfg.injectMemCount <= 0) stringResource(R.string.se_tool_to_off)
                else stringResource(R.string.se2_n_items, Cfg.injectMemCount),
                if (Cfg.injectMemCount <= 0) MEM_MAX
                else Cfg.injectMemCount.toFloat().coerceAtMost(MEM_MAX),
                1f..MEM_MAX,
                1f,
            ) { v ->
                val n = v.toInt()
                Cfg.injectMemCount = if (n >= MEM_MAX.toInt()) 0 else n
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            injectSummary(ctx),
            fontSize = 10.sp,
            color = TextSecondary,
        )
    }
}

private fun injectSummary(ctx: android.content.Context): String {
    val on = ArrayList<String>(7)
    if (Cfg.injectTime) on.add(App.self.getString(R.string.cs2_inj_time))
    if (Cfg.injectBattery) on.add(App.self.getString(R.string.cs2_inj_batt))
    if (Cfg.injectPlace) on.add(App.self.getString(R.string.cs2_inj_place))
    if (Cfg.injectNoti) on.add(App.self.getString(R.string.tk_notice))
    if (Cfg.injectUsage) on.add(App.self.getString(R.string.se_116))
    if (Cfg.injectDevice) on.add(App.self.getString(R.string.tx_1aed6ccf))
    if (Cfg.injectMem) on.add(App.self.getString(R.string.tx_44e4d7a3))
    if (on.isEmpty()) return App.self.getString(R.string.cs2_inj_none)
    val mem =
        if (!Cfg.injectMem) ""
        else if (Cfg.injectMemCount <= 0) App.self.getString(R.string.cs2_inj_mem_free)
        else App.self.getString(R.string.cs2_inj_mem_n_v, Cfg.injectMemCount)
    return App.self.getString(R.string.cs2_inj_done) +
        on.joinToString(App.self.getString(R.string.cs2_list_sep)) +
        mem
}

@Composable
private fun startModeLabel(mode: Int): String =
    stringResource(
        when (mode) {
            StartPick.LATEST -> R.string.se_sess_start_latest
            StartPick.NEW -> R.string.se_sess_start_new
            else -> R.string.se_sess_start_remember
        },
    )

internal fun LazyListScope.chatSessionSec(
    stats: Pair<Int, Int>,
    onOpenImport: () -> Unit,
    onOpenGrok: () -> Unit,
    onOpenShare: () -> Unit,
) {
    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.se_021), stringResource(R.string.se_129), icon = seSecIconOn(Cfg.seNewPrefix, R.string.se_021))
        SeCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        Agent.sessionTitle.ifBlank { stringResource(R.string.ag_new_session) },
                        fontSize = 13.sp,
                        color = TextPrimary,
                        maxLines = 1,
                    )
                    Text(
                        stringResource(
                            R.string.se2_rec,
                            stats.first,
                            stats.second,
                            Agent.sessions.size,
                        ),
                        fontSize = 11.sp,
                        color = TextSecondary,
                    )
                }
                GhostButton(stringResource(R.string.se_131), modifier = Modifier.height(38.dp)) {
                    Agent.newSession()
                }
            }
            Spacer(Modifier.height(6.dp))
            SelectField(
                label = stringResource(R.string.se_sess_start),
                value = startModeLabel(Cfg.sessionStartMode),
                options = StartPick.ALL,
                desc = stringResource(R.string.se_sess_start_note),
                optionLabel = { startModeLabel(it) },
                isSelected = { Cfg.sessionStartMode == it },
                onSelect = { Cfg.sessionStartMode = it },
            )
        }
    }

    sessionListSec()

    dsImportEntry(onOpenImport)
    grokImportEntry(onOpenGrok)
    shareImportEntry(onOpenShare)

    chatArchSec()

    // The privacy settings are flattened right into the session page, no sub page is needed
    chatPrivSec()

    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.se_023), stringResource(R.string.se_132), icon = seSecIconOn(Cfg.seNewPrefix, R.string.se_023))
        WsSection()
    }
}

internal fun LazyListScope.chatPrivSec() {
    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(
            App.self.getString(R.string.priv_sec_title),
            App.self.getString(R.string.priv_sec_sub),
            icon = seSecIconOn(Cfg.seNewPrefix, R.string.priv_sec_title),
        )
        SeCard {
            SelectField(
                label = stringResource(R.string.priv_pick_title),
                value = stringResource(privModeLabel(Cfg.privMode)),
                options = PrivMode.picks,
                desc = stringResource(R.string.priv_save_desc),
                optionLabel = { stringResource(it.labelRes) },
                isSelected = { it.id == Cfg.privMode.ifEmpty { PrivMode.TEMP.id } },
                onSelect = { Cfg.privMode = it.id },
            )
            Spacer(Modifier.height(8.dp))
            SelectField(
                label = stringResource(R.string.priv_access_title),
                value = privAccessText(Cfg.privAccess),
                options = PrivAccessChoices,
                desc = stringResource(R.string.priv_vault_note),
                optionLabel = { privAccessText(it) },
                isSelected = { Cfg.privAccess == it },
                onSelect = { Cfg.privAccess = it },
            )
        }
    }

    item {
        Spacer(Modifier.height(10.dp))
        SeCard {
            Text(
                stringResource(R.string.priv_temp_note),
                fontSize = 12.sp,
                color = TextSecondary,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                stringResource(R.string.priv_mem_note),
                fontSize = 12.sp,
                color = TextSecondary,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                stringResource(R.string.priv_vault_note),
                fontSize = 12.sp,
                color = TextSecondary,
            )
        }
    }
}

/** Label of the default privacy mode stored in the preference, empty means temporary */
private fun privModeLabel(id: String): Int =
    PrivMode.of(id.ifEmpty { PrivMode.TEMP.id }).labelRes

/** Access timing text: 0 asks again after leaving the app, any other value is hours of grace */
@Composable
private fun privAccessText(v: Int): String =
    if (v <= 0) stringResource(R.string.lock_policy_exit)
    else stringResource(R.string.lock_policy_hours, v)

internal fun LazyListScope.chatStarSec(onOpenChat: (String, Long) -> Unit) {
    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(
            App.self.getString(R.string.star_title),
            App.self.getString(R.string.cs2_star_sub),
            icon = seSecIconOn(Cfg.seNewPrefix, R.string.star_title),
        )
        SeCard {
            // Starred rows come from the database, load them off the main thread
            var hits by remember { mutableStateOf(emptyList<b.ai.core.model.chat.StarHit>()) }
            LaunchedEffect(Unit) {
                hits = withContext(Dispatchers.IO) { Repo.starred() }
            }
            if (hits.isEmpty()) {
                Text(
                    App.self.getString(R.string.cs2_star_empty2),
                    fontSize = 12.sp,
                    color = TextSecondary,
                )
            }
            val groups =
                hits
                    .groupBy { it.sessionId }
                    .entries
                    .sortedByDescending { e -> e.value.maxOf { it.at } }
            groups.forEachIndexed { i, e ->
                if (i > 0) {
                    Spacer(Modifier.height(8.dp))
                }
                val sid = e.key
                val list = e.value
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            list.firstOrNull()?.title?.ifBlank {
                                App.self.getString(R.string.star_untitled)
                            } ?: App.self.getString(R.string.star_untitled),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary,
                            maxLines = 1,
                        )
                        Text(
                            App.self.getString(R.string.cs2_star_count, list.size) +
                                list.first().msg.content.replace("\n", " ").take(40),
                            fontSize = 10.sp,
                            color = TextSecondary,
                            maxLines = 1,
                        )
                    }
                    GhostButton(
                        App.self.getString(R.string.fb_att_open),
                        modifier = Modifier.height(34.dp),
                    ) {
                        val mid = list.maxByOrNull { it.at }?.msg?.id ?: 0L
                        onOpenChat(sid, mid)
                        Agent.refreshSessions()
                    }
                }
            }
        }
    }
}

@Composable
private fun splitLabel(mode: Int): String =
    stringResource(
        when (mode) {
            0 -> R.string.se_wsplit_off
            1 -> R.string.se_wsplit_legacy
            2 -> R.string.se_wsplit_real
            else -> R.string.se_wsplit_safe
        },
    )

internal fun LazyListScope.chatInOutSec() {
    item { InjectBlock() }

    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(
            App.self.getString(R.string.cs2_sec_input),
            stringResource(R.string.tx_b472edb3),
            icon = seSecIconOn(Cfg.seNewPrefix, R.string.cs2_sec_input),
        )
        SeCard {
            GlassSlider(
                stringResource(R.string.ui_input_lines),
                stringResource(R.string.ui_input_lines_v, Cfg.inputLines),
                Cfg.inputLines.toFloat(),
                1f..12f,
                step = 1f,
            ) {
                Cfg.inputLines = it.toInt()
            }
            Spacer(Modifier.height(8.dp))
            GlassSlider(
                stringResource(R.string.ui_input_max_h),
                "${Cfg.inputMaxH} dp",
                Cfg.inputMaxH.toFloat(),
                200f..800f,
                step = 20f,
            ) {
                Cfg.inputMaxH = it.toInt()
            }
            Spacer(Modifier.height(6.dp))
            Text(stringResource(R.string.ui_input_note), fontSize = 10.sp, color = TextSecondary)
            Spacer(Modifier.height(10.dp))
            CapSwitch(
                stringResource(R.string.tx_4f3d139b),
                if (Cfg.draftKeepImg) stringResource(R.string.tx_a114c7a8)
                else stringResource(R.string.tx_79a86fd2),
                Cfg.draftKeepImg,
            ) {
                Cfg.draftKeepImg = it
            }
            Spacer(Modifier.height(8.dp))
            CapSwitch(
                stringResource(R.string.cs_draft_keep_edit),
                if (Cfg.draftKeepEdit) stringResource(R.string.cs_draft_keep_edit_on)
                else stringResource(R.string.cs_draft_keep_edit_off),
                Cfg.draftKeepEdit,
            ) {
                Cfg.draftKeepEdit = it
            }
            Spacer(Modifier.height(8.dp))
            CapSwitch(
                stringResource(R.string.cs_ask_draft),
                if (Cfg.askDraft) stringResource(R.string.cs_ask_draft_on)
                else stringResource(R.string.cs_ask_draft_off),
                Cfg.askDraft,
            ) {
                Cfg.askDraft = it
            }
            FollowBlock(Cfg.askDraft) {
                Spacer(Modifier.height(8.dp))
                CapSwitch(
                    stringResource(R.string.cs_ask_resume),
                    if (Cfg.askResume) stringResource(R.string.cs_ask_resume_on)
                    else stringResource(R.string.cs_ask_resume_off),
                    Cfg.askResume,
                ) {
                    Cfg.askResume = it
                }
            }
            FollowBlock(Cfg.draftKeepImg) {
                Spacer(Modifier.height(8.dp))
                SelectField(
                    stringResource(R.string.tx_090286ed),
                    if (Cfg.draftDays <= 0) stringResource(R.string.tx_5756d0e9)
                    else stringResource(R.string.tx_5cd47992, Cfg.draftDays),
                    listOf(0, 1, 3, 7, 30),
                    optionLabel = {
                        if (it <= 0) stringResource(R.string.tx_5756d0e9)
                        else stringResource(R.string.tx_52273aab, it)
                    },
                    isSelected = { Cfg.draftDays == it },
                    onSelect = { Cfg.draftDays = it },
                )
                Text(
                    stringResource(R.string.tx_0dd7ef22),
                    fontSize = 10.sp,
                    color = TextSecondary,
                )
            }
        }
    }

    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(
            App.self.getString(R.string.cs2_sec_output),
            stringResource(R.string.tx_1e4ab751),
            icon = seSecIconOn(Cfg.seNewPrefix, R.string.cs2_sec_output),
        )
        SeCard {
            MetaFold()
            Spacer(Modifier.height(8.dp))
            CapSwitch(
                stringResource(R.string.se_175),
                stringResource(R.string.se_176),
                Cfg.waifuMode,
            ) {
                Cfg.waifuMode = it
            }
            FollowBlock(Cfg.waifuMode) {
                Spacer(Modifier.height(8.dp))
                CapSwitch(
                    stringResource(R.string.se_wbounce_t),
                    stringResource(R.string.se_wbounce_d),
                    Cfg.waifuBounce,
                ) {
                    Cfg.waifuBounce = it
                }
                Spacer(Modifier.height(8.dp))

                SelectField(
                    label = stringResource(R.string.se_wsplit_t),
                    value = splitLabel(Cfg.waifuSplit),
                    options = listOf(0, 1, 2, 3),
                    optionLabel = { splitLabel(it) },
                    isSelected = { Cfg.waifuSplit == it },
                    onSelect = { Cfg.waifuSplit = it },
                )
                Text(
                    stringResource(R.string.se_wsplit_d),
                    fontSize = 10.sp,
                    color = TextSecondary,
                )
                Spacer(Modifier.height(8.dp))
                GlassSlider(
                    stringResource(R.string.se_wtype_t),
                    stringResource(R.string.se_wtype_v, Cfg.waifuTypeMs),
                    Cfg.waifuTypeMs.toFloat(),
                    20f..150f,
                    step = 5f,
                ) {
                    Cfg.waifuTypeMs = it.toInt()
                }
                Spacer(Modifier.height(8.dp))
                CapSwitch(
                    stringResource(R.string.se_wtyping_t),
                    stringResource(R.string.se_wtyping_d),
                    Cfg.waifuTyping,
                ) {
                    Cfg.waifuTyping = it
                }
            }
            Spacer(Modifier.height(8.dp))

            CapSwitch(
                stringResource(R.string.se_sg_on_t),
                stringResource(R.string.se_sg_on_d),
                Cfg.suggestOn,
            ) {
                Cfg.suggestOn = it
            }
            FollowBlock(Cfg.suggestOn) {
                Spacer(Modifier.height(8.dp))
                CapSwitch(
                    stringResource(R.string.se_sg_send_t),
                    stringResource(R.string.se_sg_send_d),
                    Cfg.suggestSend,
                ) {
                    Cfg.suggestSend = it
                }
            }
            Spacer(Modifier.height(8.dp))
            CapSwitch(
                stringResource(R.string.se_ns_t),
                if (Cfg.noStream) stringResource(R.string.se_ns_on)
                else stringResource(R.string.se_ns_off),
                Cfg.noStream,
            ) {
                Cfg.noStream = it
            }
            Spacer(Modifier.height(14.dp))
            Field(
                label = stringResource(R.string.tx_c083b46f),
                value = Cfg.replyStyle,
                onValueChange = { Cfg.replyStyle = it },
                placeholder = stringResource(R.string.tx_214a7d7d),
                singleLine = false,
                minLines = 3,
            )
            Text(
                stringResource(R.string.tx_5489c494),
                fontSize = 10.sp,
                color = TextSecondary,
            )
        }
    }

    chatRetrySec()
    chatPrefSec()
}

internal fun LazyListScope.chatRetrySec() {
    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.se_pg_retry), stringResource(R.string.se_pg_retry_sub), icon = seSecIconOn(Cfg.seNewPrefix, R.string.se_pg_retry))
        SeCard {
            CapSwitch(
                stringResource(R.string.se_retry_on_t),
                stringResource(R.string.se_retry_on_d),
                Cfg.retryOn,
            ) {
                Cfg.retryOn = it
            }
            FollowBlock(Cfg.retryOn) {
                Spacer(Modifier.height(10.dp))
                Text(
                    stringResource(R.string.se_retry_codes_t),
                    fontSize = 13.5.sp,
                    color = TextPrimary,
                )
                Text(
                    stringResource(R.string.se_retry_codes_d),
                    fontSize = 10.sp,
                    color = TextSecondary,
                )
                Spacer(Modifier.height(8.dp))
                RetryCodeChips()
                Spacer(Modifier.height(14.dp))
                RetryCustomCodes()
                Spacer(Modifier.height(14.dp))
                GlassSlider(
                    stringResource(R.string.se_retry_t),
                    stringResource(R.string.se_retry_v, Cfg.msgRetry),
                    Cfg.msgRetry.toFloat(),
                    1f..10f,
                    step = 1f,
                ) {
                    Cfg.msgRetry = it.toInt()
                }
                Spacer(Modifier.height(10.dp))
                GlassSlider(
                    stringResource(R.string.se_retry_gap_t),
                    stringResource(R.string.se_retry_gap_v, Cfg.retryGap),
                    Cfg.retryGap.toFloat(),
                    1f..15f,
                    step = 1f,
                ) {
                    Cfg.retryGap = it.toInt()
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    stringResource(R.string.se_retry_d),
                    fontSize = 10.sp,
                    color = TextSecondary,
                )
            }
        }
    }
}

@Composable
private fun RetryCodeChips() {
    val haptic = switchHaptic()
    val picked = Cfg.retryCodes
    val all = Cfg.RETRY_ALL.toSet()
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        RetryCodeChip(
            label = stringResource(R.string.se_retry_all),
            on = picked.containsAll(all),
        ) {
            haptic()
            Cfg.retryCodes = if (picked.containsAll(all)) emptySet() else all
        }
        Cfg.RETRY_ALL.forEach { code ->
            RetryCodeChip(
                label =
                    if (code == Cfg.RETRY_NET) stringResource(R.string.se_retry_net)
                    else code.toString(),
                on = code in picked,
            ) {
                haptic()
                Cfg.retryCodes = if (code in picked) picked - code else picked + code
            }
        }
    }
}

@Composable
private fun RetryCustomCodes() {
    val haptic = switchHaptic()
    val custom = Cfg.retryCustom
    var draft by remember { mutableStateOf("") }
    var msg by remember { mutableStateOf("") }
    Text(stringResource(R.string.se_retry_custom_t), fontSize = 13.5.sp, color = TextPrimary)
    Text(stringResource(R.string.se_retry_custom_d), fontSize = 10.sp, color = TextSecondary)
    if (custom.isNotEmpty()) {
        Spacer(Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            custom.sorted().forEach { code ->
                RetryCodeChip(
                    label = "$code ×",
                    on = true,
                ) {
                    haptic()
                    Cfg.removeRetryCustom(code)
                }
            }
        }
    }
    Spacer(Modifier.height(8.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f)) {
            Field(
                label = "",
                value = draft,
                onValueChange = { v ->
                    draft = v.filter { it.isDigit() }.take(3)
                    msg = ""
                },
                placeholder = stringResource(R.string.se_retry_custom_ph),
            )
        }
        Spacer(Modifier.width(8.dp))
        GhostButton(stringResource(R.string.se_retry_custom_add)) {
            val code = draft.trim().toIntOrNull()
            when {
                code == null -> msg = b.ai.App.self.getString(R.string.se_retry_custom_bad)
                Cfg.addRetryCustom(code) -> {
                    haptic()
                    draft = ""
                    msg = ""
                }
                else ->
                    msg =
                        b.ai.App.self.getString(
                            if (code !in Cfg.RETRY_CODE_MIN..Cfg.RETRY_CODE_MAX)
                                R.string.se_retry_custom_bad
                            else R.string.se_retry_custom_full,
                        )
            }
        }
    }
    if (msg.isNotBlank()) {
        Spacer(Modifier.height(6.dp))
        Text(msg, fontSize = 10.5.sp, color = DangerRed)
    }
}

@Composable
private fun RetryCodeChip(label: String, on: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.liquidBg(
                RoundedCornerShape(50),
                tint = if (on) AccentBlueSoft else SurfaceWhite,
                gate = 0.dp,
            )
            .tap { onClick() }
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Text(
            label,
            fontSize = 11.sp,
            color = if (on) AccentBlue else TextSecondary,
        )
    }
}

@Composable
private fun MetaFold() {
    var open by remember { mutableStateOf(false) }
    val top = listOf(Cfg.showUsage, Cfg.showSpeed, Cfg.showMeta)
    Row(
        Modifier.fillMaxWidth().tap { open = !open }.padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.cs2_meta_title), fontSize = 13.5.sp, color = TextPrimary)
            Text(
                stringResource(R.string.cs2_meta_sub),
                fontSize = 10.5.sp,
                color = TextSecondary,
            )
        }
        Spacer(Modifier.width(10.dp))
        Text("${top.count { it }}/${top.size}", fontSize = 12.sp, color = AccentBlue)
    }
    FollowBlock(open) {
        Spacer(Modifier.height(6.dp))
        CapSwitch(
            stringResource(R.string.se_116),
            stringResource(R.string.cs2_meta_usage_sub),
            Cfg.showUsage,
        ) {
            Cfg.showUsage = it
        }
        Spacer(Modifier.height(6.dp))
        CapSwitch(
            stringResource(R.string.cs2_meta_speed),
            stringResource(R.string.cs2_meta_speed_sub),
            Cfg.showSpeed,
        ) {
            Cfg.showSpeed = it
        }
        Spacer(Modifier.height(6.dp))
        CapSwitch(
            stringResource(R.string.se_119),
            stringResource(R.string.cs2_meta_req_sub),
            Cfg.showMeta,
        ) {
            Cfg.showMeta = it
        }
        FollowBlock(Cfg.showMeta) {
            Spacer(Modifier.height(6.dp))
            CapSwitch(
                stringResource(R.string.cs2_meta_latency),
                stringResource(R.string.cs2_meta_latency_sub),
                Cfg.showLatency,
            ) {
                Cfg.showLatency = it
            }
            Spacer(Modifier.height(6.dp))
            CapSwitch(
                stringResource(R.string.cs2_meta_first),
                stringResource(R.string.cs2_meta_first_sub),
                Cfg.showFirst,
            ) {
                Cfg.showFirst = it
            }
            Spacer(Modifier.height(6.dp))
            CapSwitch(
                stringResource(R.string.cs2_meta_time),
                stringResource(R.string.cs2_meta_time_sub),
                Cfg.showTime,
            ) {
                Cfg.showTime = it
            }
            Spacer(Modifier.height(6.dp))
            CapSwitch(
                stringResource(R.string.ms_provider),
                stringResource(R.string.cs2_meta_prov_sub),
                Cfg.showProvider,
            ) {
                Cfg.showProvider = it
            }
            Spacer(Modifier.height(6.dp))
            CapSwitch(
                stringResource(R.string.se_001),
                stringResource(R.string.cs2_meta_model_sub),
                Cfg.showModel,
            ) {
                Cfg.showModel = it
            }
        }
    }
}

private val OPT_LANGS
    get() =
        listOf(
            "auto",
            App.self.getString(R.string.new_ui_speech_language_chinese),
            App.self.getString(R.string.cs2_lang_en),
            App.self.getString(R.string.cs2_lang_ja),
            App.self.getString(R.string.cs2_lang_ko),
            App.self.getString(R.string.cs2_lang_fr),
            App.self.getString(R.string.cs2_lang_de),
            App.self.getString(R.string.cs2_lang_ru),
            App.self.getString(R.string.cs2_lang_es),
            App.self.getString(R.string.cs2_lang_pt),
        )

private fun floatLangLabel(v: String): String =
    if (v.isBlank() || v == "auto") App.self.getString(R.string.se_mm_proto_auto) else v

private val OPT_LEVELS = listOf("auto", "brief", "full", "detail")

private val OPT_TONES = listOf("auto", "strict", "code", "draw", "science")

private fun levelLabel(key: String): String =
    when (key) {
        "brief" -> App.self.getString(R.string.cs2_lv_min)
        "full" -> App.self.getString(R.string.cs2_lv_full)
        "detail" -> App.self.getString(R.string.cs2_lv_detail)
        else -> App.self.getString(R.string.se_mm_proto_auto)
    }

private fun toneLabel(key: String): String =
    when (key) {
        "strict" -> App.self.getString(R.string.cs2_sty_rigor)
        "code" -> App.self.getString(R.string.mode_code)
        "draw" -> App.self.getString(R.string.cs2_sty_draw)
        "science" -> App.self.getString(R.string.cs2_sty_sci)
        else -> App.self.getString(R.string.se_mm_proto_auto)
    }

internal fun LazyListScope.chatPromptSec() {
    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.tx_a2d86e87), stringResource(R.string.tx_0e48617f), icon = seSecIconOn(Cfg.seNewPrefix, R.string.tx_a2d86e87))
        SeCard {
            CapSwitch(
                App.self.getString(R.string.se_pg_prompt),
                if (Cfg.promptOptOn) App.self.getString(R.string.cs2_po_on_sub)
                else App.self.getString(R.string.cs2_po_off_sub),
                Cfg.promptOptOn,
            ) {
                Cfg.promptOptOn = it
            }
            FollowBlock(Cfg.promptOptOn) {
                val profiles = Profiles.list
                val cur = profiles.firstOrNull { it.id == Cfg.promptOptProfileId }
                // The option text names the model, so a config without a model never reads as its
                // vendor name and falls back to the placeholder instead
                val noModelOpt = App.self.getString(R.string.ms_no_model)
                SelectField(
                    stringResource(R.string.tx_c7049188),
                    cur?.let { profileCapsule(it, noModelOpt) }
                        ?: App.self.getString(R.string.tx_929ea71b),
                    listOf("") + profiles.map { it.id },
                    optionLabel = { id ->
                        profiles.firstOrNull { it.id == id }?.let { profileCapsule(it, noModelOpt) }
                            ?: App.self.getString(R.string.tx_929ea71b)
                    },
                    isSelected = { it == Cfg.promptOptProfileId },
                    onSelect = { Cfg.promptOptProfileId = it },
                )
                Spacer(Modifier.height(8.dp))
                CapSwitch(
                    stringResource(R.string.tx_b886dc73),
                    if (Cfg.promptOptKeep) stringResource(R.string.tx_d28ecec9)
                    else stringResource(R.string.tx_7ec62ce2),
                    Cfg.promptOptKeep,
                ) {
                    Cfg.promptOptKeep = it
                }
                FollowBlock(!Cfg.promptOptKeep) {
                    Spacer(Modifier.height(8.dp))
                    SelectField(
                        App.self.getString(R.string.cs2_po_lang),
                        floatLangLabel(Cfg.promptOptLang),
                        OPT_LANGS,
                        optionLabel = { floatLangLabel(it) },
                        isSelected = { it == Cfg.promptOptLang },
                        onSelect = { Cfg.promptOptLang = it },
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        App.self.getString(R.string.cs2_po_keep_lang_a) +
                            App.self.getString(R.string.cs2_po_keep_lang_b),
                        fontSize = 10.sp,
                        color = TextSecondary,
                    )
                }
                Spacer(Modifier.height(8.dp))
                CapSwitch(
                    App.self.getString(R.string.cs2_po_noask),
                    if (Cfg.promptOptNoAsk) App.self.getString(R.string.cs2_po_noask_sub)
                    else App.self.getString(R.string.cs2_po_ask_on),
                    Cfg.promptOptNoAsk,
                ) {
                    Cfg.promptOptNoAsk = it
                }
                Spacer(Modifier.height(8.dp))
                CapSwitch(
                    App.self.getString(R.string.cs2_po_pref),
                    if (Cfg.promptOptPrefOn) App.self.getString(R.string.cs2_po_pref_on)
                    else App.self.getString(R.string.cs2_po_pref_off),
                    Cfg.promptOptPrefOn,
                ) {
                    Cfg.promptOptPrefOn = it
                }
                FollowBlock(Cfg.promptOptPrefOn) {
                    Spacer(Modifier.height(8.dp))
                    SelectField(
                        App.self.getString(R.string.tx_9c61a929),
                        levelLabel(Cfg.promptOptLevel),
                        OPT_LEVELS,
                        optionLabel = { levelLabel(it) },
                        isSelected = { it == Cfg.promptOptLevel },
                        onSelect = { Cfg.promptOptLevel = it },
                    )
                    Spacer(Modifier.height(8.dp))
                    SelectField(
                        App.self.getString(R.string.cs2_po_style),
                        toneLabel(Cfg.promptOptTone),
                        OPT_TONES,
                        optionLabel = { toneLabel(it) },
                        isSelected = { it == Cfg.promptOptTone },
                        onSelect = { Cfg.promptOptTone = it },
                    )
                }
                Spacer(Modifier.height(8.dp))
                CapSwitch(
                    App.self.getString(R.string.cs2_po_extra),
                    if (Cfg.promptOptExtraOn) App.self.getString(R.string.cs2_po_extra_sub)
                    else App.self.getString(R.string.cs2_po_extra_off),
                    Cfg.promptOptExtraOn,
                ) {
                    Cfg.promptOptExtraOn = it
                }
                FollowBlock(Cfg.promptOptExtraOn) {
                    Field(
                        label = stringResource(R.string.tx_84e40c91),
                        value = Cfg.promptOptStyle,
                        onValueChange = { Cfg.promptOptStyle = it },
                        placeholder = stringResource(R.string.tx_65557288),
                        singleLine = false,
                        minLines = 3,
                    )
                }
            }
        }
    }
}

internal fun LazyListScope.chatPermSec() {
    item { Spacer(Modifier.height(14.dp)) }
    permTab()
}