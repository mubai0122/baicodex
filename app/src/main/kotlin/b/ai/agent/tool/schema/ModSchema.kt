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
 * Definition of the root module flashing tool.
 *
 * Everything the model needs in order to behave safely is stated in the description, because
 * the tool itself can only refuse: it can not undo a wrong module choice once the user reboots.
 * The three actions are one tool instead of three so the confirmation dialog shows the whole
 * intent in a single place, and so the model can not switch action without asking again.
 */
internal fun modSchema(arr: JSONArray) {
    arr.put(
        fn(
            Tools.MOD,
            "给已 root 的手机刷入 Magisk / KernelSU / APatch 模块（zip）。这是最高危操作：每次调用都会强制弹窗要用户亲手确认，" +
                "用户不点同意就不会执行。先说明白要刷什么，再调用。\n\n" +
                "action 取值：\n" +
                "· info：只看不刷。报出模块 id、名字、版本、作者、描述，以及当前手机用的是哪个管理器、该模块是否已装过、装过的是什么版本。用户问「这是哪个版本」「装过没」时用它，不要靠猜。\n" +
                "· flash：真正刷入。必须先确认版本信息无误。刷入后模块要重启才生效，工具会自己弹窗问用户是否重启。\n" +
                "· cancel：撤销待生效的刷入（还没重启时才有意义）。\n\n" +
                "path 可以给完整路径、只给文件名（会去 Download 等目录找）、或给一个目录（取里面最新的 zip），留空则取默认下载目录里最新的 zip。" +
                "info 与 flash 都会报出兼容性提示：旧式 recovery 包、依赖 Zygisk 而当前管理器没有内置 Zygisk、ZygiskNext 装在 Magisk 上的冲突。" +
                "这些是提示不是闸门，但必须转述给用户，由用户决定是否继续。" +
                "刷入不成功会明确报失败并把管理器输出贴出来，绝不会有「假成功」；失败的残留会被自动清掉。",
            JSONObject().put("type", "object").put(
                "properties",
                JSONObject()
                    .put(
                        "action",
                        JSONObject().put("type", "string")
                            .put("description", "info 只看、flash 刷入、cancel 撤销待生效")
                            .put("enum", JSONArray().put("info").put("flash").put("cancel"))
                    )
                    .put("path", str("模块 zip 的路径、文件名或所在目录。留空 = 取默认下载目录里最新的 zip"))
                    .put("id", str("cancel 时必填：要撤销的模块 id（info 会报出来）"))
                    .put("reboot", JSONObject().put("type", "boolean")
                        .put("description", "刷入成功后是否直接重启，默认 false：默认交给用户在弹窗里自己点"))
                    .put(
                        "timeout",
                        JSONObject().put("type", "integer")
                            .put("description", "安装器最长等待秒数，默认 300。大模块或慢存储可调大")
                    )
            ).put("required", JSONArray().put("action"))
        )
    )
} //模块刷入 schema