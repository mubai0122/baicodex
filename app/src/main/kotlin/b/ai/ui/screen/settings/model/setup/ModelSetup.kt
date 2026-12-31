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

import android.widget.Toast
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.App
import b.ai.R
import b.ai.core.cfg.app.Cfg
import b.ai.core.data.profile.ModelProfile
import b.ai.core.data.profile.Profiles
import b.ai.core.llm.ModelHub
import b.ai.core.model.chat.Provider
import b.ai.core.perm.Perms
import b.ai.core.plugin.skill.Providers
import b.ai.native.security.Vault
import b.ai.net.api.llm.LlmClient
import b.ai.net.api.llm.text
import b.ai.ui.dialog.BottomSheetCard
import b.ai.ui.dialog.HostInOverlay
import b.ai.ui.dialog.PickCard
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
import b.ai.ui.widget.kit.BrandIcon
import b.ai.ui.widget.base.Field
import b.ai.ui.widget.base.FieldBox
import b.ai.ui.widget.base.GhostButton
import b.ai.ui.widget.base.IcClose
import b.ai.ui.widget.base.IcPlus
import b.ai.ui.widget.base.IcTrash
import b.ai.ui.widget.base.ModelLabel
import b.ai.ui.widget.base.PrimaryButton
import b.ai.ui.widget.base.set.SeCard
import b.ai.ui.widget.base.SectionTitle
import b.ai.ui.widget.base.set.seSecIconOn
import b.ai.ui.widget.base.SelectField
import b.ai.ui.widget.base.SquareIconBox
import b.ai.ui.widget.base.tap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import b.ai.ui.screen.settings.model.local.ProbeConfirmDialog
import b.ai.ui.screen.settings.model.local.ProbePanelDialog
import b.ai.ui.screen.settings.model.local.dlg.OAuthLoginDialog
import b.ai.ui.screen.settings.model.setup.pick.ConfigPickDialog
import b.ai.ui.screen.settings.model.setup.pick.ModelDelDialog
import b.ai.ui.screen.settings.model.setup.pick.ModelDraft
import b.ai.ui.screen.settings.model.setup.pick.ModelEditUi
import b.ai.ui.screen.settings.model.setup.pick.VendorPickDialog
import b.ai.ui.screen.settings.model.setup.pick.defaultConfigName
import b.ai.ui.screen.settings.model.setup.pick.profileCapsule

@Composable
fun ModelSetupPanel(closable: Boolean = false) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var models by remember { mutableStateOf<List<String>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var err by remember { mutableStateOf<String?>(null) }
    var dialog by remember { mutableStateOf("") }

    var draft by remember { mutableStateOf(emptySet<String>()) }
    var q by remember { mutableStateOf("") }
    var httpUrl by remember { mutableStateOf("") }
    var httpLeft by remember { mutableStateOf(0) }
    var urlTick by remember { mutableStateOf(0) }

    var fId by remember { mutableStateOf("") }
    var fName by remember { mutableStateOf("") }
    var fCustom by remember { mutableStateOf(false) }
    var fProv by remember { mutableStateOf("custom") }
    var fBase by remember { mutableStateOf("") }
    var fKey by remember { mutableStateOf("") }

    var fKey0 by remember { mutableStateOf("") }
    var fModels by remember { mutableStateOf<List<String>>(emptyList()) }
    var fModel by remember { mutableStateOf("") }
    var fTok by remember { mutableStateOf(0) }

    var fCtx by remember { mutableStateOf(0) }

    var fProto by remember { mutableStateOf("chat") }
    var snap by remember { mutableStateOf("") }
    var formErr by remember { mutableStateOf<String?>(null) }
    // Login state of the subscription vendors, refreshed whenever the sheet reports back
    var oauthTick by remember { mutableStateOf(0) }

    fun finger(): String =
        listOf(
                fId,
                fName,
                fCustom.toString(),
                fProv,
                fBase,
                fKey,
                fModels.joinToString(","),
                fModel,
                fTok.toString(),
                fCtx.toString(),
                fProto,
            )
            .joinToString("|")

    val dirtyNow by remember { derivedStateOf { snap.isNotEmpty() && finger() != snap } }
    LaunchedEffect(dirtyNow) { ModelDraft.dirty = dirtyNow }

    DisposableEffect(Unit) { onDispose { ModelDraft.dirty = false } }

    val isLocal = fProv == Providers.LOCAL

    fun firstKey(): String = fKey.split('\n').firstOrNull { it.isNotBlank() }?.trim().orEmpty()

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
        snap = finger()
    }

    fun save() {
        formErr = null
        val base = fBase.trim()

        val key =
            fKey
                .split('\n')
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .distinct()
                .joinToString("\n")
        if (!isLocal && base.isEmpty()) {
            formErr = ctx.getString(R.string.ms_need_base)
            return
        }
        val ms =
            (fModels + listOfNotNull(fModel.trim().takeIf { it.isNotEmpty() })).distinct().filter {
                it.isNotBlank()
            }
        val one = fModel.trim().ifBlank { ms.firstOrNull() ?: "" }
        if (one.isEmpty()) {
            formErr =
                if (isLocal) b.ai.App.self.getString(R.string.tx_a26d1460)
                else ctx.getString(R.string.ms_no_model)
            return
        }
        val id = fId.ifBlank { "p" + System.currentTimeMillis() }
        val custom = fCustom && fName.isNotBlank()

        val effKey = if (key.isNotEmpty() || fKey0.isEmpty()) key else fKey0
        // Sampling parameters are edited on the parameter page, so keep the stored values
        val prev = Profiles.byId(id)
        val p =
            ModelProfile(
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
                custom = custom,
                temperature = prev?.temperature ?: Cfg.temperature,
                topP = prev?.topP ?: Cfg.topP,
                topK = prev?.topK ?: Cfg.topK,
                presence = prev?.presence ?: Cfg.presencePenalty,
                frequency = prev?.frequency ?: Cfg.frequencyPenalty,
                repeat = prev?.repeat ?: Cfg.repeatPenalty,
                extraParams = prev?.extraParams ?: Cfg.extraParams,
            )
        if (effKey.isNotEmpty() && !Cfg.setProfileKey(id, effKey)) {

            formErr = b.ai.App.self.getString(R.string.tx_852246ff, Vault.lastError)
            return
        }
        Profiles.upsert(p)
        Profiles.select(id)
        b.ai.agent.run.Agent.bindProfile(id)
        loadForm(p)

        if (Profiles.lastError.isNotEmpty()) {
            formErr = Profiles.lastError
            Toast.makeText(ctx, Profiles.lastError, Toast.LENGTH_LONG).show()
            return
        }
        Toast.makeText(ctx, ctx.getString(R.string.md_diag_saved), Toast.LENGTH_SHORT).show()

        if (Vault.lastError.isNotEmpty())
            Toast.makeText(ctx, Vault.lastError, Toast.LENGTH_LONG).show()
    }

    fun pull() {
        if (loading) return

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
            res.onSuccess {
                    models = it
                    if (it.isEmpty()) err = ctx.getString(R.string.ms_no_models)
                }
                .onFailure { err = it.message }
        }
    }

    LaunchedEffect(Cfg.profileId) {
        if (Cfg.profileId != fId) {
            loadForm(Profiles.list.firstOrNull { it.id == Cfg.profileId } ?: Profiles.selected)
        }
    }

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

    LaunchedEffect(dialog) {
        if (dialog != "http") return@LaunchedEffect
        httpLeft = 5
        while (httpLeft > 0) {
            delay(1000)
            httpLeft -= 1
        }
    }

    HostInOverlay(dialog.isNotEmpty()) {
        when (dialog) {
            "provider" ->
                ProviderDialog(
                    current = fProv,
                    onPick = { p ->
                        if (fProv != p.id) {
                            fModel = ""
                            fModels = emptyList()
                        }
                        fProv = p.id
                        fBase = p.baseUrl
                        // The coding tool vendors speak one protocol only, so pick it for the user
                        Providers.defaultProtocol(p.id).takeIf { it.isNotBlank() }?.let {
                            fProto = it
                        }

                        if (p.id == Providers.LOCAL) {
                            fKey = ""
                            fKey0 = ""
                            models = emptyList()
                        }
                        formErr = null
                        dialog = ""
                    },
                    onClose = { dialog = "" },
                )
            // The subscription vendors sign in instead of pasting an api key
            "oauth" ->
                OAuthLoginDialog(
                    vendorId = fProv,
                    onDone = {
                        oauthTick++
                        dialog = ""
                    },
                    onClose = { dialog = "" },
                )
            "localmodels" ->
                LocalPickDialog(
                    files = models,
                    current = fModel,
                    onPick = { n ->
                        fModel = n
                        fModels = listOf(n)
                        formErr = null
                        dialog = ""
                    },
                    onClose = { dialog = "" },
                )
            "models" ->
                ModelPickMulti(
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
                        if (name.isNotBlank()) {
                            if (name !in models) models = models + name
                            draft = draft + name
                        }
                    },
                    onOk = {
                        val list = draft.toList()
                        fModels = list
                        if (fModel.isBlank() || fModel !in list)
                            fModel = list.firstOrNull() ?: fModel
                        formErr = null
                        dialog = ""
                    },
                    onClose = { dialog = "" },
                )
            // Probe entry warns about quota first, then opens the pick and report panel
            "probe_confirm" ->
                ProbeConfirmDialog(
                    onCancel = { dialog = "" },
                    onOk = { dialog = "probe" },
                )
            "probe" ->
                ProbePanelDialog(
                    providerId = fProv,
                    baseUrl = fBase.trim(),
                    apiKey =
                        firstKey().ifBlank {
                            if (fId.isNotBlank()) Cfg.keyList(fId).firstOrNull().orEmpty() else ""
                        },
                    model = fModel.trim(),
                    protocol = fProto,
                    onClose = { dialog = "" },
                )
            "del" ->
                ModelDelDialog(
                    // Ask by the same name the capsule shows, the placeholder only as the last resort
                    name =
                        Profiles.byId(fId)?.displayName?.ifBlank { null }
                            ?: fName.ifBlank { stringResource(R.string.ms_no_model) },
                    onCancel = { dialog = "" },
                    onOk = {
                        dialog = ""
                        val id = fId
                        Profiles.remove(id)
                        if (Profiles.list.none { it.id == id }) {
                            loadForm(Profiles.selected)
                        }
                    },
                )
            "http" ->
                HttpWarnDialog(
                    url = httpUrl,
                    left = httpLeft,
                    onCancel = { dialog = "" },
                    onUseHttps = {
                        fBase =
                            httpUrl
                                .replaceFirst("http://", "https://")
                                .replaceFirst("HTTP://", "https://")
                        dialog = ""
                    },
                    onUseHttp = {
                        Cfg.httpConfirmed = true
                        dialog = ""
                    },
                )
        }
    }

    Column {
        // Preview of the capsule text follows the display rule: the user's own name first, then
        // the model name, and the vendor name last, so a fresh config reads as its vendor
        val autoNow = fModel.trim().ifBlank { defaultConfigName(fProv) }
        val shown = if (fCustom && fName.isNotBlank()) fName.trim() else autoNow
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
            },
        )
        Spacer(Modifier.height(4.dp))
        Text(
            stringResource(R.string.ms_showing, shown),
            fontSize = 10.sp,
            color = TextSecondary,
            maxLines = 1,
        )
        Spacer(Modifier.height(8.dp))
        SectionTitle(stringResource(R.string.ms_provider), stringResource(R.string.ms_provider_sub), icon = seSecIconOn(Cfg.seNewPrefix, R.string.ms_provider))
        Row(
            Modifier.fillMaxWidth()
                .liquidBg(RoundedCornerShape(12.dp), tint = SurfaceMuted, gate = 0.dp)
                .tap { dialog = "provider" }
                .padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(Providers.byId(fProv).name, fontSize = 14.sp, color = TextPrimary)
                Text(
                    Providers.byId(fProv).baseUrl.ifBlank {
                        if (fProv == Providers.LOCAL) stringResource(R.string.tx_dcc25a21)
                        else stringResource(R.string.ms_need_base)
                    },
                    fontSize = 10.sp,
                    color = TextSecondary,
                    maxLines = 1,
                )
            }
            Text(stringResource(R.string.ms_pick), fontSize = 11.sp, color = AccentBlue)
        }

        if (isLocal) {
            Text(
                stringResource(R.string.tx_d741c7ad),
                fontSize = 11.sp,
                color = TextSecondary,
                modifier = Modifier.padding(top = 10.dp),
            )
        } else {

            Field(
                "base_url",
                fBase,
                {
                    fBase = it
                    formErr = null
                    urlTick++
                },
                placeholder = "https://api.deepseek.com/v1",
            )

            if (Providers.needsLogin(fProv)) {
                // A subscription vendor never takes an api key, it takes a sign in
                val account = remember(fProv, oauthTick) {
                    b.ai.core.model.oauth.OAuthSession.accountIdOf(fProv)
                }
                Row(
                    Modifier.fillMaxWidth()
                        .padding(top = 10.dp)
                        .liquidBg(RoundedCornerShape(12.dp), tint = SurfaceMuted, gate = 0.dp)
                        .tap { dialog = "oauth" }
                        .padding(horizontal = 12.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            stringResource(
                                if (account.isNotBlank()) R.string.oa_title_in
                                else R.string.oa_title_out
                            ),
                            fontSize = 14.sp,
                            color = TextPrimary,
                            maxLines = 1,
                        )
                        Text(
                            if (account.isNotBlank()) account
                            else stringResource(R.string.oa_title_out_sub),
                            fontSize = 10.sp,
                            color = TextSecondary,
                            maxLines = 1,
                        )
                    }
                    Text(
                        stringResource(
                            if (account.isNotBlank()) R.string.oa_relogin
                            else R.string.oa_login
                        ),
                        fontSize = 11.sp,
                        color = AccentBlue,
                    )
                }
            } else if (!Cfg.keyRotate) {
                Field(
                    "API key",
                    fKey,
                    {
                        fKey = it
                        formErr = null
                    },
                    secret = true,
                    singleLine = false,
                    minLines = 2,
                    placeholder = stringResource(R.string.ms_keys_hint),
                )
            }
        }
        Spacer(Modifier.height(10.dp))

        SectionTitle(stringResource(R.string.ms_models_t), stringResource(R.string.ms_models_sub), icon = seSecIconOn(Cfg.seNewPrefix, R.string.ms_models_t))
        Row(
            Modifier.fillMaxWidth()
                .liquidBg(RoundedCornerShape(12.dp), tint = SurfaceMuted, gate = 0.dp)
                .tap {
                    if (isLocal) {

                        if (models.isEmpty()) pull()
                        dialog = "localmodels"
                        return@tap
                    }
                    if (loading) return@tap
                    draft = fModels.toSet()
                    q = ""
                    dialog = "models"

                    if (models.isEmpty()) pull()
                }
                .padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    if (fModels.isEmpty()) stringResource(R.string.ms_models_none)
                    else stringResource(R.string.ms_models_picked, fModels.size),
                    fontSize = 14.sp,
                    color = TextPrimary,
                    maxLines = 1,
                )
                Text(
                    fModel.ifBlank { stringResource(R.string.ms_no_model) },
                    fontSize = 10.sp,
                    color = TextSecondary,
                    maxLines = 1,
                )
            }
            Text(
                if (loading) stringResource(R.string.ms_fetching)
                else stringResource(R.string.ms_models_pick),
                fontSize = 11.sp,
                color = AccentBlue,
            )
        }

        Field(
            stringResource(R.string.ms_model_name),
            fModel,
            {
                fModel = it
                formErr = null
            },
            placeholder = stringResource(R.string.ms_model_hint),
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
                PolicyChip(
                    if (v == 0) stringResource(R.string.ms_default) else v.toString(),
                    fTok == v,
                ) {
                    fTok = v
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            stringResource(R.string.ms_max_tok_tip),
            fontSize = 10.sp,
            color = TextSecondary,
        )
        Spacer(Modifier.height(10.dp))

        SelectField(
            stringResource(R.string.ms_ctx_total),
            when {
                fCtx <= 0 -> stringResource(R.string.ms_default)
                fCtx >= 1_000_000 -> "1M"
                else -> "${fCtx / 1000}k"
            },
            listOf(0, 32_000, 64_000, 128_000, 200_000, 256_000, 512_000, 1_000_000),
            optionLabel = {
                when {
                    it <= 0 -> stringResource(R.string.ms_default)
                    it >= 1_000_000 -> "1M"
                    else -> "${it / 1000}k"
                }
            },
            isSelected = { fCtx == it },
            onSelect = {
                fCtx = it
                formErr = null
            },
        )
        Spacer(Modifier.height(4.dp))
        Text(
            stringResource(R.string.ms_ctx_total_tip),
            fontSize = 10.sp,
            color = TextSecondary,
        )
        Spacer(Modifier.height(8.dp))

        // The max window is a global setting even though this form edits one profile, so the
        // select writes Cfg.ctxMax directly instead of a form field carried by save()
        SelectField(
            stringResource(R.string.se_ctx_max),
            Cfg.ctxWinText(Cfg.ctxMax),
            CTX_MAX_CHOICES,
            desc = stringResource(R.string.se_ctx_max_tip),
            optionLabel = { Cfg.ctxWinText(it) },
            isSelected = { Cfg.ctxMax == it },
            onSelect = { Cfg.ctxMax = it },
        )
        Spacer(Modifier.height(6.dp))
        Text(
            stringResource(R.string.se_ctx_eff, Cfg.ctxWinText(Cfg.ctxWin)),
            fontSize = 11.sp,
            color = if (Cfg.maxMode) AccentBlue else TextSecondary,
        )
        Spacer(Modifier.height(10.dp))

        // A coding tool vendor speaks one protocol only, so its list stays a single entry
        val protoList =
            Providers.defaultProtocol(fProv).takeIf { it.isNotBlank() }?.let { listOf(it) }
                ?: listOf(
                    LlmClient.PROTO_CHAT,
                    LlmClient.PROTO_RESPONSES,
                    LlmClient.PROTO_ANTHROPIC,
                )
        SelectField(
            stringResource(R.string.ms_proto),
            wireLabel(fProto),
            protoList,
            optionLabel = { wireLabel(it) },
            isSelected = { fProto == it },
            onSelect = {
                fProto = it
                formErr = null
            },
        )
        Spacer(Modifier.height(4.dp))
        Text(
            stringResource(R.string.ms_proto_sub),
            fontSize = 10.sp,
            color = TextSecondary,
        )
        Spacer(Modifier.height(10.dp))

        if (!isLocal) {
            CapSwitch(
                stringResource(R.string.ms_key_rotate_t),
                stringResource(R.string.ms_key_rotate_d),
                Cfg.keyRotate,
            ) {
                Cfg.keyRotate = it
            }
            FollowBlock(Cfg.keyRotate) {
                Column(Modifier.fillMaxWidth()) {
                    KeyRotateFields(fKey) {
                        fKey = it
                        formErr = null
                    }
                    Spacer(Modifier.height(6.dp))

                    CapSwitch(
                        stringResource(R.string.ms_key_freeze_t),
                        stringResource(R.string.ms_key_freeze_d),
                        Cfg.keyFreeze,
                    ) {
                        Cfg.keyFreeze = it
                    }
                    FollowBlock(Cfg.keyFreeze) {
                        SelectField(
                            stringResource(R.string.ms_key_freeze_time),
                            freezeLabel(Cfg.keyFreezeMin),
                            Cfg.KEY_FREEZE_CHOICES,
                            desc = stringResource(R.string.ms_key_freeze_time_sub),
                            optionLabel = { freezeLabel(it) },
                            isSelected = { Cfg.keyFreezeMin == it },
                            onSelect = { Cfg.keyFreezeMin = it },
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))

        val dirty = finger() != snap
        Row(verticalAlignment = Alignment.CenterVertically) {
            PrimaryButton(stringResource(R.string.ms_save), enabled = dirty) { save() }
            Spacer(Modifier.width(8.dp))

            // The probe now lives in its own dialogs, only the entry button stays here
            GhostButton(stringResource(R.string.tx_41873cd0), Modifier.height(46.dp)) {
                dialog = "probe_confirm"
            }
        }
        if (formErr != null || dirty || closable) {
            Spacer(Modifier.height(10.dp))
            Text(
                when {
                    formErr != null -> formErr!!
                    dirty -> stringResource(R.string.ms_edit_tip)
                    else -> ""
                },
                fontSize = 10.sp,
                color = if (formErr != null) DangerRed else TextSecondary,
                maxLines = 2,
            )
        }
        // Deleting a saved config lives in the editor now, the picker only picks
        if (fId.isNotBlank()) {
            val canDel = Profiles.list.size > 1
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.ms_del_cur),
                fontSize = 12.sp,
                color = if (canDel) DangerRed else TextSecondary,
                textAlign = TextAlign.Center,
                modifier =
                    Modifier.fillMaxWidth()
                        .background(
                            if (canDel) DangerRedSoft else SurfaceMuted,
                            RoundedCornerShape(10.dp),
                        )
                        .tap { if (canDel) dialog = "del" }
                        .padding(vertical = 11.dp),
            )
            // The last config is never removed, so the row says why instead of doing nothing
            if (!canDel) {
                Spacer(Modifier.height(4.dp))
                Text(
                    stringResource(R.string.ms_del_last),
                    fontSize = 10.sp,
                    color = TextSecondary,
                )
            }
        }
        if (closable) {
            Spacer(Modifier.height(8.dp))
            GhostButton(stringResource(R.string.cs_collapse)) { ModelEditUi.close() }
        }
    }
}

// The protocol picker shows the wire name of each shape, the coding tool vendors stay readable
internal fun wireLabel(p: String): String =
    when (p) {
        LlmClient.PROTO_RESPONSES -> "Responses API"
        LlmClient.PROTO_ANTHROPIC -> "Anthropic Messages"
        else -> "Chat Completions"
    }

@Composable
fun ProfileList() {
    // One dialog slot: the config picker and the create flow never show at the same time
    var dialog by remember { mutableStateOf("") }
    SeCard {
        val errs =
            listOfNotNull(
                Profiles.lastError.takeIf { it.isNotEmpty() },
                Vault.lastError.takeIf { it.isNotEmpty() },
                if (Vault.locked()) stringResource(R.string.tx_c2da1104) else null,
            )
        if (errs.isNotEmpty()) {
            val ctx = LocalContext.current
            Column(
                Modifier.fillMaxWidth()
                    .liquidBg(RoundedCornerShape(10.dp), tint = DangerRedSoft, gate = 0.dp)
                    .tap { Perms.openAllFiles(ctx) }
                    .padding(horizontal = 10.dp, vertical = 8.dp),
            ) {
                errs.forEach { e ->
                    Text(e, fontSize = 11.sp, color = DangerRed)
                }
                Text(
                    stringResource(R.string.tx_56ce38d7),
                    fontSize = 10.sp,
                    color = TextSecondary,
                )
            }
            Spacer(Modifier.height(8.dp))
        }
        // The list is a capsule holding the config name alone, long names are cut with an ellipsis
        val cur = Profiles.selected
        // A config without a model yet reads as its vendor name, the placeholder is the last resort
        val curName = profileCapsule(cur, stringResource(R.string.ms_no_model))
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                Modifier.weight(1f)
                    .liquidBg(RoundedCornerShape(50), tint = SurfaceMuted, gate = 0.dp)
                    .tap { dialog = "pick" }
                    .padding(horizontal = 16.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    curName,
                    fontSize = 14.sp,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.width(8.dp))
            // The plus button opens the vendor list, every vendor tapped there creates a config
            Box(
                Modifier
                    .liquidBg(RoundedCornerShape(50), tint = AccentBlueSoft, gate = 0.dp)
                    .tap { dialog = "new" }
                    .padding(horizontal = 11.dp, vertical = 11.dp),
                contentAlignment = Alignment.Center,
            ) {
                IcPlus(AccentBlue, 14.dp)
            }
        }
        // Capsule picks one of the saved configs, the plus picks a vendor to create a new one
        HostInOverlay(dialog.isNotEmpty()) {
            when (dialog) {
                "pick" ->
                    ConfigPickDialog(
                        currentId = cur?.id,
                        onPick = { p ->
                            dialog = ""
                            ModelDraft.guard {
                                b.ai.agent.run.Agent.bindProfile(p.id)
                                ModelEditUi.edit(p.id)
                            }
                        },
                        onClose = { dialog = "" },
                    )
                "new" ->
                    VendorPickDialog(
                        onNew = { prov ->
                            dialog = ""
                            ModelDraft.guard {
                                ModelEditUi.beginOn(Profiles.addFor(prov.id, prov.baseUrl))
                            }
                        },
                        onClose = { dialog = "" },
                    )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.ms_add_provider_sub),
            fontSize = 10.sp,
            color = TextSecondary,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            stringResource(R.string.ms_edit_tip),
            fontSize = 10.sp,
            color = TextSecondary,
        )
    }
}

@Composable
internal fun DialogHead(title: String, onClose: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
        Spacer(Modifier.weight(1f))
        Box(
            Modifier.size(28.dp).liquidBg(CircleShape, tint = SurfaceMuted).tap { onClose() },
            contentAlignment = Alignment.Center,
        ) {
            IcClose(TextSecondary, side = 12.dp)
        }
    }
}

@Composable
internal fun LocalPickDialog(
    files: List<String>,
    current: String,
    onPick: (String) -> Unit,
    onClose: () -> Unit,
) {
    BackHandler { onClose() }
    // Picker shell keeps clear side margins instead of spanning the whole screen
    PickCard {
        DialogHead(stringResource(R.string.mdl_pick_local), onClose)
        Spacer(Modifier.height(8.dp))
        if (files.isEmpty()) {
            Text(stringResource(R.string.tx_20d3e7ce), fontSize = 12.sp, color = TextSecondary)
            Spacer(Modifier.height(8.dp))
        } else {
            Column(
                Modifier.fillMaxWidth()
                    .weight(1f, fill = false)
                    .heightIn(max = 360.dp)
                    .verticalScroll(glassScrollState()),
            ) {
                files.forEach { n ->
                    val sel = n == current
                    Row(
                        Modifier.fillMaxWidth()
                            .padding(vertical = 3.dp)
                            .liquidBg(
                                RoundedCornerShape(10.dp),
                                tint = if (sel) AccentBlueSoft else SurfaceMuted,
                                gate = 0.dp,
                            )
                            .tap { onPick(n) }
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            n,
                            fontSize = 12.sp,
                            color = if (sel) AccentBlue else TextPrimary,
                            modifier = Modifier.weight(1f),
                            maxLines = 2,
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
            color = TextSecondary,
        )
    }
}

@Composable
internal fun ProviderDialog(current: String, onPick: (Provider) -> Unit, onClose: () -> Unit) {
    PickCard {
        DialogHead(stringResource(R.string.ms_pick_provider), onClose)
        Spacer(Modifier.height(8.dp))
        Column(
            Modifier.fillMaxWidth()
                .weight(1f, fill = false)
                .heightIn(max = 400.dp)
                .verticalScroll(glassScrollState()),
        ) {
            Providers.groups.forEach { (title, list) ->
                if (list.isEmpty()) return@forEach
                Text(
                    title,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    color = TextSecondary,
                    modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 3.dp),
                )
                list.forEach { p ->
                    val sel = p.id == current
                    Row(
                        Modifier.fillMaxWidth()
                            .padding(vertical = 3.dp)
                            .liquidBg(
                                RoundedCornerShape(10.dp),
                                tint = if (sel) AccentBlueSoft else SurfaceMuted,
                                gate = 0.dp,
                            )
                            .tap { onPick(p) }
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        BrandIcon(
                            id = p.id,
                            baseUrl = p.baseUrl,
                            name = p.name,
                            side = 20.dp,
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                p.name,
                                fontSize = 13.sp,
                                color = if (sel) AccentBlue else TextPrimary,
                            )
                            Text(
                                p.baseUrl.ifBlank {
                                    if (p.id == Providers.LOCAL)
                                        stringResource(R.string.tx_d2406fdf)
                                    else stringResource(R.string.ms_need_base)
                                },
                                fontSize = 10.sp,
                                color = TextSecondary,
                                maxLines = 1,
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
}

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
    onClose: () -> Unit,
) {
    val kw = q.trim()

    val stale = picked.filter { it !in models }
    val all = stale + models
    val shown = if (kw.isEmpty()) all else all.filter { it.contains(kw, ignoreCase = true) }

    var addM by remember { mutableStateOf("") }

    fun commitAdd() {
        if (addM.isBlank()) return
        addM.split(',', '，').map { it.trim() }.filter { it.isNotEmpty() }.forEach(onAddModel)
        addM = ""
    }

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
                    color = TextPrimary,
                )
                Text(
                    if (loading) stringResource(R.string.ms_fetching)
                    else stringResource(R.string.ms_models_picked, picked.size),
                    fontSize = 10.sp,
                    color = TextSecondary,
                )
            }
            Text(
                stringResource(R.string.ms_fetch),
                fontSize = 11.sp,
                color = AccentBlue,
                modifier = Modifier.tap { onRetry() }.padding(horizontal = 6.dp, vertical = 4.dp),
            )
        }
        Spacer(Modifier.height(8.dp))

        Row(
            Modifier.fillMaxWidth()
                .liquidBg(RoundedCornerShape(10.dp), tint = SurfaceMuted, gate = 0.dp)
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("⌕", fontSize = 13.sp, color = TextSecondary)
            Spacer(Modifier.width(6.dp))
            Box(Modifier.weight(1f)) {
                if (q.isEmpty()) {
                    Text(
                        stringResource(R.string.ms_search),
                        fontSize = 12.sp,
                        color = TextSecondary,
                    )
                }
                BasicTextField(
                    value = q,
                    onValueChange = onQ,
                    textStyle = TextStyle(fontSize = 12.sp, color = TextPrimary),
                    singleLine = true,
                    cursorBrush = SolidColor(AccentBlue),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (q.isNotEmpty()) {
                Text(
                    "✕",
                    fontSize = 12.sp,
                    color = TextSecondary,
                    modifier = Modifier.tap { onQ("") }.padding(start = 6.dp),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.ms_select_all),
                fontSize = 11.sp,
                color = AccentBlue,
                modifier = Modifier.tap { onAll(shown) }.padding(vertical = 4.dp),
            )
            Spacer(Modifier.width(14.dp))
            Text(
                stringResource(R.string.ms_clear_all),
                fontSize = 11.sp,
                color = TextSecondary,
                modifier = Modifier.tap { onClear() }.padding(vertical = 4.dp),
            )
        }

        Row(
            Modifier.fillMaxWidth()
                .padding(top = 6.dp)
                .liquidBg(RoundedCornerShape(10.dp), tint = SurfaceMuted, gate = 0.dp)
                .padding(start = 10.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.weight(1f)) {
                if (addM.isEmpty()) {
                    Text(
                        stringResource(R.string.ms_add_model_hint),
                        fontSize = 12.sp,
                        color = TextSecondary,
                    )
                }
                BasicTextField(
                    value = addM,
                    onValueChange = { addM = it.take(128) },
                    textStyle = TextStyle(fontSize = 12.sp, color = TextPrimary),
                    singleLine = true,
                    cursorBrush = SolidColor(AccentBlue),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { commitAdd() }),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Text(
                stringResource(R.string.ms_add_ok),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = if (addM.isBlank()) TextSecondary else AccentBlue,
                modifier =
                    Modifier.tap { commitAdd() }.padding(horizontal = 10.dp, vertical = 8.dp),
            )
        }

        Text(
            stringResource(R.string.ms_add_model_tip),
            fontSize = 10.sp,
            color = TextSecondary,
            lineHeight = 14.sp,
            modifier = Modifier.padding(top = 4.dp, start = 2.dp),
        )
        Spacer(Modifier.height(4.dp))
        if (err != null) {
            Text(
                err,
                fontSize = 11.sp,
                color = DangerRed,
                modifier = Modifier.padding(bottom = 6.dp),
            )
        }
        if (loading) {
            Box(
                Modifier.fillMaxWidth().padding(vertical = 44.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(stringResource(R.string.ms_fetching), fontSize = 13.sp, color = TextSecondary)
            }
        } else {
            Column(
                Modifier.fillMaxWidth().weight(1f, fill = false).verticalScroll(glassScrollState()),
            ) {
                shown.forEach { m ->
                    val on = m in picked
                    val offline = m !in models
                    Row(
                        Modifier.fillMaxWidth()
                            .liquidBg(
                                RoundedCornerShape(12.dp),
                                tint = if (on) AccentBlueSoft else Color.Transparent,
                                gate = 0.dp,
                            )
                            .tap { onToggle(m) }
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ModelLabel(
                            model = m,
                            fontSize = 14.sp,
                            color = if (on) AccentBlue else TextPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        if (offline) {

                            Text(
                                stringResource(R.string.ms_model_offline),
                                fontSize = 9.sp,
                                color = DangerRed,
                                modifier = Modifier.padding(end = 6.dp),
                            )
                        }
                        Text(
                            if (on) "✓" else "○",
                            fontSize = 13.sp,
                            color = if (on) AccentBlue else TextSecondary,
                        )
                    }
                }
                if (shown.isEmpty()) {
                    Text(
                        stringResource(R.string.ms_no_models),
                        fontSize = 11.sp,
                        color = TextSecondary,
                        modifier = Modifier.padding(vertical = 18.dp),
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                Modifier.weight(1f)
                    .liquidBg(RoundedCornerShape(12.dp), tint = SurfaceMuted, gate = 0.dp)
                    .tap { onClose() }
                    .padding(vertical = 11.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    stringResource(R.string.ms_multi_cancel),
                    fontSize = 13.sp,
                    color = TextPrimary,
                )
            }
            Box(
                Modifier.weight(1f)
                    .liquidBg(
                        RoundedCornerShape(12.dp),
                        tint = if (picked.isEmpty()) SurfaceMuted else AccentBlue,
                        gate = 0.dp,
                    )
                    .tap { if (picked.isNotEmpty()) onOk() }
                    .padding(vertical = 11.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    stringResource(R.string.ms_multi_ok),
                    fontSize = 13.sp,
                    color = if (picked.isEmpty()) TextSecondary else OnAccent,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
    }
}

@Composable
internal fun HttpWarnDialog(
    url: String,
    left: Int,
    onCancel: () -> Unit,
    onUseHttps: () -> Unit,
    onUseHttp: () -> Unit,
) {
    val ready = left <= 0
    ScrimCard {
        DialogHead(stringResource(R.string.http_warn_title), onCancel)
        Spacer(Modifier.height(10.dp))
        Text(
            stringResource(R.string.http_warn_body, url),
            fontSize = 12.sp,
            color = TextPrimary,
            lineHeight = 18.sp,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.http_warn_risk),
            fontSize = 11.sp,
            color = TextSecondary,
            lineHeight = 16.sp,
        )
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                Modifier.weight(1f)
                    .liquidBg(RoundedCornerShape(12.dp), tint = SurfaceMuted, gate = 0.dp)
                    .tap { onUseHttps() }
                    .padding(vertical = 11.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    stringResource(R.string.http_warn_https),
                    fontSize = 13.sp,
                    color = TextPrimary,
                    fontWeight = FontWeight.Medium,
                )
            }
            Box(
                Modifier.weight(1f)
                    .liquidBg(
                        RoundedCornerShape(12.dp),
                        tint = if (ready) AccentBlue else SurfaceMuted,
                        gate = 0.dp,
                    )
                    .tap(enabled = ready) { if (ready) onUseHttp() }
                    .padding(vertical = 11.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    if (ready) stringResource(R.string.http_warn_use)
                    else stringResource(R.string.http_warn_wait, left),
                    fontSize = 13.sp,
                    color = if (ready) OnAccent else TextSecondary,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
    }
}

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
    onClose: () -> Unit,
) {
    BottomSheetCard(onDismiss = onClose) {
        Box(Modifier.fillMaxWidth().padding(bottom = 6.dp), contentAlignment = Alignment.Center) {
            Box(Modifier.width(36.dp).height(4.dp).background(BorderGray, CircleShape))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (stage != "provider") {
                Text(
                    "‹",
                    fontSize = 20.sp,
                    color = TextSecondary,
                    modifier =
                        Modifier.tap { onBack() }.padding(horizontal = 8.dp, vertical = 2.dp),
                )
            }
            Text(
                stringResource(
                    if (stage == "provider") R.string.ms_pick_provider else R.string.ms_pick_model,
                ),
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary,
            )
        }
        Spacer(Modifier.height(6.dp))
        if (stage == "loading") {
            Box(
                Modifier.fillMaxWidth().padding(vertical = 44.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(stringResource(R.string.ms_fetching), fontSize = 13.sp, color = TextSecondary)
            }
        } else {
            if (err != null) {
                Text(
                    err,
                    fontSize = 11.sp,
                    color = DangerRed,
                    modifier = Modifier.padding(bottom = 6.dp),
                )
            }
            Column(Modifier.fillMaxWidth().verticalScroll(glassScrollState())) {
                if (stage == "provider") {

                    Providers.groups.forEach { (title, list) ->
                        if (list.isEmpty()) return@forEach
                        Text(
                            title,
                            fontSize = 10.sp,
                            color = TextSecondary,
                            modifier = Modifier.padding(start = 4.dp, top = 6.dp, bottom = 2.dp),
                        )
                        list.forEach { p ->
                            SheetRow(
                                p.name,
                                p.baseUrl,
                                p.id == providerId,
                                icon = {
                                    BrandIcon(
                                        id = p.id,
                                        baseUrl = p.baseUrl,
                                        name = p.name,
                                        side = 18.dp,
                                    )
                                },
                            ) {
                                onPickProvider(p)
                            }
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
}

@Composable
internal fun SheetRow(
    title: String,
    sub: String?,
    selected: Boolean,
    icon: (@Composable () -> Unit)? = null,
    onClick: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth()
            .liquidBg(
                RoundedCornerShape(12.dp),
                tint = if (selected) AccentBlueSoft else Color.Transparent,
                gate = 0.dp,
            )
            .tap { onClick() }
            .padding(horizontal = 12.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            icon()
            Spacer(Modifier.width(10.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(
                title,
                fontSize = 15.sp,
                color = if (selected) AccentBlue else TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (!sub.isNullOrBlank()) {
                Text(
                    sub,
                    fontSize = 10.sp,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (selected) Text("✓", fontSize = 13.sp, color = AccentBlue)
    }
}

@Composable
private fun KeyRotateFields(value: String, onChange: (String) -> Unit) {

    val rows = value.split('\n').map { it.trim() }.ifEmpty { listOf("") }
    Column(Modifier.fillMaxWidth()) {
        rows.forEachIndexed { i, k ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) {
                    Field(
                        if (i == 0) stringResource(R.string.ms_keys_multi) else "",
                        k,
                        { v ->
                            val next = rows.toMutableList()
                            next[i] = v.replace('\n', ' ').replace('\r', ' ').trim()
                            onChange(next.joinToString("\n"))
                        },
                        placeholder = if (i == 0) "sk-…" else "",
                        secret = true,
                    )
                }

                if (rows.size > 1) {
                    Spacer(Modifier.width(6.dp))
                    Box(
                        Modifier.padding(top = 10.dp)
                            .size(30.dp)
                            .liquidBg(RoundedCornerShape(9.dp), tint = DangerRedSoft)
                            .tap {
                                val next = rows.toMutableList().also { it.removeAt(i) }
                                onChange(next.joinToString("\n"))
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        IcTrash(DangerRed, side = 12.dp, stroke = 1.5.dp)
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            GhostButton(stringResource(R.string.ms_keys_add), Modifier.height(36.dp)) {
                if (rows.lastOrNull().orEmpty().isNotEmpty())
                    onChange(rows.joinToString("\n") + "\n")
            }
        }
    }
}

@Composable
private fun freezeLabel(min: Int): String =
    when (min) {
        10 -> stringResource(R.string.ms_freeze_10m)
        30 -> stringResource(R.string.ms_freeze_30m)
        60 -> stringResource(R.string.ms_freeze_1h)
        300 -> stringResource(R.string.ms_freeze_5h)
        600 -> stringResource(R.string.ms_freeze_10h)
        1440 -> stringResource(R.string.ms_freeze_24h)
        else -> stringResource(R.string.ms_freeze_1h)
    }