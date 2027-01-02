/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-15
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.agent.tool.schema.net

import b.ai.core.cfg.app.Cfg
import b.ai.net.search.agg.Search
import org.json.JSONArray
import org.json.JSONObject
import b.ai.agent.tool.Tools
import b.ai.agent.tool.exec.net.apk
import b.ai.agent.tool.exec.net.search
import b.ai.agent.tool.schema.fn
import b.ai.agent.tool.schema.str

internal fun netSchema(arr: JSONArray) {

    val railProps =
        JSONObject()
            .put("action", str("tickets 查余票（默认）；transfer 查中转；route 查某车次经停站"))
            .put("from", str("出发站或城市中文名，如 杭州、上海虹桥、北京"))
            .put("to", str("到达站或城市中文名"))
            .put("date", str("出发日期 yyyy-MM-dd，只能查今天起 15 天内"))
            .put("middle", str("仅 transfer：中转城市中文名，如 南京、武汉"))
            .put("type", str("车次类型筛选，可组合：G D Z T K，不填=全部"))
            .put("sort", str("排序：start 出发时间（默认）、arrive 到达时间、duration 历时"))
            .put(
                "limit",
                JSONObject().put("type", "integer").put("description", "显示条数，默认 10，最多 40"),
            )
            .put("train_no", str("仅 route：12306 内部车次号，形如 650000K52806，从 tickets 结果的 no= 取"))
    arr.put(
        fn(
            Tools.RAIL,
            "查 12306 余票、中转组合与车次经停站。车次、时刻、余票一律用它，不要凭记忆编。" + "用户说「明天、后天」先换算成 yyyy-MM-dd。",
            JSONObject()
                .put("type", "object")
                .put("properties", railProps)
                .put("required", JSONArray().put("action").put("from").put("to").put("date")),
        ),
    )

    val provider = Search.selected
    if (provider != null) {

        val labels =
            Search.runnable
                .joinToString("、") { "${it.id}（${it.label}）" }
                .ifEmpty { "${provider.id}（${provider.label}）" }

        val webProps =
            JSONObject()
                .put(
                    "action",
                    str("search（默认）搜网页 / extract 抓指定网址正文 / crawl 顺链接爬站 / download 把文件下到本机"),
                )
                .put("query", str("action=search：搜索词，越具体越好"))
                .put("provider", str("action=search：只查某一个平台，填平台 id；留空则并发查全部已启用平台并合并去重。可选：$labels"))
                .put(
                    "max_results",
                    JSONObject()
                        .put("type", "integer")
                        .put(
                            "description",
                            "action=search：返回条数，1-20，默认 5；action=crawl：最多抓几页，默认 10",
                        ),
                )
                .put("topic", str("action=search：general 或 news，默认 general"))
                .put(
                    "days",
                    JSONObject()
                        .put("type", "integer")
                        .put("description", "action=search：news 时限定最近多少天，1-30"),
                )
                .put(
                    "search_depth",
                    str(
                        "action=search：basic 或 advanced，默认 basic；advanced 相关性更高但更慢，长 query 或要对比细节时再用",
                    ),
                )
                .put("time_range", str("action=search：限定时间范围，day / week / month / year，写别的值会被忽略"))
                .put(
                    "include_domains",
                    str("action=search：只在指定域名里搜，多个用逗号分隔，如 github.com,docs.python.org"),
                )
                .put(
                    "exclude_domains",
                    str("action=search：排除这些域名，多个用逗号分隔，如 pinterest.com,zhihu.com"),
                )
                .put("urls", str("action=extract：要正文的网址，多个用换行或逗号分隔，最多 20 个"))
                .put("url", str("action=crawl 的起始网址；action=download 的文件地址"))
                .put(
                    "max_depth",
                    JSONObject()
                        .put("type", "integer")
                        .put("description", "action=crawl：往下爬几层，1-5，默认 1"),
                )
                .put(
                    "max_chars",
                    JSONObject()
                        .put("type", "integer")
                        .put("description", "action=extract/crawl：每页正文最多返回多少字，默认 4000"),
                )
                .put("out", str("action=download：保存到本机的绝对路径；留空则存到工作区 downloads/ 下"))
                .put(
                    "threads",
                    JSONObject()
                        .put("type", "integer")
                        .put("description", "action=download：并发线程数 1-8，默认 4"),
                )
        arr.put(
            fn(
                Tools.WEB_SEARCH,
                "联网搜索与抓取（已启用平台：$labels）。action：search 查最新信息，并发查全部已启用平台并" +
                    "合并去重，返回统一编号的结果，每条含 标题 / 链接 / 摘要 / 来源；" +
                    "extract 抓一组网址的正文（只读文章/文档用它，最快）；crawl 从起始网址顺链接爬整站；" +
                    "download 用多线程并发把文件（zip/apk/pdf/图片）下载到本机，会先校验 url 再分段并发拉取。" +
                    (if (Cfg.searchCite)
                        "回答里引用某条搜索结果时，在该句末尾标上对应的 [序号]（如 [1]），" + "界面会把它渲染成可点击的来源角标。"
                    else "") +
                    "需要最新信息、查资料、确认事实时用它，车次时刻之类不要凭记忆编。",
                JSONObject()
                    .put("type", "object")
                    .put("properties", webProps)
                    .put("required", JSONArray()),
            ),
        )
    }

    arr.put(
        fn(
            Tools.GEN_IMAGE,
            "文生图：按文字描述生成图片，生成完把图片保存到本机工作区并返回路径。用户说「画一张」「生成图片/插画/海报/头像」时用它。",
            JSONObject()
                .put("type", "object")
                .put(
                    "properties",
                    JSONObject()
                        .put("prompt", str("画面描述，越具体越好（主体、风格、光线、构图）"))
                        .put("size", str("尺寸，如 1024x1024 / 1024x1536；留空用设置页里的比例与清晰度"))
                        .put(
                            "n",
                            JSONObject().put("type", "integer").put("description", "生成张数 1-4，默认 1"),
                        ),
                )
                .put("required", JSONArray().put("prompt")),
        ),
    )

    arr.put(
        fn(
            Tools.GEN_VIDEO,
            "文生视频：按文字描述生成短视频，保存到本机工作区并返回路径。用户说「生成一段视频/动图短片」时用它；异步任务较慢，会有几十秒到几分钟。",
            JSONObject()
                .put("type", "object")
                .put(
                    "properties",
                    JSONObject()
                        .put("prompt", str("镜头描述：主体、动作、运镜、风格"))
                        .put("size", str("分辨率，如 1280x720；留空用厂商默认"))
                        .put(
                            "seconds",
                            JSONObject().put("type", "integer").put("description", "时长秒数，0=厂商默认"),
                        ),
                )
                .put("required", JSONArray().put("prompt")),
        ),
    )

    arr.put(
        fn(
            Tools.GEN_SPEECH,
            "文本转语音：把一段文字合成语音文件并保存到本机。用户说「读出来/生成配音/转成语音」时用它。",
            JSONObject()
                .put("type", "object")
                .put(
                    "properties",
                    JSONObject()
                        .put("text", str("要朗读的文字"))
                        .put(
                            "voice",
                            str("音色 id（如 alloy / longxiaochun_v2 / male-qn-qingse），留空用厂商默认"),
                        )
                        .put("format", str("输出格式 mp3 / wav / opus，默认 mp3")),
                )
                .put("required", JSONArray().put("text")),
        ),
    )

    arr.put(
        fn(
            Tools.HTTP,
            "直接发 HTTP 请求（不用拼 curl）：返回状态码与正文前 8000 字。headers 每行一个「名: 值」。",
            JSONObject()
                .put("type", "object")
                .put(
                    "properties",
                    JSONObject()
                        .put("method", str("GET（默认）/ POST / PUT / DELETE / HEAD"))
                        .put("url", str("完整 URL，带 https://"))
                        .put("headers", str("可选：每行一个「名: 值」"))
                        .put("body", str("可选：请求体，JSON 或纯文本"))
                        .put("save_to", str("把响应体存到本机这个绝对路径（二进制安全，仅 GET）；给了就只回路径与大小")),
                )
                .put("required", JSONArray().put("url")),
        ),
    )

    arr.put(
        fn(
            Tools.PING,
            "测网络延迟：对域名或 IP 的端口做 TCP 建连计时（普通权限就能跑，不依赖 ICMP），" +
                "返回每次耗时与最小/平均/最大值。判断网络通不通、哪个环节慢时先跑它。",
            JSONObject()
                .put("type", "object")
                .put(
                    "properties",
                    JSONObject()
                        .put("host", str("域名或 IP，例如 agent.ai.baiccb.cn"))
                        .put(
                            "port",
                            JSONObject()
                                .put("type", "integer")
                                .put("description", "端口，默认 443；测 HTTP 用 80"),
                        )
                        .put(
                            "count",
                            JSONObject().put("type", "integer").put("description", "测几次，1-10，默认 3"),
                        )
                        .put(
                            "timeout",
                            JSONObject()
                                .put("type", "integer")
                                .put("description", "单次超时毫秒，默认 3000"),
                        ),
                )
                .put("required", JSONArray().put("host")),
        ),
    )

    arr.put(
        fn(
            Tools.SPEED,
            "网络测速：action=all（默认）先测 TCP 建连延迟再测下载速度；action=ping 只测延迟；" +
                "action=download 只测下载。下载测速会在默认测速地址里挑一个可用的，也可以用 url 指定。" +
                "用户问「网速多少」「测个速」时用它，结果给出平均与峰值速率。",
            JSONObject()
                .put("type", "object")
                .put(
                    "properties",
                    JSONObject()
                        .put("action", str("all（默认）/ ping 只测延迟 / download 只测下载"))
                        .put("host", str("仅 ping：测哪个域名的端口，默认 www.baidu.com"))
                        .put(
                            "port",
                            JSONObject()
                                .put("type", "integer")
                                .put("description", "仅 ping：端口，默认 443"),
                        )
                        .put(
                            "count",
                            JSONObject()
                                .put("type", "integer")
                                .put("description", "仅 ping：测几次，1-10，默认 4"),
                        )
                        .put(
                            "seconds",
                            JSONObject()
                                .put("type", "integer")
                                .put("description", "仅 download：测多少秒，2-60，默认 10"),
                        )
                        .put("url", str("仅 download：自定义测速地址，留空自动挑一个"))
                        .put(
                            "timeout",
                            JSONObject()
                                .put("type", "integer")
                                .put("description", "仅 ping：单次超时毫秒，默认 3000"),
                        ),
                )
                .put("required", JSONArray()),
        ),
    )

    arr.put(
        fn(
            Tools.CURL,
            "发一次任意方法的 HTTP 请求（原生实现，比 http_fetch 快）：返回状态码、原始响应头与正文；" +
                "默认跟 30x 跳转。要看响应头、要发 PUT/PATCH/DELETE、要精确控超时用它。",
            JSONObject()
                .put("type", "object")
                .put(
                    "properties",
                    JSONObject()
                        .put("method", str("GET（默认）/ POST / PUT / DELETE / HEAD"))
                        .put("url", str("完整 URL，带 https://"))
                        .put("headers", str("可选：每行一个「名: 值」"))
                        .put("body", str("可选：请求体，JSON 或纯文本"))
                        .put(
                            "timeout",
                            JSONObject().put("type", "integer").put("description", "超时毫秒，默认 15000"),
                        )
                        .put(
                            "max",
                            JSONObject()
                                .put("type", "integer")
                                .put("description", "正文最多返多少字，默认 20000"),
                        )
                        .put("save_to", str("把响应体存到本机这个绝对路径（二进制安全，仅 GET）；给了就只回路径与大小")),
                )
                .put("required", JSONArray().put("url")),
        ),
    )

    arr.put(
        fn(
            Tools.PAGE,
            "抓网页正文：原生下载 HTML 后直接去标签、去脚本与样式、解 HTML 实体，只回纯文本，" +
                "比 browser 快得多。只读文章/文档/公告用它；要点链接、要登录态、要跑 JS 才用 browser。",
            JSONObject()
                .put("type", "object")
                .put(
                    "properties",
                    JSONObject()
                        .put("url", str("完整网址，可省略 https://"))
                        .put(
                            "timeout",
                            JSONObject().put("type", "integer").put("description", "超时毫秒，默认 15000"),
                        )
                        .put(
                            "max",
                            JSONObject()
                                .put("type", "integer")
                                .put("description", "正文最多返多少字，默认 20000"),
                        ),
                )
                .put("required", JSONArray().put("url")),
        ),
    )

    arr.put(
        fn(
            Tools.APKTOOL,
            "看 APK / so 逆向（纯本地解析，info/sign/dex/files/so 不用装任何东西）：" +
                "action=info 概览（包名/版本/SDK/签名指纹/权限/组件）；sign 签名证书详情；permissions 权限清单；" +
                "components 组件清单；dex 搜 dex 字符串（keyword 可给正则）；files 包内文件；" +
                "so 扫 lib/**/*.so 的可打印字符串（加密密钥、上报地址、native 特征串）；" +
                "jadx 用内置 Ubuntu 的 jadx 反编译成 java 源码（追逻辑、看实现，产物落 out 目录）；" +
                "apktool 拆包（AndroidManifest/资源/smali，产物落 out 目录）；" +
                "elf 看 .so 的 ELF 头/依赖库/导入导出符号（path 可直接给 .so，keyword 过滤符号）；" +
                "disasm 反汇编 .so（path 给 .so；symbol 给函数名看实现，留空列函数表；r2 优先，objdump 兜底）。" +
                "jadx / apktool / elf / disasm 需要先在 设置 → 扩展 → 工具集 → 逆向工具 里下载对应依赖（约 30~112 MB）。",
            JSONObject()
                .put("type", "object")
                .put(
                    "properties",
                    JSONObject()
                        .put(
                            "action",
                            str(
                                "info（默认）/ sign / permissions / components / dex / files / so / jadx / apktool / elf / disasm",
                            ),
                        )
                        .put("path", str("apk 或 .so 文件的绝对路径（elf / disasm 可直接给 .so）"))
                        .put("keyword", str("dex / so：字符串过滤；elf：符号过滤，支持正则或普通关键字，留空=按上限列前几条"))
                        .put(
                            "limit",
                            JSONObject().put("type", "integer").put("description", "最多多少条/项，默认 60"),
                        )
                        .put(
                            "out",
                            str("仅 jadx / apktool：产物输出目录；留空则建在 apk 同级的「包名-jadx」或「包名-apktool」目录"),
                        )
                        .put("symbol", str("仅 disasm：要反汇编的函数名（如 Java_com_x_y_native）；留空则列函数表")),
                )
                .put("required", JSONArray().put("path")),
        ),
    )

    arr.put(
        fn(
            Tools.BROWSE,
            "内置浏览器（不弹外置 App，直接在应用里抓页面）：action=open 打开网址并返回正文；" +
                "text 重读正文；links 列链接；find 找页面里的文字；click 按文字点链接或按钮；" +
                "input 往输入框填内容（target 指定框的提示文字）；scroll 往下翻；back / forward / reload / url；" +
                "shot/screenshot 截当前页面存成 png（target 给保存路径，留空存 Download）；" +
                "eval 跑一段 JS 取结果。要查网页里才有的内容、要点开链接、要登录后的页面，用它而不是 web_search。",
            JSONObject()
                .put("type", "object")
                .put(
                    "properties",
                    JSONObject()
                        .put(
                            "action",
                            str(
                                "open（默认）/ text / links / find / click / input / scroll / back / forward / reload / url / shot / eval",
                            ),
                        )
                        .put("url", str("仅 open：完整网址，可省略 https://"))
                        .put("text", str("find / click 要匹配的文字；input 要填的内容；scroll 翻多少像素"))
                        .put("target", str("仅 input：输入框的提示文字或 name，留空=第一个能填的框"))
                        .put("script", str("仅 eval：要执行的 JS，返回值转成字符串"))
                        .put(
                            "limit",
                            JSONObject()
                                .put("type", "integer")
                                .put("description", "text 最多返回多少字，默认 4000"),
                        ),
                )
                .put("required", JSONArray().put("action")),
        ),
    )
}
