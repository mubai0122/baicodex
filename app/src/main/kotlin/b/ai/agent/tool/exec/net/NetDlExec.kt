/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2027-01-01
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.agent.tool.exec.net

import b.ai.agent.tool.ToolOutcome
import b.ai.agent.tool.exec.device.routeNow
import b.ai.core.model.chat.Route
import b.ai.core.misc.state.ToolProgress
import b.ai.device.fs.Workspace
import b.ai.net.dl.Downloader
import b.ai.net.speed.SpeedTest
import org.json.JSONObject

// Download goes through the multi thread Downloader: the url is validated first, then the file is
// fetched as parallel byte ranges while progress and speed stream into the running tool card
internal fun downloadTo(args: JSONObject): ToolOutcome {
    val (url, why) = Downloader.check(args.optString("url"))
    if (url == null) return ToolOutcome(false, "download 需要合法的 url：$why", Route.SANDBOX)
    val name =
        url.path.substringAfterLast('/').substringBefore('?').substringBefore('#').ifBlank {
            "download-${System.currentTimeMillis()}"
        }
    val raw =
        args.optString("out").trim().ifBlank {
            val base = runCatching { Workspace.path() }.getOrDefault("").ifBlank { "/sdcard/Download" }
            "$base/downloads/$name"
        }
    val threads = args.optInt("threads", 4).coerceIn(1, 8)
    val f = java.io.File(Workspace.resolve(raw))
    val r = Downloader.fetch(url, f, threads)
    if (!r.ok) return ToolOutcome(false, r.text, routeNow())
    // A finished download settles the bar at full, the card keeps the final speed for a moment
    ToolProgress.emit(ToolProgress.Snap(100, 0L))
    val avg = if (r.mstime > 0) r.bytes * 1000L / r.mstime else 0L
    val text =
        buildString {
            append("已下载：").append(url).append('\n')
            append("保存到：").append(f.absolutePath).append('\n')
            append("体积：").append(r.bytes).append(" 字节（").append(SpeedTest.size(r.bytes)).append("）\n")
            append("并发：").append(r.threads).append(" 线程，耗时 ")
            append(String.format(java.util.Locale.US, "%.1f", r.mstime / 1000.0)).append(" 秒\n")
            append("平均速度：").append(SpeedTest.rate(avg))
        }
    return ToolOutcome(true, text, routeNow())
}

// Network speed test: optional TCP latency probe plus a timed download sample
internal fun netSpeed(args: JSONObject): ToolOutcome {
    val act = args.optString("action", "all").trim().lowercase().ifEmpty { "all" }
    val host = args.optString("host").trim().ifBlank { "www.baidu.com" }
    val port = args.optInt("port", 443).coerceIn(1, 65535)
    val count = args.optInt("count", 4).coerceIn(1, 10)
    val seconds = args.optInt("seconds", 10).coerceIn(2, 60)
    val wantPing = act == "all" || act == "ping"
    val wantDown = act == "all" || act == "download"
    val sb = StringBuilder()
    if (wantPing) {
        val l = SpeedTest.latency(host, port, count, args.optInt("timeout", 3000).coerceIn(500, 30_000))
        if (l.count == 0) {
            sb.append("延迟探测：$host:$port 全部失败（丢包 ${l.loss}/$count）\n")
        } else {
            sb.append("延迟探测：").append(host).append(':').append(port).append('\n')
            sb.append("  平均 ").append(l.avgMs).append(" ms，最低 ")
            sb.append(l.minMs).append(" ms，最高 ").append(l.maxMs).append(" ms，")
            sb.append("丢包 ").append(l.loss).append('/').append(l.count).append('\n')
        }
    }
    if (wantDown) {
        val url = SpeedTest.pickUrl(args.optString("url").trim())
        if (url == null) {
            sb.append("下载测速：没有可用的测速地址，请用 url 指定一个可直接下载的文件地址")
        } else {
            val r =
                runCatching { SpeedTest.download(url, seconds * 1000L) }
                    .getOrElse {
                        return ToolOutcome(
                            if (wantPing && sb.isNotEmpty()) true else false,
                            sb.toString() + "下载测速失败：" + (it.message ?: it.javaClass.simpleName),
                            Route.SANDBOX,
                        )
                    }
            ToolProgress.emit(ToolProgress.Snap(100, 0L))
            sb.append("下载测速：").append(r.url).append('\n')
            sb.append("  下载 ").append(SpeedTest.size(r.bytes)).append("，用时 ")
            sb.append(String.format(java.util.Locale.US, "%.1f", r.ms / 1000.0)).append(" 秒\n")
            sb.append("  平均 ").append(SpeedTest.rate(r.bps))
            sb.append("，峰值 ").append(SpeedTest.rate(r.peakBps))
        }
    }
    return ToolOutcome(true, sb.toString().trimEnd(), Route.SANDBOX)
}