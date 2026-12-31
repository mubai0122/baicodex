/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-15
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.agent.tool.schema.device

import b.ai.device.shell.local.Linux
import org.json.JSONArray
import org.json.JSONObject
import b.ai.agent.tool.Tools
import b.ai.agent.tool.schema.fn
import b.ai.agent.tool.schema.num
import b.ai.agent.tool.schema.params
import b.ai.agent.tool.schema.str
import b.ai.agent.tool.schema.toolIn

internal fun shellSchema(arr: JSONArray) {
    arr.put(
        fn(
            Tools.SHELL,
            "执行 shell 命令，返回 stdout 与 stderr 合并后的输出。解压、安装、逆向等都用它拼命令完成。",
            toolIn(
                JSONObject()
                    .put("command", str("要执行的完整 shell 命令"))
                    .put(
                        "session",
                        str(
                            "会话名。不填 = 一次性执行，跑完进程就退。填了就在常驻会话里跑：" +
                                "同名会话共用 cwd 与环境变量（cd、export 跨调用保持），不同名各自独立，最多 6 个",
                        ),
                    )
                    .put("path", str("本次命令的工作目录，如 /sdcard/Download。填了会先 cd 过去；不填用当前工作区"))
                    .put(
                        "keys",
                        str(
                            "功能键，配合 session 用，传了就不执行 command：" +
                                "ctrl-c 打断会话里正在跑的命令、ctrl-d 写 EOF、enter 回车",
                        ),
                    )
                    .put("timeout", num("超时秒数，默认 120，范围 5-1800；跑构建、apt install 这类慢命令要给足"))
                    .put("env", str("额外环境变量，每行一个 K=V，拼成 export 前缀只对本次命令生效"))
                    .put("stdin", str("喂给命令的标准输入（回答 read / 交互脚本用），会先落临时文件再重定向进去")),
                "command",
            ),
        ),
    )

    arr.put(
        fn(
            Tools.TERM_VIEW,
            "查看某个终端会话最近的回显画面（最后若干行）。命令长时间没输出、怀疑卡住时先调用它看清当前状态，" + "再决定发什么键或用 keys=ctrl-c 结束，避免盲目打断。",
            toolIn(
                JSONObject()
                    .put("session", str("会话名，和 exec_shell 用的是同一套；不填=main"))
                    .put("tail", num("返回最后多少行，默认 80，最多 800")),
            ),
        ),
    )

    arr.put(
        fn(
            Tools.TERM_SEND,
            "向终端会话的 stdin 写文本：回答 y/n 确认、给分页器（less/more）发 q、在 REPL 里敲内容等。" +
                "配合 term_view 用：先 view 看画面，再 send 对应输入。",
            toolIn(
                JSONObject()
                    .put("session", str("会话名，和 exec_shell 用的是同一套；不填=main"))
                    .put("text", str("要写入的文本，例如 q、y、help"))
                    .put(
                        "enter",
                        JSONObject()
                            .put("type", "boolean")
                            .put("description", "写完是否补一个回车，默认 false"),
                    ),
                "text",
            ),
        ),
    )

    if (Linux.installed()) {
        arr.put(
            fn(
                Tools.LINUX,
                "在应用自带的 Ubuntu 24.04（proot）里执行命令，返回输出。" +
                    "apt 装依赖、编译、跑脚本都用它；宿主 Android 的命令仍用 exec_shell。",
                params("command" to str("要执行的 Ubuntu shell 命令")),
            ),
        )
    }

    arr.put(
        fn(
            Tools.SSH_CONNECT,
            "连服务器（只需配一次）：保存 host / user / pass / port 并当场自检。内置 Ubuntu 缺 openssh-client 会自动补装，" +
                "不需要重装环境。换服务器或改密码时再调一次。",
            toolIn(
                JSONObject()
                    .put("host", str("服务器地址或域名，例如 1.2.3.4"))
                    .put("port", JSONObject().put("type", "integer").put("description", "端口，默认 22"))
                    .put("user", str("登录用户名"))
                    .put("pass", str("登录密码")),
                "host",
                "user",
                "pass",
            ),
        ),
    )

    arr.put(
        fn(
            Tools.SSH_LS,
            "列出服务器上的目录：默认长格式（含隐藏文件、权限、大小）。想看多层结构就把 depth 设 2~4。" + "远端路径由工具自己加引号，不用你手动转义。",
            toolIn(
                JSONObject()
                    .put("path", str("远端目录，例如 /www/wwwroot"))
                    .put(
                        "depth",
                        JSONObject().put("type", "integer").put("description", "递归层数，默认 1 只列本层"),
                    ),
                "path",
            ),
        ),
    )

    arr.put(
        fn(
            Tools.SSH_READ,
            "读服务器上的文本文件（单次上限 4MB）。大文件或二进制改用 ssh_get 下载。",
            toolIn(
                JSONObject()
                    .put("path", str("远端文件路径"))
                    .put(
                        "max_lines",
                        JSONObject().put("type", "integer").put("description", "只返回前 N 行，0（默认）＝全文"),
                    ),
                "path",
            ),
        ),
    )

    arr.put(
        fn(
            Tools.SSH_WRITE,
            "把整段文本写到服务器上的文件（父目录自动创建，已存在则覆盖）。",
            toolIn(
                JSONObject().put("path", str("远端文件路径")).put("content", str("要写入的完整文本，可以传空字符串建空文件")),
                "path",
                "content",
            ),
        ),
    )

    arr.put(
        fn(
            Tools.SSH_SUDO,
            "以 root（sudo）身份在服务器上执行一条命令：改 nginx / systemctl / apt / 写 /etc 这类系统位置都用它，" +
                "不要用 ssh_exec 自己拼 sudo。密码由工具喂给 sudo -S，不用也不许写进命令里（写了会泄露到远端 ps）。",
            toolIn(
                JSONObject()
                    .put("command", str("要执行的命令，例如 systemctl restart nginx 或 nginx -t"))
                    .put(
                        "timeout",
                        JSONObject().put("type", "integer").put("description", "超时秒数，默认 180"),
                    ),
                "command",
            ),
        ),
    )

    arr.put(
        fn(
            Tools.SSH_EXEC,
            "以登录用户在服务器上执行一条命令，只用于没有专用工具的场景（看进程、看磁盘、跑脚本）。" +
                "列目录用 ssh_ls、读文件用 ssh_read、写文件用 ssh_write、要 root 用 ssh_sudo、下载上传用 ssh_get / ssh_put。" +
                "命令原样交给远端 sh，路径自己加引号。",
            toolIn(
                JSONObject()
                    .put("command", str("远端命令，例如 df -h 或 ps aux | head -20"))
                    .put(
                        "timeout",
                        JSONObject().put("type", "integer").put("description", "超时秒数，默认 180"),
                    ),
                "command",
            ),
        ),
    )

    arr.put(
        fn(
            Tools.SSH_GET,
            "从服务器下载文件到本机（本机就是这台手机，local 要给手机上的绝对路径）。",
            toolIn(
                JSONObject()
                    .put("path", str("服务器上的文件路径"))
                    .put("local", str("本机绝对路径，例如 /sdcard/baicode/dl/x.tar.gz")),
                "path",
                "local",
            ),
        ),
    )

    arr.put(
        fn(
            Tools.SSH_PUT,
            "把本机文件上传到服务器（远端父目录自动创建）。",
            toolIn(
                JSONObject().put("local", str("本机绝对路径")).put("path", str("服务器上的目标路径")),
                "local",
                "path",
            ),
        ),
    )
}
