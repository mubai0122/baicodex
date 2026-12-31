/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-21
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

#include "core/feature/model/engine.h"
#include "jni_util.h"

// JNI shell for the baimodel Rust mesh kernel. The session owns the mesh; this
// file only moves strings and byte arrays across the boundary.
//
// Handles are jlongs holding the Rust Box pointer. Kotlin owns the lifetime and
// must call nativeClose, otherwise one mesh buffer leaks per call.
//
// The render engine registry answers from the Rust table when the Rust layer is
// linked in, otherwise from the C++ mirror, so the probe never reports a
// different set of ids depending on the ABI.

using jni::back;
using jni::jstr;

#define BAI_MODEL_UNAVAILABLE 0L

#ifdef BAI_RUST

extern "C" {
const char *bam_version(void);
void *bam_open(void);
void bam_close(void *s);
char *bam_op(void *s, const char *json);
char *bam_notes(void *s);
int bam_export(void *s, const char *fmt, unsigned char **out, size_t *len);
int bam_engine_probe(const char *id);
char *bam_engine_list(void);
void bam_free(char *p);
void bam_free_buf(unsigned char *p, size_t len);
}

namespace {

inline void *H(jlong h) { return reinterpret_cast<void *>(static_cast<intptr_t>(h)); }

inline jlong J(void *p) { return static_cast<jlong>(reinterpret_cast<intptr_t>(p)); }

// Take ownership of a Rust string and release it in the same breath.
jstring take(JNIEnv *env, char *p) {
    if (p == nullptr) return nullptr;
    jstring out = back(env, std::string(p));
    bam_free(p);
    return out;
}

} // namespace

extern "C" {

JNIEXPORT jstring JNICALL
Java_b_ai_native_model_ModelKernel_nativeVersion(JNIEnv *env, jobject) {
    const char *v = bam_version();
    return back(env, v == nullptr ? "" : v);
}

JNIEXPORT jlong JNICALL
Java_b_ai_native_model_ModelKernel_nativeOpen(JNIEnv *, jobject) {
    return J(bam_open());
}

JNIEXPORT void JNICALL
Java_b_ai_native_model_ModelKernel_nativeClose(JNIEnv *, jobject, jlong handle) {
    void *s = H(handle);
    if (s != nullptr) bam_close(s);
}

JNIEXPORT jstring JNICALL
Java_b_ai_native_model_ModelKernel_nativeOp(JNIEnv *env, jobject, jlong handle, jstring op) {
    void *s = H(handle);
    if (s == nullptr) return back(env, R"({"ok":false,"err":"会话已关闭"})");
    return take(env, bam_op(s, jstr(env, op).c_str()));
}

JNIEXPORT jstring JNICALL
Java_b_ai_native_model_ModelKernel_nativeNotes(JNIEnv *env, jobject, jlong handle) {
    void *s = H(handle);
    if (s == nullptr) return back(env, "");
    return take(env, bam_notes(s));
}

JNIEXPORT jbyteArray JNICALL
Java_b_ai_native_model_ModelKernel_nativeExport(JNIEnv *env, jobject, jlong handle, jstring fmt) {
    void *s = H(handle);
    if (s == nullptr) return nullptr;
    std::string f = jstr(env, fmt);
    unsigned char *buf = nullptr;
    size_t len = 0;
    if (bam_export(s, f.c_str(), &buf, &len) != 0 || buf == nullptr) return nullptr;
    jbyteArray out = env->NewByteArray(static_cast<jsize>(len));
    if (out != nullptr) {
        env->SetByteArrayRegion(out, 0, static_cast<jsize>(len),
                                reinterpret_cast<const jbyte *>(buf));
    }
    bam_free_buf(buf, len);
    return out;
}

JNIEXPORT jint JNICALL
Java_b_ai_native_model_ModelKernel_nativeEngineProbe(JNIEnv *env, jobject, jstring id) {
    return static_cast<jint>(bam_engine_probe(jstr(env, id).c_str()));
}

JNIEXPORT jstring JNICALL
Java_b_ai_native_model_ModelKernel_nativeEngineList(JNIEnv *env, jobject) {
    return take(env, bam_engine_list());
}

} // extern "C"

#else

// Without the Rust kernel the Kotlin layer reports unavailable and the tool
// answers with a clear message instead of an empty mesh.
extern "C" {

JNIEXPORT jstring JNICALL
Java_b_ai_native_model_ModelKernel_nativeVersion(JNIEnv *env, jobject) {
    return back(env, "");
}

JNIEXPORT jlong JNICALL
Java_b_ai_native_model_ModelKernel_nativeOpen(JNIEnv *, jobject) {
    return BAI_MODEL_UNAVAILABLE;
}

JNIEXPORT void JNICALL
Java_b_ai_native_model_ModelKernel_nativeClose(JNIEnv *, jobject, jlong) {}

JNIEXPORT jstring JNICALL
Java_b_ai_native_model_ModelKernel_nativeOp(JNIEnv *env, jobject, jlong, jstring) {
    return back(env, R"({"ok":false,"err":"该 ABI 没有编译 Rust 建模内核"})");
}

JNIEXPORT jstring JNICALL
Java_b_ai_native_model_ModelKernel_nativeNotes(JNIEnv *env, jobject, jlong) {
    return back(env, "");
}

JNIEXPORT jbyteArray JNICALL
Java_b_ai_native_model_ModelKernel_nativeExport(JNIEnv *, jobject, jlong, jstring) {
    return nullptr;
}

// Without the Rust layer the registry answers straight from the C++ mirror, so the
// settings page still sees the same five ids instead of an empty list.

JNIEXPORT jint JNICALL
Java_b_ai_native_model_ModelKernel_nativeEngineProbe(JNIEnv *env, jobject, jstring id) {
    return static_cast<jint>(model_engine::probe(jstr(env, id)));
}

JNIEXPORT jstring JNICALL
Java_b_ai_native_model_ModelKernel_nativeEngineList(JNIEnv *env, jobject) {
    return back(env, model_engine::list());
}

} // extern "C"

#endif