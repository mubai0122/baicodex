/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-22
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.core.pet.cost

import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

data class PetDay(
    val day: String,
    val spent: Double = 0.0,
    val tokens: Long = 0L,
    val income: Double = 0.0,
)

data class PetBook(
    val days: List<PetDay> = emptyList(),
    val lastBal: Double = Double.NaN,
)

data class BalFold(val book: PetBook, val kind: String, val delta: Double)

const val BalNone = "none"
const val BalSpend = "spend"
const val BalIncome = "income"

const val PetBookDays = 31

private const val BalEpsilon = 0.005

private val LedgerZone: TimeZone
    get() = TimeZone.getTimeZone("GMT+8")

fun petDayOf(ms: Long, zone: TimeZone = LedgerZone): String {
    val c = Calendar.getInstance(zone)
    c.timeInMillis = ms
    return String.format(
        Locale.ROOT,
        "%04d-%02d-%02d",
        c.get(Calendar.YEAR),
        c.get(Calendar.MONTH) + 1,
        c.get(Calendar.DAY_OF_MONTH),
    )
}

fun petToday(book: PetBook, day: String): PetDay =
    book.days.firstOrNull { it.day == day } ?: PetDay(day)

fun petAddTurn(book: PetBook, day: String, cost: Double, tokens: Long): PetBook {
    val cur = petToday(book, day)
    val next =
        cur.copy(
            spent = cur.spent + cost.coerceAtLeast(0.0),
            tokens = cur.tokens + tokens.coerceAtLeast(0L),
        )
    return replaceDay(book, next)
}

fun petFoldBalance(book: PetBook, day: String, balance: Double): BalFold {
    val last = book.lastBal
    if (last.isNaN()) return BalFold(book.copy(lastBal = balance), BalNone, 0.0)
    val d = balance - last
    if (kotlin.math.abs(d) <= BalEpsilon) return BalFold(book.copy(lastBal = balance), BalNone, 0.0)
    if (d < 0) return BalFold(book.copy(lastBal = balance), BalSpend, -d)
    val cur = petToday(book, day)
    return BalFold(
        replaceDay(book, cur.copy(income = cur.income + d)).copy(lastBal = balance),
        BalIncome,
        d,
    )
}

fun petBudgetLeft(today: PetDay, budget: Double): Double =
    if (budget <= 0.0) Double.NaN else budget - today.spent

fun petOverBudget(today: PetDay, budget: Double): Boolean = budget > 0.0 && today.spent > budget

fun petLowBalance(balance: Double?, threshold: Double): Boolean =
    balance != null && !balance.isNaN() && threshold > 0.0 && balance < threshold

private fun replaceDay(book: PetBook, row: PetDay): PetBook {
    val merged = book.days.filter { it.day != row.day } + row
    val cut = merged.sortedBy { it.day }.takeLast(PetBookDays)
    return book.copy(days = cut)
}
