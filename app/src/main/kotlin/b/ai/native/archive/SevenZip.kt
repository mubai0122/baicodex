/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2027-01-01
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.native.archive

import java.io.File
import java.util.concurrent.TimeUnit

// Wrapper around the bundled 7-Zip 26.07 command line binary, shipped as lib7zz.so inside
// jniLibs so the package manager unpacks it into nativeLibraryDir where the app may exec it.
// One binary covers rar, rar5, 7z, zip, tar, xz, bz2 and gz including every encrypted variant
object SevenZip {

    private const val BIN_NAME = "lib7zz.so"

    const val ERR_MISSING = -11
    const val ERR_TIMEOUT = -12
    const val ERR_EXEC = -13

    data class Result(val code: Int, val out: String) {
        val ok: Boolean
            get() = code == 0
    }

    // The packaged binary only exists after the installer has unpacked the native libraries
    fun binary(): File? = runCatching {
        File(b.ai.App.self.applicationInfo.nativeLibraryDir, BIN_NAME).takeIf { it.isFile }
    }
        .getOrNull()

    fun available(): Boolean = binary() != null

    // Runs the binary with already ordered arguments, stdout and stderr are merged
    fun run(
        args: List<String>,
        timeoutMs: Long = 120_000L,
        onLine: ((String) -> Unit)? = null,
    ): Result {
        val bin = binary() ?: return Result(ERR_MISSING, "内置 7-Zip 不可用：安装包里没有解出 $BIN_NAME")
        return runCatching {
            val cmd = ArrayList<String>(args.size + 1)
            cmd.add(bin.absolutePath)
            cmd.addAll(args)
            val p =
                ProcessBuilder(cmd)
                    .redirectErrorStream(true)
                    .apply { environment()["LANG"] = "C" }
                    .start()
            val sb = StringBuilder()
            val pump =
                Thread {
                    runCatching {
                        p.inputStream.bufferedReader().forEachLine { line ->
                            if (sb.length < 64_000) sb.appendLine(line)
                            onLine?.invoke(line)
                        }
                    }
                }
                    .apply {
                        isDaemon = true
                        start()
                    }
            if (!p.waitFor(timeoutMs, TimeUnit.MILLISECONDS)) {
                p.destroyForcibly()
                return Result(ERR_TIMEOUT, "7-Zip 执行超时（${timeoutMs / 1000} 秒），已强制结束")
            }
            pump.join(2_000L)
            Result(p.exitValue(), sb.toString())
        }
            .getOrElse { Result(ERR_EXEC, "7-Zip 执行失败：" + (it.message ?: it.javaClass.simpleName)) }
    }

    // Reads the architecture tag of the running process so the binary mismatch is explainable
    fun abiTag(): String =
        runCatching {
            android.os.Build.SUPPORTED_ABIS.firstOrNull().orEmpty()
        }
            .getOrDefault("")

    // Lists the archive content as plain lines, used by the tool layer to summarize entries
    fun list(archive: File, password: String, timeoutMs: Long = 60_000L): Result {
        val a = ArrayList<String>()
        a.add("l")
        a.add("-ba")
        a.add("-slt")
        a.add("-p" + password)
        a.add("--")
        a.add(archive.absolutePath)
        return run(a, timeoutMs)
    }

    // Extracts into targetDir, overwriting existing files and keeping the stored directory tree
    fun extract(
        archive: File,
        targetDir: File,
        password: String,
        timeoutMs: Long = 600_000L,
    ): Result {
        targetDir.mkdirs()
        val a = ArrayList<String>()
        a.add("x")
        a.add("-y")
        a.add("-bd")
        a.add("-aoa")
        a.add("-p" + password)
        a.add("-o" + targetDir.absolutePath)
        a.add("--")
        a.add(archive.absolutePath)
        return run(a, timeoutMs)
    }

    // Creates an archive, format is taken from the explicit value or the output extension
    fun create(
        out: File,
        sources: List<File>,
        password: String,
        format: String,
        timeoutMs: Long = 600_000L,
    ): Result {
        out.parentFile?.mkdirs()
        val a = ArrayList<String>()
        a.add("a")
        a.add("-y")
        a.add("-bd")
        if (format.isNotBlank()) a.add("-t$format")
        if (password.isNotEmpty()) a.add("-p$password")
        a.add("--")
        a.add(out.absolutePath)
        sources.forEach { a.add(it.absolutePath) }
        return run(a, timeoutMs)
    }

    // Turns the raw exit code and output into a single readable line for the tool result
    fun describe(r: Result): String =
        when (r.code) {
            0 -> "成功"
            ERR_MISSING, ERR_TIMEOUT, ERR_EXEC -> r.out.lineSequence().firstOrNull().orEmpty()
            else ->
                r.out.lineSequence()
                    .map { it.trim() }
                    .filter { it.startsWith("ERROR") || it.startsWith("E_") || it.contains("Wrong password") }
                    .lastOrNull()
                    ?: "7-Zip 返回 $r.code"
        }
}
