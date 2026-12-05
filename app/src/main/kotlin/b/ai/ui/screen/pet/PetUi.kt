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

package b.ai.ui.screen.pet
import b.ai.ui.dialog.ScrimCard
import b.ai.ui.widget.GhostButton
import b.ai.ui.widget.PrimaryButton
import b.ai.net.api.llm.text

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.R
import b.ai.core.cfg.app.Cfg
import b.ai.core.pet.say.PetSay
import b.ai.core.pet.sound.PetSound
import b.ai.ui.theme.BorderGray
import b.ai.ui.theme.SurfaceWhite
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import b.ai.ui.theme.OnAccent
import b.ai.ui.theme.PetBubbleDark

/** 首次进入的桌宠引导：图 + 两句说明 + 去设置，看过写 petSeen */
@Composable
fun PetIntroDialog(onClose: () -> Unit, onOpen: () -> Unit = {}) {
    ScrimCard(onDismiss = onClose) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            val t = rememberInfiniteTransition(label = "petIntroFloat")
            val dy by t.animateFloat(
                initialValue = 0f,
                targetValue = -6f,
                animationSpec = infiniteRepeatable(tween(1400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
                label = "petIntroDy"
            )
            Image(
                painterResource(R.drawable.whale),
                contentDescription = null,
                modifier = Modifier.size(96.dp).graphicsLayer { translationY = dy }
            )
            Spacer(Modifier.height(10.dp))
            Text(
                stringResource(R.string.pet_intro_t),
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary
            )
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.pet_intro_body), fontSize = 12.sp, color = TextSecondary)
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                GhostButton(stringResource(R.string.pet_intro_later)) { onClose() }
                Spacer(Modifier.width(10.dp))
                PrimaryButton(stringResource(R.string.pet_intro_on)) {
                    Cfg.petOn = true
                    onOpen()
                }
            }
        }
    }
} //桌宠引导

/** 1.7.0 的引导：只讲全新的模型配置，看过写 petModelTip 永不再弹 */
@Composable
fun ModelIntroDialog(onClose: () -> Unit) {
    ScrimCard(onDismiss = onClose) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Image(
                painterResource(R.drawable.whale),
                contentDescription = null,
                modifier = Modifier.size(76.dp)
            )
            Spacer(Modifier.height(10.dp))
            Text(
                stringResource(R.string.model_intro_t),
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary
            )
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.model_intro_body),
                fontSize = 12.sp,
                color = TextSecondary,
                lineHeight = 18.sp
            )
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                PrimaryButton(stringResource(R.string.model_intro_ok)) { onClose() }
            }
        }
    }
} //新模型配置引导

/** 桌宠配置版本号：Cfg 是普通字段不是 Compose State，改配置后靠它触发重组 */
val petVer = mutableStateOf(0)

/** 应用内那只桌宠：只在「仅应用内展示」时出现，位置固定，弹跳与缓动都做在图片自己身上 */
@Composable
fun PetInApp(modifier: Modifier = Modifier) {
    key(petVer.value) { //配置改了就整块重新组一遍
    PetInAppBody(modifier)
    }
} //应用内桌宠外壳

@Composable
private fun PetInAppBody(modifier: Modifier = Modifier) {
    if (!Cfg.petOn || Cfg.petGlobal) return
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val ms = if (Cfg.petFloatMs < 400) 400 else Cfg.petFloatMs
    val amp = -(Cfg.petFloatAmp.toFloat() * 3f)
    //桌宠浮动不用 rememberInfiniteTransition：它跟着屏幕刷新率每帧写一次状态，
    //实测一只飘着的桌宠能让整页每秒重绘 160 帧（把桌宠关掉，5 秒内是 0 帧），
    //玻璃卡片和底栏就跟着每帧重算一遍。这里按 30fps 节流、位置取整到像素，帧数砍到三分之一，看着一样顺
    var dy by remember { mutableStateOf(0f) }
    LaunchedEffect(Cfg.petFloat, ms, amp) {
        if (!Cfg.petFloat || amp == 0f) {
            dy = 0f
            return@LaunchedEffect
        }
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                //30fps 就够：漂浮是慢动作，每两帧算一次肉眼看不出差别
                if (now - last >= 33_000_000L) {
                    last = now
                    val k = ((now / 1_000_000L) % (ms * 2L)) / ms.toFloat()
                    val tri = if (k <= 1f) k else 2f - k
                    //两头慢中间快的缓动，跟原来 FastOutSlowIn 的观感接近
                    val e = tri * tri * (3f - 2f * tri)
                    dy = Math.round(amp * e).toFloat()
                }
            }
        }
    }
    var say by remember { mutableStateOf("") }
    val jy = remember { Animatable(0f) }

    fun qBounce() {
        PetSound.boing(ctx, if (Cfg.petSound) Cfg.petSoundVol / 100f else 0f)
        if (!Cfg.petBounce) return
        scope.launch {
            jy.snapTo(0f)
            jy.animateTo(-Cfg.petBouncePct.toFloat() * 3f, tween(110, easing = FastOutSlowInEasing))
            jy.animateTo(0f, spring(dampingRatio = 0.42f, stiffness = 300f))
        }
    }

    val px = Cfg.petSize.dp
    Column(modifier, horizontalAlignment = Alignment.End) {
        if (say.isNotBlank()) {
            Text(
                say,
                fontSize = Cfg.petFont.sp,
                fontWeight = if (Cfg.petFontBold) FontWeight.Bold else FontWeight.Normal,
                color = if (Cfg.petBubbleDark) OnAccent else TextPrimary,
                modifier = Modifier
                    .padding(bottom = 4.dp)
                    .widthIn(max = Cfg.petBubbleW.dp)
                    .background(
                        if (Cfg.petBubbleDark) PetBubbleDark else SurfaceWhite,
                        RoundedCornerShape(Cfg.petBubbleR.dp)
                    )
                    .border(
                        if (Cfg.petBubbleDark) 0.dp else 1.dp,
                        if (Cfg.petBubbleDark) Color.Transparent else BorderGray,
                        RoundedCornerShape(Cfg.petBubbleR.dp)
                    )
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            )
        }
        Image(
            painterResource(R.drawable.whale),
            contentDescription = stringResource(R.string.pet_t),
            modifier = Modifier
                .size(px)
                .graphicsLayer {
                    translationY = dy + jy.value
                    alpha = Cfg.petAlpha / 100f
                    scaleX = if (Cfg.petFlip) -1f else 1f
                }
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = {
                            qBounce()
                            if (Cfg.petTalk) say = PetSay.next(ctx)
                        },
                        onDoubleTap = {
                            qBounce()
                            if (Cfg.petDblBal) PetSay.balance(ctx) { say = it }
                            else if (Cfg.petTalk) say = PetSay.next(ctx)
                        }
                    )
                }
        )
    }
    LaunchedEffect(say) {
        if (say.isNotBlank()) {
            delay(Cfg.petBubbleMs.toLong())
            say = ""
        }
    }
} //应用内桌宠

/** 桌宠默认全局展示，但没悬浮窗权限时先讲清再要权限 */
@Composable
fun PetPermAsk(onClose: () -> Unit, onGrant: () -> Unit, onOpen: () -> Unit) {
    ScrimCard(onDismiss = onClose) {
        Column(Modifier.fillMaxWidth()) {
            Text(
                stringResource(R.string.pet_t),
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary
            )
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.pet_need_perm), fontSize = 12.sp, color = TextSecondary)
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                GhostButton(stringResource(R.string.pet_intro_later)) { onClose() }
                Spacer(Modifier.width(8.dp))
                GhostButton(stringResource(R.string.pet_perm_go)) { onOpen() }
                Spacer(Modifier.width(8.dp))
                PrimaryButton(stringResource(R.string.pet_perm_auto)) { onGrant() }
            }
        }
    }
} //桌宠权限弹窗