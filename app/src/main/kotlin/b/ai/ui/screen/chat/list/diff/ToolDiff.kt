/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:20
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.screen.chat.list.diff

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.agent.run.Agent
import b.ai.core.cfg.app.Cfg
import b.ai.core.model.chat.ChatMsg
import b.ai.device.fs.Diff
import b.ai.ui.glass.fx.glassScrollState
import b.ai.ui.screen.chat.at.*
import b.ai.ui.screen.chat.dialog.*
import b.ai.ui.screen.chat.main.*
import b.ai.ui.screen.chat.main.bar.*
import b.ai.ui.screen.chat.main.input.*
import b.ai.ui.screen.chat.main.menu.*
import b.ai.ui.screen.chat.sheet.*
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.DangerRed
import b.ai.ui.theme.OkGreen
import b.ai.ui.theme.TextSecondary

internal val ROUTE_EXIT = Regex("^\\[(root|Shizuku|沙箱|Ubuntu)]\\s*exit=-?\\d+$")
internal val EXIT_PART = Regex("\\s*exit=-?\\d+")

internal fun splitDiff(content: String): Pair<String, List<String>> {
    val s = content.indexOf(Diff.MARK)
    if (s < 0) return content to emptyList()
    val e = content.indexOf(Diff.MARK_END, s + Diff.MARK.length)
    val body = content.substring(0, s).trimEnd()
    val raw =
        if (e > s) content.substring(s + Diff.MARK.length, e)
        else content.substring(s + Diff.MARK.length)
    return body to raw.trim('\n').lines().filter { it.isNotEmpty() }
}

private val HUNK = Regex("""^@@ -(\d+)(?:,(\d+))? \+(\d+)(?:,(\d+))? @@""")

internal fun diffLineNumbers(lines: List<String>): List<Int?> {
    var oldNo = 0
    var newNo = 0
    return lines
        .map { ln ->
            val m = HUNK.find(ln)
            when {
                m != null -> {
                    oldNo = m.groupValues[1].toIntOrNull() ?: 0
                    newNo = m.groupValues[3].toIntOrNull() ?: 0
                    null
                }
                ln.startsWith("+") -> newNo++
                ln.startsWith("-") -> oldNo++
                else -> {
                    oldNo++
                    newNo++
                }
            }
        }
        .let { seq ->
            var o = 0
            var n = 0
            lines.mapIndexed { i, ln ->
                val m = HUNK.find(ln)
                when {
                    m != null -> {
                        o = m.groupValues[1].toIntOrNull() ?: 0
                        n = m.groupValues[3].toIntOrNull() ?: 0
                        null
                    }
                    ln.startsWith("+") -> n++
                    ln.startsWith("-") -> o++
                    else -> {
                        o++
                        n++
                        o
                    }
                }
            }
        }
}

// File the diff belongs to, read from the tool arguments so the panel can print it as its heading
internal fun diffFileOf(args: String?): String? {
    if (args.isNullOrBlank()) return null
    val path = runCatching { org.json.JSONObject(args).optString("path") }.getOrNull().orEmpty()
    return path.trim().ifEmpty { null }
}

@Composable
internal fun DiffView(
    lines: List<String>,
    scroll: Boolean = true,
    file: String? = null,
    modifier: Modifier = Modifier,
    inline: Boolean = false,
) {
    // The rewrite style owns the whole diff box, it reads at the same height cap as the plain rows
    if (Cfg.seNewDiff) {
        RewriteDiff(
            lines = lines,
            modifier =
                modifier.then(
                    if (scroll) Modifier.fillMaxWidth().heightIn(max = 320.dp)
                    else Modifier.fillMaxWidth()
                ),
            scroll = scroll,
            file = file,
            inline = inline,
        )
        return
    }
    val box =
        modifier.then(
            if (scroll) {
                Modifier.fillMaxWidth().heightIn(max = 320.dp).verticalScroll(glassScrollState())
            } else {
                Modifier.fillMaxWidth()
            }
        )
    val nums = remember(lines) { diffLineNumbers(lines) }
    val widest =
        remember(nums) {
            (nums.filterNotNull().maxOrNull() ?: 1).toString().length.coerceAtLeast(2)
        }
    Column(
        box.padding(horizontal = 2.dp, vertical = 2.dp),
    ) {
        lines.forEachIndexed { i, ln ->
            val add = ln.startsWith("+")
            val del = ln.startsWith("-")
            Row(
                Modifier.fillMaxWidth().padding(vertical = 0.5.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Text(
                    (nums.getOrNull(i)?.toString() ?: "").padStart(widest),
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    color = TextSecondary.copy(alpha = 0.5f),
                    modifier = Modifier.widthIn(min = (widest * 7 + 8).dp).padding(end = 6.dp),
                )
                Text(
                    ln.ifEmpty { " " },
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    color =
                        when {
                            add -> OkGreen
                            del -> DangerRed
                            ln.startsWith("@@") -> AccentBlue
                            else -> TextSecondary
                        },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

internal fun argsOf(m: ChatMsg): String? {
    val id = m.toolCallId ?: return null
    return Agent.messages
        .lastOrNull { it.role == "assistant" && it.toolCalls.any { c -> c.id == id } }
        ?.toolCalls
        ?.firstOrNull { it.id == id }
        ?.arguments
}