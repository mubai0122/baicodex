/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:06
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.core.data.usage
import b.ai.core.data.db.Repo
import b.ai.core.data.profile.Prices
import b.ai.core.cfg.app.Cfg

import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

/**
 * Aggregated usage models for the statistics screen.
 *
 * The ledger stores one row per request: tokens, latency, success flag, whether the attempt was
 * a retry, and the feature tag (chat / sub / title / sum / media). Everything here is derived
 * from that ledger, priced per model through [Prices].
 */

/** One day of usage; cached is the part of prompt that hit the prompt cache */
data class DayUse(
    val day: String,
    val prompt: Long,
    val completion: Long,
    val cached: Long = 0,
    val cost: Double = 0.0,
    val saved: Double = 0.0,
    val req: Int = 0,
    val fail: Int = 0,
    val retry: Int = 0,
    val msSum: Long = 0,
    val firstSum: Long = 0
) {
    val total: Long get() = prompt + completion
    // Rows that actually produced tokens; failed attempts stay in req so error rate has a base
    val okCount: Int get() = (req - fail).coerceAtLeast(0)
    // Cache hit rate of this day in 0..1
    val hitRate: Float get() = if (prompt > 0) cached.toFloat() / prompt else 0f
}

/** Active days and tokens of one month */
data class MonthUse(val month: String, val activeDays: Int, val tokens: Long)

/** One day folded by SQL; the extra counters come from the v2 health columns */
data class RawDay(
    val day: String,
    val prompt: Long,
    val cached: Long,
    val completion: Long,
    val req: Int = 0,
    val fail: Int = 0,
    val retry: Int = 0,
    val msSum: Long = 0,
    val firstSum: Long = 0
) {
    val total: Long get() = prompt + completion
}

/** Model price: currency per million tokens; all three zero means tokens are counted but not priced */
data class Price(val inP: Float = 0f, val outP: Float = 0f, val cacheP: Float = 0f) {
    val on: Boolean get() = inP > 0f || outP > 0f || cacheP > 0f

    /** Cost of one usage record; cached tokens are priced at the cache rate, never at input rate */
    fun cost(prompt: Long, cached: Long, completion: Long): Double {
        if (!on) return 0.0
        val c = cached.coerceIn(0L, prompt)
        return ((prompt - c) * inP + c * cacheP + completion * outP) / 1_000_000.0
    } //折钱

    /** Money saved by cache hits compared with paying the full input price */
    fun saved(cached: Long): Double {
        if (!on) return 0.0
        val d = inP - cacheP
        if (d <= 0f) return 0.0
        return cached * d / 1_000_000.0
    } //缓存省下的钱

    companion object {
        fun now() = Price(Cfg.priceIn, Cfg.priceOut, Cfg.priceCache)
    }
}

/** All-time usage of one model, priced with its own rates */
data class ModelUse(
    val name: String,
    val prompt: Long,
    val cached: Long,
    val completion: Long,
    val cost: Double = 0.0,
    val saved: Double = 0.0,
    val req: Int = 0,
    val fail: Int = 0,
    val retry: Int = 0,
    val msSum: Long = 0,
    val firstSum: Long = 0
) {
    val total: Long get() = prompt + completion
    val okCount: Int get() = (req - fail).coerceAtLeast(0)
    val hitRate: Float get() = if (prompt > 0) cached.toFloat() / prompt else 0f
    val avgMs: Long get() = if (okCount > 0) msSum / okCount else 0
}

/** Raw day x model aggregate as returned by SQL */
data class RawDayModel(
    val day: String,
    val model: String,
    val prompt: Long,
    val cached: Long,
    val completion: Long,
    val req: Int = 0,
    val fail: Int = 0,
    val retry: Int = 0,
    val msSum: Long = 0,
    val firstSum: Long = 0
)

/** Day x model row already priced, used for the per-range model table */
data class DayModelUse(
    val day: String,
    val model: String,
    val prompt: Long,
    val cached: Long,
    val completion: Long,
    val cost: Double = 0.0,
    val saved: Double = 0.0,
    val req: Int = 0,
    val fail: Int = 0,
    val retry: Int = 0,
    val msSum: Long = 0,
    val firstSum: Long = 0
) {
    val total: Long get() = prompt + completion
    val okCount: Int get() = (req - fail).coerceAtLeast(0)
}

/** Raw group-by row: key is the group dimension (provider / src / session id), model keeps the price */
data class RawGroup(
    val key: String,
    val model: String,
    val req: Int,
    val prompt: Long,
    val cached: Long,
    val completion: Long,
    val fail: Int = 0,
    val retry: Int = 0,
    val msSum: Long = 0,
    val firstSum: Long = 0
)

/** Raw hour-of-day row as returned by SQL */
data class RawHour(val hour: Int, val req: Int, val tokens: Long)

/** One hour-of-day bucket across all history */
data class HourUse(val hour: Int, val req: Int, val tokens: Long)

/** Usage attributed to one feature tag (chat / sub / title / sum / media) */
data class SrcUse(
    val src: String,
    val req: Int,
    val prompt: Long,
    val cached: Long,
    val completion: Long,
    val cost: Double = 0.0,
    val saved: Double = 0.0
) {
    val total: Long get() = prompt + completion
    val hitRate: Float get() = if (prompt > 0) cached.toFloat() / prompt else 0f
}

/** Usage attributed to one provider */
data class ProviderUse(
    val provider: String,
    val req: Int,
    val prompt: Long,
    val cached: Long,
    val completion: Long,
    val cost: Double = 0.0,
    val saved: Double = 0.0
) {
    val total: Long get() = prompt + completion
    val hitRate: Float get() = if (prompt > 0) cached.toFloat() / prompt else 0f
}

/** Usage of one conversation */
data class SessionUse(
    val sid: String,
    val title: String,
    val req: Int,
    val prompt: Long,
    val cached: Long,
    val completion: Long,
    val cost: Double = 0.0,
    val fail: Int = 0,
    val retry: Int = 0,
    val msSum: Long = 0
) {
    val total: Long get() = prompt + completion
}

/** Failed-request count of one error code */
data class ErrorUse(val code: Int, val count: Int)

/** Snapshot of everything the statistics screen needs; loaded once on IO and rendered from memory */
data class StatSnap(
    val totalPrompt: Long = 0,
    val totalCompletion: Long = 0,
    val totalCached: Long = 0,
    val totalCost: Double = 0.0,
    val totalSaved: Double = 0.0,
    val price: Price = Price(),
    val models: List<ModelUse> = emptyList(),
    val days: List<DayUse> = emptyList(),
    val months: List<MonthUse> = emptyList(),
    val monthDay: List<DayUse> = emptyList(),
    val monthLen: Int = 31,
    val msgCount: Int = 0,
    val priceOn: Boolean = false,
    val totalReq: Int = 0,
    val totalFail: Int = 0,
    val totalRetry: Int = 0,
    val msCount: Int = 0,
    val msSum: Long = 0,
    val firstSum: Long = 0,
    val p95: Long = 0,
    val dm: List<DayModelUse> = emptyList(),
    val hours: List<HourUse> = emptyList(),
    val providers: List<ProviderUse> = emptyList(),
    val srcs: List<SrcUse> = emptyList(),
    val sessions: List<SessionUse> = emptyList(),
    val errCodes: List<ErrorUse> = emptyList()
) {
    val total: Long get() = totalPrompt + totalCompletion

    /** Days with real usage in the last 180 days */
    val activeDays: Int get() = days.count { it.total > 0 }

    /** Cost of one range of days */
    fun costOf(items: List<DayUse>): Double = items.sumOf { it.cost }

    /** Money saved by cache hits inside one range */
    fun savedOf(items: List<DayUse>): Double = items.sumOf { it.saved }

    /** Average request latency over recorded successful requests (0 when the ledger predates v2) */
    val avgMs: Long get() = if (msCount > 0) msSum / msCount else 0

    /** Average time to first token over recorded successful requests */
    val avgFirst: Long get() = if (msCount > 0) firstSum / msCount else 0

    /**
     * Generation speed in tokens per second: completion tokens divided by the decode window
     * (total latency minus wait for the first token). Zero when nothing was measured.
     */
    val tokPerSec: Double
        get() {
            val decode = msSum - firstSum
            if (decode <= 0 || totalCompletion <= 0) return 0.0
            return totalCompletion.toDouble() / (decode / 1000.0)
        }

    /** Error rate over all attempts (0..1) */
    val errRate: Float get() = if (totalReq > 0) totalFail.toFloat() / totalReq else 0f

    /** Retry rate: share of attempts that were retries (0..1) */
    val retryRate: Float get() = if (totalReq > 0) totalRetry.toFloat() / totalReq else 0f
}

object Stat {
    /** Fold milliseconds into yyyy-MM-dd in the local timezone */
    private fun dayKey(ms: Long): String {
        val c = Calendar.getInstance()
        c.timeInMillis = ms
        val m = c.get(Calendar.MONTH) + 1
        val d = c.get(Calendar.DAY_OF_MONTH)
        return "${c.get(Calendar.YEAR)}-${if (m < 10) "0$m" else m}-${if (d < 10) "0$d" else d}"
    } //yyyy-MM-dd

    /** Fold milliseconds into yyyy-MM in the local timezone */
    private fun monKey(ms: Long): String {
        val c = Calendar.getInstance()
        c.timeInMillis = ms
        val m = c.get(Calendar.MONTH) + 1
        return "${c.get(Calendar.YEAR)}-${if (m < 10) "0$m" else m}"
    } //yyyy-MM

    /** Days in the current month, asked from the calendar so leap years are handled */
    fun monthLen(): Int = Calendar.getInstance().getActualMaximum(Calendar.DAY_OF_MONTH)

    /** Day of month for now, used by the current-month forecast */
    fun todayOfMonth(): Int = Calendar.getInstance().get(Calendar.DAY_OF_MONTH)

    /** Aggregate the whole ledger; SQL folds the dates, this only prices each model */
    fun load(): StatSnap {
        val price = Price.now()
        val t = Repo.usageTotals()
        // attempts / fails / retries / latency sample count / total ms / total first-token ms
        val h = Repo.usageHealth()
        val p95 = Repo.usageP95()
        val daily = Repo.usageDaily().associateBy { it.day }
        val dm = Repo.usageDayModel()
        val dayCost = HashMap<String, Double>()
        val daySaved = HashMap<String, Double>()
        val per = LinkedHashMap<String, DoubleArray>()
        val dayModels = ArrayList<DayModelUse>(dm.size)
        dm.forEach { r ->
            val name = r.model.ifBlank { "未知模型" }
            val p = Prices.of(r.model)
            val c = p.cost(r.prompt, r.cached, r.completion)
            val s = p.saved(r.cached)
            if (c > 0.0) dayCost[r.day] = (dayCost[r.day] ?: 0.0) + c
            if (s > 0.0) daySaved[r.day] = (daySaved[r.day] ?: 0.0) + s
            dayModels.add(
                DayModelUse(
                    r.day, name, r.prompt, r.cached, r.completion, c, s,
                    r.req, r.fail, r.retry, r.msSum, r.firstSum
                )
            )
            val a = per.getOrPut(name) { DoubleArray(10) }
            a[0] += r.prompt.toDouble()
            a[1] += r.cached.toDouble()
            a[2] += r.completion.toDouble()
            a[3] += c
            a[4] += s
            a[5] += r.req.toDouble()
            a[6] += r.fail.toDouble()
            a[7] += r.retry.toDouble()
            a[8] += r.msSum.toDouble()
            a[9] += r.firstSum.toDouble()
        }
        val models = per.map { (k, a) ->
            ModelUse(
                k, a[0].toLong(), a[1].toLong(), a[2].toLong(), a[3], a[4],
                a[5].toInt(), a[6].toInt(), a[7].toInt(), a[8].toLong(), a[9].toLong()
            )
        }.filter { it.total > 0 }.sortedByDescending { it.total }
        val totalCost = models.sumOf { it.cost }
        val totalSaved = models.sumOf { it.saved }

        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)

        // Pad the last 180 days with zeros so the bar chart never has holes
        val days = ArrayList<DayUse>(180)
        for (i in 179 downTo 0) {
            val c = cal.clone() as Calendar
            c.add(Calendar.DAY_OF_MONTH, -i)
            val k = dayKey(c.timeInMillis)
            days += toDayUse(k, daily[k], dayCost, daySaved)
        }

        // Last six months: active days and tokens
        val months = ArrayList<MonthUse>(6)
        for (i in 5 downTo 0) {
            val c = cal.clone() as Calendar
            c.set(Calendar.DAY_OF_MONTH, 1)
            c.add(Calendar.MONTH, -i)
            val k = monKey(c.timeInMillis)
            var active = 0
            var tk = 0L
            daily.forEach { (dk, v) ->
                if (dk.startsWith(k)) {
                    if (v.total > 0) active++
                    tk += v.total
                }
            }
            months += MonthUse(k, active, tk)
        }

        // Current month laid out day by day for the grid
        val len = monthLen()
        val ck = monKey(System.currentTimeMillis())
        val monthDay = ArrayList<DayUse>(len)
        for (d in 1..len) {
            val k = "$ck-${if (d < 10) "0$d" else d}"
            monthDay += toDayUse(k, daily[k], dayCost, daySaved)
        }

        val providers = foldProviders(Repo.usageByProvider())
        val srcs = foldSrcs(Repo.usageBySrc())
        val sessions = foldSessions(Repo.usageBySession())
        val hours = foldHours(Repo.usageHours())
        val errCodes = Repo.usageErrors().map { ErrorUse(it.first, it.second) }

        // cached is clamped to prompt by the SQL MIN(cached,prompt)
        return StatSnap(
            totalPrompt = t[1],
            totalCompletion = t[3],
            totalCached = t[2],
            totalCost = totalCost,
            totalSaved = totalSaved,
            price = price,
            models = models,
            priceOn = totalCost > 0.0,
            days = days,
            months = months,
            monthDay = monthDay,
            monthLen = len,
            msgCount = t[0].toInt(),
            totalReq = h[0].toInt(),
            totalFail = h[1].toInt(),
            totalRetry = h[2].toInt(),
            msCount = h[3].toInt(),
            msSum = h[4],
            firstSum = h[5],
            p95 = p95,
            dm = dayModels,
            hours = hours,
            providers = providers,
            srcs = srcs,
            sessions = sessions,
            errCodes = errCodes
        )
    } //统计聚合

    /** Build one day snapshot with the costs already priced per model */
    private fun toDayUse(
        day: String,
        raw: RawDay?,
        dayCost: Map<String, Double>,
        daySaved: Map<String, Double>
    ): DayUse =
        if (raw == null) DayUse(day, 0, 0)
        else DayUse(
            day, raw.prompt, raw.completion, raw.cached,
            dayCost[day] ?: 0.0, daySaved[day] ?: 0.0,
            raw.req, raw.fail, raw.retry, raw.msSum, raw.firstSum
        ) //单日快照，费用按模型分别算好后累加

    // Fold provider x model rows into per-provider totals, pricing each model with its own rates
    private fun foldProviders(rows: List<RawGroup>): List<ProviderUse> {
        val acc = LinkedHashMap<String, DoubleArray>()
        rows.forEach { g ->
            val p = Prices.of(g.model)
            val a = acc.getOrPut(g.key.ifBlank { "未知服务商" }) { DoubleArray(6) }
            a[0] += g.req.toDouble()
            a[1] += g.prompt.toDouble()
            a[2] += g.cached.toDouble()
            a[3] += g.completion.toDouble()
            a[4] += p.cost(g.prompt, g.cached, g.completion)
            a[5] += p.saved(g.cached)
        }
        return acc.map { (k, a) ->
            ProviderUse(k, a[0].toInt(), a[1].toLong(), a[2].toLong(), a[3].toLong(), a[4], a[5])
        }.filter { it.total > 0 }.sortedByDescending { it.total }
    } //按服务商

    // Fold source x model rows into per-feature totals
    private fun foldSrcs(rows: List<RawGroup>): List<SrcUse> {
        val acc = LinkedHashMap<String, DoubleArray>()
        rows.forEach { g ->
            val p = Prices.of(g.model)
            val a = acc.getOrPut(g.key) { DoubleArray(6) }
            a[0] += g.req.toDouble()
            a[1] += g.prompt.toDouble()
            a[2] += g.cached.toDouble()
            a[3] += g.completion.toDouble()
            a[4] += p.cost(g.prompt, g.cached, g.completion)
            a[5] += p.saved(g.cached)
        }
        return acc.map { (k, a) ->
            SrcUse(k, a[0].toInt(), a[1].toLong(), a[2].toLong(), a[3].toLong(), a[4], a[5])
        }.filter { it.total > 0 || it.req > 0 }.sortedByDescending { it.total }
    } //按功能

    // Fold session x model rows; titles come from the conversation table and may be missing
    private fun foldSessions(rows: List<RawGroup>): List<SessionUse> {
        val acc = LinkedHashMap<String, DoubleArray>()
        rows.forEach { g ->
            if (g.key.isBlank()) return@forEach
            val p = Prices.of(g.model)
            val a = acc.getOrPut(g.key) { DoubleArray(8) }
            a[0] += g.req.toDouble()
            a[1] += g.prompt.toDouble()
            a[2] += g.cached.toDouble()
            a[3] += g.completion.toDouble()
            a[4] += p.cost(g.prompt, g.cached, g.completion)
            a[5] += g.fail.toDouble()
            a[6] += g.retry.toDouble()
            a[7] += g.msSum.toDouble()
        }
        val titles = runCatching { Repo.sessions().associate { it.id to it.title } }.getOrDefault(emptyMap())
        return acc.map { (sid, a) ->
            SessionUse(
                sid, titles[sid].orEmpty(), a[0].toInt(), a[1].toLong(), a[2].toLong(),
                a[3].toLong(), a[4], a[5].toInt(), a[6].toInt(), a[7].toLong()
            )
        }.filter { it.total > 0 }.sortedByDescending { it.total }.take(40)
    } //按会话

    // Fill all 24 hours so the hour chart has a stable baseline
    private fun foldHours(rows: List<RawHour>): List<HourUse> {
        val map = rows.associateBy { it.hour }
        return (0 until 24).map { h ->
            val v = map[h]
            HourUse(h, v?.req ?: 0, v?.tokens ?: 0L)
        }
    } //按小时

    /**
     * Aggregate day-model rows into per-model totals for one range of days.
     * The range only filters the already-fetched rows, so switching range never re-queries the db.
     */
    fun rangeModels(dm: List<DayModelUse>, days: List<DayUse>): List<ModelUse> {
        if (days.isEmpty()) return emptyList()
        val keep = days.mapTo(HashSet()) { it.day }
        val acc = LinkedHashMap<String, DoubleArray>()
        dm.forEach { r ->
            if (r.day !in keep) return@forEach
            val a = acc.getOrPut(r.model) { DoubleArray(10) }
            a[0] += r.prompt.toDouble()
            a[1] += r.cached.toDouble()
            a[2] += r.completion.toDouble()
            a[3] += r.cost
            a[4] += r.saved
            a[5] += r.req.toDouble()
            a[6] += r.fail.toDouble()
            a[7] += r.retry.toDouble()
            a[8] += r.msSum.toDouble()
            a[9] += r.firstSum.toDouble()
        }
        return acc.map { (k, a) ->
            ModelUse(
                k, a[0].toLong(), a[1].toLong(), a[2].toLong(), a[3], a[4],
                a[5].toInt(), a[6].toInt(), a[7].toInt(), a[8].toLong(), a[9].toLong()
            )
        }.filter { it.total > 0 }.sortedByDescending { it.total }
    } //区间模型聚合

    /**
     * The equally long window that immediately precedes the shown one inside the 180-day list.
     * Returns an empty list when the ledger does not reach back that far, so the UI can say
     * there is nothing to compare instead of comparing against a partial window.
     */
    fun prevDays(days: List<DayUse>, shown: List<DayUse>): List<DayUse> {
        if (shown.isEmpty()) return emptyList()
        val idx = days.indexOfFirst { it.day == shown.first().day }
        if (idx < shown.size) return emptyList()
        return days.subList(idx - shown.size, idx)
    } //上一等长区间

    /** Export one range plus its per-model rows as JSON for further processing */
    fun exportJson(
        snap: StatSnap,
        shown: List<DayUse>,
        models: List<ModelUse>,
        now: Long = System.currentTimeMillis()
    ): String {
        val root = JSONObject()
        root.put("generatedAt", now)
        root.put("from", shown.firstOrNull()?.day.orEmpty())
        root.put("to", shown.lastOrNull()?.day.orEmpty())
        root.put("days", shown.size)
        val promptSum = shown.sumOf { it.prompt }
        val cachedSum = shown.sumOf { it.cached }
        val totals = JSONObject()
        totals.put("prompt", promptSum)
        totals.put("cached", cachedSum)
        totals.put("completion", shown.sumOf { it.completion })
        totals.put("cost", snap.costOf(shown))
        totals.put("saved", snap.savedOf(shown))
        totals.put("requests", shown.sumOf { it.req })
        totals.put("fails", shown.sumOf { it.fail })
        totals.put("retries", shown.sumOf { it.retry })
        totals.put("cacheHit", if (promptSum > 0) cachedSum.toDouble() / promptSum else 0.0)
        root.put("totals", totals)
        val dayArr = JSONArray()
        shown.forEach { d ->
            dayArr.put(
                JSONObject()
                    .put("day", d.day)
                    .put("prompt", d.prompt)
                    .put("cached", d.cached)
                    .put("completion", d.completion)
                    .put("cost", d.cost)
                    .put("saved", d.saved)
                    .put("requests", d.req)
                    .put("fails", d.fail)
                    .put("retries", d.retry)
                    .put("avgMs", if (d.okCount > 0) d.msSum / d.okCount else 0)
            )
        }
        root.put("daily", dayArr)
        val modelArr = JSONArray()
        models.forEach { m ->
            modelArr.put(
                JSONObject()
                    .put("model", m.name)
                    .put("prompt", m.prompt)
                    .put("cached", m.cached)
                    .put("completion", m.completion)
                    .put("cost", m.cost)
                    .put("saved", m.saved)
                    .put("requests", m.req)
                    .put("fails", m.fail)
                    .put("retries", m.retry)
                    .put("avgMs", m.avgMs)
                    .put("cacheHit", m.hitRate.toDouble())
            )
        }
        root.put("models", modelArr)
        return root.toString(2)
    } //导出摘要
}