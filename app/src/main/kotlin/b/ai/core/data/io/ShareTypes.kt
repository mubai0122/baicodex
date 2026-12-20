/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-20
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.core.data.io

/**
 * Vocabulary shared by every share link importer.
 *
 * The importers differ only in how they reach the conversation and which JSON path holds the
 * text. Once parsed they all speak [ShareLine], so the writer, the session title suffix and the
 * "import all / pick some" dialog stay the same for every platform.
 */

/** One message pulled out of a share page, before it is written to the database */
data class ShareLine(
    val user: Boolean,
    val text: String,
    val think: String = "",
    val images: List<String> = emptyList(),
    val files: List<String> = emptyList()
) //one share message

/** The platform a share link belongs to; the tag becomes the session title suffix */
enum class SharePlatform(val tag: String) {
    CHATGPT("ChatGPT"),
    GEMINI("Gemini"),
    DOUBAO("豆包"),
    DEEPSEEK("DeepSeek")
} //share source