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

/**
 * File: SearchArgs.kt
 * Purpose: Normalises the optional search arguments the model passes through the tool schema
 * into the exact shapes the Tavily API expects, so the schema, the tool executor and the
 * provider all agree on one spelling and one set of limits.
 */

package b.ai.net.search

/** Optional search filters shared by every provider. */
internal object SearchArgs {

    /** Tavily accepts only these four time range buckets. */
    private val TIME_RANGES = listOf("day", "week", "month", "year")

    /** Hard cap on how many domains one filter may carry. */
    private const val MAX_DOMAINS = 20

    /**
     * Split a comma or newline separated domain list into a clean array.
     *
     * Accepts what a model tends to write (spaces, mixed case, an http scheme, a full url) and
     * returns bare hosts, because Tavily matches on the host name only.
     */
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

    /** Return a valid time range or an empty string when the value is not one of the four. */
    fun timeRange(raw: String): String {
        val v = raw.trim().lowercase()
        return if (v in TIME_RANGES) v else ""
    } //timeRange

    /** Clamp a requested result count into the provider range 1..20. */
    fun resultCount(raw: Int): Int = raw.coerceIn(1, 20)
} //search argument normalisation
