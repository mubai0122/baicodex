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

    const val SUBDIR = "crash"

    const val BODY = "crash.txt"

    const val KEEP = 3

    const val LOG_LINES = 400

    private const val ACK = "ack.tmp"

    const val DEV_MAIL = ""

    @Volatile var prefill: String? = null

    private fun stamp(): SimpleDateFormat = Dates.of("yyyyMMdd-HHmmss-SSS", Locale.US)

    @Volatile internal var dirOverride: File? = null

    fun root(): File = dirOverride ?: Paths.dir(SUBDIR)

    fun demoRoot(): File = File(root(), "demo")

    fun isDemo(dir: File): Boolean = dir.absolutePath.startsWith(demoRoot().absolutePath)

    fun snapshots(): List<File> =
        root()
            .listFiles()
            ?.filter { it.isDirectory && File(it, BODY).isFile }
            ?.sortedByDescending { it.name } ?: emptyList()

    fun pending(): File? {
        val done = runCatching { File(root(), ACK).readText().trim() }.getOrDefault("")
        return snapshots().firstOrNull { it.name != done }
    }

    fun ack(dir: File) {

        if (isDemo(dir)) {
            runCatching {
                dir.listFiles()?.forEach { it.delete() }
                dir.delete()
            }
            return
        }
        runCatching { File(root(), ACK).writeText(dir.name) }

        runCatching { File(dir, BODY).renameTo(File(dir, BODY + ".done")) }
    }

    fun install() {

        val prev = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { t, e ->
            runCatching { write(t, e) }

            prev?.uncaughtException(t, e)
        }
        // A JVM handler never runs for a fatal signal or a Rust panic, the native writer covers
        // those two and lands in the same store so one dialog picks up all three kinds
        runCatching { NativeCrash.install(root().absolutePath, header()) }
    }

    /**
     * Device and environment block for the native writer.
     *
     * The native side cannot call back into Kotlin while a signal is being delivered, so it is
     * handed this text once at install time and copies it verbatim into every native snapshot.
     */
    fun header(): String {
        val sb = StringBuilder(1024)
        deviceBlock(sb)
        sb.append('\n')
        envBlock(sb, null)
        return sb.toString()
    }

    fun write(t: Thread, e: Throwable): File? = runCatching {
        val at = System.currentTimeMillis()
        val dir = File(root(), stamp().format(Date(at))).also { it.mkdirs() }
        File(dir, BODY).writeText(buildText(t, e, at, dir))
        prune()
        dir
    }
        .getOrNull()

    fun text(dir: File): String = runCatching { File(dir, BODY).readText() }.getOrDefault("")

    fun demo(): File? = runCatching {
        val at = System.currentTimeMillis()
        val dir = File(demoRoot(), "demo-" + stamp().format(Date(at))).also { it.mkdirs() }

        val e =
            IllegalStateException(
                "Developer preview crash",
                RuntimeException(
                    "Inner failure used to preview the crash card",
                    ArithmeticException("sample / by zero"),
                ),
            )
        e.stackTrace =
            arrayOf(
                StackTraceElement("b.ai.dev.Demo", "triggerCrash", "Demo.kt", 42),
                StackTraceElement(
                    "b.ai.ui.screen.settings.agent.dev.DevToolsPage",
                    "onClick",
                    "DevPanel.kt",
                    1,
                ),
            )
        File(dir, BODY).writeText(buildText(Thread.currentThread(), e, at, dir))

        demoRoot()
            .listFiles()
            ?.filter { it.isDirectory }
            ?.sortedByDescending { it.name }
            ?.drop(KEEP)
            ?.forEach { old ->
                runCatching {
                    old.listFiles()?.forEach { f -> f.delete() }
                    old.delete()
                }
            }
        dir
    }
        .getOrNull()

    fun zip(dir: File): File? = runCatching {
        val out = File(App.self.cacheDir, "crash-" + dir.name + ".zip")
        ZipOutputStream(out.outputStream().buffered()).use { z ->
            File(dir, BODY)
                .takeIf { it.isFile }
                ?.let { f ->
                    z.putNextEntry(ZipEntry(f.name))
                    f.inputStream().use { it.copyTo(z) }
                    z.closeEntry()
                }
        }
        out
    }
        .getOrNull()

    fun mailBody(dir: File): String = text(dir)

    fun mailSubject(): String =
        "[Baicodex] crash " + Update.clientVersion() + " / " + (Build.MODEL ?: "")

    internal fun buildText(t: Thread, e: Throwable, at: Long, dir: File): String {
        val sb = StringBuilder(8192)
        val fmt = Dates.of("yyyy-MM-dd HH:mm:ss.SSS", Locale.US)
        sb.append("Baicodex crash snapshot\n")
        sb.append("time      : ").append(fmt.format(Date(at))).append('\n')
        sb.append("thread    : ").append(t.name).append(" (id ").append(t.id).append(")\n")
        sb.append("process   : ").append(Process.myPid()).append('\n')
        sb.append('\n')

        sb.append("== stack ==\n")
        sb.append(describe(e)).append('\n')

        sb.append("== device ==\n")
        deviceBlock(sb)
        sb.append('\n')

        sb.append("== environment ==\n")
        envBlock(sb, dir.absolutePath)
        sb.append('\n')

        sb.append("== logs ==\n")
        val day = Dates.of("yyyy-MM-dd", Locale.US).format(Date(at))
        val logs = runCatching { Logs.read(day) }.getOrDefault("")
        if (logs.isBlank()) {
            sb.append("(no log lines for ").append(day).append(")\n")
        } else {
            sb.append(logs.trimEnd().lines().takeLast(LOG_LINES).joinToString("\n")).append('\n')
        }
        return sb.toString()
    }

    /**
     * Appends the device block, shared by the JVM snapshot body and the header handed to the
     * native writer so both kinds of snapshot describe the same device the same way.
     */
    private fun deviceBlock(sb: StringBuilder) {
        sb.append("model      : ")
            .append(Build.MANUFACTURER)
            .append(' ')
            .append(Build.MODEL)
            .append('\n')
        sb.append("brand      : ")
            .append(Build.BRAND)
            .append(" / ")
            .append(Build.DEVICE)
            .append('\n')
        sb.append("android    : ")
            .append(Build.VERSION.RELEASE)
            .append(" (SDK ")
            .append(Build.VERSION.SDK_INT)
            .append(")\n")
        sb.append("abis       : ").append(Build.SUPPORTED_ABIS.joinToString(", ")).append('\n')
        sb.append("fingerprint: ").append(Build.FINGERPRINT).append('\n')
    }

    /**
     * Appends the environment block.
     *
     * @param snapshotPath snapshot directory, null when the block is built before a directory exists
     */
    private fun envBlock(sb: StringBuilder, snapshotPath: String?) {
        sb.append("app        : ")
            .append(Update.clientVersion())
            .append(" (")
            .append(Update.clientCode())
            .append(")\n")
        sb.append("package    : ").append(App.self.packageName).append('\n')
        sb.append("locale     : ").append(Locale.getDefault()).append('\n')
        sb.append("uptime     : ").append(SystemClock.elapsedRealtime() / 1000L).append("s\n")
        sb.append("heap max   : ")
            .append(Runtime.getRuntime().maxMemory() / 1024L / 1024L)
            .append("MB\n")
        sb.append("heap free  : ")
            .append(Runtime.getRuntime().freeMemory() / 1024L / 1024L)
            .append("MB\n")
        sb.append("threads    : ").append(Thread.activeCount()).append('\n')
        if (snapshotPath != null) sb.append("snapshot   : ").append(snapshotPath).append('\n')
    }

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
    }

    fun prune() {
        snapshots().drop(KEEP).forEach { dir ->
            runCatching {
                dir.listFiles()?.forEach { f -> f.delete() }
                dir.delete()
            }
        }
    }
}