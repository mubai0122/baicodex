/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-19
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.net.search.agg

internal object SearchArgs {

    private val TIME_RANGES = listOf("day", "week", "month", "year")

    private const val MAX_DOMAINS = 20

    fun domains(raw: String): List<String> =
        raw.replace("\r", "")
            .split(Regex("[,\\s，;；]+"))
            .map { it.trim().lowercase() }
            .map { it.removePrefix("https://").removePrefix("http://") }
            .map { it.substringBefore('/').substringBefore('?').substringBefore('#') }
            .map { it.removePrefix("www.") }
            .filter { it.isNotBlank() }
            .distinct()
            .take(MAX_DOMAINS)

    fun timeRange(raw: String): String {
        val v = raw.trim().lowercase()
        return if (v in TIME_RANGES) v else ""
    }

    fun resultCount(raw: Int): Int = raw.coerceIn(1, 20)
}
