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

 // Camera capture helpers shared by the chat composer: intent building with the Android 18
// URI grant changes taken into account, plus a cheap availability probe.
package b.ai.ui.screen.chat.main

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.MediaStore

/** Android 18 (API 38) is the first release that stops adding implicit URI grants for capture
 *  intents, so from there on the caller has to grant EXTRA_OUTPUT read and write access itself.
 *  Below that boundary the flags are harmless and still help camera apps that never relied on
 *  the implicit grant, therefore every release gets the same intent. */
private const val API_RESTRICTED_IMPLICIT_GRANT = 38

/** True when some activity can handle ACTION_IMAGE_CAPTURE. Needs the IMAGE_CAPTURE entry in the
 *  manifest <queries> block, otherwise package visibility hides every camera app on API 30+. */
internal fun hasCameraApp(ctx: Context): Boolean {
    // Hardware flag rules out devices without any camera before spending a query
    if (!ctx.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)) return false
    val probe = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
    return ctx.packageManager.resolveActivity(probe, PackageManager.MATCH_DEFAULT_ONLY) != null
}

/** Build the capture intent for a FileProvider output uri. */
internal fun captureIntent(ctx: Context, out: Uri): Intent {
    val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
    intent.putExtra(MediaStore.EXTRA_OUTPUT, out)
    // Both grants are set on every supported release: API 38+ requires them explicitly, and
    // older camera apps honour them as well, so one code path stays correct on both sides
    val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
    intent.addFlags(flags)
    // A grant only travels with the intent data or ClipData, and EXTRA_OUTPUT is neither,
    // so the uri is attached as ClipData to make the grant reach the camera app
    intent.clipData = ClipData.newRawUri(null, out)
    if (Build.VERSION.SDK_INT >= API_RESTRICTED_IMPLICIT_GRANT) {
        // From API 38 the system no longer hands out the grant when delivering the intent, and
        // some camera apps check the permission before reading EXTRA_OUTPUT, so grant it to every
        // resolved camera package up front instead of relying on the intent flags alone
        runCatching {
            val pkg = PackageManager.MATCH_DEFAULT_ONLY
            ctx.packageManager.queryIntentActivities(intent, pkg).forEach { ri ->
                ctx.grantUriPermission(ri.activityInfo.packageName, out, flags)
            }
        }
    }
    return intent
} // Intent