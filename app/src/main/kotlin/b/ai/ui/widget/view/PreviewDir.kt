/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-21
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.widget.view

import android.net.Uri
import android.webkit.WebResourceResponse
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileInputStream

internal const val PREVIEW_ORIGIN = "https://preview.local"

// Virtual prefix that maps requests to the bundled assets instead of the file directory
internal const val PREVIEW_ASSET_PREFIX = "/__assets__/"

internal fun previewAssetUrl(assetPath: String): String =
    PREVIEW_ORIGIN + PREVIEW_ASSET_PREFIX + assetPath

internal fun previewBaseUrl(path: String): String? {
    val dir = path.substringBeforeLast('/', "")
    if (dir.isEmpty()) return null
    return PREVIEW_ORIGIN + Uri.encode(dir, "/") + "/"
}

internal fun previewFileUrl(path: String): String? {
    val base = previewBaseUrl(path) ?: return null
    val name = path.substringAfterLast('/')
    if (name.isEmpty()) return null
    return base + Uri.encode(name)
}

internal fun previewMime(name: String): String =
    when (name.substringAfterLast('.', "").lowercase()) {
        "html",
        "htm",
        "xhtml" -> "text/html"
        "css" -> "text/css"
        "js",
        "mjs" -> "text/javascript"
        "json" -> "application/json"
        "svg" -> "image/svg+xml"
        "png" -> "image/png"
        "jpg",
        "jpeg" -> "image/jpeg"
        "gif" -> "image/gif"
        "webp" -> "image/webp"
        "ico" -> "image/x-icon"
        "ktx2" -> "image/ktx2"
        "glb" -> "model/gltf-binary"
        "gltf" -> "model/gltf+json"
        "stl" -> "model/stl"
        "wasm" -> "application/wasm"
        "woff2" -> "font/woff2"
        "woff" -> "font/woff"
        "ttf" -> "font/ttf"
        "otf" -> "font/otf"
        "mp4" -> "video/mp4"
        "webm" -> "video/webm"
        "mp3" -> "audio/mpeg"
        "wav" -> "audio/wav"
        "ogg" -> "audio/ogg"
        "xml" -> "application/xml"
        "txt",
        "md",
        "csv",
        "log",
        "glsl",
        "vert",
        "frag" -> "text/plain"
        else -> "application/octet-stream"
    }

private fun isText(mime: String): Boolean =
    mime.startsWith("text/") ||
        mime == "application/json" ||
        mime == "application/xml" ||
        mime == "image/svg+xml"

internal fun previewResponse(url: String, baseUrl: String?): WebResourceResponse? {
    val req = Uri.parse(url)
    if (req.host != "preview.local") return null
    val path = req.path ?: return notFound()
    // Bundled assets live behind their own prefix and never touch the file jail
    if (path.startsWith(PREVIEW_ASSET_PREFIX)) return assetResponse(path.removePrefix(PREVIEW_ASSET_PREFIX))
    // Anything else on our origin is unknown, a 404 keeps the WebView from trying real DNS
    if (baseUrl == null) return notFound()
    val root =
        runCatching { File(Uri.parse(baseUrl).path.orEmpty()).canonicalFile }.getOrNull()
            ?: return notFound()
    val file = runCatching { File(path).canonicalFile }.getOrNull() ?: return notFound()

    if (!file.path.startsWith(root.path + File.separator)) return notFound()
    if (!file.isFile || !file.canRead()) return notFound()
    val mime = previewMime(file.name)
    return runCatching {
        // Content-Length is deliberately left out: intercepted streams must not be length pinned
        val headers =
            hashMapOf(
                "Access-Control-Allow-Origin" to "*",
                "Cache-Control" to "no-store",
            )
        WebResourceResponse(
            mime,
            if (isText(mime)) "utf-8" else null,
            200,
            "OK",
            headers,
            FileInputStream(file),
        )
    }
        .getOrElse { notFound() }
}

// Serves one file from the packaged assets folder with the same mime rules as plain files
private fun assetResponse(assetPath: String): WebResourceResponse {
    val ctx = runCatching { b.ai.App.self }.getOrNull() ?: return notFound()
    if (assetPath.isBlank() || assetPath.contains("..")) return notFound()
    val bytes =
        runCatching { ctx.assets.open(assetPath).use { it.readBytes() } }.getOrNull()
            ?: return notFound()
    val mime = previewMime(assetPath)
    val headers =
        hashMapOf(
            "Access-Control-Allow-Origin" to "*",
            "Cache-Control" to "no-store",
        )
    return WebResourceResponse(
        mime,
        if (isText(mime)) "utf-8" else null,
        200,
        "OK",
        headers,
        ByteArrayInputStream(bytes),
    )
}

private fun notFound(): WebResourceResponse =
    WebResourceResponse(
        "text/plain",
        "utf-8",
        404,
        "Not Found",
        emptyMap(),
        ByteArrayInputStream(ByteArray(0)),
    )