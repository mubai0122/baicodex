/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-22
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.core.pet.balance

import org.json.JSONArray
import org.json.JSONObject

data class VendorBalance(
    val url: String = "",
    val auth: String = "Bearer {key}",
    val remaining: String = "",
    val total: String = "",
    val used: String = "",
    val scale: Double = 1.0,
    val usage: VendorUsage? = null,
)

data class VendorUsage(val url: String, val used: String, val scale: Double = 1.0)

data class VendorPick(
    val list: String,
    val types: List<String> = emptyList(),
    val unit: Int? = null,
    val number: Int? = null,
)

data class VendorWindow(
    val key: String,
    val label: String,
    val percent: String = "",
    val resetAt: String = "",
    val pick: VendorPick? = null,
)

data class VendorQuota(
    val url: String,
    val auth: String = "Bearer {key}",
    val percent: String = "",
    val remainPct: String = "",
    val weeklyRemainPct: String = "",
    val resetAt: String = "",
    val resetAtMs: String = "",
    val remain: String = "",
    val total: String = "",
    val level: String = "",
    val pick: VendorPick? = null,
    val windows: List<VendorWindow> = emptyList(),
)

data class Vendor(
    val id: String,
    val name: String,
    val currency: String,
    val keyRef: String = "",
    val kind: String = "balance",
    val needsBaseUrl: Boolean = false,
    val noBalanceApi: Boolean = false,
    val apiNote: String = "",
    val probeUrl: String = "",
    val matchIds: List<String> = emptyList(),
    val balance: VendorBalance? = null,
    val quota: VendorQuota? = null,
)

data class VendorMoney(val remaining: Double, val total: Double?, val used: Double)

data class QuotaWindow(
    val key: String,
    val label: String,
    val usedPct: Double?,
    val resetAt: String,
)

data class VendorQuotaValue(
    val usedPct: Double?,
    val remainPct: Double?,
    val resetAt: String,
    val level: String,
    val weeklyUsedPct: Double?,
    val windows: List<QuotaWindow>,
)

private val ZhipuWindows =
    listOf(
        VendorWindow(
            key = "rolling",
            label = "5h",
            percent = "percentage",
            resetAt = "nextResetTime",
            pick = VendorPick("data.limits", listOf("TOKENS_LIMIT", "CREDIT_LIMIT"), unit = 3),
        ),
        VendorWindow(
            key = "weekly",
            label = "周",
            percent = "percentage",
            resetAt = "nextResetTime",
            pick = VendorPick("data.limits", listOf("TOKENS_LIMIT", "CREDIT_LIMIT"), unit = 6),
        ),
    )

private val MinimaxQuota =
    VendorQuota(
        url = "https://api.minimaxi.com/v1/api/openplatform/coding_plan/remains",
        auth = "Bearer {key}",
        remainPct = "model_remains[0].current_interval_remaining_percent",
        weeklyRemainPct = "model_remains[0].current_weekly_remaining_percent",
        resetAtMs = "model_remains[0].end_time",
    )

val PetVendors: List<Vendor> =
    listOf(
        Vendor(
            id = "deepseek",
            name = "DeepSeek",
            currency = "CNY",
            keyRef = "DEEPSEEK_API_KEY",
            probeUrl = "https://api.deepseek.com/models",
            balance =
                VendorBalance(
                    url = "https://api.deepseek.com/user/balance",
                    remaining = "balance_infos[0].total_balance",
                ),
        ),
        Vendor(
            id = "openrouter",
            name = "OpenRouter",
            currency = "USD",
            keyRef = "OPENROUTER_API_KEY",
            balance =
                VendorBalance(
                    url = "https://openrouter.ai/api/v1/credits",
                    total = "data.total_credits",
                    used = "data.total_usage",
                ),
        ),
        Vendor(
            id = "siliconflow_cn",
            name = "硅基流动（CN）",
            currency = "CNY",
            keyRef = "SILICONFLOW_API_KEY",
            noBalanceApi = true,
            apiNote = "官方已下线 /user/info 余额接口",
            matchIds = listOf("siliconflow", "Qwen", "deepseek-ai"),
            probeUrl = "https://api.siliconflow.cn/v1/models",
        ),
        Vendor(
            id = "siliconflow_en",
            name = "硅基流动（EN）",
            currency = "USD",
            keyRef = "SILICONFLOW_API_KEY",
            noBalanceApi = true,
            apiNote = "同国内站，余额接口已停止服务",
            matchIds = listOf("siliconflow", "Qwen", "deepseek-ai"),
            probeUrl = "https://api.siliconflow.com/v1/models",
        ),
        Vendor(
            id = "moonshot",
            name = "Kimi / Moonshot（CN）",
            currency = "CNY",
            keyRef = "MOONSHOT_API_KEY",
            matchIds = listOf("moonshot", "kimi"),
            balance =
                VendorBalance(
                    url = "https://api.moonshot.cn/v1/users/me/balance",
                    remaining = "data.available_balance",
                ),
            probeUrl = "https://api.moonshot.cn/v1/models",
        ),
        Vendor(
            id = "moonshot_intl",
            name = "Kimi / Moonshot（国际）",
            currency = "USD",
            keyRef = "MOONSHOT_INTL_API_KEY",
            balance =
                VendorBalance(
                    url = "https://api.moonshot.ai/v1/users/me/balance",
                    remaining = "data.available_balance",
                ),
            probeUrl = "https://api.moonshot.ai/v1/models",
        ),
        Vendor(
            id = "stepfun",
            name = "阶跃星辰 StepFun",
            currency = "CNY",
            keyRef = "STEPFUN_API_KEY",
            matchIds = listOf("stepfun", "step-"),
            balance =
                VendorBalance(url = "https://api.stepfun.com/v1/accounts", remaining = "balance"),
        ),
        Vendor(
            id = "novita",
            name = "Novita AI",
            currency = "USD",
            keyRef = "NOVITA_API_KEY",
            matchIds = listOf("novita"),
            balance =
                VendorBalance(
                    url = "https://api.novita.ai/v3/user/balance",
                    remaining = "availableBalance",
                    scale = 0.0001,
                ),
        ),
        Vendor(
            id = "volcengine_ark",
            name = "火山方舟 Ark",
            currency = "CNY",
            keyRef = "ARK_API_KEY",
            noBalanceApi = true,
            apiNote = "余额需火山引擎 AK/SK 签名的 OpenAPI",
            matchIds = listOf("doubao", "ep-"),
            probeUrl = "https://ark.cn-beijing.volces.com/api/v3/models",
        ),
        Vendor(
            id = "zhipu_glm_coding",
            name = "智谱 GLM Coding Plan（订阅）",
            currency = "CNY",
            keyRef = "ZHIPU_API_KEY",
            kind = "quota",
            quota =
                VendorQuota(
                    url = "https://open.bigmodel.cn/api/monitor/usage/quota/limit",
                    auth = "{key}",
                    level = "data.level",
                    windows = ZhipuWindows,
                ),
            probeUrl = "https://open.bigmodel.cn/api/monitor/usage/quota/limit",
        ),
        Vendor(
            id = "kimi_coding",
            name = "Kimi Coding（订阅）",
            currency = "CNY",
            keyRef = "KIMI_CODING_KEY",
            kind = "quota",
            quota =
                VendorQuota(
                    url = "https://api.kimi.com/coding/v1/usages",
                    remain = "usage.remaining",
                    total = "usage.limit",
                    resetAt = "usage.resetTime",
                ),
            probeUrl = "https://api.kimi.com/coding/v1/usages",
        ),
        Vendor(
            id = "minimax_coding",
            name = "MiniMax Coding（订阅）",
            currency = "CNY",
            keyRef = "MINIMAX_API_KEY",
            kind = "quota",
            quota = MinimaxQuota,
            probeUrl = MinimaxQuota.url,
        ),
        Vendor(
            id = "opencode_go",
            name = "OpenCode Go（订阅）",
            currency = "USD",
            keyRef = "OPENCODE_GO_API_KEY",
            kind = "quota",
            quota =
                VendorQuota(
                    url = "https://opencode.ai/zen/go/v1/usage",
                    windows =
                        listOf(
                            VendorWindow(
                                "rolling",
                                "5h",
                                "usage.rolling.percent",
                                "usage.rolling.resetsAt",
                            ),
                            VendorWindow(
                                "weekly",
                                "周",
                                "usage.weekly.percent",
                                "usage.weekly.resetsAt",
                            ),
                            VendorWindow(
                                "monthly",
                                "月",
                                "usage.monthly.percent",
                                "usage.monthly.resetsAt",
                            ),
                        ),
                ),
            probeUrl = "https://opencode.ai/zen/go/v1/usage",
        ),
        Vendor(
            id = "openai_compat",
            name = "OpenAI 兼容中转站",
            currency = "USD",
            keyRef = "CUSTOM_API_KEY",
            needsBaseUrl = true,
            balance =
                VendorBalance(
                    url = "{base}/v1/dashboard/billing/subscription",
                    total = "hard_limit_usd",
                    usage =
                        VendorUsage(
                            "{base}/v1/dashboard/billing/usage",
                            "total_usage",
                            scale = 0.01,
                        ),
                ),
        ),
        Vendor(
            id = "custom",
            name = "自定义 HTTP",
            currency = "CNY",
            keyRef = "CUSTOM_API_KEY",
            balance = VendorBalance(),
        ),
        Vendor(
            id = "codex",
            name = "Codex（本地会话）",
            currency = "CNY",
            kind = "codex",
            balance = VendorBalance(auth = ""),
        ),
        Vendor(
            id = "openai",
            name = "OpenAI",
            currency = "USD",
            keyRef = "OPENAI_API_KEY",
            noBalanceApi = true,
            apiNote = "官方已下线 billing 余额接口",
            matchIds = listOf("gpt", "o1-", "o3-", "o4-", "chatgpt"),
            probeUrl = "https://api.openai.com/v1/models",
            balance = VendorBalance(),
        ),
        Vendor(
            id = "anthropic",
            name = "Anthropic Claude",
            currency = "USD",
            keyRef = "ANTHROPIC_API_KEY",
            noBalanceApi = true,
            apiNote = "官方无余额接口",
            matchIds = listOf("claude"),
            probeUrl = "https://api.anthropic.com/v1/models",
            balance = VendorBalance(auth = "x-api-key:{key};anthropic-version:2023-06-01"),
        ),
        Vendor(
            id = "gemini",
            name = "Google Gemini",
            currency = "USD",
            keyRef = "GEMINI_API_KEY",
            noBalanceApi = true,
            apiNote = "官方无余额接口，配额在控制台",
            matchIds = listOf("gemini"),
            probeUrl = "https://generativelanguage.googleapis.com/v1beta/models?key={key}",
            balance = VendorBalance(auth = ""),
        ),
        Vendor(
            id = "xai",
            name = "xAI Grok",
            currency = "USD",
            keyRef = "XAI_API_KEY",
            noBalanceApi = true,
            apiNote = "官方无公开余额接口",
            matchIds = listOf("grok"),
            probeUrl = "https://api.x.ai/v1/models",
            balance = VendorBalance(),
        ),
        Vendor(
            id = "groq",
            name = "Groq",
            currency = "USD",
            keyRef = "GROQ_API_KEY",
            noBalanceApi = true,
            apiNote = "官方无余额接口",
            matchIds = listOf("llama", "mixtral", "qwen", "deepseek", "gemma", "whisper"),
            probeUrl = "https://api.groq.com/openai/v1/models",
            balance = VendorBalance(),
        ),
        Vendor(
            id = "mistral",
            name = "Mistral AI",
            currency = "USD",
            keyRef = "MISTRAL_API_KEY",
            noBalanceApi = true,
            apiNote = "官方无余额接口",
            matchIds = listOf("mistral", "codestral", "magistral", "pixtral", "ministral"),
            probeUrl = "https://api.mistral.ai/v1/models",
            balance = VendorBalance(),
        ),
        Vendor(
            id = "together",
            name = "Together AI",
            currency = "USD",
            keyRef = "TOGETHER_API_KEY",
            noBalanceApi = true,
            apiNote = "官方无余额接口",
            matchIds = listOf("meta-llama", "Qwen", "deepseek", "mistralai", "nvidia"),
            probeUrl = "https://api.together.xyz/v1/models",
            balance = VendorBalance(),
        ),
        Vendor(
            id = "fireworks",
            name = "Fireworks AI",
            currency = "USD",
            keyRef = "FIREWORKS_API_KEY",
            noBalanceApi = true,
            apiNote = "官方无余额接口",
            matchIds = listOf("accounts/fireworks", "llama-v3", "qwen"),
            probeUrl = "https://api.fireworks.ai/inference/v1/models",
            balance = VendorBalance(),
        ),
        Vendor(
            id = "deepinfra",
            name = "DeepInfra",
            currency = "USD",
            keyRef = "DEEPINFRA_API_KEY",
            noBalanceApi = true,
            apiNote = "官方无余额接口",
            matchIds = listOf("meta-llama", "Qwen", "deepseek"),
            probeUrl = "https://api.deepinfra.com/v1/openai/models",
            balance = VendorBalance(),
        ),
        Vendor(
            id = "cerebras",
            name = "Cerebras",
            currency = "USD",
            keyRef = "CEREBRAS_API_KEY",
            noBalanceApi = true,
            apiNote = "官方无余额接口",
            matchIds = listOf("llama", "qwen"),
            probeUrl = "https://api.cerebras.ai/v1/models",
            balance = VendorBalance(),
        ),
        Vendor(
            id = "dashscope",
            name = "阿里云百炼（通义千问）",
            currency = "CNY",
            keyRef = "DASHSCOPE_API_KEY",
            noBalanceApi = true,
            apiNote = "云厂商，余额需阿里云 AK/SK",
            matchIds = listOf("qwen", "qwq", "qvq"),
            probeUrl = "https://dashscope.aliyuncs.com/compatible-mode/v1/models",
            balance = VendorBalance(),
        ),
        Vendor(
            id = "qianfan",
            name = "百度千帆（文心）",
            currency = "CNY",
            keyRef = "QIANFAN_API_KEY",
            noBalanceApi = true,
            apiNote = "云厂商，余额需百度云 AK/SK",
            matchIds = listOf("ernie"),
            probeUrl = "https://qianfan.baidubce.com/v2/models",
            balance = VendorBalance(),
        ),
        Vendor(
            id = "hunyuan",
            name = "腾讯混元",
            currency = "CNY",
            keyRef = "HUNYUAN_API_KEY",
            noBalanceApi = true,
            apiNote = "云厂商，余额需腾讯云密钥",
            matchIds = listOf("hunyuan"),
            probeUrl = "https://api.hunyuan.cloud.tencent.com/v1/models",
            balance = VendorBalance(),
        ),
        Vendor(
            id = "spark",
            name = "讯飞星火",
            currency = "CNY",
            keyRef = "SPARK_API_KEY",
            noBalanceApi = true,
            apiNote = "官方无余额接口",
            matchIds = listOf("spark", "generalv", "4.0ultra"),
            probeUrl = "https://spark-api-open.xf-yun.com/v1/models",
            balance = VendorBalance(),
        ),
        Vendor(
            id = "modelscope",
            name = "魔搭 ModelScope",
            currency = "CNY",
            keyRef = "MODELSCOPE_API_KEY",
            noBalanceApi = true,
            apiNote = "官方无余额接口",
            matchIds = listOf("Qwen", "deepseek", "MiniMax", "glm"),
            probeUrl = "https://api-inference.modelscope.cn/v1/models",
            balance = VendorBalance(),
        ),
        Vendor(
            id = "ollama",
            name = "本地模型（Ollama / LM Studio）",
            currency = "CNY",
            noBalanceApi = true,
            needsBaseUrl = true,
            apiNote = "本地推理没有余额概念",
            matchIds = listOf("llama", "qwen", "gemma", "deepseek", "mistral", "phi"),
            probeUrl = "{base}/v1/models",
            balance = VendorBalance(auth = ""),
        ),
        Vendor(
            id = "zhipu_glm_coding_intl",
            name = "智谱 GLM Coding Plan（国际 z.ai）",
            currency = "USD",
            keyRef = "ZHIPU_INTL_API_KEY",
            kind = "quota",
            quota =
                VendorQuota(
                    url = "https://api.z.ai/api/monitor/usage/quota/limit",
                    auth = "{key}",
                    level = "data.level",
                    windows = ZhipuWindows,
                ),
            probeUrl = "https://api.z.ai/api/monitor/usage/quota/limit",
        ),
        Vendor(
            id = "minimax_coding_intl",
            name = "MiniMax Coding（国际）",
            currency = "USD",
            keyRef = "MINIMAX_INTL_API_KEY",
            kind = "quota",
            quota =
                MinimaxQuota.copy(
                    url = "https://api.minimax.io/v1/api/openplatform/coding_plan/remains",
                ),
            probeUrl = "https://api.minimax.io/v1/api/openplatform/coding_plan/remains",
        ),
    )

fun petVendorOf(id: String): Vendor? = PetVendors.firstOrNull { it.id == id }

internal fun hostOf(url: String): String {
    val s = url.trim()
    val i = s.indexOf("://")
    if (i < 0) return ""
    val rest = s.substring(i + 3)
    val end = rest.indexOfFirst { it == '/' || it == '?' || it == '#' }
    val host = if (end < 0) rest else rest.substring(0, end)
    val at = host.lastIndexOf('@')
    val bare = if (at >= 0) host.substring(at + 1) else host

    val colon = bare.indexOf(':')
    return (if (colon >= 0) bare.substring(0, colon) else bare).lowercase()
}

private fun vendorHosts(v: Vendor): List<String> {
    val urls = listOfNotNull(v.probeUrl, v.balance?.url, v.balance?.usage?.url, v.quota?.url)
    return urls
        .filter { it.isNotBlank() && !it.contains("{base}") }
        .map { hostOf(it) }
        .filter { it.isNotEmpty() }
}

fun petVendorFor(baseUrl: String): Vendor? {
    val host = hostOf(baseUrl)
    if (host.isEmpty()) return null
    return PetVendors.firstOrNull { v ->
        vendorHosts(v).any { h -> host == h || host.endsWith(".$h") }
    }
}

internal fun vendorUrl(url: String, base: String, key: String): String =
    url.replace("{base}", base.trim().trimEnd('/')).replace("{key}", key)

private val DenyHeaders =
    setOf(
        "host",
        "content-length",
        "connection",
        "transfer-encoding",
        "te",
        "upgrade",
        "cookie",
        "proxy-authorization",
        "proxy-connection",
        "keep-alive",
    )

private val HeaderNameRe = Regex("^[!#$%&'*+\\-.^_`|~0-9A-Za-z]+$")

internal fun vendorHeaders(auth: String, key: String): Map<String, String> {
    val out = LinkedHashMap<String, String>()
    for (seg in auth.split(';')) {
        val s = seg.trim()
        if (s.isEmpty()) continue
        val i = s.indexOf(':')
        if (i == 0) continue
        val name = (if (i > 0) s.substring(0, i) else "Authorization").trim()
        val value =
            (if (i > 0) s.substring(i + 1) else s).trim().replace("\r", " ").replace("\n", " ")
        if (name.isEmpty() || value.isEmpty()) continue
        if (name.length > 64 || !HeaderNameRe.matches(name)) continue
        if (name.lowercase() in DenyHeaders) continue
        if (out.size >= 10 && !out.containsKey(name)) continue
        out[name] = value.replace("{key}", key)
    }
    return out
}

internal fun pickJsonPath(root: Any?, path: String): Any? {
    if (root == null || path.isBlank()) return null
    val parts = path.replace(Regex("\\[(\\d+)]"), ".$1").split('.').filter { it.isNotEmpty() }
    var cur: Any? = root
    for (p in parts) {
        cur =
            when (val node = cur) {
                is JSONObject -> node.opt(p).takeUnless { it == null || it === JSONObject.NULL }
                is JSONArray ->
                    p.toIntOrNull()?.takeIf { it in 0 until node.length() }?.let { node.opt(it) }
                else -> null
            } ?: return null
    }
    return cur
}

internal fun apiNum(v: Any?, scale: Double = 1.0): Double? {
    val n =
        when (v) {
            is Number -> v.toDouble()
            is String -> v.trim().toDoubleOrNull()
            else -> null
        } ?: return null
    if (n.isNaN() || n.isInfinite()) return null
    return if (scale > 0.0 && scale != 1.0) n * scale else n
}

internal fun pickQuotaEntry(data: Any?, pick: VendorPick): JSONObject? {
    val arr = pickJsonPath(data, pick.list) as? JSONArray ?: return null
    for (i in 0 until arr.length()) {
        val it = arr.optJSONObject(i) ?: continue
        if (pick.types.isNotEmpty() && it.optString("type") !in pick.types) continue
        if (pick.unit != null && it.optInt("unit", Int.MIN_VALUE) != pick.unit) continue
        if (pick.number != null && it.optInt("number", Int.MIN_VALUE) != pick.number) continue
        return it
    }
    return null
}

internal fun vendorParseBalance(v: Vendor, body: String, usageBody: String? = null): VendorMoney? {
    val b = v.balance ?: return null
    val root = runCatching { JSONObject(body) }.getOrNull() ?: return null
    var remaining: Double? = null
    var total: Double? = null
    var used = 0.0
    if (b.remaining.isNotBlank()) remaining = apiNum(pickJsonPath(root, b.remaining), b.scale)
    if (b.total.isNotBlank()) total = apiNum(pickJsonPath(root, b.total), b.scale)
    if (b.used.isNotBlank()) used += apiNum(pickJsonPath(root, b.used), b.scale) ?: 0.0
    if (usageBody != null && b.usage != null) {
        val u = runCatching { JSONObject(usageBody) }.getOrNull()
        if (u != null) used += apiNum(pickJsonPath(u, b.usage.used), b.usage.scale) ?: 0.0
    }
    if (remaining == null && total != null) remaining = total - used
    if (remaining == null) return null
    return VendorMoney(remaining, total, used)
}

internal fun vendorParseQuota(v: Vendor, body: String): VendorQuotaValue? {
    val q = v.quota ?: return null
    val data = runCatching { JSONObject(body) }.getOrNull() ?: return null
    val root: Any? = q.pick?.let { pickQuotaEntry(data, it) } ?: data
    var usedPct: Double? = null
    var remainPct: Double? = null
    var resetAt = ""
    var level = ""
    var weeklyUsedPct: Double? = null
    if (q.percent.isNotBlank()) usedPct = apiNum(pickJsonPath(root, q.percent))
    if (q.remainPct.isNotBlank()) {
        val p = apiNum(pickJsonPath(root, q.remainPct))
        if (p != null) {
            remainPct = p
            if (usedPct == null) usedPct = (100.0 - p).coerceAtLeast(0.0)
        }
    }
    if (q.weeklyRemainPct.isNotBlank()) {
        val p = apiNum(pickJsonPath(root, q.weeklyRemainPct))
        if (p != null) weeklyUsedPct = (100.0 - p).coerceAtLeast(0.0)
    }
    if (q.remain.isNotBlank() && q.total.isNotBlank()) {
        val r0 = apiNum(pickJsonPath(root, q.remain))
        val t0 = apiNum(pickJsonPath(root, q.total))
        if (r0 != null && t0 != null && t0 != 0.0) {
            val rp = (r0 / t0 * 100.0).coerceIn(0.0, 100.0)
            remainPct = rp
            usedPct = 100.0 - rp
        }
    }
    if (q.resetAt.isNotBlank()) resetAt = pickJsonPath(root, q.resetAt)?.toString().orEmpty()
    if (q.resetAtMs.isNotBlank())
        apiNum(pickJsonPath(root, q.resetAtMs))?.let { resetAt = it.toLong().toString() }
    if (q.level.isNotBlank()) level = pickJsonPath(data, q.level)?.toString().orEmpty()
    val windows = ArrayList<QuotaWindow>()
    for (w in q.windows) {
        val wroot: Any? = w.pick?.let { pickQuotaEntry(data, it) } ?: data
        var p = if (w.percent.isNotBlank()) apiNum(pickJsonPath(wroot, w.percent)) else null
        if (p != null) p = p.coerceIn(0.0, 100.0)
        val r =
            if (w.resetAt.isNotBlank()) {
                pickJsonPath(wroot, w.resetAt)?.takeUnless { it == "" }?.toString().orEmpty()
            } else ""
        if (p == null && r.isEmpty()) continue
        windows.add(QuotaWindow(w.key, w.label, p, r))
    }
    if (windows.isNotEmpty()) {
        val w0 = windows[0]
        if (usedPct == null && w0.usedPct != null) usedPct = w0.usedPct
        if (resetAt.isEmpty() && w0.resetAt.isNotEmpty()) resetAt = w0.resetAt
        if (weeklyUsedPct == null) {
            weeklyUsedPct = windows.firstOrNull { it.key == "weekly" || it.label == "周" }?.usedPct
        }
    }
    if (usedPct == null && remainPct == null && resetAt.isEmpty() && windows.isEmpty()) return null
    return VendorQuotaValue(usedPct, remainPct, resetAt, level, weeklyUsedPct, windows)
}

fun vendorQuotaText(q: VendorQuotaValue): String {
    fun pct(v: Double): String =
        String.format(java.util.Locale.ROOT, "%.0f%%", v.coerceIn(0.0, 100.0))
    if (q.windows.isNotEmpty()) {
        return q.windows
            .filter { it.usedPct != null }
            .joinToString(" · ") { "${it.label} ${pct(it.usedPct!!)}" }
    }
    val u = q.usedPct ?: return ""
    return pct(u)
}
