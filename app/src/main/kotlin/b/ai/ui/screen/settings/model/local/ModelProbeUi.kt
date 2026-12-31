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
import b.ai.R
import b.ai.core.dev.ApiProbe

/** One measurable probe round, in the order the checker always runs them. */
internal enum class ProbeRound(val key: String, val labelRes: Int) {
    TEXT(ApiProbe.ROUND_TEXT, R.string.mp_round_text),

    TOOL(ApiProbe.ROUND_TOOL, R.string.mp_round_tool),

    PARAM(ApiProbe.ROUND_PARAM, R.string.mp_round_param),

    VISION(ApiProbe.ROUND_IMAGE, R.string.mp_round_vision),
}

/** Per round phase shown next to the round name while the test runs and after it lands. */
internal enum class ProbePhase(val res: Int) {
    WAIT(R.string.mp_st_wait),

    SEND(R.string.mp_st_send),

    GEN(R.string.mp_st_gen),

    OK(R.string.mp_st_ok),

    FAIL(R.string.mp_st_fail),

    SKIP(R.string.mp_st_skip),
}

/** One finished round: what the panel prints in its scrollable result box. */
internal data class ProbeLine(
    val round: ProbeRound,
    val phase: ProbePhase,
    val ms: Long,
    val detail: String,
)

// The text round always runs, the rest follow the capabilities the config already enabled
internal fun probeRecommended(vision: Boolean, tool: Boolean, reasoning: Boolean): Set<ProbeRound> =
    buildSet {
        add(ProbeRound.TEXT)
        if (tool) add(ProbeRound.TOOL)
        if (reasoning) add(ProbeRound.PARAM)
        if (vision) add(ProbeRound.VISION)
    }

// Picked rounds always keep the canonical order and never drop the text round
internal fun probePicked(order: Set<ProbeRound>): List<ProbeRound> =
    ProbeRound.entries.filter { it in order || it == ProbeRound.TEXT }

// Phase of one round while the run is in flight: finished rounds read their outcome, the
// active round stays 发送中 until the first streamed delta flips it to 生成中
internal fun probePhaseDuring(
    round: ProbeRound,
    active: ProbeRound?,
    generating: Boolean,
    finished: Map<ProbeRound, ProbePhase>,
): ProbePhase =
    finished[round]
        ?: when {
            round == active && generating -> ProbePhase.GEN
            round == active -> ProbePhase.SEND
            else -> ProbePhase.WAIT
        }

// Flattens the probe result into one line per executed round, unpicked rounds report as skipped
internal fun probeLines(o: ApiProbe.Out): List<ProbeLine> {
    val out = ArrayList<ProbeLine>(ProbeRound.entries.size)
    out.add(line(ProbeRound.TEXT, o.text))
    out.add(line(ProbeRound.TOOL, o.tools))
    out.add(line(ProbeRound.PARAM, o.params))
    out.add(line(ProbeRound.VISION, o.vision, o.skipped))
    return out
}

private fun line(round: ProbeRound, r: ApiProbe.R?, skipped: String = ""): ProbeLine =
    when {
        r == null -> ProbeLine(round, ProbePhase.SKIP, 0, skipped)
        r.ok -> ProbeLine(round, ProbePhase.OK, r.ms, r.reply)
        else -> ProbeLine(round, ProbePhase.FAIL, r.ms, r.err)
    }

// Copyable report: one header line plus one line per round, the phase text is localized
internal fun probeReportText(ctx: Context, o: ApiProbe.Out): String =
    buildString {
        append(ctx.getString(R.string.mp_title)).append('\n')
        probeLines(o).forEach { l ->
            append(ctx.getString(l.round.labelRes))
            append(" · ").append(ctx.getString(l.phase.res))
            if (l.ms > 0) append(" · ").append(l.ms).append("ms")
            if (l.detail.isNotBlank()) append(" · ").append(l.detail)
            append('\n')
        }
    }
