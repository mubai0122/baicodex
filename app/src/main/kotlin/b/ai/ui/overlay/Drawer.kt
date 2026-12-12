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
import b.ai.ui.widget.tapLong
import b.ai.net.api.llm.text
import top.yukonga.miuix.kmp.squircle.squircleSurface
import top.yukonga.miuix.kmp.squircle.squircleBorder
import top.yukonga.miuix.kmp.theme.MiuixTheme

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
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
    //长按那一行在屏幕上的位置，菜单按它决定往上挂还是往下挂
    var menuY by remember { mutableIntStateOf(0) }
    var menuH by remember { mutableIntStateOf(0) }
    //面板自身的顶边与高度，用来把屏幕坐标换算成面板内坐标
    var boxTop by remember { mutableIntStateOf(0) }
    var boxH by remember { mutableIntStateOf(0) }
    //菜单内部三态：默认 / 就地改名 / 等二次确认删除
    var menuEdit by remember { mutableStateOf(false) }
    var menuConfirm by remember { mutableStateOf(false) }
    var bulkConfirm by remember { mutableStateOf(false) }
    var toast by remember { mutableStateOf("") }
    //非空 = 多选模式：长按任意会话进来，集合里就是被选中的会话 id
    var sel by remember { mutableStateOf<Set<String>>(emptySet()) }
    // The account card docks next to the avatar instead of opening a centred dialog
    var accOpen by remember { mutableStateOf(false) }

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
                        onLong = { y, h ->
                            menuY = y
                            menuH = h
                            menu = s
                            menuEdit = false
                            menuConfirm = false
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
                            menu = s
                            menuEdit = true
                            menuConfirm = false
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

        menu?.let { s ->
            //以面板中线为界：长按那行在上半屏就往下挂，在下半屏就往上翻
            val gap = with(LocalDensity.current) { 4.dp.roundToPx() }
            val rowLocal = menuY - boxTop
            val below = rowLocal + menuH / 2 < boxH / 2
            val dy = if (below) rowLocal + menuH + gap else rowLocal - gap - boxH
            //透明层贴满面板，负责把菜单外的点击吃掉当关闭
            Box(Modifier.fillMaxSize().tap { menu = null; menuEdit = false; menuConfirm = false })
            SessionMenu(
                s = s,
                editing = menuEdit,
                confirmDel = menuConfirm,
                modifier = Modifier
                    .align(if (below) Alignment.TopEnd else Alignment.BottomEnd)
                    .offset { IntOffset(0, dy) }
                    .padding(end = 10.dp),
                onPin = {
                    Agent.pinSession(s.id, !s.pinned)
                    menu = null
                    menuEdit = false
                },
                onEdit = { menuEdit = true },
                onCancelEdit = { menuEdit = false },
                onRename = { t ->
                    Agent.renameSession(s.id, t)
                    menu = null
                    menuEdit = false
                },
                onAskDelete = { menuConfirm = true },
                onDelete = {
                    Agent.deleteSessions(setOf(s.id))
                    menu = null
                    menuConfirm = false
                },
                onMulti = {
                    //进多选并把这行勾上，菜单随即关掉
                    menu = null
                    sel = setOf(s.id)
                }
            )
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
    //底部操作按钮：同款 miuix 圆角卡片（危险项用红底红字）
    Box(
        modifier
            .squircleSurface(
                color = if (danger) DangerRedSoft else SurfaceCard,
                cornerRadius = 12.dp
            )
            .squircleBorder(
                width = 0.5.dp,
                color = if (danger) Color.Transparent else MiuixTheme.colorScheme.outline.copy(alpha = 0.4f),
                cornerRadius = 12.dp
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

@Composable
private fun SessionItem(
    s: SessionRow,
    active: Boolean,
    checked: Boolean,
    selecting: Boolean,
    compact: Boolean = false,
    onClick: () -> Unit,
    onLong: (y: Int, h: Int) -> Unit
) {
    //本行在屏幕上的位置，长按时交给面板决定菜单往上还是往下挂
    var rowY by remember { mutableIntStateOf(0) }
    var rowH by remember { mutableIntStateOf(0) }
    //勾选行用浅蓝卡片区分；多选态下不再透出右侧「⋯」，整行只认点击 / 长按
    //会话行统一走 miuix 圆角卡片，抽屉里不再混用自绘胶囊
    val bg = when {
        checked -> AccentBlueSoft
        // New drawer keeps a flat list: the active row no longer draws a filled card
        active -> if (compact) Color.Transparent else MiuixTheme.colorScheme.surface
        else -> Color.Transparent
    }
    Row(
        Modifier
            .fillMaxWidth()
            .squircleSurface(color = bg, cornerRadius = if (compact) 10.dp else 14.dp)
            .squircleBorder(
                // Compact mode drops the hairline border on every row
                width = 0.5.dp,
                color = MiuixTheme.colorScheme.outline.copy(
                    alpha = if (compact || active || checked) 0f else 0.35f
                ),
                cornerRadius = if (compact) 10.dp else 14.dp
            )
            .onGloballyPositioned {
                rowY = it.positionInRoot().y.toInt()
                rowH = it.size.height
            }
            .tapLong(onClick = onClick, onLong = { onLong(rowY, rowH) })
            .padding(
                start = if (compact) 6.dp else 10.dp,
                end = if (compact) 6.dp else 10.dp,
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
                        modifier = Modifier.size(11.dp)
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
        }
        Column(Modifier.weight(1f)) {
            //置顶的会话在标题后面挂一颗小星，一眼能看出哪些被钉住了
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    s.title.ifBlank { stringResource(R.string.ag_new_session) },
                    fontSize = 13.sp,
                    color = if (active || checked) AccentBlue else TextPrimary,
                    fontWeight = if (active || checked) FontWeight.Medium else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                // Compact rows are title-only, so the pin star is dropped there
                if (s.pinned && !compact) {
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        Icons.Filled.Star,
                        contentDescription = stringResource(R.string.dw_pinned),
                        tint = AccentBlue,
                        modifier = Modifier.size(10.dp)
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
    modifier: Modifier = Modifier,
    onPin: () -> Unit,
    onEdit: () -> Unit,
    onCancelEdit: () -> Unit,
    onRename: (String) -> Unit,
    onAskDelete: () -> Unit,
    onDelete: () -> Unit,
    onMulti: () -> Unit
) {
    var name by remember(s.id) { mutableStateOf(s.title) }
    Column(
        modifier
            .widthIn(min = 128.dp, max = 150.dp)
            .shadow(10.dp, RoundedCornerShape(12.dp))
            .liquidBg(RoundedCornerShape(12.dp))
            .tap { }
            .padding(vertical = 3.dp)
    ) {
            if (editing) {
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
            } else {
                MenuRow(Icons.Filled.Star, if (s.pinned) stringResource(R.string.dw_unpin) else stringResource(R.string.dw_pin)) { onPin() }
                MenuDivider()
                MenuRow(Icons.Filled.Edit, stringResource(R.string.dw_rename_menu)) { onEdit() }
                MenuDivider()
                MenuRow(Icons.Filled.Check, stringResource(R.string.dw_multi)) { onMulti() }
                MenuDivider()
                MenuRow(
                    Icons.Filled.Delete,
                    if (confirmDel) stringResource(R.string.dw_del_confirm) else stringResource(R.string.dw_del),
                    danger = true
                ) { if (confirmDel) onDelete() else onAskDelete() }
            }
    }
} //长按会话弹出的菜单（置顶 / 改名就地编辑 / 多选 / 删除二次确认）

@Composable
private fun MenuRow(icon: ImageVector, label: String, danger: Boolean = false, onClick: () -> Unit) {
    val tint = if (danger) DangerRed else TextPrimary
    Row(
        Modifier
            .fillMaxWidth()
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