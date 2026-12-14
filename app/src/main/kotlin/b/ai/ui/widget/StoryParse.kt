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

/**
 * Story mode parser.
 *
 * Turns a ```story fenced block into a flat list of typed lines so the renderer never has
 * to re-scan text while drawing. The dialect is deliberately line based and tolerant:
 *
 *  - `# title` / `## title` starts a scene heading
 *  - `---` or `***` alone on a line is a scene break
 *  - `Name: text` or `Name：text` is a dialogue line. The prefix counts as a speaker only
 *    when it stays under 12 characters and carries no sentence punctuation, so a long
 *    narration line that happens to contain a colon stays narration
 *  - a line that is fully wrapped in parentheses or square brackets is a stage direction
 *  - everything else is narration
 *
 * The parser is pure so the dialect can be unit tested without a Compose harness.
 */

package b.ai.ui.widget

/** One rendered unit of a story block. */
internal sealed interface StoryLine {
    /** Scene heading, level 1 or 2 depending on how many `#` the source used. */
    data class Scene(val level: Int, val title: String) : StoryLine

    /** Spoken line: who said it plus what they said. */
    data class Say(val who: String, val text: String) : StoryLine

    /** Stage direction, always shown muted and italic. */
    data class Aside(val text: String) : StoryLine

    /** Plain narration paragraph. */
    data class Narration(val text: String) : StoryLine

    /** Horizontal scene separator. */
    data object Break : StoryLine
}

/** Parser for the story fence dialect. */
internal object StoryParse {

    /** Longest speaker name accepted before a colon, in characters. */
    private const val WHO_MAX = 12

    /** Characters that disqualify the prefix from being a speaker name. */
    private const val WHO_BAD = "，。！？；、,.!?;:：\"'（）()《》<>【】[]-～~"

    private val scene = Regex("^(#{1,6})\\s+(.*)$")

    /** Split a dialogue line into speaker and body, or null when the line is not dialogue. */
    fun dialogue(line: String): Pair<String, String>? {
        val t = line.trim()
        if (t.isEmpty()) return null
        // Find the first colon of either width and treat everything before it as a candidate
        val i = t.indexOfFirst { it == ':' || it == '：' }
        if (i <= 0 || i > WHO_MAX) return null
        val who = t.substring(0, i).trim()
        val body = t.substring(i + 1).trim()
        if (who.isEmpty() || body.isEmpty()) return null
        // A speaker name never carries sentence punctuation, so a long narration line
        // containing a colon is rejected here and falls through to the narration branch
        if (who.any { it in WHO_BAD }) return null
        return who to body
    } //拆分对话行

    /** True when the whole line is a bracketed stage direction. */
    fun aside(line: String): Boolean {
        val t = line.trim()
        if (t.length < 2) return false
        val pairs = listOf("（" to "）", "(" to ")", "【" to "】", "[" to "]")
        return pairs.any { (a, b) -> t.startsWith(a) && t.endsWith(b) }
    } //是否旁白动作

    /** Parse the whole fenced body into renderable lines. */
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
    } //解析整个围栏

    /**
     * Plain text form of a parsed story, used by the copy button. Markdown markers are
     * dropped so a paste into a novel draft carries no rendering syntax.
     */
    fun plain(lines: List<StoryLine>): String = lines.joinToString("\n") { l ->
        when (l) {
            is StoryLine.Scene -> l.title
            is StoryLine.Say -> l.who + "：" + l.text
            is StoryLine.Aside -> l.text
            is StoryLine.Narration -> l.text
            StoryLine.Break -> ""
        }
    }.replace(Regex("\n{3,}"), "\n\n").trim()
} // Story parser