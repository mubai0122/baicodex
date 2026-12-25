/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:14
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.device.sys.island

import android.os.Build
import b.ai.device.sys.island.honor.HonorIsland
import b.ai.device.sys.island.huawei.HuaweiIsland
import b.ai.device.sys.island.mi.MiIsland
import b.ai.device.sys.island.oppo.OppoIsland
import b.ai.device.sys.island.plain.PlainIsland
import b.ai.device.sys.island.samsung.SamsungIsland
import b.ai.device.sys.island.vivo.VivoIsland

enum class Rom(val label: String) {
    MI("小米 / 红米"),
    HUAWEI("华为"),
    HONOR("荣耀"),
    OPPO("OPPO / 一加"),
    VIVO("vivo / iQOO"),
    SAMSUNG("三星"),
    PLAIN("通用"),
}

object Vendor {

    val rom: Rom by lazy { detect() }

    private fun detect(): Rom {
        val m = (Build.MANUFACTURER + " " + Build.BRAND + " " + Build.DISPLAY).lowercase()
        return when {
            m.contains("xiaomi") || m.contains("redmi") || m.contains("poco") -> Rom.MI

            m.contains("honor") -> Rom.HONOR
            m.contains("huawei") -> Rom.HUAWEI
            m.contains("oppo") || m.contains("oneplus") || m.contains("realme") -> Rom.OPPO
            m.contains("vivo") || m.contains("iqoo") -> Rom.VIVO
            m.contains("samsung") -> Rom.SAMSUNG
            else -> Rom.PLAIN
        }
    }

    fun create(): IslandImpl =
        when (rom) {
            Rom.MI -> MiIsland()
            Rom.HUAWEI -> HuaweiIsland()
            Rom.HONOR -> HonorIsland()
            Rom.OPPO -> OppoIsland()
            Rom.VIVO -> VivoIsland()
            Rom.SAMSUNG -> SamsungIsland()
            Rom.PLAIN -> PlainIsland()
        }

    val shared: IslandImpl by lazy { create() }
}
