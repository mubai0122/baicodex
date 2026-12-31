/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-09 18:30:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.screen.settings.model.card.sec

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.R
import b.ai.core.cfg.app.Cfg
import b.ai.agent.sub.AgentPreset
import b.ai.agent.sub.AgentPresets
import b.ai.agent.sub.ModelRef
import b.ai.agent.tool.Tools
import b.ai.ui.dialog.ScrimCard
import b.ai.ui.glass.fx.glassScrollState
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.AccentBlueSoft
import b.ai.ui.theme.BorderGray
import b.ai.ui.theme.DangerRed
import b.ai.ui.theme.DangerRedSoft
import b.ai.ui.theme.SurfaceMuted
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.widget.base.Field
import b.ai.ui.widget.base.GhostButton
import b.ai.ui.widget.base.PrimaryButton
import b.ai.ui.widget.base.set.SeCard
import b.ai.ui.widget.base.set.SeSwitch
import b.ai.ui.widget.base.SectionTitle
import b.ai.ui.widget.base.set.seSecIconOn
import b.ai.ui.widget.base.SelectField
import b.ai.ui.widget.base.SelectRow
import b.ai.ui.widget.base.tap
import b.ai.ui.screen.settings.model.setup.pick.ModelPickSheet

internal fun LazyListScope.modelSubAgentSec() {
    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(
            stringResource(R.string.se_pg_subagent),
            stringResource(R.string.se_pg_subagent_sub),
            icon = seSecIconOn(Cfg.seNewPrefix, R.string.se_pg_subagent),
        )
        SeCard {
            Text(
                stringResource(R.string.se_sa_intro),
                fontSize = 11.sp,
                color = TextSecondary,
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GhostButton(stringResource(R.string.se_sa_new), Modifier.height(36.dp)) {
                    AgentDraft.open(null)
                }
                GhostButton(stringResource(R.string.se_sa_reset), Modifier.height(36.dp)) {
                    AgentPresets.resetBuiltin()
                }
            }
        }
    }
    if (AgentPresets.list.isEmpty()) {
        item {
            Spacer(Modifier.height(10.dp))
            SeCard {
                Text(
                    stringResource(R.string.se_sa_empty),
                    fontSize = 12.sp,
                    color = TextSecondary,
                )
            }
        }
    } else {

        AgentPresets.list.forEach { p ->
            item(key = "agent_" + p.id) {
                Spacer(Modifier.height(8.dp))
                AgentRow(p)
            }
        }
    }
}

@Composable
private fun AgentRow(p: AgentPreset) {
    SeCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        p.name,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (p.readOnly) {
                        Spacer(Modifier.padding(start = 6.dp))
                        Text(
                            stringResource(R.string.se_sa_readonly),
                            fontSize = 9.5.sp,
                            color = AccentBlue,
                            modifier =
                                Modifier.background(AccentBlueSoft, RoundedCornerShape(6.dp))
                                    .padding(horizontal = 5.dp, vertical = 1.dp),
                        )
                    }
                }
                Text(
                    p.desc.ifBlank { stringResource(R.string.se_sa_no_desc) },
                    fontSize = 11.sp,
                    color = TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    stringResource(R.string.se_sa_tools, p.tools.size),
                    fontSize = 10.sp,
                    color = TextSecondary,
                )
            }
            Spacer(Modifier.padding(start = 8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    stringResource(R.string.se_sa_edit),
                    fontSize = 11.sp,
                    color = AccentBlue,
                    modifier =
                        Modifier.background(AccentBlueSoft, RoundedCornerShape(8.dp))
                            .tap { AgentDraft.open(p) }
                            .padding(horizontal = 9.dp, vertical = 4.dp),
                )
                Spacer(Modifier.height(6.dp))
                Row {
                    Text(
                        stringResource(R.string.se_sa_copy),
                        fontSize = 11.sp,
                        color = TextSecondary,
                        modifier =
                            Modifier.background(SurfaceMuted, RoundedCornerShape(8.dp))
                                .tap { AgentPresets.duplicate(p.id) }
                                .padding(horizontal = 9.dp, vertical = 4.dp),
                    )
                    Spacer(Modifier.padding(start = 6.dp))
                    Text(
                        stringResource(R.string.se_sa_del),
                        fontSize = 11.sp,
                        color = DangerRed,
                        modifier =
                            Modifier.background(DangerRedSoft, RoundedCornerShape(8.dp))
                                .tap { AgentPresets.remove(p.id) }
                                .padding(horizontal = 9.dp, vertical = 4.dp),
                    )
                }
            }
        }
    }
}

object AgentDraft {

    var opened by mutableStateOf(false)

    var picking by mutableStateOf(false)

    private var editing by mutableStateOf<AgentPreset?>(null)

    var name by mutableStateOf("")
    var desc by mutableStateOf("")
    var extra by mutableStateOf("")
    var readOnly by mutableStateOf(false)
    var picked by mutableStateOf<Set<String>>(emptySet())
    var modelRef by mutableStateOf(ModelRef.FOLLOW)
    var temp by mutableStateOf(-1f)
    var effort by mutableStateOf("")
    var timeout by mutableStateOf(0)
    var weight by mutableStateOf("")

    fun open(p: AgentPreset?) {
        editing = p

        name = p?.name.orEmpty()
        desc = p?.desc.orEmpty()
        extra = p?.promptExtra.orEmpty()
        readOnly = p?.readOnly ?: false
        picked = p?.tools?.toSet() ?: emptySet()
        modelRef = p?.modelRef ?: ModelRef.FOLLOW
        temp = p?.temperature ?: -1f
        effort = p?.thinkEffort.orEmpty()
        timeout = p?.timeoutSec ?: 0
        weight = p?.weight.orEmpty()
        picking = false
        opened = true
    }

    fun close() {
        opened = false
        picking = false
        editing = null
    }

    val current: AgentPreset?
        get() = editing
}

@Composable
private fun SectionTitleForSheet(title: String, sub: String?) {
    Column(Modifier.padding(top = 4.dp, bottom = 6.dp)) {
        Text(title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
        if (sub != null) Text(sub, fontSize = 10.5.sp, color = TextSecondary)
    }
}

@Composable
private fun modelLabel(ref: String): String {
    if (ref.isBlank()) return stringResource(R.string.se_sa_model_follow)
    ModelRef.resolve(ref)?.label?.let { if (it.isNotBlank()) return it }

    val m = ModelRef.model(ref)
    return if (m.isBlank()) stringResource(R.string.se_sa_model_follow) else m
}

@Composable
private fun tempLabel(f: Float): String {
    if (f < 0f) return stringResource(R.string.se_sa_follow)
    val t = if (f == f.toInt().toFloat()) f.toInt().toString() else f.toString()
    return t
}

@Composable
private fun effortLabel(s: String): String =
    when (s) {
        "" -> stringResource(R.string.se_sa_follow)
        "none" -> stringResource(R.string.se_sa_think_off)
        "low" -> stringResource(R.string.ip_lv_low)
        "medium" -> stringResource(R.string.ip_lv_mid)
        else -> stringResource(R.string.ip_lv_high)
    }

@Composable
private fun timeoutLabel(n: Int): String =
    if (n <= 0) stringResource(R.string.se_sa_follow)
    else stringResource(R.string.se_sa_timeout_n, n)

@Composable
private fun weightLabel(s: String): String =
    when (s) {
        "high" -> stringResource(R.string.se_sa_weight_high)
        "low" -> stringResource(R.string.se_sa_weight_low)
        else -> stringResource(R.string.se_sa_follow)
    }

@Composable
fun AgentPresetSheet(onClose: () -> Unit) {
    val editing = AgentDraft.current

    var err by remember { mutableStateOf("") }

    if (AgentDraft.picking) {
        ModelPickSheet(
            current = AgentDraft.modelRef,
            onPick = {
                AgentDraft.modelRef = it
                AgentDraft.picking = false
            },
            onClose = { AgentDraft.picking = false },
        )
        return
    }

    ScrimCard(onDismiss = onClose) {
        Text(
            stringResource(if (editing == null) R.string.se_sa_new else R.string.se_sa_edit_title),
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary,
        )
        Spacer(Modifier.height(6.dp))
        Column(
            Modifier.fillMaxWidth().heightIn(max = 500.dp).verticalScroll(glassScrollState()),
        ) {
            Field(
                label = stringResource(R.string.se_sa_name),
                value = AgentDraft.name,
                onValueChange = { AgentDraft.name = it },
                placeholder = stringResource(R.string.se_sa_name_ph),
            )
            Field(
                label = stringResource(R.string.se_sa_desc),
                value = AgentDraft.desc,
                onValueChange = { AgentDraft.desc = it },
                placeholder = stringResource(R.string.se_sa_desc_ph),
            )
            Spacer(Modifier.height(12.dp))

            SelectRow(
                label = stringResource(R.string.se_sa_model_t),
                value = modelLabel(AgentDraft.modelRef),
                desc = stringResource(R.string.se_sa_model_d),
                onClick = { AgentDraft.picking = true },
            )
            Spacer(Modifier.height(10.dp))
            SectionTitleForSheet(
                stringResource(R.string.se_sa_more_t),
                stringResource(R.string.se_sa_more_d),
            )

            SelectField(
                stringResource(R.string.se_sa_temp_t),
                tempLabel(AgentDraft.temp),
                listOf(-1f, 0f, 0.3f, 0.7f, 1f),
                desc = stringResource(R.string.se_sa_temp_d),
                optionLabel = { tempLabel(it) },
                isSelected = { kotlin.math.abs(it - AgentDraft.temp) < 0.001f },
                onSelect = { AgentDraft.temp = it },
            )

            val efforts = listOf("", "none", "low", "medium", "high")
            SelectField(
                stringResource(R.string.se_sa_think_t),
                effortLabel(AgentDraft.effort),
                efforts,
                desc = stringResource(R.string.se_sa_think_d),
                optionLabel = { effortLabel(it) },
                isSelected = { it == AgentDraft.effort },
                onSelect = { AgentDraft.effort = it },
            )

            SelectField(
                stringResource(R.string.se_sa_timeout_t),
                timeoutLabel(AgentDraft.timeout),
                listOf(0, 60, 120, 180, 300, 600),
                desc = stringResource(R.string.se_sa_timeout_d),
                optionLabel = { timeoutLabel(it) },
                isSelected = { it == AgentDraft.timeout },
                onSelect = { AgentDraft.timeout = it },
            )

            val weights = listOf("", "high", "low")
            SelectField(
                stringResource(R.string.se_sa_weight_t),
                weightLabel(AgentDraft.weight),
                weights,
                desc = stringResource(R.string.se_sa_weight_d),
                optionLabel = { weightLabel(it) },
                isSelected = { it == AgentDraft.weight },
                onSelect = { AgentDraft.weight = it },
            )
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.se_sa_readonly_t),
                        fontSize = 13.sp,
                        color = TextPrimary,
                    )
                    Text(
                        stringResource(R.string.se_sa_readonly_d),
                        fontSize = 10.5.sp,
                        color = TextSecondary,
                    )
                }
                SeSwitch(AgentDraft.readOnly, { AgentDraft.readOnly = it })
            }
            Spacer(Modifier.height(12.dp))
            Text(
                stringResource(R.string.se_sa_tools_t),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = TextPrimary,
            )
            Text(
                stringResource(R.string.se_sa_tools_d),
                fontSize = 10.5.sp,
                color = TextSecondary,
            )
            Spacer(Modifier.height(6.dp))

            AgentPresets.catalogTools.forEach { tool ->
                val on = tool in AgentDraft.picked

                val blocked = AgentDraft.readOnly && tool in AgentPresets.WRITE_TOOLS
                Row(
                    Modifier.fillMaxWidth()
                        .heightIn(min = 34.dp)
                        .padding(vertical = 1.dp)
                        .then(
                            if (on)
                                Modifier.background(AccentBlueSoft, RoundedCornerShape(8.dp))
                                    .border(0.8.dp, AccentBlue, RoundedCornerShape(8.dp))
                            else
                                Modifier.background(SurfaceMuted, RoundedCornerShape(8.dp))
                                    .border(0.8.dp, BorderGray, RoundedCornerShape(8.dp)),
                        )
                        .tap {
                            if (blocked) return@tap
                            AgentDraft.picked =
                                if (on) AgentDraft.picked - tool else AgentDraft.picked + tool
                        }
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        Tools.label(tool),
                        fontSize = 12.sp,
                        color = if (blocked) TextSecondary else TextPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        tool,
                        fontSize = 10.sp,
                        color = TextSecondary,
                    )
                    if (on) {
                        Spacer(Modifier.padding(start = 6.dp))
                        Text("✓", fontSize = 12.sp, color = AccentBlue)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Field(
                label = stringResource(R.string.se_sa_prompt),
                value = AgentDraft.extra,
                onValueChange = { AgentDraft.extra = it },
                placeholder = stringResource(R.string.se_sa_prompt_ph),
                singleLine = false,
                minLines = 3,
            )
            if (err.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(err, fontSize = 11.sp, color = DangerRed)
            }
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                GhostButton(stringResource(R.string.se_sa_cancel)) { onClose() }
                Spacer(Modifier.padding(start = 10.dp))
                PrimaryButton(
                    stringResource(R.string.se_sa_save),
                    enabled = AgentDraft.name.isNotBlank() && AgentDraft.picked.isNotEmpty(),
                ) {
                    if (AgentDraft.name.isBlank()) {
                        err = b.ai.App.self.getString(R.string.mdl_sa_need_name)
                        return@PrimaryButton
                    }
                    if (AgentDraft.picked.isEmpty()) {
                        err = b.ai.App.self.getString(R.string.mdl_sa_need_tool)
                        return@PrimaryButton
                    }
                    val tools = AgentDraft.picked.toList()
                    if (editing == null) {
                        AgentPresets.add(
                            AgentDraft.name,
                            AgentDraft.desc,
                            tools,
                            AgentDraft.extra,
                            AgentDraft.readOnly,
                            AgentDraft.modelRef,
                            AgentDraft.temp,
                            AgentDraft.effort,
                            AgentDraft.timeout,
                            AgentDraft.weight,
                        )
                    } else {
                        AgentPresets.update(
                            editing.copy(
                                name = AgentDraft.name,
                                desc = AgentDraft.desc,
                                tools = tools,
                                promptExtra = AgentDraft.extra,
                                readOnly = AgentDraft.readOnly,
                                modelRef = AgentDraft.modelRef,
                                temperature = AgentDraft.temp,
                                thinkEffort = AgentDraft.effort,
                                timeoutSec = AgentDraft.timeout,
                                weight = AgentDraft.weight,
                            ),
                        )
                    }
                    onClose()
                }
            }
        }
    }
}
