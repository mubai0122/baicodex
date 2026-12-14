
/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:22
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * DevPanel.kt — 开发者模式
 *
 * 结构：
 * 1) Dev（单例）：关于页连点版本号 5 次解锁；
 * 2) DevSection：设置里只露一张入口卡（开关 + 一个「打开开发者工具」按钮）；
 * 3) DevToolsPage：点进去后的分类测试页 —— 按「对话与模型 / 权限与命令 / 沙箱与镜像」分组，
 *    每新增一个功能就在这里加一条测试项，不再把按钮铺在设置页上。
 */
package b.ai.ui.screen.settings.agent

import b.ai.ui.screen.settings.about.*
import b.ai.ui.screen.settings.agent.*
import b.ai.ui.screen.settings.core.*
import b.ai.ui.screen.settings.ia.*
import b.ai.ui.screen.settings.model.*
import b.ai.ui.screen.settings.perm.*
import b.ai.ui.screen.settings.ui.*
import b.ai.ui.screen.settings.chat.*
import b.ai.ui.screen.settings.kit.*

import androidx.compose.ui.res.stringResource
import b.ai.R
import android.os.SystemClock
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import b.ai.ui.widget.SeSwitch
import b.ai.ui.widget.SeSwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.App
import b.ai.agent.tool.Tools
import b.ai.core.cfg.app.Bai
import b.ai.core.cfg.app.Cfg
import b.ai.core.data.io.Layout
import b.ai.core.plugin.skill.Providers
import b.ai.device.fs.Workspace
import b.ai.device.shell.local.Linux
import b.ai.device.shell.local.LinuxMirror
import b.ai.device.shell.local.LinuxTerm
import b.ai.device.shell.local.Shell
import b.ai.device.shell.root.Root
import b.ai.device.shell.root.Shiz
import b.ai.net.api.llm.LlmClient
import b.ai.net.api.llm.NativeSearch
import b.ai.net.api.update.UpdateMirror
import b.ai.ui.glass.liquidBg
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.DangerRed
import b.ai.ui.theme.OkGreen
import b.ai.ui.theme.SurfaceMuted
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.widget.SeCard
import b.ai.ui.widget.GhostButton
import b.ai.ui.widget.tap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

// Opaque black used by the math renderer self-test bitmaps.
private const val MATH_TEST_INK: Int = 0xFF000000.toInt()

/**
 * 开发者模式的解锁计数。
 * 计数必须活在单例里：关于页每个块是一个独立 item，滚出屏幕就被回收，放在 remember 里连点两下就清零。
 */
object Dev {
    private var taps = 0
    private var lastAt = 0L

    /** 点一下版本号：3 秒内连点 5 次就算解锁，返回这次是否刚好解开 */
    fun tap(): Boolean {
        val now = SystemClock.elapsedRealtime()
        if (now - lastAt > 3000) taps = 0
        lastAt = now
        taps++
        if (taps < 5) return false
        taps = 0
        return true
    } //连点解锁
} //开发者模式

/** 设置页里的开发者卡：只有开关和一个入口，具体测试都在 DevToolsPage 里 */
@Composable
fun DevSection() {
    var open by remember { mutableStateOf(false) }
    val haptic = switchHaptic()

    SeCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.tx_1b6949f5), fontSize = 14.sp, color = TextPrimary)
                Text(
                    if (open) stringResource(R.string.tx_da59f6c4) else stringResource(R.string.tx_0ac3aa0a),
                    fontSize = 11.sp,
                    color = TextSecondary
                )
            }
            SeSwitch(
                checked = Cfg.devOn,
                onCheckedChange = { v ->
                    haptic()
                    Cfg.devOn = v
                    if (!v) open = false //关掉总开关时退出测试页，避免下次进来停在内页
                },
                colors = SeSwitchDefaults.colors(checkedTrackColor = AccentBlue)
            )
        }
        if (!Cfg.devOn) return@SeCard

        Spacer(Modifier.height(10.dp))
        if (!open) {
            //入口：整行可点，比一排小按钮好点也好找
            Row(
                Modifier
                    .fillMaxWidth()
                    .liquidBg(RoundedCornerShape(10.dp), tint = SurfaceMuted)
                    .tap { open = true }
                    .padding(horizontal = 12.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.tx_98260c63), fontSize = 12.sp, color = AccentBlue, modifier = Modifier.weight(1f))
                Text("▸", fontSize = 12.sp, color = AccentBlue)
            }
        } else {
            DevToolsPage(onBack = { open = false })
        }
    }
} //开发者卡

/** 一条测试：key 用于防重入，run 返回要贴在结果区里的文本 */
internal class DevItem(
    val key: String,
    val label: String,
    val run: suspend (append: (String) -> Unit) -> String
)

/** 测试分类：新增功能时在对应分类里加一条，别再加到设置页上 */
internal fun devGroups(): List<Pair<String, List<DevItem>>> = listOf(
    "对话与模型" to listOf(
        DevItem("chat", b.ai.App.self.getString(R.string.tx_b52f2284)) { _ -> testChat() },
        //原生联网搜索：逐厂商打印注入后的请求体片段，排查「勾了没生效 / 勾了报 400」
        DevItem("nsearch", b.ai.App.self.getString(R.string.tx_5c362d71)) { _ -> withContext(Dispatchers.IO) { nativeSearchDump() } },
        //工作区模式：关自动绑定应落在同一个 default 目录，开则每会话一个哈希目录
        DevItem("wsmode", b.ai.App.self.getString(R.string.tx_2acb7b31)) { _ -> withContext(Dispatchers.IO) { workspaceDump() } },
        //思考规则：当前模型是否被判定为支持思考、命中哪条规则、最终往 body 里写了什么
        DevItem("thinkrule", b.ai.App.self.getString(R.string.tx_6e081357)) { _ -> thinkDump() },
        //花括号参数：直接打印渲染结果，排查「发出去还是 {time}」这类问题
        DevItem("vars", b.ai.App.self.getString(R.string.tx_c4952839)) { _ -> varsDump() },
        //提示词优化：连接用的是哪份配置、有没有 Key（不真发请求，避免白烧 token）
        DevItem("promptopt", b.ai.App.self.getString(R.string.tx_a2d86e87)) { _ -> promptOptDump() },
        //草稿：目录里有几份、当前会话有没有草稿、过期策略是否生效
        DevItem("draft", b.ai.App.self.getString(R.string.tx_5614002d)) { _ -> withContext(Dispatchers.IO) { draftDump() } },
        //聊天记录检索：库里有几条消息、能搜到几条，验证 chat_search 的落库与 SQL 都通
        DevItem("chatsearch", b.ai.App.self.getString(R.string.tx_f348d6c3)) { _ -> withContext(Dispatchers.IO) { chatSearchDump() } },
        //技能 @：技能包数量与 @token 解析结果，验证「蓝色标签 + 整段删除」认得出来
        DevItem("skillat", b.ai.App.self.getString(R.string.tx_efcc3f48)) { _ -> skillAtDump() },
        //记忆整理：条数、整理模型、可用性（不真发请求）
        DevItem("memorg", b.ai.App.self.getString(R.string.tx_f65125e4)) { _ -> memOrgDump() },
        //STT 引擎：当前引擎与各引擎的必备配置是否齐（不录音）
        DevItem("stt", b.ai.App.self.getString(R.string.tx_2604bcce)) { _ -> sttDump() },
        //提示词种子：21 条系统提示词逐条标出「构建期种子 / 代码兜底」，验证 local.properties 是否真的注入了
        DevItem("seedprompt", b.ai.App.self.getString(R.string.tx_9f3c1a7e)) { _ -> b.ai.agent.run.PromptStore.diagnose() },
        //接口协议：当前走 /responses 还是 /chat/completions，并按该协议真发一条（Responses 相关问题的第一手现场）
        DevItem("protocol", b.ai.App.self.getString(R.string.tx_2b7d4e10)) { _ -> withContext(Dispatchers.IO) { protocolDump() } },
        //工具配对：用几种脏历史跑一遍 ToolPair 修补，确认「缺结果 / 孤儿 / 空 id / 重复 id」都能修成上游能吃的形状
        DevItem("toolpair", "工具配对自检") { _ -> toolPairDump() },
        //工具调用硬失败：参数截断/坏 JSON/上游说截断 → 必须判失败不执行（防止拿空参数改用户文件）
        DevItem("toolcall", "工具调用硬失败自检") { _ -> toolCallDump() },
        //工具超时与执行卡片：超时口径是否生效、当前有没有卡在转圈的工具、流式预置链路是否完好
        DevItem("toolto", "工具超时与执行卡片") { _ -> toolTimeoutDump() },
        //公式渲染：解析口径 + JLaTeXMath 出图 + KaTeX 资源齐不齐，一站式确认「公式变灰字」属于哪一层坏
        DevItem("math", "公式渲染自检") { _ -> mathDump() },
        //模式隔离：库里有 mode 列 / 会话行与生效源一致 / 计划模式下工具面真的收紧
        DevItem("modeisolate", "模式隔离自检") { _ -> modeIsolationDump() },
        //附件策略：复制上限 / 私有附件目录占用 / content:// 读取通道是否真的通
        DevItem("attachpolicy", "附件策略自检") { _ -> attachPolicyDump() },
        //设置搜索：索引规模 + 中文/全拼/首字母样例查询，确认「搜不到」「拼音不生效」属于哪一层
        DevItem("sesearch", "设置搜索自检") { _ -> seSearchDump() },
        //上下文压缩策略：模式 / 预算 / 条数阈值 / 1/4 占用下限，把「几成用量会压、几条会压」算成人话
        DevItem("ctzrule", "上下文压缩策略") { _ -> ctxCompactDump() },
        //桌宠峰谷：当前算高峰还是错峰、今天什么日子、节假日表有没有拉到（口径：工作日 9–12 / 14–18）
        DevItem("peakhours", "桌宠峰谷时段") { _ -> withContext(Dispatchers.IO) { b.ai.core.pet.peak.PeakHours.describe() } },
        //节假日表：手动联网刷一份当年数据（断网就继续按周一至周五兜底）
        DevItem("peakrefresh", "刷新节假日表") { _ ->
            withContext(Dispatchers.IO) {
                b.ai.core.pet.peak.PeakHours.refresh(java.util.Calendar.getInstance().get(java.util.Calendar.YEAR))
            }
        },
        //提问面板：必答校验的判定口径 + 当前是否真的挂着一次待作答的提问
        DevItem("askuser", "提问面板自检") { _ -> askDump() },
        // Diagram fences: run all four parsers over sample sources to prove the
        // story / chart / timeline / flow dialects still parse as documented
        DevItem("diagram", "图表渲染自检") { _ -> diagramDump() },
        // Thinking switch: dump what every builtin rule writes when thinking is closed, so
        // a rule with an empty offValue or a forced alwaysOn shows up as a real request body
        DevItem("thinkoff", "思考关闭自检") { _ -> thinkOffDump() },
        //崩溃弹窗：造一份合成快照并直接弹卡片，验证「上次崩溃」卡片的排版与四个按钮
        DevItem("tooldemo", "预览工具卡片") { _ -> toolCardDump() },
        DevItem("crashdemo", "预览崩溃弹窗") { _ -> crashDemoDump() },
        //一键崩溃：真的抛异常让进程死掉，下次启动就能看到真实的崩溃弹窗
        DevItem("boom", "一键崩溃") { _ -> crashBoomDump() }
    ),
    "权限与命令" to listOf(
        DevItem("policy", b.ai.App.self.getString(R.string.tx_7e50d092)) { _ -> toolPolicy() },
        DevItem("shell", b.ai.App.self.getString(R.string.tx_ecfc4318)) { _ -> withContext(Dispatchers.IO) { testShell() } },
        DevItem("device", b.ai.App.self.getString(R.string.tx_b967fdef)) { _ -> withContext(Dispatchers.IO) { deviceInfo() } }
    ),
    "沙箱与镜像" to listOf(
        DevItem("manifest", b.ai.App.self.getString(R.string.tx_bd5451bc)) { _ -> withContext(Dispatchers.IO) { testManifest() } },
        DevItem("mirror", b.ai.App.self.getString(R.string.tx_e22c257e)) { _ -> withContext(Dispatchers.IO) { testMirror() } },
        //更新包镜像：清单 + 测速 + 择优，排查「更新弹窗里下载不动」先看这条
        DevItem("upmirror", b.ai.App.self.getString(R.string.tx_159a3a80)) { _ -> withContext(Dispatchers.IO) { testUpdateMirror() } },
        DevItem("selftest", b.ai.App.self.getString(R.string.tx_c5d9c84c)) { _ -> withContext(Dispatchers.IO) { Linux.selfTest().out } },
        //一键卸载重装：走的就是设置里「重装环境」那条 install(force=true)，日志边跑边贴
        DevItem("reset", b.ai.App.self.getString(R.string.tx_cb201444)) { append -> withContext(Dispatchers.IO) { resetSandbox(append) } },
        DevItem("dsh", b.ai.App.self.getString(R.string.dh_dev_selftest)) { append -> withContext(Dispatchers.IO) { dshSelfTest(append) } },
        // SDK 直连自检：无 Web UI 的 dsh 运行时 + 一条真实提问，验证插件/工具链路
        DevItem("dsksdk", b.ai.App.self.getString(R.string.dh_dev_sdk_selftest)) { append -> withContext(Dispatchers.IO) { dshSdkSelfTest(append) } }
    )
)

/** 分类测试页：分组按钮 + 结果区（可复制） */
@Composable
internal fun DevToolsPage(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var log by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf("") }
    var showDsh by remember { mutableStateOf(false) } //dsh 测试页开关（内嵌 WebView）

    /** 日志追加：跑在后台线程的回调也能安全刷新 UI */
    fun append(s: String) {
        scope.launch { log = (log + s + "\n").takeLast(6000) }
    }

    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(R.string.tx_ba769ad1), fontSize = 12.sp, color = AccentBlue, modifier = Modifier.tap { onBack() })
        Spacer(Modifier.height(0.dp))
        Text(
            if (busy.isBlank()) stringResource(R.string.tx_ed275d6f) else "执行中：$busy",
            fontSize = 12.sp,
            color = TextSecondary,
            modifier = Modifier.padding(start = 10.dp).weight(1f)
        )
        GhostButton(if (showDsh) stringResource(R.string.dh_dev_back_to_items) else stringResource(R.string.dh_dev_page), modifier = Modifier.height(32.dp)) {
            showDsh = !showDsh
        }
    }

    //dsh 测试页：内嵌官方 Web UI，只在这一层出现，不进生产路径
    if (showDsh) {
        DshPage()
        return
    }

    devGroups().forEach { (group, items) ->
        Spacer(Modifier.height(12.dp))
        Text(group, fontSize = 11.sp, color = TextSecondary)
        items.chunked(2).forEach { row ->
            Row(
                Modifier.fillMaxWidth().padding(top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                row.forEach { item ->
                    GhostButton(
                        if (busy == item.key) stringResource(R.string.tx_bef6b130) else item.label,
                        modifier = Modifier.weight(1f)
                    ) {
                        if (busy.isNotBlank()) return@GhostButton
                        busy = item.key
                        scope.launch {
                            val text = runCatching { item.run(::append) }
                                .getOrElse { b.ai.App.self.getString(R.string.tx_d8f20845, it.message ?: it.javaClass.simpleName) }
                            log = (log + "===== ${item.label} =====\n" + text + "\n").takeLast(6000)
                            busy = ""
                        }
                    }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }

    Spacer(Modifier.height(12.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        GhostButton(stringResource(R.string.tx_cde0ad30), modifier = Modifier.height(38.dp)) {
            if (log.isBlank()) return@GhostButton
            copyText(ctx, log)
        }
        GhostButton(stringResource(R.string.tx_288f0c40), modifier = Modifier.height(38.dp)) { log = "" }
    }
    if (log.isNotBlank()) {
        Spacer(Modifier.height(8.dp))
        Text(
            log,
            fontSize = 10.sp,
            color = TextPrimary,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier
                .fillMaxWidth()
                .liquidBg(RoundedCornerShape(8.dp), tint = SurfaceMuted)
                .padding(8.dp)
        )
    }
} //分类测试页
/**
 * 工具调用硬失败自检：拿几种线上会出现的畸形 tool_calls 跑一遍 CallGuard，
 * 确认「参数被截断 / 坏 JSON / 上游说截断」都能判失败，且正常调用不被误伤。
 * 不联网、不动库，纯判定逻辑验证。
 */
internal fun toolCallDump(): String = runCatching {
    /** 造一条 tool_calls：[write_file] 带给定 arguments */
    fun mk(vararg args: String): org.json.JSONArray {
        val arr = org.json.JSONArray()
        args.forEachIndexed { i, a ->
            arr.put(
                org.json.JSONObject().put("id", "c$i").put("type", "function")
                    .put(
                        "function",
                        org.json.JSONObject().put("name", "write_file").put("arguments", a)
                    )
            )
        } //逐条造
        return arr
    } //造调用
    buildString {
        /** 跑一个用例 */
        fun one(name: String, arr: org.json.JSONArray?, truncated: Boolean, why: String = "") {
            val err = b.ai.net.api.llm.CallGuard.check(arr, truncated, why)
            append("\u25aa ").append(name).append("：")
                .append(if (err == null) "通过（正常执行）" else "判失败 → " + err.lineSequence().first())
                .append('\n')
        } //跑用例
        one("合法参数", mk("""{"path":"/sdcard/a.txt","content":"hi"}"""), false)
        one("无参工具", mk(""), false)
        one("参数被截断", mk("""{"path":"/sdcard/a.txt","content":"写到一半就断了"""), false)
        one("参数不是对象", mk("[1,2,3]"), false)
        one("上游说截断", mk("""{"path":"/sdcard/a.txt"}"""), true, "finish_reason=length")
        append("提示：判失败的调用一律不执行，并把失败原因回灌给模型；纯文本截断不受影响。")
    }
}.getOrElse { "工具调用自检失败：" + (it.message ?: it.javaClass.simpleName) }

/**
 * 工具超时与执行卡片自检：只看配置与当前在跑列表，不真跑工具（自检本身不能卡住）。
 * 「工具卡住不返回」「卡片一直转圈」这两类问题，先在这儿看一眼就能分清是哪一层。
 */
internal fun toolTimeoutDump(): String = runCatching {
    buildString {
        val sec = Cfg.toolTimeoutSec
        append("\u25aa 执行超时：")
        append(if (sec <= 0) "不限（老行为，工具卡住会一直等）" else "${sec} 秒")
        append('\n')
        append("\u25aa 可选档位：不限 / 60 / 120 / 180 / 300 / 600 秒（设置 → 扩展 → 工具权限）\n")
        append("\u25aa 计时口径：从参数解析完成、真正进入 Tools.execute 开始算；到点判失败并放弃等待，")
        append("结果行会写明「工具执行超时」。\n")
        val running = b.ai.agent.run.Agent.runningTools
        append("\u25aa 当前执行中的卡片：").append(running.size).append(" 张\n")
        if (running.isEmpty()) {
            append("  （没有卡在转圈的工具）\n")
        } else {
            running.forEach { rt ->
                append("  · ").append(b.ai.agent.tool.Tools.label(rt.name))
                    .append("｜参数 ").append(rt.args.length).append(" 字符")
                if (rt.fromSub) append("（子智能体）")
                append('\n')
            }
        }
        append("\u25aa 卡片时机：模型刚吐出工具名就建卡（流式 onTool），参数生成完才执行；")
        append("执行结束 / 失败 / 超时 / 取消都会收卡。\n")
        append("提示：卡片出现得早但一直不消失 → 看上面超时是否被设成「不限」，或那条工具真的在长跑。")
    }
}.getOrElse { "工具超时自检失败：" + (it.message ?: it.javaClass.simpleName) }

/**
 * 思考规则：把「是否支持思考 → 命中哪条规则 → 实际写入字段」一条链打出来 */
internal fun thinkDump(): String {
    val model = Cfg.model
    val ok = b.ai.core.model.chat.Thinking.supported(Cfg.providerId, model)
    val hit = b.ai.net.api.llm.ThinkRules.hit(model)
    val sb = StringBuilder()
    sb.append(b.ai.App.self.getString(R.string.tx_cbb1ac45, Cfg.providerId))
    sb.append("名单参考（不参与门控）：$ok\n")
    sb.append("实际下发判据：modelReasoning=${Cfg.modelReasoning} think=${Cfg.think}\n")
    sb.append("命中规则：${hit?.let { "${it.id} pattern=${it.pattern} match=${it.match}" } ?: "无（走内置默认）"}\n")
    //档位表：模型声明了哪些就显示哪些；这里直出来源与每档实际下发值，方便对着后端报错排查
    val btbl = b.ai.core.model.chat.Effort.table(
        Cfg.providerId, model, Cfg.profThinkLevels, Cfg.profThinkLevelsJson
    ) //当前模型档位表
    sb.append("档位表：").append(btbl.labels.joinToString("/"))
        .append("（来源=").append(btbl.source)
        .append("，显示滑块=").append(btbl.showable).append("）\n")
    sb.append("各档下发值：")
        .append(btbl.levels.joinToString("  ") { lv ->
            val v = lv.value.ifBlank { lv.label }
            lv.label + "→" + v + (if (lv.path.isNotBlank()) "@" + lv.path else "")
        }).append('\n')
    sb.append("当前档：").append(Cfg.thinkEffort).append(" → 下发 ")
        .append(b.ai.core.model.chat.Effort.sendValue(btbl, Cfg.thinkEffort))
        .append("（规则序号 thinkLevel=").append(Cfg.thinkLevel).append("）\n")
    //模拟一次下发：看规则到底往 body 里写了什么
    val body = org.json.JSONObject()
    val wrote = b.ai.net.api.llm.ThinkRules.apply(body, model, true, Cfg.thinkLevel)
    sb.append("规则写入：wrote=$wrote body=$body\n")
    sb.append(b.ai.App.self.getString(R.string.tx_803ae150, Cfg.think, Cfg.thinkEffort, Cfg.modelReasoning))
    return sb.toString()
} //思考规则

/** 花括号参数：渲染一段包含全部占位符的样例文本 */
internal fun varsDump(): String {
    val sample = b.ai.core.cfg.env.PromptVars.ALL.joinToString(" ") { it.token }
    return b.ai.App.self.getString(R.string.tx_2b10449e, b.ai.core.cfg.env.PromptVars.fill(sample)) +
        b.ai.App.self.getString(R.string.tx_430495aa, b.ai.core.cfg.env.PromptVars.ALL.size) +
        b.ai.core.cfg.env.PromptVars.ALL.joinToString(", ") { it.token + "(" + it.label + ")" }
} //花括号参数

/** 提示词优化：只看连接与配置，不发请求 */
internal fun promptOptDump(): String {
    val prof = Cfg.promptOptProfileId
    val label = b.ai.net.api.llm.PromptOptimizer.label()
    return "优化用配置：${prof.ifBlank { "跟随当前聊天" }}\n" +
        "实际连接：$label\n" +
        b.ai.App.self.getString(R.string.tx_12a1e1ea, Cfg.promptOptKeep) +
        b.ai.App.self.getString(R.string.tx_cf954d3a, Cfg.promptOptStyle.length) +
        b.ai.App.self.getString(R.string.tx_238b0ba6, Cfg.replyStyle.length)
} //提示词优化

/** 草稿：目录统计 + 当前会话草稿 */
internal fun draftDump(): String {
    val dir = java.io.File(b.ai.core.cfg.io.Paths.base(), "drafts")
    val files: List<java.io.File> = dir.listFiles()?.sortedByDescending { it.lastModified() } ?: emptyList()
    val sb = StringBuilder()
    sb.append(b.ai.App.self.getString(R.string.tx_c8ad176b, dir.absolutePath))
    sb.append(b.ai.App.self.getString(R.string.tx_215a9629, files.size))
    sb.append(b.ai.App.self.getString(R.string.tx_354d5f73, Cfg.draftKeepImg, Cfg.draftDays))
    val sid = b.ai.agent.run.Agent.sessionId.orEmpty()
    val cur = b.ai.core.cfg.io.Drafts.load(sid)
    sb.append(b.ai.App.self.getString(R.string.tx_86c68249, cur.empty(), cur.text.length, cur.images.size, cur.files.size))
    files.take(6).forEach { f ->
        sb.append("· ${f.name} ${f.length()} B ${java.text.SimpleDateFormat("MM-dd HH:mm", java.util.Locale.getDefault()).format(java.util.Date(f.lastModified()))}\n")
    }
    return sb.toString()
} //草稿存储

/** 单条 ping：只看通不通、回没回正文，不看内容质量 */
internal fun testChat(): String = runCatching {
    val key = Cfg.apiKey
    //本地后端不碰 base_url / Key：键为空是正常的，别在这里误报「未配置」
    val local = b.ai.core.llm.LocalEngine.route()
    if (!local) {
        if (Cfg.baseUrl.isBlank()) return b.ai.App.self.getString(R.string.tx_695609ba)
        if (key.isBlank()) return b.ai.App.self.getString(R.string.tx_2603ac37)
    }
    val m = LlmClient(Cfg.baseUrl, key, Providers.byId(Cfg.providerId).auth, protocol = Cfg.modelProtocol)
    val msgs = JSONArray().put(JSONObject().put("role", "user").put("content", "ping，只回 ok 两个字符"))
    val t0 = SystemClock.elapsedRealtime()
    val msg = m.chat(Cfg.model, msgs, think = Cfg.think, thinkEffort = Cfg.thinkEffort)
    val cost = SystemClock.elapsedRealtime() - t0
    val body = msg.optString("content").ifBlank { msg.toString() }
    b.ai.App.self.getString(R.string.tx_c3af4af2, Cfg.model, cost, body.take(200))
}.getOrElse { b.ai.App.self.getString(R.string.tx_d8f20845, it.message?.take(300) ?: it.javaClass.simpleName) } //测试对话

/**
 * 接口协议自检：打印当前配置的协议与端点、各功能模型各自走的协议，
 * 再按该协议真发一条最小请求，验证 /responses 与 /chat/completions 两条通道都能解出正文。
 */
internal fun protocolDump(): String = runCatching {
    val proto = LlmClient.protocolOf(Cfg.modelProtocol)
    val path = if (proto == LlmClient.PROTO_RESPONSES) "/responses" else "/chat/completions"
    val sb = StringBuilder()
    sb.append("当前配置：").append(b.ai.core.data.profile.Profiles.selected?.label ?: "?")
        .append(" / ").append(Cfg.model.ifBlank { "(未填)" }).append("\n")
    sb.append("协议：").append(proto).append(" → POST {base}").append(path).append("\n")
    sb.append("base_url：").append(Cfg.baseUrl.ifBlank { "(空)" }).append("\n")
    //辅助任务（标题/总结/优化/记忆）各自跟着自己那条配置的协议走，这里一并打出来
    val fn = listOf(
        b.ai.core.model.chat.FnModel.TITLE,
        b.ai.core.model.chat.FnModel.SUMMARY,
        b.ai.core.model.chat.FnModel.PROMPT_OPT,
        b.ai.core.model.chat.FnModel.MEM
    ).joinToString(" ") { k ->
        k + "=" + LlmClient.protocolOf(b.ai.core.model.chat.FnModel.conn(k)[4])
    }
    sb.append("功能模型：").append(fn).append("\n")
    //真发一条：整包不走流式，只看端点通不通、能不能解出正文
    val msgs = JSONArray().put(JSONObject().put("role", "user").put("content", "ping，只回 ok 两个字符"))
    val t0 = SystemClock.elapsedRealtime()
    val msg = LlmClient(
        Cfg.baseUrl, Cfg.apiKey, Providers.byId(Cfg.providerId).auth,
        protocol = Cfg.modelProtocol
    ).chat(Cfg.model, msgs, think = false, tools = JSONArray())
    val cost = SystemClock.elapsedRealtime() - t0
    val body = msg.optString("content")
    sb.append("实测：").append(cost).append("ms ").append(body.take(80).ifBlank { "(空)" })
    val u = msg.optJSONObject("usage")
    if (u != null) {
        sb.append("\n用量：in=").append(u.optInt("prompt_tokens", 0))
            .append(" out=").append(u.optInt("completion_tokens", 0))
    }
    val tc = msg.optJSONArray("tool_calls")
    if (tc != null && tc.length() > 0) sb.append("\ntool_calls=").append(tc.length())
    sb.toString()
}.getOrElse { "协议自检失败：" + (it.message?.take(300) ?: it.javaClass.simpleName) } //接口协议自检

/**
 * 模式隔离自检：
 *  1) session 表有没有 mode 列（迁移没跑到就一定会串模式）；
 *  2) 当前会话行里的模式与生效源是否一致；
 *  3) 临时把生效模式挂成 PLAN，确认工具面真的收紧、退出后能还原。
 * 全程只读 + 内存态，不动用户数据。
 */
internal fun modeIsolationDump(): String {
    val app = b.ai.App.self
    val sb = StringBuilder()
    // 1) 库结构：迁移没跑到，这里一定报缺
    val cols = ArrayList<String>()
    runCatching {
        b.ai.core.data.db.Db(app).readableDatabase
            .rawQuery("PRAGMA table_info(session)", null).use { c ->
                while (c.moveToNext()) cols.add(c.getString(1))
            }
    } //读列名
    sb.append("1. session.mode 列：").append(if ("mode" in cols) "有" else "缺（DB 迁移没跑到）").appendLine()
    // 2) 会话行 vs 生效源
    val sid = b.ai.agent.run.Agent.sessionId
    val rowMode = sid?.let { runCatching { b.ai.core.data.db.Repo.session(it)?.mode }.getOrNull() }
    sb.append("2. 当前会话：").append(sid ?: "无")
        .append("  库中 mode=").append(rowMode?.ifBlank { "（空→STANDARD）" } ?: "取不到")
        .append("  生效源=").append(b.ai.agent.tool.Tools.modeNow().id).appendLine()
    // 3) 临时挂 PLAN，看工具面收敛与还原
    val backup = b.ai.agent.tool.Tools.modeSrc
    val plan = b.ai.core.cfg.app.AgentMode.PLAN
    try {
        b.ai.agent.tool.Tools.modeSrc = { plan }
        val shellOff = !b.ai.agent.tool.Tools.allowed(b.ai.agent.tool.Tools.SHELL)
        val readOn = b.ai.agent.tool.Tools.allowed(b.ai.agent.tool.Tools.READ)
        sb.append("3. 计划模式工具面：exec_shell ")
            .append(if (shellOff) "已禁（对）" else "没禁（错）")
            .append("，file_read ").append(if (readOn) "放行（对）" else "被禁（错）").appendLine()
    } finally {
        b.ai.agent.tool.Tools.modeSrc = backup //务必还原，否则整个 App 的工具面会停在 PLAN
    } //还原生效源
    sb.append("4. 生效源已还原：").append(b.ai.agent.tool.Tools.modeNow().id)
    return sb.toString()
} //模式隔离自检

/**
 * 附件策略自检：
 *  1) 当前复制上限（超过就走 content:// 引用）；
 *  2) 私有附件目录到底占了多少（历史上无脑复制留下的残留一眼可见）；
 *  3) 走一遍 FileProvider → content:// → FileOps.read 的完整链路，确认大文件引用能读。
 * 探针文件用完即删，不留垃圾。
 */
internal fun attachPolicyDump(): String {
    val app = b.ai.App.self
    val sb = StringBuilder()
    val limit = b.ai.core.cfg.app.Cfg.attachCopyMax.coerceIn(1, 4096)
    sb.append("1. 复制上限：").append(limit).append(" MB（超过则持久引用原文件，不复制）").appendLine()
    // 2) 目录占用
    val dir = b.ai.core.data.io.Layout.dir(app, b.ai.core.data.io.Layout.ATTACH)
    val files = dir.listFiles()?.filter { it.isFile } ?: emptyList()
    val totalMb = files.sumOf { it.length() } / 1048576.0
    sb.append("2. 私有附件目录：").append(files.size).append(" 个文件，共 ")
        .append("%.1f".format(totalMb)).append(" MB").appendLine()
    if (totalMb > 64) sb.append("   （占用偏大：历史版本无脑复制留下的副本，可在文件管理里清掉 files/attach）").appendLine()
    // 3) content:// 读取链路
    val probe = java.io.File(dir, "__attach_probe.txt")
    val ok = runCatching {
        dir.mkdirs()
        probe.writeText("probe-line-1\nprobe-line-2\n")
        val uri = androidx.core.content.FileProvider.getUriForFile(
            app, app.packageName + ".fileprovider", probe
        )
        //read 走的就是大文件引用那条通道
        val r = b.ai.device.fs.FileOps.read(uri.toString(), 1, 50)
        r.text.contains("probe-line-2")
    }.getOrDefault(false)
    runCatching { probe.delete() } //探针用完就删
    sb.append("3. content:// 读取通道：").append(if (ok) "通（FileProvider + 流式读正常）" else "不通（检查 file_paths.xml 或 provider 配置）")
    return sb.toString()
} //附件策略自检

/** 工具权限：按当前策略分三类，模型一旦被判死就是这里配错了 */
internal fun toolPolicy(): String {
    val all = Tools.all
    val allow = ArrayList<String>()
    val ask = ArrayList<String>()
    val deny = ArrayList<String>()
    //统计口径与执行侧一致：走 policyEff，全局主控为 allow/deny 时全部归到同一类
    all.forEach { n ->
        when (Cfg.policyEff(n)) {
            "allow" -> allow.add(n)
            "deny" -> deny.add(n)
            else -> ask.add(n)
        }
    }
    val off = all.filter { !Tools.allowed(it) }
    val g = Cfg.policyAll
    val gText = when (g) {
        "allow" -> "允许（覆盖单工具）"
        "deny" -> "禁止（覆盖单工具）"
        else -> "询问（按单工具设置）"
    }
    return "全局主控：$gText\n共 ${all.size} 个工具\n放行 ${allow.size}：${allow.take(12).joinToString(", ")}\n" +
        "每次确认 ${ask.size}\n禁止 ${deny.size}：${deny.take(12).joinToString(", ")}\n" +
        "当前模式不可用 ${off.size}：${off.take(12).joinToString(", ")}"
} //工具权限

/** 三条通道各跑一条 id：哪条通、跑出来是谁，一眼看明白 */
internal fun testShell(): String {
    val sb = StringBuilder()
    val local = Shell.run("id", timeoutMs = 15_000)
    sb.append(b.ai.App.self.getString(R.string.tx_136b30f6, local.code) + local.out.trim().take(120) + "\n")
    val su = Root.run("id", timeoutMs = 20_000)
    sb.append("root code=${su.code}：" + su.out.trim().take(120) + "\n")
    val shiz = Shiz.run("id", timeoutMs = 20_000)
    sb.append("Shizuku code=${shiz.code}：" + shiz.out.trim().take(120))
    return sb.toString()
} //命令挂载

/** 设备与目录：报问题时这几个数最有用 */
internal fun deviceInfo(): String {
    val sb = StringBuilder()
    sb.append(b.ai.App.self.getString(R.string.tx_c83a29fe, android.os.Build.MANUFACTURER, android.os.Build.MODEL))
    sb.append(b.ai.App.self.getString(R.string.tx_70e28d57, android.os.Build.VERSION.RELEASE, android.os.Build.VERSION.SDK_INT))
    sb.append("ABI：${android.os.Build.SUPPORTED_ABIS.joinToString(", ")}\n")
    sb.append(b.ai.App.self.getString(R.string.tx_375ef055, App.self.filesDir.absolutePath))
    sb.append("数据根：${runCatching { Layout.dir(App.self, Layout.USER).absolutePath }.getOrElse { "?" }}\n")
    val df = File(App.self.filesDir, "").usableSpace / 1024 / 1024
    sb.append(b.ai.App.self.getString(R.string.tx_2a8058ac, df))
    sb.append("Linux：proot=${Linux.prootReady()} rootfs=${Linux.installed()}")
    return sb.toString()
} //设备信息

/**
 * 镜像清单：拉服务端 nodes.php，把文件元信息与节点列表逐条打出来。
 * 排查「装不上环境」先看这个：清单 404 / 字段缺失 / 节点为空都会体现在这里。
 */
internal fun testManifest(): String = buildString {
    appendLine("=== 镜像清单 ===")
    appendLine("接口：${Bai.api("/api/linux/nodes.php")}")
    val m = LinuxMirror.fetchManifest()
    if (m == null) {
        appendLine("拉取失败：${LinuxMirror.lastError.ifBlank { "接口不可达，或返回的不是合法 JSON" }}")
        appendLine(b.ai.App.self.getString(R.string.tx_d9366fc9, LinuxMirror.FALLBACK_NODES.size))
        return@buildString
    }
    appendLine(b.ai.App.self.getString(R.string.tx_b82d7fd4, m.meta.name, m.meta.size, m.meta.sha256.take(16)))
    appendLine(b.ai.App.self.getString(R.string.tx_82a30a52, LinuxMirror.fastTtfbMs))
    m.nodes.forEachIndexed { i, n ->
        appendLine("%d. %s (%s) %s".format(i + 1, n.name, n.id, n.url))
    }
} //镜像清单

/**
 * 镜像测速：并行探测全部节点，打印 TTFB / 速度 / 是否达标，并给出自动择优结果。
 * 手动节点（设置里选过的）单独标注一行，方便确认「手动优先」是否被正确识别。
 */
internal fun testMirror(): String = buildString {
    appendLine("=== 镜像测速 ===")
    val m = LinuxMirror.fetchManifest()
    val nodes = m?.nodes ?: LinuxMirror.FALLBACK_NODES
    appendLine("节点来源：${if (m != null) "服务端清单" else "内置兜底（${LinuxMirror.lastError}）"}，共 ${nodes.size} 个")
    val manual = Cfg.linuxMirrorNode
    appendLine("手动节点：${manual.ifBlank { "未指定（自动择优）" }}")
    val probes = LinuxMirror.probeAll(nodes)
    LinuxMirror.order(probes).forEachIndexed { i, p ->
        val head = "%d. %s (%s)".format(i + 1, p.node.name, p.node.id)
        if (!p.ok) appendLine(b.ai.App.self.getString(R.string.tx_7a43344e, p.err, p.node.name))
        else appendLine("$head → TTFB ${p.ttfbMs}ms / ${p.speedText()}${if (p.fast()) " 达标" else ""}")
    }
    val best = LinuxMirror.pick(probes)
    appendLine("择优：${best?.node?.name ?: "无可用节点"}")
} //镜像测速

/**
 * 更新包镜像：拉 /api/update/nodes.php，打印包元信息、节点清单、逐节点测速与择优结果。
 * 「更新弹窗里点直接下载没反应」先看这条：清单 404 / 节点为空 / 全不可用都能一眼看出。
 */
internal fun testUpdateMirror(): String = buildString {
    appendLine("=== 更新镜像 ===")
    appendLine(b.ai.App.self.getString(R.string.tx_9e349f3d, UpdateMirror.endpoint()))
    val m = UpdateMirror.fetchManifest()
    if (m == null) {
        appendLine("拉取失败：${UpdateMirror.lastError.ifBlank { "接口不可达，或返回的不是合法 JSON" }}")
        appendLine("此时更新弹窗会退回 get.php 下发的 downloadDirectUrl 直链")
        return@buildString
    }
    appendLine(b.ai.App.self.getString(R.string.tx_d1977545, m.meta.name, m.meta.size, m.meta.sha256.take(16)))
    appendLine(b.ai.App.self.getString(R.string.tx_82a30a52, UpdateMirror.fastTtfbMs))
    appendLine(b.ai.App.self.getString(R.string.tx_3ee9b024, m.nodes.size))
    val probes = UpdateMirror.probeAll(m.nodes)
    UpdateMirror.order(probes).forEachIndexed { i, p ->
        val head = "%d. %s (%s)".format(i + 1, p.node.name, p.node.id)
        if (!p.ok) appendLine(b.ai.App.self.getString(R.string.tx_7a43344e, p.err, p.node.name))
        else appendLine("$head → TTFB ${p.ttfbMs}ms / ${p.speedText()}${if (p.fast()) " 达标" else ""}")
    }
    val best = UpdateMirror.pick(probes)
    appendLine("择优：${best?.node?.name ?: "无可用节点"}")
} //更新镜像

/**
 * 一键卸载重装沙箱：先收掉终端会话，再走 install(force=true) 整棵替换 rootfs。
 * 与设置页「重装环境」是同一套逻辑，这里只是把日志流到测试页里。
 */
internal fun resetSandbox(append: (String) -> Unit): String {
    append("[卸载重装] 收掉现有终端会话…")
    runCatching { LinuxTerm.stop() }
    val ok = Linux.install(
        force = true,
        onStep = { c, t, s -> append("[$c/$t] $s") },
        onLog = { line -> append(line) }
    )
    if (!ok) return b.ai.App.self.getString(R.string.tx_a2830a88)
    val self = Linux.selfTest().out
    return "重装完成\n$self"
} //一键卸载重装

/**
 * 原生联网搜索注入自检：把当前开关与各厂商的注入结果逐条打出来。
 * 只拼请求体、不发网络请求，所以随时可跑。
 */
internal fun nativeSearchDump(): String {
    val sb = StringBuilder()
    val savedOn = Cfg.nativeSearchOn
    try {
        sb.appendLine("配置能力 model_native_search = ${Cfg.modelNativeSearch}")
        sb.appendLine("本轮意愿 native_search_on = $savedOn")
        sb.appendLine(b.ai.App.self.getString(R.string.tx_cb625f26, Cfg.providerId))
        sb.appendLine(b.ai.App.self.getString(R.string.tx_2408091c, NativeSearch.supported(Cfg.providerId, Cfg.baseUrl)))
        sb.appendLine("—— 逐厂商注入结果（已临时打开「本轮意愿」）——")
        Cfg.nativeSearchOn = true
        //内置厂商 + 两个典型自定义，看 providerId / base_url 双判定是否都命中
        val cases = Providers.builtin.filter { it.id != Providers.LOCAL }.map { it.id to it.baseUrl } +
            listOf("custom" to "https://api.deepseek.com/v1", "custom" to "https://example.com/v1")
        cases.forEach { (id, url) ->
            val body = JSONObject()
            NativeSearch.inject(body, id, url)
            val kind = NativeSearch.ruleOf(id, url)?.id ?: "none / 自定义声明"
            sb.appendLine("$id @ $url")
            sb.appendLine("  kind=$kind body=${body.toString()}")
        }
    } finally {
        Cfg.nativeSearchOn = savedOn  //无论成败都还原，避免自检顺手改用户配置
    }
    return sb.toString()
} //原生联网搜索自检

/**
 * 工作区模式自检：打印开关、默认工作区、当前会话实际落点与判定结果。
 * 关模式必须所有会话都命中同一个 default 目录；开模式应各自一个哈希目录。
 */
internal fun workspaceDump(): String {
    val sb = StringBuilder()
    sb.appendLine("auto_bind_workspace = ${Cfg.autoBindWorkspace}")
    sb.appendLine("session_ws_manual = ${Cfg.sessionWsManual}")
    sb.appendLine("Cfg.defaultWorkspace = ${Cfg.defaultWorkspace.ifBlank { "(空)" }}")
    val def = Workspace.defaultWs()
    sb.appendLine("defaultWs() = $def")
    sb.appendLine(b.ai.App.self.getString(R.string.tx_e03b4047, File(def).isDirectory))
    val cur = Workspace.path()
    sb.appendLine("当前会话 path() = ${cur.ifBlank { "(空)" }}")
    sb.appendLine(b.ai.App.self.getString(R.string.tx_aab79711, Workspace.custom()))
    sb.appendLine("当前目录是否自动目录 = ${if (cur.isBlank()) "—" else Workspace.isAutoDir(cur)}")
    //关模式下把两个不同会话都算一次，验证确实共用同一目录（只读，不落库）
    if (!Cfg.autoBindWorkspace) {
        sb.appendLine("—— 关模式：两次 path() 应完全相同 ——")
        sb.appendLine("path()#1 = ${Workspace.path()}")
        sb.appendLine("path()#2 = ${Workspace.path()}")
    } else {
        sb.appendLine("—— 开模式：新会话应拿到新的哈希目录 ——")
        sb.appendLine("newSessionWorkspace() = ${Workspace.newSessionWorkspace()}")
    }
    return sb.toString()
} //工作区模式自检

/** dsh 自检：自举 Node → 安装/启动 dsh → 打印状态与日志尾部（阶段日志边跑边贴） */
internal fun dshSelfTest(append: (String) -> Unit): String = runCatching {
    kotlinx.coroutines.runBlocking {
        val sb = StringBuilder()
        sb.appendLine("=== dsh 自检 ===")

        //1. 启动（含 Node 自举 / dsh 安装 / 端口探测），阶段日志实时回贴
        val ok = b.ai.core.dsh.DshCore.start { append("[dsh] $it") }
        sb.appendLine("启动结果: $ok")

        //2. 状态
        sb.appendLine("状态: ${b.ai.core.dsh.DshCore.status()}")
        sb.appendLine("入口 URL: ${b.ai.core.dsh.DshCore.webUrl()}")

        //3. 日志尾部
        sb.appendLine("日志（最后 50 行）:")
        sb.appendLine(b.ai.core.dsh.DshCore.logs().takeLast(2000))

        //4. 提示：UI 需在 DshPage 的 WebView 里手动验证
        sb.appendLine("下一步: 点顶部「dsh 测试页」，在 WebView 里发一条消息验证流式")
        sb.toString()
    }
}.getOrElse { "dsh 自检失败: ${it.message}" }

/**
 * dsh SDK 直连自检（P0 验收）：起无界面的 dsh 运行时，发一条真实提问，
 * 把事件流拼出来，验证「我们的 App 能直接驱动 dsh 的插件/工具能力」。
 */
internal fun dshSdkSelfTest(append: (String) -> Unit): String = runCatching {
    kotlinx.coroutines.runBlocking {
        val sb = StringBuilder()
        //log：同时写结果缓冲与 UI 日志区，跑的过程中就能看到
        fun log(s: String) { sb.appendLine(s); append(s) }

        log("=== dsh SDK 自检 ===")
        //模型 id 用 dsh 内置 catalog（deepseek-flash / deepseek-v4-pro），配置里的 id 不在 catalog 会被拒
        val modelId = b.ai.core.dsh.DshSdk.MODEL_FALLBACK
        val key = b.ai.core.cfg.app.Cfg.apiKey
        log("provider=${b.ai.core.dsh.DshSdk.PROVIDER}")
        log("baseUrl=${b.ai.core.cfg.app.Cfg.baseUrl}")
        log("model=$modelId（dsh catalog：deepseek-flash / deepseek-v4-pro；App 配置里的是 ${b.ai.core.cfg.app.Cfg.model}）")
        log("apiKey=${if (key.isBlank()) "缺失（去设置里填）" else "已配置 ${key.length} 位"}")

        //1. 起运行时 + initialize（显式传 catalog 模型，避免配置里的 id 在官方端点 404）
        val ok = b.ai.core.dsh.DshSdk.start(modelId) { log("[sdk] $it") }
        log("initialize=$ok err=${b.ai.core.dsh.DshSdk.error()}")
        if (!ok) {
            log("提示：initialize 失败多半是 key 未生效，或模型名不被该路由接受")
            return@runBlocking sb.toString()
        }

        //2. 挂事件：只累积助手正文；普通提示词没有 query.completed，收工看 running→idle
        val text = StringBuilder()
        val done = kotlinx.coroutines.CompletableDeferred<Unit>()
        var sawRunning = false
        b.ai.core.dsh.DshSdk.onNotify = { m, p ->
            when (m) {
                "session.event" -> {
                    val ev = p.optJSONObject("event")
                    val type = ev?.optString("type").orEmpty()
                    val data = ev?.optJSONObject("data") ?: org.json.JSONObject()
                    when (type) {
                        //正文只在 step 收尾时落在 assistant/message：形状是 message.content 的 block 数组
                        //（attempt.stream 的增量 chunk 收尾时被 settle 收走，所以只回贴它做诊断）
                        "assistant/message" -> {
                            val msg = data.optJSONObject("message")
                            val content = msg?.optJSONArray("content") ?: org.json.JSONArray()
                            val one = StringBuilder()
                            for (i in 0 until content.length()) {
                                val b = content.optJSONObject(i) ?: continue
                                when (b.optString("type")) {
                                    //助手正文
                                    "text" -> one.append(b.optString("text"))
                                    //工具调用：字段名未取证，整包回贴一次拿真实形状（P1 渲染卡片按这个来）
                                    "tool-call" -> one.append("\n[工具块] ").append(b.toString().take(300))
                                }
                            }
                            val out = one.toString().trim()
                            text.append(if (text.isEmpty()) out else "\n$out")
                            append("[消息] ${out.take(400)}")
                            val usage = data.optJSONObject("usage")
                            if (usage != null) append("[用量] ${usage.toString().take(160)}")
                        }
                        "assistant/attempt" -> {
                            //增量 chunk 只做诊断：失败原因（如 HTTP_404 / 无 key）在这里能直接看到
                            val stream = data.optJSONArray("stream") ?: org.json.JSONArray()
                            for (i in 0 until stream.length()) {
                                val ch = stream.optJSONObject(i)?.optJSONObject("chunk") ?: continue
                                if (ch.optString("type") == "finish") {
                                    val reason = ch.optJSONObject("reason")
                                    if (reason?.optString("kind") == "error") {
                                        log("[错误] " + reason.optJSONObject("failure")?.optString("message").orEmpty())
                                    }
                                }
                            }
                        }
                        "step/start", "step/end", "turn/start", "turn/end" -> append("[turn] $type")
                        //工具调用（bash/read/write…）：P1 渲染成「工具卡片」
                        "tool/call", "tool/call/end", "tool/result" -> append("[tool] $type ${data.toString().take(260)}")
                        //其余事件名原样回贴，别自己编字段
                        else -> append("[event] $type")
                    }
                }
                "session.query.completed" -> {
                    append("[completed] reason=${p.optString("finishReason")} text=${p.optString("finalResponse").take(300)}")
                    if (!done.isCompleted) done.complete(Unit)
                }
                "session.status" -> {
                    val st = p.optString("status")
                    append("[status] $st")
                    if (st == "running") sawRunning = true
                    if (st == "idle" && sawRunning && !done.isCompleted) done.complete(Unit)
                }
                "approval/request" -> append("[approval] ${p.toString().take(200)}")
            }
        }

        //3. 发一条真实 query，等完成信号（带工具的一轮不止 90s，给 120s）
        //刻意要求走工具：只有真触发 tool-call，才能拿到该 block 的真实字段名（P1 画工具卡片靠它）
        b.ai.core.dsh.DshSdk.query("请用 bash 工具执行 echo baicodex-tool-ok，把命令的原始输出原样告诉我，不要自己推断结果") { log("[sdk] $it") }
        kotlinx.coroutines.withTimeoutOrNull(120_000L) { done.await() }
            ?: log("（120s 未收到完成信号，可能仍在跑或已失败）")

        log("—— 助手输出 ——")
        log(if (text.isBlank()) "（空）" else text.toString().take(1200))
        //stdout 的 dsh 人类日志单独一行，别再和真错误混在一起
        log("stdout 噪音: ${b.ai.core.dsh.DshSdk.noise().ifBlank { "无" }}")
        log("最终错误: ${b.ai.core.dsh.DshSdk.error().ifBlank { "无" }}")
        //4. 停掉测试内核（App 正常使用时会由 chat 复用）
        b.ai.core.dsh.DshSdk.stop()
        sb.toString()
    }
}.getOrElse { "dsh SDK 自检失败: ${it.message}" } //SDK自检

internal fun copyText(ctx: android.content.Context, text: String) {
    val cm = ctx.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
        ?: return
    cm.setPrimaryClip(android.content.ClipData.newPlainText("bai-dev", text))
} //复制结果
/** 聊天记录检索自检：消息总数 + 用最近一条消息里的词做一次真实 SQL 检索 */
private suspend fun chatSearchDump(): String = withContext(Dispatchers.IO) {
    val sb = StringBuilder()
    val sessions = runCatching { b.ai.core.data.db.Repo.sessions() }.getOrDefault(emptyList())
    val total = sessions.sumOf { runCatching { b.ai.core.data.db.Repo.stats(it.id).first }.getOrDefault(0) }
    sb.append("会话 ").append(sessions.size).append(" 个，消息约 ").append(total).append(" 条\n")
    val last = sessions.firstOrNull()
    if (last == null) {
        sb.append("库里还没有会话，先去聊两句再测")
    } else {
        val msg = runCatching { b.ai.core.data.db.Repo.messages(last.id) }.getOrDefault(emptyList())
        val sample = msg.lastOrNull { it.content.length >= 2 }?.content?.take(4).orEmpty()
        sb.append("样本关键词：").append(if (sample.isBlank()) b.ai.App.self.getString(R.string.tx_e2c0dc29) else sample).append('\n')
        if (sample.isNotBlank()) {
            val hits = runCatching { b.ai.core.data.db.Repo.searchMessages(sample, 5) }.getOrDefault(emptyList())
            sb.append("命中 ").append(hits.size).append(" 条\n")
            hits.take(3).forEach { sb.append("- ").append(it.title.ifBlank { it.sessionId }).append(" · ").append(it.role).append('\n') }
        }
        sb.append("工具已注册：").append(b.ai.agent.tool.Tools.CHAT_SEARCH in b.ai.agent.tool.Tools.all)
    }
    sb.toString()
}

/** 技能 @ 自检：包数量 + 正则解析 + 整段删除 */
internal fun skillAtDump(): String {
    val sb = StringBuilder()
    val packs = b.ai.core.plugin.skill.SkillPacks.packs
    sb.append("技能包 ").append(packs.size).append(" 个：\n")
    packs.take(8).forEach { sb.append("- ").append(it.name.ifBlank { it.id }).append(if (it.on) "" else b.ai.App.self.getString(R.string.tx_ae577ece)).append('\n') }
    val demo = "帮我看下 @猪肉的技能 这个"
    val m = b.ai.ui.screen.chat.at.MENTION_RE.findAll(demo).map { it.value }.toList()
    sb.append("\n解析示例：").append(demo).append("\n→ ").append(m.joinToString(" / "))
    sb.append("\n整段删除：").append(b.ai.ui.screen.chat.at.atomicMentionDelete("帮我看下 @猪肉的技能 这个", "帮我看下 @猪肉的技 这个"))
    return sb.toString()
}

/** 记忆整理自检：条数 + 整理模型 + 是否就绪 */
internal fun memOrgDump(): String {
    val rows = b.ai.agent.memory.Memory.rows
    val conn = b.ai.core.model.chat.FnModel.conn(b.ai.core.model.chat.FnModel.MEM)
    val sb = StringBuilder()
    sb.append("记忆 ").append(rows.size).append(" 条\n")
    sb.append("整理模型：").append(conn[3].ifBlank { "未配置" }).append(" @ ").append(conn[0].ifBlank { "无 baseUrl" }).append('\n')
    sb.append("可用：").append(conn[0].isNotBlank() && conn[3].isNotBlank())
    return sb.toString()
}

/** STT 自检：当前引擎 + 关键配置齐不齐 */
internal fun sttDump(): String {
    val e = b.ai.core.model.voice.Audio.engine()
    val sb = StringBuilder("当前引擎：").append(e).append('\n')
    sb.append("系统识别可用：").append(android.speech.SpeechRecognizer.isRecognitionAvailable(b.ai.App.self)).append('\n')
    sb.append("OpenAI 兼容 baseUrl：").append(b.ai.core.cfg.app.Cfg.asrBase.ifBlank { "（空，回落主配置）" }).append('\n')
    sb.append("Deepgram Key：").append(if (b.ai.core.cfg.app.Cfg.asrDgKey.isBlank()) "未填" else b.ai.App.self.getString(R.string.tx_09a56bd3)).append('\n')
    sb.append("Sherpa 模型目录：").append(b.ai.core.cfg.app.Cfg.asrSherpaDir.ifBlank { "未选" }).append('\n')
    sb.append("提醒：Sherpa 需要内置运行时，当前包未包含")
    return sb.toString()
}
/**
 * 工具配对自检：拿几种线上见过的脏历史跑一遍 ToolPair.fixChat，
 * 逐个确认「修完以后每个 assistant.tool_calls 的 id 都能在紧随的 tool 段里找到」。
 * 这条检查不联网、不动库，纯算法验证；不需要真的复现 400 就能确认修补逻辑是好的。
 */
internal fun toolPairDump(): String = runCatching {
    val sb = StringBuilder()

    /** 自洽校验：返回仍然缺配对的 tool_call id 列表 */
    fun badOf(arr: org.json.JSONArray): List<String> {
        val bad = ArrayList<String>()
        var k = 0
        while (k < arr.length()) {
            val m = arr.optJSONObject(k)
            val calls = m?.optJSONArray("tool_calls")
            if (m != null && m.optString("role") == "assistant" && calls != null) {
                val want = LinkedHashMap<String, Boolean>()
                for (c in 0 until calls.length()) {
                    val id = calls.optJSONObject(c)?.optString("id").orEmpty()
                    want[id] = false
                } //收集期望
                var j = k + 1
                while (j < arr.length()) {
                    val t = arr.optJSONObject(j) ?: break
                    if (t.optString("role") != "tool") break
                    val tid = t.optString("tool_call_id")
                    if (want.containsKey(tid)) want[tid] = true
                    j++
                } //扫 tool 段
                want.forEach { (id, ok) -> if (!ok) bad.add(id) }
                k = j
                continue
            } //assistant 段
            k++
        } //逐条扫
        return bad
    } //自洽校验

    fun check(name: String, json: String) {
        val arr = org.json.JSONArray(json)
        val before = arr.length()
        val changed = b.ai.net.api.llm.ToolPair.fixChat(arr)
        val bad = badOf(arr)
        sb.append("\u25aa ").append(name).append("：")
            .append(if (changed) "已修补" else "无需改动")
            .append("，消息 ").append(before).append(" → ").append(arr.length()).append(" 条，")
            .append(if (bad.isEmpty()) "配对 OK" else "仍缺 " + bad.joinToString(",")).append('\n')
        sb.append("    ").append(arr.toString().take(420)).append('\n')
    } //跑一个用例

    //① 两个调用只回来一个结果（并行工具里有一条没落库）
    check(
        "缺一条结果",
        """[{"role":"user","content":"读两个文件"},
        {"role":"assistant","content":"","tool_calls":[{"id":"a","type":"function","function":{"name":"read_file","arguments":"{}"}},{"id":"b","type":"function","function":{"name":"list_dir","arguments":"{}"}}]},
        {"role":"tool","tool_call_id":"a","content":"ok"}]
        """.trimIndent()
    )
    //② 孤儿结果（没有对应调用，历史被切过分支）
    check(
        "孤儿结果",
        """[{"role":"assistant","content":"hi"},{"role":"tool","tool_call_id":"ghost","content":"leak"}]
        """.trimIndent()
    )
    //③ 模型给的 id 是空串（部分中转站会吃掉 id）
    check(
        "空 id",
        """[{"role":"assistant","content":"","tool_calls":[{"id":"","type":"function","function":{"name":"time","arguments":"{}"}}]},
        {"role":"tool","tool_call_id":"","content":"12:00"}]
        """.trimIndent()
    )
    //④ 正常历史（不该被改动）
    check(
        "正常配对",
        """[{"role":"assistant","content":"","tool_calls":[{"id":"x","type":"function","function":{"name":"time","arguments":"{}"}}]},
        {"role":"tool","tool_call_id":"x","content":"12:00"}]
        """.trimIndent()
    )
    //== Responses 侧：并行双调用最容易被旧逻辑补成「同一 call_id 两条 output」（线上 400 的来源）==
    fun respCheck(name: String, json: String) {
        val arr = org.json.JSONArray(json)
        val before = arr.length()
        val changed = b.ai.net.api.llm.ToolPair.fixResponses(arr)
        //自洽校验：每个 call 恰好一条 output；不允许重复结果、不允许孤儿结果
        val calls = LinkedHashSet<String>()
        val outs = LinkedHashMap<String, Int>()
        for (k in 0 until arr.length()) {
            val o = arr.optJSONObject(k) ?: continue
            when (o.optString("type")) {
                "function_call" -> calls.add(o.optString("call_id"))
                "function_call_output" -> {
                    val cid = o.optString("call_id")
                    outs[cid] = (outs[cid] ?: 0) + 1
                }
            } //按类型取键
        } //扫一遍
        val miss = calls.filter { (outs[it] ?: 0) == 0 }
        val dup = outs.filter { it.value > 1 }.keys
        val orphan = outs.keys.filter { it !in calls }
        sb.append("\u25aa ").append(name).append("：")
            .append(if (changed) "已修补" else "无需改动")
            .append("，item ").append(before).append(" → ").append(arr.length()).append("，")
            .append(
                if (miss.isEmpty() && dup.isEmpty() && orphan.isEmpty()) "配对 OK"
                else "缺" + miss + " 重复" + dup + " 孤儿" + orphan
            ).append('\n')
        sb.append("    ").append(arr.toString().take(420)).append('\n')
    } //跑一个 Responses 用例

    //① 并行双调用：call A、call B、output A、output B（旧逻辑会给 A 补桩，造成重复 output）
    respCheck(
        "Responses 并行双调用",
        """[{"type":"function_call","call_id":"c1","name":"read_file","arguments":"{}"},
        {"type":"function_call","call_id":"c2","name":"list_dir","arguments":"{}"},
        {"type":"function_call_output","call_id":"c1","output":"ok"},
        {"type":"function_call_output","call_id":"c2","output":"ok"}]
        """.trimIndent()
    )
    //② 同一 call 回来两条结果（重试 / 中断后再跑）
    respCheck(
        "Responses 重复结果",
        """[{"type":"function_call","call_id":"c1","name":"time","arguments":"{}"},
        {"type":"function_call_output","call_id":"c1","output":"1"},
        {"type":"function_call_output","call_id":"c1","output":"2"}]
        """.trimIndent()
    )
    //③ 空 call_id：调用与结果按顺序配对，不能留空键
    respCheck(
        "Responses 空 call_id",
        """[{"type":"function_call","call_id":"","name":"time","arguments":"{}"},
        {"type":"function_call_output","call_id":"","output":"12:00"}]
        """.trimIndent()
    )
    sb.append("提示：聊天里偶现上游 400（insufficient tool messages）时，请求发出前这里会自动修补，")
        .append("无需手动处理；本项只用于确认修补逻辑没坏。")
    sb.toString()
}.getOrElse { "工具配对自检失败：" + (it.message ?: it.javaClass.simpleName) }
/**
 * 公式渲染自检：把「解析」与「渲染」分开报，公式显示不对时能一眼分出是哪一层的问题。
 * 不联网、不改配置，只看当前引擎设置下的真实行为。
 */
private fun mathDump(): String = buildString {
    val ctx = b.ai.App.self
    val engine = when (Cfg.mdMath) {
        b.ai.ui.widget.MathKit.KATEX -> "KaTeX（WebView，还原度最高）"
        b.ai.ui.widget.MathKit.JLATEX -> "JLaTeXMath（原生位图）"
        else -> "关闭（公式显示源码）"
    }
    appendLine("当前引擎：" + engine)
    appendLine("KaTeX 资源：" + b.ai.ui.widget.MathKit.assetsReport(ctx))
    appendLine()
    fun chk(name: String, ok: Boolean, extra: String = "") {
        appendLine((if (ok) "✓ " else "✗ ") + name + if (extra.isBlank()) "" else " → " + extra)
    }
    //1) 多行 \[ … \]：模型最常见的写法，必须跨行合并成一块
    val l1 = listOf("开场白", "\\[", "\\sqrt{100-a^{2}}+\\sqrt{41-a^{2}}", "\\]", "结尾")
    val r1 = b.ai.ui.widget.MathKit.readBlock(l1, 1)
    chk(
        "块级 \\[…\\] 跨行合并",
        r1 != null && r1.first.contains("sqrt") && r1.second == 4,
        "next=" + (r1?.second ?: -1) + " tex=" + (r1?.first ?: "未识别").replace("\n", "⏎")
    )
    //2) 单行 $$ … $$
    val r2 = b.ai.ui.widget.MathKit.readBlock(listOf("\$\$a^2+b^2=c^2\$\$"), 0)
    chk("块级 \$\$…\$\$ 单行闭合", r2 != null && r2.first == "a^2+b^2=c^2" && r2.second == 1, r2?.first ?: "未识别")
    //3) 没有闭合符时不能把后面正文全吞掉
    chk("未闭合的 \\[ 不吞正文", b.ai.ui.widget.MathKit.readBlock(listOf("\\[", "x+1"), 0) == null)
    //4) 行内公式：不能把金额 $5 / $9 当公式
    val segs = b.ai.ui.widget.MathKit.splitInline("面积 \$S=\\pi r^2\$ 与价格 \$5 和 \$9")
    val texCnt = segs.count { it is b.ai.ui.widget.MathKit.Seg.Tex }
    chk("行内 \$…\$ 不误伤金额", texCnt == 1, "公式段=" + texCnt + " 总段数=" + segs.size)
    //5) 行内 \\( … \\)
    val segs2 = b.ai.ui.widget.MathKit.splitInline("比值 \\(a/b\\) 结束")
    chk("行内 \\(…\\)", segs2.count { it is b.ai.ui.widget.MathKit.Seg.Tex } == 1)
    //6) JLaTeXMath 真的能出图（行内公式与「JLaTeXMath 引擎」都靠它）
    val bmp = b.ai.ui.widget.MathKit.bitmap(ctx, "\\frac{1}{2}", 32f, MATH_TEST_INK)
    chk("JLaTeXMath 渲染 \\frac{1}{2}", bmp != null && bmp.width > 0 && bmp.height > 0,
        if (bmp == null) "出图为空（会退回源码）" else bmp.width.toString() + "x" + bmp.height)
    //7) 非法命令不能崩，只该退回源码
    val bad = b.ai.ui.widget.MathKit.bitmap(ctx, "\\notARealCommand{", 32f, MATH_TEST_INK)
    chk("非法公式不崩", true, if (bad == null) "返回空 → 界面显示源码" else "仍出图 " + bad.width + "x" + bad.height)
    appendLine()
    append("说明：块级公式按「设置 → 个性化 → Markdown 排版 → 数学公式渲染引擎」选 KaTeX / JLaTeXMath；")
        .append("行内公式恒用 JLaTeXMath（KaTeX 嵌不进文本流）。")
}

/**
 * 设置搜索自检：报索引规模 + 跑几条中文/全拼/首字母样例。
 * 用来分清「搜不到」到底是没索引、还是拼音没生效：
 * - 索引页数 0 → SeTextByPage 没生成（跑 .tmp/gen_setting_index.py）
 * - 中文命中为 0 → 文案抽取漏了该页
 * - 中文有、拼音为 0 → ICU 转写出问题（机型/ROM 差异）
 */
internal fun seSearchDump(): String {
    val ctx = b.ai.App.self
    val sb = StringBuilder()
    val pages = b.ai.ui.screen.settings.core.SeTextByPage
    sb.appendLine("索引页数：${pages.size}，文案条数：${pages.values.sumOf { it.size }}")
    //拼音引擎探针：转写「主题」应当得到 zt / zhuti
    val probe = runCatching { b.ai.ui.screen.settings.core.SeSearch.py("主题") }.getOrNull()
    sb.appendLine("拼音引擎：" + if (probe == null) "✗ 不可用" else "✓ 主题=" + probe.full + "/" + probe.head)
    sb.appendLine()
    //样例：中文、全拼、首字母、英文键名各来一条
    for (q in listOf("主题", "zhuti", "zt", "圆角", "yuanjiao", "工作区", "gongzuoqu", "dsh")) {
        val hits = b.ai.ui.screen.settings.core.SeSearch.search(ctx, q, 200)
        val head = hits.take(3).joinToString("；") { it.label + "@" + it.pageId }
        sb.appendLine("「$q」→ ${hits.size} 条" + if (head.isBlank()) "" else "：$head")
    }
    return sb.toString().trim()
}//设置搜索自检

/**
 * 上下文压缩策略自检：把「什么情况下会压」按当前配置算成人话。
 * 条数分支自带 1/4 预算占用下限，用户反馈「才用一点就压」就是对不上这条下限的口径。
 */
internal fun ctxCompactDump(): String {
    val sb = StringBuilder()
    val mode = when (Cfg.ctxMode) {
        Cfg.CTX_MODE_USAGE -> "仅看用量"
        Cfg.CTX_MODE_COUNT -> "仅看条数"
        else -> "多分支（默认）"
    } //模式显示名
    val floor = Cfg.ctxTokenBudget / 4
    sb.appendLine("自动压缩 ctxAuto = ${Cfg.ctxAuto}")
    sb.appendLine("后台压缩 ctxBg = ${Cfg.ctxBg}")
    sb.appendLine("触发方式 ctxMode = $mode（${Cfg.ctxMode}）")
    sb.appendLine("窗口 ctxWin = ${Cfg.ctxWin} token / 阈值 ctxPct = ${Cfg.ctxPct}%")
    sb.appendLine("预算 ctxTokenBudget = ${Cfg.ctxTokenBudget} token")
    sb.appendLine("条数阈值 = " + if (Cfg.ctxCountUnlimited) "无限制" else "${Cfg.ctxMsgCount} 条")
    sb.appendLine("条数范围 = ${Cfg.CTX_COUNT_MIN}~${Cfg.CTX_COUNT_MAX}（最右=无限制）")
    sb.appendLine("保留条数 ctxKeep = ${Cfg.ctxKeep}")
    sb.appendLine()
    sb.appendLine("→用量线：占用超过 ${Cfg.ctxTokenBudget} token（${Cfg.ctxPct}%）才压")
    sb.append("→条数线：")
    when (Cfg.ctxMode) {
        //仅看用量：条数完全不参与，阈值滑杆灰显
        Cfg.CTX_MODE_USAGE -> sb.appendLine("本模式不参与")
        Cfg.CTX_MODE_COUNT -> if (Cfg.ctxCountUnlimited) {
            sb.appendLine("无限制 → 本模式下永不自动压缩，只能手动触发")
        } else {
            sb.appendLine("超过 ${Cfg.ctxMsgCount} 条，且占用过 $floor token（预算 1/4）时压")
        }
        else -> if (Cfg.ctxCountUnlimited) {
            sb.appendLine("无限制 → 条数分支关闭，只按用量线压")
        } else {
            sb.appendLine("超过 ${Cfg.ctxMsgCount} 条，且占用过 $floor token（预算 1/4）时压")
        }
    } //按模式给出条数线口径
    return sb.toString().trim()
}//上下文压缩策略自检

/**
 * ask_user self check: prints the gate rules, then runs the validator over a
 * fixed set of sample answers so a broken mandatory gate is visible without
 * having to trigger a real model question.
 */
internal fun askDump(): String = buildString {
    val sample = listOf(
        b.ai.agent.run.AskQuestion("样例必答题", listOf("A", "B"), multi = false, other = true, must = true),
        b.ai.agent.run.AskQuestion("样选答题", listOf("A", "B"), multi = true, other = true, must = false)
    )
    appendLine("必答校验口径：题目 must=true 且答案为空 → 拦截提交并跳到该题")
    appendLine("答案非空判定：选了选项或填了自定义文本，任一成立即算作答")
    appendLine("多选：multi=true 时选项可叠加，答案用中文顿号拼接回传模型")
    appendLine()
    val cases = listOf(
        "全空" to listOf("", ""),
        "必答已答" to listOf("A", ""),
        "只答选答" to listOf("", "B"),
        "必答仅空格" to listOf("   ", "B")
    )
    cases.forEach { (name, ans) ->
        val v = b.ai.agent.run.AskCheck.check(sample, ans)
        appendLine(
            when (v) {
                is b.ai.agent.run.AskVerdict.Ok -> "✓ $name → 允许提交"
                is b.ai.agent.run.AskVerdict.Missing -> "✗ $name → 拦截，跳到第 ${v.index + 1} 题"
            }
        )
    }
    appendLine()
    val live = b.ai.agent.run.Agent.ask
    if (live == null) {
        append("当前没有待作答的提问")
    } else {
        append("当前挂着 ${live.questions.size} 个问题，必答 ${live.questions.count { it.must }} 个")
    }
}.trim() //提问面板自检

/**
 * Diagram fence self check: runs all four pure parsers over a fixed sample block and
 * prints the parsed shape, so a regression in the story / chart / timeline / flow
 * dialects shows up here instead of only inside a rendered message.
 */
internal fun diagramDump(): String = runCatching {
    buildString {
        val story = """
            # 第一幕
            阿澈：你终于来了。
            （雨声渐大）
            他在门口站住，没有立刻进来。
            ---
            旁白的人：下一幕换个地方。
        """.trimIndent()
        val lines = b.ai.ui.widget.StoryParse.parse(story)
        appendLine("story：${lines.size} 行")
        lines.forEach { l ->
            append("  · ")
            append(
                when (l) {
                    is b.ai.ui.widget.StoryLine.Scene -> "场景(h=${l.level}) ${l.title}"
                    is b.ai.ui.widget.StoryLine.Say -> "对话 ${l.who} → ${l.text}"
                    is b.ai.ui.widget.StoryLine.Aside -> "旁白 ${l.text}"
                    is b.ai.ui.widget.StoryLine.Narration -> "叙述 ${l.text}"
                    b.ai.ui.widget.StoryLine.Break -> "分隔"
                }
            )
            append('\n')
        }
        val chart = """
            # 月活
            type: line
            labels: 一月, 二月, 三月
            安卓: 1200, 1500, 1800
            iOS: 800, 900, 1000
        """.trimIndent()
        val cs = b.ai.ui.widget.ChartParse.chart(chart)
        appendLine(
            "chart：${cs?.kind ?: "解析失败"}，标题=${cs?.title ?: "-"}，" +
                "横轴=${cs?.labels?.joinToString("/") ?: "-"}，" +
                "系列=" + (cs?.series?.joinToString { it.name + "(" + it.values.joinToString(",") + ")" } ?: "-")
        )
        val timeline = """
            # 版本节奏
            2026-11: 上线俄语界面
            2026-12: 图表渲染
            - 2027-01: 待定
        """.trimIndent()
        val ts = b.ai.ui.widget.ChartParse.timeline(timeline)
        appendLine("timeline：${ts?.events?.size ?: 0} 条 → " + (ts?.events?.joinToString { it.at + "=" + it.what } ?: "-"))
        val flow = """
            flowchart TD
            开始 --> 读取文件
            读取文件 --成功--> 渲染
            读取文件 --失败--> 报错
        """.trimIndent()
        val fs = b.ai.ui.widget.ChartParse.flow(flow)
        appendLine("flow：${fs?.nodes?.size ?: 0} 节点 / ${fs?.edges?.size ?: 0} 边")
        fs?.nodes?.forEach { append("  · 节点 ").append(it.id).append(" = ").append(it.text).append('\n') }
        fs?.edges?.forEach { e ->
            append("  · 边 ").append(e.from).append(" → ").append(e.to)
            if (e.label.isNotBlank()) append("（").append(e.label).append("）")
            append('\n')
        }
        append("提示：本页只跑解析层。渲染与导出还要看实际消息里的围栏块。")
    }
}.getOrElse { "图表渲染自检失败：" + (it.message ?: it.javaClass.simpleName) } // diagram parser self check

/**
 * Thinking-off self check: applies every builtin rule with the switch closed and prints the
 * resulting request body keys. A rule whose offValue is empty prints "未下发", which is
 * exactly the shape that used to let a closed switch keep reasoning on the server side.
 */
internal fun thinkOffDump(): String = runCatching {
    buildString {
        val saved = b.ai.core.cfg.app.Cfg.thinkRules
        b.ai.core.cfg.app.Cfg.thinkRules = ""
        val models = listOf(
            "deepseek-chat", "qwen-plus", "glm-4.6", "kimi-k2", "o3-mini", "gpt-5",
            "claude-sonnet-4-5", "gemini-2.5-pro", "grok-4", "doubao-seed-1-6",
            "hunyuan-t1", "ernie-4.5-turbo", "llama-3.3-70b"
        )
        try {
            models.forEach { m ->
                val body = org.json.JSONObject()
                val hit = b.ai.net.api.llm.ThinkRules.apply(body, m, false, 0)
                val keys = body.keys().asSequence().toList()
                val NL = "\n"
                append(m)
                append(" → ").append(if (!hit) "无规则命中" else if (keys.isEmpty()) "未下发" else body.toString())
                append(NL)
            }
        } finally {
            b.ai.core.cfg.app.Cfg.thinkRules = saved
        }
        append("提示：全部都不应出现 enabled / medium / high。")
    }
}.getOrElse { "思考关闭自检失败：" + (it.message ?: it.javaClass.simpleName) } // thinking off self check

/**
 * Tool card preview: three synthetic messages covering the states the card distinguishes.
 * The truncated one carries the real tail a truncating tool appends, so the demo cannot
 * claim a state the production path would not produce.
 */
internal fun toolCardDump(): String = buildString {
    val tool = b.ai.agent.tool.Tools.SHELL
    val cutBody = "\$ printf 'x%.0s' {1..9000}\n" +
        "x".repeat(8000) + "\n…已截断（共 9000 字符）"
    val demo = b.ai.core.model.chat.ChatMsg(
        role = "tool",
        content = cutBody,
        toolCallId = "call_demo_cut",
        toolName = tool,
        toolMs = 1234L,
        truncated = true
    )
    b.ai.ui.screen.chat.dialog.ToolUi.demo = demo
    appendLine("状态判定：" + b.ai.ui.screen.chat.dialog.ToolReport.stateOf(demo))
    appendLine("截断标记：" + demo.truncated + " / marksCut=" +
        b.ai.ui.screen.chat.dialog.ToolReport.marksCut(cutBody))
    appendLine()
    appendLine("即将弹出工具卡片：标题带「截断」琥珀标签，底部两行按钮")
    appendLine("  · 转发日志：报告写入 cache 后拉起系统分享面板")
    appendLine("  · 一键反馈：报告塞进 ToolReport.prefill 并跳到反馈页，全文作为日志附件")
    appendLine()
    appendLine("三个状态口径：失败（红）> 截断（琥珀）> 完成（绿），失败优先")
    append("报告正文字符数：" + b.ai.ui.screen.chat.dialog.ToolReport.text(demo).length)
}.trim() //工具卡片预览

/**
 * Crash card preview: writes a synthetic snapshot and hands it to [CrashUi.demo], so the
 * root overlay renders the very same card a real crash would. The demo snapshot lives in
 * its own folder and is deleted when the card is dismissed, so it never turns into a
 * pending report on the next launch.
 */
internal fun crashDemoDump(): String = buildString {
    val dir = b.ai.core.data.crash.CrashReport.demo()
    if (dir == null) {
        append("合成崩溃快照失败，检查 crash 目录是否可写")
        return@buildString
    }
    b.ai.ui.dialog.CrashUi.demo = dir
    appendLine("已生成合成快照：${dir.name}")
    appendLine("即将弹出「上次崩溃」卡片，可逐个试分享 / 反馈 / 忽略")
    appendLine("忽略或任选一个动作后，演示快照会被删除，不会在下次启动变成待处理")
    appendLine()
    appendLine("真实快照口径：全局未捕获异常写入 crash/<时间戳>/crash.txt，最多保留 ${b.ai.core.data.crash.CrashReport.KEEP} 份")
    append("演示目录：${b.ai.core.data.crash.CrashReport.demoRoot().absolutePath}")
}.trim() //崩溃弹窗预览

/**
 * Real crash trigger: hands the user over to [DevBoom], which throws on its own thread
 * after a short delay so this result text is rendered first. The process dies, the
 * uncaught handler writes the snapshot, and the card shows up on the next launch.
 */
internal fun crashBoomDump(): String {
    b.ai.core.data.crash.DevBoom.trigger()
    return buildString {
        appendLine("已排定崩溃：${b.ai.core.data.crash.DevBoom.DELAY_MS}ms 后进程退出")
        appendLine("异常：IllegalStateException → RuntimeException → ArithmeticException")
        appendLine("退出后重新打开应用，应当弹出「上次崩溃」卡片")
        append("真实快照落在 crash/<时间戳>/crash.txt，最多保留 ${b.ai.core.data.crash.CrashReport.KEEP} 份")
    }.trim()
} //一键崩溃