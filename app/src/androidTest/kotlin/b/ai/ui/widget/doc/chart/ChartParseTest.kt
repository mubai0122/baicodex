/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-14 08:15:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

// Instrumented tests for the chart, timeline and flow fence dialects.
package b.ai.ui.widget.doc.chart

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Covers parsing, the number reader and the layered flow layout input. */
@RunWith(AndroidJUnit4::class)
class ChartParseTest {

    @Test
    fun numbersAcceptSeparatorsAndPercent() {
        assertEquals(1200.0, ChartParse.num("1,200")!!, 0.001)
        assertEquals(45.0, ChartParse.num("45%")!!, 0.001)
        assertNull(ChartParse.num("n/a"))
    }

    @Test
    fun chartReadsTitleKindLabelsAndSeries() {
        val src = """
            # 月度销量
            type: line
            labels: 一月, 二月, 三月
            手机: 10, 20, 30
            平板: 5, 8, 13
        """.trimIndent()
        val spec = ChartParse.chart(src)
        assertNotNull(spec)
        spec!!
        assertEquals("月度销量", spec.title)
        assertEquals(ChartKind.Line, spec.kind)
        assertEquals(listOf("一月", "二月", "三月"), spec.labels)
        assertEquals(2, spec.series.size)
        assertEquals("手机", spec.series[0].name)
        assertEquals(listOf(10.0, 20.0, 30.0), spec.series[0].values)
        assertEquals(3, spec.count)
    }

    @Test
    fun chartDefaultsToBarWhenTypeIsMissing() {
        val spec = ChartParse.chart("a: 1, 2\nb: 3, 4")!!
        assertEquals(ChartKind.Bar, spec.kind)
    }

    @Test
    fun emptyChartReturnsNull() {
        assertNull(ChartParse.chart("# 只有标题\n没有数据"))
    }

    @Test
    fun timelineReadsEventsAndKeepsBareRows() {
        val src = """
            # 项目历程
            2024: 立项
            - 2025: 内测
            上线
        """.trimIndent()
        val spec = ChartParse.timeline(src)!!
        assertEquals("项目历程", spec.title)
        assertEquals(3, spec.events.size)
        assertEquals("2024" to "立项", spec.events[0].at to spec.events[0].what)
        assertEquals("2025" to "内测", spec.events[1].at to spec.events[1].what)
        // A row without a colon keeps the whole text as the event body
        assertEquals("" to "上线", spec.events[2].at to spec.events[2].what)
    }

    @Test
    fun flowParsesPlainAndLabelledEdges() {
        val src = """
            # 登录流程
            flowchart TD
            开始 --> 输入账号
            输入账号 --校验--> 通过
            通过 --> 主页
        """.trimIndent()
        val spec = ChartParse.flow(src)!!
        assertEquals("登录流程", spec.title)
        // The mermaid header line must not become a node
        assertEquals(4, spec.nodes.size)
        assertEquals(3, spec.edges.size)
        assertEquals("校验", spec.edges[1].label)
        assertEquals(3, ChartParse.links(spec).size)
    }

    @Test
    fun flowNodeWrappersAreStripped() {
        val spec = ChartParse.flow("A[开始] --> B[结束]")!!
        assertEquals(listOf("开始", "结束"), spec.nodes.map { it.text })
    }

    @Test
    fun layersPutSourcesOnTheTopRow() {
        val src = "a --> b\na --> c\nb --> d\nc --> d"
        val spec = ChartParse.flow(src)!!
        val layers = ChartParse.layers(spec)
        val byText = spec.nodes.associate { it.text to it.id }
        assertEquals(0, layers[byText["a"]])
        assertEquals(1, layers[byText["b"]])
        assertEquals(1, layers[byText["c"]])
        // Longest path: d waits for both b and c, so it lands on layer 2
        assertEquals(2, layers[byText["d"]])
    }

    @Test
    fun cycleDoesNotHangAndStillGetsLayers() {
        // a -> b -> c -> a is a cycle; every node must still receive a finite layer
        val spec = ChartParse.flow("a --> b\nb --> c\nc --> a")!!
        val layers = ChartParse.layers(spec)
        assertEquals(spec.nodes.size, layers.size)
        assertTrue(layers.values.all { it in 0..3 })
    }

    @Test
    fun flowWithoutEdgesReturnsNull() {
        assertNull(ChartParse.flow("只有一行文字"))
    }
}