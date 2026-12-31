/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:26
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.core.dsh.sdk

import b.ai.core.data.log.Logs
import b.ai.device.shell.local.Linux
import java.net.InetSocketAddress
import java.net.Socket
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object DshCore {
    private const val PORT = 3080
    private const val LOG = "/tmp/dsh-web.log"
    private const val DSH_BIN = "dsh"

    private const val TAG = "dsh"

    private const val NODE_DIR = "/opt/node24"

    private const val NPM_CLI = "$NODE_DIR/lib/node_modules/npm/bin/npm-cli.js"
    private const val NODE_BASE = "https://registry.npmmirror.com/-/binary/node/latest-v24.x"
    private const val NPM_REG = "https://registry.npmmirror.com"

    private const val MIN_MAJOR = 24
    private const val MIN_MINOR = 9

    private const val PREFIX =
        "export PATH=$NODE_DIR/bin:/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin;"

    @Volatile private var started = false
    @Volatile private var lastError = ""
    @Volatile private var startTimeMs = 0L

    fun lastErrorOr(fallback: String): String = lastError.ifBlank { fallback }

    @Volatile private var cachedUrl = ""

    private val ANSI = Regex("\u001b\\[[0-9;]*[A-Za-z]")

    suspend fun webUrl(): String =
        withContext(Dispatchers.IO) {
            if (cachedUrl.isNotBlank()) return@withContext cachedUrl
            val raw =
                sh("grep -oE 'http://[^ ]*:[0-9][0-9]*[^ ]*' $LOG 2>/dev/null | tail -1", 15_000L)
            val clean = ANSI.replace(raw, "").trim().lines().lastOrNull().orEmpty()
            cachedUrl = if (clean.startsWith("http")) clean else "http://127.0.0.1:$PORT"
            cachedUrl
        }

    private fun portOpen(port: Int = PORT, timeoutMs: Int = 400): Boolean =
        try {
            Socket().use { it.connect(InetSocketAddress("127.0.0.1", port), timeoutMs) }
            true
        } catch (e: Exception) {
            false
        }

    private suspend fun sh(cmd: String, timeoutMs: Long): String {
        val r = Linux.run("$PREFIX $cmd", timeoutMs)

        Logs.d(
            TAG,
            "sh[${timeoutMs}ms] ${cmd.trim().lineSequence().first().take(160)} -> code=${r.code} " +
                r.out.trim().lines().takeLast(5).joinToString(" | ").take(500),
        )
        return r.out
    }

    private fun verOk(out: String): Boolean {
        val m = Regex("v(\\d+)\\.(\\d+)").find(out) ?: return false
        val maj = m.groupValues[1].toIntOrNull() ?: return false
        val min = m.groupValues[2].toIntOrNull() ?: 0
        return maj > MIN_MAJOR || (maj == MIN_MAJOR && min >= MIN_MINOR)
    }

    private suspend fun ensureNode(log: (String) -> Unit): String? {

        val probe =
            sh(
                    "node -v 2>/dev/null || echo not_found; [ -f $NPM_CLI ] && echo npm-ok || echo npm-broken",
                    30_000L,
                )
                .trim()
        if (verOk(probe) && probe.contains("npm-ok")) {
            log("Node 就绪：${probe.lineSequence().firstOrNull().orEmpty()}")
            return null
        }
        log(
            "当前 Node：${probe.lineSequence().firstOrNull().orEmpty()}（需 >= $MIN_MAJOR.$MIN_MINOR 且 npm 完整），开始自举 Node 24…",
        )

        val out =
            sh(
                """
            set -u
            command -v curl >/dev/null 2>&1 || {
              apt-get update -qq >/dev/null 2>&1
              apt-get install -y -qq curl ca-certificates >/dev/null 2>&1
            }
            command -v xz >/dev/null 2>&1 || apt-get install -y -qq xz-utils >/dev/null 2>&1
            command -v curl >/dev/null 2>&1 || { echo "ERR:nocurl"; exit 11; }
            mkdir -p /tmp/ndl || { echo "ERR:mkdir"; exit 12; }
            #重解前先清空：半截解包留下的残骸正是「node 能跑、npm 却缺文件」的根源
            rm -rf $NODE_DIR && mkdir -p $NODE_DIR || { echo "ERR:mkdir"; exit 12; }
            F=$(curl -fsSL --max-time 60 $NODE_BASE/SHASUMS256.txt | grep -o 'node-v[0-9.]*-linux-arm64.tar.xz' | head -1)
            [ -n "${'$'}F" ] || { echo "ERR:nolist"; exit 13; }
            echo "GET ${'$'}F"
            curl -fsSL --max-time 900 -o /tmp/ndl/${'$'}F $NODE_BASE/${'$'}F || { echo "ERR:download"; exit 14; }
            tar -xJf /tmp/ndl/${'$'}F -C $NODE_DIR --strip-components=1 || { echo "ERR:untar"; exit 15; }
            ln -sf $NODE_DIR/bin/node /usr/local/bin/node
            ln -sf $NODE_DIR/bin/npm  /usr/local/bin/npm
            ln -sf $NODE_DIR/bin/npx  /usr/local/bin/npx
            echo "OK $($NODE_DIR/bin/node -v)"
            """
                    .trimIndent(),
                1_200_000L,
            )
        log(out.trim().lines().takeLast(6).joinToString("\n"))
        if (!out.contains("OK v")) return "Node 自举失败：${out.trim().takeLast(200)}"
        return null
    }

    private suspend fun ensureDocumentsDir(): Boolean {
        val out =
            sh(
                """
                set -u
                if [ ! -x /usr/local/bin/xdg-user-dir ]; then
                  printf '%s\n' '#!/bin/sh' \
                    '# dsh 默认工作区解析用的极简替身：只回答 XDG 用户目录' \
                    'case "${'$'}1" in' \
                    '  DOCUMENTS) echo "${'$'}{XDG_DOCUMENTS_DIR:-${'$'}HOME/Documents}" ;;' \
                    '  *) echo "${'$'}HOME" ;;' \
                    'esac' > /usr/local/bin/xdg-user-dir
                  chmod 755 /usr/local/bin/xdg-user-dir
                fi
                mkdir -p "${'$'}HOME/Documents/deepseek-harness" && echo OK_DOCS
                """
                    .trimIndent(),
                60_000L,
            )
        return out.contains("OK_DOCS")
    }

    suspend fun start(onLog: (String) -> Unit = {}): Boolean =
        withContext(Dispatchers.IO) {
            fun log(s: String) {
                Logs.i(TAG, s)
                onLog(s)
            }
            Logs.i(TAG, "start() 进入，workMode=${b.ai.core.cfg.app.Cfg.workMode.id}，port=$PORT")
            if (started) return@withContext true
            startTimeMs = System.currentTimeMillis()

            if (!Linux.installed()) {
                lastError = "Ubuntu 环境未安装：设置 → 扩展 → Linux 环境 里先装"
                return@withContext false
            }
            log("Ubuntu 就绪")

            if (ensureDocumentsDir()) log("工作区目录就绪：~/Documents/deepseek-harness")
            else log("警告：文档目录准备失败，可能影响首次工作区创建")

            if (portOpen()) {
                started = true
                lastError = ""
                cachedUrl = ""
                log("$PORT 端口已在监听，直接复用")
                log("入口：${webUrl()}")
                return@withContext true
            }

            ensureNode { log(it) }
                ?.let {
                    lastError = it
                    Logs.e(TAG, it)
                    return@withContext false
                }

            val has = sh("command -v $DSH_BIN 2>/dev/null || echo not_found", 30_000L)
            if (has.contains("not_found")) {
                log("开始安装 @deepseek-ai/dsh（体积较大，耐心等）…")
                val inst =
                    sh(
                        "$NODE_DIR/bin/node $NPM_CLI install -g @deepseek-ai/dsh@latest --registry=$NPM_REG " +
                            ">/tmp/dsh-npm.log 2>&1; echo RC=\$?; tail -40 /tmp/dsh-npm.log",
                        1_800_000L,
                    )
                log(inst.trim().takeLast(600))
                if (
                    !inst.contains("added") &&
                        !inst.contains("up to date") &&
                        !inst.contains("changed")
                ) {

                    val dbg =
                        sh(
                            "ls -t /root/.npm/_logs/*.log 2>/dev/null | head -1 | xargs -r tail -30; df -h / | tail -1",
                            30_000L,
                        )
                    Logs.e(TAG, "dsh 安装失败\n$inst\n$dbg")
                    lastError = "dsh 安装失败：${inst.trim().takeLast(400)}\n${dbg.trim().takeLast(300)}"
                    return@withContext false
                }

                sh(
                    "ln -sf $NODE_DIR/bin/$DSH_BIN /usr/local/bin/$DSH_BIN 2>/dev/null; true",
                    30_000L,
                )
            }

            sh("pkill -f 'dsh web' 2>/dev/null; true", 15_000L)
            sh(
                "cd /root && nohup $DSH_BIN web --host 127.0.0.1 --port $PORT --no-open </dev/null >$LOG 2>&1 & echo launched",
                60_000L,
            )
            log("dsh web 已拉起，等端口就绪…")

            var attempts = 0
            while (attempts < 180) {
                if (portOpen()) {
                    started = true
                    lastError = ""
                    cachedUrl = ""
                    val url = webUrl()
                    log("启动成功：$url")

                    Logs.i(
                        TAG,
                        "dsh-web.log:\n${sh("tail -20 $LOG 2>/dev/null", 15_000L).trim().take(1500)}",
                    )
                    return@withContext true
                }
                Thread.sleep(500)
                attempts++
            }

            lastError = "dsh web 端口未就绪（90s 超时），见日志"
            log(lastError)
            Logs.e(TAG, "$lastError\n${sh("tail -30 $LOG 2>/dev/null", 15_000L).trim().take(1500)}")
            return@withContext false
        }

    suspend fun stop(): Boolean =
        withContext(Dispatchers.IO) {
            sh("pkill -f 'dsh web' 2>/dev/null; true", 15_000L)
            var i = 0
            while (i < 20 && portOpen()) {
                Thread.sleep(250)
                i++
            }
            started = false
            lastError = "已停止"
            cachedUrl = ""
            Logs.i(TAG, "stop() 已执行，端口释放=${!portOpen()}")
            portOpen()
        }

    suspend fun status(): Map<String, Any> =
        withContext(Dispatchers.IO) {
            if (!portOpen()) return@withContext mapOf("running" to false, "error" to lastError)
            val rss =
                sh("ps -o rss= -C node 2>/dev/null | awk '{s+=\$1} END {print s}'", 15_000L)
                    .trim()
                    .toLongOrNull() ?: 0L
            mapOf(
                "running" to true,
                "port" to PORT,
                "rss_kb" to rss,
                "uptime_s" to (System.currentTimeMillis() - startTimeMs) / 1000,
            )
        }

    suspend fun logs(): String =
        withContext(Dispatchers.IO) {
            sh("tail -50 $LOG 2>/dev/null || echo 'no logs'", 15_000L)
        }
}
