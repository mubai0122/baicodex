/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:24
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.screen.stat

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.App
import b.ai.R
import b.ai.core.data.profile.Prices
import b.ai.core.data.usage.DayUse
import b.ai.core.data.usage.HourUse
import b.ai.core.data.usage.ModelUse
import b.ai.core.data.usage.Price
import b.ai.core.data.usage.StatSnap
import b.ai.core.dev.PerfStat
import b.ai.ui.glass.fx.liquidBg
import b.ai.ui.screen.settings.kit.PolicyChip
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.OnAccent
import b.ai.ui.theme.StatBarBlue
import b.ai.ui.theme.StatBarPink
import b.ai.ui.theme.SurfaceMuted
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.widget.base.CardBox
import b.ai.ui.widget.base.GhostButton
import b.ai.ui.widget.base.PrimaryButton
import b.ai.ui.widget.base.SectionTitle
import b.ai.ui.widget.base.tap
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val ToneBlue = StatBarBlue
private val TonePink = StatBarPink

private fun tk(v: Long): String =
    when {
        v >= 1_000_000 -> "%.2fM".format(v / 1_000_000.0)
        v >= 10_000 -> "%.1fk".format(v / 1000.0)
        else -> v.toString()
    }

private fun money(v: Double): String = if (v >= 1.0) "¥%.2f".format(v) else "¥%.4f".format(v)

class StatUi {
    var snap by mutableStateOf(StatSnap())
    var range by mutableIntStateOf(2)
    var fromKey by mutableStateOf("")
    var toKey by mutableStateOf("")
    var pick by mutableStateOf<DayUse?>(null)

    var chartMode by mutableIntStateOf(0)

    var editing by mutableStateOf<String?>(null)
    var eIn by mutableStateOf("")
    var eOut by mutableStateOf("")
    var eCache by mutableStateOf("")

    var loaded = false

    var exportMsg by mutableStateOf("")

    val shown: List<DayUse>
        get() =
            when (range) {
                0 -> snap.days.takeLast(1)
                1 -> snap.days.takeLast(7)
                2 -> snap.days.takeLast(30)
                3 -> snap.days.takeLast(90)
                else -> {
                    val f = fromKey.trim()
                    val t = toKey.trim()
                    if (f.isEmpty() || t.isEmpty()) snap.days.takeLast(30)
                    else snap.days.filter { it.day >= f && it.day <= t }
                }
            }

    val rangeModels: List<ModelUse>
        get() = b.ai.core.data.usage.Stat.rangeModels(snap.dm, shown)

    val prev: List<DayUse>
        get() = b.ai.core.data.usage.Stat.prevDays(snap.days, shown)
}

fun LazyListScope.statTab(ui: StatUi) {
    item {
        LaunchedEffect(Unit) {
            if (!ui.loaded) {
                withContext(Dispatchers.IO) { ui.snap = b.ai.core.data.usage.Stat.load() }
                ui.loaded = true
            }
        }
        SectionTitle(stringResource(R.string.st_total), stringResource(R.string.st_total_d))
        CardBox {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            tk(ui.snap.total),
                            fontSize = 24.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary,
                        )
                        if (ui.snap.priceOn) {
                            Text(
                                " / ",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextSecondary,
                            )
                            Text(
                                money(ui.snap.totalCost),
                                fontSize = 20.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = AccentBlue,
                            )
                        }
                    }
                    Text(
                        stringResource(R.string.st_total_tok),
                        fontSize = 10.sp,
                        color = TextSecondary,
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        stringResource(R.string.st_rounds, ui.snap.msgCount),
                        fontSize = 12.sp,
                        color = TextPrimary,
                    )
                    Text(
                        stringResource(R.string.st_active, ui.snap.activeDays),
                        fontSize = 10.sp,
                        color = TextSecondary,
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MiniStat(stringResource(R.string.st_in), ui.snap.totalPrompt, Modifier.weight(1f))
                MiniStat(
                    stringResource(R.string.st_in_cache),
                    ui.snap.totalCached,
                    Modifier.weight(1f),
                )
                MiniStat(
                    stringResource(R.string.st_out),
                    ui.snap.totalCompletion,
                    Modifier.weight(1f),
                )
            }
            if (ui.snap.totalPrompt > 0) {
                Spacer(Modifier.height(6.dp))
                Text(
                    stringResource(R.string.st_cache_rate)
                        .format(ui.snap.totalCached * 100.0 / ui.snap.totalPrompt),
                    fontSize = 9.sp,
                    color = TextSecondary,
                )
            }

            if (!ui.snap.priceOn) {
                Spacer(Modifier.height(6.dp))
                Text(stringResource(R.string.st_cost_off), fontSize = 10.sp, color = TextSecondary)
            }
        }
    }

    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.st_range), stringResource(R.string.st_range_d))
        CardBox {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                        stringResource(R.string.st_d1),
                        stringResource(R.string.st_d7),
                        stringResource(R.string.st_d30),
                        stringResource(R.string.st_d90),
                        stringResource(R.string.st_custom),
                    )
                    .forEachIndexed { i, label ->
                        PolicyChip(label, ui.range == i) { ui.range = i }
                    }
            }
            if (ui.range == 4) {
                Spacer(Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    DayField(ui.fromKey, stringResource(R.string.st_from), Modifier.weight(1f)) {
                        ui.fromKey = it
                    }
                    Text("→", fontSize = 11.sp, color = TextSecondary)
                    DayField(ui.toKey, stringResource(R.string.st_to), Modifier.weight(1f)) {
                        ui.toKey = it
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    tk(ui.shown.sumOf { it.total }),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    stringResource(R.string.st_tok_days, ui.shown.size),
                    fontSize = 10.sp,
                    color = TextSecondary,
                    modifier = Modifier.padding(bottom = 2.dp),
                )
            }
            Spacer(Modifier.height(2.dp))
            Text(
                stringResource(
                    R.string.st_split,
                    tk(ui.shown.sumOf { it.prompt }),
                    tk(ui.shown.sumOf { it.cached }),
                    tk(ui.shown.sumOf { it.completion }),
                ),
                fontSize = 9.sp,
                color = TextSecondary,
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                PolicyChip(stringResource(R.string.st_chart_bar), ui.chartMode == 0) {
                    ui.chartMode = 0
                }
                PolicyChip(stringResource(R.string.st_chart_line), ui.chartMode == 1) {
                    ui.chartMode = 1
                }
            }
            Spacer(Modifier.height(6.dp))
            if (ui.chartMode == 1) LineChart(ui.shown, ui.pick) { ui.pick = it }
            else BarChart(ui.shown) { ui.pick = it }
            Spacer(Modifier.height(6.dp))
            Text(dayRangeLabel(ui.shown), fontSize = 9.sp, color = TextSecondary)
            if (ui.snap.priceOn) {
                Spacer(Modifier.height(4.dp))
                Text(
                    stringResource(R.string.st_cost_range, money(ui.snap.costOf(ui.shown))),
                    fontSize = 10.sp,
                    color = TextPrimary,
                )
            }

            if (ui.prev.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                CmpBlock(ui.shown, ui.prev)
            }
            ui.pick?.let { d ->
                Spacer(Modifier.height(6.dp))
                Text(
                    stringResource(
                        R.string.st_day_tip,
                        d.day,
                        tk(d.total),
                        tk(d.prompt),
                        tk(d.cached),
                        tk(d.completion),
                    ),
                    fontSize = 10.sp,
                    color = AccentBlue,
                )
            }
        }
    }

    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(
            stringResource(R.string.st_grid),
            stringResource(R.string.st_grid_d, ui.snap.monthLen),
        )
        CardBox {
            MonthGrid(ui.snap.monthDay, ui.pick) { ui.pick = it }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.st_less), fontSize = 9.sp, color = TextSecondary)
                Spacer(Modifier.width(5.dp))
                listOf(0.15f, 0.4f, 0.65f, 1f).forEach { a ->
                    Box(
                        Modifier.size(12.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(ToneBlue.copy(alpha = a), TonePink.copy(alpha = a)),
                                ),
                                RoundedCornerShape(3.dp),
                            ),
                    )
                    Spacer(Modifier.width(3.dp))
                }
                Text(stringResource(R.string.st_more), fontSize = 9.sp, color = TextSecondary)
                Spacer(Modifier.weight(1f))
                Text(
                    stringResource(
                        R.string.st_grid_note,
                        ui.snap.monthDay.count { it.total > 0 },
                        ui.snap.monthLen,
                    ),
                    fontSize = 9.sp,
                    color = TextSecondary,
                )
            }
        }
    }

    item {
        val scope = rememberCoroutineScope()
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.st_models), stringResource(R.string.st_models_d))
        CardBox {
            if (ui.snap.models.isEmpty()) {
                Text(stringResource(R.string.st_empty), fontSize = 11.sp, color = TextSecondary)
            } else {

                val maxModel = ui.snap.models.first().total.coerceAtLeast(1L)
                val all = ui.snap.total.coerceAtLeast(1L)
                ui.snap.models.take(8).forEach { m ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            m.name,
                            fontSize = 11.sp,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Text(tk(m.total), fontSize = 10.sp, color = TextSecondary)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "%.0f%%".format(m.total * 100.0 / all),
                            fontSize = 10.sp,
                            color = AccentBlue,
                        )
                    }
                    Spacer(Modifier.height(3.dp))
                    Box(
                        Modifier.fillMaxWidth()
                            .height(6.dp)
                            .liquidBg(RoundedCornerShape(3.dp), tint = SurfaceMuted),
                    ) {
                        Box(
                            Modifier.fillMaxWidth(
                                    (m.total.toFloat() / maxModel).coerceIn(0.02f, 1f),
                                )
                                .fillMaxHeight()
                                .background(
                                    Brush.horizontalGradient(listOf(ToneBlue, TonePink)),
                                    RoundedCornerShape(3.dp),
                                ),
                        )
                    }
                    Spacer(Modifier.height(6.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            if (m.cost > 0.0) stringResource(R.string.st_cost_of, money(m.cost))
                            else stringResource(R.string.st_cost_none),
                            fontSize = 10.sp,
                            color = if (m.cost > 0.0) TextPrimary else TextSecondary,
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            (if (ui.editing == m.name) "▴ " else "▾ ") +
                                stringResource(R.string.st_model_price),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            color = AccentBlue,
                            modifier =
                                Modifier.tap {
                                        ui.editing =
                                            if (ui.editing == m.name) {
                                                null
                                            } else {

                                                val p = Prices.get(m.name) ?: Price()
                                                ui.eIn = if (p.inP > 0f) p.inP.toString() else ""
                                                ui.eOut = if (p.outP > 0f) p.outP.toString() else ""
                                                ui.eCache =
                                                    if (p.cacheP > 0f) p.cacheP.toString() else ""
                                                m.name
                                            }
                                    }
                                    .padding(start = 12.dp, top = 6.dp, bottom = 6.dp),
                        )
                    }
                    if (ui.editing == m.name) {
                        Spacer(Modifier.height(5.dp))
                        Text(
                            stringResource(R.string.st_model_price_t),
                            fontSize = 9.sp,
                            color = TextSecondary,
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PriceField(
                                ui.eIn,
                                stringResource(R.string.st_price_in),
                                Modifier.weight(1f),
                            ) {
                                ui.eIn = it
                            }
                            PriceField(
                                ui.eOut,
                                stringResource(R.string.st_price_out),
                                Modifier.weight(1f),
                            ) {
                                ui.eOut = it
                            }
                            PriceField(
                                ui.eCache,
                                stringResource(R.string.st_price_cache),
                                Modifier.weight(1f),
                            ) {
                                ui.eCache = it
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GhostButton(
                                stringResource(R.string.st_price_clear),
                                modifier = Modifier.weight(1f).height(46.dp),
                            ) {
                                Prices.remove(m.name)
                                ui.editing = null
                                scope.launch {
                                    withContext(Dispatchers.IO) {
                                        ui.snap = b.ai.core.data.usage.Stat.load()
                                    }
                                }
                            }
                            PrimaryButton(
                                stringResource(R.string.st_price_save),
                                modifier = Modifier.weight(1f),
                            ) {
                                Prices.put(
                                    m.name,
                                    Price(
                                        ui.eIn.toFloatOrNull() ?: 0f,
                                        ui.eOut.toFloatOrNull() ?: 0f,
                                        ui.eCache.toFloatOrNull() ?: 0f,
                                    ),
                                )
                                ui.editing = null
                                scope.launch {
                                    withContext(Dispatchers.IO) {
                                        ui.snap = b.ai.core.data.usage.Stat.load()
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(9.dp))
                }
            }
        }
    }

    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.st_mix), stringResource(R.string.st_mix_d))
        CardBox {
            val shown = ui.shown
            val cached = shown.sumOf { it.cached }.coerceAtLeast(0L)
            val prompt = shown.sumOf { it.prompt }.coerceAtLeast(0L)
            val out = shown.sumOf { it.completion }.coerceAtLeast(0L)
            val fresh = (prompt - cached).coerceAtLeast(0L)
            val all = (fresh + cached + out).coerceAtLeast(1L)

            Row(
                Modifier.fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(SurfaceMuted),
            ) {
                if (fresh > 0)
                    Box(Modifier.weight(fresh.toFloat()).fillMaxHeight().background(ToneBlue))
                if (cached > 0)
                    Box(Modifier.weight(cached.toFloat()).fillMaxHeight().background(TonePink))
                if (out > 0)
                    Box(Modifier.weight(out.toFloat()).fillMaxHeight().background(AccentBlue))
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MixLegend(
                    stringResource(R.string.st_mix_in),
                    fresh,
                    fresh * 100.0 / all,
                    ToneBlue,
                    Modifier.weight(1f),
                )
                MixLegend(
                    stringResource(R.string.st_mix_cache),
                    cached,
                    cached * 100.0 / all,
                    TonePink,
                    Modifier.weight(1f),
                )
                MixLegend(
                    stringResource(R.string.st_mix_out),
                    out,
                    out * 100.0 / all,
                    AccentBlue,
                    Modifier.weight(1f),
                )
            }
        }
    }

    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.st_cache), stringResource(R.string.st_cache_d))
        CardBox {
            val shown = ui.shown
            if (ui.snap.priceOn) {
                Text(
                    stringResource(R.string.st_cache_saved, money(ui.snap.savedOf(shown))),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = AccentBlue,
                )
                Spacer(Modifier.height(8.dp))
            }
            Text(stringResource(R.string.st_cache_curve), fontSize = 10.sp, color = TextSecondary)
            Spacer(Modifier.height(4.dp))
            RateBars(shown.map { it.hitRate })
            Spacer(Modifier.height(4.dp))
            Text(dayRangeLabel(shown), fontSize = 9.sp, color = TextSecondary)
            Spacer(Modifier.height(10.dp))
            Text(stringResource(R.string.st_cache_model), fontSize = 10.sp, color = TextSecondary)
            Spacer(Modifier.height(4.dp))
            val hit = ui.rangeModels.filter { it.prompt > 0 }.take(8)
            if (hit.isEmpty()) {
                Text(
                    stringResource(R.string.st_cache_none),
                    fontSize = 10.sp,
                    color = TextSecondary,
                )
            } else
                hit.forEach { m ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            m.name,
                            fontSize = 10.sp,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Text(pct(m.hitRate), fontSize = 10.sp, color = AccentBlue)
                    }
                    Spacer(Modifier.height(3.dp))
                    Box(
                        Modifier.fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(SurfaceMuted),
                    ) {
                        Box(
                            Modifier.fillMaxWidth(m.hitRate.coerceIn(0.01f, 1f))
                                .fillMaxHeight()
                                .background(Brush.horizontalGradient(listOf(ToneBlue, TonePink))),
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                }
        }
    }

    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.st_mdetail), stringResource(R.string.st_mdetail_d))
        CardBox {
            val rows = ui.rangeModels
            if (rows.isEmpty()) {
                Text(stringResource(R.string.st_empty), fontSize = 11.sp, color = TextSecondary)
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(R.string.st_models),
                        fontSize = 9.sp,
                        color = TextSecondary,
                        modifier = Modifier.weight(1.5f),
                    )
                    Text(
                        stringResource(R.string.st_col_req),
                        fontSize = 9.sp,
                        color = TextSecondary,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(0.7f),
                    )
                    Text(
                        stringResource(R.string.st_col_tok),
                        fontSize = 9.sp,
                        color = TextSecondary,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(0.9f),
                    )
                    Text(
                        stringResource(R.string.st_col_hit),
                        fontSize = 9.sp,
                        color = TextSecondary,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(0.7f),
                    )
                    Text(
                        stringResource(R.string.st_col_cost),
                        fontSize = 9.sp,
                        color = TextSecondary,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(0.9f),
                    )
                }
                Spacer(Modifier.height(4.dp))
                val allTok = rows.sumOf { it.total }.coerceAtLeast(1L)
                rows.take(12).forEach { m ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 3.dp),
                    ) {
                        Text(
                            m.name,
                            fontSize = 10.sp,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1.5f),
                        )
                        Text(
                            m.req.toString(),
                            fontSize = 10.sp,
                            color = TextSecondary,
                            textAlign = TextAlign.End,
                            modifier = Modifier.weight(0.7f),
                        )
                        Text(
                            tk(m.total),
                            fontSize = 10.sp,
                            color = TextSecondary,
                            textAlign = TextAlign.End,
                            modifier = Modifier.weight(0.9f),
                        )
                        Text(
                            pct(m.hitRate),
                            fontSize = 10.sp,
                            color = TextSecondary,
                            textAlign = TextAlign.End,
                            modifier = Modifier.weight(0.7f),
                        )
                        Text(
                            if (m.cost > 0.0) money(m.cost) else "—",
                            fontSize = 10.sp,
                            color = if (m.cost > 0.0) TextPrimary else TextSecondary,
                            textAlign = TextAlign.End,
                            modifier = Modifier.weight(0.9f),
                        )
                    }

                    Box(
                        Modifier.fillMaxWidth()
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(SurfaceMuted),
                    ) {
                        Box(
                            Modifier.fillMaxWidth((m.total.toFloat() / allTok).coerceIn(0.01f, 1f))
                                .fillMaxHeight()
                                .background(Brush.horizontalGradient(listOf(ToneBlue, TonePink))),
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                }
                val top = rows.filter { it.cost > 0.0 }.sortedByDescending { it.cost }.take(5)
                if (top.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        stringResource(R.string.st_cost_top),
                        fontSize = 10.sp,
                        color = TextSecondary,
                    )
                    Spacer(Modifier.height(4.dp))
                    val sumCost = rows.sumOf { it.cost }.coerceAtLeast(1e-9)
                    top.forEach { m ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(vertical = 2.dp),
                        ) {
                            Text(
                                m.name,
                                fontSize = 10.sp,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Text(money(m.cost), fontSize = 10.sp, color = TextPrimary)
                            Spacer(Modifier.width(6.dp))
                            Text(
                                "%.0f%%".format(m.cost * 100.0 / sumCost),
                                fontSize = 10.sp,
                                color = AccentBlue,
                            )
                        }
                    }
                }
            }
        }
    }

    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.st_rhythm), stringResource(R.string.st_rhythm_d))
        CardBox {
            val shown = ui.shown
            val active = shown.filter { it.total > 0 }
            val total = shown.sumOf { it.total }
            val peak = shown.maxByOrNull { it.total }
            val avg = if (active.isEmpty()) 0L else total / active.size
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MiniStat(stringResource(R.string.st_avg_day), avg, Modifier.weight(1f))
                Column(
                    Modifier.weight(1f)
                        .liquidBg(RoundedCornerShape(10.dp), tint = SurfaceMuted)
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        if (peak != null && peak.total > 0) tk(peak.total) else "—",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextPrimary,
                    )
                    Text(
                        stringResource(R.string.st_peak_day),
                        fontSize = 9.sp,
                        color = TextSecondary,
                    )
                }
            }
            if (peak != null && peak.total > 0) {
                Spacer(Modifier.height(4.dp))
                Text(
                    stringResource(R.string.st_peak_fmt, peak.day, tk(peak.total)),
                    fontSize = 9.sp,
                    color = TextSecondary,
                )
            }

            if (ui.snap.priceOn) {
                val today = b.ai.core.data.usage.Stat.todayOfMonth().coerceAtLeast(1)
                val spent = ui.snap.monthDay.take(today).sumOf { it.cost }
                if (spent > 0.0) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        stringResource(
                            R.string.st_forecast,
                            money(spent / today * ui.snap.monthLen),
                        ),
                        fontSize = 11.sp,
                        color = TextPrimary,
                    )
                }
            }
            val topDays = active.sortedByDescending { it.total }.take(3)
            if (topDays.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Text(stringResource(R.string.st_top_days), fontSize = 10.sp, color = TextSecondary)
                Spacer(Modifier.height(4.dp))
                topDays.forEach { d ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 2.dp),
                    ) {
                        Text(
                            d.day,
                            fontSize = 10.sp,
                            color = TextPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        Text(tk(d.total), fontSize = 10.sp, color = TextSecondary)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(stringResource(R.string.st_hour_d), fontSize = 10.sp, color = TextSecondary)
            Spacer(Modifier.height(4.dp))
            HourBars(ui.snap.hours)
            Spacer(Modifier.height(2.dp))
            Row(Modifier.fillMaxWidth()) {
                listOf("0", "6", "12", "18", "23").forEachIndexed { i, s ->
                    Text(
                        s,
                        fontSize = 8.sp,
                        color = TextSecondary,
                        textAlign =
                            if (i == 0) TextAlign.Start
                            else if (i == 4) TextAlign.End else TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }

    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.st_provider), stringResource(R.string.st_provider_d))
        CardBox {
            val list = ui.snap.providers
            if (list.isEmpty()) {
                Text(stringResource(R.string.st_empty), fontSize = 11.sp, color = TextSecondary)
            } else
                list.take(8).forEach { p ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            p.provider,
                            fontSize = 11.sp,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Text(tk(p.total), fontSize = 10.sp, color = TextSecondary)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "%.0f%%".format(p.total * 100.0 / ui.snap.total.coerceAtLeast(1L)),
                            fontSize = 10.sp,
                            color = AccentBlue,
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        p.req.toString() +
                            " · " +
                            pct(p.hitRate) +
                            (if (p.cost > 0.0) " · " + money(p.cost) else ""),
                        fontSize = 9.sp,
                        color = TextSecondary,
                    )
                    Spacer(Modifier.height(6.dp))
                }
        }
    }

    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.st_src), stringResource(R.string.st_src_d))
        CardBox {
            val list = ui.snap.srcs
            if (list.isEmpty()) {
                Text(stringResource(R.string.st_empty), fontSize = 11.sp, color = TextSecondary)
            } else {
                val allTok = list.sumOf { it.total }.coerceAtLeast(1L)
                list.take(8).forEach { s ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            srcText(s.src),
                            fontSize = 11.sp,
                            color = TextPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        Text(tk(s.total), fontSize = 10.sp, color = TextSecondary)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "%.0f%%".format(s.total * 100.0 / allTok),
                            fontSize = 10.sp,
                            color = AccentBlue,
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        s.req.toString() +
                            " · " +
                            pct(s.hitRate) +
                            (if (s.cost > 0.0) " · " + money(s.cost) else ""),
                        fontSize = 9.sp,
                        color = TextSecondary,
                    )
                    Spacer(Modifier.height(6.dp))
                }
            }
        }
    }

    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.st_perf), stringResource(R.string.st_perf_d))
        CardBox {
            if (ui.snap.msCount == 0) {
                Text(stringResource(R.string.st_perf_none), fontSize = 11.sp, color = TextSecondary)
            } else {
                val cells =
                    listOf(
                        stringResource(R.string.st_lat_avg) to ms(ui.snap.avgMs),
                        stringResource(R.string.st_lat_ttft) to ms(ui.snap.avgFirst),
                        stringResource(R.string.st_lat_p95) to ms(ui.snap.p95),
                        stringResource(R.string.st_tps) to "%.1f tok/s".format(ui.snap.tokPerSec),
                        stringResource(R.string.st_err_rate) to pct(ui.snap.errRate),
                        stringResource(R.string.st_retry_rate) to pct(ui.snap.retryRate),
                        stringResource(R.string.st_retry_cost) to
                            money(ui.snap.dm.filter { it.retry > 0 }.sumOf { it.cost }),
                        stringResource(R.string.st_per_sess) to
                            money(ui.snap.totalCost / ui.snap.sessions.size.coerceAtLeast(1)),
                    )
                cells.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        pair.forEach { (k, v) ->
                            Column(
                                Modifier.weight(1f)
                                    .liquidBg(RoundedCornerShape(10.dp), tint = SurfaceMuted)
                                    .padding(vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    v,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = TextPrimary,
                                )
                                Text(k, fontSize = 9.sp, color = TextSecondary)
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(6.dp))
                }
            }
            if (ui.snap.errCodes.isNotEmpty()) {
                Spacer(Modifier.height(2.dp))
                Text(stringResource(R.string.st_err_codes), fontSize = 10.sp, color = TextSecondary)
                Spacer(Modifier.height(4.dp))
                val sumErr = ui.snap.errCodes.sumOf { it.count }.coerceAtLeast(1)
                ui.snap.errCodes.forEach { e ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 2.dp),
                    ) {
                        Text(
                            if (e.code == 0) "—" else e.code.toString(),
                            fontSize = 10.sp,
                            color = TextPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            "%d · %.0f%%".format(e.count, e.count * 100.0 / sumErr),
                            fontSize = 10.sp,
                            color = TextSecondary,
                        )
                    }
                }
            }
        }
    }

    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.st_sessions), stringResource(R.string.st_sessions_d))
        CardBox {
            val list = ui.snap.sessions
            if (list.isEmpty()) {
                Text(stringResource(R.string.st_empty), fontSize = 11.sp, color = TextSecondary)
            } else
                list.take(10).forEach { s ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 3.dp),
                    ) {
                        Text(
                            s.title.ifBlank { s.sid.take(8) },
                            fontSize = 11.sp,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Text(tk(s.total), fontSize = 10.sp, color = TextSecondary)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (s.cost > 0.0) money(s.cost) else "",
                            fontSize = 10.sp,
                            color = AccentBlue,
                        )
                    }
                    Text(
                        stringResource(
                            R.string.st_sess_row,
                            s.req.toString(),
                            pct(s.cached.toFloat() / s.prompt.coerceAtLeast(1L)),
                        ),
                        fontSize = 9.sp,
                        color = TextSecondary,
                    )
                    Spacer(Modifier.height(4.dp))
                }
        }
    }

    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.st_export), stringResource(R.string.st_export_d))
        CardBox {
            val ctx = LocalContext.current
            val scope = rememberCoroutineScope()
            GhostButton(
                stringResource(R.string.st_export_btn),
                modifier = Modifier.fillMaxWidth().height(46.dp),
            ) {
                scope.launch {
                    val path =
                        withContext(Dispatchers.IO) {
                            runCatching {
                                val dir = b.ai.core.cfg.io.Paths.ensure()
                                val f =
                                    java.io.File(
                                        dir,
                                        "usage-summary-${System.currentTimeMillis() / 1000}.json",
                                    )
                                f.writeText(
                                    b.ai.core.data.usage.Stat.exportJson(
                                        ui.snap,
                                        ui.shown,
                                        ui.rangeModels,
                                    ),
                                )
                                f.absolutePath
                            }
                                .getOrNull()
                        }
                    ui.exportMsg =
                        if (path != null) ctx.getString(R.string.st_export_ok, path)
                        else ctx.getString(R.string.st_export_fail)
                }
            }
            if (ui.exportMsg.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Text(ui.exportMsg, fontSize = 9.sp, color = TextSecondary)
            }
        }
    }

    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.st_month), stringResource(R.string.st_month_d))
        CardBox {
            val maxA = (ui.snap.months.maxOfOrNull { it.activeDays } ?: 0).coerceAtLeast(1)
            Row(
                Modifier.fillMaxWidth().height(96.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                ui.snap.months.forEach { m ->
                    Column(
                        Modifier.weight(1f),
                        verticalArrangement = Arrangement.Bottom,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text("${m.activeDays}", fontSize = 9.sp, color = TextSecondary)
                        Spacer(Modifier.height(2.dp))
                        Box(
                            Modifier.fillMaxWidth(0.62f)
                                .height((6 + m.activeDays.toFloat() / maxA * 56).dp)
                                .background(
                                    if (m.activeDays > 0)
                                        Brush.verticalGradient(listOf(TonePink, ToneBlue))
                                    else SolidColor(SurfaceMuted),
                                    RoundedCornerShape(4.dp),
                                ),
                        )
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ui.snap.months.forEach { m ->
                    Text(
                        stringResource(R.string.st_month_fmt, m.month.takeLast(2)),
                        fontSize = 9.sp,
                        color = TextSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.tx_e4b51d5c), stringResource(R.string.tx_cefac3f1))
        PerfCard()
    }
}

private fun mem(kb: Long): String =
    when {
        kb >= 1024 * 1024 -> "%.2f GB".format(kb / 1024.0 / 1024.0)
        kb >= 1024 -> "%.0f MB".format(kb / 1024.0)
        else -> "${kb} KB"
    }

@Composable
private fun PerfCard() {
    val ctx = LocalContext.current
    var snap by remember { mutableStateOf<PerfStat.Snap?>(null) }

    val hist = remember { mutableStateListOf<PerfStat.Point>() }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) { PerfStat.history() }.forEach { hist.add(it) }
        while (true) {
            val s = withContext(Dispatchers.IO) { PerfStat.sample(ctx) }
            snap = s

            if (s.rows.any { it.cpu != null }) {
                val v = s.rows.mapNotNull { it.cpu }.sum().toFloat()
                withContext(Dispatchers.IO) { PerfStat.record(v) }
                hist.add(PerfStat.Point(System.currentTimeMillis(), v))
                while (hist.size > PerfStat.HIST_MAX) hist.removeAt(0)
            }
            kotlinx.coroutines.delay(3000)
        }
    }
    val s = snap
    CardBox {
        if (s == null) {
            Text(stringResource(R.string.tx_c1d8772d), fontSize = 11.sp, color = TextSecondary)
            return@CardBox
        }
        s.rows.forEachIndexed { i, r ->
            if (i > 0) Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(r.name, fontSize = 12.sp, color = TextPrimary)
                    Text(r.note, fontSize = 9.sp, color = TextSecondary)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(mem(r.pssKb), fontSize = 12.sp, color = TextPrimary)
                    Text(
                        if (r.cpu == null) "CPU —" else "CPU %.0f%%".format(r.cpu),
                        fontSize = 9.sp,
                        color = if ((r.cpu ?: 0.0) >= 60.0) AccentBlue else TextSecondary,
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            stringResource(R.string.tx_7a776792, mem(s.pssKb), s.procs),
            fontSize = 9.sp,
            color = TextSecondary,
        )
        Spacer(Modifier.height(8.dp))
        val peak = hist.maxOfOrNull { it.cpu }
        Text(
            App.self.getString(R.string.b4_cpu_60s) +
                (if (peak == null) "" else stringResource(R.string.tx_3cd4be58).format(peak)),
            fontSize = 9.sp,
            color = TextSecondary,
        )
        Spacer(Modifier.height(4.dp))

        Canvas(Modifier.fillMaxWidth().height(52.dp)) {
            val pts = hist.toList()
            if (pts.size < 2) return@Canvas

            val maxV = (pts.maxOf { it.cpu } * 1.25f).coerceAtLeast(25f)
            val nowT = System.currentTimeMillis()
            val path = Path()
            var first = true
            pts.forEach { p ->
                val age = (nowT - p.at).coerceIn(0L, PerfStat.HIST_SPAN)
                val x = size.width - age.toFloat() / PerfStat.HIST_SPAN * size.width
                val y = size.height - (p.cpu / maxV).coerceIn(0f, 1f) * size.height
                if (first) {
                    path.moveTo(x, y)
                    first = false
                } else path.lineTo(x, y)
            }
            drawPath(
                path,
                AccentBlue.copy(alpha = 0.85f),
                style =
                    Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }
    }
}

@Composable
private fun BarChart(items: List<DayUse>, onPick: (DayUse) -> Unit) {
    if (items.isEmpty()) {
        Text(stringResource(R.string.st_no_data), fontSize = 11.sp, color = TextSecondary)
        return
    }
    val max = items.maxOf { it.total }.coerceAtLeast(1L)
    Row(
        Modifier.fillMaxWidth().height(100.dp),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        items.forEach { d ->
            Column(
                Modifier.weight(1f).fillMaxHeight(),
                verticalArrangement = Arrangement.Bottom,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier.fillMaxWidth()
                        .height((2 + d.total.toFloat() / max * 92).dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(
                            if (d.total > 0) Brush.verticalGradient(listOf(TonePink, ToneBlue))
                            else SolidColor(SurfaceMuted),
                        )
                        .tap { onPick(d) },
                )
            }
        }
    }
}

@Composable
private fun LineChart(items: List<DayUse>, pick: DayUse?, onPick: (DayUse) -> Unit) {
    if (items.isEmpty()) {
        Text(stringResource(R.string.st_no_data), fontSize = 11.sp, color = TextSecondary)
        return
    }
    val max = items.maxOf { it.total }.coerceAtLeast(1L)
    Box(
        Modifier.fillMaxWidth().height(112.dp).pointerInput(items) {
            detectTapGestures { off ->
                val n = items.size
                if (n == 1) {
                    onPick(items[0])
                } else {
                    val step = size.width.toFloat() / (n - 1)
                    if (step > 0f) onPick(items[(off.x / step).roundToInt().coerceIn(0, n - 1)])
                }
            }
        },
    ) {
        Canvas(Modifier.fillMaxWidth().height(112.dp)) {
            val n = items.size
            val pad = 5.dp.toPx()
            val h = size.height - pad * 2
            val w = size.width
            fun xOf(i: Int): Float = if (n == 1) w / 2f else w * i / (n - 1)
            fun yOf(v: Long): Float = pad + h - (v.toFloat() / max) * h
            val line = Path()
            val fill = Path()
            items.forEachIndexed { i, d ->
                val x = xOf(i)
                val y = yOf(d.total)
                if (i == 0) {
                    line.moveTo(x, y)
                    fill.moveTo(x, size.height)
                    fill.lineTo(x, y)
                } else {
                    line.lineTo(x, y)
                    fill.lineTo(x, y)
                }
            }
            fill.lineTo(xOf(n - 1), size.height)
            fill.close()
            drawPath(
                fill,
                Brush.verticalGradient(
                    listOf(ToneBlue.copy(alpha = 0.30f), ToneBlue.copy(alpha = 0.02f)),
                ),
            )
            drawPath(
                line,
                ToneBlue,
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
            items.forEachIndexed { i, d ->
                val c = Offset(xOf(i), yOf(d.total))
                if (pick?.day == d.day) drawCircle(TonePink, radius = 3.6.dp.toPx(), center = c)
                else if (n <= 40 && d.total > 0L)
                    drawCircle(ToneBlue, radius = 1.9.dp.toPx(), center = c)
            }
        }
    }
}

@Composable
private fun MonthGrid(items: List<DayUse>, pick: DayUse?, onPick: (DayUse) -> Unit) {
    val max = (items.maxOfOrNull { it.total } ?: 0L).coerceAtLeast(1L)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        items.chunked(7).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                row.forEach { d ->
                    val a = 0.22f + 0.78f * (d.total.toFloat() / max).coerceIn(0f, 1f)
                    val on = pick?.day == d.day
                    Box(
                        Modifier.size(36.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (d.total > 0)
                                    Brush.linearGradient(
                                        listOf(ToneBlue.copy(alpha = a), TonePink.copy(alpha = a)),
                                    )
                                else SolidColor(SurfaceMuted),
                            )
                            .then(
                                if (on)
                                    Modifier.border(1.5.dp, AccentBlue, RoundedCornerShape(8.dp))
                                else Modifier,
                            )
                            .tap { onPick(d) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            d.day.takeLast(2),
                            fontSize = 9.sp,
                            color = if (d.total > 0) OnAccent else TextSecondary,
                        )
                    }
                }

                repeat(7 - row.size) { Spacer(Modifier.size(36.dp)) }
            }
        }
    }
}

@Composable
private fun MiniStat(label: String, v: Long, modifier: Modifier = Modifier) {
    Column(
        modifier.liquidBg(RoundedCornerShape(10.dp), tint = SurfaceMuted).padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(tk(v), fontSize = 13.sp, fontWeight = FontWeight.Medium, color = TextPrimary)
        Text(label, fontSize = 9.sp, color = TextSecondary)
    }
}

@Composable
private fun DayField(
    value: String,
    hint: String,
    modifier: Modifier = Modifier,
    onValue: (String) -> Unit,
) {
    Box(
        modifier
            .liquidBg(RoundedCornerShape(9.dp), tint = SurfaceMuted)
            .padding(horizontal = 8.dp, vertical = 8.dp),
    ) {
        if (value.isEmpty()) Text(hint, fontSize = 10.sp, color = TextSecondary)
        BasicTextField(
            value = value,
            onValueChange = onValue,
            textStyle = TextStyle(fontSize = 11.sp, color = TextPrimary),
            singleLine = true,
            cursorBrush = SolidColor(AccentBlue),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

private fun dayRangeLabel(items: List<DayUse>): String =
    if (items.isEmpty()) "—" else "${items.first().day} → ${items.last().day}"

@Composable
private fun PriceField(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    onValue: (String) -> Unit,
) {
    Column(modifier) {
        Text(label, fontSize = 9.sp, color = TextSecondary)
        Spacer(Modifier.height(3.dp))
        Box(
            Modifier.fillMaxWidth()
                .liquidBg(RoundedCornerShape(9.dp), tint = SurfaceMuted)
                .padding(horizontal = 8.dp, vertical = 7.dp),
        ) {
            if (value.isEmpty()) Text("0", fontSize = 11.sp, color = TextSecondary)
            BasicTextField(
                value = value,
                onValueChange = { t ->
                    val clean = t.filter { it.isDigit() || it == '.' }.take(6)
                    onValue(
                        "$clean".let { if (it.count { c -> c == '.' } > 1) it.dropLast(1) else it },
                    )
                },
                textStyle = TextStyle(fontSize = 11.sp, color = TextPrimary),
                singleLine = true,
                cursorBrush = SolidColor(AccentBlue),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

private fun pct(f: Float): String = "%.0f%%".format(f * 100.0)

private fun ms(v: Long): String =
    when {
        v <= 0L -> "—"
        v < 1000L -> "${v}ms"
        else -> "%.1fs".format(v / 1000.0)
    }

@Composable
private fun srcText(src: String): String =
    stringResource(
        when (src) {
            "chat" -> R.string.st_src_chat
            "sub" -> R.string.st_src_sub
            "title" -> R.string.st_src_title
            "sum" -> R.string.st_src_sum
            "media" -> R.string.st_src_media
            else -> R.string.st_src_other
        },
    )

@Composable
private fun CmpBlock(shown: List<DayUse>, prev: List<DayUse>) {
    val curTok = shown.sumOf { it.total }
    val oldTok = prev.sumOf { it.total }
    val curCost = shown.sumOf { it.cost }
    val oldCost = prev.sumOf { it.cost }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        CmpCell(
            stringResource(R.string.st_cmp_tok),
            curTok.toDouble(),
            oldTok.toDouble(),
            Modifier.weight(1f),
        )
        if (curCost > 0.0 || oldCost > 0.0) {
            CmpCell(stringResource(R.string.st_cmp_cost), curCost, oldCost, Modifier.weight(1f))
        }
    }
}

@Composable
private fun CmpCell(label: String, cur: Double, old: Double, modifier: Modifier = Modifier) {
    val delta = if (old > 0.0) (cur - old) * 100.0 / old else null
    Column(
        modifier.liquidBg(RoundedCornerShape(10.dp), tint = SurfaceMuted).padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            if (delta == null) "—" else "%+.0f%%".format(delta),
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color =
                when {
                    delta == null -> TextSecondary
                    delta > 0.0 -> AccentBlue
                    delta < 0.0 -> TonePink
                    else -> TextPrimary
                },
        )
        Text(label, fontSize = 9.sp, color = TextSecondary)
    }
}

@Composable
private fun MixLegend(
    label: String,
    value: Long,
    share: Double,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(6.dp).clip(RoundedCornerShape(3.dp)).background(color))
            Spacer(Modifier.width(4.dp))
            Text(
                label,
                fontSize = 9.sp,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.height(2.dp))
        Text(tk(value), fontSize = 11.sp, fontWeight = FontWeight.Medium, color = TextPrimary)
        Text("%.0f%%".format(share), fontSize = 9.sp, color = TextSecondary)
    }
}

@Composable
private fun RateBars(rates: List<Float>) {
    Row(
        Modifier.fillMaxWidth().height(34.dp),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(1.dp),
    ) {
        rates.forEach { r ->
            val h = if (r > 0f) r.coerceIn(0.05f, 1f) else 0.02f
            Box(
                Modifier.weight(1f)
                    .fillMaxHeight(h)
                    .clip(RoundedCornerShape(1.dp))
                    .background(if (r > 0f) ToneBlue else SurfaceMuted),
            )
        }
    }
}

@Composable
private fun HourBars(hours: List<HourUse>) {
    val max = hours.maxOfOrNull { it.tokens } ?: 0L
    Row(
        Modifier.fillMaxWidth().height(40.dp),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        hours.forEach { h ->
            val f = if (max > 0L) h.tokens.toFloat() / max else 0f
            Box(
                Modifier.weight(1f)
                    .fillMaxHeight(if (h.tokens > 0L) f.coerceAtLeast(0.06f) else 0.02f)
                    .clip(RoundedCornerShape(2.dp))
                    .background(if (h.tokens > 0L) ToneBlue else SurfaceMuted),
            )
        }
    }
}
