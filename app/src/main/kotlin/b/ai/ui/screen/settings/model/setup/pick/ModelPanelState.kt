/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-27
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.screen.settings.model.setup.pick

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import b.ai.R
import b.ai.core.data.profile.ModelProfile
import b.ai.core.data.profile.Profiles
import b.ai.core.model.chat.Provider
import b.ai.core.plugin.skill.Providers

/**
 * Visibility of the model setup panel plus the pure helpers the list rows render from.
 * The model page opens on the list alone and only mounts the editor when the user asks for
 * a new config or taps a row.
 */
internal object ModelEditUi {

    var open by mutableStateOf(false)

    var fresh by mutableStateOf(false)

    // Opens the editor on the profile the user tapped
    fun edit(id: String) {
        fresh = false
        open = true
        Profiles.select(id)
    }

    // Opens the editor on a profile that was just created for a picked provider
    fun beginOn(id: String) {
        fresh = true
        open = true
        Profiles.select(id)
    }

    fun close() {
        open = false
        fresh = false
    }
}

// Capability tags shown under a list row, in a fixed order so every row reads the same way
internal fun profileCapTags(p: ModelProfile): List<Int> =
    buildList {
        if (p.vision) add(R.string.mdl_cap_vision)
        if (p.toolCall) add(R.string.mdl_cap_tool)
        if (p.reasoning) add(R.string.mdl_cap_reason)
    }

// Section title of the editor: 新配置 for a fresh draft, 当前配置 when editing an existing row
internal fun panelTitleRes(fresh: Boolean): Int =
    if (fresh) R.string.ms_new_cfg else R.string.se_009

// Normalized base url used to match a saved config against the vendor catalog
internal fun normBase(url: String): String = url.trim().trimEnd('/').lowercase()

// Display name of a config: catalog match first, then the local provider, then the url host
internal fun providerNameOf(baseUrl: String, providerId: String, catalog: List<Provider>): String {
    val base = normBase(baseUrl)
    if (base.isNotEmpty()) {
        val named = catalog.firstOrNull { it.baseUrl.isNotBlank() && normBase(it.baseUrl) == base }
        if (named != null) return named.name
        val host = runCatching { java.net.URI(baseUrl.trim()).host }.getOrNull().orEmpty()
        if (host.isNotBlank()) return host
    }
    if (providerId == Providers.LOCAL) return Providers.byId(Providers.LOCAL).name
    return Providers.byId(providerId).name
}

/**
 * Text of the model config capsule: the user's own name first, the model name next and the
 * vendor name last, so a config that has not picked a model yet still reads as the vendor it
 * points at and the placeholder only shows when there is no config at all.
 */
internal fun profileCapsule(p: ModelProfile?, placeholder: String): String =
    p?.displayName.orEmpty().ifBlank { placeholder }

// Subtitle of a saved config row: the base url of the vendor it points at, empty when it has none
internal fun configBaseOf(p: ModelProfile): String = p.baseUrl.trim()

// Name a brand new config carries before the user renames it, the vendor name of its provider
internal fun defaultConfigName(providerId: String): String = Providers.byId(providerId).name

// One row of the capsule picker: the config with the two lines the row renders
internal data class ConfigRow(
    val profile: ModelProfile,
    val title: String,
    val base: String,
)

/**
 * Rows of the capsule picker: the saved configs in their saved order, one row each, so the
 * picker never mixes the saved configs with the vendors that have no config yet. Creating a
 * new config is the plus button and its own vendor list.
 */
internal fun configRows(profiles: List<ModelProfile>, placeholder: String): List<ConfigRow> =
    profiles.map { ConfigRow(it, profileCapsule(it, placeholder), configBaseOf(it)) }