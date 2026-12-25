/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:13
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.device.sys.island.mi

import android.app.NotificationManager
import android.os.Bundle
import androidx.core.app.NotificationCompat
import b.ai.device.sys.island.BaseIsland
import b.ai.device.sys.island.IslandSpec
import b.ai.device.sys.island.Stage
import org.json.JSONObject

class MiIsland : BaseIsland() {
    override val channelId = "task_island_mi"

    override fun importance() = NotificationManager.IMPORTANCE_HIGH

    override fun decorate(b: NotificationCompat.Builder, spec: IslandSpec) {
        val run = spec.stage == Stage.RUN
        val title = clip(spec.title, 24)
        val text = clip(spec.text, 60)

        val big =
            JSONObject().apply {
                put("type", 1)
                put("title", title)
                put("content", text)
                if (spec.progress >= 0) put("progress", spec.progress.coerceIn(0, 100))
            }

        val small =
            JSONObject().apply {
                put("type", 1)
                put("content", text)
            }

        val base =
            JSONObject().apply {
                put("title", title)
                put("colorTitle", "#FF1A1A1A")
                put("content", text)
                put("colorContent", "#FF666666")
                if (spec.progress >= 0) put("progress", spec.progress.coerceIn(0, 100))
            }

        val param =
            JSONObject().apply {
                put("protocol", 1)
                put("param_v2", 1)
                put("param_island", 1)
                put("ticker", title)
                put("baseInfo", base)
                put("bigIslandArea", big)
                put("smallIslandArea", small)

                put("islandTimeout", if (run) 3600 else 60)
                put("timeout", 3)
                if (!run) put("state", 2)
            }

        b.addExtras(Bundle().apply { putString("miui.focus.param", param.toString()) })
    }

    private fun clip(s: String, max: Int): String {
        val t = s.replace('\n', ' ').trim()
        return if (t.length <= max) t else t.take(max - 1) + "…"
    }
}
