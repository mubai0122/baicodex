/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-28
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Quota card of the coding tool vendors.
 *
 * Sits right below the model capability card and renders one bar per rate limit window of the
 * active subscription, with the used percentage and the countdown of the next reset. The card
 * only reads the cached entry of QuotaFetch, so it opens on the last known numbers and repaints
 * when the background read lands.
 */

package b.ai.ui.screen.settings.model.card.prov

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.R
import b.ai.core.cfg.app.Cfg
import b.ai.core.model.quota.Quota
import b.ai.core.model.quota.QuotaFetch
import b.ai.core.model.quota.QuotaKind
import b.ai.core.model.quota.QuotaWindow
import b.ai.ui.glass.fx.liquidBg
import b.ai.ui.theme.DangerRed
import b.ai.ui.theme.OkGreen
import b.ai.ui.theme.SurfaceMuted
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.theme.WarnAmber
import b.ai.ui.widget.base.IcRefresh
import b.ai.ui.widget.base.tap
import kotlinx.coroutines.delay

// The countdown text is rebuilt on this cadence, the numbers themselves refresh once a minute
private const val TICK_MS = 30_000L

@Composable
internal fun QuotaBlock() {
    val provider = Cfg.providerId
    val e = QuotaFetch.entry(provider)
    // One read per mount, the cache of QuotaFetch decides whether it really goes out
    LaunchedEffect(provider, Cfg.baseUrl, Cfg.apiKey) {
        QuotaFetch.ensure(provider, Cfg.baseUrl, Cfg.apiKey)
    }
    var tick by remember(provider) { mutableIntStateOf(0) }
    LaunchedEffect(provider) {
        while (true) {
            delay(TICK_MS)
            tick++
        }
    }
    val now = remember(tick, e.at) { System.currentTimeMillis() }

    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            val snap = e.snapshot
            Text(
                when {
                    snap == null -> stringResource(R.string.qb_title)
                    snap.plan.isNotBlank() -> stringResource(R.string.qb_plan, snap.plan)
                    else -> stringResource(R.string.qb_title)
                },
                fontSize = 13.5.sp,
                color = TextPrimary,
            )
            val sub =
                when {
                    e.busy -> stringResource(R.string.qb_loading)
                    snap != null && snap.credits >= 0 ->
                        stringResource(R.string.qb_credits, snap.credits)
                    snap != null -> stringResource(R.string.qb_sub)
                    else -> stringResource(R.string.qb_sub)
                }
            Text(sub, fontSize = 10.5.sp, color = TextSecondary)
        }
        Box(
            Modifier.liquidBg(RoundedCornerShape(10.dp), tint = SurfaceMuted, gate = 0.dp)
                .tap { QuotaFetch.refresh(provider, Cfg.baseUrl, Cfg.apiKey) }
                .padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            IcRefresh(TextSecondary, side = 14.dp)
        }
    }

    val snap = e.snapshot
    if (snap != null && snap.windows.isNotEmpty()) {
        snap.windows.forEach { w ->
            Spacer(Modifier.height(12.dp))
            QuotaBarRow(w, now)
        }
    }
    val fail = e.fail
    if (snap == null && fail.isNotBlank() && !e.busy) {
        Spacer(Modifier.height(8.dp))
        Text(failText(fail), fontSize = 11.sp, color = TextSecondary)
    }
}

// One window of the subscription: label, percentage, the bar and the reset countdown
@Composable
private fun QuotaBarRow(w: QuotaWindow, now: Long) {
    val tier = Quota.tierOf(w.usedPercent)
    val color = when (tier) {
        2 -> DangerRed
        1 -> WarnAmber
        else -> OkGreen
    }
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                kindLabel(w.kind, w.label),
                fontSize = 12.sp,
                color = TextPrimary,
                maxLines = 1,
            )
            Text(
                stringResource(R.string.qb_used, w.usedPercent),
                fontSize = 12.sp,
                color = color,
                maxLines = 1,
            )
        }
        Spacer(Modifier.height(6.dp))
        Box(
            Modifier.fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .liquidBg(RoundedCornerShape(3.dp), tint = SurfaceMuted, gate = 0.dp)
        ) {
            Box(
                Modifier.fillMaxWidth((w.usedPercent / 100f).coerceIn(0f, 1f))
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .liquidBg(RoundedCornerShape(3.dp), tint = color, gate = 0.dp)
            )
        }
        val left = Quota.leftText(w.resetAt - now)
        if (left.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            Text(
                stringResource(R.string.qb_reset, left),
                fontSize = 10.sp,
                color = TextSecondary,
            )
        }
        if (w.usedPercent > 0 && w.resetAt <= 0L) {
            Spacer(Modifier.height(4.dp))
            Text(stringResource(R.string.qb_reset_none), fontSize = 10.sp, color = TextSecondary)
        }
    }
}

// Vendor specific caps arrive without a label, so the window kind decides the wording
@Composable
private fun kindLabel(kind: QuotaKind, label: String): String {
    val base =
        when (kind) {
            QuotaKind.H5 -> stringResource(R.string.qb_win_h5)
            QuotaKind.D7 -> stringResource(R.string.qb_win_d7)
            QuotaKind.ROLLING -> stringResource(R.string.qb_win_rolling)
            QuotaKind.WEEKLY -> stringResource(R.string.qb_win_weekly)
            QuotaKind.MONTHLY -> stringResource(R.string.qb_win_monthly)
            QuotaKind.OTHER -> stringResource(R.string.qb_win_other)
        }
    return if (label.isBlank()) base else "$base · $label"
}

// Failure codes of QuotaFetch map to the localized hint, the card never shows raw http text
@Composable
private fun failText(code: String): String =
    when (code) {
        QuotaFetch.FAIL_LOGIN -> stringResource(R.string.qb_fail_login)
        QuotaFetch.FAIL_RATE -> stringResource(R.string.qb_fail_rate)
        QuotaFetch.FAIL_NONE -> stringResource(R.string.qb_fail_none)
        QuotaFetch.FAIL_NET -> stringResource(R.string.qb_fail_net)
        else -> stringResource(R.string.qb_fail_http)
    }