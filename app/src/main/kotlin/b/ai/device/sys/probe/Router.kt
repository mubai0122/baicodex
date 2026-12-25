/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:13
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.device.sys.probe

import android.content.Context
import b.ai.R
import b.ai.core.cfg.app.Cfg
import b.ai.core.cfg.io.Paths
import b.ai.core.model.chat.Route
import b.ai.core.model.chat.WorkMode
import b.ai.core.perm.Perms
import java.io.File

/**
 * 权限选路 + 零宽路径探测
 *
 * 说明：零宽（CVE-2024-43093 一类）在不同 ROM 上行为不一致，这里不做版本猜测， 而是启动时/开关打开时按候选变换逐个实测 list() 是否成功，命中哪个就用哪个。 全部未命中
 * = 该设备不支持零宽。
 */
object Router {
    private const val DATA_ROOT = "/storage/emulated/0/Android/data"
    private const val OBB_ROOT = "/storage/emulated/0/Android/obb"

    /** 一种零宽候选：名称资源 + 路径变换 */
    private data class Variant(val nameRes: Int, val map: (String) -> String)

    private val variants: List<Variant> =
        listOf(
            Variant(R.string.rz_orig) { p -> p },
            Variant(R.string.rz_dot) { p -> "$p/." },
            Variant(R.string.rz_slash) { p -> p.replace("/Android/", "//Android/") },
            Variant(R.string.rz_in) { p -> p.replace("/Android/", "/Android\u200b/") },
            Variant(R.string.rz_tail) { p -> "$p\u200b" },
            Variant(R.string.rz_post) { p ->
                p.replace("/data", "/data\u200b").replace("/obb", "/obb\u200b")
            },
        )

    @Volatile private var picked: Variant? = null
    @Volatile private var probed = false
    @Volatile private var probing = false

    /** 探测代次：每次重测 +1，用来丢弃过期的探测结果 */
    private val gen = java.util.concurrent.atomic.AtomicInteger(0)

    /** 原路径能不能真的列出 Android/data：canRead 与 isExternalStorageManager 都会骗人，只信 list() */
    @Volatile private var nativeOk = false

    /** 已探测到的结论；null = 还没探测过（不要让 UI 在组合期触发探测） */
    val known: Boolean?
        get() = if (probed) picked != null else null

    /** 是否可用零宽路径访问 Android/data 与 Android/obb（只读缓存，不触发探测） */
    val zeroWidthUsable: Boolean
        get() = picked != null

    /** 零宽命中的那条路径叫什么 */
    fun probeName(c: Context): String =
        picked?.let { c.getString(it.nameRes) } ?: c.getString(R.string.rz_unavail)

    /** 后台探测一次，避免在主线程做 File.list() 卡 UI；新一轮会作废旧一轮的结果 */
    fun probeAsync() {
        // 代次：点一次重测就 +1，旧线程即便卡死也写不回结论，也不会把新结论覆盖掉
        val my = gen.incrementAndGet()
        probing = true
        Thread {
            try {
                probe(my)
            } catch (t: Throwable) {
                // 探测本身只为「能不能列出来」，任何异常都按不可用处理，但绝不能把 probing 卡在 true
                android.util.Log.w("BaiZW", "probe failed: ${t.message}")
            } finally {
                if (gen.get() == my) probing = false
            }
        }
            .apply { isDaemon = true }
            .start()
    } // 后台探测入口

    /** 阻塞探测：只允许在工作线程调用（引导页直接调它等结论） */
    fun probe(): Boolean = probe(gen.incrementAndGet())

    private fun probe(my: Int): Boolean {
        val native = canList(DATA_ROOT)
        // 原路径能列出来就不用零宽。判据只认 list()：canRead 与 isExternalStorageManager 在 FUSE 上都会骗人
        val hit = if (native) null else variants.firstOrNull { canList(it.map(DATA_ROOT)) }
        // 被后一轮顶掉的探测直接丢弃结果：界面上看到的必须是最后一次点出来的
        if (gen.get() != my) return hit != null
        probed = true
        nativeOk = native
        picked = hit
        return hit != null
    } // 逐个候选实测

    /** 是否正在探测：UI 用它显示「检测中…」，避免点了按钮毫无反馈 */
    val isProbing: Boolean
        get() = probing

    /** 真的列一次目录：能拿到非空列表才算这条路通（空数组在无权限时也会出现，不能当可用） */
    private fun canList(p: String): Boolean = runCatching {
        File(p).list()?.isNotEmpty() == true
    }
        .getOrDefault(false)

    fun reset() {
        probed = false
        picked = null
        nativeOk = false
        // 顺手把「检测中」清掉：旧线程哪怕卡死也不会再改这个标志，界面不能被它永久锁在检测中
        probing = false
    }

    fun map(path: String): String = picked?.map?.invoke(path) ?: path

    private val restricted =
        listOf(
            DATA_ROOT,
            OBB_ROOT,
            "/data/",
            "/system/",
            "/vendor/",
            "/product/",
            "/root/",
            "/proc/",
        )

    fun route(path: String): Route {
        val p = path.trim()
        return when (Cfg.workMode) {
            WorkMode.ROOT -> Route.ROOT
            WorkMode.SHIZUKU -> Route.SHIZUKU
            WorkMode.NORMAL -> {
                val hit = restricted.any { p.startsWith(it) }
                val zwZone = p.startsWith(DATA_ROOT) || p.startsWith(OBB_ROOT)
                when {
                    !hit -> Route.SANDBOX
                    // Android/data 与 obb：原路径实测能列就直接读，其次才轮到零宽
                    zwZone && nativeOk -> Route.ALL_FILES
                    zwZone && Cfg.zeroWidth && zeroWidthUsable -> Route.ZERO_WIDTH
                    else -> Route.SANDBOX
                }
            }
        }
    } // 按目标路径与设备状态选路

    /** 「所有文件访问」是否真的生效：系统标志会骗人（uid op 允许但 FUSE 仍拒），必须叠加探测结果 */
    fun allFiles(): Boolean = Perms.allFiles() && nativeOk

    /** 原路径能不能真的列 Android/data（探测结果，不触发探测） */
    val canReadData: Boolean
        get() = nativeOk

    /** 受限目录当前实际走哪条通道 */
    enum class Zone {
        CHECKING,
        ALL_FILES,
        NATIVE,
        ZERO_WIDTH,
        UNSUPPORTED,
        LOCKED,
    }

    /** 不带文案的状态：给 UI 上色用 */
    fun zone(): Zone {
        if (known == null) return Zone.CHECKING
        if (nativeOk) return if (Perms.allFiles()) Zone.ALL_FILES else Zone.NATIVE
        if (zeroWidthUsable) return Zone.ZERO_WIDTH
        return if (Cfg.zeroWidth) Zone.UNSUPPORTED else Zone.LOCKED
    } // 通道状态

    /** 通道能用（读写受限目录没问题） */
    fun zoneOk(): Boolean =
        zone() == Zone.ALL_FILES || zone() == Zone.NATIVE || zone() == Zone.ZERO_WIDTH

    /** Android/data 与 Android/obb 现在实际靠什么访问，给 UI 与系统提示用 */
    fun dataZone(c: Context): String =
        when (zone()) {
            Zone.CHECKING -> c.getString(R.string.dz_checking)
            Zone.ALL_FILES -> c.getString(R.string.dz_all)
            Zone.NATIVE -> c.getString(R.string.dz_native)
            Zone.ZERO_WIDTH -> c.getString(R.string.dz_zero, probeName(c))
            Zone.UNSUPPORTED -> c.getString(R.string.dz_unsupported)
            Zone.LOCKED -> c.getString(R.string.dz_locked)
        } // 受限目录的实际通道

    /** 手动重探：刚在系统里授予权限、或擦过数据之后用 */
    fun reprobe() {
        reset()
        probeAsync()
    } // 重新探测

    /** 修正用户/模型给的不规范路径：相对路径挂到数据根 baicode 下 */
    fun normalize(raw: String): String {
        var p = raw.trim().trim('"').trim('\'')
        val base = Paths.base().absolutePath
        if (p.startsWith("~/")) p = p.replaceFirst("~/", "$base/")
        if (p == "~") p = base
        if (!p.startsWith("/")) p = "$base/$p"
        while (p.contains("//")) p = p.replace("//", "/")
        return p
    } // 归一化路径
}
