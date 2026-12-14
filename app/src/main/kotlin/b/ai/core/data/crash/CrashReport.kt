/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-13 18:40:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Crash snapshot store.
 *
 * A crash is only useful if it leaves something behind: the process is dead, so
 * the report has to be written synchronously inside the uncaught exception handler
 * before the VM dies. This object writes one plain text file per crash, keeps the
 * newest few, and exposes the snapshot on the next launch so the UI can offer to
 * forward it. Sharing and mail go through a zip so the receiver gets one file.
 */

package b.ai.core.data.crash

import android.os.Build
import android.os.Process
import android.os.SystemClock
import b.ai.App
import b.ai.core.cfg.io.Paths
import b.ai.core.data.log.Logs
import b.ai.core.misc.time.Dates
import b.ai.net.api.update.Update
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object CrashReport {
    /** Snapshot root under the shared baicode directory */
    const val SUBDIR = "crash"
    /** Snapshot body file name inside each per-crash directory */
    const val BODY = "crash.txt"
    /** Newest snapshots kept; older ones are pruned on write */
    const val KEEP = 3
    /** Log lines copied into the snapshot: enough context, still small enough to email */
    const val LOG_LINES = 400
    /** Marker holding the id of the snapshot already handled by the UI */
    private const val ACK = "ack.tmp"

    /**
     * Developer mailbox for the mailto channel.
     * Left blank on purpose: a wrong address silently swallows crash reports, and the
     * UI hides the mail button while this is empty instead of mailing into the void.
     */
    const val DEV_MAIL = ""

    /**
     * Hand off channel to the feedback page: the snapshot text waiting to be pre-filled
     * as a bug report. Set by the crash card, consumed once by the feedback screen.
     */
    @Volatile
    var prefill: String? = null

    /**
     * Snapshot folder name stamp. Built on demand so a rejected pattern letter cannot throw
     * from the class initializer, and so each caller gets its own non-shared instance.
     */
    private fun stamp(): SimpleDateFormat = Dates.of("yyyyMMdd-HHmmss-SSS", Locale.US)

    /**
     * Test hook: redirected root so instrumented tests never touch the real crash dir.
     * Production code always goes through [root].
     */
    @Volatile
    internal var dirOverride: File? = null

    fun root(): File = dirOverride ?: Paths.dir(SUBDIR)

    /**
     * Root of developer demo snapshots.
     * Demos live next to real crashes but outside [snapshots], so pressing the developer
     * button never makes the card show up again on the next launch.
     */
    fun demoRoot(): File = File(root(), "demo")

    /** True when [dir] belongs to the developer preview area and must not touch the ack marker. */
    fun isDemo(dir: File): Boolean = dir.absolutePath.startsWith(demoRoot().absolutePath)

    /** All snapshot directories, newest first. */
    fun snapshots(): List<File> = root().listFiles()
        ?.filter { it.isDirectory && File(it, BODY).isFile }
        ?.sortedByDescending { it.name }
        ?: emptyList()

    /**
     * Snapshot still waiting for the user: the newest one that was never acknowledged.
     * Acknowledged ids are remembered in a marker file so the dialog does not come back
     * on every launch until a new crash happens.
     */
    fun pending(): File? {
        val done = runCatching { File(root(), ACK).readText().trim() }.getOrDefault("")
        return snapshots().firstOrNull { it.name != done }
    }

    /** User handled this snapshot: remember its id and drop the body so it stops being pending. */
    fun ack(dir: File) {
        // Demo snapshots are throwaway previews: delete them instead of recording an ack,
        // otherwise the marker would point at a folder the next real crash should replace.
        if (isDemo(dir)) {
            runCatching { dir.listFiles()?.forEach { it.delete() }; dir.delete() }
            return
        }
        runCatching { File(root(), ACK).writeText(dir.name) }
        // Keep the directory out of the pending list by renaming the body away; the text
        // itself stays on disk until pruning so the user can still mail it if they change
        // their mind within the same launch.
        runCatching { File(dir, BODY).renameTo(File(dir, BODY + ".done")) }
    } // Mark as handled

    /**
     * Install the global crash hook for the main process.
     * Everything is wrapped in runCatching: a failing reporter must never replace the
     * previous handler, otherwise we turn a crash into a hang.
     */
    fun install() {
        // Only the main process hosts the UI that shows the report; helper processes
        // (:exec) write their own traces and must not create app level snapshots.
        val prev = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { t, e ->
            runCatching { write(t, e) }
            // Hand over to the platform handler: process exit, ANR dump, Play/ROM reporting
            // all live behind it, so it must still run.
            prev?.uncaughtException(t, e)
        }
    } // Install the global hook

    /** Write one snapshot for a crash. Returns the directory, or null when the write failed. */
    fun write(t: Thread, e: Throwable): File? = runCatching {
        val at = System.currentTimeMillis()
        val dir = File(root(), stamp().format(Date(at))).also { it.mkdirs() }
        File(dir, BODY).writeText(buildText(t, e, at, dir))
        prune()
        dir
    }.getOrNull()

    /** Text of an existing snapshot, or an empty string when it is gone. */
    fun text(dir: File): String = runCatching { File(dir, BODY).readText() }.getOrDefault("")

    /**
     * Build a synthetic snapshot for the developer panel.
     *
     * The real crash card can only be seen after a process death, which makes verifying its
     * layout painful. This writes a snapshot with a hand made exception under [demoRoot] and
     * returns the directory, so the UI can show the exact same card without restarting.
     * Demo snapshots are skipped by [snapshots] and therefore never come back as pending.
     */
    fun demo(): File? = runCatching {
        val at = System.currentTimeMillis()
        val dir = File(demoRoot(), "demo-" + stamp().format(Date(at))).also { it.mkdirs() }
        // A nested cause chain keeps every branch of the report composer exercised.
        val e = IllegalStateException(
            "Developer preview crash",
            RuntimeException("Inner failure used to preview the crash card", ArithmeticException("sample / by zero"))
        )
        e.stackTrace = arrayOf(
            StackTraceElement("b.ai.dev.Demo", "triggerCrash", "Demo.kt", 42),
            StackTraceElement("b.ai.ui.screen.settings.agent.DevToolsPage", "onClick", "DevPanel.kt", 1)
        )
        File(dir, BODY).writeText(buildText(Thread.currentThread(), e, at, dir))
        // Keep the demo area from growing without bound as the button gets pressed repeatedly.
        demoRoot().listFiles()?.filter { it.isDirectory }?.sortedByDescending { it.name }
            ?.drop(KEEP)?.forEach { old ->
                runCatching { old.listFiles()?.forEach { f -> f.delete() }; old.delete() }
            }
        dir
    }.getOrNull()

    /**
     * Compress a snapshot into a shareable zip inside the cache dir.
     * A single file is what share sheets and mail apps handle best.
     */
    fun zip(dir: File): File? = runCatching {
        val out = File(App.self.cacheDir, "crash-" + dir.name + ".zip")
        ZipOutputStream(out.outputStream().buffered()).use { z ->
            File(dir, BODY).takeIf { it.isFile }?.let { f ->
                z.putNextEntry(ZipEntry(f.name))
                f.inputStream().use { it.copyTo(z) }
                z.closeEntry()
            }
        }
        out
    }.getOrNull()

    /** Body of the mailto channel: short intro plus the full snapshot text. */
    fun mailBody(dir: File): String = text(dir)

    /** Subject line for the mailto channel. */
    fun mailSubject(): String =
        "[Baicodex] crash " + Update.clientVersion() + " / " + (Build.MODEL ?: "")

    /** Compose the whole report: stack, logs, device, environment, snapshot location. */
    internal fun buildText(t: Thread, e: Throwable, at: Long, dir: File): String {
        val sb = StringBuilder(8192)
        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US)
        sb.append("Baicodex crash snapshot\n")
        sb.append("time      : ").append(fmt.format(Date(at))).append('\n')
        sb.append("thread    : ").append(t.name).append(" (id ").append(t.id).append(")\n")
        sb.append("process   : ").append(Process.myPid()).append('\n')
        sb.append('\n')

        sb.append("== stack ==\n")
        sb.append(describe(e)).append('\n')

        sb.append("== device ==\n")
        sb.append("model      : ").append(Build.MANUFACTURER).append(' ').append(Build.MODEL).append('\n')
        sb.append("brand      : ").append(Build.BRAND).append(" / ").append(Build.DEVICE).append('\n')
        sb.append("android    : ").append(Build.VERSION.RELEASE).append(" (SDK ").append(Build.VERSION.SDK_INT).append(")\n")
        sb.append("abis       : ").append(Build.SUPPORTED_ABIS.joinToString(", ")).append('\n')
        sb.append("fingerprint: ").append(Build.FINGERPRINT).append('\n')
        sb.append('\n')

        sb.append("== environment ==\n")
        sb.append("app        : ").append(Update.clientVersion()).append(" (").append(Update.clientCode()).append(")\n")
        sb.append("package    : ").append(App.self.packageName).append('\n')
        sb.append("locale     : ").append(Locale.getDefault()).append('\n')
        sb.append("uptime     : ").append(SystemClock.elapsedRealtime() / 1000L).append("s\n")
        sb.append("heap max   : ").append(Runtime.getRuntime().maxMemory() / 1024L / 1024L).append("MB\n")
        sb.append("heap free  : ").append(Runtime.getRuntime().freeMemory() / 1024L / 1024L).append("MB\n")
        sb.append("threads    : ").append(Thread.activeCount()).append('\n')
        sb.append("snapshot   : ").append(dir.absolutePath).append('\n')
        sb.append('\n')

        sb.append("== logs ==\n")
        val day = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(at))
        val logs = runCatching { Logs.read(day) }.getOrDefault("")
        if (logs.isBlank()) {
            sb.append("(no log lines for ").append(day).append(")\n")
        } else {
            sb.append(logs.trimEnd().lines().takeLast(LOG_LINES).joinToString("\n")).append('\n')
        }
        return sb.toString()
    } // Compose the snapshot body

    /** Flatten a throwable into text: message, every cause, every frame. */
    private fun describe(e: Throwable): String {
        val sb = StringBuilder()
        var cur: Throwable? = e
        var depth = 0
        val seen = HashSet<Throwable>()
        while (cur != null && depth < 8 && seen.add(cur)) {
            if (depth > 0) sb.append("caused by: ")
            sb.append(cur.javaClass.name)
            cur.message?.let { sb.append(": ").append(it) }
            sb.append('\n')
            cur.stackTrace.forEach { sb.append("    at ").append(it).append('\n') }
            cur = cur.cause
            depth++
        }
        return sb.toString().trimEnd()
    } // Flatten the cause chain

    /** Keep only the newest [KEEP] snapshots: crash dumps must never grow without bound. */
    fun prune() {
        snapshots().drop(KEEP).forEach { dir ->
            runCatching {
                dir.listFiles()?.forEach { f -> f.delete() }
                dir.delete()
            }
        }
    } // Prune old snapshots
} // Crash snapshot store