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

package b.ai.agent.tool.schema.device

import org.json.JSONArray
import org.json.JSONObject
import b.ai.agent.tool.Tools
import b.ai.agent.tool.schema.fn
import b.ai.agent.tool.schema.params
import b.ai.agent.tool.schema.str
import b.ai.agent.tool.schema.toolIn

internal fun fsSchema(arr: JSONArray) {
    arr.put(
        fn(
            Tools.READ,
            "读取文件内容，按行分页并带行号与总行数；路径是目录时返回目录列表。" +
                "行号可直接喂给 edit_file 的 line 参数；文件很大就一页页翻，别一次要几千行。" +
                "想直接取某一段用 from/to（绝对行号，优先于 page）；行特别长（压缩后的 js、单行 json）" +
                "用 width 限制单行字符数，免得一行就吃掉整个窗口。mode=outline 只列结构" +
                "（类 / 函数 / 接口 / 结构体声明行，带行号），不返回正文，摸大文件骨架时用它。",
            JSONObject()
                .put("type", "object")
                .put(
                    "properties",
                    JSONObject()
                        .put("path", str("绝对路径"))
                        .put(
                            "page",
                            JSONObject()
                                .put("type", "integer")
                                .put("description", "第几页，从 1 开始，默认 1"),
                        )
                        .put(
                            "lines",
                            JSONObject()
                                .put("type", "integer")
                                .put("description", "每页多少行，默认 400，上限 2000"),
                        )
                        .put(
                            "from",
                            JSONObject()
                                .put("type", "integer")
                                .put("description", "从第几行开始读（绝对行号）；给了它 page 就失效"),
                        )
                        .put(
                            "to",
                            JSONObject()
                                .put("type", "integer")
                                .put("description", "读到第几行（含）；不给则取 from+lines-1"),
                        )
                        .put(
                            "width",
                            JSONObject()
                                .put("type", "integer")
                                .put("description", "单行最多返回多少字符，0=不限，默认 0；超长行会截断并注明原长度"),
                        )
                        .put("mode", str("留空=读正文；outline=只列结构声明（类 / 函数 / 接口），大文件先看骨架")),
                )
                .put("required", JSONArray().put("path")),
        ),
    )

    arr.put(
        fn(
            Tools.WRITE,
            "新建文本文件并写入内容（父目录自动创建）。默认只新建：目标已存在会直接报错、不会覆盖——" +
                "只改几行用 edit_file 保留原内容；确实要整篇重写就带 append=true（目录会被拒）。" +
                "append=true 且目标已存在时，内容追加到文件末尾，原内容不动。",
            JSONObject()
                .put("type", "object")
                .put(
                    "properties",
                    JSONObject()
                        .put("path", str("绝对路径"))
                        .put("content", str("要写入的文本"))
                        .put(
                            "append",
                            JSONObject()
                                .put("type", "boolean")
                                .put("description", "false（默认）=只新建，已存在则报错；true=追加到已存在文件末尾"),
                        ),
                )
                .put("required", JSONArray().put("path").put("content")),
        ),
    )

    arr.put(
        fn(
            Tools.EDIT,
            "局部修改文件，两种用法。①默认 replace：把 old 这段原文换成 new，old 按行匹配、缩进和行尾空白" +
                "自动忽略，其余字符必须与文件里完全一致，命中多处会报错。②mode=insert / delete：按行号插入或删除，" +
                "line 直接抄 read_file 结果里的行号；insert 用 text 给新代码、pos 决定插在该行后还是前，" +
                "delete 用 count 说明删几行。插入行的缩进会自动对齐到锚点行，不用自己补。" +
                "改几行就用它，别整篇 write_file。",
            JSONObject()
                .put("type", "object")
                .put(
                    "properties",
                    JSONObject()
                        .put("path", str("绝对路径"))
                        .put("old", str("replace：文件里现在这几行的原文，原样抄，可以只抄正文不管缩进"))
                        .put("new", str("replace：替换后的新代码，缩进不用自己补，靠前面对齐"))
                        .put("mode", str("留空=replace；insert=按行号插入；delete=按行号删除"))
                        .put(
                            "line",
                            JSONObject()
                                .put("type", "integer")
                                .put(
                                    "description",
                                    "insert / delete 的行号，从 1 开始；insert 时 line=0 表示插到文件最前面",
                                ),
                        )
                        .put(
                            "count",
                            JSONObject()
                                .put("type", "integer")
                                .put("description", "delete：删几行，默认 1"),
                        )
                        .put("pos", str("insert：after（默认，插在该行后面）或 before（插在该行前面）"))
                        .put("text", str("insert：要插入的代码")),
                )
                .put("required", JSONArray().put("path")),
        ),
    )

    arr.put(fn(Tools.DELETE, "删除文件或目录（目录递归删除）。", params("path" to str("绝对路径"))))

    arr.put(fn(Tools.MAKE_DIR, "创建目录（递归建父级），已存在不算失败。", params("path" to str("绝对路径"))))

    arr.put(
        fn(
            Tools.LIST,
            "列目录（比 read_file 读目录更清楚）：带类型、体积、修改时间。recurse=true 递归到 6 层，" +
                "depth 可直接指定层数（1-8）；match 按文件名过滤（*.kt 通配或关键字）；" +
                "summarize=true 让总结模型归纳这批文件是什么、先看哪几个。",
            JSONObject()
                .put("type", "object")
                .put(
                    "properties",
                    JSONObject()
                        .put("path", str("目录绝对路径"))
                        .put(
                            "recurse",
                            JSONObject().put("type", "boolean").put("description", "是否递归，默认 false"),
                        )
                        .put(
                            "depth",
                            JSONObject()
                                .put("type", "integer")
                                .put("description", "递归层数 1-8；给了它 recurse 就不起作用，默认 -1=按 recurse 走"),
                        )
                        .put(
                            "limit",
                            JSONObject().put("type", "integer").put("description", "最多列多少项，默认 200"),
                        )
                        .put("match", str("按文件名过滤：*.kt 这类通配，或普通关键字（忽略大小写），留空=全部"))
                        .put(
                            "summarize",
                            JSONObject()
                                .put("type", "boolean")
                                .put("description", "true 时把结果交给总结模型归纳，默认 false"),
                        ),
                )
                .put("required", JSONArray().put("path")),
        ),
    )

    arr.put(
        fn(
            Tools.INFO,
            "看文件或目录的信息：体积、修改时间、图片尺寸、md5 与 sha256（20MB 内）。",
            params("path" to str("绝对路径")),
        ),
    )

    arr.put(
        fn(
            Tools.MOVE,
            "移动文件或目录；copy=true 改成复制。跨通道（root / Shizuku / 零宽）会自动选路。",
            JSONObject()
                .put("type", "object")
                .put(
                    "properties",
                    JSONObject()
                        .put("from", str("源路径"))
                        .put("to", str("目标路径"))
                        .put(
                            "copy",
                            JSONObject()
                                .put("type", "boolean")
                                .put("description", "true=复制，默认 false=移动"),
                        ),
                )
                .put("required", JSONArray().put("from").put("to")),
        ),
    )

    arr.put(
        fn(
            Tools.ZIP,
            "压缩或解压 zip：action=zip 把 paths 打包（英文逗号分隔多个路径）；action=unzip 解压到 to。",
            JSONObject()
                .put("type", "object")
                .put(
                    "properties",
                    JSONObject()
                        .put("action", str("zip（默认）或 unzip"))
                        .put("paths", str("仅 zip：要打包的路径，英文逗号分隔"))
                        .put("path", str("仅 unzip：zip 文件路径"))
                        .put("out", str("仅 zip：压缩包输出路径"))
                        .put("to", str("仅 unzip：解压目标目录，留空则解到压缩包同名的文件夹")),
                )
                .put("required", JSONArray().put("action")),
        ),
    )

    arr.put(
        fn(
            Tools.GREP,
            "在文件或整个目录里按内容搜（正则），输出 路径:行号: 内容；跳过二进制与超 2MB 的文件。" +
                "recurse=false 只搜该目录直属文件；context=N 每条命中带 N 行上下文；offset 跳过前 N 条用于翻页；" +
                "summarize=true 让总结模型归纳命中集中在哪、下一步看哪几行。",
            JSONObject()
                .put("type", "object")
                .put(
                    "properties",
                    JSONObject()
                        .put("path", str("文件或目录的绝对路径"))
                        .put("pattern", str("正则表达式"))
                        .put("ext", str("只搜这些扩展名，英文逗号分隔，留空=全部"))
                        .put(
                            "max",
                            JSONObject().put("type", "integer").put("description", "最多命中多少条，默认 60"),
                        )
                        .put(
                            "ignore_case",
                            JSONObject()
                                .put("type", "boolean")
                                .put("description", "是否忽略大小写，默认 true"),
                        )
                        .put(
                            "recurse",
                            JSONObject()
                                .put("type", "boolean")
                                .put("description", "目录是否往下递归，默认 true"),
                        )
                        .put(
                            "context",
                            JSONObject()
                                .put("type", "integer")
                                .put("description", "每条命中带几行上下文，0-10，默认 0（只给命中行）"),
                        )
                        .put(
                            "offset",
                            JSONObject()
                                .put("type", "integer")
                                .put("description", "跳过前多少条命中再返回（翻页用）；结果尾部提示还有后续时带上它"),
                        )
                        .put(
                            "summarize",
                            JSONObject()
                                .put("type", "boolean")
                                .put("description", "true 时把命中结果交给总结模型归纳，默认 false"),
                        ),
                )
                .put("required", JSONArray().put("path").put("pattern")),
        ),
    )

    arr.put(
        fn(
            Tools.BACKUP,
            "文件备份快照：改动文件前系统会自动留存快照，用它查、看、恢复。\n" +
                "action=list（默认）列快照，按时间倒序，返回每条的 id（时间戳目录名）、原路径、动作、大小。\n" +
                "action=show 看某份快照的原文，用 id 指定；不给 id 就按 path 取该文件最新一份。\n" +
                "action=restore 把快照写回原路径（会覆盖当前文件），同样支持 id 或 path 定位。\n" +
                "误删 / 改错就用它救回；恢复前它会给当前文件再存一份快照，恢复本身也可回退。",
            toolIn(
                JSONObject()
                    .put("action", str("list / show / restore，默认 list"))
                    .put("id", str("list 结果里的 id（备份目录时间戳名），show / restore 精确定位用"))
                    .put("path", str("原文件路径；不给 id 时按它找该文件最新一份快照"))
                    .put("kind", str("edit / delete，留空=两种都查"))
                    .put(
                        "limit",
                        JSONObject()
                            .put("type", "integer")
                            .put("description", "list 返回条数，默认 20，上限 100"),
                    ),
            ),
        ),
    )
}
