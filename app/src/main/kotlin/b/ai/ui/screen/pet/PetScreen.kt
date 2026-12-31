/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:22
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.screen.pet

import android.os.Environment
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.R
import b.ai.core.cfg.app.Cfg
import b.ai.core.model.chat.Route
import b.ai.core.pet.balance.PetBalance
import b.ai.core.pet.peak.PeakHours
import b.ai.core.pet.say.pool.PetLines
import b.ai.core.pet.sound.PetSound
import b.ai.core.pet.store.PetShop
import b.ai.device.pet.Pet
import b.ai.device.pet.PetSvc
import b.ai.device.sys.host.PetGrant
import b.ai.net.api.llm.text
import b.ai.ui.glass.fx.ProvideCardBackdrop
import b.ai.ui.glass.panel.backdropPageInset
import b.ai.ui.glass.panel.drawPageBg
import b.ai.ui.glass.fx.glassPageLayer
import b.ai.ui.glass.fx.glassScrollState
import b.ai.ui.glass.fx.liquidBg
import b.ai.ui.glass.panel.pageBg
import b.ai.ui.screen.settings.about.openUrl
import b.ai.ui.screen.settings.kit.CapSwitch
import b.ai.ui.screen.settings.kit.GlassSlider
import b.ai.ui.screen.settings.kit.PolicyChip
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.AccentBlueSoft
import b.ai.ui.theme.BgGray
import b.ai.ui.theme.DangerRed
import b.ai.ui.theme.OkGreen
import b.ai.ui.theme.SurfaceMuted
import b.ai.ui.theme.SurfaceWhite
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.widget.base.CardBox
import b.ai.ui.widget.base.Field
import b.ai.ui.widget.kit.FloatTab
import b.ai.ui.widget.kit.FloatTabBar
import b.ai.ui.widget.base.GhostButton
import b.ai.ui.widget.base.SectionTitle
import b.ai.ui.widget.base.tap
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import java.io.File
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val PetPeakRed = DangerRed
private val PetOffGreen = OkGreen

private val PetTabs =
    listOf(
        FloatTab(R.string.pet_tab_home) { c ->
            Icon(Icons.Filled.Home, null, tint = c, modifier = Modifier.size(16.dp))
        },
        FloatTab(R.string.pet_tab_look) { c ->
            Icon(
                painterResource(R.drawable.ic_pet_look),
                null,
                tint = c,
                modifier = Modifier.size(16.dp),
            )
        },
        FloatTab(R.string.pet_tab_fx) { c ->
            Icon(
                painterResource(R.drawable.ic_pet_fx),
                null,
                tint = c,
                modifier = Modifier.size(16.dp),
            )
        },
        FloatTab(R.string.pet_tab_act) { c ->
            Icon(
                painterResource(R.drawable.ic_pet_act),
                null,
                tint = c,
                modifier = Modifier.size(16.dp),
            )
        },
        FloatTab(R.string.pet_tab_about) { c ->
            Icon(Icons.Filled.Info, null, tint = c, modifier = Modifier.size(16.dp))
        },
    )

private data class PetEntry(val labelRes: Int, val tab: Int)

private val PetIndex =
    listOf(
        PetEntry(R.string.pet_size, 1),
        PetEntry(R.string.pet_alpha, 1),
        PetEntry(R.string.pet_flip, 1),
        PetEntry(R.string.pet_role_t, 1),
        PetEntry(R.string.pet_rua, 1),
        PetEntry(R.string.pet_shadow, 1),
        PetEntry(R.string.pet_card, 1),
        PetEntry(R.string.pet_font, 1),
        PetEntry(R.string.pet_font_bold, 1),
        PetEntry(R.string.pet_bubble_w, 1),
        PetEntry(R.string.pet_bubble_r, 1),
        PetEntry(R.string.pet_bubble_dark, 1),
        PetEntry(R.string.pet_bubble_stroke, 1),
        PetEntry(R.string.pet_bubble_tail, 1),
        PetEntry(R.string.pet_snap_t, 1),
        PetEntry(R.string.pet_float, 2),
        PetEntry(R.string.pet_float_amp, 2),
        PetEntry(R.string.pet_float_ms, 2),
        PetEntry(R.string.pet_swim, 2),
        PetEntry(R.string.pet_swim_speed, 2),
        PetEntry(R.string.pet_swim_bounce, 2),
        PetEntry(R.string.pet_bounce, 2),
        PetEntry(R.string.pet_bounce_pct, 2),
        PetEntry(R.string.pet_talk, 3),
        PetEntry(R.string.pet_bubble_ms, 3),
        PetEntry(R.string.pet_timed, 3),
        PetEntry(R.string.pet_tap_adv, 3),
        PetEntry(R.string.pet_lines, 3),
        PetEntry(R.string.pet_global, 3),
        PetEntry(R.string.pet_in_app, 3),
        PetEntry(R.string.pet_dbl_bal, 3),
        PetEntry(R.string.pet_cost_t, 3),
        PetEntry(R.string.pet_budget_t, 3),
        PetEntry(R.string.pet_alert_t, 3),
        PetEntry(R.string.pet_sound, 3),
        PetEntry(R.string.pet_sound_vol, 3),
        PetEntry(R.string.pet_sound_set, 3),
        PetEntry(R.string.pet_ask_sound, 3),
        PetEntry(R.string.pet_approve_sound, 3),
        PetEntry(R.string.pet_bal, 3),
        PetEntry(R.string.pet_perm_state, 3),
        PetEntry(R.string.pet_perm_auto, 3),
        PetEntry(R.string.pet_perm_go, 3),
        PetEntry(R.string.pet_perm_fgs, 3),
    )

@Composable
fun PetScreen(backProgress: Float = 0f, onBack: () -> Unit) {
    val ctx = LocalContext.current
    var tab by remember { mutableStateOf(0) }
    var find by remember { mutableStateOf(false) }
    var fq by remember { mutableStateOf("") }
    var lines by remember { mutableStateOf(PetLines.all()) }
    var draft by remember { mutableStateOf("") }
    var route by remember { mutableStateOf(PetGrant.route(ctx)) }
    var bal by remember { mutableStateOf("") }
    var tip by remember { mutableStateOf("") }
    var peakAt by remember { mutableStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            peakAt = System.currentTimeMillis()
            delay(30_000L)
        }
    }

    fun remark() {
        route = PetGrant.route(ctx)
    }

    fun applyGlobal(global: Boolean) {

        Cfg.petGlobal = global
        if (global) {
            if (Cfg.petOn && Pet.canShow(ctx)) {
                PetSvc.start(ctx)
                tip = ""
            } else if (Cfg.petOn) {
                tip = ctx.getString(R.string.pet_need_perm)
            } else {
                tip = ctx.getString(R.string.pet_off_hint)
            }
        } else {
            PetSvc.stop(ctx)
            Pet.hide()
        }
        remark()
    }

    fun applyOn(on: Boolean) {
        Cfg.petOn = on
        if (!on) {
            PetSvc.stop(ctx)
            Pet.hide()
            tip = ""
            remark()
            return
        }
        if (Cfg.petGlobal) {
            if (Pet.canShow(ctx)) {
                PetSvc.start(ctx)
                tip = ""
            } else {
                tip = ctx.getString(R.string.pet_need_perm)
            }
        } else {

            tip = ""
        }
        petVer.value++
        remark()
    }

    val (pageTop, pageBottom) = backdropPageInset()

    val bgDensity = LocalDensity.current
    val pageBackdrop = rememberLayerBackdrop {
        drawRect(BgGray)

        drawPageBg(bgDensity, offsetY = -pageTop, fullHeight = size.height + pageTop + pageBottom)
        drawContent()
    }

    val cardBackdrop = rememberLayerBackdrop {
        drawRect(BgGray)
        drawContent()
    }

    Box(
        Modifier.fillMaxSize()
            .graphicsLayer {
                translationX = size.width * 0.22f * backProgress
                scaleX = 1f - 0.05f * backProgress
                scaleY = 1f - 0.05f * backProgress
                alpha = (1f - 0.55f * backProgress).coerceIn(0f, 1f)
            }
            .pageBg()
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        Box(Modifier.fillMaxSize().layerBackdrop(cardBackdrop).pageBg())
        ProvideCardBackdrop(cardBackdrop) {
            Column(Modifier.fillMaxSize().glassPageLayer(pageBackdrop)) {
                Row(
                    Modifier.fillMaxWidth()
                        .padding(start = 18.dp, end = 10.dp, top = 8.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        stringResource(R.string.pet_pg_t),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (find) stringResource(R.string.pet_pg_t)
                        else stringResource(PetTabs[tab].labelRes),
                        fontSize = 12.sp,
                        color = TextSecondary,
                    )
                    Spacer(Modifier.weight(1f))
                    Box(
                        Modifier.liquidBg(
                                RoundedCornerShape(9.dp),
                                tint = if (find) AccentBlueSoft else SurfaceWhite,
                            )
                            .tap {
                                find = !find
                                fq = ""
                            }
                            .padding(8.dp),
                    ) {
                        Icon(
                            Icons.Filled.Search,
                            contentDescription = stringResource(R.string.pet_pg_search),
                            tint = if (find) AccentBlue else TextSecondary,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Row(
                        Modifier.liquidBg(RoundedCornerShape(9.dp), tint = AccentBlueSoft)
                            .tap { onBack() }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.pet_close),
                            tint = AccentBlue,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            stringResource(R.string.pet_close),
                            fontSize = 11.sp,
                            color = AccentBlue,
                        )
                    }
                }

                if (find) {
                    Row(
                        Modifier.fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, top = 4.dp)
                            .liquidBg(RoundedCornerShape(12.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Filled.Search,
                            contentDescription = null,
                            tint = TextSecondary,
                            modifier = Modifier.size(13.dp),
                        )
                        Spacer(Modifier.width(7.dp))
                        Box(Modifier.weight(1f)) {
                            if (fq.isEmpty()) {
                                Text(
                                    stringResource(R.string.pet_pg_search_sub),
                                    fontSize = 12.sp,
                                    color = TextSecondary,
                                )
                            }
                            BasicTextField(
                                value = fq,
                                onValueChange = { fq = it },
                                textStyle = TextStyle(fontSize = 12.sp, color = TextPrimary),
                                singleLine = true,
                                cursorBrush = SolidColor(AccentBlue),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }

                Column(
                    Modifier.fillMaxSize()
                        .verticalScroll(glassScrollState())
                        .padding(start = 16.dp, end = 16.dp, top = 4.dp),
                ) {
                    when {
                        find && fq.isNotBlank() -> {
                            val key = fq.trim()
                            val hits = PetIndex.filter {
                                ctx.getString(it.labelRes).contains(key, true)
                            }
                            if (hits.isEmpty()) {
                                Text(
                                    stringResource(R.string.pet_pg_none),
                                    fontSize = 12.sp,
                                    color = TextSecondary,
                                    modifier = Modifier.padding(vertical = 10.dp),
                                )
                            } else {
                                hits.forEach { e ->
                                    Row(
                                        Modifier.fillMaxWidth()
                                            .padding(vertical = 3.dp)
                                            .liquidBg(RoundedCornerShape(12.dp))
                                            .tap {
                                                tab = e.tab
                                                find = false
                                                fq = ""
                                            }
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            ctx.getString(e.labelRes),
                                            fontSize = 13.sp,
                                            color = TextPrimary,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Text(
                                            stringResource(PetTabs[e.tab].labelRes),
                                            fontSize = 10.sp,
                                            color = TextSecondary,
                                        )
                                    }
                                }
                            }
                        }
                        find ->
                            Text(
                                stringResource(R.string.pet_pg_search_sub),
                                fontSize = 11.sp,
                                color = TextSecondary,
                                modifier = Modifier.padding(vertical = 10.dp),
                            )
                        else ->
                            when (tab) {
                                0 ->
                                    PetHomeTab(
                                        onOn = { applyOn(it) },
                                        tip = tip,
                                    )
                                1 ->
                                    PetLookTab(
                                        onResetPos = {
                                            Cfg.petX = -1
                                            Cfg.petY = -1
                                            Pet.hide()
                                            if (Cfg.petOn && Cfg.petGlobal && Pet.canShow(ctx))
                                                PetSvc.start(ctx)
                                            tip = ""
                                        },
                                        tip = tip,
                                    )
                                2 -> PetFxTab()
                                3 -> {
                                    PetActTab(
                                        route = route,
                                        peakAt = peakAt,
                                        bal = bal,
                                        tip = tip,
                                        onBal = { bal = it },
                                        onTip = { tip = it },
                                        onApply = { applyGlobal(it) },
                                        onRemark = { remark() },
                                    )
                                    Spacer(Modifier.height(20.dp))
                                    PetLineTab(
                                        lines = lines,
                                        draft = draft,
                                        onDraft = { draft = it },
                                        onReload = { lines = PetLines.all() },
                                        onTip = { tip = it },
                                        tip = tip,
                                    )
                                    Spacer(Modifier.height(20.dp))
                                    PetPermTab(
                                        route = route,
                                        tip = tip,
                                        onTip = { tip = it },
                                        onRemark = { remark() },
                                    )
                                }
                                else -> PetAboutTab()
                            }
                    }

                    Spacer(Modifier.height(86.dp))
                }
            }
        }
        FloatTabBar(
            tabs = PetTabs,
            selected = tab,
            onSelect = { tab = it },
            modifier = Modifier.align(Alignment.BottomCenter),
            backdrop = pageBackdrop,
        )
    }
}

@Composable
private fun PetSlider(label: String, min: Int, max: Int, value: Int, onChange: (Int) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        GlassSlider(
            label,
            "",
            value.toFloat().coerceIn(min.toFloat(), max.toFloat()),
            min.toFloat()..max.toFloat(),
            step = 1f,
        ) {
            onChange(it.toInt().coerceIn(min, max))
            live()
        }
    }
}

private fun live() {
    Pet.applyLive()
    petVer.value++
}

@Composable
private fun PetHomeTab(onOn: (Boolean) -> Unit, tip: String) {
    SectionTitle(stringResource(R.string.pet_tab_home), stringResource(R.string.pet_home_sub))
    CardBox {
        CapSwitch(
            stringResource(R.string.pet_master),
            stringResource(if (Cfg.petOn) R.string.pet_master_on else R.string.pet_master_off),
            Cfg.petOn,
        ) {
            onOn(it)
        }
        if (tip.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(tip, fontSize = 10.sp, color = TextSecondary)
        }
    }
    Spacer(Modifier.height(10.dp))
    CardBox {
        Text(
            when {
                !Cfg.petOn -> stringResource(R.string.pet_state_hidden)
                Cfg.petGlobal -> stringResource(R.string.pet_global)
                else -> stringResource(R.string.pet_in_app)
            },
            fontSize = 11.sp,
            color = TextSecondary,
        )
    }

    Spacer(Modifier.height(14.dp))
    SectionTitle(stringResource(R.string.pet_role_t), null)
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var shop by remember { mutableStateOf(PetShop.cached(ctx)) }
    var busy by remember { mutableStateOf("") }
    var pct by remember { mutableFloatStateOf(0f) }
    var open by remember { mutableStateOf("") }
    var anims by remember { mutableStateOf<Map<String, List<PetShop.Anim>>>(emptyMap()) }
    var animBusy by remember { mutableStateOf("") }
    LaunchedEffect(Unit) { shop = PetShop.refresh(ctx) }

    val roleKey = Cfg.petRoleKey
    val builtinName =
        stringResource(
            when (roleKey) {
                Cfg.ROLE_DEFAULT -> R.string.pet_role_default
                Cfg.ROLE_2 -> R.string.pet_role_2
                else -> R.string.pet_role_1
            },
        )
    val packId = if (roleKey.startsWith("@")) "" else roleKey
    val curName =
        if (packId.isBlank()) builtinName else shop.firstOrNull { it.id == packId }?.name ?: packId
    CardBox {
        Text(
            stringResource(R.string.pet_now_using, curName),
            fontSize = 11.sp,
            color = TextSecondary,
        )
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            PolicyChip(stringResource(R.string.pet_role_default), roleKey == Cfg.ROLE_DEFAULT) {
                Cfg.petRoleKey = Cfg.ROLE_DEFAULT
                Cfg.petAnimId = ""
                live()
            }
            Spacer(Modifier.width(8.dp))
            PolicyChip(stringResource(R.string.pet_role_1), roleKey == Cfg.ROLE_1) {
                Cfg.petRoleKey = Cfg.ROLE_1
                Cfg.petAnimId = ""
                live()
            }
            Spacer(Modifier.width(8.dp))
            PolicyChip(stringResource(R.string.pet_role_2), roleKey == Cfg.ROLE_2) {
                Cfg.petRoleKey = Cfg.ROLE_2
                Cfg.petAnimId = ""
                live()
            }
        }
        if (shop.isEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.pet_role_more), fontSize = 11.sp, color = TextSecondary)
        }
        shop.forEach { item ->
            Spacer(Modifier.height(8.dp))
            val installed = PetShop.installed(ctx, item.id)
            val using = Cfg.petRoleKey == item.id
            val downloading = busy == item.id
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(
                    Modifier.weight(1f).tap(enabled = installed && busy.isBlank()) {
                        if (open == item.id) {
                            open = ""
                        } else {
                            open = item.id
                            if (anims[item.id] == null) {
                                anims = anims + (item.id to PetShop.allAnims(ctx, item.id))
                            }
                        }
                    },
                ) {
                    Text(
                        item.name,
                        fontSize = 12.sp,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        item.desc,
                        fontSize = 10.sp,
                        color = TextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (installed) {
                        Text(
                            stringResource(R.string.pet_anim_t) +
                                if (open == item.id) " ▴" else " ▾",
                            fontSize = 10.sp,
                            color = AccentBlue,
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                val label =
                    when {
                        using -> stringResource(R.string.pet_role_using)
                        downloading ->
                            stringResource(R.string.pet_role_dl) + " ${(pct * 100).toInt()}%"
                        installed -> stringResource(R.string.pet_role_use)
                        else -> stringResource(R.string.pet_role_get)
                    }
                Text(
                    label,
                    fontSize = 11.sp,
                    color = if (using) TextSecondary else AccentBlue,
                    modifier =
                        Modifier.liquidBg(
                                RoundedCornerShape(8.dp),
                                tint = AccentBlueSoft,
                                gate = 0.dp,
                            )
                            .tap(enabled = !using && busy.isBlank() && animBusy.isBlank()) {
                                if (installed) {
                                    Cfg.petRoleKey = item.id
                                    Cfg.petAnimId = ""
                                    live()
                                    if (open != item.id) {
                                        open = item.id
                                        if (anims[item.id] == null) {
                                            anims =
                                                anims + (item.id to PetShop.allAnims(ctx, item.id))
                                        }
                                    }
                                } else {
                                    busy = item.id
                                    pct = 0f
                                    scope.launch {
                                        val ok = PetShop.install(ctx, item) { p -> pct = p }
                                        if (ok) {
                                            Cfg.petRoleKey = item.id
                                            Cfg.petAnimId = ""
                                            live()
                                        }
                                        busy = ""
                                        pct = 0f
                                        shop = PetShop.cached(ctx)
                                        if (ok) {
                                            open = item.id
                                            anims =
                                                anims + (item.id to PetShop.allAnims(ctx, item.id))
                                        }
                                    }
                                }
                            }
                            .padding(horizontal = 9.dp, vertical = 5.dp),
                )
            }
            if (downloading) {
                Spacer(Modifier.height(4.dp))
                PetProgress(pct)
            }

            if (installed && open == item.id) {
                val list = anims[item.id].orEmpty()
                val idle = list.firstOrNull { it.category.contains("待机") } ?: list.firstOrNull()
                list.forEach { a ->
                    val ready = PetShop.animReady(ctx, item.id, a)
                    val playing =
                        using && (Cfg.petAnimId == a.id || (Cfg.petAnimId.isBlank() && a == idle))
                    val animLabel =
                        when {
                            playing -> stringResource(R.string.pet_anim_using)
                            animBusy == a.id ->
                                stringResource(R.string.pet_role_dl) + " ${(pct * 100).toInt()}%"
                            ready -> stringResource(R.string.pet_role_use)
                            else -> stringResource(R.string.pet_role_get)
                        }
                    Row(
                        Modifier.fillMaxWidth()
                            .tap(enabled = using && busy.isBlank() && animBusy.isBlank()) {
                                if (ready) {
                                    Cfg.petAnimId = a.id
                                    live()
                                } else {
                                    animBusy = a.id
                                    pct = 0f
                                    scope.launch {
                                        val f = PetShop.ensure(ctx, item, a) { p -> pct = p }
                                        animBusy = ""
                                        pct = 0f
                                        if (f != null) {
                                            Cfg.petAnimId = a.id
                                            live()
                                        }
                                    }
                                }
                            }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            a.name + " · " + a.category,
                            fontSize = 11.sp,
                            color = TextPrimary,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            animLabel,
                            fontSize = 10.sp,
                            color = if (playing) TextSecondary else AccentBlue,
                        )
                    }
                    if (animBusy == a.id) PetProgress(pct)
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        CapSwitch(
            stringResource(R.string.pet_anim_random),
            stringResource(R.string.pet_anim_random_sub),
            Cfg.petAnimRandom,
        ) {
            Cfg.petAnimRandom = it
            live()
        }
    }
}

@Composable
private fun PetProgress(pct: Float) {
    Box(
        Modifier.fillMaxWidth()
            .height(4.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(SurfaceMuted),
    ) {
        Box(
            Modifier.fillMaxWidth(pct.coerceIn(0f, 1f))
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(AccentBlue),
        )
    }
}

@Composable
private fun PetLookTab(onResetPos: () -> Unit, tip: String) {
    SectionTitle(stringResource(R.string.pet_tab_look), stringResource(R.string.pet_look_sub))
    CardBox {
        PetSlider(stringResource(R.string.pet_size, Cfg.petSize), 60, 260, Cfg.petSize) {
            Cfg.petSize = it
        }
        PetSlider(stringResource(R.string.pet_alpha, Cfg.petAlpha), 30, 100, Cfg.petAlpha) {
            Cfg.petAlpha = it
        }
        CapSwitch(stringResource(R.string.pet_flip), "", Cfg.petFlip) {
            Cfg.petFlip = it
            live()
        }

        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.pet_role_t),
                fontSize = 12.sp,
                color = TextPrimary,
                modifier = Modifier.weight(1f),
            )
            PolicyChip(
                stringResource(R.string.pet_role_default),
                Cfg.petRoleKey == Cfg.ROLE_DEFAULT,
            ) {
                Cfg.petRoleKey = Cfg.ROLE_DEFAULT
                live()
            }
            Spacer(Modifier.width(8.dp))
            PolicyChip(stringResource(R.string.pet_role_1), Cfg.petRoleKey == Cfg.ROLE_1) {
                Cfg.petRoleKey = Cfg.ROLE_1
                live()
            }
            Spacer(Modifier.width(8.dp))
            PolicyChip(stringResource(R.string.pet_role_2), Cfg.petRoleKey == Cfg.ROLE_2) {
                Cfg.petRoleKey = Cfg.ROLE_2
                live()
            }
        }
        CapSwitch(
            stringResource(R.string.pet_snap_t),
            stringResource(R.string.pet_snap_d),
            Cfg.petSnap,
        ) {
            Cfg.petSnap = it
            live()
        }
        CapSwitch(stringResource(R.string.pet_shadow), "", Cfg.petShadow) {
            Cfg.petShadow = it
            live()
        }
        CapSwitch(stringResource(R.string.pet_card), "", Cfg.petCard) {
            Cfg.petCard = it
            live()
        }
    }
    Spacer(Modifier.height(10.dp))
    CardBox {
        GhostButton(stringResource(R.string.pet_pos_reset)) { onResetPos() }
        if (tip.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(tip, fontSize = 10.sp, color = TextSecondary)
        }
    }
    Spacer(Modifier.height(14.dp))
    SectionTitle(stringResource(R.string.pet_bubble_w, Cfg.petBubbleW), null)
    CardBox {
        PetSlider(stringResource(R.string.pet_font, Cfg.petFont), 9, 20, Cfg.petFont) {
            Cfg.petFont = it
        }
        CapSwitch(stringResource(R.string.pet_font_bold), "", Cfg.petFontBold) {
            Cfg.petFontBold = it
            live()
        }
        PetSlider(stringResource(R.string.pet_bubble_w, Cfg.petBubbleW), 100, 320, Cfg.petBubbleW) {
            Cfg.petBubbleW = it
        }
        PetSlider(stringResource(R.string.pet_bubble_r, Cfg.petBubbleR), 0, 28, Cfg.petBubbleR) {
            Cfg.petBubbleR = it
        }
        CapSwitch(stringResource(R.string.pet_bubble_dark), "", Cfg.petBubbleDark) {
            Cfg.petBubbleDark = it
            live()
        }
        CapSwitch(stringResource(R.string.pet_bubble_stroke), "", Cfg.petBubbleStroke) {
            Cfg.petBubbleStroke = it
            live()
        }
        CapSwitch(stringResource(R.string.pet_bubble_tail), "", Cfg.petBubbleTail) {
            Cfg.petBubbleTail = it
            live()
        }
        CapSwitch(
            stringResource(R.string.pet_rua),
            stringResource(R.string.pet_rua_sub),
            Cfg.petRua,
        ) {
            Cfg.petRua = it
            live()
        }
    }
}

@Composable
private fun PetFxTab() {
    val ctx = LocalContext.current
    SectionTitle(stringResource(R.string.pet_tab_fx), stringResource(R.string.pet_fx_sub))
    CardBox {
        CapSwitch(stringResource(R.string.pet_float), "", Cfg.petFloat) {
            Cfg.petFloat = it
            live()
        }
        PetSlider(stringResource(R.string.pet_float_amp, Cfg.petFloatAmp), 0, 24, Cfg.petFloatAmp) {
            Cfg.petFloatAmp = it
        }
        PetSlider(
            stringResource(R.string.pet_float_ms, Cfg.petFloatMs),
            400,
            4000,
            Cfg.petFloatMs,
        ) {
            Cfg.petFloatMs = it
        }
    }
    Spacer(Modifier.height(10.dp))
    CardBox {
        CapSwitch(stringResource(R.string.pet_swim), "", Cfg.petSwim) {
            Cfg.petSwim = it
            live()
        }
        PetSlider(
            stringResource(R.string.pet_swim_speed, Cfg.petSwimSpeed),
            10,
            200,
            Cfg.petSwimSpeed,
        ) {
            Cfg.petSwimSpeed = it
        }
        CapSwitch(stringResource(R.string.pet_swim_bounce), "", Cfg.petSwimBounce) {
            Cfg.petSwimBounce = it
            live()
        }
    }
    Spacer(Modifier.height(10.dp))
    CardBox {
        CapSwitch(stringResource(R.string.pet_bounce), "", Cfg.petBounce) {
            Cfg.petBounce = it
            live()
        }
        PetSlider(
            stringResource(R.string.pet_bounce_pct, Cfg.petBouncePct),
            0,
            30,
            Cfg.petBouncePct,
        ) {
            Cfg.petBouncePct = it
        }
        GhostButton(stringResource(R.string.pet_test)) {
            val vol = if (Cfg.petSound) Cfg.petSoundVol / 100f else 0f
            PetSound.press(ctx, Cfg.petSoundSet, vol)
            PetSound.release(ctx, Cfg.petSoundSet, vol)
            Pet.sayNow(ctx)
        }
    }
}

@Composable
private fun PetLineTab(
    lines: List<String>,
    draft: String,
    onDraft: (String) -> Unit,
    onReload: () -> Unit,
    onTip: (String) -> Unit,
    tip: String,
) {
    val ctx = LocalContext.current
    SectionTitle(stringResource(R.string.pet_tab_line), stringResource(R.string.pet_line_sub))
    CardBox {
        CapSwitch(stringResource(R.string.pet_talk), "", Cfg.petTalk) { Cfg.petTalk = it }
        CapSwitch(
            stringResource(R.string.pet_tap_adv),
            stringResource(R.string.pet_tap_adv_sub),
            Cfg.petTapAdvance,
        ) {
            Cfg.petTapAdvance = it
        }
        PetSlider(
            stringResource(R.string.pet_bubble_ms, Cfg.petBubbleMs),
            800,
            8000,
            Cfg.petBubbleMs,
        ) {
            Cfg.petBubbleMs = it
        }
        PetSlider(stringResource(R.string.pet_timed, Cfg.petTimedPct), 0, 100, Cfg.petTimedPct) {
            Cfg.petTimedPct = it
        }
    }
    Spacer(Modifier.height(14.dp))
    SectionTitle(stringResource(R.string.pet_lines, lines.size), null)
    lines.forEach { one ->
        Spacer(Modifier.height(6.dp))
        Row(
            Modifier.fillMaxWidth()
                .liquidBg(RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                one,
                fontSize = Cfg.petFont.sp,
                color = TextPrimary,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                stringResource(R.string.pet_line_del),
                fontSize = 11.sp,
                color = TextSecondary,
                modifier =
                    Modifier.liquidBg(RoundedCornerShape(8.dp), tint = AccentBlueSoft)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                        .tap {
                            PetLines.save(lines.filterNot { it == one })
                            onReload()
                        },
            )
        }
    }
    Spacer(Modifier.height(8.dp))
    Field(
        label = "",
        value = draft,
        onValueChange = onDraft,
        placeholder = stringResource(R.string.pet_line_new),
    )
    Spacer(Modifier.height(8.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
        GhostButton(stringResource(R.string.pet_line_add)) {
            val t = draft.trim()
            if (t.isNotEmpty()) {
                PetLines.save(PetLines.all() + t)
                onDraft("")
                onTip("")
                onReload()
            }
        }
        Spacer(Modifier.width(8.dp))
        GhostButton(stringResource(R.string.pet_import)) {
            val src = File(Environment.getExternalStorageDirectory(), "Download/台词.txt")
            val n = PetLines.import(src)
            onTip(
                if (n > 0) ctx.getString(R.string.pet_import_ok, n)
                else ctx.getString(R.string.pet_import_fail),
            )
            onReload()
        }
    }
    if (tip.isNotBlank()) {
        Spacer(Modifier.height(6.dp))
        Text(tip, fontSize = 10.sp, color = TextSecondary)
    }
    Spacer(Modifier.height(6.dp))
    Text(
        stringResource(R.string.pet_lines_path, PetLines.path()),
        fontSize = 9.sp,
        color = TextSecondary,
    )
}

@Composable
private fun PetActTab(
    route: PetGrant.Route,
    peakAt: Long,
    bal: String,
    tip: String,
    onBal: (String) -> Unit,
    onTip: (String) -> Unit,
    onApply: (Boolean) -> Unit,
    onRemark: () -> Unit,
) {
    val ctx = LocalContext.current
    SectionTitle(stringResource(R.string.pet_tab_act), stringResource(R.string.pet_act_sub))
    CardBox {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            PolicyChip(stringResource(R.string.pet_in_app), !Cfg.petGlobal) { onApply(false) }
            Spacer(Modifier.width(8.dp))
            PolicyChip(stringResource(R.string.pet_global), Cfg.petGlobal) { onApply(true) }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            when (route) {
                PetGrant.Route.A11Y -> stringResource(R.string.pet_route_a11y)
                PetGrant.Route.MANUAL -> stringResource(R.string.pet_route_manual)
                PetGrant.Route.NONE -> stringResource(R.string.pet_route_none)
            },
            fontSize = 11.sp,
            color = if (route == PetGrant.Route.NONE) TextSecondary else PetOffGreen,
        )
    }
    Spacer(Modifier.height(10.dp))
    CardBox {
        CapSwitch(
            stringResource(R.string.pet_dbl_bal),
            stringResource(R.string.pet_dbl_bal_sub),
            Cfg.petDblBal,
        ) {
            Cfg.petDblBal = it
        }
        CapSwitch(
            stringResource(R.string.pet_sound),
            stringResource(R.string.pet_sound_sub),
            Cfg.petSound,
        ) {
            Cfg.petSound = it
        }
        PetSlider(
            stringResource(R.string.pet_sound_vol, Cfg.petSoundVol),
            20,
            100,
            Cfg.petSoundVol,
        ) {
            Cfg.petSoundVol = it
        }

        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.pet_sound_set),
                fontSize = 12.sp,
                color = TextPrimary,
                modifier = Modifier.weight(1f),
            )
            PolicyChip(stringResource(R.string.pet_sound_duck), Cfg.petSoundSet == "duck") {
                Cfg.petSoundSet = "duck"
            }
            Spacer(Modifier.width(8.dp))
            PolicyChip(stringResource(R.string.pet_sound_fx1), Cfg.petSoundSet == "fx1") {
                Cfg.petSoundSet = "fx1"
            }
        }
        CapSwitch(
            stringResource(R.string.pet_ask_sound),
            stringResource(R.string.pet_ask_sound_sub),
            Cfg.petAskSound,
        ) {
            Cfg.petAskSound = it
        }
        CapSwitch(
            stringResource(R.string.pet_approve_sound),
            stringResource(R.string.pet_approve_sound_sub),
            Cfg.petApproveSound,
        ) {
            Cfg.petApproveSound = it
        }
    }
    Spacer(Modifier.height(10.dp))

    CardBox {
        CapSwitch(
            stringResource(R.string.pet_cost_t),
            stringResource(R.string.pet_cost_d),
            Cfg.petCost,
        ) {
            Cfg.petCost = it
        }
        PetSlider(
            stringResource(R.string.pet_budget_t, Cfg.petBudget.toInt()),
            0,
            200,
            Cfg.petBudget.toInt(),
        ) {
            Cfg.petBudget = it.toFloat()
        }
        if (Cfg.petBudget <= 0f) {
            Text(stringResource(R.string.pet_budget_d), fontSize = 10.sp, color = TextSecondary)
        }
        PetSlider(
            stringResource(R.string.pet_alert_t, Cfg.petAlert.toInt()),
            0,
            500,
            Cfg.petAlert.toInt(),
        ) {
            Cfg.petAlert = it.toFloat()
        }
        if (Cfg.petAlert <= 0f) {
            Text(stringResource(R.string.pet_alert_d), fontSize = 10.sp, color = TextSecondary)
        }
    }
    Spacer(Modifier.height(10.dp))
    CardBox {
        val off = PeakHours.offPeak(peakAt)
        Text(
            stringResource(if (off) R.string.pet_offpeak else R.string.pet_peak),
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold,
            color = if (off) PetOffGreen else PetPeakRed,
        )
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            GhostButton(stringResource(R.string.pet_bal)) {
                onBal("")

                val (base, key) = PetBalance.creds()
                if (key.isBlank()) {
                    onTip(ctx.getString(R.string.pet_no_key))
                } else {
                    onBal(ctx.getString(R.string.pet_bal_wait))
                    if (PetBalance.vendor(base)?.kind == "quota") {

                        PetBalance.fetchQuotaAsync(base, key) { qr ->
                            onBal(
                                if (!qr.ok || qr.text.isBlank())
                                    ctx.getString(R.string.pet_quota_fail)
                                else ctx.getString(R.string.pet_quota_say, qr.text),
                            )
                        }
                    } else {
                        PetBalance.fetchAsync(base, key) { t ->
                            onBal(
                                if (t.isBlank()) ctx.getString(R.string.pet_bal_fail)
                                else ctx.getString(R.string.pet_bal_say, t),
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.width(10.dp))
            Text(
                bal.ifBlank { "—" },
                fontSize = 13.sp,
                color = TextPrimary,
                fontWeight = FontWeight.SemiBold,
            )
        }

        val vendor = runCatching { PetBalance.vendor(PetBalance.creds().first) }.getOrNull()
        if (vendor != null) {
            Spacer(Modifier.height(4.dp))
            Text(vendor.name, fontSize = 10.sp, color = TextSecondary)
        }
        if (tip.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(tip, fontSize = 10.sp, color = TextSecondary)
        }
    }
}

@Composable
private fun PetPermTab(
    route: PetGrant.Route,
    tip: String,
    onTip: (String) -> Unit,
    onRemark: () -> Unit,
) {
    val ctx = LocalContext.current
    SectionTitle(stringResource(R.string.pet_tab_perm), stringResource(R.string.pet_perm_sub))
    CardBox {
        Text(
            when (route) {
                PetGrant.Route.A11Y -> stringResource(R.string.pet_route_a11y)
                PetGrant.Route.MANUAL -> stringResource(R.string.pet_route_manual)
                PetGrant.Route.NONE -> stringResource(R.string.pet_route_none)
            },
            fontSize = 12.sp,
            color = if (route == PetGrant.Route.NONE) TextSecondary else PetOffGreen,
        )
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            GhostButton(stringResource(R.string.pet_perm_auto)) {
                PetGrant.grant(ctx) { r ->
                    onTip(
                        if (r.ok) ctx.getString(R.string.pet_grant_ok, r.route)
                        else ctx.getString(R.string.pet_grant_fail),
                    )
                    onRemark()
                    if (r.ok && Cfg.petGlobal) PetSvc.start(ctx)
                }
            }
            Spacer(Modifier.width(8.dp))
            GhostButton(stringResource(R.string.pet_perm_go)) { PetGrant.openOverlaySetting(ctx) }
        }
        if (tip.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(tip, fontSize = 10.sp, color = TextSecondary)
        }
    }
    Spacer(Modifier.height(10.dp))
    CardBox {
        Text(stringResource(R.string.pet_perm_fgs), fontSize = 12.sp, color = TextPrimary)
        Spacer(Modifier.height(4.dp))
        Text(stringResource(R.string.pet_perm_fgs_sub), fontSize = 11.sp, color = TextSecondary)
    }
}

@Composable
private fun PetAboutTab() {
    val ctx = LocalContext.current
    SectionTitle(stringResource(R.string.pet_ab_what_t), null)
    CardBox {
        Text(stringResource(R.string.pet_ab_what_d), fontSize = 12.sp, color = TextSecondary)
    }
    Spacer(Modifier.height(14.dp))
    SectionTitle(stringResource(R.string.pet_ab_libs_t), null)

    PetLinkCard(
        name = "DSH-whale-pet-android",
        url = PET_WHALE_URL,
        note = "MIT License",
        ctx = ctx,
    )
    Spacer(Modifier.height(8.dp))
    PetLinkCard(
        name = "DeepSeek-Balance-Whale-Widget",
        url = PET_WIDGET_URL,
        note = "Open source widget",
        ctx = ctx,
    )
}

private const val PET_WHALE_URL = "https://github.com/Dp-Holo/DSH-whale-pet-android"

private const val PET_WIDGET_URL = "https://github.com/MeteorNOX/DeepSeek-Balance-Whale-Widget"

@Composable
private fun PetLinkCard(name: String, url: String, note: String, ctx: android.content.Context) {
    Column(
        Modifier.fillMaxWidth()
            .liquidBg(RoundedCornerShape(12.dp))
            .tap { openUrl(ctx, url) }
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Text(name, fontSize = 13.sp, color = TextPrimary, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(3.dp))
        Text(
            url,
            fontSize = 10.5.sp,
            color = AccentBlue,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (note.isNotBlank()) {
            Spacer(Modifier.height(3.dp))
            Text(note, fontSize = 10.sp, color = TextSecondary)
        }
    }
}
