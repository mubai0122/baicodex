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

/**
 * Tool failure and truncation reporting.
 *
 * A tool card only shows one red word and a log, which is useless once the run is gone.
 * This file builds a self contained report body for one tool message, decides whether the
 * message is a plain success, a hard failure or a cut output, and hands the text to the
 * three real channels: share as a file, app feedback, clipboard.
 *
 * Everything here is pure except [share] and [toFeedback], so the state rules stay testable.
 */

package b.ai.ui.screen.chat.dialog

import android.content.Context
import android.os.Build
import b.ai.agent.run.Agent
import b.ai.core.data.crash.CrashReport
import b.ai.core.data.io.Opener
import b.ai.core.model.chat.ChatMsg
import b.ai.core.model.chat.ToolCut
import b.ai.net.api.update.Update
import b.ai.ui.screen.chat.list.argsOf
import b.ai.ui.screen.chat.list.splitDiff
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** What the card is looking at: a clean run, a hard failure, or an output that was cut. */
enum class ToolState {
    OK,
    ERROR,
    TRUNCATED
}

object ToolReport {

    /** Re-exported so the UI evaluates exactly the rule the write path used. */
    fun marksCut(text: String): Boolean = ToolCut.marksCut(text)

    /**
     * State of one tool message.
     * Error wins over truncation: a failed call that also printed a cut body is still a
     * failure, and the user needs the retry path, not the report path.
     */
    fun stateOf(m: ChatMsg): ToolState = when {
        m.isError -> ToolState.ERROR
        // Stored flag first, then a literal scan so rows written before the flag existed
        // still render as truncated instead of pretending the output was complete.
        m.truncated -> ToolState.TRUNCATED
        marksCut(m.content) -> ToolState.TRUNCATED
        else -> ToolState.OK
    }

    /** Head line for the report: state, tool, version. Localised through the caller. */
    private fun stateWord(state: ToolState): String = when (state) {
        ToolState.OK -> "ok"
        ToolState.ERROR -> "error"
        ToolState.TRUNCATED -> "truncated"
    }

    /**
     * Full report body for one tool message.
     * The model only ever saw [ChatMsg.content], so this text is the only complete record
     * of what happened: state, environment, arguments, output and the diff tail.
     */
    fun text(m: ChatMsg): String {
        val state = stateOf(m)
        val split = splitDiff(m.content)
        val out = split.first
        val args = argsOf(m)
        val sb = StringBuilder(out.length + 2048)
        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)

        sb.append("Baicodex tool report\n")
        sb.append("state     : ").append(stateWord(state)).append('\n')
        sb.append("tool      : ").append(m.toolName.orEmpty()).append('\n')
        sb.append("call id   : ").append(m.toolCallId.orEmpty()).append('\n')
        sb.append("time      : ").append(fmt.format(Date())).append('\n')
        sb.append("elapsed   : ").append(m.toolMs).append(" ms\n")
        sb.append("session   : ").append(Agent.sessionId.orEmpty()).append('\n')
        sb.append('\n')

        sb.append("== environment ==\n")
        sb.append("app        : ").append(Update.clientVersion()).append(" (").append(Update.clientCode()).append(")\n")
        sb.append("package    : ").append(b.ai.App.self.packageName).append('\n')
        sb.append("model      : ").append(Build.MANUFACTURER).append(' ').append(Build.MODEL).append('\n')
        sb.append("android    : ").append(Build.VERSION.RELEASE).append(" (SDK ").append(Build.VERSION.SDK_INT).append(")\n")
        sb.append("abis       : ").append(Build.SUPPORTED_ABIS.joinToString(", ")).append('\n')
        sb.append("locale     : ").append(Locale.getDefault()).append('\n')
        sb.append('\n')

        sb.append("== arguments ==\n")
        sb.append(if (args.isNullOrBlank()) "（没有记录到调用参数）" else args).append('\n')
        sb.append('\n')

        sb.append("== output ==\n")
        sb.append("lines      : ").append(out.count { it == '\n' } + 1).append('\n')
        sb.append("chars      : ").append(out.length).append('\n')
        sb.append("cut        : ").append(if (state == ToolState.TRUNCATED) "yes" else "no").append('\n')
        sb.append('\n')
        sb.append(if (out.isBlank()) "（无输出）" else out).append('\n')

        if (split.second.isNotEmpty()) {
            sb.append('\n')
            sb.append("== diff ==\n")
            split.second.forEach { sb.append(it).append('\n') }
        }
        return sb.toString()
    } // Report body

    /** File name for the shared log: tool + timestamp, stable extension for pickers. */
    fun fileName(m: ChatMsg): String {
        val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
        val tool = (m.toolName ?: "tool").replace(Regex("[^A-Za-z0-9_.-]"), "_")
        return "tool-$tool-$stamp.txt"
    }

    /**
     * Write the report into the cache dir and hand it to the system share sheet.
     * Cache is deliberate: the file is throwaway, a picker that keeps a copy still owns its
     * bytes thanks to the FileProvider grant in [Opener.share].
     * @return null when the chooser was raised, otherwise the failure reason for the UI.
     */
    fun share(ctx: Context, m: ChatMsg): String? = runCatching {
        val dir = File(ctx.cacheDir, CrashReport.SUBDIR).also { it.mkdirs() }
        val f = File(dir, fileName(m))
        f.writeText(text(m), Charsets.UTF_8)
        f
    }.getOrNull()?.let { f -> Opener.share(ctx, f.absolutePath) }
        ?: "无法生成日志文件（缓存目录不可写）"

    /**
     * Hand the report to the feedback page, same channel the crash card uses.
     * The page consumes [prefill] once and attaches the whole text as a log file.
     */
    fun toFeedback(m: ChatMsg) {
        prefill = text(m)
        prefillName = fileName(m)
    }

    /**
     * Report text waiting to be pre-filled by the feedback page. Set here, consumed once
     * by the feedback screen, never persisted: it is a one shot hand off.
     */
    @Volatile
    var prefill: String? = null

    /** Attachment name paired with [prefill]; blank falls back to the crash default. */
    @Volatile
    var prefillName: String = ""
} // Tool report builder

/** Convenience for callers that only need the state word count, kept out of the object. */
internal fun ChatMsg.toolState(): ToolState = ToolReport.stateOf(this)