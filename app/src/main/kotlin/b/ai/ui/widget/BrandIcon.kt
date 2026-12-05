/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:25
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.widget
import b.ai.net.api.llm.text

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.core.model.provider.Brands
import b.ai.core.plugin.skill.Providers
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.AccentBlueSoft
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs
import b.ai.ui.theme.OnAccent

/** 本地推理没有官网、抓不到 favicon：按伪厂商 id 或本机 base_url 判定，画固定图标 */
private fun localModel(id: String, baseUrl: String): Boolean {
    if (id.equals(Providers.LOCAL, true)) return true
    val h = runCatching { java.net.URI(baseUrl.trim()).host }.getOrNull()?.lowercase() ?: return false
    return h == "localhost" || h == "127.0.0.1" || h == "0.0.0.0" || h == "::1" ||
        h.startsWith("192.168.") || h.startsWith("10.") || h.startsWith("172.16.")
} //本地推理判定

/** 厂商图标：有 favicon 就用图，抓不到就按名字首字生成一枚稳定淡色徽章；本地模型固定用立方体图标 */
@Composable
internal fun BrandIcon(
    id: String,
    baseUrl: String,
    name: String,
    side: Dp = 18.dp,
    //模型 id：匹配品牌时优先用它（mimo-v2.6-flash → 小米），配错 providerId 也能认对
    hint: String = ""
) {
    val ctx = LocalContext.current
    //本地推理：不联网找图标，直接用固定的立方体标记
    if (localModel(id, baseUrl)) {
        Box(
            Modifier.size(side).clip(CircleShape).background(AccentBlueSoft),
            contentAlignment = Alignment.Center
        ) {
            IcCube(AccentBlue, side = side * 0.66f)
        }
        return
    }
    var img by remember(id, baseUrl, hint) { mutableStateOf<ImageBitmap?>(Brands.cached(id, baseUrl, hint)) }
    //抓图标要走网络，别在主线程干；失败时保持 null 走徽章
    LaunchedEffect(id, baseUrl, name, hint) {
        if (img == null) {
            img = withContext(Dispatchers.IO) { Brands.ensure(ctx, id, baseUrl, name, hint) }
        }
    }
    val bmp = img
    if (bmp != null) {
        Image(
            bitmap = bmp,
            contentDescription = null,
            modifier = Modifier.size(side).clip(CircleShape),
            contentScale = ContentScale.Fit
        )
    } else {
        //首字母徽章：色相按名字哈希，同一个厂商每次都是同一色
        val hue = (abs(name.hashCode()) % 360).toFloat()
        Box(
            Modifier
                .size(side)
                .clip(CircleShape)
                .background(Color.hsl(hue, 0.32f, 0.62f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                name.trim().take(1).uppercase().ifBlank { "?" },
                fontSize = (side.value * 0.62f).sp,
                color = OnAccent,
                fontWeight = FontWeight.Bold
            )
        }
    }
} //厂商图标