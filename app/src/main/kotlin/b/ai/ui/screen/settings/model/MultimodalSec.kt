/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-02 08:40:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * 作用：模型 → 多模态子页。
 * 生图 / 生视频 / 生语音三项各填一套独立连接（协议、接口地址、密钥、模型名）
 * 与生成参数（比例、清晰度、分辨率、时长、音色、格式），不依赖模型档案，
 * 免得用户为每种能力再建一条对话模型；决策模型仍选档案（它就是个普通对话模型）。
 * 页尾是联网检索（外部搜索平台），从「扩展 → 接入」整块搬过来，只在这里维护。
 */

package b.ai.ui.screen.settings.model

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.R
import b.ai.agent.sub.ModelRef
import b.ai.core.cfg.app.Cfg
import b.ai.core.model.chat.AiSumModel
import b.ai.net.mm.MmPresets
import b.ai.net.search.Search
import b.ai.ui.theme.DangerRed
import b.ai.ui.theme.OkGreen
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.widget.SeCard
import b.ai.ui.widget.SeSwitch
import b.ai.ui.widget.Field
import b.ai.ui.widget.SectionTitle
import b.ai.ui.widget.SelectField

/** 协议族候选（与 b.ai.net.mm.MmProto 的 id 一一对应）；auto = 按地址与模型名自动判定 */
private val MmProtoIds = listOf("auto", "openai", "gemini", "dashscope", "volc", "minimax")

/** 决策模型的对话协议：Chat Completions / Responses */
private val MmChatProtos = listOf("chat", "responses")

/** 决策模型的鉴权方式（与 AuthStyle 的 id 一致） */
private val MmAuths = listOf("bearer", "x-api-key", "none")

/** 生图 / 视频的画面比例 */
private val MmAspects = listOf("1:1", "3:4", "4:3", "9:16", "16:9", "21:9")

/** 生图清晰度档：长边像素换算用（1K→1024 / 2K→2048 / 4K→4096） */
private val MmQualities = listOf("1k", "2k", "4k")

/** 生视频分辨率档：短边像素换算用 */
private val MmResolutions = listOf("480p", "720p", "1080p")

/** 生视频时长（秒） */
private val MmDurations = listOf("5", "10")

/** 生语音输出格式 */
private val MmFormats = listOf("mp3", "wav", "opus", "pcm")

/**
 * 协议 id →展示名。
 * 厂商品牌名（OpenAI / Gemini / DashScope / Volcengine Ark / MiniMax）保持原样不翻译，
 * 决策模型的两种对话协议也直接写英文；只有「自动」需要跟随语言，避免五语文案膨胀。
 */
@Composable
private fun protoLabel(id: String): String = when (id) {
    "openai" -> "OpenAI"
    "gemini" -> "Google Gemini"
    "dashscope" -> "DashScope"
    "volc" -> "Volcengine Ark"
    "minimax" -> "MiniMax"
    "chat" -> "Chat Completions"
    "responses" -> "Responses API"
    else -> stringResource(R.string.se_mm_proto_auto)
} //协议展示名

/** 鉴权方式展示名：都是 HTTP 头名，不翻译 */
private fun authLabel(id: String): String = when (id) {
    "x-api-key" -> "x-api-key"
    "none" -> "No auth"
    else -> "Authorization: Bearer"
} //鉴权展示名

/**
 * 多模态子页：生图 / 生视频 / 生语音 三张自填连接卡，各带自己的生成参数；
 * 末尾是决策模型（走模型档案）与联网检索。
 */
internal fun LazyListScope.modelMmSec() {
    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.se_aisum_t), stringResource(R.string.se_aisum_d))
        SeCard {
            // One pinned model reference for the whole block; blank follows the session model
            val cands = remember { ModelRef.candidates() }
            val byRef = remember(cands) { cands.associate { it.ref to it.label } }
            val cur = AiSumModel.ref()
            val curLabel = byRef[cur] ?: AiSumModel.label() ?: stringResource(R.string.se_aisum_follow)
            SelectField(
                label = stringResource(R.string.se_aisum_model),
                value = curLabel,
                options = listOf(ModelRef.FOLLOW) + cands.map { it.ref },
                desc = stringResource(R.string.se_aisum_model_d),
                optionLabel = { ref ->
                    if (ref.isEmpty()) stringResource(R.string.se_aisum_follow) else byRef[ref] ?: ref
                },
                isSelected = { it == cur },
                onSelect = { AiSumModel.setRef(it) }
            )
        }
    }
    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.se_pg_mm), stringResource(R.string.se_pg_mm_sub))
        SeCard {
            //生图：连接三要素 + 比例 / 清晰度
            MmConnBox(region = "image", modelHint = "gpt-image-1.5 / gemini-3-pro-image-preview / wan2.6-t2i")
            Spacer(Modifier.height(8.dp))
            SelectField(
                label = stringResource(R.string.se_mm_aspect),
                value = Cfg.mmCfg("image", "aspect").ifBlank { "1:1" },
                options = MmAspects,
                optionLabel = { it },
                isSelected = { it == Cfg.mmCfg("image", "aspect").ifBlank { "1:1" } },
                onSelect = { Cfg.setMmCfg("image", "aspect", it) }
            )
            SelectField(
                label = stringResource(R.string.se_mm_quality),
                value = Cfg.mmCfg("image", "quality").ifBlank { "1k" }.uppercase(),
                options = MmQualities,
                desc = stringResource(R.string.se_mm_quality_d),
                optionLabel = { it.uppercase() },
                isSelected = { it == Cfg.mmCfg("image", "quality").ifBlank { "1k" } },
                onSelect = { Cfg.setMmCfg("image", "quality", it) }
            )
        }
    }
    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.se_mm_video), stringResource(R.string.se_mm_video_d))
        SeCard {
            //生视频：连接三要素 + 分辨率 / 比例 / 时长
            MmConnBox(region = "video", modelHint = "sora-2-pro / doubao-seedance-1-5-pro / wan3.0-video")
            Spacer(Modifier.height(8.dp))
            SelectField(
                label = stringResource(R.string.se_mm_res),
                value = Cfg.mmCfg("video", "res").ifBlank { "720p" },
                options = MmResolutions,
                optionLabel = { it },
                isSelected = { it == Cfg.mmCfg("video", "res").ifBlank { "720p" } },
                onSelect = { Cfg.setMmCfg("video", "res", it) }
            )
            SelectField(
                label = stringResource(R.string.se_mm_aspect),
                value = Cfg.mmCfg("video", "aspect").ifBlank { "16:9" },
                options = MmAspects,
                optionLabel = { it },
                isSelected = { it == Cfg.mmCfg("video", "aspect").ifBlank { "16:9" } },
                onSelect = { Cfg.setMmCfg("video", "aspect", it) }
            )
            SelectField(
                label = stringResource(R.string.se_mm_seconds),
                value = (Cfg.mmCfg("video", "seconds").ifBlank { "5" }) + "s",
                options = MmDurations,
                optionLabel = { it + "s" },
                isSelected = { it == Cfg.mmCfg("video", "seconds").ifBlank { "5" } },
                onSelect = { Cfg.setMmCfg("video", "seconds", it) }
            )
        }
    }
    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.se_mm_voice), stringResource(R.string.se_mm_voice_d))
        SeCard {
            //生语音：连接三要素 + 音色 / 格式
            MmConnBox(region = "voice", modelHint = "gpt-4o-mini-tts / cosyvoice-v2 / speech-02-hd")
            Spacer(Modifier.height(8.dp))
            Field(
                label = stringResource(R.string.se_mm_voicename),
                value = Cfg.mmCfg("voice", "voice"),
                onValueChange = { Cfg.setMmCfg("voice", "voice", it) },
                placeholder = "alloy / longxiaochun_v2 / male-qn-qingse"
            )
            SelectField(
                label = stringResource(R.string.se_mm_format),
                value = Cfg.mmCfg("voice", "format").ifBlank { "mp3" },
                options = MmFormats,
                optionLabel = { it },
                isSelected = { it == Cfg.mmCfg("voice", "format").ifBlank { "mp3" } },
                onSelect = { Cfg.setMmCfg("voice", "format", it) }
            )
        }
    }
    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.se_mm_decision), stringResource(R.string.se_mm_decision_d))
        SeCard {
            //决策模型也是自填：它跟主对话模型是两回事，常换成专用小模型 / 更稳的工具调用模型
            MmConnBox(
                region = "decision",
                modelHint = "gpt-5-mini / gemini-3-flash-preview / qwen3-flash",
                protoOptions = MmChatProtos
            )
            Spacer(Modifier.height(8.dp))
            SelectField(
                label = stringResource(R.string.se_mm_auth),
                value = authLabel(Cfg.mmCfg("decision", "auth").ifBlank { "bearer" }),
                options = MmAuths,
                optionLabel = { authLabel(it) },
                isSelected = { it == Cfg.mmCfg("decision", "auth").ifBlank { "bearer" } },
                onSelect = { Cfg.setMmCfg("decision", "auth", it) }
            )
        }
    }
    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.se_mm_search_t), stringResource(R.string.se_mm_search_d))
        SeCard {
            MmSearchBox()
        }
    }
} //多模态子页

/**
 * 一套自填连接：协议 → 接口地址 → 密钥 → 模型名。
 * 地址与模型名都填了，对应工具才会下发给模型（[b.ai.net.mm.Mm.conn]）。
 * [protoOptions] 默认是生成类协议族；决策模型传对话协议（chat / responses）。
 */
@Composable
private fun MmConnBox(
    region: String,
    modelHint: String,
    protoOptions: List<String> = MmProtoIds
) {
    //预设：选一条就把协议 / 接口地址 / 模型名一次填好；密钥保持用户已填的不动
    val presets = MmPresets.of(region)
    if (presets.isNotEmpty()) {
        val pid = Cfg.mmCfg(region, "preset")
        val custom = stringResource(R.string.se_mm_preset_custom)
        SelectField(
            label = stringResource(R.string.se_mm_preset),
            value = MmPresets.find(region, pid)?.label ?: custom,
            options = listOf("") + presets.map { it.id },
            optionLabel = { id -> MmPresets.find(region, id)?.label ?: custom },
            isSelected = { it == pid },
            onSelect = { id ->
                Cfg.setMmCfg(region, "preset", id)
                MmPresets.find(region, id)?.let { p ->
                    Cfg.setMmCfg(region, "proto", p.proto)
                    Cfg.setMmCfg(region, "base", p.base)
                    Cfg.setMmCfg(region, "model", p.model)
                }
            }
        )
    }
    val raw = Cfg.mmCfg(region, "proto")
    //决策模型的协议只有两档：不在白名单里的值（含默认的 auto）一律按 chat 处理
    val proto = if ("chat" in protoOptions) {
        if (raw == "responses") "responses" else "chat"
    } else raw.ifBlank { "auto" }
    SelectField(
        label = stringResource(R.string.se_mm_proto),
        value = protoLabel(proto),
        options = protoOptions,
        desc = stringResource(R.string.se_mm_proto_d),
        optionLabel = { protoLabel(it) },
        isSelected = { it == proto },
        onSelect = { Cfg.setMmCfg(region, "proto", it) }
    )
    Field(
        label = stringResource(R.string.se_mm_base),
        value = Cfg.mmCfg(region, "base"),
        onValueChange = { Cfg.setMmCfg(region, "base", it) },
        placeholder = "https://api.openai.com/v1"
    )
    Field(
        label = stringResource(R.string.se_mm_key),
        value = Cfg.mmCfg(region, "key"),
        onValueChange = { Cfg.setMmCfg(region, "key", it) },
        placeholder = "sk-...",
        secret = true
    )
    Field(
        label = stringResource(R.string.se_mm_model),
        value = Cfg.mmCfg(region, "model"),
        onValueChange = { Cfg.setMmCfg(region, "model", it) },
        placeholder = modelHint
    )
} //自填连接行

/**
 * 联网检索：外部搜索平台多选 + 默认项 + 每个已选平台的凭据输入。
 * 平台清单来自 [Search.providers]（表驱动），这里不写死任何一家，新增平台无需改 UI。
 */
@Composable
private fun MmSearchBox() {
    val providers = Search.providers
    if (providers.isEmpty()) {
        androidx.compose.material3.Text(stringResource(R.string.se2_search_empty), fontSize = 13.sp, color = TextPrimary)
        Spacer(Modifier.height(4.dp))
        androidx.compose.material3.Text(
            stringResource(R.string.se2_search_empty2),
            fontSize = 11.sp,
            color = TextSecondary
        )
        return
    }
    val activeIds = Search.activeIds
    Text(
        stringResource(R.string.se2_search_multi),
        fontSize = 12.sp,
        color = TextSecondary
    )
    Spacer(Modifier.height(4.dp))
    // One switch per provider: every checked provider runs in parallel on each search
    providers.forEach { p ->
        Row(
            Modifier.fillMaxWidth().padding(vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(p.label, fontSize = 13.sp, color = TextPrimary)
                Text(
                    if (p.fields.isEmpty()) stringResource(R.string.se2_search_needless, p.label)
                    else p.hint,
                    fontSize = 10.sp,
                    color = if (p.fields.isEmpty()) OkGreen else TextSecondary,
                    maxLines = 2
                )
            }
            Spacer(Modifier.width(8.dp))
            SeSwitch(
                checked = p.id in activeIds,
                onCheckedChange = { on -> Search.setActive(p.id, on) }
            )
        }
    }
    val cur = Search.selected
    if (cur == null) {
        Spacer(Modifier.height(6.dp))
        Text(
            stringResource(R.string.se2_search_off),
            fontSize = 11.sp,
            color = TextSecondary
        )
        return
    }
    Spacer(Modifier.height(8.dp))
    // Default pick only matters when several providers are enabled at once
    val actives = Search.actives
    if (actives.size > 1) {
        SelectField(
            label = stringResource(R.string.se2_search_default),
            value = cur.label,
            options = actives.map { it.id },
            optionLabel = { id -> Search.byId(id)?.label ?: id },
            isSelected = { it == cur.id },
            onSelect = { Cfg.searchDefault = it }
        )
        Spacer(Modifier.height(6.dp))
    }
    // Credentials for every enabled provider so several can be filled in one visit
    actives.forEach { p ->
        if (p.fields.isNotEmpty()) {
            p.fields.forEach { f ->
                Field(
                    label = "${p.label} ${f.label}",
                    value = Cfg.searchCfg(p.id, f.id),
                    onValueChange = { Cfg.setSearchCfg(p.id, f.id, it) },
                    placeholder = f.hint,
                    secret = f.id == "key"
                )
            }
        }
        val miss = Search.missing(p)
        androidx.compose.material3.Text(
            if (miss == null) stringResource(R.string.se2_search_ok)
            else stringResource(R.string.se2_search_miss, miss.label),
            fontSize = 10.sp,
            color = if (miss == null) OkGreen else DangerRed
        )
        Spacer(Modifier.height(4.dp))
    }
} //联网检索卡片