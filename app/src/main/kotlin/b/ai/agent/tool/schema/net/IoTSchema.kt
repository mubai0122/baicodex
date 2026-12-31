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

import org.json.JSONArray
import org.json.JSONObject
import b.ai.agent.tool.Tools
import b.ai.agent.tool.schema.fn
import b.ai.agent.tool.schema.num
import b.ai.agent.tool.schema.str
import b.ai.agent.tool.schema.toolIn

internal fun ioTSchema(arr: JSONArray) {

    arr.put(
        fn(
            Tools.A2A,
            "和别的 A2A 智能体（A2A 1.0）对话。action：\n" +
                "- nodes：列本机保存过哪些对端（先调它拿名字）\n" +
                "- card：看对端的 AgentCard（名字、能力、技能、接口地址）\n" +
                "- send：把一条任务派给对端，等它出结果\n" +
                "- get / cancel：用任务 id 查进度 / 让对端取消\n" +
                "- tasks：列对端最近的任务\n" +
                "node 可以是保存过的名字或 id，也可以直接写 http(s):// 地址。",
            toolIn(
                JSONObject()
                    .put("action", str("nodes / card / send / get / cancel / tasks"))
                    .put("node", str("对端：保存过的名字或 id，或直接写 http(s)://地址"))
                    .put("text", str("send 时派过去的任务内容，写清楚要什么结果"))
                    .put("task", str("get / cancel 用的任务 id"))
                    .put("context", str("tasks 时按上下文筛选，可空")),
                "action",
            ),
        ),
    )

    arr.put(
        fn(
            Tools.LAN,
            "局域网团队协作：同一 Wi-Fi 下的两台设备互相派活。先 scan 找设备，再 pair 配对（要对方配对码），" +
                "之后 assign 就能把一条任务交给对面的大模型跑，结果原样回来。action：\n" +
                "- status（默认）：本机协作状态 + 已配对设备\n" +
                "- serve：开/关本机接活服务（on、port）\n" +
                "- scan：扫同一 Wi-Fi 下的设备，约 2 秒\n" +
                "- pair：配对，要 peer（扫到的设备名 / 设备号 / IP）与 code（对方 6 位配对码）\n" +
                "- peers：已配对设备，含在线标记与协作端口\n" +
                "- unpair：解除配对，要 peer\n" +
                "- card：看对面能干什么，要 peer\n" +
                "- assign：把任务派给对面大模型并等结果，要 peer 与 task\n" +
                "- tasks：列对面最近的任务；cancel：取消，要 peer 与 task/任务 id",
            toolIn(
                JSONObject()
                    .put(
                        "action",
                        str(
                            "status / serve / scan / pair / peers / unpair / card / assign / tasks / cancel",
                        ),
                    )
                    .put("peer", str("对面设备：名字、设备号或 IP"))
                    .put("code", str("pair 时对方的 6 位配对码"))
                    .put("task", str("assign 派过去的任务内容"))
                    .put(
                        "on",
                        JSONObject().put("type", "boolean").put("description", "serve 时开关，默认 true"),
                    )
                    .put("port", num("serve 时监听端口，默认沿用设置里的协作端口")),
                "action",
            ),
        ),
    )

    arr.put(
        fn(
            Tools.MI_DEVICES,
            "米家设备台账。action：\n" +
                "- list（默认）：列出本地台账里的设备，带 did、名字、型号、IP、在线状态、有没有本地 token\n" +
                "- sync：拉云端设备清单并进台账，需要已经登录米家账号\n" +
                "- add：手工补一台设备（did + ip + token），没有云端也能局域网直连\n" +
                "要控制设备前先调它拿 did；siid / piid / aiid 是设备自己的规格号。",
            toolIn(
                JSONObject()
                    .put("action", str("list / sync / add，默认 list"))
                    .put("did", str("add 时的设备 did（纯数字）"))
                    .put("ip", str("add 时的设备局域网 IP"))
                    .put("token", str("add 时的设备 token，32 位十六进制"))
                    .put("name", str("add 时的设备名，可空")),
            ),
        ),
    )

    arr.put(
        fn(
            Tools.MI_SCAN,
            "扫一遍局域网，把应答的米家设备 IP 回填台账并标记在线。设备不在同一网段、或没开局域网协议时会扫不到。",
            toolIn(
                JSONObject().put("timeout", num("扫多少毫秒，默认 2500，上限 10000")),
            ),
        ),
    )

    arr.put(
        fn(
            Tools.MI_READ,
            "读米家设备的一个属性（siid 服务 + piid 属性）。局域网连不上会自动回落云端，两边都不通才返回失败。",
            toolIn(
                JSONObject()
                    .put("did", str("设备 did（台账里的 id）"))
                    .put("name", str("设备名，记不住 did 时直接写名字，工具会去台账里找"))
                    .put("siid", num("服务 id"))
                    .put("piid", num("属性 id")),
                "siid",
                "piid",
            ),
        ),
    )

    arr.put(
        fn(
            Tools.MI_WRITE,
            "写米家设备的一个属性。value 会按内容自动转类型：true/false 转布尔、纯数字转整数、带小数点转小数，其余按字符串。" + "这是会改变设备状态的写操作。",
            toolIn(
                JSONObject()
                    .put("did", str("设备 did（台账里的 id）"))
                    .put("name", str("设备名，记不住 did 时直接写名字"))
                    .put("siid", num("服务 id"))
                    .put("piid", num("属性 id"))
                    .put("value", str("要写入的值")),
                "siid",
                "piid",
                "value",
            ),
        ),
    )

    arr.put(
        fn(
            Tools.MI_ACTION,
            "调米家设备的一个动作（siid 服务 + aiid 动作）。args 可选：写 JSON 数组或用逗号分隔。",
            toolIn(
                JSONObject()
                    .put("did", str("设备 did（台账里的 id）"))
                    .put("name", str("设备名，记不住 did 时直接写名字"))
                    .put("siid", num("服务 id"))
                    .put("aiid", num("动作 id"))
                    .put("args", str("动作参数，JSON 数组或逗号分隔，可空")),
                "siid",
                "aiid",
            ),
        ),
    )

    arr.put(
        fn(
            Tools.MUSIC_PLATS,
            "音乐平台设置。action：\n" +
                "- list（默认）：看三个平台（网易云 / QQ 音乐 / 酷我）的启用状态、优先级、登录态与缓存占用\n" +
                "- enable：把某个平台设为唯一启用（一次只让一家说话，免得同一条命令几家一起抢）\n" +
                "- disable：关掉某个平台，至少留一个启用\n" +
                "- quality：改音质档位（标准 128k / 高品 192k / 极高 320k / 无损）\n" +
                "- up：把某个平台在优先级里往上挪一位",
            toolIn(
                JSONObject()
                    .put("action", str("list / enable / disable / quality / up，默认 list"))
                    .put("plat", str("平台：netease / qq / kuwo，也可以写中文名"))
                    .put("quality", str("音质档位，也可以写 320 / 无损 这种简写")),
                "action",
            ),
        ),
    )

    arr.put(
        fn(
            Tools.MUSIC_LOGIN,
            "音乐平台登录态。action：\n" +
                "- status（默认）：看有没有登录\n" +
                "- verify：拿已存的凭据真去查一次账号，能查出昵称才算真登录\n" +
                "- set：把 cookie 存进加密库\n" +
                "- clear：清掉凭据\n" +
                "- sms：给手机号发验证码（只有网易云支持）\n" +
                "- code：用手机号 + 验证码登录（只有网易云支持）\n" +
                "cookie 只进加密库、不回显内容；验证码登录成功后凭据自动落库，不用再 set。",
            toolIn(
                JSONObject()
                    .put("action", str("status / verify / set / clear / sms / code，默认 status"))
                    .put("plat", str("平台：netease / qq / kuwo"))
                    .put("cookie", str("set 时的 cookie 原文，只取第一行"))
                    .put("phone", str("sms / code 时的手机号"))
                    .put("code", str("code 时的短信验证码"))
                    .put("area", str("国家码，默认 86")),
                "plat",
            ),
        ),
    )

    arr.put(
        fn(
            Tools.MUSIC_CACHE,
            "音乐缓存目录（baicode/music）。action：size 只看占用 / clear（默认）真删并回显释放了多少。",
            toolIn(JSONObject().put("action", str("size / clear，默认 clear"))),
        ),
    )
}
