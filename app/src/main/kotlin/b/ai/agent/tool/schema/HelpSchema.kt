/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-17
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.agent.tool

import org.json.JSONArray
import org.json.JSONObject

/**
 * Definition of the tool that explains other tools.
 *
 * The description tells the model when to reach for it, because the failure it prevents is
 * specific: inventing an argument name that does not exist. It deliberately does not restate
 * any other tool here, that text lives in the schemas themselves and is read at call time.
 */
internal fun helpSchema(arr: JSONArray) {
    arr.put(
        fn(
            Tools.HELP,
            "查任何工具的准确用法：参数名、类型、可选值、哪些必填，以及一段可以直接照抄的调用示例。" +
                "参数靠猜会直接失败或做错事，所以下面几种情况必须先查，不要凭印象写参数名：\n" +
                "· 不确定某个工具的参数叫什么（是 path 还是 file、是 action 还是 mode）\n" +
                "· 不确定某个参数能填哪些值（action / mode 这类枚举必须查，填错会被拒）\n" +
                "· 工具调用报参数错误，先查清再改，不要换个参数名反复试\n" +
                "· 高危工具（刷模块、删除、执行命令）动手前先查，确认自己没漏必填项\n\n" +
                "name 留空则列出当前模式下所有可用工具的名字和一句话说明，用于发现自己有哪些能力。" +
                "返回的说明与请求里下发的工具定义是同一份，所以查到什么就是调用时认什么。",
            // name is deliberately optional: an empty name lists the whole surface
            JSONObject().put("type", "object").put(
                "properties",
                JSONObject()
                    .put("name", str("要查的工具名，例如 flash_module。留空则列出全部可用工具"))
                    .put("detail", JSONObject().put("type", "boolean")
                        .put("description", "是否输出完整参数表，默认 true。只要一句话说明时传 false"))
            )
        )
    )
} //工具用法查询 schema