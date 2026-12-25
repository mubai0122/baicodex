/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:06
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.core.data.log

import android.util.Base64
import b.ai.core.cfg.app.Cfg
import b.ai.core.cfg.io.Paths
import b.ai.core.misc.time.Dates
import java.io.File
import java.security.MessageDigest
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit

object Logs {

    const val SUBDIR = "logs"

    private const val SEED = "bai.log.vault.2026"

    private const val MAX_LINE = 8 * 1024

    private const val SALT = 8

    private const val CAP = 256

    private val rnd = SecureRandom()

    private fun fmt(): SimpleDateFormat = Dates.of("yyyy-MM-dd HH:mm:ss.SSS", Locale.US)

    private fun dayFmt(): SimpleDateFormat = Dates.of("yyyy-MM-dd", Locale.US)

    private val io =
        ThreadPoolExecutor(
            1,
            1,
            0L,
            TimeUnit.MILLISECONDS,
            ArrayBlockingQueue(CAP),
            { r ->
                Thread(r, "bai-log").also {
                    it.isDaemon = true
                    it.priority = Thread.MIN_PRIORITY
                }
            },
            ThreadPoolExecutor.DiscardPolicy(),
        )

    @Volatile private var purgedOn = ""

    fun root(): File = Paths.dir(SUBDIR)

    fun start() {
        runCatching { io.execute { purge() } }
    }

    fun d(tag: String, msg: String) = put("D", tag, msg)

    fun i(tag: String, msg: String) = put("I", tag, msg)

    fun w(tag: String, msg: String) = put("W", tag, msg)

    fun e(tag: String, msg: String, t: Throwable? = null) =
        put("E", tag, if (t == null) msg else msg + "\n" + t.stackTraceToString())

    private fun put(level: String, tag: String, msg: String) {
        if (!Cfg.logOn) return
        val t = System.currentTimeMillis()
        val body = if (msg.length > MAX_LINE) msg.take(MAX_LINE) + "…(截断)" else msg
        val line = "${fmt().format(Date(t))} $level/$tag: $body"
        io.execute { append(t, line) }
    }

    private fun append(t: Long, line: String) {
        val newDay = dayFmt().format(Date(t))
        if (newDay != purgedOn) {
            purgedOn = newDay
            purge()
        }
        runCatching {
            File(root(), "$newDay.log").appendText(encode(line) + "\n")
        }
    }

    fun purge() {
        val keep = Cfg.logKeepDays
        if (keep <= 0) return
        val edge = dayFmt().format(Date(System.currentTimeMillis() - (keep - 1) * 86_400_000L))
        root().listFiles()?.forEach { f ->
            if (!f.isFile || !f.name.endsWith(".log")) return@forEach
            val d = f.name.removeSuffix(".log")
            if (d.length == 10 && d < edge) runCatching { f.delete() }
        }
    }

    fun days(): List<String> =
        root()
            .listFiles()
            ?.filter { it.isFile && it.name.endsWith(".log") }
            ?.map { it.name.removeSuffix(".log") }
            ?.sorted() ?: emptyList()

    fun read(day: String): String {
        val f = File(root(), "$day.log")
        if (!f.isFile) return ""
        val sb = StringBuilder()
        runCatching { f.forEachLine { l -> decode(l)?.let { sb.append(it).append('\n') } } }
        return sb.toString()
    }

    fun wipe(): Int {
        var n = 0
        root().listFiles()?.forEach { f ->
            if (
                f.isFile &&
                    f.name.endsWith(".log") &&
                    runCatching { f.delete() }.getOrDefault(false)
            )
                n++
        }
        purgedOn = ""
        return n
    }

    private fun encode(line: String): String {
        val raw = line.toByteArray(Charsets.UTF_8)
        val salt = ByteArray(SALT).also { rnd.nextBytes(it) }
        val out = ByteArray(SALT + raw.size)
        System.arraycopy(salt, 0, out, 0, SALT)
        var i = 0
        var blk = 0
        while (i < raw.size) {
            val ks = keyStream(salt, blk++)
            var j = 0
            while (j < 32 && i < raw.size) {
                out[SALT + i] =
                    rol3((raw[i].toInt() and 0xFF) xor (ks[j].toInt() and 0xFF)).toByte()
                i++
                j++
            }
        }
        return Base64.encodeToString(out, Base64.NO_WRAP)
    }

    private fun decode(s: String): String? {
        if (s.isBlank()) return null
        val all = runCatching { Base64.decode(s, Base64.NO_WRAP) }.getOrNull() ?: return null
        if (all.size <= SALT) return null
        val salt = all.copyOfRange(0, SALT)
        val n = all.size - SALT
        val out = ByteArray(n)
        var i = 0
        var blk = 0
        while (i < n) {
            val ks = keyStream(salt, blk++)
            var j = 0
            while (j < 32 && i < n) {
                val p = ror3(all[SALT + i].toInt() and 0xFF)
                out[i] = (p xor (ks[j].toInt() and 0xFF)).toByte()
                i++
                j++
            }
        }
        return runCatching { String(out, Charsets.UTF_8) }.getOrNull()
    }

    private fun rol3(v: Int): Int = ((v shl 3) or (v ushr 5)) and 0xFF

    private fun ror3(v: Int): Int = ((v ushr 3) or (v shl 5)) and 0xFF

    private fun keyStream(salt: ByteArray, index: Int): ByteArray {
        val md = MessageDigest.getInstance("SHA-256")
        md.update(SEED.toByteArray(Charsets.UTF_8))
        md.update(salt)
        md.update(
            byteArrayOf(
                (index ushr 24).toByte(),
                (index ushr 16).toByte(),
                (index ushr 8).toByte(),
                index.toByte(),
            ),
        )
        return md.digest()
    }
}
