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
import b.ai.device.shell.root.Root
import b.ai.ui.dialog.Overlay
import b.ai.ui.dialog.ScrimCard
import b.ai.ui.glass.glassScrollState
import b.ai.ui.glass.liquidBg
import b.ai.ui.screen.settings.perm.A11yPermCard
import b.ai.ui.screen.settings.perm.PermList
import b.ai.ui.screen.settings.model.ModelSetupPanel
import b.ai.ui.dialog.HostInOverlay
import b.ai.ui.screen.settings.model.MirrorPickerDialog
import b.ai.ui.screen.settings.perm.SpecialPermCard
import b.ai.ui.widget.CardBox
import b.ai.ui.widget.ChoiceRow
import b.ai.ui.widget.CircleArrowButton
import b.ai.ui.widget.GhostButton
import b.ai.ui.widget.IcTick
import b.ai.ui.widget.PrimaryButton
import b.ai.ui.widget.tap
import b.ai.net.api.llm.text

import android.Manifest
import android.app.Activity
import android.os.Build
import androidx.compose.foundation.background
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.onSizeChanged
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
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
import b.ai.ui.screen.pref.PrefUi
import b.ai.core.cfg.app.Lang
import b.ai.core.perm.Perms
import b.ai.net.doc.Consent
import b.ai.core.model.chat.WorkMode
import b.ai.core.plugin.skill.Workflows
import b.ai.device.shell.local.Linux
import b.ai.device.shell.local.LinuxMirror
import b.ai.device.sys.probe.Router
import b.ai.device.shell.root.Shiz
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.DangerRed
import b.ai.ui.theme.OkGreen
import b.ai.ui.theme.SurfaceMuted
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import b.ai.App

/** 引导流程：语言 → 工作方式 → 权限检查（含零宽弹窗）→ 工作流 → 装环境（可跳过）→ API key（可跳过）→ 用户协议 */
@Composable
fun OnboardingScreen(onDone: () -> Unit) {
    // 步骤持久化在 Cfg 里：切语言重建 Activity、退到桌面被系统回收，都不会再被打回语言页
    var step by remember { mutableIntStateOf(Cfg.onboardStep.coerceIn(0, DONE)) }
    // 返回键逐步后退，第 0 步交回系统
    BackHandler(enabled = step >= 1) { step-- }
    var tick by remember { mutableIntStateOf(0) }
    //协议步的勾选：没勾就不给「同意并进入」
    var tosOk by remember { mutableStateOf(false) }
    val ctx = LocalContext.current
    var zwSupport by remember { mutableStateOf<Boolean?>(null) }
    var modeMsg by remember { mutableStateOf<String?>(null) }
    var modeOk by remember { mutableStateOf(false) }
    var showZwPrompt by remember { mutableStateOf(false) }
    // 中转站宣传页已下线，引导流程不再挂这块弹窗
    // var showVbai by remember { mutableStateOf(false) }
    var shizMsg by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(step) {
        //每次翻页都落盘：退出App/进程被杀后回来从这一页继续
        if (Cfg.onboardStep != step) Cfg.onboardStep = step
    }

    // A preference wizard opened from the API key step returns here; move on to the agreement
    LaunchedEffect(PrefUi.backToSetup) {
        if (!PrefUi.backToSetup) return@LaunchedEffect
        PrefUi.backToSetup = false
        if (step == 6) step = 7
    }

    LaunchedEffect(tick) {
        zwSupport = withContext(Dispatchers.IO) { Router.probe() }
    }

    LaunchedEffect(step, tick) {
        if (step != 2) return@LaunchedEffect
        modeMsg = null
        modeOk = false
        when (Cfg.workMode) {
            WorkMode.ROOT -> {
                val p = withContext(Dispatchers.IO) { Root.probe() }
                modeOk = p.ok
                modeMsg = p.desc
            } //root：探 su 二进制 + 真实申请授权
            WorkMode.SHIZUKU -> {
                val p = withContext(Dispatchers.IO) { Shiz.probe(ctx) }
                modeOk = p.ok
                modeMsg = p.desc
            } //Shizuku：binder + 授权状态
            WorkMode.NORMAL -> {
                modeOk = Cfg.zeroWidth && zwSupport == true
                modeMsg = ctx.getString(R.string.ob_normal_msg)
            }
        }
        if (Cfg.workMode == WorkMode.NORMAL && zwSupport == true && !Cfg.zeroWidth) {
            showZwPrompt = true
        }
    } //进入权限步骤时做真实检测

    DisposableEffect(showZwPrompt) {
        Overlay.active = showZwPrompt
        val dialog: (@Composable () -> Unit)? = if (showZwPrompt) {
            {
                ZeroWidthDialog(
                    probeName = Router.probeName(ctx),
                    onClose = { showZwPrompt = false },
                    onEnable = {
                        Cfg.zeroWidth = true
                        showZwPrompt = false
                    }
                )
            }
        } else null
        Overlay.content = dialog
        onDispose {
            Overlay.active = false
            Overlay.content = null
        }
    } //零宽弹窗挂到根弹窗层，卡片背后才能真正模糊

    //宣传页挂在根弹窗层：卡片背后能真正模糊，和设置页里的弹窗观感一致
    //中转站宣传页已下线，入口与弹窗一并注释
    //HostInOverlay(showVbai) {
    //    VbaiIntroCard(
    //        onDone = { _, _ ->
    //            vbaiWriteProfile()
    //            showVbai = false
    //        },
    //        onClose = { showVbai = false }
    //    )
    //}

    Column(
        Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 18.dp)
            .verticalScroll(glassScrollState())
    ) {
        Spacer(Modifier.height(28.dp))
        Text("Baicodex", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
        Text(stringResource(R.string.ob_sub), fontSize = 12.sp, color = TextSecondary)
        Spacer(Modifier.height(20.dp))
        // 完成页自带大标题，这行步骤说明在最后一步就不占了
        if (step < DONE) {
            Text(
                stringResource(
                    when (step) {
                        0 -> R.string.ob_step_lang
                        1 -> R.string.ob_step1
                        2 -> R.string.ob_step2
                        3 -> R.string.ob_step_grant
                        4 -> R.string.ob_step3
                        5 -> R.string.ob_step4
                        6 -> R.string.ob_step5
                        else -> R.string.ob_step_tos
                    }
                ),
                fontSize = 13.sp,
                color = TextSecondary
            )
            Spacer(Modifier.height(10.dp))
        }

//步骤切换的过渡：前进从右侧滑入、后退从左侧滑入，旧页反向淡出，方向感一致
        AnimatedContent(
            targetState = step,
            transitionSpec = {
                val fwd = targetState >= initialState
                (
                    slideInHorizontally(
                        animationSpec = spring(dampingRatio = 0.88f, stiffness = 420f),
                        initialOffsetX = { w -> if (fwd) w else -w }
                    ) + fadeIn(tween(160))
                ).togetherWith(
                    slideOutHorizontally(
                        animationSpec = tween(200),
                        targetOffsetX = { w -> if (fwd) -w else w }
                    ) + fadeOut(tween(140))
                )
            },
            label = "obStep"
        ) { s ->
            Box(Modifier.fillMaxWidth()) {
                when (s) {
                    0 -> StepLang()
                    1 -> StepMode()
                    2 -> StepPermission(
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

                                    Shiz.Perm.NEVER_ASK -> shizMsg = ctx.getString(R.string.shiz_manual)
                                    Shiz.Perm.NO_SERVICE -> shizMsg = ctx.getString(R.string.shiz_no_service)
                                    Shiz.Perm.ERROR -> shizMsg = ctx.getString(R.string.shiz_timeout)
                                    else -> shizMsg = ctx.getString(R.string.ob_shizuku_deny)
                                }
                            }
                        },
                        shizMsg = shizMsg,
                        onOpenShizuku = { Shiz.openManager(ctx) }
                    )
                    3 -> StepGrant()
                    4 -> StepWorkflow()
                    5 -> StepEnv()
                    6 -> Column {
                        // 中转站推荐卡已下线：这一步只剩自建供应商的模型配置表单
                        // CardBox {
                        //     Text(
                        //         stringResource(R.string.vb_rec_title),
                        //         fontSize = 14.sp,
                        //         color = TextPrimary
                        //     )
                        //     Text(
                        //         stringResource(R.string.vb_rec_body),
                        //         fontSize = 11.sp,
                        //         color = TextSecondary,
                        //         modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                        //     )
                        //     Spacer(Modifier.height(8.dp))
                        //     Row {
                        //         GhostButton(stringResource(R.string.vb_rec_btn), modifier = Modifier.height(36.dp)) {
                        //             showVbai = true
                        //         }
                        //     }
                        // }
                        // Spacer(Modifier.height(10.dp))
                        CardBox { ModelSetupPanel() }
                        Spacer(Modifier.height(12.dp))
                        //藏在最后一步的小开关：不想被评价弹窗打扰就勾这里
                        Row(
                            Modifier.fillMaxWidth().tap { Cfg.noRate = !Cfg.noRate },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                Modifier
                                    .size(15.dp)
                                    .liquidBg(RoundedCornerShape(5.dp), tint = if (Cfg.noRate) AccentBlue else SurfaceMuted),
                                contentAlignment = Alignment.Center
                            ) { if (Cfg.noRate) IcTick(Color.White, 9.dp) }
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.rate_off), fontSize = 10.sp, color = TextSecondary)
                        }
                    }
                    7 -> TosBody(tosOk, { tosOk = it }, Modifier.height(320.dp))
                    else -> StepDone()
                }
            }
        } //步骤内容 + 过渡动画

        Spacer(Modifier.height(18.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (step > 0) {
                GhostButton(stringResource(R.string.ob_prev)) { step-- }
                Spacer(Modifier.width(10.dp))
            }
            if (step == 6) {
                //跳过 API key 也要过协议，所以直接落到下一步
                GhostButton(stringResource(R.string.ob_skip)) { step = 7 }
                Spacer(Modifier.width(10.dp))
            }
            if (step < 7) {
                //「下一步」是圆形箭头：主操作只留一个圆，小屏也不挤
                CircleArrowButton(
                    enabled = step < 6 || Cfg.ready,
                    desc = stringResource(R.string.ob_next)
                ) {
                    // Right after a working model exists, offer the preference wizard once
                    if (step == 6 && Cfg.ready && !Cfg.prefDone && !Cfg.prefNever) {
                        PrefUi.openFromSetup()
                    } else step++
                }
            } else if (step == 7) {
                // 同意协议只是往前走一步，真正的收尾在完成页
                PrimaryButton(
                    text = stringResource(R.string.tos_agree),
                    enabled = tosOk
                ) {
                    Cfg.tosAgreed = Tos.version()
                    Consent.reportIfNeeded()
                    step++
                }
            } else {
                PrimaryButton(
                    text = stringResource(R.string.ob_done_btn),
                    enabled = true
                ) {
                    //先清进度标记再置完成位：下次冷启动才不会又回引导
                    Cfg.onboardStep = 0
                    Cfg.onboarded = true
                    onDone()
                }
            }
        }
        Spacer(Modifier.height(28.dp))
    }
}

@Composable
private fun ZeroWidthDialog(probeName: String, onClose: () -> Unit, onEnable: () -> Unit) {
    ScrimCard {
        Text(stringResource(R.string.ob_zw_title), fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
        Spacer(Modifier.height(6.dp))
        Text(
            stringResource(R.string.ob_zw_body, probeName),
            fontSize = 12.sp,
            color = TextSecondary
        )
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            GhostButton(stringResource(R.string.ob_zw_later)) { onClose() }
            Spacer(Modifier.width(10.dp))
            PrimaryButton(stringResource(R.string.ob_zw_enable)) { onEnable() }
        }
    }
} //零宽拓展弹窗

@Composable
private fun StepLang() {
    val act = LocalContext.current as? Activity
    CardBox {
        Lang.options.forEach { (code, label) ->
            //语言名用各自的语言写死，任何界面语言下都认得出自己那项
            ChoiceRow(
                label,
                if (code.isBlank()) stringResource(R.string.ob_lang_follow) else null,
                Cfg.lang == code
            ) {
                if (Cfg.lang == code) return@ChoiceRow
                Cfg.lang = code
                //换语言必须重建 Activity 才生效，重建后还停在这一步
                act?.recreate()
            }
        }
    }
} //语言选择

@Composable
private fun StepMode() {
    CardBox {
        WorkMode.entries.forEach { m ->
            ChoiceRow(stringResource(m.labelRes), stringResource(m.descRes), Cfg.workMode == m) { Cfg.workMode = m }
        }
    }
}

@Composable
private fun StepGrant() {
    val ctx = LocalContext.current
    //进入本步主动弹一次「所有文件访问」：Android 11+ 这个是特殊权限，只能跳系统页手动开
    var autoOpened by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!autoOpened && Build.VERSION.SDK_INT >= 30 && !Perms.allFiles()) {
            autoOpened = true
            Perms.openAllFiles(ctx)
        }
    }
    //权限清单只有一份实现：设置页和这里渲染的是同一个组件，不再各列一遍
    CardBox { PermList() }
} //权限授予步骤

@Composable
private fun StepPermission(
    zwSupport: Boolean?,
    modeMsg: String?,
    modeOk: Boolean,
    onRecheck: () -> Unit,
    onRequestShizuku: () -> Unit,
    shizMsg: String?,
    onOpenShizuku: () -> Unit
) {
    val ctx = LocalContext.current
    CardBox {
        Text(stringResource(R.string.ob2_mode_fmt, stringResource(Cfg.workMode.labelRes)), fontSize = 14.sp, color = TextPrimary)
        Spacer(Modifier.height(6.dp))
        Text(
            modeMsg ?: stringResource(R.string.ob2_detecting),
            fontSize = 12.sp,
            color = if (modeMsg == null) TextSecondary else if (modeOk) OkGreen else DangerRed
        )
        Spacer(Modifier.height(10.dp))
        Text(
            stringResource(R.string.ob2_zero_pre) + when (zwSupport) {
                null -> stringResource(R.string.ob2_detecting)
                true -> stringResource(R.string.ob2_zero_yes, Router.probeName(ctx))
                false -> stringResource(R.string.ob2_zero_no)
            },
            fontSize = 12.sp,
            color = TextPrimary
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
                    val perms = if (Build.VERSION.SDK_INT <= 29) {
                        arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.WRITE_EXTERNAL_STORAGE)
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
        //高权限模式下无障碍可以一键挂上，不必进系统页手点；具体条目统一在下一步的权限清单里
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
            color = TextSecondary
        )
        if (!canRun) {
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.ob2_linux_warn, stringResource(Cfg.workMode.labelRes)),
                fontSize = 12.sp,
                color = DangerRed
            )
        }
        Spacer(Modifier.height(12.dp))
        Text(
            if (ready) stringResource(R.string.ob2_env_ok) else stringResource(R.string.ob2_env_no),
            fontSize = 12.sp,
            color = if (ready) OkGreen else TextSecondary
        )
        Spacer(Modifier.height(10.dp))
        Row {
            PrimaryButton(
                text = if (busy) stringResource(R.string.ob2_installing) else if (ready) stringResource(R.string.ob2_reinstall) else stringResource(R.string.ob2_install),
                enabled = !busy && canRun
            ) {
                if (busy) return@PrimaryButton
                busy = true
                log = ""
                self = ""
                scope.launch {
                    val ok = withContext(Dispatchers.IO) {
                        //解包期间逐行回显，用户能看见卡在哪一步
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
        //镜像源：跟设置页同一个选择器，装环境前就能指定节点
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.ob2_mirror_src), fontSize = 11.sp, color = TextSecondary)
            Spacer(Modifier.width(8.dp))
            Text(
                "$mLabel ▸",
                fontSize = 11.sp,
                color = AccentBlue,
                modifier = Modifier.tap { showMirror = true }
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
} //装环境步骤：可选装内置 Ubuntu，不装直接下一步


/** 最后一步的序号：协议页之后是完成页 */
private const val DONE = 8

// 完成页：标题 + 烟花，按钮统一走底部栏
@Composable
private fun StepDone() {
    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(18.dp))
        Text(
            stringResource(R.string.ob_done_title),
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
        )
        Spacer(Modifier.height(6.dp))
        Text(stringResource(R.string.ob_done_sub), fontSize = 13.sp, color = TextSecondary)
        Fireworks(Modifier.fillMaxWidth().height(320.dp))
    }
}

// 烟花粒子：坐标与速度单位为像素，寿命按秒算；px/py 是上一帧位置，用来画拖尾线段
private class Spark(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val life: Float,
    val color: Color,
    val width: Float
) {
    var age = 0f
    var px = x
    var py = y
}

// 升空火箭：从屏幕底部往上冲，冲到 targetY 或速度耗尽就炸开
private class Rocket(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val targetY: Float,
    val color: Color
)

// 烟花特效：火箭升空 -> 到点炸开 -> 粒子带拖尾扩散下落，全程帧循环驱动。
// 粒子放在普通 ArrayList 里、只靠 tick 自增触发画布重绘，避免每帧改动快照列表带来的重组开销
@Composable
private fun Fireworks(modifier: Modifier = Modifier) {
    val density = LocalDensity.current.density
    val rockets = remember { ArrayList<Rocket>() }
    val sparks = remember { ArrayList<Spark>() }
    val rnd = remember { Random(20260101) }
    val palette = remember {
        listOf(AccentBlue, OkGreen, DangerRed, Color(0xFFFFC542), Color(0xFF9C6BFF))
    }
    // 画布尺寸在渲染后才有值，帧循环要等它拿到才发射
    var canvas by remember { mutableStateOf(Size.Zero) }
    // 帧计数：每帧自增一次，作为画布重绘的触发点
    var tick by remember { mutableIntStateOf(0) }
    var lastFrame by remember { mutableLongStateOf(0L) }
    var nextLaunch by remember { mutableLongStateOf(0L) }

    LaunchedEffect(Unit) {
        while (true) {
            withFrameNanos { now ->
                val dt = if (lastFrame == 0L) 0f else ((now - lastFrame) / 1e9f).coerceAtMost(0.05f)
                lastFrame = now

                if (dt > 0f && canvas.width > 0f) {
                    // 发射：每 750ms 一发，起飞点横向随机，爆点落在屏幕上部
                    if (now >= nextLaunch) {
                        nextLaunch = now + 750_000_000L
                        rockets += Rocket(
                            x = canvas.width * (0.18f + 0.64f * rnd.nextFloat()),
                            y = canvas.height * 1.02f,
                            vx = (rnd.nextFloat() - 0.5f) * canvas.width * 0.06f,
                            vy = -canvas.height * (0.9f + 0.25f * rnd.nextFloat()),
                            targetY = canvas.height * (0.1f + 0.28f * rnd.nextFloat()),
                            color = palette[rnd.nextInt(palette.size)]
                        )
                    }

                    // 推进火箭：往上减速，到点或失速就炸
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

                    // 推进粒子：空气阻力 + 重力，过期摘掉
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
        modifier.onSizeChanged { canvas = Size(it.width.toFloat(), it.height.toFloat()) }
    ) {
        // 读一下 tick 让画布每帧失效重绘；乘 0 只是为了让这个读取不被优化掉
        val frameAlpha = 1f + tick * 0f

        // 火箭：一小段尾迹加一颗亮头，看起来是一条上冲的光
        for (r in rockets) {
            drawLine(
                color = r.color.copy(alpha = 0.55f),
                start = Offset(r.x - r.vx * 0.02f, r.y - r.vy * 0.02f),
                end = Offset(r.x, r.y),
                strokeWidth = 2.4f * density,
                cap = StrokeCap.Round
            )
            drawCircle(r.color, radius = 1.8f * density, center = Offset(r.x, r.y))
        }

        // 粒子：上一帧位置到当前位置连一条渐细的线段，末端再压一颗小亮点
        for (sp in sparks) {
            val t = ((1f - sp.age / sp.life).coerceIn(0f, 1f)) * frameAlpha
            drawLine(
                color = sp.color.copy(alpha = t * 0.85f),
                start = Offset(sp.px, sp.py),
                end = Offset(sp.x, sp.y),
                strokeWidth = (0.8f + 1.6f * t) * sp.width,
                cap = StrokeCap.Round
            )
            drawCircle(
                color = sp.color.copy(alpha = t),
                radius = sp.width * 0.9f * t + 0.4f * density,
                center = Offset(sp.x, sp.y)
            )
        }
    }
}

// 炸开一簇：外层快、内层慢，另混几颗白热的芯，扩散才有层次
private fun explode(
    r: Rocket,
    sparks: ArrayList<Spark>,
    rnd: Random,
    density: Float,
    canvas: Size
) {
    val base = canvas.width * 0.62f
    val outer = 26 + rnd.nextInt(8)
    val inner = 12 + rnd.nextInt(6)
    for (i in 0 until outer) {
        val a = (Math.PI * 2 * i / outer).toFloat() + rnd.nextFloat() * 0.12f
        val speed = base * (0.55f + 0.45f * rnd.nextFloat())
        sparks += Spark(
            r.x, r.y,
            cos(a) * speed,
            sin(a) * speed,
            1.1f + rnd.nextFloat() * 0.6f,
            r.color,
            (1.6f + rnd.nextFloat() * 1.4f) * density
        )
    }
    for (i in 0 until inner) {
        val a = (Math.PI * 2 * i / inner).toFloat() + rnd.nextFloat() * 0.3f
        val speed = base * (0.22f + 0.2f * rnd.nextFloat())
        sparks += Spark(
            r.x, r.y,
            cos(a) * speed,
            sin(a) * speed,
            0.65f + rnd.nextFloat() * 0.4f,
            Color.White,
            (1.4f + rnd.nextFloat()) * density
        )
    }
}