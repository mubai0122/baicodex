/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-20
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
 * Append the currency conversion and world time tool definitions to [arr].
 *
 * Split out of Tools.definitions() so every domain keeps its own readable file. The
 * constant names are qualified as Tools.X because the tools object owns them.
 */
internal fun lookupSchema(arr: JSONArray) {
    // 汇率换算：日期可空，两个货币代码必填，公开接口不给 key 也能查
    arr.put(
        fn(
            Tools.FX,
            "汇率换算：给两个货币代码与一个日期，返回官方参考汇率与换算结果（数据来自公开接口，" +
                "无需任何 key）。date 不填表示最新一个交易日；周末与节假日没有新价时自动回退到上一个交易日。" +
                "凡是要报汇率、算外币折人民币，先调它，不要凭记忆编汇率。",
            toolIn(
                JSONObject()
                    .put("from", str("源货币代码，三个字母，如 USD、CNY、EUR、JPY"))
                    .put("to", str("目标货币代码，三个字母，如 CNY、USD、JPY"))
                    .put("date", str("取价日期 yyyy-MM-dd；不填=最新一个交易日"))
                    .put("amount", num("要换算的金额，默认 1")),
                "from", "to"
            )
        )
    )

    // 世界时间：地区代码就是 IANA 时区 id，并进接口路径
    arr.put(
        fn(
            Tools.WORLD_TIME,
            "获取世界时间：按地区代码查当地此刻的日期时间、星期、UTC 偏移、夏令时与时间戳" +
                "（数据来自公开接口，无需任何 key）。地区代码用 IANA 时区 id，形如 Asia/Shanghai、" +
                "Europe/London、America/New_York、UTC；action=list 可以列出全部可用代码。" +
                "问「某地现在几点」「那边是几号」时用它，不要用本地 time 工具硬算时区。",
            toolIn(
                JSONObject()
                    .put("action", str("now（默认）查某个地区的当前时间 / list 列出可用地区代码"))
                    .put("zone", str("now 必填：地区代码（IANA 时区 id），如 Asia/Shanghai、Europe/London、UTC"))
                    .put("keyword", str("仅 list：按关键字过滤地区代码，如 shanghai、America"))
                    .put("limit", num("仅 list：最多列多少条，默认 60，最多 200")),
                "action"
            )
        )
    )
}
