/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:09
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.core.pet.say

import android.content.Context
import b.ai.R
import b.ai.core.cfg.app.Cfg
import b.ai.core.pet.balance.PetBalance
import b.ai.core.pet.cost.BalSpend
import b.ai.core.pet.cost.PetCost
import b.ai.core.pet.cost.petLowBalance
import b.ai.core.pet.cost.petOverBudget
import b.ai.core.pet.peak.PeakHours
import b.ai.core.pet.say.pool.PetLines

object PetSay {

    fun next(c: Context): String {
        val off = PeakHours.offPeak()
        val timed = c.getString(if (off) R.string.pet_say_offpeak else R.string.pet_say_peak)
        if ((Math.random() * 100).toInt() < Cfg.petTimedPct) return timed

        val one = PetLines.pick()
        return one.ifBlank { timed }
    }

    fun balance(c: Context, cb: (String) -> Unit) {

        val (base, key) = PetBalance.creds()
        if (key.isBlank()) {
            cb(c.getString(R.string.pet_no_key))
            return
        }
        cb(c.getString(R.string.pet_bal_wait))

        val vendor = PetBalance.vendor(base)
        if (vendor != null && vendor.kind == "quota") {
            PetBalance.fetchQuotaAsync(base, key) { qr ->
                if (!qr.ok || qr.text.isBlank()) cb(c.getString(R.string.pet_quota_fail))
                else cb(c.getString(R.string.pet_quota_say, qr.text))
            }
            return
        }
        PetBalance.fetchNumAsync(base, key) { bal ->
            val num = bal.num
            if (num == null) {
                cb(if (bal.text.isBlank()) c.getString(R.string.pet_bal_fail) else bal.text)
                return@fetchNumAsync
            }
            val step = PetCost.foldBalance(num)
            var text = c.getString(R.string.pet_bal_say, bal.text)

            if (bal.cny && petLowBalance(num, Cfg.petAlert.toDouble())) {
                text +=
                    "\n" +
                        c.getString(
                            R.string.pet_alert_low,
                            PetCost.fmtMoney(Cfg.petAlert.toDouble()),
                        )
            }
            if (step.kind == BalSpend && step.delta > 0.0) {
                text += "\n" + c.getString(R.string.pet_bal_spend, PetCost.fmtMoney(step.delta))
            }
            val today = PetCost.today()
            if (petOverBudget(today, Cfg.petBudget.toDouble())) {
                text +=
                    "\n" +
                        c.getString(
                            R.string.pet_alert_budget,
                            PetCost.fmtMoney(today.spent),
                            PetCost.fmtMoney(Cfg.petBudget.toDouble()),
                        )
            }
            cb(text)
        }
    }
}
