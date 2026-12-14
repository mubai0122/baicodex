/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-12
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * SeSearch.kt — 设置搜索的匹配层
 * 解决两件事：
 * 1) 搜不到：以前只查手写的 SettingIndex（四十来条），设置项却有两百多个。
 * 现在检索范围 = 手写索引 + SeTextByPage（自动抽取的「每页真实渲染文案」，1190 条），命中文案就直接落到它所在的子页。
 * 2) 不支持拼音：输入 zhuti / zt 也能命中「主题」。
 * 拼音走系统 android.icu 的 Han-Latin 转写（minSdk 24 起可用），去声调后压成纯小写字母，
 * 既比内置字典小得多，也不用维护多音字表。
 */

package b.ai.ui.screen.settings.core

import android.content.Context
import android.icu.text.Transliterator
import java.text.Normalizer

/** 一条搜索命中：label 是主文案，hint 是第二行说明，pageId 决定点进去落在哪个子页 */
internal data class SeHit(
    val label: String,
    val hint: String,
    val pageId: String?,
    val cat: Int,
    /** 匹配强度，越小越靠前：0 完全相等 / 1 前缀 / 2 包含 / 3 说明命中 / 4 拼音命中 */
    val score: Int = 9
)

internal object SeSearch {
    /** 汉字 → 拼音；拿不到 ICU 就退化成「只做中文子串匹配」，不影响其它功能 */
    private val han: Transliterator? = runCatching { Transliterator.getInstance("Han-Latin") }.getOrNull()
    private val marks = Regex("\\p{M}+")
    private val splitRe = Regex("[^a-z0-9]+")

    /** 拼音两种形态：full=连写全拼（zhuti），head=首字母（zt） */
    internal data class Py(val full: String, val head: String)

    /** 转写结果缓存：一次搜索要过上千条文案，同一条文案每次重新转写会明显拖慢输入 */
    private val memo = java.util.concurrent.ConcurrentHashMap<String, Py>()

    /**
     * 取一段文本的拼音形态。
     * Han-Latin 的输出带声调（如「主题」→ "zhǔ tí"），先做 NFD 分解再删组合符，最后压成小写字母数字。
     */
    internal fun py(text: String): Py {
        memo[text]?.let { return it }
        val v = pyOf(text)
        //缓存上限防呆：设置页文案总量有限，这里只是兜住异常输入
        if (memo.size < 4096) memo[text] = v
        return v
    } //取拼音

    /** 真正的转写：单独拆出来，避免缓存逻辑和 ICU 调用混在一起 */
    private fun pyOf(text: String): Py {
        val t = han ?: return Py("", "")
        val raw = runCatching { t.transliterate(text) }.getOrNull().orEmpty()
        if (raw.isBlank()) return Py("", "")
        val plain = Normalizer.normalize(raw, Normalizer.Form.NFD).replace(marks, "")
        val words = plain.lowercase().split(splitRe).filter { it.isNotBlank() }
        return Py(words.joinToString(""), words.map { it.first() }.joinToString(""))
    } //转写

    /**
     * 单条文本是否命中。
     * key = 用户输入（原样，大小写不敏感）；kpy = 输入本身是纯 ASCII 时的拼音形态，null 表示不做拼音匹配。
     */
    internal fun hit(text: String, key: String, kpy: Py?): Int {
        if (text.isBlank()) return -1
        if (text.equals(key, true)) return 0
        if (text.startsWith(key, true)) return 1
        if (text.contains(key, true)) return 2
        if (kpy == null || kpy.full.isBlank()) return -1
        val t = py(text)
        if (t.full.isBlank()) return -1
        //全拼按「包含」算，首字母必须从头对（否则一个 z 能命中半页）
        if (t.full.startsWith(kpy.full) || t.full.contains(kpy.full)) return 4
        if (kpy.head.length >= 2 && t.head.startsWith(kpy.head)) return 4
        return -1
    } //单条命中

    /** 说明句子里常见的中文标点，出现即判定为描述文案 */
    private const val SENTENCE_MARKS = "。，、；：！？"

    /** Android format placeholders: %1$s / %d / %s / %% */
    private val FORMAT_ARG = Regex("""%\d*\$?[sdfxXo]|%%""")

    /**
     * Settings titles are short; text with sentence punctuation or longer than one line
     * counts as a description and never enters item level search. Strings still carrying
     * unformatted placeholders (e.g. "%1$s") are excluded as well: they render as raw
     * format tokens in the result list and look broken to users.
     */
    private fun isLabel(t: String): Boolean =
        t.length <= 36 && t.none { it in SENTENCE_MARKS } && !FORMAT_ARG.containsMatchIn(t)

    /** 一次搜索：返回按相关度排序、按 (文案, 页面) 去重后的结果 */
    internal fun search(ctx: Context, q: String, limit: Int = 60): List<SeHit> {
        val key = q.trim()
        if (key.isEmpty()) return emptyList()
        //输入里不含汉字才启用拼音匹配，避免中文输入被转写后再比一遍产生误命中
        val kpy = if (key.all { it.code < 128 }) py(key) else null
        val out = ArrayList<SeHit>()

        fun add(h: SeHit) {
            if (out.any { it.label == h.label && it.pageId == h.pageId }) return
            out.add(h)
        } //去重

        //1) 手写索引：带人工关键词，命中优先级最高
        for (e in SettingIndex) {
            val label = ctx.getString(e.labelRes)
            val hint = if (e.hintRes != 0) ctx.getString(e.hintRes) else e.hintRaw
            val s = minOf(
                hit(label, key, kpy).let { if (it < 0) 9 else it },
                hit(hint, key, kpy).let { if (it < 0) 9 else it + 2 }
            )
            if (s < 9) add(SeHit(label, hint, e.pageId, tabIndex(e.tabRes), s)) //索引命中
        }

        //2) 自动索引：页面名 + 该页真实渲染的每一条文案
        for ((pid, res) in SeTextByPage) {
            val page = sePage(pid) ?: continue
            val pageName = ctx.getString(page.titleRes)
            val sub = if (page.subRes != 0) ctx.getString(page.subRes) else ""
            hit(pageName, key, kpy).let { if (it >= 0) add(SeHit(pageName, sub, pid, page.cat, it)) } //页名命中
            for (r in res) {
                val txt = runCatching { ctx.getString(r) }.getOrNull().orEmpty()
                //说明句子不进候选：整段描述被当结果列出来时，一屏全是句子，根本找不到设置项
                if (txt.isBlank() || !isLabel(txt)) continue
                val s = hit(txt, key, kpy)
                //页面内文案命中：主文案就是这条文案，第二行标出它在哪一页，点了直达
                if (s >= 0) add(SeHit(txt, pageName, pid, page.cat, s + 1)) //文案命中
            }
        }
        return out.sortedWith(compareBy({ it.score }, { it.label.length })).take(limit)
    } //搜索
}//设置搜索