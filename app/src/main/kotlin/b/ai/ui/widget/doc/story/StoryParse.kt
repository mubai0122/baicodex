/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-14 06:20:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.widget.doc.story

internal sealed interface StoryLine {

    data class Scene(val level: Int, val title: String) : StoryLine

    data class Say(val who: String, val text: String) : StoryLine

    data class Aside(val text: String) : StoryLine

    data class Narration(val text: String) : StoryLine

    data object Break : StoryLine
}

internal object StoryParse {

    private const val WHO_MAX = 12

    private const val WHO_BAD = "，。！？；、,.!?;:：\"'（）()《》<>【】[]-～~"

    private val scene = Regex("^(#{1,6})\\s+(.*)$")

    fun dialogue(line: String): Pair<String, String>? {
        val t = line.trim()
        if (t.isEmpty()) return null

        val i = t.indexOfFirst { it == ':' || it == '：' }
        if (i <= 0 || i > WHO_MAX) return null
        val who = t.substring(0, i).trim()
        val body = t.substring(i + 1).trim()
        if (who.isEmpty() || body.isEmpty()) return null

        if (who.any { it in WHO_BAD }) return null
        return who to body
    }

    fun aside(line: String): Boolean {
        val t = line.trim()
        if (t.length < 2) return false
        val pairs = listOf("（" to "）", "(" to ")", "【" to "】", "[" to "]")
        return pairs.any { (a, b) -> t.startsWith(a) && t.endsWith(b) }
    }

    fun parse(src: String): List<StoryLine> {
        val out = ArrayList<StoryLine>()
        src.replace("\r\n", "\n").split("\n").forEach { raw ->
            val t = raw.trim()
            when {
                t.isEmpty() -> return@forEach
                t == "---" || t == "***" || t == "___" -> out.add(StoryLine.Break)
                else -> {
                    val h = scene.find(t)
                    if (h != null) {
                        out.add(StoryLine.Scene(h.groupValues[1].length, h.groupValues[2].trim()))
                        return@forEach
                    }
                    val d = dialogue(t)
                    when {
                        d != null -> out.add(StoryLine.Say(d.first, d.second))
                        aside(t) -> out.add(StoryLine.Aside(t))
                        else -> out.add(StoryLine.Narration(t))
                    }
                }
            }
        }
        return out
    }

    fun plain(lines: List<StoryLine>): String =
        lines
            .joinToString("\n") { l ->
                when (l) {
                    is StoryLine.Scene -> l.title
                    is StoryLine.Say -> l.who + "：" + l.text
                    is StoryLine.Aside -> l.text
                    is StoryLine.Narration -> l.text
                    StoryLine.Break -> ""
                }
            }
            .replace(Regex("\n{3,}"), "\n\n")
            .trim()
}
