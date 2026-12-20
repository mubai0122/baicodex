/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

#include <jni.h>

#include <cstring>
#include <string>

#include "jni_util.h"

// JNI shell for the baimedia Rust kernel. Every drawing decision, every encode and
// every warning lives in Rust; this file only moves strings, byte arrays and the
// opaque session handle across the boundary.
//
// The session is a jlong holding the Rust Box pointer. Kotlin owns its lifetime and
// must call nativeClose, otherwise the frame buffers leak per render.

using jni::back;
using jni::jstr;

#define BAI_MEDIA_UNAVAILABLE 0L

#ifdef BAI_RUST

extern "C" {
const char *baim_version(void);
void *baim_open(unsigned int w, unsigned int h);
void baim_close(void *m);
char *baim_op(void *m, const char *json);
char *baim_notes(void *m);
int baim_export(void *m, const char *format, unsigned short delayCs,
                unsigned char **out, size_t *len);
char *baim_export_error(void *m, const char *format);
void baim_free(char *p);
void baim_free_buf(unsigned char *p, size_t len);
}

namespace {

// Treat 0 as "no session" so a failed open in Kotlin degrades to a null check.
inline void *H(jlong h) { return reinterpret_cast<void *>(static_cast<intptr_t>(h)); }

inline jlong J(void *p) { return static_cast<jlong>(reinterpret_cast<intptr_t>(p)); }

// Take ownership of a Rust string and release it in the same breath.
jstring take(JNIEnv *env, char *p) {
    if (p == nullptr) return nullptr;
    jstring out = back(env, std::string(p));
    baim_free(p);
    return out;
} //接走字符串并释放

} //命名空间

extern "C" {

// Returns the kernel revision, used by Kotlin to confirm the Rust layer is linked in.
JNIEXPORT jstring JNICALL
Java_b_ai_native_media_MediaKernel_nativeVersion(JNIEnv *env, jobject) {
    const char *v = baim_version();
    return back(env, v == nullptr ? "" : v);
} //内核版本

JNIEXPORT jlong JNICALL
Java_b_ai_native_media_MediaKernel_nativeOpen(JNIEnv *, jobject, jint w, jint h) {
    if (w < 0 || h < 0) return BAI_MEDIA_UNAVAILABLE;
    return J(baim_open(static_cast<unsigned int>(w), static_cast<unsigned int>(h)));
} //开一个渲染会话

JNIEXPORT void JNICALL
Java_b_ai_native_media_MediaKernel_nativeClose(JNIEnv *, jobject, jlong handle) {
    void *m = H(handle);
    if (m != nullptr) baim_close(m);
} //销毁会话

JNIEXPORT jstring JNICALL
Java_b_ai_native_media_MediaKernel_nativeOp(JNIEnv *env, jobject, jlong handle, jstring op) {
    void *m = H(handle);
    if (m == nullptr) return back(env, R"({"ok":false,"err":"会话已关闭"})");
    return take(env, baim_op(m, jstr(env, op).c_str()));
} //执行一个 op 或一整个 op 列表

JNIEXPORT jstring JNICALL
Java_b_ai_native_media_MediaKernel_nativeNotes(JNIEnv *env, jobject, jlong handle) {
    void *m = H(handle);
    if (m == nullptr) return back(env, "");
    return take(env, baim_notes(m));
} //取回累积的警告

// Encode to png / gif / wav / raw. Returns null when the kernel refuses, and the
// reason is then reachable through nativeExportError.
JNIEXPORT jbyteArray JNICALL
Java_b_ai_native_media_MediaKernel_nativeExport(JNIEnv *env, jobject, jlong handle,
                                                jstring format, jint delayCs) {
    void *m = H(handle);
    if (m == nullptr) return nullptr;
    std::string fmt = jstr(env, format);
    unsigned char *buf = nullptr;
    size_t len = 0;
    unsigned short cs = static_cast<unsigned short>(delayCs < 0 ? 0 : delayCs);
    if (baim_export(m, fmt.c_str(), cs, &buf, &len) != 0 || buf == nullptr) return nullptr;
    // Copy into a JVM array before releasing the Rust allocation.
    jbyteArray out = env->NewByteArray(static_cast<jsize>(len));
    if (out != nullptr) {
        env->SetByteArrayRegion(out, 0, static_cast<jsize>(len),
                                reinterpret_cast<const jbyte *>(buf));
    }
    baim_free_buf(buf, len);
    return out;
} //导出编码结果

JNIEXPORT jstring JNICALL
Java_b_ai_native_media_MediaKernel_nativeExportError(JNIEnv *env, jobject, jlong handle,
                                                     jstring format) {
    void *m = H(handle);
    if (m == nullptr) return back(env, "会话已关闭");
    return take(env, baim_export_error(m, jstr(env, format).c_str()));
} //导出失败的原因

} //extern "C"

#else

// Without the Rust kernel there is no fallback renderer: the Kotlin layer reports
// unavailable and the tool answers with a clear message instead of a blank file.
extern "C" {

JNIEXPORT jstring JNICALL
Java_b_ai_native_media_MediaKernel_nativeVersion(JNIEnv *env, jobject) {
    return back(env, "");
}

JNIEXPORT jlong JNICALL
Java_b_ai_native_media_MediaKernel_nativeOpen(JNIEnv *, jobject, jint, jint) {
    return BAI_MEDIA_UNAVAILABLE;
}

JNIEXPORT void JNICALL
Java_b_ai_native_media_MediaKernel_nativeClose(JNIEnv *, jobject, jlong) {}

JNIEXPORT jstring JNICALL
Java_b_ai_native_media_MediaKernel_nativeOp(JNIEnv *env, jobject, jlong, jstring) {
    return back(env, R"({"ok":false,"err":"该 ABI 没有编译 Rust 内核"})");
}

JNIEXPORT jstring JNICALL
Java_b_ai_native_media_MediaKernel_nativeNotes(JNIEnv *env, jobject, jlong) {
    return back(env, "");
}

JNIEXPORT jbyteArray JNICALL
Java_b_ai_native_media_MediaKernel_nativeExport(JNIEnv *, jobject, jlong, jstring, jint) {
    return nullptr;
}

JNIEXPORT jstring JNICALL
Java_b_ai_native_media_MediaKernel_nativeExportError(JNIEnv *env, jobject, jlong, jstring) {
    return back(env, "该 ABI 没有编译 Rust 内核");
}

} //extern "C"

#endif