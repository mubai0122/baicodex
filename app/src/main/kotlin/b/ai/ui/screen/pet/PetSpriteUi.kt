/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-22 13:10:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.screen.pet

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import b.ai.core.cfg.app.Cfg
import b.ai.core.pet.store.PetShop
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@Composable
internal fun PetSpriteImage(size: Dp, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val key = Cfg.petRoleKey
    val id = if (key.startsWith("@")) "" else key
    if (id.isBlank()) {
        PetBundledRole(size, modifier)
        return
    }

    var pass by remember(id) { mutableIntStateOf(0) }
    val loaded by
        produceState<Triple<PetShop.Anim, Bitmap, Long>?>(
            initialValue = null,
            id,
            Cfg.petAnimId,
            Cfg.petAnimRandom,
            pass,
        ) {
            value =
                withContext(Dispatchers.IO) {
                    val anim = PetShop.pickAnim(ctx) ?: return@withContext null
                    val f = PetShop.webpFile(ctx, id, anim)
                    if (!f.isFile || f.length() <= 0L) return@withContext null
                    val bmp = BitmapFactory.decodeFile(f.path) ?: return@withContext null
                    Triple(anim, bmp, f.lastModified())
                }
        }
    val pack = loaded
    if (pack == null) {
        PetBundledRole(size, modifier)
        return
    }
    val anim = pack.first
    val img = remember(pack) { pack.second.asImageBitmap() }
    var frame by remember(pack) { mutableIntStateOf(0) }
    LaunchedEffect(pack) {
        val ms = (1000 / anim.fps).coerceAtLeast(16).toLong()
        while (true) {
            delay(ms)
            frame += 1
            if (frame >= anim.frameCount) {

                if (Cfg.petAnimRandom) {
                    pass += 1
                    break
                }
                frame = 0
            }
        }
    }
    Canvas(modifier.size(size)) {
        val col = frame % anim.cols
        val row = frame / anim.cols
        val x = col * anim.fw
        val y = row * anim.fh
        val sw = anim.fw.coerceAtMost(img.width - x)
        val sh = anim.fh.coerceAtMost(img.height - y)
        if (sw > 0 && sh > 0) {
            drawImage(
                image = img,
                srcOffset = IntOffset(x, y),
                srcSize = IntSize(sw, sh),
                dstOffset = IntOffset.Zero,
                dstSize = IntSize(this.size.width.toInt(), this.size.height.toInt()),
            )
        }
    }
}

@Composable
private fun PetBundledRole(size: Dp, modifier: Modifier) {
    Image(
        painterResource(petRoleRes(Cfg.petRoleKey)),
        contentDescription = null,
        modifier = modifier.size(size),
    )
}
