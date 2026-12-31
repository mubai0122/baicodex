/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-14 06:40:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.screen.chat.dialog

import android.content.Context
import android.os.Build
import b.ai.agent.run.Agent
import b.ai.core.data.crash.CrashReport
import b.ai.core.data.io.store.Opener
import b.ai.core.misc.time.Dates
import b.ai.core.model.chat.ChatMsg
import b.ai.core.model.chat.ToolCut
import b.ai.net.api.update.Update
import b.ai.ui.screen.chat.list.diff.argsOf
import b.ai.ui.screen.chat.list.diff.splitDiff
import java.io.File
import java.util.Date
import java.util.Locale

enum class ToolState {
    OK,
    ERROR,
    TRUNCATED,
}

object ToolReport {

    fun marksCut(text: String): Boolean = ToolCut.marksCut(text)

    fun stateOf(m: ChatMsg): ToolState =
        when {
            m.isError -> ToolState.ERROR

            m.truncated -> ToolState.TRUNCATED
            marksCut(m.content) -> ToolState.TRUNCATED
            else -> ToolState.OK
        }

    private fun stateWord(state: ToolState): String =
        when (state) {
            ToolState.OK -> "ok"
            ToolState.ERROR -> "error"
            ToolState.TRUNCATED -> "truncated"
        }

    fun text(m: ChatMsg): String {
        val state = stateOf(m)
        val split = splitDiff(m.content)
        val out = split.first
        val args = argsOf(m)
        val sb = StringBuilder(out.length + 2048)
        val fmt = Dates.of("yyyy-MM-dd HH:mm:ss", Locale.US)

        sb.append("Baicodex tool report\n")
        sb.append("state     : ").append(stateWord(state)).append('\n')
        sb.append("tool      : ").append(m.toolName.orEmpty()).append('\n')
        sb.append("call id   : ").append(m.toolCallId.orEmpty()).append('\n')
        sb.append("time      : ").append(fmt.format(Date())).append('\n')
        sb.append("elapsed   : ").append(m.toolMs).append(" ms\n")
        sb.append("session   : ").append(Agent.sessionId.orEmpty()).append('\n')
        sb.append('\n')

        sb.append("== environment ==\n")
        sb.append("app        : ")
            .append(Update.clientVersion())
            .append(" (")
            .append(Update.clientCode())
            .append(")\n")
        sb.append("package    : ").append(b.ai.App.self.packageName).append('\n')
        sb.append("model      : ")
            .append(Build.MANUFACTURER)
            .append(' ')
            .append(Build.MODEL)
            .append('\n')
        sb.append("android    : ")
            .append(Build.VERSION.RELEASE)
            .append(" (SDK ")
            .append(Build.VERSION.SDK_INT)
            .append(")\n")
        sb.append("abis       : ").append(Build.SUPPORTED_ABIS.joinToString(", ")).append('\n')
        sb.append("locale     : ").append(Locale.getDefault()).append('\n')
        sb.append('\n')

        sb.append("== arguments ==\n")
        sb.append(if (args.isNullOrBlank()) "（没有记录到调用参数）" else args).append('\n')
        sb.append('\n')

        sb.append("== output ==\n")
        sb.append("lines      : ").append(out.count { it == '\n' } + 1).append('\n')
        sb.append("chars      : ").append(out.length).append('\n')
        sb.append("cut        : ")
            .append(if (state == ToolState.TRUNCATED) "yes" else "no")
            .append('\n')
        sb.append('\n')
        sb.append(if (out.isBlank()) "（无输出）" else out).append('\n')

        if (split.second.isNotEmpty()) {
            sb.append('\n')
            sb.append("== diff ==\n")
            split.second.forEach { sb.append(it).append('\n') }
        }
        return sb.toString()
    }

    fun fileName(m: ChatMsg): String {
        val stamp = Dates.of("yyyyMMdd-HHmmss", Locale.US).format(Date())
        val tool = (m.toolName ?: "tool").replace(Regex("[^A-Za-z0-9_.-]"), "_")
        return "tool-$tool-$stamp.txt"
    }

    fun share(ctx: Context, m: ChatMsg): String? =
        runCatching {
            val dir = File(ctx.cacheDir, CrashReport.SUBDIR).also { it.mkdirs() }
            val f = File(dir, fileName(m))
            f.writeText(text(m), Charsets.UTF_8)
            f
        }
            .getOrNull()
            ?.let { f -> Opener.share(ctx, f.absolutePath) } ?: "无法生成日志文件（缓存目录不可写）"

    fun toFeedback(m: ChatMsg) {
        prefill = text(m)
        prefillName = fileName(m)
    }

    @Volatile var prefill: String? = null

    @Volatile var prefillName: String = ""
}

internal fun ChatMsg.toolState(): ToolState = ToolReport.stateOf(this)
