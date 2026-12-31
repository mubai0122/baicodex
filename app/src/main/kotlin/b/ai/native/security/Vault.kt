/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:15
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.native.security

import b.ai.App
import b.ai.core.data.io.store.Layout
import java.io.File
import org.json.JSONObject

object Vault {
    const val DIR = b.ai.core.data.io.store.Layout.CFG
    private const val OLD = "configs"
    const val API = "apikeys.baicodex"
    const val USER = "usertokens.baicodex"
    const val SECRET = "secrets.baicodex"
    const val PLACE = "places.baicodex"
    const val SSH = "ssh.baicodex"
    const val MASK = "maskrules.baicodex"
    const val SUM = "sums.baicodex"
    val buckets = listOf(API, USER, SECRET, PLACE, SSH, MASK, SUM)
    private val cache = HashMap<String, HashMap<String, String>>()
    private val loaded = HashSet<String>()
    private val locked = HashSet<String>()
    private val pending = HashSet<String>()
    private val ok: Boolean by lazy { runCatching { System.loadLibrary("baicodex") }.isSuccess }

    private fun path(f: String): String {
        val d = File(File(App.self.filesDir, DIR), f)
        if (!d.isFile) {
            val old = File(File(App.self.filesDir, OLD), f)
            if (old.isFile)
                runCatching {
                    d.parentFile?.mkdirs()
                    if (!old.renameTo(d)) old.copyTo(d, overwrite = false)
                }
        }
        return d.absolutePath
    }

    fun get(key: String, file: String = API): String {
        ensure(file)
        return cache[file]?.get(key).orEmpty()
    }

    var lastError: String = ""
        private set

    fun locked(file: String = API): Boolean {
        ensure(file)
        return file in locked
    }

    fun put(key: String, value: String, file: String = API): Boolean {
        if (file in pending && b.ai.native.security.Guard.retry()) {
            pending.remove(file)
            loaded.remove(file)
        }
        ensure(file)
        if (file in pending) {
            lastError = "数据保障这次没解锁成功，凭据没法读也没法写：请到 设置-隐私与安全 看数据保障状态，解锁后再填"
            return false
        }
        var note = ""
        if (file in locked) {
            note = archive(file)
            if (b.ai.native.security.Guard.on && b.ai.native.security.Guard.unrecoverable()) {
                b.ai.native.security.Guard.reset()
                note += "；数据保障已自动关闭（本机已取不到设备密钥），可在设置里重新开启"
            }
        }
        val m = cache.getOrPut(file) { HashMap() }
        if (value.isEmpty()) m.remove(key) else m[key] = value
        val wrote = flush(file)
        if (wrote && note.isNotEmpty()) lastError = note
        return wrote
    }

    private fun archive(file: String): String {
        val f = File(path(file))
        val bak = File(f.parentFile, "${f.name}.stale-${System.currentTimeMillis() / 1000}")
        runCatching {
            if (f.isFile) {
                if (!f.renameTo(bak)) {
                    f.copyTo(bak, overwrite = true)
                    f.delete()
                }
            }
        }
        cache.remove(file)
        locked.remove(file)
        loaded.remove(file)
        pending.remove(file)
        ensure(file)
        return "旧凭据库与当前密钥对不上，已归档为 ${bak.name}，请重新填一次 API Key（旧密文保留在 files/data/configs/ 里可随时找回）"
    }

    fun snapshot(file: String = API): Map<String, String> {
        ensure(file)
        return HashMap(cache[file].orEmpty())
    }

    fun adopt(legacy: Map<String, String>, file: String = API): Int {
        ensure(file)
        if (file in locked) return 0
        val m = cache.getOrPut(file) { HashMap() }
        var n = 0
        legacy.forEach { (k, v) ->
            if (v.isNotBlank() && m[k] != v) {
                m[k] = v
                n++
            }
        }
        if (n > 0) flush(file)
        return n
    }

    fun writable(file: String = API): Boolean {
        ensure(file)
        return file !in locked && file !in pending
    }

    fun fingerprint(): String = if (ok) runCatching { nativeFingerprint() }.getOrDefault("") else ""

    @Synchronized
    fun reload() {
        cache.clear()
        loaded.clear()
        locked.clear()
        pending.clear()
    }

    @Synchronized
    private fun ensure(file: String) {
        if (!loaded.add(file)) return
        if (!ok) {
            locked.add(file)
            return
        }
        val p = path(file)
        var raw = runCatching { nativeLoad(p) }.getOrDefault("")
        if (raw.isBlank() && File(p).isFile) {
            val notUnlocked = b.ai.native.security.Guard.on && !b.ai.native.security.Guard.ready
            if (notUnlocked) {
                if (b.ai.native.security.Guard.retry())
                    raw = runCatching { nativeLoad(p) }.getOrDefault("")
                if (raw.isBlank()) {
                    if (b.ai.native.security.Guard.unrecoverable()) {
                        locked.add(file)
                    } else {
                        pending.add(file)
                        loaded.remove(file)
                    }
                    return
                }
            } else {
                locked.add(file)
                return
            }
        }
        if (raw.isBlank()) return
        pending.remove(file)
        val o = runCatching { JSONObject(raw) }.getOrNull() ?: return
        val m = cache.getOrPut(file) { HashMap() }
        o.keys().forEach { k ->
            val v = o.optString(k)
            if (v.isNotEmpty()) m[k] = v
        }
    }

    @Synchronized
    private fun flush(file: String): Boolean {
        if (!ok) {
            lastError = "加密库没加载起来（libbaicodex），凭据没落盘"
            return false
        }
        if (file in locked) return false
        if (file in pending) {
            lastError = "数据保障还没解锁，凭据没落盘"
            return false
        }
        runCatching { File(App.self.filesDir, DIR).mkdirs() }
        val o = JSONObject()
        cache[file].orEmpty().forEach { (k, v) -> if (v.isNotEmpty()) o.put(k, v) }
        val okSave = runCatching { nativeSave(path(file), o.toString()) }.getOrDefault(false)
        lastError = if (okSave) "" else "凭据没写进 ${path(file)}（目录不可写或加密失败）"
        return okSave
    }

    @Synchronized
    fun loadAll(): Int {
        var n = 0
        buckets.forEach { f ->
            ensure(f)
            if (f in loaded) n++
        }
        return n
    }

    @Synchronized
    fun flushAll(): Int {
        var n = 0
        buckets.forEach { f ->
            if (f !in loaded || f in locked) return@forEach
            if (cache[f].isNullOrEmpty() && !File(path(f)).isFile) return@forEach
            flush(f)
            n++
        }
        return n
    }

    @Synchronized
    fun rewriteAll(): Int {
        loadAll()
        return flushAll()
    }

    @Synchronized
    fun wipeAll() {
        buckets.forEach { f ->
            runCatching { File(path(f)).delete() }
            cache.remove(f)
            loaded.remove(f)
            locked.remove(f)
            pending.remove(f)
        }
    }

    private external fun nativeSave(path: String, text: String): Boolean

    private external fun nativeLoad(path: String): String

    private external fun nativeFingerprint(): String
}
