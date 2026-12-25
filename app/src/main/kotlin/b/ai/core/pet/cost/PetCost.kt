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

import android.content.Context
import b.ai.R
import b.ai.core.cfg.app.Cfg
import b.ai.core.cfg.io.Paths
import java.io.File
import java.util.Locale
import org.json.JSONArray
import org.json.JSONObject

object PetCost {

    private val lock = Any()

    fun file(): File = File(Paths.dir("pet"), "book.json")

    fun load(): PetBook = runCatching {
        val f = file()
        if (!f.isFile) return@runCatching PetBook()
        val o = JSONObject(f.readText())
        val arr = o.optJSONArray("days") ?: JSONArray()
        val days = ArrayList<PetDay>(arr.length())
        for (i in 0 until arr.length()) {
            val d = arr.optJSONObject(i) ?: continue
            val day = d.optString("day")
            if (day.isBlank()) continue
            days.add(
                PetDay(
                    day = day,
                    spent = d.optDouble("spent", 0.0),
                    tokens = d.optLong("tokens", 0L),
                    income = d.optDouble("income", 0.0),
                ),
            )
        }
        val bal = if (o.has("lastBal")) o.optDouble("lastBal", Double.NaN) else Double.NaN
        PetBook(days, bal)
    }
        .getOrDefault(PetBook())

    fun book(): PetBook = synchronized(lock) { load() }

    fun today(now: Long = System.currentTimeMillis()): PetDay = petToday(book(), petDayOf(now))

    fun addTurn(cost: Double, tokens: Long, now: Long = System.currentTimeMillis()): PetDay =
        synchronized(lock) {
            val day = petDayOf(now)
            val next = petAddTurn(load(), day, cost, tokens)
            save(next)
            petToday(next, day)
        }

    fun foldBalance(balance: Double, now: Long = System.currentTimeMillis()): BalFold =
        synchronized(lock) {
            val step = petFoldBalance(load(), petDayOf(now), balance)
            save(step.book)
            step
        }

    fun fmtMoney(v: Double): String =
        "¥" + String.format(Locale.ROOT, if (v >= 0.01) "%.2f" else "%.4f", v)

    fun fmtTokens(n: Long): String =
        if (n >= 1000L) String.format(Locale.ROOT, "%.1fk", n / 1000.0) else n.toString()

    fun turnText(c: Context, cost: Double, tokens: Long, today: PetDay, money: Boolean): String {
        val per = if (money) fmtMoney(cost) else fmtTokens(tokens)
        val sum = if (money) fmtMoney(today.spent) else fmtTokens(today.tokens)
        var s = c.getString(R.string.pet_turn_line, per, sum)
        if (petOverBudget(today, Cfg.petBudget.toDouble())) {
            s +=
                "\n" +
                    c.getString(
                        R.string.pet_alert_budget,
                        fmtMoney(today.spent),
                        fmtMoney(Cfg.petBudget.toDouble()),
                    )
        }
        return s
    }

    private fun save(b: PetBook) {
        runCatching {
            val arr = JSONArray()
            for (d in b.days) {
                arr.put(
                    JSONObject()
                        .put("day", d.day)
                        .put("spent", d.spent)
                        .put("tokens", d.tokens)
                        .put("income", d.income),
                )
            }
            val o = JSONObject().put("days", arr)
            if (!b.lastBal.isNaN()) o.put("lastBal", b.lastBal)
            file().writeText(o.toString())
        }
    }
}
