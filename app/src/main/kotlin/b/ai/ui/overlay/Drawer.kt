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

package b.ai.ui.overlay
import b.ai.ui.glass.drawPageBg
import b.ai.ui.glass.liquidBg
import b.ai.ui.screen.user.GhCardBody
import b.ai.ui.screen.user.GhFace
import b.ai.ui.screen.user.GhUi
import b.ai.ui.widget.IcClose
import b.ai.ui.widget.IcCode
import b.ai.ui.widget.IcMoreDots
import b.ai.ui.widget.IcSearch
import b.ai.ui.widget.tap
import b.ai.net.api.llm.text
import top.yukonga.miuix.kmp.squircle.squircleSurface
import top.yukonga.miuix.kmp.squircle.squircleBorder
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.os.SystemClock
import b.ai.agent.run.Agent
import b.ai.core.cfg.app.Cfg
import b.ai.core.data.db.Repo
import b.ai.core.model.chat.SessionRow
import b.ai.net.api.github.GitHubLogin
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.AccentBlueSoft
import b.ai.ui.theme.BgGray
import b.ai.ui.theme.BorderGray
import b.ai.ui.theme.DangerRed
import b.ai.ui.theme.DangerRedSoft
import b.ai.ui.theme.DarkColors
import b.ai.ui.theme.SurfaceCard
import b.ai.ui.theme.SurfaceMuted
import b.ai.ui.theme.SurfaceWhite
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.res.stringResource
import b.ai.R
import b.ai.ui.theme.OnAccent

/** 侧边栏：搜索 + 会话列表 + 底部按钮栏（新对话 / 设置）；收藏、导出、记忆都收进设置页了 */
@Composable
fun DrawerPanel(
    onNewChat: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenPlugins: () -> Unit,
    onOpenAccount: () -> Unit,
    //工作区入口：极简外观下从顶栏移到抽屉里（头像右侧、关闭键左侧）
    onOpenWorkspace: () -> Unit,
    onClose: () -> Unit
) {
    val ctx = LocalContext.current
    var q by remember { mutableStateOf("") }
    var hit by remember { mutableStateOf<Set<String>?>(null) }
    var menu by remember { mutableStateOf<SessionRow?>(null) }
    // Long-pressed row bounds in root coordinates: the menu hangs above or below this rect
    var menuRect by remember { mutableStateOf(Rect.Zero) }
    // Panel top and height, used to translate root coordinates into panel-local space
    var boxTop by remember { mutableIntStateOf(0) }
    var boxH by remember { mutableIntStateOf(0) }
    // Menu row bounds in root space; the drag gesture hit tests against them
    val menuRects = remember { mutableStateMapOf<Int, Rect>() }
    var menuHot by remember { mutableIntStateOf(-1) }
    // Last session kept while the menu animates out, so the exit frame still has content
    var menuLast by remember { mutableStateOf<SessionRow?>(null) }
    //菜单内部三态：默认 / 就地改名 / 等二次确认删除
    var menuEdit by remember { mutableStateOf(false) }
    var menuConfirm by remember { mutableStateOf(false) }
    var bulkConfirm by remember { mutableStateOf(false) }
    var toast by remember { mutableStateOf("") }
    //非空 = 多选模式：长按任意会话进来，集合里就是被选中的会话 id
    var sel by remember { mutableStateOf<Set<String>>(emptySet()) }
    // The account card docks next to the avatar instead of opening a centred dialog
    var accOpen by remember { mutableStateOf(false) }
    // Session row bounds in root coordinates, keyed by session id, so the rename path from
    // multi-select can anchor the menu without a long press position
    val rowRects = remember { mutableStateMapOf<String, Rect>() }

    // Closing keeps the last session for one frame so the exit animation still has content
    val closeMenu: () -> Unit = {
        if (menu != null) menuLast = menu
        menu = null
        menuEdit = false
        menuConfirm = false
        menuHot = -1
        menuRects.clear()
    }
    // One entry point for both the tap path and the drag-release path, so the two never drift
    val commitMenu: (SessionRow, Int) -> Unit = { s, i ->
        when (menuActOf(i, menuConfirm)) {
            MenuAct.Pin -> { Agent.pinSession(s.id, !s.pinned); closeMenu() }
            MenuAct.Edit -> menuEdit = true
            MenuAct.Multi -> { closeMenu(); sel = setOf(s.id) }
            MenuAct.AskDel -> menuConfirm = true
            MenuAct.Del -> { Agent.deleteSessions(setOf(s.id)); closeMenu() }
            MenuAct.None -> Unit
        }
    }

    // Keep the last non-null session so the exit animation still has content to draw
    LaunchedEffect(menu) { menu?.let { menuLast = it } }

    //搜索命中在 IO 线程算，主线程只做过滤渲染
    LaunchedEffect(q) {
        val key = q.trim()
        if (key.isEmpty()) {
            hit = null
        } else {
            hit = withContext(Dispatchers.IO) { Repo.searchSessionIds(key) }
        }
    }

    //选中集合一变就把批量删除的确认态收回去，避免带着旧确认去点新一批
    LaunchedEffect(sel) { bulkConfirm = false }

    //当前会话 id 在面板这一层读一次：item 里再用它比较，避免高亮跟着重组范围出岔子
    val curId = Agent.sessionId
    val all = Agent.sessions
    val h = hit
    val shown = if (h == null) all else all.filter { h.contains(it.id) }

    //圆角只建一次：背景层 / 玻璃层 / 裁剪都用它
    val panelShape = RoundedCornerShape(topEnd = 18.dp, bottomEnd = 18.dp)
    Box(
        Modifier
            //宽度由宿主按屏宽算好经 CompositionLocal 下发，面板自己不猜
            .width(LocalDrawerWidth.current)
            .fillMaxHeight()
            .clip(panelShape)
            .onGloballyPositioned {
                boxTop = it.positionInRoot().y.toInt()
                boxH = it.size.height
            }
    ) {
        //背景层：自己画一份页面背景（底色 / 色系渐变 / 自定义背景图）。
        //这里不再跟着进度做 3D 倾斜：整块面板每帧被塞进离屏纹理再按新角度重采样，
        //在满高尺寸上是纯亏——抽屉只做 2D 平移，画面立刻顺
val bgDensity = LocalDensity.current
        Box(Modifier.fillMaxSize().drawBehind { drawPageBg(bgDensity) })
        //面层：只用平涂（miuix 平涂口径），不做玻璃离屏采样。
        //侧栏是整屏动画里最大的一块，玻璃要每帧重新采背景 + 离屏模糊，抽屉一滑就掉帧；
        //压一层半透明底色即可——它底下已经有 drawPageBg 画的页面底，观感几乎一致
        Box(Modifier.fillMaxSize().background(BgGray.copy(alpha = 0.55f), panelShape))
        Column(Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 14.dp)) {
            //顶部区域：按钮加大成 miuix 卡片后整条也要更高一点，标题顺势下移，
            //否则标题会贴着状态栏、和加大后的圆钮挤在一起
            Row(
                Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Baicodex", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                Spacer(Modifier.weight(1f))
                //工作区 / 关闭：统一成 miuix 圆角方卡（按钮跟着加大，才压得住加大后的头部高度）
                Box(
                    Modifier
                        .size(34.dp)
                        .squircleSurface(color = SurfaceCard, cornerRadius = 12.dp)
                        .squircleBorder(
                            width = 0.5.dp,
                            color = BorderGray,
                            cornerRadius = 12.dp
                        )
                        .tap { onOpenWorkspace() },
                    contentAlignment = Alignment.Center
                ) { IcCode(TextSecondary, side = 16.dp) }
                Spacer(Modifier.width(8.dp))
                Box(
                    Modifier
                        .size(34.dp)
                        .squircleSurface(color = SurfaceCard, cornerRadius = 12.dp)
                        .squircleBorder(
                            width = 0.5.dp,
                            color = BorderGray,
                            cornerRadius = 12.dp
                        )
                        .tap { onClose() },
                    contentAlignment = Alignment.Center
                ) { IcClose(TextSecondary, side = 15.dp) }
            }

            if (sel.isEmpty()) {
                //搜索框：miuix 卡片 + 圆角描边，高度跟着头部一起加大
                Row(
                    Modifier
                        .fillMaxWidth()
                        .squircleSurface(color = SurfaceCard, cornerRadius = 14.dp)
                        .squircleBorder(
                            width = 0.5.dp,
                            color = BorderGray,
                            cornerRadius = 14.dp
                        )
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IcSearch(TextSecondary, side = 15.dp)
                    Spacer(Modifier.width(8.dp))
                    Box(Modifier.weight(1f)) {
                        if (q.isEmpty()) Text(stringResource(R.string.dw_search), fontSize = 12.sp, color = TextSecondary)
                        BasicTextField(
                            value = q,
                            onValueChange = { q = it },
                            textStyle = TextStyle(fontSize = 12.sp, color = TextPrimary),
                            singleLine = true,
                            cursorBrush = SolidColor(AccentBlue),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (q.isNotEmpty()) {
                        Box(Modifier.size(18.dp).tap { q = "" }, contentAlignment = Alignment.Center) {
                            IcClose(TextSecondary, side = 10.dp)
                        }
                    }
                }
            } else {
                //多选工具条：就地顶掉搜索框，同款 miuix 卡片（强调色）
                Row(
                    Modifier
                        .fillMaxWidth()
                        .squircleSurface(color = AccentBlueSoft, cornerRadius = 14.dp)
                        .squircleBorder(width = 0.8.dp, color = AccentBlue, cornerRadius = 14.dp)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.dw_selected, sel.size), fontSize = 12.sp, color = AccentBlue)
                    Spacer(Modifier.weight(1f))
                    Text(
                        stringResource(R.string.dw_all),
                        fontSize = 12.sp,
                        color = TextSecondary,
                        modifier = Modifier
                            .tap { sel = shown.map { it.id }.toSet() }
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                    Text(
                        stringResource(R.string.dw_cancel),
                        fontSize = 12.sp,
                        color = TextSecondary,
                        modifier = Modifier
                            .tap { sel = emptySet() }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                // One row renderer shared by the flat list and the grouped list
                val row: @Composable (SessionRow) -> Unit = { s ->
                    SessionItem(
                        s = s,
                        active = s.id == curId,
                        checked = sel.contains(s.id),
                        selecting = sel.isNotEmpty(),
                        // Non-selecting tap opens the session, selecting tap toggles it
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
                        // Dragging after the long press moves the highlight over the menu rows
                        onDrag = { p -> menuHot = menuHit(menuRects, p) },
                        onRelease = { p ->
                            val i = menuHit(menuRects, p)
                            menuHot = -1
                            if (i >= 0) commitMenu(s, i)
                        }
                    )
                }
                if (Cfg.seNewDrawer) {
                    // New drawer: no per-row borders, title only, bucketed by last activity
                    drawerBuckets(shown).forEach { (titleRes, rows) ->
                        item(key = "hdr_" + titleRes) { DrawerGroupHeader(stringResource(titleRes)) }
                        items(rows, key = { it.id }) { s -> row(s) }
                    }
                } else {
                    items(shown, key = { it.id }) { s -> row(s) }
                }
                if (shown.isEmpty()) {
                    item {
                        Text(
                            if (h == null) stringResource(R.string.dw_empty) else stringResource(R.string.dw_no_match),
                            fontSize = 11.sp,
                            color = TextSecondary,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            if (toast.isNotBlank()) {
                Text(
                    toast,
                    fontSize = 10.sp,
                    color = TextSecondary,
                    maxLines = 1,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp)
                )
            }

            if (sel.isEmpty()) {
                // Account row: avatar on the left, user name next to it, overflow dots on the right open settings
                Row(
                    Modifier.fillMaxWidth().padding(bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.size(30.dp).tap { accOpen = true }) { GhFace(30.dp) }
                    Spacer(Modifier.width(9.dp))
                    Text(
                        if (GitHubLogin.logged) "@" + GitHubLogin.user() else stringResource(R.string.tx_63e85df1),
                        fontSize = 12.sp,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        Modifier.size(30.dp).tap {
                            toast = ""
                            accOpen = false
                            onOpenSettings()
                        },
                        contentAlignment = Alignment.Center
                    ) {
                        IcMoreDots(TextPrimary.copy(alpha = 0.55f), side = 18.dp)
                    }
                }
            } else {
                //多选态：底部换成改名 / 删除；改名只对单条开放
                Row(
                    Modifier.fillMaxWidth().padding(bottom = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DrawerAction(stringResource(R.string.dw_rename), Modifier.weight(1f), enabled = sel.size == 1) {
                        //改名不另开弹窗：直接拉起菜单并落在就地编辑态
                        shown.firstOrNull { sel.contains(it.id) }?.let { s ->
                            menuRect = rowRects[s.id] ?: Rect.Zero
                            menu = s
                            menuEdit = true
                            menuConfirm = false
                            menuHot = -1
                            sel = emptySet()
                        }
                    }
                    DrawerAction(
                        if (bulkConfirm) stringResource(R.string.dw_del_confirm) else stringResource(R.string.dw_del),
                        Modifier.weight(1f),
                        danger = true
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

        // Account card: anchored above the avatar, scales out of its bottom left corner.
        // The tap catcher only exists while open so the exit animation can still play.
        if (accOpen) {
            Box(Modifier.fillMaxSize().tap { if (!GhUi.busy) accOpen = false })
        }
        // The drawer sits outside the page level ime padding, so the card lifts itself while typing.
        // Status bar, navigation bar and keyboard are all subtracted from the card budget here,
        // otherwise a tall card gets clipped by the panel bounds at both ends.
        val dens = LocalDensity.current
        val imePx = WindowInsets.ime.getBottom(dens).let { if (it > 0) it else Ime.fallback }
        val imeDp = with(dens) { imePx.toDp() }
        val navbarDp = with(dens) { WindowInsets.navigationBars.getBottom(dens).toDp() }
        val statusDp = with(dens) { WindowInsets.statusBars.getBottom(dens).toDp() }
        // Card scroll state is hoisted: the keyboard shrinks the card, so it has to follow
        val cardScroll = rememberScrollState()
        // Type anything in the card and it pins itself to the bottom, otherwise the focused
        // field ends up half hidden behind the keyboard
        LaunchedEffect(accOpen, imePx > 0) {
            if (!accOpen || imePx <= 0) return@LaunchedEffect
            snapshotFlow { cardScroll.maxValue }.collect { if (it > 0) cardScroll.animateScrollTo(it) }
        }
        BoxWithConstraints(Modifier.fillMaxSize()) {
        // Room left between the status bar and the account row below the card
        val maxCardH = (maxHeight - statusDp - navbarDp - imeDp - 64.dp).coerceAtLeast(160.dp)
        AnimatedVisibility(
            visible = accOpen,
            enter = fadeIn(tween(140)) + scaleIn(
                initialScale = 0.82f,
                transformOrigin = TransformOrigin(0f, 1f),
                animationSpec = spring(dampingRatio = 0.78f, stiffness = 500f)
            ),
            exit = fadeOut(tween(110)) + scaleOut(
                targetScale = 0.9f,
                transformOrigin = TransformOrigin(0f, 1f),
                animationSpec = tween(120)
            ),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 14.dp, end = 14.dp, bottom = navbarDp + imeDp + 56.dp)
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = maxCardH)
                    .verticalScroll(cardScroll)
                    .background(SurfaceWhite, RoundedCornerShape(16.dp))
                    .border(1.dp, BorderGray, RoundedCornerShape(16.dp))
                    .tap { }
                    .padding(16.dp)
            ) {
                GhCardBody(onClose = { if (!GhUi.busy) accOpen = false })
            }
        }
        }

        // The menu hangs off the long-pressed row: above when the row sits in the lower half,
        // below otherwise. Positions are in root space and converted back to panel-local here.
        val gap = with(LocalDensity.current) { 4.dp.roundToPx() }
        val rowLocal = menuRect.top.toInt() - boxTop
        val rowH = menuRect.height.toInt()
        val menuBelow = rowLocal + rowH / 2 < boxH / 2
        val menuDy = if (menuBelow) rowLocal + rowH + gap else rowLocal - gap - boxH
        if (menu != null) {
            // Transparent catcher over the whole panel: a tap outside the menu closes it
            Box(Modifier.fillMaxSize().tap { closeMenu() })
        }
        // AnimatedVisibility keeps the last session around while the exit frame plays, so the
        // menu never collapses into an empty box mid animation. Only layout based transitions
        // are used (expand / shrink): scale would make the recorded row bounds stale.
        AnimatedVisibility(
            visible = menu != null,
            enter = fadeIn(tween(120)) + expandVertically(
                expandFrom = if (menuBelow) Alignment.Top else Alignment.Bottom,
                animationSpec = tween(170)
            ),
            exit = fadeOut(tween(100)) + shrinkVertically(
                shrinkTowards = if (menuBelow) Alignment.Top else Alignment.Bottom,
                animationSpec = tween(120)
            ),
            modifier = Modifier
                .align(if (menuBelow) Alignment.TopEnd else Alignment.BottomEnd)
                .offset { IntOffset(0, menuDy) }
                .padding(end = 10.dp)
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
                    }
                )
            }
        }
    }

} //侧边栏

@Composable
private fun DrawerAction(
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    danger: Boolean = false,
    onClick: () -> Unit
) {
    // Bottom action: same miuix rounded card (danger items get the red wash and red ink).
    // The armed state animates so the second tap lands on a visibly different target.
    val on by animateFloatAsState(if (enabled) 1f else 0.45f, tween(140), label = "actOn")
    val face by animateColorAsState(
        targetValue = if (danger) DangerRedSoft else SurfaceCard,
        animationSpec = tween(160),
        label = "actFace"
    )
    Box(
        modifier
            .alpha(on)
            .squircleSurface(color = face, cornerRadius = 16.dp)
            .squircleBorder(
                width = 0.5.dp,
                color = if (danger) Color.Transparent else MiuixTheme.colorScheme.outline.copy(alpha = 0.4f),
                cornerRadius = 16.dp
            )
            .tap(enabled = enabled) { onClick() }
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            fontSize = 11.sp,
            color = when {
                !enabled -> TextSecondary
                danger -> DangerRed
                else -> TextPrimary
            }
        )
    }
} //底部纯文字按钮（不再配图标）

// Time buckets for the new drawer layout, in display order. Pinned sessions come first,
// then buckets by last activity: today, yesterday, last 7 days, last 30 days, last year, older.
private val DRAWER_BUCKETS = listOf(
    R.string.dw_grp_pin,
    R.string.dw_grp_today,
    R.string.dw_grp_yday,
    R.string.dw_grp_week,
    R.string.dw_grp_month,
    R.string.dw_grp_year,
    R.string.dw_grp_old
)

// Assign a session to its bucket index based on updatedAt; 0 means pinned (checked before this)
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
} //bucket index

// Group sessions into (titleRes, rows) pairs; empty buckets are skipped, order kept
private fun drawerBuckets(rows: List<SessionRow>): List<Pair<Int, List<SessionRow>>> {
    val now = System.currentTimeMillis()
    val groups = rows.groupBy { bucketOf(it, now) }
    return DRAWER_BUCKETS.mapIndexedNotNull { idx, res ->
        groups[idx]?.takeIf { it.isNotEmpty() }?.let { res to it }
    }
} //bucketed list

// Small caption that heads each time bucket, with generous top spacing to separate groups
@Composable
private fun DrawerGroupHeader(text: String) {
    Text(
        text,
        fontSize = 10.sp,
        color = TextSecondary,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(start = 6.dp, top = 12.dp, bottom = 4.dp)
    )
} //bucket header

/**
 * Visual decisions for one session row, kept pure so the rules can be asserted without Compose.
 *
 * Rounded corners grow with the drawer width bump, and horizontal padding grows with them:
 * the drawer got wider (88% of the screen instead of 84%), so a row needs more inner air to
 * look intentional rather than stretched.
 */
internal data class RowLook(
    val cornerDp: Float,
    val padH: Float,
    val borderAlpha: Float,
    val accentInk: Boolean
)

/**
 * Face of the session menu card.
 *
 * The menu floats over the drawer, so it never follows the "card opacity" setting: at low
 * opacity the face vanished and only the drop shadow ring stayed visible.
 */
internal fun menuFace(base: Color = SurfaceCard): Color = base.copy(alpha = 1f)

/** Derive the row look from its state. Compact rows stay tighter but get a larger radius. */
internal fun rowLook(active: Boolean, checked: Boolean, compact: Boolean): RowLook = RowLook(
    cornerDp = if (compact) 12f else 16f,
    padH = if (compact) 8f else 12f,
    borderAlpha = if (compact || active || checked) 0f else 0.35f,
    accentInk = active || checked
)

/** Menu actions reachable by finger drag; the index order matches MenuRow order in SessionMenu. */
internal enum class MenuAct { Pin, Edit, Multi, AskDel, Del, None }

/** Map a menu row index to the action it commits, taking the delete confirmation state into account. */
internal fun menuActOf(index: Int, confirmDel: Boolean): MenuAct = when (index) {
    0 -> MenuAct.Pin
    1 -> MenuAct.Edit
    2 -> MenuAct.Multi
    3 -> if (confirmDel) MenuAct.Del else MenuAct.AskDel
    else -> MenuAct.None
}

/**
 * Hit test the menu rows against a pointer position in root coordinates.
 * Returns the row index under the point, or -1 when the finger is outside every row.
 */
internal fun menuHit(rects: Map<Int, Rect>, p: Offset): Int =
    rects.entries.firstOrNull { it.value.contains(p) }?.key ?: -1

/**
 * Tap to open, long press to open the menu, then keep the finger down and slide to pick an item.
 *
 * The plain `combinedClickable` ends the gesture as soon as the long press fires, so sliding after
 * the menu opens would do nothing. Here one gesture stream owns all three phases: the long press
 * opens the menu, every move reports the finger position, and lifting fires [onRelease] so the
 * item under the finger is chosen. Moving past the touch slop before the timeout counts as a list
 * scroll and stays silent, so scrolling never opens a menu or fires a tap.
 */
private fun Modifier.tapLongDrag(
    onTap: () -> Unit,
    onLong: () -> Unit,
    onDrag: (Offset) -> Unit,
    onRelease: (Offset) -> Unit
): Modifier = this.pointerInput(Unit) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        var fired = false
        var up = false
        var last = down.position
        while (!fired) {
            val remain = down.uptimeMillis + viewConfiguration.longPressTimeoutMillis - SystemClock.uptimeMillis()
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
            // Moved before the long press: this is a list scroll, leave the event unconsumed
            if ((last - down.position).getDistance() > viewConfiguration.touchSlop) break
        }
        if (!fired) {
            if (up) onTap()
            return@awaitEachGesture
        }
        onLong()
        // Finger stays down: every move drives the highlight, lifting commits the pick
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
    onRelease: (Offset) -> Unit = {}
) {
    // The row's own bounds in root coordinates: the menu anchors to them, and drag positions
    // reported in local coordinates are converted back to root before hit testing menu items.
    var rowRect by remember { mutableStateOf(Rect.Zero) }
    // Selected / active rows fade instead of snapping, so a tap settles like a miuix surface
    val look = rowLook(active, checked, compact)
    val bgTarget = when {
        checked -> AccentBlueSoft
        // New drawer keeps a flat list: the active row no longer draws a filled card
        active -> if (compact) Color.Transparent else MiuixTheme.colorScheme.surface
        else -> Color.Transparent
    }
    val bg by animateColorAsState(targetValue = bgTarget, animationSpec = tween(180), label = "rowBg")
    val ink by animateColorAsState(
        targetValue = if (look.accentInk) AccentBlue else TextPrimary,
        animationSpec = tween(180),
        label = "rowInk"
    )
    val borderAlpha by animateFloatAsState(
        targetValue = look.borderAlpha,
        animationSpec = tween(180),
        label = "rowBorder"
    )
    val checkScale by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = tween(160),
        label = "rowCheck"
    )
    val radius = look.cornerDp.dp
    Row(
        Modifier
            .fillMaxWidth()
            .squircleSurface(color = bg, cornerRadius = radius)
            .squircleBorder(
                // Compact mode drops the hairline border on every row
                width = 0.5.dp,
                color = MiuixTheme.colorScheme.outline.copy(alpha = borderAlpha),
                cornerRadius = radius
            )
            .onGloballyPositioned {
                rowRect = it.boundsInRoot()
                onBounds(rowRect)
            }
            .tapLongDrag(
                onTap = onClick,
                onLong = { onLong(rowRect) },
                // Local drag positions are lifted to root so the menu can hit test its own rows
                onDrag = { onDrag(Offset(rowRect.left + it.x, rowRect.top + it.y)) },
                onRelease = { onRelease(Offset(rowRect.left + it.x, rowRect.top + it.y)) }
            )
            .padding(
                start = look.padH.dp,
                end = look.padH.dp,
                top = if (compact) 7.dp else 9.dp,
                bottom = if (compact) 7.dp else 9.dp
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (selecting) {
            Box(
                Modifier
                    .size(15.dp)
                    .liquidBg(CircleShape, tint = if (checked) AccentBlue else Color.Transparent)
                    .border(1.5.dp, if (checked) AccentBlue else BorderGray, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (checked) {
                    Icon(
                        Icons.Filled.Check,
                        contentDescription = null,
                        tint = OnAccent,
                        modifier = Modifier.size(11.dp).graphicsLayer { scaleX = checkScale; scaleY = checkScale }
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
                    modifier = Modifier.weight(1f, fill = false)
                )
                // Compact rows are title-only, so the pin mark is dropped there
                if (s.pinned && !compact) {
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        Icons.Filled.PushPin,
                        contentDescription = stringResource(R.string.dw_pinned),
                        tint = AccentBlue,
                        modifier = Modifier.size(11.dp)
                    )
                }
            }
            //副标题优先用 AI 生成的那句描述，还没生成就退回最后一条消息预览
            val sub = s.descr.ifBlank { s.preview.replace("\n", " ") }
            if (sub.isNotBlank() && !compact) {
                Text(
                    sub.take(40),
                    fontSize = 10.sp,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
} //会话行：标题 + 副标题，多选态左侧圆圈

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
    onRename: (String) -> Unit
) {
    var name by remember(s.id) { mutableStateOf(s.title) }
    // miuix solid card: same face and radius vocabulary as the settings cards.
    // The outer shadow sits on the same 12dp radius so it hugs the squircle surface.
    // The menu is a popup surface, so it stays fully opaque and ignores the global
    // "card opacity" setting: at low opacity the face vanished and only the shadow ring remained.
    Card(
        modifier = modifier
            .widthIn(min = 128.dp, max = 150.dp)
            .shadow(10.dp, RoundedCornerShape(12.dp))
            // Swallow taps here so tapping a divider or the padding never reaches the scrim
            .tap { },
        cornerRadius = 12.dp,
        insideMargin = PaddingValues(vertical = 3.dp),
        colors = CardDefaults.defaultColors(color = menuFace())
    ) {
        // Switching between the action list and the in place rename editor grows and
        // shrinks the card instead of snapping to the new height.
        AnimatedContent(
            targetState = editing,
            transitionSpec = {
                (fadeIn(tween(140)) + expandVertically(tween(160), expandFrom = Alignment.Top))
                    .togetherWith(fadeOut(tween(110)) + shrinkVertically(tween(140), shrinkTowards = Alignment.Top))
            },
            label = "menuEdit"
        ) { edit ->
            if (edit) {
                Column(Modifier.fillMaxWidth()) {
                    Text(
                        s.title.ifBlank { stringResource(R.string.ag_new_session) },
                        fontSize = 9.sp,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = 10.dp, end = 10.dp, top = 4.dp, bottom = 3.dp)
                    )
                    BasicTextField(
                        value = name,
                        onValueChange = { name = it },
                        textStyle = TextStyle(fontSize = 12.sp, color = TextPrimary),
                        singleLine = true,
                        cursorBrush = SolidColor(AccentBlue),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 9.dp)
                            .liquidBg(RoundedCornerShape(7.dp), tint = SurfaceMuted)
                            .padding(horizontal = 7.dp, vertical = 6.dp)
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 9.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MenuBtn(stringResource(R.string.dw_cancel), false, Modifier.weight(1f)) { onCancelEdit() }
                        MenuBtn(stringResource(R.string.dw_save), true, Modifier.weight(1f)) { onRename(name) }
                    }
                    Spacer(Modifier.height(3.dp))
                }
            } else {
                Column(Modifier.fillMaxWidth()) {
                    // Row indexes match MenuAct order, the drag hit test resolves them back to actions
                    MenuRow(
                        Icons.Filled.PushPin,
                        if (s.pinned) stringResource(R.string.dw_unpin) else stringResource(R.string.dw_pin),
                        hot = hot == 0,
                        modifier = Modifier.onGloballyPositioned { onRowRect(0, it.boundsInRoot()) }
                    ) { onAct(0) }
                    MenuDivider()
                    MenuRow(
                        Icons.Filled.Edit,
                        stringResource(R.string.dw_rename_menu),
                        hot = hot == 1,
                        modifier = Modifier.onGloballyPositioned { onRowRect(1, it.boundsInRoot()) }
                    ) { onAct(1) }
                    MenuDivider()
                    MenuRow(
                        Icons.Filled.Check,
                        stringResource(R.string.dw_multi),
                        hot = hot == 2,
                        modifier = Modifier.onGloballyPositioned { onRowRect(2, it.boundsInRoot()) }
                    ) { onAct(2) }
                    MenuDivider()
                    MenuRow(
                        Icons.Filled.Delete,
                        if (confirmDel) stringResource(R.string.dw_del_confirm) else stringResource(R.string.dw_del),
                        danger = true,
                        armed = confirmDel,
                        hot = hot == 3,
                        modifier = Modifier.onGloballyPositioned { onRowRect(3, it.boundsInRoot()) }
                    ) { onAct(3) }
                }
            }
        }
    }
} //长按会话弹出的菜单（置顶 / 改名就地编辑 / 多选 / 删除二次确认）

@Composable
private fun MenuRow(
    icon: ImageVector,
    label: String,
    danger: Boolean = false,
    armed: Boolean = false,
    hot: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val tint = if (danger) DangerRed else TextPrimary
    // Three washes, one animation: the armed row turns red, the finger-dragged row turns
    // accent tinted, everything else stays clear
    val wash by animateColorAsState(
        targetValue = when {
            armed -> DangerRedSoft
            hot -> if (danger) DangerRedSoft else AccentBlueSoft
            else -> Color.Transparent
        },
        animationSpec = tween(120),
        label = "menuWash"
    )
    Row(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 1.dp)
            .liquidBg(RoundedCornerShape(9.dp), tint = wash)
            .tap { onClick() }
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(12.dp))
        Spacer(Modifier.width(8.dp))
        Text(label, fontSize = 11.sp, color = tint, maxLines = 1)
    }
} //菜单一行：图标 + 文字

@Composable
private fun MenuDivider() {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(start = 30.dp, end = 10.dp)
            .height(1.dp)
            .background(BorderGray.copy(alpha = 0.45f))
    )
} //菜单条目之间的细分割线

@Composable
private fun MenuBtn(label: String, primary: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Text(
        label,
        fontSize = 11.sp,
        color = if (primary) OnAccent else TextSecondary,
        textAlign = TextAlign.Center,
        modifier = modifier
            .liquidBg(RoundedCornerShape(7.dp), tint = if (primary) AccentBlue else SurfaceMuted)
            .tap { onClick() }
            .padding(vertical = 7.dp)
    )
} //菜单底部两个小按钮