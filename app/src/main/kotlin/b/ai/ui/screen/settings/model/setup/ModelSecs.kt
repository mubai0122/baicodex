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

package b.ai.ui.screen.settings.model.setup

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.List
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.App
import b.ai.R
import b.ai.core.cfg.app.Cfg
import b.ai.core.data.profile.Profiles
import b.ai.core.model.quota.Quota
import b.ai.net.api.llm.think.ThinkAuto
import b.ai.net.api.llm.think.ThinkRules
import b.ai.ui.dialog.HostInOverlay
import b.ai.ui.dialog.ScrimCard
import b.ai.ui.glass.fx.glassScrollState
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
import b.ai.ui.theme.DangerRedSoft
import b.ai.ui.theme.OnAccent
import b.ai.ui.theme.SurfaceMuted
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.widget.base.Field
import b.ai.ui.widget.base.GhostButton
import b.ai.ui.widget.base.IcChevron
import b.ai.ui.widget.base.IcTrash
import b.ai.ui.widget.base.set.SeCard
import b.ai.ui.widget.base.set.SeDivider
import b.ai.ui.widget.base.set.SeSwitch
import b.ai.ui.widget.base.set.SeSwitchDefaults
import b.ai.ui.widget.base.SectionTitle
import b.ai.ui.widget.base.set.seSecIconOn
import b.ai.ui.widget.base.SelectField
import b.ai.ui.widget.base.tap
import b.ai.ui.screen.settings.model.card.prov.QuotaBlock
import b.ai.ui.screen.settings.model.setup.pick.ConfigPickDialog
import b.ai.ui.screen.settings.model.setup.pick.ModelEditUi
import b.ai.ui.screen.settings.model.setup.pick.panelTitleRes
import b.ai.ui.screen.settings.model.setup.pick.profileCapsule
import b.ai.ui.screen.settings.model.setup.pick.providerNameOf

internal fun LazyListScope.modelCfgSec(onOpenMemory: () -> Unit) {
    item {
        SectionTitle(stringResource(R.string.se_007), stringResource(R.string.se_064), icon = seSecIconOn(Cfg.seNewPrefix, R.string.se_007))
        ProfileList()
    }
    // The editor mounts on demand so the page opens on the list alone
    if (ModelEditUi.open) {
        item {
            Spacer(Modifier.height(14.dp))
            SectionTitle(stringResource(panelTitleRes(ModelEditUi.fresh)), icon = seSecIconOn(Cfg.seNewPrefix, panelTitleRes(ModelEditUi.fresh)))
            SeCard { ModelSetupPanel(closable = true) }
        }
    }
    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.se_011), stringResource(R.string.se_065), icon = seSecIconOn(Cfg.seNewPrefix, R.string.se_011))
        SeCard {
            CapSwitch(
                stringResource(R.string.se_066),
                if (Cfg.modelVision) stringResource(R.string.se_067)
                else stringResource(R.string.se_068),
                Cfg.modelVision,
            ) {
                Cfg.modelVision = it
                Profiles.capture()
            }
            Spacer(Modifier.height(8.dp))
            CapSwitch(
                stringResource(R.string.se_069),
                if (Cfg.modelToolCall) stringResource(R.string.se_070)
                else stringResource(R.string.se_071),
                Cfg.modelToolCall,
            ) {
                Cfg.modelToolCall = it
                Profiles.capture()
            }
            Spacer(Modifier.height(8.dp))
            CapSwitch(
                stringResource(R.string.se_072),
                if (Cfg.modelReasoning) stringResource(R.string.se_073)
                else stringResource(R.string.se_074),
                Cfg.modelReasoning,
            ) {
                Cfg.modelReasoning = it
                Profiles.capture()
            }
            Spacer(Modifier.height(8.dp))

            val ctxN = LocalContext.current
            val nsOk = Profiles.supportsNativeSearch(Cfg.providerId)
            CapSwitch(
                stringResource(R.string.se_386),
                when {
                    !nsOk -> stringResource(R.string.se_389)
                    Cfg.modelNativeSearch -> stringResource(R.string.se_387)
                    else -> stringResource(R.string.se_388)
                },
                Cfg.modelNativeSearch && nsOk,
            ) { on ->
                if (nsOk) {

                    Cfg.modelNativeSearch = on

                    if (!on && Cfg.nativeSearchOn) Cfg.nativeSearchOn = false
                    Profiles.capture()
                }
            }

            if (Cfg.modelNativeSearch) {
                Spacer(Modifier.height(6.dp))
                Field(
                    label = stringResource(R.string.ns_custom_label),
                    value = Cfg.nativeSearchTool,
                    onValueChange = { Cfg.nativeSearchTool = it },
                    placeholder =
                        "{\"tool_choice\":\"auto\",\"type\":\"web_search\",\"force_search\":true}",
                    secret = false,
                    singleLine = false,
                    minLines = 2,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    stringResource(R.string.ns_custom_tip),
                    fontSize = 10.sp,
                    color = TextSecondary,
                )
            }
            Spacer(Modifier.height(8.dp))

            CapSwitch(
                stringResource(R.string.tx_c71ac55d),
                if (Cfg.modelCreative) stringResource(R.string.tx_5c1e0a71)
                else stringResource(R.string.tx_5c1e0a72),
                Cfg.modelCreative,
            ) {
                Cfg.modelCreative = it
                Profiles.capture()
            }
            // The sub items only unfold when the switch is on, so the card stays short
            if (Cfg.modelCreative) {
                Spacer(Modifier.height(8.dp))
                CreativeParamsBlock(showTitle = false)
            }
            Spacer(Modifier.height(8.dp))

            CapSwitch(
                stringResource(R.string.tx_69c6c8f3),
                if (Cfg.modelRepeat) stringResource(R.string.tx_5c1e0a73)
                else stringResource(R.string.tx_5c1e0a74),
                Cfg.modelRepeat,
            ) {
                Cfg.modelRepeat = it
                Profiles.capture()
            }
            if (Cfg.modelRepeat) {
                Spacer(Modifier.height(8.dp))
                RepeatParamsBlock(showTitle = false)
            }
            Spacer(Modifier.height(10.dp))

            var profLv by remember(Cfg.profileId) { mutableStateOf(profLevels()) }
            var profOpen by remember { mutableStateOf(false) }
            Column(Modifier.fillMaxWidth()) {
                Row(
                    Modifier.fillMaxWidth().tap { profOpen = !profOpen }.padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            stringResource(R.string.tx_c56fbda3),
                            fontSize = 13.5.sp,
                            color = TextPrimary,
                        )
                        Text(
                            if (profLv.isEmpty()) stringResource(R.string.tx_707c976d)
                            else stringResource(R.string.tx_8bdbcde3, profLv.size),
                            fontSize = 10.5.sp,
                            color = TextSecondary,
                        )
                    }
                    IcChevron(TextSecondary, down = !profOpen, side = 13.dp)
                }
                AnimatedVisibility(
                    visible = profOpen,
                    enter =
                        fadeIn(tween(180)) +
                            expandVertically(tween(220), expandFrom = Alignment.Top),
                    exit =
                        fadeOut(tween(80)) +
                            shrinkVertically(tween(160), shrinkTowards = Alignment.Top),
                ) {
                    Column {
                        LevelEditor(profLv, "reasoning_effort", "medium") { list ->
                            profLv = list

                            Cfg.profThinkLevels =
                                list.joinToString(",") { it.label.trim() }.trim(',', ' ')
                            val arr = org.json.JSONArray()
                            list.forEach { arr.put(it.toJson()) }
                            Cfg.profThinkLevelsJson = arr.toString()
                            Profiles.capture()
                        }
                        Text(
                            stringResource(R.string.tx_f0365c26),
                            fontSize = 10.sp,
                            color = TextSecondary,
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))

            CapSwitch(
                stringResource(R.string.se_rate_on_title),
                if (Cfg.profRateOn) stringResource(R.string.se_rate_on_desc_on)
                else stringResource(R.string.se_rate_on_desc_off),
                Cfg.profRateOn,
            ) {
                Cfg.profRateOn = it
                Profiles.capture()
            }
            if (Cfg.profRateOn) {
                Spacer(Modifier.height(6.dp))
                Field(
                    label = stringResource(R.string.se_rate_rpm_label),
                    value = if (Cfg.profRpm > 0) Cfg.profRpm.toString() else "",
                    onValueChange = { v ->
                        Cfg.profRpm = v.filter { it.isDigit() }.take(7).toIntOrNull() ?: 0
                        Profiles.capture()
                    },
                    placeholder = stringResource(R.string.se_rate_rpm_ph),
                    secret = false,
                    singleLine = true,
                )
                Spacer(Modifier.height(6.dp))
                Field(
                    label = stringResource(R.string.se_rate_tpm_label),
                    value = if (Cfg.profTpm > 0) Cfg.profTpm.toString() else "",
                    onValueChange = { v ->
                        Cfg.profTpm = v.filter { it.isDigit() }.take(9).toIntOrNull() ?: 0
                        Profiles.capture()
                    },
                    placeholder = stringResource(R.string.se_rate_tpm_ph),
                    secret = false,
                    singleLine = true,
                )
                Spacer(Modifier.height(4.dp))
                Text(stringResource(R.string.se_rate_tip), fontSize = 10.sp, color = TextSecondary)
            }
        }
    }
    // The subscription vendors publish live rate limit numbers, the card sits below the caps
    if (Quota.supports(Cfg.providerId)) {
        item {
            Spacer(Modifier.height(14.dp))
            SectionTitle(stringResource(R.string.qb_title), stringResource(R.string.qb_sub), icon = seSecIconOn(Cfg.seNewPrefix, R.string.qb_title))
            SeCard { QuotaBlock() }
        }
    }
}

// The parameter page edits one profile at a time, so the picker sits at the top of the card
@Composable
private fun ParamModelPicker() {
    var open by remember { mutableStateOf(false) }
    val cur = Profiles.selected
    // A config without a model reads as its vendor name, the placeholder only when there is none
    val label = profileCapsule(cur, App.self.getString(R.string.mdl_no_model))
    // Endpoint name follows the same rule as the config list capsule
    val prov =
        cur?.let {
            providerNameOf(it.baseUrl, it.providerId, b.ai.core.plugin.skill.Providers.builtin)
        }.orEmpty()
    Row(
        Modifier.fillMaxWidth()
            .liquidBg(RoundedCornerShape(12.dp), tint = SurfaceMuted, gate = 0.dp)
            .tap { open = true }
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, fontSize = 14.sp, color = TextPrimary, maxLines = 1)
            if (prov.isNotBlank()) {
                Text(prov, fontSize = 10.sp, color = TextSecondary, maxLines = 1)
            }
        }
        Text(stringResource(R.string.ms_pick), fontSize = 11.sp, color = AccentBlue)
    }
    // Only the saved configs are listed here, creating a config lives on the config page
    HostInOverlay(open) {
        if (open)
            ConfigPickDialog(
                currentId = cur?.id,
                onPick = { p ->
                    open = false
                    Profiles.capture()
                    Profiles.select(p.id)
                },
                onClose = { open = false },
            )
    }
}

internal fun LazyListScope.modelParamSec() {
    item {
        val ctxP = LocalContext.current
        SectionTitle(stringResource(R.string.se_013), stringResource(R.string.se_075), icon = seSecIconOn(Cfg.seNewPrefix, R.string.se_013))
        SeCard {
            // Sampling parameters live on the profile, so the page needs a model selector first
            ParamModelPicker()
            Spacer(Modifier.height(8.dp))
            SeDivider()
            Spacer(Modifier.height(10.dp))
            if (Cfg.modelReasoning || Cfg.think) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.se_076), fontSize = 14.sp, color = TextPrimary)
                        val forced =
                            !Cfg.think && b.ai.net.api.llm.think.ThinkWire.forced(Cfg.baseUrl, Cfg.model)
                        Text(
                            when {
                                Cfg.think -> stringResource(R.string.se_077)
                                forced -> stringResource(R.string.think_forced)
                                else -> stringResource(R.string.se_078)
                            },
                            fontSize = 11.sp,
                            color = TextSecondary,
                        )
                    }
                    SeSwitch(
                        checked = Cfg.think,
                        onCheckedChange = { on ->
                            if (!on && Cfg.nativeSearchOn) Cfg.nativeSearchOn = false
                            Cfg.think = on
                            Profiles.capture()
                        },
                        colors = SeSwitchDefaults.colors(checkedTrackColor = AccentBlue),
                    )
                }

                // The fixed ladder stays hidden while persistent mode owns the budget
                if (Cfg.think && !Cfg.thinkPersistent) {
                    Spacer(Modifier.height(8.dp))

                    val thinkTbl =
                        b.ai.core.model.chat.opt.Effort.table(
                            Cfg.providerId,
                            Cfg.model,
                            Cfg.profThinkLevels,
                            Cfg.profThinkLevelsJson,
                        )
                    if (thinkTbl.showable) {
                        SelectField(
                            stringResource(R.string.se_079),
                            Cfg.thinkEffort,
                            thinkTbl.labels,
                            optionLabel = { it },
                            isSelected = { Cfg.thinkEffort.equals(it, true) },
                            onSelect = {
                                Cfg.thinkEffort = it
                                Cfg.thinkLevel = thinkTbl.labels.indexOf(it) + 1
                            },
                        )
                    } else {
                        Text(
                            stringResource(R.string.think_no_level),
                            fontSize = 11.sp,
                            color = TextSecondary,
                        )
                    }
                }
                // Persistent reason mode only exists on the families that publish it, and it
                // replaces the fixed ladder instead of joining it
                if (b.ai.core.model.chat.opt.Thinking.persistent(Cfg.model)) {
                    Spacer(Modifier.height(8.dp))
                    CapSwitch(
                        stringResource(R.string.think_persistent),
                        stringResource(R.string.think_persistent_hint),
                        Cfg.thinkPersistent,
                    ) { on ->
                        Cfg.thinkPersistent = on
                        if (on) {
                            Cfg.think = true
                            // Native search carries its own reasoning switch, so it has to yield
                            if (Cfg.nativeSearchOn) Cfg.nativeSearchOn = false
                        }
                        Profiles.capture()
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            CapSwitch(
                stringResource(R.string.se_080),
                if (Cfg.maxMode) {
                    stringResource(R.string.se_081) +
                        " · " +
                        stringResource(R.string.se_ctx_eff, Cfg.ctxWinText(Cfg.ctxWin))
                } else stringResource(R.string.se_082),
                Cfg.maxMode,
            ) {
                Cfg.maxMode = it
            }
            Spacer(Modifier.height(8.dp))

            val ctx = LocalContext.current
            val nsOk = Profiles.supportsNativeSearch(Cfg.providerId)
            CapSwitch(
                stringResource(R.string.se_386),
                when {
                    !nsOk -> stringResource(R.string.se_389)
                    Cfg.modelNativeSearch -> stringResource(R.string.se_387)
                    else -> stringResource(R.string.se_388)
                },
                Cfg.modelNativeSearch && nsOk,
            ) { on ->
                when {
                    !nsOk -> Unit

                    else -> {
                        Cfg.modelNativeSearch = on
                        if (!on && Cfg.nativeSearchOn) Cfg.nativeSearchOn = false
                        Profiles.capture()
                    }
                }
            }
            Spacer(Modifier.height(8.dp))

            CreativeParamsBlock()
            Spacer(Modifier.height(10.dp))

            RepeatParamsBlock()
            Spacer(Modifier.height(10.dp))
            Text(stringResource(R.string.se_086), fontSize = 11.sp, color = TextSecondary)
            Spacer(Modifier.height(4.dp))
            Field(
                label = stringResource(R.string.se_087),
                value = Cfg.extraParams,
                onValueChange = {
                    Cfg.extraParams = it
                    Profiles.capture()
                },
                placeholder = """{"enable_thinking":true}""",
                secret = false,
                singleLine = false,
                minLines = 2,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                stringResource(R.string.se_088) + stringResource(R.string.se_089),
                fontSize = 10.sp,
                color = TextSecondary,
            )
        }
    }
}

internal fun LazyListScope.modelThinkSec() {
    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(
            stringResource(R.string.tx_5dc7fa2b),
            stringResource(R.string.tx_81ef7ad6),
            icon = seSecIconOn(Cfg.seNewPrefix, R.string.tx_5dc7fa2b),
        )
        SeCard {
            val rules = remember(Cfg.thinkRules) { ThinkRules.list() }

            val autoField = ThinkAuto.fieldOf(Cfg.model)
            Text(
                if (autoField.isNullOrBlank()) App.self.getString(R.string.mdl_auto_none, Cfg.model)
                else App.self.getString(R.string.mdl_auto_think, Cfg.model, autoField),
                fontSize = 11.sp,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    App.self.getString(R.string.mdl_rules_on, rules.count { it.on }, rules.size),
                    fontSize = 11.sp,
                    color = TextSecondary,
                    modifier = Modifier.weight(1f),
                )

                Text(
                    stringResource(R.string.tx_03dc6b51),
                    fontSize = 11.sp,
                    color = AccentBlue,
                    modifier =
                        Modifier.liquidBg(
                                RoundedCornerShape(8.dp),
                                tint = AccentBlueSoft,
                                gate = 0.dp,
                            )
                            .tap {
                                ThinkEdit.open(
                                    ThinkRules.Rule(pattern = "", path = "reasoning_effort"),
                                    true,
                                )
                            }
                            .padding(horizontal = 9.dp, vertical = 5.dp),
                )
            }
            Spacer(Modifier.height(4.dp))
            rules.forEachIndexed { i, r ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(
                        Modifier.weight(1f)
                            .tap { ThinkEdit.open(r.copy(), false) }
                            .padding(vertical = 8.dp),
                    ) {
                        Text(
                            if (r.pattern.isBlank()) stringResource(R.string.tx_ed972708)
                            else
                                r.pattern.split(',', '，').joinToString(", ") { it.trim() }.take(40),
                            fontSize = 13.sp,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            ThinkRules.controlName(r.control) +
                                " · " +
                                r.levelText() +
                                " · " +
                                ThinkRules.MATCH_NAMES.firstOrNull { it.first == r.match }
                                    ?.second
                                    .orEmpty() +
                                " · " +
                                r.path,
                            fontSize = 10.sp,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Text(
                        "↑",
                        fontSize = 13.sp,
                        color = if (i > 0) TextSecondary else SurfaceMuted,
                        modifier =
                            Modifier.tap { if (i > 0) ThinkRules.save(rules.swap(i, i - 1)) }
                                .padding(horizontal = 5.dp, vertical = 4.dp),
                    )
                    Text(
                        "↓",
                        fontSize = 13.sp,
                        color = if (i < rules.lastIndex) TextSecondary else SurfaceMuted,
                        modifier =
                            Modifier.tap {
                                    if (i < rules.lastIndex) ThinkRules.save(rules.swap(i, i + 1))
                                }
                                .padding(horizontal = 5.dp, vertical = 4.dp),
                    )
                    SeSwitch(
                        checked = r.on,
                        onCheckedChange = { on ->
                            r.on = on
                            ThinkRules.save(rules)
                        },
                        colors = SeSwitchDefaults.colors(checkedTrackColor = AccentBlue),
                        modifier = Modifier.scale(0.75f),
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            GhostButton(stringResource(R.string.tx_a75eff1a), modifier = Modifier.height(38.dp)) {
                ThinkRules.reset()
            }
            Spacer(Modifier.height(6.dp))
            Text(
                App.self.getString(R.string.mdl_rule_help_a) +
                    App.self.getString(R.string.mdl_rule_help_b),
                fontSize = 10.sp,
                color = TextSecondary,
            )
        }
    }
}

internal fun List<ThinkRules.Rule>.swap(a: Int, b: Int): List<ThinkRules.Rule> {
    val out = toMutableList()
    val t = out[a]
    out[a] = out[b]
    out[b] = t
    return out
}

internal object ThinkEdit {
    var rule by mutableStateOf<ThinkRules.Rule?>(null)
    var fresh by mutableStateOf(false)

    fun open(r: ThinkRules.Rule, isNew: Boolean) {
        rule = r
        fresh = isNew
    }
}

@Composable
internal fun LevelEditor(
    levels: List<ThinkRules.Level>,
    basePath: String,
    baseValue: String,
    onChange: (List<ThinkRules.Level>) -> Unit,
) {
    var openIdx by remember { mutableStateOf(0) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            stringResource(R.string.tx_c8b75cb0),
            fontSize = 11.sp,
            color = TextSecondary,
            modifier = Modifier.weight(1f),
        )
        Text(
            stringResource(R.string.tx_7c138c54),
            fontSize = 11.sp,
            color = AccentBlue,
            modifier =
                Modifier.tap {
                        if (levels.size < 5) {
                            onChange(
                                levels +
                                    ThinkRules.Level(
                                        label =
                                            b.ai.App.self.getString(
                                                R.string.tx_8cae3683,
                                                levels.size + 1,
                                            ),
                                        path = basePath,
                                        value = baseValue,
                                    ),
                            )
                            openIdx = levels.size
                        }
                    }
                    .padding(vertical = 4.dp, horizontal = 4.dp),
        )
    }
    Spacer(Modifier.height(2.dp))
    levels.forEachIndexed { i, lv ->
        val unfolded = openIdx == i
        Column(
            Modifier.fillMaxWidth()
                .padding(bottom = 6.dp)
                .liquidBg(RoundedCornerShape(10.dp), tint = SurfaceMuted, gate = 0.dp)
                .border(0.8.dp, BorderGray, RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp, vertical = 8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("≡", fontSize = 13.sp, color = TextSecondary)
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f).tap { openIdx = if (unfolded) -1 else i }) {
                    Text(
                        stringResource(R.string.tx_9c61a929) + (i + 1),
                        fontSize = 12.sp,
                        color = TextPrimary,
                    )
                    Text(
                        lv.label.ifBlank { stringResource(R.string.mdl_unnamed) } +
                            " · " +
                            lv.value.ifBlank { App.self.getString(R.string.mdl_no_value) },
                        fontSize = 10.sp,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Box(
                    Modifier.tap {
                            onChange(levels.toMutableList().also { it.removeAt(i) })
                            openIdx = (openIdx).coerceAtMost(levels.lastIndex - 1)
                        }
                        .padding(horizontal = 7.dp, vertical = 5.dp),
                ) {
                    IcTrash(DangerRed, side = 13.dp)
                }
                Box(
                    Modifier.tap { openIdx = if (unfolded) -1 else i }.padding(4.dp),
                ) {
                    IcChevron(TextSecondary, down = !unfolded, side = 13.dp)
                }
            }
            if (unfolded) {
                Spacer(Modifier.height(6.dp))
                Field(
                    stringResource(R.string.tx_8e6ab923),
                    lv.label,
                    { v ->
                        onChange(levels.toMutableList().also { it[i] = it[i].copy(label = v) })
                    },
                    placeholder = "low",
                )
                Field(
                    stringResource(R.string.tx_694297ce),
                    lv.path,
                    { v ->
                        onChange(levels.toMutableList().also { it[i] = it[i].copy(path = v) })
                    },
                    placeholder = basePath,
                )
                Field(
                    stringResource(R.string.tx_d3e52c96),
                    lv.value,
                    { v ->
                        onChange(levels.toMutableList().also { it[i] = it[i].copy(value = v) })
                    },
                    placeholder = baseValue,
                )
            }
        }
    }
}

internal fun profLevels(): List<ThinkRules.Level> {
    val raw = Cfg.profThinkLevelsJson
    if (raw.isNotBlank()) {
        val arr = runCatching { org.json.JSONArray(raw) }.getOrNull()
        if (arr != null) {
            val out = ArrayList<ThinkRules.Level>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                out +=
                    ThinkRules.Level(
                        label = o.optString("label", ""),
                        path = o.optString("path", ""),
                        value = o.optString("value", ""),
                    )
            }
            if (out.isNotEmpty()) return out
        }
    }
    return Cfg.profThinkLevels
        .split(',', '，')
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .map { ThinkRules.Level(label = it, path = "", value = "") }
}

@Composable
internal fun ThinkRuleDialog(
    rule: ThinkRules.Rule,
    fresh: Boolean,
    onSave: (ThinkRules.Rule) -> Unit,
    onDelete: (() -> Unit)?,
    onClose: () -> Unit,
) {
    var enabled by remember(rule) { mutableStateOf(rule.on) }
    var control by remember(rule) { mutableStateOf(rule.control) }
    var match by remember(rule) { mutableStateOf(rule.match) }
    var pattern by remember(rule) { mutableStateOf(rule.pattern) }
    var path by remember(rule) { mutableStateOf(rule.path) }
    var alwaysOn by remember(rule) { mutableStateOf(rule.alwaysOn) }
    var onValue by remember(rule) { mutableStateOf(rule.onValue) }
    var offValue by remember(rule) { mutableStateOf(rule.offValue) }

    var levels by remember(rule) { mutableStateOf(rule.levelList().map { it.copy() }) }
    var writeOpen by remember { mutableStateOf(false) }
    var levelOpen by remember { mutableStateOf(true) }
    var openIdx by remember { mutableStateOf(0) }

    ScrimCard {
        Text(
            if (fresh) stringResource(R.string.tx_520a162c)
            else stringResource(R.string.tx_a441b416),
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary,
        )
        Spacer(Modifier.height(4.dp))
        Text(stringResource(R.string.tx_3fe3558b), fontSize = 10.sp, color = TextSecondary)
        Spacer(Modifier.height(6.dp))
        Column(
            Modifier.weight(1f, fill = false)
                .heightIn(max = 440.dp)
                .verticalScroll(glassScrollState()),
        ) {
            ThinkToggleRow(
                stringResource(R.string.tx_8d2bc55b),
                if (enabled) stringResource(R.string.tx_cf2b2abc)
                else stringResource(R.string.tx_2ac5cf31),
                enabled,
            ) {
                enabled = it
            }
            Spacer(Modifier.height(8.dp))

            Text(stringResource(R.string.tx_e1b2f870), fontSize = 11.sp, color = TextSecondary)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ThinkSeg(
                    listOf(
                        "slider" to stringResource(R.string.tx_011d09ad),
                        "bool" to stringResource(R.string.mdl_kind_bool),
                        "enum" to App.self.getString(R.string.mdl_kind_enum),
                    ),
                    control,
                ) {
                    control = it
                }
            }
            Spacer(Modifier.height(8.dp))

            Text(stringResource(R.string.tx_078ab933), fontSize = 11.sp, color = TextSecondary)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ThinkSeg(ThinkRules.MATCH_NAMES, match) { match = it }
            }
            Spacer(Modifier.height(2.dp))

            Field(
                stringResource(R.string.tx_1bfaf093),
                pattern,
                { pattern = it },
                placeholder = "glm-4.6, deepseek-chat, gemini-2.5-pro",
            )
            Text(
                stringResource(R.string.tx_eb67ae08),
                fontSize = 10.sp,
                color = TextSecondary,
            )
            Field(
                stringResource(R.string.tx_16a79761),
                path,
                { path = it },
                placeholder = "reasoning_effort",
            )
            Spacer(Modifier.height(2.dp))
            ThinkToggleRow(
                stringResource(R.string.tx_520e366b),
                stringResource(R.string.tx_2280a03a),
                alwaysOn,
            ) {
                alwaysOn = it
            }

            ThinkFold(
                title = stringResource(R.string.tx_1bf1dcd4),
                sub = stringResource(R.string.tx_6b8361f5),
                open = writeOpen,
                onToggle = { writeOpen = !writeOpen },
            ) {
                Field(
                    stringResource(R.string.tx_abbb0ab4),
                    onValue,
                    { onValue = it },
                    placeholder = "enabled",
                )
                Field(
                    stringResource(R.string.tx_e2956683),
                    offValue,
                    { offValue = it },
                    placeholder = "disabled",
                )
            }

            ThinkFold(
                title = stringResource(R.string.tx_4fa79f06),
                sub = stringResource(R.string.tx_8bdbcde3, levels.size),
                open = levelOpen,
                onToggle = { levelOpen = !levelOpen },
            ) {
                LevelEditor(levels, path, onValue) { levels = it }
                Text(
                    stringResource(R.string.tx_1a212ec6),
                    fontSize = 10.sp,
                    color = TextSecondary,
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (onDelete != null) {
                Text(
                    stringResource(R.string.tx_2f4aaddd),
                    fontSize = 12.sp,
                    color = DangerRed,
                    textAlign = TextAlign.Center,
                    modifier =
                        Modifier.weight(1f)
                            .background(DangerRedSoft, RoundedCornerShape(10.dp))
                            .tap { onDelete() }
                            .padding(vertical = 11.dp),
                )
            }
            Text(
                stringResource(R.string.tx_625fb26b),
                fontSize = 12.sp,
                color = TextSecondary,
                textAlign = TextAlign.Center,
                modifier =
                    Modifier.weight(1f)
                        .liquidBg(RoundedCornerShape(10.dp), tint = SurfaceMuted, gate = 0.dp)
                        .tap { onClose() }
                        .padding(vertical = 11.dp),
            )
            Text(
                stringResource(R.string.tx_be5fbbe3),
                fontSize = 12.sp,
                color = OnAccent,
                textAlign = TextAlign.Center,
                modifier =
                    Modifier.weight(1f)
                        .liquidBg(RoundedCornerShape(10.dp), tint = AccentBlue, gate = 0.dp)
                        .tap {
                            onSave(
                                rule.copy().apply {
                                    this.on = enabled
                                    this.control = control
                                    this.match = match
                                    this.pattern = pattern
                                    this.path = path.ifBlank { "reasoning_effort" }
                                    this.alwaysOn = alwaysOn
                                    this.onValue = onValue
                                    this.offValue = offValue
                                    this.levels = levels.map { it.copy() }
                                    this.legacyLevels = ""
                                },
                            )
                        }
                        .padding(vertical = 11.dp),
            )
        }
    }
}

@Composable
internal fun ThinkFold(
    title: String,
    sub: String,
    open: Boolean,
    onToggle: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(top = 6.dp)) {
        Row(
            Modifier.fillMaxWidth().tap { onToggle() }.padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, fontSize = 12.sp, color = TextPrimary)
                Text(sub, fontSize = 10.sp, color = TextSecondary)
            }
            IcChevron(TextSecondary, down = !open, side = 13.dp)
        }
        AnimatedVisibility(
            visible = open,
            enter = fadeIn(tween(180)) + expandVertically(tween(220), expandFrom = Alignment.Top),
            exit = fadeOut(tween(80)) + shrinkVertically(tween(160), shrinkTowards = Alignment.Top),
        ) {
            Column { content() }
        }
    }
}

@Composable
internal fun ThinkSeg(items: List<Pair<String, String>>, cur: String, onPick: (String) -> Unit) {
    items.forEach { (k, label) ->
        Text(
            label,
            fontSize = 11.sp,
            color = if (cur == k) AccentBlue else TextSecondary,
            modifier =
                Modifier.liquidBg(
                        RoundedCornerShape(8.dp),
                        tint = if (cur == k) AccentBlueSoft else SurfaceMuted,
                        gate = 0.dp,
                    )
                    .tap { onPick(k) }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
        )
    }
}

@Composable
internal fun ThinkToggleRow(
    title: String,
    sub: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 12.sp, color = TextPrimary)
            Text(sub, fontSize = 10.sp, color = TextSecondary)
        }
        SeSwitch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SeSwitchDefaults.colors(checkedTrackColor = AccentBlue),
        )
    }
}