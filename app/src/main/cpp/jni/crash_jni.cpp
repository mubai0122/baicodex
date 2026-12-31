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
#include <jni.h>

#include <string>

#include "core/base/crash.h"
#include "jni_util.h"

// JNI glue for the native crash writer. The install call hands over the snapshot root and the
// device block the Kotlin side already formats, the record call lets the tests and the Rust panic
// hook write a snapshot without raising a real signal.
using jni::back;
using jni::jstr;

#ifdef BAI_RUST
// Rust half of the writer, declared here so the JNI layer stays the only place that wires the two
extern "C" void baiRustPanicSink(const char *thread, const char *detail);
extern "C" int bai_crash_install(void (*sink)(const char *, const char *));
extern "C" void bai_crash_boom();
#endif

extern "C" {

JNIEXPORT jboolean JNICALL
Java_b_ai_core_data_crash_NativeCrash_nativeInstall(JNIEnv *env, jobject, jstring root,
                                                   jstring header, jlong tzOffsetSec) {
    const std::string r = jstr(env, root);
    const std::string h = jstr(env, header);
    if (!bai::crash::install(r, h, static_cast<long>(tzOffsetSec))) return JNI_FALSE;
#ifdef BAI_RUST
    // The Rust panic hook goes through the same writer, so a panic is a snapshot like a signal
    bai_crash_install(&baiRustPanicSink);
#endif
    return JNI_TRUE;
} //装载信号处理器与快照根目录

JNIEXPORT jboolean JNICALL
Java_b_ai_core_data_crash_NativeCrash_nativeRustHook(JNIEnv *, jobject) {
#ifdef BAI_RUST
    return JNI_TRUE;
#else
    return JNI_FALSE;
#endif
} //这一 ABI 是否带 Rust panic 钩子

JNIEXPORT jstring JNICALL
Java_b_ai_core_data_crash_NativeCrash_nativeRecord(JNIEnv *env, jobject, jint sig, jstring thread,
                                                  jstring detail) {
    const std::string t = jstr(env, thread);
    const std::string d = jstr(env, detail);
    return back(env, bai::crash::record(static_cast<int>(sig), t.c_str(), d.c_str()));
} //普通上下文写一份 native 快照

JNIEXPORT jstring JNICALL
Java_b_ai_core_data_crash_NativeCrash_nativeSignalName(JNIEnv *env, jobject, jint sig) {
    return back(env, bai::crash::signalName(static_cast<int>(sig)));
} //信号号转名字

JNIEXPORT jint JNICALL
Java_b_ai_core_data_crash_NativeCrash_nativeArmed(JNIEnv *, jobject) {
    return bai::crash::armedCount();
} //还有几个致命信号的处理器是我们的

JNIEXPORT void JNICALL
Java_b_ai_core_data_crash_NativeCrash_nativeBoomCpp(JNIEnv *, jobject) {
    // A pure native fault: the bad access sits in the shared object itself, so the frame on top
    // is our own code and no Java frame appears above it
    bai::crash::boom();
} //C++ 侧主动崩一次

JNIEXPORT void JNICALL
Java_b_ai_core_data_crash_NativeCrash_nativeBoomJni(JNIEnv *env, jobject) {
    // The dereference happens inside the JNI entry itself: a real JNI fault carries the Java
    // frames under the bridge, which is the shape this case has to leave in the snapshot
    volatile int *p = nullptr;
    *p = 1;
    // Unreachable, only here so the compiler does not fold the dereference away
    env->ExceptionClear();
} //JNI 入口内主动崩一次

JNIEXPORT void JNICALL
Java_b_ai_core_data_crash_NativeCrash_nativeBoomRust(JNIEnv *, jobject) {
#ifdef BAI_RUST
    // Real panic: the hook writes the snapshot, the abort build then takes the process down
    bai_crash_boom();
#else
    // Without the Rust half there is nothing to panic, so fall back to the native fault
    bai::crash::boom();
#endif
} //Rust 侧主动 panic 一次

} // extern "C"