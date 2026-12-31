/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-29
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.screen.chat.list.diff

// Above this many cells the LCS table is skipped and the hunk turns into one whole replacement
internal const val RewriteLcsLimit = 1000000

// A single file edit never offers more than this many reviewable parts
internal const val RewriteMaxParts = 400

// One change of the hunk, before is what the file had and after is what the tool wrote
internal data class RewritePart(val id: Int, val before: String, val after: String)

// Ordered stream of the diff so the read only panel keeps the untouched text in place
internal sealed interface RewriteSeg {
    data class Same(val text: String) : RewriteSeg

    data class Change(val part: RewritePart) : RewriteSeg
}

// Kind of an inline run in the read only paragraph
internal enum class RewriteRunKind {
    Same,
    Removed,
    Inserted,
}

// One inline run of text, the panel turns each kind into its own span style
internal data class RewriteRun(val kind: RewriteRunKind, val text: String)

// Splits text into whitespace runs, word runs and single punctuation like the reference diff does
private val RewriteToken =
    Regex("""\s+|[\p{L}\p{N}\p{M}]+(?:['\u2019][\p{L}\p{N}\p{M}]+)*|[^\s]""")

internal fun rewriteTokens(text: String): List<String> =
    if (text.isEmpty()) emptyList() else RewriteToken.findAll(text).map { it.value }.toList()

// Operation of one token, the three cases the LCS walk can produce
private enum class RewriteOp {
    Equal,
    Delete,
    Insert,
}

// Longest common subsequence walk over tokens, the pair of flags drives the grouping below
private fun rewriteOps(a: List<String>, b: List<String>): List<Pair<RewriteOp, String>> {
    val n = a.size
    val m = b.size
    val ops = ArrayList<Pair<RewriteOp, String>>(n + m)
    // A huge hunk is cheaper to replace wholesale than to align token by token
    if (n.toLong() * m.toLong() > RewriteLcsLimit) {
        a.forEach { ops += RewriteOp.Delete to it }
        b.forEach { ops += RewriteOp.Insert to it }
        return ops
    }
    val dp = Array(n + 1) { IntArray(m + 1) }
    for (i in n - 1 downTo 0) {
        for (j in m - 1 downTo 0) {
            dp[i][j] =
                if (a[i] == b[j]) dp[i + 1][j + 1] + 1
                else maxOf(dp[i + 1][j], dp[i][j + 1])
        }
    }
    var i = 0
    var j = 0
    while (i < n && j < m) {
        when {
            a[i] == b[j] -> {
                ops += RewriteOp.Equal to a[i]
                i++
                j++
            }
            dp[i + 1][j] >= dp[i][j + 1] -> {
                ops += RewriteOp.Delete to a[i]
                i++
            }
            else -> {
                ops += RewriteOp.Insert to b[j]
                j++
            }
        }
    }
    while (i < n) {
        ops += RewriteOp.Delete to a[i]
        i++
    }
    while (j < m) {
        ops += RewriteOp.Insert to b[j]
        j++
    }
    return ops
}

// Turns the token walk into untouched runs and reviewable changes, ids follow the file order
internal fun rewriteSegments(before: String, after: String): List<RewriteSeg> {
    val ops = rewriteOps(rewriteTokens(before), rewriteTokens(after))
    val segs = ArrayList<RewriteSeg>()
    var same = StringBuilder()
    var del = StringBuilder()
    var ins = StringBuilder()
    // A whitespace only change is folded into the previous part instead of stealing a review
    fun flush() {
        if (del.isEmpty() && ins.isEmpty()) return
        val d = del.toString()
        val i = ins.toString()
        del = StringBuilder()
        ins = StringBuilder()
        if (d.isBlank() && i.isBlank()) {
            val last = segs.lastOrNull()
            // Only fold back when the change sits right here, otherwise keep both sides as plain text
            if (same.isEmpty() && last is RewriteSeg.Change) {
                segs[segs.lastIndex] =
                    RewriteSeg.Change(last.part.copy(before = last.part.before + d, after = last.part.after + i))
            } else {
                same.append(d).append(i)
            }
            return
        }
        // Untouched text before this change must be emitted first so segment order stays intact
        if (same.isNotEmpty()) {
            segs += RewriteSeg.Same(same.toString())
            same = StringBuilder()
        }
        segs += RewriteSeg.Change(RewritePart(0, d, i))
    }
    for ((op, tok) in ops) {
        when (op) {
            RewriteOp.Equal -> {
                flush()
                same.append(tok)
            }
            RewriteOp.Delete -> del.append(tok)
            RewriteOp.Insert -> ins.append(tok)
        }
    }
    flush()
    if (same.isNotEmpty()) segs += RewriteSeg.Same(same.toString())

    // Renumber so the ids of the parts are dense and follow the file order
    var id = 0
    var changeCount = 0
    return segs.mapNotNull { seg ->
        when (seg) {
            is RewriteSeg.Same -> seg
            is RewriteSeg.Change -> {
                // Past the cap the file keeps its old text so the rebuild never drops content
                if (changeCount >= RewriteMaxParts) return@mapNotNull RewriteSeg.Same(seg.part.before)
                changeCount++
                RewriteSeg.Change(seg.part.copy(id = id++))
            }
        }
    }
}

// The changed parts of a hunk, in file order
internal fun rewriteParts(before: String, after: String): List<RewritePart> =
    rewriteSegments(before, after).filterIsInstance<RewriteSeg.Change>().map { it.part }

// Number of changes the read only panel reports in its header counter
internal fun rewriteChangedCount(segs: List<RewriteSeg>): Int =
    segs.count { it is RewriteSeg.Change }

// Flattens the segments into inline runs, one change becomes a removed run plus an inserted run and
// an empty side is dropped so a pure insertion never emits a zero length span
internal fun rewriteRuns(segs: List<RewriteSeg>): List<RewriteRun> {
    val out = ArrayList<RewriteRun>(segs.size + 4)
    for (seg in segs) {
        when (seg) {
            is RewriteSeg.Same -> if (seg.text.isNotEmpty()) out += RewriteRun(RewriteRunKind.Same, seg.text)
            is RewriteSeg.Change -> {
                if (seg.part.before.isNotEmpty()) {
                    out += RewriteRun(RewriteRunKind.Removed, seg.part.before)
                }
                if (seg.part.after.isNotEmpty()) {
                    out += RewriteRun(RewriteRunKind.Inserted, seg.part.after)
                }
            }
        }
    }
    // Neighbouring runs of the same kind read as one span, so merge them for a cleaner paragraph
    val merged = ArrayList<RewriteRun>(out.size)
    for (run in out) {
        val last = merged.lastOrNull()
        if (last != null && last.kind == run.kind) {
            merged[merged.lastIndex] = last.copy(text = last.text + run.text)
        } else {
            merged += run
        }
    }
    return merged
}

// Plain text of one side of the hunk, used by the tests to pin what the panel renders
internal fun rewriteRunsText(runs: List<RewriteRun>, kind: RewriteRunKind): String =
    runs.filter { it.kind == kind }.joinToString("") { it.text }

// Character range of one run inside the flattened paragraph
internal data class RewriteRange(val start: Int, val end: Int, val kind: RewriteRunKind)

// Offsets of every changed run in the flattened paragraph so the panel can round its highlight
internal fun rewriteRunRanges(runs: List<RewriteRun>): List<RewriteRange> {
    val out = ArrayList<RewriteRange>(runs.size)
    var at = 0
    for (run in runs) {
        val start = at
        at += run.text.length
        // Untouched text needs no highlight, an empty run has no range to paint either
        if (run.kind == RewriteRunKind.Same || run.text.isEmpty()) continue
        out += RewriteRange(start, at, run.kind)
    }
    return out
}

// Total length of the flattened paragraph, the panel uses it to skip work on empty hunks
internal fun rewriteRunsLength(runs: List<RewriteRun>): Int = runs.sumOf { it.text.length }

// Splits one range into per line fragments, the reference clones the rounded chip on every line
// of a wrapped run, so each fragment gets its own box instead of one tall rectangle
internal fun rewriteRangeFragments(
    range: RewriteRange,
    lineStarts: List<Int>,
    lineEnds: List<Int>,
): List<RewriteRange> {
    if (range.end <= range.start) return emptyList()
    val out = ArrayList<RewriteRange>(2)
    for (i in lineStarts.indices) {
        val lineStart = lineStarts[i]
        val lineEnd = lineEnds.getOrElse(i) { lineStart }
        val start = maxOf(range.start, lineStart)
        val end = minOf(range.end, lineEnd)
        if (end <= start) continue
        out += RewriteRange(start, end, range.kind)
    }
    return out
}

// One row of the numbered listing: both line numbers of the unified writer plus its inline runs
internal data class DiffRow(
    val oldNo: Int?,
    val newNo: Int?,
    val runs: List<RewriteRun>,
    val elided: Boolean = false,
)

// Rows of the numbered listing, every changed row carries its own removed and inserted runs and
// untouched rows stay as one plain run so the reading order matches the original file
internal fun diffRows(lines: List<String>): List<DiffRow> {
    val out = ArrayList<DiffRow>(lines.size)
    var oldNo = 0
    var newNo = 0
    for (ln in lines) {
        when {
            ln.startsWith("@@") -> {
                val m = Regex("""^@@ -(\d+)""").find(ln)
                oldNo = (m?.groupValues?.get(1)?.toIntOrNull() ?: 1) - 1
                val n = Regex("""\+(\d+)""").find(ln.substringAfter("@@", ""))
                newNo = (n?.groupValues?.get(1)?.toIntOrNull() ?: 1) - 1
            }
            // The elision marker of the unified writer holds no line of either side
            ln.trimStart().startsWith("\u2026") ->
                out += DiffRow(null, null, listOf(RewriteRun(RewriteRunKind.Same, ln.trim())), elided = true)
            ln.startsWith("+") -> {
                newNo++
                out +=
                    DiffRow(
                        null,
                        newNo,
                        listOf(RewriteRun(RewriteRunKind.Inserted, ln.substring(1).ifEmpty { " " })),
                    )
            }
            ln.startsWith("-") -> {
                oldNo++
                out +=
                    DiffRow(
                        oldNo,
                        null,
                        listOf(RewriteRun(RewriteRunKind.Removed, ln.substring(1).ifEmpty { " " })),
                    )
            }
            else -> {
                oldNo++
                newNo++
                out += DiffRow(oldNo, newNo, listOf(RewriteRun(RewriteRunKind.Same, ln.ifEmpty { " " })))
            }
        }
    }
    return pairRows(out)
}

// A removal block followed by its insertion block of the same hunk pairs up row by row, so one
// changed line reads as red then green on one starting line while both sides keep their numbers
internal fun pairRows(rows: List<DiffRow>): List<DiffRow> {
    if (rows.none { it.isRemoved } || rows.none { it.isInserted }) return rows
    val out = ArrayList<DiffRow>(rows.size)
    var at = 0
    while (at < rows.size) {
        val row = rows[at]
        if (!row.isRemoved) {
            out += row
            at++
            continue
        }
        var del = at
        while (del < rows.size && rows[del].isRemoved) del++
        var ins = del
        while (ins < rows.size && rows[ins].isInserted) ins++
        val pairs = minOf(del - at, ins - del)
        // The paired rows carry the removed run in front and the inserted run behind it
        for (p in 0 until pairs) {
            val old = rows[at + p]
            val new = rows[del + p]
            out += DiffRow(old.oldNo, new.newNo, old.runs + new.runs)
        }
        for (p in pairs until del - at) out += rows[at + p]
        for (p in pairs until ins - del) out += rows[del + p]
        at = ins
    }
    return out
}

// One side only row of the listing, the kind decides which side of the gutter stays blank
internal val DiffRow.isRemoved: Boolean
    get() = runs.size == 1 && runs[0].kind == RewriteRunKind.Removed

internal val DiffRow.isInserted: Boolean
    get() = runs.size == 1 && runs[0].kind == RewriteRunKind.Inserted

// Widest line number of the listing, the gutter pads both columns to this many digits
internal fun diffRowDigits(rows: List<DiffRow>): Int =
    rows.maxOfOrNull { maxOf(it.oldNo ?: 0, it.newNo ?: 0).toString().length }?.coerceAtLeast(2) ?: 2

// Shape of the unified hunk header, the panel prints it verbatim above the paragraph
private val RewriteHunkHead = Regex("""^@@ -\d+(?:,\d+)? \+\d+(?:,\d+)? @@""")

// Header of the first hunk, the panel shows it so the reader still sees the original range
internal fun diffHunkHeader(lines: List<String>): String? {
    val head = lines.firstOrNull { it.startsWith("@@") } ?: return null
    return if (RewriteHunkHead.containsMatchIn(head)) head.trim() else null
}

// First old file line of the hunk, the number column starts counting from here
internal fun diffHunkStart(lines: List<String>): Int {
    val head = lines.firstOrNull { it.startsWith("@@") } ?: return 1
    val m = Regex("""^@@ -(\d+)""").find(head) ?: return 1
    return m.groupValues[1].toIntOrNull()?.coerceAtLeast(1) ?: 1
}

// Rebuilds the before and after pair of a unified hunk so the token diff can run on it
internal fun diffPairFromLines(lines: List<String>): Pair<String, String> {
    val before = StringBuilder()
    val after = StringBuilder()
    for (ln in lines) {
        when {
            ln.startsWith("@@") -> Unit
            // The elision marker of the unified writer holds no text of its own
            ln.trimStart().startsWith("\u2026") -> Unit
            ln.startsWith("+") -> after.append(ln.substring(1)).append('\n')
            ln.startsWith("-") -> before.append(ln.substring(1)).append('\n')
            else -> {
                before.append(ln).append('\n')
                after.append(ln).append('\n')
            }
        }
    }
    return before.toString() to after.toString()
}