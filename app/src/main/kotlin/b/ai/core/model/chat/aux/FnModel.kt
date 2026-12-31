/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:08
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.core.model.chat.aux

import b.ai.core.cfg.app.Cfg
import b.ai.core.data.profile.Profiles
import b.ai.core.plugin.skill.Providers
import b.ai.core.model.chat.AuthStyle

object FnModel {
    const val TITLE = "title"
    const val SUMMARY = "summary"

    const val PROMPT_OPT = "prompt_opt"

    const val MEM = "mem"

    fun profileId(kind: String): String =
        when (kind) {
            TITLE -> Cfg.titleProfileId
            PROMPT_OPT -> Cfg.promptOptProfileId
            MEM -> Cfg.memProfileId
            else -> Cfg.summaryProfileId
        }

    fun conn(kind: String): Array<String> {
        val pid = profileId(kind)
        if (pid.isNotBlank()) {
            val p = Profiles.list.firstOrNull { it.id == pid && it.model.isNotBlank() }
            if (p != null) return arrayOf(p.baseUrl, p.apiKey, p.providerId, p.model, p.protocol)
        }

        return arrayOf(Cfg.baseUrl, Cfg.apiKey, Cfg.providerId, Cfg.model, Cfg.modelProtocol)
    }

    fun auth(kind: String): AuthStyle = Providers.byId(conn(kind)[2]).auth

    fun label(kind: String): String = conn(kind)[3].ifBlank { "未配置" }
}
