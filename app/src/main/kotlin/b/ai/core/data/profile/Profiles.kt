/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:06
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.core.data.profile

import b.ai.core.cfg.app.Cfg
import b.ai.core.cfg.io.Paths
import b.ai.core.cfg.io.Store
import b.ai.core.misc.state.MainState
import b.ai.core.plugin.skill.Providers
import java.io.File
import org.json.JSONArray
import org.json.JSONObject

data class ModelProfile(
    val id: String,
    val name: String,
    val providerId: String,
    val baseUrl: String,
    val apiKey: String,
    val model: String,
    val models: List<String> = emptyList(),
    val vision: Boolean = true,
    val toolCall: Boolean = true,
    val reasoning: Boolean = true,
    val nativeSearch: Boolean = false,
    val creative: Boolean = false,
    val repeatCtl: Boolean = false,
    val maxTokens: Int = 0,
    val ctxTotal: Int = 0,
    val custom: Boolean = false,
    val thinkLevels: String = "",
    val thinkLevelsJson: String = "",
    val protocol: String = "chat",
    val rateOn: Boolean = false,
    val rpm: Int = 0,
    val tpm: Int = 0,
    // Sampling parameters belong to the profile, not to the app, so each model keeps its own
    val temperature: Float = -1f,
    val topP: Float = -1f,
    val topK: Int = 0,
    val presence: Float = -9f,
    val frequency: Float = -9f,
    val repeat: Float = 0f,
    val extraParams: String = "",
) {
    val autoLabel: String
        get() = Profiles.autoLabel(providerId, model)

    val label: String
        get() = if (custom && name.isNotBlank()) name else autoLabel

    // Name a capsule shows: the user's own name first, then the model name, then the vendor name,
    // so a config created for a vendor reads as that vendor until a model is picked
    val displayName: String
        get() =
            if (custom && name.isNotBlank()) name.trim()
            else model.trim().ifBlank { vendorName }

    // Catalog name of the vendor this config points at, blank when the id sits outside the catalog
    private val vendorName: String
        get() = Providers.builtin.firstOrNull { it.id == providerId }?.name.orEmpty()
}

object Profiles {
    const val FILE = "models.json"

    private val cache = MainState<List<ModelProfile>>(emptyList())

    val list: List<ModelProfile>
        get() = cache.value

    val selected: ModelProfile?
        get() = cache.value.firstOrNull { it.id == Cfg.profileId } ?: cache.value.firstOrNull()

    fun byId(id: String): ModelProfile? = cache.value.firstOrNull { it.id == id }

    fun balanceSource(): ModelProfile? {
        val list = cache.value
        if (list.isEmpty()) return null
        val picked = Cfg.balProfileId
        if (picked.isNotBlank())
            list
                .firstOrNull { it.id == picked }
                ?.let {
                    return it
                }
        return list.firstOrNull { it.providerId == Providers.DEEPSEEK } ?: list.first()
    }

    fun init() {

        if (!Paths.externalOk()) {
            deferred = true
            if (cache.value.isEmpty()) cache.value = listOf(legacy())
            if (cache.value.none { it.id == Cfg.profileId }) Cfg.profileId = cache.value.first().id
            apply(cache.value.first { it.id == Cfg.profileId })
            return
        }
        deferred = false
        val f = Paths.file(FILE)
        val exists = f.isFile
        val raw = if (exists) runCatching { f.readText() }.getOrNull() else null
        val parsed = raw?.let { runCatching { parse(it) }.getOrNull() }

        corrupt = exists && raw != null && parsed == null
        unreadable = exists && raw == null
        if (corrupt || unreadable)
            runCatching { f.copyTo(File(f.parentFile, "$FILE.bad"), overwrite = true) }

        val snap = Cfg.modelsSnap
        val fromSnap = if (snap.isNotBlank()) runCatching { parse(snap) }.getOrNull() else null
        val fileOk = parsed != null && Cfg.modelsFileAt == Cfg.modelsRev
        cache.value =
            when {
                fileOk -> parsed!!
                fromSnap != null -> fromSnap
                parsed != null && parsed.isNotEmpty() -> parsed
                corrupt || unreadable -> cache.value.ifEmpty { listOf(legacy()) }
                else -> listOf(legacy())
            }
        if (cache.value.none { it.id == Cfg.profileId }) Cfg.profileId = cache.value.first().id

        cache.value.forEach { p ->
            if (Cfg.profileKey(p.id).isBlank() && p.apiKey.isNotBlank())
                Cfg.setProfileKey(p.id, p.apiKey)
        }

        if (Cfg.profileSeed < 1) {
            cache.value =
                cache.value.map { p ->
                    if (p.custom && p.name == autoLabel(p.providerId, p.model))
                        p.copy(custom = false)
                    else p
                }
            Cfg.profileSeed = 1
        }

        if (!blocked()) save()
        apply(cache.value.first { it.id == Cfg.profileId })

        if (
            Cfg.summaryProfileId.isNotBlank() && cache.value.none { it.id == Cfg.summaryProfileId }
        ) {
            Cfg.summaryProfileId = ""
        }
        if (Cfg.titleProfileId.isNotBlank() && cache.value.none { it.id == Cfg.titleProfileId }) {
            Cfg.titleProfileId = ""
        }
    }

    private var corrupt = false

    private var unreadable = false

    private var deferred = false

    var lastError: String = ""
        private set

    private fun blocked(): Boolean = unreadable || deferred

    fun retry() {

        if (blocked() || writeFailed) init()
    }

    private var writeFailed = false

    private fun legacy(): ModelProfile =
        ModelProfile(
            id = "default",
            name = "",
            providerId = Cfg.providerId,
            baseUrl = Cfg.baseUrl,
            apiKey = Cfg.apiKey,
            model = Cfg.model,
            models = if (Cfg.model.isBlank()) emptyList() else listOf(Cfg.model),
            vision = Cfg.modelVision,
            toolCall = Cfg.modelToolCall,
            reasoning = Cfg.modelReasoning,
            nativeSearch = Cfg.modelNativeSearch,
            creative = Cfg.modelCreative,
            repeatCtl = Cfg.modelRepeat,
            maxTokens = Cfg.maxTokens,
            protocol = Cfg.modelProtocol,
            temperature = Cfg.temperature,
            topP = Cfg.topP,
            topK = Cfg.topK,
            presence = Cfg.presencePenalty,
            frequency = Cfg.frequencyPenalty,
            repeat = Cfg.repeatPenalty,
            extraParams = Cfg.extraParams,
        )

    private fun parse(raw: String): List<ModelProfile> {
        if (raw.isBlank()) return emptyList()
        val arr = JSONArray(raw)
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val id = o.optString("id")
            if (id.isBlank()) return@mapNotNull null
            val prov = o.optString("providerId", o.optString("provider_id", "custom"))
            val modelName = o.optString("model", "")
            val name = o.optString("name")
            ModelProfile(
                id = id,
                name = name,
                providerId = prov,
                baseUrl = o.optString("baseUrl", o.optString("base_url", "")),
                apiKey =
                    Cfg.profileKey(id).ifBlank {
                        o.optString("apiKey", o.optString("api_key", ""))
                    },
                model = modelName,
                models =
                    o.optJSONArray("models")?.let { a ->
                        (0 until a.length()).mapNotNull { j ->
                            a.optString(j).takeIf { it.isNotBlank() }
                        }
                    } ?: listOfNotNull(modelName.takeIf { it.isNotBlank() }),
                vision = o.optBoolean("vision", true),
                toolCall = o.optBoolean("toolCall", o.optBoolean("tool_call", true)),
                reasoning = o.optBoolean("reasoning", true),
                nativeSearch = o.optBoolean("nativeSearch", supportsNativeSearch(prov)),
                creative = o.optBoolean("creative", false),
                repeatCtl = o.optBoolean("repeatCtl", false),
                maxTokens = o.optInt("maxTokens", o.optInt("max_tokens", 0)),
                ctxTotal = o.optInt("ctxTotal", 0),
                thinkLevels = o.optString("thinkLevels", ""),
                thinkLevelsJson = o.optString("thinkLevelsJson", ""),
                custom =
                    o.optBoolean("custom", name.isNotBlank() && name != autoLabel(prov, modelName)),
                protocol = o.optString("protocol", "chat").takeIf { it.isNotBlank() } ?: "chat",
                rateOn = o.optBoolean("rateOn", false),
                rpm = o.optInt("rpm", 0).coerceAtLeast(0),
                tpm = o.optInt("tpm", 0).coerceAtLeast(0),
                // Missing keys keep the sentinel defaults, so old files upgrade without changes
                temperature = o.optDouble("temperature", -1.0).toFloat(),
                topP = o.optDouble("topP", -1.0).toFloat(),
                topK = o.optInt("topK", 0),
                presence = o.optDouble("presence", -9.0).toFloat(),
                frequency = o.optDouble("frequency", -9.0).toFloat(),
                repeat = o.optDouble("repeat", 0.0).toFloat(),
                extraParams = o.optString("extraParams", ""),
            )
        }
    }

    private fun save() {

        if (blocked()) {
            lastError =
                if (unreadable)
                    "没写进磁盘：${Paths.file(FILE).absolutePath} 读不出来（文件不归本应用所有或无读权限）；权限修好后回到应用会自动重试"
                else "没写进磁盘：外部存储还没挂上，挂上后回到应用会自动重试"
            return
        }
        val arr = JSONArray()
        cache.value.forEach { p ->
            arr.put(
                JSONObject()
                    .put("id", p.id)
                    .put("name", p.name)
                    .put("providerId", p.providerId)
                    .put("baseUrl", p.baseUrl)
                    .put("model", p.model)
                    .put("models", JSONArray(p.models))
                    .put("vision", p.vision)
                    .put("toolCall", p.toolCall)
                    .put("reasoning", p.reasoning)
                    .put("nativeSearch", p.nativeSearch)
                    .put("creative", p.creative)
                    .put("repeatCtl", p.repeatCtl)
                    .put("maxTokens", p.maxTokens)
                    .put("ctxTotal", p.ctxTotal)
                    .put("thinkLevels", p.thinkLevels)
                    .put("thinkLevelsJson", p.thinkLevelsJson)
                    .put("custom", p.custom)
                    .put("protocol", p.protocol)
                    .put("rateOn", p.rateOn)
                    .put("rpm", p.rpm)
                    .put("tpm", p.tpm)
                    .put("temperature", p.temperature.toDouble())
                    .put("topP", p.topP.toDouble())
                    .put("topK", p.topK)
                    .put("presence", p.presence.toDouble())
                    .put("frequency", p.frequency.toDouble())
                    .put("repeat", p.repeat.toDouble())
                    .put("extraParams", p.extraParams),
            )
        }
        val json = arr.toString(2)
        val rev = System.currentTimeMillis()

        Cfg.modelsSnap = json
        Cfg.modelsRev = rev

        lastError = Store.why(FILE, json)
        Cfg.modelsFileAt = if (lastError.isEmpty()) rev else 0L
        writeFailed = lastError.isNotEmpty()
    }

    fun select(id: String) {
        val p = cache.value.firstOrNull { it.id == id } ?: return
        Cfg.profileId = id
        apply(p)
    }

    fun useLocal(f: File): String {
        val exist =
            cache.value.firstOrNull { it.providerId == Providers.LOCAL && it.model == f.name }
        val p =
            exist
                ?: ModelProfile(
                        id = "p" + System.currentTimeMillis(),
                        name = "",
                        providerId = Providers.LOCAL,
                        baseUrl = "",
                        apiKey = "",
                        model = f.name,
                        models = listOf(f.name),
                        vision = false,
                        toolCall = false,
                        reasoning = false,
                        nativeSearch = false,
                        protocol = "chat",
                    )
                    .also { upsert(it) }
        select(p.id)

        Cfg.llmLocal = true
        Cfg.llmModel = f.absolutePath
        return p.label
    }

    private fun apply(p: ModelProfile) {
        Cfg.providerId = p.providerId
        Cfg.baseUrl = p.baseUrl
        Cfg.apiKey = p.apiKey
        Cfg.model = p.model

        if (p.providerId == Providers.LOCAL) {
            Cfg.llmLocal = true
            val f = File(b.ai.core.llm.ModelHub.dir(), p.model)
            if (f.isFile) {
                Cfg.llmModel = f.absolutePath
            } else if (File(Cfg.llmModel).name != p.model) {

                Cfg.llmModel = ""
            }
        } else {
            Cfg.llmLocal = false
        }
        Cfg.profileModels = p.models
        Cfg.modelVision = p.vision
        Cfg.modelToolCall = p.toolCall
        Cfg.modelReasoning = p.reasoning
        Cfg.modelNativeSearch = p.nativeSearch
        Cfg.modelCreative = p.creative
        Cfg.modelRepeat = p.repeatCtl
        Cfg.maxTokens = p.maxTokens

        Cfg.profCtxTotal = p.ctxTotal
        Cfg.profThinkLevels = p.thinkLevels
        Cfg.profThinkLevelsJson = p.thinkLevelsJson
        Cfg.profileName = p.name
        Cfg.profileCustom = p.custom

        Cfg.modelProtocol = b.ai.net.api.llm.LlmClient.protocolOf(p.protocol)

        Cfg.profRateOn = p.rateOn
        Cfg.profRpm = p.rpm
        Cfg.profTpm = p.tpm

        // Sampling parameters travel with the profile so each model keeps its own values
        Cfg.temperature = p.temperature
        Cfg.topP = p.topP
        Cfg.topK = p.topK
        Cfg.presencePenalty = p.presence
        Cfg.frequencyPenalty = p.frequency
        Cfg.repeatPenalty = p.repeat
        Cfg.extraParams = p.extraParams
    }

    fun autoLabel(providerId: String, model: String): String {

        return model.trim().ifBlank { Providers.byId(providerId).name }
    }

    fun supportsNativeSearch(providerId: String): Boolean =
        when (providerId) {
            "openai",
            "deepseek",
            "moonshot",
            "dashscope",
            "zhipu" -> true

            "mimo",
            "xiaomimimo" -> true

            // Volcengine Ark serves doubao search on both the chat and responses shapes
            "doubao",
            "volcengine",
            "volces" -> true

            // xAI exposes web search as a tool on the responses endpoint
            "xai",
            "grok" -> true

            "vbai" -> true
            else -> false
        }

    fun searchNeedsThink(providerId: String): Boolean =
        providerId.contains("deepseek", true) ||
            b.ai.core.cfg.app.Cfg.baseUrl.contains("deepseek", true)

    fun capture() {
        val cur = selected ?: return

        val key = if (Cfg.apiKey.isBlank()) cur.apiKey else Cfg.apiKey

        Cfg.setProfileKey(cur.id, key)
        val custom = Cfg.profileCustom && Cfg.profileName.isNotBlank()
        val p =
            cur.copy(
                name = if (custom) Cfg.profileName.trim() else autoLabel(Cfg.providerId, Cfg.model),
                custom = custom,
                providerId = Cfg.providerId,
                baseUrl = Cfg.baseUrl,
                apiKey = key,
                model = Cfg.model,
                models = Cfg.profileModels,
                vision = Cfg.modelVision,
                toolCall = Cfg.modelToolCall,
                reasoning = Cfg.modelReasoning,
                nativeSearch = Cfg.modelNativeSearch,
                creative = Cfg.modelCreative,
                repeatCtl = Cfg.modelRepeat,
                maxTokens = Cfg.maxTokens,
                ctxTotal = Cfg.profCtxTotal,
                thinkLevels = Cfg.profThinkLevels.trim(),
                thinkLevelsJson = Cfg.profThinkLevelsJson,
                protocol = Cfg.modelProtocol,
                rateOn = Cfg.profRateOn,
                rpm = Cfg.profRpm.coerceAtLeast(0),
                tpm = Cfg.profTpm.coerceAtLeast(0),
                temperature = Cfg.temperature,
                topP = Cfg.topP,
                topK = Cfg.topK,
                presence = Cfg.presencePenalty,
                frequency = Cfg.frequencyPenalty,
                repeat = Cfg.repeatPenalty,
                extraParams = Cfg.extraParams,
            )
        upsert(p)
    }

    fun setModels(list: List<String>) {
        val cur = selected ?: return
        val clean = list.distinct().filter { it.isNotBlank() }
        Cfg.profileModels = clean

        if (Cfg.model.isBlank() || Cfg.model !in clean) Cfg.model = clean.firstOrNull() ?: Cfg.model
        upsert(cur.copy(models = clean, model = Cfg.model))
    }

    fun upsert(p: ModelProfile): Boolean {
        val exists = cache.value.any { it.id == p.id }
        cache.value =
            if (exists) cache.value.map { if (it.id == p.id) p else it } else cache.value + p
        save()
        return lastError.isEmpty()
    }

    fun duplicateCurrent(): String {
        val cur = selected
        val id = "p${System.currentTimeMillis()}"
        val p =
            ModelProfile(
                id = id,
                name = "",
                providerId = cur?.providerId ?: Cfg.providerId,
                baseUrl = cur?.baseUrl ?: Cfg.baseUrl,
                apiKey = cur?.apiKey ?: Cfg.apiKey,
                model = cur?.model ?: Cfg.model,
                models = cur?.models ?: emptyList(),
                vision = cur?.vision ?: Cfg.modelVision,
                toolCall = cur?.toolCall ?: Cfg.modelToolCall,
                reasoning = cur?.reasoning ?: Cfg.modelReasoning,
                nativeSearch = cur?.nativeSearch ?: Cfg.modelNativeSearch,
                creative = cur?.creative ?: Cfg.modelCreative,
                repeatCtl = cur?.repeatCtl ?: Cfg.modelRepeat,
                maxTokens = cur?.maxTokens ?: Cfg.maxTokens,
                ctxTotal = cur?.ctxTotal ?: 0,
                custom = false,
                protocol = cur?.protocol ?: Cfg.modelProtocol,
                rateOn = cur?.rateOn ?: false,
                rpm = cur?.rpm ?: 0,
                tpm = cur?.tpm ?: 0,
                temperature = cur?.temperature ?: Cfg.temperature,
                topP = cur?.topP ?: Cfg.topP,
                topK = cur?.topK ?: Cfg.topK,
                presence = cur?.presence ?: Cfg.presencePenalty,
                frequency = cur?.frequency ?: Cfg.frequencyPenalty,
                repeat = cur?.repeat ?: Cfg.repeatPenalty,
                extraParams = cur?.extraParams ?: Cfg.extraParams,
            )
        upsert(p.copy(name = ""))

        Cfg.setProfileKey(id, Cfg.apiKey)
        select(id)
        return id
    }

    fun add(): String = addFor("custom", "")

    // Creates a profile pre-filled with the picked provider, so the selector can jump straight in
    fun addFor(providerId: String, baseUrl: String): String {
        val id = "p${System.currentTimeMillis()}"
        upsert(
            ModelProfile(
                id = id,
                name = "",
                providerId = providerId,
                baseUrl = baseUrl,
                apiKey = "",
                model = "",
                models = emptyList(),
                vision = Cfg.modelVision,
                toolCall = Cfg.modelToolCall,
                reasoning = Cfg.modelReasoning,
                nativeSearch = supportsNativeSearch(providerId),
                creative = Cfg.modelCreative,
                repeatCtl = Cfg.modelRepeat,
                maxTokens = 0,
                ctxTotal = 0,
                custom = false,
                // A coding tool vendor pins its own wire shape, everything else follows the default
                protocol =
                    Providers.defaultProtocol(providerId).takeIf { it.isNotBlank() }
                        ?: Cfg.modelProtocol,
                // A brand new profile starts from the neutral defaults, not from the last profile
                temperature = -1f,
                topP = -1f,
                topK = 0,
                presence = -9f,
                frequency = -9f,
                repeat = 0f,
                extraParams = "",
            ),
        )
        Cfg.setProfileKey(id, "")
        select(id)
        return id
    }

    fun rename(id: String, name: String) {
        val n = name.trim()
        cache.value =
            cache.value.map { if (it.id == id) it.copy(name = n, custom = n.isNotBlank()) else it }
        save()
    }

    fun remove(id: String) {
        if (cache.value.size <= 1) return
        cache.value = cache.value.filterNot { it.id == id }
        Cfg.setProfileKey(id, "")
        save()
        if (Cfg.profileId == id) cache.value.firstOrNull()?.let { select(it.id) }
    }
}