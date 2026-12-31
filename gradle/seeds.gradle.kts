/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-27 03:05:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Build time seed reader. Non prompt seeds still come from local.properties,
 * while the whole prompt body set (the Chinese source text plus the four
 * translated tables) lives in gradle/prompt.gradle.kts, a file kept out of git.
 * This script merges both sources into one lookup that the app module turns
 * into BuildConfig fields, and exposes the translated tables so the app can
 * generate its Kotlin lookup tables at build time.
 */
import java.util.Properties

// Plain seeds: credentials, ports and anything that is not prompt text.
val seedProps: Properties = Properties().also { p ->
    val f = rootProject.file("local.properties")
    if (f.exists()) f.reader(Charsets.UTF_8).use { p.load(it) }
}

val seedCredOn: Boolean = rootProject.findProperty("allowSeedCred")?.toString() == "1"

// Prompt store script is optional: without it the build still succeeds and
// every prompt falls back to the short strings compiled into PromptStore.
val promptScript = rootProject.file("gradle/prompt.gradle.kts")
if (promptScript.isFile) apply(from = promptScript)

@Suppress("UNCHECKED_CAST")
val promptZh: Map<String, String> =
    (rootProject.extensions.extraProperties.properties["promptZh"] as? Map<String, String>).orEmpty()

@Suppress("UNCHECKED_CAST")
val promptTrans: Map<String, Map<String, String>> =
    (rootProject.extensions.extraProperties.properties["promptTrans"] as? Map<String, Map<String, String>>).orEmpty()

val seedIndex: List<List<String>> = listOf(
    listOf("SEED_NETEASE_PRESET", "seed.netease.preset"),
    listOf("SEED_NETEASE_IV", "seed.netease.iv"),
    listOf("SEED_NETEASE_RSA_N", "seed.netease.rsa.n"),
    listOf("SEED_NETEASE_RSA_E", "seed.netease.rsa.e"),
    listOf("SEED_A2A_TOKEN", "seed.a2a.token"),
    listOf("SEED_LAN_CODE", "seed.lan.code"),
    listOf("SEED_LAN_PORT", "seed.lan.port"),
    listOf("SEED_TEAM_PORT", "seed.team.port"),
    listOf("SEED_USAGE_WIDEVINE", "seed.usage.widevine"),
    listOf("SEED_USAGE_PATH", "seed.usage.path"),
    listOf("SEED_PROMPT_MODE_PLAN", "seed.prompt.mode.plan"),
    listOf("SEED_PROMPT_MODE_STANDARD", "seed.prompt.mode.standard"),
    listOf("SEED_PROMPT_MODE_CODE", "seed.prompt.mode.code"),
    listOf("SEED_PROMPT_MODE_MINIMAL", "seed.prompt.mode.minimal"),
    listOf("SEED_PROMPT_MODE_CREATOR", "seed.prompt.mode.creator"),
    listOf("SEED_PROMPT_RULES_BOUND", "seed.prompt.rules.bound"),
    listOf("SEED_PROMPT_RULES_ABS", "seed.prompt.rules.abs"),
    listOf("SEED_PROMPT_RULE_MASK", "seed.prompt.rule.mask"),
    listOf("SEED_PROMPT_CARE", "seed.prompt.care"),
    listOf("SEED_PROMPT_SEARCH_ON", "seed.prompt.search.on"),
    listOf("SEED_PROMPT_SEARCH_OFF", "seed.prompt.search.off"),
    listOf("SEED_PROMPT_NO_TOOL", "seed.prompt.no.tool"),
    listOf("SEED_PROMPT_NO_VISION", "seed.prompt.no.vision"),
    listOf("SEED_PROMPT_WS_NONE", "seed.prompt.ws.none"),
    listOf("SEED_PROMPT_WS_BOUND", "seed.prompt.ws.bound"),
    listOf("SEED_PROMPT_TOOL_HINT", "seed.prompt.tool.hint"),
    listOf("SEED_PROMPT_SCREEN_STEP", "seed.prompt.screen.step"),
    listOf("SEED_PROMPT_SUMMARY", "seed.prompt.summary"),
    listOf("SEED_PROMPT_TITLE", "seed.prompt.title"),
    listOf("SEED_PROMPT_OPTIMIZER", "seed.prompt.optimizer"),
    listOf("SEED_PROMPT_MEM_ORGANIZER", "seed.prompt.mem.organizer"),
    listOf("SEED_PROMPT_SUB_AGENT", "seed.prompt.sub.agent"),
    listOf("SEED_PROMPT_MEM_SCAN", "seed.prompt.mem.scan"),
    listOf("SEED_PROMPT_ENV_BLOCK", "seed.prompt.env.block"),
    listOf("SEED_PROMPT_DIAGRAM_RULE", "seed.prompt.diagram.rule"),
    listOf("SEED_PROMPT_SKILL_LIST", "seed.prompt.skill.list")
)

// Properties key to prompt store key. seedLiteral is invoked with the
// properties name (row[1]), so the alias table has to use the same shape.
val seedPromptAlias: Map<String, String> = mapOf("skill.list" to "skill.head")

val seedPromptKeys: Map<String, String> = seedIndex
    .filter { it[1].startsWith("seed.prompt.") }
    .associate { row ->
        val short = row[1].removePrefix("seed.prompt.")
        row[1] to seedPromptAlias.getOrDefault(short, short)
    }

// Resolve one seed: prompt store first, then local.properties, then the default.
val seedFn: (String, String) -> String = { key, def ->
    val fromPrompt = seedPromptKeys[key]?.let { promptZh[it] }
    when {
        !fromPrompt.isNullOrBlank() -> fromPrompt
        !seedCredOn && (key == "seed.a2a.token" || key == "seed.lan.code") -> def
        else -> seedProps.getProperty(key)?.trim()?.takeIf { it.isNotEmpty() } ?: def
    }
}

val seedLiteralFn: (String, String) -> String = { key, def ->
    val v = seedFn(key, def)
        .replace("\\", "\\\\")
        .replace("\"", "\\\"")
        .replace("\r", "")
        .replace("\n", "\\n")
        .replace("\t", "\\t")
    "\"$v\""
}

rootProject.extensions.extraProperties.set("seedFn", seedFn)
rootProject.extensions.extraProperties.set("seedIndex", seedIndex)
rootProject.extensions.extraProperties.set("seedLiteralFn", seedLiteralFn)
rootProject.extensions.extraProperties.set("promptTrans", promptTrans)