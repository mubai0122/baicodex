/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:09
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.core.model.voice.asr

import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import com.k2fsa.sherpa.ncnn.RecognizerConfig
import com.k2fsa.sherpa.ncnn.SherpaNcnn
import com.k2fsa.sherpa.ncnn.getDecoderConfig
import com.k2fsa.sherpa.ncnn.getFeatureExtractorConfig
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

object SherpaAsr {

    private const val SAMPLE_RATE = 16000
    private const val FEATURE_DIM = 80

    private const val ASSET_DIR = "sherpa"

    @Volatile private var engine: SherpaNcnn? = null
    @Volatile private var loadedKey: String? = null

    fun runtimeOk(): Boolean = runCatching {
        Class.forName("com.k2fsa.sherpa.ncnn.SherpaNcnn")
        System.loadLibrary("sherpa-ncnn-jni")
        true
    }
        .getOrDefault(false)

    fun bundledModelOk(): Boolean = runCatching {
        val names = b.ai.App.self.assets.list(ASSET_DIR)?.toSet().orEmpty()
        REQUIRED.all { it in names }
    }
        .getOrDefault(false)

    fun ready(dir: String = b.ai.core.cfg.app.Cfg.asrSherpaDir): Boolean {
        if (!runtimeOk()) return false
        return if (dir.isBlank()) bundledModelOk() else modelOk(dir)
    }

    fun modelOk(dir: String): Boolean {
        if (dir.isBlank()) return true
        val d = File(dir)
        return d.isDirectory && REQUIRED.all { File(d, it).isFile }
    }

    val REQUIRED =
        listOf(
            "encoder_jit_trace-pnnx.ncnn.param",
            "encoder_jit_trace-pnnx.ncnn.bin",
            "decoder_jit_trace-pnnx.ncnn.param",
            "decoder_jit_trace-pnnx.ncnn.bin",
            "joiner_jit_trace-pnnx.ncnn.param",
            "joiner_jit_trace-pnnx.ncnn.bin",
            "tokens.txt",
        )

    private fun engine(dir: String): SherpaNcnn {
        synchronized(this) {
            val key = dir.ifBlank { ASSET_DIR }
            engine?.let { if (loadedKey == key) return it }
            runCatching { engine?.reset(true) }
            val feat =
                getFeatureExtractorConfig(
                    sampleRate = SAMPLE_RATE.toFloat(),
                    featureDim = FEATURE_DIM,
                )
            val model =
                com.k2fsa.sherpa.ncnn.ModelConfig(
                    encoderParam = "$key/encoder_jit_trace-pnnx.ncnn.param",
                    encoderBin = "$key/encoder_jit_trace-pnnx.ncnn.bin",
                    decoderParam = "$key/decoder_jit_trace-pnnx.ncnn.param",
                    decoderBin = "$key/decoder_jit_trace-pnnx.ncnn.bin",
                    joinerParam = "$key/joiner_jit_trace-pnnx.ncnn.param",
                    joinerBin = "$key/joiner_jit_trace-pnnx.ncnn.bin",
                    tokens = "$key/tokens.txt",
                    numThreads = 2,
                    useGPU = false,
                )
            val cfg =
                RecognizerConfig(
                    featConfig = feat,
                    modelConfig = model,
                    decoderConfig = getDecoderConfig(method = "greedy_search", numActivePaths = 4),
                    enableEndpoint = true,
                    rule1MinTrailingSilence = 2.4f,
                    rule2MinTrailingSilence = 1.2f,
                    rule3MinUtteranceLength = 30.0f,
                )
            val e =
                if (dir.isBlank()) {
                    SherpaNcnn(assetManager = b.ai.App.self.assets, config = cfg)
                } else {
                    SherpaNcnn(config = cfg)
                }
            engine = e
            loadedKey = key
            return e
        }
    }

    fun recognize(file: File, dir: String = ""): String {
        val pcm = decodePcm(file)
        if (pcm.isEmpty()) throw IllegalStateException("这段录音里没有可识别的声音")
        val e = engine(dir)
        e.reset(false)

        val step = SAMPLE_RATE / 10
        var i = 0
        while (i < pcm.size) {
            val end = minOf(i + step, pcm.size)
            e.acceptSamples(pcm.copyOfRange(i, end))
            while (e.isReady()) e.decode()
            i = end
        }
        e.inputFinished()
        while (e.isReady()) e.decode()
        return e.text.trim()
    }

    fun decodePcm(file: File): FloatArray {
        val extractor = MediaExtractor()
        extractor.setDataSource(file.absolutePath)
        var track = -1
        var format: MediaFormat? = null
        for (i in 0 until extractor.trackCount) {
            val f = extractor.getTrackFormat(i)
            val mime = f.getString(MediaFormat.KEY_MIME).orEmpty()
            if (mime.startsWith("audio/")) {
                track = i
                format = f
                break
            }
        }
        if (track < 0 || format == null) {
            extractor.release()
            throw IllegalStateException("录音文件里没有音频轨道")
        }
        extractor.selectTrack(track)
        val srcRate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
        val channels = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)
        val mime = format.getString(MediaFormat.KEY_MIME)!!

        val codec = MediaCodec.createDecoderByType(mime)
        codec.configure(format, null, null, 0)
        codec.start()

        val out = ArrayList<Short>(srcRate * 30)
        val info = MediaCodec.BufferInfo()
        var inputDone = false
        var outputDone = false
        while (!outputDone) {
            if (!inputDone) {
                val inIdx = codec.dequeueInputBuffer(10_000)
                if (inIdx >= 0) {
                    val buf = codec.getInputBuffer(inIdx)!!
                    val n = extractor.readSampleData(buf, 0)
                    if (n < 0) {
                        codec.queueInputBuffer(inIdx, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                        inputDone = true
                    } else {
                        codec.queueInputBuffer(inIdx, 0, n, extractor.sampleTime, 0)
                        extractor.advance()
                    }
                }
            }
            val outIdx = codec.dequeueOutputBuffer(info, 10_000)
            if (outIdx >= 0) {
                val buf: ByteBuffer = codec.getOutputBuffer(outIdx)!!
                buf.order(ByteOrder.LITTLE_ENDIAN)
                val shorts = ShortArray(info.size / 2)
                buf.asShortBuffer().get(shorts)

                var k = 0
                while (k < shorts.size) {
                    out.add(shorts[k])
                    k += channels
                }
                codec.releaseOutputBuffer(outIdx, false)
                if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) outputDone = true
            } else if (outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {}
        }
        codec.stop()
        codec.release()
        extractor.release()

        var samples = FloatArray(out.size) { out[it] / 32768f }
        if (srcRate != SAMPLE_RATE && samples.isNotEmpty()) {
            samples = resample(samples, srcRate, SAMPLE_RATE)
        }
        return samples
    }

    private fun resample(src: FloatArray, from: Int, to: Int): FloatArray {
        val n = (src.size.toLong() * to / from).toInt().coerceAtLeast(1)
        val out = FloatArray(n)
        val step = from.toDouble() / to
        for (i in 0 until n) {
            val pos = i * step
            val i0 = pos.toInt().coerceIn(0, src.size - 1)
            val i1 = (i0 + 1).coerceAtMost(src.size - 1)
            val frac = (pos - i0).toFloat()
            out[i] = src[i0] * (1 - frac) + src[i1] * frac
        }
        return out
    }
}
