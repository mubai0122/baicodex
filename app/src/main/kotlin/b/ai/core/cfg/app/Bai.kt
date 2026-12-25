/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:04
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.core.cfg.app

import b.ai.BuildConfig

object Bai {

    val host: String = BuildConfig.BAI_HOST.trim().trimEnd('/').ifBlank { "https://invalid.local" }

    val configured: Boolean
        get() = BuildConfig.BAI_HOST.isNotBlank()

    fun api(path: String): String = host + if (path.startsWith("/")) path else "/$path"
}
