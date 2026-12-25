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

package b.ai.core.pet.sound

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.SoundPool
import b.ai.R

object PetSound {
    private var pool: SoundPool? = null
    private val ids = HashMap<Int, Int>()
    private var expected = 0
    private var loaded = 0
    private var ready = false
    private var tried = false

    private fun resOf(name: String): Int =
        when (name) {
            "pet_press_duck" -> R.raw.pet_press_duck
            "pet_release_duck" -> R.raw.pet_release_duck
            "pet_press_fx1" -> R.raw.pet_press_fx1
            "pet_release_fx1" -> R.raw.pet_release_fx1
            "pet_cost" -> R.raw.pet_cost
            "pet_ask" -> R.raw.pet_ask
            "pet_approve" -> R.raw.pet_approve
            "pet_exp_orb" -> R.raw.pet_exp_orb
            "pet_task_end" -> R.raw.pet_task_end
            else -> 0
        }

    @Synchronized
    private fun ensure(c: Context): Boolean {
        if (tried) return ready
        tried = true
        return runCatching {
                val p =
                    SoundPool.Builder()
                        .setMaxStreams(4)
                        .setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_MEDIA)
                                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                                .build(),
                        )
                        .build()
                val names = PetPack.samples()
                expected = names.count { resOf(it) != 0 }

                p.setOnLoadCompleteListener { _, _, status ->
                    if (status == 0) {
                        loaded++
                        if (loaded >= expected) ready = true
                    }
                }
                for (n in names) {
                    val r = resOf(n)
                    if (r == 0) continue
                    val id = p.load(c.applicationContext, r, 1)
                    if (id > 0) ids[r] = id
                }
                pool = p
                true
            }
            .getOrDefault(false)
    }

    fun warm(c: Context) {
        runCatching { ensure(c) }
    }

    private fun play(c: Context?, sample: String, vol: Float): Boolean {
        if (c == null || vol <= 0f) return false
        if (!runCatching { ensure(c) }.getOrDefault(false)) return false
        val p = pool ?: return false
        if (!ready) return false
        val sid = ids[resOf(sample)] ?: return false
        val v = vol.coerceIn(0f, 1f)
        return runCatching { p.play(sid, v, v, 1, 0, 1f) }.getOrDefault(0) > 0
    }

    fun press(c: Context?, setKey: String?, vol: Float) {
        val set = PetPack.setOf(setKey)
        if (!play(c, set.press, vol)) synth(vol)
    }

    fun release(c: Context?, setKey: String?, vol: Float) {
        val set = PetPack.setOf(setKey)
        play(c, set.release, vol)
    }

    fun event(c: Context?, ev: PetEvent, vol: Float) {
        play(c, ev.sample, vol)
    }

    fun boing(c: Context?, vol: Float) {
        press(c, PetPack.DEFAULT_SET, vol)
    }

    private fun synth(vol: Float) {
        if (vol <= 0f) return
        val rate = 44100
        val n = (rate * 0.2f).toInt()
        val buf = ShortArray(n)
        var phase = 0.0
        for (i in 0 until n) {
            val t = i.toFloat() / rate

            val f = 1150.0 * Math.exp(-13.0 * t) + 250.0
            phase += 2.0 * Math.PI * f / rate
            val env = Math.exp(-10.5 * t) * (1.0 - Math.exp(-400.0 * t))
            val s =
                (Math.sin(phase) * 0.78 +
                    Math.sin(phase * 2.0) * 0.26 +
                    Math.sin(phase * 3.0) * 0.09) * env * vol * 0.85
            buf[i] = (s * Short.MAX_VALUE).toInt().coerceIn(-32768, 32767).toShort()
        }

        Thread {
            runCatching {
                val at =
                    AudioTrack.Builder()
                        .setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_MEDIA)
                                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                                .build(),
                        )
                        .setAudioFormat(
                            AudioFormat.Builder()
                                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                                .setSampleRate(rate)
                                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                                .build(),
                        )
                        .setBufferSizeInBytes(n * 2)
                        .setTransferMode(AudioTrack.MODE_STATIC)
                        .build()
                at.write(buf, 0, n)
                at.play()
                Thread.sleep(240)
                runCatching { at.stop() }
                at.release()
            }
        }
            .start()
    }
}
