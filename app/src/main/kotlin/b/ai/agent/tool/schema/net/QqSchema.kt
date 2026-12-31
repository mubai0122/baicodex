/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-21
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

internal fun qqSchema(arr: JSONArray) {
    arr.put(
        fn(
            Tools.QQ_BOT,
            "QQ 官方机器人：用自己的机器人身份发消息或查状态。先在设置 → 扩展 → 工具集 → QQ 机器人里填好 " +
                "appId 与 appSecret 并打开开关，否则会直接返回未配置的提示。" +
                "action=token 只换一次 access_token 验证凭据是否可用；action=gateway 查事件网关地址；" +
                "action=send 发一条消息，通道用 kind 选：c2c 单聊（target 是用户 openid）、" +
                "group 群聊（target 是 group_openid）、channel 子频道（target 是 channel_id）、" +
                "dms 频道私信（target 是 guild_id）。被动回复时带上 msg_id 与 msg_seq，" +
                "群聊 5 分钟内、单聊 60 分钟内有效，同一条消息最多回复 5 次。",
            toolIn(
                JSONObject()
                    .put("action", str("token（验证凭据）/ gateway（查网关）/ send（发消息，默认）"))
                    .put("kind", str("send 用：c2c 单聊 / group 群聊 / channel 子频道 / dms 频道私信"))
                    .put(
                        "target",
                        str(
                            "send 必填：目标 id，取决于 kind（openid / group_openid / channel_id / guild_id）",
                        ),
                    )
                    .put("content", str("send 必填：消息正文，纯文本或 Markdown 片段"))
                    .put("markdown", str("true 时用 msg_type=2 发送 Markdown，默认跟随设置页开关"))
                    .put("msg_id", str("被动回复时填原消息的消息 id，不填就是主动消息"))
                    .put("msg_seq", num("同一条被回复消息的第几次回复，1~5，默认 1"))
                    .put("sandbox", str("true 走沙箱环境，默认跟随设置页开关")),
                "action",
            ),
        ),
    )
}
