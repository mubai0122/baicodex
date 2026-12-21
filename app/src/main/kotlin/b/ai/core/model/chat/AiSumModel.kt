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

package b.ai.core.model.chat

import b.ai.agent.sub.ModelRef
import b.ai.agent.sub.ModelTarget
import b.ai.core.cfg.app.Cfg
import b.ai.core.plugin.skill.Providers

/**
 * Model for the "AI concurrent summary" block (settings → model → multimodal).
 *
 * This is its own resolver, kept separate from [FnModel]: the stored value is a [ModelRef]
 * string so one explicit (profile, model) pair can be pinned, while a blank reference means
 * the block follows the session model through the very same [Cfg] fields the chat uses.
 */
object AiSumModel {
    /** Empty reference: follow the session model. */
    const val FOLLOW = ModelRef.FOLLOW

    /** Stored reference, "profileId::model"; blank when following the session. */
    fun ref(): String = Cfg.aiSumRef

    fun setRef(v: String) {
        Cfg.aiSumRef = v.trim()
    }

    /** Resolved pinned endpoint, or null when the block follows the session model. */
    fun target(): ModelTarget? = ModelRef.resolve(Cfg.aiSumRef)

    /** True when an explicit, resolvable model is pinned. */
    fun pinned(): Boolean = target() != null

    /** baseUrl / apiKey / providerId / model / protocol, falling back to the session model. */
    fun conn(): Array<String> {
        target()?.let { t ->
            return arrayOf(t.baseUrl, t.apiKey, t.providerId, t.model, t.protocol)
        }
        return arrayOf(Cfg.baseUrl, Cfg.apiKey, Cfg.providerId, Cfg.model, Cfg.modelProtocol)
    } //resolved endpoint tuple

    /** Auth style of the resolved endpoint; the session provider's style when unpinned. */
    fun auth(): AuthStyle = Providers.byId(conn()[2]).auth

    /** Display name of the pinned model, or null when following the session. */
    fun label(): String? = target()?.label?.ifBlank { null }
} //AI concurrent summary model resolver
