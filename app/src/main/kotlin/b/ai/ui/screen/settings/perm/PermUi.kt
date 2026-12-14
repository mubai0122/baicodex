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
import b.ai.ui.screen.settings.about.*
import b.ai.ui.screen.settings.agent.*
import b.ai.ui.screen.settings.core.*
import b.ai.ui.screen.settings.ia.*
import b.ai.ui.screen.settings.model.*
import b.ai.ui.screen.settings.perm.*
import b.ai.ui.screen.settings.ui.*
import b.ai.ui.screen.settings.chat.*
import b.ai.ui.screen.settings.kit.*
import androidx.compose.ui.res.stringResource
import b.ai.R
import b.ai.ui.widget.GhostButton
import b.ai.net.api.llm.text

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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.core.perm.Perms
import b.ai.ui.glass.liquidBg
import b.ai.ui.theme.AccentBlueSoft
import b.ai.ui.theme.OkGreen
import b.ai.ui.theme.SurfaceMuted
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.theme.WarnAmber
import b.ai.ui.widget.IcBattery
import b.ai.ui.widget.IcBell
import b.ai.ui.widget.IcSliders
import b.ai.ui.widget.IcTap
import b.ai.ui.widget.IcWindow
import b.ai.ui.widget.tap
import kotlinx.coroutines.delay

/**
 * One permission line, shared by every permission list in the app.
 *
 * Layout: leading vector icon, name plus state on the first line, an optional
 * one-line description under it, and the trailing action on the right. The icon
 * plate is tinted by state, so the whole list can be scanned without reading.
 */
@Composable
fun PermRow(
    name: String,
    desc: String,
    on: Boolean,
    icon: @Composable (Color) -> Unit,
    onOpen: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(32.dp).liquidBg(RoundedCornerShape(10.dp), tint = SurfaceMuted),
            contentAlignment = Alignment.Center
        ) { icon(if (on) OkGreen else TextSecondary) }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(name, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                Spacer(Modifier.width(8.dp))
                Text(
                    stringResource(if (on) R.string.tx_9db7a84f else R.string.tx_ea4a363d),
                    fontSize = 11.sp,
                    color = if (on) OkGreen else WarnAmber
                )
            }
            if (desc.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(desc, fontSize = 11.sp, color = TextSecondary)
            }
        }
        Spacer(Modifier.width(10.dp))
        if (on) {
            Text("✓", fontSize = 14.sp, color = OkGreen)
        } else {
            GhostButton(
                text = stringResource(R.string.tx_5e213ddb),
                modifier = Modifier.height(32.dp)
            ) { onOpen() }
        }
    }
} //permission row

/**
 * Device control permissions: write settings and Do Not Disturb access.
 *
 * Both are protection-level grants reachable only from a system settings screen, so
 * each row polls its own state instead of listening for a change. The copy explains
 * what stops working without them, because the tool still runs and falls back.
 */
@Composable
fun HwPermBlock() {
    val ctx = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1500)
            tick++
        }
    }
    Column(Modifier.fillMaxWidth()) {
        val ws = remember(tick) { Perms.writeSettingsOn(ctx) }
        PermRow(
            name = stringResource(R.string.se_hw_ws),
            desc = stringResource(R.string.se_hw_ws_d),
            on = ws,
            icon = { c -> IcSliders(c, 17.dp) }
        ) {
            Perms.openWriteSettings(ctx)
            tick++
        }
        Spacer(Modifier.height(6.dp))
        val dnd = remember(tick) { Perms.dndOn(ctx) }
        PermRow(
            name = stringResource(R.string.se_hw_dnd),
            desc = stringResource(R.string.se_hw_dnd_d),
            on = dnd,
            icon = { c -> IcBell(c, 17.dp) }
        ) {
            Perms.openDnd(ctx)
            tick++
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            GhostButton(stringResource(R.string.tx_4f8d48ef)) { tick++ }
        }
    }
} //device control permissions

/** 特殊权限档位列表：一条一档，状态自己轮询刷新，从系统设置页返回就能看到变化 */
@Composable
fun SpecialPermCard(keys: List<String>, desc: String? = null) {
    val ctx = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    //轮询而不是监听：这三个开关都没有可靠的变更回调
    LaunchedEffect(Unit) {
        while (true) {
            delay(1500)
            tick++
        }
    }
    Column(Modifier.fillMaxWidth()) {
        if (desc != null) {
            Text(desc, fontSize = 11.sp, color = TextSecondary)
            Spacer(Modifier.height(8.dp))
        }
        //One row per slot, each with its own vector icon
        keys.forEach { k ->
            val on = remember(tick, k) { Perms.specialOn(ctx, k) }
            PermRow(
                name = Perms.specialName(k),
                desc = Perms.specialDesc(k),
                on = on,
                icon = { c -> SpecialPermIcon(k, c) }
            ) {
                Perms.openSpecial(ctx, k)
                tick++
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            GhostButton(stringResource(R.string.tx_4f8d48ef)) { tick++ }
        }
    }
} //特殊权限档位卡片

/** Vector icon per special permission slot: accessibility, battery, overlay */
@Composable
private fun SpecialPermIcon(k: String, color: Color) {
    when (k) {
        Perms.SP_A11Y -> IcTap(color, 17.dp)
        Perms.SP_BATTERY -> IcBattery(color, 17.dp)
        else -> IcWindow(color, 17.dp)
    }
}

/**
 * Circular mini action button hosting a self-drawn vector.
 *
 * Same metrics as CircleIconBox, but the glyph is a composable slot instead of an
 * ImageVector, so permission surfaces stay free of any icon-library dependency.
 */
@Composable
fun CircleGlyphBox(
    desc: String = "",
    size: Dp = 30.dp,
    onClick: () -> Unit,
    glyph: @Composable () -> Unit
) {
    val base = Modifier.size(size).liquidBg(CircleShape, tint = AccentBlueSoft).tap(onClick = onClick)
    // Keep the content description the old icon button carried, so screen readers still name it
    val mod = if (desc.isBlank()) base else base.semantics { contentDescription = desc }
    Box(mod, contentAlignment = Alignment.Center) { glyph() }
} // circle glyph button