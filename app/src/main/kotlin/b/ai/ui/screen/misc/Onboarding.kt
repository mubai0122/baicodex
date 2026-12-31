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

package b.ai.ui.screen.misc

import android.Manifest
import android.app.Activity
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ActivityCompat
import b.ai.R
import b.ai.core.cfg.app.Cfg
import b.ai.core.cfg.app.lang.Lang
import b.ai.core.model.chat.WorkMode
import b.ai.core.perm.Perms
import b.ai.core.plugin.skill.Workflows
import b.ai.device.shell.local.Linux
import b.ai.device.shell.local.LinuxMirror
import b.ai.device.shell.root.Root
import b.ai.device.shell.root.Shiz
import b.ai.device.sys.probe.Router
import b.ai.net.api.llm.text
import b.ai.net.doc.Consent
import b.ai.ui.dialog.Overlay
import b.ai.ui.dialog.ScrimCard
import b.ai.core.media.wall.TintPick
import b.ai.ui.glass.panel.LocalPanelBackdrop
import b.ai.ui.glass.panel.LocalPanelShadow
import b.ai.ui.glass.panel.capturePanelBackdrop
import b.ai.ui.glass.panel.pageBg
import b.ai.ui.glass.panel.rememberPanelBackdrop
import b.ai.ui.glass.fx.glassScrollState
import b.ai.ui.glass.fx.liquidBg
import b.ai.ui.screen.pref.PrefUi
import b.ai.ui.screen.settings.model.local.MirrorPickerDialog
import b.ai.ui.screen.settings.kit.CapSwitch
import b.ai.ui.screen.settings.ui.sec.FontPresets
import b.ai.ui.screen.settings.model.setup.ModelSetupPanel
import b.ai.ui.screen.settings.perm.a11y.A11yPermCard
import b.ai.ui.screen.settings.perm.PermList
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.BgGray
import b.ai.ui.theme.DangerRed
import b.ai.ui.theme.OkGreen
import b.ai.ui.theme.SurfaceMuted
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.widget.base.CardBox
import b.ai.ui.widget.base.ChoiceRow
import b.ai.ui.widget.base.CircleArrowButton
import b.ai.ui.widget.base.GhostButton
import b.ai.ui.widget.base.IcTick
import b.ai.ui.widget.base.PrimaryButton
import b.ai.ui.widget.base.tap
import b.ai.ui.widget.base.SelectField
import b.ai.ui.widget.view.fx.ShatterText
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box as BgBox
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun OnboardingScreen(onDone: () -> Unit) {

    var step by remember { mutableIntStateOf(ObFlow.clamp(Cfg.onboardStep)) }

    BackHandler(enabled = step >= 1) { step-- }
    var tick by remember { mutableIntStateOf(0) }

    var tosOk by remember { mutableStateOf(false) }
    val ctx = LocalContext.current
    var zwSupport by remember { mutableStateOf<Boolean?>(null) }
    var modeMsg by remember { mutableStateOf<String?>(null) }
    var modeOk by remember { mutableStateOf(false) }
    var showZwPrompt by remember { mutableStateOf(false) }

    var shizMsg by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(step) {
        if (Cfg.onboardStep != step) Cfg.onboardStep = step
    }

    LaunchedEffect(PrefUi.backToSetup) {
        if (!PrefUi.backToSetup) return@LaunchedEffect
        PrefUi.backToSetup = false
        if (step == ObFlow.MODEL) step = ObFlow.TOS
    }

    LaunchedEffect(tick) {
        zwSupport = withContext(Dispatchers.IO) { Router.probe() }
    }

    LaunchedEffect(step, tick) {
        if (step != ObFlow.MODE) return@LaunchedEffect
        modeMsg = null
        modeOk = false
        when (Cfg.workMode) {
            WorkMode.ROOT -> {
                val p = withContext(Dispatchers.IO) { Root.probe() }
                modeOk = p.ok
                modeMsg = p.desc
            }
            WorkMode.SHIZUKU -> {
                val p = withContext(Dispatchers.IO) { Shiz.probe(ctx) }
                modeOk = p.ok
                modeMsg = p.desc
            }
            WorkMode.NORMAL -> {
                modeOk = Cfg.zeroWidth && zwSupport == true
                modeMsg = ctx.getString(R.string.ob_normal_msg)
            }
        }
        if (Cfg.workMode == WorkMode.NORMAL && zwSupport == true && !Cfg.zeroWidth) {
            showZwPrompt = true
        }
    }

    DisposableEffect(showZwPrompt) {
        Overlay.active = showZwPrompt
        val dialog: (@Composable () -> Unit)? =
            if (showZwPrompt) {
                {
                    ZeroWidthDialog(
                        probeName = Router.probeName(ctx),
                        onClose = { showZwPrompt = false },
                        onEnable = {
                            Cfg.zeroWidth = true
                            showZwPrompt = false
                        },
                    )
                }
            } else null
        Overlay.content = dialog
        onDispose {
            Overlay.active = false
            Overlay.content = null
        }
    }

    val backdrop = rememberPanelBackdrop()
    val progress by
        animateFloatAsState(
            targetValue = ObFlow.percent(step),
            animationSpec = tween(220),
            label = "obProgress",
        )

    // The whole flow shares one captured page layer so every card blurs like the chat input box
    // The onboarding cards sit flat on the page, so the panel shadow stays off for the whole flow
    CompositionLocalProvider(
        LocalPanelBackdrop provides backdrop,
        LocalPanelShadow provides false,
    ) {
        Box(Modifier.fillMaxSize().background(BgGray)) {
            Column(
                Modifier.fillMaxSize()
                    .pageBg()
                    .capturePanelBackdrop(backdrop)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 18.dp)
                    .verticalScroll(glassScrollState()),
            ) {
                Spacer(Modifier.height(26.dp))
                Text("Baicodex", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                Text(stringResource(R.string.ob_sub), fontSize = 12.sp, color = TextSecondary)
                Spacer(Modifier.height(18.dp))

                if (ObFlow.inFlow(step)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            stringResource(ObFlow.titleRes(step)),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            stringResource(R.string.ob_step_fmt, step + 1, ObFlow.STEPS),
                            fontSize = 11.sp,
                            color = TextSecondary,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Box(
                        Modifier.fillMaxWidth()
                            .height(4.dp)
                            .liquidBg(RoundedCornerShape(2.dp), tint = SurfaceMuted, gate = 0.dp),
                    ) {
                        Box(
                            Modifier.fillMaxWidth(progress.coerceIn(0.03f, 1f))
                                .height(4.dp)
                                .liquidBg(RoundedCornerShape(2.dp), tint = AccentBlue, gate = 0.dp),
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                }

                AnimatedContent(
                    targetState = step,
                    transitionSpec = {
                        val fwd = targetState >= initialState
                        (slideInHorizontally(
                                animationSpec = spring(dampingRatio = 0.88f, stiffness = 420f),
                                initialOffsetX = { w -> if (fwd) w else -w },
                            ) + fadeIn(tween(160)))
                            .togetherWith(
                                slideOutHorizontally(
                                    animationSpec = tween(200),
                                    targetOffsetX = { w -> if (fwd) -w else w },
                                ) + fadeOut(tween(140)),
                            )
                    },
                    label = "obStep",
                ) { s ->
                    Box(Modifier.fillMaxWidth()) {
                        when (s) {
                            ObFlow.LANG -> StepLang()
                            ObFlow.LOOK -> StepLook()
                            ObFlow.MODE -> StepMode()
                            ObFlow.PERM ->
                                StepPermission(
                                    zwSupport = zwSupport,
                                    modeMsg = modeMsg,
                                    modeOk = modeOk,
                                    onRecheck = {
                                        Router.reset()
                                        tick++
                                    },
                                    onRequestShizuku = {
                                        shizMsg = null
                                        Shiz.ask { r ->
                                            when (r) {
                                                Shiz.Perm.GRANTED -> {
                                                    modeOk = true
                                                    modeMsg = ctx.getString(R.string.ob_shizuku_ok)
                                                }

                                                Shiz.Perm.NEVER_ASK ->
                                                    shizMsg = ctx.getString(R.string.shiz_manual)
                                                Shiz.Perm.NO_SERVICE ->
                                                    shizMsg = ctx.getString(R.string.shiz_no_service)
                                                Shiz.Perm.ERROR ->
                                                    shizMsg = ctx.getString(R.string.shiz_timeout)
                                                else -> shizMsg = ctx.getString(R.string.ob_shizuku_deny)
                                            }
                                        }
                                    },
                                    shizMsg = shizMsg,
                                    onOpenShizuku = { Shiz.openManager(ctx) },
                                )
                            ObFlow.GRANT -> StepGrant()
                            ObFlow.FLOW -> StepWorkflow()
                            ObFlow.ENV -> StepEnv()
                            ObFlow.MODEL ->
                                Column {
                                    CardBox { ModelSetupPanel() }
                                    Spacer(Modifier.height(12.dp))

                                    Row(
                                        Modifier.fillMaxWidth().tap { Cfg.noRate = !Cfg.noRate },
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Box(
                                            Modifier.size(15.dp)
                                                .liquidBg(
                                                    RoundedCornerShape(5.dp),
                                                    tint =
                                                        if (Cfg.noRate) AccentBlue else SurfaceMuted,
                                                ),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            if (Cfg.noRate) IcTick(Color.White, 9.dp)
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            stringResource(R.string.rate_off),
                                            fontSize = 10.sp,
                                            color = TextSecondary,
                                        )
                                    }
                                }
                            ObFlow.TOS -> TosBody(tosOk, { tosOk = it }, Modifier.height(320.dp))
                            else -> StepDone()
                        }
                    }
                }

                Spacer(Modifier.height(18.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (step > ObFlow.LANG) {
                        GhostButton(stringResource(R.string.ob_prev)) { step-- }
                        Spacer(Modifier.width(10.dp))
                    }
                    if (step == ObFlow.ENV) {
                        GhostButton(stringResource(R.string.ob_skip)) { step = ObFlow.MODEL }
                        Spacer(Modifier.width(10.dp))
                    }
                    if (step < ObFlow.TOS) {
                        CircleArrowButton(
                            enabled = ObFlow.canNext(step, Cfg.ready),
                            desc = stringResource(R.string.ob_next),
                        ) {
                            if (
                                ObFlow.opensPref(step, Cfg.ready, Cfg.prefDone, Cfg.prefNever)
                            ) {
                                PrefUi.openFromSetup()
                            } else step++
                        }
                    } else if (step == ObFlow.TOS) {
                        PrimaryButton(
                            text = stringResource(R.string.tos_agree),
                            enabled = tosOk,
                        ) {
                            Cfg.tosAgreed = Tos.version()
                            Consent.reportIfNeeded()
                            step++
                        }
                    } else {
                        PrimaryButton(
                            text = stringResource(R.string.ob_done_btn),
                            enabled = true,
                        ) {
                            Cfg.onboardStep = 0
                            Cfg.onboarded = true
                            onDone()
                        }
                    }
                }
                Spacer(Modifier.height(28.dp))
            }
        }
    }
}

@Composable
private fun ZeroWidthDialog(probeName: String, onClose: () -> Unit, onEnable: () -> Unit) {
    ScrimCard {
        Text(
            stringResource(R.string.ob_zw_title),
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            stringResource(R.string.ob_zw_body, probeName),
            fontSize = 12.sp,
            color = TextSecondary,
        )
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            GhostButton(stringResource(R.string.ob_zw_later)) { onClose() }
            Spacer(Modifier.width(10.dp))
            PrimaryButton(stringResource(R.string.ob_zw_enable)) { onEnable() }
        }
    }
}

@Composable
private fun StepLang() {
    val act = LocalContext.current as? Activity
    CardBox {
        Lang.options.forEach { (code, label) ->
            ChoiceRow(
                label,
                if (code.isBlank()) stringResource(R.string.ob_lang_follow) else null,
                Cfg.lang == code,
            ) {
                if (Cfg.lang == code) return@ChoiceRow
                Cfg.lang = code

                act?.recreate()
            }
        }
    }
}

@Composable
private fun StepMode() {
    CardBox {
        WorkMode.entries.forEach { m ->
            ChoiceRow(stringResource(m.labelRes), stringResource(m.descRes), Cfg.workMode == m) {
                Cfg.workMode = m
            }
        }
    }
}

@Composable
private fun StepLook() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    Column {
        Text(
            stringResource(R.string.ob_look_sub),
            fontSize = 12.sp,
            color = TextSecondary,
        )
        Spacer(Modifier.height(12.dp))
        CardBox {
            CapSwitch(
                stringResource(R.string.tx_walltint_t),
                if (Cfg.wallTint) stringResource(R.string.tx_walltint_on)
                else stringResource(R.string.tx_walltint_off),
                Cfg.wallTint,
            ) { on ->
                Cfg.wallTint = on
                if (on) {
                    // Picking the seed right away makes the rest of the flow show the real tint
                    scope.launch {
                        val seed = withContext(Dispatchers.IO) { TintPick.refresh(ctx) }
                        if (seed == 0) {
                            Cfg.wallTint = false
                            Toast.makeText(ctx, R.string.tx_walltint_fail, Toast.LENGTH_SHORT)
                                .show()
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        CardBox {
            SelectField(
                label = stringResource(R.string.se_030),
                value =
                    when (Cfg.darkTheme) {
                        1 -> stringResource(R.string.se_188)
                        2 -> stringResource(R.string.se_189)
                        else -> stringResource(R.string.se_187)
                    },
                options = listOf(0, 1, 2),
                optionLabel = {
                    when (it) {
                        1 -> stringResource(R.string.se_188)
                        2 -> stringResource(R.string.se_189)
                        else -> stringResource(R.string.se_187)
                    }
                },
                isSelected = { Cfg.darkTheme == it },
                onSelect = { Cfg.darkTheme = it },
            )
            Spacer(Modifier.height(8.dp))
            SelectField(
                label = stringResource(R.string.se_032),
                value =
                    FontPresets.firstOrNull { kotlin.math.abs(Cfg.fontScale - it.second) < 0.01f }
                        ?.let { stringResource(it.first) } ?: stringResource(R.string.se_164),
                options = FontPresets.map { it.second },
                optionLabel = { v -> stringResource(FontPresets.first { it.second == v }.first) },
                isSelected = { kotlin.math.abs(Cfg.fontScale - it) < 0.01f },
                onSelect = { Cfg.fontScale = it },
            )
        }
        Spacer(Modifier.height(12.dp))
        Text(
            stringResource(R.string.ob_look_min),
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary,
        )
        Spacer(Modifier.height(8.dp))
        CardBox {
            CapSwitch(
                stringResource(R.string.se_min_bar),
                stringResource(R.string.se_min_bar_d),
                Cfg.uiMinimalBar,
            ) {
                Cfg.uiMinimalBar = it
            }
            Spacer(Modifier.height(8.dp))
            CapSwitch(
                stringResource(R.string.se_min_input),
                stringResource(R.string.se_min_input_d),
                Cfg.uiMinimalInput,
            ) {
                Cfg.uiMinimalInput = it
            }
            Spacer(Modifier.height(8.dp))
            CapSwitch(
                stringResource(R.string.se_min_home),
                stringResource(R.string.se_min_home_d),
                Cfg.uiMinimalHome,
            ) {
                Cfg.uiMinimalHome = it
            }
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.se_min_note), fontSize = 10.sp, color = TextSecondary)
        }
        Spacer(Modifier.height(12.dp))
        CardBox {
            CapSwitch(
                stringResource(R.string.se_171),
                stringResource(R.string.se_172),
                Cfg.showAvatar,
            ) { on ->
                Cfg.avatarOn = on
                Cfg.noAvatar = !on
            }
            Spacer(Modifier.height(8.dp))
            CapSwitch(
                stringResource(R.string.se_haptic_switch),
                stringResource(R.string.se_haptic_switch_d),
                Cfg.hapticSwitch,
            ) {
                Cfg.hapticSwitch = it
            }
        }
    }
}

@Composable
private fun StepGrant() {
    val ctx = LocalContext.current

    var autoOpened by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!autoOpened && Build.VERSION.SDK_INT >= 30 && !Perms.allFiles()) {
            autoOpened = true
            Perms.openAllFiles(ctx)
        }
    }

    CardBox { PermList() }
}

@Composable
private fun StepPermission(
    zwSupport: Boolean?,
    modeMsg: String?,
    modeOk: Boolean,
    onRecheck: () -> Unit,
    onRequestShizuku: () -> Unit,
    shizMsg: String?,
    onOpenShizuku: () -> Unit,
) {
    val ctx = LocalContext.current
    CardBox {
        Text(
            stringResource(R.string.ob2_mode_fmt, stringResource(Cfg.workMode.labelRes)),
            fontSize = 14.sp,
            color = TextPrimary,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            modeMsg ?: stringResource(R.string.ob2_detecting),
            fontSize = 12.sp,
            color = if (modeMsg == null) TextSecondary else if (modeOk) OkGreen else DangerRed,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            stringResource(R.string.ob2_zero_pre) +
                when (zwSupport) {
                    null -> stringResource(R.string.ob2_detecting)
                    true -> stringResource(R.string.ob2_zero_yes, Router.probeName(ctx))
                    false -> stringResource(R.string.ob2_zero_no)
                },
            fontSize = 12.sp,
            color = TextPrimary,
        )
        Spacer(Modifier.height(12.dp))
        Row {
            GhostButton(stringResource(R.string.ob2_recheck)) { onRecheck() }
            if (Cfg.workMode == WorkMode.SHIZUKU) {
                Spacer(Modifier.width(10.dp))
                GhostButton(stringResource(R.string.ob2_shiz)) { onRequestShizuku() }
            }
            if (Cfg.workMode == WorkMode.NORMAL && Build.VERSION.SDK_INT <= 32) {
                Spacer(Modifier.width(10.dp))
                GhostButton(stringResource(R.string.ob2_storage)) {
                    val act = ctx as? Activity ?: return@GhostButton
                    val perms =
                        if (Build.VERSION.SDK_INT <= 29) {
                            arrayOf(
                                Manifest.permission.READ_EXTERNAL_STORAGE,
                                Manifest.permission.WRITE_EXTERNAL_STORAGE,
                            )
                        } else {
                            arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
                        }
                    ActivityCompat.requestPermissions(act, perms, 1001)
                }
            }
        }
        if (shizMsg != null) {
            Spacer(Modifier.height(8.dp))
            Text(shizMsg, fontSize = 11.sp, color = DangerRed)
            Spacer(Modifier.height(8.dp))
            GhostButton(stringResource(R.string.shiz_open_app)) { onOpenShizuku() }
        }
        Spacer(Modifier.height(14.dp))

        A11yPermCard(stringResource(R.string.b4_onboard_a11y))
    }
}

@Composable
private fun StepWorkflow() {
    CardBox {
        Workflows.all.forEach { (id, label) ->
            ChoiceRow(label, stringResource(R.string.ob2_mode_d), Cfg.workflow == id) {
                Cfg.workflow = id
            }
        }
    }
}

@Composable
private fun StepEnv() {
    var busy by remember { mutableStateOf(false) }
    var ready by remember { mutableStateOf(Linux.installed()) }
    var log by remember { mutableStateOf("") }
    var self by remember { mutableStateOf("") }
    var showMirror by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val canRun = Linux.canRun()
    CardBox {
        Text(stringResource(R.string.ob2_linux_q), fontSize = 14.sp, color = TextPrimary)
        Spacer(Modifier.height(6.dp))
        Text(
            stringResource(R.string.ob2_linux_d),
            fontSize = 12.sp,
            color = TextSecondary,
        )
        if (!canRun) {
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.ob2_linux_warn, stringResource(Cfg.workMode.labelRes)),
                fontSize = 12.sp,
                color = DangerRed,
            )
        }
        Spacer(Modifier.height(12.dp))
        Text(
            if (ready) stringResource(R.string.ob2_env_ok) else stringResource(R.string.ob2_env_no),
            fontSize = 12.sp,
            color = if (ready) OkGreen else TextSecondary,
        )
        Spacer(Modifier.height(10.dp))
        Row {
            PrimaryButton(
                text =
                    if (busy) stringResource(R.string.ob2_installing)
                    else if (ready) stringResource(R.string.ob2_reinstall)
                    else stringResource(R.string.ob2_install),
                enabled = !busy && canRun,
            ) {
                if (busy) return@PrimaryButton
                busy = true
                log = ""
                self = ""
                scope.launch {
                    val ok =
                        withContext(Dispatchers.IO) {
                            Linux.install(force = ready) { line ->
                                log = (log + line + "\n").takeLast(1500)
                            }
                        }
                    busy = false
                    ready = ok && Linux.installed()
                    if (ready) self = withContext(Dispatchers.IO) { Linux.selfTest().out }
                }
            }
            if (ready && !busy) {
                Spacer(Modifier.width(10.dp))
                GhostButton(stringResource(R.string.ob2_selftest)) {
                    scope.launch { self = withContext(Dispatchers.IO) { Linux.selfTest().out } }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        val mLabel = run {
            val mid = Cfg.linuxMirrorNode
            if (mid.isBlank()) stringResource(R.string.tx_6d8aba37)
            else LinuxMirror.FALLBACK_NODES.firstOrNull { it.id == mid }?.name ?: mid
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.ob2_mirror_src), fontSize = 11.sp, color = TextSecondary)
            Spacer(Modifier.width(8.dp))
            Text(
                "$mLabel ▸",
                fontSize = 11.sp,
                color = AccentBlue,
                modifier = Modifier.tap { showMirror = true },
            )
        }
        if (showMirror) MirrorPickerDialog { showMirror = false }
        if (log.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(log, fontSize = 11.sp, color = TextSecondary, fontFamily = FontFamily.Monospace)
        }
        if (self.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(self, fontSize = 11.sp, color = TextPrimary, fontFamily = FontFamily.Monospace)
        }
    }
}

@Composable
private fun StepDone() {
    // A fresh seed per entry, so coming back to this step reshuffles the burst
    val replay = remember { Random.nextLong() }

    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(18.dp))
        ShatterText(
            text = stringResource(R.string.ob_done_title),
            fontSize = 24.sp,
            color = TextPrimary,
            fontWeight = FontWeight.Bold,
            replayKey = replay,
        )
        Spacer(Modifier.height(6.dp))
        ShatterText(
            text = stringResource(R.string.ob_done_sub),
            fontSize = 13.sp,
            color = TextSecondary,
            startDelayMs = 260,
            replayKey = replay,
        )
        Fireworks(Modifier.fillMaxWidth().height(320.dp))
    }
}

private class Spark(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val life: Float,
    val color: Color,
    val width: Float,
) {
    var age = 0f
    var px = x
    var py = y
}

private class Rocket(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val targetY: Float,
    val color: Color,
)

@Composable
private fun Fireworks(modifier: Modifier = Modifier) {
    val density = LocalDensity.current.density
    val rockets = remember { ArrayList<Rocket>() }
    val sparks = remember { ArrayList<Spark>() }
    val rnd = remember { Random(20260101) }
    val palette = remember {
        listOf(AccentBlue, OkGreen, DangerRed, Color(0xFFFFC542), Color(0xFF9C6BFF))
    }

    var canvas by remember { mutableStateOf(Size.Zero) }

    var tick by remember { mutableIntStateOf(0) }
    var lastFrame by remember { mutableLongStateOf(0L) }
    var nextLaunch by remember { mutableLongStateOf(0L) }

    LaunchedEffect(Unit) {
        while (true) {
            withFrameNanos { now ->
                val dt = if (lastFrame == 0L) 0f else ((now - lastFrame) / 1e9f).coerceAtMost(0.05f)
                lastFrame = now

                if (dt > 0f && canvas.width > 0f) {

                    if (now >= nextLaunch) {
                        nextLaunch = now + 750_000_000L
                        rockets +=
                            Rocket(
                                x = canvas.width * (0.18f + 0.64f * rnd.nextFloat()),
                                y = canvas.height * 1.02f,
                                vx = (rnd.nextFloat() - 0.5f) * canvas.width * 0.06f,
                                vy = -canvas.height * (0.9f + 0.25f * rnd.nextFloat()),
                                targetY = canvas.height * (0.1f + 0.28f * rnd.nextFloat()),
                                color = palette[rnd.nextInt(palette.size)],
                            )
                    }

                    val rit = rockets.iterator()
                    while (rit.hasNext()) {
                        val r = rit.next()
                        r.vy += 320f * dt
                        r.x += r.vx * dt
                        r.y += r.vy * dt
                        if (r.y <= r.targetY || r.vy >= -40f) {
                            explode(r, sparks, rnd, density, canvas)
                            rit.remove()
                        }
                    }

                    val sit = sparks.iterator()
                    while (sit.hasNext()) {
                        val sp = sit.next()
                        sp.age += dt
                        if (sp.age >= sp.life) {
                            sit.remove()
                            continue
                        }
                        sp.px = sp.x
                        sp.py = sp.y
                        val drag = 1f - 2.6f * dt
                        sp.vx *= drag
                        sp.vy = sp.vy * drag + 260f * dt
                        sp.x += sp.vx * dt
                        sp.y += sp.vy * dt
                    }
                    tick++
                }
            }
        }
    }

    Canvas(
        modifier.onSizeChanged { canvas = Size(it.width.toFloat(), it.height.toFloat()) },
    ) {
        val frameAlpha = 1f + tick * 0f

        for (r in rockets) {
            drawLine(
                color = r.color.copy(alpha = 0.55f),
                start = Offset(r.x - r.vx * 0.02f, r.y - r.vy * 0.02f),
                end = Offset(r.x, r.y),
                strokeWidth = 2.4f * density,
                cap = StrokeCap.Round,
            )
            drawCircle(r.color, radius = 1.8f * density, center = Offset(r.x, r.y))
        }

        for (sp in sparks) {
            val t = ((1f - sp.age / sp.life).coerceIn(0f, 1f)) * frameAlpha
            drawLine(
                color = sp.color.copy(alpha = t * 0.85f),
                start = Offset(sp.px, sp.py),
                end = Offset(sp.x, sp.y),
                strokeWidth = (0.8f + 1.6f * t) * sp.width,
                cap = StrokeCap.Round,
            )
            drawCircle(
                color = sp.color.copy(alpha = t),
                radius = sp.width * 0.9f * t + 0.4f * density,
                center = Offset(sp.x, sp.y),
            )
        }
    }
}

private fun explode(
    r: Rocket,
    sparks: ArrayList<Spark>,
    rnd: Random,
    density: Float,
    canvas: Size,
) {
    val base = canvas.width * 0.62f
    val outer = 26 + rnd.nextInt(8)
    val inner = 12 + rnd.nextInt(6)
    for (i in 0 until outer) {
        val a = (Math.PI * 2 * i / outer).toFloat() + rnd.nextFloat() * 0.12f
        val speed = base * (0.55f + 0.45f * rnd.nextFloat())
        sparks +=
            Spark(
                r.x,
                r.y,
                cos(a) * speed,
                sin(a) * speed,
                1.1f + rnd.nextFloat() * 0.6f,
                r.color,
                (1.6f + rnd.nextFloat() * 1.4f) * density,
            )
    }
    for (i in 0 until inner) {
        val a = (Math.PI * 2 * i / inner).toFloat() + rnd.nextFloat() * 0.3f
        val speed = base * (0.22f + 0.2f * rnd.nextFloat())
        sparks +=
            Spark(
                r.x,
                r.y,
                cos(a) * speed,
                sin(a) * speed,
                0.65f + rnd.nextFloat() * 0.4f,
                Color.White,
                (1.4f + rnd.nextFloat()) * density,
            )
    }
}