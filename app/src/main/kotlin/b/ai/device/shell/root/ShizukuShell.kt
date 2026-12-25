/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:12
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.device.shell.root

import android.os.Binder
import android.os.Parcel
import android.os.Process
import android.util.Log
import b.ai.device.shell.local.ShellResult
import b.ai.device.shell.local.drainProcess
import java.io.File

class ShizukuShell : Binder() {
    init {

        dump("ctor")
        Thread.setDefaultUncaughtExceptionHandler { t, e ->
            dump("uncaught/" + t.name + " " + Log.getStackTraceString(e))
        }
    }

    private val impl = ExecBinder()

    override fun onTransact(code: Int, data: Parcel, reply: Parcel?, flags: Int): Boolean {
        if (code == TX_DESTROY) {
            dump("destroy")
            System.exit(0)
            return true
        }
        return impl.dispatch(code, data, reply, flags)
    }

    private fun dump(step: String) {
        Log.i(TAG, step + " pid=" + Process.myPid() + " uid=" + Process.myUid())
        runCatching {
            File(MARK)
                .appendText(
                    step +
                        " pid=" +
                        Process.myPid() +
                        " uid=" +
                        Process.myUid() +
                        " t=" +
                        System.currentTimeMillis() +
                        "\n",
                )
        }
    }

    private class ExecBinder : Binder() {
        fun dispatch(code: Int, data: Parcel, reply: Parcel?, flags: Int): Boolean =
            onTransact(code, data, reply, flags)

        override fun onTransact(code: Int, data: Parcel, reply: Parcel?, flags: Int): Boolean {
            data.enforceInterface(ExecProto.DESC)
            when (code) {
                ExecProto.TX_EXEC -> {
                    data.enforceInterface(ExecProto.DESC)
                    val cmd = data.readString() ?: ""
                    val stdin = data.readString()
                    val timeout = data.readInt().toLong()
                    val r = exec(cmd, stdin, if (timeout > 0) timeout else 120_000L)
                    reply?.writeNoException()
                    reply?.writeInt(r.code)
                    reply?.writeString(r.out)
                    return true
                }

                ExecProto.TX_UID -> {
                    data.enforceInterface(ExecProto.DESC)
                    reply?.writeNoException()
                    reply?.writeInt(Process.myUid())
                    return true
                }
            }
            return super.onTransact(code, data, reply, flags)
        }

        private fun exec(cmd: String, stdin: String?, timeoutMs: Long): ShellResult {
            return try {
                val p =
                    ProcessBuilder("/system/bin/sh", "-c", cmd).redirectErrorStream(true).start()
                drainProcess(p, timeoutMs, stdin)
            } catch (e: Exception) {
                ShellResult(-1, "[user-service] 启动失败: ${e.message ?: e.javaClass.simpleName}")
            }
        }
    }

    companion object {
        const val TAG = "BaiExec"
        const val MARK = "/data/local/tmp/bai_exec_trace"
        const val TX_DESTROY = 16_777_115
    }
}
