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

package b.ai.ui.glass.fx

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import b.ai.core.cfg.app.Cfg
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.AccentBlueSoft
import b.ai.ui.theme.BorderGray
import b.ai.ui.theme.DarkColors
import b.ai.ui.theme.GlassGlow
import b.ai.ui.theme.ScrimBlack
import b.ai.ui.theme.SurfaceCard
import b.ai.ui.theme.SurfaceWhite
import b.ai.ui.theme.cardAlphaK
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.highlight.Highlight
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

val LocalCardBackdrop = staticCompositionLocalOf<Backdrop?> { null }

object CardBackdropHolder {
    var current: Backdrop? by mutableStateOf(null)
}

object GlassPerf {

    var scrolling by mutableStateOf(false)

    var anim by mutableStateOf(false)

    var dialog by mutableStateOf(false)

    var drawer by mutableStateOf(false)

    val device: Boolean
        get() = android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S

    val heavy: Boolean
        get() = device && !dialog && !drawer

    // Extreme performance mode drops every glass sampling pass but keeps the backdrop blur
    val flat: Boolean
        get() = Cfg.seNewPerf

    // Body gate: extreme performance mode still blurs while the drawer animates, only the glass
    // sampling passes are dropped, so the drawer never lowers the body below the blur
    val body: Boolean
        get() = glassBodyOn(device = device, dialog = dialog, drawer = drawer, flat = flat)

    private val ui = android.os.Handler(android.os.Looper.getMainLooper())
    private val unAnim = Runnable { anim = false }

    fun animWindow(ms: Long = 320L) {
        if (!anim) anim = true
        ui.removeCallbacks(unAnim)
        ui.postDelayed(unAnim, ms)
    }

    private var seq = 0

    @Volatile var ready = false

    fun stagger(): Long {
        val s = settle
        val now = android.os.SystemClock.uptimeMillis()

        val hold = if (s == 0L) 0L else (s + SETTLE_MS - now).coerceAtLeast(0L)

        val step = if (hold > 0L) 12L else if (ready) 2L else 7L
        return hold + ((seq++ % 20) * step).toLong()
    }

    @Volatile private var settle = 0L

    fun switched() {
        settle = android.os.SystemClock.uptimeMillis()
    }

    val warming: Boolean
        get() {
            val s = settle
            return s != 0L && android.os.SystemClock.uptimeMillis() - s < SETTLE_MS
        }

    private const val SETTLE_MS = 200L
}

@Composable
fun ProvideCardBackdrop(bd: Backdrop, content: @Composable () -> Unit) {
    DisposableEffect(bd) {
        CardBackdropHolder.current = bd
        onDispose { if (CardBackdropHolder.current === bd) CardBackdropHolder.current = null }
    }
    CompositionLocalProvider(LocalCardBackdrop provides bd, content = content)
}

@Composable
fun glassLazyListState(): androidx.compose.foundation.lazy.LazyListState {
    val st = androidx.compose.foundation.lazy.rememberLazyListState()
    LaunchedEffect(st.isScrollInProgress) {
        if (st.isScrollInProgress) {
            GlassPerf.scrolling = true
        } else {
            delay(180)
            GlassPerf.scrolling = false
        }
    }
    return st
}

@Composable
fun glassScrollState(): ScrollState {
    val st = rememberScrollState()
    LaunchedEffect(st.isScrollInProgress) {
        if (st.isScrollInProgress) {
            GlassPerf.scrolling = true
        } else {
            delay(180)
            GlassPerf.scrolling = false
        }
    }
    return st
}

@Composable
fun Modifier.glassPageLayer(bd: LayerBackdrop): Modifier {

    return if (GlassPerf.dialog) this else layerBackdrop(bd)
}

// Pure body gate shared by every glass surface. Normal mode keeps the old rule: a dialog or a
// moving drawer drops the whole body. Extreme performance mode only drops the glass sampling
// passes, so the blur body stays alive while the drawer animates and the panel never goes flat
internal fun glassBodyOn(device: Boolean, dialog: Boolean, drawer: Boolean, flat: Boolean): Boolean =
    device && !dialog && (flat || !drawer)

// An element only upgrades from the flat fill to glass once its smaller side reaches the gate,
// tiny chips stay flat on purpose so no blur cost is spent on them
internal fun glassAdmit(sizeMin: Int, gatePx: Float): Boolean = sizeMin >= gatePx
// Inside the warm up window the upgrade is immediate, otherwise the stagger keeps the first
// screen of a page from blurring everything in the same frame
internal fun glassUpgradeDelay(warming: Boolean, staggerMs: Long): Long =
    if (warming) 0L else staggerMs

// Shell opacity follows the card opacity setting and never goes translucent on its own, so the
// first frame is a solid card face instead of a see through slab
internal fun glassShellAlpha(cardAlpha: Int): Float = cardAlpha.coerceIn(0, 100) / 100f


private fun Modifier.glassLite(shape: Shape, tint: Color, veil: Float): Modifier {

    val solid = SurfaceCard

    val k = cardAlphaK()

    val a = (0.92f + veil * 0.08f).coerceIn(0.92f, 1f) * k
    var m = background(solid.copy(alpha = a), shape)
    if (tint == AccentBlue || tint == AccentBlueSoft)
        m = m.background(tint.copy(alpha = 0.55f), shape)
    return m
}

// Flat card face for the frames before the size is known: the opacity follows the card opacity
// setting, so the first frame is a readable card instead of an unpainted hole
private fun Modifier.glassShell(shape: Shape, tint: Color): Modifier {
    val solid = SurfaceCard

    val a = glassShellAlpha(Cfg.cardAlpha)
    var m = background(solid.copy(alpha = a), shape)
    if (tint == AccentBlue || tint == AccentBlueSoft)
        m = m.background(tint.copy(alpha = 0.55f), shape)
    return m
}

private class PressHighlight(
    private val scope: CoroutineScope,
    private val onClick: (() -> Unit)?,
) {
    val progress = Animatable(0f)
    val modifier: Modifier = Modifier.drawWithContent {
        val p = progress.value
        if (p > 0f) drawRect(GlassGlow.copy(alpha = 0.25f * p), blendMode = BlendMode.Plus)
        drawContent()
    }
    val gesture: Modifier =
        Modifier.pointerInput(onClick) {
            detectTapGestures(
                onPress = {
                    GlassPerf.anim = true
                    scope.launch { progress.animateTo(1f, spring(0.5f, 300f)) }
                    tryAwaitRelease()
                    scope.launch { progress.animateTo(0f, spring(0.5f, 300f)) }
                    scope.launch {
                        delay(320)
                        GlassPerf.anim = false
                    }
                },
                onTap = if (onClick != null) ({ onClick() }) else null,
            )
        }
}

@Composable
fun Modifier.baiCardBg(shape: Shape, tint: Color = SurfaceWhite, gate: Dp = 0.dp): Modifier {

    val line = if (DarkColors) GlassGlow.copy(alpha = 0.06f) else BorderGray.copy(alpha = 0.55f)
    return background(tint, shape).border(0.5.dp, line, shape)
}

@Composable
fun LiquidCard(
    backdrop: Backdrop,
    modifier: Modifier = Modifier,
    corner: Dp = 16.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(corner)
    val scope = rememberCoroutineScope()

    val heavy = GlassPerf.body && (Cfg.glassBlur > 0 || Cfg.glassLens > 0)
    val press = remember(scope, onClick) { PressHighlight(scope, onClick) }
    val tap = if (onClick != null) press.modifier.then(press.gesture) else Modifier

    val glass =
        if (!heavy) {
            modifier
                .then(Modifier.glassLite(shape, SurfaceWhite, 0.12f))
                .border(
                    1.dp,
                    if (DarkColors) GlassGlow.copy(alpha = 0.10f)
                    else GlassGlow.copy(alpha = 0.70f),
                    shape,
                )
        } else {
            modifier
                .drawBackdrop(
                    backdrop = backdrop,
                    shape = { shape },
                    effects = {
                        if (Cfg.glassBlur > 0) {
                            padding = maxOf(padding, 24.dp.toPx())
                            vibrancy()

                            blur(Cfg.glassBlur.dp.toPx())
                        }

                        if (!GlassPerf.flat &&
                            size.minDimension >= 140.dp.toPx() &&
                            Cfg.glassLens > 0
                        ) {
                            padding = maxOf(padding, 40.dp.toPx())
                            lens(Cfg.glassLens.dp.toPx(), (Cfg.glassLens * 1.2f).dp.toPx())
                        }
                    },
                    highlight = {
                        val hi = (0.25f + 0.5f * press.progress.value) * (Cfg.glassHi / 50f)
                        Highlight.Default.copy(alpha = hi.coerceIn(0f, 1f))
                    },
                    layerBlock = {
                        val s =
                            1f +
                                (3.dp.toPx() / size.height.coerceAtLeast(1f)) * press.progress.value
                        scaleX = s
                        scaleY = s
                    },
                    onDrawSurface = {
                        drawRect(
                            if (DarkColors) ScrimBlack.copy(alpha = 0.10f) else Color.Transparent,
                        )
                    },
                )
                .then(tap)
        }
    Column(modifier = glass.padding(contentPadding), content = content)
}

@Composable
fun Modifier.liquidBg(
    shape: Shape,
    tint: Color = SurfaceWhite,
    highlightAlpha: Float = 0.5f,
    refract: Boolean = false,
    veil: Float = 0.12f,
    blur: Boolean = true,
    always: Boolean = false,
    gate: Dp = 156.dp,
    force: Boolean = false,
): Modifier {
    val bd = LocalCardBackdrop.current ?: CardBackdropHolder.current
    // Dialogs pass force so their glass never depends on the global card switch
    if ((!Cfg.glassCard && !force) || bd == null) return background(tint, shape)

    val gatePx = with(LocalDensity.current) { gate.toPx() }

    var big by remember { mutableStateOf(gate <= 0.dp || (GlassPerf.ready && !GlassPerf.warming)) }

    val scope = rememberCoroutineScope()

    val once = remember { booleanArrayOf(gate <= 0.dp || (GlassPerf.ready && !GlassPerf.warming)) }

    val lensOn = Cfg.glassLens > 0
    val fx = Cfg.glassBlur > 0 || refract || lensOn
    if (!fx) return glassLite(shape, tint, veil)

    if (!GlassPerf.device) return glassLite(shape, tint, veil)
    if (!blur) return glassLite(shape, tint, veil)

    // Elements below the gate never become glass, they keep the flat fill permanently
    var small by remember { mutableStateOf(false) }

    if (!big) {
        if (small) return glassLite(shape, tint, veil)
        // Paint a flat card face while the size is still unknown, so the first frame is never
        // an unpainted hole; the size callback then decides whether the element may upgrade
        return glassShell(shape, tint).onSizeChanged { s ->
            if (!once[0]) {
                once[0] = true
                if (glassAdmit(minOf(s.width, s.height), gatePx)) {
                    scope.launch {
                        // Inside the warm up window the glass appears at once instead of waiting out
                        // the stagger hold, so the first visible frame is already the real glass
                        val wait = glassUpgradeDelay(GlassPerf.warming, GlassPerf.stagger())
                        if (wait > 0L) delay(wait)
                        big = true
                    }
                } else {
                    small = true
                }
            }
        }
    }

    if (!always && !GlassPerf.body) return glassLite(shape, tint, veil)

    val overlay =
        if (tint == AccentBlue || tint == AccentBlueSoft) tint.copy(alpha = 0.55f)
        else Color.Transparent

    val veilEff =
        when {
            veil <= 0f -> 0f
            veil >= 0.30f -> veil
            else -> Cfg.glassVeil / 100f
        }

    val alphaK = cardAlphaK()
    val sheet =
        if (veilEff <= 0f) Color.Transparent
        else if (DarkColors) ScrimBlack.copy(alpha = veilEff * alphaK)
        else GlassGlow.copy(alpha = veilEff * alphaK)
    return drawBackdrop(
        backdrop = bd,
        shape = { shape },
        effects = {
            if (Cfg.glassBlur > 0) {
                padding = maxOf(padding, 40.dp.toPx())
                vibrancy()
                blur(Cfg.glassBlur.dp.toPx())
            }

            val lensBig = size.minDimension >= 160.dp.toPx()
            if (!GlassPerf.flat && lensOn && (refract || Cfg.glassBlur <= 0) && (lensBig || gate <= 0.dp)) {
                padding = maxOf(padding, 40.dp.toPx())
                val r =
                    if (lensBig) Cfg.glassLens.dp.toPx()
                    else minOf(Cfg.glassLens.dp.toPx(), size.minDimension * 0.25f)
                lens(r, 10.dp.toPx())
            }
        },
        highlight = {
            Highlight.Default.copy(alpha = (highlightAlpha * (Cfg.glassHi / 50f)).coerceIn(0f, 1f))
        },
        onDrawSurface = {
            drawRect(if (DarkColors) ScrimBlack.copy(alpha = 0.10f) else Color.Transparent)
            if (overlay.alpha > 0f) drawRect(overlay)
            if (sheet.alpha > 0f) drawRect(sheet)
        },
    )
}