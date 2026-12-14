/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-14 09:05:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * System calendar events.
 *
 * Two routes exist and they are not equivalent.
 *
 * The preferred one is Intent.ACTION_INSERT pointed at Events.CONTENT_URI. The
 * calendar app owns the write, so this app needs no WRITE_CALENDAR at all, and the
 * user can still correct the event before saving. Everything the model wants to
 * prefill travels as extras: title, description, location, begin, end, all day,
 * RRULE, timezone, access level.
 *
 * The fallback is a direct ContentResolver insert, which does need WRITE_CALENDAR
 * and a valid CALENDAR_ID. It is only reached when no app resolves the insert
 * intent, which happens on ROMs that stripped the calendar app. Three fields are
 * mandatory there: CALENDAR_ID, DTSTART, EVENT_TIMEZONE. A repeated event also
 * needs DURATION instead of DTEND, and an all day event needs DTSTART and DTEND to
 * be whole multiples of 86400000 with ALL_DAY=1.
 *
 * Both routes throw ActivityNotFoundException when the calendar app is missing or
 * disabled, so both are wrapped.
 */
package b.ai.device.sys.hw.calendar

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.CalendarContract
import android.provider.CalendarContract.Events
import b.ai.App
import b.ai.device.sys.hw.HwOut
import b.ai.device.sys.hw.Log
import b.ai.device.sys.hw.Vendor
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/** What one calendar insert needs. Times are epoch milliseconds in UTC. */
data class Event(
    val title: String,
    val description: String = "",
    val location: String = "",
    val begin: Long,
    val end: Long,
    val allDay: Boolean = false,
    val rrule: String = "",
    val remindMinutes: Int = -1,
    val timezone: String = TimeZone.getDefault().id
) //event payload

/** One calendar implementation; vendor files override only the fallback list. */
interface CalendarImpl {
    /** Insert one event, preferring the calendar app over a direct write. */
    fun insert(e: Event): HwOut

    /** Open the calendar app on a given day, or on today when day is empty. */
    fun open(day: String): HwOut
} //calendar contract

/** Base calendar control: intent first, ContentResolver only as a fallback. */
open class BaseCalendar : CalendarImpl {
    protected val ctx: Context get() = App.self

    /** Calendar packages worth trying when the insert intent resolves to nothing. */
    protected open fun fallbackPackages(): List<String> = emptyList()

    /** Extra hint line shown when both routes failed. */
    protected open fun hint(): String =
        "系统日历可能被卸载或禁用：先在应用商店装回日历，或用 root / Shizuku 授予 WRITE_CALENDAR 后直写"

    override fun insert(e: Event): HwOut {
        if (e.title.isBlank()) {
            return Log.fail("写入日程", "参数校验", "title 为空", "至少给出日程标题，例如「开会」")
        }
        if (e.end < e.begin) {
            return Log.fail("写入日程", "参数校验", "end < begin", "结束时间必须晚于开始时间")
        }
        val i = intentOf(e)
        val pm = ctx.packageManager
        val resolvable = runCatching { i.resolveActivity(pm) != null }.getOrDefault(false)
        if (resolvable) {
            val r = runCatching { ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            if (r.isSuccess) {
                return Log.done("日程已交给系统日历确认", describe(e))
            }
            return Log.fail(
                "打开日历插入界面",
                "startActivity(ACTION_INSERT)",
                describe(r.exceptionOrNull()),
                hint()
            )
        }
        //No declared handler: try each known package explicitly before direct write
        for (pkg in fallbackPackages()) {
            val ok = runCatching {
                ctx.startActivity(Intent(i).setPackage(pkg).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }.isSuccess
            if (ok) return Log.done("日程已交给 $pkg 确认", describe(e))
        }
        //Last resort: write through the provider, which needs WRITE_CALENDAR
        return direct(e)
    } //insert event

    /** Build the insert intent with every prefill the contract defines. */
    protected fun intentOf(e: Event): Intent {
        val i = Intent(Intent.ACTION_INSERT).setData(Events.CONTENT_URI)
            .putExtra(Events.TITLE, e.title)
            .putExtra(Events.EVENT_TIMEZONE, e.timezone)
            .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, e.begin)
            .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, e.end)
        if (e.description.isNotBlank()) i.putExtra(Events.DESCRIPTION, e.description)
        if (e.location.isNotBlank()) i.putExtra(Events.EVENT_LOCATION, e.location)
        if (e.allDay) i.putExtra(CalendarContract.EXTRA_EVENT_ALL_DAY, true)
        if (e.rrule.isNotBlank()) i.putExtra(Events.RRULE, e.rrule)
        //No public extra sets a reminder on the insert intent; the summary line still
        //mentions the wish so the user can add it inside the calendar app
        if (e.remindMinutes >= 0) i.putExtra(CalendarContract.Reminders.MINUTES, e.remindMinutes)
        return i
    } //insert intent

    /**
     * Direct provider write.
     *
     * A calendar id must be resolved first: the provider rejects an insert with no
     * CALENDAR_ID, and using 1 blindly targets an account the user may not own.
     * Writable calendars are those the provider reports as visible and not readonly.
     */
    protected fun direct(e: Event): HwOut {
        val id = writableCalendarId()
            ?: return Log.fail(
                "写入日程",
                "resolveActivity 为空，且找不到可写日历",
                "系统里没有应用声明 ACTION_INSERT，也没有 WRITE_CALENDAR 可用的日历账户",
                hint()
            )
        val cv = ContentValues().apply {
            put(Events.CALENDAR_ID, id)
            put(Events.TITLE, e.title)
            put(Events.DTSTART, e.begin)
            put(Events.EVENT_TIMEZONE, e.timezone)
            put(Events.ALL_DAY, if (e.allDay) 1 else 0)
            if (e.description.isNotBlank()) put(Events.DESCRIPTION, e.description)
            if (e.location.isNotBlank()) put(Events.EVENT_LOCATION, e.location)
            //A repeated event is defined by its duration, not by an explicit end
            if (e.rrule.isNotBlank()) {
                put(Events.RRULE, e.rrule)
                put(Events.DURATION, "P" + ((e.end - e.begin) / 60_000L).coerceAtLeast(1L) + "M")
            } else {
                put(Events.DTEND, e.end)
            }
            if (e.remindMinutes >= 0) put(Events.HAS_ALARM, 1)
        }
        val r = runCatching { ctx.contentResolver.insert(Events.CONTENT_URI, cv) }
        val uri = r.getOrNull()
        if (uri != null) {
            val row = ContentUris.parseId(uri)
            return Log.done("日程已直接写入系统日历", describe(e) + "，eventId=$row")
        }
        val ex = r.exceptionOrNull()
        val denied = ex is SecurityException
        return Log.fail(
            "直接写入系统日历",
            "ContentResolver.insert(calendarId=$id)",
            if (denied) "SecurityException：没有 WRITE_CALENDAR 或该日历只读" else describe(ex),
            hint()
        )
    } //direct insert

    /** First writable calendar id, preferring the primary account. */
    protected fun writableCalendarId(): Long? {
        val uri = CalendarContract.Calendars.CONTENT_URI
        val cols = arrayOf(
            CalendarContract.Calendars._ID,
            CalendarContract.Calendars.IS_PRIMARY
        )
        val sel = CalendarContract.Calendars.VISIBLE + "=1 AND " +
            CalendarContract.Calendars.SYNC_EVENTS + "=1"
        return runCatching {
            ctx.contentResolver.query(uri, cols, sel, null, null)?.use { c ->
                var best: Long? = null
                while (c.moveToNext()) {
                    val id = c.getLong(0)
                    val primary = c.getInt(1) == 1
                    if (primary) return@use id
                    if (best == null) best = id
                }
                best
            }
        }.getOrNull()
    } //writable calendar

    override fun open(day: String): HwOut {
        val t = if (day.isBlank()) System.currentTimeMillis() else parse(day) ?: return Log.fail(
            "打开日历",
            "参数校验",
            "day=$day 无法解析",
            "日期写成 yyyy-MM-dd 或 yyyy-MM-dd HH:mm"
        )
        //Two documented spellings exist: the content uri with a time suffix and the
        //generic view uri. Some ROMs answer only one of them, so both are tried.
        val candidates = listOf(
            Intent(Intent.ACTION_VIEW, Uri.parse("content://com.android.calendar/time/$t")),
            Intent(Intent.ACTION_VIEW, CalendarContract.CONTENT_URI.buildUpon()
                .appendPath("time").appendPath(t.toString()).build())
        )
        val trail = StringBuilder()
        for (i in candidates) {
            val r = runCatching { ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            trail.append(if (trail.isEmpty()) "" else " -> ").append(i.data?.toString()?.take(48))
            if (r.isSuccess) {
                trail.append(" 成功")
                return Log.done("已打开日历", fmt(t) + "（$trail）")
            }
            trail.append(" 失败")
        }
        return Log.fail("打开日历", trail.toString(), "没有应用能处理日历查看动作", hint())
    } //open calendar

    /** One line summary of what was inserted, reused across routes. */
    protected fun describe(e: Event): String {
        val rep = if (e.rrule.isBlank()) "" else "，重复规则 " + e.rrule
        val all = if (e.allDay) "，全天" else ""
        return fmt(e.begin) + " 至 " + fmt(e.end) + all + rep
    } //event summary

    /** Parse "yyyy-MM-dd[ HH:mm]" in the local zone; null when the text is not a date. */
    protected fun parse(text: String): Long? {
        val t = text.trim()
        val pat = if (t.length <= 10) "yyyy-MM-dd" else "yyyy-MM-dd HH:mm"
        return runCatching {
            SimpleDateFormat(pat, Locale.US).apply { timeZone = TimeZone.getDefault() }.parse(t)?.time
        }.getOrNull()
    } //parse date

    protected fun fmt(ms: Long): String = runCatching {
        SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).apply { timeZone = TimeZone.getDefault() }
            .format(java.util.Date(ms))
    }.getOrDefault(ms.toString())

    /** Midnight of the given day, used to normalize an all day event. */
    protected fun midnight(ms: Long): Long = Calendar.getInstance().apply {
        timeInMillis = ms
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    protected fun describe(e: Throwable?): String = when (e) {
        null -> "原因未知"
        is android.content.ActivityNotFoundException -> "ActivityNotFoundException：没有应用能处理这个 Intent"
        is SecurityException -> "SecurityException：" + (e.message ?: "权限不足")
        else -> e.javaClass.simpleName + "：" + (e.message ?: "")
    } //error text
} //base calendar

/** Facade: pick the vendor implementation for the current ROM. */
object SysCalendar {
    val impl: CalendarImpl by lazy {
        when {
            Vendor.isMi -> b.ai.device.sys.hw.calendar.mi.MiCalendar()
            else -> BaseCalendar()
        }
    } //vendor impl

    fun insert(e: Event): HwOut = impl.insert(e)

    fun open(day: String): HwOut = impl.open(day)

    val name: String get() = impl.javaClass.simpleName
} //calendar facade