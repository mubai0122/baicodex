/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-30
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.core.data.crash

/**
 * Bridge to the native crash writer in libbaicodex.so.
 *
 * The JVM handler cannot see a fatal signal or a Rust panic: by the time one happens the process is
 * already dying and no Java frame will ever run. This layer hands the writer its snapshot root and
 * lets the tests write a snapshot on purpose, so the same store ends up holding all three kinds.
 */
object NativeCrash {

    /** Synthetic signal id the Rust panic hook reports, must match kKindRustPanic in crash.h */
    const val KIND_RUST_PANIC = -1

    private val loaded: Boolean by lazy { runCatching { System.loadLibrary("baicodex") }.isSuccess }

    /** True when libbaicodex.so loaded, the writer is unavailable otherwise */
    val available: Boolean
        get() = loaded

    /**
     * Installs the fatal signal handlers and the Rust panic hook.
     *
     * @param root snapshot store directory, the same one CrashReport writes into
     * @param header device and environment block copied verbatim into every native snapshot
     * @return true when the handlers are live
     */
    fun install(root: String, header: String): Boolean {
        if (!loaded) return false
        val tz = runCatching {
            java.util.TimeZone.getDefault().getOffset(System.currentTimeMillis()) / 1000L
        }.getOrDefault(0L)
        return runCatching { nativeInstall(root, header, tz) }.getOrDefault(false)
    }

    /** True when this ABI carries the Rust panic hook, false for the C++ only builds */
    val rustHook: Boolean
        get() = loaded && runCatching { nativeRustHook() }.getOrDefault(false)

    /**
     * Writes one snapshot from a normal context, the async safe path a signal would take is not
     * used here. Returns the snapshot directory, empty when nothing was written.
     */
    fun record(sig: Int, thread: String, detail: String): String {
        if (!loaded) return ""
        return runCatching { nativeRecord(sig, thread, detail) }.getOrDefault("")
    }

    /** Signal name for a number, "SIG?" when the writer does not know it */
    fun signalName(sig: Int): String {
        if (!loaded) return ""
        return runCatching { nativeSignalName(sig) }.getOrDefault("")
    }

    /** Number of fatal signals the writer owns, six when nothing took a slot away */
    const val SLOTS = 6

    /**
     * How many of the six fatal signals still carry our handler.
     *
     * Anything below [SLOTS] means a later library installed its own action on a slot, which is
     * the one failure mode that makes every native fault vanish without a single log line.
     */
    fun armedSlots(): Int {
        if (!loaded) return 0
        return runCatching { nativeArmed() }.getOrDefault(0)
    }

    /**
     * Triggers a real fault in the native code after [delayMs], so the log line the panel prints
     * is on screen before the process dies. The fault is a genuine bad access, exactly the shape a
     * production native crash takes.
     *
     * The process dies: this is a dev panel button, never call it from a test.
     */
    fun boomCpp(delayMs: Long = BOOM_DELAY_MS) {
        if (!loaded) return
        schedule("dev-boom-cpp", delayMs) { runCatching { nativeBoomCpp() } }
    }

    /**
     * Dereferences a null pointer inside the JNI entry itself after [delayMs].
     *
     * A fault there is the shape a real native call fault takes, Java frames included. Dies with
     * the process, dev panel only.
     */
    fun boomJni(delayMs: Long = BOOM_DELAY_MS) {
        if (!loaded) return
        schedule("dev-boom-jni", delayMs) { runCatching { nativeBoomJni() } }
    }

    /**
     * Panics on the Rust side after [delayMs] so the installed hook writes the snapshot.
     *
     * The abort build takes the process down right after the hook and the writer folds that
     * abort into the panic snapshot. Dev panel only.
     */
    fun boomRust(delayMs: Long = BOOM_DELAY_MS) {
        if (!loaded) return
        schedule("dev-boom-rust", delayMs) { runCatching { nativeBoomRust() } }
    }

    /** Runs the fault on its own thread after a short wait, the same shape DevBoom uses */
    private fun schedule(name: String, delayMs: Long, body: () -> Unit) {
        Thread {
                runCatching { Thread.sleep(delayMs.coerceAtLeast(0L)) }
                body()
            }
            .apply { this.name = name }
            .start()
    }

    /** Wait before the fault lands, long enough for the panel to print its summary line */
    const val BOOM_DELAY_MS = 800L

    private external fun nativeInstall(root: String, header: String, tzOffsetSec: Long): Boolean

    private external fun nativeRustHook(): Boolean

    private external fun nativeRecord(sig: Int, thread: String, detail: String): String

    private external fun nativeSignalName(sig: Int): String

    private external fun nativeArmed(): Int

    private external fun nativeBoomCpp()

    private external fun nativeBoomJni()

    private external fun nativeBoomRust()
}