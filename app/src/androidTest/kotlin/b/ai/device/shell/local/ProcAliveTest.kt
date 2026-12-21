/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-22
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Pins the safe process liveness probe.
 *
 * java.lang.Process.isAlive() only catches IllegalThreadStateException, while Shizuku's remote
 * process throws IllegalArgumentException("process hasn't exited") from exitValue(). Calling
 * isAlive() on it crashes the main thread (crash snapshot 20261221-145013-792). The fake below
 * reproduces that exact behaviour so a regression to plain isAlive() fails here.
 */

package b.ai.device.shell.local

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.util.concurrent.TimeUnit

@RunWith(AndroidJUnit4::class)
class ProcAliveTest {

    // Mimics ShizukuRemoteProcess: exitValue throws IllegalArgumentException while running
    private class ShizukuLikeProcess(private var code: Int? = null) : Process() {
        override fun getOutputStream(): OutputStream = ByteArrayOutputStream()
        override fun getInputStream(): InputStream = ByteArrayInputStream(ByteArray(0))
        override fun getErrorStream(): InputStream = ByteArrayInputStream(ByteArray(0))
        override fun waitFor(): Int = code ?: throw IllegalArgumentException("process hasn't exited")
        override fun exitValue(): Int = code ?: throw IllegalArgumentException("process hasn't exited")
        override fun destroy() {}
        fun finish(c: Int) { code = c }
    }

    // Mimics a regular local process: exitValue throws IllegalThreadStateException while running
    private class LocalLikeProcess(private var code: Int? = null) : Process() {
        override fun getOutputStream(): OutputStream = ByteArrayOutputStream()
        override fun getInputStream(): InputStream = ByteArrayInputStream(ByteArray(0))
        override fun getErrorStream(): InputStream = ByteArrayInputStream(ByteArray(0))
        override fun waitFor(): Int = code ?: throw IllegalThreadStateException()
        override fun exitValue(): Int = code ?: throw IllegalThreadStateException()
        override fun destroy() {}
        fun finish(c: Int) { code = c }
    }

    @Test
    fun nullProcessIsNotAlive() {
        assertFalse(procAlive(null))
    }

    @Test
    fun runningShizukuProcessCountsAsAliveWithoutCrashing() {
        val p = ShizukuLikeProcess()
        // Plain p.isAlive would throw IllegalArgumentException here
        assertTrue(procAlive(p))
    }

    @Test
    fun exitedShizukuProcessCountsAsDead() {
        val p = ShizukuLikeProcess()
        p.finish(0)
        assertFalse(procAlive(p))
    }

    @Test
    fun runningLocalProcessCountsAsAlive() {
        assertTrue(procAlive(LocalLikeProcess()))
    }

    @Test
    fun exitedLocalProcessCountsAsDead() {
        val p = LocalLikeProcess()
        p.finish(137)
        assertFalse(procAlive(p))
    }

    @Test
    fun realLocalProcessTransitionsToDead() {
        val p = ProcessBuilder("/system/bin/sh", "-c", "exit 0").start()
        p.waitFor(5, TimeUnit.SECONDS)
        assertFalse(procAlive(p))
    }
}