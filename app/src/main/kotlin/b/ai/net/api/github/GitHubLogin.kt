/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-24 22:10:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.net.api.github

import b.ai.App
import b.ai.core.cfg.secret.Secret
import b.ai.core.data.io.store.Layout
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

object GitHubLogin {
    private const val K_COOKIE = "gh_cookie"
    private const val K_USER = "gh_user"
    private const val K_FACE = "gh_face"
    private const val UA =
        "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) " +
            "Chrome/124.0.0.0 Mobile Safari/537.36"
    private val META_A = Regex("name=\"user-login\"\\s+content=\"([^\"]+)\"")
    private val META_B = Regex("content=\"([^\"]+)\"\\s+name=\"user-login\"")

    val logged: Boolean
        get() = Secret.get(K_COOKIE).isNotBlank()

    fun cookie(): String = Secret.get(K_COOKIE)

    fun user(): String = Secret.get(K_USER)

    fun avatarUrl(): String {
        val u = user()
        return if (u.isBlank()) "" else "https://github.com/$u.png?size=200"
    }

    fun adopt(raw: String): Result<String> {
        val ck = clean(raw)
        if (ck.isBlank())
            return Result.failure(IllegalStateException("没读到 cookie：至少要包含 user_session"))
        val name =
            who(ck)
                ?: return Result.failure(
                    IllegalStateException("这串 cookie 没被 GitHub 认成登录态（可能过期或复制不全），重新登录再试"),
                )
        Secret.put(K_COOKIE, ck)
        Secret.put(K_USER, name)
        Secret.put(K_FACE, avatarUrl())
        return Result.success(name)
    }

    fun logout() {
        Secret.put(K_COOKIE, "")
        Secret.put(K_USER, "")
        Secret.put(K_FACE, "")
    }

    fun face(): String {
        val u = user()
        if (u.isBlank()) return ""
        val d = Layout.dir(App.self, Layout.FACE).apply { runCatching { mkdirs() } }
        val f = File(d, "gh-" + u.replace(Regex("[^A-Za-z0-9_.-]"), "_") + ".png")
        if (f.length() > 0L) return f.absolutePath
        val url = Secret.get(K_FACE).ifBlank { avatarUrl() }
        if (url.isBlank()) return ""
        val ok = runCatching {
            val c = URL(url).openConnection() as HttpURLConnection
            c.connectTimeout = 8_000
            c.readTimeout = 15_000
            c.setRequestProperty("User-Agent", UA)
            try {
                c.inputStream.use { ins -> f.outputStream().use { out -> ins.copyTo(out) } }
            } finally {
                c.disconnect()
            }
            f.length() > 0L
        }
            .getOrDefault(false)
        if (!ok) {
            runCatching { f.delete() }
            return ""
        }
        return f.absolutePath
    }

    private fun clean(raw: String): String {
        val lines = raw.split('\n', '\r').map { it.trim() }.filter { it.contains('=') }
        val hit = lines.firstOrNull { it.contains("user_session") } ?: lines.firstOrNull().orEmpty()
        return hit.removePrefix("Cookie:").removePrefix("cookie:").trim()
    }

    private fun who(ck: String): String? = runCatching {
        val c = URL("https://github.com/").openConnection() as HttpURLConnection
        c.instanceFollowRedirects = true
        c.connectTimeout = 10_000
        c.readTimeout = 20_000
        c.setRequestProperty("User-Agent", UA)
        c.setRequestProperty("Accept", "text/html,application/xhtml+xml")
        c.setRequestProperty("Cookie", ck)
        val html =
            try {
                c.inputStream.bufferedReader().use { it.readText() }
            } finally {
                c.disconnect()
            }
        (META_A.find(html) ?: META_B.find(html))?.groupValues?.get(1)
    }
        .getOrNull()
        ?.trim()
        ?.takeIf { it.isNotBlank() }
}
