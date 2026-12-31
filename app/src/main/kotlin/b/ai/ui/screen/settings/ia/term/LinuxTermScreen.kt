/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-24
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Chat side terminal page.
 *
 * Only the terminal body lives here: output area, prompt line and the key row. The full
 * Linux sandbox tooling stays in the settings page, both pages share the same LinuxTerm
 * session so switching between them never drops the running command.
 */

package b.ai.ui.screen.settings.ia.term

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.App
import b.ai.R
import b.ai.core.cfg.app.Cfg
import b.ai.device.shell.local.Linux
import b.ai.device.shell.local.LinuxTerm
import b.ai.ui.glass.fx.GlassPerf
import b.ai.ui.glass.fx.ProvideCardBackdrop
import b.ai.ui.glass.panel.backdropPageInset
import b.ai.ui.glass.panel.drawPageBg
import b.ai.ui.glass.fx.glassPageLayer
import b.ai.ui.glass.panel.pageBg
import b.ai.ui.theme.BgGray
import b.ai.ui.theme.FontStore
import b.ai.ui.theme.OkGreen
import b.ai.ui.theme.TextSecondary
import b.ai.ui.widget.base.GhostButton
import b.ai.ui.widget.kit.GlassBackKey
import b.ai.ui.widget.base.tap
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// Pure decisions of the chat terminal page, kept out of the composable so they stay testable
internal object ChatTerm {

    const val PROMPT = "root@bai:~# "

    // What a submitted line means depends on whether a command is still running
    enum class Route {
        None,
        Submit,
        Feed,
    }

    internal fun route(line: String, running: Boolean): Route =
        when {
            line.isBlank() -> Route.None
            running -> Route.Feed
            else -> Route.Submit
        }
}

@Composable
internal fun LinuxTermScreen(backProgress: Float = 0f, onBack: () -> Unit) {
    remember {
        GlassPerf.switched()
        Unit
    }

    val (pageTop, pageBottom) = backdropPageInset()
    val bgDensity = LocalDensity.current
    val pageBackdrop = rememberLayerBackdrop {
        drawRect(BgGray)
        drawPageBg(bgDensity, offsetY = -pageTop, fullHeight = size.height + pageTop + pageBottom)
        drawContent()
    }
    val cardBackdrop = rememberLayerBackdrop {
        drawRect(BgGray)
        drawContent()
    }

    ProvideCardBackdrop(cardBackdrop) {
        Box(
            Modifier.fillMaxSize().graphicsLayer {
                translationX = size.width * 0.22f * backProgress
                scaleX = 1f - 0.05f * backProgress
                scaleY = 1f - 0.05f * backProgress
                alpha = (1f - 0.55f * backProgress).coerceIn(0f, 1f)
            },
        ) {
            Box(Modifier.fillMaxSize().layerBackdrop(cardBackdrop).pageBg())
            Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                Column(Modifier.fillMaxSize().glassPageLayer(pageBackdrop)) {
                    Column(Modifier.fillMaxSize().padding(horizontal = 12.dp)) {
                        Spacer(Modifier.height(36.dp))
                        ChatTermBody(Modifier.weight(1f))
                        Spacer(Modifier.height(8.dp))
                    }
                }

                GlassBackKey(
                    onBack = onBack,
                    modifier = Modifier.align(Alignment.TopEnd).padding(top = 8.dp, end = 12.dp),
                )
            }
        }
    }
}

@Composable
private fun ChatTermBody(modifier: Modifier = Modifier) {
    val scope = rememberCoroutineScope()
    // Line counter bumped by LinuxTerm, it re-reads the buffer and repaints
    var ver by remember { mutableIntStateOf(0) }
    // State counter bumped only when running or ready changes, env probing hangs on it
    var stateVer by remember { mutableIntStateOf(0) }
    var running by remember { mutableStateOf(LinuxTerm.running) }
    var ready by remember { mutableStateOf(LinuxTerm.ready) }
    // Not probed on the first frame, installed() is a binder call in Shizuku mode
    var envOk by remember { mutableStateOf(false) }
    var input by remember { mutableStateOf("") }

    DisposableEffect(Unit) {
        LinuxTerm.onDirty = { ver = ver + 1 }
        LinuxTerm.onState = {
            running = LinuxTerm.running
            ready = LinuxTerm.ready
            stateVer = stateVer + 1
            scope.launch { envOk = withContext(Dispatchers.IO) { Linux.installed() } }
        }
        onDispose {
            LinuxTerm.onDirty = null
            LinuxTerm.onState = null
        }
    }

    LaunchedEffect(Unit) { envOk = withContext(Dispatchers.IO) { Linux.installed() } }

    // Entering the page opens the session, an installed machine answers right away
    LaunchedEffect(stateVer) {
        if (!LinuxTerm.ready) withContext(Dispatchers.IO) { LinuxTerm.start() }
    }

    // Re-check the environment while idle so an install from the settings page gets picked up
    LaunchedEffect(Unit) {
        while (true) {
            delay(3000L)
            if (LinuxTerm.running) continue
            envOk = withContext(Dispatchers.IO) { Linux.installed() }
        }
    }

    val text = remember(ver) { LinuxTerm.lines().takeLast(400).joinToString("\n") }
    val bg = Color(Cfg.termBg)
    val fg = Color(Cfg.termFg)
    val ff = FontStore.family(Cfg.termFontFile) ?: FontFamily.Monospace

    fun io(block: () -> Unit) {
        scope.launch { withContext(Dispatchers.IO) { block() } }
    }

    fun send() {
        val line = input.trim()
        input = ""
        // A running command takes the line as stdin, otherwise it becomes a new command
        when (ChatTerm.route(line, running)) {
            ChatTerm.Route.None -> Unit
            ChatTerm.Route.Feed -> io { LinuxTerm.input(line) }
            ChatTerm.Route.Submit -> io { LinuxTerm.submit(line) }
        }
    }

    Column(modifier.fillMaxWidth()) {
        if (!envOk) {
            // The install button sits above the terminal, the progress echoes inside the log
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.tx_370ec32f),
                    fontSize = 11.sp,
                    color = TextSecondary,
                    modifier = Modifier.weight(1f),
                )
                GhostButton(stringResource(R.string.tx_3bfac37e), modifier = Modifier.height(34.dp)) {
                    when {
                        !Linux.abiOk() -> LinuxTerm.append(App.self.getString(R.string.tx_c8c4c57f))
                        LinuxTerm.installing -> LinuxTerm.append(App.self.getString(R.string.ia_lin_busy))
                        else -> LinuxTerm.installEnv(force = false)
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
        }

        // Output area, scrolls to the bottom whenever a new line lands
        val scroll = rememberScrollState()
        LaunchedEffect(text) { scroll.scrollTo(scroll.maxValue) }
        Column(
            Modifier.weight(1f)
                .fillMaxWidth()
                .background(bg, RoundedCornerShape(14.dp))
                .border(1.dp, fg.copy(alpha = 0.16f), RoundedCornerShape(14.dp))
                .padding(horizontal = 10.dp, vertical = 8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (running) stringResource(R.string.tx_b2f28a22)
                    else stringResource(R.string.tx_a83a428f),
                    fontSize = 10.sp,
                    color = if (running) OkGreen else fg.copy(alpha = 0.45f),
                    modifier = Modifier.weight(1f),
                )
                Text(
                    stringResource(R.string.tx_91382d9c),
                    fontSize = 10.sp,
                    color = OkGreen,
                    modifier = Modifier.tap { LinuxTerm.clear() },
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text.ifBlank { App.self.getString(R.string.ia_lin_term_placeholder) },
                fontSize = Cfg.termFont.sp,
                lineHeight = (Cfg.termFont + 3.5f).sp,
                fontFamily = ff,
                color = fg,
                modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(scroll),
            )
        }

        Spacer(Modifier.height(8.dp))

        // Prompt line, the whole row is the input and enter runs it
        Row(
            Modifier.fillMaxWidth()
                .background(bg, RoundedCornerShape(10.dp))
                .border(1.dp, fg.copy(alpha = 0.16f), RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                ChatTerm.PROMPT,
                fontSize = Cfg.termFont.sp,
                fontFamily = ff,
                color = fg.copy(alpha = 0.75f),
                maxLines = 1,
            )
            Box(Modifier.weight(1f)) {
                if (input.isEmpty()) {
                    Text(
                        stringResource(
                            if (running) R.string.tx_227355b0 else R.string.tx_65bfc2f8,
                        ),
                        fontSize = Cfg.termFont.sp,
                        fontFamily = ff,
                        color = fg.copy(alpha = 0.35f),
                        maxLines = 1,
                    )
                }
                BasicTextField(
                    value = input,
                    onValueChange = { input = it },
                    singleLine = true,
                    textStyle =
                        TextStyle(color = fg, fontSize = Cfg.termFont.sp, fontFamily = ff),
                    cursorBrush = SolidColor(fg),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { send() }),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        // Key row, only the five keys a terminal actually needs, scrolls sideways
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            KeyChip(stringResource(R.string.tx_5ab380bd), OkGreen) {
                io { LinuxTerm.interrupt() }
            }
            KeyChip("Tab") { io { LinuxTerm.key("tab") } }
            KeyChip("↑") { io { LinuxTerm.key("up") } }
            KeyChip("↓") { io { LinuxTerm.key("down") } }
            KeyChip("Esc") { io { LinuxTerm.key("esc") } }
        }
    }
}