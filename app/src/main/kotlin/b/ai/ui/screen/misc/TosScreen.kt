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
import b.ai.ui.glass.glassScrollState
import b.ai.ui.glass.liquidBg
import b.ai.ui.widget.IcTick
import b.ai.ui.widget.PrimaryButton
import b.ai.ui.widget.tap
import b.ai.App
import b.ai.core.cfg.app.Lang
import b.ai.net.doc.TosDoc
import b.ai.net.api.llm.text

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.R
import b.ai.core.cfg.app.Cfg
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.BgGray
import b.ai.ui.theme.SurfaceMuted
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import b.ai.ui.theme.OnAccent

/** 用户协议：正文与版本号都由服务端下发，拉不到就退回内置 assets（中文一份、英文一份，其余语言吃英文） */
object Tos {
    /** 拉取失败时的兜底版本号：内置 assets 的正文按这个号算 */
    const val LOCAL_VERSION = 1

    /** 服务端协议缓存：启动时按当前语言拉一次，换语言后重新拉 */
    var doc: b.ai.net.doc.TosDoc.Doc? = null

    /** 当前该用哪个语言拿正文：繁简共用 zh，日法各一档，其余 en */
    fun langKey(): String {
        val t = Cfg.lang.ifBlank { b.ai.core.cfg.app.Lang.systemTag() }
        return when {
            t.startsWith("zh") -> "zh"
            t.startsWith("ja") -> "ja"
            t.startsWith("fr") -> "fr"
            else -> "en"
        }
    } //界面语言映射成协议语言

    /** 需要用户同意的版本号：服务端说了算，本地已同意的版本必须不小于它 */
    fun version(): Int = doc?.version ?: LOCAL_VERSION

    /** 按当前语言拉一次；拉不到就保留旧的缓存，正文继续走兜底 */
    fun loadRemote() {
        doc = b.ai.net.doc.TosDoc.fetch(langKey()) ?: doc
    } //拉服务端协议

    /** 按当前界面语言挑正文：服务端正文语言对得上就用，否则读 assets */
    fun load(): String = runCatching {
        val d = doc
        if (d != null && d.lang == langKey() && d.body.isNotBlank()) return@runCatching d.body
        val name = if (langKey() == "zh") "tos/zh.txt" else "tos/en.txt"
        b.ai.App.self.assets.open(name).bufferedReader().use { it.readText() }
    }.getOrDefault("") //读协议正文
} //用户协议

/** 协议正文 + 同意勾选：引导最后一步和「已激活用户补弹」共用同一块
 *
 * 勾选门槛：正文必须滑到底，否则勾选框点不动——长协议不能扫一眼就同意。
 * 传了 [onAgree] 就把主按钮渲染到勾选行右侧，不传则只显示勾选（引导流程自带底部操作）。
 */
@Composable
fun TosBody(
    checked: Boolean,
    onCheck: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    onAgree: (() -> Unit)? = null
) {
    var text by remember { mutableStateOf("") }
    //语言变了要重新按新语言拉一次，服务端只回一种语言
    LaunchedEffect(Cfg.lang) {
        text = withContext(Dispatchers.IO) {
            if (Tos.doc?.lang != Tos.langKey()) Tos.loadRemote()
            Tos.load()
        }
    }
    val loading = stringResource(R.string.tos_loading)
    //外置滚动状态：勾选门槛要读它判断用户有没有读到底
    val ss = rememberScrollState()
    //maxValue 在布局完成后才有值；短协议 maxValue=0，直接视为已读到底
    val atEnd = ss.value >= ss.maxValue
    Column(modifier) {
        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .liquidBg(RoundedCornerShape(14.dp), tint = SurfaceMuted)
                .padding(14.dp)
                .verticalScroll(ss)
        ) {
            Text(
                if (text.isBlank()) loading else text,
                fontSize = 12.sp,
                color = TextPrimary,
                lineHeight = 19.sp
            )
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            //勾选区：没读到底之前整行不可点，文案一起降级成次要色
            Row(
                Modifier.weight(1f).tap { if (atEnd) onCheck(!checked) },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier
                        .size(18.dp)
                        .liquidBg(RoundedCornerShape(5.dp), tint = if (checked) AccentBlue else SurfaceMuted),
                    contentAlignment = Alignment.Center
                ) { if (checked) IcTick(OnAccent, 11.dp) }
                Spacer(Modifier.width(9.dp))
                Text(
                    stringResource(R.string.tos_read),
                    fontSize = 12.sp,
                    color = if (atEnd) TextPrimary else TextSecondary
                )
            }
            if (onAgree != null) {
                Spacer(Modifier.width(10.dp))
                //未读到底 / 未勾选都不给点：这一次点击会直接进应用，不能被误触
                PrimaryButton(
                    text = stringResource(R.string.tos_agree),
                    enabled = checked && atEnd,
                    modifier = Modifier.height(38.dp)
                ) { onAgree() }
            }
        }
        //没读到底时补一句提示，否则用户只会以为勾选框坏了
        if (!atEnd) {
            Spacer(Modifier.height(6.dp))
            Text(stringResource(R.string.tos_scroll_hint), fontSize = 11.sp, color = TextSecondary)
        }
    }
}

/** 协议语言切换：只给内置正文支持的两种，切完正文按新语言重拉 */
@Composable
private fun TosLangSwitch() {
    val cur = Tos.langKey()
    Row(
        Modifier
            .liquidBg(RoundedCornerShape(10.dp), tint = SurfaceMuted)
            .padding(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        listOf("zh" to stringResource(R.string.new_ui_speech_language_chinese), "en" to "English").forEach { (code, label) ->
            val on = cur == code
            val bg = if (on) Modifier.liquidBg(RoundedCornerShape(8.dp), tint = AccentBlue) else Modifier
            Box(
                bg.tap { if (!on) Cfg.lang = code }.padding(horizontal = 10.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    label,
                    fontSize = 11.sp,
                    fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (on) OnAccent else TextSecondary
                )
            }
        }
    }
}

/** 已激活用户升级后单独补一次协议：全屏，没有返回，勾选才能进主界面 */
@Composable
fun TosScreen(changed: Boolean = false, onAgree: () -> Unit) {
    var checked by remember { mutableStateOf(false) }
    Column(
        Modifier
            .fillMaxSize()
            .background(BgGray)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 18.dp)
    ) {
        Spacer(Modifier.height(18.dp))
        //标题行：语言切换固定右上角，正文按界面语言重拉
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.tos_title),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                modifier = Modifier.weight(1f)
            )
            TosLangSwitch()
        }
        Text(
            stringResource(R.string.tos_ver, Tos.version()),
            fontSize = 11.sp,
            color = TextSecondary
        )
        //协议版本变了才提示，首次同意不用吓人
        if (changed) {
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.tos_changed),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = AccentBlue
            )
        }
        Spacer(Modifier.height(12.dp))
        //主按钮由 TosBody 渲染在勾选右侧，这里不再单独放一条宽按钮
        TosBody(checked, { checked = it }, Modifier.weight(1f), onAgree = onAgree)
        Spacer(Modifier.height(18.dp))
    }
} //协议页