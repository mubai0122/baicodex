/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-23 08:40:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Pure SVG renderer for PLC electrical drawings.
 *
 * A sheet is described by [PlcSheet] and its content by a list of small op objects, the same shape
 * the model writes into tool arguments. Nothing here touches Android or the file system, so the
 * geometry and the escaping rules are testable on their own; the tool wrapper only parses the
 * arguments and writes the returned text where the in app preview can pick it up.
 *
 * Every measure is in user units, one unit being one millimetre on the default A4 landscape sheet.
 */

package b.ai.device.draw

import java.util.Locale
import org.json.JSONArray
import org.json.JSONObject

/** Paper size and title block fields of one PLC drawing */
data class PlcSheet(
    val width: Float = 297f,
    val height: Float = 210f,
    val title: String = "",
    val code: String = "",
    val author: String = "",
    val date: String = "",
    val grid: Boolean = false,
)

/** Render result: the SVG text plus how many ops were drawn and how many were ignored */
data class PlcOut(val svg: String, val drawn: Int, val skipped: Int)

object PlcSvg {
    private const val FRAME_PAD = 10f
    private const val TITLE_W = 130f
    private const val TITLE_H = 26f
    private const val SYM_W = 20f
    private const val SYM_GAP = 7f
    private const val SYM_HALF = 6f
    private const val COIL_R = 7f
    private const val TERM_R = 2.4f
    private const val GRID_STEP = 10f

    private const val STYLE =
        "<defs><style>" +
            ".bg{fill:#fff;}" +
            ".fr{fill:none;stroke:#111;stroke-width:1;}" +
            ".gr{stroke:#d7dce3;stroke-width:0.2;}" +
            ".wr{fill:none;stroke:#111;stroke-width:0.7;stroke-linecap:round;stroke-linejoin:round;}" +
            ".sy{fill:none;stroke:#111;stroke-width:0.7;stroke-linecap:round;stroke-linejoin:round;}" +
            ".bx{fill:#fff;stroke:#111;stroke-width:0.8;}" +
            ".tm{fill:#fff;stroke:#111;stroke-width:0.7;}" +
            ".t{fill:#111;font-family:sans-serif;}" +
            "</style></defs>\n"

    /** Which op names the renderer understands, in the order the schema documents them */
    val OPS: List<String> =
        listOf("rail", "wire", "contact", "coil", "box", "terminal", "label")

    /**
     * Render one sheet. Unknown or malformed ops are counted and skipped instead of throwing, so a
     * drawing with a single bad entry still produces the rest of the sheet for the user to see.
     */
    fun render(sheet: PlcSheet, ops: List<JSONObject>): PlcOut {
        val w = sheet.width.coerceIn(60f, 2000f)
        val h = sheet.height.coerceIn(40f, 2000f)
        val sb = StringBuilder(8192)
        sb.append("<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"")
            .append(numText(w))
            .append("mm\" height=\"")
            .append(numText(h))
            .append("mm\" viewBox=\"0 0 ")
            .append(numText(w))
            .append(' ')
            .append(numText(h))
            .append("\">\n")
        sb.append(STYLE)
        sb.append(rect(0f, 0f, w, h, "bg"))
        if (sheet.grid) grid(sb, w, h)
        sb.append(rect(FRAME_PAD, FRAME_PAD, w - FRAME_PAD * 2, h - FRAME_PAD * 2, "fr"))

        var drawn = 0
        var skipped = 0
        for (op in ops) {
            val ok =
                when (opName(op)) {
                    "rail" -> rail(sb, op)
                    "wire" -> wire(sb, op)
                    "contact" -> contact(sb, op)
                    "coil" -> coil(sb, op)
                    "box" -> box(sb, op)
                    "terminal" -> terminal(sb, op)
                    "label" -> label(sb, op)
                    else -> false
                }
            if (ok) drawn++ else skipped++
        }

        titleBlock(sb, w, h, sheet)
        sb.append("</svg>\n")
        return PlcOut(sb.toString(), drawn, skipped)
    }

    /** Op name of one entry, lowercased so `Contact` and `contact` behave the same */
    internal fun opName(op: JSONObject): String =
        op.optString("op").trim().lowercase(Locale.ROOT)

    /** Read a numeric argument, NaN when it is absent or not a finite number */
    internal fun numAt(op: JSONObject, key: String, def: Float = Float.NaN): Float {
        if (!op.has(key)) return def
        val v = op.optDouble(key, Double.NaN)
        return if (v.isFinite()) v.toFloat() else def
    }

    /** Compact number formatting so the SVG carries 40 instead of 40.00 */
    internal fun numText(v: Float): String {
        if (!v.isFinite()) return "0"
        val s = String.format(Locale.ROOT, "%.2f", v).trimEnd('0').trimEnd('.')
        return if (s.isEmpty() || s == "-0") "0" else s
    }

    /** Escape text for XML content and attribute values */
    internal fun esc(raw: String): String {
        val quo = 0x22.toChar()
        return raw.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace(quo.toString(), "&" + "quot;")
    }

    private fun rect(x: Float, y: Float, w: Float, h: Float, cls: String): String =
        "<rect class=\"$cls\" x=\"${numText(x)}\" y=\"${numText(y)}\" width=\"" +
            "${numText(w)}\" height=\"${numText(h)}\"/>\n"

    private fun line(x1: Float, y1: Float, x2: Float, y2: Float, cls: String): String =
        "<line class=\"$cls\" x1=\"${numText(x1)}\" y1=\"${numText(y1)}\" x2=\"" +
            "${numText(x2)}\" y2=\"${numText(y2)}\"/>\n"

    private fun text(x: Float, y: Float, s: String, size: Float, anchor: String): String =
        "<text class=\"t\" x=\"${numText(x)}\" y=\"${numText(y)}\" font-size=\"${numText(size)}\" " +
            "text-anchor=\"$anchor\" dominant-baseline=\"central\">${esc(s)}</text>\n"

    private fun grid(sb: StringBuilder, w: Float, h: Float) {
        var x = FRAME_PAD + GRID_STEP
        while (x < w - FRAME_PAD) {
            sb.append(line(x, FRAME_PAD, x, h - FRAME_PAD, "gr"))
            x += GRID_STEP
        }
        var y = FRAME_PAD + GRID_STEP
        while (y < h - FRAME_PAD) {
            sb.append(line(FRAME_PAD, y, w - FRAME_PAD, y, "gr"))
            y += GRID_STEP
        }
    }

    private fun titleBlock(sb: StringBuilder, w: Float, h: Float, sheet: PlcSheet) {
        val x0 = w - FRAME_PAD - TITLE_W
        val y0 = h - FRAME_PAD - TITLE_H
        sb.append(rect(x0, y0, TITLE_W, TITLE_H, "bx"))
        sb.append(line(x0, y0 + 9f, x0 + TITLE_W, y0 + 9f, "wr"))
        sb.append(line(x0, y0 + 17.5f, x0 + TITLE_W, y0 + 17.5f, "wr"))
        sb.append(text(x0 + 4f, y0 + 4.5f, sheet.title.ifBlank { "PLC 图纸" }, 4.2f, "start"))
        sb.append(text(x0 + 4f, y0 + 13.25f, "图号：" + sheet.code, 3.2f, "start"))
        sb.append(text(x0 + 4f, y0 + 21.75f, "设计：" + sheet.author, 3.2f, "start"))
        sb.append(text(x0 + 70f, y0 + 21.75f, "日期：" + sheet.date, 3.2f, "start"))
    }

    // A vertical bus bar, the spine a ladder rung hangs from
    private fun rail(sb: StringBuilder, op: JSONObject): Boolean {
        val x = numAt(op, "x")
        val y1 = numAt(op, "y1")
        val y2 = numAt(op, "y2")
        if (!x.isFinite() || !y1.isFinite() || !y2.isFinite() || y2 <= y1) return false
        sb.append(
            "<line class=\"wr\" stroke-width=\"1.2\" x1=\"${numText(x)}\" y1=\"${numText(y1)}\" " +
                "x2=\"${numText(x)}\" y2=\"${numText(y2)}\"/>\n",
        )
        return true
    }

    // Free polyline through at least two points
    private fun wire(sb: StringBuilder, op: JSONObject): Boolean {
        val pts = op.optJSONArray("pts") ?: op.optJSONArray("points") ?: return false
        if (pts.length() < 2) return false
        val sbPts = StringBuilder()
        for (i in 0 until pts.length()) {
            val p = pts.optJSONArray(i) ?: return false
            val px = p.optDouble(0, Double.NaN)
            val py = p.optDouble(1, Double.NaN)
            if (!px.isFinite() || !py.isFinite()) return false
            if (sbPts.isNotEmpty()) sbPts.append(' ')
            sbPts.append(numText(px.toFloat())).append(',').append(numText(py.toFloat()))
        }
        sb.append("<polyline class=\"wr\" points=\"$sbPts\"/>\n")
        return true
    }

    // Contactor contact: two bars with leads, an optional slash marks the normally closed one
    private fun contact(sb: StringBuilder, op: JSONObject): Boolean {
        val x = numAt(op, "x")
        val y = numAt(op, "y")
        if (!x.isFinite() || !y.isFinite()) return false
        val x1 = x
        val x2 = x + SYM_GAP
        val x3 = x + SYM_W - SYM_GAP
        val x4 = x + SYM_W
        sb.append(line(x1, y, x2, y, "sy"))
        sb.append(line(x3, y, x4, y, "sy"))
        sb.append(line(x2, y - SYM_HALF, x2, y + SYM_HALF, "sy"))
        sb.append(line(x3, y - SYM_HALF, x3, y + SYM_HALF, "sy"))
        val kind = op.optString("kind").trim().lowercase(Locale.ROOT)
        if (kind == "nc" || kind == "on") {
            sb.append(line(x2 - 3f, y + SYM_HALF + 1f, x3 + 3f, y - SYM_HALF - 1f, "sy"))
        }
        val tag = op.optString("tag")
        val label = op.optString("label")
        val cx = x + SYM_W / 2f
        if (tag.isNotEmpty()) sb.append(text(cx, y - 10f, tag, 3.2f, "middle"))
        if (label.isNotEmpty()) sb.append(text(cx, y + 12f, label, 3f, "middle"))
        return true
    }

    // Output coil: two facing arcs, a set or reset letter when the kind asks for one
    private fun coil(sb: StringBuilder, op: JSONObject): Boolean {
        val x = numAt(op, "x")
        val y = numAt(op, "y")
        if (!x.isFinite() || !y.isFinite()) return false
        val left = x + SYM_W / 2f - 4f
        val right = x + SYM_W / 2f + 4f
        sb.append(line(x, y, left, y, "sy"))
        sb.append(line(right, y, x + SYM_W, y, "sy"))
        sb.append(
            "<path class=\"sy\" d=\"M ${numText(left)} ${numText(y - COIL_R)} A ${numText(COIL_R)} " +
                "${numText(COIL_R)} 0 0 1 ${numText(left)} ${numText(y + COIL_R)}\"/>\n",
        )
        sb.append(
            "<path class=\"sy\" d=\"M ${numText(right)} ${numText(y - COIL_R)} A ${numText(COIL_R)} " +
                "${numText(COIL_R)} 0 0 0 ${numText(right)} ${numText(y + COIL_R)}\"/>\n",
        )
        val kind = op.optString("kind").trim().lowercase(Locale.ROOT)
        val cx = x + SYM_W / 2f
        val mark =
            when (kind) {
                "set",
                "s" -> "S"
                "reset",
                "r" -> "R"
                else -> ""
            }
        if (mark.isNotEmpty()) sb.append(text(cx, y, mark, 3.6f, "middle"))
        val tag = op.optString("tag")
        val label = op.optString("label")
        if (tag.isNotEmpty()) sb.append(text(cx, y - 11f, tag, 3.2f, "middle"))
        if (label.isNotEmpty()) sb.append(text(cx, y + 13f, label, 3f, "middle"))
        return true
    }

    // Function block, module or cabinet outline with a centred tag and a caption underneath
    private fun box(sb: StringBuilder, op: JSONObject): Boolean {
        val x = numAt(op, "x")
        val y = numAt(op, "y")
        val bw = numAt(op, "w")
        val bh = numAt(op, "h")
        if (!x.isFinite() || !y.isFinite() || !bw.isFinite() || !bh.isFinite()) return false
        if (bw <= 0f || bh <= 0f) return false
        sb.append(rect(x, y, bw, bh, "bx"))
        val cx = x + bw / 2f
        val cy = y + bh / 2f
        val tag = op.optString("tag")
        val label = op.optString("label")
        if (tag.isNotEmpty()) sb.append(text(cx, cy, tag, 3.4f, "middle"))
        if (label.isNotEmpty()) sb.append(text(cx, y + bh + 4f, label, 3f, "middle"))
        return true
    }

    // Terminal of a terminal strip: small circle with its tag underneath
    private fun terminal(sb: StringBuilder, op: JSONObject): Boolean {
        val x = numAt(op, "x")
        val y = numAt(op, "y")
        if (!x.isFinite() || !y.isFinite()) return false
        sb.append(
            "<circle class=\"tm\" cx=\"${numText(x)}\" cy=\"${numText(y)}\" r=\"$TERM_R\"/>\n",
        )
        val tag = op.optString("tag")
        val label = op.optString("label")
        if (tag.isNotEmpty()) sb.append(text(x, y + 6.5f, tag, 2.8f, "middle"))
        if (label.isNotEmpty()) sb.append(text(x, y + 11f, label, 2.8f, "middle"))
        return true
    }

    // Free text note
    private fun label(sb: StringBuilder, op: JSONObject): Boolean {
        val x = numAt(op, "x")
        val y = numAt(op, "y")
        if (!x.isFinite() || !y.isFinite()) return false
        val body = op.optString("text").ifBlank { op.optString("label") }
        if (body.isEmpty()) return false
        val size = numAt(op, "size", 3.4f).takeIf { it.isFinite() && it > 0f } ?: 3.4f
        val anchor =
            when (op.optString("anchor").trim().lowercase(Locale.ROOT)) {
                "middle",
                "center" -> "middle"
                "end",
                "right" -> "end"
                else -> "start"
            }
        sb.append(text(x, y, body, size.coerceIn(1.5f, 40f), anchor))
        return true
    }

    /** True when the sheet carries a polyline whose points are all valid pairs */
    internal fun wirePoints(op: JSONObject): List<Pair<Float, Float>>? {
        val pts: JSONArray = op.optJSONArray("pts") ?: op.optJSONArray("points") ?: return null
        val out = ArrayList<Pair<Float, Float>>(pts.length())
        for (i in 0 until pts.length()) {
            val p = pts.optJSONArray(i) ?: return null
            val px = p.optDouble(0, Double.NaN)
            val py = p.optDouble(1, Double.NaN)
            if (!px.isFinite() || !py.isFinite()) return null
            out.add(px.toFloat() to py.toFloat())
        }
        return out
    } //plc sheet renderer
} //plc svg