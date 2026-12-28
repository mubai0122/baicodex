/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-28
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Subscription quota model of the coding tool vendors.
 *
 * The three coding tool vendors each expose their own undocumented rate limit payload, so this
 * object owns the translation from those payloads into one tiny window list the settings page can
 * render. Every function here stays pure so the parsing and the label formatting stay testable
 * without a network or a logged in account.
 */

package b.ai.core.model.quota

import b.ai.core.misc.time.Dates
import java.net.URL
import java.util.TimeZone
import kotlin.math.roundToInt
import org.json.JSONObject

// A quota window of the vendor, the kind decides the localized label shown next to the bar
enum class QuotaKind {
    H5,
    D7,
    ROLLING,
    WEEKLY,
    MONTHLY,
    OTHER,
}

data class QuotaWindow(
    val kind: QuotaKind,
    // Vendor supplied label, only set for the per model weekly caps of the claude plans
    val label: String,
    val usedPercent: Int,
    // Epoch millis of the next reset, zero when the payload carried no reset information
    val resetAt: Long,
)

data class QuotaSnapshot(
    val vendor: String,
    val windows: List<QuotaWindow>,
    val plan: String = "",
    // Remaining banked resets of the codex plans, negative when the payload has no such field
    val credits: Int = -1,
)

object Quota {

    const val CODEX = "codex"

    const val CLAUDE_CODE = "claudecode"

    const val OPENCODE = "opencode"

    val vendors: Set<String> = setOf(CODEX, CLAUDE_CODE, OPENCODE)

    private const val FIVE_HOURS = 18_000L

    private const val SEVEN_DAYS = 604_800L

    fun supports(providerId: String): Boolean = providerId in vendors

    fun parse(vendor: String, raw: String, now: Long = System.currentTimeMillis()): QuotaSnapshot? =
        when (vendor) {
            CODEX -> parseCodex(raw, now)
            CLAUDE_CODE -> parseClaude(raw, now)
            OPENCODE -> parseOpenCode(raw, now)
            else -> null
        }

    // The codex payload carries a primary and a secondary window plus the banked reset count
    fun parseCodex(raw: String, now: Long = System.currentTimeMillis()): QuotaSnapshot? {
        val o = runCatching { JSONObject(raw) }.getOrNull() ?: return null
        val rl = o.optJSONObject("rate_limit") ?: o.optJSONObject("rate_limits")
        val out = ArrayList<QuotaWindow>()
        rl?.optJSONObject("primary_window")?.let { out += codexWindow(it, QuotaKind.H5, now) }
        rl?.optJSONObject("secondary_window")?.let { out += codexWindow(it, QuotaKind.D7, now) }
        val plan = o.optString("plan_type")
        val credits =
            o.optJSONObject("rate_limit_reset_credits")?.optInt("available_count", -1) ?: -1
        return QuotaSnapshot(CODEX, out, plan, credits)
    }

    private fun codexWindow(w: JSONObject, fallback: QuotaKind, now: Long): QuotaWindow {
        val seconds = w.optLong("limit_window_seconds", 0L)
        val kind = kindOfSeconds(seconds, fallback)
        val pct = clampPct(w.optDouble("used_percent", 0.0))
        val resetSec = w.optLong("reset_at", 0L)
        val after = w.optLong("reset_after_seconds", 0L)
        // reset_at is a unix second stamp, the relative field only covers a missing stamp
        val resetAt =
            when {
                resetSec > 0L -> if (resetSec > 1_000_000_000_000L) resetSec else resetSec * 1000L
                after > 0L -> now + after * 1000L
                else -> 0L
            }
        return QuotaWindow(kind, "", pct, resetAt)
    }

    private fun kindOfSeconds(seconds: Long, fallback: QuotaKind): QuotaKind =
        when {
            seconds in 1L..FIVE_HOURS -> QuotaKind.H5
            seconds >= SEVEN_DAYS -> QuotaKind.D7
            else -> fallback
        }

    // The claude payload carries a five hour window and the weekly windows per model family
    fun parseClaude(raw: String, now: Long = System.currentTimeMillis()): QuotaSnapshot? {
        val o = runCatching { JSONObject(raw) }.getOrNull() ?: return null
        val out = ArrayList<QuotaWindow>()
        // utilization is a percentage on most accounts but arrives as a fraction on some
        fun add(key: String, kind: QuotaKind, label: String) {
            val w = o.optJSONObject(key) ?: return
            if (!w.has("utilization")) return
            val pct = percentOf(w.optDouble("utilization", 0.0))
            out += QuotaWindow(kind, label, pct, isoMs(w.optString("resets_at")))
        }
        add("five_hour", QuotaKind.H5, "")
        add("seven_day", QuotaKind.D7, "")
        add("seven_day_sonnet", QuotaKind.D7, "Sonnet")
        add("seven_day_opus", QuotaKind.D7, "Opus")
        return QuotaSnapshot(CLAUDE_CODE, out)
    }

    // The opencode go plan publishes three windows under usage, the zen keys have none at all
    fun parseOpenCode(raw: String, now: Long = System.currentTimeMillis()): QuotaSnapshot? {
        val o = runCatching { JSONObject(raw) }.getOrNull() ?: return null
        val u = o.optJSONObject("usage") ?: o
        val out = ArrayList<QuotaWindow>()
        fun add(key: String, kind: QuotaKind) {
            val w = u.optJSONObject(key) ?: return
            val raw1 = if (w.has("percent")) w.optDouble("percent", 0.0) else w.optDouble("used_percent", 0.0)
            val at = w.optString("resetsAt").ifBlank { w.optString("resets_at") }
            out += QuotaWindow(kind, "", clampPct(raw1), isoMs(at))
        }
        add("rolling", QuotaKind.ROLLING)
        add("weekly", QuotaKind.WEEKLY)
        add("monthly", QuotaKind.MONTHLY)
        return QuotaSnapshot(OPENCODE, out)
    }

    // A percentage arrives either already scaled or as a zero to one fraction
    fun percentOf(v: Double): Int {
        if (v <= 0.0) return 0
        val pct = if (v <= 1.0) v * 100.0 else v
        return pct.roundToInt().coerceIn(0, 100)
    }

    fun clampPct(v: Double): Int = v.roundToInt().coerceIn(0, 100)

    // Parses the iso stamp the claude payload uses, keeping the huge timezone offsets in mind
    fun isoMs(s: String): Long {
        val t = s.trim()
        if (t.length < 19) return 0L
        val head = t.substring(0, 19).replace(' ', 'T')
        val f = Dates.of("yyyy-MM-dd'T'HH:mm:ss")
        f.timeZone = TimeZone.getTimeZone("UTC")
        val base = runCatching { f.parse(head)?.time ?: 0L }.getOrDefault(0L)
        if (base <= 0L) return 0L
        val tail = t.substring(19)
        val m = Regex("([+-])(\\d{2}):?(\\d{2})").find(tail) ?: return base
        val sign = if (m.groupValues[1] == "-") -1 else 1
        val hh = m.groupValues[2].toIntOrNull() ?: 0
        val mm = m.groupValues[3].toIntOrNull() ?: 0
        val offMin = sign * (hh * 60 + mm)
        return base - offMin * 60_000L
    }

    // Short countdown text of the remaining window, empty once the reset already passed
    fun leftText(ms: Long): String {
        if (ms <= 0L) return ""
        val mins = ms / 60_000L
        if (mins < 1L) return "<1m"
        val days = mins / 1440L
        val hours = (mins % 1440L) / 60L
        val rest = mins % 60L
        return when {
            days > 0L && hours > 0L -> "${days}d ${hours}h"
            days > 0L -> "${days}d"
            hours > 0L && rest > 0L -> "${hours}h ${rest}m"
            hours > 0L -> "${hours}h"
            else -> "${rest}m"
        }
    }

    // Zero is the calm tier, one the warning tier and two the exhausted tier of the quota bar
    fun tierOf(percent: Int): Int =
        when {
            percent >= 90 -> 2
            percent >= 70 -> 1
            else -> 0
        }

    // Candidate urls in probe order, the codex and claude hosts come from the configured base
    fun urlCandidates(vendor: String, baseUrl: String): List<String> =
        when (vendor) {
            CODEX -> listOf(originOf(baseUrl).ifBlank { "https://chatgpt.com" } + "/backend-api/wham/usage")
            CLAUDE_CODE ->
                listOf(originOf(baseUrl).ifBlank { "https://api.anthropic.com" } + "/api/oauth/usage")
            OPENCODE -> {
                val root = baseUrl.trim().trimEnd('/').removeSuffix("/v1")
                listOf(
                        "$root/go/v1/usage",
                        "https://opencode.ai/inference/go/v1/usage",
                        "https://opencode.ai/zen/go/v1/usage",
                    )
                    .distinct()
            }
            else -> emptyList()
        }

    fun originOf(url: String): String {
        val u = runCatching { URL(url.trim()) }.getOrNull() ?: return ""
        val port = if (u.port > 0) ":" + u.port else ""
        return "${u.protocol}://${u.host}$port"
    }
}
