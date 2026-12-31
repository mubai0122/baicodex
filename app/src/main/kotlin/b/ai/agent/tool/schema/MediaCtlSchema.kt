/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-22
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.agent.tool.schema

import org.json.JSONArray
import org.json.JSONObject
import b.ai.agent.tool.Tools

internal fun mediaCtlSchema(arr: JSONArray) {
    arr.put(
        fn(
            Tools.MEDIA_CONTROL,
            "控制本机正在播放的音乐：播放 / 暂停 / 停止，上一首 / 下一首，以及媒体音量（百分比或档位）。\n" +
                "用 action 选动作：play / pause / toggle / stop / next / previous；" +
                "volume 需要 percent（0..100）或 level（档位 0..最大档位，可从 action=state 看到），两者都给时以 level 为准；" +
                "volume_up / volume_down 按档位加减，可带 step（默认 1）；state 读取当前媒体音量与适配器名称。\n" +
                "音量可带 stream：music（默认）/ ring / alarm / notification / call / system。\n" +
                "播放控制需要工作方式为 Shizuku 或 Root；音量与 state 走应用内 AudioManager，不需要额外权限。\n" +
                "失败时会返回带「路径 / 原因 / 建议」的日志，先读日志再决定下一步，不要原样重试。",
            JSONObject()
                .put("type", "object")
                .put(
                    "properties",
                    JSONObject()
                        .put(
                            "action",
                            str(
                                "要执行的动作：play / pause / toggle / stop / next / previous / volume / volume_up / volume_down / state",
                            ),
                        )
                        .put(
                            "percent",
                            JSONObject()
                                .put("type", "integer")
                                .put("description", "volume：0..100 的百分比"),
                        )
                        .put(
                            "level",
                            JSONObject()
                                .put("type", "integer")
                                .put("description", "volume：档位，0 到该音频流的最大档位；与 percent 同时给时以它为准"),
                        )
                        .put(
                            "step",
                            JSONObject()
                                .put("type", "integer")
                                .put("description", "volume_up / volume_down：一次加减几档，默认 1"),
                        )
                        .put(
                            "stream",
                            str(
                                "音量作用于哪个音频流：music（默认）/ ring / alarm / notification / call / system",
                            ),
                        ),
                )
                .put("required", JSONArray().put("action")),
        ),
    )
}
