/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-21 09:00:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.core.model.chat.aux

import b.ai.agent.sub.ModelRef
import b.ai.agent.sub.ModelTarget
import b.ai.core.cfg.app.Cfg
import b.ai.core.plugin.skill.Providers
import b.ai.core.model.chat.AuthStyle

object AiSumModel {

    const val FOLLOW = ModelRef.FOLLOW

    fun ref(): String = Cfg.aiSumRef

    fun setRef(v: String) {
        Cfg.aiSumRef = v.trim()
    }

    fun target(): ModelTarget? = ModelRef.resolve(Cfg.aiSumRef)

    fun pinned(): Boolean = target() != null

    fun conn(): Array<String> {
        target()?.let { t ->
            return arrayOf(t.baseUrl, t.apiKey, t.providerId, t.model, t.protocol)
        }
        return arrayOf(Cfg.baseUrl, Cfg.apiKey, Cfg.providerId, Cfg.model, Cfg.modelProtocol)
    }

    fun auth(): AuthStyle = Providers.byId(conn()[2]).auth

    fun label(): String? = target()?.label?.ifBlank { null }
}
