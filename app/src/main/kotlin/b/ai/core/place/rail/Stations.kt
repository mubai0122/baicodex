/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:10
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.core.place.rail

import android.content.Context
import b.ai.App

data class Station(
    val name: String,
    val code: String,
    val pinyin: String,
    val initial: String,
    val city: String,
    val cityCode: String,
)

object Stations {
    private var all: List<Station> = emptyList()
    private var loaded = false

    fun init(c: Context) {
        if (loaded) return
        loaded = true
        val raw =
            runCatching {
                c.applicationContext.assets
                    .open("tools/TICKET/station_name.js")
                    .bufferedReader()
                    .use { it.readText() }
            }
                .getOrNull() ?: return
        all = parse(raw)
    }

    private fun parse(raw: String): List<Station> {
        val body =
            if (raw.contains("@")) {
                raw.substringAfter("'").substringBeforeLast("'")
            } else {
                raw
            }
        return body.split("@").mapNotNull { seg ->
            if (seg.isBlank()) return@mapNotNull null
            val f = seg.split("|")
            if (f.size < 8 || f[1].isBlank() || f[2].isBlank()) return@mapNotNull null
            Station(
                name = f[1].trim(),
                code = f[2].trim(),
                pinyin = f[3].trim(),
                initial = f[4].trim(),
                cityCode = f[6].trim(),
                city = f[7].trim(),
            )
        }
    }

    fun resolve(input: String): List<Station> {

        if (!loaded) runCatching { init(App.self) }
        val q =
            input.trim().removeSuffix("站").ifBlank {
                return emptyList()
            }
        if (all.isEmpty()) return emptyList()
        all.filter { it.name == q }
            .takeIf { it.isNotEmpty() }
            ?.let {
                return it
            }
        all.filter { it.city == q }
            .takeIf { it.isNotEmpty() }
            ?.let {
                return it
            }
        all.filter { it.name == q + "站" }
            .takeIf { it.isNotEmpty() }
            ?.let {
                return it
            }
        all.filter { it.pinyin.equals(q, true) || it.initial.equals(q, true) }
            .takeIf { it.isNotEmpty() }
            ?.let {
                return it
            }
        return all.filter { it.name.contains(q) || (q.contains(it.name) && it.name.length >= 2) }
    }

    fun byCode(code: String): Station? = all.firstOrNull { it.code == code }

    fun size(): Int = all.size
}
