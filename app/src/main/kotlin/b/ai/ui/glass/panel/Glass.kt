/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:19
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.glass.panel

import android.graphics.PorterDuff
import android.graphics.Shader
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import b.ai.core.cfg.app.Cfg
import b.ai.core.media.wall.Wallpaper
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.BgGray
import b.ai.ui.theme.BorderGray
import b.ai.ui.theme.DarkColors
import b.ai.ui.theme.GlassEdgeWhite
import b.ai.ui.theme.GlassFaceDarkIce
import b.ai.ui.theme.GlassFaceDarkRose
import b.ai.ui.theme.GlassGlow
import b.ai.ui.theme.GlassTintIce
import b.ai.ui.theme.GlassTintRose
import b.ai.ui.theme.GlassVertexScrim
import b.ai.ui.theme.HairLineBlackArgb
import b.ai.ui.theme.HairLineWhiteArgb
import b.ai.ui.theme.SurfaceCard
import b.ai.ui.theme.SurfaceWhite
import b.ai.ui.theme.TintGradient
import b.ai.ui.theme.cardFace
import b.ai.ui.widget.base.tap
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.highlight.Highlight
import b.ai.ui.glass.fx.CardBackdropHolder
import b.ai.ui.glass.fx.GlassPerf
import b.ai.ui.glass.fx.LocalCardBackdrop
import b.ai.ui.glass.fx.vibrancy

@Composable
fun GlassPanel(
    modifier: Modifier = Modifier,
    corner: Dp = 14.dp,
    strong: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val glass = Cfg.glassCard
    val shape = RoundedCornerShape(corner)
    val dark = DarkColors

    val bd = LocalCardBackdrop.current ?: CardBackdropHolder.current

    val gOn = glass && bd != null && GlassPerf.heavy
    var touch by remember { mutableStateOf(Offset(-1f, -1f)) }
    var pressed by remember { mutableStateOf(false) }
    Column(
        modifier
            .then(
                Modifier,
            )
            .clip(shape)
            .then(
                if (glass) {
                    Modifier.pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                val e = awaitPointerEvent()
                                val c = e.changes.firstOrNull() ?: continue
                                touch = c.position
                                pressed = c.pressed
                            }
                        }
                    }
                } else {
                    Modifier
                },
            )
            .then(
                if (gOn) {

                    Modifier.drawBackdrop(
                        backdrop = bd!!,
                        shape = { shape },
                        effects = {
                            if (Cfg.glassBlur > 0) {
                                padding = maxOf(padding, 24.dp.toPx())
                                vibrancy()
                                blur(Cfg.glassBlur.dp.toPx())
                            }
                        },
                        highlight = { Highlight.Default.copy(alpha = 0.45f) },
                        onDrawSurface = {
                            drawRect(brush = GlassBrush(touch.x, touch.y, pressed, dark, 0.30f))
                        },
                    )
                } else {

                    Modifier.background(
                        if (glass) GlassBrush(touch.x, touch.y, pressed, dark)
                        else SolidColor(cardFace(SurfaceCard)),
                    )
                },
            )
            .border(
                1.dp,
                if (glass) GlassGlow.copy(alpha = if (dark) 0.12f else 0.60f) else BorderGray,
                shape,
            )
            .then(if (onClick != null) Modifier.tap { onClick() } else Modifier)
            .padding(contentPadding),
        content = content,
    )
}

private class GlassBrush(
    private val touchX: Float,
    private val touchY: Float,
    private val pressed: Boolean,
    private val dark: Boolean,
    private val alphaScale: Float = 1f,
) : androidx.compose.ui.graphics.ShaderBrush() {

    override fun createShader(size: Size): Shader {
        val v0 = (if (dark) 225 else 238) * alphaScale
        val v1 = (if (dark) 190 else 205) * alphaScale

        val base =
            if (dark)
                intArrayOf(
                    android.graphics.Color.argb(v0.toInt().coerceIn(0, 255), 25, 28, 33),
                    android.graphics.Color.argb(v1.toInt().coerceIn(0, 255), 25, 28, 33),
                )
            else
                intArrayOf(
                    android.graphics.Color.argb(v0.toInt().coerceIn(0, 255), 255, 255, 255),
                    android.graphics.Color.argb(v1.toInt().coerceIn(0, 255), 247, 250, 255),
                )
        val vertical =
            android.graphics.LinearGradient(
                0f,
                0f,
                0f,
                size.height,
                base,
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP,
            )
        if (touchX < 0f || touchY < 0f) return vertical

        val a =
            when {
                dark && pressed -> 44
                dark -> 24
                pressed -> 128
                else -> 68
            }
        val r = if (pressed) size.width * 0.55f else size.width * 0.32f
        val spot =
            android.graphics.RadialGradient(
                touchX,
                touchY,
                r.coerceAtLeast(1f),
                intArrayOf(
                    android.graphics.Color.argb((a * alphaScale).toInt(), 255, 255, 255),
                    android.graphics.Color.argb((a * alphaScale / 3).toInt(), 255, 255, 255),
                    android.graphics.Color.argb(0, 255, 255, 255),
                ),
                floatArrayOf(0f, 0.45f, 1f),
                Shader.TileMode.CLAMP,
            )
        return android.graphics.ComposeShader(
            vertical,
            spot,
            if (dark) PorterDuff.Mode.SRC_OVER else PorterDuff.Mode.SCREEN,
        )
    }
}

@Composable
fun TactileChip(
    active: Boolean,
    accent: Color = AccentBlue,
    modifier: Modifier = Modifier,
    glass: Boolean = false,
    onClick: () -> Unit,
    content: @Composable RowScope.() -> Unit,
) {
    var pressed by remember { mutableStateOf(false) }
    val chipShape = RoundedCornerShape(10.dp)

    if (glass && chatGlassOn()) {
        val lift by
            animateDpAsState(
                targetValue = if (pressed) 0.dp else 2.dp,
                animationSpec = spring(dampingRatio = 0.55f, stiffness = 900f),
                label = "chipLift",
            )

        val tint = if (active) lerp(SurfaceWhite, accent, 0.14f) else SurfaceWhite
        Row(
            modifier
                .offset(y = lift)
                .chatGlassSurface(10.dp, tint)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onPress = {
                            pressed = true
                            tryAwaitRelease()
                            pressed = false
                        },
                    )
                }
                .tap { onClick() }
                .padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
        return
    }
    val shape = chipShape
    val lift by
        animateDpAsState(
            targetValue = if (pressed) 0.dp else 2.dp,
            animationSpec = spring(dampingRatio = 0.55f, stiffness = 900f),
            label = "chipLift",
        )

    val face = if (active) lerp(SurfaceWhite, accent, 0.14f) else SurfaceWhite

    val edge = if (active) lerp(BorderGray, accent, 0.45f) else BorderGray
    Box(modifier) {
        Box(
            Modifier.matchParentSize().offset(y = 2.dp).background(edge, shape),
        )
        Row(
            Modifier.offset(y = lift)
                .clip(shape)
                .background(
                    Brush.verticalGradient(listOf(lerp(face, GlassGlow, 0.30f), face)),
                    shape,
                )
                .border(1.dp, if (active) accent.copy(alpha = 0.80f) else BorderGray, shape)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onPress = {
                            pressed = true
                            tryAwaitRelease()
                            pressed = false
                        },
                    )
                }
                .tap { onClick() }
                .padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}

private class TileBrush(private val shader: Shader) : ShaderBrush() {
    override fun createShader(size: Size): Shader = shader
}

private object DotTile {
    private var key = ""
    private var shader: Shader? = null

    fun get(step: Int, dark: Boolean): Shader {
        val k = "$step#$dark"
        shader?.let { if (k == key) return it }
        val n = step.coerceAtLeast(4)
        val bmp =
            android.graphics.Bitmap.createBitmap(n, n, android.graphics.Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bmp)
        val paint =
            android.graphics.Paint().apply {
                isAntiAlias = true
                color = if (dark) HairLineWhiteArgb else HairLineBlackArgb
            }
        canvas.drawCircle(n / 2f, n / 2f, (n / 12f).coerceAtLeast(1f), paint)
        val s =
            android.graphics.BitmapShader(
                bmp,
                android.graphics.Shader.TileMode.REPEAT,
                android.graphics.Shader.TileMode.REPEAT,
            )
        key = k
        shader = s
        return s
    }
}

// Insets compensated band every page background layer paints
internal data class PageBand(val top: Float, val height: Float)

// Union of the node bounds and the inset compensated band, the node only holds the content area
// while the compensated band also reaches the system bar strips, taking the union keeps both the
// strip below the node and the node itself fully painted even when the band slides up
internal fun pageBandOf(offsetY: Float, fullHeight: Float, nodeHeight: Float): PageBand {
    val top = minOf(offsetY, 0f)
    val bottom = maxOf(offsetY + fullHeight, nodeHeight)
    return PageBand(top, (bottom - top).coerceAtLeast(1f))
}

fun DrawScope.drawPageBg(
    density: Density,
    offsetY: Float = 0f,
    fullHeight: Float = size.height,
    tileMode: TileMode = TileMode.Clamp,
) {

    // Every layer paints the same inset compensated band, a layer that stopped at the node bounds
    // would leave the wallpaper uncovered by the scrims and the navigation bar strip would show a
    // bare, unwashed wallpaper against the washed content right above it
    val band = pageBandOf(offsetY, fullHeight, size.height)
    val bandTop = Offset(0f, band.top)
    val bandSize = Size(size.width, band.height)
    val style = Cfg.bgStyle
    drawRect(BgGray, bandTop, bandSize)
    when (style) {
        1 -> {
            val a = if (DarkColors) GlassFaceDarkIce else GlassTintIce
            val b = if (DarkColors) GlassFaceDarkRose else GlassTintRose
            drawRect(
                Brush.linearGradient(
                    listOf(a, BgGray, b),
                    start = Offset(0f, offsetY),
                    end = Offset(size.width, offsetY + fullHeight),
                    tileMode = tileMode,
                ),
                bandTop,
                bandSize,
            )
        }
        2 -> {

            val step = with(density) { 22.dp.toPx() }.toInt().coerceAtLeast(4)
            drawRect(
                brush = TileBrush(DotTile.get(step, DarkColors)),
                topLeft = bandTop,
                size = bandSize,
            )
        }
    }

    val tg = TintGradient
    if (tg != null) {
        drawRect(
            Brush.linearGradient(
                listOf(
                    tg[0].copy(alpha = if (DarkColors) 0.10f else 0.22f),
                    Color.Transparent,
                    tg[1].copy(alpha = if (DarkColors) 0.10f else 0.22f),
                ),
                start = Offset(0f, offsetY),
                end = Offset(size.width, offsetY + fullHeight),
                tileMode = tileMode,
            ),
            bandTop,
            bandSize,
        )
    }

    val wp = Wallpaper.cached(Cfg.bgImg, Cfg.bgBlur) ?: Wallpaper.preview(Cfg.bgImg)
    if (wp != null) {
        val cw = size.width.toInt().coerceAtLeast(1)
        val ch = fullHeight.toInt().coerceAtLeast(1)
        val k = maxOf(cw / wp.width.toFloat(), ch / wp.height.toFloat())
        val sw = (cw / k).toInt().coerceIn(1, wp.width)
        val sh = (ch / k).toInt().coerceIn(1, wp.height)
        drawImage(
            image = wp,
            srcOffset = IntOffset((wp.width - sw) / 2, (wp.height - sh) / 2),
            srcSize = IntSize(sw, sh),
            dstOffset = IntOffset(0, offsetY.toInt()),
            dstSize = IntSize(cw, ch),
            filterQuality = FilterQuality.Low,
        )
        drawRect(if (DarkColors) GlassVertexScrim else GlassEdgeWhite, bandTop, bandSize)
    }
}

@Composable
fun Modifier.pageBg(): Modifier {
    val d = LocalDensity.current
    return drawBehind { drawPageBg(d) }
}

@Composable
fun backdropPageInset(): Pair<Float, Float> {
    val d = LocalDensity.current
    val ins = WindowInsets.safeDrawing
    val top = ins.getTop(d).toFloat()
    val bottom = ins.getBottom(d).toFloat()
    return remember(top, bottom) { top to bottom }
}

@Composable
fun TactileCircle(
    active: Boolean,
    modifier: Modifier = Modifier,
    diameter: Dp = 34.dp,
    enabled: Boolean = true,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    var pressed by remember { mutableStateOf(false) }
    val lift by
        animateDpAsState(
            targetValue = if (pressed) 0.dp else 2.dp,
            animationSpec = spring(dampingRatio = 0.55f, stiffness = 900f),
            label = "circleLift",
        )
    val face = if (active) AccentBlue else SurfaceWhite
    val edge = if (active) AccentBlue.copy(alpha = 0.45f) else BorderGray
    Box(modifier.size(diameter)) {
        Box(
            Modifier.matchParentSize().offset(y = 2.dp).background(edge, CircleShape),
        )
        Box(
            Modifier.offset(y = lift)
                .size(diameter)
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(listOf(lerp(face, GlassGlow, 0.20f), face)),
                    CircleShape,
                )
                .border(
                    1.dp,
                    if (active) AccentBlue.copy(alpha = 0.75f) else BorderGray,
                    CircleShape,
                )
                .pointerInput(Unit) {
                    detectTapGestures(
                        onPress = {
                            pressed = true
                            tryAwaitRelease()
                            pressed = false
                        },
                    )
                }
                .tap(enabled = enabled) { onClick() },
            contentAlignment = Alignment.Center,
        ) {
            content()
        }
    }
}