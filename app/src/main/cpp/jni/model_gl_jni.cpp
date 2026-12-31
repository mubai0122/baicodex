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

#include <android/native_window_jni.h>

#include <atomic>
#include <cctype>
#include <cstdint>
#include <map>
#include <memory>
#include <mutex>
#include <string>

#include "core/feature/model/gl_scene.h"
#include "core/feature/model/vk_scene.h"
#include "jni_util.h"

// JNI shell of the native model preview pipelines. The handle is a jlong holding a small boxed
// pair of the backend id and the scene pointer, so one entry point serves the GLES tiers and the
// Vulkan tier. Kotlin owns the lifetime and must close it, otherwise one mesh buffer leaks per open.

using jni::back;
using jni::jstr;

namespace {

// Backend ids stored inside the boxed handle
constexpr int kBackendGl = 1;
constexpr int kBackendVk = 2;

// The handle is a key into this table, not a raw pointer, so a close that races an in flight call
// can never free the memory the other thread is still reading
struct Handle {
    int backend;
    // Keeps the scene object alive while any in flight call still holds a pin, the deleter tears
    // the backend pipeline down and frees the object when the last reference drops
    std::shared_ptr<void> owner;
    // Atomic so a camera call on the UI thread can read the scene without taking the lifecycle
    // lock, which is held for the whole duration of an attach
    std::atomic<void *> scene{nullptr};
    // Serialises the lifecycle calls: Kotlin attaches on a worker thread while the surface
    // callback detaches and the composable disposal closes, and a device freed under a live attach
    // aborts inside the driver
    std::mutex mu;

    // Snapshot read of the scene pointer, callers keep the pin alive while they use it
    void *sc() const { return scene.load(); }
};

std::mutex &registryMu() {
    static std::mutex mu;
    return mu;
}

std::map<jlong, std::shared_ptr<Handle>> &registry() {
    static std::map<jlong, std::shared_ptr<Handle>> table;
    return table;
}

// Next id handed to a new scene, ids are never reused so a stale jlong of a closed scene can
// never address a fresh one
jlong nextId() {
    static std::atomic<jlong> seq{0};
    return ++seq;
}

// Closes one scene on the backend it was opened with, used as the deleter of the owning handle
inline void disposeScene(int backend, void *scene) {
    if (scene == nullptr) return;
    if (backend == kBackendVk) {
        model_vk::close(static_cast<model_vk::Scene *>(scene));
    } else {
        model_gl::close(static_cast<model_gl::Scene *>(scene));
    }
}

inline jlong asHandle(int backend, void *scene) {
    if (scene == nullptr) return 0;
    auto box = std::make_shared<Handle>();
    box->backend = backend;
    box->scene.store(scene);
    // The owner keeps the scene object alive until the last in flight call drops its pin, so a
    // close can never free the memory a concurrent camera call is still reading
    box->owner = std::shared_ptr<void>(scene, [backend](void *p) { disposeScene(backend, p); });
    const jlong id = nextId();
    std::lock_guard<std::mutex> lk(registryMu());
    registry()[id] = box;
    return id;
}

// Keeps one handle alive for the duration of a call without blocking on the lifecycle lock. A
// stale id of a closed scene resolves to an empty pin instead of a dangling pointer.
class Pin {
  public:
    explicit Pin(jlong h) {
        if (h == 0) return;
        std::lock_guard<std::mutex> lk(registryMu());
        auto it = registry().find(h);
        if (it == registry().end()) return;
        box_ = it->second;
    }

    Pin(const Pin &) = delete;
    Pin &operator=(const Pin &) = delete;

    // Empty when the handle was closed or its scene already freed
    Handle *get() const {
        if (box_ == nullptr || box_->scene.load() == nullptr) return nullptr;
        return box_.get();
    }

  protected:
    std::shared_ptr<Handle> box_;
};

// A lifecycle call: attach, detach, resize and close never overlap. Kotlin attaches on a worker
// thread while the surface callback detaches, and a device destroyed under a live attach aborts
// inside the driver.
class LifeGuard : public Pin {
  public:
    explicit LifeGuard(jlong h) : Pin(h) {
        if (box_ != nullptr) box_->mu.lock();
    }

    ~LifeGuard() {
        if (box_ != nullptr) box_->mu.unlock();
    }

    LifeGuard(const LifeGuard &) = delete;
    LifeGuard &operator=(const LifeGuard &) = delete;
};

// Lowercase and trim the tier id, the backends compare it verbatim
inline std::string normEngine(const std::string &engine) {
    size_t begin = 0;
    size_t end = engine.size();
    const auto isSpace = [](unsigned char c) { return c != 0 && std::isspace(c) != 0; };
    while (begin < end && isSpace(static_cast<unsigned char>(engine[begin]))) begin++;
    while (end > begin && isSpace(static_cast<unsigned char>(engine[end - 1]))) end--;
    std::string out;
    for (size_t i = begin; i < end; i++) {
        out.push_back(static_cast<char>(std::tolower(static_cast<unsigned char>(engine[i]))));
    }
    return out;
}

// Routes one tier id onto its backend, the two GLES tiers share gl_scene
inline jlong openScene(const std::string &path, const std::string &engine, int fov, int dist,
                       int gridDiv) {
    const std::string tier = normEngine(engine);
    if (tier == "vulkan") {
        model_vk::Scene *s = model_vk::open(path, fov, dist, gridDiv);
        return asHandle(kBackendVk, s);
    }
    model_gl::Scene *s = model_gl::open(path, tier, fov, dist, gridDiv);
    return asHandle(kBackendGl, s);
}

} // namespace

extern "C" {

JNIEXPORT jlong JNICALL Java_b_ai_native_model_ModelGl_nativeOpen(JNIEnv *env, jobject, jstring path,
                                                                  jstring engine, jint fov,
                                                                  jint dist, jint gridDiv) {
    return openScene(jstr(env, path), jstr(env, engine), fov, dist, gridDiv);
}

JNIEXPORT void JNICALL Java_b_ai_native_model_ModelGl_nativeClose(JNIEnv *, jobject, jlong h) {
    // The entry is pulled out of the registry under the lock, an in flight call keeps its own
    // shared reference and finishes on a live scene
    std::shared_ptr<Handle> box;
    {
        std::lock_guard<std::mutex> lk(registryMu());
        auto it = registry().find(h);
        if (it == registry().end()) return;
        box = it->second;
        registry().erase(it);
    }
    // Waiting on the lifecycle lock lets a running attach finish before the pipeline is torn down
    std::lock_guard<std::mutex> one(box->mu);
    void *scene = box->scene.exchange(nullptr);
    if (scene == nullptr) return;
    // Only the pipeline goes away here, the scene object itself is freed by the deleter of the
    // owner once the last in flight call has dropped its pin
    if (box->backend == kBackendVk) {
        model_vk::detach(static_cast<model_vk::Scene *>(scene));
    } else {
        model_gl::detach(static_cast<model_gl::Scene *>(scene));
    }
}

JNIEXPORT jstring JNICALL Java_b_ai_native_model_ModelGl_nativeAttach(JNIEnv *env, jobject, jlong h,
                                                                     jobject surface, jint width,
                                                                     jint height) {
    LifeGuard call(h);
    Handle *box = call.get();
    if (box == nullptr) return back(env, "场景不可用");
    ANativeWindow *win = surface == nullptr ? nullptr : ANativeWindow_fromSurface(env, surface);
    std::string err;
    // Both backends take the same window arguments, only the driver differs
    const bool ok = box->backend == kBackendVk
                        ? model_vk::attach(static_cast<model_vk::Scene *>(box->sc()), win, width,
                                           height, err)
                        : model_gl::attach(static_cast<model_gl::Scene *>(box->sc()), win, width,
                                           height, err);
    // The scene keeps its own reference, the one taken from the surface is dropped here
    if (win != nullptr) ANativeWindow_release(win);
    return back(env, ok ? "" : err);
}

JNIEXPORT void JNICALL Java_b_ai_native_model_ModelGl_nativeDetach(JNIEnv *, jobject, jlong h) {
    LifeGuard call(h);
    Handle *box = call.get();
    if (box == nullptr) return;
    if (box->backend == kBackendVk) {
        model_vk::detach(static_cast<model_vk::Scene *>(box->sc()));
    } else {
        model_gl::detach(static_cast<model_gl::Scene *>(box->sc()));
    }
}

JNIEXPORT void JNICALL Java_b_ai_native_model_ModelGl_nativeResize(JNIEnv *, jobject, jlong h,
                                                                  jint w, jint hgt) {
    LifeGuard call(h);
    Handle *box = call.get();
    if (box == nullptr) return;
    if (box->backend == kBackendVk) {
        model_vk::resize(static_cast<model_vk::Scene *>(box->sc()), w, hgt);
    } else {
        model_gl::resize(static_cast<model_gl::Scene *>(box->sc()), w, hgt);
    }
}

JNIEXPORT void JNICALL Java_b_ai_native_model_ModelGl_nativeOrbit(JNIEnv *, jobject, jlong h,
                                                                 jfloat dx, jfloat dy) {
    Pin call(h);
    Handle *box = call.get();
    if (box == nullptr) return;
    if (box->backend == kBackendVk) {
        model_vk::orbit(static_cast<model_vk::Scene *>(box->sc()), dx, dy);
    } else {
        model_gl::orbit(static_cast<model_gl::Scene *>(box->sc()), dx, dy);
    }
}

JNIEXPORT void JNICALL Java_b_ai_native_model_ModelGl_nativeZoom(JNIEnv *, jobject, jlong h,
                                                                 jfloat scale) {
    Pin call(h);
    Handle *box = call.get();
    if (box == nullptr) return;
    if (box->backend == kBackendVk) {
        model_vk::zoom(static_cast<model_vk::Scene *>(box->sc()), scale);
    } else {
        model_gl::zoom(static_cast<model_gl::Scene *>(box->sc()), scale);
    }
}

JNIEXPORT void JNICALL Java_b_ai_native_model_ModelGl_nativeTools(JNIEnv *, jobject, jlong h,
                                                                 jboolean grid, jboolean axes,
                                                                 jboolean plane, jboolean wire,
                                                                 jboolean clip, jfloat clipPos,
                                                                 jfloat explode, jboolean flat,
                                                                 jint bg, jint gridDiv) {
    Pin call(h);
    Handle *box = call.get();
    if (box == nullptr) return;
    const bool g = grid == JNI_TRUE;
    const bool ax = axes == JNI_TRUE;
    const bool pl = plane == JNI_TRUE;
    const bool wi = wire == JNI_TRUE;
    const bool cl = clip == JNI_TRUE;
    const bool fl = flat == JNI_TRUE;
    if (box->backend == kBackendVk) {
        model_vk::tools(static_cast<model_vk::Scene *>(box->sc()), g, ax, pl, wi, cl, clipPos,
                        explode, fl, bg, gridDiv);
    } else {
        model_gl::tools(static_cast<model_gl::Scene *>(box->sc()), g, ax, pl, wi, cl, clipPos,
                        explode, fl, bg, gridDiv);
    }
}

JNIEXPORT void JNICALL Java_b_ai_native_model_ModelGl_nativeAnim(JNIEnv *, jobject, jlong h,
                                                                  jboolean play, jboolean loop,
                                                                  jfloat seek) {
    Pin call(h);
    Handle *box = call.get();
    if (box == nullptr) return;
    const bool pl = play == JNI_TRUE;
    const bool lp = loop == JNI_TRUE;
    if (box->backend == kBackendVk) {
        model_vk::anim(static_cast<model_vk::Scene *>(box->sc()), pl, lp, seek);
    } else {
        model_gl::anim(static_cast<model_gl::Scene *>(box->sc()), pl, lp, seek);
    }
}

JNIEXPORT jstring JNICALL Java_b_ai_native_model_ModelGl_nativeAnimInfo(JNIEnv *env, jobject,
                                                                        jlong h) {
    // A polled readout, the pin stays lock free and a closed handle answers with an empty clip
    Pin call(h);
    Handle *box = call.get();
    if (box == nullptr) return back(env, "{\"clips\":0,\"name\":\"\",\"duration\":0,\"time\":0,\"playing\":false}");
    const std::string json = box->backend == kBackendVk
                                 ? model_vk::animInfo(static_cast<model_vk::Scene *>(box->sc()))
                                 : model_gl::animInfo(static_cast<model_gl::Scene *>(box->sc()));
    return back(env, json);
}

JNIEXPORT void JNICALL Java_b_ai_native_model_ModelGl_nativeReset(JNIEnv *, jobject, jlong h) {
    Pin call(h);
    Handle *box = call.get();
    if (box == nullptr) return;
    if (box->backend == kBackendVk) {
        model_vk::reset(static_cast<model_vk::Scene *>(box->sc()));
    } else {
        model_gl::reset(static_cast<model_gl::Scene *>(box->sc()));
    }
}

JNIEXPORT jstring JNICALL Java_b_ai_native_model_ModelGl_nativeInfo(JNIEnv *env, jobject, jlong h) {
    Pin call(h);
    Handle *box = call.get();
    if (box == nullptr) return back(env, "");
    const std::string json = box->backend == kBackendVk
                                 ? model_vk::info(static_cast<model_vk::Scene *>(box->sc()))
                                 : model_gl::info(static_cast<model_gl::Scene *>(box->sc()));
    return back(env, json);
}
JNIEXPORT jstring JNICALL Java_b_ai_native_model_ModelGl_nativeStats(JNIEnv *env, jobject, jlong h) {
    // A polled readout, so the pin stays lock free and a closed handle answers with zeros
    Pin call(h);
    Handle *box = call.get();
    if (box == nullptr) return back(env, "{\"yaw\":0,\"pitch\":0,\"dist\":0,\"frames\":0}");
    const std::string json = box->backend == kBackendVk
                                 ? model_vk::stats(static_cast<model_vk::Scene *>(box->sc()))
                                 : model_gl::stats(static_cast<model_gl::Scene *>(box->sc()));
    return back(env, json);
}

} // extern "C"