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

package b.ai.ui.glass
import b.ai.ui.widget.tap

import android.graphics.PorterDuff
import android.graphics.Shader
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.highlight.Highlight
import b.ai.core.cfg.app.Cfg
import b.ai.core.media.wall.Wallpaper
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.BgGray
import b.ai.ui.theme.BorderGray
import b.ai.ui.theme.DarkColors
import b.ai.ui.theme.SurfaceCard
import b.ai.ui.theme.cardFace
import b.ai.ui.theme.SurfaceWhite
import b.ai.ui.theme.TintGradient
import b.ai.ui.theme.GlassGlow
import b.ai.ui.theme.HairLineBlackArgb
import b.ai.ui.theme.HairLineWhiteArgb
import b.ai.ui.theme.GlassTintRose
import b.ai.ui.theme.GlassTintIce
import b.ai.ui.theme.GlassEdgeWhite
import b.ai.ui.theme.GlassVertexScrim
import b.ai.ui.theme.GlassFaceDarkRose
import b.ai.ui.theme.GlassFaceDarkIce

/** 玻璃卡片：半透白底 + 光随指动的柔光 + 顶部高光边；开关关掉就走原来那张白卡 */
@Composable
fun GlassPanel(
    modifier: Modifier = Modifier,
    corner: Dp = 14.dp,
    strong: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val glass = Cfg.glassCard
    val shape = RoundedCornerShape(corner)
    val dark = DarkColors
    //真玻璃要有采样源：页面没登记背景层就只能平涂
    val bd = LocalCardBackdrop.current ?: CardBackdropHolder.current
    //模糊强度只决定「糊不糊」，不决定「是不是玻璃」：
    //原来这里带着 glassBlur>0，模糊拉到 0 时整块卡片直接退成厚白平涂，液态的薄纱与高光都没了
    val gOn = glass && bd != null && GlassPerf.heavy
    var touch by remember { mutableStateOf(Offset(-1f, -1f)) }
    var pressed by remember { mutableStateOf(false) }
    Column(
        modifier
            .then(
                //灰色投影去掉（用户反馈「设置卡片有灰阴影」）：玻璃自己靠描边与高光立起来，
                //再叠一层黑投影会在浅色底上糊出一圈脏灰边
                Modifier
            )
            .clip(shape)
            //只观察指针位置，不消费事件，滚动和点击都照常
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
                }
            )
            .then(
                if (gOn) {
                    //真玻璃：采样背景 -> 提饱和 -> 模糊 -> 高光边，手指柔光压在玻璃上、内容下
                    Modifier.drawBackdrop(
                        backdrop = bd!!,
                        shape = { shape },
                        effects = {
                            //模糊才需要往外多采 + 提饱和补偿发灰：glassBlur=0 时白烧一个 pass 和一块面积
                            if (Cfg.glassBlur > 0) {
                                padding = maxOf(padding, 24.dp.toPx())
                                vibrancy()
                                blur(Cfg.glassBlur.dp.toPx())
                            }
                        },
                        highlight = { Highlight.Default.copy(alpha = 0.45f) },
                        onDrawSurface = {
                            drawRect(brush = GlassBrush(touch.x, touch.y, pressed, dark, 0.30f))
                        }
                    )
                } else {
                    // Non glass mode: the face still respects the card opacity slider
                    // SurfaceCard keeps the card tinted by the theme instead of pure white
                    Modifier.background(
                        if (glass) GlassBrush(touch.x, touch.y, pressed, dark)
                        else SolidColor(cardFace(SurfaceCard))
                    )
                }
            )
            .border(
                1.dp,
                if (glass) GlassGlow.copy(alpha = if (dark) 0.12f else 0.60f) else BorderGray,
                shape
            )
            .then(if (onClick != null) Modifier.tap { onClick() } else Modifier)
            .padding(contentPadding),
        content = content
    )
} //玻璃卡片

/** 玻璃底：竖向半透白/黑压住内容，再叠一层跟着手指走的柔光斑（浅色 SCREEN、深色 SRC_OVER） */
private class GlassBrush(
    private val touchX: Float,
    private val touchY: Float,
    private val pressed: Boolean,
    private val dark: Boolean,
    //真玻璃模式只留一层很淡的白托住文字；1f 是原来平涂的强度
    private val alphaScale: Float = 1f
) : androidx.compose.ui.graphics.ShaderBrush() {

    override fun createShader(size: Size): Shader {
        val v0 = (if (dark) 225 else 238) * alphaScale
        val v1 = (if (dark) 190 else 205) * alphaScale
        //alphaScale 一压，整层就退成薄纱，玻璃的模糊和折射才透得出来
        val base = if (dark) intArrayOf(
            android.graphics.Color.argb(v0.toInt().coerceIn(0, 255), 25, 28, 33),
            android.graphics.Color.argb(v1.toInt().coerceIn(0, 255), 25, 28, 33)
        ) else intArrayOf(
            android.graphics.Color.argb(v0.toInt().coerceIn(0, 255), 255, 255, 255),
            android.graphics.Color.argb(v1.toInt().coerceIn(0, 255), 247, 250, 255)
        )
        val vertical = android.graphics.LinearGradient(
            0f, 0f, 0f, size.height,
            base, floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP
        )
        if (touchX < 0f || touchY < 0f) return vertical
        //深浅色下光斑强度不同：深色压住（点一下别整块发白），浅色亮一点
        val a = when {
            dark && pressed -> 44
            dark -> 24
            pressed -> 128
            else -> 68
        }
        val r = if (pressed) size.width * 0.55f else size.width * 0.32f
        val spot = android.graphics.RadialGradient(
            touchX, touchY, r.coerceAtLeast(1f),
            intArrayOf(
                android.graphics.Color.argb((a * alphaScale).toInt(), 255, 255, 255),
                android.graphics.Color.argb((a * alphaScale / 3).toInt(), 255, 255, 255),
                android.graphics.Color.argb(0, 255, 255, 255)
            ),
            floatArrayOf(0f, 0.45f, 1f),
            Shader.TileMode.CLAMP
        )
        return android.graphics.ComposeShader(vertical, spot, if (dark) PorterDuff.Mode.SRC_OVER else PorterDuff.Mode.SCREEN)
    }
} //玻璃底 + 指位柔光

/** 3D 质感胶囊：下面垫一层同色暗面当厚度，按下时面板沉下去贴住厚度面，松手弹回来 */
@Composable
fun TactileChip(
    active: Boolean,
    accent: Color = AccentBlue,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    content: @Composable RowScope.() -> Unit
) {
    var pressed by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(10.dp)
    val lift by animateDpAsState(
        targetValue = if (pressed) 0.dp else 2.dp,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 900f),
        label = "chipLift"
    )
    //面用主色的浅调，文字照旧用主色，所以开关状态下都不影响可读性
    val face = if (active) lerp(SurfaceWhite, accent, 0.14f) else SurfaceWhite
    //厚度层的颜色比面暗一档，立体感靠它撑
    val edge = if (active) lerp(BorderGray, accent, 0.45f) else BorderGray
    Box(modifier) {
        Box(
            Modifier
                .matchParentSize()
                .offset(y = 2.dp)
                .background(edge, shape)
        )
        Row(
            Modifier
                .offset(y = lift)
                .clip(shape)
                .background(
                    Brush.verticalGradient(listOf(lerp(face, GlassGlow, 0.30f), face)),
                    shape
                )
                .border(1.dp, if (active) accent.copy(alpha = 0.80f) else BorderGray, shape)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onPress = {
                            pressed = true
                            tryAwaitRelease()
                            pressed = false
                        }
                    )
                }
                .tap { onClick() }
                .padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = content
        )
    }
} //3D 质感胶囊
/** 固定 shader 的刷子：平铺用的 shader 只建一次，每帧复用 */
private class TileBrush(private val shader: Shader) : ShaderBrush() {
    override fun createShader(size: Size): Shader = shader
} //固定 shader 刷

/** 点阵的一格：按「步长 + 深浅色」缓存一张小图，draw 里平铺，别每帧画上千个圆 */
private object DotTile {
    private var key = ""
    private var shader: Shader? = null

    fun get(step: Int, dark: Boolean): Shader {
        val k = "$step#$dark"
        shader?.let { if (k == key) return it }
        val n = step.coerceAtLeast(4)
        val bmp = android.graphics.Bitmap.createBitmap(n, n, android.graphics.Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bmp)
        val paint = android.graphics.Paint().apply {
            isAntiAlias = true
            color = if (dark) HairLineWhiteArgb else HairLineBlackArgb
        }
        canvas.drawCircle(n / 2f, n / 2f, (n / 12f).coerceAtLeast(1f), paint)
        val s = android.graphics.BitmapShader(
            bmp,
            android.graphics.Shader.TileMode.REPEAT,
            android.graphics.Shader.TileMode.REPEAT
        )
        key = k
        shader = s
        return s
    } //取一格点阵
} //点阵缓存

/** 页面背景的绘制体：页面根容器用 pageBg() 挂它；采样层也要直接画它，不能只垫一块纯色 */
// tileMode is exposed so the scroll capture path can anchor a seamless mirrored gradient to the scroll phase
fun DrawScope.drawPageBg(
    density: Density,
    offsetY: Float = 0f,
    fullHeight: Float = size.height,
    tileMode: TileMode = TileMode.Clamp
) {
    val style = Cfg.bgStyle
    drawRect(BgGray)
    when (style) {
        1 -> {
            val a = if (DarkColors) GlassFaceDarkIce else GlassTintIce
            val b = if (DarkColors) GlassFaceDarkRose else GlassTintRose
            drawRect(
                Brush.linearGradient(
                    listOf(a, BgGray, b),
                    start = Offset(0f, offsetY),
                    end = Offset(size.width, offsetY + fullHeight),
                    tileMode = tileMode
                )
            )
        }
        2 -> {
            //点阵用一格小图平铺：原来是每帧画上千个 drawCircle，滚动时白烧 CPU
            //用外面传进来的 Density：backdrop 录制期间 DrawScope.density 不可信（会自引用死循环）
            val step = with(density) { 22.dp.toPx() }.toInt().coerceAtLeast(4)
            drawRect(
                brush = TileBrush(DotTile.get(step, DarkColors)),
                topLeft = Offset(0f, offsetY),
                size = Size(size.width, fullHeight)
            )
        }
    }
    //色系带的渐变（冰川 / 春野）：很淡地铺一层，只影响氛围，不抢前景文字
    val tg = TintGradient
    if (tg != null) {
        drawRect(
            Brush.linearGradient(
                listOf(
                    tg[0].copy(alpha = if (DarkColors) 0.10f else 0.22f),
                    Color.Transparent,
                    tg[1].copy(alpha = if (DarkColors) 0.10f else 0.22f)
                ),
                start = Offset(0f, offsetY),
                end = Offset(size.width, offsetY + fullHeight),
                tileMode = tileMode
            )
        )
    }
    //自定义背景图：按 cover 裁切铺满，上面压一层淡遮罩，保证前景文字还看得清
    //真图没算完先铺缩略图（几十 KB 的 raw，读一次常驻内存），首帧就不会是一片白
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
            filterQuality = FilterQuality.Low
        )
        drawRect(if (DarkColors) GlassVertexScrim else GlassEdgeWhite)
}
} //页面背景

/** 页面背景修饰符：挂在根容器上即可 */
@Composable
fun Modifier.pageBg(): Modifier {
    val d = LocalDensity.current
    return drawBehind { drawPageBg(d) }
} //页面背景修饰符

/** 采样层比真实全屏少了 safeDrawing 的上下两条，返回 (topPx, bottomPx) 交给 drawPageBg 补齐 */
@Composable
fun backdropPageInset(): Pair<Float, Float> {
    val d = LocalDensity.current
    val ins = WindowInsets.safeDrawing
    val top = ins.getTop(d).toFloat()
    val bottom = ins.getBottom(d).toFloat()
    return remember(top, bottom) { top to bottom }
} //采样层内外边距补偿

/** 3D 质感圆钮：发送键用它，按下去整块下沉贴住底面 */
@Composable
fun TactileCircle(
    active: Boolean,
    modifier: Modifier = Modifier,
    diameter: Dp = 34.dp,
    enabled: Boolean = true,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    var pressed by remember { mutableStateOf(false) }
    val lift by animateDpAsState(
        targetValue = if (pressed) 0.dp else 2.dp,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 900f),
        label = "circleLift"
    )
    val face = if (active) AccentBlue else SurfaceWhite
    val edge = if (active) AccentBlue.copy(alpha = 0.45f) else BorderGray
    Box(modifier.size(diameter)) {
        Box(
            Modifier
                .matchParentSize()
                .offset(y = 2.dp)
                .background(edge, CircleShape)
        )
        Box(
            Modifier
                .offset(y = lift)
                .size(diameter)
                .clip(CircleShape)
                .background(Brush.verticalGradient(listOf(lerp(face, GlassGlow, 0.20f), face)), CircleShape)
                .border(1.dp, if (active) AccentBlue.copy(alpha = 0.75f) else BorderGray, CircleShape)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onPress = {
                            pressed = true
                            tryAwaitRelease()
                            pressed = false
                        }
                    )
                }
                .tap(enabled = enabled) { onClick() },
            contentAlignment = Alignment.Center
        ) { content() }
    }
} //3D 质感圆钮