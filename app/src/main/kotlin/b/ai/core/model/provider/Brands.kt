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
import b.ai.core.data.io.Layout

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import b.ai.native.net.Net
import com.caverock.androidsvg.SVG
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileOutputStream
import java.net.URI

// Grey used to lift monochrome brand icons so they stay visible on dark backgrounds.
private const val INK_LIFTED_GREY: Int = 0x00E4E6EA

// Mid grey used to darken near white monochrome icons so they stay visible on light cards.
// A middle tone is chosen on purpose: it reads on both the light and the dark card style.
private const val INK_DARKENED_GREY: Int = 0x005A6068

/** 厂商图标：按 base_url 的域名自动抓官网 favicon，抓不到就返回 null 让界面退化成首字母徽章 */

object Brands {

    /** 图标只显示十几 dp，存 96 够清晰又不占内存 */
    private const val SIDE = 96

    /**
     * 缓存版本号：改一次等于全量失效重抓一次。
     * 抓取策略有大调整（比如新增「站点 html 里的 icon 声明」）就 bump，避免旧图一直压着新逻辑。
     */
    private const val CACHE_VER = "v5"

    /** 内存缓存：失败也记（value 为 null），免得每次重组都重连一次已挂的域名 */
    private val mem = HashMap<String, ImageBitmap?>()

    /** id → 最近一次成功的图（不分 hint）：换模型导致新键抓不到时回落到这张，不让图标突然变徽章 */
    private val byId = HashMap<String, ImageBitmap?>()

    /** 失败时间戳：失败不再永久缓存，过 [FAIL_KEEP] 就允许重试（中转站可能后来才上线图标） */
    private val failAt = HashMap<String, Long>()

    private const val FAIL_KEEP = 60L * 60 * 1000

    /**
     * 官方厂商域名 → lobehub 图标 slug（@lobehub/icons-static-svg 里的文件名）。
     * 只有命中这张表的才走图标库；没命中的一律当成「自己的中转站 / 自建服务」，用它自己站点的 favicon。
     * 域名按后缀匹配，api.deepseek.com / open.bigmodel.cn 这类子域会被 [domain] 归一成主域后命中。
     */
    private val OFFICIAL = listOf(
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
        "sensenova.cn" to "sensenova"
    )

    /** 主域 → 官方图标 slug；不在表里说明是自定义中转站，返回 null */
    private fun official(host: String): String? =
        OFFICIAL.firstOrNull { host == it.first || host.endsWith("." + it.first) }?.second //官方域名识别

    private fun dir(ctx: Context): File = Layout.dir(ctx, Layout.BRAND).apply { runCatching { mkdirs() } }

    /** 常见接口子域：去掉后剩下的才是官网主域（api.deepseek.com → deepseek.com） */
    private val SUBS = setOf("api", "www", "open", "chat", "portal", "console", "llm", "gateway", "server", "v1")

    fun domain(baseUrl: String): String? {
        val h = runCatching { URI(baseUrl.trim()).host }.getOrNull() ?: return null
        val p = h.lowercase().split('.').filter { it.isNotBlank() }
        if (p.size < 2) return null
        var i = 0
        while (i < p.size - 2 && p[i] in SUBS) i++
        return p.drop(i).joinToString(".")
    } //从 base_url 推官网域名

    /** 缓存键：配置 + 站点域名 + 模型各存一份；同一 providerId 换中转站 / 换模型都不会互吃旧图 */
    private fun keyOf(id: String, baseUrl: String, hint: String): String {
        val host = runCatching { URI(baseUrl.trim()).host }.getOrNull().orEmpty().lowercase()
        val h = hint.trim().lowercase()
        return CACHE_VER + "|" + id + "|" + host + (if (h.isBlank()) "" else "|" + h)
    } //缓存键

    /** 该配置的兜底键（不含站点与模型）：精确键拿不到时回落到它，避免图标忽有忽无 */
    private fun baseKey(id: String): String = CACHE_VER + "|" + id //兜底键

    /** 已经拿到的（含失败）直接给，没有就返回 null 由调用方决定要不要联网 */
    fun cached(id: String, baseUrl: String = "", hint: String = ""): ImageBitmap? =
        mem[keyOf(id, baseUrl, hint)] ?: byId[id]

    /** 缓存文件名：键的哈希，id 里可能有中文 / 斜杠，直接当文件名不安全 */
    private fun fileOf(ctx: Context, key: String): File =
        File(dir(ctx), "b" + Integer.toHexString(key.hashCode()) + ".png") //缓存文件

    /**
     * 取图标：内存 → 磁盘 → 联网抓一次。
     * 拿到就永久留在盘上（不看时间），失败结果只压 1 小时；
     * 失败时还会回落到「同一配置上一次成功的图」，避免换个模型名就从有图标退化成徽章。
     */
    fun ensure(ctx: Context, id: String, baseUrl: String, name: String = "", hint: String = ""): ImageBitmap? {
        val key = keyOf(id, baseUrl, hint)
        if (mem.containsKey(key)) {
            //失败过的别永久卡死：过 1 小时允许再试一次（中转站后来补了 favicon 也能跟上）
            mem[key]?.let { return it }
            val t = failAt[key] ?: 0L
            if (System.currentTimeMillis() - t < FAIL_KEEP) return byId[id]
        }
        //① 精确键（配置 + 站点 + 模型）→ ② 该配置的兜底图：优先用已有的，坚决不重抓
        for (k in listOf(key, baseKey(id))) {
            val f = fileOf(ctx, k)
            if (!f.exists()) continue
            //永久缓存：文件在就直接用，不再看时间；只有解码失败（文件损坏）才删掉重抓
            val b = runCatching { BitmapFactory.decodeFile(f.absolutePath) }.getOrNull()
            if (b != null) {
                val img = b.asImageBitmap()
                mem[key] = img          //命中兜底图也登记成当前键，下次不再找
                byId[id] = img
                return img
            }
            runCatching { f.delete() }  //文件坏了才删，好的永不动
        }
        val img = fetch(id, baseUrl, name, hint)?.let { bmp ->
            //精确键与兜底键各写一份：换模型 / 换站点后仍能命中同一张图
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
    } //取厂商图标

    /**
     * 取图规则（按用户要求）：
     *  · 自己的中转站 / 自建服务（域名不在 [OFFICIAL]）= 只认它自己站点的 favicon，拿不到就退回首字母徽章，
     *    绝不再拿别家品牌图标顶替（Vbai 被错标成 DeepSeek 就是这么来的）；
     *  · 官方厂商域名 = 一律用 @lobehub/icons 的静态 SVG（品牌色、国内可达），失败才退官网 favicon。
     */
    private fun fetch(id: String, baseUrl: String, name: String = "", hint: String = ""): Bitmap? {
        val own = domain(baseUrl)
        val brand = own?.let { official(it) }
        if (own == null) return siteIcon(baseUrl)
        if (brand == null) {
            //中转站：公共 favicon 服务 → 站点 html 里声明的 icon，都没有就 null
            faviconAt(own)?.let { return it }
            return siteIcon(baseUrl)
        }
        //官方厂商：图标库优先
        lobehub(brand)?.let { return it }
        //图标库没这个 slug：退 simple-icons 同名，再退官网 favicon
        Net.fetch("https://cdn.simpleicons.org/$brand")?.let { bytes ->
            svgBitmap(bytes)?.let { return it }
        }
        faviconAt(own)?.let { return it }
        return siteIcon(baseUrl)
    } //取厂商图标

    /**
     * @lobehub/icons 静态 SVG。
     * 包：@lobehub/icons-static-svg，图标名形如 deepseek / deepseek-color / deepseek-text，
     * -color 是带品牌色的版本（首选），无后缀多为 currentColor 单色（[liftMono] 会兜深色底）。
     */
    private fun lobehub(slug: String): Bitmap? {
        for (name in listOf("$slug-color", slug)) {
            for (u in lobeUrls(name)) {
                val bytes = Net.fetch(u) ?: continue
                val bmp = svgBitmap(bytes) ?: continue
                return bmp
            }
        }
        return null
    } //图标库取 svg

    /** 同一份 svg 三路 CDN：GitHub 原文件 → npmmirror 镜像 → jsDelivr */
    private fun lobeUrls(n: String): List<String> = listOf(
        "https://raw.githubusercontent.com/lobehub/lobe-icons/master/packages/static-svg/icons/$n.svg",
        "https://registry.npmmirror.com/@lobehub/icons-static-svg/latest/files/icons/$n.svg",
        "https://cdn.jsdelivr.net/npm/@lobehub/icons-static-svg@latest/icons/$n.svg"
    )

    /** 按域名试几个公共 favicon 服务 + 常见图标路径，返回第一张能解码的方图 */
    private fun faviconAt(d: String): Bitmap? {
        val list = listOf(
            "https://api.iowen.cn/favicon/$d.png",
            "https://www.google.com/s2/favicons?sz=128&domain=$d",
            "https://$d/apple-touch-icon.png",
            "https://$d/favicon.ico"
        )
        for (u in list) {
            //下载走 C 层（native TLS），拿不到再退 JVM，两路都不通就换下一个源
            val bytes = Net.fetch(u) ?: continue
            val bmp = runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size) }.getOrNull() ?: continue
            return square(bmp)
        }
        return null
    } //按域名抓 favicon

    /**
     * 站点首页里的图标声明：拉一次 HTML，读 <link rel="icon|shortcut icon|apple-touch-icon">。
     * 有些站点图标在 /assets/xxx.png 这种路径上，猜是猜不到的；相对地址按页面 URL 补全。
     */
    private fun siteIcon(baseUrl: String): Bitmap? {
        val home = runCatching {
            val u = URI(baseUrl.trim())
            val scheme = u.scheme ?: "https"
            val host = u.host ?: return null
            "$scheme://$host/"
        }.getOrNull() ?: return null
        val html = Net.fetch(home, 8000)?.let { String(it, Charsets.UTF_8) } ?: return null
        val doc = runCatching { org.jsoup.Jsoup.parse(html, home) }.getOrNull() ?: return null
        for (el in doc.select("link[rel~=(?i)icon]")) {
            val href = el.attr("href").trim()
            if (href.isBlank() || href.startsWith("data:")) continue
            val url = runCatching { URI(home).resolve(href).toString() }.getOrNull() ?: continue
            val bytes = Net.fetch(url) ?: continue
            //有的站点直接把 svg 当 favicon：先按位图解，解不动再走 svg 渲染
            val bmp = runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size) }.getOrNull()
                ?: svgBitmap(bytes) ?: continue
            return square(bmp)
        }
        return null
    } //解析站点 html 的图标声明

    /** SVG 字节 → SIDE 见方图：按原始宽高比缩到最长边 SIDE 再居中，不把 logo 拉变形 */
    private fun svgBitmap(bytes: ByteArray): Bitmap? = runCatching {
        val svg = SVG.getFromInputStream(ByteArrayInputStream(bytes))
        //文档没写 width/height（只有 viewBox）时 androidsvg 会回 -1，用 SIDE 兜底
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
    }.getOrNull() //SVG 解码

    /**
     * 单色图标两个方向都会看不见：纯黑（x / ollama）在深色卡上隐形，
     * 纯白（部分 OpenAI / GPT 系图标）在浅色卡上隐形。
     * 非透明像素整体偏黑就提亮成浅灰，整体偏白就压成中灰，彩色图标原样返回。
     */
    private fun liftMono(bmp: Bitmap): Bitmap {
        val w = bmp.width
        val h = bmp.height
        val px = IntArray(w * h)
        bmp.getPixels(px, 0, w, 0, 0, w, h)
        var total = 0
        var dark = 0
        var light = 0
        for (p in px) {
            if (((p ushr 24) and 0xFF) < 8) continue //全透明像素不参与判断
            total++
            val r = (p ushr 16) and 0xFF
            val g = (p ushr 8) and 0xFF
            val b = p and 0xFF
            if (r < 56 && g < 56 && b < 56) dark++
            //Near white counts as light: a white logo on a light card is invisible.
            if (r > 200 && g > 200 && b > 200) light++
        }
        if (total == 0) return bmp //全透明图不动
        //Pick the target ink once, then repaint only when the icon is truly monochrome.
        val ink = when {
            dark >= total -> INK_LIFTED_GREY
            light >= total -> INK_DARKENED_GREY
            else -> return bmp //彩色 / 带透明底的图标不动
        }
        for (i in px.indices) {
            val a = (px[i] ushr 24) and 0xFF
            if (a < 8) continue
            px[i] = (a shl 24) or ink //保留原 alpha，只把颜色换成能看清的中性灰
        }
        bmp.setPixels(px, 0, w, 0, 0, w, h)
        return bmp
    } //纯黑图标提亮

    /** 居中裁方再缩到 SIDE，避免宽图被拉变形 */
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
    } //裁成方图
} //厂商图标