/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-27
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.screen.settings.model.local

import android.content.Context
import androidx.test.platform.app.InstrumentationRegistry
import b.ai.R
import b.ai.core.dev.ApiProbe
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pins the probe UI state machine: which rounds are recommended, how the picker orders them,
 * how each segment phase advances, and how the finished rounds flatten into a report.
 */
class ModelProbeUiTest {

    private val ctx: Context = InstrumentationRegistry.getInstrumentation().targetContext

    private fun r(ok: Boolean, ms: Long = 12, reply: String = "", err: String = "") =
        ApiProbe.R(ok, ms, reply, err)

    // The text round always runs, the others follow the enabled capabilities
    @Test
    fun recommendedFollowsEnabledCapabilities() {
        assertEquals(setOf(ProbeRound.TEXT), probeRecommended(false, false, false))
        assertEquals(
            setOf(ProbeRound.TEXT, ProbeRound.TOOL),
            probeRecommended(false, true, false),
        )
        assertEquals(
            setOf(ProbeRound.TEXT, ProbeRound.PARAM),
            probeRecommended(false, false, true),
        )
        assertEquals(
            setOf(ProbeRound.TEXT, ProbeRound.VISION),
            probeRecommended(true, false, false),
        )
        assertEquals(
            ProbeRound.entries.toSet(),
            probeRecommended(true, true, true),
        )
    }

    // Picked rounds keep the canonical order no matter what order the set holds
    @Test
    fun pickedKeepsCanonicalOrder() {
        val picked = probePicked(setOf(ProbeRound.VISION, ProbeRound.TOOL))
        assertEquals(listOf(ProbeRound.TEXT, ProbeRound.TOOL, ProbeRound.VISION), picked)
    }

    // The text round can never be dropped from the run
    @Test
    fun textRoundIsNeverDropped() {
        val picked = probePicked(emptySet())
        assertEquals(listOf(ProbeRound.TEXT), picked)
        assertTrue(picked.contains(ProbeRound.TEXT))
    }

    // Idle rounds wait, the active one sends and flips to generating once a delta landed
    @Test
    fun phaseWalksFromSendToGenerate() {
        val done = emptyMap<ProbeRound, ProbePhase>()
        assertEquals(
            ProbePhase.WAIT,
            probePhaseDuring(ProbeRound.TEXT, null, false, done),
        )
        assertEquals(
            ProbePhase.WAIT,
            probePhaseDuring(ProbeRound.VISION, ProbeRound.TEXT, true, done),
        )
        assertEquals(
            ProbePhase.SEND,
            probePhaseDuring(ProbeRound.TEXT, ProbeRound.TEXT, false, done),
        )
        assertEquals(
            ProbePhase.GEN,
            probePhaseDuring(ProbeRound.TEXT, ProbeRound.TEXT, true, done),
        )
    }

    // A finished round keeps its outcome even while another round is still running
    @Test
    fun finishedPhaseWinsOverActiveRound() {
        val done = mapOf(ProbeRound.TEXT to ProbePhase.OK)
        assertEquals(
            ProbePhase.OK,
            probePhaseDuring(ProbeRound.TEXT, ProbeRound.TOOL, true, done),
        )
        val failed = mapOf(ProbeRound.TOOL to ProbePhase.FAIL)
        assertEquals(
            ProbePhase.FAIL,
            probePhaseDuring(ProbeRound.TOOL, ProbeRound.PARAM, false, failed),
        )
    }

    // Unpicked rounds report as skipped with the reason the probe handed back
    @Test
    fun skippedRoundsCarryTheReason() {
        val out =
            ApiProbe.Out(
                text = r(true, 30, "测试测试"),
                vision = null,
                skipped = "视觉输入开关是关的，跳过图片轮",
                tools = null,
                params = r(false, 8, "", "没返回正文"),
            )
        val lines = probeLines(out)
        assertEquals(4, lines.size)
        val vision = lines.first { it.round == ProbeRound.VISION }
        assertEquals(ProbePhase.SKIP, vision.phase)
        assertEquals("视觉输入开关是关的，跳过图片轮", vision.detail)
        val tool = lines.first { it.round == ProbeRound.TOOL }
        assertEquals(ProbePhase.SKIP, tool.phase)
    }

    // One line per round, phases follow ok and failed results
    @Test
    fun linesMirrorRoundOutcomes() {
        val out =
            ApiProbe.Out(
                text = r(true, 30, "测试测试"),
                vision = r(false, 40, "蓝色", "没认出纯黑"),
                skipped = "",
                tools = r(true, 20, "exec_shell × 1"),
                params = r(true, 25, "2 · 思考 12 字"),
            )
        val lines = probeLines(out)
        assertEquals(listOf(ProbePhase.OK, ProbePhase.OK, ProbePhase.OK, ProbePhase.FAIL), lines.map { it.phase })
        assertEquals(30L, lines.first { it.round == ProbeRound.TEXT }.ms)
        assertEquals("exec_shell × 1", lines.first { it.round == ProbeRound.TOOL }.detail)
        assertEquals("没认出纯黑", lines.first { it.round == ProbeRound.VISION }.detail)
    }

    // The copyable report opens with the title and has exactly one line per round
    @Test
    fun reportHasOneLinePerRound() {
        val out =
            ApiProbe.Out(
                text = r(true, 30, "测试测试"),
                vision = null,
                skipped = "视觉输入开关是关的，跳过图片轮",
                tools = null,
                params = null,
            )
        val report = probeReportText(ctx, out)
        val lines = report.trim().split('\n')
        assertEquals(1 + ProbeRound.entries.size, lines.size)
        assertTrue(lines[0].contains(ctx.getString(R.string.mp_title)))
        assertFalse(report.contains("null"))
        assertTrue(
            report.contains(ctx.getString(R.string.mp_round_vision)) &&
                report.contains(ctx.getString(R.string.mp_st_skip)),
        )
    }

    // Failed rounds print their error text and never a blank segment
    @Test
    fun reportPrintsErrors() {
        val out = ApiProbe.Out(r(false, 0, "", "base_url 还没填"), null, "配置不全，一轮都没跑")
        val report = probeReportText(ctx, out)
        assertTrue(report.contains("base_url 还没填"))
        assertTrue(report.contains(ctx.getString(R.string.mp_st_fail)))
    }
}