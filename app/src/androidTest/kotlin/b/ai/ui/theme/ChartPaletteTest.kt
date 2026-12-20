/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-15 14:26:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

// Instrumented tests for the chart palette: the fixed colour wheel must stay untouched when the
// theme sync switch is off, and the themed wheel must stay distinct and readable when it is on.
package b.ai.ui.theme

import androidx.test.ext.junit.runners.AndroidJUnit4
import b.ai.core.cfg.app.Cfg
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.math.abs

@RunWith(AndroidJUnit4::class)
class ChartPaletteTest {

    // Restore the user setting so a test run never changes what the app shows afterwards
    @After
    fun restore() {
        Cfg.mdChartTint = false
    }

    @Test
    fun switchOffKeepsTheFixedEightColourWheel() {
        Cfg.mdChartTint = false
        val wheel = chartSeriesColors()
        assertEquals(8, wheel.size)
        assertEquals(ChartSeries1, wheel[0])
        assertEquals(ChartSeries8, wheel[7])
    }

    @Test
    fun switchOnDerivesEightDistinctColours() {
        Cfg.mdChartTint = true
        val wheel = chartSeriesColors()
        assertEquals(8, wheel.size)
        // Every derived colour has to be visually apart from its neighbours, otherwise a multi
        // series chart becomes unreadable even though it technically follows the theme
        for (i in wheel.indices) {
            for (j in i + 1 until wheel.size) {
                val d = channelDistance(wheel[i], wheel[j])
                assertTrue("series $i and $j are too close: $d", d > 24)
            }
        }
    }

    @Test
    fun themedWheelFollowsTheAccentHue() {
        Cfg.mdChartTint = true
        val wheel = chartSeriesColors()
        // The first series sits on the appearance colour hue, so the diagram reads as themed
        val accent = hueOf(AccentBlue)
        val first = hueOf(wheel[0])
        assertTrue("first series hue $first drifted from accent hue $accent", hueGap(first, accent) < 6f)
        assertNotEquals(ChartSeries1, wheel[0])
    }

    @Test
    fun paletteIsStableAcrossRepeatedReads() {
        Cfg.mdChartTint = true
        val a = chartSeriesColors()
        val b = chartSeriesColors()
        assertEquals(a, b)
    }

    // Largest per channel difference, used as a cheap perceptual distance for the assertions above
    private fun channelDistance(a: androidx.compose.ui.graphics.Color, b: androidx.compose.ui.graphics.Color): Int {
        fun ch(v: Float) = (v * 255f).toInt()
        return maxOf(
            abs(ch(a.red) - ch(b.red)),
            abs(ch(a.green) - ch(b.green)),
            abs(ch(a.blue) - ch(b.blue))
        )
    }

    private fun hueOf(c: androidx.compose.ui.graphics.Color): Float {
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(
            android.graphics.Color.rgb((c.red * 255).toInt(), (c.green * 255).toInt(), (c.blue * 255).toInt()),
            hsv
        )
        return hsv[0]
    }

    private fun hueGap(a: Float, b: Float): Float {
        val d = abs(a - b) % 360f
        return if (d > 180f) 360f - d else d
    }
}