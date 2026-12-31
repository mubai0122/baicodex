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

package b.ai.core.data.io.store

data class ShareLine(
    val user: Boolean,
    val text: String,
    val think: String = "",
    val images: List<String> = emptyList(),
    val files: List<String> = emptyList(),
)

enum class SharePlatform(val tag: String) {
    CHATGPT("ChatGPT"),
    GEMINI("Gemini"),
    DOUBAO("豆包"),
    DEEPSEEK("DeepSeek"),
}
