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

package b.ai.ui.screen.settings.chat

import b.ai.ui.screen.settings.about.*
import b.ai.ui.screen.settings.agent.*
import b.ai.ui.screen.settings.core.*
import b.ai.ui.screen.settings.ia.*
import b.ai.ui.screen.settings.kit.*
import b.ai.ui.screen.settings.model.*
import b.ai.ui.screen.settings.perm.*
import b.ai.ui.screen.settings.ui.*
import b.ai.agent.memory.MemOrganizer
import b.ai.agent.memory.Memory
import b.ai.native.security.BxKernel
import b.ai.ui.dialog.guardStateText
import b.ai.ui.glass.glassScrollState
import b.ai.ui.dialog.GuardBusyDialog
import b.ai.ui.dialog.GuardOffDialog
import b.ai.ui.dialog.GuardProgressDialog
import b.ai.ui.dialog.GuardWarnDialog
import b.ai.ui.dialog.MaskWarnDialog
import b.ai.ui.dialog.ScrimCard
import b.ai.ui.dialog.SimpleDialog
import b.ai.ui.screen.user.Rate
import b.ai.ui.widget.AvatarView
import b.ai.ui.dialog.FlowSheet
import b.ai.ui.dialog.HostInOverlay
import b.ai.ui.dialog.PackDialog
import b.ai.ui.dialog.PermAsk
import b.ai.ui.dialog.PermAskDialog
import b.ai.ui.glass.GlassPerf
import b.ai.ui.glass.ProvideCardBackdrop
import b.ai.ui.glass.backdropPageInset
import b.ai.ui.glass.drawPageBg
import b.ai.ui.glass.glassLazyListState
import b.ai.ui.glass.glassPageLayer
import b.ai.ui.glass.liquidBg
import b.ai.ui.glass.pageBg
import b.ai.ui.screen.stat.StatUi
import b.ai.ui.screen.stat.statTab
import b.ai.ui.widget.AvatarPick
import b.ai.core.data.db.Repo
import b.ai.ui.widget.SeCard
import b.ai.ui.widget.ChoiceRow
import b.ai.ui.widget.Field
import b.ai.ui.widget.FloatTab
import b.ai.ui.widget.FloatTabBar
import b.ai.ui.widget.GhostButton
import b.ai.ui.widget.IcChevron
import b.ai.ui.widget.IcTrash
import b.ai.ui.widget.LocalPicker
import b.ai.ui.widget.MdText
import b.ai.ui.widget.PickItem
import b.ai.ui.widget.PickSheet
import b.ai.ui.widget.SectionTitle
import b.ai.ui.widget.PrimaryButton
import b.ai.ui.widget.SelectField
import b.ai.ui.widget.WsPurge
import b.ai.ui.widget.WsPurgeDialog
import b.ai.ui.widget.tap
import b.ai.core.cfg.app.Bai
import b.ai.core.net.WebWipe
import b.ai.core.task.hook.Noti
import b.ai.device.sys.a11y.AutoA11y
import b.ai.device.pet.PetSvc
import b.ai.net.api.llm.text
import b.ai.net.api.llm.ThinkRules
import b.ai.net.mi.MiConf
import b.ai.native.security.MiCrypto

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import android.os.Handler
import android.os.Build
import android.os.Looper
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import b.ai.ui.widget.SeSwitch
import androidx.compose.ui.res.painterResource
import b.ai.ui.widget.SeSwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.agent.run.Agent
import b.ai.agent.tool.Tools
import android.app.Activity
import b.ai.core.media.img.Avatar
import b.ai.core.model.voice.Audio
import b.ai.core.model.voice.AsrPresets
import b.ai.core.data.io.Backup
import b.ai.native.security.Guard
import b.ai.core.cfg.app.Cfg
import b.ai.device.sys.island.Island
import b.ai.device.sys.island.Vendor
import b.ai.core.cfg.app.Lang
import b.ai.net.mcp.Mcp
import b.ai.native.security.Mask
import b.ai.net.mcp.McpServer
import b.ai.core.cfg.env.Env
import b.ai.core.cfg.env.PromptVars
import b.ai.core.model.voice.Speak
import b.ai.core.perm.Perms
import b.ai.agent.persona.Persona
import b.ai.agent.persona.Personas
import b.ai.core.data.profile.Profiles
import b.ai.net.api.a2a.A2aNodes
import b.ai.agent.flow.Flows
import b.ai.net.api.a2a.A2aSrv
import b.ai.core.task.alarm.Schedules
import b.ai.core.task.hook.Triggers
import b.ai.net.search.Search
import b.ai.core.plugin.skill.Skill
import b.ai.core.plugin.skill.Skills
import b.ai.core.cfg.secret.Secret
import b.ai.core.plugin.skill.SkillPacks
import b.ai.core.plugin.skill.SkillPack
import b.ai.core.media.wall.Wallpaper
import b.ai.core.model.chat.WorkMode
import b.ai.device.shell.root.Shiz
import b.ai.device.sys.alarm.Alarms
import b.ai.device.app.FChat
import b.ai.device.shell.local.Linux
import b.ai.device.pet.Pet
import b.ai.device.sys.host.PetGrant
import b.ai.device.sys.host.SecureWin
import b.ai.device.sys.probe.Router
import b.ai.device.shell.local.Toolchain
import b.ai.device.fs.Workspace
import b.ai.net.api.update.Update
import b.ai.net.doc.MaskRules
import b.ai.MainActivity
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.AccentBlueSoft
import b.ai.ui.theme.BgGray
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import b.ai.ui.theme.BorderGray
import b.ai.ui.theme.DangerRed
import b.ai.ui.theme.DangerRedSoft
import b.ai.ui.theme.OkGreen
import b.ai.ui.theme.SurfaceWhite
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.res.stringResource
import b.ai.App
import b.ai.R
//miuix 风格滑杆自绘要用的一批：Canvas 画轨道、pointerInput 吃拖动、offset 摆滑块
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import b.ai.ui.theme.FontStore
import b.ai.ui.theme.LocalAiFont
import b.ai.ui.theme.LocalUserFont
import kotlin.math.roundToInt

/** 总结补充要求可用的占位变量：取值在 Agent.summarySystem / SessionOps 里替换，这里只负责让用户点得着 */
/** 总结提示词可用的占位变量：变量名 → 会被替换成什么（点一下追加到补充要求末尾） */
private val SUM_VARS = listOf(
    "{level}" to App.self.getString(R.string.cs2_sum_name_key),
    "{words}" to App.self.getString(R.string.cs2_sum_words_key),
    "{limit}" to App.self.getString(R.string.cs2_sum_words_whole_key),
    "{keep}" to App.self.getString(R.string.cs2_sum_keep_key),
    "{budget}" to App.self.getString(R.string.cs2_sum_ctx_key)
)

/** 压缩触发方式的显示名：0 多分支 / 1 仅看用量 / 2 仅看条数 */
@Composable
private fun ctxModeLabel(mode: Int): String = stringResource(
    when (mode) {
        Cfg.CTX_MODE_USAGE -> R.string.se_cmp_usage
        Cfg.CTX_MODE_COUNT -> R.string.se_cmp_count
        else -> R.string.se_cmp_both
    }
) //压缩方式显示名

internal fun LazyListScope.chatCtxSec(stats: Pair<Int, Int>) {
    item {
    SectionTitle(stringResource(R.string.se_090), stringResource(R.string.se_091))
    SeCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.se_092), fontSize = 14.sp, color = TextPrimary)
                Text(stringResource(R.string.se2_cur_msgs, stats.first, stats.second), fontSize = 11.sp, color = TextSecondary)
            }
            SeSwitch(
                checked = Cfg.ctxAuto,
                onCheckedChange = { Cfg.ctxAuto = it },
                colors = SeSwitchDefaults.colors(checkedTrackColor = AccentBlue)
            )
        }
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.se_ctx_bg), fontSize = 14.sp, color = TextPrimary)
                Text(stringResource(R.string.se_ctx_bg_note), fontSize = 11.sp, color = TextSecondary)
            }
            //自动压缩关掉时后台压缩没有压缩可跑，灰显但仍允许预置
            SeSwitch(
                checked = Cfg.ctxBg,
                onCheckedChange = { Cfg.ctxBg = it },
                enabled = Cfg.ctxAuto,
                colors = SeSwitchDefaults.colors(checkedTrackColor = AccentBlue)
            )
        }
        Spacer(Modifier.height(8.dp))
        SelectField(
            stringResource(R.string.se_094),
            if (Cfg.ctxTotal >= 1_000_000) "1M" else "${Cfg.ctxTotal / 1000}k",
            listOf(32_000, 64_000, 128_000, 256_000, 512_000, 1_000_000),
            optionLabel = { if (it >= 1_000_000) "1M" else "${it / 1000}k" },
            isSelected = { Cfg.ctxTotal == it },
            onSelect = { Cfg.ctxTotal = it }
        )
        //配置自己带了窗口时这里的全局值不生效，不说清就会出现「改了没反应」
        if (Cfg.profCtxTotal > 0) {
            Spacer(Modifier.height(6.dp))
            Text(stringResource(R.string.se2_ctx_own), fontSize = 11.sp, color = TextSecondary)
        }
        Spacer(Modifier.height(10.dp))
        //压缩阈值滑杆 10-99：到窗口的这个比例就开始压缩，默认 70%
        //统一用本页自研的 miuix 风格 GlassSlider（标题 + 右侧当前值 + 26dp 轨道），
        //之前这里是 material3 Slider，尺寸/配色/触控区都跟其余滑杆不一致，看着像没继承主题
        GlassSlider(
            stringResource(R.string.se2_pct, Cfg.ctxPct),
            stringResource(R.string.se2_ktok, Cfg.ctxTokenBudget / 1000),
            Cfg.ctxPct.toFloat(),
            10f..99f,
            1f,
            //仅看条数时用量线不参与判定，滑杆一并灰显，别让人以为改了有用
            enabled = Cfg.ctxMode != Cfg.CTX_MODE_COUNT
        ) { Cfg.ctxPct = it.toInt() }
        Text(
            stringResource(R.string.se_097),
            fontSize = 10.sp,
            color = TextSecondary
        )
        Spacer(Modifier.height(8.dp))
        //压缩触发方式：默认多分支；用户反馈「才用一点就压」就是条数分支先到线造成的，
        //这里允许直接关掉某一条，只按自己认可的口径压
        SelectField(
            stringResource(R.string.se_cmp_mode),
            ctxModeLabel(Cfg.ctxMode),
            listOf(Cfg.CTX_MODE_BOTH, Cfg.CTX_MODE_USAGE, Cfg.CTX_MODE_COUNT),
            optionLabel = { ctxModeLabel(it) },
            isSelected = { Cfg.ctxMode == it },
            onSelect = { Cfg.ctxMode = it }
        )
        Text(
            stringResource(R.string.se_cmp_mode_note),
            fontSize = 10.sp,
            color = TextSecondary
        )
        Spacer(Modifier.height(8.dp))
        SelectField(
            stringResource(R.string.se_098),
            stringResource(R.string.se2_n_items, Cfg.ctxKeep),
            listOf(4, 8, 16),
            optionLabel = { stringResource(R.string.se2_n_items, it) },
            isSelected = { Cfg.ctxKeep == it },
            onSelect = { Cfg.ctxKeep = it }
        )
        Spacer(Modifier.height(8.dp))
        //未压缩条数阈值：10~150，滑到最右 150 视为无限制；仅在「多分支 / 仅看条数」下参与判定
        GlassSlider(
            stringResource(R.string.se_cmp_cnt_label),
            if (Cfg.ctxCountUnlimited) stringResource(R.string.se_cmp_nolimit)
            else stringResource(R.string.se2_n_items, Cfg.ctxMsgCount),
            Cfg.ctxMsgCount.toFloat(),
            Cfg.CTX_COUNT_MIN.toFloat()..Cfg.CTX_COUNT_MAX.toFloat(),
            10f,
            enabled = Cfg.ctxMode != Cfg.CTX_MODE_USAGE
        ) { Cfg.ctxMsgCount = it.roundToInt() }
        Text(
            stringResource(R.string.se_cmp_cnt_note),
            fontSize = 10.sp,
            color = TextSecondary
        )
        Spacer(Modifier.height(8.dp))
        // Model preference when a request is re-sent after a context compaction
        SelectField(
            stringResource(R.string.ctx_resend_t),
            stringResource(if (Cfg.ctxResendLive) R.string.ctx_resend_live else R.string.ctx_resend_inherit),
            listOf(false, true),
            optionLabel = { stringResource(if (it) R.string.ctx_resend_live else R.string.ctx_resend_inherit) },
            isSelected = { Cfg.ctxResendLive == it },
            onSelect = { Cfg.ctxResendLive = it }
        )
        Text(
            stringResource(R.string.ctx_resend_note),
            fontSize = 10.sp,
            color = TextSecondary
        )
        Spacer(Modifier.height(8.dp))
        //摘要档位：字数上限跟着档位走，具体写多少由总结模型按内容自己控
        SelectField(
            stringResource(R.string.tx_ecc33185),
            b.ai.core.model.chat.Sum.levelName(Cfg.summaryLevel),
            listOf(0, 1, 2),
            optionLabel = { b.ai.core.model.chat.Sum.levelName(it) },
            isSelected = { Cfg.summaryLevel == it },
            onSelect = { Cfg.summaryLevel = it }
        )
        Spacer(Modifier.height(8.dp))
        //总结用模型：留空跟随聊天选中的那条配置，选了就单独走它的 base_url / Key / 模型
        val sumProfiles = Profiles.list
        val sumCur = sumProfiles.firstOrNull { it.id == Cfg.summaryProfileId }
        SelectField(
            stringResource(R.string.tx_637321f6),
            sumCur?.label ?: App.self.getString(R.string.tx_929ea71b),
            listOf("") + sumProfiles.map { it.id },
            optionLabel = { id -> sumProfiles.firstOrNull { it.id == id }?.label ?: App.self.getString(R.string.tx_929ea71b) },
            isSelected = { it == Cfg.summaryProfileId },
            onSelect = { Cfg.summaryProfileId = it }
        )
        Spacer(Modifier.height(8.dp))
        //标题生成用模型：同一套候选，留空跟随当前聊天；新建会话取名只花几十 token
        val titleCur = sumProfiles.firstOrNull { it.id == Cfg.titleProfileId }
        SelectField(
            stringResource(R.string.tx_3c70a377),
            titleCur?.label ?: App.self.getString(R.string.tx_929ea71b),
            listOf("") + sumProfiles.map { it.id },
            optionLabel = { id -> sumProfiles.firstOrNull { it.id == id }?.label ?: App.self.getString(R.string.tx_929ea71b) },
            isSelected = { it == Cfg.titleProfileId },
            onSelect = { Cfg.titleProfileId = it }
        )
        Spacer(Modifier.height(10.dp))
        //总结补充要求：留空不追加，填了拼在内置提示词后面；自动总结、立即总结与长按重总结都走它
        Field(
            label = stringResource(R.string.se_sum_prompt),
            value = Cfg.summaryPrompt,
            onValueChange = { Cfg.summaryPrompt = it },
            //空输入框里直接给说明：这一栏只做「补充」，内置段落骨架不动
            placeholder = App.self.getString(R.string.cs2_sum_extra_ph),
            singleLine = false,
            minLines = 3
        )
        Spacer(Modifier.height(6.dp))
        Spacer(Modifier.height(12.dp))
        //可用变量：一行一个，左边变量名可点插入，右边写清这个变量会被替换成什么
        Text(App.self.getString(R.string.cs2_sum_vars), fontSize = 11.sp, color = TextSecondary)
        Spacer(Modifier.height(4.dp))
        Column(Modifier.fillMaxWidth()) {
            SUM_VARS.forEach { (v, desc) ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        //整行可点：省得只点得中那个小胶囊
                        .tap {
                            //分隔符按需补：空内容直接写，末尾是空白就只追加
                            val cur = Cfg.summaryPrompt
                            Cfg.summaryPrompt = when {
                                cur.isBlank() -> v
                                cur.last().isWhitespace() -> cur + v
                                else -> cur + " " + v
                            }
                        }
                        .padding(vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        v,
                        fontSize = 11.sp,
                        color = AccentBlue,
                        modifier = Modifier
                            .liquidBg(RoundedCornerShape(8.dp), tint = AccentBlueSoft, gate = 0.dp)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(desc, fontSize = 10.sp, color = TextSecondary, modifier = Modifier.weight(1f))
                }
            }
        } //变量逐行列表
    }

    }
} //上下文与压缩子页

/** 记忆条数滑块的右端：拉到最右端视为不限（存 0），避开了再造一个「不限」开关 */
private const val MEM_MAX = 100f

/**注入块：本机实时信息拼进系统提示。项与项之间互不影响，开一项发一项，全关就一个字都不多发 */
@Composable
internal fun InjectBlock() {
    Spacer(Modifier.height(14.dp))
    SectionTitle(stringResource(R.string.se_017), stringResource(R.string.se_104))
    SeCard {
        val ctx = LocalContext.current
        //位置权限不在自动申请清单里：只有你真的打开这个开关才弹，免得缺权限卡住工具调用
        val locPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
            Cfg.injectPlace = it
        }
        //精确位置要单独要权限：用户开了「精确位置注入」才弹
        val finePerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { m ->
            Cfg.injectPrecise = m[Manifest.permission.ACCESS_FINE_LOCATION] == true
        }
        //注入项：每项一条开关，开一项注入一项；拼接顺序跟这里的顺序一致
        CapSwitch(stringResource(R.string.cs2_inj_time), App.self.getString(R.string.cs2_inj_time_sub), Cfg.injectTime) { Cfg.injectTime = it }
        Spacer(Modifier.height(6.dp))
        CapSwitch(stringResource(R.string.cs2_inj_batt), App.self.getString(R.string.cs2_inj_batt_sub), Cfg.injectBattery) { Cfg.injectBattery = it }
        Spacer(Modifier.height(6.dp))
        //位置：没授权先要权限，授权回调里再落地开关，避免出现「开关亮了但没权限」
        CapSwitch(stringResource(R.string.cs2_inj_place), App.self.getString(R.string.cs2_inj_place_sub), Cfg.injectPlace) { on ->
            if (on && !Env.hasPlacePerm(ctx)) {
                locPerm.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
            } else {
                Cfg.injectPlace = on
            }
        }
        //子项紧跟父开关：展开的内容落在「位置」下面，不掉到整卡最底部
        FollowBlock(Cfg.injectPlace) {
            Spacer(Modifier.height(6.dp))
            CapSwitch(
                stringResource(R.string.se_366),
                when {
                    !Cfg.injectPrecise -> stringResource(R.string.se_368)
                    Env.hasFinePerm(ctx) -> stringResource(R.string.se_367)
                    else -> stringResource(R.string.se_114)
                },
                Cfg.injectPrecise
            ) { on ->
                if (on && !Env.hasFinePerm(ctx)) {
                    finePerm.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        )
                    )
                } else {
                    Cfg.injectPrecise = on
                }
            }
            Spacer(Modifier.height(6.dp))
            CapSwitch(
                stringResource(R.string.se_369),
                if (Cfg.placeGeo) stringResource(R.string.se_370) else stringResource(R.string.se_371),
                Cfg.placeGeo
            ) { Cfg.placeGeo = it }
        } //位置子项
        Spacer(Modifier.height(6.dp))
        //通知：系统侧要单独授权，缺权限就跳到授权页
        CapSwitch(stringResource(R.string.tk_notice), App.self.getString(R.string.cs2_inj_noti_sub), Cfg.injectNoti) { on ->
            if (on && !b.ai.core.task.hook.Noti.allow(ctx)) {
                Cfg.injectNoti = true
                PermAsk.kind.value = "noti"
            } else {
                Cfg.injectNoti = on
            }
        }
        //子项紧跟父开关：通知条数只在「通知」下面出现
        FollowBlock(Cfg.injectNoti) {
            Spacer(Modifier.height(6.dp))
            NotiLimitRow()
        } //通知子项
        Spacer(Modifier.height(6.dp))
        //用量：使用情况访问权限同理
        CapSwitch(stringResource(R.string.se_116), App.self.getString(R.string.cs2_inj_usage_sub), Cfg.injectUsage) { on ->
            if (on && !b.ai.core.data.usage.Usage.allow(ctx)) {
                Cfg.injectUsage = true
                PermAsk.kind.value = "usage"
            } else {
                Cfg.injectUsage = on
            }
        }
        Spacer(Modifier.height(6.dp))
        CapSwitch(stringResource(R.string.tx_1aed6ccf), App.self.getString(R.string.cs2_inj_dev_sub), Cfg.injectDevice) { Cfg.injectDevice = it }
        Spacer(Modifier.height(6.dp))
        CapSwitch(stringResource(R.string.tx_44e4d7a3), App.self.getString(R.string.cs2_inj_mem_sub), Cfg.injectMem) { Cfg.injectMem = it }
        //子项紧跟父开关：记忆条数滑块贴在「记忆」下面，默认 35，拉到最右端 = 不限
        FollowBlock(Cfg.injectMem) {
            Spacer(Modifier.height(8.dp))
            GlassSlider(
                stringResource(R.string.cs2_inj_mem_n),
                if (Cfg.injectMemCount <= 0) stringResource(R.string.se_tool_to_off) else stringResource(R.string.se2_n_items, Cfg.injectMemCount),
                if (Cfg.injectMemCount <= 0) MEM_MAX else Cfg.injectMemCount.toFloat().coerceAtMost(MEM_MAX),
                1f..MEM_MAX,
                1f
            ) { v ->
                val n = v.toInt()
                //拉到最右端存 0 = 不限，其余按实际条数存
                Cfg.injectMemCount = if (n >= MEM_MAX.toInt()) 0 else n
            }
        } //记忆子项
        Spacer(Modifier.height(6.dp))
        //一条状态行：把「哪几项真的生效」说清，避免勾了没反应时找不到原因
        Text(
            injectSummary(ctx),
            fontSize = 10.sp,
            color = TextSecondary
        )
    }
} //注入块

/** 注入项状态摘要：只报当前开着的项，全关时给一句提示 */
private fun injectSummary(ctx: android.content.Context): String {
    val on = ArrayList<String>(7)
    if (Cfg.injectTime) on.add(App.self.getString(R.string.cs2_inj_time))
    if (Cfg.injectBattery) on.add(App.self.getString(R.string.cs2_inj_batt))
    if (Cfg.injectPlace) on.add(App.self.getString(R.string.cs2_inj_place))
    if (Cfg.injectNoti) on.add(App.self.getString(R.string.tk_notice))
    if (Cfg.injectUsage) on.add(App.self.getString(R.string.se_116))
    if (Cfg.injectDevice) on.add(App.self.getString(R.string.tx_1aed6ccf))
    if (Cfg.injectMem) on.add(App.self.getString(R.string.tx_44e4d7a3))
    // Nothing enabled: one short line instead of an empty list
    if (on.isEmpty()) return App.self.getString(R.string.cs2_inj_none)
    val mem = if (!Cfg.injectMem) "" else if (Cfg.injectMemCount <= 0) App.self.getString(R.string.cs2_inj_mem_free)
    else App.self.getString(R.string.cs2_inj_mem_n_v, Cfg.injectMemCount)
    // Separator stays locale neutral: the ideographic comma only prints for CJK locales
    return App.self.getString(R.string.cs2_inj_done) + on.joinToString(App.self.getString(R.string.cs2_list_sep)) + mem
} //注入摘要

internal fun LazyListScope.chatSessionSec(
    stats: Pair<Int, Int>,
    onOpenImport: () -> Unit
) {
    item {
    Spacer(Modifier.height(14.dp))
    SectionTitle(stringResource(R.string.se_021), stringResource(R.string.se_129))
    SeCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(Agent.sessionTitle.ifBlank { stringResource(R.string.ag_new_session) }, fontSize = 13.sp, color = TextPrimary, maxLines = 1)
                Text(
                    stringResource(R.string.se2_rec, stats.first, stats.second, Agent.sessions.size),
                    fontSize = 11.sp,
                    color = TextSecondary
                )
            }
            GhostButton(stringResource(R.string.se_131), modifier = Modifier.height(38.dp)) { Agent.newSession() }
        }
    }

    }

    //会话列表：默认展开 5 条，「展开更多」每次多 5 条；每行右侧是操作菜单
    sessionListSec()

    dsImportEntry(onOpenImport)

    item {
    Spacer(Modifier.height(14.dp))
    SectionTitle(stringResource(R.string.se_023), stringResource(R.string.se_132))
    WsSection()
    }
} //会话与导出子页

/** 收藏夹子页：按会话聚合消息级收藏，点「打开」跳到聊天页并定位到那条消息 */
internal fun LazyListScope.chatStarSec(onOpenChat: (String, Long) -> Unit) {
    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(App.self.getString(R.string.star_title), App.self.getString(R.string.cs2_star_sub))
        SeCard {
            val hits = remember { Repo.starred() }
            if (hits.isEmpty()) {
                Text(App.self.getString(R.string.cs2_star_empty2), fontSize = 12.sp, color = TextSecondary)
            }
            //同一会话的收藏折成一行，按最近收藏时间倒序
            val groups = hits.groupBy { it.sessionId }.entries
                .sortedByDescending { e -> e.value.maxOf { it.at } }
            groups.forEachIndexed { i, e ->
                if (i > 0) {
                    Spacer(Modifier.height(8.dp))
                }
                val sid = e.key
                val list = e.value
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            list.firstOrNull()?.title?.ifBlank { App.self.getString(R.string.star_untitled) } ?: App.self.getString(R.string.star_untitled),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary,
                            maxLines = 1
                        )
                        Text(
                            App.self.getString(R.string.cs2_star_count, list.size) +
                                list.first().msg.content.replace("\n", " ").take(40),
                            fontSize = 10.sp,
                            color = TextSecondary,
                            maxLines = 1
                        )
                    }
                    GhostButton(App.self.getString(R.string.fb_att_open), modifier = Modifier.height(34.dp)) {
                        //原来只 openSession：设置页还留在原地，界面上什么都不动，看着就是「没反应」。
                        //现在交给外层切页面，并带上该会话里最近那条收藏的消息 id，聊天页会滚过去定位
                        val mid = list.maxByOrNull { it.at }?.msg?.id ?: 0L
                        onOpenChat(sid, mid)
                        Agent.refreshSessions()
                    }
                }
            }
        }
    }
} //收藏夹子页


/** 输入与输出：回复怎么展示/怎么流式、草稿怎么存、输出偏好常驻文案；与提示词优化分开 */
/**注入 → 输入 → 输出：按「喂进去什么 / 你自己写什么 / 回来的东西怎么显示」重新排，注入与输入改得最勤所以放前面 */
internal fun LazyListScope.chatInOutSec() {
    //第一块：注入（本机实时信息）
    item { InjectBlock() }

    //第二块：输入（草稿怎么存）
    item {
    Spacer(Modifier.height(14.dp))
    SectionTitle(App.self.getString(R.string.cs2_sec_input), stringResource(R.string.tx_b472edb3))
    SeCard {
        //输入框本体：行数上限决定输入栏能长多高，超出的文字在框内滚动
        GlassSlider(
            stringResource(R.string.ui_input_lines),
            stringResource(R.string.ui_input_lines_v, Cfg.inputLines),
            Cfg.inputLines.toFloat(),
            1f..12f,
            step = 1f
        ) { Cfg.inputLines = it.toInt() }
        Spacer(Modifier.height(8.dp))
        GlassSlider(
            stringResource(R.string.ui_input_max_h),
            "${Cfg.inputMaxH} dp",
            Cfg.inputMaxH.toFloat(),
            200f..800f,
            step = 20f
        ) { Cfg.inputMaxH = it.toInt() }
        Spacer(Modifier.height(6.dp))
        Text(stringResource(R.string.ui_input_note), fontSize = 10.sp, color = TextSecondary)
        Spacer(Modifier.height(10.dp))
        //图片默认不落盘：草稿里只留文字与文件引用，隐私风险与体积都能控住
        CapSwitch(
            stringResource(R.string.tx_4f3d139b),
            if (Cfg.draftKeepImg) stringResource(R.string.tx_a114c7a8) else stringResource(R.string.tx_79a86fd2),
            Cfg.draftKeepImg
        ) { Cfg.draftKeepImg = it }
        Spacer(Modifier.height(8.dp))
        //编辑态也要进草稿：关掉后切会话就退出编辑，再发出去会变成新的一条
        CapSwitch(
            stringResource(R.string.cs_draft_keep_edit),
            if (Cfg.draftKeepEdit) stringResource(R.string.cs_draft_keep_edit_on)
            else stringResource(R.string.cs_draft_keep_edit_off),
            Cfg.draftKeepEdit
        ) { Cfg.draftKeepEdit = it }
        //有效期是跟随项：只有「保留图片」开着（草稿真的落盘）才滑下来，关着时整项不存在
        FollowBlock(Cfg.draftKeepImg) {
            Spacer(Modifier.height(8.dp))
            SelectField(
                stringResource(R.string.tx_090286ed),
                if (Cfg.draftDays <= 0) stringResource(R.string.tx_5756d0e9) else stringResource(R.string.tx_5cd47992, Cfg.draftDays),
                listOf(0, 1, 3, 7, 30),
                optionLabel = { if (it <= 0) stringResource(R.string.tx_5756d0e9) else stringResource(R.string.tx_52273aab, it) },
                isSelected = { Cfg.draftDays == it },
                onSelect = { Cfg.draftDays = it }
            )
            Text(
                stringResource(R.string.tx_0dd7ef22),
                fontSize = 10.sp,
                color = TextSecondary
            )
        }
    }
    }

    //第三块：输出（回复信息 + 输出偏好，同一张卡里上下两段）
    item {
    Spacer(Modifier.height(14.dp))
    SectionTitle(App.self.getString(R.string.cs2_sec_output), stringResource(R.string.tx_1e4ab751))
    SeCard {
        //附带请求信息：默认收起的一行，点开才逐项列开关；每项一条独立开关，全部默认开启
        MetaFold()
        Spacer(Modifier.height(8.dp))
        //Waifu 模式决定回复怎么切成多条，跟「显示什么」是同一类事，所以归到回复信息里
        CapSwitch(stringResource(R.string.se_175), stringResource(R.string.se_176), Cfg.waifuMode) {
            Cfg.waifuMode = it
        }
        //分句气泡动画依赖上面那条：只有切成多条时才有「一条条弹出来」的画面
        FollowBlock(Cfg.waifuMode) {
            Spacer(Modifier.height(8.dp))
            CapSwitch(
                stringResource(R.string.se_wbounce_t),
                stringResource(R.string.se_wbounce_d),
                Cfg.waifuBounce
            ) { Cfg.waifuBounce = it }
            Spacer(Modifier.height(8.dp))
            //更真实的分句引擎：切得更碎 + 气泡收窄到屏宽 3/7 + 更自然的弹出动画
            CapSwitch(
                stringResource(R.string.se_wreal_t),
                stringResource(R.string.se_wreal_d),
                Cfg.waifuReal
            ) { Cfg.waifuReal = it }
            Spacer(Modifier.height(8.dp))
            //打字速度：既决定两条气泡的间隔，也决定「正在输入」停留多久
            GlassSlider(
                stringResource(R.string.se_wtype_t),
                stringResource(R.string.se_wtype_v, Cfg.waifuTypeMs),
                Cfg.waifuTypeMs.toFloat(),
                20f..150f,
                step = 5f
            ) { Cfg.waifuTypeMs = it.toInt() }
            Spacer(Modifier.height(8.dp))
            CapSwitch(
                stringResource(R.string.se_wtyping_t),
                stringResource(R.string.se_wtyping_d),
                Cfg.waifuTyping
            ) { Cfg.waifuTyping = it }
        }
        Spacer(Modifier.height(8.dp))
        CapSwitch(
            stringResource(R.string.se_ns_t),
            if (Cfg.noStream) stringResource(R.string.se_ns_on) else stringResource(R.string.se_ns_off),
            Cfg.noStream
        ) { Cfg.noStream = it }
        //失败重试不在这里：见页面末尾单独一张「失败重试」卡
        Spacer(Modifier.height(14.dp))
        //输出偏好：常驻拼进系统提示，跟角色人设并行不覆盖
        Field(
            label = stringResource(R.string.tx_c083b46f),
            value = Cfg.replyStyle,
            onValueChange = { Cfg.replyStyle = it },
            placeholder = stringResource(R.string.tx_214a7d7d),
            singleLine = false,
            minLines = 3
        )
        Text(
            stringResource(R.string.tx_5489c494),
            fontSize = 10.sp,
            color = TextSecondary
        )
    }
    }

    //失败重试与个人偏好都作为本页的卡片，不再各自单开二级页
    chatRetrySec()
    chatPrefSec()

} //注入输入与输出子页

/**
 * 失败重试子页：总开关 +（开关打开后才下发的）状态码勾选 / 重试次数 / 间隔秒数。
 * 依赖项一律走 FollowBlock，跟其它设置页「开关 → 展开」的交互保持一致。
 */
internal fun LazyListScope.chatRetrySec() {
    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.se_pg_retry), stringResource(R.string.se_pg_retry_sub))
        SeCard {
            CapSwitch(
                stringResource(R.string.se_retry_on_t),
                stringResource(R.string.se_retry_on_d),
                Cfg.retryOn
            ) { Cfg.retryOn = it }
            //总开关关着时，下面的次数 / 状态码 / 间隔整块不存在，避免「看着开着其实不生效」
            FollowBlock(Cfg.retryOn) {
                Spacer(Modifier.height(10.dp))
                Text(stringResource(R.string.se_retry_codes_t), fontSize = 13.5.sp, color = TextPrimary)
                Text(
                    stringResource(R.string.se_retry_codes_d),
                    fontSize = 10.sp,
                    color = TextSecondary
                )
                Spacer(Modifier.height(8.dp))
                //状态码多选：全选中就是「只要失败就重试」；网络错误单独算一项（没有状态码）
                RetryCodeChips()
                Spacer(Modifier.height(14.dp))
                //自定义状态码：预设里没有的码在这里补，运行时与预设码等价
                RetryCustomCodes()
                Spacer(Modifier.height(14.dp))
                GlassSlider(
                    stringResource(R.string.se_retry_t),
                    stringResource(R.string.se_retry_v, Cfg.msgRetry),
                    Cfg.msgRetry.toFloat(),
                    1f..10f,
                    step = 1f
                ) { Cfg.msgRetry = it.toInt() }
                Spacer(Modifier.height(10.dp))
                GlassSlider(
                    stringResource(R.string.se_retry_gap_t),
                    stringResource(R.string.se_retry_gap_v, Cfg.retryGap),
                    Cfg.retryGap.toFloat(),
                    1f..15f,
                    step = 1f
                ) { Cfg.retryGap = it.toInt() }
                Spacer(Modifier.height(6.dp))
                Text(
                    stringResource(R.string.se_retry_d),
                    fontSize = 10.sp,
                    color = TextSecondary
                )
            }
        }
    }
} //失败重试子页

/**
 * 状态码多选芯片：第一枚「全部」是一键全选 / 全不选，其余每枚对应一个 HTTP 状态码。
 * 全选中等价于「只要请求失败就重试」，这也正是默认值。
 */
@Composable
private fun RetryCodeChips() {
    val haptic = switchHaptic()
    val picked = Cfg.retryCodes
    val all = Cfg.RETRY_ALL.toSet()
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        //全选 / 清空：默认全选，清空后等于「不重试任何错误」，Agent 侧自然会跳过重试
        RetryCodeChip(
            label = stringResource(R.string.se_retry_all),
            on = picked.containsAll(all)
        ) {
            haptic()
            Cfg.retryCodes = if (picked.containsAll(all)) emptySet() else all
        }
        //逐项：0 是网络错误的伪状态码，单独有文案，不显示成「0」
        Cfg.RETRY_ALL.forEach { code ->
            RetryCodeChip(
                label = if (code == Cfg.RETRY_NET) stringResource(R.string.se_retry_net) else code.toString(),
                on = code in picked
            ) {
                haptic()
                Cfg.retryCodes = if (code in picked) picked - code else picked + code
            }
        }
    }
} //状态码芯片组

/**
 * Custom retry codes: chips for what the user already added, plus one input row to add another.
 * Preset codes stay in [RetryCodeChips]; a custom code behaves identically on the agent side, it
 * just lives in its own list so it can be removed without hunting for it in the preset row.
 */
@Composable
private fun RetryCustomCodes() {
    val haptic = switchHaptic()
    val custom = Cfg.retryCustom
    var draft by remember { mutableStateOf("") }
    var msg by remember { mutableStateOf("") }
    Text(stringResource(R.string.se_retry_custom_t), fontSize = 13.5.sp, color = TextPrimary)
    Text(stringResource(R.string.se_retry_custom_d), fontSize = 10.sp, color = TextSecondary)
    if (custom.isNotEmpty()) {
        Spacer(Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            custom.sorted().forEach { code ->
                //Custom chips carry a trailing x so removing one is a single tap
                RetryCodeChip(
                    label = "$code ×",
                    on = true
                ) {
                    haptic()
                    Cfg.removeRetryCustom(code)
                }
            }
        }
    }
    Spacer(Modifier.height(8.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f)) {
            Field(
                label = "",
                value = draft,
                onValueChange = { v ->
                    //Keep the field numeric only: a status code has no letters
                    draft = v.filter { it.isDigit() }.take(3)
                    msg = ""
                },
                placeholder = stringResource(R.string.se_retry_custom_ph)
            )
        }
        Spacer(Modifier.width(8.dp))
        GhostButton(stringResource(R.string.se_retry_custom_add)) {
            val code = draft.trim().toIntOrNull()
            when {
                code == null -> msg = b.ai.App.self.getString(R.string.se_retry_custom_bad)
                Cfg.addRetryCustom(code) -> {
                    haptic()
                    draft = ""
                    msg = ""
                }
                //Out of 100..599 or the list is already full
                else -> msg = b.ai.App.self.getString(
                    if (code !in Cfg.RETRY_CODE_MIN..Cfg.RETRY_CODE_MAX) R.string.se_retry_custom_bad
                    else R.string.se_retry_custom_full
                )
            }
        }
    }
    if (msg.isNotBlank()) {
        Spacer(Modifier.height(6.dp))
        Text(msg, fontSize = 10.5.sp, color = DangerRed)
    }
} //自定义状态码

/** 单枚芯片：选中时浅主题底 + 主题字，未选中就是普通白底 */
@Composable
private fun RetryCodeChip(label: String, on: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .liquidBg(
                RoundedCornerShape(50),
                tint = if (on) AccentBlueSoft else SurfaceWhite,
                gate = 0.dp
            )
            .tap { onClick() }
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            label,
            fontSize = 11.sp,
            color = if (on) AccentBlue else TextSecondary
        )
    }
} //单枚状态码芯片

/**
 * 附带请求信息：收起时只占一行，显示「已开/总数」，点一下展开成逐项开关。
 * 每一项都是一条独立开关（不是芯片多选），默认全开；不用的时候整行收起，不占版面。
 */
@Composable
private fun MetaFold() {
    //展开状态只活在本页生命周期里：离开设置页就回到收起，跟其它折叠块一致
    var open by remember { mutableStateOf(false) }
    //顶层三组：用量、速度、请求信息（后者的子项再逐条列在下面）
    val top = listOf(Cfg.showUsage, Cfg.showSpeed, Cfg.showMeta)
    Row(
        Modifier
            .fillMaxWidth()
            .tap { open = !open }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.cs2_meta_title), fontSize = 13.5.sp, color = TextPrimary)
            Text(
                stringResource(R.string.cs2_meta_sub),
                fontSize = 10.5.sp,
                color = TextSecondary
            )
        }
        Spacer(Modifier.width(10.dp))
        //收起时给个进度：一眼看出还有几项开着，不用展开
        Text("${top.count { it }}/${top.size}", fontSize = 12.sp, color = AccentBlue)
    } //折叠标题行
    FollowBlock(open) {
        Spacer(Modifier.height(6.dp))
        //用量：token 数一定显，速度单独一项
        CapSwitch(stringResource(R.string.se_116), stringResource(R.string.cs2_meta_usage_sub), Cfg.showUsage) { Cfg.showUsage = it }
        Spacer(Modifier.height(6.dp))
        CapSwitch(stringResource(R.string.cs2_meta_speed), stringResource(R.string.cs2_meta_speed_sub), Cfg.showSpeed) { Cfg.showSpeed = it }
        Spacer(Modifier.height(6.dp))
        //请求信息总开关：关掉后下面的耗时/首字/时间/厂商/模型全部不显示
        CapSwitch(stringResource(R.string.se_119), stringResource(R.string.cs2_meta_req_sub), Cfg.showMeta) { Cfg.showMeta = it }
        FollowBlock(Cfg.showMeta) {
            Spacer(Modifier.height(6.dp))
            CapSwitch(stringResource(R.string.cs2_meta_latency), stringResource(R.string.cs2_meta_latency_sub), Cfg.showLatency) { Cfg.showLatency = it }
            Spacer(Modifier.height(6.dp))
            CapSwitch(stringResource(R.string.cs2_meta_first), stringResource(R.string.cs2_meta_first_sub), Cfg.showFirst) { Cfg.showFirst = it }
            Spacer(Modifier.height(6.dp))
            CapSwitch(stringResource(R.string.cs2_meta_time), stringResource(R.string.cs2_meta_time_sub), Cfg.showTime) { Cfg.showTime = it }
            Spacer(Modifier.height(6.dp))
            CapSwitch(stringResource(R.string.ms_provider), stringResource(R.string.cs2_meta_prov_sub), Cfg.showProvider) { Cfg.showProvider = it }
            Spacer(Modifier.height(6.dp))
            CapSwitch(stringResource(R.string.se_001), stringResource(R.string.cs2_meta_model_sub), Cfg.showModel) { Cfg.showModel = it }
        } //请求信息细分
    } //展开的子项
} //附带请求信息折叠组
/** 提示词优化：目标语种候选（auto = 自动，由模型按原文判断），关掉「保留原语言」后才出现 */
// Language labels are resolved lazily because this list is file level, outside any Composition
private val OPT_LANGS get() = listOf(
    "auto",
    App.self.getString(R.string.new_ui_speech_language_chinese),
    App.self.getString(R.string.cs2_lang_en),
    App.self.getString(R.string.cs2_lang_ja),
    App.self.getString(R.string.cs2_lang_ko),
    App.self.getString(R.string.cs2_lang_fr),
    App.self.getString(R.string.cs2_lang_de),
    App.self.getString(R.string.cs2_lang_ru),
    App.self.getString(R.string.cs2_lang_es),
    App.self.getString(R.string.cs2_lang_pt)
)

/** 语种下拉的显示名：auto（以及历史存下的空串）都显示成「自动」 */
private fun floatLangLabel(v: String): String = if (v.isBlank() || v == "auto") App.self.getString(R.string.se_mm_proto_auto) else v

/** 优化偏好档位：管「写多少」。取值要跟 PromptOptimizer.levelRule 对齐 */
private val OPT_LEVELS = listOf("auto", "brief", "full", "detail")

/** 优化偏好风格：管「往哪个方向写」。取值要跟 PromptOptimizer.toneRule 对齐 */
private val OPT_TONES = listOf("auto", "strict", "code", "draw", "science")

/** 档位显示名：认不出的值一律当「自动」 */
private fun levelLabel(key: String): String = when (key) {
    "brief" -> App.self.getString(R.string.cs2_lv_min)
    "full" -> App.self.getString(R.string.cs2_lv_full)
    "detail" -> App.self.getString(R.string.cs2_lv_detail)
    else -> App.self.getString(R.string.se_mm_proto_auto)
} //档位名

/** 风格显示名：认不出的值一律当「自动」 */
private fun toneLabel(key: String): String = when (key) {
    "strict" -> App.self.getString(R.string.cs2_sty_rigor)
    "code" -> App.self.getString(R.string.mode_code)
    "draw" -> App.self.getString(R.string.cs2_sty_draw)
    "science" -> App.self.getString(R.string.cs2_sty_sci)
    else -> App.self.getString(R.string.se_mm_proto_auto)
} //风格名

internal fun LazyListScope.chatPromptSec() {
    item {
    Spacer(Modifier.height(14.dp))
    SectionTitle(stringResource(R.string.tx_a2d86e87), stringResource(R.string.tx_0e48617f))
    SeCard {
        //总开关：关掉后输入框不再出现魔法棒，下面所有优化选项一并收起（与语音引擎「关闭」同一套交互）
        CapSwitch(
            App.self.getString(R.string.se_pg_prompt),
            if (Cfg.promptOptOn) App.self.getString(R.string.cs2_po_on_sub) else App.self.getString(R.string.cs2_po_off_sub),
            Cfg.promptOptOn
        ) { Cfg.promptOptOn = it }
        FollowBlock(Cfg.promptOptOn) {
        val profiles = Profiles.list
        val cur = profiles.firstOrNull { it.id == Cfg.promptOptProfileId }
        //留空跟随当前聊天：省一份配置，多数人不需要单独开专用模型
        SelectField(
            stringResource(R.string.tx_c7049188),
            cur?.label ?: App.self.getString(R.string.tx_929ea71b),
            listOf("") + profiles.map { it.id },
            optionLabel = { id -> profiles.firstOrNull { it.id == id }?.label ?: App.self.getString(R.string.tx_929ea71b) },
            isSelected = { it == Cfg.promptOptProfileId },
            onSelect = { Cfg.promptOptProfileId = it }
        )
        Spacer(Modifier.height(8.dp))
        //保留原语言：中英混写时不至于被模型统一翻成英文
        CapSwitch(
            stringResource(R.string.tx_b886dc73),
            if (Cfg.promptOptKeep) stringResource(R.string.tx_d28ecec9) else stringResource(R.string.tx_7ec62ce2),
            Cfg.promptOptKeep
        ) { Cfg.promptOptKeep = it }
        //关掉「保留原语言」才出现目标语种：空 = 默认语种（不改语言），选了就要求结果统一成该语种
        FollowBlock(!Cfg.promptOptKeep) {
            Spacer(Modifier.height(8.dp))
            SelectField(
                App.self.getString(R.string.cs2_po_lang),
                floatLangLabel(Cfg.promptOptLang),
                OPT_LANGS,
                optionLabel = { floatLangLabel(it) },
                isSelected = { it == Cfg.promptOptLang },
                onSelect = { Cfg.promptOptLang = it }
            )
            Spacer(Modifier.height(6.dp))
            // 语义写清楚：「保留」是原文语种不动，「不保留」才按这里选的语种统一输出
            Text(
                App.self.getString(R.string.cs2_po_keep_lang_a) +
                    App.self.getString(R.string.cs2_po_keep_lang_b),
                fontSize = 10.sp,
                color = TextSecondary
            )
        } //语种下拉
        Spacer(Modifier.height(8.dp))
        //永不询问优化方向：默认开。开了以后优化器不许反问，哪怕原话只有一个字也自己补全，补不了就原样返回
        CapSwitch(
            App.self.getString(R.string.cs2_po_noask),
            if (Cfg.promptOptNoAsk) App.self.getString(R.string.cs2_po_noask_sub) else App.self.getString(R.string.cs2_po_ask_on),
            Cfg.promptOptNoAsk
        ) { Cfg.promptOptNoAsk = it }
        Spacer(Modifier.height(8.dp))
        //自定义优化偏好：总开关，开了才展开档位与风格两个下拉（拼进优化提示词的篇幅与取向要求）
        CapSwitch(
            App.self.getString(R.string.cs2_po_pref),
            if (Cfg.promptOptPrefOn) App.self.getString(R.string.cs2_po_pref_on) else App.self.getString(R.string.cs2_po_pref_off),
            Cfg.promptOptPrefOn
        ) { Cfg.promptOptPrefOn = it }
        FollowBlock(Cfg.promptOptPrefOn) {
            Spacer(Modifier.height(8.dp))
            SelectField(
                App.self.getString(R.string.tx_9c61a929),
                levelLabel(Cfg.promptOptLevel),
                OPT_LEVELS,
                optionLabel = { levelLabel(it) },
                isSelected = { it == Cfg.promptOptLevel },
                onSelect = { Cfg.promptOptLevel = it }
            )
            Spacer(Modifier.height(8.dp))
            SelectField(
                App.self.getString(R.string.cs2_po_style),
                toneLabel(Cfg.promptOptTone),
                OPT_TONES,
                optionLabel = { toneLabel(it) },
                isSelected = { it == Cfg.promptOptTone },
                onSelect = { Cfg.promptOptTone = it }
            )
        } //偏好下拉
        Spacer(Modifier.height(8.dp))
        //开启自定义补充优化：开了才显示下面的输入框，关掉时既不显示也不往提示词里拼
        CapSwitch(
            App.self.getString(R.string.cs2_po_extra),
            if (Cfg.promptOptExtraOn) App.self.getString(R.string.cs2_po_extra_sub) else App.self.getString(R.string.cs2_po_extra_off),
            Cfg.promptOptExtraOn
        ) { Cfg.promptOptExtraOn = it }
        FollowBlock(Cfg.promptOptExtraOn) {
            Field(
                label = stringResource(R.string.tx_84e40c91),
                value = Cfg.promptOptStyle,
                onValueChange = { Cfg.promptOptStyle = it },
                placeholder = stringResource(R.string.tx_65557288),
                singleLine = false,
                minLines = 3
            )
        } //自定义方向
        } //优化总开关
    }
    }
} //提示词优化子页

internal fun LazyListScope.chatPermSec() {
    item { Spacer(Modifier.height(14.dp)) }
    permTab()
} //权限子页