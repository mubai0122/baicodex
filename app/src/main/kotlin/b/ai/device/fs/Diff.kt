/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:10
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.device.fs

object Diff {
        const val MARK = "[[diff]]"
    const val MARK_END = "[[/diff]]"

    private const val MAX_OUT = 400  
    private const val MAX_WORK = 800 
    private const val CTX = 2        

    fun unified(oldText: String, newText: String): String {
        if (oldText == newText) return ""
        val a = oldText.split('\n')
        val b = newText.split('\n')

        var pre = 0
        while (pre < a.size && pre < b.size && a[pre] == b[pre]) pre++
        var suf = 0
        while (suf < a.size - pre && suf < b.size - pre &&
            a[a.size - 1 - suf] == b[b.size - 1 - suf]
        ) suf++

        val aMid = a.subList(pre, a.size - suf)
        val bMid = b.subList(pre, b.size - suf)
        val rows = ArrayList<String>()
        rows += "@@ -${pre + 1},${aMid.size} +${pre + 1},${bMid.size} @@"

        if (aMid.size + bMid.size > MAX_WORK) {
            aMid.forEach { rows += "-$it" }
            bMid.forEach { rows += "+$it" }
        } else {
            rows += compact(lcs(aMid, bMid))
        }

        if (rows.size > MAX_OUT) {
            return rows.subList(0, MAX_OUT).joinToString("\n") + "\n…（修改行太多，已截断）"
        }
        return rows.joinToString("\n")
    }

        private fun lcs(a: List<String>, b: List<String>): List<Pair<Char, String>> {
        val n = a.size
        val m = b.size
        val dp = Array(n + 1) { IntArray(m + 1) }
        for (i in n - 1 downTo 0) {
            for (j in m - 1 downTo 0) {
                dp[i][j] = if (a[i] == b[j]) dp[i + 1][j + 1] + 1
                else maxOf(dp[i + 1][j], dp[i][j + 1])
            }
        }
        val ops = ArrayList<Pair<Char, String>>(n + m)
        var i = 0
        var j = 0
        while (i < n && j < m) {
            when {
                a[i] == b[j] -> {
                    ops += ' ' to a[i]
                    i++
                    j++
                }
                dp[i + 1][j] >= dp[i][j + 1] -> {
                    ops += '-' to a[i]
                    i++
                }
                else -> {
                    ops += '+' to b[j]
                    j++
                }
            }
        }
        while (i < n) {
            ops += '-' to a[i]
            i++
        }
        while (j < m) {
            ops += '+' to b[j]
            j++
        }
        return ops
    }

        private fun compact(ops: List<Pair<Char, String>>): List<String> {
        val keep = BooleanArray(ops.size)
        for (k in ops.indices) {
            if (ops[k].first == ' ') continue
            for (d in -CTX..CTX) {
                val x = k + d
                if (x in ops.indices) keep[x] = true
            }
        }
        val out = ArrayList<String>()
        var skipped = 0
        for (k in ops.indices) {
            if (keep[k]) {
                if (skipped > 0) {
                    out += " …省略 $skipped 行"
                    skipped = 0
                }
                out += ops[k].first + ops[k].second
            } else {
                skipped++
            }
        }
        if (skipped > 0) out += " …省略 $skipped 行"
        return out
    }
}