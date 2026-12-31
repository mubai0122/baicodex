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

package b.ai.ui.dialog.sheet

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.App
import b.ai.R
import b.ai.agent.run.aux.ask.AskCheck
import b.ai.agent.run.aux.ask.AskVerdict
import b.ai.agent.run.aux.ask.AskView
import b.ai.ui.glass.fx.glassScrollState
import b.ai.ui.glass.fx.liquidBg
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.AccentBlueSoft
import b.ai.ui.theme.BorderGray
import b.ai.ui.theme.DangerRed
import b.ai.ui.theme.SurfaceMuted
import b.ai.ui.theme.SurfaceWhite
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.widget.base.GhostButton
import b.ai.ui.widget.base.PrimaryButton
import b.ai.ui.widget.base.tap
import b.ai.ui.dialog.ScrimCard

@Composable
private fun PickDot(on: Boolean) {
    Box(
        Modifier.size(18.dp)
            .liquidBg(CircleShape, tint = if (on) AccentBlue else SurfaceWhite)
            .border(1.5.dp, if (on) AccentBlue else BorderGray, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (on) {
            androidx.compose.material3.Icon(
                Icons.Filled.Check,
                contentDescription = null,
                tint = SurfaceWhite,
                modifier = Modifier.size(12.dp),
            )
        }
    }
}

internal object AskPage {

    fun answered(picked: List<Int>, custom: String): Boolean =
        picked.isNotEmpty() || custom.isNotBlank()
}

internal object AskPager {

    fun forward(from: Int, to: Int): Boolean = to >= from
}

internal data class SheetEdit(
    val page: Int,
    val picked: List<List<Int>>,
    val custom: List<String>,
    val customOn: List<Boolean>,
)

@Composable
fun AskSheet(
    view: AskView,
    onEdit:
        (
            page: Int,
            picked: List<List<Int>>,
            custom: List<String>,
            customOn: List<Boolean>,
        ) -> Unit =
        { _, _, _, _ ->
        },
    onSubmit: (answers: List<String>) -> Unit,
) {
    val qs = view.questions
    var page by remember(view.id) { mutableStateOf(view.page) }

    val picked =
        remember(view.id) {
            qs.mapIndexed { i, _ ->
                mutableStateListOf<Int>().apply { addAll(view.picked.getOrElse(i) { emptyList() }) }
            }
        }
    val custom =
        remember(view.id) {
            qs.mapIndexed { i, _ -> mutableStateOf(view.custom.getOrElse(i) { "" }) }
        }
    val customOn =
        remember(view.id) {
            qs.mapIndexed { i, _ -> mutableStateOf(view.customOn.getOrElse(i) { false }) }
        }

    if (qs.getOrNull(page) == null) return

    var warn by remember(view.id) { mutableStateOf(false) }

    LaunchedEffect(view.id) {
        snapshotFlow {
            SheetEdit(
                page,
                picked.map { it.toList() },
                custom.map { it.value },
                customOn.map { it.value },
            )
        }
            .collect { e -> onEdit(e.page, e.picked, e.custom, e.customOn) }
    }

    val answersNow: () -> List<String> = {
        qs.mapIndexed { i, q ->
            val labels = picked[i].sorted().mapNotNull { q.options.getOrNull(it) }
            val extra = custom[i].value.trim()
            when {
                labels.isNotEmpty() && extra.isNotEmpty() ->
                    labels.joinToString("、") + App.self.getString(R.string.b4_ask_extra) + extra
                labels.isNotEmpty() -> labels.joinToString("、")
                extra.isNotEmpty() -> extra
                else -> ""
            }
        }
    }

    val submit: () -> Unit = {
        val answers = answersNow()

        when (val verdict = AskCheck.check(qs, answers)) {
            is AskVerdict.Ok -> {
                warn = false
                onSubmit(answers)
            }
            is AskVerdict.Missing -> {
                warn = true
                page = verdict.index
            }
        }
    }

    BackHandler(enabled = true) { if (page > 0) page-- else submit() }

    ScrimCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.qa_title),
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary,
            )
            Spacer(Modifier.weight(1f))
            Row(
                Modifier.liquidBg(RoundedCornerShape(8.dp), tint = AccentBlueSoft)
                    .padding(horizontal = 8.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "‹ ${page + 1} / ${qs.size} ›",
                    fontSize = 11.sp,
                    color = AccentBlue,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
        if (qs.size > 1) {
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                qs.indices.forEach { k ->
                    val on = k == page
                    Box(
                        Modifier.size(26.dp)
                            .liquidBg(CircleShape, tint = if (on) AccentBlue else SurfaceMuted)
                            .border(1.dp, if (on) AccentBlue else BorderGray, CircleShape)
                            .tap { page = k },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            "${k + 1}",
                            fontSize = 11.sp,
                            color = if (on) SurfaceWhite else TextSecondary,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))

        AnimatedContent(
            targetState = page,
            modifier = Modifier.weight(1f, fill = false),
            transitionSpec = {
                val forward = AskPager.forward(initialState, targetState)
                val enter =
                    slideInHorizontally(tween(220)) { w -> if (forward) w / 3 else -(w / 3) } +
                        fadeIn(tween(180))
                val exit =
                    slideOutHorizontally(tween(220)) { w -> if (forward) -(w / 3) else w / 3 } +
                        fadeOut(tween(180))
                enter togetherWith exit
            },
            label = "askPage",
        ) { p ->
            val q = qs[p]
            Column(Modifier.fillMaxWidth()) {
                Text(q.title, fontSize = 14.sp, color = TextPrimary, fontWeight = FontWeight.Medium)

                if (q.must) {
                    Spacer(Modifier.height(3.dp))
                    Text(stringResource(R.string.qa_must), fontSize = 10.5.sp, color = DangerRed)
                }

                val curBlank = picked[p].isEmpty() && custom[p].value.isBlank()
                if (warn && curBlank) {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        if (p + 1 < qs.size) stringResource(R.string.qa_next_need)
                        else stringResource(R.string.qa_need),
                        fontSize = 10.5.sp,
                        color = DangerRed,
                    )
                }
                if (q.multi) {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        stringResource(R.string.qa_multi),
                        fontSize = 10.5.sp,
                        color = TextSecondary,
                    )
                }
                Spacer(Modifier.height(8.dp))
                Column(
                    Modifier.fillMaxWidth()
                        .heightIn(max = 320.dp)
                        .verticalScroll(glassScrollState()),
                ) {
                    q.options.forEachIndexed { i, opt ->
                        val on = picked[p].contains(i)
                        Row(
                            Modifier.fillMaxWidth()
                                .padding(vertical = 3.dp)
                                .liquidBg(
                                    RoundedCornerShape(12.dp),
                                    tint = if (on) AccentBlueSoft else SurfaceMuted,
                                )
                                .border(
                                    1.dp,
                                    if (on) AccentBlue else BorderGray,
                                    RoundedCornerShape(12.dp),
                                )
                                .tap {
                                    if (q.multi) {
                                        if (on) picked[p].remove(i) else picked[p].add(i)
                                    } else {
                                        picked[p].clear()
                                        picked[p].add(i)
                                        customOn[p].value = false
                                    }
                                }
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            PickDot(on)
                            Spacer(Modifier.width(9.dp))
                            Text(
                                ('A' + i).toString() + ". " + opt,
                                fontSize = 13.sp,
                                color = TextPrimary,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    if (q.other) {
                        val on = customOn[p].value
                        Row(
                            Modifier.fillMaxWidth()
                                .padding(vertical = 3.dp)
                                .liquidBg(
                                    RoundedCornerShape(12.dp),
                                    tint = if (on) AccentBlueSoft else SurfaceMuted,
                                )
                                .border(
                                    1.dp,
                                    if (on) AccentBlue else BorderGray,
                                    RoundedCornerShape(12.dp),
                                )
                                .tap {
                                    customOn[p].value = !on
                                    if (!on && !q.multi) picked[p].clear()
                                }
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            PickDot(on)
                            Spacer(Modifier.width(9.dp))
                            Text(
                                ('A' + q.options.size).toString() +
                                    ". " +
                                    stringResource(R.string.qa_other),
                                fontSize = 13.sp,
                                color = TextPrimary,
                            )
                        }
                        if (on) {
                            Box(
                                Modifier.fillMaxWidth()
                                    .padding(top = 6.dp)
                                    .liquidBg(RoundedCornerShape(10.dp))
                                    .border(1.dp, BorderGray, RoundedCornerShape(10.dp))
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                            ) {
                                if (custom[p].value.isEmpty()) {
                                    Text(
                                        stringResource(R.string.qa_hint),
                                        fontSize = 12.sp,
                                        color = TextSecondary,
                                    )
                                }
                                BasicTextField(
                                    value = custom[p].value,
                                    onValueChange = { custom[p].value = it },
                                    textStyle = TextStyle(fontSize = 13.sp, color = TextPrimary),
                                    cursorBrush = SolidColor(AccentBlue),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (page > 0) {
                GhostButton(stringResource(R.string.qa_prev), modifier = Modifier.height(40.dp)) {
                    page--
                }
                Spacer(Modifier.width(8.dp))
            }
            Spacer(Modifier.weight(1f))

            Text(
                stringResource(R.string.qa_skip),
                fontSize = 12.sp,
                color = TextSecondary,
                modifier =
                    Modifier.tap {
                            warn = false
                            if (page + 1 < qs.size) page++ else submit()
                        }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
            )
            Spacer(Modifier.width(4.dp))
            PrimaryButton(
                if (page + 1 < qs.size) stringResource(R.string.qa_next)
                else stringResource(R.string.qa_submit),
                modifier = Modifier.height(40.dp),
            ) {
                if (page + 1 < qs.size) {

                    if (AskPage.answered(picked[page], custom[page].value)) {
                        warn = false
                        page++
                    } else {
                        warn = true
                    }
                } else {
                    submit()
                }
            }
        }
    }
}
