/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:19
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.dialog

import android.content.Context
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.App
import b.ai.R
import b.ai.agent.run.Agent
import b.ai.agent.run.PendingTool
import b.ai.agent.tool.ToolRisk
import b.ai.agent.tool.Tools
import b.ai.core.cfg.app.Cfg
import b.ai.core.perm.Perms
import b.ai.net.api.llm.text
import b.ai.ui.glass.fx.LocalCardSlot
import b.ai.ui.glass.fx.LocalOverlayBackdrop
import b.ai.ui.glass.fx.glassScrollState
import b.ai.ui.glass.fx.liquidBg
import b.ai.ui.glass.panel.panelGlass
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.AccentBlueSoft
import b.ai.ui.theme.DangerRed
import b.ai.ui.theme.DangerRedSoft
import b.ai.ui.theme.OnAccent
import b.ai.ui.theme.SurfaceMuted
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.theme.WarnAmber
import b.ai.ui.theme.WarnAmberSoft
import b.ai.ui.widget.base.Tag
import b.ai.ui.widget.base.ToolIcon
import b.ai.ui.widget.base.tap
import org.json.JSONObject

object Overlay {
    var active by mutableStateOf(false)
    var content by mutableStateOf<(@Composable () -> Unit)?>(null)
}

@Composable
fun HostInOverlay(active: Boolean, content: @Composable () -> Unit) {
    val latest by rememberUpdatedState(content)
    DisposableEffect(active) {
        Overlay.active = active
        Overlay.content = if (active) ({ latest() }) else null
        onDispose {
            Overlay.active = false
            Overlay.content = null
        }
    }
}

internal fun entranceSettled(value: Float): Boolean = value >= 0.999f

// The dialog corner radius is shared with the sheet shell below, both follow the dialog setting
private val cardCorner: Dp
    get() = Cfg.dialogCorner.dp

private val sheetCorner: Dp
    get() = (Cfg.dialogCorner + 4).dp

@Composable
fun ScrimCard(onDismiss: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    val slot = LocalCardSlot.current
    val backdrop = LocalOverlayBackdrop.current
    var shown by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { shown = true }
    val t by
        animateFloatAsState(
            targetValue = if (shown) 1f else 0f,
            animationSpec = tween(180),
            label = "cardIn",
        )

    val scale by
        animateFloatAsState(
            targetValue = if (shown) 1f else 0.88f,
            animationSpec = spring(dampingRatio = 0.75f, stiffness = 500f),
            label = "cardScale",
        )
    Box(
        Modifier.fillMaxSize().tap(enabled = onDismiss != null) { onDismiss?.invoke() },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier =
                Modifier.fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .heightIn(max = 560.dp)
                    .tap {}
                    .onGloballyPositioned { slot?.rect = it.boundsInWindow() }
                    .graphicsLayer {
                        alpha = t
                        scaleX = scale
                        scaleY = scale
                    }
                    // Dialogs use the same miuix blur as the input box, and the perf gate is
                    // skipped because a modal always sets GlassPerf.dialog
                    .panelGlass(backdrop, cardCorner, ignorePerfGate = true)
                    .padding(18.dp),
            content = content,
        )
    }
}

// Picker cards take about four fifths of the screen, so neither side touches the screen edge
internal fun pickCardWidth(screenWidth: Dp): Dp =
    minOf(screenWidth * 0.8f, 360.dp)
        .coerceAtLeast(220.dp)
        // A very narrow screen still keeps a small inset, the card never grows past it
        .coerceAtMost(screenWidth - 16.dp)

@Composable
fun PickCard(onDismiss: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    val slot = LocalCardSlot.current
    val backdrop = LocalOverlayBackdrop.current
    val maxW = pickCardWidth(LocalConfiguration.current.screenWidthDp.dp)
    var shown by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { shown = true }
    val t by
        animateFloatAsState(
            targetValue = if (shown) 1f else 0f,
            animationSpec = tween(180),
            label = "pickCardIn",
        )

    val scale by
        animateFloatAsState(
            targetValue = if (shown) 1f else 0.88f,
            animationSpec = spring(dampingRatio = 0.75f, stiffness = 500f),
            label = "pickCardScale",
        )
    Box(
        Modifier.fillMaxSize().tap(enabled = onDismiss != null) { onDismiss?.invoke() },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier =
                Modifier.widthIn(max = maxW)
                    .fillMaxWidth()
                    .heightIn(max = 560.dp)
                    .tap {}
                    .onGloballyPositioned { slot?.rect = it.boundsInWindow() }
                    .graphicsLayer {
                        alpha = t
                        scaleX = scale
                        scaleY = scale
                    }
                    // Same blur as the modal cards, the perf gate is skipped for the same reason
                    .panelGlass(backdrop, cardCorner, ignorePerfGate = true)
                    .padding(18.dp),
            content = content,
        )
    }
}

@Composable
fun BottomSheetCard(
    onDismiss: (() -> Unit)? = null,
    maxFrac: Float = 0.62f,
    content: @Composable ColumnScope.() -> Unit,
) {
    val slot = LocalCardSlot.current
    val backdrop = LocalOverlayBackdrop.current
    var shown by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { shown = true }
    val t by
        animateFloatAsState(
            targetValue = if (shown) 1f else 0f,
            animationSpec = tween(220),
            label = "sheetIn",
        )
    val sh = LocalConfiguration.current.screenHeightDp
    Box(
        Modifier.fillMaxSize().tap(enabled = onDismiss != null) { onDismiss?.invoke() },
        contentAlignment = Alignment.BottomCenter,
    ) {
        Column(
            modifier =
                Modifier.fillMaxWidth()
                    .heightIn(max = (sh * maxFrac).dp)
                    .padding(start = 10.dp, end = 10.dp, bottom = 10.dp)
                    .tap {}
                    .onGloballyPositioned { slot?.rect = it.boundsInWindow() }
                    .graphicsLayer {
                        alpha = t
                        translationY = (1f - t) * 80.dp.toPx()
                    }
                    // Sheets share the dialog blur, same reasoning for the perf gate
                    .panelGlass(backdrop, sheetCorner, ignorePerfGate = true)
                    .navigationBarsPadding()
                    .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 16.dp),
            content = content,
        )
    }
}

private fun argPreview(ctx: Context, name: String, args: JSONObject): String =
    when (name) {
        Tools.SHELL -> args.optString("command")
        Tools.WEB_SEARCH -> "query: " + args.optString("query")

        Tools.MOD ->
            buildString {
                append("action: ").append(args.optString("action"))
                val p = args.optString("path")
                append("\npath: ").append(p.ifBlank { "（留空：取下载目录里最新的 zip）" })
                val id = args.optString("id")
                if (id.isNotBlank()) append("\nid: ").append(id)
            }
        Tools.WRITE -> {
            val body = args.optString("content")
            val cut =
                if (body.length > 1200)
                    body.take(1200) + ctx.getString(R.string.dh_trunc, body.length)
                else body
            "path: ${args.optString("path")}\n\n$cut"
        }

        Tools.EDIT -> {
            fun cut(s: String) =
                if (s.length > 600) s.take(600) + ctx.getString(R.string.dh_trunc, s.length) else s
            App.self.getString(R.string.b4_diff_path, args.optString("path")) +
                cut(args.optString("old")) +
                cut(args.optString("new"))
        }
        else -> "path: ${args.optString("path")}"
    }

@Composable
fun ToolConfirmDialog(p: PendingTool) {
    val ctx = LocalContext.current
    val name = p.call.name
    ScrimCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ToolIcon(name, AccentBlue, side = 17.dp)
            Spacer(Modifier.width(6.dp))
            Text(
                Tools.label(name),
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary,
            )
            Spacer(Modifier.width(8.dp))
            Tag(stringResource(p.route.labelRes))
            Spacer(Modifier.width(6.dp))
            // The single extreme tool gets a red badge, every other tool a warning badge
            if (p.risk == ToolRisk.EXTREME)
                Tag(stringResource(R.string.dh_extreme), DangerRed, DangerRedSoft)
            else Tag(stringResource(R.string.dh_high), WarnAmber, WarnAmberSoft)
        }
        Spacer(Modifier.height(4.dp))
        Text(name, fontSize = 11.sp, color = TextSecondary, fontFamily = FontFamily.Monospace)
        Spacer(Modifier.height(10.dp))
        Box(
            Modifier.fillMaxWidth()
                .weight(1f, fill = false)
                .heightIn(max = 300.dp)
                .liquidBg(RoundedCornerShape(12.dp), tint = SurfaceMuted)
                .padding(10.dp)
                .verticalScroll(glassScrollState()),
        ) {
            Text(
                argPreview(ctx, name, p.args),
                fontSize = 12.sp,
                color = TextPrimary,
                fontFamily = FontFamily.Monospace,
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(
                if (p.risk == ToolRisk.EXTREME) R.string.dh_extreme_msg else R.string.dh_high_msg
            ),
            fontSize = 11.sp,
            color = DangerRed,
        )
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (!p.alwaysAsk) {
                Text(
                    stringResource(R.string.dh_deny_forever),
                    fontSize = 12.sp,
                    color = TextSecondary,
                    modifier =
                        Modifier.weight(1f)
                            .liquidBg(RoundedCornerShape(10.dp), tint = SurfaceMuted)
                            .tap { Agent.resolve(false, true) }
                            .padding(vertical = 11.dp),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
            Text(
                stringResource(R.string.dh_deny),
                fontSize = 12.sp,
                color = DangerRed,
                modifier =
                    Modifier.weight(1f)
                        .background(DangerRedSoft, RoundedCornerShape(10.dp))
                        .tap { Agent.resolve(false, false) }
                        .padding(vertical = 11.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
            if (!p.alwaysAsk) {
                Text(
                    stringResource(R.string.dh_allow_forever),
                    fontSize = 12.sp,
                    color = TextSecondary,
                    modifier =
                        Modifier.weight(1f)
                            .liquidBg(RoundedCornerShape(10.dp), tint = SurfaceMuted)
                            .tap { Agent.resolve(true, true) }
                            .padding(vertical = 11.dp),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
            Text(
                stringResource(R.string.dh_allow),
                fontSize = 12.sp,
                color = OnAccent,
                modifier =
                    Modifier.weight(1f)
                        .liquidBg(RoundedCornerShape(10.dp), tint = AccentBlue)
                        .tap { Agent.resolve(true, false) }
                        .padding(vertical = 11.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            stringResource(if (p.alwaysAsk) R.string.dh_always_tip else R.string.dh_policy_tip),
            fontSize = 10.sp,
            color = TextSecondary,
        )
    }
}

@Composable
fun PermNoticeDialog(
    missing: List<String>,
    onRetry: () -> Unit,
    onSettings: () -> Unit,
    onClose: () -> Unit,
) {
    val ctx = LocalContext.current
    ScrimCard {
        Text(
            stringResource(R.string.dh_perm_title),
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary,
        )
        Spacer(Modifier.height(8.dp))
        Box(
            Modifier.fillMaxWidth()
                .heightIn(max = 200.dp)
                .liquidBg(RoundedCornerShape(12.dp), tint = SurfaceMuted)
                .padding(10.dp)
                .verticalScroll(glassScrollState()),
        ) {
            Column {
                missing.forEach { p ->
                    Text("· " + Perms.label(ctx, p), fontSize = 12.sp, color = TextPrimary)
                    Spacer(Modifier.height(3.dp))
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            stringResource(R.string.dh_perm_body),
            fontSize = 11.sp,
            color = DangerRed,
        )
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                stringResource(R.string.dh_perm_later),
                fontSize = 12.sp,
                color = TextSecondary,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier =
                    Modifier.weight(1f)
                        .liquidBg(RoundedCornerShape(10.dp), tint = SurfaceMuted)
                        .tap { onClose() }
                        .padding(vertical = 11.dp),
            )
            Text(
                stringResource(R.string.dh_perm_again),
                fontSize = 12.sp,
                color = AccentBlue,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier =
                    Modifier.weight(1f)
                        .liquidBg(RoundedCornerShape(10.dp), tint = AccentBlueSoft)
                        .tap { onRetry() }
                        .padding(vertical = 11.dp),
            )
            Text(
                stringResource(R.string.dh_perm_settings),
                fontSize = 12.sp,
                color = OnAccent,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier =
                    Modifier.weight(1f)
                        .liquidBg(RoundedCornerShape(10.dp), tint = AccentBlue)
                        .tap { onSettings() }
                        .padding(vertical = 11.dp),
            )
        }
    }
}

@Composable
fun SimpleDialog(title: String, body: String, onClose: () -> Unit) {
    ScrimCard(onDismiss = onClose) {
        Text(title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
        Spacer(Modifier.height(8.dp))
        Box(
            Modifier.fillMaxWidth()
                .weight(1f, fill = false)
                .heightIn(max = 360.dp)
                .liquidBg(RoundedCornerShape(12.dp), tint = SurfaceMuted)
                .padding(10.dp)
                .verticalScroll(glassScrollState()),
        ) {
            Text(body, fontSize = 12.sp, color = TextPrimary)
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Text(
                stringResource(R.string.dh_close),
                fontSize = 13.sp,
                color = TextPrimary,
                modifier =
                    Modifier.liquidBg(RoundedCornerShape(10.dp), tint = SurfaceMuted)
                        .tap { onClose() }
                        .padding(horizontal = 18.dp, vertical = 9.dp),
            )
        }
    }
}