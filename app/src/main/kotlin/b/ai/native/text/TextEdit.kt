/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:15
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.native.text

import b.ai.net.api.llm.text

object TextEdit {
    private val ok: Boolean by lazy { runCatching { System.loadLibrary("baicodex") }.isSuccess }

    private external fun nativeFind(src: String, old: String): String

    data class Hit(val start: Int, val count: Int, val indent: String, val oldIndent: String)

    sealed class Loc {
        data class One(val hit: Hit) : Loc()

        data class Bad(val msg: String) : Loc()
    }

    fun locate(src: String, old: String): Loc {
        if (!ok) return Loc.Bad("本地引擎没加载起来")
        val raw = runCatching {
            nativeFind(src, old)
        }
            .getOrElse {
                return Loc.Bad("定位失败：" + (it.message ?: it.javaClass.simpleName))
            }
        if (!raw.startsWith("OK\u0001")) return Loc.Bad(raw.substringAfter('\t', "定位失败"))
        val f = raw.split('\u0001')
        if (f.size < 5) return Loc.Bad("定位结果异常")
        val start = f[1].toIntOrNull() ?: return Loc.Bad("行号解析失败")
        val count = f[2].toIntOrNull() ?: return Loc.Bad("行数解析失败")
        if (count <= 0) return Loc.Bad("行数解析失败")
        return Loc.One(Hit(start, count, f[3], f[4]))
    }

    fun splice(src: String, hit: Hit, neu: String): String {
        val cr = if (src.contains("\r\n")) "\r" else ""
        val lines = src.split("\n")
        val a = hit.start.coerceIn(0, lines.size)
        val b = (hit.start + hit.count).coerceIn(a, lines.size)
        val head = lines.subList(0, a)
        val tail = lines.subList(b, lines.size)
        val raw = neu.split("\n")
        var s = 0
        var e = raw.size
        while (s < e && raw[s].isBlank()) s++
        while (e > s && raw[e - 1].isBlank()) e--
        val block = raw.subList(s, e)
        val out = ArrayList<String>(head.size + block.size + tail.size)
        out.addAll(head)
        block.forEachIndexed { i, line ->
            val body = line.trim()
            val lead = line.substring(0, line.length - line.trimStart().length)
            val pre =
                if (lead.length >= hit.oldIndent.length) {
                    hit.indent + lead.substring(hit.oldIndent.length)
                } else {
                    hit.indent
                }
            val more = i < block.size - 1 || tail.isNotEmpty()
            out.add(if (body.isEmpty()) "" else pre + body)
            if (cr.isNotEmpty() && more) out[out.size - 1] = out[out.size - 1] + cr
        }
        out.addAll(tail)
        return out.joinToString("\n")
    }

    fun insert(src: String, anchor: Int, text: String): String {
        val cr = if (src.contains("\r\n")) "\r" else ""
        val lines = src.split("\n").toMutableList()
        val a = anchor.coerceIn(0, lines.size)
        val refRaw =
            when {
                a > 0 -> lines[a - 1]
                lines.isNotEmpty() -> lines[0]
                else -> ""
            }
        val ref = refRaw.substring(0, refRaw.length - refRaw.trimStart().length)
        val raw = text.split("\n")
        var s = 0
        var e = raw.size
        while (s < e && raw[s].isBlank()) s++
        while (e > s && raw[e - 1].isBlank()) e--
        val block = raw.subList(s, e)
        if (block.isEmpty()) return src
        val oldIndent = block.first().let { it.substring(0, it.length - it.trimStart().length) }
        val out = ArrayList<String>(block.size)
        for (line in block) {
            val body = line.trim()
            val lead = line.substring(0, line.length - line.trimStart().length)
            val pre =
                if (lead.length >= oldIndent.length) ref + lead.substring(oldIndent.length) else ref
            out.add(if (body.isEmpty()) "" else pre + body)
            if (cr.isNotEmpty()) out[out.size - 1] = out[out.size - 1] + cr
        }
        lines.addAll(a, out)
        return lines.joinToString("\n")
    }

    fun cut(src: String, start: Int, n: Int): String {
        val lines = src.split("\n")
        val a = start.coerceIn(0, lines.size)
        val b = (a + n).coerceIn(a, lines.size)
        return (lines.subList(0, a) + lines.subList(b, lines.size)).joinToString("\n")
    }

    fun lineCount(src: String): Int {
        if (src.isEmpty()) return 0
        val lines = src.split("\n")
        return if (lines.last().isEmpty()) lines.size - 1 else lines.size
    }
}
