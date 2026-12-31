/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:09
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.core.pet.say.pool

import b.ai.core.cfg.io.Paths
import java.io.File
import java.security.MessageDigest

object PetLines {

    private fun file(): File = File(Paths.dir("pet"), "lines.txt")

    private fun revFile(): File = File(Paths.dir("pet"), "lines.rev")

    private fun seedRev(): String {
        val body = PetPool.DEFAULT_SEED.joinToString("\n") { "${it.weight}\t${it.text}" }
        val d = MessageDigest.getInstance("SHA-256").digest(body.toByteArray())
        return d.take(8).joinToString("") { "%02x".format(it) }
    }

    private fun readRev(): String = runCatching { revFile().readText().trim() }.getOrDefault("")

    private fun write(lines: List<String>) {
        val body = lines.map { it.trim() }.filter { it.isNotEmpty() }.joinToString("\n")
        runCatching {
            file().writeText(if (body.isEmpty()) "" else body + "\n")

            revFile().writeText(seedRev())
        }
    }

    private fun read(): List<String> = runCatching {
        file().readLines().map { it.trim() }.filter { it.isNotEmpty() }
    }
        .getOrDefault(emptyList())

    private fun defaultTexts(): List<String> = PetPool.DEFAULT_SEED.map { it.text }

    fun all(): List<String> {
        val f = file()
        if (!f.isFile) {
            val seed = defaultTexts()
            write(seed)
            return seed
        }
        val list = read()

        if (list == PetPool.LEGACY || PetPool.isOldSeed(list)) {
            val seed = defaultTexts()
            write(seed)
            return seed
        }
        if (list.isEmpty()) return defaultTexts()

        if (readRev() != seedRev()) {
            val merged = PetPool.mergeMissing(list)
            write(merged)
            return merged
        }
        return list
    }

    fun pool(): List<PetLine> = PetPool.weighted(all(), PetPool.DEFAULT_SEED)

    fun save(lines: List<String>) = write(lines)

    fun import(src: File): Int {
        if (!src.isFile) return -1
        val lines = runCatching {
            src.readLines().map { it.trim() }.filter { it.isNotEmpty() }
        }
            .getOrDefault(emptyList())
        if (lines.isEmpty()) return -1
        write(lines)
        return lines.size
    }

    private val recent = ArrayDeque<String>()

    fun pick(): String {
        val pool = pool()
        if (pool.isEmpty()) return ""
        var t = pool[0].text
        for (i in 0 until 12) {
            t = PetPool.pickWeighted(pool, Math.random()).text
            if (t !in recent) break
        }
        recent.addLast(t)
        while (recent.size > 2) recent.removeFirst()
        return t
    }

    fun path(): String = file().absolutePath
}
