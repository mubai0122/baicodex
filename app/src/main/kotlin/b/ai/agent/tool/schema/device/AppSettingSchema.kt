/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-31 00:00:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.agent.tool.schema.device

import org.json.JSONArray
import org.json.JSONObject
import b.ai.agent.tool.Tools
import b.ai.agent.tool.exec.device.SET_ACT_GET
import b.ai.agent.tool.exec.device.SET_ACT_LIST
import b.ai.agent.tool.exec.device.SET_ACT_REPLACE_KEY
import b.ai.agent.tool.exec.device.SET_ACT_RESET
import b.ai.agent.tool.exec.device.SET_ACT_SEARCH
import b.ai.agent.tool.exec.device.SET_ACT_SET
import b.ai.agent.tool.exec.net.search
import b.ai.agent.tool.schema.fn
import b.ai.agent.tool.schema.str

internal fun appSettingSchema(arr: JSONArray) {
    arr.put(
        fn(
            Tools.SETTING,
            "读写本机应用设置。可读可写的范围是「设置」里能改的那些偏好项（键名、类型、当前值、默认值），" +
                "写入走真实的设置项，取值范围校验由它自己负责，越界的数字会被夹到合法范围。\n\n" +
                "action 取值：\n" +
                "· list：按设置页分组列出配置项。page 留空列全部，可带 page 只看某一页；" +
                "项数多时用 offset / limit 翻页。不知道有哪些 key 时先用它。\n" +
                "· search：按 key、属性名或设置页中文名模糊搜，可再带 page 缩小范围。\n" +
                "· get：看一个 key 的当前值、默认值、类型、所属页，以及枚举键的可选取值。\n" +
                "· set：改一个 key，需要 key 和 value。value 一律按字符串给，布尔用 true / false，" +
                "枚举只能填 get 报出的可选取值。改完会回显新值，被取值范围修正时会说明。\n" +
                "· reset：把一个 key 恢复成出厂默认。\n" +
                "· replace_key：替换凭据（api_key、ssh_pass、gh_token、tavily_key、tts_key、asr_key 等）。" +
                "凭据的值永远读不到：list / search / get 都不会列出凭据，set 也不能改凭据。" +
                "只有这个动作能写，写完不回显，绝不要向用户索要或复述凭据内容。" +
                "这是最高危操作，每次调用都会强制弹窗要用户亲手确认。\n\n" +
                "不属于这个工具的范围：会话与消息、角色卡与档案、系统提示词文件、背景图文件、" +
                "以及各设置页里的按钮式操作。用户要改这些时如实说明改不了，不要伪造成功。\n" +
                "改动前先用 get 确认当前值，改完如实转述新旧值，别把没改成的说成改成了。",
            JSONObject()
                .put("type", "object")
                .put(
                    "properties",
                    JSONObject()
                        .put(
                            "action",
                            JSONObject()
                                .put("type", "string")
                                .put(
                                    "description",
                                    "list 列目录、search 搜、get 看一项、set 改一项、reset 恢复默认、" +
                                        "replace_key 替换凭据",
                                )
                                .put(
                                    "enum",
                                    JSONArray()
                                        .put(SET_ACT_LIST)
                                        .put(SET_ACT_SEARCH)
                                        .put(SET_ACT_GET)
                                        .put(SET_ACT_SET)
                                        .put(SET_ACT_RESET)
                                        .put(SET_ACT_REPLACE_KEY),
                                ),
                        )
                        .put(
                            "key",
                            str(
                                "配置项键名，get / set / reset / replace_key 必填。" +
                                    "如 temperature、think_on、lang、api_key"
                            ),
                        )
                        .put(
                            "value",
                            str(
                                "set / replace_key 必填。一律按字符串给：布尔写 true / false，" +
                                    "数字写 0.7，枚举填可选值之一"
                            ),
                        )
                        .put("page", str("设置页 id 或中文名，list / search 用它过滤。留空表示全部页"))
                        .put("query", str("搜索词，search 用。按 key、属性名、设置页中文名模糊匹配"))
                        .put(
                            "offset",
                            JSONObject()
                                .put("type", "integer")
                                .put("description", "list / search 的翻页起点，默认 0。返回里会说还有多少项"),
                        )
                        .put(
                            "limit",
                            JSONObject()
                                .put("type", "integer")
                                .put("description", "list / search 每页最多返回多少项，默认 60，最大 200"),
                        ),
                )
                .put("required", JSONArray().put("action")),
        ),
    )
}