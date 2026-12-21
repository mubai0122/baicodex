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

package b.ai.ui.screen.chat.main

import b.ai.ui.screen.chat.at.*
import b.ai.ui.screen.chat.dialog.*
import b.ai.ui.screen.chat.list.*
import b.ai.ui.screen.chat.sheet.*
import b.ai.ui.widget.longPress
import b.ai.ui.widget.tapLong
import b.ai.ui.dialog.HostInOverlay
import b.ai.ui.glass.CardBackdropHolder
import b.ai.ui.glass.GlassPanel
import b.ai.ui.glass.LocalCardBackdrop
import b.ai.ui.glass.TactileChip
import b.ai.ui.glass.TactileCircle
import b.ai.ui.input.CfgPanel
import b.ai.ui.input.ModelPanel
import b.ai.ui.input.SheetHead
import b.ai.ui.input.SheetShell
import b.ai.ui.input.SkillPanel
import b.ai.ui.input.TagPanel
import b.ai.ui.screen.pet.ModelIntroDialog
import b.ai.ui.screen.pet.PetInApp
import b.ai.ui.screen.settings.perm.A11yPermDialog

import b.ai.ui.widget.AvatarView
import b.ai.ui.widget.BrandIcon
import b.ai.ui.widget.ChoiceRow
import b.ai.ui.widget.FileChips
import b.ai.ui.widget.GhostButton
import b.ai.ui.widget.IcBack
import b.ai.ui.widget.IcClose
import b.ai.ui.widget.IcCode
import b.ai.ui.widget.IcCopy
import b.ai.ui.widget.IcCube
import b.ai.ui.widget.IcExpand
import b.ai.ui.widget.IcWand
import b.ai.ui.widget.IcGrid
import b.ai.ui.widget.IcLayers
import b.ai.ui.widget.IcMenu
import b.ai.ui.widget.IcKeyboard
import b.ai.ui.widget.EdgeGlow
import b.ai.ui.widget.IcMic
import b.ai.ui.widget.IcPencil
import b.ai.ui.widget.IcPlus
import b.ai.ui.widget.IcSearch
import b.ai.ui.widget.IcSend
import b.ai.ui.widget.IcSpark
import b.ai.ui.widget.IcWandToCheck
import b.ai.ui.widget.IcStopSquare
import b.ai.ui.widget.IcTap
import b.ai.ui.widget.IcTrain
import b.ai.ui.widget.ImgFull
import b.ai.ui.widget.ImgThumbs
import b.ai.ui.widget.ImgView
import b.ai.ui.widget.ImgViewerDialog
import b.ai.ui.widget.MdText
import b.ai.ui.widget.ScrollDownButton
import b.ai.ui.widget.Tag
import b.ai.ui.widget.ToolIcon
import b.ai.ui.dialog.BottomSheetCard
import b.ai.ui.dialog.ScrimCard
import b.ai.ui.glass.LocalPageBackdrop
import b.ai.ui.glass.ProvideCardBackdrop
import b.ai.ui.glass.backdropPageInset
import b.ai.ui.glass.drawPageBg
import b.ai.ui.glass.glassPageLayer
import b.ai.ui.glass.glassLazyListState
import b.ai.ui.glass.glassScrollState
import b.ai.ui.glass.liquidBg
import b.ai.ui.glass.pageBg
import b.ai.ui.input.AttachPanel
import b.ai.ui.overlay.Ime
import b.ai.core.cfg.io.Drafts
import b.ai.ui.screen.settings.agent.IntentInbox
import b.ai.ui.widget.tap
import b.ai.net.api.llm.text
import b.ai.net.api.llm.OptResult
import b.ai.net.api.llm.PromptOptimizer

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import top.yukonga.miuix.kmp.basic.Icon as MiuixIcon
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.glass.GlassPopupAnchor
import top.yukonga.miuix.kmp.glass.glassPopupAnchor
import top.yukonga.miuix.kmp.glass.GlassFloatingToolbar
import top.yukonga.miuix.kmp.material.GlassShape
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.glass.More
import top.yukonga.miuix.kmp.icon.glass.Computer
import top.yukonga.miuix.kmp.icon.glass.NewMessage
import top.yukonga.miuix.kmp.icon.glass.Sidebar
import top.yukonga.miuix.kmp.theme.MiuixTheme
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.sp
import b.ai.agent.run.Agent
import b.ai.agent.run.RunningTool
import b.ai.agent.tool.Tools
import b.ai.core.cfg.app.AgentMode
import b.ai.core.media.img.Avatar
import b.ai.core.data.io.Attach
import b.ai.core.data.card.Cards
import b.ai.core.cfg.app.Cfg
import b.ai.core.plugin.skill.Providers
import b.ai.core.pet.balance.BalWatch
import b.ai.core.pet.balance.PetBalance
import androidx.compose.ui.draw.clip
import b.ai.core.model.chat.ChatMsg
import b.ai.core.media.img.Images
import b.ai.core.model.chat.MsgMeta
import b.ai.core.data.io.Pastes
import b.ai.agent.persona.Personas
import b.ai.core.data.db.Repo
import b.ai.core.data.profile.Profiles
import b.ai.core.plugin.skill.Skills
import b.ai.core.model.voice.Speak
import b.ai.core.model.voice.Audio
import b.ai.core.model.voice.Voice
import b.ai.device.fs.Diff
import java.util.Date
import java.util.Locale
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.AccentBlueSoft
import b.ai.ui.theme.BgGray
import b.ai.ui.theme.BorderGray
import b.ai.ui.theme.DangerRed
import b.ai.ui.theme.DangerRedSoft
import b.ai.ui.theme.OkGreen
import b.ai.ui.theme.SurfaceMuted
import b.ai.ui.theme.SurfaceWhite
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.theme.LocalUserFont
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.sample
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.foundation.layout.offset
import kotlin.math.roundToInt
import androidx.compose.runtime.CompositionLocalProvider
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import androidx.compose.ui.res.stringResource
import b.ai.R

/** Scale of the chat drawer key relative to its former 100 percent size */
internal const val DrawerKeyScale = 0.6f

/** Visible glass circle of the chat drawer key, scaled from the 44dp library default */
internal val DrawerKeySize = GlassTopAppBarDefaults.ButtonSize * DrawerKeyScale

/** Icon inside the chat drawer key, scaled from the former 28dp glyph */
internal val DrawerKeyIconSize = 28.dp * DrawerKeyScale

/** Touch target of the chat drawer key, scaled from the former 56dp box */
internal val DrawerKeyHitSize = 56.dp * DrawerKeyScale

@Composable
internal fun TopBar(
    modifier: Modifier = Modifier,
    onOpenDrawer: () -> Unit,
    onOpenWorkspace: () -> Unit,
    onPersona: () -> Unit,
    onPersonaPos: (Rect) -> Unit,
    personaAnchor: GlassPopupAnchor? = null,
    onOpenCtx: () -> Unit,
    onCtxPos: (Int, Int) -> Unit,
    ctxTok: Int,
    ctxFreshCount: Int,
    ctxFreshTok: Int,
    minimal: Boolean = false,
    backdrop: Backdrop? = null
) {
    var rightW by remember { mutableIntStateOf(0) }
    val den = LocalDensity.current
    val scrDp = LocalConfiguration.current.screenWidthDp.dp
    val maxSide = (scrDp / 2 - 40.dp).coerceAtLeast(0.dp)
    val sidePad = with(den) { rightW.toDp() }.coerceAtMost(maxSide)
    Box(
        modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
    ) {
        Row(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 12.dp)
                .onSizeChanged { rightW = it.width + with(den) { 12.dp.toPx() }.toInt() },
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!minimal) {
                CtxRing(tokens = ctxTok, budget = Cfg.ctxTokenBudget, onPos = onCtxPos) { onOpenCtx() }
                Spacer(Modifier.width(8.dp))
            }
            val newScope = rememberCoroutineScope()
            val newSpin = remember { Animatable(0f) }
            TopBarGlassButton(
                icon = MiuixIcons.Glass.NewMessage,
                contentDescription = stringResource(R.string.new_ui_action_new_conversation),
                backdrop = backdrop,
                onClick = {
                    newScope.launch {
                        newSpin.snapTo(0f)
                        newSpin.animateTo(-110f, tween(150, easing = FastOutSlowInEasing))
                        newSpin.snapTo(110f)
                        newSpin.animateTo(0f, tween(180, easing = FastOutSlowInEasing))
                    }
                    Agent.newSession()
                },
                modifier = Modifier.graphicsLayer { rotationZ = newSpin.value }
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
            iconSize = DrawerKeyIconSize
        )
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .padding(horizontal = sidePad)
                .offset(y = (-3).dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                Agent.sessionTitle.ifBlank { stringResource(R.string.ag_new_session) },
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 180.dp)
            )
            run {
                Spacer(Modifier.height(2.dp))
                val role = Personas.current()
                val prof = Profiles.list.firstOrNull { it.id == Cfg.profileId }
                val prov = prof?.let { Providers.byId(it.providerId) }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .then(
                                if (personaAnchor != null)
                                    Modifier.glassPopupAnchor(personaAnchor, cornerRadius = 10.dp)
                                else Modifier
                            )
                            .onGloballyPositioned { onPersonaPos(it.boundsInRoot()) }
                            .tap { onPersona() }
                            .padding(horizontal = 2.dp)
                    ) {
                        AvatarView(role?.avatar.orEmpty(), 14.dp, TextSecondary)
                        Spacer(Modifier.width(4.dp))
                        Text(
                            role?.let { Personas.displayName(it) }?.takeIf { it.isNotBlank() }
                                ?: stringResource(R.string.cs_default_persona),
                            fontSize = 10.sp,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 96.dp)
                        )
                    }
                    Text(
                        "|",
                        fontSize = 10.sp,
                        color = TextSecondary.copy(alpha = 0.4f),
                        modifier = Modifier.padding(horizontal = 7.dp)
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        BrandIcon(
                            id = prof?.providerId.orEmpty(),
                            baseUrl = prof?.baseUrl.orEmpty(),
                            name = prov?.name.orEmpty(),
                            side = 13.dp,
                            hint = Cfg.model
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            Cfg.model.ifBlank { stringResource(R.string.ms_no_model) },
                            fontSize = 10.sp,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 108.dp)
                        )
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
    backdrop: Backdrop?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    hitSize: Dp = 0.dp,
    // Visible glass circle diameter, defaults to the library button size
    size: Dp = GlassTopAppBarDefaults.ButtonSize,
    // Glyph diameter inside the circle
    iconSize: Dp = 28.dp
) {
    val body: @Composable () -> Unit = {
        GlassIconButton(
            onClick = onClick,
            backdrop = backdrop,
            size = size,
            modifier = Modifier
                .graphicsLayer {
                    scaleX = 1.04f
                    scaleY = 1.04f
                }
                .shadow(elevation = 8.dp, shape = CircleShape, clip = false)
        ) {
            MiuixIcon(
                imageVector = icon,
                contentDescription = contentDescription,
                modifier = Modifier.size(iconSize),
                tint = MiuixTheme.colorScheme.onSurface
            )
        }
    }
    if (hitSize > 0.dp) {
        Box(modifier.size(hitSize).clickable(onClick = onClick), contentAlignment = Alignment.Center) { body() }
    } else {
        Box(modifier) { body() }
    }
}//顶栏玻璃按钮
@Composable
internal fun PersonaPanel(onClose: () -> Unit, onManage: () -> Unit) {
    SheetShell {
        SheetHead(stringResource(R.string.cs_persona_title), onClose)
        PersonaPickRow(
            avatar = "",
            name = stringResource(R.string.cs_default_persona),
            selected = Cfg.personaId.isBlank()
        ) { Agent.setPersona("") }
        Personas.list.forEach { p ->
            PersonaPickRow(
                avatar = p.avatar,
                name = Personas.displayName(p).ifBlank { stringResource(R.string.cs_persona_unnamed) },
                selected = Cfg.personaId == p.id
            ) { Agent.setPersona(p.id) }
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            GhostButton(stringResource(R.string.cs_persona_manage), modifier = Modifier.height(38.dp)) { onManage() }
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.cs_persona_manage_sub), fontSize = 10.sp, color = TextSecondary)
        }
    }
}

@Composable
private fun PersonaPickRow(avatar: String, name: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .liquidBg(
                RoundedCornerShape(12.dp),
                tint = if (selected) AccentBlueSoft else SurfaceMuted,
                gate = 0.dp
            )
            .then(
                if (selected) Modifier.border(1.dp, AccentBlue, RoundedCornerShape(12.dp)) else Modifier
            )
            .tap { onClick() }
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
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
            modifier = Modifier.weight(1f)
        )
        if (selected) Text("✓", fontSize = 14.sp, color = AccentBlue)
    }
}

internal fun greetingPool(ctx: Context, h: Int, m: Int): List<String> = when {
    h >= 23 || h < 4 || (h == 4 && m < 30) -> listOf(
        ctx.getString(R.string.cs_greet_n1),
        ctx.getString(R.string.cs_greet_n2),
        ctx.getString(R.string.cs_greet_n3)
    )
    h == 6 -> listOf(
        ctx.getString(R.string.cs_greet_a1),
        ctx.getString(R.string.cs_greet_a2)
    )
    else -> listOf(
        ctx.getString(R.string.cs_greet_g1),
        ctx.getString(R.string.cs_greet_g2),
        ctx.getString(R.string.cs_greet_g3),
        ctx.getString(R.string.cs_greet_g4),
        ctx.getString(R.string.cs_greet_g5),
        ctx.getString(R.string.cs_greet_g6),
        ctx.getString(R.string.cs_greet_g7)
    )
}

@Composable
internal fun EmptyState(
    modifier: Modifier = Modifier,
    onPick: (String) -> Unit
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
        verticalArrangement = Arrangement.Center
    ) {
        val cal = java.util.Calendar.getInstance()
        val pool = greetingPool(LocalContext.current, cal.get(java.util.Calendar.HOUR_OF_DAY), cal.get(java.util.Calendar.MINUTE))
        val greeting = remember(pool) { pool.random() }
        Text(
            greeting,
            fontSize = 20.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary,
            modifier = Modifier.padding(horizontal = 8.dp)
        )
        Spacer(Modifier.height(6.dp))
        Text(
            hint.take(typed) + if (typed < hint.length) "▌" else "",
            fontSize = 12.sp,
            color = TextSecondary,
            modifier = Modifier.padding(horizontal = 8.dp)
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
                        modifier = Modifier.weight(1f)
                    ) { onPick(c.prompt) }
                    Spacer(Modifier.width(6.dp))
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

private val HOME_PAIRS: List<Pair<Int, Int>> = listOf(
    R.string.cs_home_1a to R.string.cs_home_1b,
    R.string.cs_home_2a to R.string.cs_home_2b,
    R.string.cs_home_3a to R.string.cs_home_3b,
    R.string.cs_home_4a to R.string.cs_home_4b,
    R.string.cs_home_5a to R.string.cs_home_5b
)

@Composable
private fun MinimalHome(
    modifier: Modifier = Modifier
) {
    val pair = remember { HOME_PAIRS.random() }
    val lineA = stringResource(pair.first)
    val lineB = stringResource(pair.second)
    Box(
        modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                lineA,
                fontSize = 28.sp,
                lineHeight = 36.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(10.dp))
            Text(
                lineB,
                fontSize = 18.sp,
                lineHeight = 26.sp,
                fontWeight = FontWeight.Normal,
                color = TextSecondary,
                textAlign = TextAlign.Center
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
    onClick: () -> Unit
) {
    var go by remember { mutableStateOf(false) }
    LaunchedEffect(show) {
        if (!show) return@LaunchedEffect
        kotlinx.coroutines.delay(index * 80L)
        go = true
    }
    val p by animateFloatAsState(
        targetValue = if (go) 1f else 0f,
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "tileIn$index"
    )
    GlassPanel(
        modifier = modifier
            .graphicsLayer {
                alpha = p
                translationY = (1f - p) * 32.dp.toPx()
                val s = 0.92f + 0.08f * p
                scaleX = s
                scaleY = s
            },
        corner = 14.dp,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 11.dp),
        onClick = onClick
    ) {
        Box(Modifier.height(22.dp), contentAlignment = Alignment.CenterStart) { CardGlyph(icon, AccentBlue) }
        Spacer(Modifier.height(4.dp))
        Text(title, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = TextPrimary, maxLines = 1)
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