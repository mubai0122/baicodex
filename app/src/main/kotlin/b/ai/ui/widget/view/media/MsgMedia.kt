/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-17
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.widget.view.media

import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.net.Uri
import android.widget.MediaController
import android.widget.Toast
import android.widget.VideoView
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import b.ai.R
import b.ai.core.data.io.store.Opener
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.OnAccent
import b.ai.ui.theme.ScrimBlack
import b.ai.ui.theme.SurfaceMuted
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import java.io.File
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import b.ai.ui.widget.base.CircleIconBox
import b.ai.ui.widget.base.tap

data class MediaMeta(val frame: ImageBitmap?, val durationMs: Long)

object MsgMedia {
    private val VIDEO = arrayOf("mp4", "m4v", "mov", "webm", "mkv", "3gp", "ts")
    private val AUDIO = arrayOf("wav", "mp3", "m4a", "aac", "ogg", "opus", "flac", "amr")
    private val ALL = VIDEO + AUDIO

    private val RAW =
        Regex(
            """(file://)?(/(?:storage|sdcard|data|mnt)/[^\s"'<>()\[\]，。；：、,;]+\.(?:${ALL.joinToString("|")}))""",
            RegexOption.IGNORE_CASE,
        )

    fun isVideo(path: String): Boolean = path.substringAfterLast('.', "").lowercase() in VIDEO

    fun scan(text: String, limit: Int = 4): List<String> {
        if (text.isBlank()) return emptyList()

        if (ALL.none { text.contains(it, ignoreCase = true) }) return emptyList()
        val out = ArrayList<String>(2)
        val seen = HashSet<String>()
        RAW.findAll(text).forEach { m ->
            if (out.size >= limit) return@forEach
            val raw = m.groupValues[2].trim()
            if (raw.isEmpty()) return@forEach
            val p = if (raw.startsWith("file://")) Uri.parse(raw).path ?: return@forEach else raw
            val f = File(p)
            if (!f.isFile || f.length() <= 0L) return@forEach
            if (seen.add(f.absolutePath)) out.add(f.absolutePath)
        }
        return out
    }

    private val cache =
        object : LinkedHashMap<String, MediaMeta>(24, 0.75f, true) {
            override fun removeEldestEntry(
                eldest: MutableMap.MutableEntry<String, MediaMeta>?,
            ): Boolean = size > 24
        }

    fun meta(path: String): MediaMeta {
        cache[path]?.let {
            return it
        }
        val r = MediaMetadataRetriever()
        val out = runCatching {
            r.setDataSource(path)
            val ms =
                r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
                    ?: 0L

            val frame: Bitmap? = r.getFrameAtTime(0, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            val scaled = frame?.let { small(it, 240) }
            MediaMeta(scaled?.asImageBitmap(), ms)
        }
            .getOrElse { MediaMeta(null, 0L) }
        runCatching { r.release() }
        if (out.frame != null) cache[path] = out
        return out
    }

    private fun small(src: Bitmap, side: Int): Bitmap {
        val key = maxOf(src.width, src.height)
        if (key <= side) return src
        val r = side.toFloat() / key
        val out =
            Bitmap.createScaledBitmap(
                src,
                (src.width * r).toInt().coerceAtLeast(1),
                (src.height * r).toInt().coerceAtLeast(1),
                true,
            )
        if (out !== src) src.recycle()
        return out
    }

    fun timeText(ms: Long): String {
        if (ms <= 0L) return "--:--"
        val total = ms / 1000L
        return String.format(Locale.US, "%d:%02d", total / 60L, total % 60L)
    }
}

object MediaAttach {
    val want = mutableStateOf<String?>(null)

    fun send(path: String) {
        want.value = path
    }
}

object MediaView {
    val path = mutableStateOf<String?>(null)

    fun open(p: String) {
        path.value = p
    }

    fun close() {
        path.value = null
    }
}

@Composable
fun MsgMediaCards(paths: List<String>) {
    if (paths.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        paths.forEach { p -> MediaCard(p) }
    }
}

@Composable
private fun MediaCard(path: String) {
    val ctx = LocalContext.current
    val f = remember(path) { File(path) }
    val video = remember(path) { MsgMedia.isVideo(path) }

    val meta by
        produceState(MediaMeta(null, 0L), path) {
            value = withContext(Dispatchers.IO) { MsgMedia.meta(path) }
        }
    Row(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(SurfaceMuted)
            .padding(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(64.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(ScrimBlack.copy(alpha = 0.25f))
                .tap { MediaView.open(path) },
            contentAlignment = Alignment.Center,
        ) {
            val frame = meta.frame
            if (frame != null) {
                Image(
                    bitmap = frame,
                    contentDescription = f.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(64.dp),
                )
            }

            Box(
                Modifier.size(26.dp).clip(CircleShape).background(ScrimBlack.copy(alpha = 0.45f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Filled.PlayArrow,
                    contentDescription = stringResource(R.string.tx_media_play),
                    tint = OnAccent,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text(
                f.name,
                fontSize = 12.sp,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                buildString {
                    append(
                        if (video) stringResource(R.string.tx_media_video)
                        else stringResource(R.string.tx_media_audio),
                    )
                    append(" · ")
                    append(MsgPics.sizeText(f.length()))
                    val d = meta.durationMs
                    if (d > 0L) {
                        append(" · ")
                        append(MsgMedia.timeText(d))
                    }
                },
                fontSize = 10.sp,
                color = TextSecondary,
            )
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MediaChip(stringResource(R.string.tx_media_view)) { MediaView.open(path) }

                MediaChip(stringResource(R.string.tx_media_send)) {
                    MediaAttach.send(path)
                    Toast.makeText(ctx, R.string.tx_media_added, Toast.LENGTH_SHORT).show()
                }

                MediaChip(stringResource(R.string.tx_media_forward)) {
                    Opener.share(ctx, path)?.let {
                        Toast.makeText(ctx, it, Toast.LENGTH_SHORT).show()
                    }
                }

                MediaChip(stringResource(R.string.tx_media_locate)) { MsgPics.copyPath(ctx, path) }
            }
        }
    }
}

@Composable
private fun MediaChip(text: String, onClick: () -> Unit) {
    Row(
        Modifier.clip(RoundedCornerShape(7.dp))
            .background(OnAccent.copy(alpha = 0.10f))
            .tap { onClick() }
            .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        Text(text, fontSize = 10.sp, color = AccentBlue)
    }
}

@Composable
fun MediaViewerDialog(path: String, onClose: () -> Unit) {
    BackHandler { onClose() }
    Box(Modifier.fillMaxSize().background(ScrimBlack)) {
        if (MsgMedia.isVideo(path)) VideoStage(path) else AudioStage(path)
        Row(Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(8.dp)) {
            Box(Modifier.size(48.dp).tap { onClose() }, contentAlignment = Alignment.Center) {
                CircleIconBox(
                    Icons.Filled.Close,
                    desc = stringResource(R.string.tx_media_close),
                    size = 32.dp,
                ) {
                    onClose()
                }
            }
        }
    }
}

@Composable
private fun VideoStage(path: String) {
    var view by remember(path) { mutableStateOf<VideoView?>(null) }

    DisposableEffect(path) {
        onDispose { view?.stopPlayback() }
    }
    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { c ->
            VideoView(c)
                .apply {
                    val mc = MediaController(c)
                    mc.setAnchorView(this)
                    setMediaController(mc)
                    setVideoPath(path)
                    setOnPreparedListener { mp ->
                        mp.isLooping = true
                        start()
                    }
                }
                .also { view = it }
        },
    )
}

@Composable
private fun AudioStage(path: String) {
    val ctx = LocalContext.current
    var player by remember(path) { mutableStateOf<MediaPlayer?>(null) }
    var playing by remember(path) { mutableStateOf(false) }
    var posMs by remember(path) { mutableStateOf(0L) }
    var totalMs by remember(path) { mutableStateOf(0L) }

    DisposableEffect(path) {
        val mp = runCatching {
            MediaPlayer().apply {
                setDataSource(ctx, Uri.fromFile(File(path)))
                prepare()
            }
        }
            .getOrNull()
        player = mp
        totalMs = mp?.duration?.toLong()?.coerceAtLeast(0L) ?: 0L
        onDispose {
            runCatching { mp?.stop() }
            runCatching { mp?.release() }
            player = null
        }
    }

    LaunchedEffect(playing, player) {
        val mp = player ?: return@LaunchedEffect
        while (playing) {
            posMs = runCatching { mp.currentPosition.toLong() }.getOrDefault(posMs)
            delay(200)
        }
    }

    Column(
        Modifier.fillMaxSize().padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            File(path).name,
            fontSize = 14.sp,
            color = TextPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(14.dp))

        Box(
            Modifier.fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(OnAccent.copy(alpha = 0.18f)),
        ) {
            val ratio = if (totalMs <= 0L) 0f else (posMs.toFloat() / totalMs).coerceIn(0f, 1f)
            Box(
                Modifier.fillMaxWidth(ratio).height(4.dp).background(AccentBlue),
            )
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(MsgMedia.timeText(posMs), fontSize = 10.sp, color = TextSecondary)
            Text(MsgMedia.timeText(totalMs), fontSize = 10.sp, color = TextSecondary)
        }
        Spacer(Modifier.height(18.dp))
        Box(
            Modifier.size(56.dp).clip(CircleShape).background(AccentBlue).tap {
                val mp = player ?: return@tap
                if (mp.isPlaying) {
                    mp.pause()
                    playing = false
                    posMs = mp.currentPosition.toLong()
                } else {
                    mp.start()
                    playing = true
                }
            },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Filled.PlayArrow,
                contentDescription =
                    stringResource(
                        if (playing) R.string.tx_media_pause else R.string.tx_media_play,
                    ),
                tint = OnAccent,
                modifier = Modifier.size(26.dp),
            )
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MediaChip(stringResource(R.string.tx_media_forward)) {
                Opener.share(ctx, path)?.let { Toast.makeText(ctx, it, Toast.LENGTH_SHORT).show() }
            }
            MediaChip(stringResource(R.string.tx_media_locate)) { MsgPics.copyPath(ctx, path) }
        }
    }
}
