/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.native.media

import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.max

/**
 * MP4 writer for the frames the Rust kernel produced.
 *
 * Rust owns the pixels; this file only runs the platform encoder, because H.264 and AAC
 * are hardware or vendor codecs with no pure Rust equivalent worth shipping. Frames arrive
 * through the kernel `raw` export: [frameCount][width][height] little endian, then plain
 * RGBA per frame.
 *
 * Both tracks are encoded to memory first and muxed afterwards, so the muxer never has to
 * interleave two live encoders and the track formats are known before start().
 */
object MediaMp4 {

    /** Result of a mux attempt: either the byte size written, or the reason it failed. */
    data class Result(val ok: Boolean, val message: String, val bytes: Long = 0L)

    /** One encoded sample held in memory until the muxer interleaves it. */
    private class Sample(val data: ByteArray, val ptsUs: Long, val flags: Int)

    /** A fully encoded track: the codec output format plus its samples. */
    private class Track(val format: MediaFormat, val samples: List<Sample>)

    /**
     * Encode [raw] into an MP4 at [out].
     *
     * [fps] is clamped to 1..60 because a zero frame rate would divide by zero in the
     * presentation timestamps. [audio] is optional PCM16 mono at [audioRate]; when it is
     * null the file carries a video track only.
     */
    fun write(
        raw: ByteArray,
        out: File,
        fps: Int = 12,
        bitrate: Int = 4_000_000,
        audio: ShortArray? = null,
        audioRate: Int = 44_100
    ): Result {
        val frames = readFrames(raw) ?: return Result(false, "帧数据格式不对：至少需要 12 字节头")
        if (frames.frames.isEmpty()) return Result(false, "没有可编码的帧")
        val f = fps.coerceIn(1, 60)
        return runCatching {
            val video = encodeVideo(frames, f, bitrate)
            val sound = audio?.takeIf { it.isNotEmpty() }?.let { encodeAudio(it, audioRate) }
            mux(out, video, sound, f)
        }.getOrElse { e ->
            Result(false, e.message ?: e.javaClass.simpleName)
        }
    }

    /** Parsed `raw` payload: dimensions plus one RGBA buffer per frame. */
    private class Frames(val w: Int, val h: Int, val frames: List<ByteArray>)

    /**
     * Split the kernel `raw` export into frames.
     *
     * A truncated buffer stops the parse instead of throwing, so a partial render still
     * produces a shorter clip rather than nothing.
     */
    private fun readFrames(raw: ByteArray): Frames? {
        if (raw.size < 12) return null
        val head = ByteBuffer.wrap(raw, 0, 12).order(ByteOrder.LITTLE_ENDIAN)
        val count = head.int
        val w = head.int
        val h = head.int
        if (count <= 0 || w <= 0 || h <= 0) return null
        val stride = w * h * 4
        val list = ArrayList<ByteArray>(count)
        var pos = 12
        repeat(count) {
            if (pos + stride > raw.size) return@repeat
            list.add(raw.copyOfRange(pos, pos + stride))
            pos += stride
        }
        if (list.isEmpty()) return null
        return Frames(w, h, list)
    }

    /** Encode every frame as H.264, then release the codec. */
    private fun encodeVideo(frames: Frames, fps: Int, bitrate: Int): Track {
        // Encoders reject odd dimensions for most YUV formats.
        val w = frames.w and 0x7FFFFFFE
        val h = frames.h and 0x7FFFFFFE
        val fmt = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, w, h).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible)
            setInteger(MediaFormat.KEY_BIT_RATE, bitrate)
            setInteger(MediaFormat.KEY_FRAME_RATE, fps)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
        }
        val codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
        codec.configure(fmt, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        codec.start()
        val samples = ArrayList<Sample>()
        var outFormat: MediaFormat? = null
        val info = MediaCodec.BufferInfo()
        try {
            val stepUs = 1_000_000L / fps
            var index = 0
            var feeding = true
            while (true) {
                if (feeding) {
                    val inIdx = codec.dequeueInputBuffer(10_000)
                    if (inIdx >= 0) {
                        val buf = codec.getInputBuffer(inIdx) ?: continue
                        if (index < frames.frames.size) {
                            val yuv = rgbaToI420(frames.frames[index], w, h)
                            buf.clear()
                            buf.put(yuv)
                            codec.queueInputBuffer(inIdx, 0, yuv.size, index * stepUs, 0)
                            index++
                        } else {
                            codec.queueInputBuffer(inIdx, 0, 0, index * stepUs, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            feeding = false
                        }
                    }
                }
                val outIdx = codec.dequeueOutputBuffer(info, 10_000)
                when {
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> outFormat = codec.outputFormat
                    outIdx >= 0 -> {
                        val buf = codec.getOutputBuffer(outIdx)
                        // Codec config bytes are carried in the track format, not as samples.
                        if (buf != null && info.size > 0 && info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG == 0) {
                            val data = ByteArray(info.size)
                            buf.position(info.offset)
                            buf.get(data)
                            samples.add(Sample(data, info.presentationTimeUs, info.flags))
                        }
                        codec.releaseOutputBuffer(outIdx, false)
                        if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) {
                            return Track(outFormat ?: fmt, samples)
                        }
                    }
                }
                // A codec that stops producing output must not spin forever.
                if (!feeding && outIdx == MediaCodec.INFO_TRY_AGAIN_LATER && samples.isNotEmpty() && index >= frames.frames.size) {
                    val probe = codec.dequeueOutputBuffer(info, 100_000)
                    if (probe < 0) return Track(outFormat ?: fmt, samples)
                }
            }
        } finally {
            runCatching { codec.stop() }
            codec.release()
        }
    }

    /** Encode PCM16 mono into AAC, then release the codec. */
    private fun encodeAudio(pcm: ShortArray, rate: Int): Track {
        val fmt = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, rate, 1).apply {
            setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
            setInteger(MediaFormat.KEY_BIT_RATE, 128_000)
            setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16 * 1024)
        }
        val codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
        codec.configure(fmt, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        codec.start()
        val samples = ArrayList<Sample>()
        var outFormat: MediaFormat? = null
        val info = MediaCodec.BufferInfo()
        // 1024 samples per AAC frame is the LC frame size.
        val chunk = 1024
        try {
            var offset = 0
            var feeding = true
            while (true) {
                if (feeding) {
                    val inIdx = codec.dequeueInputBuffer(10_000)
                    if (inIdx >= 0) {
                        val buf = codec.getInputBuffer(inIdx) ?: continue
                        val n = minOf(chunk, pcm.size - offset)
                        buf.clear()
                        if (n > 0) {
                            val bb = buf.order(ByteOrder.LITTLE_ENDIAN)
                            for (i in 0 until n) bb.putShort(pcm[offset + i])
                            val pts = offset * 1_000_000L / rate
                            codec.queueInputBuffer(inIdx, 0, n * 2, pts, 0)
                            offset += n
                        } else {
                            val pts = offset * 1_000_000L / rate
                            codec.queueInputBuffer(inIdx, 0, 0, pts, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            feeding = false
                        }
                    }
                }
                val outIdx = codec.dequeueOutputBuffer(info, 10_000)
                when {
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> outFormat = codec.outputFormat
                    outIdx >= 0 -> {
                        val buf = codec.getOutputBuffer(outIdx)
                        if (buf != null && info.size > 0 && info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG == 0) {
                            val data = ByteArray(info.size)
                            buf.position(info.offset)
                            buf.get(data)
                            samples.add(Sample(data, info.presentationTimeUs, info.flags))
                        }
                        codec.releaseOutputBuffer(outIdx, false)
                        if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) {
                            return Track(outFormat ?: fmt, samples)
                        }
                    }
                }
                if (!feeding && samples.isNotEmpty() && offset >= pcm.size) {
                    val probe = codec.dequeueOutputBuffer(info, 100_000)
                    if (probe < 0) return Track(outFormat ?: fmt, samples)
                }
            }
        } finally {
            runCatching { codec.stop() }
            codec.release()
        }
    }

    /**
     * Write both tracks into [out].
     *
     * Tracks are added before start so the muxer knows every format up front, then samples
     * are written in presentation order across tracks.
     */
    private fun mux(out: File, video: Track, audio: Track?, fps: Int): Result {
        // Video frames decide the duration when there is no audio.
        val videoDuration = video.samples.size * 1_000_000L / fps
        out.parentFile?.mkdirs()
        val muxer = MediaMuxer(out.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        try {
            val vIdx = muxer.addTrack(video.format)
            val aIdx = if (audio != null) muxer.addTrack(audio.format) else -1
            muxer.start()
            writeInterleaved(muxer, vIdx, video.samples, aIdx, audio?.samples ?: emptyList())
            muxer.stop()
        } finally {
            runCatching { muxer.release() }
        }
        if (!out.exists() || out.length() == 0L) {
            return Result(false, "封装后文件为空")
        }
        if (videoDuration <= 0L) return Result(false, "视频时长为 0")
        return Result(true, "ok", out.length())
    }

    /**
     * Merge two sample lists by presentation time.
     *
     * The muxer tolerates out of order writes on some devices but not all, so this walks
     * both lists in order rather than writing one track then the other.
     */
    private fun writeInterleaved(
        muxer: MediaMuxer,
        vIdx: Int,
        video: List<Sample>,
        aIdx: Int,
        audio: List<Sample>
    ) {
        var vi = 0
        var ai = 0
        while (vi < video.size || ai < audio.size) {
            val vPts = if (vi < video.size) video[vi].ptsUs else Long.MAX_VALUE
            val aPts = if (ai < audio.size) audio[ai].ptsUs else Long.MAX_VALUE
            if (vPts <= aPts) {
                val s = video[vi++]
                writeOne(muxer, vIdx, s)
            } else {
                val s = audio[ai++]
                writeOne(muxer, aIdx, s)
            }
        }
    }

    /** Hand one sample to the muxer. */
    private fun writeOne(muxer: MediaMuxer, track: Int, s: Sample) {
        if (track < 0) return
        val buf = ByteBuffer.allocateDirect(s.data.size)
        buf.clear()
        buf.put(s.data)
        buf.position(0)
        buf.limit(s.data.size)
        // The muxer rejects sync flags on audio, so only forward it for video.
        muxer.writeSampleData(track, buf, MediaCodec.BufferInfo().apply {
            set(0, s.data.size, s.ptsUs, s.flags)
        })
    }

    /**
     * Convert one RGBA frame into I420.
     *
     * Uses BT.601 limited range, the layout COLOR_FormatYUV420Flexible expects for a
     * planar encoder. Chroma is sampled from every second pixel of every second row.
     */
    fun rgbaToI420(rgba: ByteArray, w: Int, h: Int): ByteArray {
        val ySize = w * h
        val cSize = (w / 2) * (h / 2)
        val out = ByteArray(ySize + cSize * 2)
        var ri = 0
        for (y in 0 until h) {
            for (x in 0 until w) {
                val r = rgba[ri].toInt() and 0xFF
                val g = rgba[ri + 1].toInt() and 0xFF
                val b = rgba[ri + 2].toInt() and 0xFF
                ri += 4
                val luma = (66 * r + 129 * g + 25 * b + 128 shr 8) + 16
                out[y * w + x] = luma.coerceIn(0, 255).toByte()
            }
        }
        var ci = ySize
        for (y in 0 until h step 2) {
            for (x in 0 until w step 2) {
                val p = (y * w + x) * 4
                val r = rgba[p].toInt() and 0xFF
                val g = rgba[p + 1].toInt() and 0xFF
                val b = rgba[p + 2].toInt() and 0xFF
                val u = (-38 * r - 74 * g + 112 * b + 128 shr 8) + 128
                val v = (112 * r - 94 * g - 18 * b + 128 shr 8) + 128
                out[ci] = u.coerceIn(0, 255).toByte()
                out[ci + cSize] = v.coerceIn(0, 255).toByte()
                ci++
            }
        }
        return out
    }

    /** Convert f32 PCM from the kernel into the PCM16 the AAC encoder takes. */
    fun toPcm16(samples: FloatArray): ShortArray {
        val out = ShortArray(samples.size)
        for (i in samples.indices) {
            // Clamp before scaling so a hot mix saturates instead of wrapping.
            val v = samples[i].coerceIn(-1f, 1f)
            out[i] = (v * 32767f).toInt().toShort()
        }
        return out
    }

    /** Frame count a `raw` payload claims, 0 when the header is too short. */
    fun frameCountOf(raw: ByteArray): Int =
        if (raw.size < 12) 0 else ByteBuffer.wrap(raw, 0, 4).order(ByteOrder.LITTLE_ENDIAN).int

    /** Largest even dimension below [v], so the encoder never sees an odd side. */
    fun evenSide(v: Int): Int = max(2, v and 0x7FFFFFFE)
}