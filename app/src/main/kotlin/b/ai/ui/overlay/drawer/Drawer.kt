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

package b.ai.ui.overlay.drawer

import android.os.SystemClock
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import b.ai.R
import b.ai.agent.run.Agent
import b.ai.core.cfg.app.Cfg
import b.ai.core.data.db.Repo
import b.ai.core.model.chat.opt.PrivMode
import b.ai.core.model.chat.SessionRow
import b.ai.net.api.github.GitHubLogin
import b.ai.net.api.llm.text
import b.ai.ui.glass.panel.capturePanelBackdrop
import b.ai.ui.glass.panel.drawPageBg
import b.ai.ui.glass.fx.liquidBg
import b.ai.ui.glass.panel.panelGlass
import b.ai.ui.glass.panel.rememberPanelBackdrop
import b.ai.ui.screen.user.gh.GhCardBody
import b.ai.ui.screen.user.gh.GhFace
import b.ai.ui.screen.user.gh.GhUi
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.AccentBlueSoft
import b.ai.ui.theme.BgGray
import b.ai.ui.theme.BorderGray
import b.ai.ui.theme.DangerRed
import b.ai.ui.theme.DangerRedSoft
import b.ai.ui.theme.OnAccent
import b.ai.ui.theme.SurfaceCard
import b.ai.ui.theme.SurfaceMuted
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.widget.base.IcClose
import b.ai.ui.widget.base.IcMoreDots
import b.ai.ui.widget.base.IcSearch
import b.ai.ui.widget.base.tap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.squircle.squircleBorder
import top.yukonga.miuix.kmp.squircle.squircleSurface
import top.yukonga.miuix.kmp.theme.MiuixTheme
import b.ai.ui.overlay.ime.Ime

@Composable
fun DrawerPanel(
    onNewChat: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenPlugins: () -> Unit,
    onOpenAccount: () -> Unit,
    onClose: () -> Unit,
) {
    val ctx = LocalContext.current
    var q by remember { mutableStateOf("") }
    var hit by remember { mutableStateOf<Set<String>?>(null) }
    var menu by remember { mutableStateOf<SessionRow?>(null) }

    var menuRect by remember { mutableStateOf(Rect.Zero) }

    var boxTop by remember { mutableIntStateOf(0) }
    var boxH by remember { mutableIntStateOf(0) }

    val menuRects = remember { mutableStateMapOf<Int, Rect>() }
    var menuHot by remember { mutableIntStateOf(-1) }

    var menuLast by remember { mutableStateOf<SessionRow?>(null) }

    var menuEdit by remember { mutableStateOf(false) }
    var menuConfirm by remember { mutableStateOf(false) }
    var bulkConfirm by remember { mutableStateOf(false) }
    var toast by remember { mutableStateOf("") }

    var sel by remember { mutableStateOf<Set<String>>(emptySet()) }

    var accOpen by remember { mutableStateOf(false) }

    val rowRects = remember { mutableStateMapOf<String, Rect>() }

    val closeMenu: () -> Unit = {
        if (menu != null) menuLast = menu
        menu = null
        menuEdit = false
        menuConfirm = false
        menuHot = -1
        menuRects.clear()
    }

    val commitMenu: (SessionRow, Int) -> Unit = { s, i ->
        when (menuActOf(i, menuConfirm)) {
            MenuAct.Pin -> {
                Agent.pinSession(s.id, !s.pinned)
                closeMenu()
            }
            MenuAct.Edit -> menuEdit = true
            MenuAct.Multi -> {
                closeMenu()
                sel = setOf(s.id)
            }
            MenuAct.AskDel -> menuConfirm = true
            MenuAct.Del -> {
                Agent.deleteSessions(setOf(s.id))
                closeMenu()
            }
            MenuAct.None -> Unit
        }
    }

    LaunchedEffect(menu) { menu?.let { menuLast = it } }

    LaunchedEffect(q) {
        val key = q.trim()
        if (key.isEmpty()) {
            hit = null
        } else {
            hit = withContext(Dispatchers.IO) { Repo.searchSessionIds(key) }
        }
    }

    LaunchedEffect(sel) { bulkConfirm = false }

    val curId = Agent.sessionId
    val all = Agent.sessions
    val h = hit

    val active = drawerActive(all)
    val archived = drawerArchived(all)

    val shown = if (h == null) active else all.filter { h.contains(it.id) }

    var archOpen by remember { mutableStateOf(false) }
    var archPull by remember { mutableFloatStateOf(0f) }
    // Opening the protected group needs the archive password, the dialog asks for it on a pull
    val archLocked = Agent.archGroupLocked()
    val archOpenTick = Agent.archOpenTick
    val archDensity = LocalDensity.current
    val archHintPullPx = with(archDensity) { ArchiveHintPullDp.dp.toPx() }
    val archThresholdPx = with(archDensity) { ArchivePullThresholdDp.dp.toPx() }
    val archHintPx = with(archDensity) { ArchiveHintHeightDp.dp.toPx() }

    val archHintVisible = !archOpen && archived.isNotEmpty() && h == null
    val archGroupVisible = archived.isNotEmpty() && h == null
    // A verified archive password while the group is still folded unfolds it without another pull
    LaunchedEffect(archOpenTick) {
        if (archOpenTick > 0 && archGroupVisible) archOpen = true
    }
    // Phase one: the top hint strip slides out while the pull is still short
    val archHintFrac =
        animateFloatAsState(
            targetValue = if (archHintVisible) archiveHintFraction(archPull, archHintPullPx) else 0f,
            animationSpec = tween(120),
            label = "archHintFrac",
        )
    // Phase two: once the hint is fully out, continuing the pull unfolds the archive group
    val archGroupFrac =
        animateFloatAsState(
            targetValue =
                when {
                    archOpen -> 1f
                    archHintVisible -> archiveOpenFraction(archPull, archHintPullPx, archThresholdPx)
                    else -> 0f
                },
            animationSpec = tween(140),
            label = "archGroupFrac",
        )

    val archPullConn =
        remember(archThresholdPx, archived.isEmpty(), archLocked) {
            object : NestedScrollConnection {
                override fun onPostScroll(
                    consumed: Offset,
                    available: Offset,
                    source: androidx.compose.ui.input.nestedscroll.NestedScrollSource,
                ): Offset {
                    if (archOpen || archived.isEmpty()) return Offset.Zero
                    if (available.y > 0f) {
                        val next = archivePullOf(archPull, available.y)
                        archPull = next
                        if (archiveShouldOpen(next, archThresholdPx)) {
                            // Threshold reached: unfold the archive group and drop the pull state
                            // A protected group asks for the archive password instead of unfolding
                            if (archLocked) Agent.askArchGroup() else archOpen = true
                            archPull = 0f
                        }
                    } else if (consumed.y != 0f) {

                        archPull = 0f
                    }
                    return Offset.Zero
                }

                override suspend fun onPostFling(
                    consumed: androidx.compose.ui.unit.Velocity,
                    available: androidx.compose.ui.unit.Velocity,
                ): androidx.compose.ui.unit.Velocity {

                    archPull = 0f
                    return androidx.compose.ui.unit.Velocity.Zero
                }
            }
        }

    val panelShape = RoundedCornerShape(topEnd = 18.dp, bottomEnd = 18.dp)
    val glassBackdrop = rememberPanelBackdrop()
    val bgDensity = LocalDensity.current
    Box(
        Modifier.width(LocalDrawerWidth.current)
            .fillMaxHeight()
            .clip(panelShape)
            .onGloballyPositioned {
                boxTop = it.positionInRoot().y.toInt()
                boxH = it.size.height
            },
    ) {

        // One leaf paints the drawer page background and captures it, the glass cards sample this
        // layer instead of the panel subtree so the blur can never reach its own ancestor
        Box(
            Modifier.fillMaxSize()
                .drawBehind {
                    drawPageBg(bgDensity)
                    drawRect(BgGray.copy(alpha = 0.55f))
                }
                .capturePanelBackdrop(glassBackdrop),
        )
        Column(Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = DrawerColumnPad)) {
            // The search slot and the close key share one row, so the titles start higher up
            Row(
                Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (sel.isEmpty()) {

                    val pill = searchPillMetrics()
                    val searchFocus = remember { FocusRequester() }
                    Row(
                        Modifier.weight(1f)
                            .squircleSurface(color = SurfaceCard, cornerRadius = pill.cornerDp.dp)
                            .squircleBorder(
                                width = 0.5.dp,
                                color = BorderGray,
                                cornerRadius = pill.cornerDp.dp,
                            )
                            .height(DrawerSlotHeight)
                            // The whole capsule takes the tap so the drawer never falls through and closes
                            .tap { runCatching { searchFocus.requestFocus() } }
                            .padding(horizontal = pill.padH.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IcSearch(TextSecondary, side = 15.dp)
                        Spacer(Modifier.width(8.dp))
                        // The field fills the slot height so the whole capsule takes taps, not just the glyph
                        Box(
                            Modifier.weight(1f).fillMaxHeight(),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            if (q.isEmpty())
                                Text(
                                    stringResource(R.string.dw_search),
                                    fontSize = 12.sp,
                                    fontWeight = pill.weight,
                                    color = TextSecondary,
                                )
                            BasicTextField(
                                value = q,
                                onValueChange = { q = it },
                                textStyle =
                                    TextStyle(
                                        fontSize = 12.sp,
                                        fontWeight = pill.weight,
                                        color = TextPrimary,
                                    ),
                                singleLine = true,
                                cursorBrush = SolidColor(AccentBlue),
                                modifier = Modifier.fillMaxWidth().focusRequester(searchFocus),
                            )
                        }
                        if (q.isNotEmpty()) {
                            Box(
                                Modifier.size(18.dp).tap { q = "" },
                                contentAlignment = Alignment.Center,
                            ) {
                                IcClose(TextSecondary, side = 10.dp)
                            }
                        }
                    }
                } else {

                    // The selection bar takes the same capsule so switching modes never shifts the slot
                    val pill = searchPillMetrics()
                    Row(
                        Modifier.weight(1f)
                            .squircleSurface(color = AccentBlueSoft, cornerRadius = pill.cornerDp.dp)
                            .squircleBorder(
                                width = 0.8.dp,
                                color = AccentBlue,
                                cornerRadius = pill.cornerDp.dp,
                            )
                            .height(DrawerSlotHeight)
                            .padding(horizontal = pill.padH.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            stringResource(R.string.dw_selected, sel.size),
                            fontSize = 12.sp,
                            fontWeight = pill.weight,
                            color = AccentBlue,
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            stringResource(R.string.dw_all),
                            fontSize = 12.sp,
                            fontWeight = pill.weight,
                            color = TextSecondary,
                            modifier =
                                Modifier.tap { sel = shown.map { it.id }.toSet() }
                                    .padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                        Text(
                            stringResource(R.string.dw_cancel),
                            fontSize = 12.sp,
                            fontWeight = pill.weight,
                            color = TextSecondary,
                            modifier =
                                Modifier.tap { sel = emptySet() }
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }

                Spacer(Modifier.width(DrawerTopRowGap))

                // The close key keeps its own 34dp card, the merged row centres it vertically
                Box(
                    Modifier.size(DrawerCloseCardSize)
                        .squircleSurface(color = SurfaceCard, cornerRadius = 12.dp)
                        .squircleBorder(
                            width = 0.5.dp,
                            color = BorderGray,
                            cornerRadius = 12.dp,
                        )
                        .tap { onClose() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.se_059),
                        tint = TextSecondary,
                        modifier = Modifier.size(DrawerCloseGlyphSize),
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            if (archGroupVisible) {
                // Hint strip stays mounted so its height and alpha can animate back to zero on open
                val hintH = with(archDensity) { (archHintPx * archHintFrac.value).toDp() }
                Box(
                    Modifier.fillMaxWidth()
                        .height(hintH)
                        .graphicsLayer {
                            alpha = archHintFrac.value
                            clip = true
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        stringResource(R.string.dw_pull_archive),
                        fontSize = 10.sp,
                        color = TextSecondary,
                        maxLines = 1,
                        textAlign = TextAlign.Center,
                    )
                }
            }
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth().nestedScroll(archPullConn),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                val row: @Composable (SessionRow) -> Unit = { s ->
                    SessionItem(
                        s = s,
                        active = s.id == curId,
                        checked = sel.contains(s.id),
                        selecting = sel.isNotEmpty(),
                        compact = Cfg.seNewDrawer,
                        onClick = {
                            if (sel.isEmpty()) {
                                Agent.openSession(s.id)
                                onClose()
                            } else {
                                sel = if (sel.contains(s.id)) sel - s.id else sel + s.id
                            }
                        },
                        onBounds = { r -> rowRects[s.id] = r },
                        onLong = { r ->
                            menuRect = r
                            menu = s
                            menuEdit = false
                            menuConfirm = false
                            menuHot = -1
                        },
                        onDrag = { p -> menuHot = menuHit(menuRects, p) },
                        onRelease = { p ->
                            val i = menuHit(menuRects, p)
                            menuHot = -1
                            if (i >= 0) commitMenu(s, i)
                        },
                    )
                }

                // Archive group sits at the top of the list, its height grows with the pull so it unfolds gradually
                // The item stays while the animated fraction is above zero, then it is dropped without leaving a gap
                if (archGroupVisible && archGroupFrac.value > 0f) {
                    item(key = "arch_group") {
                        ArchiveReveal(archGroupFrac.value) {
                            Column(
                                Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                DrawerGroupHeader(stringResource(R.string.dw_grp_archive))
                                archived.forEach { s -> row(s) }
                            }
                        }
                    }
                }

                if (Cfg.seNewDrawer) {

                    drawerBuckets(shown).forEach { (titleRes, rows) ->
                        item(key = "hdr_" + titleRes) {
                            DrawerGroupHeader(stringResource(titleRes))
                        }
                        items(rows, key = { it.id }) { s -> row(s) }
                    }
                } else {
                    items(shown, key = { it.id }) { s -> row(s) }
                }
                if (shown.isEmpty()) {
                    item {
                        Text(
                            if (h == null) stringResource(R.string.dw_empty)
                            else stringResource(R.string.dw_no_match),
                            fontSize = 11.sp,
                            color = TextSecondary,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp),
                            textAlign = TextAlign.Center,
                        )
                    }
                }

                // The archive group is rendered above at the top of the list
            }

            if (toast.isNotBlank()) {
                Text(
                    toast,
                    fontSize = 10.sp,
                    color = TextSecondary,
                    maxLines = 1,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                )
            }

            if (sel.isEmpty()) {

                // The account row stays a plain card, only the expanded panel below it is glass
                val card = accountCardMetrics()
                Row(
                    Modifier.fillMaxWidth()
                        .padding(bottom = 10.dp)
                        .drawerCard(glassBackdrop, DrawerSurface.AccountRow, card.radiusDp.dp)
                        .padding(horizontal = card.padH.dp, vertical = card.padV.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(30.dp).tap { accOpen = true }) { GhFace(30.dp) }
                    Spacer(Modifier.width(9.dp))
                    Text(
                        if (GitHubLogin.logged) "@" + GitHubLogin.user()
                        else stringResource(R.string.tx_63e85df1),
                        fontSize = 12.sp,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Box(
                        Modifier.size(30.dp).tap {
                            toast = ""
                            accOpen = false
                            onOpenSettings()
                        },
                        contentAlignment = Alignment.Center,
                    ) {
                        IcMoreDots(TextPrimary.copy(alpha = 0.55f), side = 18.dp)
                    }
                }
            } else {

                Row(
                    Modifier.fillMaxWidth().padding(bottom = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DrawerAction(
                        stringResource(R.string.dw_rename),
                        Modifier.weight(1f),
                        enabled = sel.size == 1,
                    ) {
                        shown
                            .firstOrNull { sel.contains(it.id) }
                            ?.let { s ->
                                menuRect = rowRects[s.id] ?: Rect.Zero
                                menu = s
                                menuEdit = true
                                menuConfirm = false
                                menuHot = -1
                                sel = emptySet()
                            }
                    }
                    DrawerAction(
                        if (bulkConfirm) stringResource(R.string.dw_del_confirm)
                        else stringResource(R.string.dw_del),
                        Modifier.weight(1f),
                        danger = true,
                    ) {
                        if (!bulkConfirm) {
                            bulkConfirm = true
                        } else {
                            val ids = sel
                            sel = emptySet()
                            Agent.deleteSessions(ids)
                            toast = ctx.getString(R.string.dw_deleted, ids.size)
                        }
                    }
                }
            }
        }

        if (accOpen) {
            Box(Modifier.fillMaxSize().tap { if (!GhUi.busy) accOpen = false })
        }

        val dens = LocalDensity.current
        val imePx = WindowInsets.ime.getBottom(dens).let { if (it > 0) it else Ime.fallback }
        val imeDp = with(dens) { imePx.toDp() }
        val navbarDp = with(dens) { WindowInsets.navigationBars.getBottom(dens).toDp() }
        val statusDp = with(dens) { WindowInsets.statusBars.getBottom(dens).toDp() }

        val cardScroll = rememberScrollState()

        LaunchedEffect(accOpen, imePx > 0) {
            if (!accOpen || imePx <= 0) return@LaunchedEffect
            snapshotFlow { cardScroll.maxValue }
                .collect { if (it > 0) cardScroll.animateScrollTo(it) }
        }
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val maxCardH = (maxHeight - statusDp - navbarDp - imeDp - 64.dp).coerceAtLeast(160.dp)
            AnimatedVisibility(
                visible = accOpen,
                enter =
                    fadeIn(tween(140)) +
                        scaleIn(
                            initialScale = 0.82f,
                            transformOrigin = TransformOrigin(0f, 1f),
                            animationSpec = spring(dampingRatio = 0.78f, stiffness = 500f),
                        ),
                exit =
                    fadeOut(tween(110)) +
                        scaleOut(
                            targetScale = 0.9f,
                            transformOrigin = TransformOrigin(0f, 1f),
                            animationSpec = tween(120),
                        ),
                modifier =
                    Modifier.align(Alignment.BottomStart)
                        .padding(start = 14.dp, end = 14.dp, bottom = navbarDp + imeDp + 56.dp),
            ) {
                // The expanded panel carries the glass, the drawer backdrop is the page layer so
                // the blur reads the drawer background instead of the panel subtree
                Column(
                    Modifier.fillMaxWidth()
                        .drawerCard(glassBackdrop, DrawerSurface.ExpandedPanel, AccountPanelRadius)
                        .heightIn(max = maxCardH)
                        .verticalScroll(cardScroll)
                        .tap {}
                        .padding(16.dp),
                ) {
                    GhCardBody(onClose = { if (!GhUi.busy) accOpen = false })
                }
            }
        }

        val gap = with(LocalDensity.current) { 4.dp.roundToPx() }
        val rowLocal = menuRect.top.toInt() - boxTop
        val rowH = menuRect.height.toInt()
        val menuBelow = rowLocal + rowH / 2 < boxH / 2
        val menuDy = if (menuBelow) rowLocal + rowH + gap else rowLocal - gap - boxH
        if (menu != null) {

            Box(Modifier.fillMaxSize().tap { closeMenu() })
        }

        AnimatedVisibility(
            visible = menu != null,
            enter =
                fadeIn(tween(120)) +
                    expandVertically(
                        expandFrom = if (menuBelow) Alignment.Top else Alignment.Bottom,
                        animationSpec = tween(170),
                    ),
            exit =
                fadeOut(tween(100)) +
                    shrinkVertically(
                        shrinkTowards = if (menuBelow) Alignment.Top else Alignment.Bottom,
                        animationSpec = tween(120),
                    ),
            modifier =
                Modifier.align(if (menuBelow) Alignment.TopEnd else Alignment.BottomEnd)
                    .offset { IntOffset(0, menuDy) }
                    .padding(end = 10.dp),
        ) {
            val s = menu ?: menuLast
            if (s != null) {
                SessionMenu(
                    s = s,
                    editing = menuEdit,
                    confirmDel = menuConfirm,
                    hot = menuHot,
                    onRowRect = { i, r -> menuRects[i] = r },
                    onAct = { i -> commitMenu(s, i) },
                    onCancelEdit = { menuEdit = false },
                    onRename = { t ->
                        Agent.renameSession(s.id, t)
                        closeMenu()
                    },
                )
            }
        }
    }
}

@Composable
private fun DrawerAction(
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    danger: Boolean = false,
    onClick: () -> Unit,
) {

    val on by animateFloatAsState(if (enabled) 1f else 0.45f, tween(140), label = "actOn")
    val face by
        animateColorAsState(
            targetValue = if (danger) DangerRedSoft else SurfaceCard,
            animationSpec = tween(160),
            label = "actFace",
        )
    Box(
        modifier
            .alpha(on)
            .squircleSurface(color = face, cornerRadius = 16.dp)
            .squircleBorder(
                width = 0.5.dp,
                color =
                    if (danger) Color.Transparent
                    else MiuixTheme.colorScheme.outline.copy(alpha = 0.4f),
                cornerRadius = 16.dp,
            )
            .tap(enabled = enabled) { onClick() }
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            fontSize = 11.sp,
            color =
                when {
                    !enabled -> TextSecondary
                    danger -> DangerRed
                    else -> TextPrimary
                },
        )
    }
}

private val DRAWER_BUCKETS =
    listOf(
        R.string.dw_grp_pin,
        R.string.dw_grp_today,
        R.string.dw_grp_yday,
        R.string.dw_grp_week,
        R.string.dw_grp_month,
        R.string.dw_grp_year,
        R.string.dw_grp_old,
    )

private fun bucketOf(s: SessionRow, now: Long): Int {
    if (s.pinned) return 0
    val t = s.updatedAt
    if (t <= 0L) return 6
    val zone = java.util.TimeZone.getDefault()
    fun startOfDay(ts: Long): Long {
        val c = java.util.Calendar.getInstance(zone)
        c.timeInMillis = ts
        c.set(java.util.Calendar.HOUR_OF_DAY, 0)
        c.set(java.util.Calendar.MINUTE, 0)
        c.set(java.util.Calendar.SECOND, 0)
        c.set(java.util.Calendar.MILLISECOND, 0)
        return c.timeInMillis
    }
    val todayStart = startOfDay(now)
    val ydayStart = todayStart - 24L * 3600 * 1000
    return when {
        t >= todayStart -> 1
        t >= ydayStart -> 2
        t >= todayStart - 7L * 24 * 3600 * 1000 -> 3
        t >= todayStart - 30L * 24 * 3600 * 1000 -> 4
        t >= todayStart - 365L * 24 * 3600 * 1000 -> 5
        else -> 6
    }
}

private fun drawerBuckets(rows: List<SessionRow>): List<Pair<Int, List<SessionRow>>> {
    val now = System.currentTimeMillis()
    val groups = rows.groupBy { bucketOf(it, now) }
    return DRAWER_BUCKETS.mapIndexedNotNull { idx, res ->
        groups[idx]?.takeIf { it.isNotEmpty() }?.let { res to it }
    }
}

@Composable
private fun DrawerGroupHeader(text: String) {
    Text(
        text,
        fontSize = 10.sp,
        color = TextSecondary,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(start = 6.dp, top = 12.dp, bottom = 4.dp),
    )
}

internal val DrawerCloseCardSize = 34.dp
internal val DrawerCloseGlyphSize = 16.dp

internal data class RowLook(
    val cornerDp: Float,
    val padH: Float,
    val borderAlpha: Float,
    val accentInk: Boolean,
)

internal fun menuFace(base: Color = SurfaceCard): Color = base.copy(alpha = 1f)

internal fun rowLook(active: Boolean, checked: Boolean, compact: Boolean): RowLook =
    RowLook(
        cornerDp = if (compact) 12f else 16f,
        padH = if (compact) 8f else 12f,
        borderAlpha = if (compact || active || checked) 0f else 0.35f,
        accentInk = active || checked,
    )

// Metrics of the account row and the expanded GitHub panel, both are plain cards so the corner
// stays below the session rows
internal data class AccountCardMetrics(val radiusDp: Float, val padH: Float, val padV: Float)

internal fun accountCardMetrics(): AccountCardMetrics =
    AccountCardMetrics(radiusDp = 14f, padH = 10f, padV = 8f)

// The expanded GitHub panel sits on the drawer glass, its corner matches the old solid panel
internal val AccountPanelRadius = 16.dp

// Which drawer surface wears the panel glass, only the expanded GitHub panel does
internal enum class DrawerSurface { AccountRow, ExpandedPanel }

internal fun drawerSurfaceIsGlass(surface: DrawerSurface): Boolean =
    surface == DrawerSurface.ExpandedPanel

// Single decision point for the drawer card faces so the glass surface stays switchable in tests
@Composable
private fun Modifier.drawerCard(backdrop: Backdrop?, surface: DrawerSurface, radius: Dp): Modifier {
    if (drawerSurfaceIsGlass(surface)) return panelGlass(backdrop, radius)
    return squircleSurface(color = SurfaceCard, cornerRadius = radius)
        .squircleBorder(width = 0.5.dp, color = BorderGray, cornerRadius = radius)
}

// The old slot was about 36dp once the 12sp line and the 10dp vertical padding were measured,
// the capsule adds 3dp and pins the height so the clear button no longer stretches the row
internal val DrawerSlotHeight = 39.dp

// Gap between the search capsule and the close key once both share the same row
internal val DrawerTopRowGap = 8.dp

// Horizontal inset of the drawer column, the top row inherits it on both sides
internal val DrawerColumnPad = 14.dp

// Widths of the merged drawer top row, the capsule takes whatever the close key leaves over
internal data class TopRowWidths(val pillDp: Float, val closeDp: Float, val gapDp: Float)

// Keeps the capsule from collapsing on a narrow panel so the placeholder stays readable
private const val MIN_PILL_DP = 120f

internal fun drawerTopRowWidths(drawerDp: Float): TopRowWidths {
    val close = DrawerCloseCardSize.value
    val gap = DrawerTopRowGap.value
    val free = drawerDp - DrawerColumnPad.value * 2 - gap - close
    return TopRowWidths(pillDp = free.coerceAtLeast(MIN_PILL_DP), closeDp = close, gapDp = gap)
}

// The search slot is a capsule, so its corner is always half of the slot height
internal data class SearchPillMetrics(val cornerDp: Float, val padH: Float, val weight: FontWeight)

internal fun searchPillMetrics(): SearchPillMetrics =
    SearchPillMetrics(
        cornerDp = DrawerSlotHeight.value / 2f,
        padH = 12f,
        weight = FontWeight.SemiBold,
    )

internal enum class MenuAct {
    Pin,
    Edit,
    Multi,
    AskDel,
    Del,
    None,
}

internal fun menuActOf(index: Int, confirmDel: Boolean): MenuAct =
    when (index) {
        0 -> MenuAct.Pin
        1 -> MenuAct.Edit
        2 -> MenuAct.Multi
        3 -> if (confirmDel) MenuAct.Del else MenuAct.AskDel
        else -> MenuAct.None
    }

internal fun menuHit(rects: Map<Int, Rect>, p: Offset): Int =
    rects.entries.firstOrNull { it.value.contains(p) }?.key ?: -1

private fun Modifier.tapLongDrag(
    onTap: () -> Unit,
    onLong: () -> Unit,
    onDrag: (Offset) -> Unit,
    onRelease: (Offset) -> Unit,
): Modifier =
    this.pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            var fired = false
            var up = false
            var last = down.position
            while (!fired) {
                val remain =
                    down.uptimeMillis + viewConfiguration.longPressTimeoutMillis -
                        SystemClock.uptimeMillis()
                if (remain <= 0L) {
                    fired = true
                    break
                }
                val ev = withTimeoutOrNull(remain) { awaitPointerEvent() }
                if (ev == null) {
                    fired = true
                    break
                }
                val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                last = ch.position
                if (!ch.pressed) {
                    up = true
                    break
                }

                if ((last - down.position).getDistance() > viewConfiguration.touchSlop) break
            }
            if (!fired) {
                if (up) onTap()
                return@awaitEachGesture
            }
            onLong()

            while (true) {
                val ev = awaitPointerEvent()
                val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                last = ch.position
                if (!ch.pressed) break
                onDrag(last)
                ch.consume()
            }
            onRelease(last)
        }
    }

@Composable
private fun SessionItem(
    s: SessionRow,
    active: Boolean,
    checked: Boolean,
    selecting: Boolean,
    compact: Boolean = false,
    onClick: () -> Unit,
    onLong: (Rect) -> Unit,
    onBounds: (Rect) -> Unit = {},
    onDrag: (Offset) -> Unit = {},
    onRelease: (Offset) -> Unit = {},
) {

    var rowRect by remember { mutableStateOf(Rect.Zero) }

    val look = rowLook(active, checked, compact)
    val bgTarget =
        when {
            checked -> AccentBlueSoft

            active -> if (compact) Color.Transparent else MiuixTheme.colorScheme.surface
            else -> Color.Transparent
        }
    val bg by
        animateColorAsState(targetValue = bgTarget, animationSpec = tween(180), label = "rowBg")
    val ink by
        animateColorAsState(
            targetValue = if (look.accentInk) AccentBlue else TextPrimary,
            animationSpec = tween(180),
            label = "rowInk",
        )
    val borderAlpha by
        animateFloatAsState(
            targetValue = look.borderAlpha,
            animationSpec = tween(180),
            label = "rowBorder",
        )
    val checkScale by
        animateFloatAsState(
            targetValue = if (checked) 1f else 0f,
            animationSpec = tween(160),
            label = "rowCheck",
        )
    val radius = look.cornerDp.dp
    Row(
        Modifier.fillMaxWidth()
            .squircleSurface(color = bg, cornerRadius = radius)
            .squircleBorder(
                width = 0.5.dp,
                color = MiuixTheme.colorScheme.outline.copy(alpha = borderAlpha),
                cornerRadius = radius,
            )
            .onGloballyPositioned {
                rowRect = it.boundsInRoot()
                onBounds(rowRect)
            }
            .tapLongDrag(
                onTap = onClick,
                onLong = { onLong(rowRect) },
                onDrag = { onDrag(Offset(rowRect.left + it.x, rowRect.top + it.y)) },
                onRelease = { onRelease(Offset(rowRect.left + it.x, rowRect.top + it.y)) },
            )
            .padding(
                start = look.padH.dp,
                end = look.padH.dp,
                top = if (compact) 7.dp else 9.dp,
                bottom = if (compact) 7.dp else 9.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (selecting) {
            Box(
                Modifier.size(15.dp)
                    .liquidBg(CircleShape, tint = if (checked) AccentBlue else Color.Transparent)
                    .border(1.5.dp, if (checked) AccentBlue else BorderGray, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                if (checked) {
                    Icon(
                        Icons.Filled.Check,
                        contentDescription = null,
                        tint = OnAccent,
                        modifier =
                            Modifier.size(11.dp).graphicsLayer {
                                scaleX = checkScale
                                scaleY = checkScale
                            },
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
        }
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    s.title.ifBlank { stringResource(R.string.ag_new_session) },
                    fontSize = 13.sp,
                    color = ink,
                    fontWeight = if (active || checked) FontWeight.Medium else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )

                if (s.pinned && !compact) {
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        Icons.Filled.PushPin,
                        contentDescription = stringResource(R.string.dw_pinned),
                        tint = AccentBlue,
                        modifier = Modifier.size(11.dp),
                    )
                }

                // A vault chat stays in the library on purpose, so the row has to carry the lock badge
                if (s.priv == PrivMode.VAULT.id && !compact) {
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        Icons.Filled.Lock,
                        contentDescription = stringResource(R.string.priv_lock_head),
                        tint = AccentBlue,
                        modifier = Modifier.size(12.dp),
                    )
                }
            }

            val sub = s.descr.ifBlank { s.preview.replace("\n", " ") }
            if (sub.isNotBlank() && !compact) {
                Text(
                    sub.take(40),
                    fontSize = 10.sp,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun SessionMenu(
    s: SessionRow,
    editing: Boolean,
    confirmDel: Boolean,
    hot: Int,
    modifier: Modifier = Modifier,
    onRowRect: (Int, Rect) -> Unit = { _, _ -> },
    onAct: (Int) -> Unit = {},
    onCancelEdit: () -> Unit,
    onRename: (String) -> Unit,
) {
    var name by remember(s.id) { mutableStateOf(s.title) }

    Card(
        modifier =
            modifier
                .widthIn(min = 128.dp, max = 150.dp)
                .shadow(10.dp, RoundedCornerShape(12.dp))
                .tap {},
        cornerRadius = 12.dp,
        insideMargin = PaddingValues(vertical = 3.dp),
        colors = CardDefaults.defaultColors(color = menuFace()),
    ) {
        AnimatedContent(
            targetState = editing,
            transitionSpec = {
                (fadeIn(tween(140)) + expandVertically(tween(160), expandFrom = Alignment.Top))
                    .togetherWith(
                        fadeOut(tween(110)) +
                            shrinkVertically(tween(140), shrinkTowards = Alignment.Top),
                    )
            },
            label = "menuEdit",
        ) { edit ->
            if (edit) {
                Column(Modifier.fillMaxWidth()) {
                    Text(
                        s.title.ifBlank { stringResource(R.string.ag_new_session) },
                        fontSize = 9.sp,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier =
                            Modifier.padding(start = 10.dp, end = 10.dp, top = 4.dp, bottom = 3.dp),
                    )
                    BasicTextField(
                        value = name,
                        onValueChange = { name = it },
                        textStyle = TextStyle(fontSize = 12.sp, color = TextPrimary),
                        singleLine = true,
                        cursorBrush = SolidColor(AccentBlue),
                        modifier =
                            Modifier.fillMaxWidth()
                                .padding(horizontal = 9.dp)
                                .liquidBg(RoundedCornerShape(7.dp), tint = SurfaceMuted)
                                .padding(horizontal = 7.dp, vertical = 6.dp),
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 9.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        MenuBtn(stringResource(R.string.dw_cancel), false, Modifier.weight(1f)) {
                            onCancelEdit()
                        }
                        MenuBtn(stringResource(R.string.dw_save), true, Modifier.weight(1f)) {
                            onRename(name)
                        }
                    }
                    Spacer(Modifier.height(3.dp))
                }
            } else {
                Column(Modifier.fillMaxWidth()) {
                    MenuRow(
                        Icons.Filled.PushPin,
                        if (s.pinned) stringResource(R.string.dw_unpin)
                        else stringResource(R.string.dw_pin),
                        hot = hot == 0,
                        modifier =
                            Modifier.onGloballyPositioned { onRowRect(0, it.boundsInRoot()) },
                    ) {
                        onAct(0)
                    }
                    MenuDivider()
                    MenuRow(
                        Icons.Filled.Edit,
                        stringResource(R.string.dw_rename_menu),
                        hot = hot == 1,
                        modifier =
                            Modifier.onGloballyPositioned { onRowRect(1, it.boundsInRoot()) },
                    ) {
                        onAct(1)
                    }
                    MenuDivider()
                    MenuRow(
                        Icons.Filled.Check,
                        stringResource(R.string.dw_multi),
                        hot = hot == 2,
                        modifier =
                            Modifier.onGloballyPositioned { onRowRect(2, it.boundsInRoot()) },
                    ) {
                        onAct(2)
                    }
                    MenuDivider()
                    MenuRow(
                        Icons.Filled.Delete,
                        if (confirmDel) stringResource(R.string.dw_del_confirm)
                        else stringResource(R.string.dw_del),
                        danger = true,
                        armed = confirmDel,
                        hot = hot == 3,
                        modifier =
                            Modifier.onGloballyPositioned { onRowRect(3, it.boundsInRoot()) },
                    ) {
                        onAct(3)
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuRow(
    icon: ImageVector,
    label: String,
    danger: Boolean = false,
    armed: Boolean = false,
    hot: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val tint = if (danger) DangerRed else TextPrimary

    val wash by
        animateColorAsState(
            targetValue =
                when {
                    armed -> DangerRedSoft
                    hot -> if (danger) DangerRedSoft else AccentBlueSoft
                    else -> Color.Transparent
                },
            animationSpec = tween(120),
            label = "menuWash",
        )
    Row(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 1.dp)
            .liquidBg(RoundedCornerShape(9.dp), tint = wash)
            .tap { onClick() }
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(12.dp))
        Spacer(Modifier.width(8.dp))
        Text(label, fontSize = 11.sp, color = tint, maxLines = 1)
    }
}

@Composable
private fun MenuDivider() {
    Box(
        Modifier.fillMaxWidth()
            .padding(start = 30.dp, end = 10.dp)
            .height(1.dp)
            .background(BorderGray.copy(alpha = 0.45f)),
    )
}

@Composable
private fun ArchiveReveal(
    fraction: Float,
    content: @Composable () -> Unit,
) {
    val f = fraction.coerceIn(0f, 1f)
    Layout(
        content = content,
        modifier =
            Modifier.fillMaxWidth().graphicsLayer {
                alpha = f
                clip = true
            },
    ) { measurables, constraints ->
        val placeable = measurables.first().measure(constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity))
        val h = (placeable.height * f).roundToInt()
        // Height follows the pull progress, the content stays anchored at the top and gets clipped
        layout(placeable.width, h) { placeable.place(0, 0) }
    }
}

@Composable
private fun MenuBtn(
    label: String,
    primary: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Text(
        label,
        fontSize = 11.sp,
        color = if (primary) OnAccent else TextSecondary,
        textAlign = TextAlign.Center,
        modifier =
            modifier
                .liquidBg(
                    RoundedCornerShape(7.dp),
                    tint = if (primary) AccentBlue else SurfaceMuted,
                )
                .tap { onClick() }
                .padding(vertical = 7.dp),
    )
}