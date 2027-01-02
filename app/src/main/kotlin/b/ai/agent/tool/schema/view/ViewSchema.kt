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

/**
 * Tool schema of the svg_view tool.
 *
 * The tool turns one SVG or HTML source file into a PNG so the model can look at the picture
 * instead of guessing from the source text. The description names every argument so the model
 * never has to probe for a field name, and it spells out which arguments only apply to HTML.
 */

package b.ai.agent.tool.schema.view

import b.ai.agent.tool.Tools
import b.ai.agent.tool.schema.fn
import b.ai.agent.tool.schema.num
import b.ai.agent.tool.schema.str
import b.ai.agent.tool.schema.toolIn
import org.json.JSONArray
import org.json.JSONObject

internal fun viewSchema(arr: JSONArray) {
    val props =
        JSONObject()
            .put("path", str("要渲染的源文件路径：.svg 或 .html，相对路径按当前工作区解析"))
            .put(
                "action",
                JSONObject()
                    .put("type", "string")
                    .put("description", "渲染方式：svg 或 html；留空按文件扩展名自动判断")
                    .put("enum", JSONArray().put("svg").put("html")),
            )
            .put(
                "mode",
                JSONObject()
                    .put("type", "string")
                    .put(
                        "description",
                        "仅 html：phone 按手机宽度排版（默认）/ pc 用桌面宽度 980 排版，看响应式网页两种都要试",
                    )
                    .put("enum", JSONArray().put("phone").put("pc")),
            )
            .put("max_side", num("仅 svg：输出长边像素上限，默认 2048，范围 64 到 2048"))
            .put("tall", JSONObject().put("type", "boolean").put("description", "仅 html：是否整页长截图，默认开"))
            .put("wait_ms", num("仅 html：等页面加载完成的最长毫秒数，默认 8000"))
            .put("out", str("输出 PNG 绝对路径；留空落到截图目录 img/shots 下自动命名"))

    arr.put(
        fn(
            Tools.VIEW,
            "把一份 SVG 或 HTML 源码渲染成 PNG 并回传图片，用来核对画面而不是猜源码。" +
                "写图表 / 图标 / 电路图 / 页面之后用它看一眼，画错了再改。" +
                "\n\n参数要点：path 给源文件；action 留空会按扩展名判断；" +
                "html 专有参数是 mode（phone / pc）、tall 与 wait_ms，svg 专有参数是 max_side。" +
                "\n\n渲染完会回一张图片，你的回复要基于这张图：布局有没有溢出、元素有没有重叠、" +
                "颜色对不对、文字有没有被裁掉。图几乎是空白时返回文本会带提示，那是源码没有可见内容，" +
                "别重复渲染同一份文件。" +
                "\n\n远程图片与外部字体不会加载，纯本地的 SVG / HTML 最可靠；" +
                "需要外部资源时先下载到本地再引用相对路径。",
            toolIn(props, "path"),
        ),
    )
}