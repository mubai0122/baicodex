/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-26
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */
/**
 * Tool schemas of the plan surface.
 *
 * Four tools cover the whole lifecycle: create a two level plan, look an id up by keyword,
 * move a status between the three tokens, and close a plan. Every description tells the
 * model which id shape to pass so it never has to guess between the two levels.
 */
package b.ai.agent.tool.schema.flow
import org.json.JSONArray
import org.json.JSONObject
import b.ai.agent.tool.Tools
import b.ai.agent.tool.schema.fn
import b.ai.agent.tool.schema.str
import b.ai.agent.tool.schema.toolIn
internal fun planSchema(arr: JSONArray) {
    arr.put(
        fn(
            Tools.PLAN_CREATE,
            "建一个两层 plan：title 是一级名字，steps 是二级条目（每条一句要做什么）。" +
                "返回一级 planid（形如 P1）和每条二级的详细 id（形如 P1-1、P1-2），后面改状态、关闭都用这两个 id。" +
                "建完立刻在聊天页左侧出现 Plan 侧边栏，退出重进还在。多步的任务先建 plan 再动手。",
            toolIn(
                JSONObject()
                    .put("title", str("一级 plan 的名字，一句话说清这次要做成什么"))
                    .put(
                        "steps",
                        JSONObject()
                            .put("type", "array")
                            .put("items", str("一条二级条目，写成一句可执行的话"))
                            .put("description", "二级条目列表，最多 24 条，每条一句"),
                    ),
                "title",
                "steps",
            ),
        ),
    )
    arr.put(
        fn(
            Tools.PLAN_FIND,
            "按关键词查 plan：关键词匹配一级标题、一级 id、二级标题和二级 id。keyword 留空则列出全部 plan。" +
                "返回每个 plan 的最新状态与全部二级 id，改状态前先用它拿 id。",
            toolIn(
                JSONObject()
                    .put("keyword", str("关键词，留空列出全部"))
                    .put(
                        "json",
                        JSONObject()
                            .put("type", "boolean")
                            .put("description", "true 返回 JSON，默认 false 返回文本"),
                    ),
                "keyword",
            ),
        ),
    )
    arr.put(
        fn(
            Tools.PLAN_STATUS,
            "改 plan 状态：id 可以是二级详细 id（形如 P1-2，只改那一条）或一级 planid（形如 P1，把它的二级条目一起改）。" +
                "status 只能是 待完成 / 进行中 / 已完成 三者之一。改完左侧侧栏立刻跟着变。",
            toolIn(
                JSONObject()
                    .put("id", str("一级 planid（如 P1）或二级详细 id（如 P1-2）"))
                    .put("status", str("待完成 / 进行中 / 已完成")),
                "id",
                "status",
            ),
        ),
    )
    arr.put(
        fn(
            Tools.PLAN_CLOSE,
            "关闭 plan：id 传一级 planid（如 P1）。关闭后它从聊天页左侧 Plan 侧栏消失，数据仍保留。" +
                "传 reopen=true 可以重新打开。任务全部做完就调它收尾，别留着占地方。",
            toolIn(
                JSONObject()
                    .put("id", str("一级 planid，如 P1"))
                    .put(
                        "reopen",
                        JSONObject()
                            .put("type", "boolean")
                            .put("description", "true 重新打开，默认 false 表示关闭"),
                    ),
                "id",
            ),
        ),
    )
}