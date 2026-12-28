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

package b.ai.ui.screen.settings.model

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

/**
 * One first level entry of the shared profile picker: a single base url with every config saved
 * on it. The url is the class, so a config saved as 自定义 still gets its own row.
 */
internal data class PickerEntry(
    val key: String,
    val provider: Provider,
    val baseUrl: String,
    val profiles: List<ModelProfile>,
)

// Normalized base url used as the entry key, trailing slash and case are not part of the class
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
 * First level of the shared profile picker: one entry per distinct base url among the saved
 * configs, listed flat. Provider ids and the custom provider get no special treatment, so two
 * self hosted configs on different urls are two separate entries.
 */
internal fun pickerEntries(
    profiles: List<ModelProfile>,
    catalog: List<Provider>,
): List<PickerEntry> =
    profiles
        .groupBy { normBase(it.baseUrl).ifEmpty { "id:" + it.providerId } }
        .map { (key, own) ->
            val first = own.first()
            val base = first.baseUrl.trim()
            val named =
                catalog.firstOrNull {
                    it.baseUrl.isNotBlank() && normBase(it.baseUrl) == normBase(base)
                }
            val prov =
                named
                    ?: if (first.providerId == Providers.LOCAL) Providers.byId(Providers.LOCAL)
                    // A url outside the catalog keeps its own name and creates configs on itself
                    else
                        Provider(
                            "custom",
                            providerNameOf(base, first.providerId, catalog),
                            base,
                            custom = true,
                        )
            PickerEntry(key, prov, base, own)
        }

// Model config list capsule carries the config name alone, the row shows nothing else
internal fun profileCapsule(p: ModelProfile?): String = p?.label ?: Providers.byId("custom").name