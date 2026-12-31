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

import androidx.compose.foundation.background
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.App
import b.ai.R
import b.ai.core.cfg.app.Cfg
import b.ai.core.cfg.app.lang.Lang
import b.ai.net.api.llm.text
import b.ai.net.doc.TosDoc
import b.ai.ui.glass.fx.liquidBg
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.BgGray
import b.ai.ui.theme.OnAccent
import b.ai.ui.theme.SurfaceMuted
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.widget.base.IcTick
import b.ai.ui.widget.base.PrimaryButton
import b.ai.ui.widget.base.tap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object Tos {

    const val LOCAL_VERSION = 1

    var doc: b.ai.net.doc.TosDoc.Doc? = null

    fun langKey(): String {
        val t = Cfg.lang.ifBlank { b.ai.core.cfg.app.lang.Lang.systemTag() }
        return when {
            t.startsWith("zh") -> "zh"
            t.startsWith("ja") -> "ja"
            t.startsWith("fr") -> "fr"
            else -> "en"
        }
    }

    fun version(): Int = doc?.version ?: LOCAL_VERSION

    fun loadRemote() {
        doc = b.ai.net.doc.TosDoc.fetch(langKey()) ?: doc
    }

    fun load(): String = runCatching {
        val d = doc
        if (d != null && d.lang == langKey() && d.body.isNotBlank()) return@runCatching d.body
        val name = if (langKey() == "zh") "tos/zh.txt" else "tos/en.txt"
        b.ai.App.self.assets.open(name).bufferedReader().use { it.readText() }
    }
        .getOrDefault("")
}

@Composable
fun TosBody(
    checked: Boolean,
    onCheck: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    onAgree: (() -> Unit)? = null,
) {
    var text by remember { mutableStateOf("") }

    LaunchedEffect(Cfg.lang) {
        text =
            withContext(Dispatchers.IO) {
                if (Tos.doc?.lang != Tos.langKey()) Tos.loadRemote()
                Tos.load()
            }
    }
    val loading = stringResource(R.string.tos_loading)

    val ss = rememberScrollState()

    val atEnd = ss.value >= ss.maxValue
    Column(modifier) {
        Box(
            Modifier.weight(1f)
                .fillMaxWidth()
                .liquidBg(RoundedCornerShape(14.dp), tint = SurfaceMuted)
                .padding(14.dp)
                .verticalScroll(ss),
        ) {
            Text(
                if (text.isBlank()) loading else text,
                fontSize = 12.sp,
                color = TextPrimary,
                lineHeight = 19.sp,
            )
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Row(
                Modifier.weight(1f).tap { if (atEnd) onCheck(!checked) },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(18.dp)
                        .liquidBg(
                            RoundedCornerShape(5.dp),
                            tint = if (checked) AccentBlue else SurfaceMuted,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (checked) IcTick(OnAccent, 11.dp)
                }
                Spacer(Modifier.width(9.dp))
                Text(
                    stringResource(R.string.tos_read),
                    fontSize = 12.sp,
                    color = if (atEnd) TextPrimary else TextSecondary,
                )
            }
            if (onAgree != null) {
                Spacer(Modifier.width(10.dp))

                PrimaryButton(
                    text = stringResource(R.string.tos_agree),
                    enabled = checked && atEnd,
                    modifier = Modifier.height(38.dp),
                ) {
                    onAgree()
                }
            }
        }

        if (!atEnd) {
            Spacer(Modifier.height(6.dp))
            Text(stringResource(R.string.tos_scroll_hint), fontSize = 11.sp, color = TextSecondary)
        }
    }
}

@Composable
private fun TosLangSwitch() {
    val cur = Tos.langKey()
    Row(
        Modifier.liquidBg(RoundedCornerShape(10.dp), tint = SurfaceMuted).padding(3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        listOf("zh" to stringResource(R.string.new_ui_speech_language_chinese), "en" to "English")
            .forEach { (code, label) ->
                val on = cur == code
                val bg =
                    if (on) Modifier.liquidBg(RoundedCornerShape(8.dp), tint = AccentBlue)
                    else Modifier
                Box(
                    bg.tap { if (!on) Cfg.lang = code }
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        label,
                        fontSize = 11.sp,
                        fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (on) OnAccent else TextSecondary,
                    )
                }
            }
    }
}

@Composable
fun TosScreen(changed: Boolean = false, onAgree: () -> Unit) {
    var checked by remember { mutableStateOf(false) }
    Column(
        Modifier.fillMaxSize()
            .background(BgGray)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 18.dp),
    ) {
        Spacer(Modifier.height(18.dp))

        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.tos_title),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                modifier = Modifier.weight(1f),
            )
            TosLangSwitch()
        }
        Text(
            stringResource(R.string.tos_ver, Tos.version()),
            fontSize = 11.sp,
            color = TextSecondary,
        )

        if (changed) {
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.tos_changed),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = AccentBlue,
            )
        }
        Spacer(Modifier.height(12.dp))

        TosBody(checked, { checked = it }, Modifier.weight(1f), onAgree = onAgree)
        Spacer(Modifier.height(18.dp))
    }
}
