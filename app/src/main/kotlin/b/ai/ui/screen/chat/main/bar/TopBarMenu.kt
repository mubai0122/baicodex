/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-24 10:20:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.screen.chat.main.bar

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddToHomeScreen
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import b.ai.R
import b.ai.ui.widget.kit.dlg.PlainPopupItem
import top.yukonga.miuix.kmp.glass.GlassPopupItem
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.glass.Add
import top.yukonga.miuix.kmp.icon.glass.More
import b.ai.ui.screen.chat.main.menu.MenuDeleteRow

// Order of the overflow menu rows: the three shortcuts kept from the old menu sit
// right after the new chat row, then the eight chat actions keep their fixed order
internal val topBarMenuIds =
    listOf(
        "new_chat",
        "workspace",
        "permission",
        "terminal",
        "pin",
        "lock",
        "share",
        "find",
        "home",
        "archive",
        "delete",
    )

internal sealed interface TopBarMenuAction {

    object NewChat : TopBarMenuAction

    object Workspace : TopBarMenuAction

    object Permission : TopBarMenuAction

    object Terminal : TopBarMenuAction

    object Pin : TopBarMenuAction

    object Lock : TopBarMenuAction

    object Share : TopBarMenuAction

    object Find : TopBarMenuAction

    object Home : TopBarMenuAction

    object Archive : TopBarMenuAction

    object Delete : TopBarMenuAction

    object Pending : TopBarMenuAction
}

internal fun topBarMenuActionOf(id: String): TopBarMenuAction =
    when (id) {
        "new_chat" -> TopBarMenuAction.NewChat
        "workspace" -> TopBarMenuAction.Workspace
        "permission" -> TopBarMenuAction.Permission
        "terminal" -> TopBarMenuAction.Terminal
        "pin" -> TopBarMenuAction.Pin
        "lock" -> TopBarMenuAction.Lock
        "share" -> TopBarMenuAction.Share
        "find" -> TopBarMenuAction.Find
        "home" -> TopBarMenuAction.Home
        "archive" -> TopBarMenuAction.Archive
        "delete" -> TopBarMenuAction.Delete
        else -> TopBarMenuAction.Pending
    }

internal data class MenuRowState(
    val pinned: Boolean = false,
    val locked: Boolean = false,
    val archived: Boolean = false,
)

internal enum class MenuPage {
    Rows,
    Find,
    Perm,
}

internal data class TopBarMenuRow(val id: String, val icon: ImageVector, val label: String)

@Composable
internal fun topBarMenuRows(
    state: MenuRowState = MenuRowState(),
    permMode: String = "follow",
): List<TopBarMenuRow> =
    listOf(
        TopBarMenuRow("new_chat", MiuixIcons.Glass.Add, stringResource(R.string.top_menu_new_chat)),
        TopBarMenuRow(
            "workspace",
            Icons.Filled.Folder,
            stringResource(R.string.top_menu_workspace),
        ),
        TopBarMenuRow(
            "permission",
            // The glyph follows the mode in force, just like the label on the same row
            permMenuIconOf(permMode),
            stringResource(permMenuLabelRes(permMode)),
        ),
        TopBarMenuRow(
            "terminal",
            Icons.Filled.Terminal,
            stringResource(R.string.top_menu_terminal),
        ),
        TopBarMenuRow(
            "pin",
            Icons.Filled.PushPin,
            stringResource(if (state.pinned) R.string.top_menu_unpin else R.string.top_menu_pin),
        ),
        TopBarMenuRow(
            "lock",
            if (state.locked) Icons.Filled.LockOpen else Icons.Filled.Lock,
            stringResource(if (state.locked) R.string.top_menu_unlock else R.string.top_menu_lock),
        ),
        TopBarMenuRow("share", Icons.Filled.Share, stringResource(R.string.top_menu_share)),
        TopBarMenuRow("find", Icons.Filled.Search, stringResource(R.string.top_menu_find)),
        TopBarMenuRow("home", Icons.Filled.AddToHomeScreen, stringResource(R.string.top_menu_home)),
        TopBarMenuRow(
            "archive",
            if (state.archived) Icons.Filled.Unarchive else Icons.Filled.Archive,
            stringResource(
                if (state.archived) R.string.top_menu_unarchive else R.string.top_menu_archive,
            ),
        ),
        TopBarMenuRow("delete", Icons.Filled.Delete, stringResource(R.string.top_menu_delete)),
    )

@Composable
internal fun TopBarMenuBody(
    glass: Boolean,
    state: MenuRowState,
    onPick: (String) -> Unit,
    permMode: String = "follow",
    onConfirmDelete: () -> Unit = {},
) {
    topBarMenuRows(state, permMode).forEach { row ->
        if (row.id == "delete") {
            // The delete row arms on the first tap and deletes on the second, never by a dialog
            MenuDeleteRow(glass = glass, onConfirmDelete = onConfirmDelete)
        } else {
            val pick = { onPick(row.id) }
            if (glass) {
                GlassPopupItem(text = row.label, icon = row.icon, onClick = pick)
            } else {
                PlainPopupItem(text = row.label, icon = row.icon, onClick = pick)
            }
        }
    }
}

internal const val MenuPageSlideMs = 220

// Tall enough to drop all eleven rows at once; the popup never scrolls
internal const val MenuRowsMaxHeightDp = 720f

internal fun pageSlideDir(targetPage: MenuPage): Int = if (targetPage == MenuPage.Rows) -1 else 1

@Composable
internal fun TopBarMenuPages(
    glass: Boolean,
    page: MenuPage,
    state: MenuRowState,
    onPick: (String) -> Unit,
    onConfirmDelete: () -> Unit,
    onJump: (Long) -> Unit,
    onBack: () -> Unit,
    permMode: String = "follow",
    onPickPerm: (String) -> Unit = {},
) {
    AnimatedContent(
        targetState = page,
        transitionSpec = {
            val dir = pageSlideDir(targetState)
            (slideInHorizontally(animationSpec = tween(MenuPageSlideMs)) { dir * it } +
                fadeIn(animationSpec = tween(MenuPageSlideMs))) togetherWith
                (slideOutHorizontally(animationSpec = tween(MenuPageSlideMs)) { -dir * it } +
                    fadeOut(animationSpec = tween(MenuPageSlideMs / 2)))
        },
        label = "topBarMenuPages",
    ) { p ->
        // No scroll anywhere here: the popup is sized tall enough to drop the whole list at once
        Column(Modifier.fillMaxWidth()) {
            when (p) {
                MenuPage.Rows ->
                    TopBarMenuBody(
                        glass = glass,
                        state = state,
                        onPick = onPick,
                        permMode = permMode,
                        onConfirmDelete = onConfirmDelete,
                    )
                MenuPage.Find -> ChatFindBody(glass = glass, onJump = onJump, onBack = onBack)
                MenuPage.Perm -> TopBarPermBody(permMode, onPickPerm, onBack)
            }
        }
    }
}

@Composable
internal fun TopBarMenuAnchorGlyph() {
    Icon(
        imageVector = MiuixIcons.Glass.More,
        contentDescription = null,
        modifier = Modifier.size(20.dp),
        tint = androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
    )
}