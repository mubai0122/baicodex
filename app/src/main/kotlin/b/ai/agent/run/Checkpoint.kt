/*
 * Project: Baicodex
 * File: Checkpoint.kt
 * Purpose: Persist the last successfully finished step of an agent run, so that a long batch
 *          task (multiple PDFs, Excel sheets, shell scripts) survives a process kill while the
 *          app is backgrounded on a low memory device and can resume from the last good step
 *          instead of restarting the whole job.
 */
package b.ai.agent.run

import b.ai.App
import java.io.File

/** One small text file per conversation, rewritten on every successful tool step. */
object Checkpoint {
    /** Keep the hint short: it rides inside the system prompt of the next request. */
    private const val MAX_CHARS = 400

    /** A checkpoint older than this is treated as a finished task and ignored. */
    private const val TTL_MS = 30 * 60 * 1000L

    private fun dir(): File = File(App.self.filesDir, "run_ck").apply { mkdirs() }

    private fun file(sid: String): File = File(dir(), sid.replace('/', '_') + ".txt")

    /** Record the step that just succeeded; called only for real, successful tool executions. */
    fun save(sid: String, step: String) {
        runCatching {
            val body = System.currentTimeMillis().toString() + "\n" + step.take(MAX_CHARS)
            file(sid).writeText(body)
        }
    } //写入检查点

    /** Read the hint without consuming it: buildPayload runs on every request of the same turn. */
    fun read(sid: String): String? = runCatching {
        val f = file(sid)
        if (!f.exists()) return null
        val parts = f.readText().split('\n', limit = 2)
        val ts = parts.getOrNull(0)?.toLongOrNull() ?: 0L
        val step = parts.getOrNull(1)?.trim().orEmpty()
        // Stale or empty checkpoints are dropped on the spot so they never leak into a new task.
        if (step.isBlank() || System.currentTimeMillis() - ts > TTL_MS) {
            f.delete()
            null
        } else {
            step
        }
    }.getOrNull()

    /** Drop the checkpoint once the turn finishes normally, so a clean run leaves nothing behind. */
    fun clear(sid: String) {
        runCatching { file(sid).delete() }
    } //清除检查点
}
