/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-24 11:00:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.screen.chat.main.menu

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import b.ai.MainActivity

internal const val EXTRA_SESSION = "chat_session"

object ChatIntentInbox {
    var session by mutableStateOf<String?>(null)
}

internal object SessionShortcut {

    private const val LABEL_MAX = 12

    fun pin(ctx: Context, sessionId: String, title: String): Boolean {
        if (sessionId.isEmpty()) return false
        if (!ShortcutManagerCompat.isRequestPinShortcutSupported(ctx)) return false
        val label = title.trim().ifEmpty { ctx.getString(b.ai.R.string.app_name) }.take(LABEL_MAX)
        val info =
            ShortcutInfoCompat.Builder(ctx, "chat_" + sessionId)
                .setShortLabel(label)
                .setLongLabel(label)
                .setIcon(IconCompat.createWithBitmap(appIcon(ctx)))
                .setIntent(
                    Intent(ctx, MainActivity::class.java)
                        .setAction(Intent.ACTION_MAIN)
                        .addCategory(Intent.CATEGORY_LAUNCHER)
                        .putExtra(EXTRA_SESSION, sessionId),
                )
                .build()
        return runCatching { ShortcutManagerCompat.requestPinShortcut(ctx, info, null) }
            .getOrDefault(false)
    }

    private fun appIcon(ctx: Context): Bitmap {
        val d = runCatching { ctx.packageManager.getApplicationIcon(ctx.packageName) }.getOrNull()
        val w = d?.intrinsicWidth?.takeIf { it > 0 } ?: 192
        val h = d?.intrinsicHeight?.takeIf { it > 0 } ?: 192
        val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        if (d != null) {
            d.setBounds(0, 0, w, h)
            d.draw(Canvas(b))
        }
        return b
    }
}
