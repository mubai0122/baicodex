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

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.Parcel
import android.os.SystemClock
import android.provider.Settings
import android.util.Log
import b.ai.App
import b.ai.R
import b.ai.device.shell.local.ShellResult
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import rikka.shizuku.Shizuku

object Shiz {
    const val PKG = "moe.shizuku.privileged.api"
    const val REQ_CODE = 4210
    private const val TAG = "BaiShiz"

    private const val BIND_TIMEOUT = 3_500L

    private const val BAD_QUIET = 60_000L
    internal const val DESC = ExecProto.DESC
    internal const val TX_EXEC = ExecProto.TX_EXEC
    internal const val TX_UID = ExecProto.TX_UID

    enum class State {
        NOT_INSTALLED,
        NOT_RUNNING,
        NO_PERMISSION,
        READY,
    }

    enum class Perm {
        GRANTED,
        DENIED,
        NEVER_ASK,
        NO_SERVICE,
        ERROR,
    }

    data class Probe(val state: State, val desc: String, val uid: Int = -1) {
        val ok: Boolean
            get() = state == State.READY
    }

    @Volatile private var remote: IBinder? = null

    @Volatile private var latch = CountDownLatch(1)

    @Volatile private var bound = false

    private var permListener: Shizuku.OnRequestPermissionResultListener? = null

    @Volatile private var permCb: ((Boolean) -> Unit)? = null

    private val main = Handler(Looper.getMainLooper())
    private var askSeq = 0

    private val dbg: Boolean
        get() = (App.self.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0

    private val svcArgs: Shizuku.UserServiceArgs by lazy {
        Shizuku.UserServiceArgs(ComponentName(App.self, ShizukuShell::class.java))
            .daemon(false)
            .version(2)
            .tag("bai-exec")
            .processNameSuffix("exec")
            .debuggable(dbg)
    }

    private val svcConn =
        object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
                remote = service
                if (service == null) bindErr = "用户服务返回空 binder"
                Log.i(TAG, "onServiceConnected binder=" + (service != null))
                latch.countDown()
            }

            override fun onServiceDisconnected(name: ComponentName?) {
                Log.i(TAG, "onServiceDisconnected")
                remote = null
                bound = false
                latch = CountDownLatch(1)
            }

            override fun onNullBinding(name: ComponentName?) {
                bindErr = "用户服务进程起来了但 onBind 返回空（onNullBinding）"
                Log.w(TAG, "onNullBinding " + name)
                latch.countDown()
            }

            override fun onBindingDied(name: ComponentName?) {
                bindErr = "用户服务 binder 已失效（onBindingDied）"
                Log.w(TAG, "onBindingDied " + name)
                remote = null
                bound = false
                latch.countDown()
            }
        }

    fun installed(ctx: Context): Boolean = runCatching {
        ctx.packageManager.getPackageInfo(PKG, 0)
        true
    }
        .getOrDefault(false)

    fun probe(ctx: Context): Probe {
        if (!Shizuku.pingBinder()) {
            return if (installed(ctx)) {
                Probe(State.NOT_RUNNING, ctx.getString(R.string.shiz_not_run))
            } else {
                Probe(State.NOT_INSTALLED, ctx.getString(R.string.shiz_not_installed))
            }
        }
        val uid = runCatching { Shizuku.getUid() }.getOrDefault(-1)
        val ver = runCatching { Shizuku.getVersion() }.getOrDefault(-1)
        if (runCatching { Shizuku.isPreV11() }.getOrDefault(true)) {
            return Probe(State.NO_PERMISSION, ctx.getString(R.string.shiz_old, ver), uid)
        }
        val granted = runCatching {
            Shizuku.checkSelfPermission()
        }
            .getOrDefault(PackageManager.PERMISSION_DENIED)
        if (granted == PackageManager.PERMISSION_GRANTED) {
            val backend =
                ctx.getString(if (uid == 0) R.string.shiz_back_root else R.string.shiz_back_adb)
            return Probe(State.READY, ctx.getString(R.string.shiz_ready, ver, uid, backend), uid)
        }
        return Probe(State.NO_PERMISSION, ctx.getString(R.string.shiz_no_perm), uid)
    }

    fun requestPermission(cb: (Boolean) -> Unit) {
        ask { cb(it == Perm.GRANTED) }
    }

    fun ask(cb: (Perm) -> Unit) {
        if (!Shizuku.pingBinder()) {
            cb(Perm.NO_SERVICE)
            return
        }
        val granted = runCatching {
            Shizuku.checkSelfPermission()
        }
            .getOrDefault(PackageManager.PERMISSION_DENIED)
        if (granted == PackageManager.PERMISSION_GRANTED) {
            cb(Perm.GRANTED)
            return
        }

        if (runCatching { Shizuku.shouldShowRequestPermissionRationale() }.getOrDefault(false)) {
            cb(Perm.NEVER_ASK)
            return
        }
        ensureListener()
        val seq = ++askSeq
        permCb = { g ->
            if (seq == askSeq) {
                permCb = null
                cb(if (g) Perm.GRANTED else Perm.DENIED)
            }
        }
        main.postDelayed(
            {
                if (seq == askSeq && permCb != null) {
                    permCb = null
                    cb(Perm.ERROR)
                }
            },
            6000,
        )

        main.post {
            runCatching { Shizuku.requestPermission(REQ_CODE) }
                .onFailure {
                    if (seq == askSeq) {
                        permCb = null
                        cb(Perm.ERROR)
                    }
                }
        }
    }

    private fun ensureListener() {
        if (permListener != null) return
        val l = Shizuku.OnRequestPermissionResultListener { code, grant ->
            if (code == REQ_CODE) {
                val c = permCb
                permCb = null
                if (c != null) main.post { c.invoke(grant == PackageManager.PERMISSION_GRANTED) }
            }
        }
        permListener = l
        runCatching { Shizuku.addRequestPermissionResultListener(l) }
    }

    fun openManager(ctx: Context) {
        val i = ctx.packageManager.getLaunchIntentForPackage(PKG)
        if (i != null) {
            runCatching { ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            return
        }
        runCatching {
            ctx.startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$PKG"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
    }

    @Volatile private var bindErr: String? = null

    private fun resetConn() {
        bound = false
        remote = null
        latch = CountDownLatch(1)
        runCatching { Shizuku.unbindUserService(svcArgs, svcConn, false) }
    }

    @Volatile private var badUntil = 0L

    private fun connect(timeoutMs: Long = 5_000L): IBinder? {
        remote?.let { if (it.isBinderAlive) return it else remote = null }
        if (!Shizuku.pingBinder()) return null
        if (!bound) {
            bindErr = null
            val r = runCatching { Shizuku.bindUserService(svcArgs, svcConn) }
            if (r.isFailure) {
                val e = r.exceptionOrNull()
                bindErr = "bindUserService 失败：" + (e?.message ?: e?.javaClass?.simpleName.orEmpty())
                return null
            }
            bound = true
        }
        if (!latch.await(timeoutMs, TimeUnit.MILLISECONDS)) {
            bindErr = "等用户服务回调超时（${timeoutMs}ms），进程可能没起来"
            resetConn()
        }
        return remote
    }

    private fun binder(): IBinder? {
        if (SystemClock.elapsedRealtime() < badUntil) return null
        val t0 = SystemClock.elapsedRealtime()
        connect(BIND_TIMEOUT)?.let {
            badUntil = 0
            return it
        }

        if (SystemClock.elapsedRealtime() - t0 < 600L) {
            resetConn()
            connect(BIND_TIMEOUT)?.let {
                badUntil = 0
                return it
            }
        }
        badUntil = SystemClock.elapsedRealtime() + BAD_QUIET
        Log.w(TAG, "user service marked bad for " + BAD_QUIET + "ms: " + (bindErr ?: ""))
        return null
    }

    private fun whyFail(): ShellResult = ShellResult(-1, "[Shizuku] 用户服务连不上：" + (bindErr ?: "原因未知"))

    private val newProc by lazy {
        runCatching {
            Shizuku::class
                .java
                .getDeclaredMethod(
                    "newProcess",
                    Array<String>::class.java,
                    Array<String>::class.java,
                    String::class.java,
                )
                .apply { isAccessible = true }
        }
            .getOrNull()
    }

    private fun execDirect(cmd: String, input: String?, timeoutMs: Long): ShellResult {
        val m = newProc ?: return ShellResult(-1, "[Shizuku]直连执行失败：当前 Shizuku 版本没有 newProcess")
        return try {
            val p = m.invoke(null, arrayOf("/system/bin/sh", "-c", cmd), null, null) as Process
            val r = drainRemote(p, timeoutMs, input)
            Log.i(TAG, "direct ok code=" + r.code + " cmd=" + cmd.take(40))
            r
        } catch (e: Throwable) {
            val cause = (e as? java.lang.reflect.InvocationTargetException)?.targetException ?: e
            Log.w(TAG, "direct exec failed: " + cause + " cmd=" + cmd.take(40))
            ShellResult(-1, "[Shizuku]直连执行失败：" + (cause.message ?: cause.javaClass.simpleName))
        }
    }

    fun openShell(): Process? {
        val m = newProc ?: return null
        return runCatching {
            m.invoke(null, arrayOf("/system/bin/sh"), null, null) as Process
        }
            .onFailure {
                Log.w(TAG, "openShell failed: " + (it.message ?: it.javaClass.simpleName))
            }
            .getOrNull()
    }

    fun openProcess(cmd: String): Process? {
        val m = newProc ?: return null
        return runCatching {
            m.invoke(null, arrayOf("/system/bin/sh", "-c", cmd), null, null) as Process
        }
            .onFailure {
                Log.w(TAG, "openProcess failed: " + (it.message ?: it.javaClass.simpleName))
            }
            .getOrNull()
    }

    private fun drainRemote(p: Process, timeoutMs: Long, input: String?): ShellResult {
        val sb = StringBuilder()
        fun pump(s: java.io.InputStream?) {
            Thread {
                runCatching {
                    s?.bufferedReader()?.forEachLine { l -> synchronized(sb) { sb.appendLine(l) } }
                }
            }
                .apply { isDaemon = true }
                .start()
        }
        pump(p.inputStream)
        pump(p.errorStream)
        runCatching {
            if (input != null) p.outputStream.use { it.write(input.toByteArray()) }
            else p.outputStream.close()
        }
        var code = -1
        val waiter = Thread { runCatching { code = p.waitFor() } }.apply { isDaemon = true }
        waiter.start()

        var cut = false
        try {
            waiter.join(timeoutMs)
        } catch (e: InterruptedException) {
            cut = true
            runCatching { p.destroy() }
            runCatching { waiter.join(1500) }
        }
        val timeout = !cut && waiter.isAlive
        if (timeout) {
            runCatching { p.destroy() }
            waiter.join(1500)
        }
        Thread.sleep(60)
        val text = synchronized(sb) { sb.toString() }.trim()
        if (cut) {

            Thread.currentThread().interrupt()
            return ShellResult(-1, ("[已中断] " + text).trim())
        }
        return if (timeout) ShellResult(-1, "$text\n[超时 ${timeoutMs}ms，已强制结束]")
        else ShellResult(code, text)
    }

    private fun transact(b: IBinder, cmd: String, input: String?, timeoutMs: Long): ShellResult {
        val data = Parcel.obtain()
        val reply = Parcel.obtain()
        return try {
            data.writeInterfaceToken(DESC)
            data.writeString(cmd)
            data.writeString(input)
            data.writeInt(timeoutMs.toInt())
            if (!b.transact(TX_EXEC, data, reply, 0)) {
                ShellResult(-1, "[Shizuku] 事务被拒绝（调用方校验失败）")
            } else {
                reply.readException()
                val code = reply.readInt()
                ShellResult(code, reply.readString() ?: "")
            }
        } catch (e: Exception) {

            if (e is IllegalStateException && e.message?.contains("incorrect interface") == true) {
                Log.w(TAG, "transact interface mismatch, drop user service to rebind")
                resetConn()
            }
            ShellResult(-1, "[Shizuku] 执行异常: ${e.message ?: e.javaClass.simpleName}")
        } finally {
            reply.recycle()
            data.recycle()
        }
    }

    fun run(cmd: String, input: String? = null, timeoutMs: Long = 120_000L): ShellResult {
        if (!Shizuku.pingBinder()) {
            return ShellResult(-1, "[Shizuku] 服务未运行：先在 Shizuku App 里启动服务")
        }
        val granted = runCatching {
            Shizuku.checkSelfPermission()
        }
            .getOrDefault(PackageManager.PERMISSION_DENIED)
        if (granted != PackageManager.PERMISSION_GRANTED) {
            return ShellResult(-1, "[Shizuku] 未授权：先到权限步骤点「申请 Shizuku 授权」")
        }

        val b = binder()
        if (b != null) {
            val r = transact(b, cmd, input, timeoutMs)
            if (!r.out.startsWith("[Shizuku]")) return r

            val d = execDirect(cmd, input, timeoutMs)
            if (!d.out.startsWith("[Shizuku]直连执行失败")) return d
            return ShellResult(-1, r.out + "；" + d.out)
        }
        val direct = execDirect(cmd, input, timeoutMs)
        if (!direct.out.startsWith("[Shizuku]直连执行失败")) return direct
        return ShellResult(-1, whyFail().out + "；" + direct.out)
    }
}
