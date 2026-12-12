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

package b.ai.ui.screen.settings.model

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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.R
import b.ai.agent.sub.AgentPreset
import b.ai.agent.sub.AgentPresets
import b.ai.agent.sub.ModelRef
import b.ai.agent.tool.Tools
import b.ai.ui.dialog.ScrimCard
import b.ai.ui.glass.glassScrollState
import b.ai.ui.widget.Field
import b.ai.ui.widget.GhostButton
import b.ai.ui.widget.PrimaryButton
import b.ai.ui.widget.SeCard
import b.ai.ui.widget.SeSwitch
import b.ai.ui.widget.SectionTitle
import b.ai.ui.widget.SelectField
import b.ai.ui.widget.SelectRow
import b.ai.ui.widget.tap
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.AccentBlueSoft
import b.ai.ui.theme.BorderGray
import b.ai.ui.theme.DangerRed
import b.ai.ui.theme.DangerRedSoft
import b.ai.ui.theme.SurfaceMuted
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary

/**
 * Sub-agent preset manager page: list every preset with its name, one line
 * description and tool count, then create / edit / duplicate / delete.
 */
internal fun LazyListScope.modelSubAgentSec() {
    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.se_pg_subagent), stringResource(R.string.se_pg_subagent_sub))
        SeCard {
            Text(
                stringResource(R.string.se_sa_intro),
                fontSize = 11.sp,
                color = TextSecondary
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
                    color = TextSecondary
                )
            }
        }
    } else {
        // One item per preset so the list stays lazy while the tool list is long
        AgentPresets.list.forEach { p ->
            item(key = "agent_" + p.id) {
                Spacer(Modifier.height(8.dp))
                AgentRow(p)
            }
        }
    }
} //子智能体预设页

/** One preset row: name, description, tool count, and the edit / copy / delete actions */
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
                        overflow = TextOverflow.Ellipsis
                    )
                    if (p.readOnly) {
                        Spacer(Modifier.padding(start = 6.dp))
                        Text(
                            stringResource(R.string.se_sa_readonly),
                            fontSize = 9.5.sp,
                            color = AccentBlue,
                            modifier = Modifier
                                .background(AccentBlueSoft, RoundedCornerShape(6.dp))
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                }
                Text(
                    p.desc.ifBlank { stringResource(R.string.se_sa_no_desc) },
                    fontSize = 11.sp,
                    color = TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    stringResource(R.string.se_sa_tools, p.tools.size),
                    fontSize = 10.sp,
                    color = TextSecondary
                )
            }
            Spacer(Modifier.padding(start = 8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    stringResource(R.string.se_sa_edit),
                    fontSize = 11.sp,
                    color = AccentBlue,
                    modifier = Modifier
                        .background(AccentBlueSoft, RoundedCornerShape(8.dp))
                        .tap { AgentDraft.open(p) }
                        .padding(horizontal = 9.dp, vertical = 4.dp)
                )
                Spacer(Modifier.height(6.dp))
                Row {
                    Text(
                        stringResource(R.string.se_sa_copy),
                        fontSize = 11.sp,
                        color = TextSecondary,
                        modifier = Modifier
                            .background(SurfaceMuted, RoundedCornerShape(8.dp))
                            .tap { AgentPresets.duplicate(p.id) }
                            .padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                    Spacer(Modifier.padding(start = 6.dp))
                    Text(
                        stringResource(R.string.se_sa_del),
                        fontSize = 11.sp,
                        color = DangerRed,
                        modifier = Modifier
                            .background(DangerRedSoft, RoundedCornerShape(8.dp))
                            .tap { AgentPresets.remove(p.id) }
                            .padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
} //一行预设

/**
 * Draft holder for the preset editor. Every field the sheet edits lives here
 * instead of in the composable, because opening the model picker swaps the whole
 * subtree and any local remember state would be thrown away on the way back.
 */
object AgentDraft {
    /** True while the editor sheet is mounted at the settings root overlay */
    var opened by mutableStateOf(false)

    /** True while the model picker is covering the editor */
    var picking by mutableStateOf(false)

    /** Preset being edited, null when creating a new one */
    private var editing by mutableStateOf<AgentPreset?>(null)

    var name by mutableStateOf("")
    var desc by mutableStateOf("")
    var extra by mutableStateOf("")
    var readOnly by mutableStateOf(false)
    var picked by mutableStateOf<Set<String>>(emptySet())
    var modelRef by mutableStateOf(ModelRef.FOLLOW)
    var rounds by mutableStateOf(0)
    var temp by mutableStateOf(-1f)
    var effort by mutableStateOf("")
    var timeout by mutableStateOf(0)
    var weight by mutableStateOf("")

    fun open(p: AgentPreset?) {
        editing = p
        // Seed every field from the preset, or from the "follow the session" defaults
        name = p?.name.orEmpty()
        desc = p?.desc.orEmpty()
        extra = p?.promptExtra.orEmpty()
        readOnly = p?.readOnly ?: false
        picked = p?.tools?.toSet() ?: emptySet()
        modelRef = p?.modelRef ?: ModelRef.FOLLOW
        rounds = p?.rounds ?: 0
        temp = p?.temperature ?: -1f
        effort = p?.thinkEffort.orEmpty()
        timeout = p?.timeoutSec ?: 0
        weight = p?.weight.orEmpty()
        picking = false
        opened = true
    } // open for edit, or for a new preset when p is null

    fun close() {
        opened = false
        picking = false
        editing = null
    } // dismiss

    val current: AgentPreset? get() = editing
}

/** Section header used inside the editor sheet: the page level title carries 18dp of top spacing, too much for a 430dp card */
@Composable
private fun SectionTitleForSheet(title: String, sub: String?) {
    Column(Modifier.padding(top = 4.dp, bottom = 6.dp)) {
        Text(title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
        if (sub != null) Text(sub, fontSize = 10.5.sp, color = TextSecondary)
    }
} //sheet 内小节标题

/** Model pin label: resolved endpoint name, or the bare model name when the profile has been deleted */
@Composable
private fun modelLabel(ref: String): String {
    if (ref.isBlank()) return stringResource(R.string.se_sa_model_follow)
    ModelRef.resolve(ref)?.label?.let { if (it.isNotBlank()) return it }
    // A dangling reference still knows which model it wanted, so show that instead of an empty pill
    val m = ModelRef.model(ref)
    return if (m.isBlank()) stringResource(R.string.se_sa_model_follow) else m
} //模型胶囊文案

/** Round budget label: zero means inherit the global default */
@Composable
private fun roundsLabel(n: Int): String =
    if (n <= 0) stringResource(R.string.se_sa_follow) else stringResource(R.string.se_sa_rounds_n, n)

/** Temperature label: negative means inherit, otherwise trim a trailing .0 for a tighter pill */
@Composable
private fun tempLabel(f: Float): String {
    if (f < 0f) return stringResource(R.string.se_sa_follow)
    val t = if (f == f.toInt().toFloat()) f.toInt().toString() else f.toString()
    return t
} //温度胶囊文案

/** Thinking effort label: blank inherits, "none" is the explicit fast path */
@Composable
private fun effortLabel(s: String): String = when (s) {
    "" -> stringResource(R.string.se_sa_follow)
    "none" -> stringResource(R.string.se_sa_think_off)
    "low" -> stringResource(R.string.ip_lv_low)
    "medium" -> stringResource(R.string.ip_lv_mid)
    else -> stringResource(R.string.ip_lv_high)
} //思考档位胶囊文案

/** Tool timeout label: zero means follow the global setting or the model supplied value */
@Composable
private fun timeoutLabel(n: Int): String =
    if (n <= 0) stringResource(R.string.se_sa_follow) else stringResource(R.string.se_sa_timeout_n, n)

/** Queue weight label: blank keeps the priority declared by the task itself */
@Composable
private fun weightLabel(s: String): String = when (s) {
    "high" -> stringResource(R.string.se_sa_weight_high)
    "low" -> stringResource(R.string.se_sa_weight_low)
    else -> stringResource(R.string.se_sa_follow)
} //并发权重胶囊文案

/** Editor sheet: name, one line description, tool whitelist, read-only lock, extra prompt */
@Composable
fun AgentPresetSheet(onClose: () -> Unit) {
    val editing = AgentDraft.current
    // Only the validation message is local: every editable field lives in AgentDraft so
    // that swapping this composable out for the model picker cannot drop the draft
    var err by remember { mutableStateOf("") }
    // The picker takes over the whole overlay: nesting another HostInOverlay here would
    // overwrite the root slot and drop the editor (and its unsaved draft) on close
    if (AgentDraft.picking) {
        ModelPickSheet(
            current = AgentDraft.modelRef,
            onPick = { AgentDraft.modelRef = it; AgentDraft.picking = false },
            onClose = { AgentDraft.picking = false }
        )
        return
    }

    ScrimCard(onDismiss = onClose) {
        Text(
            stringResource(if (editing == null) R.string.se_sa_new else R.string.se_sa_edit_title),
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary
        )
        Spacer(Modifier.height(6.dp))
        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(max = 500.dp)
                .verticalScroll(glassScrollState())
        ) {
            Field(
                label = stringResource(R.string.se_sa_name),
                value = AgentDraft.name,
                onValueChange = { AgentDraft.name = it },
                placeholder = stringResource(R.string.se_sa_name_ph)
            )
            Field(
                label = stringResource(R.string.se_sa_desc),
                value = AgentDraft.desc,
                onValueChange = { AgentDraft.desc = it },
                placeholder = stringResource(R.string.se_sa_desc_ph)
            )
            Spacer(Modifier.height(12.dp))
            // Model pin: the whole point of this section, so it sits above the toolbar list
            SelectRow(
                label = stringResource(R.string.se_sa_model_t),
                value = modelLabel(AgentDraft.modelRef),
                desc = stringResource(R.string.se_sa_model_d),
                onClick = { AgentDraft.picking = true }
            )
            Spacer(Modifier.height(10.dp))
            SectionTitleForSheet(stringResource(R.string.se_sa_more_t), stringResource(R.string.se_sa_more_d))
            // Round budget: 0 keeps the global default, so the row shows "follow"
            SelectField(
                stringResource(R.string.se_sa_rounds_t),
                roundsLabel(AgentDraft.rounds),
                listOf(0, 3, 6, 9, 12),
                desc = stringResource(R.string.se_sa_rounds_d),
                optionLabel = { roundsLabel(it) },
                isSelected = { it == AgentDraft.rounds },
                onSelect = { AgentDraft.rounds = it }
            )
            // Temperature: coarse steps keep the picker short and cover the real use cases
            SelectField(
                stringResource(R.string.se_sa_temp_t),
                tempLabel(AgentDraft.temp),
                listOf(-1f, 0f, 0.3f, 0.7f, 1f),
                desc = stringResource(R.string.se_sa_temp_d),
                optionLabel = { tempLabel(it) },
                isSelected = { kotlin.math.abs(it - AgentDraft.temp) < 0.001f },
                onSelect = { AgentDraft.temp = it }
            )
            // Thinking AgentDraft.effort: blank follows the session, "off" is the fast path
            val efforts = listOf("", "none", "low", "medium", "high")
            SelectField(
                stringResource(R.string.se_sa_think_t),
                effortLabel(AgentDraft.effort),
                efforts,
                desc = stringResource(R.string.se_sa_think_d),
                optionLabel = { effortLabel(it) },
                isSelected = { it == AgentDraft.effort },
                onSelect = { AgentDraft.effort = it }
            )
            // Tool AgentDraft.timeout: 0 follows the global setting or the value the model supplies
            SelectField(
                stringResource(R.string.se_sa_timeout_t),
                timeoutLabel(AgentDraft.timeout),
                listOf(0, 60, 120, 180, 300, 600),
                desc = stringResource(R.string.se_sa_timeout_d),
                optionLabel = { timeoutLabel(it) },
                isSelected = { it == AgentDraft.timeout },
                onSelect = { AgentDraft.timeout = it }
            )
            // Queue AgentDraft.weight: blank keeps the priority the task declared
            val weights = listOf("", "high", "low")
            SelectField(
                stringResource(R.string.se_sa_weight_t),
                weightLabel(AgentDraft.weight),
                weights,
                desc = stringResource(R.string.se_sa_weight_d),
                optionLabel = { weightLabel(it) },
                isSelected = { it == AgentDraft.weight },
                onSelect = { AgentDraft.weight = it }
            )
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.se_sa_readonly_t), fontSize = 13.sp, color = TextPrimary)
                    Text(
                        stringResource(R.string.se_sa_readonly_d),
                        fontSize = 10.5.sp,
                        color = TextSecondary
                    )
                }
                SeSwitch(AgentDraft.readOnly, { AgentDraft.readOnly = it })
            }
            Spacer(Modifier.height(12.dp))
            Text(
                stringResource(R.string.se_sa_tools_t),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = TextPrimary
            )
            Text(
                stringResource(R.string.se_sa_tools_d),
                fontSize = 10.5.sp,
                color = TextSecondary
            )
            Spacer(Modifier.height(6.dp))
            // Tool checklist: grouped by nothing, just the full catalog in one scrollable list
            AgentPresets.catalogTools.forEach { tool ->
                val on = tool in AgentDraft.picked
                // Read-only presets cannot pick side-effect tools at all
                val blocked = AgentDraft.readOnly && tool in AgentPresets.WRITE_TOOLS
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 34.dp)
                        .padding(vertical = 1.dp)
                        .then(
                            if (on) Modifier
                                .background(AccentBlueSoft, RoundedCornerShape(8.dp))
                                .border(0.8.dp, AccentBlue, RoundedCornerShape(8.dp))
                            else Modifier
                                .background(SurfaceMuted, RoundedCornerShape(8.dp))
                                .border(0.8.dp, BorderGray, RoundedCornerShape(8.dp))
                        )
                        .tap {
                            if (blocked) return@tap
                            AgentDraft.picked = if (on) AgentDraft.picked - tool else AgentDraft.picked + tool
                        }
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        Tools.label(tool),
                        fontSize = 12.sp,
                        color = if (blocked) TextSecondary else TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        tool,
                        fontSize = 10.sp,
                        color = TextSecondary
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
                minLines = 3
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
                    enabled = AgentDraft.name.isNotBlank() && AgentDraft.picked.isNotEmpty()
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
                            AgentDraft.name, AgentDraft.desc, tools, AgentDraft.extra, AgentDraft.readOnly,
                            AgentDraft.modelRef, AgentDraft.rounds, AgentDraft.temp, AgentDraft.effort, AgentDraft.timeout, AgentDraft.weight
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
                                rounds = AgentDraft.rounds,
                                temperature = AgentDraft.temp,
                                thinkEffort = AgentDraft.effort,
                                timeoutSec = AgentDraft.timeout,
                                weight = AgentDraft.weight
                            )
                        )
                    }
                    onClose()
                }
            }
        }
    }
} //编辑面板