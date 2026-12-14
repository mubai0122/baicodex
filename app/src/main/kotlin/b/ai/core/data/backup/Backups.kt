/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-05
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Local safety net for the file tools.
 * Before edit_file / write_file(append) / delete_file touches a file we keep a copy under
 * <workspace>/.baicodex/backup/{edit,delete}/<timestamp>/ together with a meta.txt that records
 * what happened and the unified diff of the change. Restoring is a plain overwrite of the copy.
 * Everything here is best effort: failures are swallowed so a tool call never breaks because the
 * backup could not be written.
 */

package b.ai.core.data.backup

import b.ai.core.cfg.app.Cfg
import b.ai.core.misc.time.Dates
import b.ai.device.fs.Diff
import b.ai.device.fs.FileOps
import b.ai.device.fs.Workspace
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object Backups {
    const val KIND_EDIT = "edit"
    const val KIND_DEL = "delete"

    // Snapshot ceiling: bigger files are skipped, a 4 MB text copy is already unusual.
    private const val MAX_TEXT = 4 * 1024 * 1024

    /**
     * Built on demand: a throw inside a class initializer becomes ExceptionInInitializerError
     * and kills the process, and the accepted pattern letters differ between API levels.
     * Each call returns a fresh formatter because SimpleDateFormat is not thread safe.
     */
    private fun tsFmt(): SimpleDateFormat = Dates.of("yyyyMMdd-HHmmss-SSS", Locale.US)
    private fun dayFmt(): SimpleDateFormat = Dates.of("yyyyMMdd", Locale.US)

    // One stored snapshot on disk.
    data class Entry(
        val kind: String,
        val dir: File,
        val time: Long,
        val path: String,
        val action: String,
        val copy: File?
    )//snapshot entry

    fun base(kind: String): File? {
        val ws = Workspace.path()
        if (ws.isBlank()) return null
        return File(ws, ".baicodex/backup/$kind")
    }//backup root for one kind

    // Called before an edit-ish tool changes a file. after may be null when the new text is unknown.
    fun onEdit(rawPath: String, before: String?, after: String?) = runCatching {
        if (!Cfg.backupEditOn) return@runCatching
        val root = Workspace.path()
        if (root.isBlank()) return@runCatching
        save(KIND_EDIT, root, Workspace.resolve(rawPath), before, after, "edit")
    }//hook edit

    fun onDelete(rawPath: String, before: String?) = runCatching {
        if (!Cfg.backupDeleteOn) return@runCatching
        val root = Workspace.path()
        if (root.isBlank()) return@runCatching
        save(KIND_DEL, root, Workspace.resolve(rawPath), before, null, "delete")
    }//hook delete

    private fun save(
        kind: String,
        root: String,
        target: String,
        before: String?,
        after: String?,
        action: String
    ) {
        if (before == null || before.length > MAX_TEXT) return
        val now = System.currentTimeMillis()
        val stamp = tsFmt().format(Date(now))
        val dir = File(root, ".baicodex/backup/$kind/$stamp")
        if (!dir.isDirectory && !dir.mkdirs()) return
        val rel = target.removePrefix(root.trimEnd('/') + "/")
        val copy = File(dir, "files/$rel")
        runCatching {
            copy.parentFile?.mkdirs()
            copy.writeText(before)
        }.getOrElse { return }
        val diff = if (after != null) runCatching { Diff.unified(before, after) }.getOrDefault("") else ""
        val body = if (action == "delete") before else diff
        val meta = StringBuilder()
            .append("format=baicodex-backup-1\n")
            .append("time=").append(stamp).append('\n')
            .append("action=").append(action).append('\n')
            .append("path=").append(target).append('\n')
            .append("rel=").append(rel).append('\n')
            .append("copy=files/").append(rel).append('\n')
            .append("chars=").append(before.length).append('\n')
            .append("\n--- change ---\n")
            .append(body)
            .toString()
        runCatching { File(dir, "meta.txt").writeText(meta) }
        purge(kind)
    }//write one snapshot to disk

    // Newest first.
    fun list(kind: String, limit: Int = 80): List<Entry> {
        val b = base(kind) ?: return emptyList()
        val kids = b.listFiles() ?: return emptyList()
        return kids.filter { it.isDirectory }
            .sortedByDescending { it.name }
            .take(limit)
            .mapNotNull { parse(kind, it) }
    }//list snapshots

    fun listAll(limit: Int = 120): List<Entry> =
        (list(KIND_EDIT, limit) + list(KIND_DEL, limit)).sortedByDescending { it.time }.take(limit)//both kinds merged

    private fun parse(kind: String, dir: File): Entry? {
        val meta = File(dir, "meta.txt")
        if (!meta.isFile) return null
        val kv = HashMap<String, String>()
        runCatching {
            meta.useLines { lines ->
                lines.takeWhile { !it.startsWith("---") }.forEach { l ->
                    val i = l.indexOf('=')
                    if (i > 0) kv[l.substring(0, i).trim()] = l.substring(i + 1).trim()
                }
            }
        }
        val path = kv["path"] ?: return null
        val time = runCatching { tsFmt().parse(kv["time"].orEmpty())?.time ?: 0L }.getOrDefault(0L)
        val copy = kv["copy"]?.let { File(dir, it) }
        return Entry(kind, dir, time, path, kv["action"].orEmpty(), copy?.takeIf { it.isFile })
    }//parse meta.txt

    // Restore one snapshot back onto its original path.
    fun restore(e: Entry): Result<Unit> = runCatching {
        val f = e.copy ?: error("no snapshot copy")
        val text = f.readText()
        val out = FileOps.writeForce(e.path, text)
        if (!out.ok) error(out.text)
    }//restore

    // Drop snapshots older than the configured keep days. 0 = keep forever.
    fun purge(kind: String) {
        val days = if (kind == KIND_DEL) Cfg.backupDeleteKeepDays else Cfg.backupEditKeepDays
        if (days <= 0) return
        val b = base(kind) ?: return
        val edge = dayFmt().format(Date(System.currentTimeMillis() - days * 86_400_000L))
        b.listFiles()?.forEach { f ->
            if (!f.isDirectory) return@forEach
            val d = f.name.take(8)
            if (d.length == 8 && d < edge) runCatching { f.deleteRecursively() }
        }
    }//purge expired

    // Human readable size for the UI.
    fun sizeText(dir: File): String {
        val bytes = dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        return when {
            bytes >= 1024 * 1024 -> String.format(Locale.US, "%.1f MB", bytes / 1024.0 / 1024.0)
            bytes >= 1024 -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
            else -> "$bytes B"
        }
    }//size text
}//backups