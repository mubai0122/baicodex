/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:24
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.screen.settings.ia

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.R
import b.ai.core.cfg.app.Cfg
import b.ai.core.cfg.io.Paths
import b.ai.device.fs.Workspace
import b.ai.ui.glass.fx.GlassPerf
import b.ai.ui.glass.fx.ProvideCardBackdrop
import b.ai.ui.glass.panel.backdropPageInset
import b.ai.ui.glass.panel.drawPageBg
import b.ai.ui.glass.fx.glassPageLayer
import b.ai.ui.glass.fx.glassScrollState
import b.ai.ui.glass.panel.pageBg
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
import b.ai.ui.screen.settings.kit.*
import b.ai.ui.screen.settings.kit.sec.*
import b.ai.ui.screen.settings.model.card.prov.*
import b.ai.ui.screen.settings.model.card.sec.*
import b.ai.ui.screen.settings.model.local.*
import b.ai.ui.screen.settings.model.local.dlg.*
import b.ai.ui.screen.settings.model.setup.*
import b.ai.ui.screen.settings.model.setup.pick.*
import b.ai.ui.screen.settings.perm.*
import b.ai.ui.screen.settings.perm.a11y.*
import b.ai.ui.screen.settings.ui.*
import b.ai.ui.screen.settings.ui.sec.*
import b.ai.ui.theme.BgGray
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.widget.base.Field
import b.ai.ui.widget.base.GhostButton
import b.ai.ui.widget.kit.GlassBackKey
import b.ai.ui.widget.base.PrimaryButton
import b.ai.ui.widget.base.set.SeCard
import b.ai.ui.widget.base.SectionTitle
import b.ai.ui.widget.base.set.seSecIconOn
import b.ai.ui.widget.kit.sheet.WsPickerBody
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun WorkspaceScreen(backProgress: Float = 0f, onBack: () -> Unit) {
    val ctx = LocalContext.current
    var picking by remember { mutableStateOf(false) }
    var draft by remember { mutableStateOf(Workspace.path()) }
    var files by remember { mutableIntStateOf(0) }
    var dirs by remember { mutableIntStateOf(0) }
    var bytes by remember { mutableLongStateOf(0L) }
    var tree by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf("") }

    var ver by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()
    remember {
        GlassPerf.switched()
        Unit
    }

    fun reload() {
        scope.launch {
            busy = true
            val list = withContext(Dispatchers.IO) { Workspace.scan() }
            files = list.count { !it.dir }
            dirs = list.count { it.dir }
            bytes = list.filter { !it.dir }.sumOf { it.size }
            tree = withContext(Dispatchers.IO) { Workspace.tree() }
            busy = false
        }
    }

    LaunchedEffect(ver) {
        draft = Workspace.path()
        reload()
    }

    fun bindTo(p: String) {
        scope.launch {
            busy = true
            val ok = withContext(Dispatchers.IO) { Workspace.bind(p) }
            note = ctx.getString(if (ok) R.string.wp_bound_ok else R.string.wp_bind_fail)
            busy = false
            picking = false
            ver++
        }
    }

    BackHandler(enabled = picking) { picking = false }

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

    ProvideCardBackdrop(cardBackdrop) {
        Box(
            Modifier.fillMaxSize().graphicsLayer {
                translationX = size.width * 0.22f * backProgress
                scaleX = 1f - 0.05f * backProgress
                scaleY = 1f - 0.05f * backProgress
                alpha = (1f - 0.55f * backProgress).coerceIn(0f, 1f)
            },
        ) {
            Box(Modifier.fillMaxSize().layerBackdrop(cardBackdrop).pageBg())
            Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                Column(Modifier.fillMaxSize().glassPageLayer(pageBackdrop)) {
                    if (picking) {
                        Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
                            Spacer(Modifier.height(36.dp))
                            WsPickerBody(
                                start = Workspace.path(),
                                onCancel = { picking = false },
                                onPick = { p -> bindTo(p) },
                            )
                        }
                    } else {
                        Column(
                            Modifier.weight(1f)
                                .fillMaxWidth()
                                .verticalScroll(glassScrollState())
                                .padding(horizontal = 16.dp),
                        ) {
                            Spacer(Modifier.height(36.dp))
                            SectionTitle(
                                stringResource(R.string.wp_title),
                                stringResource(R.string.wp_title_d),
                                icon = seSecIconOn(Cfg.seNewPrefix, R.string.wp_title),
                            )
                            SeCard {
                                CapSwitch(
                                    stringResource(R.string.wp_auto),
                                    stringResource(R.string.wp_auto_d),
                                    Cfg.autoBindWorkspace,
                                ) { on ->
                                    Cfg.autoBindWorkspace = on

                                    if (!on) Workspace.unbind()
                                    Workspace.invalidate()
                                    ver++
                                }
                                Spacer(Modifier.height(10.dp))

                                Text(
                                    when {
                                        Workspace.custom() ->
                                            stringResource(R.string.wp_bound, Workspace.path())
                                        !Cfg.autoBindWorkspace ->
                                            stringResource(R.string.wp_shared, Workspace.path())
                                        Workspace.path().isEmpty() ->
                                            stringResource(R.string.wp_unbound)
                                        else -> stringResource(R.string.wp_cur, Workspace.path())
                                    },
                                    fontSize = 13.sp,
                                    color = TextPrimary,
                                    maxLines = 3,
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    if (Workspace.path().isEmpty()) stringResource(R.string.wp_none)
                                    else
                                        stringResource(
                                            R.string.wp_stat,
                                            files,
                                            dirs,
                                            Workspace.human(bytes),
                                        ),
                                    fontSize = 11.sp,
                                    color = TextSecondary,
                                    maxLines = 3,
                                )
                            }
                            Spacer(Modifier.height(14.dp))
                            SectionTitle(stringResource(R.string.wp_path), icon = seSecIconOn(Cfg.seNewPrefix, R.string.wp_path))
                            SeCard {
                                Field(
                                    stringResource(R.string.wp_path),
                                    draft,
                                    { draft = it },
                                    placeholder =
                                        "${Paths.base().absolutePath}/xxxx-xxxx-xxxx-xxxx-xxxx-xxxx",
                                )
                                Spacer(Modifier.height(6.dp))
                                GhostButton(
                                    stringResource(R.string.wp_browse),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    picking = true
                                }
                                Spacer(Modifier.height(6.dp))

                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Workspace.quickPicks().forEach { (label, p) ->
                                        PolicyChip(
                                            label,
                                            Workspace.path() == p,
                                            Modifier.weight(1f),
                                        ) {
                                            draft = p
                                        }
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                GhostButton(
                                    stringResource(R.string.wp_reindex),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    scope.launch {
                                        busy = true
                                        val n = withContext(Dispatchers.IO) { Workspace.index() }
                                        note =
                                            if (n > 0)
                                                ctx.getString(
                                                    R.string.wp_reindex_ok,
                                                    Workspace.INDEX,
                                                    n,
                                                )
                                            else ctx.getString(R.string.wp_reindex_none)
                                        busy = false
                                        reload()
                                    }
                                }
                                if (note.isNotBlank()) {
                                    Spacer(Modifier.height(6.dp))
                                    Text(note, fontSize = 11.sp, color = TextSecondary)
                                }
                            }
                            Spacer(Modifier.height(14.dp))
                            SectionTitle(stringResource(R.string.wp_tree), icon = seSecIconOn(Cfg.seNewPrefix, R.string.wp_tree))
                            SeCard {
                                Text(
                                    when {
                                        busy -> stringResource(R.string.wp_scanning)
                                        tree.isBlank() -> stringResource(R.string.wp_tree_empty)
                                        else -> tree.take(1200)
                                    },
                                    fontSize = 10.sp,
                                    color = TextPrimary,
                                    fontFamily = FontFamily.Monospace,
                                )
                            }
                            Spacer(Modifier.height(24.dp))
                        }

                        Row(
                            Modifier.fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            PrimaryButton(
                                stringResource(R.string.wp_bind),
                                enabled = !busy,
                                modifier = Modifier.weight(1f).height(46.dp),
                            ) {
                                bindTo(draft)
                            }
                            GhostButton(
                                stringResource(R.string.wp_reset),
                                modifier = Modifier.weight(1f).height(46.dp),
                            ) {
                                Workspace.unbind()
                                note =
                                    if (Cfg.autoBindWorkspace) ctx.getString(R.string.wp_reset_ok)
                                    else ctx.getString(R.string.wp_reset_unbound)
                                ver++
                            }
                        }
                    }
                }

                GlassBackKey(
                    onBack = { if (picking) picking = false else onBack() },
                    modifier = Modifier.align(Alignment.TopEnd).padding(top = 8.dp, end = 12.dp),
                )
            }
        }
    }
}
