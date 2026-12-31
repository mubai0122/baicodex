/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:08
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.core.model.provider

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import b.ai.core.data.io.store.Layout
import b.ai.native.net.Net
import com.caverock.androidsvg.SVG
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileOutputStream
import java.net.URI

private const val INK_LIFTED_GREY: Int = 0x00E4E6EA

private const val INK_DARKENED_GREY: Int = 0x005A6068

object Brands {

    private const val SIDE = 96

    private const val CACHE_VER = "v5"

    private val mem = HashMap<String, ImageBitmap?>()

    private val byId = HashMap<String, ImageBitmap?>()

    private val failAt = HashMap<String, Long>()

    private const val FAIL_KEEP = 60L * 60 * 1000

    // Provider id to the vendored svg under assets/brands, only the coding tool vendors ship one
    internal val BUNDLED: Map<String, String> =
        mapOf("codex" to "codex", "claudecode" to "claudecode", "opencode" to "opencode")

    private val OFFICIAL =
        listOf(
            "deepseek.com" to "deepseek",
            "xiaomi.com" to "xiaomimimo",
            "mi.com" to "xiaomimimo",
            "xiaomimimo.com" to "xiaomimimo",
            "aliyun.com" to "qwen",
            "aliyuncs.com" to "qwen",
            "bigmodel.cn" to "zhipu",
            "zhipuai.cn" to "zhipu",
            "z.ai" to "zhipu",
            "moonshot.cn" to "moonshot",
            "moonshot.ai" to "moonshot",
            "kimi.com" to "kimi",
            "volcengine.com" to "volcengine",
            "volces.com" to "doubao",
            "openai.com" to "openai",
            "anthropic.com" to "claude",
            "claude.ai" to "claude",
            "google.com" to "gemini",
            "googleapis.com" to "gemini",
            "x.ai" to "grok",
            "tencent.com" to "hunyuan",
            "tencentcloud.com" to "tencentcloud",
            "baidu.com" to "wenxin",
            "baidubce.com" to "baiducloud",
            "mistral.ai" to "mistral",
            "siliconflow.cn" to "siliconcloud",
            "siliconflow.com" to "siliconcloud",
            "openrouter.ai" to "openrouter",
            "ollama.com" to "ollama",
            "ollama.ai" to "ollama",
            "minimax.io" to "minimax",
            "minimaxi.com" to "minimax",
            "stepfun.com" to "stepfun",
            "huggingface.co" to "huggingface",
            "groq.com" to "groq",
            "nvidia.com" to "nvidia",
            "cohere.com" to "cohere",
            "cohere.ai" to "cohere",
            "perplexity.ai" to "perplexity",
            "together.xyz" to "together",
            "together.ai" to "together",
            "novita.ai" to "novita",
            "deepinfra.com" to "deepinfra",
            "replicate.com" to "replicate",
            "fireworks.ai" to "fireworks",
            "azure.com" to "azure",
            "cloudflare.com" to "cloudflare",
            "amazonaws.com" to "bedrock",
            "iflytek.com" to "spark",
            "xfyun.cn" to "spark",
            "baichuan-ai.com" to "baichuan",
            "01.ai" to "yi",
            "lingyiwanwu.com" to "yi",
            "sensenova.cn" to "sensenova",
        )

    private fun official(host: String): String? =
        OFFICIAL.firstOrNull { host == it.first || host.endsWith("." + it.first) }?.second

    private fun dir(ctx: Context): File =
        Layout.dir(ctx, Layout.BRAND).apply { runCatching { mkdirs() } }

    private val SUBS =
        setOf("api", "www", "open", "chat", "portal", "console", "llm", "gateway", "server", "v1")

    fun domain(baseUrl: String): String? {
        val h = runCatching { URI(baseUrl.trim()).host }.getOrNull() ?: return null
        val p = h.lowercase().split('.').filter { it.isNotBlank() }
        if (p.size < 2) return null
        var i = 0
        while (i < p.size - 2 && p[i] in SUBS) i++
        return p.drop(i).joinToString(".")
    }

    private fun keyOf(id: String, baseUrl: String, hint: String): String {
        val host = runCatching { URI(baseUrl.trim()).host }.getOrNull().orEmpty().lowercase()
        val h = hint.trim().lowercase()
        return CACHE_VER + "|" + id + "|" + host + (if (h.isBlank()) "" else "|" + h)
    }

    private fun baseKey(id: String): String = CACHE_VER + "|" + id

    fun cached(id: String, baseUrl: String = "", hint: String = ""): ImageBitmap? =
        mem[keyOf(id, baseUrl, hint)] ?: byId[id]

    private fun fileOf(ctx: Context, key: String): File =
        File(dir(ctx), "b" + Integer.toHexString(key.hashCode()) + ".png")

    fun ensure(
        ctx: Context,
        id: String,
        baseUrl: String,
        name: String = "",
        hint: String = "",
    ): ImageBitmap? {
        val key = keyOf(id, baseUrl, hint)
        if (mem.containsKey(key)) {

            mem[key]?.let {
                return it
            }
            val t = failAt[key] ?: 0L
            if (System.currentTimeMillis() - t < FAIL_KEEP) return byId[id]
        }

        for (k in listOf(key, baseKey(id))) {
            val f = fileOf(ctx, k)
            if (!f.exists()) continue

            val b = runCatching { BitmapFactory.decodeFile(f.absolutePath) }.getOrNull()
            if (b != null) {
                val img = b.asImageBitmap()
                mem[key] = img
                byId[id] = img
                return img
            }
            runCatching { f.delete() }
        }
        val img =
            fetch(id, baseUrl, name, hint)?.let { bmp ->
                for (k in listOf(key, baseKey(id))) runCatching {
                    val f = fileOf(ctx, k)
                    FileOutputStream(f).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
                    f.setLastModified(System.currentTimeMillis())
                }
                bmp.asImageBitmap()
            }
        mem[key] = img
        if (img == null) {
            failAt[key] = System.currentTimeMillis()
            return byId[id]
        }
        byId[id] = img
        return img
    }

    private fun fetch(id: String, baseUrl: String, name: String = "", hint: String = ""): Bitmap? {
        // Bundled marks win over the network, so an offline install still shows the brand icon
        bundled(id)?.let {
            return it
        }
        val own = domain(baseUrl)
        val brand = own?.let { official(it) }
        if (own == null) return siteIcon(baseUrl)
        if (brand == null) {

            faviconAt(own)?.let {
                return it
            }
            return siteIcon(baseUrl)
        }

        lobehub(brand)?.let {
            return it
        }

        Net.fetch("https://cdn.simpleicons.org/$brand")?.let { bytes ->
            svgBitmap(bytes)?.let {
                return it
            }
        }
        faviconAt(own)?.let {
            return it
        }
        return siteIcon(baseUrl)
    }

    // Vendored marks for the coding tool vendors, kept in assets so they never depend on the network
    private fun bundled(id: String): Bitmap? {
        val slug = BUNDLED[id] ?: return null
        val ctx = b.ai.App.self
        val bytes =
            runCatching { ctx.assets.open("brands/$slug.svg").use { it.readBytes() } }.getOrNull()
                ?: return null
        return svgBitmap(bytes)
    }

    private fun lobehub(slug: String): Bitmap? {
        for (name in listOf("$slug-color", slug)) {
            for (u in lobeUrls(name)) {
                val bytes = Net.fetch(u) ?: continue
                val bmp = svgBitmap(bytes) ?: continue
                return bmp
            }
        }
        return null
    }

    private fun lobeUrls(n: String): List<String> =
        listOf(
            "https://raw.githubusercontent.com/lobehub/lobe-icons/master/packages/static-svg/icons/$n.svg",
            "https://registry.npmmirror.com/@lobehub/icons-static-svg/latest/files/icons/$n.svg",
            "https://cdn.jsdelivr.net/npm/@lobehub/icons-static-svg@latest/icons/$n.svg",
        )

    private fun faviconAt(d: String): Bitmap? {
        val list =
            listOf(
                "https://api.iowen.cn/favicon/$d.png",
                "https://www.google.com/s2/favicons?sz=128&domain=$d",
                "https://$d/apple-touch-icon.png",
                "https://$d/favicon.ico",
            )
        for (u in list) {

            val bytes = Net.fetch(u) ?: continue
            val bmp =
                runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size) }.getOrNull()
                    ?: continue
            return square(bmp)
        }
        return null
    }

    private fun siteIcon(baseUrl: String): Bitmap? {
        val home =
            runCatching {
                val u = URI(baseUrl.trim())
                val scheme = u.scheme ?: "https"
                val host = u.host ?: return null
                "$scheme://$host/"
            }
                .getOrNull() ?: return null
        val html = Net.fetch(home, 8000)?.let { String(it, Charsets.UTF_8) } ?: return null
        val doc = runCatching { org.jsoup.Jsoup.parse(html, home) }.getOrNull() ?: return null
        for (el in doc.select("link[rel~=(?i)icon]")) {
            val href = el.attr("href").trim()
            if (href.isBlank() || href.startsWith("data:")) continue
            val url = runCatching { URI(home).resolve(href).toString() }.getOrNull() ?: continue
            val bytes = Net.fetch(url) ?: continue

            val bmp =
                runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size) }.getOrNull()
                    ?: svgBitmap(bytes)
                    ?: continue
            return square(bmp)
        }
        return null
    }

    private fun svgBitmap(bytes: ByteArray): Bitmap? = runCatching {
        val svg = SVG.getFromInputStream(ByteArrayInputStream(bytes))

        val dw = svg.documentWidth.takeIf { it > 0f } ?: SIDE.toFloat()
        val dh = svg.documentHeight.takeIf { it > 0f } ?: SIDE.toFloat()
        val max = maxOf(dw, dh)
        val w = dw / max * SIDE
        val h = dh / max * SIDE
        svg.setDocumentWidth(w)
        svg.setDocumentHeight(h)
        val bmp = Bitmap.createBitmap(SIDE, SIDE, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.translate((SIDE - w) / 2f, (SIDE - h) / 2f)
        svg.renderToCanvas(c)
        liftMono(bmp)
    }
        .getOrNull()

    private fun liftMono(bmp: Bitmap): Bitmap {
        val w = bmp.width
        val h = bmp.height
        val px = IntArray(w * h)
        bmp.getPixels(px, 0, w, 0, 0, w, h)
        var total = 0
        var dark = 0
        var light = 0
        for (p in px) {
            if (((p ushr 24) and 0xFF) < 8) continue
            total++
            val r = (p ushr 16) and 0xFF
            val g = (p ushr 8) and 0xFF
            val b = p and 0xFF
            if (r < 56 && g < 56 && b < 56) dark++

            if (r > 200 && g > 200 && b > 200) light++
        }
        if (total == 0) return bmp

        val ink =
            when {
                dark >= total -> INK_LIFTED_GREY
                light >= total -> INK_DARKENED_GREY
                else -> return bmp
            }
        for (i in px.indices) {
            val a = (px[i] ushr 24) and 0xFF
            if (a < 8) continue
            px[i] = (a shl 24) or ink
        }
        bmp.setPixels(px, 0, w, 0, 0, w, h)
        return bmp
    }

    private fun square(src: Bitmap): Bitmap {
        val s = minOf(src.width, src.height)
        if (s <= 0) return src
        val x = (src.width - s) / 2
        val y = (src.height - s) / 2
        val crop = runCatching { Bitmap.createBitmap(src, x, y, s, s) }.getOrDefault(src)
        val out = if (s > SIDE) Bitmap.createScaledBitmap(crop, SIDE, SIDE, true) else crop
        if (crop !== src && crop !== out) crop.recycle()
        if (src !== crop && src !== out) src.recycle()
        return out
    }
}