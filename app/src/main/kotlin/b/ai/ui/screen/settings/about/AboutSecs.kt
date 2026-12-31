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

package b.ai.ui.screen.settings.about

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.R
import b.ai.core.cfg.app.Bai
import b.ai.core.cfg.app.Cfg
import b.ai.core.data.io.backup.Backup
import b.ai.net.api.update.Update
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
import b.ai.ui.screen.settings.perm.*
import b.ai.ui.screen.settings.perm.a11y.*
import b.ai.ui.screen.settings.ui.*
import b.ai.ui.screen.settings.ui.sec.*
import b.ai.ui.screen.settings.ui.AppIcon
import b.ai.ui.screen.user.Rate
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.OkGreen
import b.ai.ui.theme.SurfaceMuted
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.theme.cardFace
import b.ai.ui.widget.base.GhostButton
import b.ai.ui.widget.base.IcCheckRound
import b.ai.ui.widget.base.set.SeCard
import b.ai.ui.widget.base.set.SeSwitch
import b.ai.ui.widget.base.set.SeSwitchDefaults
import b.ai.ui.widget.base.SectionTitle
import b.ai.ui.widget.base.set.seSecIconOn
import b.ai.ui.widget.base.tap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import b.ai.ui.screen.settings.about.cfg.CfgShareImportRow
import b.ai.ui.screen.settings.about.cfg.CfgShareRow
import b.ai.ui.screen.settings.about.cfg.cfgManItem
import b.ai.ui.screen.settings.about.upd.UpdateUi
internal const val GITHUB_URL = "https://github.com/mubai0122/baicodex"


internal fun LazyListScope.aboutTab(
    onOpenFeedback: () -> Unit,
    onOpenReward: () -> Unit,
    onOpenUpdate: () -> Unit,
    onOpenReset: () -> Unit,
) {
    item {
        var latest by remember { mutableStateOf("") }
        var busy by remember { mutableStateOf(false) }
        var isLatest by remember { mutableStateOf(false) }
        val ctx = LocalContext.current
        val scope = rememberCoroutineScope()

        LaunchedEffect(Unit) {
            val info = withContext(Dispatchers.IO) { runCatching { Update.check() }.getOrNull() }
            latest = info?.latestVersion ?: ""
        }

        SectionTitle(stringResource(R.string.se_006), icon = seSecIconOn(Cfg.seNewPrefix, R.string.se_006))
        SeCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppIcon(size = 38.dp)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "Baicodex",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary,
                    )
                    Text(
                        stringResource(R.string.se_241),
                        fontSize = 11.sp,
                        color = TextSecondary,
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.se_242), fontSize = 12.sp, color = TextSecondary)
                Spacer(Modifier.weight(1f))
                Text(
                    "${Update.clientVersion()}",
                    fontSize = 12.sp,
                    color = TextPrimary,
                    modifier =
                        Modifier.tap {
                            if (!Cfg.devShow && Dev.tap()) {
                                Cfg.devShow = true
                                UpdateUi.tip = ctx.getString(R.string.tx_7e382efd)
                            }
                        },
                )
            }
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.se_243), fontSize = 12.sp, color = TextSecondary)
                Spacer(Modifier.weight(1f))
                Text(
                    latest.ifBlank { stringResource(R.string.se_244) },
                    fontSize = 12.sp,
                    color = if (latest.isBlank()) TextSecondary else OkGreen,
                )
            }
            Spacer(Modifier.height(10.dp))
            val doCheck: () -> Unit = {
                if (!busy) {
                    busy = true
                    isLatest = false
                    scope.launch {
                        val r = withContext(Dispatchers.IO) { runCatching { Update.check() } }
                        busy = false
                        r.onSuccess { info ->
                                latest = info.latestVersion
                                when {
                                    !info.updateEnabled ->
                                        UpdateUi.tip =
                                            ctx.getString(R.string.se2_upd_off, info.latestVersion)
                                    info.hasUpdate -> UpdateUi.prompt = info
                                    else -> isLatest = true
                                }
                            }
                            .onFailure {
                                UpdateUi.tip =
                                    ctx.getString(
                                        R.string.se2_upd_fail,
                                        it.message?.take(80).orEmpty(),
                                    )
                            }
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (isLatest) {
                    Row(
                        Modifier.height(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(OkGreen.copy(alpha = 0.12f))
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IcCheckRound(color = OkGreen, side = 16.dp)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            stringResource(R.string.upd_is_latest),
                            fontSize = 12.sp,
                            color = OkGreen,
                        )
                    }
                } else {
                    GhostButton(
                        if (busy) stringResource(R.string.se_245)
                        else stringResource(R.string.se_054),
                        modifier = Modifier.height(42.dp),
                    ) {
                        doCheck()
                    }
                }
                GhostButton(stringResource(R.string.se_250), modifier = Modifier.height(42.dp)) {
                    onOpenUpdate()
                }
            }
        }
    }

    item {
        val ctx = LocalContext.current
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.se_252), icon = seSecIconOn(Cfg.seNewPrefix, R.string.se_252))
        SeCard {
            LinkRow(
                stringResource(R.string.se_253),
                SITE_URL,
                enabled = b.ai.core.cfg.app.Bai.configured,
            ) {
                openUrl(ctx, SITE_URL)
            }
            Spacer(Modifier.height(6.dp))
            LinkRow(
                "GitHub",
                GITHUB_URL.ifBlank { stringResource(R.string.se_254) },
                enabled = GITHUB_URL.isNotBlank(),
            ) {
                openUrl(ctx, GITHUB_URL)
            }
        }
    }

    item {
        Spacer(Modifier.height(14.dp))
        SeCard {
            Row(
                Modifier.fillMaxWidth().tap { onOpenFeedback() },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // The glyph sits on the card face directly, the plate stays transparent
                val plate = FeedbackGlyphPlate
                Box(
                    Modifier.size(plate.size).clip(RoundedCornerShape(plate.radius)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Filled.Email,
                        null,
                        tint = AccentBlue,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.fb_entry),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextPrimary,
                    )
                    Text(
                        stringResource(R.string.fb_entry_d),
                        fontSize = 11.sp,
                        color = TextSecondary,
                    )
                }
                Text("›", fontSize = 18.sp, color = TextSecondary)
            }
        }
    }

    rewardEntry(onOpenReward)

    // Restore defaults sits right below the reward entry, it opens its own second level page
    item {
        Spacer(Modifier.height(14.dp))
        SeCard {
            Row(
                Modifier.fillMaxWidth().tap { onOpenReset() },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Filled.Refresh,
                        null,
                        tint = AccentBlue,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.rs_entry_t),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextPrimary,
                    )
                    Text(
                        stringResource(R.string.rs_entry_d),
                        fontSize = 11.sp,
                        color = TextSecondary,
                    )
                }
                Text("›", fontSize = 18.sp, color = TextSecondary)
            }
        }
    }

    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.rate_title), stringResource(R.string.rate_title_d), icon = seSecIconOn(Cfg.seNewPrefix, R.string.rate_title))
        SeCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.rate_sw), fontSize = 14.sp, color = TextPrimary)
                    Text(
                        stringResource(R.string.rate_sw_d),
                        fontSize = 11.sp,
                        color = TextSecondary,
                    )
                }
                SeSwitch(
                    checked = !Cfg.noRate,
                    onCheckedChange = { Cfg.noRate = !it },
                    colors = SeSwitchDefaults.colors(checkedTrackColor = AccentBlue),
                )
            }
            Spacer(Modifier.height(10.dp))
            // The row is an inner card face, so it has to follow the card opacity setting
            Row(
                Modifier.fillMaxWidth()
                    .background(cardFace(SurfaceMuted), RoundedCornerShape(12.dp))
                    .tap { Rate.askManual() }
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.rate_star_row),
                        fontSize = 13.sp,
                        color = TextPrimary,
                    )
                    Text(
                        stringResource(R.string.rate_star_row_d),
                        fontSize = 11.sp,
                        color = TextSecondary,
                    )
                }
                Text("›", fontSize = 18.sp, color = TextSecondary)
            }
        }
    }
    cfgManItem()

    item {
        Spacer(Modifier.height(14.dp))
        SeCard { CfgShareRow() }
    }

    item {
        Spacer(Modifier.height(14.dp))
        SeCard { CfgShareImportRow() }
    }


    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.se_sec_tab), stringResource(R.string.se_sec_sub), icon = seSecIconOn(Cfg.seNewPrefix, R.string.se_sec_tab))
        GuardSection()
    }

    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.se_pt_tab), stringResource(R.string.se_pt_sub), icon = seSecIconOn(Cfg.seNewPrefix, R.string.se_pt_tab))
        ProtectSection()
    }

    /*
    item {
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var out by remember { mutableStateOf("") }
    var err by remember { mutableStateOf("") }
    Spacer(Modifier.height(14.dp))
    SectionTitle(stringResource(R.string.se_kernel_t), icon = seSecIconOn(Cfg.seNewPrefix, R.string.se_kernel_t))
    SeCard {
        Text(stringResource(R.string.se_kernel_d), fontSize = 11.sp, color = TextSecondary)
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("v" + BxKernel.version().ifBlank { "—" }, fontSize = 12.sp, color = TextPrimary)
            Spacer(Modifier.weight(1f))
            val okNow = out.contains("\"ok\":true")
            val (label, tint) = when {
                !BxKernel.available -> stringResource(R.string.se_kernel_na) to TextSecondary
                okNow -> stringResource(R.string.se_kernel_ok) to OkGreen
                out.isBlank() -> stringResource(R.string.se_kernel_run) to TextSecondary
                else -> stringResource(R.string.se_kernel_fail) to DangerRed
            }
            Text(label, fontSize = 11.sp, color = tint)
        }
        Spacer(Modifier.height(10.dp))
        GhostButton(
            if (busy) stringResource(R.string.se_kernel_busy) else stringResource(R.string.se_kernel_run),
            modifier = Modifier.height(38.dp)
        ) {
            if (busy) return@GhostButton
            busy = true
            scope.launch {
                val r = withContext(Dispatchers.IO) { BxKernel.selfcheck() }
                busy = false
                out = r
                err = if (r.isBlank()) BxKernel.lastError() else ""
            }
        }
        if (out.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(out, fontSize = 9.sp, color = TextSecondary)
        }
        if (err.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(err, fontSize = 9.sp, color = DangerRed)
        }
    }
    }
    */

    if (Cfg.devShow) {
        item {
            Spacer(Modifier.height(14.dp))
            SectionTitle(stringResource(R.string.tx_c2e48855), icon = seSecIconOn(Cfg.seNewPrefix, R.string.tx_c2e48855))
            DevSection()
        }
    }
}