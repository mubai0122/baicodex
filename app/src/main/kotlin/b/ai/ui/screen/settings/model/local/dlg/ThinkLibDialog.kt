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
 * One time prompt that offers to replace the stored thinking rule set with the shipped one.
 *
 * The banner scrolls fifteen vendor logos from right to left in an endless loop, so the card reads
 * as "the model library grew" without spelling it out. The checkbox mirrors the old answer of this
 * dialog: unticked the left button says later, ticked it says this version will not ask again.
 * Picking update runs a short bar sweep and then reports how many built in rules are in place.
 */

package b.ai.ui.screen.settings.model.local.dlg

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.R
import b.ai.ui.dialog.ScrimCard
import b.ai.ui.glass.fx.liquidBg
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.OnAccent
import b.ai.ui.theme.SurfaceMuted
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.widget.base.IcTick
import b.ai.ui.widget.base.tap

// Fifteen vendor logos, taken from the bundled art so the strip never waits on the network
private val LIB_LOGOS: List<Int> =
    listOf(
        R.drawable.new_ui_provider_logo_deepseek,
        R.drawable.new_ui_provider_logo_openai,
        R.drawable.new_ui_provider_logo_anthropic,
        R.drawable.new_ui_model_logo_gemini,
        R.drawable.new_ui_model_logo_qwen,
        R.drawable.new_ui_model_logo_chatglm,
        R.drawable.new_ui_provider_logo_kimi,
        R.drawable.new_ui_model_logo_doubao,
        R.drawable.new_ui_provider_logo_mimo,
        R.drawable.new_ui_provider_logo_minimax,
        R.drawable.new_ui_model_logo_grok,
        R.drawable.new_ui_model_logo_mistral,
        R.drawable.new_ui_model_logo_hunyuan,
        R.drawable.new_ui_model_logo_zai,
        R.drawable.new_ui_provider_logo_bailian,
    )

internal const val LIB_LOGO_SIDE = 26

private const val LIB_LOGO_GAP = 14

private const val LIB_SCROLL_MS = 14_000

// Corner radius of the strip shell in dp
private const val LIB_RADIUS = 14

// Length of the update bar sweep in ms
private const val LIB_UPDATE_MS = 700

private const val STAGE_IDLE = 0

private const val STAGE_RUN = 1

private const val STAGE_DONE = 2

@Composable
fun ThinkLibDialog(onLater: (never: Boolean) -> Unit, onUpdate: () -> Int, onFinish: () -> Unit) {
    var never by remember { mutableStateOf(false) }
    var stage by remember { mutableIntStateOf(STAGE_IDLE) }
    var progress by remember { mutableFloatStateOf(0f) }
    var count by remember { mutableIntStateOf(0) }

    // The bar sweeps once while the stored table is dropped, then the result line reports how many
    // built in rules replaced it. The work runs after the sweep so a slow device still finishes
    // before the result shows
    LaunchedEffect(stage) {
        if (stage != STAGE_RUN) return@LaunchedEffect
        val sweep = Animatable(0f)
        sweep.animateTo(1f, tween(LIB_UPDATE_MS, easing = LinearEasing)) { progress = value }
        count = runCatching { onUpdate() }.getOrDefault(0)
        stage = STAGE_DONE
    }

    // Dismissing by the scrim is only offered while the card is idle, the progress and the result
    // screens need the buttons
    ScrimCard(onDismiss = if (stage == STAGE_IDLE) ({ onLater(never) }) else null) {
        ThinkLibBanner()
        Spacer(Modifier.height(14.dp))
        Text(
            stringResource(R.string.think_lib_t),
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary,
        )
        Spacer(Modifier.height(6.dp))
        if (stage == STAGE_IDLE) {
            Text(
                stringResource(R.string.think_lib_body),
                fontSize = 12.sp,
                color = TextSecondary,
                lineHeight = 18.sp,
            )
            Spacer(Modifier.height(14.dp))
            Row(
                Modifier.fillMaxWidth().tap { never = !never },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(16.dp)
                        .liquidBg(
                            RoundedCornerShape(5.dp),
                            tint = if (never) AccentBlue else SurfaceMuted,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (never) IcTick(OnAccent, 10.dp)
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    stringResource(R.string.think_lib_never),
                    fontSize = 11.sp,
                    color = TextSecondary,
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ThinkLibButton(
                    text =
                        stringResource(
                            if (never) R.string.think_lib_mute else R.string.think_lib_later
                        ),
                    primary = false,
                    modifier = Modifier.weight(1f),
                ) { onLater(never) }
                ThinkLibButton(
                    text = stringResource(R.string.think_lib_update),
                    primary = true,
                    modifier = Modifier.weight(1f),
                ) { stage = STAGE_RUN }
            }
        } else {
            Text(
                when {
                    stage == STAGE_RUN -> stringResource(R.string.think_lib_running)
                    // Zero only comes back when the restore itself threw, so it reads as a failure
                    count <= 0 -> stringResource(R.string.think_lib_fail)
                    else -> stringResource(R.string.think_lib_done, count)
                },
                fontSize = 12.sp,
                color = TextSecondary,
                lineHeight = 18.sp,
            )
            Spacer(Modifier.height(12.dp))
            ThinkLibProgress(progress)
            Spacer(Modifier.height(14.dp))
            if (stage == STAGE_DONE) {
                ThinkLibButton(
                    text = stringResource(R.string.think_lib_finish),
                    primary = true,
                    modifier = Modifier.fillMaxWidth(),
                ) { onFinish() }
            } else {
                Spacer(Modifier.height(38.dp))
            }
        }
    }
}

// Progress bar of the update step, the track uses the same muted fill as the buttons
@Composable
private fun ThinkLibProgress(progress: Float) {
    Box(
        Modifier.fillMaxWidth()
            .height(6.dp)
            .clip(RoundedCornerShape(3.dp))
            .liquidBg(RoundedCornerShape(3.dp), tint = SurfaceMuted),
    ) {
        Box(
            Modifier.fillMaxWidth(progress.coerceIn(0f, 1f))
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .liquidBg(RoundedCornerShape(3.dp), tint = AccentBlue),
        )
    }
}

// Round button text: both labels are short enough to stay on one line, and singleLine keeps a
// large font scale from wrapping them into two rows
@Composable
private fun ThinkLibButton(
    text: String,
    primary: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier
            .liquidBg(RoundedCornerShape(10.dp), tint = if (primary) AccentBlue else SurfaceMuted)
            .tap { onClick() }
            .padding(horizontal = 10.dp, vertical = 11.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            fontSize = 13.sp,
            color = if (primary) OnAccent else TextPrimary,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

// Endless right to left strip: two copies of the list are laid out unbounded, and the offset wraps
// at one list width so the seam is never visible and the loop runs forever
@Composable
private fun ThinkLibBanner() {
    val t = rememberInfiniteTransition(label = "thinkLibStrip")
    // Read as a state object so the shift happens in the draw phase, one layer update per frame
    // instead of a recomposition per frame
    val phase =
        t.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec =
                infiniteRepeatable(
                    tween(LIB_SCROLL_MS, easing = LinearEasing),
                    RepeatMode.Restart,
                ),
            label = "thinkLibPhase",
        )
    val stepPx = with(LocalDensity.current) { (LIB_LOGO_SIDE + LIB_LOGO_GAP).dp.toPx() }
    val loopPx = stepPx * LIB_LOGOS.size
    Box(
        Modifier.fillMaxWidth()
            .height((LIB_LOGO_SIDE + 12).dp)
            .clip(RoundedCornerShape(LIB_RADIUS.dp))
            .liquidBg(RoundedCornerShape(LIB_RADIUS.dp), tint = SurfaceMuted),
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(
            Modifier
                // Unbounded width keeps the second copy from being squeezed to zero inside the
                // narrow box, which is what made the strip run out after one pass. Start alignment
                // pins the strip to the left edge so the shift below starts at zero
                .wrapContentWidth(align = Alignment.Start, unbounded = true)
                .graphicsLayer {
                    // Wrap the offset at one list width, the second copy is already behind it
                    translationX = -((phase.value * loopPx) % loopPx)
                },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(LIB_LOGO_GAP.dp),
        ) {
            // Two copies make the strip loop without an empty gap at the seam
            repeat(2) {
                LIB_LOGOS.forEach { res ->
                    Image(
                        painterResource(res),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier =
                            Modifier.size(LIB_LOGO_SIDE.dp)
                                .clip(RoundedCornerShape(7.dp)),
                    )
                }
            }
        }
    }
}