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

package b.ai.ui.screen.settings.model.card.sec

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
import b.ai.core.model.chat.aux.AiSumModel
import b.ai.net.mm.meta.MmPresets
import b.ai.net.search.agg.Search
import b.ai.ui.theme.DangerRed
import b.ai.ui.theme.OkGreen
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.widget.base.Field
import b.ai.ui.widget.base.set.SeCard
import b.ai.ui.widget.base.set.SeSwitch
import b.ai.ui.widget.base.SectionTitle
import b.ai.ui.widget.base.set.seSecIconOn
import b.ai.ui.widget.base.SelectField

private val MmProtoIds = listOf("auto", "openai", "gemini", "dashscope", "volc", "minimax")

private val MmChatProtos = listOf("chat", "responses")

private val MmAuths = listOf("bearer", "x-api-key", "none")

private val MmAspects = listOf("1:1", "3:4", "4:3", "9:16", "16:9", "21:9")

private val MmQualities = listOf("1k", "2k", "4k")

private val MmResolutions = listOf("480p", "720p", "1080p")

private val MmDurations = listOf("5", "10")

private val MmFormats = listOf("mp3", "wav", "opus", "pcm")

@Composable
private fun protoLabel(id: String): String =
    when (id) {
        "openai" -> "OpenAI"
        "gemini" -> "Google Gemini"
        "dashscope" -> "DashScope"
        "volc" -> "Volcengine Ark"
        "minimax" -> "MiniMax"
        "chat" -> "Chat Completions"
        "responses" -> "Responses API"
        else -> stringResource(R.string.se_mm_proto_auto)
    }

private fun authLabel(id: String): String =
    when (id) {
        "x-api-key" -> "x-api-key"
        "none" -> "No auth"
        else -> "Authorization: Bearer"
    }

internal fun LazyListScope.modelMmSec() {
    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.se_aisum_t), stringResource(R.string.se_aisum_d), icon = seSecIconOn(Cfg.seNewPrefix, R.string.se_aisum_t))
        SeCard {
            val cands = remember { ModelRef.candidates() }
            val byRef = remember(cands) { cands.associate { it.ref to it.label } }
            val cur = AiSumModel.ref()
            val curLabel =
                byRef[cur] ?: AiSumModel.label() ?: stringResource(R.string.se_aisum_follow)
            SelectField(
                label = stringResource(R.string.se_aisum_model),
                value = curLabel,
                options = listOf(ModelRef.FOLLOW) + cands.map { it.ref },
                desc = stringResource(R.string.se_aisum_model_d),
                optionLabel = { ref ->
                    if (ref.isEmpty()) stringResource(R.string.se_aisum_follow)
                    else byRef[ref] ?: ref
                },
                isSelected = { it == cur },
                onSelect = { AiSumModel.setRef(it) },
            )
        }
    }
    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.se_pg_mm), stringResource(R.string.se_pg_mm_sub), icon = seSecIconOn(Cfg.seNewPrefix, R.string.se_pg_mm))
        SeCard {
            MmConnBox(
                region = "image",
                modelHint = "gpt-image-1.5 / gemini-3-pro-image-preview / wan2.6-t2i",
            )
            Spacer(Modifier.height(8.dp))
            SelectField(
                label = stringResource(R.string.se_mm_aspect),
                value = Cfg.mmCfg("image", "aspect").ifBlank { "1:1" },
                options = MmAspects,
                optionLabel = { it },
                isSelected = { it == Cfg.mmCfg("image", "aspect").ifBlank { "1:1" } },
                onSelect = { Cfg.setMmCfg("image", "aspect", it) },
            )
            SelectField(
                label = stringResource(R.string.se_mm_quality),
                value = Cfg.mmCfg("image", "quality").ifBlank { "1k" }.uppercase(),
                options = MmQualities,
                desc = stringResource(R.string.se_mm_quality_d),
                optionLabel = { it.uppercase() },
                isSelected = { it == Cfg.mmCfg("image", "quality").ifBlank { "1k" } },
                onSelect = { Cfg.setMmCfg("image", "quality", it) },
            )
        }
    }
    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.se_mm_video), stringResource(R.string.se_mm_video_d), icon = seSecIconOn(Cfg.seNewPrefix, R.string.se_mm_video))
        SeCard {
            MmConnBox(
                region = "video",
                modelHint = "sora-2-pro / doubao-seedance-1-5-pro / wan3.0-video",
            )
            Spacer(Modifier.height(8.dp))
            SelectField(
                label = stringResource(R.string.se_mm_res),
                value = Cfg.mmCfg("video", "res").ifBlank { "720p" },
                options = MmResolutions,
                optionLabel = { it },
                isSelected = { it == Cfg.mmCfg("video", "res").ifBlank { "720p" } },
                onSelect = { Cfg.setMmCfg("video", "res", it) },
            )
            SelectField(
                label = stringResource(R.string.se_mm_aspect),
                value = Cfg.mmCfg("video", "aspect").ifBlank { "16:9" },
                options = MmAspects,
                optionLabel = { it },
                isSelected = { it == Cfg.mmCfg("video", "aspect").ifBlank { "16:9" } },
                onSelect = { Cfg.setMmCfg("video", "aspect", it) },
            )
            SelectField(
                label = stringResource(R.string.se_mm_seconds),
                value = (Cfg.mmCfg("video", "seconds").ifBlank { "5" }) + "s",
                options = MmDurations,
                optionLabel = { it + "s" },
                isSelected = { it == Cfg.mmCfg("video", "seconds").ifBlank { "5" } },
                onSelect = { Cfg.setMmCfg("video", "seconds", it) },
            )
        }
    }
    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.se_mm_voice), stringResource(R.string.se_mm_voice_d), icon = seSecIconOn(Cfg.seNewPrefix, R.string.se_mm_voice))
        SeCard {
            MmConnBox(region = "voice", modelHint = "gpt-4o-mini-tts / cosyvoice-v2 / speech-02-hd")
            Spacer(Modifier.height(8.dp))
            Field(
                label = stringResource(R.string.se_mm_voicename),
                value = Cfg.mmCfg("voice", "voice"),
                onValueChange = { Cfg.setMmCfg("voice", "voice", it) },
                placeholder = "alloy / longxiaochun_v2 / male-qn-qingse",
            )
            SelectField(
                label = stringResource(R.string.se_mm_format),
                value = Cfg.mmCfg("voice", "format").ifBlank { "mp3" },
                options = MmFormats,
                optionLabel = { it },
                isSelected = { it == Cfg.mmCfg("voice", "format").ifBlank { "mp3" } },
                onSelect = { Cfg.setMmCfg("voice", "format", it) },
            )
        }
    }
    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(
            stringResource(R.string.se_mm_decision),
            stringResource(R.string.se_mm_decision_d),
            icon = seSecIconOn(Cfg.seNewPrefix, R.string.se_mm_decision),
        )
        SeCard {
            MmConnBox(
                region = "decision",
                modelHint = "gpt-5-mini / gemini-3-flash-preview / qwen3-flash",
                protoOptions = MmChatProtos,
            )
            Spacer(Modifier.height(8.dp))
            SelectField(
                label = stringResource(R.string.se_mm_auth),
                value = authLabel(Cfg.mmCfg("decision", "auth").ifBlank { "bearer" }),
                options = MmAuths,
                optionLabel = { authLabel(it) },
                isSelected = { it == Cfg.mmCfg("decision", "auth").ifBlank { "bearer" } },
                onSelect = { Cfg.setMmCfg("decision", "auth", it) },
            )
        }
    }
    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(
            stringResource(R.string.se_mm_search_t),
            stringResource(R.string.se_mm_search_d),
            icon = seSecIconOn(Cfg.seNewPrefix, R.string.se_mm_search_t),
        )
        SeCard {
            MmSearchBox()
        }
    }
}

@Composable
private fun MmConnBox(
    region: String,
    modelHint: String,
    protoOptions: List<String> = MmProtoIds,
) {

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
            },
        )
    }
    val raw = Cfg.mmCfg(region, "proto")

    val proto =
        if ("chat" in protoOptions) {
            if (raw == "responses") "responses" else "chat"
        } else raw.ifBlank { "auto" }
    SelectField(
        label = stringResource(R.string.se_mm_proto),
        value = protoLabel(proto),
        options = protoOptions,
        desc = stringResource(R.string.se_mm_proto_d),
        optionLabel = { protoLabel(it) },
        isSelected = { it == proto },
        onSelect = { Cfg.setMmCfg(region, "proto", it) },
    )
    Field(
        label = stringResource(R.string.se_mm_base),
        value = Cfg.mmCfg(region, "base"),
        onValueChange = { Cfg.setMmCfg(region, "base", it) },
        placeholder = "https://api.openai.com/v1",
    )
    Field(
        label = stringResource(R.string.se_mm_key),
        value = Cfg.mmCfg(region, "key"),
        onValueChange = { Cfg.setMmCfg(region, "key", it) },
        placeholder = "sk-...",
        secret = true,
    )
    Field(
        label = stringResource(R.string.se_mm_model),
        value = Cfg.mmCfg(region, "model"),
        onValueChange = { Cfg.setMmCfg(region, "model", it) },
        placeholder = modelHint,
    )
}

@Composable
private fun MmSearchBox() {
    val providers = Search.providers
    if (providers.isEmpty()) {
        androidx.compose.material3.Text(
            stringResource(R.string.se2_search_empty),
            fontSize = 13.sp,
            color = TextPrimary,
        )
        Spacer(Modifier.height(4.dp))
        androidx.compose.material3.Text(
            stringResource(R.string.se2_search_empty2),
            fontSize = 11.sp,
            color = TextSecondary,
        )
        return
    }
    val activeIds = Search.activeIds
    Text(
        stringResource(R.string.se2_search_multi),
        fontSize = 12.sp,
        color = TextSecondary,
    )
    Spacer(Modifier.height(4.dp))

    providers.forEach { p ->
        Row(
            Modifier.fillMaxWidth().padding(vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(p.label, fontSize = 13.sp, color = TextPrimary)
                Text(
                    if (p.fields.isEmpty()) stringResource(R.string.se2_search_needless, p.label)
                    else p.hint,
                    fontSize = 10.sp,
                    color = if (p.fields.isEmpty()) OkGreen else TextSecondary,
                    maxLines = 2,
                )
            }
            Spacer(Modifier.width(8.dp))
            SeSwitch(
                checked = p.id in activeIds,
                onCheckedChange = { on -> Search.setActive(p.id, on) },
            )
        }
    }
    val cur = Search.selected
    if (cur == null) {
        Spacer(Modifier.height(6.dp))
        Text(
            stringResource(R.string.se2_search_off),
            fontSize = 11.sp,
            color = TextSecondary,
        )
        return
    }
    Spacer(Modifier.height(8.dp))

    val actives = Search.actives
    if (actives.size > 1) {
        SelectField(
            label = stringResource(R.string.se2_search_default),
            value = cur.label,
            options = actives.map { it.id },
            optionLabel = { id -> Search.byId(id)?.label ?: id },
            isSelected = { it == cur.id },
            onSelect = { Cfg.searchDefault = it },
        )
        Spacer(Modifier.height(6.dp))
    }

    actives.forEach { p ->
        if (p.fields.isNotEmpty()) {
            p.fields.forEach { f ->
                Field(
                    label = "${p.label} ${f.label}",
                    value = Cfg.searchCfg(p.id, f.id),
                    onValueChange = { Cfg.setSearchCfg(p.id, f.id, it) },
                    placeholder = f.hint,
                    secret = f.id == "key",
                )
            }
        }
        val miss = Search.missing(p)
        androidx.compose.material3.Text(
            if (miss == null) stringResource(R.string.se2_search_ok)
            else stringResource(R.string.se2_search_miss, miss.label),
            fontSize = 10.sp,
            color = if (miss == null) OkGreen else DangerRed,
        )
        Spacer(Modifier.height(4.dp))
    }
}
