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

package b.ai.agent.tool.schema.flow

import b.ai.agent.sub.AgentPresets
import org.json.JSONArray
import org.json.JSONObject
import b.ai.agent.tool.Tools
import b.ai.agent.tool.schema.fn
import b.ai.agent.tool.schema.num
import b.ai.agent.tool.schema.str
import b.ai.agent.tool.schema.toolIn

internal fun flowSchema(arr: JSONArray) {

    val subItem =
        JSONObject()
            .put("type", "object")
            .put(
                "properties",
                JSONObject()
                    .put("title", str("这条子任务的名字，2-8 字，汇总时用它分节"))
                    .put("task", str("交给分智能体的完整指令：做什么、在哪做、要什么格式的结论"))
                    .put(
                        "priority",
                        str(
                            "优先级 high / normal / low，默认 normal。high 先占并行槽；会写文件或执行命令的任务至少给 normal，关键步骤给 high",
                        ),
                    )
                    .put(
                        "agent",
                        str(
                            "可选：用哪个子智能体预设（填预设名字）。预设决定它可用的工具与额外要求，" +
                                "不填则子智能体拿到跟你一样（除嵌套派活 / 提问 / 屏幕操作外）的全部工具。" +
                                "可用预设：" +
                                AgentPresets.catalog(),
                        ),
                    ),
            )
            .put("required", JSONArray().put("title").put("task"))
    arr.put(
        fn(
            Tools.SUB,
            "派分智能体并行干活：一次给 2-4 条互相独立的子任务（查资料、读文件、搜代码、写文件、跑命令、查车次），" +
                "它们同时跑，各自返回结论，最后一次给你合并后的结果。每条任务必须标 priority：high 先跑、low 最后跑。" +
                "子智能体的工具权限和确认弹窗跟你完全一致，用户拒绝的那一步会如实回报。" +
                "适合「同时推进几件互不依赖的事」；只有一件事时自己做更快。",
            JSONObject()
                .put("type", "object")
                .put(
                    "properties",
                    JSONObject()
                        .put(
                            "tasks",
                            JSONObject()
                                .put("type", "array")
                                .put("items", subItem)
                                .put("description", "子任务列表，2-4 条最好，最多 6 条"),
                        ),
                )
                .put("required", JSONArray().put("tasks")),
        ),
    )

    val stepItem =
        JSONObject()
            .put("type", "object")
            .put(
                "properties",
                JSONObject()
                    .put("title", str("这一步的名字，2-8 字，报告里用它分节"))
                    .put("task", str("交给分智能体的完整指令：做什么、在哪做、要什么格式的结果。每步独立，拿不到上一步的结论"))
                    .put(
                        "retry",
                        JSONObject().put("type", "integer").put("description", "失败后重试几次，默认 1，最多 3"),
                    )
                    .put("on_fail", str("stop / skip：重试用完还失败时，是停住整条流还是跳过继续，默认 stop")),
            )
            .put("required", JSONArray().put("task"))
    val stepsProp =
        JSONObject()
            .put("type", "array")
            .put("items", stepItem)
            .put("description", "步骤列表，按顺序执行，最多 12 步")
    arr.put(
        fn(
            Tools.FLOW_RUN,
            "跑一条工作流：多个步骤按顺序执行，每一步交给一个分智能体做完再进下一步。" +
                "适合「先查、再改、再验证」这种有先后的活；互相独立的活直接用 subagent_run 并行更快。" +
                "给 flow_id 就跑已保存的流；也可以直接给 name + steps 现跑一次（不存盘）。" +
                "每步失败会按 retry 重试，重试用完按 on_fail 停住或跳过。",
            toolIn(
                JSONObject()
                    .put("flow_id", str("已保存工作流的 id（先用 flow_list 查）"))
                    .put("name", str("临时工作流的名字，不存盘时用"))
                    .put("steps", stepsProp),
            ),
        ),
    )

    arr.put(
        fn(
            Tools.FLOW_SAVE,
            "把一组步骤保存成工作流，以后能一键跑或定时跑。带上 at 就同时登记定时（到点自动执行）。" + "传 id 就是覆盖已有的那条。",
            toolIn(
                JSONObject()
                    .put("id", str("要覆盖的工作流 id，留空表示新建"))
                    .put("name", str("工作流名字，2-12 字"))
                    .put("steps", stepsProp)
                    .put("at", str("定时时间，格式 2026-01-01 08:30 或 08:30（今天这个点）；不填就不绑定定时"))
                    .put(
                        "daily",
                        JSONObject().put("type", "boolean").put("description", "true 表示每天同一时间跑"),
                    )
                    .put(
                        "auto",
                        JSONObject()
                            .put("type", "boolean")
                            .put("description", "到点是否自动执行，默认 true；false 就只发通知提醒"),
                    )
                    .put(
                        "on",
                        JSONObject().put("type", "boolean").put("description", "开关，默认 true"),
                    ),
                "name",
                "steps",
            ),
        ),
    )

    arr.put(
        fn(
            Tools.FLOW_LIST,
            "列出已保存的工作流：id、名字、步骤数、定时、上次跑的结果。要跑或要改之前先调它拿 id。",
            JSONObject().put("type", "object").put("properties", JSONObject()),
        ),
    )

    arr.put(
        fn(
            Tools.CHAT_SEARCH,
            "在本地聊天记录里按关键词搜历史消息，返回命中的会话标题、说话人、时间与片段，" +
                "并按「用户 / 助手 / 压缩摘要」给出条数统计。" +
                "用户问「上次那个报错怎么解决的」「我之前说过什么」「你当时怎么答的」时先用它，别凭空回忆；" +
                "role 可只查一方说的话，include_compressed 决定是否把上下文压缩摘要也算进来。",
            JSONObject()
                .put("type", "object")
                .put(
                    "properties",
                    JSONObject()
                        .put("query", str("关键词，尽量取原话里的名词或报错片段"))
                        .put("session_id", str("只搜某个会话时填，留空搜全部会话"))
                        .put(
                            "role",
                            JSONObject()
                                .put("type", "string")
                                .put("enum", JSONArray().put("all").put("user").put("assistant"))
                                .put("description", "只查某一方：user=我说的话，assistant=AI 说的话，all=都查（默认）"),
                        )
                        .put(
                            "include_compressed",
                            JSONObject()
                                .put("type", "boolean")
                                .put("description", "是否把上下文压缩摘要（role=summary）也算进结果，默认 false"),
                        )
                        .put(
                            "limit",
                            JSONObject()
                                .put("type", "integer")
                                .put("description", "最多返回多少条，默认 20，上限 50"),
                        )
                        .put("at_from", str("只看这个时间之后的消息：yyyy-MM-dd HH:mm 或 10/13 位时间戳，留空不限"))
                        .put("at_to", str("只看这个时间之前的消息，格式同上，留空不限")),
                )
                .put("required", JSONArray().put("query")),
        ),
    )

    arr.put(
        fn(
            Tools.CHAT_CONTEXT,
            "按消息 id 读它前后的完整对话：chat_search 只给命中片段，片段往往看不出前因后果，" +
                "要弄清「当时到底怎么回事」就拿命中里的 id 调它。返回锚点前后各若干条，" +
                "每条都带 id、说话人、时间与正文（工具消息带工具名与成败），" +
                "可以再拿其中任意一条的 id 继续往前往后翻。",
            JSONObject()
                .put("type", "object")
                .put(
                    "properties",
                    JSONObject()
                        .put("message_id", num("锚点消息 id（chat_search 命中里的 id）"))
                        .put(
                            "before",
                            JSONObject()
                                .put("type", "integer")
                                .put("description", "往前读几条，默认 6，上限 30"),
                        )
                        .put(
                            "after",
                            JSONObject()
                                .put("type", "integer")
                                .put("description", "往后读几条，默认 6，上限 30"),
                        )
                        .put(
                            "max_chars",
                            JSONObject()
                                .put("type", "integer")
                                .put("description", "每条正文最多显示多少字，默认 1200，范围 120-6000"),
                        ),
                )
                .put("required", JSONArray().put("message_id")),
        ),
    )

    arr.put(
        fn(
            Tools.FLOW_AUTO,
            "按目标自动创建一条工作流：模型先把目标拆成可执行步骤，再自动补一条「自测与验收」步骤，" + "保存后返回测试清单。只想存现成步骤就直接带 steps（会跳过自动拆解）。",
            JSONObject()
                .put("type", "object")
                .put(
                    "properties",
                    JSONObject()
                        .put("name", str("工作流名字，2-12 字，留空取目标前 12 字"))
                        .put("goal", str("要达成的目标，写清产出与验收标准"))
                        .put("steps", stepsProp)
                        .put("at", str("可选：定时时间，格式 08:30 或 2026-01-01 08:30"))
                        .put(
                            "daily",
                            JSONObject().put("type", "boolean").put("description", "true 表示每天同一时间"),
                        ),
                )
                .put("required", JSONArray().put("name").put("goal")),
        ),
    )

    arr.put(
        fn(
            Tools.REF_SCAN,
            "扫工作区建重构索引：在 .docs/ 下生成 function.txt（每个文件干什么）、imports.txt（依赖关系）、" +
                "index.txt（规模与入口）。改完一批代码要重跑一次，后面查引用 / 查依赖都靠它。",
            toolIn(JSONObject().put("ws", str("工作区根目录，留空=当前绑定的工作区"))),
        ),
    )

    arr.put(
        fn(
            Tools.REF_REFS,
            "查谁 import / 引用了目标文件：给文件名（可只给类名）就扫全工作区，返回 文件:行号: import。",
            toolIn(
                JSONObject()
                    .put("ws", str("工作区根目录，留空=当前绑定工作区"))
                    .put("target", str("目标文件相对路径或文件名，如 Tools.kt")),
                "target",
            ),
        ),
    )

    arr.put(
        fn(
            Tools.REF_DEPS,
            "查目标文件自己依赖了谁：列它的 import，凡是工作区里能找到的标出对应文件，顺着摸依赖链。",
            toolIn(
                JSONObject().put("ws", str("工作区根目录，留空=当前绑定工作区")).put("file", str("目标文件相对路径或文件名")),
                "file",
            ),
        ),
    )

    arr.put(
        fn(
            Tools.REF_PLAN,
            "生成重构计划骨架：mode=lang 换语言、mode=arch 换架构，落 .docs/refactor.txt，步骤可一步步勾掉。",
            toolIn(
                JSONObject()
                    .put("ws", str("工作区根目录，留空=当前绑定工作区"))
                    .put("mode", str("lang=换语言，arch=换架构"))
                    .put("note", str("补充说明，例如「Kotlin 迁 Rust 核心层」")),
                "mode",
            ),
        ),
    )

    arr.put(
        fn(
            Tools.GIT,
            "对工作区做 git 操作：status（默认，看改了哪些）/ diff（看具体改动，含 stat）/ log / branch / " +
                "add（全部暂存）/ commit（需要 message，会自动先 add -A）。path 留空=当前工作区。" +
                "提交前先把 diff 看一遍，别把临时文件、密钥一起提交。",
            toolIn(
                JSONObject()
                    .put("path", str("仓库目录，留空=当前工作区"))
                    .put("action", str("status / diff / log / branch / add / commit，默认 status"))
                    .put("message", str("仅 commit：提交说明，写清这次改了什么"))
                    .put("limit", num("仅 log：最多几条，默认 20")),
                "action",
            ),
        ),
    )

    arr.put(
        fn(
            Tools.CHOREO,
            "启用编排：在工作区的 .baicodex/choreography 下建立计划目录并取回编排协议。" +
                "调用后你会拿到 Plan.md / Task.md / Keypoints.md 的确切写法与状态档位，" +
                "之后必须先把任务计划写进 Plan.md 再动手。目标复杂、需要跨多步推进时先调它；" +
                "一句话能说完的事不要调。已有计划会原样保留，重复调用是继续而不是重置。",
            toolIn(JSONObject()),
        ),
    )

    arr.put(
        fn(
            Tools.TODO,
            "跨轮持久任务清单（存在应用私有目录）。action=list（默认）看全部 / add 加一条（要 text）/ " +
                "done、undone 改状态（要 id）/ del 删一条（要 id）/ clear 清空。多轮长任务用它记进度。",
            toolIn(
                JSONObject()
                    .put("action", str("list / add / done / undone / del / clear，默认 list"))
                    .put("text", str("仅 add：要记的事，一句话说清"))
                    .put("id", str("done / undone / del：条目 id，先从 list 里拿")),
                "action",
            ),
        ),
    )

    arr.put(
        fn(
            Tools.TIME,
            "时间换算，比模型自己算可靠。action=now（默认）给本地/UTC 时间、秒与毫秒时间戳、时区；" +
                "action=parse 把日期或时间戳解释成完整时间（value）；action=diff 算 value 到 to 差多少。" +
                "凡是要报「现在几点」「距今多久」「两个时间差几天」，先调它。",
            toolIn(
                JSONObject()
                    .put("action", str("now / parse / diff，默认 now"))
                    .put("value", str("parse / diff：日期（2026-01-01 08:30）或 10/13 位时间戳"))
                    .put("to", str("仅 diff：另一个时间")),
                "action",
            ),
        ),
    )

    arr.put(
        fn(
            Tools.CRON,
            "应用内定时任务：action=list（默认）/ add（要 prompt 与 at）/ del / on / off（要 id）。" +
                "at 支持 HH:mm（今天这个点）与 yyyy-MM-dd HH:mm；daily=true 每天同一时间跑；" +
                "auto=true 到点自动执行，false 只发通知提醒。到点要真干活就用它，别用 exec_shell 挂 sleep。",
            toolIn(
                JSONObject()
                    .put("action", str("list / add / del / on / off，默认 list"))
                    .put("prompt", str("仅 add：到点要执行什么"))
                    .put("at", str("仅 add：HH:mm 或 yyyy-MM-dd HH:mm"))
                    .put(
                        "daily",
                        JSONObject()
                            .put("type", "boolean")
                            .put("description", "true=每天同一时间，默认 false"),
                    )
                    .put(
                        "auto",
                        JSONObject()
                            .put("type", "boolean")
                            .put("description", "true=自动执行，false=只提醒，默认 true"),
                    )
                    .put("id", str("del / on / off：任务 id，先从 list 里拿")),
                "action",
            ),
        ),
    )

    arr.put(
        fn(
            Tools.DIFF,
            "文本比对：给 a / b 两段文本，或 file_a / file_b 两个文件路径，返回 unified diff。" +
                "改完文件想确认「只改了这几行」就调它，不要靠肉眼对全文。",
            toolIn(
                JSONObject()
                    .put("a", str("左文本"))
                    .put("b", str("右文本"))
                    .put("file_a", str("左文件路径（优先于 a）"))
                    .put("file_b", str("右文件路径（优先于 b）")),
            ),
        ),
    )
}
