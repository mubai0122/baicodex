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

package b.ai.ui.screen.settings.model.card.sec

import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.App
import b.ai.R
import b.ai.agent.memory.MemOrganizer
import b.ai.agent.memory.Memory
import b.ai.agent.sub.AgentPresets
import b.ai.core.cfg.app.Cfg
import b.ai.core.data.profile.Profiles
import b.ai.core.model.voice.asr.AsrPresets
import b.ai.core.model.voice.Audio
import b.ai.core.model.voice.asr.Speak
import b.ai.net.api.llm.text
import b.ai.ui.glass.fx.liquidBg
import b.ai.ui.screen.settings.about.*
import b.ai.ui.screen.settings.about.cfg.*
import b.ai.ui.screen.settings.about.upd.*
import b.ai.ui.screen.settings.agent.*
import b.ai.ui.screen.settings.agent.dev.*
import b.ai.ui.screen.settings.agent.dsh.*
import b.ai.ui.screen.settings.agent.sec.*
import b.ai.ui.screen.settings.chat.*
import b.ai.ui.screen.settings.core.*
import b.ai.ui.screen.settings.core.se.*
import b.ai.ui.screen.settings.core.ui.*
import b.ai.ui.screen.settings.ia.*
import b.ai.ui.screen.settings.ia.hub.*
import b.ai.ui.screen.settings.ia.term.*
import b.ai.ui.screen.settings.kit.*
import b.ai.ui.screen.settings.kit.sec.*
import b.ai.ui.screen.settings.perm.*
import b.ai.ui.screen.settings.perm.a11y.*
import b.ai.ui.screen.settings.ui.*
import b.ai.ui.screen.settings.ui.sec.*
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.AccentBlueSoft
import b.ai.ui.theme.BorderGray
import b.ai.ui.theme.DangerRed
import b.ai.ui.theme.OkGreen
import b.ai.ui.theme.SurfaceMuted
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.widget.base.Field
import b.ai.ui.widget.base.GhostButton
import b.ai.ui.widget.base.set.SeCard
import b.ai.ui.widget.base.SectionTitle
import b.ai.ui.widget.base.set.seSecIconOn
import b.ai.ui.widget.base.SelectField
import b.ai.ui.widget.base.tap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import b.ai.ui.screen.settings.model.setup.pick.profileCapsule

internal fun LazyListScope.modelOrchSec() {
    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.se_pg_orch), stringResource(R.string.se_pg_orch_sub), icon = seSecIconOn(Cfg.seNewPrefix, R.string.se_pg_orch))
        SeCard {
            SelectField(
                stringResource(R.string.se_orch_mode),
                modeLabel(Cfg.orchMode),
                listOf("full", "classic"),
                desc = stringResource(R.string.se_orch_mode_d),
                optionLabel = { modeLabel(it) },
                isSelected = { it == Cfg.orchMode },
                onSelect = { Cfg.orchMode = it },
            )
            Spacer(Modifier.height(12.dp))
            CapSwitch(
                stringResource(R.string.se_orch_plan_t),
                if (Cfg.planFirst) stringResource(R.string.se_orch_plan_on)
                else stringResource(R.string.se_orch_plan_off),
                Cfg.planFirst,
            ) {
                Cfg.planFirst = it
            }

            FollowBlock(Cfg.planFirst) {
                if (Cfg.orchFull) {
                    Spacer(Modifier.height(10.dp))
                    CapSwitch(
                        stringResource(R.string.se_orch_full_chain_t),
                        stringResource(R.string.se_orch_full_chain_d),
                        Cfg.orchFullChain,
                    ) {
                        Cfg.orchFullChain = it
                    }
                    Spacer(Modifier.height(8.dp))
                    CapSwitch(
                        stringResource(R.string.se_orch_full_dag_t),
                        stringResource(R.string.se_orch_full_dag_d),
                        Cfg.orchFullDag,
                    ) {
                        Cfg.orchFullDag = it
                    }
                } else {
                    Spacer(Modifier.height(10.dp))
                    SelectField(
                        stringResource(R.string.se_orch_shape),
                        formLabel(Cfg.orchForm),
                        listOf("chain", "dag", "off"),
                        desc = stringResource(R.string.se_orch_shape_d),
                        optionLabel = { formLabel(it) },
                        isSelected = { it == Cfg.orchForm },
                        onSelect = { Cfg.orchForm = it },
                    )
                }
                FollowBlock(Cfg.orchChainOn) {
                    Column(Modifier.fillMaxWidth().padding(start = 12.dp)) {
                        Text(
                            stringResource(R.string.se_orch_chain_d),
                            fontSize = 10.sp,
                            color = TextSecondary,
                        )
                        Spacer(Modifier.height(8.dp))
                        CapSwitch(
                            stringResource(R.string.se_orch_show_t),
                            stringResource(R.string.se_orch_show_d),
                            Cfg.chainShow,
                        ) {
                            Cfg.chainShow = it
                        }
                        Spacer(Modifier.height(8.dp))
                        CapSwitch(
                            stringResource(R.string.se_orch_retry_t),
                            stringResource(R.string.se_orch_retry_d),
                            Cfg.chainRetry,
                        ) {
                            Cfg.chainRetry = it
                        }
                        Spacer(Modifier.height(10.dp))
                        MaxStepField(
                            label = stringResource(R.string.se_orch_steps),
                            value = Cfg.chainMaxSteps,
                        ) {
                            Cfg.chainMaxSteps = it
                        }
                        Text(
                            stringResource(R.string.se_orch_steps_d),
                            fontSize = 10.sp,
                            color = TextSecondary,
                        )
                        Spacer(Modifier.height(10.dp))
                        Field(
                            label = stringResource(R.string.se_orch_extra),
                            value = Cfg.chainExtra,
                            onValueChange = { Cfg.chainExtra = it },
                            placeholder = stringResource(R.string.se_orch_extra_ph),
                            singleLine = false,
                            minLines = 3,
                        )
                    }
                }
                FollowBlock(Cfg.orchDagOn) {
                    Column(Modifier.fillMaxWidth().padding(start = 12.dp)) {
                        Text(
                            stringResource(R.string.se_orch_dag_d),
                            fontSize = 10.sp,
                            color = TextSecondary,
                        )
                        Spacer(Modifier.height(8.dp))
                        CapSwitch(
                            stringResource(R.string.se_orch_parallel_t),
                            stringResource(R.string.se_orch_parallel_d),
                            Cfg.dagParallel,
                        ) {
                            Cfg.dagParallel = it
                        }
                        Spacer(Modifier.height(8.dp))
                        CapSwitch(
                            stringResource(R.string.se_orch_show_t),
                            stringResource(R.string.se_orch_show_d),
                            Cfg.dagShow,
                        ) {
                            Cfg.dagShow = it
                        }
                        Spacer(Modifier.height(8.dp))
                        CapSwitch(
                            stringResource(R.string.se_orch_retry_t),
                            stringResource(R.string.se_orch_retry_d),
                            Cfg.dagRetry,
                        ) {
                            Cfg.dagRetry = it
                        }
                        Spacer(Modifier.height(10.dp))
                        MaxStepField(
                            label = stringResource(R.string.se_orch_steps),
                            value = Cfg.dagMaxNodes,
                        ) {
                            Cfg.dagMaxNodes = it
                        }
                        Text(
                            stringResource(R.string.se_orch_steps_d),
                            fontSize = 10.sp,
                            color = TextSecondary,
                        )
                        Spacer(Modifier.height(10.dp))
                        Field(
                            label = stringResource(R.string.se_orch_extra),
                            value = Cfg.dagExtra,
                            onValueChange = { Cfg.dagExtra = it },
                            placeholder = stringResource(R.string.se_orch_extra_ph),
                            singleLine = false,
                            minLines = 3,
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                CapSwitch(
                    stringResource(R.string.se_orch_complex_t),
                    stringResource(R.string.se_orch_complex_d),
                    Cfg.planComplexOnly,
                ) {
                    Cfg.planComplexOnly = it
                }

                if (Cfg.orchFull) {
                    Spacer(Modifier.height(12.dp))
                    CapSwitch(
                        stringResource(R.string.se_orch_planmode_t),
                        stringResource(R.string.se_orch_planmode_d),
                        Cfg.orchPlanMode,
                    ) {
                        Cfg.orchPlanMode = it
                    }
                    Spacer(Modifier.height(8.dp))
                    CapSwitch(
                        stringResource(R.string.se_orch_dual_t),
                        stringResource(R.string.se_orch_dual_d),
                        Cfg.orchDualPlan,
                    ) {
                        Cfg.orchDualPlan = it
                    }
                    FollowBlock(Cfg.orchDualPlan) {
                        Spacer(Modifier.height(8.dp))
                        CapSwitch(
                            stringResource(R.string.se_orch_backup_t),
                            stringResource(R.string.se_orch_backup_d),
                            Cfg.orchBackupPlan,
                        ) {
                            Cfg.orchBackupPlan = it
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    CapSwitch(
                        stringResource(R.string.se_orch_priority_t),
                        stringResource(R.string.se_orch_priority_d),
                        Cfg.orchAutoPriority,
                    ) {
                        Cfg.orchAutoPriority = it
                    }
                }
                if (!Cfg.orchChainOn && !Cfg.orchDagOn) {
                    Spacer(Modifier.height(8.dp))
                    Text(stringResource(R.string.se_orch_none), fontSize = 10.sp, color = DangerRed)
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.se_orch_note), fontSize = 10.sp, color = TextSecondary)
        }
    }

    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(
            stringResource(R.string.se_pg_subagent),
            stringResource(R.string.se_pg_subagent_sub),
            icon = seSecIconOn(Cfg.seNewPrefix, R.string.se_pg_subagent),
        )
        SeCard {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.se_sa_count, AgentPresets.list.size),
                        fontSize = 13.sp,
                        color = TextPrimary,
                    )
                    Text(
                        AgentPresets.list
                            .take(3)
                            .joinToString("；") { it.name }
                            .ifBlank {
                                stringResource(R.string.se_sa_empty)
                            },
                        fontSize = 11.sp,
                        color = TextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                GhostButton(stringResource(R.string.se_sa_manage), Modifier.height(36.dp)) {
                    sePage("model_subagent")?.let { SeNav.push(it) }
                }
            }
        }
    }
}

@Composable
private fun modeLabel(mode: String): String =
    stringResource(
        when (mode) {
            "classic" -> R.string.se_orch_mode_classic
            else -> R.string.se_orch_mode_full
        },
    )

@Composable
private fun formLabel(form: String): String =
    stringResource(
        when (form) {
            "chain" -> R.string.se_orch_chain
            "dag" -> R.string.se_orch_dag
            else -> R.string.se_orch_off
        },
    )

@Composable
private fun MaxStepField(label: String, value: Int, onPick: (Int) -> Unit) {
    SelectField(
        label,
        if (value <= 0) stringResource(R.string.se_orch_steps_none)
        else stringResource(R.string.se_orch_steps_n, value),
        listOf(0, 3, 5, 8, 12),
        optionLabel = {
            if (it <= 0) stringResource(R.string.se_orch_steps_none)
            else stringResource(R.string.se_orch_steps_n, it)
        },
        isSelected = { value == it },
        onSelect = onPick,
    )
}

internal fun LazyListScope.modelVoiceSec() {
    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.se_v_in_t), stringResource(R.string.se_v_in_d), icon = seSecIconOn(Cfg.seNewPrefix, R.string.se_v_in_t))
        VoiceInCard()
    }
    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.se_v_out_t), stringResource(R.string.se_v_out_d), icon = seSecIconOn(Cfg.seNewPrefix, R.string.se_v_out_t))
        VoiceOutCard()
    }
}

internal fun LazyListScope.modelMemSec(onOpenMemory: () -> Unit) {
    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.tx_44e4d7a3), stringResource(R.string.tx_08b3859a), icon = seSecIconOn(Cfg.seNewPrefix, R.string.tx_44e4d7a3))
        SeCard {
            val ctxM = LocalContext.current
            val rows = Memory.rows

            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(10.dp).liquidBg(CircleShape, tint = AccentBlue, gate = 0.dp),
                )
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        if (rows.isEmpty()) stringResource(R.string.tx_74f960c9)
                        else stringResource(R.string.tx_6adeb861, rows.size),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary,
                    )
                    Text(
                        if (rows.isEmpty()) stringResource(R.string.tx_cedb8821)
                        else stringResource(R.string.tx_4dc6270e),
                        fontSize = 10.sp,
                        color = TextSecondary,
                    )
                }
            }
            if (rows.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Column(Modifier.padding(start = 4.dp)) {
                    rows.forEachIndexed { i, r ->
                        Row(Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
                            Canvas(Modifier.width(16.dp).height(38.dp)) {
                                val x = 5.dp.toPx()
                                val mid = size.height / 2f
                                drawLine(
                                    BorderGray,
                                    androidx.compose.ui.geometry.Offset(x, 0f),
                                    androidx.compose.ui.geometry.Offset(
                                        x,
                                        if (i == rows.lastIndex) mid else size.height,
                                    ),
                                    strokeWidth = 1.2.dp.toPx(),
                                )
                                drawLine(
                                    BorderGray,
                                    androidx.compose.ui.geometry.Offset(x, mid),
                                    androidx.compose.ui.geometry.Offset(size.width, mid),
                                    strokeWidth = 1.2.dp.toPx(),
                                )
                                drawCircle(
                                    AccentBlue,
                                    radius = 2.4.dp.toPx(),
                                    center = androidx.compose.ui.geometry.Offset(size.width, mid),
                                )
                            }
                            Row(
                                Modifier.weight(1f)
                                    .heightIn(min = 32.dp)
                                    .liquidBg(RoundedCornerShape(9.dp), tint = SurfaceMuted)
                                    .border(0.8.dp, BorderGray, RoundedCornerShape(9.dp))
                                    .padding(start = 9.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    r.text,
                                    fontSize = 11.sp,
                                    color = TextPrimary,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    "✕",
                                    fontSize = 11.sp,
                                    color = TextSecondary,
                                    modifier = Modifier.tap { Memory.delete(r.id) }.padding(4.dp),
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))

            val profiles = Profiles.list
            val cur = profiles.firstOrNull { it.id == Cfg.memProfileId }
            // Option text names the model, a config without a model reads the placeholder, never the vendor
            val noModelOpt = App.self.getString(R.string.ms_no_model)
            SelectField(
                stringResource(R.string.tx_582085bb),
                cur?.let { profileCapsule(it, noModelOpt) }
                    ?: App.self.getString(R.string.tx_929ea71b),
                listOf("") + profiles.map { it.id },
                optionLabel = { id ->
                    if (id.isBlank()) stringResource(R.string.tx_929ea71b)
                    else profiles.firstOrNull { it.id == id }?.let { profileCapsule(it, noModelOpt) }
                        ?: id
                },
                isSelected = { Cfg.memProfileId == it },
                onSelect = {
                    Cfg.memProfileId = it
                    MemOrganizer.clear()
                },
            )
            Spacer(Modifier.height(8.dp))
            val scope = rememberCoroutineScope()
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GhostButton(
                    if (MemOrganizer.busy) stringResource(R.string.tx_653d2130)
                    else stringResource(R.string.tx_607c0a3b),
                    modifier = Modifier.height(36.dp),
                ) {
                    if (!MemOrganizer.busy) scope.launch { MemOrganizer.run() }
                }
                if (MemOrganizer.suggestions.isNotEmpty()) {
                    GhostButton(
                        stringResource(R.string.tx_9f8beb63, MemOrganizer.suggestions.size),
                        modifier = Modifier.height(36.dp),
                    ) {
                        android.widget.Toast.makeText(
                                ctxM,
                                MemOrganizer.apply(),
                                android.widget.Toast.LENGTH_SHORT,
                            )
                            .show()
                    }
                    GhostButton(
                        stringResource(R.string.tx_5ac2011a),
                        modifier = Modifier.height(36.dp),
                    ) {
                        MemOrganizer.clear()
                    }
                }
            }
            if (MemOrganizer.error.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(MemOrganizer.error, fontSize = 10.sp, color = DangerRed)
            }

            if (MemOrganizer.suggestions.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.tx_865347b7), fontSize = 11.sp, color = AccentBlue)
                Spacer(Modifier.height(4.dp))
                Column(Modifier.padding(start = 4.dp)) {
                    MemOrganizer.suggestions.forEachIndexed { i, t ->
                        Row(Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
                            Canvas(Modifier.width(16.dp).height(30.dp)) {
                                val x = 5.dp.toPx()
                                val mid = size.height / 2f
                                drawLine(
                                    AccentBlueSoft,
                                    androidx.compose.ui.geometry.Offset(x, 0f),
                                    androidx.compose.ui.geometry.Offset(
                                        x,
                                        if (i == MemOrganizer.suggestions.lastIndex) mid
                                        else size.height,
                                    ),
                                    strokeWidth = 1.2.dp.toPx(),
                                )
                                drawLine(
                                    AccentBlueSoft,
                                    androidx.compose.ui.geometry.Offset(x, mid),
                                    androidx.compose.ui.geometry.Offset(size.width, mid),
                                    strokeWidth = 1.2.dp.toPx(),
                                )
                                drawCircle(
                                    AccentBlue,
                                    radius = 2.4.dp.toPx(),
                                    center = androidx.compose.ui.geometry.Offset(size.width, mid),
                                )
                            }
                            Text(
                                t,
                                fontSize = 11.sp,
                                color = TextPrimary,
                                modifier =
                                    Modifier.weight(1f)
                                        .liquidBg(RoundedCornerShape(9.dp), tint = AccentBlueSoft)
                                        .border(
                                            0.8.dp,
                                            AccentBlue.copy(alpha = 0.25f),
                                            RoundedCornerShape(9.dp),
                                        )
                                        .padding(horizontal = 9.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun VoiceInCard() {
    val sysLabel = stringResource(R.string.se_v_mode_sys)
    val apiLabel = stringResource(R.string.se_v_mode_api)
    val modeLabel: (String) -> String = { if (it == "api") apiLabel else sysLabel }
    val preset = AsrPresets.of(Cfg.asrVendor)
    val scope = rememberCoroutineScope()
    var models by
        remember(Cfg.asrVendor) {
            mutableStateOf(
                preset.models.ifEmpty { listOf(Cfg.asrModel) }.filter { it.isNotBlank() },
            )
        }
    var loading by remember { mutableStateOf(false) }
    var pickErr by remember { mutableStateOf("") }

    val engineNames =
        mapOf(
            "off" to stringResource(R.string.mdl_stt_off),
            "sys" to stringResource(R.string.mdl_stt_sys),
            "sherpa" to stringResource(R.string.mdl_stt_sherpa),
            "openai" to stringResource(R.string.mdl_stt_openai),
            "deepgram" to stringResource(R.string.mdl_stt_deepgram),
        )
    val engine = Audio.engine()

    val sherpaOk = remember { b.ai.core.model.voice.asr.SherpaAsr.runtimeOk() }
    val engineOpts = buildList {
        add("off")
        add("sys")
        if (sherpaOk) add("sherpa")

        if (!Cfg.asrOffline) {
            add("openai")
            add("deepgram")
        }
    }
    SeCard {
        SelectField(
            stringResource(R.string.tx_2604bcce),
            when {
                engine == "sherpa" && !sherpaOk -> stringResource(R.string.mdl_stt_sys_fallback)
                else -> engineNames[engine] ?: engine
            },
            engineOpts,
            desc =
                if (Cfg.asrOffline) stringResource(R.string.tx_fdbc9a5f)
                else stringResource(R.string.tx_3df99821),
            optionLabel = { engineNames[it] ?: it },
            isSelected = { engine == it },
            onSelect = {
                Cfg.asrEngine = it

                Cfg.asrMode = if (it == "sys" || it == "sherpa") "sys" else "api"
            },
        )

        if (engine != "off") {

            Column(Modifier.fillMaxWidth().padding(start = 12.dp)) {
                if (engine == "deepgram") {
                    Field(
                        label = "Deepgram API Key",
                        value = Cfg.asrDgKey,
                        onValueChange = { Cfg.asrDgKey = it },
                        placeholder = stringResource(R.string.tx_d822e614),
                        secret = true,
                    )
                    SelectField(
                        stringResource(R.string.tx_19497c0b),
                        Cfg.asrDgModel,
                        listOf("nova-3", "nova-2", "enhanced", "base"),
                        optionLabel = { it },
                        isSelected = { Cfg.asrDgModel == it },
                        onSelect = { Cfg.asrDgModel = it },
                    )
                    Field(
                        label = stringResource(R.string.tx_85624c8e),
                        value = Cfg.asrDgUrl,
                        onValueChange = { Cfg.asrDgUrl = it },
                        placeholder = "https://api.deepgram.com",
                    )
                    Text(
                        stringResource(R.string.tx_f490eaaa),
                        fontSize = 10.sp,
                        color = TextSecondary,
                    )
                }
                if (engine == "sherpa") {
                    Field(
                        label = stringResource(R.string.tx_e796d32d),
                        value = Cfg.asrSherpaDir,
                        onValueChange = { Cfg.asrSherpaDir = it },
                        placeholder = stringResource(R.string.tx_25b7fe70),
                    )

                    val dir = Cfg.asrSherpaDir
                    val bundled = remember { b.ai.core.model.voice.asr.SherpaAsr.bundledModelOk() }
                    val dirOk = dir.isBlank() || b.ai.core.model.voice.asr.SherpaAsr.modelOk(dir)
                    val abi = android.os.Build.SUPPORTED_ABIS.firstOrNull().orEmpty()
                    val (msg, tint) =
                        when {
                            !sherpaOk ->
                                App.self.getString(R.string.mdl_sherpa_no_abi, abi) to DangerRed
                            !dirOk -> stringResource(R.string.mdl_sherpa_dir_bad) to DangerRed
                            dir.isBlank() && bundled ->
                                stringResource(R.string.mdl_sherpa_builtin) to OkGreen
                            dir.isBlank() ->
                                stringResource(R.string.mdl_sherpa_no_model) to DangerRed
                            else ->
                                App.self.getString(R.string.mdl_sherpa_ext, dir) to TextSecondary
                        }
                    Text(msg, fontSize = 10.sp, color = tint)

                    var dlBusy by remember { mutableStateOf(false) }
                    var dlPct by remember { mutableStateOf(0) }
                    var dlNote by remember { mutableStateOf("") }
                    Spacer(Modifier.height(8.dp))
                    Field(
                        label = stringResource(R.string.mdl_dl_url),
                        value = Cfg.asrSherpaSrc,
                        onValueChange = { Cfg.asrSherpaSrc = it },
                        placeholder = b.ai.core.model.voice.ModelFetch.DEFAULT_SRC,
                    )

                    Spacer(Modifier.height(10.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        GhostButton(
                            if (dlBusy) App.self.getString(R.string.mdl_dl_pct, dlPct)
                            else App.self.getString(R.string.mdl_dl_start),
                            modifier = Modifier.height(36.dp),
                        ) {
                            if (dlBusy) return@GhostButton

                            val src =
                                Cfg.asrSherpaSrc.ifBlank {
                                    b.ai.core.model.voice.ModelFetch.DEFAULT_SRC
                                }
                            dlBusy = true
                            dlPct = 0
                            dlNote = App.self.getString(R.string.mdl_preparing)
                            scope.launch {
                                try {
                                    val dir =
                                        b.ai.core.model.voice.ModelFetch.fetch(src) { p ->
                                            dlPct = p.percent
                                            dlNote = p.note
                                        }

                                    Cfg.asrSherpaDir = dir.absolutePath
                                    dlPct = 100
                                    dlNote =
                                        App.self.getString(R.string.mdl_ready) + dir.absolutePath
                                } catch (e: Exception) {
                                    dlNote =
                                        App.self.getString(R.string.mdl_dl_fail) +
                                            (e.message ?: e.javaClass.simpleName)
                                } finally {
                                    dlBusy = false
                                }
                            }
                        }
                        GhostButton(
                            stringResource(R.string.mdl_use_downloaded),
                            modifier = Modifier.height(36.dp),
                        ) {
                            val list = b.ai.core.model.voice.ModelFetch.installed()
                            if (list.isEmpty()) {
                                dlNote = App.self.getString(R.string.mdl_none_downloaded)
                            } else {
                                val d = list.last()
                                Cfg.asrSherpaDir = d.absolutePath
                                dlNote = App.self.getString(R.string.mdl_switched) + d.name
                            }
                        }
                    }
                    if (dlNote.isNotBlank()) {
                        Text(
                            dlNote,
                            fontSize = 10.sp,
                            color =
                                if (dlNote.startsWith(App.self.getString(R.string.mdl_dl_fail)))
                                    DangerRed
                                else TextSecondary,
                        )
                    }
                }
                if (engine == "openai") {
                    SelectField(
                        stringResource(R.string.tx_79f09f89),
                        preset.label,
                        AsrPresets.all,
                        optionLabel = { it.label },
                        isSelected = { Cfg.asrVendor == it.id },
                        onSelect = { p ->
                            Cfg.asrVendor = p.id
                            Cfg.asrBase = ""
                            pickErr = ""
                            models = p.models
                            if (p.models.isNotEmpty()) Cfg.asrModel = p.models.first()
                        },
                    )
                    Field(
                        label = stringResource(R.string.se_v_base),
                        value = Cfg.asrBase,
                        onValueChange = { Cfg.asrBase = it },
                        placeholder =
                            preset.base.ifBlank {
                                Cfg.baseUrl.ifBlank { "https://api.openai.com/v1" }
                            },
                    )
                    Field(
                        label = stringResource(R.string.se_v_key),
                        value = Cfg.asrKey,
                        onValueChange = { Cfg.asrKey = it },
                        placeholder = stringResource(R.string.se_v_key_ph),
                        secret = true,
                    )
                    if (models.isNotEmpty()) {
                        SelectField(
                            stringResource(R.string.tx_8000f187),
                            Cfg.asrModel,
                            models,
                            optionLabel = { it },
                            isSelected = { Cfg.asrModel == it },
                            onSelect = { Cfg.asrModel = it },
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    GhostButton(
                        if (loading) stringResource(R.string.tx_629de16a)
                        else stringResource(R.string.tx_e70a40b7),
                        modifier = Modifier.height(38.dp),
                    ) {
                        if (loading) return@GhostButton
                        loading = true
                        pickErr = ""
                        scope.launch {
                            val r =
                                withContext(Dispatchers.IO) { runCatching { Audio.listModels() } }
                            loading = false
                            r.onSuccess { list ->
                                    if (list.isEmpty())
                                        pickErr = b.ai.App.self.getString(R.string.tx_9be9c76a)
                                    else {
                                        models = list
                                        Cfg.asrModel = list.first()
                                    }
                                }
                                .onFailure {
                                    pickErr =
                                        it.message
                                            ?: b.ai.App.self.getString(R.string.mdl_fetch_fail)
                                }
                        }
                    }
                    Field(
                        label = stringResource(R.string.tx_f1153d97),
                        value = Cfg.asrModel,
                        onValueChange = { Cfg.asrModel = it },
                        placeholder = "whisper-1",
                    )
                    if (pickErr.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(pickErr, fontSize = 10.sp, color = DangerRed)
                    }
                    SelectField(
                        stringResource(R.string.tx_95e4a689),
                        "${Cfg.asrRate} Hz",
                        AsrPresets.rates,
                        optionLabel = { "$it Hz" },
                        isSelected = { Cfg.asrRate == it },
                        onSelect = { Cfg.asrRate = it },
                    )
                    SelectField(
                        stringResource(R.string.tx_0c4316d9),
                        stringResource(R.string.tx_a6f0b1dc, Cfg.asrMaxSec),
                        AsrPresets.maxSecs,
                        optionLabel = { stringResource(R.string.tx_b0c9ab6f, it) },
                        isSelected = { Cfg.asrMaxSec == it },
                        onSelect = { Cfg.asrMaxSec = it },
                    )
                    if (preset.tip.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(preset.tip, fontSize = 10.sp, color = TextSecondary)
                    }
                }
                Field(
                    label = stringResource(R.string.se_v_lang),
                    value = Cfg.asrLang,
                    onValueChange = { Cfg.asrLang = it },
                    placeholder = "zh-CN",
                )
            }
            Spacer(Modifier.height(6.dp))
            CapSwitch(
                stringResource(R.string.tx_4a61c29a),
                if (Cfg.asrOffline) stringResource(R.string.tx_5e408cf7)
                else stringResource(R.string.tx_f643dfa4),
                Cfg.asrOffline,
            ) { on ->
                Cfg.asrOffline = on

                if (on && Audio.engine() != "sys" && Audio.engine() != "sherpa") {
                    Cfg.asrEngine = "sys"
                    Cfg.asrMode = "sys"
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(stringResource(R.string.se_v_tip), fontSize = 10.sp, color = TextSecondary)
        }
    }
}

@Composable
internal fun VoiceOutCard() {
    val ctx = LocalContext.current
    val sysLabel = stringResource(R.string.se_v_mode_sys)
    val apiLabel = stringResource(R.string.se_v_mode_api)
    val modeLabel: (String) -> String = { if (it == "api") apiLabel else sysLabel }
    SeCard {
        CapSwitch(
            stringResource(R.string.se_124),
            if (Cfg.speakReplies) stringResource(R.string.se_125)
            else stringResource(R.string.se_126),
            Cfg.speakReplies,
        ) { on ->
            Cfg.speakReplies = on
            if (on) Speak.say(ctx.getString(R.string.se_127), force = true) else Speak.stop()
        }
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.se_128), fontSize = 11.sp, color = TextSecondary)
        Spacer(Modifier.height(10.dp))
        SelectField(
            stringResource(R.string.se_v_mode),
            modeLabel(Cfg.ttsMode),
            listOf("sys", "api"),
            optionLabel = { modeLabel(it) },
            isSelected = { Cfg.ttsMode == it },
            onSelect = { Cfg.ttsMode = it },
        )
        if (Cfg.ttsMode == "api") {
            Field(
                label = stringResource(R.string.se_v_base),
                value = Cfg.ttsBase,
                onValueChange = { Cfg.ttsBase = it },
                placeholder = Cfg.baseUrl.ifBlank { "https://api.openai.com/v1" },
            )
            Field(
                label = stringResource(R.string.se_v_key),
                value = Cfg.ttsKey,
                onValueChange = { Cfg.ttsKey = it },
                placeholder = stringResource(R.string.se_v_key_ph),
                secret = true,
            )
            Field(
                label = stringResource(R.string.se_v_model),
                value = Cfg.ttsModel,
                onValueChange = { Cfg.ttsModel = it },
                placeholder = "tts-1",
            )
            Field(
                label = stringResource(R.string.se_v_voice),
                value = Cfg.ttsVoice,
                onValueChange = { Cfg.ttsVoice = it },
                placeholder = "alloy",
            )
            Spacer(Modifier.height(10.dp))
            GhostButton(stringResource(R.string.se_v_play), modifier = Modifier.height(38.dp)) {
                Speak.say(ctx.getString(R.string.se_127), force = true)
            }
            if (Audio.error.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(Audio.error, fontSize = 10.sp, color = DangerRed)
            }
        }
    }
}