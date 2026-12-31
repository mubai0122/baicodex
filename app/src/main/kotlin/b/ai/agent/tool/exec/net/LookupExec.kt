/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-20
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.agent.tool.exec.net

import b.ai.core.misc.time.Dates
import b.ai.core.model.chat.Route
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import org.json.JSONArray
import org.json.JSONObject
import b.ai.agent.tool.ToolOutcome

private const val FX_BASE = "https://api.frankfurter.dev/v1"
private const val FX_FALLBACK = "https://open.er-api.com/v6/latest"
private const val WT_BASE = "https://worldtime.timezone.io/api/timezone"
private const val LOOKUP_UA = "Mozilla/5.0 (Linux; Android) Baicodex"

internal data class FxRate(
    val date: String,
    val base: String,
    val quote: String,
    val rate: Double,
    val source: String = "",
)

internal data class WtNow(
    val zone: String,
    val local: String,
    val utc: String,
    val offset: String,
    val abbr: String,
    val unix: Long,
    val weekday: Int,
    val doy: Int,
    val week: Int,
    val dst: Boolean,
)

internal fun fxCode(raw: String): String? {
    val s = raw.trim().uppercase(Locale.ROOT)
    return s.takeIf { it.length == 3 && it.all { c -> c in 'A'..'Z' } }
}

internal fun fxDay(raw: String): String? {
    val s = raw.trim()
    if (s.isEmpty()) return ""
    val f = Dates.of("yyyy-MM-dd", Locale.ROOT)
    f.isLenient = false
    val d = runCatching { f.parse(s) }.getOrNull() ?: return null
    return f.format(d)
}

internal fun fxUrl(base: String, quote: String, date: String): String {
    val day = if (date.isEmpty()) "latest" else date
    return "$FX_BASE/$day?base=$base&symbols=$quote"
}

internal fun fxFallbackUrl(base: String): String = "$FX_FALLBACK/$base"

internal fun fxParse(raw: String, quote: String): FxRate? {
    val o = runCatching { JSONObject(raw) }.getOrNull() ?: return null
    val rates = o.optJSONObject("rates") ?: return null
    val v = rates.optDouble(quote, Double.NaN)
    if (v.isNaN() || v <= 0.0) return null
    return FxRate(o.optString("date"), o.optString("base"), quote, v, "frankfurter.dev · 欧洲央行参考价")
}

internal fun fxParseFallback(raw: String, base: String, quote: String): FxRate? {
    val o = runCatching { JSONObject(raw) }.getOrNull() ?: return null
    if (o.optString("result") != "success") return null
    val rates = o.optJSONObject("rates") ?: return null
    val v = rates.optDouble(quote, Double.NaN)
    if (v.isNaN() || v <= 0.0) return null
    val stamp = o.optString("time_last_update_utc")
    val date = runCatching {
        Dates.of("EEE, dd MMM yyyy HH:mm:ss Z", Locale.US).parse(stamp)?.let {
            Dates.of("yyyy-MM-dd", Locale.ROOT).format(it)
        }
    }
        .getOrNull()
        .orEmpty()
    return FxRate(
        date,
        o.optString("base_code").ifBlank { base },
        quote,
        v,
        "open.er-api.com · 今日参考价",
    )
}

internal fun fxNum(v: Double): String {
    if (v.isNaN() || v.isInfinite()) return v.toString()
    val rounded = Math.round(v * 10_000.0) / 10_000.0
    if (rounded == Math.floor(rounded) && Math.abs(rounded) < 1e15)
        return rounded.toLong().toString()
    return String.format(Locale.ROOT, "%.4f", rounded).trimEnd('0').trimEnd('.')
}

internal fun fxFormat(r: FxRate, amount: Double): String = buildString {
    val amt = if (amount > 0.0 && !amount.isNaN() && !amount.isInfinite()) amount else 1.0
    append(fxNum(amt))
        .append(' ')
        .append(r.base)
        .append(" = ")
        .append(fxNum(r.rate * amt))
        .append(' ')
        .append(r.quote)
        .append('\n')
    append("汇率：1 ")
        .append(r.base)
        .append(" = ")
        .append(fxNum(r.rate))
        .append(' ')
        .append(r.quote)
        .append('\n')
    if (r.date.isNotBlank()) append("取价日期：").append(r.date).append('\n')
    if (r.source.isNotBlank()) append("数据源：").append(r.source).append('\n')
    append("说明：官方参考价只在工作日发布，周末与节假日沿用上一个交易日的值。")
}

internal fun wtZone(raw: String): String? {
    val s = raw.trim().replace(' ', '_')
    if (s.isEmpty() || s.length > 64) return null
    val ok = s.all { c ->
        (c in 'a'..'z') ||
            (c in 'A'..'Z') ||
            (c in '0'..'9') ||
            c == '/' ||
            c == '_' ||
            c == '-' ||
            c == '+'
    }
    if (!ok) return null
    if (s.startsWith('/') || s.endsWith('/') || s.contains("//")) return null
    return s
}

internal fun wtUrl(zone: String): String =
    "$WT_BASE/" + zone.split('/').joinToString("/") { URLEncoder.encode(it, "UTF-8") }

internal fun wtStamp(raw: String): String {
    val s = raw.trim().replace('T', ' ')
    return if (s.length > 19 && s[10] == ' ') s.take(19) else s
}

internal fun wtParse(raw: String): WtNow? {
    val o = runCatching { JSONObject(raw) }.getOrNull() ?: return null
    val zone = o.optString("timezone")
    if (zone.isBlank() || !o.has("datetime") || !o.has("utc_datetime")) return null
    return WtNow(
        zone = zone,
        local = wtStamp(o.optString("datetime")),
        utc = wtStamp(o.optString("utc_datetime")),
        offset = o.optString("utc_offset"),
        abbr = o.optString("abbreviation"),
        unix = o.optLong("unixtime"),
        weekday = o.optInt("day_of_week", -1),
        doy = o.optInt("day_of_year", 0),
        week = o.optInt("week_number", 0),
        dst = o.optBoolean("dst", false),
    )
}

internal fun wtFormat(w: WtNow): String = buildString {
    val week = listOf("周日", "周一", "周二", "周三", "周四", "周五", "周六")
    append(w.zone).append('\n')
    append("当地时间：").append(w.local)
    if (w.weekday in 0..6) append("（").append(week[w.weekday]).append("）")
    append('\n')
    append("UTC 时间：").append(w.utc).append('\n')
    val dstText = if (w.dst) "夏令时生效" else "未启用夏令时"
    append("UTC 偏移：").append(w.offset)
    if (w.abbr.isNotBlank()) append("（").append(w.abbr).append("）")
    append(" · ").append(dstText).append('\n')
    append("时间戳：").append(w.unix).append('\n')
    if (w.doy > 0) append("年内第 ").append(w.doy).append(" 天")
    if (w.week > 0) append(" · 第 ").append(w.week).append(" 周")
    append('\n').append("数据源：worldtime.timezone.io")
}

internal fun wtZones(raw: String, keyword: String, limit: Int): String {
    val arr = runCatching { JSONArray(raw) }.getOrNull() ?: return ""
    val all = ArrayList<String>(arr.length())
    for (i in 0 until arr.length()) {
        val s = arr.optString(i)
        if (s.isNotBlank()) all.add(s)
    }
    val key = keyword.trim()
    val hits = if (key.isEmpty()) all.sorted() else all.filter { it.contains(key, true) }.sorted()
    val cap = limit.coerceIn(1, 200)
    val sb = StringBuilder("可用地区代码共 ${all.size} 个")
    if (key.isNotEmpty()) sb.append("，匹配「").append(key).append("」的 ") // keep the count on one line
    if (key.isNotEmpty()) sb.append(hits.size).append(" 个")
    sb.append("：\n")
    if (hits.isEmpty()) {
        sb.append("（没有匹配，试试 action=list 不带 keyword 看全部）")
        return sb.toString()
    }
    hits.take(cap).forEach { sb.append("- ").append(it).append('\n') }
    if (hits.size > cap) sb.append("…还有 ${hits.size - cap} 个，用 keyword 缩小范围")
    return sb.toString().trimEnd()
}

private fun lookupGet(url: String): String? {
    val c = URL(url).openConnection() as HttpURLConnection
    c.connectTimeout = 15_000
    c.readTimeout = 30_000
    c.instanceFollowRedirects = true
    c.setRequestProperty("User-Agent", LOOKUP_UA)
    c.setRequestProperty("Accept", "application/json")
    return try {
        val code = c.responseCode
        if (code !in 200..299) null
        else c.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
    } finally {
        c.disconnect()
    }
}

internal fun fxRate(a: JSONObject): ToolOutcome {
    val base =
        fxCode(a.optString("from").ifBlank { a.optString("base") })
            ?: return ToolOutcome(false, "失败：from 要填三个字母的货币代码，如 USD、CNY、EUR", Route.SANDBOX)
    val quote =
        fxCode(a.optString("to").ifBlank { a.optString("quote") })
            ?: return ToolOutcome(false, "失败：to 要填三个字母的货币代码，如 CNY、JPY", Route.SANDBOX)
    val day =
        fxDay(a.optString("date"))
            ?: return ToolOutcome(false, "失败：date 格式不对，要用 yyyy-MM-dd，不填表示最新汇率", Route.SANDBOX)
    val amount = a.optDouble("amount", 1.0).takeIf { it > 0.0 && !it.isNaN() } ?: 1.0
    if (base == quote) return ToolOutcome(true, "1 $base = 1 $quote（同一种货币，无需换算）", Route.SANDBOX)

    val raw = runCatching {
        lookupGet(fxUrl(base, quote, day))
    }
        .getOrElse {
            return ToolOutcome(
                false,
                "查询失败：" + (it.message ?: it.javaClass.simpleName),
                Route.SANDBOX,
            )
        }
    fxParse(raw.orEmpty(), quote)?.let {
        return ToolOutcome(true, fxFormat(it, amount), Route.SANDBOX)
    }
    if (day.isNotEmpty()) {
        return ToolOutcome(
            false,
            "失败：$base→$quote 在 $day 没有公开参考汇率（Frankfurter 只收录约 30 种主要货币，" + "且只在工作日发布；可换一个交易日再试）",
            Route.SANDBOX,
        )
    }
    val fb = runCatching { lookupGet(fxFallbackUrl(base)) }.getOrNull().orEmpty()
    val row =
        fxParseFallback(fb, base, quote)
            ?: return ToolOutcome(
                false,
                "失败：$base→$quote 没有公开汇率（Frankfurter 只收录约 30 种主要货币；" +
                    "跨币种可先用 USD / EUR / CNY 中转，或检查货币代码是否写错）",
                Route.SANDBOX,
            )
    return ToolOutcome(true, fxFormat(row, amount), Route.SANDBOX)
}

internal fun worldTime(a: JSONObject): ToolOutcome {
    val action = a.optString("action", "now").trim().lowercase(Locale.ROOT).ifEmpty { "now" }
    if (action == "list") {
        val raw =
            runCatching { lookupGet(WT_BASE) }
                .getOrElse {
                    return ToolOutcome(
                        false,
                        "查询失败：" + (it.message ?: it.javaClass.simpleName),
                        Route.SANDBOX,
                    )
                } ?: return ToolOutcome(false, "失败：地区代码列表接口没有返回数据", Route.SANDBOX)
        val text = wtZones(raw, a.optString("keyword"), a.optInt("limit", 60))
        return if (text.isBlank()) ToolOutcome(false, "失败：地区代码列表返回看不懂的内容", Route.SANDBOX)
        else ToolOutcome(true, text, Route.SANDBOX)
    }
    if (action != "now") {
        return ToolOutcome(false, "不认识的 action：$action（now / list）", Route.SANDBOX)
    }
    val zone =
        wtZone(a.optString("zone").ifBlank { a.optString("region") })
            ?: return ToolOutcome(
                false,
                "失败：zone 要填 IANA 地区代码，如 Asia/Shanghai、Europe/London、America/New_York、UTC；" +
                    "不知道写什么可先 action=list 查",
                Route.SANDBOX,
            )
    val raw = runCatching {
        lookupGet(wtUrl(zone))
    }
        .getOrElse {
            return ToolOutcome(
                false,
                "查询失败：" + (it.message ?: it.javaClass.simpleName),
                Route.SANDBOX,
            )
        }
    if (raw == null) {
        return ToolOutcome(
            false,
            "失败：没有这个地区代码 $zone（写法是 大洲/城市，如 Asia/Shanghai；可先 action=list 查）",
            Route.SANDBOX,
        )
    }
    val w =
        wtParse(raw) ?: return ToolOutcome(false, "失败：时间接口返回看不懂的内容：${raw.take(200)}", Route.SANDBOX)
    return ToolOutcome(true, wtFormat(w), Route.SANDBOX)
}
