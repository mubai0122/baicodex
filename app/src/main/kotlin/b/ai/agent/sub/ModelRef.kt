/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-11 10:20:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.agent.sub

import b.ai.core.cfg.app.Cfg
import b.ai.core.data.profile.ModelProfile
import b.ai.core.data.profile.Profiles
import b.ai.core.plugin.skill.Providers

data class ModelTarget(
    val providerId: String,
    val baseUrl: String,
    val apiKey: String,
    val model: String,
    val protocol: String,
    val local: Boolean = false,
    val label: String = "",
)

object ModelRef {
    const val SEP = "::"

    const val FOLLOW = ""

    fun of(profileId: String, model: String): String {
        val id = profileId.trim()
        if (id.isEmpty()) return FOLLOW
        return id + SEP + model.trim()
    }

    fun profileId(ref: String): String {
        val s = ref.trim()
        if (s.isEmpty()) return ""
        val i = s.indexOf(SEP)
        return if (i < 0) s else s.substring(0, i)
    }

    fun model(ref: String): String {
        val s = ref.trim()
        val i = s.indexOf(SEP)
        return if (i < 0) "" else s.substring(i + SEP.length).trim()
    }

    fun resolve(ref: String): ModelTarget? {
        val id = profileId(ref)
        if (id.isEmpty()) return null
        val p = Profiles.byId(id) ?: return null
        val model = model(ref).ifBlank { p.model }
        if (model.isBlank()) return null
        val keys = Cfg.keyList(id).filter { it.isNotBlank() }
        val key = keys.firstOrNull() ?: p.apiKey
        return ModelTarget(
            providerId = p.providerId,
            baseUrl = p.baseUrl,
            apiKey = key,
            model = model,
            protocol = p.protocol,
            local = p.providerId == Providers.LOCAL,
            label = labelOf(p, model),
        )
    }

    fun labelOf(p: ModelProfile, model: String): String {
        val vendor = Providers.byId(p.providerId).name
        val m = model.ifBlank { p.model }.ifBlank { p.label }
        val custom = p.name.trim()
        val head = if (p.custom && custom.isNotEmpty()) custom + "（" + vendor + "）" else vendor
        return if (m.isBlank()) head else head + " · " + m
    }

    fun candidates(): List<Choice> {
        val out = ArrayList<Choice>()
        Profiles.list.forEach { p ->
            val models = LinkedHashSet<String>()
            if (p.model.isNotBlank()) models.add(p.model)
            p.models.forEach { if (it.isNotBlank()) models.add(it) }
            models.forEach { m ->
                out.add(
                    Choice(
                        ref = of(p.id, m),
                        profileId = p.id,
                        model = m,
                        label = labelOf(p, m),
                        profileLabel = p.label.ifBlank { Providers.byId(p.providerId).name },
                        current = m == p.model,
                    ),
                )
            }
        }
        return out
    }

    data class Choice(
        val ref: String,
        val profileId: String,
        val model: String,
        val label: String,
        val profileLabel: String,
        val current: Boolean,
    )
}
