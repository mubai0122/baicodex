/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:23
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.screen.settings.model
import b.ai.ui.screen.settings.about.*
import b.ai.ui.screen.settings.agent.*
import b.ai.ui.screen.settings.core.*
import b.ai.ui.screen.settings.ia.*
import b.ai.ui.screen.settings.model.*
import b.ai.ui.screen.settings.perm.*
import b.ai.ui.screen.settings.ui.*
import b.ai.ui.screen.settings.chat.*
import b.ai.ui.screen.settings.kit.*
import b.ai.ui.glass.glassScrollState
import b.ai.ui.dialog.BottomSheetCard
import b.ai.ui.dialog.HostInOverlay
import b.ai.ui.dialog.ScrimCard
import b.ai.ui.widget.SeCard
import b.ai.ui.widget.BrandIcon
import b.ai.ui.widget.GhostButton
import b.ai.ui.widget.IcClose
import b.ai.ui.widget.IcTrash
import b.ai.ui.widget.ModelLabel
import androidx.compose.ui.text.style.TextOverflow
import b.ai.ui.widget.PrimaryButton
import b.ai.ui.glass.liquidBg
import b.ai.ui.widget.Field
import b.ai.ui.widget.FieldBox
import b.ai.ui.widget.SectionTitle
import b.ai.ui.widget.SelectField
import b.ai.ui.widget.SquareIconBox
import b.ai.ui.widget.tap
import b.ai.ui.screen.user.vbaiWriteProfile
import b.ai.net.api.llm.text

import android.widget.Toast
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Text
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.core.cfg.app.Cfg
import b.ai.core.data.profile.ModelProfile
import b.ai.core.dev.ApiProbe
import b.ai.core.llm.ModelHub
import b.ai.core.model.chat.Provider
import b.ai.core.plugin.skill.Providers
import b.ai.core.data.profile.Profiles
import b.ai.net.api.llm.LlmClient
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.BorderGray
import b.ai.ui.theme.AccentBlueSoft
import b.ai.ui.theme.DangerRed
import b.ai.ui.theme.DangerRedSoft
import b.ai.core.perm.Perms
import b.ai.native.security.Vault
import b.ai.ui.theme.OkGreen
import b.ai.ui.theme.SurfaceMuted
import b.ai.ui.theme.SurfaceWhite
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.res.stringResource
import b.ai.App
import b.ai.R
import b.ai.ui.theme.OnAccent

/** 厂商 + 连通配置面板：引导页与设置页共用。表单全是临时态，点「保存到当前配置」才写回配置与磁盘 */
@Composable
fun ModelSetupPanel() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var models by remember { mutableStateOf<List<String>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var err by remember { mutableStateOf<String?>(null) }
    var dialog by remember { mutableStateOf("") } //空串 = 不弹，provider / models / http 各对应一个
    //模型多选卡片的临时勾选与搜索词：点确定只进表单，表单再点保存才落盘
    var draft by remember { mutableStateOf(emptySet<String>()) }
    var q by remember { mutableStateOf("") }
    var httpUrl by remember { mutableStateOf("") } //待确认的 http 地址
    var httpLeft by remember { mutableStateOf(0) } //5 秒倒计时剩余
    var urlTick by remember { mutableStateOf(0) } //输入防抖的触发计数
    //表单草稿：这里改的全是临时值，只有点「保存到当前配置」才写回配置
    var fId by remember { mutableStateOf("") }
    var fName by remember { mutableStateOf("") }
    var fCustom by remember { mutableStateOf(false) }
    var fProv by remember { mutableStateOf("custom") }
    var fBase by remember { mutableStateOf("") }
    var fKey by remember { mutableStateOf("") }
    /** 载入这份配置时的 Key：用来判断用户是「没动」还是「真清空」 */
    var fKey0 by remember { mutableStateOf("") }
    var fModels by remember { mutableStateOf<List<String>>(emptyList()) }
    var fModel by remember { mutableStateOf("") }
    var fTok by remember { mutableStateOf(0) }
    /** 这条配置自己的上下文窗口；0 = 跟随全局「模型窗口」 */
    var fCtx by remember { mutableStateOf(0) }
    /** 这条配置的接口协议：chat = Chat Completions；responses = Responses API */
    var fProto by remember { mutableStateOf("chat") }
    var snap by remember { mutableStateOf("") } //上次载入或保存后的指纹，用来判断有没有改动
    var savedTo by remember { mutableStateOf("") } //保存成功的提示，一改动就失效
    var formErr by remember { mutableStateOf<String?>(null) }
    /** 云端连通性测试：probing 是正在测，probeMsg 是上一次结果（成功绿、失败红） */
    var probing by remember { mutableStateOf(false) }
    var probeMsg by remember { mutableStateOf("") }
    var probeOk by remember { mutableStateOf(false) }

    //表单指纹：任何一项变了就算脏，保存提示随之失效
    fun finger(): String = listOf(
        fId, fName, fCustom.toString(), fProv, fBase, fKey,
        fModels.joinToString(","), fModel, fTok.toString(), fCtx.toString(), fProto
    ).joinToString("|")

    //脏标记同步给全局守卫：设置页返回时用它拦一下，别让填了一半的内容静悄悄丢掉
    val dirtyNow by remember { derivedStateOf { snap.isNotEmpty() && finger() != snap } }
    LaunchedEffect(dirtyNow) { ModelDraft.dirty = dirtyNow }
    //面板离开组合（切别的子页 / 退出设置）就清标记，否则会误拦下一次返回
    DisposableEffect(Unit) { onDispose { ModelDraft.dirty = false } }

    val isLocal = fProv == Providers.LOCAL //本地模型这条：base_url 与 Key 都不用填

    //表单里的 Key 可能是多行（轮换模式）：拉列表 / 测连通性只需要第一把可用的
    fun firstKey(): String = fKey.split('\n').firstOrNull { it.isNotBlank() }?.trim().orEmpty()

    //把一条配置装进表单；没保存的改动直接丢掉
    fun loadForm(p: ModelProfile?) {
        fId = p?.id ?: ""
        fName = p?.name ?: ""
        fCustom = p?.custom ?: false
        fProv = p?.providerId ?: "custom"
        fBase = p?.baseUrl ?: ""
        fKey = p?.apiKey ?: ""
        fKey0 = p?.apiKey ?: ""
        fModels = p?.models ?: emptyList()
        fModel = p?.model ?: ""
        fTok = p?.maxTokens ?: 0
        fCtx = p?.ctxTotal ?: 0
        fProto = LlmClient.protocolOf(p?.protocol ?: "chat")
        formErr = null
        savedTo = ""
        snap = finger()
    } //载入表单

    //点保存才校验并写回：先落 models.json，再切到这条配置让 Cfg 生效
    fun save() {
        formErr = null
        val base = fBase.trim()
        //多 Key 一行一把：空行与重复行统一在这里清掉，落库的永远是规范形态
        val key = fKey.split('\n').map { it.trim() }.filter { it.isNotEmpty() }.distinct().joinToString("\n")
        if (!isLocal && base.isEmpty()) {
            formErr = ctx.getString(R.string.ms_need_base)
            return
        }
        val ms = (fModels + listOfNotNull(fModel.trim().takeIf { it.isNotEmpty() }))
            .distinct().filter { it.isNotBlank() }
        val one = fModel.trim().ifBlank { ms.firstOrNull() ?: "" }
        if (one.isEmpty()) {
            formErr = if (isLocal) b.ai.App.self.getString(R.string.tx_a26d1460) else ctx.getString(R.string.ms_no_model)
            return
        }
        val id = fId.ifBlank { "p" + System.currentTimeMillis() }
        val custom = fCustom && fName.isNotBlank()
        //Key 框被读成空时不能拿空值覆盖：那条配置的 Key 只在私有库里，
        //读不出来表单就是空的，编辑一下模型名就把 Key 洗掉了。真要清 Key 就删掉这条重建
        val effKey = if (key.isNotEmpty() || fKey0.isEmpty()) key else fKey0
        val p = ModelProfile(
            id = id,
            name = if (custom) fName.trim() else Profiles.autoLabel(fProv, one),
            providerId = fProv,
            baseUrl = base,
            apiKey = effKey,
            model = one,
            models = ms,
            vision = Cfg.modelVision,
            toolCall = Cfg.modelToolCall,
            reasoning = Cfg.modelReasoning,
            maxTokens = fTok,
            ctxTotal = fCtx,
            protocol = fProto,
            custom = custom
        )
        if (effKey.isNotEmpty() && !Cfg.setProfileKey(id, effKey)) {
            //凭据写失败必须当场说：Key 只在内存里活着，重启就变空（加密库没加载 / 落盘失败）
            formErr = b.ai.App.self.getString(R.string.tx_852246ff, Vault.lastError)
            return
        }
        Profiles.upsert(p)
        Profiles.select(id)
        b.ai.agent.run.Agent.bindProfile(id)
        b.ai.agent.run.Agent.bindProfile(id)
        loadForm(p)
        //写盘失败必须当场说清楚：以前这里无论落没落盘都提示「已保存」，重启才发现配置没了
        if (Profiles.lastError.isNotEmpty()) {
            formErr = Profiles.lastError
            Toast.makeText(ctx, Profiles.lastError, Toast.LENGTH_LONG).show()
            return
        }
        savedTo = ctx.getString(R.string.ms_saved_to, p.label)
        Toast.makeText(ctx, savedTo, Toast.LENGTH_SHORT).show()
        //旧密文解不开时 Vault 会自动归档重建，这句要让人看到，否则他不知道为什么突然要重填 Key
        if (Vault.lastError.isNotEmpty()) Toast.makeText(ctx, Vault.lastError, Toast.LENGTH_LONG).show()
    } //保存到当前配置

    //拉模型列表：只刷新候选，不动已勾选结果，用的是表单里的 base_url 与 Key
    fun pull() {
        if (loading) return
        //本地模型不联网：直接列已经导入到公共目录的 GGUF
        if (isLocal) {
            err = null
            models = ModelHub.list().map { it.name }
            if (models.isEmpty()) err = b.ai.App.self.getString(R.string.tx_047dd4ac)
            return
        }
        loading = true
        err = null
        scope.launch {
            val res = runCatching {
                withContext(Dispatchers.IO) {
                    LlmClient(fBase.trim(), firstKey(), Providers.byId(fProv).auth).listModels()
                }
            }
            loading = false
            res.onSuccess { models = it; if (it.isEmpty()) err = ctx.getString(R.string.ms_no_models) }
                .onFailure { err = it.message }
        }
    } //拉列表

    //切配置就把表单整体换掉；刚保存的那条 id 已对上，不重载，保住成功提示
    LaunchedEffect(Cfg.profileId) {
        if (Cfg.profileId != fId) {
            loadForm(Profiles.list.firstOrNull { it.id == Cfg.profileId } ?: Profiles.selected)
        }
    }

    //输入停下来 700ms 再检查协议，免得逐字敲的时候反复弹窗
    LaunchedEffect(urlTick) {
        if (urlTick == 0) return@LaunchedEffect
        delay(700)
        val t = fBase.trim()
        if (t.startsWith("http://", true) && !Cfg.httpConfirmed && dialog.isEmpty()) {
            httpUrl = t
            httpLeft = 5
            dialog = "http"
        }
    }
    //倒计时读完才让点「仍然使用」，逼着看一眼风险
    LaunchedEffect(dialog) {
        if (dialog != "http") return@LaunchedEffect
        httpLeft = 5
        while (httpLeft > 0) {
            delay(1000)
            httpLeft -= 1
        }
    }

    //弹窗挂在根弹窗层，卡片本身不会被录进模糊背景
    //列表那边点了「新建」且没有可用配置：把全局位翻译成本页的弹窗状态
    // 中转站引导已下线：全局触发位不再消费
    // LaunchedEffect(VbaiIntro.ask) {
    //     if (VbaiIntro.ask) {
    //         VbaiIntro.ask = false
    //         dialog = "vbaiAsk"
    //     }
    // }

    HostInOverlay(dialog.isNotEmpty()) {
        when (dialog) {
            // 中转站的询问卡与宣传页已下线，新建直接走空白配置
            // "vbaiAsk" -> VbaiAskCard(
            //     onYes = { dialog = "vbaiIntro" },
            //     onNo = {
            //         Profiles.capture()
            //         Profiles.add()
            //         dialog = ""
            //     }
            // )
            // "vbaiIntro" -> VbaiIntroCard(
            //     onDone = { _, _ ->
            //         val n = vbaiWriteProfile()
            //         if (n.isNotBlank()) {
            //             loadForm(Profiles.byId(Cfg.profileId))
            //             savedTo = b.ai.App.self.getString(R.string.vb_saved, n)
            //         }
            //         dialog = ""
            //     },
            //     onClose = { dialog = "" }
            // )
            "provider" -> ProviderDialog(
                current = fProv,
                onPick = { p ->
                    //换厂商就清掉旧模型名与勾选，免得卡片显示「通义千问 · deepseek-chat」这种混搭
                    if (fProv != p.id) {
                        fModel = ""
                        fModels = emptyList()
                    }
                    fProv = p.id
                    fBase = p.baseUrl
                    //本地模型这条不联网，Key 留着没意义，顺手清掉
                    if (p.id == Providers.LOCAL) {
                        fKey = ""
                        fKey0 = ""
                        models = emptyList()
                    }
                    formErr = null
                    dialog = ""
                },
                onClose = { dialog = "" }
            )
            "localmodels" -> LocalPickDialog(
                files = models,
                current = fModel,
                onPick = { n ->
                    fModel = n
                    fModels = listOf(n)
                    formErr = null
                    savedTo = ""
                    dialog = ""
                },
                onClose = { dialog = "" }
            )
            "models" -> ModelPickMulti(
                models = models,
                loading = loading,
                err = err,
                q = q,
                onQ = { q = it },
                picked = draft,
                onToggle = { m -> draft = if (m in draft) draft - m else draft + m },
                onAll = { shown -> draft = draft + shown },
                onClear = { draft = emptySet() },
                onRetry = { pull() },
                onAddModel = { name ->
                    //手打进来的模型直接并进列表并勾上，保存时一起写进这条配置
                    if (name.isNotBlank()) {
                        if (name !in models) models = models + name
                        draft = draft + name
                    }
                },
                onOk = {
                    val list = draft.toList()
                    fModels = list
                    if (fModel.isBlank() || fModel !in list) fModel = list.firstOrNull() ?: fModel
                    formErr = null
                    dialog = ""
                },
                onClose = { dialog = "" }
            )
            "http" -> HttpWarnDialog(
                url = httpUrl,
                left = httpLeft,
                onCancel = { dialog = "" },
                onUseHttps = {
                    fBase = httpUrl.replaceFirst("http://", "https://").replaceFirst("HTTP://", "https://")
                    dialog = ""
                },
                onUseHttp = {
                    Cfg.httpConfirmed = true
                    dialog = ""
                }
            )
        }
    }

    Column {
        //新增配置的入口不放在这里：厂商在下面「厂商」选择行里选，填完 Key 点「保存到当前配置」即自动生成新配置
        //配置名：留空就跟随「厂商 · 模型」，右侧方按钮一键回到自动名
        val autoNow = Profiles.autoLabel(fProv, fModel)
        FieldBox(
            stringResource(R.string.ms_name),
            if (fCustom) fName else "",
            {
                fName = it
                fCustom = it.isNotBlank()
                formErr = null
            },
            placeholder = autoNow,
            trailing = {
                SquareIconBox(Icons.Filled.Refresh, desc = stringResource(R.string.ms_auto)) {
                    fName = ""
                    fCustom = false
                }
            }
        )
        Spacer(Modifier.height(4.dp))
        Text(
            stringResource(R.string.ms_showing, autoNow),
            fontSize = 10.sp,
            color = TextSecondary,
            maxLines = 1
        )
        Spacer(Modifier.height(8.dp))
        SectionTitle(stringResource(R.string.ms_provider), stringResource(R.string.ms_provider_sub))
        Row(
            Modifier
                .fillMaxWidth()
                .liquidBg(RoundedCornerShape(12.dp), tint = SurfaceMuted, gate = 0.dp)
                .tap { dialog = "provider" }
                .padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(Providers.byId(fProv).name, fontSize = 14.sp, color = TextPrimary)
                Text(
                    Providers.byId(fProv).baseUrl.ifBlank {
                        if (fProv == Providers.LOCAL) stringResource(R.string.tx_dcc25a21) else stringResource(R.string.ms_need_base)
                    },
                    fontSize = 10.sp,
                    color = TextSecondary,
                    maxLines = 1
                )
            }
            Text(stringResource(R.string.ms_pick), fontSize = 11.sp, color = AccentBlue)
        }
        //本地模型不需要 base_url 与 Key：直接换成一句说明，别让人以为漏填了
        if (isLocal) {
            Text(
                stringResource(R.string.tx_d741c7ad),
                fontSize = 11.sp,
                color = TextSecondary,
                modifier = Modifier.padding(top = 10.dp)
            )
        } else {
            // 中转站内联一键登录已下线，Key 与 base_url 一律手填
            // if (fProv == "vbai") {
            //     VbaiInlineFill { k, b ->
            //         fKey = k
            //         fBase = b
            //         formErr = null
            //         urlTick++
            //     }
            // }
            Field(
                "base_url",
                fBase,
                { fBase = it; formErr = null; urlTick++ },
                placeholder = "https://api.deepseek.com/v1"
            )
            //可填多个 Key：一行一个；轮换开关开着时改到保存按钮上方的多输入框里编辑
            if (!Cfg.keyRotate) {
                Field(
                    "API key",
                    fKey,
                    { fKey = it; formErr = null },
                    secret = true,
                    singleLine = false,
                    minLines = 2,
                    placeholder = stringResource(R.string.ms_keys_hint)
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        //模型多选：勾一批进表单，保存后才写进这条配置
        SectionTitle(stringResource(R.string.ms_models_t), stringResource(R.string.ms_models_sub))
        Row(
            Modifier
                .fillMaxWidth()
                .liquidBg(RoundedCornerShape(12.dp), tint = SurfaceMuted, gate = 0.dp)
                .tap {
                    if (isLocal) {
                        //本地：先刷新已导入的 GGUF，再让用户在卡片里单选
                        if (models.isEmpty()) pull()
                        dialog = "localmodels"
                        return@tap
                    }
                    if (loading) return@tap
                    draft = fModels.toSet()
                    q = ""
                    dialog = "models"
                    //还没拉过列表就先拉一次，拉完在卡片里勾
                    if (models.isEmpty()) pull()
                }
                .padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    if (fModels.isEmpty()) stringResource(R.string.ms_models_none)
                    else stringResource(R.string.ms_models_picked, fModels.size),
                    fontSize = 14.sp,
                    color = TextPrimary,
                    maxLines = 1
                )
                Text(
                    fModel.ifBlank { stringResource(R.string.ms_no_model) },
                    fontSize = 10.sp,
                    color = TextSecondary,
                    maxLines = 1
                )
            }
            Text(
                if (loading) stringResource(R.string.ms_fetching) else stringResource(R.string.ms_models_pick),
                fontSize = 11.sp,
                color = AccentBlue
            )
        }
        //列表拉不到时的兜底：直接手打模型名，保存时自动并进已选列表
        Field(
            stringResource(R.string.ms_model_name),
            fModel,
            { fModel = it; formErr = null },
            placeholder = stringResource(R.string.ms_model_hint)
        )
        if (err != null) {
            Spacer(Modifier.height(6.dp))
            Text(err!!, fontSize = 11.sp, color = DangerRed)
        }
        Spacer(Modifier.height(10.dp))
        Text(stringResource(R.string.ms_max_tok), fontSize = 11.sp, color = TextSecondary)
        Spacer(Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(0, 2048, 4096, 8192, 16384).forEach { v ->
                PolicyChip(if (v == 0) stringResource(R.string.ms_default) else v.toString(), fTok == v) {
                    fTok = v
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            stringResource(R.string.ms_max_tok_tip),
            fontSize = 10.sp,
            color = TextSecondary
        )
        Spacer(Modifier.height(10.dp))
        //上下文窗口按配置存：不同模型的窗口差别很大（128k 到 1M），全局一个值会两头都不对
        SelectField(
            stringResource(R.string.ms_ctx_total),
            when {
                fCtx <= 0 -> stringResource(R.string.ms_default)
                fCtx >= 1_000_000 -> "1M"
                else -> "${fCtx / 1000}k"
            },
            listOf(0, 32_000, 64_000, 128_000, 256_000, 512_000, 1_000_000),
            optionLabel = {
                when {
                    it <= 0 -> stringResource(R.string.ms_default)
                    it >= 1_000_000 -> "1M"
                    else -> "${it / 1000}k"
                }
            },
            isSelected = { fCtx == it },
            onSelect = { fCtx = it; formErr = null }
        )
        Spacer(Modifier.height(4.dp))
        Text(
            stringResource(R.string.ms_ctx_total_tip),
            fontSize = 10.sp,
            color = TextSecondary
        )
        Spacer(Modifier.height(10.dp))
        //接口协议：部分服务商已停用 Chat Completions（报 chat_completions_disabled），只能切到 Responses API。
        //按这条配置独立保存，切配置不会互相影响
        SelectField(
            stringResource(R.string.ms_proto),
            if (fProto == LlmClient.PROTO_RESPONSES) "Responses API" else "Chat Completions",
            listOf(LlmClient.PROTO_CHAT, LlmClient.PROTO_RESPONSES),
            optionLabel = {
                if (it == LlmClient.PROTO_RESPONSES) "Responses API" else "Chat Completions"
            },
            isSelected = { fProto == it },
            onSelect = { fProto = it; formErr = null }
        )
        Spacer(Modifier.height(4.dp))
        Text(
            stringResource(R.string.ms_proto_sub),
            fontSize = 10.sp,
            color = TextSecondary
        )
        Spacer(Modifier.height(10.dp))
        //API key 轮换：开关本身是全局项，落在保存按钮上方，开着才展开多 Key 与冻结设置
        if (!isLocal) {
            CapSwitch(
                stringResource(R.string.ms_key_rotate_t),
                stringResource(R.string.ms_key_rotate_d),
                Cfg.keyRotate
            ) { Cfg.keyRotate = it }
            FollowBlock(Cfg.keyRotate) {
                Column(Modifier.fillMaxWidth()) {
                    //多 Key 编辑器：每个 Key 一个输入框，最终仍拼成换行串写回表单
                    KeyRotateFields(fKey) { fKey = it; formErr = null }
                    Spacer(Modifier.height(6.dp))
                    //所有 Key 输入框下方：失败即冻结，冻结期内轮换会跳过这把 Key
                    CapSwitch(
                        stringResource(R.string.ms_key_freeze_t),
                        stringResource(R.string.ms_key_freeze_d),
                        Cfg.keyFreeze
                    ) { Cfg.keyFreeze = it }
                    FollowBlock(Cfg.keyFreeze) {
                        SelectField(
                            stringResource(R.string.ms_key_freeze_time),
                            freezeLabel(Cfg.keyFreezeMin),
                            Cfg.KEY_FREEZE_CHOICES,
                            desc = stringResource(R.string.ms_key_freeze_time_sub),
                            optionLabel = { freezeLabel(it) },
                            isSelected = { Cfg.keyFreezeMin == it },
                            onSelect = { Cfg.keyFreezeMin = it }
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        //保存才落盘：脏的时候按钮实心，存完给一句写回哪条
        val dirty = finger() != snap
        Row(verticalAlignment = Alignment.CenterVertically) {
            PrimaryButton(stringResource(R.string.ms_save), enabled = dirty) { save() }
            Spacer(Modifier.width(8.dp))
            //测连通性：拿表单里的当前值跑两轮，第一轮文字、第二轮注入纯黑图测视觉；视觉开关关着就跳过第二轮
            GhostButton(if (probing) stringResource(R.string.tx_2ff33d1a) else stringResource(R.string.tx_41873cd0), Modifier.height(46.dp)) {
                if (probing) return@GhostButton
                probing = true
                probeMsg = ""
                val prov = fProv
                val base = fBase.trim()
                //Key 框常常是空的（真 Key 只在加密库里，读不出来），这时按这条配置已存的第一个 Key 去测
                val key = firstKey().ifBlank { if (fId.isNotBlank()) Cfg.keyList(fId).firstOrNull().orEmpty() else "" }
                val md = fModel.trim()
                val vis = Cfg.modelVision
                scope.launch {
                    val o = withContext(Dispatchers.IO) { ApiProbe.test(prov, base, key, md, vis, fProto) }
                    probing = false
                    val t = o.text
                    val v = o.vision
                    probeOk = t.ok && (v?.ok ?: true)
                    probeMsg = buildString {
                        append(App.self.getString(R.string.mdl_probe_text))
                        if (t.ok) append(b.ai.App.self.getString(R.string.tx_e7f137f0, t.ms, t.reply.length, t.reply))
                        else append("✗ " + t.err + (if (t.ms > 0) "（${t.ms}ms）" else ""))
                        append(App.self.getString(R.string.mdl_probe_image))
                        when {
                            v == null -> append(b.ai.App.self.getString(R.string.tx_73500eb7) + o.skipped)
                            v.ok -> append(b.ai.App.self.getString(R.string.tx_8d19f09c, v.ms, v.reply))
                            else -> append("✗ " + v.err + (if (v.ms > 0) "（${v.ms}ms）" else ""))
                        }
                    }
                }
            }
        }
        if (probeMsg.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text(
                probeMsg,
                fontSize = 10.sp,
                color = if (probeOk) OkGreen else DangerRed,
                maxLines = 6
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            when {
                formErr != null -> formErr!!
                dirty -> stringResource(R.string.ms_edit_tip)
                savedTo.isNotEmpty() -> "✓ " + savedTo
                else -> stringResource(
                    R.string.ms_saved_to,
                    Profiles.selected?.label ?: stringResource(R.string.ms_new_cfg)
                )
            },
            fontSize = 10.sp,
            color = when {
                formErr != null -> DangerRed
                dirty -> TextSecondary
                else -> AccentBlue
            },
            maxLines = 2
        )
    }
} //配置面板

/** 模型配置列表：一条 = 一套提供商 + Key + 模型，点一下整组切换 */
@Composable
fun ProfileList() {
    SeCard {
        //写盘 / 加密库失败常驻提示：保存时那个 Toast 一闪就没了，用户要到重启后才发现配置没存上。
        //三条来源分开报：models.json 写不进、凭据库写不进、凭据库解不开（桶被锁）
        val errs = listOfNotNull(
            Profiles.lastError.takeIf { it.isNotEmpty() },
            Vault.lastError.takeIf { it.isNotEmpty() },
            if (Vault.locked()) stringResource(R.string.tx_c2da1104) else null
        )
        if (errs.isNotEmpty()) {
            val ctx = LocalContext.current
            Column(
                Modifier
                    .fillMaxWidth()
                    .liquidBg(RoundedCornerShape(10.dp), tint = DangerRedSoft, gate = 0.dp)
                    .tap { Perms.openAllFiles(ctx) }
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                errs.forEach { e ->
                    Text(e, fontSize = 11.sp, color = DangerRed)
                }
                Text(
                    stringResource(R.string.tx_56ce38d7),
                    fontSize = 10.sp,
                    color = TextSecondary
                )
            } //写盘失败提示
            Spacer(Modifier.height(8.dp))
        }
        Profiles.list.forEach { p ->
            ProfileRow(p)
            Spacer(Modifier.height(6.dp))
        }
        Spacer(Modifier.height(2.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            GhostButton(stringResource(R.string.ms_add)) {
                // 中转站询问已下线：一律新建空白供应商配置，填完在下面表单里点保存才生效
                Profiles.capture()
                Profiles.add()
            }
            Spacer(Modifier.width(8.dp))
            Text(
                stringResource(R.string.ms_add_provider_sub),
                fontSize = 10.sp,
                color = TextSecondary
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            stringResource(R.string.ms_edit_tip),
            fontSize = 10.sp,
            color = TextSecondary
        )
    }
} //模型配置列表

@Composable
internal fun ProfileRow(p: ModelProfile) {
    val sel = p.id == Cfg.profileId
    //卡片只反映已保存的内容：表单里改了一半的东西不会漏到这里
    val title = p.label
    val sub = if (p.providerId == Providers.LOCAL) {
        p.model.ifBlank { stringResource(R.string.mdl_no_model) } + App.self.getString(R.string.mdl_local_gguf)
    } else {
        p.model.ifBlank { stringResource(R.string.ms_no_model) } + " · " +
            p.baseUrl.ifBlank { stringResource(R.string.ms_no_base) } +
            if (LlmClient.protocolOf(p.protocol) == LlmClient.PROTO_RESPONSES) " · Responses" else ""
    }
    Row(
        Modifier
            .fillMaxWidth()
            .liquidBg(RoundedCornerShape(12.dp), tint = if (sel) AccentBlueSoft else SurfaceMuted, gate = 0.dp)
            .tap {
                //切配置就整组换成那条的已保存内容，表单里没保存的改动会丢
                Profiles.select(p.id)
                b.ai.agent.run.Agent.bindProfile(p.id)
                b.ai.agent.run.Agent.bindProfile(p.id)
            }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                title,
                fontSize = 13.sp,
                color = if (sel) AccentBlue else TextPrimary,
                maxLines = 1
            )
            Text(
                sub,
                fontSize = 10.sp,
                color = TextSecondary,
                maxLines = 1
            )
        }
        if (sel) Text("✓", fontSize = 13.sp, color = AccentBlue)
        Spacer(Modifier.width(10.dp))
        Box(
            Modifier.size(24.dp).liquidBg(CircleShape, tint = if (sel) SurfaceWhite else Color.Transparent)
                .tap { Profiles.remove(p.id) },
            contentAlignment = Alignment.Center
        ) { IcClose(TextSecondary, side = 11.dp) }
    }
} //一条模型配置

@Composable
internal fun DialogHead(title: String, onClose: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
        Spacer(Modifier.weight(1f))
        Box(
            Modifier.size(28.dp).liquidBg(CircleShape, tint = SurfaceMuted).tap { onClose() },
            contentAlignment = Alignment.Center
        ) { IcClose(TextSecondary, side = 12.dp) }
    }
} //弹窗标题行

/** 本地模型单选卡：只列已导入的 GGUF 文件，点一条即选中 */
@Composable
internal fun LocalPickDialog(
    files: List<String>,
    current: String,
    onPick: (String) -> Unit,
    onClose: () -> Unit
) {
    BackHandler { onClose() }
    ScrimCard {
        DialogHead(stringResource(R.string.mdl_pick_local), onClose)
        Spacer(Modifier.height(8.dp))
        if (files.isEmpty()) {
            Text(stringResource(R.string.tx_20d3e7ce), fontSize = 12.sp, color = TextSecondary)
            Spacer(Modifier.height(8.dp))
        } else {
            Column(
                Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .heightIn(max = 360.dp)
                    .verticalScroll(glassScrollState())
            ) {
                files.forEach { n ->
                    val sel = n == current
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                            .liquidBg(RoundedCornerShape(10.dp), tint = if (sel) AccentBlueSoft else SurfaceMuted, gate = 0.dp)
                            .tap { onPick(n) }
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            n,
                            fontSize = 12.sp,
                            color = if (sel) AccentBlue else TextPrimary,
                            modifier = Modifier.weight(1f),
                            maxLines = 2
                        )
                        if (sel) Text("✓", fontSize = 13.sp, color = AccentBlue)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
        Text(
            App.self.getString(R.string.mdl_file_at, ModelHub.dir().absolutePath),
            fontSize = 10.sp,
            color = TextSecondary
        )
    }
} //本地模型单选

@Composable
internal fun ProviderDialog(current: String, onPick: (Provider) -> Unit, onClose: () -> Unit) {
    ScrimCard {
        DialogHead(stringResource(R.string.ms_pick_provider), onClose)
        Spacer(Modifier.height(8.dp))
        Column(
            Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .heightIn(max = 400.dp)
                .verticalScroll(glassScrollState())
        ) {
            //按分组渲染：推荐 / Vbai中转站 / OpenAI官方 / 国内兼容 / 聚合大模型 / 本地推理 / 自定义
            Providers.groups.forEach { (title, list) ->
                if (list.isEmpty()) return@forEach
                Text(
                    title,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    color = TextSecondary,
                    modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 3.dp)
                )
                list.forEach { p ->
                    val sel = p.id == current
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                            .liquidBg(RoundedCornerShape(10.dp)
                            , tint = if (sel) AccentBlueSoft else SurfaceMuted
                            , gate = 0.dp)
                            .tap { onPick(p) }
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        //厂商图标：内置厂商按 id 命中品牌，自定义站点优先抓它自己 base_url 的 favicon
                        BrandIcon(
                            id = p.id,
                            baseUrl = p.baseUrl,
                            name = p.name,
                            side = 20.dp
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Text(p.name, fontSize = 13.sp, color = if (sel) AccentBlue else TextPrimary)
                            Text(
                                p.baseUrl.ifBlank {
                                    if (p.id == Providers.LOCAL) stringResource(R.string.tx_d2406fdf)
                                    else stringResource(R.string.ms_need_base)
                                },
                                fontSize = 10.sp,
                                color = TextSecondary,
                                maxLines = 1
                            )
                        }
                        if (sel) Text("✓", fontSize = 13.sp, color = AccentBlue)
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.ms_pick_provider_sub), fontSize = 10.sp, color = TextSecondary)
    }
} //厂商弹窗

/** 模型多选卡片：全量列表带搜索，勾上的存进当前配置，聊天页只在这批里挑 */
@Composable
internal fun ModelPickMulti(
    models: List<String>,
    loading: Boolean,
    err: String?,
    q: String,
    onQ: (String) -> Unit,
    picked: Set<String>,
    onToggle: (String) -> Unit,
    onAll: (List<String>) -> Unit,
    onClear: () -> Unit,
    onRetry: () -> Unit,
    onAddModel: (String) -> Unit,
    onOk: () -> Unit,
    onClose: () -> Unit
) {
    val kw = q.trim()
    //已勾选但这次接口没返回的模型（站点把模型下线了）：必须列出来，否则它只存在于配置里、用户永远取消不掉，
    //最后只能删整条配置。这类项排在最前并标「已下线」
    val stale = picked.filter { it !in models }
    val all = stale + models
    val shown = if (kw.isEmpty()) all else all.filter { it.contains(kw, ignoreCase = true) }
    //手打添加用的输入：厂商接口拉不到的模型也能在这里加进来
    var addM by remember { mutableStateOf("") }
    //半角逗号分隔可以一次加多个，全角逗号一起认，空格自动去掉
    fun commitAdd() {
        if (addM.isBlank()) return
        addM.split(',', '，').map { it.trim() }.filter { it.isNotEmpty() }.forEach(onAddModel)
        addM = ""
    }
    //返回键先收卡片，别把整个设置页带出去
    BackHandler { onClose() }
    BottomSheetCard(onDismiss = onClose, maxFrac = 0.88f) {
        Box(Modifier.fillMaxWidth().padding(bottom = 6.dp), contentAlignment = Alignment.Center) {
            Box(Modifier.width(36.dp).height(4.dp).background(BorderGray, CircleShape))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.ms_pick_model),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary
                )
                Text(
                    if (loading) stringResource(R.string.ms_fetching)
                    else stringResource(R.string.ms_models_picked, picked.size),
                    fontSize = 10.sp,
                    color = TextSecondary
                )
            }
            Text(
                stringResource(R.string.ms_fetch),
                fontSize = 11.sp,
                color = AccentBlue,
                modifier = Modifier.tap { onRetry() }.padding(horizontal = 6.dp, vertical = 4.dp)
            )
        }
        Spacer(Modifier.height(8.dp))
        //搜索只过滤本地已拉到的列表，不发请求
        Row(
            Modifier
                .fillMaxWidth()
                .liquidBg(RoundedCornerShape(10.dp), tint = SurfaceMuted, gate = 0.dp)
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("⌕", fontSize = 13.sp, color = TextSecondary)
            Spacer(Modifier.width(6.dp))
            Box(Modifier.weight(1f)) {
                if (q.isEmpty()) {
                    Text(stringResource(R.string.ms_search), fontSize = 12.sp, color = TextSecondary)
                }
                BasicTextField(
                    value = q,
                    onValueChange = onQ,
                    textStyle = TextStyle(fontSize = 12.sp, color = TextPrimary),
                    singleLine = true,
                    cursorBrush = SolidColor(AccentBlue),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (q.isNotEmpty()) {
                Text(
                    "✕",
                    fontSize = 12.sp,
                    color = TextSecondary,
                    modifier = Modifier.tap { onQ("") }.padding(start = 6.dp)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.ms_select_all),
                fontSize = 11.sp,
                color = AccentBlue,
                modifier = Modifier.tap { onAll(shown) }.padding(vertical = 4.dp)
            )
            Spacer(Modifier.width(14.dp))
            Text(
                stringResource(R.string.ms_clear_all),
                fontSize = 11.sp,
                color = TextSecondary,
                modifier = Modifier.tap { onClear() }.padding(vertical = 4.dp)
            )
        }
        //手打添加：列表里没有的模型能被加进来并直接勾上，不随列表滚动，永远看得见
        Row(
            Modifier
                .fillMaxWidth()
                .padding(top = 6.dp)
                .liquidBg(RoundedCornerShape(10.dp), tint = SurfaceMuted, gate = 0.dp)
                .padding(start = 10.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.weight(1f)) {
                if (addM.isEmpty()) {
                    Text(stringResource(R.string.ms_add_model_hint), fontSize = 12.sp, color = TextSecondary)
                }
                BasicTextField(
                    value = addM,
                    onValueChange = { addM = it.take(128) },
                    textStyle = TextStyle(fontSize = 12.sp, color = TextPrimary),
                    singleLine = true,
                    cursorBrush = SolidColor(AccentBlue),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { commitAdd() }),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Text(
                stringResource(R.string.ms_add_ok),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = if (addM.isBlank()) TextSecondary else AccentBlue,
                modifier = Modifier
                    .tap { commitAdd() }
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            )
        }
        //常驻小字：placeholder 一打字就没了，说明得单独留一行
        Text(
            stringResource(R.string.ms_add_model_tip),
            fontSize = 10.sp,
            color = TextSecondary,
            lineHeight = 14.sp,
            modifier = Modifier.padding(top = 4.dp, start = 2.dp)
        )
        Spacer(Modifier.height(4.dp))
        if (err != null) {
            Text(err, fontSize = 11.sp, color = DangerRed, modifier = Modifier.padding(bottom = 6.dp))
        }
        if (loading) {
            Box(
                Modifier.fillMaxWidth().padding(vertical = 44.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(stringResource(R.string.ms_fetching), fontSize = 13.sp, color = TextSecondary)
            }
        } else {
            Column(
                Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(glassScrollState())
            ) {
                shown.forEach { m ->
                    val on = m in picked
                    val offline = m !in models //接口这次没返回：站点已下线该模型，勾着也算失效
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .liquidBg(RoundedCornerShape(12.dp), tint = if (on) AccentBlueSoft else Color.Transparent, gate = 0.dp)
                            .tap { onToggle(m) }
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Vendor prefix on its own line, model name wraps instead of clipping at the slash
                        ModelLabel(
                            model = m,
                            fontSize = 14.sp,
                            color = if (on) AccentBlue else TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        if (offline) {
                            //提示这条是「配置里还留着、但接口已经不提供」的，点一下就能取消
                            Text(
                                stringResource(R.string.ms_model_offline),
                                fontSize = 9.sp,
                                color = DangerRed,
                                modifier = Modifier.padding(end = 6.dp)
                            )
                        }
                        Text(
                            if (on) "✓" else "○",
                            fontSize = 13.sp,
                            color = if (on) AccentBlue else TextSecondary
                        )
                    }
                }
                if (shown.isEmpty()) {
                    Text(
                        stringResource(R.string.ms_no_models),
                        fontSize = 11.sp,
                        color = TextSecondary,
                        modifier = Modifier.padding(vertical = 18.dp)
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                Modifier
                    .weight(1f)
                    .liquidBg(RoundedCornerShape(12.dp), tint = SurfaceMuted, gate = 0.dp)
                    .tap { onClose() }
                    .padding(vertical = 11.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(stringResource(R.string.ms_multi_cancel), fontSize = 13.sp, color = TextPrimary)
            }
            Box(
                Modifier
                    .weight(1f)
                    .liquidBg(RoundedCornerShape(12.dp), tint = if (picked.isEmpty()) SurfaceMuted else AccentBlue, gate = 0.dp)
                    .tap { if (picked.isNotEmpty()) onOk() }
                    .padding(vertical = 11.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    stringResource(R.string.ms_multi_ok),
                    fontSize = 13.sp,
                    color = if (picked.isEmpty()) TextSecondary else OnAccent,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
} //模型多选卡片
@Composable
internal fun HttpWarnDialog(
    url: String,
    left: Int,
    onCancel: () -> Unit,
    onUseHttps: () -> Unit,
    onUseHttp: () -> Unit
) {
    val ready = left <= 0
    ScrimCard {
        DialogHead(stringResource(R.string.http_warn_title), onCancel)
        Spacer(Modifier.height(10.dp))
        Text(
            stringResource(R.string.http_warn_body, url),
            fontSize = 12.sp,
            color = TextPrimary,
            lineHeight = 18.sp
        )
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.http_warn_risk),
            fontSize = 11.sp,
            color = TextSecondary,
            lineHeight = 16.sp
        )
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                Modifier
                    .weight(1f)
                    .liquidBg(RoundedCornerShape(12.dp), tint = SurfaceMuted, gate = 0.dp)
                    .tap { onUseHttps() }
                    .padding(vertical = 11.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    stringResource(R.string.http_warn_https),
                    fontSize = 13.sp,
                    color = TextPrimary,
                    fontWeight = FontWeight.Medium
                )
            }
            Box(
                Modifier
                    .weight(1f)
                    .liquidBg(RoundedCornerShape(12.dp), tint = if (ready) AccentBlue else SurfaceMuted, gate = 0.dp)
                    .tap(enabled = ready) { if (ready) onUseHttp() }
                    .padding(vertical = 11.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    if (ready) stringResource(R.string.http_warn_use)
                    else stringResource(R.string.http_warn_wait, left),
                    fontSize = 13.sp,
                    color = if (ready) OnAccent else TextSecondary,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
} //HTTP 明文警告：5 秒后才允许确认

@Composable
internal fun ModelSheet(
    stage: String,
    providerId: String,
    models: List<String>,
    current: String,
    err: String?,
    onPickProvider: (Provider) -> Unit,
    onPickModel: (String) -> Unit,
    onBack: () -> Unit,
    onClose: () -> Unit
) {
    BottomSheetCard(onDismiss = onClose) {
        //顶部把手
        Box(Modifier.fillMaxWidth().padding(bottom = 6.dp), contentAlignment = Alignment.Center) {
            Box(Modifier.width(36.dp).height(4.dp).background(BorderGray, CircleShape))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (stage != "provider") {
                Text(
                    "‹",
                    fontSize = 20.sp,
                    color = TextSecondary,
                    modifier = Modifier
                        .tap { onBack() }
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
            Text(
                stringResource(if (stage == "provider") R.string.ms_pick_provider else R.string.ms_pick_model),
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary
            )
        }
        Spacer(Modifier.height(6.dp))
        if (stage == "loading") {
            Box(
                Modifier.fillMaxWidth().padding(vertical = 44.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(stringResource(R.string.ms_fetching), fontSize = 13.sp, color = TextSecondary)
            }
        } else {
            if (err != null) {
                Text(err, fontSize = 11.sp, color = DangerRed, modifier = Modifier.padding(bottom = 6.dp))
            }
            Column(Modifier.fillMaxWidth().verticalScroll(glassScrollState())) {
                if (stage == "provider") {
                    //与厂商弹窗同一套分组
                    Providers.groups.forEach { (title, list) ->
                        if (list.isEmpty()) return@forEach
                        Text(
                            title,
                            fontSize = 10.sp,
                            color = TextSecondary,
                            modifier = Modifier.padding(start = 4.dp, top = 6.dp, bottom = 2.dp)
                        )
                        list.forEach { p ->
                            SheetRow(
                                p.name,
                                p.baseUrl,
                                p.id == providerId,
                                icon = {
                                    //跟「厂商弹窗」同款图标：内置厂商按 id，自定义站按 base_url 抓 favicon
                                    BrandIcon(id = p.id, baseUrl = p.baseUrl, name = p.name, side = 18.dp)
                                }
                            ) { onPickProvider(p) }
                        }
                    }
                } else {
                    models.forEach { m ->
                        SheetRow(m, null, m == current) { onPickModel(m) }
                    }
                }
            }
        }
    }
} //模型选择吸附卡片

@Composable
internal fun SheetRow(
    title: String,
    sub: String?,
    selected: Boolean,
    //行首图标：厂商列表用厂商图标，模型列表传 null 不占位
    icon: (@Composable () -> Unit)? = null,
    onClick: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .liquidBg(RoundedCornerShape(12.dp), tint = if (selected) AccentBlueSoft else Color.Transparent, gate = 0.dp)
            .tap { onClick() }
            .padding(horizontal = 12.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            icon()
            Spacer(Modifier.width(10.dp))
        }
        Column(Modifier.weight(1f)) {
            // Model rows can be long (vendor/model:tag): wrap to two lines instead of clipping at the slash
            Text(
                title,
                fontSize = 15.sp,
                color = if (selected) AccentBlue else TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (!sub.isNullOrBlank()) {
                Text(sub, fontSize = 10.sp, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (selected) Text("✓", fontSize = 13.sp, color = AccentBlue)
    }
} //吸附卡片里的一行

//模型配置的说明文字在设置项里，这里不再单独弹提示

/**
 * Multi key editor used by the rotation mode: one single line box per key plus add / remove.
 * The rows are still persisted as the classic newline separated string, so [Cfg.keyList] and the
 * whole request chain keep working without any storage change.
 */
@Composable
private fun KeyRotateFields(value: String, onChange: (String) -> Unit) {
    //Trailing empty row is kept on purpose: clicking add appends a line and that line has to show
    val rows = value.split('\n').map { it.trim() }.ifEmpty { listOf("") }
    Column(Modifier.fillMaxWidth()) {
        rows.forEachIndexed { i, k ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) {
                    Field(
                        if (i == 0) stringResource(R.string.ms_keys_multi) else "",
                        k,
                        { v ->
                            //One box is one key: newlines typed pasted in are folded so the row stays single
                            val next = rows.toMutableList()
                            next[i] = v.replace('\n', ' ').replace('\r', ' ').trim()
                            onChange(next.joinToString("\n"))
                        },
                        placeholder = if (i == 0) "sk-…" else "",
                        secret = true
                    )
                }
                //At least one box stays: deleting the last one would leave no place to type a key
                if (rows.size > 1) {
                    Spacer(Modifier.width(6.dp))
                    Box(
                        Modifier
                            //Field pads 10dp above the input frame; mirror it so the bin lines up with
                            //the input box instead of floating up on the label line
                            .padding(top = 10.dp)
                            .size(30.dp)
                            .liquidBg(RoundedCornerShape(9.dp), tint = DangerRedSoft)
                            .tap {
                                val next = rows.toMutableList().also { it.removeAt(i) }
                                onChange(next.joinToString("\n"))
                            },
                        contentAlignment = Alignment.Center
                    ) { IcTrash(DangerRed, side = 12.dp, stroke = 1.5.dp) }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            GhostButton(stringResource(R.string.ms_keys_add), Modifier.height(36.dp)) {
                //Only grow when the last row already holds something, otherwise add just adds blanks
                if (rows.lastOrNull().orEmpty().isNotEmpty()) onChange(rows.joinToString("\n") + "\n")
            }
        }
    }
} //多 Key 编辑区

/** Freeze window label: minutes stored, human text shown (10 分钟 / 1 小时 / 24 小时 …) */
@Composable
private fun freezeLabel(min: Int): String = when (min) {
    10 -> stringResource(R.string.ms_freeze_10m)
    30 -> stringResource(R.string.ms_freeze_30m)
    60 -> stringResource(R.string.ms_freeze_1h)
    300 -> stringResource(R.string.ms_freeze_5h)
    600 -> stringResource(R.string.ms_freeze_10h)
    1440 -> stringResource(R.string.ms_freeze_24h)
    else -> stringResource(R.string.ms_freeze_1h)
} //冻结时长文案