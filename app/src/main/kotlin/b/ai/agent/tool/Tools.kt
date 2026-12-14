/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:04
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.agent.tool
import b.ai.core.data.backup.Backups
import b.ai.core.data.db.Repo
import b.ai.core.data.log.Logs
import b.ai.core.data.io.Layout
import b.ai.device.shell.root.Root
import b.ai.net.api.llm.text
import b.ai.ui.widget.tap

import b.ai.net.api.llm.LlmClient
import b.ai.net.api.a2a.A2aNode
import b.ai.net.api.a2a.A2aNodes
import b.ai.net.api.a2a.A2aSrv
import b.ai.net.lan.Lan
import b.ai.net.lan.LanCfg
import b.ai.net.lan.Team
import b.ai.core.misc.apk.Apk
import b.ai.core.cfg.app.AgentMode
import b.ai.core.cfg.app.Cfg
import b.ai.native.net.Net
import b.ai.native.script.Dsl
import b.ai.native.script.Js
import b.ai.net.mcp.Mcp
import b.ai.core.media.music.MusicCfg
import b.ai.net.mi.MiAuth
import b.ai.net.mi.MiHome
import b.ai.net.mi.MiStore
import b.ai.net.music.NeteaseLogin
import b.ai.agent.memory.Memory
import b.ai.core.model.chat.Route
import b.ai.core.task.alarm.Schedules
import b.ai.net.search.Search
import b.ai.net.mm.ImageGen
import b.ai.net.mm.Mm
import b.ai.net.mm.MmKind
import b.ai.net.mm.VideoGen
import b.ai.net.mm.VoiceGen
import b.ai.core.cfg.secret.Secret
import b.ai.core.plugin.skill.Providers
import b.ai.core.plugin.skill.SkillFn
import b.ai.core.plugin.skill.SkillPacks
import b.ai.App
import b.ai.agent.flow.Flows
import b.ai.agent.sub.AgentPresets
import b.ai.core.model.chat.FnModel
import b.ai.core.model.chat.WorkMode
import b.ai.device.sys.alarm.Alarms
import b.ai.device.fs.FileOps
import b.ai.device.shell.local.Linux
import b.ai.device.sys.probe.Router
import b.ai.device.shell.local.Shell
import b.ai.device.shell.session.Term
import b.ai.device.shell.root.Shiz
import b.ai.device.fs.Workspace
import b.ai.net.api.a2a.A2A as A2aClient
import b.ai.net.api.a2a.A2aRes
import b.ai.net.search.Bing
import b.ai.net.search.Bocha
import b.ai.net.search.Brave
import b.ai.net.search.GoogleCse
import b.ai.net.search.HtmlEngines
import b.ai.net.search.Rail
import b.ai.net.search.Searxng
import b.ai.net.search.Serper
import b.ai.net.search.Tavily
import org.json.JSONArray
import org.json.JSONObject
import android.util.Log
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class ToolOutcome(val ok: Boolean, val text: String, val route: Route)

/** 工具定义 + 执行分发 */
object Tools {
    const val READ = "read_file"
    const val WRITE = "write_file"
    /** 局部改文件：old 按行定位，缩进与行尾换行自动对齐，命中唯一才替换 */
    const val EDIT = "edit_file"
    const val MAKE_DIR = "make_dir"
    const val DELETE = "delete_file"
    const val SHELL = "exec_shell"
    /** 终端查看 / 输入：命令卡住或要答交互提示时，先看画面再发键，不用重跑整条命令 */
    const val TERM_VIEW = "term_view"
    const val TERM_SEND = "term_send"
    const val LINUX = "linux_shell"
    const val WEB_SEARCH = "web_search"
    const val RAIL = "rail_query"
    const val MEMORY = "memory_save"
    /** 记忆检索：记忆条目多时模型拿不全，靠它按关键词回查 */
    const val MEMORY_READ = "memory_search"
    const val MEMORY_DEL = "memory_delete" //删永久记忆：按 id 删一条；关键词命中多条只列出来，避免一句话删掉一堆
    /** SSH：拆成一整组专用工具（连接 / 列目录 / 读 / 写 / 提权 / 执行 / 下载 / 上传），模型不用再拿 exec 拼 ssh 命令 */
    const val SSH_CONNECT = "ssh_connect"
    const val SSH_LS = "ssh_ls"
    const val SSH_READ = "ssh_read"
    const val SSH_WRITE = "ssh_write"
    const val SSH_SUDO = "ssh_sudo"
    const val SSH_EXEC = "ssh_exec"
    const val SSH_GET = "ssh_get"
    const val SSH_PUT = "ssh_put"
    /** SSH 全家桶：只在装了内置 Ubuntu 后下发 */
    private val SSH_ALL = listOf(SSH_CONNECT, SSH_LS, SSH_READ, SSH_WRITE, SSH_SUDO, SSH_EXEC, SSH_GET, SSH_PUT)
    /** JS：QuickJS 里跑脚本，脚本能用 bai.call 调别的工具，也能 registerTool 注册新工具 */
    const val JS = "js"
    const val ASK = "ask_user"
    /** 取某个技能的完整用法（README），技能函数由技能包动态注册 */
    const val SKILL_READ = "skill_read"

    /** 1.6.0 补齐的文件与系统工具：列目录 / 取信息 / 移动复制 / 压缩解压 / 内容搜索 */
    const val LIST = "list_dir"
    const val INFO = "file_info"
    const val MOVE = "move_path"
    const val ZIP = "zip_op"
    const val GREP = "grep_files"

    /** 重构：建工作区索引（.docs/function.txt 等）、查谁引用了谁、查自己的 imports、生成分步计划 */
    const val REF_SCAN = "refactor_scan"
    const val REF_REFS = "refactor_refs"
    const val REF_DEPS = "refactor_deps"
    const val REF_PLAN = "refactor_plan"

    /** 补位工具：git 版本控制 / todo 跨轮任务清单 / time 时间换算 / cron 定时任务 / diff 文本对比 */
    const val GIT = "git"
    const val TODO = "todo"
    const val TIME = "time"
    const val CRON = "cron"
    const val DIFF = "diff"
    /** Backup snapshots: list / show / restore, so a bad edit is one tool call away from being undone */
    const val BACKUP = "backup"

    /** 剪贴板 / 打开链接 / 分享 / 本地通知与今日通知 / 直发 HTTP */
    const val CLIP = "clipboard"
    const val DEVICE = "device"
    const val OPEN = "open_link"
    const val NOTI = "notification"
    const val HTTP = "http_fetch"
    /** 网络三件套：TCP 测延迟 / 通用 curl / 抓网页正文，走 cpp/net 的原生实现 */
    const val PING = "net_ping"
    const val CURL = "net_curl"
    const val PAGE = "net_page"

    /** APK 逆向：签名证书 / 二进制清单 / 权限与组件 / dex 字符串 / 包内文件 */
    const val APKTOOL = "apk"

    /** 浏览器：内置 WebView 读正文、点链接、填表单，不弹外置浏览器 */
    const val BROWSE = "browser"

    /** 屏幕操作：无障碍侧读控件树 / 截图 / 点击滑动长按输入，走 A11y */
    const val SCREEN = "screen"
    /** 分智能体：一次派多条只读子任务并行跑，主智能体只收结论 */
    const val SUB = "subagent_run"
    /** 工作流：多步顺序跑（每步一个分智能体），能存盘、能定时、失败可重试或跳过 */
    const val FLOW_RUN = "flow_run"
    /** 自动建流：给个目标就让模型拆步骤，并补一条自测步骤，存成可跑的工作流 */
    const val FLOW_AUTO = "flow_auto"
    /** 查聊天记录：按关键词翻历史消息（会话内或全库），避免「上次说过什么」只能靠猜 */
    const val CHAT_SEARCH = "chat_search"
    const val FLOW_SAVE = "flow_save"
    const val FLOW_LIST = "flow_list"
    /** A2A：和别的 A2A 智能体对话（A2A 1.0），本机也能当服务端 */
    const val A2A = "a2a"
    /** 局域网团队协作：发现、配对、把任务派给对端的大模型 */
    const val LAN = "lan"
    /** 米家：台账、局域网扫描、属性读写与动作；控制链路是「局域网优先、云端兜底」 */
    const val MI_DEVICES = "mijia_devices"
    const val MI_SCAN = "mijia_scan"
    const val MI_READ = "mijia_read"
    const val MI_WRITE = "mijia_write"
    const val MI_ACTION = "mijia_action"
    /** 音乐：平台开关与优先级、登录态（cookie 进加密库）、缓存清理 */
    const val MUSIC_PLATS = "music_platforms"
    const val MUSIC_LOGIN = "music_login"
    const val MUSIC_CACHE = "music_cache_clear"
    /** MCP 能力的工具名前缀：mcp_服务_能力 */
    const val MCP = "mcp_"

    /** 多模态生成：生图 / 生视频 / 生语音，只有对应能力绑定了模型档案才下发 */
    const val GEN_IMAGE = "generate_image"
    const val GEN_VIDEO = "generate_video"
    const val GEN_SPEECH = "generate_speech"

    /**工具清单：搜索是可选的技能，只有设置里选了平台才下发；Linux工具只在装了环境后出现；MCP能力按缓存表下发 */
    val all: List<String>
        get() {
            val l = ArrayList<String>()
            l.addAll(listOf(READ, WRITE, EDIT, MAKE_DIR, DELETE, SHELL, TERM_VIEW, TERM_SEND, RAIL, MEMORY, MEMORY_READ, MEMORY_DEL, ASK, SCREEN))
            l.addAll(
                listOf(
                    LIST, INFO, MOVE, ZIP, GREP, CLIP, DEVICE, OPEN, NOTI, HTTP, PING, CURL, PAGE, APKTOOL,
                    BROWSE, SUB, JS,
                    FLOW_RUN, FLOW_SAVE, FLOW_LIST, FLOW_AUTO, CHAT_SEARCH, A2A, LAN,
                    MI_DEVICES, MI_SCAN, MI_READ, MI_WRITE, MI_ACTION,
                    MUSIC_PLATS, MUSIC_LOGIN, MUSIC_CACHE,
                    REF_SCAN, REF_REFS, REF_DEPS, REF_PLAN,
                    GIT, TODO, TIME, CRON, DIFF, BACKUP
                )
            )
            if (Linux.installed()) {
                l.add(LINUX)
                l.addAll(SSH_ALL)
            }
            if (Search.selected != null) l.add(WEB_SEARCH)
            //多模态生成：哪个能力填好了地址与模型名就下发哪个工具，没填的模型看不见，不会瞎调
            if (Mm.conn(MmKind.IMAGE) != null) l.add(GEN_IMAGE)
            if (Mm.conn(MmKind.VIDEO) != null) l.add(GEN_VIDEO)
            if (Mm.conn(MmKind.VOICE) != null) l.add(GEN_SPEECH)
            l.add(SKILL_READ)
            SkillPacks.funcs.forEach { if (it.name !in l) l.add(it.name) }
            Js.tools.forEach { if (it.name !in l) l.add(it.name) }
            l.addAll(Mcp.tools.map { it.full })
            return l
        }

    /** 计划模式禁掉的工具：一切会落地改动或有长期副作用的能力 */
    private val PLAN_OFF = setOf(
        WRITE, EDIT, MAKE_DIR, DELETE, MEMORY, MEMORY_DEL, LINUX, SCREEN, MOVE, ZIP, CLIP, OPEN, NOTI, JS,
        //device flips radios and screen settings on the real machine, so plan mode blocks it
        DEVICE,
        TERM_SEND,
        FLOW_RUN, FLOW_SAVE, FLOW_AUTO, A2A, LAN,
        SSH_CONNECT, SSH_WRITE, SSH_SUDO, SSH_EXEC, SSH_PUT,
        MI_WRITE, MI_ACTION, MUSIC_LOGIN, MUSIC_CACHE,
        //git 会真提交到仓库、cron 会建常驻定时、todo 会改落盘清单，计划模式一律禁掉
        GIT, TODO, CRON,
        //backup restore overwrites files on disk, same weight as write_file, so plan mode blocks it too
        BACKUP
    )

    /** 极简模式只留这五个：文件四件套 + exec_shell */
    private val MIN_SET = setOf(READ, WRITE, MAKE_DIR, DELETE, SHELL)

    /** 计划模式下 exec_shell 里一律判死的写操作片段：只读命令才放过 */
    private val PLAN_WRITE = listOf(
        "rm ", "mv ", "cp ", "touch ", "mkdir ", "rmdir ", "tee ", "chmod ", "chown ", "ln ",
        "sed -i", "truncate ", "dd ", "git commit", "git checkout", "git reset", "git add"
    )

    /** 重定向目标：> /dev/null 与 2>&1 这类只是丢弃输出，不算写文件 */
    private val REDIRECT = Regex("""\d?>>?\s*([^\s;|&]+)""")

    /**
     * 当前生效的运行模式来源。
     * 默认看全局镜像（界面 / 设置页这类非运行态调用）；
     * Agent.inCtx 借用会话上下文期间会把它挂成「本通道快照」，退出还原 ——
     * 这样 A 会话在跑计划模式时，前台切到 B 不会把 A 的工具面一起换成 B 的模式。
     */
    @Volatile
    var modeSrc: () -> AgentMode = { Cfg.agentMode }

    /** 当前生效模式：所有权限判定只认它，别再直接读 Cfg.agentMode */
    fun modeNow(): AgentMode = modeSrc()

    /** 当前模式下这个工具能不能用：下发定义和执行前都过一遍 */
    fun allowed(name: String): Boolean = when (modeNow()) {
        AgentMode.PLAN -> name !in PLAN_OFF
        AgentMode.MINIMAL -> name in MIN_SET
        else -> true
    }

    fun label(name: String): String = when (name) {
        READ -> "读取文件"
        WRITE -> "写入文件"
        EDIT -> "修改文件"
        MAKE_DIR -> "创建目录"
        DELETE -> "删除文件"
        SHELL -> "执行命令"
        TERM_VIEW -> "查看终端内容"
        TERM_SEND -> "向终端输入"
        LINUX -> "Linux 命令"
        WEB_SEARCH -> "联网搜索"
        GEN_IMAGE -> "生成图片"
        GEN_VIDEO -> "生成视频"
        GEN_SPEECH -> "生成语音"
        RAIL -> "火车票查询"
        MEMORY -> "记住这件事"
        MEMORY_READ -> "搜记忆"
        MEMORY_DEL -> "删记忆"
        ASK -> "向用户提问"
        SKILL_READ -> "查技能用法"
        SCREEN -> "操作屏幕"
        LIST -> "列目录"
        INFO -> "看文件信息"
        MOVE -> "移动/复制"
        ZIP -> "压缩/解压"
        GREP -> "搜文件内容"
        CLIP -> "剪贴板"
        DEVICE -> "设备控制"
        OPEN -> "打开/分享"
        NOTI -> "通知"
        HTTP -> "发 HTTP 请求"
        PING -> "测网络延迟"
        CURL -> "发 curl 请求"
        PAGE -> "抓网页正文"
        APKTOOL -> "看安装包"
        BROWSE -> "浏览网页"
        SUB -> "分智能体"
        FLOW_RUN -> "跑工作流"
        FLOW_SAVE -> "保存工作流"
        FLOW_AUTO -> "自动建工作流"
        CHAT_SEARCH -> "查聊天记录"
        FLOW_LIST -> "列工作流"
        A2A -> "A2A 对话"
        SSH_CONNECT -> "SSH 连服务器"
        SSH_LS -> "SSH 列目录"
        SSH_READ -> "SSH 读文件"
        SSH_WRITE -> "SSH 写文件"
        SSH_SUDO -> "SSH 提权执行"
        SSH_EXEC -> "SSH 执行命令"
        SSH_GET -> "SSH 下载"
        SSH_PUT -> "SSH 上传"
        JS -> "JS 脚本"
        REF_SCAN -> "重构·建索引"
        REF_REFS -> "重构·查引用"
        REF_DEPS -> "重构·查依赖"
        REF_PLAN -> "重构·出计划"
        GIT -> "git 版本控制"
        TODO -> "任务清单"
        TIME -> "时间换算"
        CRON -> "定时任务"
        DIFF -> "文本对比"
        BACKUP -> "备份快照"
        else -> SkillPacks.find(name)?.let { "${it.skill}·${it.name}" }
            ?: if (Js.has(name)) "JS·$name" else mcpLabel(name)
    }

    /** MCP 能力的显示名：MCP·服务名·能力名，找不到缓存就原样返回 */
    private fun mcpLabel(name: String): String {
        if (!name.startsWith(MCP)) return name
        val t = Mcp.findTool(name) ?: return name
        return "MCP·" + t.server + "·" + t.name
    } //MCP 显示名

    /** 高危标记：删除与任意命令执行；MCP 里凡是能跑命令的也按高危算 */
    fun isHighRisk(name: String): Boolean = isHighRisk(name, null)

    /**
     * High risk judgement with the call arguments at hand.
     *
     * device is one tool with many actions, so the risk lives on the action, not on
     * the tool name: opening the mobile data radio can burn the user's data plan,
     * while torch or volume are instantly reversible.
     */
    fun isHighRisk(name: String, args: JSONObject?): Boolean {
        if (name == DEVICE) {
            return b.ai.device.sys.hw.Hw.highRisk(args?.optString("action").orEmpty())
        }
        if (name == DELETE || name == SHELL || name == LINUX || name == JS) return true
        //SSH 里只有会改远端或跑任意命令的算高危，ls / read / get 是只读，不必每次弹确认
        if (name == SSH_SUDO || name == SSH_EXEC || name == SSH_WRITE || name == SSH_PUT) return true
        //米家写属性 / 调动作会真动设备，清缓存会删文件，都按高危算
        if (name == MI_WRITE || name == MI_ACTION || name == MUSIC_CACHE) return true
        //git 会把改动真写进仓库、cron 会建常驻定时、todo 会改落盘清单，都按高危算
        if (name == GIT || name == CRON || name == TODO) return true
        //backup restore overwrites the file on disk, so it asks for confirmation like write_file
        if (name == BACKUP) return true
        if (Js.has(name)) return true
        if (!name.startsWith(MCP)) return false
        val t = Mcp.findTool(name) ?: return true
        val n = t.name.lowercase()
        return HIGH_WORDS.any { n.contains(it) }
    } //高危判定

    private val HIGH_WORDS = listOf("run", "shell", "exec", "cmd", "command", "terminal", "install", "kill")

    internal fun ToolOutcome.governed(): ToolOutcome {
        if (!Dsl.ready) return this
        //0 = max：不限，原样放行；否则按 token 预算折算字符（1 token ≈ 1.8 字符）
        val tok = Cfg.toolBudgetTokens
        if (tok <= 0) return this
        val cap = if (tok >= Int.MAX_VALUE / 18) Int.MAX_VALUE else tok * 18 / 10
        //govern 自身已做异常兜底，任何失败都原样放行，绝不让工具结果治理打断工具执行
        val r = Dsl.govern(text, cap)
        if (!r.startsWith("OK\n")) return this
        return ToolOutcome(ok, r.substring(3), route)
    } //工具结果治理：超预算直接截止，只保留头部

    private fun str(desc: String) = JSONObject().put("type", "string").put("description", desc)

    private fun num(desc: String) = JSONObject().put("type", "integer").put("description", desc)

    /** 组一份参数表：properties 手给，required 显式列（SSH 那组每个工具的必填项都不一样） */
    private fun toolIn(props: JSONObject, vararg required: String): JSONObject {
        val arr = JSONArray()
        required.forEach { arr.put(it) }
        return JSONObject().put("type", "object").put("properties", props).put("required", arr)
    } //组参数表

    private fun params(vararg props: Pair<String, JSONObject>): JSONObject {
        val properties = JSONObject()
        val required = JSONArray()
        props.forEach { (k, v) ->
            properties.put(k, v)
            required.put(k)
        }
        return JSONObject().put("type", "object").put("properties", properties).put("required", required)
    }

    private fun fn(name: String, desc: String, parameters: JSONObject): JSONObject =
        JSONObject().put("type", "function").put(
            "function",
            JSONObject().put("name", name).put("description", desc).put("parameters", parameters)
        )

    fun definitions(): JSONArray {
        val arr = JSONArray()
        arr.put(
            fn(
                READ,
                "读取文件内容，按行分页并带行号与总行数；路径是目录时返回目录列表。" +
                    "行号可直接喂给 edit_file 的 line 参数；文件很大就一页页翻，别一次要几千行。" +
                    "想直接取某一段用 from/to（绝对行号，优先于 page）；行特别长（压缩后的 js、单行 json）" +
                    "用 width 限制单行字符数，免得一行就吃掉整个窗口。mode=outline 只列结构" +
                    "（类 / 函数 / 接口 / 结构体声明行，带行号），不返回正文，摸大文件骨架时用它。",
                JSONObject().put("type", "object").put(
                    "properties",
                    JSONObject()
                        .put("path", str("绝对路径"))
                        .put("page", JSONObject().put("type", "integer").put("description", "第几页，从 1 开始，默认 1"))
                        .put("lines", JSONObject().put("type", "integer").put("description", "每页多少行，默认 400，上限 2000"))
                        .put("from", JSONObject().put("type", "integer").put("description", "从第几行开始读（绝对行号）；给了它 page 就失效"))
                        .put("to", JSONObject().put("type", "integer").put("description", "读到第几行（含）；不给则取 from+lines-1"))
                        .put("width", JSONObject().put("type", "integer").put("description", "单行最多返回多少字符，0=不限，默认 0；超长行会截断并注明原长度"))
                        .put("mode", str("留空=读正文；outline=只列结构声明（类 / 函数 / 接口），大文件先看骨架"))
                ).put("required", JSONArray().put("path"))
            )
        )
        arr.put(
            fn(
                WRITE,
                "新建文本文件并写入内容（父目录自动创建）。默认只新建：目标已存在会直接报错、不会覆盖——" +
                    "只改几行用 edit_file 保留原内容；确实要整篇重写就带 append=true（目录会被拒）。" +
                    "append=true 且目标已存在时，内容追加到文件末尾，原内容不动。",
                JSONObject().put("type", "object").put(
                    "properties",
                    JSONObject()
                        .put("path", str("绝对路径"))
                        .put("content", str("要写入的文本"))
                        .put(
                            "append",
                            JSONObject().put("type", "boolean")
                                .put("description", "false（默认）=只新建，已存在则报错；true=追加到已存在文件末尾")
                        )
                ).put("required", JSONArray().put("path").put("content"))
            )
        )
        //局部改：模型最爱大段重写整个文件，这里给它一条只改几行的路
        arr.put(
            fn(
                EDIT,
                "局部修改文件，两种用法。①默认 replace：把 old 这段原文换成 new，old 按行匹配、缩进和行尾空白" +
                    "自动忽略，其余字符必须与文件里完全一致，命中多处会报错。②mode=insert / delete：按行号插入或删除，" +
                    "line 直接抄 read_file 结果里的行号；insert 用 text 给新代码、pos 决定插在该行后还是前，" +
                    "delete 用 count 说明删几行。插入行的缩进会自动对齐到锚点行，不用自己补。" +
                    "改几行就用它，别整篇 write_file。",
                JSONObject().put("type", "object").put(
                    "properties",
                    JSONObject()
                        .put("path", str("绝对路径"))
                        .put("old", str("replace：文件里现在这几行的原文，原样抄，可以只抄正文不管缩进"))
                        .put("new", str("replace：替换后的新代码，缩进不用自己补，靠前面对齐"))
                        .put("mode", str("留空=replace；insert=按行号插入；delete=按行号删除"))
                        .put(
                            "line",
                            JSONObject().put("type", "integer")
                                .put("description", "insert / delete 的行号，从 1 开始；insert 时 line=0 表示插到文件最前面")
                        )
                        .put("count", JSONObject().put("type", "integer").put("description", "delete：删几行，默认 1"))
                        .put("pos", str("insert：after（默认，插在该行后面）或 before（插在该行前面）"))
                        .put("text", str("insert：要插入的代码"))
                ).put("required", JSONArray().put("path"))
            )
        )
        arr.put(fn(DELETE, "删除文件或目录（目录递归删除）。", params("path" to str("绝对路径"))))
        arr.put(fn(MAKE_DIR, "创建目录（递归建父级），已存在不算失败。", params("path" to str("绝对路径"))))
        arr.put(
            fn(
                SHELL, "执行 shell 命令，返回 stdout 与 stderr 合并后的输出。解压、安装、逆向等都用它拼命令完成。",
                toolIn(
                    JSONObject()
                        .put("command", str("要执行的完整 shell 命令"))
                        .put(
                            "session", str(
                                "会话名。不填 = 一次性执行，跑完进程就退。填了就在常驻会话里跑：" +
                                    "同名会话共用 cwd 与环境变量（cd、export 跨调用保持），不同名各自独立，最多 6 个"
                            )
                        )
                        .put("path", str("本次命令的工作目录，如 /sdcard/Download。填了会先 cd 过去；不填用当前工作区"))
                        .put(
                            "keys", str(
                                "功能键，配合 session 用，传了就不执行 command：" +
                                    "ctrl-c 打断会话里正在跑的命令、ctrl-d 写 EOF、enter 回车"
                            )
                        )
                        .put("timeout", num("超时秒数，默认 120，范围 5-1800；跑构建、apt install 这类慢命令要给足"))
                        .put("env", str("额外环境变量，每行一个 K=V，拼成 export 前缀只对本次命令生效"))
                        .put("stdin", str("喂给命令的标准输入（回答 read / 交互脚本用），会先落临时文件再重定向进去")),
                    "command"
                )
            )
        )
        //终端查看 / 输入：排障用。命令卡住、看不到进度时先 view 看回显，再 send 发键（如分页器 q）
        arr.put(
            fn(
                TERM_VIEW,
                "查看某个终端会话最近的回显画面（最后若干行）。命令长时间没输出、怀疑卡住时先调用它看清当前状态，" +
                    "再决定发什么键或用 keys=ctrl-c 结束，避免盲目打断。",
                toolIn(
                    JSONObject().put("session", str("会话名，和 exec_shell 用的是同一套；不填=main"))
                        .put("tail", num("返回最后多少行，默认 80，最多 800"))
                )
            )
        )
        arr.put(
            fn(
                TERM_SEND,
                "向终端会话的 stdin 写文本：回答 y/n 确认、给分页器（less/more）发 q、在 REPL 里敲内容等。" +
                    "配合 term_view 用：先 view 看画面，再 send 对应输入。",
                toolIn(
                    JSONObject().put("session", str("会话名，和 exec_shell 用的是同一套；不填=main"))
                        .put("text", str("要写入的文本，例如 q、y、help"))
                        .put(
                            "enter",
                            JSONObject().put("type", "boolean").put("description", "写完是否补一个回车，默认 false")
                        ),
                    "text"
                )
            )
        )
        //12306：余票 / 中转 / 经停三个动作合成一个工具，参数多但少一个工具就少一轮误选
        val railProps = JSONObject()
            .put("action", str("tickets 查余票（默认）；transfer 查中转；route 查某车次经停站"))
            .put("from", str("出发站或城市中文名，如 杭州、上海虹桥、北京"))
            .put("to", str("到达站或城市中文名"))
            .put("date", str("出发日期 yyyy-MM-dd，只能查今天起 15 天内"))
            .put("middle", str("仅 transfer：中转城市中文名，如 南京、武汉"))
            .put("type", str("车次类型筛选，可组合：G D Z T K，不填=全部"))
            .put("sort", str("排序：start 出发时间（默认）、arrive 到达时间、duration 历时"))
            .put("limit", JSONObject().put("type", "integer").put("description", "显示条数，默认 10，最多 40"))
            .put("train_no", str("仅 route：12306 内部车次号，形如 650000K52806，从 tickets 结果的 no= 取"))
        arr.put(
            fn(
                RAIL,
                "查 12306 余票、中转组合与车次经停站。车次、时刻、余票一律用它，不要凭记忆编。" +
                    "用户说「明天、后天」先换算成 yyyy-MM-dd。",
                JSONObject().put("type", "object").put("properties", railProps)
                    .put("required", JSONArray().put("action").put("from").put("to").put("date"))
            )
        )
        //内置 Linux：装好环境才下发，命令在 proot 里的 Ubuntu 跑
        if (Linux.installed()) {
            arr.put(
                fn(
                    LINUX,
                    "在应用自带的 Ubuntu 24.04（proot）里执行命令，返回输出。" +
                        "apt 装依赖、编译、跑脚本都用它；宿主 Android 的命令仍用 exec_shell。",
                    params("command" to str("要执行的 Ubuntu shell 命令"))
                )
            )
        }
        //搜索技能：只有用户选了平台才把 web_search 交给模型
        val provider = Search.selected
        if (provider != null) {
            //参数做成可选：query 必填，其余走默认值，省得模型每次都堆一堆字段
            val webProps = JSONObject()
                .put(
                    "action",
                    str("search（默认）搜网页 / extract 抓指定网址正文 / crawl 顺链接爬站 / download 把文件下到本机")
                )
                .put("query", str("action=search：搜索词，越具体越好"))
                .put("max_results", JSONObject().put("type", "integer").put("description", "action=search：返回条数，1-10，默认 5；action=crawl：最多抓几页，默认 10"))
                .put("topic", str("action=search：general 或 news，默认 general"))
                .put("days", JSONObject().put("type", "integer").put("description", "action=search：news 时限定最近多少天"))
                .put("search_depth", str("basic 或 advanced，默认 basic"))
                .put("urls", str("action=extract：要正文的网址，多个用换行或逗号分隔，最多 20 个"))
                .put("url", str("action=crawl 的起始网址；action=download 的文件地址"))
                .put("max_depth", JSONObject().put("type", "integer").put("description", "action=crawl：往下爬几层，1-5，默认 1"))
                .put("max_chars", JSONObject().put("type", "integer").put("description", "action=extract/crawl：每页正文最多返回多少字，默认 4000"))
                .put("out", str("action=download：保存到本机的绝对路径；留空则存到工作区 downloads/ 下"))
            arr.put(
                fn(
                    WEB_SEARCH,
                    "联网搜索与抓取（${provider.label}）。action：search 查最新信息，返回标题/链接/摘要；" +
                        "extract 抓一组网址的正文（只读文章/文档用它，最快）；crawl 从起始网址顺链接爬整站；" +
                        "download 把文件（zip/apk/pdf/图片）下载到本机。需要最新信息、查资料、确认事实时用它，车次时刻之类不要凭记忆编。",
                    JSONObject().put("type", "object").put("properties", webProps)
                        .put("required", JSONArray())
                )
            )
        }
        //多模态生成：三个能力各自独立下发，描述里写清「什么时候该用」，避免模型把生图当聊天
        arr.put(
            fn(
                GEN_IMAGE,
                "文生图：按文字描述生成图片，生成完把图片保存到本机工作区并返回路径。用户说「画一张」「生成图片/插画/海报/头像」时用它。",
                JSONObject().put("type", "object").put(
                    "properties",
                    JSONObject()
                        .put("prompt", str("画面描述，越具体越好（主体、风格、光线、构图）"))
                        .put("size", str("尺寸，如 1024x1024 / 1024x1536；留空用设置页里的比例与清晰度"))
                        .put("n", JSONObject().put("type", "integer").put("description", "生成张数 1-4，默认 1"))
                ).put("required", JSONArray().put("prompt"))
            )
        )
        arr.put(
            fn(
                GEN_VIDEO,
                "文生视频：按文字描述生成短视频，保存到本机工作区并返回路径。用户说「生成一段视频/动图短片」时用它；异步任务较慢，会有几十秒到几分钟。",
                JSONObject().put("type", "object").put(
                    "properties",
                    JSONObject()
                        .put("prompt", str("镜头描述：主体、动作、运镜、风格"))
                        .put("size", str("分辨率，如 1280x720；留空用厂商默认"))
                        .put("seconds", JSONObject().put("type", "integer").put("description", "时长秒数，0=厂商默认"))
                ).put("required", JSONArray().put("prompt"))
            )
        )
        arr.put(
            fn(
                GEN_SPEECH,
                "文本转语音：把一段文字合成语音文件并保存到本机。用户说「读出来/生成配音/转成语音」时用它。",
                JSONObject().put("type", "object").put(
                    "properties",
                    JSONObject()
                        .put("text", str("要朗读的文字"))
                        .put("voice", str("音色 id（如 alloy / longxiaochun_v2 / male-qn-qingse），留空用厂商默认"))
                        .put("format", str("输出格式 mp3 / wav / opus，默认 mp3"))
                ).put("required", JSONArray().put("text"))
            )
        )
        //永久记忆：模型自己判断哪些值得长期记住
        arr.put(
            fn(
                MEMORY,
                "把值得长期记住的事实、结论或用户偏好存进永久记忆。用户删掉之前，它每轮都会随系统提示生效；普通寒暄、临时信息不要存。",
                JSONObject().put("type", "object").put(
                    "properties",
                    JSONObject().put(
                        "text",
                        str("要记住的一句话，写成能独立看懂的陈述句")
                    )
                ).put("required", JSONArray().put("text"))
            )
        )
        //向用户提问：模型自己决定问什么、给哪些选项，UI 分页展示，可多选 + 自定义填写
        val qItem = JSONObject()
            .put("type", "object")
            .put(
                "properties",
                JSONObject()
                    .put("q", str("问题正文，一句话说清要选什么"))
                    .put(
                        "options",
                        JSONObject().put("type", "array").put("description", "可选项，2-4 个，短句，不要带 A/B 前缀")
                            .put("items", JSONObject().put("type", "string"))
                    )
                    .put("multi", JSONObject().put("type", "boolean").put("description", "是否可多选，默认 false"))
                    .put("other", JSONObject().put("type", "boolean").put("description", "末尾是否给「自己填写」，默认 true"))
                    .put(
                        "must",
                        JSONObject().put("type", "boolean")
                            .put("description", "是否必答，默认 false。必答题用户不答就无法提交，只在确实缺它就没法继续时才置 true")
                    )
            )
            .put("required", JSONArray().put("q").put("options"))
        arr.put(
            fn(
                ASK,
                "向用户提问以便确认细节。一次可以问多个问题，界面会按页展示（‹ 1/3 ›），每题列出可选项，" +
                    "用户还能自己填写。信息不足时先问，不要靠猜。",
                JSONObject().put("type", "object")
                    .put("properties", JSONObject().put("questions", JSONObject().put("type", "array")
                        .put("description", "要问的问题，1-6 个").put("items", qItem)))
                    .put("required", JSONArray().put("questions"))
            )
        )
        //永久记忆：按关键词回查
        arr.put(
            fn(
                MEMORY_READ,
                "在永久记忆里按关键词检索，返回命中的记忆条目（带 id）与总条数。记忆条数多时不一定全在提示里，" +
                    "遇到像是以前告诉过你的事（地址、密码、偏好、结论）但当前上下文没有，先用它查一次，别直接问用户、也别猜。" +
                    "查询用短关键词效果最好，可以空格分隔多个词。",
                JSONObject().put("type", "object").put(
                    "properties",
                    JSONObject()
                        .put("query", str("关键词，空格分隔多个，例如「服务器 密码」"))
                        .put("limit", JSONObject().put("type", "integer").put("description", "最多返回几条，默认 20，上限 50"))
                ).put("required", JSONArray().put("query"))
            )
        )
        //永久记忆：删除。命中多条一律不直接删，先列候选让模型按 id 逐条删
        arr.put(
            fn(
                MEMORY_DEL,
                "删除永久记忆。传 id 删指定一条（id 从 memory_search 结果里拿）；只传 query 时，" +
                    "命中唯一一条才直接删，命中多条会把候选列出来，需要你再按 id 逐条删。" +
                    "动手前先跟用户确认要删哪条，删完把删掉的内容告诉用户。",
                //id 与 query 至少给一个，所以这里不用 params（它会两个都标必填）
                toolIn(
                    JSONObject()
                        .put("id", num("要删的记忆 id"))
                        .put("query", str("按关键词找要删的记忆，只在能唯一定位时才删"))
                )
            )
        )
        //JS：QuickJS 脚本，能调工具也能注册工具，能力等于任意代码执行，归高危
        arr.put(
            fn(
                JS,
                "在内置 QuickJS 里执行一段 JS（ES2023，没有 Node 的文件系统 / 网络模块）。脚本里可用：" +
                    "console.log / print 输出、bai.call(工具名, 参数对象) 同步调用任意工具并拿到它的输出（形如 \"OK\\n...\"）、" +
                    "registerTool({name, description, parameters, run}) 注册新工具。适合循环、JSON 变换、批量拼命令这类 shell 写起来别扭的活。",
                params(
                    "script" to str("要执行的 JS 源码"),
                    "timeout" to JSONObject().put("type", "integer")
                        .put("description", "超时毫秒，默认 15000，最多 300000")
                )
            )
        )
        //SSH：拆成一整组专用工具，模型不用再拿 exec 拼 ssh 命令；远端路径一律由工具侧做单引号转义
        arr.put(
            fn(
                SSH_CONNECT,
                "连服务器（只需配一次）：保存 host / user / pass / port 并当场自检。内置 Ubuntu 缺 openssh-client 会自动补装，" +
                    "不需要重装环境。换服务器或改密码时再调一次。",
                toolIn(
                    JSONObject()
                        .put("host", str("服务器地址或域名，例如 1.2.3.4"))
                        .put("port", JSONObject().put("type", "integer").put("description", "端口，默认 22"))
                        .put("user", str("登录用户名"))
                        .put("pass", str("登录密码")),
                    "host", "user", "pass"
                )
            )
        )
        arr.put(
            fn(
                SSH_LS,
                "列出服务器上的目录：默认长格式（含隐藏文件、权限、大小）。想看多层结构就把 depth 设 2~4。" +
                    "远端路径由工具自己加引号，不用你手动转义。",
                toolIn(
                    JSONObject()
                        .put("path", str("远端目录，例如 /www/wwwroot"))
                        .put("depth", JSONObject().put("type", "integer").put("description", "递归层数，默认 1 只列本层")),
                    "path"
                )
            )
        )
        arr.put(
            fn(
                SSH_READ,
                "读服务器上的文本文件（单次上限 4MB）。大文件或二进制改用 ssh_get 下载。",
                toolIn(
                    JSONObject()
                        .put("path", str("远端文件路径"))
                        .put("max_lines", JSONObject().put("type", "integer").put("description", "只返回前 N 行，0（默认）＝全文")),
                    "path"
                )
            )
        )
        arr.put(
            fn(
                SSH_WRITE,
                "把整段文本写到服务器上的文件（父目录自动创建，已存在则覆盖）。",
                toolIn(
                    JSONObject()
                        .put("path", str("远端文件路径"))
                        .put("content", str("要写入的完整文本，可以传空字符串建空文件")),
                    "path", "content"
                )
            )
        )
        arr.put(
            fn(
                SSH_SUDO,
                "以 root（sudo）身份在服务器上执行一条命令：改 nginx / systemctl / apt / 写 /etc 这类系统位置都用它，" +
                    "不要用 ssh_exec 自己拼 sudo。密码由工具喂给 sudo -S，不用也不许写进命令里（写了会泄露到远端 ps）。",
                toolIn(
                    JSONObject()
                        .put("command", str("要执行的命令，例如 systemctl restart nginx 或 nginx -t"))
                        .put("timeout", JSONObject().put("type", "integer").put("description", "超时秒数，默认 180")),
                    "command"
                )
            )
        )
        arr.put(
            fn(
                SSH_EXEC,
                "以登录用户在服务器上执行一条命令，只用于没有专用工具的场景（看进程、看磁盘、跑脚本）。" +
                    "列目录用 ssh_ls、读文件用 ssh_read、写文件用 ssh_write、要 root 用 ssh_sudo、下载上传用 ssh_get / ssh_put。" +
                    "命令原样交给远端 sh，路径自己加引号。",
                toolIn(
                    JSONObject()
                        .put("command", str("远端命令，例如 df -h 或 ps aux | head -20"))
                        .put("timeout", JSONObject().put("type", "integer").put("description", "超时秒数，默认 180")),
                    "command"
                )
            )
        )
        arr.put(
            fn(
                SSH_GET,
                "从服务器下载文件到本机（本机就是这台手机，local 要给手机上的绝对路径）。",
                toolIn(
                    JSONObject()
                        .put("path", str("服务器上的文件路径"))
                        .put("local", str("本机绝对路径，例如 /sdcard/baicode/dl/x.tar.gz")),
                    "path", "local"
                )
            )
        )
        arr.put(
            fn(
                SSH_PUT,
                "把本机文件上传到服务器（远端父目录自动创建）。",
                toolIn(
                    JSONObject()
                        .put("local", str("本机绝对路径"))
                        .put("path", str("服务器上的目标路径")),
                    "local", "path"
                )
            )
        )
        //屏幕操作：无障碍侧控制，动作合进一个工具，按 action 取参数
        arr.put(
            fn(
                SCREEN,
                "操作当前手机屏幕（无障碍）。先用 see/tree 看清界面再动手：tree 给控件树与坐标，see 额外存一张截图。" +
                    "动作：tap 点坐标、long 长按、swipe 滑动、text 往焦点输入框打字、key 系统键(back/home/recents/notifications/quick)、" +
                    "launch 按包名启动 App、apps 列出可启动的 App。没开无障碍会失败并提示用户去开。" +
                    "多步操作（连着几下点击/输入/滑动）第一步先 action=start 让顶部胶囊常驻，全部做完最后一步 action=quiet 收起，" +
                    "中间每步不用再管胶囊。",
                JSONObject().put("type", "object").put(
                    "properties",
                    JSONObject()
                        .put(
                            "action",
                            str(
                                "see 控件树+截图(默认) / tree / shot / tap / long / swipe / text / key / launch / apps / " +
                                    "start 胶囊常驻 / quiet 收起胶囊"
                            )
                        )
                        .put("x", JSONObject().put("type", "integer").put("description", "tap/long/swipe 起点 x"))
                        .put("y", JSONObject().put("type", "integer").put("description", "tap/long/swipe 起点 y"))
                        .put("x2", JSONObject().put("type", "integer").put("description", "swipe 终点 x"))
                        .put("y2", JSONObject().put("type", "integer").put("description", "swipe 终点 y"))
                        .put("dur", JSONObject().put("type", "integer").put("description", "长按 / 滑动时长毫秒"))
                        .put("text", str("text 动作要输入的文字；start 时可给一句「正在做什么」，会显示在胶囊上"))
                        .put("key", str("key 动作：back / home / recents / notifications / quick"))
                        .put("app", str("launch 用包名；不确定就先 action=apps"))
                        .put(
                            "all",
                            JSONObject().put("type", "boolean").put(
                                "description",
                                "tree / see 时是否连没有文字的空壳容器一起输出，默认 false；默认读不到控件时也会自动附一份诊断输出"
                            )
                        )
                ).put("required", JSONArray().put("action"))
            )
        )
        //1.6.0 补齐的文件与系统工具：参数化动作合并到一个工具里，少一个工具就少一次误选
        arr.put(
            fn(
                LIST,
                "列目录（比 read_file 读目录更清楚）：带类型、体积、修改时间。recurse=true 递归到 6 层，" +
                    "depth 可直接指定层数（1-8）；match 按文件名过滤（*.kt 通配或关键字）；" +
                    "summarize=true 让总结模型归纳这批文件是什么、先看哪几个。",
                JSONObject().put("type", "object").put(
                    "properties",
                    JSONObject()
                        .put("path", str("目录绝对路径"))
                        .put("recurse", JSONObject().put("type", "boolean").put("description", "是否递归，默认 false"))
                        .put("depth", JSONObject().put("type", "integer").put("description", "递归层数 1-8；给了它 recurse 就不起作用，默认 -1=按 recurse 走"))
                        .put("limit", JSONObject().put("type", "integer").put("description", "最多列多少项，默认 200"))
                        .put("match", str("按文件名过滤：*.kt 这类通配，或普通关键字（忽略大小写），留空=全部"))
                        .put(
                            "summarize",
                            JSONObject().put("type", "boolean")
                                .put("description", "true 时把结果交给总结模型归纳，默认 false")
                        )
                ).put("required", JSONArray().put("path"))
            )
        )
        arr.put(
            fn(
                INFO, "看文件或目录的信息：体积、修改时间、图片尺寸、md5 与 sha256（20MB 内）。",
                params("path" to str("绝对路径"))
            )
        )
        arr.put(
            fn(
                MOVE, "移动文件或目录；copy=true 改成复制。跨通道（root / Shizuku / 零宽）会自动选路。",
                JSONObject().put("type", "object").put(
                    "properties",
                    JSONObject()
                        .put("from", str("源路径"))
                        .put("to", str("目标路径"))
                        .put("copy", JSONObject().put("type", "boolean").put("description", "true=复制，默认 false=移动"))
                ).put("required", JSONArray().put("from").put("to"))
            )
        )
        arr.put(
            fn(
                ZIP, "压缩或解压 zip：action=zip 把 paths 打包（英文逗号分隔多个路径）；action=unzip 解压到 to。",
                JSONObject().put("type", "object").put(
                    "properties",
                    JSONObject()
                        .put("action", str("zip（默认）或 unzip"))
                        .put("paths", str("仅 zip：要打包的路径，英文逗号分隔"))
                        .put("path", str("仅 unzip：zip 文件路径"))
                        .put("out", str("仅 zip：压缩包输出路径"))
                        .put("to", str("仅 unzip：解压目标目录，留空则解到压缩包同名的文件夹"))
                ).put("required", JSONArray().put("action"))
            )
        )
        arr.put(
            fn(
                GREP, "在文件或整个目录里按内容搜（正则），输出 路径:行号: 内容；跳过二进制与超 2MB 的文件。" +
                    "recurse=false 只搜该目录直属文件；context=N 每条命中带 N 行上下文；offset 跳过前 N 条用于翻页；" +
                    "summarize=true 让总结模型归纳命中集中在哪、下一步看哪几行。",
                JSONObject().put("type", "object").put(
                    "properties",
                    JSONObject()
                        .put("path", str("文件或目录的绝对路径"))
                        .put("pattern", str("正则表达式"))
                        .put("ext", str("只搜这些扩展名，英文逗号分隔，留空=全部"))
                        .put("max", JSONObject().put("type", "integer").put("description", "最多命中多少条，默认 60"))
                        .put("ignore_case", JSONObject().put("type", "boolean").put("description", "是否忽略大小写，默认 true"))
                        .put("recurse", JSONObject().put("type", "boolean").put("description", "目录是否往下递归，默认 true"))
                        .put("context", JSONObject().put("type", "integer").put("description", "每条命中带几行上下文，0-10，默认 0（只给命中行）"))
                        .put("offset", JSONObject().put("type", "integer").put("description", "跳过前多少条命中再返回（翻页用）；结果尾部提示还有后续时带上它"))
                        .put(
                            "summarize",
                            JSONObject().put("type", "boolean")
                                .put("description", "true 时把命中结果交给总结模型归纳，默认 false")
                        )
                ).put("required", JSONArray().put("path").put("pattern"))
            )
        )
        arr.put(
            fn(
                CLIP, "读写剪贴板：action=get 读当前剪贴板文本；action=set 把 text 写进剪贴板。",
                JSONObject().put("type", "object").put(
                    "properties",
                    JSONObject()
                        .put("action", str("get（默认）或 set"))
                        .put("text", str("仅 set：要复制进剪贴板的文字"))
                ).put("required", JSONArray().put("action"))
            )
        )
        arr.put(
            fn(
                DEVICE,
                "控制本机硬件与系统开关：手电筒、WiFi、移动数据、定位、蓝牙、飞行模式、WiFi 热点、NFC、" +
                    "自动旋转 / 方向锁、亮度、音量与铃声模式、系统闹钟与倒计时、系统日程。用 action 选具体动作，其余参数按动作给。\n" +
                    "可用 action：torch_on / torch_off / torch_state（手电筒，可带 strength 1..5）；" +
                    "wifi_on / wifi_off / wifi_state（需要 root 或 Shizuku）；" +
                    "data_on / data_off / data_state（移动数据，会消耗流量，属高危）；" +
                    "loc_on / loc_off / loc_state（系统定位总开关，走 location_mode，需要 root 或 Shizuku）；" +
                    "bt_on / bt_off / bt_state（蓝牙开关，读 global.bluetooth_on）；" +
                    "air_on / air_off / air_state（飞行模式，会切断全部无线连接，属高危）；" +
                    "spot_on（带 ssid 与可选 password，password 少于 8 位会被拒）/ spot_off / spot_state（WiFi 热点）；" +
                    "nfc_state / nfc_open（NFC 只能查状态和跳系统设置页，本机无 NFC 时会明确报能力缺失）；" +
                    "rotate_auto（带 enable，默认开）/ rotate_lock（带 degrees：0 / 90 / 180 / 270）/ rotate_state；" +
                    "bright（带 percent 0..100）/ bright_auto（带 enable）/ bright_state；" +
                    "volume（带 stream：music / ring / alarm / notification / call / system，与 percent 0..100）/" +
                    "volume_state / ringer（带 mode：silent / vibrate / normal）；" +
                    "alarm（hour / minute / days 数组 1..7、label、skip_ui）/ timer（seconds 最长 86400、label）/" +
                    "clock_open；calendar（title / begin 毫秒时间戳 / end 或 minutes / all_day / rrule / " +
                    "description / location / remind_minutes）/ calendar_open（带 day）。\n" +
                    "失败时会返回带「设备 / 路径 / 原因 / 建议」的日志，先读日志再决定下一步，不要原样重试。",
                JSONObject().put("type", "object").put(
                    "properties",
                    JSONObject()
                        .put("action", str("要执行的动作，见工具说明里的清单"))
                        .put("strength", JSONObject().put("type", "integer").put("description", "torch_on：亮度档 1..5，不填用系统默认"))
                        .put("enable", JSONObject().put("type", "boolean").put("description", "rotate_auto / bright_auto：true 开、false 关，不填按开处理"))
                        .put("degrees", JSONObject().put("type", "integer").put("description", "rotate_lock：0 / 90 / 180 / 270"))
                        .put("percent", JSONObject().put("type", "integer").put("description", "bright / volume：0..100"))
                        .put("stream", str("volume：music（默认）/ ring / alarm / notification / call / system"))
                        .put("ssid", str("spot_on：热点名称，留空用 Baicodex"))
                        .put("password", str("spot_on：热点密码；留空开开放热点，填写则至少 8 位（wpa2）"))
                        .put("mode", str("ringer：silent / vibrate / normal"))
                        .put("hour", JSONObject().put("type", "integer").put("description", "alarm：小时 0..23"))
                        .put("minute", JSONObject().put("type", "integer").put("description", "alarm：分钟 0..59"))
                        .put("days", JSONObject().put("type", "array").put("description", "alarm：重复的星期，1=周一…7=周日；不填表示只响一次")
                            .put("items", JSONObject().put("type", "integer")))
                        .put("seconds", JSONObject().put("type", "integer").put("description", "timer：倒计时秒数，1..86400"))
                        .put("label", str("alarm / timer：显示在闹钟上的文字"))
                        .put("skip_ui", JSONObject().put("type", "boolean").put("description", "alarm / timer：true（默认）直接写入，不再让用户在时钟里确认"))
                        .put("title", str("calendar：日程标题"))
                        .put("begin", JSONObject().put("type", "integer").put("description", "calendar：开始时间，epoch 毫秒"))
                        .put("end", JSONObject().put("type", "integer").put("description", "calendar：结束时间，epoch 毫秒；不给就用 minutes"))
                        .put("minutes", JSONObject().put("type", "integer").put("description", "calendar：持续多少分钟"))
                        .put("all_day", JSONObject().put("type", "boolean").put("description", "calendar：true 表示全天事件"))
                        .put("rrule", str("calendar：重复规则，例如 FREQ=WEEKLY;BYDAY=MO；留空表示单次"))
                        .put("description", str("calendar：日程正文"))
                        .put("location", str("calendar：地点"))
                        .put("remind_minutes", JSONObject().put("type", "integer").put("description", "calendar：提前多少分钟提醒，-1 表示不提醒"))
                        .put("timezone", str("calendar：时区 ID，留空跟随系统"))
                        .put("day", str("calendar_open：要跳到的日期，yyyy-MM-dd 或 yyyy-MM-dd HH:mm；留空=今天"))
                ).put("required", JSONArray().put("action"))
            )
        )
        arr.put(
            fn(
                OPEN, "打开链接或分享文本：action=url 用浏览器打开网页；action=share 拉起系统分享面板把 text 发出去。",
                JSONObject().put("type", "object").put(
                    "properties",
                    JSONObject()
                        .put("action", str("url（默认）或 share"))
                        .put("url", str("仅 url：要打开的网址"))
                        .put("text", str("仅 share：要分享的文字"))
                ).put("required", JSONArray().put("action"))
            )
        )
        arr.put(
            fn(
                NOTI, "通知：action=list 看今天收到的通知（app 可按应用名/包名筛）；action=send 给用户发一条本地通知。",
                JSONObject().put("type", "object").put(
                    "properties",
                    JSONObject()
                        .put("action", str("list（默认）或 send"))
                        .put("app", str("仅 list：只看这个应用的通知，留空=全部"))
                        .put("limit", JSONObject().put("type", "integer").put("description", "仅 list：最多几条，默认 30"))
                        .put("title", str("仅 send：通知标题"))
                        .put("text", str("仅 send：通知正文"))
                ).put("required", JSONArray().put("action"))
            )
        )
        arr.put(
            fn(
                HTTP, "直接发 HTTP 请求（不用拼 curl）：返回状态码与正文前 8000 字。headers 每行一个「名: 值」。",
                JSONObject().put("type", "object").put(
                    "properties",
                    JSONObject()
                        .put("method", str("GET（默认）/ POST / PUT / DELETE / HEAD"))
                        .put("url", str("完整 URL，带 https://"))
                        .put("headers", str("可选：每行一个「名: 值」"))
                        .put("body", str("可选：请求体，JSON 或纯文本"))
                        .put("save_to", str("把响应体存到本机这个绝对路径（二进制安全，仅 GET）；给了就只回路径与大小"))
                ).put("required", JSONArray().put("url"))
            )
        )
        arr.put(
            fn(
                PING,
                "测网络延迟：对域名或 IP 的端口做 TCP 建连计时（普通权限就能跑，不依赖 ICMP），" +
                    "返回每次耗时与最小/平均/最大值。判断网络通不通、哪个环节慢时先跑它。",
                JSONObject().put("type", "object").put(
                    "properties",
                    JSONObject()
                        .put("host", str("域名或 IP，例如 agent.ai.baiccb.cn"))
                        .put("port", JSONObject().put("type", "integer").put("description", "端口，默认 443；测 HTTP 用 80"))
                        .put("count", JSONObject().put("type", "integer").put("description", "测几次，1-10，默认 3"))
                        .put("timeout", JSONObject().put("type", "integer").put("description", "单次超时毫秒，默认 3000"))
                ).put("required", JSONArray().put("host"))
            )
        )
        arr.put(
            fn(
                CURL,
                "发一次任意方法的 HTTP 请求（原生实现，比 http_fetch 快）：返回状态码、原始响应头与正文；" +
                    "默认跟 30x 跳转。要看响应头、要发 PUT/PATCH/DELETE、要精确控超时用它。",
                JSONObject().put("type", "object").put(
                    "properties",
                    JSONObject()
                        .put("method", str("GET（默认）/ POST / PUT / DELETE / HEAD"))
                        .put("url", str("完整 URL，带 https://"))
                        .put("headers", str("可选：每行一个「名: 值」"))
                        .put("body", str("可选：请求体，JSON 或纯文本"))
                        .put("timeout", JSONObject().put("type", "integer").put("description", "超时毫秒，默认 15000"))
                        .put("max", JSONObject().put("type", "integer").put("description", "正文最多返多少字，默认 20000"))
                        .put("save_to", str("把响应体存到本机这个绝对路径（二进制安全，仅 GET）；给了就只回路径与大小"))
                ).put("required", JSONArray().put("url"))
            )
        )
        arr.put(
            fn(
                PAGE,
                "抓网页正文：原生下载 HTML 后直接去标签、去脚本与样式、解 HTML 实体，只回纯文本，" +
                    "比 browser 快得多。只读文章/文档/公告用它；要点链接、要登录态、要跑 JS 才用 browser。",
                JSONObject().put("type", "object").put(
                    "properties",
                    JSONObject()
                        .put("url", str("完整网址，可省略 https://"))
                        .put("timeout", JSONObject().put("type", "integer").put("description", "超时毫秒，默认 15000"))
                        .put("max", JSONObject().put("type", "integer").put("description", "正文最多返多少字，默认 20000"))
                ).put("required", JSONArray().put("url"))
            )
        )
        arr.put(
            fn(
                APKTOOL,
                "看 APK 安装包（纯本地解析，不用装 apktool）：action=info 概览（包名/版本/SDK/签名指纹/权限/组件）；" +
                    "sign 签名证书详情；permissions 权限清单；components 组件清单；" +
                    "dex 搜 dex 里的字符串（keyword 可给正则）；files 包内文件；" +
                    "so 扫 lib/**/*.so 里的可打印字符串（找加密密钥、上报地址、native 特征串）；" +
                    "jadx 用内置 Ubuntu 的 jadx 反编译成 java 源码（要点开看实现、追逻辑时用它，产物落 out 目录）。",
                JSONObject().put("type", "object").put(
                    "properties",
                    JSONObject()
                        .put(
                            "action",
                            str("info（默认）/ sign / permissions / components / dex / files / so / jadx")
                        )
                        .put("path", str("apk 文件的绝对路径"))
                        .put("keyword", str("仅 dex / so：字符串过滤，支持正则或普通关键字，留空=按上限列前几条"))
                        .put("limit", JSONObject().put("type", "integer").put("description", "最多多少条/项，默认 60"))
                        .put("out", str("仅 jadx：反编译产物输出目录；留空则建在 apk 同级的「包名-jadx」目录"))
                ).put("required", JSONArray().put("path"))
            )
        )
        arr.put(
            fn(
                BROWSE,
                "内置浏览器（不弹外置 App，直接在应用里抓页面）：action=open 打开网址并返回正文；" +
                    "text 重读正文；links 列链接；find 找页面里的文字；click 按文字点链接或按钮；" +
                    "input 往输入框填内容（target 指定框的提示文字）；scroll 往下翻；back / forward / reload / url；" +
                    "shot/screenshot 截当前页面存成 png（target 给保存路径，留空存 Download）；" +
                    "eval 跑一段 JS 取结果。要查网页里才有的内容、要点开链接、要登录后的页面，用它而不是 web_search。",
                JSONObject().put("type", "object").put(
                    "properties",
                    JSONObject()
                        .put("action", str("open（默认）/ text / links / find / click / input / scroll / back / forward / reload / url / shot / eval"))
                        .put("url", str("仅 open：完整网址，可省略 https://"))
                        .put("text", str("find / click 要匹配的文字；input 要填的内容；scroll 翻多少像素"))
                        .put("target", str("仅 input：输入框的提示文字或 name，留空=第一个能填的框"))
                        .put("script", str("仅 eval：要执行的 JS，返回值转成字符串"))
                        .put("limit", JSONObject().put("type", "integer").put("description", "text 最多返回多少字，默认 4000"))
                ).put("required", JSONArray().put("action"))
            )
        )
        //分智能体：一次派多条互相独立的只读子任务并行跑，只有结论回主上下文，省主模型 token
        val subItem = JSONObject().put("type", "object")
            .put(
                "properties", JSONObject()
                    .put("title", str("这条子任务的名字，2-8 字，汇总时用它分节"))
                    .put("task", str("交给分智能体的完整指令：做什么、在哪做、要什么格式的结论"))
                    .put(
                        "priority",
                        str("优先级 high / normal / low，默认 normal。high 先占并行槽；会写文件或执行命令的任务至少给 normal，关键步骤给 high")
                    )
                    .put(
                        "agent",
                        str(
                            "可选：用哪个子智能体预设（填预设名字）。预设决定它可用的工具与额外要求，" +
                                "不填则子智能体拿到跟你一样（除嵌套派活 / 提问 / 屏幕操作外）的全部工具。" +
                                "可用预设：" + AgentPresets.catalog()
                        )
                    )
            )
            .put("required", JSONArray().put("title").put("task"))
        arr.put(
            fn(
                SUB,
                "派分智能体并行干活：一次给 2-4 条互相独立的子任务（查资料、读文件、搜代码、写文件、跑命令、查车次），" +
                    "它们同时跑，各自返回结论，最后一次给你合并后的结果。每条任务必须标 priority：high 先跑、low 最后跑。" +
                    "子智能体的工具权限和确认弹窗跟你完全一致，用户拒绝的那一步会如实回报。" +
                    "适合「同时推进几件互不依赖的事」；只有一件事时自己做更快。",
                JSONObject().put("type", "object").put(
                    "properties", JSONObject()
                        .put(
                            "tasks",
                            JSONObject().put("type", "array").put("items", subItem)
                                .put("description", "子任务列表，2-4 条最好，最多 6 条")
                        )
                        .put(
                            "rounds",
                            JSONObject().put("type", "integer")
                                .put("description", "每个分智能体最多几轮工具调用，默认 6，上限 12")
                        )
                ).put("required", JSONArray().put("tasks"))
            )
        )
        //工作流：多步串起来，能存盘、能定时、失败有退路
        val stepItem = JSONObject().put("type", "object")
            .put(
                "properties", JSONObject()
                    .put("title", str("这一步的名字，2-8 字，报告里用它分节"))
                    .put("task", str("交给分智能体的完整指令：做什么、在哪做、要什么格式的结果。每步独立，拿不到上一步的结论"))
                    .put("retry", JSONObject().put("type", "integer").put("description", "失败后重试几次，默认 1，最多 3"))
                    .put("on_fail", str("stop / skip：重试用完还失败时，是停住整条流还是跳过继续，默认 stop"))
            )
            .put("required", JSONArray().put("task"))
        val stepsProp = JSONObject().put("type", "array").put("items", stepItem)
            .put("description", "步骤列表，按顺序执行，最多 12 步")
        arr.put(
            fn(
                FLOW_RUN,
                "跑一条工作流：多个步骤按顺序执行，每一步交给一个分智能体做完再进下一步。" +
                    "适合「先查、再改、再验证」这种有先后的活；互相独立的活直接用 subagent_run 并行更快。" +
                    "给 flow_id 就跑已保存的流；也可以直接给 name + steps 现跑一次（不存盘）。" +
                    "每步失败会按 retry 重试，重试用完按 on_fail 停住或跳过。",
                toolIn(
                    JSONObject()
                        .put("flow_id", str("已保存工作流的 id（先用 flow_list 查）"))
                        .put("name", str("临时工作流的名字，不存盘时用"))
                        .put("steps", stepsProp)
                        .put(
                            "rounds",
                            JSONObject().put("type", "integer")
                                .put("description", "每一步最多几轮工具调用，默认 6，上限 8")
                        )
                )
            )
        )
        arr.put(
            fn(
                FLOW_SAVE,
                "把一组步骤保存成工作流，以后能一键跑或定时跑。带上 at 就同时登记定时（到点自动执行）。" +
                    "传 id 就是覆盖已有的那条。",
                toolIn(
                    JSONObject()
                        .put("id", str("要覆盖的工作流 id，留空表示新建"))
                        .put("name", str("工作流名字，2-12 字"))
                        .put("steps", stepsProp)
                        .put("at", str("定时时间，格式 2026-01-01 08:30 或 08:30（今天这个点）；不填就不绑定定时"))
                        .put("daily", JSONObject().put("type", "boolean").put("description", "true 表示每天同一时间跑"))
                        .put(
                            "auto",
                            JSONObject().put("type", "boolean")
                                .put("description", "到点是否自动执行，默认 true；false 就只发通知提醒")
                        )
                        .put("on", JSONObject().put("type", "boolean").put("description", "开关，默认 true")),
                    "name", "steps"
                )
            )
        )
        arr.put(
            fn(
                FLOW_LIST,
                "列出已保存的工作流：id、名字、步骤数、定时、上次跑的结果。要跑或要改之前先调它拿 id。",
                JSONObject().put("type", "object").put("properties", JSONObject())
            )
        )
        arr.put(
            fn(
                CHAT_SEARCH,
                "在本地聊天记录里按关键词搜历史消息，返回命中的会话标题、说话人、时间与片段，" +
                    "并按「用户 / 助手 / 压缩摘要」给出条数统计。" +
                    "用户问「上次那个报错怎么解决的」「我之前说过什么」「你当时怎么答的」时先用它，别凭空回忆；" +
                    "role 可只查一方说的话，include_compressed 决定是否把上下文压缩摘要也算进来。",
                JSONObject().put("type", "object").put(
                    "properties",
                    JSONObject()
                        .put("query", str("关键词，尽量取原话里的名词或报错片段"))
                        .put("session_id", str("只搜某个会话时填，留空搜全部会话"))
                        .put(
                            "role",
                            JSONObject().put("type", "string")
                                .put("enum", JSONArray().put("all").put("user").put("assistant"))
                                .put("description", "只查某一方：user=我说的话，assistant=AI 说的话，all=都查（默认）")
                        )
                        .put(
                            "include_compressed",
                            JSONObject().put("type", "boolean")
                                .put("description", "是否把上下文压缩摘要（role=summary）也算进结果，默认 false")
                        )
                        .put("limit", JSONObject().put("type", "integer").put("description", "最多返回多少条，默认 20，上限 50"))
                        .put("at_from", str("只看这个时间之后的消息：yyyy-MM-dd HH:mm 或 10/13 位时间戳，留空不限"))
                        .put("at_to", str("只看这个时间之前的消息，格式同上，留空不限"))
                ).put("required", JSONArray().put("query"))
            )
        )
        arr.put(
            fn(
                FLOW_AUTO,
                "按目标自动创建一条工作流：模型先把目标拆成可执行步骤，再自动补一条「自测与验收」步骤，" +
                    "保存后返回测试清单。只想存现成步骤就直接带 steps（会跳过自动拆解）。",
                JSONObject().put("type", "object").put(
                    "properties",
                    JSONObject()
                        .put("name", str("工作流名字，2-12 字，留空取目标前 12 字"))
                        .put("goal", str("要达成的目标，写清产出与验收标准"))
                        .put("steps", stepsProp)
                        .put("at", str("可选：定时时间，格式 08:30 或 2026-01-01 08:30"))
                        .put("daily", JSONObject().put("type", "boolean").put("description", "true 表示每天同一时间"))
                ).put("required", JSONArray().put("name").put("goal"))
            )
        )
        //A2A：把一部分活派给外部智能体；本机也能当服务端被别的 agent 调用
        arr.put(
            fn(
                A2A,
                "和别的 A2A 智能体（A2A 1.0）对话。action：\n" +
                    "- nodes：列本机保存过哪些对端（先调它拿名字）\n" +
                    "- card：看对端的 AgentCard（名字、能力、技能、接口地址）\n" +
                    "- send：把一条任务派给对端，等它出结果\n" +
                    "- get / cancel：用任务 id 查进度 / 让对端取消\n" +
                    "- tasks：列对端最近的任务\n" +
                    "node 可以是保存过的名字或 id，也可以直接写 http(s):// 地址。",
                toolIn(
                    JSONObject()
                        .put("action", str("nodes / card / send / get / cancel / tasks"))
                        .put("node", str("对端：保存过的名字或 id，或直接写 http(s)://地址"))
                        .put("text", str("send 时派过去的任务内容，写清楚要什么结果"))
                        .put("task", str("get / cancel 用的任务 id"))
                        .put("context", str("tasks 时按上下文筛选，可空")),
                    "action"
                )
            )
        )
        //局域网团队协作：扫到对面、配对、把活派给对面的模型
        arr.put(
            fn(
                LAN,
                "局域网团队协作：同一 Wi-Fi 下的两台设备互相派活。先 scan 找设备，再 pair 配对（要对方配对码），" +
                    "之后 assign 就能把一条任务交给对面的大模型跑，结果原样回来。action：\n" +
                    "- status（默认）：本机协作状态 + 已配对设备\n" +
                    "- serve：开/关本机接活服务（on、port）\n" +
                    "- scan：扫同一 Wi-Fi 下的设备，约 2 秒\n" +
                    "- pair：配对，要 peer（扫到的设备名 / 设备号 / IP）与 code（对方 6 位配对码）\n" +
                    "- peers：已配对设备，含在线标记与协作端口\n" +
                    "- unpair：解除配对，要 peer\n" +
                    "- card：看对面能干什么，要 peer\n" +
                    "- assign：把任务派给对面大模型并等结果，要 peer 与 task\n" +
                    "- tasks：列对面最近的任务；cancel：取消，要 peer 与 task/任务 id",
                toolIn(
                    JSONObject()
                        .put("action", str("status / serve / scan / pair / peers / unpair / card / assign / tasks / cancel"))
                        .put("peer", str("对面设备：名字、设备号或 IP"))
                        .put("code", str("pair 时对方的 6 位配对码"))
                        .put("task", str("assign 派过去的任务内容"))
                        .put("on", JSONObject().put("type", "boolean").put("description", "serve 时开关，默认 true"))
                        .put("port", num("serve 时监听端口，默认沿用设置里的协作端口")),
                    "action"
                )
            )
        )
        //米家：台账在本地，控制走「局域网优先、云端兜底」
        arr.put(
            fn(
                MI_DEVICES,
                "米家设备台账。action：\n" +
                    "- list（默认）：列出本地台账里的设备，带 did、名字、型号、IP、在线状态、有没有本地 token\n" +
                    "- sync：拉云端设备清单并进台账，需要已经登录米家账号\n" +
                    "- add：手工补一台设备（did + ip + token），没有云端也能局域网直连\n" +
                    "要控制设备前先调它拿 did；siid / piid / aiid 是设备自己的规格号。",
                toolIn(
                    JSONObject()
                        .put("action", str("list / sync / add，默认 list"))
                        .put("did", str("add 时的设备 did（纯数字）"))
                        .put("ip", str("add 时的设备局域网 IP"))
                        .put("token", str("add 时的设备 token，32 位十六进制"))
                        .put("name", str("add 时的设备名，可空"))
                )
            )
        )
        arr.put(
            fn(
                MI_SCAN,
                "扫一遍局域网，把应答的米家设备 IP 回填台账并标记在线。设备不在同一网段、或没开局域网协议时会扫不到。",
                toolIn(
                    JSONObject().put("timeout", num("扫多少毫秒，默认 2500，上限 10000"))
                )
            )
        )
        arr.put(
            fn(
                MI_READ,
                "读米家设备的一个属性（siid 服务 + piid 属性）。局域网连不上会自动回落云端，两边都不通才返回失败。",
                toolIn(
                    JSONObject()
                        .put("did", str("设备 did（台账里的 id）"))
                        .put("name", str("设备名，记不住 did 时直接写名字，工具会去台账里找"))
                        .put("siid", num("服务 id"))
                        .put("piid", num("属性 id")),
                    "siid", "piid"
                )
            )
        )
        arr.put(
            fn(
                MI_WRITE,
                "写米家设备的一个属性。value 会按内容自动转类型：true/false 转布尔、纯数字转整数、带小数点转小数，其余按字符串。" +
                    "这是会改变设备状态的写操作。",
                toolIn(
                    JSONObject()
                        .put("did", str("设备 did（台账里的 id）"))
                        .put("name", str("设备名，记不住 did 时直接写名字"))
                        .put("siid", num("服务 id"))
                        .put("piid", num("属性 id"))
                        .put("value", str("要写入的值")),
                    "siid", "piid", "value"
                )
            )
        )
        arr.put(
            fn(
                MI_ACTION,
                "调米家设备的一个动作（siid 服务 + aiid 动作）。args 可选：写 JSON 数组或用逗号分隔。",
                toolIn(
                    JSONObject()
                        .put("did", str("设备 did（台账里的 id）"))
                        .put("name", str("设备名，记不住 did 时直接写名字"))
                        .put("siid", num("服务 id"))
                        .put("aiid", num("动作 id"))
                        .put("args", str("动作参数，JSON 数组或逗号分隔，可空")),
                    "siid", "aiid"
                )
            )
        )
        //音乐：只解决「哪家优先、什么音质、登没登录、缓存多大」
        arr.put(
            fn(
                MUSIC_PLATS,
                "音乐平台设置。action：\n" +
                    "- list（默认）：看三个平台（网易云 / QQ 音乐 / 酷我）的启用状态、优先级、登录态与缓存占用\n" +
                    "- enable：把某个平台设为唯一启用（一次只让一家说话，免得同一条命令几家一起抢）\n" +
                    "- disable：关掉某个平台，至少留一个启用\n" +
                    "- quality：改音质档位（标准 128k / 高品 192k / 极高 320k / 无损）\n" +
                    "- up：把某个平台在优先级里往上挪一位",
                toolIn(
                    JSONObject()
                        .put("action", str("list / enable / disable / quality / up，默认 list"))
                        .put("plat", str("平台：netease / qq / kuwo，也可以写中文名"))
                        .put("quality", str("音质档位，也可以写 320 / 无损 这种简写")),
                    "action"
                )
            )
        )
        arr.put(
            fn(
                MUSIC_LOGIN,
                "音乐平台登录态。action：\n" +
                    "- status（默认）：看有没有登录\n" +
                    "- verify：拿已存的凭据真去查一次账号，能查出昵称才算真登录\n" +
                    "- set：把 cookie 存进加密库\n" +
                    "- clear：清掉凭据\n" +
                    "- sms：给手机号发验证码（只有网易云支持）\n" +
                    "- code：用手机号 + 验证码登录（只有网易云支持）\n" +
                    "cookie 只进加密库、不回显内容；验证码登录成功后凭据自动落库，不用再 set。",
                toolIn(
                    JSONObject()
                        .put("action", str("status / verify / set / clear / sms / code，默认 status"))
                        .put("plat", str("平台：netease / qq / kuwo"))
                        .put("cookie", str("set 时的 cookie 原文，只取第一行"))
                        .put("phone", str("sms / code 时的手机号"))
                        .put("code", str("code 时的短信验证码"))
                        .put("area", str("国家码，默认 86")),
                    "plat"
                )
            )
        )
        arr.put(
            fn(
                MUSIC_CACHE,
                "音乐缓存目录（baicode/music）。action：size 只看占用 / clear（默认）真删并回显释放了多少。",
                toolIn(JSONObject().put("action", str("size / clear，默认 clear")))
            )
        )
        //重构四件套：建索引 / 查谁引用我 / 查我依赖谁 / 出重构计划，落 .docs/ 里给后续轮次直接读
        arr.put(
            fn(
                REF_SCAN,
                "扫工作区建重构索引：在 .docs/ 下生成 function.txt（每个文件干什么）、imports.txt（依赖关系）、" +
                    "index.txt（规模与入口）。改完一批代码要重跑一次，后面查引用 / 查依赖都靠它。",
                toolIn(JSONObject().put("ws", str("工作区根目录，留空=当前绑定的工作区")))
            )
        )
        arr.put(
            fn(
                REF_REFS,
                "查谁 import / 引用了目标文件：给文件名（可只给类名）就扫全工作区，返回 文件:行号: import。",
                toolIn(
                    JSONObject()
                        .put("ws", str("工作区根目录，留空=当前绑定工作区"))
                        .put("target", str("目标文件相对路径或文件名，如 Tools.kt")),
                    "target"
                )
            )
        )
        arr.put(
            fn(
                REF_DEPS,
                "查目标文件自己依赖了谁：列它的 import，凡是工作区里能找到的标出对应文件，顺着摸依赖链。",
                toolIn(
                    JSONObject()
                        .put("ws", str("工作区根目录，留空=当前绑定工作区"))
                        .put("file", str("目标文件相对路径或文件名")),
                    "file"
                )
            )
        )
        arr.put(
            fn(
                REF_PLAN,
                "生成重构计划骨架：mode=lang 换语言、mode=arch 换架构，落 .docs/refactor.txt，步骤可一步步勾掉。",
                toolIn(
                    JSONObject()
                        .put("ws", str("工作区根目录，留空=当前绑定工作区"))
                        .put("mode", str("lang=换语言，arch=换架构"))
                        .put("note", str("补充说明，例如「Kotlin 迁 Rust 核心层」")),
                    "mode"
                )
            )
        )
        //git：版本控制，先试宿主 sh，没装 git 再退到内置 Ubuntu
        arr.put(
            fn(
                GIT,
                "对工作区做 git 操作：status（默认，看改了哪些）/ diff（看具体改动，含 stat）/ log / branch / " +
                    "add（全部暂存）/ commit（需要 message，会自动先 add -A）。path 留空=当前工作区。" +
                    "提交前先把 diff 看一遍，别把临时文件、密钥一起提交。",
                toolIn(
                    JSONObject()
                        .put("path", str("仓库目录，留空=当前工作区"))
                        .put("action", str("status / diff / log / branch / add / commit，默认 status"))
                        .put("message", str("仅 commit：提交说明，写清这次改了什么"))
                        .put("limit", num("仅 log：最多几条，默认 20")),
                    "action"
                )
            )
        )
        //todo：跨轮持久任务清单，避免每轮重新问「还剩哪些没做」
        arr.put(
            fn(
                TODO,
                "跨轮持久任务清单（存在应用私有目录）。action=list（默认）看全部 / add 加一条（要 text）/ " +
                    "done、undone 改状态（要 id）/ del 删一条（要 id）/ clear 清空。多轮长任务用它记进度。",
                toolIn(
                    JSONObject()
                        .put("action", str("list / add / done / undone / del / clear，默认 list"))
                        .put("text", str("仅 add：要记的事，一句话说清"))
                        .put("id", str("done / undone / del：条目 id，先从 list 里拿")),
                    "action"
                )
            )
        )
        //time：时间换算，模型最常犯的错就是自己算时间
        arr.put(
            fn(
                TIME,
                "时间换算，比模型自己算可靠。action=now（默认）给本地/UTC 时间、秒与毫秒时间戳、时区；" +
                    "action=parse 把日期或时间戳解释成完整时间（value）；action=diff 算 value 到 to 差多少。" +
                    "凡是要报「现在几点」「距今多久」「两个时间差几天」，先调它。",
                toolIn(
                    JSONObject()
                        .put("action", str("now / parse / diff，默认 now"))
                        .put("value", str("parse / diff：日期（2026-01-01 08:30）或 10/13 位时间戳"))
                        .put("to", str("仅 diff：另一个时间")),
                    "action"
                )
            )
        )
        //cron：定时任务，到点让 Agent 跑一段 prompt
        arr.put(
            fn(
                CRON,
                "应用内定时任务：action=list（默认）/ add（要 prompt 与 at）/ del / on / off（要 id）。" +
                    "at 支持 HH:mm（今天这个点）与 yyyy-MM-dd HH:mm；daily=true 每天同一时间跑；" +
                    "auto=true 到点自动执行，false 只发通知提醒。到点要真干活就用它，别用 exec_shell 挂 sleep。",
                toolIn(
                    JSONObject()
                        .put("action", str("list / add / del / on / off，默认 list"))
                        .put("prompt", str("仅 add：到点要执行什么"))
                        .put("at", str("仅 add：HH:mm 或 yyyy-MM-dd HH:mm"))
                        .put("daily", JSONObject().put("type", "boolean").put("description", "true=每天同一时间，默认 false"))
                        .put("auto", JSONObject().put("type", "boolean").put("description", "true=自动执行，false=只提醒，默认 true"))
                        .put("id", str("del / on / off：任务 id，先从 list 里拿")),
                    "action"
                )
            )
        )
        //diff：改前改后比对，给用户看改动时不用自己拼 diff
        arr.put(
            fn(
                DIFF,
                "文本比对：给 a / b 两段文本，或 file_a / file_b 两个文件路径，返回 unified diff。" +
                    "改完文件想确认「只改了这几行」就调它，不要靠肉眼对全文。",
                toolIn(
                    JSONObject()
                        .put("a", str("左文本"))
                        .put("b", str("右文本"))
                        .put("file_a", str("左文件路径（优先于 a）"))
                        .put("file_b", str("右文件路径（优先于 b）"))
                )
            )
        )
        //backup: undo path for edit_file / write_file(append) / delete_file, all through one tool
        arr.put(
            fn(
                BACKUP,
                "文件备份快照：改动文件前系统会自动留存快照，用它查、看、恢复。\n" +
                    "action=list（默认）列快照，按时间倒序，返回每条的 id（时间戳目录名）、原路径、动作、大小。\n" +
                    "action=show 看某份快照的原文，用 id 指定；不给 id 就按 path 取该文件最新一份。\n" +
                    "action=restore 把快照写回原路径（会覆盖当前文件），同样支持 id 或 path 定位。\n" +
                    "误删 / 改错就用它救回；恢复前它会给当前文件再存一份快照，恢复本身也可回退。",
                toolIn(
                    JSONObject()
                        .put("action", str("list / show / restore，默认 list"))
                        .put("id", str("list 结果里的 id（备份目录时间戳名），show / restore 精确定位用"))
                        .put("path", str("原文件路径；不给 id 时按它找该文件最新一份快照"))
                        .put("kind", str("edit / delete，留空=两种都查"))
                        .put("limit", JSONObject().put("type", "integer").put("description", "list 返回条数，默认 20，上限 100"))
                )
            )
        )
        //技能包：清单在系统提示里，每个函数直接注册成独立工具，不搞两级跳
        arr.put(
            fn(
                SKILL_READ,
                "取某个技能的完整用法（README）。第一次用一个技能前先调它，看清参数与示例再调具体函数。",
                params("name" to str("技能 id 或名字，见系统提示里的技能清单"))
            )
        )
        SkillPacks.funcs.forEach { f ->
            val props = JSONObject()
            f.params.forEach { (k, re) -> props.put(k, str(if (re.isBlank()) "字符串" else "需匹配：$re")) }
            arr.put(
                fn(
                    f.name,
                    "[" + f.skill + "] " + f.desc,
                    JSONObject().put("type", "object").put("properties", props)
                        .put("required", JSONArray(f.params.keys.toList()))
                )
            )
        }
        //JS 脚本注册的工具：schema 由脚本自己给，原样透传
        Js.tools.forEach { d ->
            val p = runCatching { JSONObject(d.parameters) }.getOrElse { JSONObject() }
            arr.put(fn(d.name, "[JS] " + d.description, p))
        }
        //MCP 能力：schema 是服务端给的 parameters 原文，原样透传给模型
        Mcp.tools.forEach { t ->
            val p = runCatching { JSONObject(t.schema) }.getOrElse { JSONObject() }
            arr.put(fn(t.full, "[MCP·" + t.server + "] " + t.desc, p))
        }
        //按当前模式裁掉不可用的工具：模型看不到定义就不会去试；顺便按名字去重，OpenAI 侧重名直接 400
        val out = JSONArray()
        val seen = HashSet<String>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val n = o.optJSONObject("function")?.optString("name").orEmpty()
            if (n.isEmpty()) continue
            if (!seen.add(n)) {
                Log.w("Tools", "工具定义重名，已丢弃后一条：$n")
                continue
            }
            if (allowed(n)) out.put(withTimeoutKnob(o))
        }
        return out
    } //OpenAI tools 定义

    // Optional per-call timeout knob. The model may pass it, but it is stripped before the tool runs.
    const val TIMEOUT_KEY = "timeout_sec"

    // Preset pinned timeout, injected by a sub-agent preset that names its own value.
    // Unlike the model supplied knob this one always wins, including when the follow flag is off,
    // because the user configured it for this preset on purpose.
    const val TIMEOUT_PIN_KEY = "timeout_pin"

    // Effective timeout in seconds for one call; 0 means no limit.
    // Unlimited config -> always follow the model. Follow flag on -> model wins, otherwise the default.
    fun timeoutFor(args: JSONObject?): Int {
        // A preset pin bypasses every global rule: it is a per-preset user decision
        val pin = args?.optInt(TIMEOUT_PIN_KEY, 0) ?: 0
        if (pin > 0) return pin.coerceIn(1, 86400)
        val ai = args?.optInt(TIMEOUT_KEY, 0) ?: 0
        val aiSec = if (ai > 0) ai.coerceIn(1, 86400) else 0
        val base = Cfg.toolTimeoutSec
        return when {
            base <= 0 -> aiSec
            !Cfg.toolTimeoutFollowAi -> base
            aiSec > 0 -> aiSec
            else -> base
        }
    }//effective timeout

    // Copy of args without the transport-level timeout knobs.
    fun stripTimeout(args: JSONObject): JSONObject =
        if (!args.has(TIMEOUT_KEY) && !args.has(TIMEOUT_PIN_KEY)) args
        else JSONObject(args.toString()).apply {
            remove(TIMEOUT_KEY)
            remove(TIMEOUT_PIN_KEY)
        }//strip knob

    // Inject the optional timeout knob into one tool definition (idempotent).
    private fun withTimeoutKnob(o: JSONObject): JSONObject {
        val props = o.optJSONObject("function")
            ?.optJSONObject("parameters")
            ?.optJSONObject("properties") ?: return o
        if (props.has(TIMEOUT_KEY)) return o
        props.put(
            TIMEOUT_KEY,
            JSONObject().put("type", "integer")
                .put("description", "本次调用允许的最长执行秒数，不填则跟随设置里的默认值")
        )
        return o
    }//inject knob

    fun execute(name: String, args: JSONObject): ToolOutcome {
        Logs.i("Tool", name + " " + args.toString().take(400))
        return when (name) {
        READ -> {
            //mode=outline：只回声明行，大文件先看骨架
            if (args.optString("mode").trim().lowercase() == "outline") {
                FileOps.outline(args.optString("path")).toOutcome().governed()
            } else {
                FileOps.read(
                    args.optString("path"), args.optInt("page", 1), args.optInt("lines", 400),
                    args.optInt("from", 0), args.optInt("to", 0), args.optInt("width", 0)
                ).toOutcome().governed()
            }
        }
        WRITE -> {
            val p = args.optString("path")
            // Only appends can clobber existing content; a plain new file has nothing to back up.
            if (args.optBoolean("append", false)) {
                val before = FileOps.snapshot(p)
                Backups.onEdit(p, before, before?.plus(args.optString("content")))
            }
            FileOps.write(p, args.optString("content"), args.optBoolean("append", false)).toOutcome().governed()
        }
        EDIT -> {
            // Snapshot before touching the file so the change can be undone from the backup list.
            runCatching { Backups.onEdit(args.optString("path"), FileOps.snapshot(args.optString("path")), null) }
            //mode=insert / delete 走按行号那套，其余仍是 old→new 的整段替换
            val mode = args.optString("mode").trim().lowercase()
            if (mode == "insert" || mode == "delete") {
                FileOps.editAt(
                    args.optString("path"), mode, args.optInt("line", 0), args.optInt("count", 1),
                    args.optString("pos", "after").trim().lowercase() != "before", args.optString("text")
                ).toOutcome().governed()
            } else {
                FileOps.edit(args.optString("path"), args.optString("old"), args.optString("new")).toOutcome().governed()
            }
        }
        MAKE_DIR -> FileOps.mkdir(args.optString("path")).toOutcome().governed()
        DELETE -> {
            val p = args.optString("path")
            runCatching { Backups.onDelete(p, FileOps.snapshot(p)) }
            FileOps.delete(p).toOutcome().governed()
        }
        SHELL -> execShell(
            args.optString("command"),
            args.optString("path"),
            args.optString("session"),
            args.optString("keys"),
            args.optInt("timeout", 120),
            args.optString("env"),
            args.optString("stdin")
        ).governed()
        //终端排障：先看画面（term_view），再决定发什么键（term_send / exec_shell 的 keys）
        TERM_VIEW -> termView(args).governed()
        TERM_SEND -> termSend(args).governed()
        LINUX -> execLinux(args.optString("command")).governed()
        WEB_SEARCH -> search(args).governed()
        //多模态生成：耗时长（尤其视频），统一丢到 IO 线程阻塞跑，避免占着主线程
        GEN_IMAGE -> genImage(args)
        GEN_VIDEO -> genVideo(args)
        GEN_SPEECH -> genSpeech(args)
        RAIL -> rail(args).governed()
        MEMORY -> memorySave(args).governed()
        MEMORY_READ -> memorySearch(args).governed()
        MEMORY_DEL -> memoryDelete(args).governed()
        //ask_user 由 Agent 直接拦下弹面板，走到这里说明调用链不对
        ASK -> ToolOutcome(false, "ask_user 需要界面交互，无法在后台执行", Route.SANDBOX)
        SCREEN -> screen(args).governed()
        LIST -> FileOps.list(
            args.optString("path"), args.optBoolean("recurse", false), args.optInt("limit", 200),
            args.optString("match"), args.optBoolean("summarize", false), args.optInt("depth", -1)
        ).toOutcome().governed()
        INFO -> FileOps.info(args.optString("path")).toOutcome().governed()
        MOVE -> FileOps.move(
            args.optString("from"), args.optString("to"), args.optBoolean("copy", false)
        ).toOutcome().governed()
        ZIP -> zipOp(args).governed()
        GREP -> FileOps.grep(
            args.optString("path"), args.optString("pattern"), args.optString("ext"),
            args.optInt("max", 60), args.optBoolean("ignore_case", true),
            args.optBoolean("recurse", true), args.optBoolean("summarize", false),
            args.optInt("context", 0), args.optInt("offset", 0)
        ).toOutcome().governed()
        CLIP -> clip(args).governed()
        DEVICE -> device(args).governed()
        OPEN -> openLink(args).governed()
        NOTI -> noti(args).governed()
        HTTP -> httpFetch(args).governed()
        PING -> netPing(args).governed()
        CURL -> netCurl(args).governed()
        PAGE -> netPage(args).governed()
        APKTOOL -> apk(args).governed()
        BROWSE -> browse(args).governed()
        SKILL_READ -> skillRead(args.optString("name")).governed()
        //subagent_run 由主循环并行调度（要拿 Agent.status 报进度），走到这里说明调用链不对
        SUB -> ToolOutcome(false, "subagent_run 需要主循环调度，不能在后台单独执行", Route.SANDBOX)
        //flow_run 同理：要报进度、要能被停止键打断
        FLOW_RUN -> ToolOutcome(false, "flow_run 需要主循环调度，不能在后台单独执行", Route.SANDBOX)
        FLOW_SAVE -> flowSave(args)
        FLOW_AUTO -> flowAuto(args)
        CHAT_SEARCH -> chatSearch(args)
        FLOW_LIST -> flowList()
        A2A -> a2a(args).governed()
        LAN -> lanTool(args).governed()
        MI_DEVICES -> miDevices(args).governed()
        MI_SCAN -> miScan(args).governed()
        MI_READ -> miRead(args).governed()
        MI_WRITE -> miWrite(args).governed()
        MI_ACTION -> miAction(args).governed()
        MUSIC_PLATS -> musicPlats(args).governed()
        MUSIC_LOGIN -> musicLogin(args).governed()
        MUSIC_CACHE -> musicCache(args).governed()
        SSH_CONNECT, SSH_LS, SSH_READ, SSH_WRITE, SSH_SUDO, SSH_EXEC, SSH_GET, SSH_PUT ->
            sshTool(name, args).governed()
        JS -> jsRun(args).governed()
        REF_SCAN, REF_REFS, REF_DEPS, REF_PLAN -> refactorTool(name, args).governed()
        GIT, TODO, TIME, CRON, DIFF -> extra(name, args).governed()
        BACKUP -> backup(args).governed()
        else -> SkillPacks.find(name)?.let { skillExec(it, args) }?.governed()
            ?: jsTool(name, args)
            ?: mcpCall(name, args).governed()
        } //single tool dispatch
    }//execute
    /** 重构四件套分发：ws 留空就用当前工作区，结果里带着 .docs 落地文件说明 */
    private fun refactorTool(name: String, args: JSONObject): ToolOutcome {
        val ws = args.optString("ws").trim()
        val r = when (name) {
            REF_SCAN -> b.ai.core.misc.refactor.Refactor.scan(ws)
            REF_REFS -> b.ai.core.misc.refactor.Refactor.refs(ws, args.optString("target"))
            REF_DEPS -> b.ai.core.misc.refactor.Refactor.deps(ws, args.optString("file"))
            else -> b.ai.core.misc.refactor.Refactor.plan(ws, args.optString("mode"), args.optString("note"))
        }
        return ToolOutcome(r.ok, r.text, Route.SANDBOX)
    } //重构四件套

    /** 补位工具分发：git / todo / time / cron / diff 全在 Extra 里实现，这里只做参数搬运 */
    private fun extra(name: String, a: JSONObject): ToolOutcome {
        val r = when (name) {
            GIT -> Extra.git(
                a.optString("path"), a.optString("action", "status"),
                a.optString("message"), a.optInt("limit", 20)
            )
            TODO -> Extra.todo(a.optString("action", "list"), a.optString("text"), a.optString("id"))
            TIME -> Extra.time(a.optString("action", "now"), a.optString("value"), a.optString("to"))
            CRON -> Extra.cron(
                a.optString("action", "list"), a.optString("prompt"), a.optString("at"),
                a.optBoolean("daily", false), a.optBoolean("auto", true), a.optString("id")
            )
            else -> Extra.diff(
                a.optString("a"), a.optString("b"), a.optString("file_a"), a.optString("file_b")
            )
        }
        return ToolOutcome(r.ok, r.text, Route.SANDBOX)
    } //补位工具

    // Backup snapshots: list / show / restore, all implemented in Extra.
    private fun backup(a: JSONObject): ToolOutcome {
        val r = Extra.backup(
            a.optString("action", "list"), a.optString("id"),
            a.optString("path"), a.optString("kind"), a.optInt("limit", 20)
        )
        return ToolOutcome(r.ok, r.text, Route.SANDBOX)
    } //backup tool

    /** JS 脚本：跑在 cpp/js/qjs.cpp 的 QuickJS 里，脚本里的 bai.call 回到这里调别的工具 */
    private fun jsRun(args: JSONObject): ToolOutcome {
        val code = args.optString("script")
        if (code.isBlank()) return ToolOutcome(false, "js 需要 script 参数", Route.SANDBOX)
        val ms = args.optInt("timeout", 15_000).coerceIn(1_000, 300_000)
        val r = Js.run(code, ms)
        return ToolOutcome(r.first, r.second, Route.SANDBOX)
    } //跑 JS 脚本
    /** JS 注册的工具：没有就返回 null，让后面的技能包 / MCP 继续找 */
    private fun jsTool(name: String, args: JSONObject): ToolOutcome? {
        if (!Js.has(name)) return null
        val r = Js.call(name, args)
        return ToolOutcome(r.first, r.second, Route.SANDBOX)
    } //跑 JS 注册的工具

    /** flow_save：存一条工作流，顺手登记定时（时间不合法就不绑定时，步骤照样存） */
    private fun flowSave(args: JSONObject): ToolOutcome {
        val steps = Flows.stepsFrom(args.optJSONArray("steps"))
        if (steps.isEmpty()) return ToolOutcome(false, "flow_save 需要至少一个带 task 的步骤", Route.SANDBOX)
        val daily = args.optBoolean("daily", false)
        val at = parseAt(args.optString("at"), daily)
        val name = args.optString("name").trim().ifBlank { "工作流" }
        val auto = args.optBoolean("auto", true)
        val off = args.optString("id").trim()
        val old = if (off.isNotBlank()) Flows.byId(off) else null
        val f = if (old != null) {
            val merged = old.copy(
                name = name, steps = steps, auto = auto,
                at = if (at > 0L) at else old.at,
                daily = if (at > 0L) daily else old.daily,
                on = args.optBoolean("on", true)
            )
            Flows.update(merged)
            merged
        } else {
            Flows.add(name, steps, at, daily, auto)
        }
        if (f.at > 0L) Alarms.scheduleFlow(App.self, f) else Alarms.cancelFlow(App.self, f.id)
        val sb = StringBuilder()
        sb.append("已保存工作流「").append(f.name).append("」（id=").append(f.id).append("），共 ")
        sb.append(f.steps.size).append(" 步")
        if (f.at > 0L) {
            sb.append("，").append(if (f.daily) "每天 " else "").append(Alarms.fmt(f.at))
            sb.append(if (f.auto) " 自动执行" else " 只提醒")
        } else {
            sb.append("，未绑定定时")
        }
        sb.append("。要马上跑就调 flow_run 带上这个 id。")
        return ToolOutcome(true, sb.toString(), Route.SANDBOX)
    } //保存工作流
    /** chat_search：按关键词翻历史消息，时间与会话标题都带上，模型据此引用 */
    private fun chatSearch(args: JSONObject): ToolOutcome {
        val q = args.optString("query").trim()
        if (q.isBlank()) return ToolOutcome(false, "chat_search 需要一个关键词", Route.SANDBOX)
        val sid = args.optString("session_id").trim()
        val role = args.optString("role", "all").trim().lowercase()
        val incSum = args.optBoolean("include_compressed", false)
        //时间窗：模型给日期或 10/13 位时间戳都能认，解析不出来就当没给（不限）
        val atFrom = stampOf(args.optString("at_from"))
        val atTo = stampOf(args.optString("at_to"))
        val hits = Repo.searchMessages(q, args.optInt("limit", 20), sid, role, incSum, atFrom, atTo)
        if (hits.isEmpty()) {
            return ToolOutcome(
                true,
                "没有找到包含「$q」的历史消息" + (if (sid.isBlank()) "" else "（会话 $sid）") +
                    (if (role == "user") "，且限定为「我说的话」。" else if (role == "assistant") "，且限定为「AI 说的话」。" else "。") +
                    (if (!incSum) "压缩摘要未计入，需要的话带 include_compressed=true。" else ""),
                Route.SANDBOX
            )
        }
        val df = SimpleDateFormat("MM-dd HH:mm", Locale.getDefault())
        val uCount = hits.count { it.role == "user" }
        val aCount = hits.count { it.role == "assistant" }
        val sCount = hits.count { it.compressed }
        val sb = StringBuilder("找到 ").append(hits.size).append(" 条包含「").append(q).append("」的消息")
        sb.append("（用户 ").append(uCount).append(" / 助手 ").append(aCount)
        if (incSum) sb.append(" / 压缩摘要 ").append(sCount)
        sb.append("）：\n")
        hits.forEach { h ->
            val who = if (h.role == "user") "用户" else if (h.role == "assistant") "助手（AI）" else if (h.compressed) "压缩摘要" else h.role
            sb.append("\n- [").append(df.format(java.util.Date(h.at))).append("] ")
            sb.append(h.title.ifBlank { "未命名会话" }).append(" · ").append(who)
            sb.append("（session=").append(h.sessionId).append("）\n  ")
            //命中词前后各留一段，短消息直接给全文，避免片段看不出来龙去脉
            val body = h.content.replace('\n', ' ')
            val i = body.indexOf(q)
            val from = (i - 60).coerceAtLeast(0)
            val to = (i + q.length + 120).coerceAtMost(body.length)
            if (from > 0) sb.append("…")
            sb.append(body.substring(from, to))
            if (to < body.length) sb.append("…")
            sb.append('\n')
        }
        return ToolOutcome(true, sb.toString().trim(), Route.SANDBOX)
    } //搜聊天记录

    /** flow_auto：拆步骤 → 补自测 → 存盘，返回可照着验收的测试清单 */
    private fun flowAuto(args: JSONObject): ToolOutcome {
        val goal = args.optString("goal").trim()
        if (goal.isBlank()) return ToolOutcome(false, "flow_auto 需要一个目标", Route.SANDBOX)
        val name = args.optString("name").trim().ifBlank { goal.take(12) }
        var steps = Flows.stepsFrom(args.optJSONArray("steps"))
        val drafted = steps.isEmpty()
        if (drafted) steps = draftSteps(goal)
        if (steps.isEmpty()) {
            return ToolOutcome(false, "没能拆出步骤：把目标写得更具体一点，或者直接给 steps", Route.SANDBOX)
        }
        //自测步骤：模型干活容易「自称完成」，最后一步必须自己验一遍
        if (steps.none { it.title.contains("自测") || it.title.contains("验收") }) {
            steps = steps + b.ai.agent.flow.FlowStep(
                "自测与验收",
                "逐项验证前面每一步的产出：能执行的命令就跑一遍并贴结果；不能执行的列出验收点与判断依据。" +
                    "任何一项没通过，说明原因、影响范围与修复建议，不要只说「已完成」。"
            )
        }
        val daily = args.optBoolean("daily", false)
        val at = parseAt(args.optString("at"), daily)
        val f = Flows.add(name, steps.take(Flows.MAX_STEPS), at, daily, true)
        if (f.at > 0L) Alarms.scheduleFlow(App.self, f)

        val sb = StringBuilder()
        sb.append("已创建工作流「").append(f.name).append("」（id=").append(f.id).append("），共 ")
        sb.append(f.steps.size).append(" 步")
        sb.append(if (drafted) "，步骤由模型按目标拆解" else "，步骤用的是你给的清单")
        if (f.at > 0L) sb.append("，定时 ").append(Alarms.fmt(f.at))
        sb.append("。\n\n步骤：\n")
        f.steps.forEachIndexed { i, st -> sb.append(i + 1).append(". ").append(st.title).append("\n") }
        sb.append("\n测试清单（按序验，全过才算完成）：\n")
        f.steps.forEachIndexed { i, st ->
            sb.append("- [ ] ").append(i + 1).append(". ").append(st.title.take(20))
            sb.append("：产出可核对、失败有明确报错\n")
        }
        sb.append("\n要立刻跑就调 flow_run 带上 id=").append(f.id).append("。")
        return ToolOutcome(true, sb.toString(), Route.SANDBOX)
    } //自动建流

    /** 让模型把目标拆成步骤：返回空就由调用方退回按行切分 */
    private fun draftSteps(goal: String): List<b.ai.agent.flow.FlowStep> {
        val m = FnModel.conn(FnModel.SUMMARY)
        if (m[0].isNotBlank() && m[3].isNotBlank()) {
            val pay = JSONArray()
                .put(JSONObject().put("role", "system").put("content",
                    "你是任务拆解器。把用户的目标拆成 2-6 个可执行步骤，每步一句话，写清做什么与产出物。" +
                        "只输出 JSON 数组，形如 [{\"title\":\"短标题\",\"task\":\"这一步要做什么\"}]，" +
                        "不要解释、不要 Markdown 代码块、不要额外字段。"))
                .put(JSONObject().put("role", "user").put("content", goal))
            val txt = runCatching {
                LlmClient(m[0], m[1], Providers.byId(m[2]).auth, protocol = m[4])
                    .chat(m[3], pay, temperature = 0.3, tools = JSONArray())
                    .optString("content")
            }.getOrNull().orEmpty()
            val arr = runCatching {
                val s = txt.indexOf('[')
                val e = txt.lastIndexOf(']')
                if (s >= 0 && e > s) JSONArray(txt.substring(s, e + 1)) else JSONArray()
            }.getOrNull()
            if (arr != null && arr.length() > 0) {
                val out = ArrayList<b.ai.agent.flow.FlowStep>()
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val t = o.optString("task").trim().ifBlank { o.optString("title").trim() }
                    if (t.isEmpty()) continue
                    out.add(b.ai.agent.flow.FlowStep(o.optString("title").trim().ifBlank { "步骤" + (out.size + 1) }, t))
                }
                if (out.isNotEmpty()) return out.take(Flows.MAX_STEPS)
            }
        }
        //没有可用模型就按行/分号切：至少能得到一条能跑的工作流
        return goal.split('\n', '；', ';')
            .map { it.trim().trim('-', '*', '·', '1', '2', '3', '4', '5', '6', '7', '8', '9', '.', '、', ' ') }
            .filter { it.length >= 4 }
            .take(6)
            .mapIndexed { i, t -> b.ai.agent.flow.FlowStep("步骤" + (i + 1), t) }
    } //拆步骤

    /** flow_list：把工作流摆出来，id 和上次结果都带上 */
    private fun flowList(): ToolOutcome {
        val list = Flows.list
        if (list.isEmpty()) return ToolOutcome(true, "还没有保存过工作流。可以用 flow_save 建一条。", Route.SANDBOX)
        val sb = StringBuilder("共 ").append(list.size).append(" 条工作流：\n")
        list.forEach { f ->
            sb.append("\n- ").append(f.name).append("（id=").append(f.id).append("）")
            sb.append("，").append(f.steps.size).append(" 步")
            if (f.at > 0L) {
                sb.append("，").append(if (f.daily) "每天 " else "单次 ").append(Alarms.fmt(f.at))
                if (!f.on) sb.append("（已关）")
            } else {
                sb.append("，未绑定定时")
            }
            if (f.lastAt > 0L) {
                sb.append("\n  上次 ").append(Alarms.fmt(f.lastAt)).append(if (f.lastOk) " 成功" else " 失败")
                if (f.lastNote.isNotBlank()) sb.append("：").append(f.lastNote.replace("\n", " ").take(60))
            }
            sb.append("\n  步骤：").append(f.steps.joinToString(" → ") { it.title.take(10) })
        }
        return ToolOutcome(true, sb.toString(), Route.SANDBOX)
    } //列工作流
    /** a2a：本机保存的对端列表 + 5 种动作；对端找不到时允许直接写地址临时用 */
    private fun a2a(args: JSONObject): ToolOutcome {
        val act = args.optString("action").lowercase().trim().ifBlank { "nodes" }
        if (act == "nodes") {
            val all = A2aNodes.list
            if (all.isEmpty()) {
                return ToolOutcome(
                    true,
                    "还没有保存过 A2A 对端。设置 → 扩展 → A2A 里加一条，或者直接在 node 里写 http(s):// 地址。",
                    Route.SANDBOX
                )
            }
            val sb = StringBuilder("共 ").append(all.size).append(" 个对端：\n")
            all.forEach {
                sb.append("- ").append(it.name).append("  ").append(it.url)
                if (it.token.isNotBlank()) sb.append("（带 token）")
                sb.append('\n')
            }
            return ToolOutcome(true, sb.toString().trim(), Route.SANDBOX)
        }
        val node = a2aNode(args.optString("node"))
            ?: return ToolOutcome(
                false,
                "找不到对端「" + args.optString("node") + "」。先调 action=nodes 看已保存的，或直接写 http(s):// 地址。",
                Route.SANDBOX
            )
        val r: A2aRes = when (act) {
            "card" -> A2aClient.card(node)
            "send" -> A2aClient.send(node, args.optString("text"))
            "get" -> A2aClient.getTask(node, args.optString("task"))
            "cancel" -> A2aClient.cancelTask(node, args.optString("task"))
            "tasks" -> A2aClient.listTasks(node, args.optString("context"))
            else -> A2aRes(false, "不认识的 action：" + act)
        }
        return ToolOutcome(r.ok, r.text, Route.SANDBOX)
    } //A2A 调用
    private fun a2aNode(key: String): A2aNode? {
        val k = key.trim()
        if (k.isEmpty()) return null
        A2aNodes.find(k)?.let { return it }
        if (!k.startsWith("http://") && !k.startsWith("https://")) return null
        return A2aNode(id = "", name = k, url = A2aNodes.norm(k))
    } //对端解析
    /** 局域网团队协作：发现、配对、派活；peer 认名字/设备号/IP，台账里没有就现场扫一遍 */
    private fun lanTool(a: JSONObject): ToolOutcome {
        val act = a.optString("action").lowercase().trim().ifBlank { "status" }
        when (act) {
            "status", "peers" -> {
                val sb = StringBuilder(Team.self()).append('\n')
                val list = LanCfg.peers()
                if (list.isEmpty()) {
                    sb.append("还没配对过设备：先 action=scan 找设备，再 action=pair 输对方配对码。")
                } else {
                    sb.append("已配对 ").append(list.size).append(" 台：\n")
                    list.forEach { sb.append(peerLine(it)).append('\n') }
                }
                return ToolOutcome(true, sb.toString().trim(), Route.SANDBOX)
            } //状态与台账
            "serve" -> {
                if (!a.optBoolean("on", true)) {
                    Cfg.a2aOn = false
                    A2aSrv.stop()
                    return ToolOutcome(true, "本机已停止接活：对面再也派不进来了", Route.SANDBOX)
                }
                val port = a.optInt("port", 0).takeIf { it in 1024..65535 } ?: Cfg.a2aPort
                Cfg.a2aPort = port
                Cfg.a2aOn = true
                val msg = A2aSrv.start(port)
                if (!msg.startsWith("已监听")) {
                    Cfg.a2aOn = false
                    return ToolOutcome(false, "开不了接活服务：" + msg, Route.SANDBOX)
                }
                return ToolOutcome(true, "本机已在 " + A2aSrv.baseUrl() + " 接活；对面配对一次就能派活过来", Route.SANDBOX)
            } //开/关本机接活服务
            "scan" -> {
                val found = Lan.scan(a.optInt("ms", 2500))
                if (found.isEmpty()) {
                    return ToolOutcome(
                        false,
                        "没扫到设备：确认两台在同一 Wi-Fi（或同一热点）、对方「允许被发现」开着；系统挡了局域网权限也会这样。",
                        Route.SANDBOX
                    )
                }
                val paired = LanCfg.peers().map { it.id }.toSet()
                val sb = StringBuilder("扫到 ").append(found.size).append(" 台：\n")
                found.forEach {
                    sb.append("- ").append(it.name.ifBlank { it.id }).append(' ').append(it.ip).append(':').append(it.port)
                    sb.append(if (it.a2aPort > 0) " 可接活（协作端口 ${it.a2aPort}）" else " 没开协作")
                    if (it.id in paired) sb.append(" 已配对")
                    sb.append('\n')
                }
                sb.append("要配对就 action=pair peer=<名字或设备号> code=<对方 6 位码>")
                return ToolOutcome(true, sb.toString().trim(), Route.SANDBOX)
            } //扫同一 Wi-Fi
            "pair" -> {
                val code = a.optString("code").trim()
                if (code.isEmpty()) return ToolOutcome(false, "要对方 6 位配对码（在它「面对面团队协作」页上）", Route.SANDBOX)
                val hit = findPeer(a.optString("peer"))
                    ?: return ToolOutcome(false, "扫不到「" + a.optString("peer") + "」：先 action=scan 看设备名", Route.SANDBOX)
                val err = Lan.pair(hit, code)
                if (err.isNotEmpty()) return ToolOutcome(false, err, Route.SANDBOX)
                Team.ensureServe()
                val p = LanCfg.peers().firstOrNull { it.id == hit.id } ?: hit
                return ToolOutcome(true, "配对成功：" + peerLine(p), Route.SANDBOX)
            } //配对：对端校验通过才算
            "unpair" -> {
                val p = Team.find(a.optString("peer"))
                    ?: return ToolOutcome(false, "台账里没这台设备", Route.SANDBOX)
                LanCfg.removePeer(p.id)
                return ToolOutcome(true, "已解除配对：" + p.name.ifBlank { p.ip }, Route.SANDBOX)
            }
            "card" -> {
                val p = findPeer(a.optString("peer")) ?: return ToolOutcome(false, "找不到这台设备：先 action=scan", Route.SANDBOX)
                val r = Team.card(p)
                return ToolOutcome(r.ok, r.text, Route.SANDBOX)
            } //看对面能力
            "assign" -> {
                val task = a.optString("task").trim()
                if (task.isEmpty()) return ToolOutcome(false, "task 要写清楚让对面做什么，别只写「帮我看一下」", Route.SANDBOX)
                val p = findPeer(a.optString("peer")) ?: return ToolOutcome(false, "找不到这台设备：先 action=scan", Route.SANDBOX)
                Team.ensureServe()
                val r = Team.assign(p, task, a.optLong("wait", 120_000L).coerceIn(10_000L, 600_000L))
                return ToolOutcome(r.ok, r.text, Route.SANDBOX)
            } //派活并等对面大模型跑完
            "tasks" -> {
                val p = Team.find(a.optString("peer")) ?: return ToolOutcome(false, "台账里没这台设备", Route.SANDBOX)
                val r = Team.tasks(p)
                return ToolOutcome(r.ok, r.text, Route.SANDBOX)
            }
            "cancel" -> {
                val p = Team.find(a.optString("peer")) ?: return ToolOutcome(false, "台账里没这台设备", Route.SANDBOX)
                val r = Team.cancel(p, a.optString("task"))
                return ToolOutcome(r.ok, r.text, Route.SANDBOX)
            }
            else -> return ToolOutcome(
                false,
                "不认识的 action：$act（status / serve / scan / pair / peers / unpair / card / assign / tasks / cancel）",
                Route.SANDBOX
            )
        }
    } //局域网协作

    private fun peerLine(p: LanCfg.Peer): String {
        val ago = p.lastSeen.takeIf { it > 0 }?.let {
            val m = (System.currentTimeMillis() - it) / 60_000
            if (m <= 0) "刚刚" else m.toString() + " 分钟前"
        } ?: "没探活过"
        val a2a = if (p.a2aPort > 0) "协作端口 " + p.a2aPort else "没开协作"
        return "- " + p.name.ifBlank { p.ip } + " " + p.ip + ":" + p.port + "，" + a2a + "，上次 " + ago + "（设备号 " + p.id + "）"
    } //一行一台设备，给模型看也给人看

    private fun findPeer(key: String): LanCfg.Peer? {
        Team.find(key)?.let { return it }
        val k = key.trim()
        if (k.isEmpty()) return null
        return Lan.scan(2000).firstOrNull {
            it.id.equals(k, true) || it.name.equals(k, true) || it.ip == k || it.name.contains(k, true)
        }
    } //先查台账，再现场扫
    /** 定时时间解析：认 yyyy-MM-dd HH:mm、yyyy/MM/dd HH:mm、HH:mm（按今天算）；过期时间每天的顺延，单次的返 0 */
    private fun parseAt(raw: String, daily: Boolean): Long {
        val s = raw.trim()
        if (s.isEmpty()) return 0L
        val now = System.currentTimeMillis()
        var at = 0L
        for (pat in listOf("yyyy-MM-dd HH:mm", "yyyy/MM/dd HH:mm", "HH:mm")) {
            val f = SimpleDateFormat(pat, Locale.CHINA)
            f.isLenient = false
            val d = runCatching { f.parse(s) }.getOrNull() ?: continue
            at = d.time
            if (pat == "HH:mm") {
                val src = Calendar.getInstance().apply { time = d }
                val c = Calendar.getInstance()
                c.set(Calendar.HOUR_OF_DAY, src.get(Calendar.HOUR_OF_DAY))
                c.set(Calendar.MINUTE, src.get(Calendar.MINUTE))
                c.set(Calendar.SECOND, 0)
                c.set(Calendar.MILLISECOND, 0)
                at = c.timeInMillis
            }
            break
        }
        if (at <= 0L) return 0L
        if (at > now) return at
        return if (daily) Schedules.rollForward(at, true, now) else 0L
    } //定时时间解析

    /** 过滤用时间戳：支持日期与 10/13 位数字，解析不出来返回 0（表示不限） */
    private fun stampOf(raw: String): Long {
        val s = raw.trim()
        if (s.isEmpty()) return 0L
        if (s.all { it.isDigit() }) {
            val n = s.toLongOrNull() ?: return 0L
            return if (s.length <= 10) n * 1000 else n
        }
        for (pat in listOf("yyyy-MM-dd HH:mm", "yyyy-MM-dd", "yyyy/MM/dd HH:mm", "yyyy/MM/dd")) {
            val f = SimpleDateFormat(pat, Locale.CHINA)
            f.isLenient = false
            val d = runCatching { f.parse(s) }.getOrNull() ?: continue
            return d.time
        }
        return 0L
    } //过滤时间戳
    /** skill_read：返回技能用法，正文按需给，不进系统提示 */
    private fun skillRead(key: String): ToolOutcome {
        val p = SkillPacks.pack(key) ?: return ToolOutcome(false, "没有这个技能：$key", Route.SANDBOX)
        val fns = p.funcs.joinToString("\n") { f ->
            " - ${f.name}(${f.params.keys.joinToString(", ")})" +
                if (f.bad.isEmpty()) "" else " ←包有问题：${f.bad}"
        }
        val sb = StringBuilder()
        sb.append("# ").append(p.name.ifBlank { p.id }).append("（").append(p.id).append("）\n")
        if (p.desc.isNotBlank()) sb.append(p.desc).append('\n')
        if (fns.isNotBlank()) sb.append("函数：\n").append(fns).append('\n')
        if (p.dir.isNotBlank()) sb.append("目录：").append(p.dir).append('\n')
        sb.append('\n').append(p.readme.take(6000))
        return ToolOutcome(true, sb.toString().trim(), Route.SANDBOX)
    } //返回技能用法

    /** 技能函数：先过 DSL 引擎校验+插值，cmd 逐行执行，http 直接发请求 */
    private fun skillExec(f: SkillFn, args: JSONObject): ToolOutcome {
        if (f.bad.isNotEmpty()) return ToolOutcome(false, "技能包校验没过：${f.bad}", Route.SANDBOX)
        val vals = LinkedHashMap<String, String>()
        f.params.forEach { (k, _) ->
            val v = args.optString(k, "")
            if (v.isEmpty()) return ToolOutcome(false, "缺少参数 $k（${f.name}）", Route.SANDBOX)
            vals[k] = v
        }
        val (ok, out) = Dsl.render(f.body, f.kind, f.params, Secret.all(), vals)
        if (!ok) return ToolOutcome(false, "技能模板校验失败：$out", Route.SANDBOX)
        if (f.kind == "http") return httpRaw(out)
        val lines = out.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.isEmpty()) return ToolOutcome(false, "插值后没有可执行命令", Route.SANDBOX)
        val sb = StringBuilder()
        var route = Route.SANDBOX
        for (l in lines) {
            val o = execShell(l)
            route = o.route
            sb.append(o.text).append('\n')
            if (!o.ok) return ToolOutcome(false, sb.toString().trim(), route)
        }
        return ToolOutcome(true, sb.toString().trim(), route)
    } //执行技能函数

    /** http 技能：报文照约定拆成 方法 / URL / header / body，不额外引 HTTP 库 */
    private fun httpRaw(text: String): ToolOutcome {
        val nl = text.indexOf('\n')
        val first = (if (nl < 0) text else text.substring(0, nl)).trim()
        val seg = first.split(" ", limit = 2)
        if (seg.size < 2) return ToolOutcome(false, "http 报文首行不合法", Route.SANDBOX)
        val method = seg[0].trim().uppercase()
        val url = seg[1].trim()
        val headers = ArrayList<Pair<String, String>>()
        var i = if (nl < 0) text.length else nl + 1
        var bodyStart = text.length
        while (i < text.length) {
            val e = text.indexOf('\n', i)
            val row = text.substring(i, if (e < 0) text.length else e).trim()
            if (row.isEmpty()) {
                bodyStart = if (e < 0) text.length else e + 1
                break
            }
            val c = row.indexOf(':')
            if (c > 0) headers.add(row.substring(0, c).trim() to row.substring(c + 1).trim())
            i = if (e < 0) text.length else e + 1
        }
        val body = if (bodyStart < text.length) text.substring(bodyStart) else ""
        return runCatching {
            val conn = URL(url).openConnection() as HttpURLConnection
            conn.requestMethod = method
            conn.connectTimeout = 20_000
            conn.readTimeout = 40_000
            conn.instanceFollowRedirects = true
            headers.forEach { (k, v) -> conn.setRequestProperty(k, v) }
            if (body.isNotEmpty() && method != "GET" && method != "HEAD") {
                conn.doOutput = true
                conn.outputStream.use { it.write(body.toByteArray()) }
            }
            val code = conn.responseCode
            val stream = if (code in 200..399) conn.inputStream else conn.errorStream
            val txt = runCatching { stream?.bufferedReader()?.use { it.readText() }.orEmpty() }
                .getOrDefault("")
            conn.disconnect()
            ToolOutcome(code in 200..299, "HTTP $code\n" + txt.take(6000), Route.SANDBOX)
        }.getOrElse { ToolOutcome(false, "请求失败：" + (it.message ?: it.javaClass.simpleName), Route.SANDBOX) }
    } //发 http 技能请求

    /** 存一条永久记忆：重复的直接告诉模型别啰嗦 */
    private fun memorySave(args: JSONObject): ToolOutcome {
        val t = args.optString("text").trim()
        if (t.isEmpty()) return ToolOutcome(false, "memory_save 需要 text 参数", Route.SANDBOX)
        val ok = Memory.add(t, "")
        return if (ok) ToolOutcome(true, "已记住：$t", Route.SANDBOX)
        else ToolOutcome(true, "这条已经记过了：$t", Route.SANDBOX)
    } //存记忆

    /** 按关键词查永久记忆：记忆可能几百条，模型看不到全部，缺细节时自己回查 */
    private fun memorySearch(args: JSONObject): ToolOutcome {
        val q = args.optString("query").trim()
        if (q.isEmpty()) return ToolOutcome(false, "memory_search 需要 query 参数", Route.SANDBOX)
        val total = Memory.rows.size
        if (total == 0) return ToolOutcome(true, "永久记忆是空的，没有可查的内容。", Route.SANDBOX)
        val limit = args.optInt("limit", 20)
        val hit = Memory.search(q, limit)
        if (hit.isEmpty()) {
            return ToolOutcome(
                true,
                "没有匹配「$q」的记忆（共 $total 条）。换个说法或拆成更短的关键词再试；确实没记过就说明该问用户了。",
                Route.SANDBOX
            )
        }
        val sb = StringBuilder("命中 ${hit.size} 条（共 $total 条记忆，按相关度排序）：\n")
        hit.forEach { sb.append("[id=").append(it.id).append("] ").append(it.text).append('\n') }
        return ToolOutcome(true, sb.toString().trimEnd(), Route.SANDBOX)
    } //搜记忆

    /** 删一条永久记忆：给 id 直接删；只给关键词时命中唯一一条才删，多条只列候选 */
    private fun memoryDelete(args: JSONObject): ToolOutcome {
        val id = args.optLong("id", 0L)
        if (id > 0L) {
            val hit = Memory.rows.firstOrNull { it.id == id }
                ?: return ToolOutcome(false, "没有 id=$id 的记忆，先用 memory_search 查一下 id", Route.SANDBOX)
            Memory.delete(id)
            return ToolOutcome(true, "已删除 [id=$id] ${hit.text}（还剩 ${Memory.rows.size} 条）", Route.SANDBOX)
        }
        val q = args.optString("query").trim()
        if (q.isEmpty()) return ToolOutcome(false, "memory_delete 需要 id 或 query 参数", Route.SANDBOX)
        val total = Memory.rows.size
        if (total == 0) return ToolOutcome(true, "永久记忆是空的，没有可删的内容。", Route.SANDBOX)
        val hit = Memory.search(q, 50)
        if (hit.isEmpty()) return ToolOutcome(true, "没有匹配「$q」的记忆（共 $total 条），无需删除。", Route.SANDBOX)
        if (hit.size > 1) {
            val sb = StringBuilder("「$q」命中 ${hit.size} 条，没有直接删，避免误删。确认删哪几条后按 id 逐条调用：\n")
            hit.forEach { sb.append("[id=").append(it.id).append("] ").append(it.text).append('\n') }
            return ToolOutcome(true, sb.toString().trimEnd(), Route.SANDBOX)
        }
        Memory.delete(hit[0].id)
        return ToolOutcome(true, "已删除 [id=${hit[0].id}] ${hit[0].text}（还剩 ${Memory.rows.size} 条）", Route.SANDBOX)
    } //删记忆

    /** SSH 专用工具分发：每个动作一个独立工具名，远端路径转义全在 Ssh 里做 */
    private fun sshTool(name: String, args: JSONObject): ToolOutcome {
        fun need(v: String, what: String): ToolOutcome? =
            if (v.isBlank()) ToolOutcome(false, "$name 需要 $what 参数", Route.SANDBOX) else null
        fun out(r: b.ai.device.shell.local.ShellResult) =
            ToolOutcome(r.ok, r.out.ifBlank { if (r.ok) "完成" else "失败（退出码 ${r.code}）" }, Route.SANDBOX)
        val path = args.optString("path").trim()
        val local = args.optString("local").trim()
        val cmd = args.optString("command")
        val timeout = args.optInt("timeout", 180).coerceIn(10, 1800) * 1000L
        return when (name) {
            SSH_CONNECT -> {
                val host = args.optString("host").trim()
                val user = args.optString("user").trim()
                val pass = args.optString("pass")
                when {
                    host.isBlank() -> ToolOutcome(false, "ssh_connect 需要 host", Route.SANDBOX)
                    user.isBlank() -> ToolOutcome(false, "ssh_connect 需要 user", Route.SANDBOX)
                    pass.isBlank() -> ToolOutcome(false, "ssh_connect 需要 pass", Route.SANDBOX)
                    else -> {
                        val r = b.ai.device.shell.remote.Ssh.save(host, args.optInt("port", 22), user, pass)
                        out(r.copy(out = if (r.ok) "连接已保存并验证通过：$user@$host\n" + r.out else r.out))
                    }
                }
            }
            SSH_LS -> need(path, "path") ?: out(b.ai.device.shell.remote.Ssh.ls(path, args.optInt("depth", 1)))
            SSH_READ -> need(path, "path") ?: out(b.ai.device.shell.remote.Ssh.read(path, args.optInt("max_lines", 0)))
            SSH_WRITE -> need(path, "path") ?: run {
                if (!args.has("content")) {
                    ToolOutcome(false, "ssh_write 需要 content（写空文件就传空字符串）", Route.SANDBOX)
                } else {
                    out(b.ai.device.shell.remote.Ssh.write(path, args.optString("content")))
                }
            }
            SSH_SUDO -> need(cmd, "command") ?: out(b.ai.device.shell.remote.Ssh.sudo(cmd, timeout))
            SSH_EXEC -> need(cmd, "command") ?: out(b.ai.device.shell.remote.Ssh.exec(cmd, timeout))
            SSH_GET -> need(path, "path") ?: need(local, "local") ?: out(b.ai.device.shell.remote.Ssh.pull(path, local))
            SSH_PUT -> need(local, "local") ?: need(path, "path") ?: out(b.ai.device.shell.remote.Ssh.push(local, path))
            else -> ToolOutcome(false, "未知 SSH 工具：$name", Route.SANDBOX)
        }
    } //ssh 分发

    /** MCP 能力调用：能力不在缓存 / 服务被删或停用都如实报错，不能静默当没这工具 */
    private fun mcpCall(full: String, args: JSONObject): ToolOutcome {
        if (!full.startsWith(MCP)) return ToolOutcome(false, "未知工具: $full", Route.SANDBOX)
        val t = Mcp.findTool(full)
            ?: return ToolOutcome(
                false,
                "MCP 能力 $full 不在本地缓存里：请到 设置 → 扩展 → MCP 服务 里点一次「刷新能力」。",
                Route.SANDBOX
            )
        val s = Mcp.serverOf(t) ?: return ToolOutcome(false, "MCP 服务已被删除：$full", Route.SANDBOX)
        if (!s.on) return ToolOutcome(false, "MCP 服务「${s.name}」已停用，本次调用没有发出去。", Route.SANDBOX)
        val text = Mcp.callTool(s, t.name, args)
        val err = Mcp.lastError
        if (err.isNotEmpty()) return ToolOutcome(false, "MCP 调用失败：$err", Route.SANDBOX)
        if (text.isBlank()) return ToolOutcome(false, "MCP 服务「${s.name}」没有返回内容", Route.SANDBOX)
        return ToolOutcome(true, text, Route.SANDBOX)
    } //调用 MCP 能力

    /** 搜索技能：action 分发到 搜索 / 提取正文 / 爬站 / 下载文件；平台表以后往里加分支即可 */
    private fun search(args: JSONObject): ToolOutcome {
        val provider = Search.selected
            ?: return ToolOutcome(
                false,
                "未启用联网搜索：请到 设置 → 扩展 → 搜索平台 里选一个平台并填好 Key。",
                Route.SANDBOX
            )
        val action = args.optString("action", "search").trim().lowercase().ifEmpty { "search" }
        //下载纯本地网络行为，不吃搜索平台的额度，也不要求平台支持
        if (action == "download") return downloadTo(args)
        if (action == "extract" || action == "crawl") {
            //正文提取与爬站目前只有 Tavily 提供
            if (provider.id != "tavily") {
                return ToolOutcome(
                    false,
                    "提取正文/爬站只支持 Tavily 平台（当前是 ${provider.label}）：" +
                        "请到 设置 → 扩展 → 搜索平台 切到 Tavily 后再试。",
                    Route.SANDBOX
                )
            }
            val key = Cfg.searchCfg("tavily", "key")
            val depth = args.optString("search_depth", "basic")
            val cap = args.optInt("max_chars", 0).let { if (it > 0) it else 4000 }
            val text = if (action == "extract") {
                val urls = args.optString("urls").split(Regex("[\\s,，]+"))
                    .map { it.trim() }.filter { it.startsWith("http") }
                if (urls.isEmpty()) {
                    return ToolOutcome(false, "extract 需要 urls：给一个或多个 http(s) 网址", Route.SANDBOX)
                }
                Tavily.extract(key, urls, depth, cap)
            } else {
                val url = args.optString("url").trim()
                if (url.isEmpty()) {
                    return ToolOutcome(false, "crawl 需要 url：给起始网址", Route.SANDBOX)
                }
                Tavily.crawl(key, url, args.optInt("max_depth", 1), args.optInt("max_results", 10), depth, cap)
            }
            val ok = !text.startsWith("未配置") && !text.startsWith("提取失败") && !text.startsWith("爬取失败")
            return ToolOutcome(ok, text, Route.SANDBOX)
        }
        val query = args.optString("query").trim()
        if (query.isEmpty()) return ToolOutcome(false, "搜索词为空（action=search 需要 query）", Route.SANDBOX)
        val n = args.optInt("max_results", 5).coerceIn(1, 10)
        var r = when (provider.id) {
            "tavily" -> Tavily.search(
                key = Cfg.searchCfg("tavily", "key"),
                query = query,
                maxResults = n,
                depth = args.optString("search_depth", "basic"),
                topic = args.optString("topic", "general"),
                days = args.optInt("days", 0).takeIf { it > 0 }
            )
            "bing" -> Bing.search(query, n)
            "google" -> GoogleCse.search(
                key = Cfg.searchCfg("google", "key"),
                cx = Cfg.searchCfg("google", "cx"),
                query = query,
                maxResults = n
            )
            "serper" -> Serper.search(Cfg.searchCfg("serper", "key"), query, n)
            "brave" -> Brave.search(Cfg.searchCfg("brave", "key"), query, n)
            "bocha" -> Bocha.search(Cfg.searchCfg("bocha", "key"), query, n)
            "searxng" -> Searxng.search(
                baseUrl = Cfg.searchCfg("searxng", "base"),
                key = Cfg.searchCfg("searxng", "key"),
                query = query,
                maxResults = n
            )
            "baidu" -> HtmlEngines.baidu(query, n)
            "sogou" -> HtmlEngines.sogou(query, n)
            "so360" -> HtmlEngines.so360(query, n)
            "ddg" -> HtmlEngines.ddg(query, n)
            "jina" -> HtmlEngines.jina(Cfg.searchCfg("jina", "key"), query)
            "exa" -> HtmlEngines.exa(Cfg.searchCfg("exa", "key"), query, n)
            //新增平台在这里加分支，同时在 net/search/Search.kt 的 providers 里登记
            else -> "搜索失败：平台 ${provider.id} 还没接入"
        }
        //选中的平台挂了（限流 / 验证码 / Key 失效）就换免 Key 的备选再试一次
        if (r.startsWith("没搜到结果") || r.startsWith("搜索失败")) {
            val first = r
            val backup = listOf(
                "bing" to { HtmlEngines.bingWeb(query, n) },
                "baidu" to { HtmlEngines.baidu(query, n) },
                "so360" to { HtmlEngines.so360(query, n) },
                "ddg" to { HtmlEngines.ddg(query, n) }
            )
            for ((id, run) in backup) {
                if (id == provider.id) continue
                val alt = runCatching(run).getOrElse { continue }
                if (!alt.startsWith("没搜到结果") && !alt.startsWith("搜索失败")) {
                    return ToolOutcome(
                        true,
                        alt + "\n\n（以上结果来自备用引擎 " + Search.byId(id)?.label.orEmpty() +
                            "：" + provider.label + " 本次失败：" + first.take(120) + "）",
                        Route.SANDBOX
                    )
                }
            }
            //全都失败：把首选平台的原始错误原样带回去，便于用户判断是 Key 还是网络
            return ToolOutcome(false, first, Route.SANDBOX)
        }
        return ToolOutcome(!r.startsWith("未配置") && !r.startsWith("搜索失败"), r, Route.SANDBOX)
    } //联网搜索 / 抓取 / 下载

    /** 把多模态生成丢到 IO 线程跑：视频要轮询几分钟，不能占调用方线程 */
    private fun mmRun(block: () -> b.ai.net.mm.MmResult): ToolOutcome {
        val r = runCatching {
            kotlinx.coroutines.runBlocking(kotlinx.coroutines.Dispatchers.IO) { block() }
        }.getOrElse { b.ai.net.mm.MmResult.fail("生成失败：${it.message}") }
        return ToolOutcome(r.ok, r.message, Route.SANDBOX)
    } //多模态执行包装

    /** 文生图 */
    private fun genImage(args: JSONObject): ToolOutcome {
        val prompt = args.optString("prompt").trim()
        if (prompt.isEmpty()) return ToolOutcome(false, "生图需要 prompt。", Route.SANDBOX)
        return mmRun {
            ImageGen.generate(
                prompt = prompt,
                size = args.optString("size").trim(),
                n = args.optInt("n", 1)
            )
        }
    } //文生图

    /** 文生视频 */
    private fun genVideo(args: JSONObject): ToolOutcome {
        val prompt = args.optString("prompt").trim()
        if (prompt.isEmpty()) return ToolOutcome(false, "生视频需要 prompt。", Route.SANDBOX)
        return mmRun {
            VideoGen.generate(
                prompt = prompt,
                size = args.optString("size").trim(),
                seconds = args.optInt("seconds", 0)
            )
        }
    } //文生视频

    /** 文本转语音 */
    private fun genSpeech(args: JSONObject): ToolOutcome {
        val text = args.optString("text").trim()
        if (text.isEmpty()) return ToolOutcome(false, "生语音需要 text。", Route.SANDBOX)
        return mmRun {
            VoiceGen.generate(
                text = text,
                voice = args.optString("voice").trim(),
                format = args.optString("format").trim()
            )
        }
    } //文本转语音

    /** 把 URL 指向的文件下载到本机：out 留空就落到工作区 downloads/ 下 */
    private fun downloadTo(args: JSONObject): ToolOutcome {
        val url = args.optString("url").trim()
        if (!url.startsWith("http")) return ToolOutcome(false, "download 需要 url：http(s) 地址", Route.SANDBOX)
        val name = url.substringAfterLast('/').substringBefore('?').substringBefore('#')
            .ifBlank { "download-${System.currentTimeMillis()}" }
        val raw = args.optString("out").trim().ifBlank {
            val base = runCatching { Workspace.path() }.getOrDefault("").ifBlank { "/sdcard/Download" }
            "$base/downloads/$name"
        }
        val f = java.io.File(Workspace.resolve(raw))
        val msg = runCatching {
            f.parentFile?.mkdirs()
            val c = java.net.URL(url).openConnection() as java.net.HttpURLConnection
            c.connectTimeout = 15_000
            c.readTimeout = 60_000
            c.instanceFollowRedirects = true
            c.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android) Baicodex")
            val code = c.responseCode
            if (code !in 200..299) return@runCatching "下载失败：HTTP $code $url"
            c.inputStream.use { ins -> f.outputStream().use { outs -> ins.copyTo(outs) } }
            "已下载：$url\n保存到：${f.absolutePath}\n体积：${f.length()} 字节"
        }.getOrElse { "下载失败：${it.message}" }
        return ToolOutcome(!msg.startsWith("下载失败"), msg, routeNow())
    } //下载文件到本机

    /** 12306 查询：只读网络请求，走应用身份，不需要 root / Shizuku */
    private fun rail(a: JSONObject): ToolOutcome {
        val text = runCatching {
            Rail.run(
                action = a.optString("action", "tickets"),
                from = a.optString("from"),
                to = a.optString("to"),
                date = a.optString("date"),
                middle = a.optString("middle").takeIf { it.isNotBlank() },
                trainType = a.optString("type").takeIf { it.isNotBlank() },
                sort = a.optString("sort").takeIf { it.isNotBlank() },
                limit = a.optInt("limit", 10),
                trainNo = a.optString("train_no").takeIf { it.isNotBlank() }
            )
        }.getOrElse { return ToolOutcome(false, "查询失败：${it.message}", Route.SANDBOX) }
        val ok = !FAIL_HEADS.any { text.startsWith(it) }
        return ToolOutcome(ok, text, Route.SANDBOX)
    } //火车票查询

    private val FAIL_HEADS = listOf(
        "查询失败", "找不到", "日期格式不对", "中转要指定", "没查到经停站", "第一段", "第二段"
    )

    /** 屏幕操作：全部动作走 A11y；没权限就置位让界面弹引导，而不是只回一句失败 */
    private fun screen(a: JSONObject): ToolOutcome {
        val act = a.optString("action", "see").lowercase()
        //胶囊常驻开关：不吃无障碍检查，不然 quiet 在服务挂掉时收不回来
        if (act == "start" || act == "begin") {
            val given = a.optString("text").trim()
            val t = given.ifEmpty { b.ai.App.self.getString(b.ai.R.string.ag_capsule_fmt, label(SCREEN)) }
            b.ai.device.sys.host.Capsule.begin(t)
            return ToolOutcome(
                true,
                "胶囊已常驻：「$t」。接着一步步操作，全部做完再调 screen action=quiet 收起。",
                Route.SANDBOX
            )
        }
        if (act == "quiet" || act == "stop" || act == "end") {
            b.ai.device.sys.host.Capsule.end()
            return ToolOutcome(true, "胶囊已收起。", Route.SANDBOX)
        }
        if (!b.ai.device.sys.a11y.A11y.ready()) {
            b.ai.device.sys.a11y.A11y.askPerm()
            return ToolOutcome(
                false,
                "无障碍服务没开，屏幕操作跑不通。已经给用户弹了引导弹窗，等用户开启后再试。" +
                    "现在也可以改用 exec_shell（uiautomator dump / input tap / screencap），但那需要 Shizuku 或 Root。",
                Route.SANDBOX
            )
        }
        val t = when (act) {
            "see", "shot2" -> b.ai.device.sys.a11y.A11y.dump(400, a.optBoolean("all", false)) + "\n截图: " + b.ai.device.sys.a11y.A11y.shot(shotFile())
            "tree", "dump" -> b.ai.device.sys.a11y.A11y.dump(400, a.optBoolean("all", false))
            "shot", "screenshot" -> "截图: " + b.ai.device.sys.a11y.A11y.shot(shotFile())
            "tap", "click" -> b.ai.device.sys.a11y.A11y.tap(a.optInt("x", -1), a.optInt("y", -1))
            "long", "longpress" -> b.ai.device.sys.a11y.A11y.longPress(
                a.optInt("x", -1), a.optInt("y", -1), a.optInt("dur", 800).toLong()
            )
            "swipe" -> b.ai.device.sys.a11y.A11y.swipe(
                a.optInt("x", -1), a.optInt("y", -1), a.optInt("x2", -1), a.optInt("y2", -1),
                a.optInt("dur", 300).toLong()
            )
            "text", "input" -> b.ai.device.sys.a11y.A11y.input(a.optString("text"))
            "key" -> b.ai.device.sys.a11y.A11y.global(a.optString("key", "back"))
            "launch", "open" -> launchApp(a.optString("app"))
            "apps", "list" -> apps(a.optString("app"))
            else -> "不支持的 action：$act（可用 see / tree / shot / tap / long / swipe / text / key / launch / apps / start / quiet）"
        }
        //失败判定要覆盖前置检查的新文案（坐标无效 / 熄屏 / 锁屏 / 越界），否则模型会当成成功继续往下点
        val bad = listOf("未开启", "失败", "不支持", "拿不到", "无效", "熄的", "锁屏", "超出屏幕").any { t.contains(it) }
        return ToolOutcome(!bad, t, Route.SANDBOX)
    } //屏幕操作分发

    /** 截图落盘到私有目录 img/shots，路径回给模型；勾了图片输入的模型可以据此看图 */
    private fun shotFile(): java.io.File =
        java.io.File(Layout.dir(b.ai.App.self, Layout.SHOT), "shot-" + System.currentTimeMillis() + ".jpg")

    /** 按包名或名字拉起应用 */
    private fun launchApp(key: String): String {
        val c = b.ai.App.self
        val k = key.trim()
        if (k.isEmpty()) return "缺少 app 参数：给包名（如 com.tencent.mm），不确定就先 action=apps"
        val pm = c.packageManager
        var i = if (k.contains('.')) runCatching { pm.getLaunchIntentForPackage(k) }.getOrNull() else null
        if (i == null) {
            val hit = runCatching {
                pm.getInstalledApplications(0).firstOrNull { app ->
                    val label = runCatching { pm.getApplicationLabel(app).toString() }.getOrDefault("")
                    label.contains(k, true) || app.packageName.contains(k, true)
                }
            }.getOrNull()
            i = hit?.let { runCatching { pm.getLaunchIntentForPackage(it.packageName) }.getOrNull() }
        }
        val intent = i ?: return "没找到这个应用：$k（用 action=apps 看能启动哪些）"
        val err = runCatching {
            c.startActivity(intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
        }.exceptionOrNull()
        if (err != null) return "启动失败：${err.message}"
        return "已启动 " + (intent.component?.packageName ?: k)
    } //启动应用

    /** 列出可启动的应用：名字 → 包名 */
    private fun apps(filter: String): String {
        val pm = b.ai.App.self.packageManager
        val kw = filter.trim()
        val rows = runCatching {
            pm.getInstalledApplications(0).mapNotNull { app ->
                runCatching { pm.getLaunchIntentForPackage(app.packageName) }.getOrNull()
                    ?: return@mapNotNull null
                val label = runCatching { pm.getApplicationLabel(app).toString() }
                    .getOrDefault(app.packageName)
                if (kw.isNotBlank() && !label.contains(kw, true) && !app.packageName.contains(kw, true)) {
                    return@mapNotNull null
                }
                "$label → ${app.packageName}"
            }.sorted()
        }.getOrDefault(emptyList())
        if (rows.isEmpty()) return "没有匹配的可启动应用"
        val head = rows.take(120).joinToString("\n")
        return if (rows.size > 120) head + "\n（共 ${rows.size} 个，只列前 120）" else head
    } //列出可启动应用

    private fun FileOps.Out.toOutcome() = ToolOutcome(ok, text, route)

    /** 压缩 / 解压：action 分流，未给输出路径就按源路径推导 */
    private fun zipOp(a: JSONObject): ToolOutcome {
        val act = a.optString("action", "zip").lowercase()
        if (act == "unzip") {
            val z = a.optString("path").trim()
            if (z.isEmpty()) return ToolOutcome(false, "unzip 需要 path（zip 文件路径）", Route.SANDBOX)
            val to = a.optString("to").trim()
                .ifEmpty { z.removeSuffix(".zip").removeSuffix(".ZIP") + "_unzip" }
            return FileOps.unzip(z, to).toOutcome()
        }
        val paths = a.optString("paths").trim()
        if (paths.isEmpty()) return ToolOutcome(false, "zip 需要 paths（要打包的路径，逗号分隔）", Route.SANDBOX)
        val out = a.optString("out").trim().ifEmpty {
            paths.split(',').first().trim().trimEnd('/') + ".zip"
        }
        return FileOps.zip(paths, out).toOutcome()
    } //压缩解压

    /** 剪贴板：get 读、set 写，失败统一以「失败」开头由调用方判 ok */
    private fun clip(a: JSONObject): ToolOutcome {
        val act = a.optString("action", "get").lowercase()
        val t = if (act == "set") b.ai.device.sys.probe.Device.clipSet(a.optString("text"))
        else b.ai.device.sys.probe.Device.clipGet()
        return ToolOutcome(!t.startsWith("失败"), t, Route.SANDBOX)
    } //剪贴板

    /** 设备控制：单工具 action 分发，实现体在 device/sys/hw，返回自带失败日志 */
    private fun device(a: JSONObject): ToolOutcome {
        val act = a.optString("action").trim()
        if (act.isEmpty()) return ToolOutcome(false, "缺少 action（要执行哪个硬件动作）", Route.SANDBOX)
        val r = b.ai.device.sys.hw.Hw.run(act, a)
        val route = if (b.ai.device.sys.hw.Hw.appLevel(act)) Route.SANDBOX else when (Cfg.workMode) {
            WorkMode.ROOT -> Route.ROOT
            WorkMode.SHIZUKU -> Route.SHIZUKU
            WorkMode.NORMAL -> Route.SANDBOX
        }
        return ToolOutcome(r.ok, r.text, route)
    } //设备控制

    /** 打开链接 / 分享：url 走浏览器，share 走系统分享面板 */
    private fun openLink(a: JSONObject): ToolOutcome {
        val act = a.optString("action", "url").lowercase()
        val t = if (act == "share") b.ai.device.sys.probe.Device.shareText(a.optString("text"))
        else b.ai.device.sys.probe.Device.openUrl(a.optString("url"))
        return ToolOutcome(!t.startsWith("失败"), t, Route.SANDBOX)
    } //打开或分享

    /** 通知：list 读今日通知（可按应用筛），send 发一条本地通知给用户 */
    private fun noti(a: JSONObject): ToolOutcome {
        val act = a.optString("action", "list").lowercase()
        if (act == "send") {
            val t = b.ai.device.sys.probe.Device.sendNoti(a.optString("title"), a.optString("text"))
            return ToolOutcome(!t.startsWith("失败"), t, Route.SANDBOX)
        }
        return ToolOutcome(true, b.ai.device.sys.probe.Device.notiList(a.optInt("limit", 30), a.optString("app")), Route.SANDBOX)
    } //通知

    /** 直发 HTTP：不依赖 curl，headers 每行一个「名: 值」，返回状态码与正文前 8000 字 */
    /** net_ping：native TCP 建连计时，普通权限可跑 */
    private fun netPing(a: JSONObject): ToolOutcome {
        val host = a.optString("host").trim()
        if (host.isEmpty()) return ToolOutcome(false, "缺少 host", Route.SANDBOX)
        val port = a.optInt("port", 443).coerceIn(1, 65535)
        val count = a.optInt("count", 3).coerceIn(1, 10)
        val ms = a.optInt("timeout", 3000).coerceIn(500, 30_000)
        val r = Net.ping(host, port, count, ms)
        return ToolOutcome(!r.startsWith("失败"), r, Route.SANDBOX)
    } //测延迟
    /** net_curl：任意方法 + 自定义头，回状态码、原始响应头与正文 */
    private fun netCurl(a: JSONObject): ToolOutcome {
        val url = a.optString("url").trim()
        if (url.isEmpty()) return ToolOutcome(false, "缺少 url", Route.SANDBOX)
        val method = a.optString("method", "GET").trim().uppercase().ifEmpty { "GET" }
        val ms = a.optInt("timeout", 15_000).coerceIn(1_000, 120_000)
        val max = a.optInt("max", 20_000).coerceIn(200, 1_000_000)
        //save_to：要存二进制（apk / zip / 图片）就走原生流拷贝，不能先转文本
        val save = a.optString("save_to").trim()
        if (save.isNotEmpty() && method == "GET") return saveUrl(url, a.optString("headers"), save)
        val r = Net.curl(method, url, a.optString("headers"), a.optString("body"), ms, max)
        val code = r.removePrefix("HTTP ").substringBefore('\n').trim().toIntOrNull()
        return ToolOutcome(code != null && code < 400, r, Route.SANDBOX)
    } //发 curl
    /** 把 URL 的内容原样存到本机文件（二进制安全，跟 30x 跳转）；返回路径与大小 */
    private fun saveUrl(url: String, headers: String, out: String): ToolOutcome = runCatching {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.instanceFollowRedirects = true
        conn.connectTimeout = 20_000
        conn.readTimeout = 120_000
        headers.lines().forEach { line ->
            val i = line.indexOf(':')
            if (i > 0) conn.setRequestProperty(line.substring(0, i).trim(), line.substring(i + 1).trim())
        }
        val f = java.io.File(Workspace.resolve(out))
        f.parentFile?.mkdirs()
        val code = conn.responseCode
        val stream = if (code in 200..399) conn.inputStream else conn.errorStream
        if (code !in 200..299) {
            conn.disconnect()
            return ToolOutcome(false, "HTTP $code，没有保存", Route.SANDBOX)
        }
        val n = stream?.use { ins -> java.io.FileOutputStream(f).use { outs -> ins.copyTo(outs) } } ?: 0L
        conn.disconnect()
        ToolOutcome(true, "已保存 $code → ${f.absolutePath}（$n 字节）", Route.SANDBOX)
    }.getOrElse {
        ToolOutcome(false, "下载失败：" + (it.message ?: it.javaClass.simpleName), Route.SANDBOX)
    } //保存到本机

    /** net_page：native 抓 HTML 后转纯文本 */
    private fun netPage(a: JSONObject): ToolOutcome {
        val url = a.optString("url").trim()
        if (url.isEmpty()) return ToolOutcome(false, "缺少 url", Route.SANDBOX)
        val ms = a.optInt("timeout", 15_000).coerceIn(1_000, 120_000)
        val max = a.optInt("max", 20_000).coerceIn(200, 200_000)
        val r = Net.page(url, ms, max)
        return ToolOutcome(!r.startsWith("失败"), r, Route.SANDBOX)
    } //抓正文

    private fun httpFetch(a: JSONObject): ToolOutcome {
        val url = a.optString("url").trim()
        if (url.isEmpty()) return ToolOutcome(false, "缺少 url", Route.SANDBOX)
        val method = a.optString("method", "GET").trim().uppercase().ifEmpty { "GET" }
        val body = a.optString("body")
        val heads = ArrayList<Pair<String, String>>()
        a.optString("headers").lines().forEach { line ->
            val i = line.indexOf(':')
            if (i > 0) heads.add(line.substring(0, i).trim() to line.substring(i + 1).trim())
        }
        //save_to：GET 直接流式落盘，保证二进制不被当文本糟蹋
        val save = a.optString("save_to").trim()
        if (save.isNotEmpty() && method == "GET") {
            return saveUrl(url, a.optString("headers"), save)
        }
        return runCatching {
            val conn = URL(url).openConnection() as java.net.HttpURLConnection
            conn.requestMethod = method
            conn.connectTimeout = 20_000
            conn.readTimeout = 45_000
            conn.instanceFollowRedirects = true
            heads.forEach { (k, v) -> conn.setRequestProperty(k, v) }
            if (body.isNotEmpty() && method != "GET" && method != "HEAD") {
                conn.doOutput = true
                conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            }
            val code = conn.responseCode
            val stream = if (code in 200..399) conn.inputStream else conn.errorStream
            val text = runCatching { stream?.bufferedReader()?.use { it.readText() }.orEmpty() }.getOrDefault("")
            val ctype = conn.contentType.orEmpty()
            conn.disconnect()
            val head = "HTTP $code" + if (ctype.isNotEmpty()) "（$ctype）" else ""
            val cut = if (text.length > 8000) text.take(8000) + "\n…已截断（共 ${text.length} 字符）" else text
            ToolOutcome(code in 200..299, "$head\n$cut", Route.SANDBOX)
        }.getOrElse {
            ToolOutcome(false, "请求失败：" + (it.message ?: it.javaClass.simpleName), Route.SANDBOX)
        }
    } //直发 HTTP

    /**
     * 查看终端会话最近的回显：命令卡住 / 看不到进度时先调它。
     * 只读，不改状态，所以计划模式下也允许。
     */
    private fun termView(a: JSONObject): ToolOutcome {
        val r = Term.view(a.optString("session"), a.optInt("tail", 80))
        return ToolOutcome(r.ok, r.out, routeNow())
    } //查看终端内容

    /**
     * 向终端会话 stdin 写文本：分页器发 q、交互确认 y/n、REPL 输入等。
     * 会改变会话状态，计划模式下被 PLAN_OFF 拦掉。
     */
    private fun termSend(a: JSONObject): ToolOutcome {
        val text = a.optString("text")
        if (text.isEmpty()) return ToolOutcome(false, "text 为空：要写什么就传什么，例如 q、y、help", Route.SANDBOX)
        val r = Term.send(a.optString("session"), text, a.optBoolean("enter", false))
        return ToolOutcome(r.ok, r.out, routeNow())
    } //向终端输入

    private fun apk(a: JSONObject): ToolOutcome {
        val r = Apk.run(
            a.optString("action", "info"), a.optString("path"),
            a.optString("keyword"), a.optInt("limit", 60),
            a.optString("out")   //jadx 反编译产物目录，留空则用 apk 同级「包名-jadx」
        )
        return ToolOutcome(r.ok, r.text, Route.SANDBOX)
    } //看安装包

    private fun browse(a: JSONObject): ToolOutcome {
        val t = b.ai.device.web.Browser.run(
            a.optString("action", "open"), a.optString("url"), a.optString("text"),
            a.optString("target"), a.optString("script"), a.optInt("limit", 4000)
        )
        return ToolOutcome(!t.startsWith("失败"), t, Route.SANDBOX)
    } //浏览网页

    private fun execShell(
        command: String, path: String = "", session: String = "", keys: String = "",
        timeoutSec: Int = 120, env: String = "", stdin: String = ""
    ): ToolOutcome {
        //功能键：只往会话里打信号，不执行新命令
        if (keys.isNotBlank()) {
            val r = Term.keys(keys, session)
            return ToolOutcome(r.ok, r.out, routeNow())
        }
        if (command.isBlank()) return ToolOutcome(false, "命令为空", Route.SANDBOX)
        //计划模式一律不许落盘：带写操作的命令直接拒，只放过只读命令
        if (modeNow() == AgentMode.PLAN) {
            val hit = PLAN_WRITE.find { command.contains(it) }
            //重定向只拦真正落盘的目标，/dev/null 与 2>&1 放过
            val sink = REDIRECT.findAll(command)
                .map { it.groupValues[1] }
                .firstOrNull { it != "/dev/null" && it != "&1" && it != "&2" }
            val bad = hit ?: sink
            if (bad != null) {
                return ToolOutcome(
                    false,
                    "计划模式下不允许改动文件（命中「${bad.trim()}」），本次命令没有执行；先出计划，用户确认后再动手。",
                    Route.SANDBOX
                )
            }
        }
        //env：每行一个 K=V，拼成 export 前缀；只影响本次命令（常驻会话里同样能看见）
        var cmd0 = command
        if (env.isNotBlank()) {
            val pre = env.lines().map { it.trim() }
                .filter { it.contains('=') && !it.startsWith("#") && it.substringBefore('=').isNotBlank() }
                .joinToString("; ") { "export " + it }
            if (pre.isNotEmpty()) cmd0 = pre + "; " + cmd0
        }
        //stdin：先落到缓存文件再重定向进去，绕开各通道的引号地狱
        if (stdin.isNotEmpty()) {
            val tmp = java.io.File(App.self.cacheDir, "stdin-" + System.currentTimeMillis() + ".txt")
            runCatching { tmp.writeText(stdin) }.onFailure {
                return ToolOutcome(false, "stdin 落临时文件失败：" + (it.message ?: "未知错误"), Route.SANDBOX)
            }
            cmd0 = cmd0 + " < '" + tmp.absolutePath + "'"
        }
        //超时：默认 120 秒，钳 5-1800 秒，跳过大文件构建、apt install 时给足
        val ms = timeoutSec.coerceIn(5, 1800) * 1000L
        //绑了工作区就先把 cwd 切进去：模型只写相对路径也能跑对
        //显式要会话或指定目录 → 走常驻会话：cd / export 跨调用保持，还能被 keys 打断
        if (session.isNotBlank() || path.isNotBlank()) {
            val name = session.ifBlank { "main" }
            val r = Term.exec(cmd0, path, name, ms)
            val dir = Term.cwdOf(name).ifBlank { path }
            val head = "[" + Cfg.workMode.label + " · 会话 " + name + "] exit=" + r.code +
                " · cwd=" + dir.ifBlank { "未绑工作区" } + "\n\$ " + echoCmd(cmd0) + "\n"
            return ToolOutcome(r.ok, head + r.out, routeNow())
        }
        val cmd = Workspace.wrap(cmd0)
        return when (Cfg.workMode) {
            WorkMode.ROOT -> {
                val r = Root.run(cmd, timeoutMs = ms)
                ToolOutcome(r.ok, shellHead("root", r.code, cmd0) + r.out, Route.ROOT)
            } //root 身份：一次 su -c
            WorkMode.SHIZUKU -> {
                val r = Shiz.run(cmd, timeoutMs = ms)
                ToolOutcome(r.ok, shellHead("Shizuku", r.code, cmd0) + r.out, Route.SHIZUKU)
            } //shell 身份：Shizuku 用户服务
            WorkMode.NORMAL -> {
                val r = Shell.run(cmd, timeoutMs = ms)
                //exec_shell 是应用身份的 sh，命令里的路径原样交给内核：零宽只作用于文件四件套，
                //命令直连 Android/data 或 obb 时失败必须说清原因，别让模型以为是零宽没开
                val lack = !r.ok && !Router.allFiles() &&
                    (cmd0.contains("/Android/data") || cmd0.contains("/Android/obb"))
                val extra = if (lack) {
                    "\n（exec_shell 走原路径，零宽变换只对 read_file / write_file / make_dir / delete_file 生效；" +
                        "这个目录请改用那几个工具，或在设置 → 权限 里打开「所有文件访问」）"
                } else ""
                ToolOutcome(r.ok, shellHead("沙箱", r.code, cmd0) + r.out + extra, Route.SANDBOX)
            } //应用身份：sh
        }
    } //exec_shell：不自动降级，权限不足直接把错误回给模型

    /** 执行头：通道 + 退出码 + 实际 cwd + 命令原文，模型不用猜命令跑在哪、跑的是什么 */
    private fun shellHead(tag: String, code: Int, command: String): String {
        val dir = runCatching { Workspace.path() }.getOrDefault("")
        val where = if (dir.isBlank()) "未绑工作区" else dir
        return "[$tag] exit=$code · cwd=$where\n\$ " + echoCmd(command) + "\n"
    } //通道与命令回显

    /** 命令原文压成一行：多行命令也只看得到前后文，换个行当分隔 */
    private fun echoCmd(command: String): String {
        val one = command.replace("\r", " ").replace("\n", " ⏎ ")
        return if (one.length > 300) one.take(300) + "…" else one
    } //命令回显

    /** 当前执行通道对应的 Route：结果卡片上的标签跟它走 */
    private fun routeNow(): Route = when (Cfg.workMode) {
        WorkMode.ROOT -> Route.ROOT
        WorkMode.SHIZUKU -> Route.SHIZUKU
        else -> Route.SANDBOX
    } //当前通道

    private fun execLinux(command: String): ToolOutcome {
        if (command.isBlank()) return ToolOutcome(false, "命令为空", Route.SANDBOX)
        val r = Linux.run(Workspace.wrap(command))
        return ToolOutcome(r.ok, shellHead("Ubuntu", r.code, command) + r.out, Route.SANDBOX)
    } //linux_shell：在自带 Ubuntu 里跑，/sdcard 是同一条路径

    /** 米家台账：list 看本地、sync 拉云端、add 手工补（没有云端也能局域网直连） */
    private fun miDevices(a: JSONObject): ToolOutcome {
        val act = a.optString("action", "list").trim().lowercase()
        if (act == "sync") {
            val r = MiHome.sync()
            val ok = !r.startsWith("还没登录") && !r.contains("没拉到")
            return ToolOutcome(ok, r, Route.SANDBOX)
        }
        if (act == "add") {
            val did = a.optString("did").trim()
            val ip = a.optString("ip").trim()
            val tok = a.optString("token").trim()
            if (did.isEmpty() || ip.isEmpty() || tok.isEmpty()) {
                return ToolOutcome(false, "add 需要 did、ip、token 三个参数", Route.SANDBOX)
            }
            val err = MiHome.addManual(did, ip, tok, a.optString("name").trim())
            return ToolOutcome(err.isEmpty(), err.ifEmpty { "已加入台账：$did @ $ip" }, Route.SANDBOX)
        }
        val rows = MiStore.load()
        val sb = StringBuilder()
        sb.append("登录态：").append(if (MiAuth.logged()) "已登录" else "未登录（只能用手工补的带 token 设备）").append('\n')
        if (rows.isEmpty()) {
            sb.append("台账里没有设备。action=sync 拉云端，或 action=add 手工补一台。")
            return ToolOutcome(true, sb.toString(), Route.SANDBOX)
        }
        sb.append("共 ${rows.size} 台：\n")
        rows.forEach { r ->
            sb.append("- ").append(r.did).append(" · ").append(r.name.ifEmpty { "未命名" })
            if (r.model.isNotEmpty()) sb.append(" · ").append(r.model)
            sb.append(" · ").append(if (r.ip.isEmpty()) "IP 未知" else r.ip)
            sb.append(" · ").append(if (r.online) "在线" else "离线")
            sb.append(" · ").append(if (MiStore.token(r.did).isEmpty()) "无 token" else "有 token")
            if (r.roomName.isNotEmpty()) sb.append(" · ").append(r.roomName)
            sb.append('\n')
        }
        return ToolOutcome(true, sb.toString().trimEnd(), Route.SANDBOX)
    } //米家台账

    /** 局域网扫描：只回填 IP 与在线状态，协议细节全在 C++ 侧 */
    private fun miScan(a: JSONObject): ToolOutcome {
        val ms = a.optInt("timeout", 2500).coerceIn(500, 10_000)
        if (MiStore.load().isEmpty()) {
            return ToolOutcome(false, "台账里没有设备，先 mijia_devices 的 sync / add", Route.SANDBOX)
        }
        val hit = MiHome.lanScan(ms)
        val t = if (hit == 0) {
            "扫了 ${ms}ms，没有设备应答（不在同一网段，或设备没开局域网协议）"
        } else {
            "扫到 $hit 台，IP 已回填台账"
        }
        return ToolOutcome(true, t, Route.SANDBOX)
    } //局域网扫描

    /** 读属性：局域网优先、云端兜底都是 MiHome 内部的事，这里只报结果 */
    /** 米家设备标识：优先 did；没给就用 name 去台账里找（模型常只记得设备名） */
    private fun miDidOf(a: JSONObject): String {
        val raw = a.optString("did").trim().ifEmpty { a.optString("name").trim() }
        if (raw.isEmpty()) return ""
        //长得像 did（纯数字 / 长十六进制）就直接用，不必查台账
        if (raw.matches(Regex("^-?[0-9]+$")) || raw.matches(Regex("^[0-9a-fA-F]{8,}$"))) return raw
        val rows = runCatching { MiStore.load() }.getOrElse { emptyList() }
        return rows.firstOrNull { it.did == raw }?.did
            ?: rows.firstOrNull { it.name.equals(raw, true) }?.did
            ?: rows.firstOrNull { it.name.isNotEmpty() && (it.name.contains(raw) || raw.contains(it.name)) }?.did
            ?: raw
    } //设备标识

    private fun miRead(a: JSONObject): ToolOutcome {
        val did = miDidOf(a)
        if (did.isEmpty()) return ToolOutcome(false, "缺少 did（或 name），先调 mijia_devices 拿", Route.SANDBOX)
        val siid = a.optInt("siid", -1)
        val piid = a.optInt("piid", -1)
        if (siid < 0 || piid < 0) return ToolOutcome(false, "siid / piid 必须是非负整数", Route.SANDBOX)
        val v = MiHome.read(did, siid, piid)
            ?: return ToolOutcome(false, "读不到属性（设备离线、token 失效，或云端没登录）", Route.SANDBOX)
        return ToolOutcome(true, "did=$did siid=$siid piid=$piid → $v", Route.SANDBOX)
    } //读属性

    /** 写属性：会真改设备状态，计划模式下已被 PLAN_OFF 拦掉 */
    private fun miWrite(a: JSONObject): ToolOutcome {
        val did = miDidOf(a)
        if (did.isEmpty()) return ToolOutcome(false, "缺少 did（或 name），先调 mijia_devices 拿", Route.SANDBOX)
        val siid = a.optInt("siid", -1)
        val piid = a.optInt("piid", -1)
        if (siid < 0 || piid < 0) return ToolOutcome(false, "siid / piid 必须是非负整数", Route.SANDBOX)
        val v = valueOf(a.optString("value"))
        val err = MiHome.write(did, siid, piid, v)
        return ToolOutcome(err == null, err ?: "已写入：did=$did siid=$siid piid=$piid = $v", Route.SANDBOX)
    } //写属性

    /** 调动作：args 支持 JSON 数组与逗号分隔两种写法 */
    private fun miAction(a: JSONObject): ToolOutcome {
        val did = miDidOf(a)
        if (did.isEmpty()) return ToolOutcome(false, "缺少 did（或 name），先调 mijia_devices 拿", Route.SANDBOX)
        val siid = a.optInt("siid", -1)
        val aiid = a.optInt("aiid", -1)
        if (siid < 0 || aiid < 0) return ToolOutcome(false, "siid / aiid 必须是非负整数", Route.SANDBOX)
        val err = MiHome.action(did, siid, aiid, argsOf(a.optString("args")))
        return ToolOutcome(err == null, err ?: "动作已下发：did=$did siid=$siid aiid=$aiid", Route.SANDBOX)
    } //调动作

    /** 参数值按内容转类型：设备对 true / 数字 / 字符串是三种不同的东西，糊成字符串会被拒 */
    private fun valueOf(raw: String): Any {
        val s = raw.trim()
        s.lowercase().toBooleanStrictOrNull()?.let { return it }
        s.toLongOrNull()?.let { return it }
        s.toDoubleOrNull()?.let { return it }
        return s
    } //值转型

    /** 动作参数表：优先按 JSON 数组解析，否则按逗号切；空串给空表 */
    private fun argsOf(raw: String): List<Any> {
        val s = raw.trim()
        if (s.isEmpty()) return emptyList()
        if (s.startsWith("[")) {
            val arr = runCatching { JSONArray(s) }.getOrNull() ?: return emptyList()
            return (0 until arr.length()).map { i ->
                when (val v = arr.opt(i)) {
                    is Number -> v
                    is Boolean -> v
                    null -> ""
                    else -> v.toString()
                }
            }
        }
        return s.split(',').map { valueOf(it) }
    } //动作参数表

    /** 平台标识：认 id，也认中文名与网易 / qq / 酷我 这类简写 */
    private fun platOf(raw: String): String? {
        val s = raw.trim().lowercase()
        if (s.isEmpty()) return null
        MusicCfg.PLATS.keys.firstOrNull { it == s }?.let { return it }
        return MusicCfg.PLATS.keys.firstOrNull { id ->
            val name = MusicCfg.PLATS[id].orEmpty().lowercase()
            name.contains(s) || s.contains(id)
        }
    } //平台标识

    /** 音质档位：认全称，也认 128 / 192 / 320 / 无损 这种简写 */
    private fun qualityOf(raw: String): String? {
        val s = raw.trim().lowercase()
        if (s.isEmpty()) return null
        MusicCfg.QUALITIES.firstOrNull { it.lowercase().contains(s) }?.let { return it }
        return when {
            s.contains("无损") || s == "lossless" -> MusicCfg.QUALITIES[3]
            s.contains("320") -> MusicCfg.QUALITIES[2]
            s.contains("192") -> MusicCfg.QUALITIES[1]
            s.contains("128") -> MusicCfg.QUALITIES[0]
            else -> null
        }
    } //音质档位

    /** 平台现状：顺序即优先级，登录态只说有没有、不说内容 */
    private fun musicText(c: MusicCfg.Cfg): String {
        val sb = StringBuilder("音质：").append(c.quality).append('\n')
        sb.append("优先级与启用：\n")
        c.order.forEachIndexed { i, id ->
            val ck = if (MusicCfg.cookie(id).isEmpty()) "未登录" else "已登录"
            sb.append(i + 1).append(". ").append(MusicCfg.PLATS[id].orEmpty())
                .append(" · ").append(if (c.on[id] == true) "启用" else "关")
                .append(" · ").append(ck).append('\n')
        }
        sb.append("缓存：").append(MusicCfg.sizeText(MusicCfg.cacheSize()))
        return sb.toString().trimEnd()
    } //平台现状

    /** 音乐平台设置：一次只让一家说话，enable 直接把别的关掉 */
    private fun musicPlats(a: JSONObject): ToolOutcome {
        val act = a.optString("action", "list").trim().lowercase()
        val c = MusicCfg.load()
        if (act == "list" || act.isEmpty()) return ToolOutcome(true, musicText(c), Route.SANDBOX)
        if (act == "quality") {
            val q = qualityOf(a.optString("quality"))
                ?: return ToolOutcome(false, "音质只认：" + MusicCfg.QUALITIES.joinToString(" / "), Route.SANDBOX)
            val err = MusicCfg.save(MusicCfg.Cfg(c.order, c.on, q))
            return ToolOutcome(err.isEmpty(), err.ifEmpty { "音质改成 $q" }, Route.SANDBOX)
        }
        val id = platOf(a.optString("plat"))
        val keys = MusicCfg.PLATS.keys.joinToString(" / ")
        if (id == null) return ToolOutcome(false, "plat 只认 $keys，也可以写中文名", Route.SANDBOX)
        val name = MusicCfg.PLATS[id].orEmpty()
        if (act == "up") {
            val err = MusicCfg.moveUp(id)
            return ToolOutcome(err.isEmpty(), err.ifEmpty { "$name 已上移一位" }, Route.SANDBOX)
        }
        if (act == "disable") {
            if (c.on[id] != true) return ToolOutcome(true, "$name 本来就是关的", Route.SANDBOX)
            if (c.on.count { it.value } <= 1) {
                return ToolOutcome(false, "至少要留一个启用的平台", Route.SANDBOX)
            }
            val on = LinkedHashMap(c.on)
            on[id] = false
            val err = MusicCfg.save(MusicCfg.Cfg(c.order, on, c.quality))
            return ToolOutcome(err.isEmpty(), err.ifEmpty { "$name 已关闭" }, Route.SANDBOX)
        }
        if (act != "enable") return ToolOutcome(false, "action 只认 list / enable / disable / quality / up", Route.SANDBOX)
        val on = LinkedHashMap<String, Boolean>()
        MusicCfg.PLATS.keys.forEach { on[it] = it == id }
        val err = MusicCfg.save(MusicCfg.Cfg(c.order, on, c.quality))
        return ToolOutcome(err.isEmpty(), err.ifEmpty { "$name 已设为唯一启用" }, Route.SANDBOX)
    } //平台设置

    /** 登录态：网易云能真登录（验证码 / cookie 校验），其它平台先只存 cookie */
    private fun musicLogin(a: JSONObject): ToolOutcome {
        val act = a.optString("action", "status").trim().lowercase()
        val id = platOf(a.optString("plat"))
        if (id == null) {
            return ToolOutcome(
                false, "plat 只认 " + MusicCfg.PLATS.keys.joinToString(" / ") + "，也可以写中文名", Route.SANDBOX
            )
        }
        val name = MusicCfg.PLATS[id].orEmpty()
        val area = a.optString("area", "86").trim().ifEmpty { "86" }
        if (act == "sms" || act == "code") {
            if (id != "netease") {
                return ToolOutcome(false, "只有网易云支持验证码登录，$name 请用 set 粘 cookie", Route.SANDBOX)
            }
            if (act == "sms") {
                val r = NeteaseLogin.sendCaptcha(a.optString("phone"), area)
                return ToolOutcome(r.isEmpty(), r.ifEmpty { "验证码已发出，转给用户" }, Route.SANDBOX)
            }
            val r = NeteaseLogin.loginByCaptcha(a.optString("phone"), a.optString("code"), area)
            return ToolOutcome(r.startsWith("登录成功"), r, Route.SANDBOX)
        }
        if (act == "verify") {
            if (id != "netease") {
                return ToolOutcome(true, "$name：凭据已存（这家还没接账号校验）", Route.SANDBOX)
            }
            val r = NeteaseLogin.me()
            val ok = !r.startsWith("未登录") && !r.startsWith("网络")
            return ToolOutcome(ok, "$name：$r", Route.SANDBOX)
        }
        if (act == "clear") {
            MusicCfg.clearCookie(id)
            return ToolOutcome(true, "$name 的登录态已清除", Route.SANDBOX)
        }
        if (act == "set") {
            val err = MusicCfg.setCookie(id, a.optString("cookie"))
            val n = MusicCfg.cookie(id).length
            return ToolOutcome(err.isEmpty(), err.ifEmpty { "$name 登录态已存加密库（$n 字符）" }, Route.SANDBOX)
        }
        val ck = MusicCfg.cookie(id)
        return ToolOutcome(true, if (ck.isEmpty()) "$name：未登录" else "$name：已存凭据（${ck.length} 字符）", Route.SANDBOX)
    } //登录态

    /** 缓存：size 只看占用，clear 真删并回显释放多少 */
    private fun musicCache(a: JSONObject): ToolOutcome {
        val act = a.optString("action", "clear").trim().lowercase()
        if (act == "size") {
            return ToolOutcome(true, "缓存占用 " + MusicCfg.sizeText(MusicCfg.cacheSize()), Route.SANDBOX)
        }
        val freed = MusicCfg.clearCache()
        return ToolOutcome(true, "已清空缓存，释放 " + MusicCfg.sizeText(freed), Route.SANDBOX)
    } //清缓存
}