/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:26
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.screen.settings.ui

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import b.ai.MainActivity
import b.ai.R
import b.ai.core.cfg.app.Cfg
import b.ai.ui.theme.SurfaceMuted
import b.ai.ui.theme.TextSecondary
import b.ai.ui.widget.base.GhostButton
import b.ai.ui.widget.base.set.SeCard
import b.ai.ui.widget.base.SectionTitle
import b.ai.ui.widget.base.set.seSecIconOn

object AppIcons {

    private const val SIDE = 256

    fun square(ctx: Context, uri: Uri): Bitmap? {

        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        runCatching {
            ctx.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            }
        }
        if (opts.outWidth <= 0 || opts.outHeight <= 0) return null
        var sample = 1
        while (
            opts.outWidth / (sample * 2) >= SIDE && opts.outHeight / (sample * 2) >= SIDE
        ) sample *= 2
        val src =
            runCatching {
                ctx.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(
                        it,
                        null,
                        BitmapFactory.Options().apply { inSampleSize = sample },
                    )
                }
            }
                .getOrNull() ?: return null

        val side = minOf(src.width, src.height)
        val left = (src.width - side) / 2
        val top = (src.height - side) / 2
        val out = Bitmap.createBitmap(SIDE, SIDE, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)

        c.drawColor(android.graphics.Color.WHITE)
        c.drawBitmap(
            src,
            Rect(left, top, left + side, top + side),
            Rect(0, 0, SIDE, SIDE),
            Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG),
        )
        if (src !== out) src.recycle()
        return out
    }

    fun pin(ctx: Context, bmp: Bitmap): Boolean {
        if (!ShortcutManagerCompat.isRequestPinShortcutSupported(ctx)) return false
        val label = ctx.getString(R.string.app_name)
        val info =
            ShortcutInfoCompat.Builder(ctx, "appicon_" + System.currentTimeMillis())
                .setShortLabel(label)
                .setLongLabel(label)
                .setIcon(IconCompat.createWithBitmap(bmp))
                .setIntent(
                    Intent(ctx, MainActivity::class.java)
                        .setAction(Intent.ACTION_MAIN)
                        .addCategory(Intent.CATEGORY_LAUNCHER),
                )
                .build()
        return runCatching { ShortcutManagerCompat.requestPinShortcut(ctx, info, null) }
            .getOrDefault(false)
    }
}

internal fun LazyListScope.appIconSec() {
    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.tx_icon_title), stringResource(R.string.tx_icon_sub), icon = seSecIconOn(Cfg.seNewPrefix, R.string.tx_icon_title))
        SeCard {
            AppIconBody()
        }
    }
}

@Composable
private fun AppIconBody() {
    val ctx = LocalContext.current

    var preview by remember { mutableStateOf<Bitmap?>(null) }
    val pick =
        rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if (uri == null) return@rememberLauncherForActivityResult
            val bmp = AppIcons.square(ctx, uri)
            if (bmp == null) {
                Toast.makeText(ctx, R.string.tx_icon_decodefail, Toast.LENGTH_SHORT).show()
                return@rememberLauncherForActivityResult
            }
            preview = bmp

            if (!AppIcons.pin(ctx, bmp)) {
                Toast.makeText(ctx, R.string.tx_icon_unsupported, Toast.LENGTH_LONG).show()
            }
        }

    Text(
        stringResource(R.string.tx_icon_tip),
        fontSize = 11.sp,
        color = TextSecondary,
    )
    Spacer(Modifier.height(10.dp))
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        val p = preview
        if (p != null) {
            androidx.compose.foundation.Image(
                bitmap = p.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)),
            )
        } else {

            androidx.compose.foundation.layout.Box(
                Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)).background(SurfaceMuted),
                contentAlignment = Alignment.Center,
            ) {
                Text("ICON", fontSize = 8.sp, color = TextSecondary, maxLines = 1)
            }
        }
        Column(Modifier.weight(1f)) {
            GhostButton(
                stringResource(R.string.tx_icon_pick),
                modifier = Modifier.fillMaxWidth().height(36.dp),
            ) {
                pick.launch("image/*")
            }
            Spacer(Modifier.height(4.dp))
            Text(
                stringResource(R.string.tx_icon_note),
                fontSize = 10.sp,
                color = TextSecondary,
            )
        }
    }
}

@Composable
internal fun AppIcon(size: Dp) {
    val ctx = LocalContext.current
    val bmp =
        remember(ctx) {
            runCatching {
                val d = ctx.packageManager.getApplicationIcon(ctx.packageName)
                val w = if (d.intrinsicWidth > 0) d.intrinsicWidth else 192
                val h = if (d.intrinsicHeight > 0) d.intrinsicHeight else 192
                val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                d.setBounds(0, 0, w, h)
                d.draw(Canvas(b))
                b
            }
                .getOrNull()
        }
    if (bmp != null) {
        androidx.compose.foundation.Image(
            bitmap = bmp.asImageBitmap(),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(size),
        )
    } else {
        Box(
            Modifier.size(size).clip(RoundedCornerShape(size * 0.28f)).background(SurfaceMuted),
            contentAlignment = Alignment.Center,
        ) {
            Text("AI", fontSize = 10.sp, color = TextSecondary)
        }
    }
}
