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

/**
 * MIUI / HyperOS media adapter.
 *
 * HyperOS gates input injection behind the「USB 调试（安全设置）」developer switch: `input keyevent`
 * exits 0 while printing a SecurityException, so the base order (input first on API 30..32)
 * silently fails there. `cmd media_session dispatch` does not need that switch, hence the
 * session command goes first from Android 11 and input stays as the fallback only.
 */
package b.ai.device.sys.hw.media.mi

import android.os.Build
import b.ai.device.sys.hw.media.BaseMedia
import b.ai.device.sys.hw.media.miDispatchCommands

/** MIUI / HyperOS media controller: session command first, input keyevent as fallback. */
class MiMedia : BaseMedia() {
    override fun dispatchCommands(kind: String): List<String> =
        miDispatchCommands(kind, Build.VERSION.SDK_INT)
} //mi media
