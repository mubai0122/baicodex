/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:11
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.device.fs

import android.content.Context
import b.ai.R
import b.ai.core.cfg.app.Cfg
import b.ai.core.cfg.io.Paths
import b.ai.core.data.db.Repo
import b.ai.device.sys.probe.Router
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import org.json.JSONArray
import org.json.JSONObject

object Workspace {
    const val INDEX = "workspace.json"

    private const val MAX_FILES = 2000
    private const val MAX_DEPTH = 6
    private const val TREE_CHARS = 4000
    private const val TREE_TTL = 180_000L
    private const val SCAN_TTL = 120_000L
    private const val SCAN_PAR = 4
    private const val ALL_TTL = 60_000L
    private const val STAT_MAX_FILES = 20_000

    private val SKIP =
        setOf(
            ".git",
            ".gradle",
            "build",
            ".idea",
            "node_modules",
            "__pycache__",
            ".cxx",
            "dist",
            ".kotlin",
        )

    private fun sq(s: String) = "'" + s.replace("'", "'\\''") + "'"

    @Volatile
    var sid: String? = null
        private set

    fun attachSession(id: String?) {
        sid = id
        cachedTree = null
        cachedScan = null
        cachedAll = null
    }

    private fun stored(): String = Cfg.sessionWorkspace.trim()

    fun defaultWs(): String {
        val cur = Cfg.defaultWorkspace.trim().trimEnd('/')
        if (cur.isNotEmpty() && File(cur).isDirectory) return cur
        val dir = Paths.defaultWorkspace()
        Cfg.defaultWorkspace = dir.absolutePath
        return dir.absolutePath
    }

    fun perSession(): Boolean = Cfg.autoBindWorkspace

    private fun usable(raw: String): String? {
        val p = raw.trim().trimEnd('/')
        if (p.isEmpty()) return null
        return if (File(p).isDirectory) p else null
    }

    private fun assign(): String {
        val id = sid ?: return ""
        val dir = Paths.newDir()
        Cfg.sessionWorkspace = dir.absolutePath
        Cfg.sessionWsManual = false
        runCatching { Repo.setWorkspace(id, dir.absolutePath) }
        cachedTree = null
        cachedScan = null
        cachedAll = null
        return dir.absolutePath
    }

    fun path(): String {
        val cur = stored()
        if (cur.isNotEmpty()) return cur
        val claimed = claimOld()
        if (claimed.isNotEmpty()) return claimed
        return if (Cfg.autoBindWorkspace) "" else defaultWs()
    }

    private fun claimOld(): String {
        if (Cfg.wsMigrated) return ""
        val old = Cfg.workspace.trim().trimEnd('/')
        if (old.isEmpty()) {
            Cfg.wsMigrated = true
            return ""
        }
        val id = sid ?: return ""
        Cfg.wsMigrated = true
        Cfg.workspace = ""
        val hit = usable(old) ?: return ""
        Cfg.sessionWorkspace = hit
        Cfg.sessionWsManual = true
        runCatching { Repo.setWorkspace(id, hit) }
        cachedTree = null
        cachedScan = null
        cachedAll = null
        return hit
    }

    fun newSessionWorkspace(): String {
        Cfg.sessionWorkspace = ""
        Cfg.sessionWsManual = false
        cachedTree = null
        cachedScan = null
        cachedAll = null
        if (!Cfg.autoBindWorkspace) return defaultWs()
        return assign()
    }

    fun invalidate() {
        cachedTree = null
        cachedScan = null
        cachedAll = null
    }

    fun isAutoDir(p: String): Boolean {
        val n = File(p.trimEnd('/')).name
        return HASH.matches(n) || n == Paths.WSDEF
    }

    fun custom(): Boolean = Cfg.sessionWsManual && stored().isNotEmpty()

    fun bound(): Boolean = path().isNotEmpty()

    fun name(): String = path().substringAfterLast('/').ifBlank { path() }

    private fun root(): File = File(path())

    fun exists(): Boolean = bound() && root().isDirectory

    fun ensure(): Boolean =
        bound() &&
            runCatching {
                    val f = root()
                    f.isDirectory || f.mkdirs()
                }
                .getOrDefault(false)

    fun resolve(raw: String): String {
        val p = raw.trim().trim('"').trim('\'')
        if (p.startsWith("/")) return Router.normalize(p)
        val rel = p.removePrefix("./")
        val base = path()
        if (base.isEmpty()) return Router.normalize(rel)
        return Router.normalize(if (rel.isEmpty()) base else "$base/$rel")
    }

    fun wrap(cmd: String): String {
        if (cmd.isBlank()) return cmd
        if (!exists()) return cmd
        return "cd " + sq(path()) + " && " + cmd
    }

    data class Entry(val rel: String, val size: Long, val dir: Boolean, val mtime: Long)

    fun scan(force: Boolean = false): List<Entry> {
        if (!ensure()) return emptyList()
        val key = root().absolutePath
        val now = System.currentTimeMillis()
        if (!force)
            cachedScan?.let { if (it.first == key && now - it.second < SCAN_TTL) return it.third }
        val out = ArrayList<Entry>()
        val budget = AtomicInteger(MAX_FILES)
        runBlocking(Dispatchers.IO) { walkPar(root(), "", 1, out, budget, Semaphore(SCAN_PAR)) }
        val list = out.sortedBy { it.rel }
        cachedScan = Triple(key, now, list)
        return list
    }

    private suspend fun walkPar(
        dir: File,
        prefix: String,
        depth: Int,
        out: MutableList<Entry>,
        budget: AtomicInteger,
        sem: Semaphore,
    ) {
        if (depth > MAX_DEPTH || budget.get() <= 0) return
        val kids =
            sem.withPermit {
                runCatching { dir.listFiles()?.sortedBy { it.name.lowercase() } }.getOrNull()
            } ?: return
        val subs = ArrayList<Triple<File, String, Int>>()
        for (f in kids) {
            if (budget.get() <= 0) break
            val rel = if (prefix.isEmpty()) f.name else "$prefix/${f.name}"
            if (f.isDirectory) {
                if (f.name in SKIP) continue
                budget.decrementAndGet()
                synchronized(out) { out.add(Entry(rel, 0L, true, f.lastModified())) }
                subs.add(Triple(f, rel, depth + 1))
            } else {
                budget.decrementAndGet()
                synchronized(out) { out.add(Entry(rel, f.length(), false, f.lastModified())) }
            }
        }
        if (subs.isEmpty()) return
        coroutineScope {
            subs.forEach { (d, p, dp) -> launch { walkPar(d, p, dp, out, budget, sem) } }
        }
    }

    fun index(): Int {
        val list = scan()
        if (list.isEmpty()) return 0
        val files = JSONArray()
        val dirs = JSONArray()
        var bytes = 0L
        list.forEach { e ->
            if (e.dir) {
                dirs.put(e.rel)
            } else {
                files.put(JSONObject().put("p", e.rel).put("s", e.size).put("t", e.mtime / 1000))
                bytes += e.size
            }
        }
        val o =
            JSONObject()
                .put("root", path())
                .put("name", name())
                .put("scanned_at", System.currentTimeMillis() / 1000)
                .put("files", files.length())
                .put("dirs", dirs.length())
                .put("bytes", bytes)
                .put("skip_dirs", JSONArray(SKIP.toList()))
                .put("file_list", files)
                .put("dir_list", dirs)
        runCatching { File(path(), INDEX).writeText(o.toString(2)) }
        cachedTree = null
        cachedScan = null
        cachedAll = null
        return list.size
    }

    fun warmIndex() {
        val p = stored()
        if (p.isEmpty()) return
        if (File(p, INDEX).isFile) return
        Thread {
            runCatching { index() }
        }
            .start()
    }

    @Volatile private var cachedTree: Pair<Long, String>? = null

    @Volatile private var cachedScan: Triple<String, Long, List<Entry>>? = null

    @Volatile private var cachedAll: Pair<Long, List<WsInfo>>? = null

    private val statCache = ConcurrentHashMap<String, Triple<Long, Int, Long>>()

    fun tree(): String {
        if (!bound()) return ""
        val now = System.currentTimeMillis()
        cachedTree?.let { if (now - it.first < TREE_TTL) return it.second }
        val r = root()
        if (!r.isDirectory) return ""
        val sb = StringBuilder()
        walkTree(r, "", 1, sb)
        val text = if (sb.length > TREE_CHARS) sb.substring(0, TREE_CHARS) else sb.toString()
        cachedTree = now to text
        return text
    }

    private fun walkTree(dir: File, prefix: String, depth: Int, sb: StringBuilder) {
        if (depth > 3 || sb.length > TREE_CHARS) return
        val kids =
            runCatching { dir.listFiles()?.sortedBy { it.name.lowercase() } }.getOrNull() ?: return
        kids.take(40).forEachIndexed { i, f ->
            if (sb.length > TREE_CHARS) return
            val last = i == kids.lastIndex || i == 39
            sb.append(prefix).append(if (last) "└─ " else "├─ ").append(f.name)
            if (f.isDirectory) {
                sb.append('/')
            } else {
                sb.append(" (").append(human(f.length())).append(')')
            }
            sb.append('\n')
            if (f.isDirectory && f.name !in SKIP) {
                walkTree(f, prefix + if (last) "   " else "│  ", depth + 1, sb)
            }
        }
    }

    fun human(n: Long): String =
        when {
            n >= 1L shl 20 -> String.format("%.1fM", n / 1048576.0)
            n >= 1L shl 10 -> "${n / 1024}K"
            else -> "${n}B"
        }

    fun bind(raw: String): Boolean {
        val abs = Router.normalize(raw.trim()).trimEnd('/')
        if (abs.isBlank() || abs == "/sdcard" || abs == Paths.base().absolutePath) return false
        val f = File(abs)
        if (!f.isDirectory && !f.mkdirs()) return false
        Cfg.workspace = ""
        Cfg.sessionWorkspace = abs
        Cfg.sessionWsManual = true
        sid?.let { s -> runCatching { Repo.setWorkspace(s, abs) } }
        cachedTree = null
        cachedScan = null
        cachedAll = null
        index()
        return true
    }

    fun unbind() {
        Cfg.workspace = ""
        Cfg.sessionWorkspace = ""
        Cfg.sessionWsManual = false
        sid?.let { s -> runCatching { Repo.setWorkspace(s, "") } }
        cachedTree = null
        cachedScan = null
        cachedAll = null
    }

    fun quickPicks(): List<Pair<String, String>> =
        listOf(
            "当前工作区" to path().ifBlank { Paths.base().absolutePath },
            "数据根" to Paths.base().absolutePath,
            "下载" to Router.normalize("/sdcard/Download"),
            "文档" to Router.normalize("/sdcard/Documents"),
        )

    fun filesForMention(): List<String> = scan().filter { !it.dir }.map { it.rel }.take(300)

    private val HASH = Regex("^[0-9a-f]{4}(-[0-9a-f]{4}){5}$")

    data class WsInfo(
        val path: String,
        val name: String,
        val files: Int,
        val bytes: Long,
        val sessions: List<String>,
        val current: Boolean,
        val exists: Boolean,
    ) {
        val unbound: Boolean
            get() = sessions.isEmpty()

        val isDefault: Boolean
            get() = path == runCatching { Paths.defaultWorkspace().absolutePath }.getOrDefault("")
    }

    fun legacyDirs(): List<File> = runCatching {
        Paths.ensure()
            .listFiles()
            ?.filter { it.isDirectory && HASH.matches(it.name) }
            ?.sortedBy { it.lastModified() }
            .orEmpty()
    }
        .getOrDefault(emptyList())

    private fun stat(f: File): Pair<Int, Long> {
        val key = f.absolutePath
        val m = runCatching { f.lastModified() }.getOrDefault(0L)
        statCache[key]?.let { c -> if (c.first == m) return c.second to c.third }
        indexStat(f)?.let { (n, b) ->
            statCache[key] = Triple(m, n, b)
            return n to b
        }
        var files = 0
        var bytes = 0L
        runCatching {
            val stack = ArrayDeque<File>()
            stack.add(f)
            var guard = 0
            while (stack.isNotEmpty() && guard++ < 4000 && files < STAT_MAX_FILES) {
                val d = stack.removeFirst()
                d.listFiles()?.forEach { k ->
                    if (k.isDirectory) {
                        if (k.name !in SKIP) stack.add(k)
                    } else {
                        files++
                        bytes += k.length()
                    }
                }
            }
        }
        statCache[key] = Triple(m, files, bytes)
        return files to bytes
    }

    private fun indexStat(f: File): Pair<Int, Long>? = runCatching {
        val idx = File(f, INDEX)
        if (!idx.isFile) {
            null
        } else {
            val head =
                idx.inputStream().use { ins ->
                    val buf = ByteArray(1024)
                    val n = ins.read(buf)
                    if (n <= 0) "" else String(buf, 0, n, Charsets.UTF_8)
                }
            val files =
                Regex("\"files\"\\s*:\\s*(\\d+)").find(head)?.groupValues?.get(1)?.toIntOrNull()
            val bytes =
                Regex("\"bytes\"\\s*:\\s*(\\d+)").find(head)?.groupValues?.get(1)?.toLongOrNull()
            if (files == null || bytes == null) null else files to bytes
        }
    }
        .getOrNull()

    fun migrate(onStep: (Int, Int, String, Int, Long) -> Unit): String? {
        val olds = legacyDirs()
        if (olds.isEmpty()) return "none"
        val root = Paths.workspaceRoot()
        for ((i, src) in olds.withIndex()) {
            val (files, bytes) = stat(src)
            onStep(i + 1, olds.size, src.name, files, bytes)
            val dst = File(root, src.name)
            if (dst.exists()) continue
            val moved = runCatching { src.renameTo(dst) }.getOrDefault(false)
            if (!moved) {
                val ok = runCatching {
                    src.copyRecursively(dst, overwrite = true)
                    src.deleteRecursively()
                }
                    .getOrDefault(false)
                if (!ok) return "copy:${src.name}"
            }
            val nb = dst.absolutePath
            val ob = src.absolutePath
            runCatching { Repo.remapWorkspace(ob, nb) }
            if (Cfg.workspace.trim().trimEnd('/') == ob) Cfg.workspace = nb
            if (Cfg.defaultWorkspace.trim().trimEnd('/') == ob) Cfg.defaultWorkspace = nb
            if (Cfg.sessionWorkspace.trim().trimEnd('/') == ob) Cfg.sessionWorkspace = nb
        }
        cachedTree = null
        cachedScan = null
        cachedAll = null
        return null
    }

    fun listAll(force: Boolean = false): List<WsInfo> {
        val now = System.currentTimeMillis()
        if (!force) cachedAll?.let { if (now - it.first < ALL_TTL) return it.second }
        val bind = runCatching { Repo.workspaceBindings() }.getOrDefault(emptyMap())
        val paths = LinkedHashSet<String>()
        runCatching {
            Paths.workspaceRoot()
                .listFiles()
                ?.filter { it.isDirectory }
                ?.forEach { paths.add(it.absolutePath) }
        }
        legacyDirs().forEach { paths.add(it.absolutePath) }
        bind.keys.forEach { paths.add(it) }
        val fixed = Cfg.workspace.trim().trimEnd('/')
        if (fixed.isNotEmpty()) paths.add(fixed)
        val cur = path()
        val list =
            paths
                .map { p ->
                    val f = File(p)
                    val (files, bytes) = if (f.isDirectory) stat(f) else 0 to 0L
                    WsInfo(
                        path = p,
                        name = f.name,
                        files = files,
                        bytes = bytes,
                        sessions = bind[p].orEmpty(),
                        current = p == cur,
                        exists = f.isDirectory,
                    )
                }
                .sortedWith(
                    compareByDescending<WsInfo> { it.isDefault }
                        .thenByDescending { it.current }
                        .thenByDescending { it.files },
                )
        cachedAll = now to list
        return list
    }

    fun delete(c: Context, path: String): String? {
        val abs = Router.normalize(path.trim()).trimEnd('/')
        if (abs.isBlank() || abs == Paths.base().absolutePath)
            return c.getString(R.string.ws_del_root)
        if (abs == Paths.defaultWorkspace().absolutePath)
            return c.getString(R.string.ws_del_default)
        val f = File(abs)
        if (!f.isDirectory) return c.getString(R.string.ws_del_gone)
        if (abs == this.path()) return c.getString(R.string.ws_del_inuse)
        val bind = runCatching { Repo.workspaceBindings() }.getOrDefault(emptyMap())
        if (bind.containsKey(abs)) return c.getString(R.string.ws_del_bound)
        val ok = runCatching { f.deleteRecursively() }.getOrDefault(false)
        if (!ok) return c.getString(R.string.ws_del_fail)
        statCache.remove(abs)
        cachedTree = null
        cachedScan = null
        cachedAll = null
        return null
    }

    fun purgeUnused(c: Context, onStep: (Int, Int, String) -> Unit): Triple<Int, Long, Int> {
        val def = Paths.defaultWorkspace().absolutePath
        val base = Paths.base().absolutePath
        val cur = runCatching { path() }.getOrDefault("")
        val bindAll = runCatching { Repo.workspaceBindings() }.getOrDefault(emptyMap())
        val batch =
            listAll(true).filter { it.unbound && !it.current && it.exists && it.path != def }
        var ok = 0
        var bytes = 0L
        var bad = 0
        batch.forEachIndexed { i, w ->
            onStep(i + 1, batch.size, w.name)
            val abs = Router.normalize(w.path.trim()).trimEnd('/')
            val err =
                when {
                    abs.isBlank() || abs == base -> c.getString(R.string.ws_del_root)
                    abs == def -> c.getString(R.string.ws_del_default)
                    abs == cur -> c.getString(R.string.ws_del_inuse)
                    bindAll.containsKey(abs) -> c.getString(R.string.ws_del_bound)
                    !File(abs).isDirectory -> c.getString(R.string.ws_del_gone)
                    !runCatching { File(abs).deleteRecursively() }.getOrDefault(false) ->
                        c.getString(R.string.ws_del_fail)
                    else -> null
                }
            if (err == null) {
                ok++
                bytes += w.bytes
                statCache.remove(abs)
            } else {
                bad++
            }
        }
        cachedTree = null
        cachedScan = null
        cachedAll = null
        return Triple(ok, bytes, bad)
    }
}
