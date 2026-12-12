/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-08 23:40:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.nav

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshots.SnapshotStateList
import top.yukonga.miuix.kmp.nav.core.NavKey

// 栈里只放 Rt，NavKey 只是 miuix 要求的标记接口
@Stable
class Navi internal constructor(val stack: SnapshotStateList<NavKey>) {

    // 栈顶就是当前页
    val current: Rt
        get() = stack.lastOrNull() as? Rt ?: Rt.Chat

    // 按 id 跳转：已在栈里就回退过去，同层替换，更深则入栈
    fun to(id: String) {
        val target = Rt.of(id)
        val cur = current
        if (cur == target) return
        // 引导页是一次性的：进主界面后把它从栈里换掉，返回键不该退回引导
        if (cur is Rt.Setup) {
            stack[stack.lastIndex] = target
            return
        }
        if (target in stack) {
            while (stack.size > 1 && stack.last() != target) stack.removeAt(stack.lastIndex)
            return
        }
        if (navDepth(id) <= navDepth(cur.id)) {
            stack[stack.lastIndex] = target
        } else {
            stack.add(target)
        }
    }

    // 退一层，栈底不动
    fun back() {
        if (stack.size > 1) stack.removeAt(stack.lastIndex)
    }
}

/*
 * 用普通快照列表而不是 rememberNavBackStack：后者自带 Saver，会走 kotlinx.serialization
 * 的多态序列化，页面 key 必须 @Serializable 才能存盘。这里不需要跨进程恢复，
 * 所以直接用 mutableStateListOf，免掉序列化插件和 Saver 的坑。
 */
@Composable
fun rememberNavi(start: Rt): Navi {
    val stack = remember { mutableStateListOf<NavKey>(start) }
    return remember(stack) { Navi(stack) }
}
