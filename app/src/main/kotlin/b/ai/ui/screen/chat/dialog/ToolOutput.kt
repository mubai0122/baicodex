/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-12
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.screen.chat.dialog

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.DangerRed
import b.ai.ui.theme.OkGreen
import b.ai.ui.theme.SurfaceMuted
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.theme.WarnAmber

private val ROUTE_TAGS =
    listOf("[root]", "[Shizuku]", "[Sandbox]", "[sandbox]", "[沙箱]", "[零宽]", "[附件]", "[Ubuntu]")

private val BAD_WORDS =
    listOf(
        "error",
        "failed",
        "failure",
        "not found",
        "no such file",
        "permission denied",
        "cannot",
        "unable",
        "报错",
        "失败",
        "错误",
        "拒绝",
        "不存在",
        "无权限",
    )

private val WARN_WORDS = listOf("warning", "warn:", "注意", "提示", "deprecated")

internal fun bashLineColor(line: String): Color {
    val t = line.trimStart()
    if (t.isEmpty()) return TextSecondary

    if (ROUTE_TAGS.any { t.startsWith(it) }) return OkGreen
    val exit = Regex("""exit=(-?\d+)""").find(t)
    if (exit != null && exit.groupValues[1] != "0") return DangerRed
    val low = t.lowercase()
    if (BAD_WORDS.any { low.contains(it) }) return DangerRed
    if (WARN_WORDS.any { low.contains(it) }) return WarnAmber

    if (t.startsWith("$") || t.startsWith("#") || t.startsWith(">")) return AccentBlue

    return TextPrimary
}

internal fun isShellTool(toolName: String?): Boolean =
    toolName == null || toolName.startsWith("exec") || toolName.contains("shell")

@Composable
internal fun NumberedOutput(
    text: String,
    highlight: Boolean,
    firstLine: Int = 1,
    numbers: Boolean = true,
) {
    val rows =
        text.split("\n").let { if (it.isNotEmpty() && it.last().isEmpty()) it.dropLast(1) else it }

    val widest = (firstLine + rows.size - 1).toString().length.coerceAtLeast(2)
    Column(Modifier.fillMaxWidth()) {
        rows.forEachIndexed { i, raw ->
            val no = firstLine + i
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                if (numbers) {
                    Text(
                        no.toString().padStart(widest),
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        color = TextSecondary.copy(alpha = 0.55f),
                        modifier = Modifier.widthIn(min = (widest * 7 + 8).dp).padding(end = 6.dp),
                    )
                }
                Text(
                    raw.ifEmpty { " " },
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    color = if (highlight) bashLineColor(raw) else TextPrimary,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

internal val GutterRule: Color = lerp(SurfaceMuted, TextSecondary, 0.25f)
