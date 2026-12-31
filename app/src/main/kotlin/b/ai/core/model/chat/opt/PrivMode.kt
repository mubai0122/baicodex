/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-23 07:20:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Privacy modes of a chat session.
 *
 * The mode is stored in `session.priv` as its short id. Empty id means a normal chat that lives in
 * the session library. [TEMP] writes to the same database but is wiped on the next app start and
 * stays out of the library. [VAULT] is stored behind a password lock so it can be reopened later,
 * still out of the library. [MEM] never touches SQLite at all: messages live in a memory list that
 * dies with the process.
 */
package b.ai.core.model.chat.opt

import b.ai.R

enum class PrivMode(val id: String, val labelRes: Int, val descRes: Int?) {
    /** Normal chat, stored and listed in the session library */
    NORMAL("", R.string.priv_mode_normal, null),

    /** Stored in the database as a temporary row, purged on the next app start */
    TEMP("temp", R.string.priv_mode_temp, R.string.priv_pick_temp_d),

    /** Stored in the database behind a password lock, reopened only with that password */
    VAULT("vault", R.string.priv_mode_vault, R.string.priv_pick_vault_d),

    /** Memory only, never written to the database */
    MEM("mem", R.string.priv_mode_mem, R.string.priv_pick_mem_d);

    val isPrivate: Boolean
        get() = this != NORMAL

    companion object {
        /** Parse the stored id; anything unknown falls back to a normal chat */
        fun of(priv: String?): PrivMode = entries.firstOrNull { it.id == priv } ?: NORMAL

        /** Mode a fresh private chat takes from the preference: save on means temp, off means mem */
        fun fromPrefs(save: Boolean): PrivMode = if (save) TEMP else MEM

        /** The three choices offered when privacy is switched on, in picker order */
        val picks: List<PrivMode> = listOf(TEMP, VAULT, MEM)
    }
} // privacy mode of a chat

/** Hours a verified vault password stays valid; 0 asks again as soon as the app leaves */
val PrivAccessChoices: List<Int> = listOf(0, 1, 3, 5, 24)