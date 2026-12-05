/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-05
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.screen.chat.main

import java.io.File

/**
 * 临时诊断日志：logcat 被 Provider 的对话日志刷爆，改为直接写文件。
 * 只需要排查键盘 / 视口问题时打开，问题定位后连同调用点一起删掉。
 */
class DiagLog(private val file: File) {

    /** 追加一行（自带毫秒时间戳）；任何异常都吞掉，诊断代码不许影响主流程 */
    fun line(msg: String) {
        runCatching {
            file.appendText("${System.currentTimeMillis()} $msg\n")
        }//写文件
    }//line
}//诊断日志
