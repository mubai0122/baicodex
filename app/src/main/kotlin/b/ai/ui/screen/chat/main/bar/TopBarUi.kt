/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:20
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.screen.chat.main.bar

import android.content.Context
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.R
import b.ai.ui.widget.base.IcShield
import b.ai.ui.widget.base.IcChat
import b.ai.agent.persona.Personas
import b.ai.agent.run.Agent
import b.ai.core.cfg.app.Cfg
import b.ai.core.data.card.Cards
import b.ai.core.data.profile.Profiles
import b.ai.core.plugin.skill.Providers
import b.ai.ui.glass.panel.GlassPanel
import b.ai.ui.glass.fx.liquidBg
import b.ai.ui.input.SheetHead
import b.ai.ui.input.SheetShell
import b.ai.ui.screen.chat.at.*
import b.ai.ui.screen.chat.dialog.*
import b.ai.ui.screen.chat.list.*
import b.ai.ui.screen.chat.list.diff.*
import b.ai.ui.screen.chat.list.fold.*
import b.ai.ui.screen.chat.sheet.*
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.AccentBlueSoft
import b.ai.ui.theme.SurfaceMuted
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.widget.base.AvatarView
import b.ai.ui.widget.kit.BrandIcon
import b.ai.ui.widget.base.GhostButton
import b.ai.ui.widget.base.IcCode
import b.ai.ui.widget.base.IcCube
import b.ai.ui.widget.base.IcGrid
import b.ai.ui.widget.base.IcLayers
import b.ai.ui.widget.base.IcSearch
import b.ai.ui.widget.base.IcTap
import b.ai.ui.widget.base.IcTrain
import b.ai.ui.widget.base.tap
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.basic.Icon as MiuixIcon
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassPopupAnchor
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.glass.glassPopupAnchor
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.glass.More
import top.yukonga.miuix.kmp.icon.glass.Sidebar
import top.yukonga.miuix.kmp.theme.MiuixTheme
import b.ai.ui.screen.chat.main.input.CtxRing

internal const val DrawerKeyScale = 0.78f

internal val DrawerKeySize = GlassTopAppBarDefaults.ButtonSize * DrawerKeyScale

internal val DrawerKeyIconSize = 28.dp * DrawerKeyScale

internal val DrawerKeyHitSize = 56.dp * DrawerKeyScale

// The name slot used to ellipsis on its width alone, about twenty characters at 10sp
internal const val ModelNameMaxChars = 40

// Doubled width so the character threshold above is what actually decides the cut
internal val ModelNameMaxWidth = 108.dp * 2

internal fun shortModelLabel(model: String): String {
    val head = model.substringBefore("-").trim()
    return if (head.isEmpty()) model.trim() else head
}

// Explicit ellipsis threshold so the visible length no longer depends on the pixel width
internal fun clipModelName(model: String, max: Int = ModelNameMaxChars): String {
    val t = model.trim()
    return if (t.length <= max) t else t.take(max) + "…"
}

internal fun ringOnInputBar(minimalInput: Boolean, minimalBar: Boolean): Boolean =
    minimalInput && !minimalBar

internal const val ChipScale = 1.2f

internal val ChipAvatarSize = 14.dp * ChipScale

internal val ChipBrandSize = 13.dp * ChipScale

internal val ChipRingSize = 14.dp * ChipScale

internal val ChipRingHitSize = 22.dp * ChipScale

@Composable
private fun ChipDivider() {
    Text(
        "|",
        fontSize = 10.sp,
        color = TextSecondary.copy(alpha = 0.4f),
        modifier = Modifier.padding(horizontal = 7.dp),
    )
}

@Composable
internal fun TopBar(
    modifier: Modifier = Modifier,
    onOpenDrawer: () -> Unit,
    onPersona: () -> Unit,
    onPersonaPos: (Rect) -> Unit,
    personaAnchor: GlassPopupAnchor? = null,
    menuAnchor: GlassPopupAnchor? = null,
    onOpenMenu: () -> Unit = {},
    onOpenCtx: () -> Unit,
    onCtxPos: (Int, Int) -> Unit,
    ctxTok: Int,
    ctxFreshCount: Int,
    ctxFreshTok: Int,
    minimal: Boolean = false,
    backdrop: Backdrop? = null,
    emptyChat: Boolean = false,
    privOn: Boolean = false,
    tempNote: Boolean = false,
    onTogglePriv: () -> Unit = {},
) {
    var rightW by remember { mutableIntStateOf(0) }
    val den = LocalDensity.current
    val scrDp = LocalConfiguration.current.screenWidthDp.dp
    val maxSide = (scrDp / 2 - 40.dp).coerceAtLeast(0.dp)
    val sidePad = with(den) { rightW.toDp() }.coerceAtMost(maxSide)
    Box(
        modifier.fillMaxWidth().heightIn(min = 60.dp),
    ) {
        Row(
            modifier =
                Modifier.align(Alignment.CenterEnd).padding(end = 12.dp).onSizeChanged {
                    rightW = it.width + with(den) { 12.dp.toPx() }.toInt()
                },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (!minimal) {
                CtxRing(tokens = ctxTok, budget = Cfg.ctxTokenBudget, onPos = onCtxPos) {
                    onOpenCtx()
                }
                Spacer(Modifier.width(8.dp))
            }

            val glyph = topBarGlyph(emptyChat, privOn)
            TopBarGlassButton(
                icon = MiuixIcons.Glass.More,
                contentDescription =
                    when (glyph) {
                        TopBarGlyph.More -> stringResource(R.string.top_menu_more)
                        TopBarGlyph.Chat -> stringResource(R.string.priv_temp_enter)
                        TopBarGlyph.Priv -> stringResource(R.string.priv_temp_exit)
                    },
                backdrop = backdrop,
                glyph = glyph,
                onClick = { if (topBarKeyOpensMenu(glyph)) onOpenMenu() else onTogglePriv() },
                hitSize = DrawerKeyHitSize,
                size = DrawerKeySize,
                iconSize = DrawerKeyIconSize,
                modifier =
                    Modifier.then(
                        if (menuAnchor != null) {
                            Modifier.glassPopupAnchor(menuAnchor, cornerRadius = DrawerKeySize / 2)
                        } else Modifier,
                    ),
            )
        }
        TopBarGlassButton(
            icon = MiuixIcons.Glass.Sidebar,
            contentDescription = stringResource(R.string.new_ui_action_conversation_history),
            backdrop = backdrop,
            onClick = onOpenDrawer,
            modifier = Modifier.align(Alignment.CenterStart).padding(start = 2.dp),
            hitSize = DrawerKeyHitSize,
            size = DrawerKeySize,
            iconSize = DrawerKeyIconSize,
        )
        Column(
            modifier =
                Modifier.align(Alignment.Center)
                    .fillMaxWidth()
                    .padding(horizontal = sidePad)
                    .offset(y = (-3).dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                Agent.sessionTitle.ifBlank { stringResource(R.string.ag_new_session) },
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 180.dp),
            )
            // The temporary notice sits between the title and the persona chip row
            if (tempNote) {
                Text(
                    stringResource(R.string.priv_temp_sub),
                    fontSize = 9.sp,
                    lineHeight = 11.sp,
                    color = TextSecondary,
                    textAlign = TextAlign.Center,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 210.dp),
                )
            }
            run {
                Spacer(Modifier.height(2.dp))
                val role = Personas.current()
                val prof = Profiles.list.firstOrNull { it.id == Cfg.profileId }
                val prov = prof?.let { Providers.byId(it.providerId) }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier =
                            Modifier.then(
                                    if (personaAnchor != null)
                                        Modifier.glassPopupAnchor(
                                            personaAnchor,
                                            cornerRadius = 10.dp,
                                        )
                                    else Modifier,
                                )
                                .onGloballyPositioned { onPersonaPos(it.boundsInRoot()) }
                                .tap { onPersona() }
                                .padding(horizontal = 2.dp),
                    ) {
                        AvatarView(role?.avatar.orEmpty(), ChipAvatarSize, TextSecondary)
                        Spacer(Modifier.width(4.dp))
                        Text(
                            role?.let { Personas.displayName(it) }?.takeIf { it.isNotBlank() }
                                ?: stringResource(R.string.cs_default_persona),
                            fontSize = 10.sp,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 96.dp),
                        )
                    }
                    ChipDivider()
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        BrandIcon(
                            id = prof?.providerId.orEmpty(),
                            baseUrl = prof?.baseUrl.orEmpty(),
                            name = prov?.name.orEmpty(),
                            side = ChipBrandSize,
                            hint = Cfg.model,
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            if (Cfg.model.isBlank()) stringResource(R.string.ms_no_model)
                            else
                                clipModelName(
                                    if (minimal) shortModelLabel(Cfg.model) else Cfg.model
                                ),
                            fontSize = 10.sp,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = ModelNameMaxWidth),
                        )
                    }

                    if (minimal) {
                        ChipDivider()

                        CtxRing(
                            tokens = ctxTok,
                            budget = Cfg.ctxTokenBudget,
                            onPos = onCtxPos,
                            ringDp = ChipRingSize,
                            hitDp = ChipRingHitSize,
                        ) {
                            onOpenCtx()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TopBarGlassButton(
    icon: ImageVector,
    contentDescription: String?,
    glyph: TopBarGlyph = TopBarGlyph.More,
    backdrop: Backdrop?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    hitSize: Dp = 0.dp,
    size: Dp = GlassTopAppBarDefaults.ButtonSize,
    iconSize: Dp = 28.dp,
) {
    val body: @Composable () -> Unit = {
        GlassIconButton(
            onClick = onClick,
            backdrop = backdrop,
            size = size,
            modifier =
                Modifier.graphicsLayer {
                        scaleX = 1.04f
                        scaleY = 1.04f
                    }
                    .shadow(elevation = 8.dp, shape = CircleShape, clip = false),
        ) {
            when (glyph) {
                TopBarGlyph.More ->
                    MiuixIcon(
                        imageVector = icon,
                        contentDescription = contentDescription,
                        modifier = Modifier.size(iconSize),
                        tint = MiuixTheme.colorScheme.onSurface,
                    )
                TopBarGlyph.Chat -> IcChat(MiuixTheme.colorScheme.onSurface, iconSize)
                TopBarGlyph.Priv -> IcShield(MiuixTheme.colorScheme.onSurface, iconSize)
            }
        }
    }
    if (hitSize > 0.dp) {
        Box(
            modifier.size(hitSize).clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            body()
        }
    } else {
        Box(modifier) { body() }
    }
}

@Composable
internal fun PersonaPanel(onClose: () -> Unit, onManage: () -> Unit) {
    SheetShell {
        SheetHead(stringResource(R.string.cs_persona_title), onClose)
        PersonaPickRow(
            avatar = "",
            name = stringResource(R.string.cs_default_persona),
            selected = Cfg.personaId.isBlank(),
        ) {
            Agent.setPersona("")
        }
        Personas.list.forEach { p ->
            PersonaPickRow(
                avatar = p.avatar,
                name =
                    Personas.displayName(p).ifBlank { stringResource(R.string.cs_persona_unnamed) },
                selected = Cfg.personaId == p.id,
            ) {
                Agent.setPersona(p.id)
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            GhostButton(
                stringResource(R.string.cs_persona_manage),
                modifier = Modifier.height(38.dp),
            ) {
                onManage()
            }
            Spacer(Modifier.width(8.dp))
            Text(
                stringResource(R.string.cs_persona_manage_sub),
                fontSize = 10.sp,
                color = TextSecondary,
            )
        }
    }
}

@Composable
private fun PersonaPickRow(avatar: String, name: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier =
            Modifier.fillMaxWidth()
                .padding(vertical = 4.dp)
                .liquidBg(
                    RoundedCornerShape(12.dp),
                    tint = if (selected) AccentBlueSoft else SurfaceMuted,
                    gate = 0.dp,
                )
                .then(
                    if (selected) Modifier.border(1.dp, AccentBlue, RoundedCornerShape(12.dp))
                    else Modifier,
                )
                .tap { onClick() }
                .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AvatarView(avatar, 26.dp, TextSecondary)
        Spacer(Modifier.width(10.dp))
        Text(
            name,
            fontSize = 14.sp,
            color = TextPrimary,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (selected) Text("✓", fontSize = 14.sp, color = AccentBlue)
    }
}

internal fun greetingPool(ctx: Context, h: Int, m: Int): List<String> =
    when {
        h >= 23 || h < 4 || (h == 4 && m < 30) ->
            listOf(
                ctx.getString(R.string.cs_greet_n1),
                ctx.getString(R.string.cs_greet_n2),
                ctx.getString(R.string.cs_greet_n3),
            )
        h == 6 ->
            listOf(
                ctx.getString(R.string.cs_greet_a1),
                ctx.getString(R.string.cs_greet_a2),
            )
        else ->
            listOf(
                ctx.getString(R.string.cs_greet_g1),
                ctx.getString(R.string.cs_greet_g2),
                ctx.getString(R.string.cs_greet_g3),
                ctx.getString(R.string.cs_greet_g4),
                ctx.getString(R.string.cs_greet_g5),
                ctx.getString(R.string.cs_greet_g6),
                ctx.getString(R.string.cs_greet_g7),
            )
    }

@Composable
internal fun EmptyState(
    modifier: Modifier = Modifier,
    onPick: (String) -> Unit,
) {
    if (Cfg.uiMinimalHome) {
        MinimalHome(modifier = modifier)
        return
    }
    val hint = stringResource(R.string.cs_empty_tip)
    var typed by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        typed = 0
        for (i in 1..hint.length) {
            typed = i
            kotlinx.coroutines.delay(100L)
        }
    }
    var flying by remember { mutableStateOf(false) }
    LaunchedEffect(typed) { if (typed >= hint.length) flying = true }

    Column(
        modifier.fillMaxWidth().padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        val cal = java.util.Calendar.getInstance()
        val pool =
            greetingPool(
                LocalContext.current,
                cal.get(java.util.Calendar.HOUR_OF_DAY),
                cal.get(java.util.Calendar.MINUTE),
            )
        val greeting = remember(pool) { pool.random() }
        Text(
            greeting,
            fontSize = 20.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary,
            modifier = Modifier.padding(horizontal = 8.dp),
        )
        Spacer(Modifier.height(6.dp))
        Text(
            hint.take(typed) + if (typed < hint.length) "▌" else "",
            fontSize = 12.sp,
            color = TextSecondary,
            modifier = Modifier.padding(horizontal = 8.dp),
        )
        Spacer(Modifier.height(14.dp))
        Cards.all.chunked(2).forEachIndexed { rowIdx, row ->
            Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                row.forEachIndexed { i, c ->
                    FeatureTile(
                        icon = c.icon,
                        title = stringResource(c.titleRes),
                        desc = stringResource(c.descRes),
                        index = rowIdx * 2 + i,
                        show = flying,
                        modifier = Modifier.weight(1f),
                    ) {
                        onPick(c.prompt)
                    }
                    Spacer(Modifier.width(6.dp))
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

private val HOME_PAIRS: List<Pair<Int, Int>> =
    listOf(
        R.string.cs_home_1a to R.string.cs_home_1b,
        R.string.cs_home_2a to R.string.cs_home_2b,
        R.string.cs_home_3a to R.string.cs_home_3b,
        R.string.cs_home_4a to R.string.cs_home_4b,
        R.string.cs_home_5a to R.string.cs_home_5b,
    )

@Composable
private fun MinimalHome(
    modifier: Modifier = Modifier,
) {
    val pair = remember { HOME_PAIRS.random() }
    val lineA = stringResource(pair.first)
    val lineB = stringResource(pair.second)
    Box(
        modifier.fillMaxSize().padding(horizontal = 28.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                lineA,
                fontSize = 28.sp,
                lineHeight = 36.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                lineB,
                fontSize = 18.sp,
                lineHeight = 26.sp,
                fontWeight = FontWeight.Normal,
                color = TextSecondary,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
internal fun FeatureTile(
    icon: String,
    title: String,
    desc: String,
    index: Int = 0,
    show: Boolean = true,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    var go by remember { mutableStateOf(false) }
    LaunchedEffect(show) {
        if (!show) return@LaunchedEffect
        kotlinx.coroutines.delay(index * 80L)
        go = true
    }
    val p by
        animateFloatAsState(
            targetValue = if (go) 1f else 0f,
            animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
            label = "tileIn$index",
        )
    GlassPanel(
        modifier =
            modifier.graphicsLayer {
                alpha = p
                translationY = (1f - p) * 32.dp.toPx()
                val s = 0.92f + 0.08f * p
                scaleX = s
                scaleY = s
            },
        corner = 14.dp,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 11.dp),
        onClick = onClick,
    ) {
        Box(Modifier.height(22.dp), contentAlignment = Alignment.CenterStart) {
            CardGlyph(icon, AccentBlue)
        }
        Spacer(Modifier.height(4.dp))
        Text(
            title,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = TextPrimary,
            maxLines = 1,
        )
        Text(desc, fontSize = 10.sp, color = TextSecondary, maxLines = 1)
    }
}

@Composable
internal fun CardGlyph(icon: String, color: Color) {
    when (icon) {
        "cube" -> IcCube(color)
        "search" -> IcSearch(color, side = 20.dp)
        "layers" -> IcLayers(color)
        "train" -> IcTrain(color)
        "tap" -> IcTap(color)
        "code" -> IcCode(color, side = 20.dp)
        else -> IcGrid(color, side = 20.dp)
    }
}