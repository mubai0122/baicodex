// 本文件作用：聊天页的 Miuix（HyperOS 4）玻璃外观层——根背景采样器、渐进模糊顶栏、玻璃图标按钮。
// 设计参照 参考实现：顶栏背景带比内容高 20dp 向下溢出绘制（不占布局），模糊半径按竖直渐变递减，
// 再叠一层从 50% 渐隐到 0 的 scrim，滚动内容从顶栏下方穿过时被“渐进吃掉”，不会再看到一条硬底色。
package b.ai.ui.screen.chat.miuix

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.BlendColorEntry
import top.yukonga.miuix.kmp.blur.BlurDefaults
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.ProgressiveBlur
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.progressiveTextureBlur
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.glass.glassPanel
import top.yukonga.miuix.kmp.material.GlassDefaults
import top.yukonga.miuix.kmp.material.GlassShadows
import top.yukonga.miuix.kmp.material.GlassShape
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.squircle.squircleSurface
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 聊天页根背景采样器：整页内容都画进这张离屏纹理，顶栏/输入栏玻璃再从中取样 */
@Composable
internal fun rememberChatBackdrop(containerColor: Color): LayerBackdrop? {
    //没有运行时着色器（Android 13 以下）就不建离屏：玻璃自动回落平涂，省掉整屏采样开销
    if (!isRuntimeShaderSupported()) return null
    return rememberLayerBackdrop {
        drawRect(containerColor)
        drawContent()
    }
}//聊天页 backdrop

/** 把 backdrop 挂到根容器上（只有挂了才有人被采样） */
internal fun Modifier.captureChatBackdrop(backdrop: LayerBackdrop?): Modifier =
    if (backdrop == null) this else layerBackdrop(backdrop)

/**
 * 渐进模糊顶栏背景。
 * 关键点：背景层高度 = 顶栏内容高 + [overhang]，向下溢出只绘制不占位，
 * 所以列表不会被顶低，而内容滑到顶栏下方时会逐渐被模糊吸走。
 */
@Composable
internal fun ChatTopBarBackdrop(
    backdrop: Backdrop?,
    backgroundColor: Color,
    overhang: Dp = 20.dp,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    //不支持着色器时退化成一条向下渐隐的纯色带，至少不会出现硬边
    val progressive = backdrop != null && isRuntimeShaderSupported()
    val background = if (progressive) {
        val tint = remember(backgroundColor) { listOf(BlendColorEntry(backgroundColor.copy(alpha = 0.12f))) }
        //scrim：只负责轻微的对比度兜底。之前从 50% 起跳，在点状纹理背景上会压出一条明显异色带，
        //看着就像"硬编码的白色标题栏"；这里压到 26% 起、且全程跟着页面底色走
        val scrim = remember(backgroundColor) {
            Brush.verticalGradient(
                0f to backgroundColor.copy(alpha = 0.26f),
                0.3f to backgroundColor.copy(alpha = 0.20f),
                0.55f to backgroundColor.copy(alpha = 0.13f),
                0.78f to backgroundColor.copy(alpha = 0.06f),
                0.92f to backgroundColor.copy(alpha = 0.02f),
                1f to Color.Transparent
            )
        }
        Modifier
            .progressiveTextureBlur(
                backdrop = backdrop,
                shape = RectangleShape,
                gradient = ProgressiveBlur.Top.copy(curve = 0.25f),
                blurRadius = GlassTopAppBarDefaults.ProgressiveBlurRadius.value,
                colors = BlurDefaults.blurColors(blendColors = tint)
            )
            .drawWithContent {
                drawContent()
                drawRect(brush = scrim)
            }
    } else {
        //兜底：一条从上往下渐隐的底色带，比整块实色接近玻璃观感（0.78 起，别压成一条白条）
        Modifier.background(
            Brush.verticalGradient(
                0f to backgroundColor.copy(alpha = 0.78f),
                0.55f to backgroundColor.copy(alpha = 0.34f),
                1f to backgroundColor.copy(alpha = 0f)
            )
        )
    }
    ChatBackdropLayout(
        modifier = modifier,
        backgroundHeight = { h -> h + overhang.roundToPx() },
        backgroundModifier = background,
        content = content
    )
}//渐进模糊顶栏背景

/** 背景层向下溢出、但只按前景高度占位的布局 */
@Composable
private fun ChatBackdropLayout(
    backgroundHeight: Density.(Int) -> Int,
    modifier: Modifier,
    backgroundModifier: Modifier,
    content: @Composable () -> Unit
) {
    Layout(
        modifier = modifier,
        content = {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopStart) {}
            Box(modifier = backgroundModifier)
            Box { content() }
        }
    ) { measurables, constraints ->
        //三个子节点：占位、背景、前景
        val foreground = measurables[2].measure(constraints.copy(minWidth = 0, minHeight = 0))
        val width = constraints.constrainWidth(foreground.width)
        val height = constraints.constrainHeight(foreground.height)
        val backdropHeight = backgroundHeight(height)
        val background = measurables[1].measure(Constraints.fixed(width, backdropHeight))
        layout(width, height) {
            background.placeRelative(0, 0)
            foreground.placeRelative(0, 0)
        }
    }
}//背景溢出布局

/**
 * 顶栏：抽屉键 + 弹性空位 + 动作按钮。
 * 玻璃按钮在支持着色器时走 glassPanel（真玻璃 + 边缘高光），否则退 squircle 平涂，
 * 两种情况都不会出现“白纱”底色，因为这里根本不叠 veil。
 */
@Composable
internal fun ChatTopBar(
    backdrop: Backdrop?,
    onOpenDrawer: () -> Unit,
    actions: @Composable RowScope.() -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MiuixTheme.colorScheme
    val isDark = colors.surface.luminanceOf() < 0.5f
    ChatTopBarBackdrop(backdrop = backdrop, backgroundColor = colors.surface, modifier = modifier) {
        Row(
            Modifier.fillMaxWidth().padding(start = 10.dp, end = 12.dp, top = 8.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlassCircleButton(size = 40.dp, backdrop = backdrop, isDark = isDark, onClick = { onOpenDrawer() }) {
                Icon(
                    imageVector = Icons.Filled.Menu,
                    contentDescription = "打开会话抽屉",
                    tint = colors.onSurface,
                    modifier = Modifier.size(20.dp)
                )
            }//抽屉键
            androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
            actions()
        }
    }
}//聊天顶栏

/** 玻璃圆形按钮：有着色器走 glassPanel，没有就 squircle 平涂兜底 */
@Composable
internal fun GlassCircleButton(
    size: Dp,
    backdrop: Backdrop?,
    isDark: Boolean,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    val shape = remember { GlassShape(size / 2) }
    val fallbackColor = GlassTopAppBarDefaults.buttonFill()
    Box(
        Modifier
            .size(size)
            .glassPanel(
                backdrop = backdrop,
                shape = shape,
                style = GlassDefaults.style(isDark),
                material = GlassTopAppBarDefaults.buttonMaterial(),
                stroke = GlassTopAppBarDefaults.buttonStroke(),
                shadow = GlassShadows.Regular,
                shading = false,
                fallback = Modifier
                    .clip(androidx.compose.foundation.shape.CircleShape)
                    .squircleSurface(color = fallbackColor, cornerRadius = size / 2)
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) { content() }
}//玻璃圆按钮

/** 统一水波纹点击（沿用 foundation 默认 indication） */
private fun Modifier.miuixTap(onClick: () -> Unit): Modifier =
    this.clickable(onClick = onClick)

/** 取亮度：Miuix 的 colorScheme.surface 决定明暗档 */
private fun Color.luminanceOf(): Float =
    (0.299f * red + 0.587f * green + 0.114f * blue)