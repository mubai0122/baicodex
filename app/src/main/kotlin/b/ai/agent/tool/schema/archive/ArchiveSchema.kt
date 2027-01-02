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

package b.ai.agent.tool.schema.archive

import b.ai.agent.tool.Tools
import b.ai.agent.tool.schema.fn
import b.ai.agent.tool.schema.str
import org.json.JSONArray
import org.json.JSONObject

// Tool schema of archive_op, the description lists the supported formats so the model picks it
// instead of hand writing shell commands that need rar or 7z binaries on the terminal
internal fun archiveSchema(arr: JSONArray) {
    arr.put(
        fn(
            Tools.ARCHIVE,
            "压缩或解压压缩包，内置 7-Zip 引擎，支持 zip / rar / rar5 / 7z / tar / tar.gz / tar.bz2 / tar.xz / gz / bz2 / xz。" +
                "action=extract 解压（默认），action=create 打包，action=list 查看包内条目。" +
                "带密码的包把 password 一起传进来，加密包不给密码会解不开。",
            JSONObject()
                .put("type", "object")
                .put(
                    "properties",
                    JSONObject()
                        .put("action", str("extract（默认）解压 / create 打包 / list 查看条目"))
                        .put("path", str("仅 extract 与 list：压缩包路径"))
                        .put("to", str("仅 extract：解压到哪个目录，留空则解到压缩包同名的 _unzip 目录"))
                        .put("paths", str("仅 create：要打包的路径，英文逗号分隔多个"))
                        .put("out", str("仅 create：压缩包输出路径，按扩展名决定格式（.zip / .7z / .tar.gz …）"))
                        .put("password", str("压缩包密码，加密的包解压时必填，打包时填了就加密")),
                )
                .put("required", JSONArray().put("action")),
        ),
    )
}