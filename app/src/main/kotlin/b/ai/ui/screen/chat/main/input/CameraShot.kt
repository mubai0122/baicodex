/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:20
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.screen.chat.main.input

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.MediaStore

private const val API_RESTRICTED_IMPLICIT_GRANT = 38

internal fun hasCameraApp(ctx: Context): Boolean {

    if (!ctx.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)) return false
    val probe = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
    return ctx.packageManager.resolveActivity(probe, PackageManager.MATCH_DEFAULT_ONLY) != null
}

internal fun captureIntent(ctx: Context, out: Uri): Intent {
    val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
    intent.putExtra(MediaStore.EXTRA_OUTPUT, out)

    val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
    intent.addFlags(flags)

    intent.clipData = ClipData.newRawUri(null, out)
    if (Build.VERSION.SDK_INT >= API_RESTRICTED_IMPLICIT_GRANT) {

        runCatching {
            val pkg = PackageManager.MATCH_DEFAULT_ONLY
            ctx.packageManager.queryIntentActivities(intent, pkg).forEach { ri ->
                ctx.grantUriPermission(ri.activityInfo.packageName, out, flags)
            }
        }
    }
    return intent
}
