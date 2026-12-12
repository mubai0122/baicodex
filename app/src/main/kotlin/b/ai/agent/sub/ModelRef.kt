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

/**
 * A pinned model endpoint resolved for one sub-agent run.
 *
 * Everything here is copy-on-read: resolving never touches [Cfg], so three
 * sub-agents running in parallel can each use a different provider without
 * fighting over the global chat configuration.
 */
data class ModelTarget(
    val providerId: String,
    val baseUrl: String,
    val apiKey: String,
    val model: String,
    val protocol: String,
    /** True when the pin points at a local GGUF file instead of a remote endpoint */
    val local: Boolean = false,
    /** Human readable label for status lines and error text */
    val label: String = ""
)

/**
 * Model reference codec shared by the preset data class, the picker UI and the
 * sub-agent runner.
 *
 * Wire format is a single flat string so it survives JSON round-trips without a
 * migration: `"<profileId>::<model>"`. An empty string means "follow the
 * session model", and a blank model part means "the profile's current model".
 */
object ModelRef {
    /** Separator between the profile id and the model name */
    const val SEP = "::"

    /** The empty reference: follow whatever model the main session is using */
    const val FOLLOW = ""

    /** Build a reference from its two parts; blank model keeps the profile default */
    fun of(profileId: String, model: String): String {
        val id = profileId.trim()
        if (id.isEmpty()) return FOLLOW
        return id + SEP + model.trim()
    }

    /** Profile part of a reference, empty when the reference follows the session */
    fun profileId(ref: String): String {
        val s = ref.trim()
        if (s.isEmpty()) return ""
        val i = s.indexOf(SEP)
        return if (i < 0) s else s.substring(0, i)
    }

    /** Model part of a reference; blank means "the profile's current model" */
    fun model(ref: String): String {
        val s = ref.trim()
        val i = s.indexOf(SEP)
        return if (i < 0) "" else s.substring(i + SEP.length).trim()
    }

    /**
     * Resolve a reference into a concrete endpoint, or null when the reference is
     * empty / dangling so the caller falls back to the session backend.
     */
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
            label = labelOf(p, model)
        )
    }

    /**
     * Display label. The chat-side label collapses to the bare model name to save
     * space in the input capsule, but a picker full of models needs the vendor
     * context back, so the provider name is always shown here.
     */
    fun labelOf(p: ModelProfile, model: String): String {
        val vendor = Providers.byId(p.providerId).name
        val m = model.ifBlank { p.model }.ifBlank { p.label }
        val custom = p.name.trim()
        // A user-named profile is more informative than the vendor, keep it in front
        val head = if (p.custom && custom.isNotEmpty()) custom + "（" + vendor + "）" else vendor
        return if (m.isBlank()) head else head + " · " + m
    }

    /** Every selectable (profile, model) pair, one flat row per model */
    fun candidates(): List<Choice> {
        val out = ArrayList<Choice>()
        Profiles.list.forEach { p ->
            val models = LinkedHashSet<String>()
            // The profile's own model comes first: it is the one the chat currently runs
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
                        current = m == p.model
                    )
                )
            }
        }
        return out
    }

    /** One row offered by the model picker */
    data class Choice(
        val ref: String,
        val profileId: String,
        val model: String,
        /** Full row label: profile name plus model */
        val label: String,
        /** Group header: the profile name alone */
        val profileLabel: String,
        /** True when this model is the profile's active model */
        val current: Boolean
    )
}