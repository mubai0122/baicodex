/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:22
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.screen.settings.perm.a11y

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.R
import b.ai.core.cfg.app.Cfg
import b.ai.core.perm.Perms
import b.ai.device.sys.a11y.A11y
import b.ai.device.sys.a11y.AutoA11y
import b.ai.device.sys.a11y.Quiet
import b.ai.device.sys.a11y.QuietLevel
import b.ai.device.sys.a11y.QuietSupport
import b.ai.net.api.llm.text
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
import b.ai.ui.theme.AccentBlueSoft
import b.ai.ui.theme.ArtCardBg
import b.ai.ui.theme.ArtLine
import b.ai.ui.theme.ArtLineSoft
import b.ai.ui.theme.ArtShadow
import b.ai.ui.theme.OkGreen
import b.ai.ui.theme.OnAccent
import b.ai.ui.theme.SurfaceMuted
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.theme.WarnAmber
import b.ai.ui.widget.base.GhostButton
import b.ai.ui.widget.base.IcPlay
import b.ai.ui.widget.base.IcRefresh
import b.ai.ui.widget.base.PrimaryButton
import b.ai.ui.widget.base.tap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import b.ai.ui.screen.settings.perm.CircleGlyphBox

@Composable
fun A11yDemo(modifier: Modifier = Modifier) {

    val anim = androidx.compose.runtime.remember { androidx.compose.animation.core.Animatable(0f) }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        anim.animateTo(1f, androidx.compose.animation.core.tween(2600, easing = LinearEasing))
    }
    val p = anim.value
    val move = (p / 0.5f).coerceIn(0f, 1f)
    val ripple = if (p < 0.5f) 0f else ((p - 0.5f) / 0.5f).coerceIn(0f, 1f)
    val hot = p >= 0.5f
    Canvas(modifier.fillMaxWidth().height(150.dp)) {
        val pad = 12.dp.toPx()
        val card = Size(size.width - pad * 2, size.height - pad * 2)

        drawRoundRect(ArtCardBg, Offset(pad, pad), card, CornerRadius(16.dp.toPx()))
        val barW = card.width * 0.46f
        val barH = 9.dp.toPx()
        drawRoundRect(
            ArtLine,
            Offset(pad + 16.dp.toPx(), pad + 18.dp.toPx()),
            Size(barW, barH),
            CornerRadius(barH / 2),
        )
        drawRoundRect(
            ArtLineSoft,
            Offset(pad + 16.dp.toPx(), pad + 38.dp.toPx()),
            Size(barW * 0.7f, barH),
            CornerRadius(barH / 2),
        )

        val bw = card.width * 0.52f
        val bh = 30.dp.toPx()
        val bx = pad + card.width * 0.22f
        val by = pad + card.height * 0.56f
        drawRoundRect(
            if (hot) AccentBlue else AccentBlueSoft,
            Offset(bx, by),
            Size(bw, bh),
            CornerRadius(bh / 2),
        )

        val cx = bx + bw * 0.5f
        val cy = by + bh * 0.5f
        if (ripple > 0f) {
            val r = bh * 0.6f + ripple * bh * 2.2f
            drawCircle(
                AccentBlue.copy(alpha = (1f - ripple) * 0.55f),
                r,
                Offset(cx, cy),
                style = Stroke(2.5f),
            )
            drawCircle(
                AccentBlue.copy(alpha = (1f - ripple) * 0.3f),
                r * 0.6f,
                Offset(cx, cy),
                style = Stroke(2f),
            )
        }

        val fx = size.width * 0.76f + (cx - size.width * 0.76f) * move
        val fy = size.height * 0.9f + (cy - size.height * 0.9f) * move
        drawCircle(ArtShadow.copy(alpha = 0.18f), 17.dp.toPx(), Offset(fx + 2f, fy + 3f))
        drawCircle(OnAccent, 16.dp.toPx(), Offset(fx, fy))
        drawCircle(AccentBlue, 11.dp.toPx(), Offset(fx, fy))
        drawCircle(OnAccent.copy(alpha = 0.9f), 4.dp.toPx(), Offset(fx, fy))
    }
}

@Composable
fun A11yPermCard(desc: String) {
    val ctx = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    val on = remember(tick) { Perms.a11yOn(ctx) }

    var ch by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(tick, on) {
        ch =
            if (on) null
            else withContext(Dispatchers.IO) { b.ai.device.sys.a11y.AutoA11y.quickChannel(ctx) }
    }
    val canAuto = ch != null
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.tx_f02de109),
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary,
            )
            Spacer(Modifier.width(8.dp))
            Text(
                when {
                    on -> stringResource(R.string.tx_9db7a84f)
                    canAuto -> stringResource(R.string.tx_4649c53d)
                    else -> stringResource(R.string.tx_ea4a363d)
                },
                fontSize = 11.sp,
                color = if (on) OkGreen else WarnAmber,
            )
            Spacer(Modifier.weight(1f))

            CircleGlyphBox(desc = stringResource(R.string.tx_4f8d48ef), onClick = { tick++ }) {
                IcRefresh(AccentBlue, 15.dp)
            }
            Spacer(Modifier.width(6.dp))
            CircleGlyphBox(
                desc = stringResource(R.string.tx_64a0f3cc),
                onClick = { A11ySetup.open.value = true },
            ) {
                IcPlay(AccentBlue, 13.dp)
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(desc, fontSize = 12.sp, color = TextSecondary)
        Spacer(Modifier.height(10.dp))
        A11yDemo()

        if (!on) {
            Spacer(Modifier.height(10.dp))
            if (canAuto) {
                A11yAutoHint()
            } else {
                Text(
                    stringResource(R.string.tx_bad2f54e),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                )
                StepLine(1, stringResource(R.string.b4_a11y_go1))
                StepLine(2, stringResource(R.string.b4_a11y_step2))
                StepLine(3, stringResource(R.string.b4_a11y_step3))
                StepLine(4, stringResource(R.string.b4_a11y_grey))
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            when {
                on -> PrimaryButton(stringResource(R.string.tx_9db7a84f), enabled = false) {}
                canAuto ->
                    PrimaryButton(stringResource(R.string.se_348), enabled = true) {
                        A11yAuto.open.value = true
                    }
                else ->
                    PrimaryButton(stringResource(R.string.tx_eeeb0354), enabled = true) {
                        Perms.openA11y(ctx)
                    }
            }
        }
    }
}

@Composable
fun A11yQuietCard() {
    val ctx = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    var sup by remember { mutableStateOf<QuietSupport?>(null) }

    LaunchedEffect(tick) {
        sup =
            withContext(Dispatchers.IO) {
                val svc = A11y.service()
                if (svc == null)
                    QuietSupport(canGuard = false, canIsolate = false, note = "无障碍服务未连接，勿扰操作暂不可用")
                else Quiet.support(svc)
            }
    }
    val s = sup
    val cur = Cfg.a11yQuiet

    val (eff, degNote) = if (s != null) Quiet.effective(cur, s) else cur to ""
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.a11y_quiet_t),
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary,
            )
            Spacer(Modifier.weight(1f))
            CircleGlyphBox(desc = stringResource(R.string.tx_4f8d48ef), onClick = { tick++ }) {
                IcRefresh(AccentBlue, 15.dp)
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(stringResource(R.string.a11y_quiet_d), fontSize = 12.sp, color = TextSecondary)
        Spacer(Modifier.height(8.dp))
        QuietLevel.entries.forEach { lv ->
            val blocked = lv.id == "isolate" && s != null && !s.canIsolate
            QuietLevelRow(
                label = stringResource(lv.labelRes),
                hint = stringResource(lv.hintRes),
                on = eff == lv.id,
                dim = blocked,
                onClick = {
                    if (blocked) return@QuietLevelRow
                    Cfg.a11yQuiet = lv.id
                    tick++
                },
            )
        }
        if (degNote.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(degNote, fontSize = 11.sp, color = WarnAmber)
        }
        Spacer(Modifier.height(4.dp))
        Text(stringResource(R.string.a11y_quiet_warn), fontSize = 11.sp, color = TextSecondary)
    }
}

@Composable
private fun QuietLevelRow(
    label: String,
    hint: String,
    on: Boolean,
    dim: Boolean,
    onClick: () -> Unit,
) {
    Column(
        Modifier.fillMaxWidth()
            .padding(top = 4.dp)
            .liquidBg(
                RoundedCornerShape(10.dp),
                tint = if (on) AccentBlueSoft else SurfaceMuted,
                gate = 0.dp,
            )
            .tap(enabled = !dim) { onClick() }
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                label,
                fontSize = 13.sp,
                fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                color =
                    if (dim) TextSecondary.copy(alpha = 0.5f)
                    else if (on) AccentBlue else TextPrimary,
            )
            if (on) {
                Spacer(Modifier.width(6.dp))
                Text("✓", fontSize = 12.sp, color = AccentBlue, fontWeight = FontWeight.SemiBold)
            }
        }
        Text(
            hint,
            fontSize = 11.sp,
            color = if (dim) TextSecondary.copy(alpha = 0.5f) else TextSecondary,
        )
    }
}

@Composable
internal fun StepLine(n: Int, text: String) {
    Row(
        Modifier.fillMaxWidth().padding(top = 6.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            Modifier.size(16.dp).clip(CircleShape).background(AccentBlueSoft),
            contentAlignment = Alignment.Center,
        ) {
            Text("$n", fontSize = 10.sp, color = AccentBlue, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.width(7.dp))
        Text(text, fontSize = 12.sp, color = TextSecondary, modifier = Modifier.weight(1f))
    }
}

@Composable
fun A11yPermDialog(onClose: () -> Unit) {
    val ctx = LocalContext.current
    ScrimCard(onDismiss = onClose) {
        Text(
            stringResource(R.string.tx_0e3297f4),
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            stringResource(R.string.tx_e4554821),
            fontSize = 12.sp,
            color = TextSecondary,
        )
        Spacer(Modifier.height(10.dp))
        A11yDemo()
        Spacer(Modifier.height(10.dp))
        Text(
            stringResource(R.string.tx_bad2f54e),
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary,
        )
        StepLine(1, stringResource(R.string.b4_a11y_step1))
        StepLine(2, stringResource(R.string.b4_a11y_step2))
        StepLine(3, stringResource(R.string.b4_a11y_step3))
        StepLine(4, stringResource(R.string.b4_a11y_grey))
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            GhostButton(stringResource(R.string.tx_ce26955a)) { onClose() }
            Spacer(Modifier.width(10.dp))
            PrimaryButton(stringResource(R.string.b4_a11y_open)) {
                Perms.openA11y(ctx)
                onClose()
            }
        }
    }
}
