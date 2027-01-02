/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:20
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.screen.chat.main.input

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.R
import b.ai.agent.run.Agent
import b.ai.core.cfg.app.Cfg
import b.ai.core.data.io.store.Pastes
import b.ai.net.api.llm.text
import b.ai.ui.glass.fx.glassScrollState
import b.ai.ui.glass.fx.liquidBg
import b.ai.ui.screen.chat.at.*
import b.ai.ui.screen.chat.dialog.*
import b.ai.ui.screen.chat.list.*
import b.ai.ui.screen.chat.list.diff.*
import b.ai.ui.screen.chat.list.fold.*
import b.ai.ui.screen.chat.sheet.*
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.BgGray
import b.ai.ui.theme.BorderGray
import b.ai.ui.theme.OnAccent
import b.ai.ui.theme.SurfaceMuted
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.widget.view.media.FileChips
import b.ai.ui.widget.base.IcClose
import b.ai.ui.widget.view.media.ImgThumbs
import b.ai.ui.widget.view.fx.LatticeLoader
import b.ai.ui.widget.view.fx.LatticeStatusDone
import b.ai.ui.widget.view.fx.LatticeStatusWorking
import b.ai.ui.widget.doc.md.MdText
import b.ai.ui.widget.base.tap
import kotlinx.coroutines.flow.collect
import b.ai.ui.screen.chat.main.menu.ThinkPreviewRiseDp
import b.ai.ui.screen.chat.main.menu.rememberThinkScroll
import b.ai.ui.screen.chat.main.menu.thinkPreviewOffset
import b.ai.ui.screen.chat.main.menu.thinkScrollSpec

internal fun pasteGuard(old: String, v: String, onFile: (String) -> Unit): String {
    val limit = Cfg.pasteLimit.coerceAtLeast(200)
    if (!Cfg.pasteToFile) return v
    if (v.length - old.length < limit) return v

    var p = 0
    val max = minOf(old.length, v.length)
    while (p < max && old[p] == v[p]) p++
    var s = 0
    while (s < max - p && old[old.length - 1 - s] == v[v.length - 1 - s]) s++
    val ins = v.substring(p, v.length - s)
    if (ins.length < limit) return v
    val path = Pastes.save(ins) ?: return v

    Pastes.keep(path)
    Pastes.purge()
    onFile(path)
    return v.substring(0, p) + v.substring(v.length - s)
}

@Composable
internal fun FullInputDialog(
    value: String,
    onChange: (String) -> Unit,
    onFile: (String) -> Unit = {},
    images: List<String>,
    files: List<String>,
    onRemoveImage: (String) -> Unit,
    onRemoveFile: (String) -> Unit,
    canSend: Boolean,
    onClose: () -> Unit,
    onSend: () -> Unit,
) {
    val fr = remember { FocusRequester() }

    LaunchedEffect(Unit) { runCatching { fr.requestFocus() } }

    Box(Modifier.fillMaxSize().background(BgGray).windowInsetsPadding(WindowInsets.safeDrawing)) {
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth()
                    .padding(start = 16.dp, end = 10.dp, top = 8.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(R.string.cs_fullscreen),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                )
                Spacer(Modifier.weight(1f))
                Text(
                    stringResource(R.string.cs_chars_unit, value.length),
                    fontSize = 10.sp,
                    color = TextSecondary,
                )
                Spacer(Modifier.width(8.dp))
                Box(
                    Modifier.size(28.dp).liquidBg(CircleShape, tint = SurfaceMuted).tap {
                        onClose()
                    },
                    contentAlignment = Alignment.Center,
                ) {
                    IcClose(TextSecondary, side = 12.dp)
                }
            }
            Column(
                Modifier.weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp)
                    .liquidBg(RoundedCornerShape(16.dp))
                    .border(1.dp, BorderGray, RoundedCornerShape(16.dp))
                    .padding(12.dp),
            ) {
                var tf by remember { mutableStateOf(TextFieldValue(value)) }
                val ext by rememberUpdatedState(value)
                LaunchedEffect(Unit) {
                    snapshotFlow { ext }
                        .collect { v ->
                            if (tf.text != v && tf.composition == null)
                                tf = TextFieldValue(v, TextRange(v.length))
                        }
                }
                BasicTextField(
                    value = tf,
                    onValueChange = { v ->
                        val composing = v.composition != null

                        val out =
                            if (composing) v.text
                            else pasteGuard(tf.text, v.text) { p -> onFile(p) }
                        tf =
                            if (out == v.text) v
                            else
                                v.copy(
                                    text = out,
                                    selection = TextRange(out.length),
                                    composition = null,
                                )
                        if (out != value) onChange(out)
                    },
                    textStyle =
                        androidx.compose.ui.text.TextStyle(
                            fontSize = 14.sp,
                            color = TextPrimary,
                            lineHeight = 22.sp,
                        ),
                    cursorBrush = SolidColor(AccentBlue),
                    modifier = Modifier.fillMaxSize().focusRequester(fr),
                )
            }
            if (images.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))

                Box(Modifier.fillMaxWidth().padding(horizontal = 14.dp)) {
                    ImgThumbs(images = images, size = 64.dp, onRemove = onRemoveImage)
                }
            }
            if (files.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Box(Modifier.fillMaxWidth().padding(horizontal = 14.dp)) {
                    FileChips(files = files, onRemove = onRemoveFile)
                }
            }
            Box(
                Modifier.padding(14.dp)
                    .fillMaxWidth()
                    .height(46.dp)
                    .liquidBg(
                        RoundedCornerShape(14.dp),
                        tint = if (canSend) AccentBlue else SurfaceMuted,
                    )
                    .tap(enabled = canSend) { onSend() },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    if (Agent.busy) "…" else stringResource(R.string.cs_send),
                    fontSize = 14.sp,
                    color = if (canSend) OnAccent else TextSecondary,
                )
            }
        }
    }
}

@Composable
internal fun StreamingMsg(text: String, reason: String) {

    AiBubbleFrame(showAvatar = Cfg.chatCardStyle != 2) {
        if (reason.isNotBlank()) {
            var open by remember { mutableStateOf(false) }
            val preview = if (open) reason else reason.replace("\n", " ").takeLast(110)
            val bodyScroll = rememberThinkScroll(preview, open)
            // A fresh chunk of thought rolls the preview upward with the shared curve
            val drift = remember { Animatable(0f) }
            val risePx = with(LocalDensity.current) { ThinkPreviewRiseDp.dp.toPx() }
            LaunchedEffect(preview.length, open) {
                if (open) return@LaunchedEffect
                drift.snapTo(1f)
                drift.animateTo(0f, thinkScrollSpec())
            }
            Column(Modifier.fillMaxWidth().tap { open = !open }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Body text arriving ends the thinking phase, the wave stops and the header
                    // switches to the measured duration
                    val thinkMs = Agent.streamThinkMs
                    val thinking = text.isBlank()
                    LatticeLoader(
                        label = stringResource(R.string.cs_think_proc),
                        doneLabel =
                            if (thinkMs > 0L)
                                stringResource(R.string.cs_think_done_fmt, secText(thinkMs))
                            else stringResource(R.string.cs_think_proc),
                        status = if (thinking) LatticeStatusWorking else LatticeStatusDone,
                        fontSize = 10.sp,
                        cellSize = 2.5.dp,
                        gap = 1.dp,
                        showTimer = true,
                        elapsedMs = if (thinking) null else thinkMs.takeIf { it > 0L },
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        if (open) stringResource(R.string.cs_collapse)
                        else stringResource(R.string.cs_think_chars, reason.length),
                        fontSize = 10.sp,
                        color = TextSecondary,
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    preview,
                    fontSize = 11.sp,
                    color = TextSecondary,
                    modifier =
                        Modifier.graphicsLayer {
                                translationY = thinkPreviewOffset(drift.value, risePx)
                            }
                            .then(
                                if (Cfg.thinkFull) Modifier
                                else Modifier.heightIn(max = 240.dp).verticalScroll(bodyScroll)
                            ),
                )
            }
            if (text.isNotBlank()) Spacer(Modifier.height(8.dp))
        }
        if (text.isNotBlank()) {

            MdText(text, streaming = true, flush = Cfg.chatCardStyle == 2)
        }
    }
}

internal const val ROUND_PAGE = 12