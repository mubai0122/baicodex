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

package b.ai.device.sys.island.huawei

import android.app.NotificationManager
import android.os.Bundle
import androidx.core.app.NotificationCompat
import b.ai.device.sys.island.BaseIsland
import b.ai.device.sys.island.IslandSpec
import b.ai.device.sys.island.Stage

class HuaweiIsland : BaseIsland() {
    override val channelId = "task_island_hw"

    override fun importance() = NotificationManager.IMPORTANCE_HIGH

    override fun decorate(b: NotificationCompat.Builder, spec: IslandSpec) {
        val run = spec.stage == Stage.RUN
        val prog = if (spec.progress >= 0) spec.progress.coerceIn(0, 100) else 0

        val ex =
            Bundle().apply {
                putString("notification.live.type", "ISLAND")

                putString(
                    "notification.live.event",
                    if (run) "live_view_create" else "live_view_close",
                )
                putString("notification.live.titleOverlay", clip(spec.title, 20))

                putBundle(
                    "notification.live.capsule",
                    Bundle().apply {
                        putInt("type", 1)
                        putString("title", clip(spec.title, 20))
                        putString("content", clip(spec.text, 40))
                        putString("colorTitle", "#FF1A1A1A")
                        putString("colorContent", "#FF666666")
                    },
                )

                putBundle(
                    "notification.live.feature",
                    Bundle().apply {
                        putInt("type", 3)
                        putInt("progress", if (run) prog else 100)
                    },
                )

                putBundle(
                    "notification.live.operation",
                    Bundle().apply {
                        putInt("type", 3)
                        putInt("progress", if (run) prog else 100)
                    },
                )
            }
        b.addExtras(ex)
    }

    private fun clip(s: String, max: Int): String {
        val t = s.replace('\n', ' ').trim()
        return if (t.length <= max) t else t.take(max - 1) + "…"
    }
}
