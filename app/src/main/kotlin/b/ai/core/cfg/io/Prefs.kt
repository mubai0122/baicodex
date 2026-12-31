/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:05
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.core.cfg.io

import android.content.Context
import android.os.Build
import b.ai.BuildConfig
import b.ai.core.data.io.backup.BackupCrypt
import b.ai.core.data.io.store.Layout
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec
import org.json.JSONArray
import org.json.JSONObject

class Prefs internal constructor(private val ctx: Context, val name: String) {
    companion object {

        const val MAIN = "bai_cfg"

        const val SHARDS = 8

        private const val MAGIC = "bcxprefs"
        private const val VER = 1
        private const val NONCE = 12
        private const val TAG_BITS = 128

        private const val DONE = ".done"
        private val libs = HashMap<String, Prefs>()

        @JvmStatic
        fun get(ctx: Context, name: String = MAIN): Prefs =
            synchronized(libs) {
                libs.getOrPut(name) {
                    val app = ctx.applicationContext ?: ctx
                    Prefs(app, name)
                }
            }

        @JvmStatic fun reset() = synchronized(libs) { libs.clear() }

        @JvmStatic
        fun flushAll() {
            val all = synchronized(libs) { libs.values.toList() }
            all.forEach { runCatching { it.flush() } }
        }
    }

    private val dir = File(Layout.dir(ctx, Layout.PREFS), name)
    private val map = HashMap<String, Any>()

    private val loaded = HashSet<Int>()

    private val dirty = HashSet<Int>()
    private val lock = Any()
    private val queued = AtomicBoolean(false)
    private val io = Executors.newSingleThreadExecutor { r ->
        Thread(r, "prefs-io").apply { isDaemon = true }
    }

    private val key: ByteArray by lazy {
        MessageDigest.getInstance("SHA-256")
            .digest(("baicodex-prefs|" + BuildConfig.BAI_BK_KEY).toByteArray())
    }

    private val legacyKeys: List<ByteArray> by lazy {
        BackupCrypt.LEGACY_KEYS.map {
            MessageDigest.getInstance("SHA-256").digest(("baicodex-prefs|" + it).toByteArray())
        }
    }

    init {
        migrate()
    }

    private fun migrate() {
        synchronized(lock) {
            if (loaded.isNotEmpty()) return

            if (File(dir, DONE).isFile) return

            val legacy = File(dir.parentFile, "$name.json")
            if (legacy.isFile) {
                runCatching {
                    val o = JSONObject(legacy.readText())
                    o.keys().forEach { k -> dec(o.getString(k))?.let { v -> map[k] = v } }
                    loaded.addAll(0 until SHARDS)
                    dirty.addAll(0 until SHARDS)
                    writeDirty()
                    legacy.delete()
                    markDone()
                }
                    .onFailure { android.util.Log.w("Prefs", "老 json 迁不动 $name：" + it.message) }
                android.util.Log.w("Prefs", "$name 已从老单文件迁到分片：${map.size} 个键")
                return
            }

            importFromSp()
            markDone()
        }
    }

    private fun markDone() = runCatching { File(dir, DONE).writeText(VER.toString()) }

    private fun shardOf(k: String): Int = Math.floorMod(k.hashCode(), SHARDS)

    private fun shardFile(s: Int): File = File(dir, "$s.json")

    private fun ensure(s: Int) {
        if (s in loaded) return
        loaded.add(s)
        val f = shardFile(s)
        if (!f.isFile) return
        var o = runCatching { unseal(f, key) }.getOrNull()
        var legacy = false
        if (o == null) {

            for (k in legacyKeys) {
                o = runCatching { unseal(f, k) }.getOrNull()
                if (o != null) break
            }
            legacy = o != null
            if (legacy) android.util.Log.w("Prefs", "分片 ${f.name} 用历史密钥解开，按新密钥重写")
        }
        if (o == null) {
            android.util.Log.w("Prefs", "分片读不出 ${f.name}（密钥换过或文件损坏）")
            return
        }
        o.keys().forEach { k -> dec(o.getString(k))?.let { v -> map[k] = v } }

        if (legacy) {
            dirty.add(s)
            writeDirty()
        }
    }

    fun getString(key: String, def: String?): String? =
        synchronized(lock) {
            ensure(shardOf(key))
            when (val v = map[key]) {
                is String -> v
                null -> def
                else -> v.toString()
            }
        }

    fun getInt(key: String, def: Int): Int =
        synchronized(lock) {
            ensure(shardOf(key))
            (map[key] as? Number)?.toInt() ?: def
        }

    fun getLong(key: String, def: Long): Long =
        synchronized(lock) {
            ensure(shardOf(key))
            (map[key] as? Number)?.toLong() ?: def
        }

    fun getFloat(key: String, def: Float): Float =
        synchronized(lock) {
            ensure(shardOf(key))
            (map[key] as? Number)?.toFloat() ?: def
        }

    fun getBoolean(key: String, def: Boolean): Boolean =
        synchronized(lock) {
            ensure(shardOf(key))
            map[key] as? Boolean ?: def
        }

    fun getStringSet(key: String, def: Set<String>?): Set<String>? =
        synchronized(lock) {
            ensure(shardOf(key))
            @Suppress("UNCHECKED_CAST")
            map[key] as? Set<String> ?: def
        }

    fun all(): Map<String, Any?> =
        synchronized(lock) {
            (0 until SHARDS).forEach { ensure(it) }
            HashMap(map)
        }

    fun contains(key: String): Boolean =
        synchronized(lock) {
            ensure(shardOf(key))
            map.containsKey(key)
        }

    fun edit(): Ed = Ed()

    inner class Ed {
        private val puts = LinkedHashMap<String, Any?>()
        private val rms = ArrayList<String>()
        private var clr = false

        fun putString(k: String, v: String?): Ed = apply { puts[k] = v }

        fun putInt(k: String, v: Int): Ed = apply { puts[k] = v }

        fun putLong(k: String, v: Long): Ed = apply { puts[k] = v }

        fun putFloat(k: String, v: Float): Ed = apply { puts[k] = v }

        fun putBoolean(k: String, v: Boolean): Ed = apply { puts[k] = v }

        fun putStringSet(k: String, v: Set<String>?): Ed = apply { puts[k] = v }

        fun remove(k: String): Ed = apply { rms.add(k) }

        fun clear(): Ed = apply { clr = true }

        fun apply() {
            merge()
            schedule()
        }

        fun commit(): Boolean {
            merge()
            writeDirty()
            return true
        }

        private fun merge() =
            synchronized(lock) {
                if (clr) {
                    map.clear()
                    loaded.addAll(0 until SHARDS)
                    dirty.addAll(0 until SHARDS)
                }
                rms.forEach {
                    val s = shardOf(it)
                    ensure(s)
                    map.remove(it)
                    dirty.add(s)
                }
                puts.forEach { (k, v) ->
                    val s = shardOf(k)
                    ensure(s)
                    if (v == null) map.remove(k) else map[k] = v
                    dirty.add(s)
                }
            }
    }

    fun flush() {
        writeDirty()
    }

    private fun schedule() {
        if (!queued.compareAndSet(false, true)) return
        io.execute {
            runCatching { Thread.sleep(250) }
            queued.set(false)
            writeDirty()
        }
    }

    private fun writeDirty() =
        synchronized(lock) {
            if (dirty.isEmpty()) return
            val shards = HashSet(dirty)
            dirty.clear()
            shards.forEach { s ->
                runCatching {
                    val o = JSONObject()
                    map.forEach { (k, v) -> if (shardOf(k) == s) o.put(k, enc(v)) }
                    seal(s, o)
                }
                    .onFailure { android.util.Log.e("Prefs", "落盘失败 $name/$s：" + it.message) }
            }
        }

    private fun seal(s: Int, o: JSONObject) {
        dir.mkdirs()
        val target = shardFile(s)
        val tmp = File(dir, "$s.tmp")
        val nonce = ByteArray(NONCE).also { SecureRandom().nextBytes(it) }
        val head = MAGIC.toByteArray(Charsets.US_ASCII) + byteArrayOf(VER.toByte())
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(TAG_BITS, nonce))
        c.updateAAD(head)
        tmp.outputStream().use { out ->
            out.write(head)
            out.write(nonce)
            out.write(c.doFinal(o.toString().toByteArray()))
        }
        if (!replace(tmp, target)) throw IllegalStateException("替换写不动")
    }

    private fun unseal(f: File, k: ByteArray): JSONObject? {
        val raw = f.readBytes()
        val skip = MAGIC.length + 1 + NONCE
        if (raw.size <= skip) return null
        if (String(raw, 0, MAGIC.length, Charsets.US_ASCII) != MAGIC) return null
        if (raw[MAGIC.length].toInt() != VER) return null
        val head = raw.copyOfRange(0, MAGIC.length + 1)
        val nonce = raw.copyOfRange(MAGIC.length + 1, skip)
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.DECRYPT_MODE, SecretKeySpec(k, "AES"), GCMParameterSpec(TAG_BITS, nonce))
        c.updateAAD(head)
        return JSONObject(String(c.doFinal(raw, skip, raw.size - skip), Charsets.UTF_8))
    }

    private fun replace(from: File, to: File): Boolean {
        if (Build.VERSION.SDK_INT >= 26) {
            val ok = runCatching {
                Files.move(
                    from.toPath(),
                    to.toPath(),
                    StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE,
                )
            }
                .isSuccess
            if (ok) return true
        }
        runCatching { to.delete() }
        return from.renameTo(to)
    }

    fun importFromSp() {
        runCatching {
            val sp = ctx.getSharedPreferences(name, Context.MODE_PRIVATE)
            val old = sp.all
            if (old.isEmpty()) return@runCatching
            synchronized(lock) {
                map.clear()
                old.forEach { (k, v) -> if (v != null) map[k] = v }
                loaded.addAll(0 until SHARDS)
                dirty.addAll(0 until SHARDS)
            }
            writeDirty()
            android.util.Log.w("Prefs", "已从 SharedPreferences 导入 $name：${old.size} 个键")
        }
            .onFailure { android.util.Log.w("Prefs", "老库导入失败 $name：" + it.message) }
    }

    private fun enc(v: Any?): String =
        when (v) {
            is Boolean -> "b:$v"
            is Int -> "i:$v"
            is Long -> "l:$v"
            is Float -> "f:$v"
            is Set<*> -> "a:" + JSONArray(v.toList()).toString()
            else -> "s:" + (v as? String ?: v.toString())
        }

    private fun dec(s: String): Any? {
        if (s.length < 2) return null
        val body = s.substring(2)
        return when (s[0]) {
            'b' -> body.toBoolean()
            'i' -> body.toIntOrNull()
            'l' -> body.toLongOrNull()
            'f' -> body.toFloatOrNull()
            'a' -> runCatching {
                    val a = JSONArray(body)
                    val set = HashSet<String>()
                    for (i in 0 until a.length()) set.add(a.getString(i))
                    set as Set<String>
                }
                    .getOrNull()
            else -> body
        }
    }
}
