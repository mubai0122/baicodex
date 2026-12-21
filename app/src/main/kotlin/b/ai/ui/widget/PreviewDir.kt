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

/**
 * Directory backed preview origin for the in app WebView.
 *
 * file:// pages are treated as opaque origins: fetch / XHR to a sibling resource (a .glb model,
 * a json manifest, a js module) is blocked by the WebView, so a page that loads its assets by
 * script renders empty. The preview therefore serves the whole directory from a synthetic https
 * origin and answers every request through shouldInterceptRequest, which keeps the page and its
 * assets same origin without opening a socket.
 */

package b.ai.ui.widget

import android.net.Uri
import android.webkit.WebResourceResponse
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileInputStream

/** Synthetic origin the preview document is loaded from. It never resolves to a real host. */
internal const val PREVIEW_ORIGIN = "https://preview.local"

/**
 * Base url for a file backed preview: the directory holding the file, addressed on [PREVIEW_ORIGIN]
 * so relative links resolve inside the same origin. Returns null when the path has no directory.
 */
internal fun previewBaseUrl(path: String): String? {
    val dir = path.substringBeforeLast('/', "")
    if (dir.isEmpty()) return null
    return PREVIEW_ORIGIN + Uri.encode(dir, "/") + "/"
} //同目录 baseUrl

/**
 * Address the file itself on the synthetic origin (directory base plus its percent encoded name).
 *
 * The WebView then streams the document straight from disk through [previewResponse] instead of
 * carrying a many megabyte String through loadDataWithBaseURL, which is what made large HTML
 * files slow or impossible to preview.
 */
internal fun previewFileUrl(path: String): String? {
    val base = previewBaseUrl(path) ?: return null
    val name = path.substringAfterLast('/')
    if (name.isEmpty()) return null
    return base + Uri.encode(name)
} //文件自身的预览地址

/** Mime type of a preview asset, decided by extension: the WebView needs it to decode binaries. */
internal fun previewMime(name: String): String = when (name.substringAfterLast('.', "").lowercase()) {
    "html", "htm", "xhtml" -> "text/html"
    "css" -> "text/css"
    "js", "mjs" -> "text/javascript"
    "json" -> "application/json"
    "svg" -> "image/svg+xml"
    "png" -> "image/png"
    "jpg", "jpeg" -> "image/jpeg"
    "gif" -> "image/gif"
    "webp" -> "image/webp"
    "ico" -> "image/x-icon"
    "ktx2" -> "image/ktx2"
    "glb" -> "model/gltf-binary"
    "gltf" -> "model/gltf+json"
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
    "txt", "md", "csv", "log", "glsl", "vert", "frag" -> "text/plain"
    else -> "application/octet-stream"
} //按扩展名判 mime

/** Text like types are handed back utf-8; everything else keeps the stream as raw bytes. */
private fun isText(mime: String): Boolean =
    mime.startsWith("text/") || mime == "application/json" || mime == "application/xml" || mime == "image/svg+xml"

/**
 * Serve one request for a file preview rooted at [baseUrl] (the value returned by [previewBaseUrl]).
 *
 * Returns null when the request does not belong to this preview, so the caller can fall through to
 * the default WebView behaviour. Requests escaping the preview directory are refused with 404.
 */
internal fun previewResponse(url: String, baseUrl: String?): WebResourceResponse? {
    if (baseUrl == null) return null
    val req = Uri.parse(url)
    if (req.host != "preview.local") return null
    val root = runCatching { File(Uri.parse(baseUrl).path.orEmpty()).canonicalFile }.getOrNull() ?: return notFound()
    val path = req.path ?: return notFound()
    val file = runCatching { File(path).canonicalFile }.getOrNull() ?: return notFound()
    // Only files inside the previewed directory are reachable: the page cannot walk up the tree
    if (!file.path.startsWith(root.path + File.separator)) return notFound()
    if (!file.isFile || !file.canRead()) return notFound()
    val mime = previewMime(file.name)
    return runCatching {
        val headers = hashMapOf(
            "Access-Control-Allow-Origin" to "*",
            "Cache-Control" to "no-store",
            "Content-Length" to file.length().toString()
        )
        WebResourceResponse(mime, if (isText(mime)) "utf-8" else null, 200, "OK", headers, FileInputStream(file))
    }.getOrElse { notFound() }
} //拦截预览资源

/** Empty 404 handed to the WebView when an asset is missing or outside the preview directory. */
private fun notFound(): WebResourceResponse =
    WebResourceResponse("text/plain", "utf-8", 404, "Not Found", emptyMap(), ByteArrayInputStream(ByteArray(0)))