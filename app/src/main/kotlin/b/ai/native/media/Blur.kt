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

package b.ai.native.media

object Blur {

    private val loaded: Boolean by lazy { runCatching { System.loadLibrary("baicodex") }.isSuccess }

    private external fun nativeBox(pix: IntArray, w: Int, h: Int, r: Int): Boolean

    fun box2(pix: IntArray, w: Int, h: Int, r: Int) {
        if (w < 2 || h < 2 || r <= 0) return
        if (loaded && runCatching { nativeBox(pix, w, h, r) }.getOrDefault(false)) return
        box(pix, w, h, r)
        box(pix, w, h, r)
    }

    private fun box(pix: IntArray, w: Int, h: Int, r: Int) {
        val div = r * 2 + 1
        val tmp = IntArray(pix.size)

        for (y in 0 until h) {
            val row = y * w
            var sa = 0
            var sr = 0
            var sg = 0
            var sb = 0
            for (i in -r..r) {
                val c = pix[row + i.coerceIn(0, w - 1)]
                sa += c ushr 24 and 0xFF
                sr += c shr 16 and 0xFF
                sg += c shr 8 and 0xFF
                sb += c and 0xFF
            }
            for (x in 0 until w) {
                tmp[row + x] =
                    (sa / div shl 24) or (sr / div shl 16) or (sg / div shl 8) or (sb / div)
                val add = pix[row + (x + r + 1).coerceAtMost(w - 1)]
                val sub = pix[row + (x - r).coerceAtLeast(0)]
                sa += (add ushr 24 and 0xFF) - (sub ushr 24 and 0xFF)
                sr += (add shr 16 and 0xFF) - (sub shr 16 and 0xFF)
                sg += (add shr 8 and 0xFF) - (sub shr 8 and 0xFF)
                sb += (add and 0xFF) - (sub and 0xFF)
            }
        }

        for (x in 0 until w) {
            var sa = 0
            var sr = 0
            var sg = 0
            var sb = 0
            for (i in -r..r) {
                val c = tmp[i.coerceIn(0, h - 1) * w + x]
                sa += c ushr 24 and 0xFF
                sr += c shr 16 and 0xFF
                sg += c shr 8 and 0xFF
                sb += c and 0xFF
            }
            for (y in 0 until h) {
                pix[y * w + x] =
                    (sa / div shl 24) or (sr / div shl 16) or (sg / div shl 8) or (sb / div)
                val add = tmp[(y + r + 1).coerceAtMost(h - 1) * w + x]
                val sub = tmp[(y - r).coerceAtLeast(0) * w + x]
                sa += (add ushr 24 and 0xFF) - (sub ushr 24 and 0xFF)
                sr += (add shr 16 and 0xFF) - (sub shr 16 and 0xFF)
                sg += (add shr 8 and 0xFF) - (sub shr 8 and 0xFF)
                sb += (add and 0xFF) - (sub and 0xFF)
            }
        }
    }
}
