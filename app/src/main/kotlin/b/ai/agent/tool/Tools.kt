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

import android.util.Log
import b.ai.core.cfg.app.AgentMode
import b.ai.core.cfg.app.Cfg
import b.ai.core.data.backup.Backups
import b.ai.core.data.log.Logs
import b.ai.core.model.chat.Route
import b.ai.core.plugin.skill.SkillPacks
import b.ai.device.fs.FileOps
import b.ai.device.shell.local.Linux
import b.ai.native.script.Js
import b.ai.net.api.llm.text
import b.ai.net.mcp.Mcp
import b.ai.net.mm.Mm
import b.ai.net.mm.MmKind
import b.ai.net.search.agg.Search
import org.json.JSONArray
import org.json.JSONObject
import b.ai.agent.tool.exec.clip
import b.ai.agent.tool.exec.device
import b.ai.agent.tool.exec.device.SET_ACT_REPLACE_KEY
import b.ai.agent.tool.exec.device.appSetting
import b.ai.agent.tool.exec.device.backup
import b.ai.agent.tool.exec.device.execLinux
import b.ai.agent.tool.exec.device.execShell
import b.ai.agent.tool.exec.device.flashModule
import b.ai.agent.tool.exec.device.plcDraw
import b.ai.agent.tool.exec.device.proj
import b.ai.agent.tool.exec.device.refactorTool
import b.ai.agent.tool.exec.device.sshTool
import b.ai.agent.tool.exec.device.termSend
import b.ai.agent.tool.exec.device.termView
import b.ai.agent.tool.exec.device.zipOp
import b.ai.agent.tool.exec.net.netSpeed
import b.ai.agent.tool.exec.archive.archiveOp
import b.ai.agent.tool.exec.flow.Choreo
import b.ai.agent.tool.exec.flow.a2a
import b.ai.agent.tool.exec.flow.chatContext
import b.ai.agent.tool.exec.flow.chatSearch
import b.ai.agent.tool.exec.flow.extra
import b.ai.agent.tool.exec.flow.feedback
import b.ai.agent.tool.exec.flow.flowAuto
import b.ai.agent.tool.exec.flow.flowList
import b.ai.agent.tool.exec.flow.flowSave
import b.ai.agent.tool.exec.flow.mcpCall
import b.ai.agent.tool.exec.flow.planClose
import b.ai.agent.tool.exec.flow.planCreate
import b.ai.agent.tool.exec.flow.planFind
import b.ai.agent.tool.exec.flow.planStatus
import b.ai.agent.tool.exec.jsRun
import b.ai.agent.tool.exec.jsTool
import b.ai.agent.tool.exec.mediaControl
import b.ai.agent.tool.exec.memoryDelete
import b.ai.agent.tool.exec.memorySave
import b.ai.agent.tool.exec.memorySearch
import b.ai.agent.tool.exec.model3d
import b.ai.agent.tool.exec.net.apk
import b.ai.agent.tool.exec.net.browse
import b.ai.agent.tool.exec.net.fxRate
import b.ai.agent.tool.exec.net.genImage
import b.ai.agent.tool.exec.net.genSpeech
import b.ai.agent.tool.exec.net.genVideo
import b.ai.agent.tool.exec.net.httpFetch
import b.ai.agent.tool.exec.net.lanTool
import b.ai.agent.tool.exec.net.miAction
import b.ai.agent.tool.exec.net.miDevices
import b.ai.agent.tool.exec.net.miRead
import b.ai.agent.tool.exec.net.miScan
import b.ai.agent.tool.exec.net.miWrite
import b.ai.agent.tool.exec.net.musicCache
import b.ai.agent.tool.exec.net.musicLogin
import b.ai.agent.tool.exec.net.musicPlats
import b.ai.agent.tool.exec.net.netCurl
import b.ai.agent.tool.exec.net.netPage
import b.ai.agent.tool.exec.net.netPing
import b.ai.agent.tool.exec.net.qqRate
import b.ai.agent.tool.exec.net.rail
import b.ai.agent.tool.exec.net.search
import b.ai.agent.tool.exec.net.worldTime
import b.ai.agent.tool.exec.noti
import b.ai.agent.tool.exec.openLink
import b.ai.agent.tool.exec.renderMedia
import b.ai.agent.tool.exec.screen
import b.ai.agent.tool.exec.skillExec
import b.ai.agent.tool.exec.skillRead
import b.ai.agent.tool.exec.toolHelp
import b.ai.agent.tool.exec.view.viewTool
import b.ai.agent.tool.schema.device.appSettingSchema
import b.ai.agent.tool.schema.device.fsSchema
import b.ai.agent.tool.schema.device.modSchema
import b.ai.agent.tool.schema.device.plcSchema
import b.ai.agent.tool.schema.device.shellSchema
import b.ai.agent.tool.schema.flow.dataSchema
import b.ai.agent.tool.schema.flow.feedbackSchema
import b.ai.agent.tool.schema.flow.flowSchema
import b.ai.agent.tool.schema.flow.planSchema
import b.ai.agent.tool.schema.fn
import b.ai.agent.tool.schema.helpSchema
import b.ai.agent.tool.schema.mediaCtlSchema
import b.ai.agent.tool.schema.mediaSchema
import b.ai.agent.tool.schema.model3dSchema
import b.ai.agent.tool.schema.net.ioTSchema
import b.ai.agent.tool.schema.archive.archiveSchema
import b.ai.agent.tool.schema.net.lookupSchema
import b.ai.agent.tool.schema.net.netSchema
import b.ai.agent.tool.schema.net.qqSchema
import b.ai.agent.tool.schema.str
import b.ai.agent.tool.schema.view.viewSchema

object Tools {
    const val READ = "read_file"
    const val WRITE = "write_file"
    const val EDIT = "edit_file"
    const val MAKE_DIR = "make_dir"
    const val DELETE = "delete_file"
    const val SHELL = "exec_shell"
    const val TERM_VIEW = "term_view"
    const val TERM_SEND = "term_send"
    const val LINUX = "linux_shell"
    const val WEB_SEARCH = "web_search"
    const val RAIL = "rail_query"
    const val MEMORY = "memory_save"
    const val MEMORY_READ = "memory_search"
    const val MEMORY_DEL = "memory_delete"
    const val SSH_CONNECT = "ssh_connect"
    const val SSH_LS = "ssh_ls"
    const val SSH_READ = "ssh_read"
    const val SSH_WRITE = "ssh_write"
    const val SSH_SUDO = "ssh_sudo"
    const val SSH_EXEC = "ssh_exec"
    const val SSH_GET = "ssh_get"
    const val SSH_PUT = "ssh_put"
    internal val SSH_ALL =
        listOf(SSH_CONNECT, SSH_LS, SSH_READ, SSH_WRITE, SSH_SUDO, SSH_EXEC, SSH_GET, SSH_PUT)
    const val JS = "js"
    const val ASK = "ask_user"
    const val SKILL_READ = "skill_read"
    const val LIST = "list_dir"
    const val INFO = "file_info"
    const val MOVE = "move_path"
    const val ZIP = "zip_op"
    const val ARCHIVE = "archive_op"
    const val GREP = "grep_files"
    const val REF_SCAN = "refactor_scan"
    const val REF_REFS = "refactor_refs"
    const val REF_DEPS = "refactor_deps"
    const val REF_PLAN = "refactor_plan"
    const val GIT = "git"
    const val TODO = "todo"
    const val PLAN_CREATE = "plan_create"
    const val PLAN_FIND = "plan_find"
    const val PLAN_STATUS = "plan_status"
    const val PLAN_CLOSE = "plan_close"
    const val TIME = "time"
    const val FX = "fx_rate"
    const val WORLD_TIME = "world_time"
    const val QQ_BOT = "qq_bot"
    const val MODEL3D = "model3d"
    const val PLC_DRAW = "plc_draw"
    const val VIEW = "svg_view"
    const val CRON = "cron"
    const val DIFF = "diff"
    const val BACKUP = "backup"
    const val PROJ = "create_android_project"
    const val CLIP = "clipboard"
    const val DEVICE = "device"
    const val MEDIA_CONTROL = "media_control"
    const val OPEN = "open_link"
    const val NOTI = "notification"
    const val HTTP = "http_fetch"
    const val PING = "net_ping"
    const val SPEED = "net_speed"
    const val CURL = "net_curl"
    const val PAGE = "net_page"
    const val APKTOOL = "apk"
    const val BROWSE = "browser"
    const val SCREEN = "screen"
    const val SUB = "subagent_run"
    const val FLOW_RUN = "flow_run"
    const val FLOW_AUTO = "flow_auto"
    const val CHAT_SEARCH = "chat_search"
    const val CHAT_CONTEXT = "chat_context"
    const val FLOW_SAVE = "flow_save"
    const val FLOW_LIST = "flow_list"
    const val A2A = "a2a"
    const val LAN = "lan"
    const val MI_DEVICES = "mijia_devices"
    const val MI_SCAN = "mijia_scan"
    const val MI_READ = "mijia_read"
    const val MI_WRITE = "mijia_write"
    const val MI_ACTION = "mijia_action"
    const val MUSIC_PLATS = "music_platforms"
    const val MUSIC_LOGIN = "music_login"
    const val MUSIC_CACHE = "music_cache_clear"
    const val MCP = "mcp_"
    const val GEN_IMAGE = "generate_image"
    const val GEN_VIDEO = "generate_video"
    const val GEN_SPEECH = "generate_speech"
    const val RENDER_MEDIA = "render_media"
    const val CHOREO = "choreography"
    const val MOD = "flash_module"
    const val HELP = "tool_help"
    const val SETTING = "app_setting"
    const val FEEDBACK = "feedback"

    val all: List<String>
        get() {
            val l = ArrayList<String>()
            l.addAll(
                listOf(
                    READ,
                    WRITE,
                    EDIT,
                    MAKE_DIR,
                    DELETE,
                    SHELL,
                    TERM_VIEW,
                    TERM_SEND,
                    RAIL,
                    MEMORY,
                    MEMORY_READ,
                    MEMORY_DEL,
                    ASK,
                    SCREEN,
                ),
            )
            l.addAll(
                listOf(
                    LIST,
                    INFO,
                    MOVE,
                    ZIP,
                    ARCHIVE,
                    GREP,
                    CLIP,
                    DEVICE,
                    MEDIA_CONTROL,
                    OPEN,
                    NOTI,
                    HTTP,
                    PING,
                    SPEED,
                    CURL,
                    PAGE,
                    APKTOOL,
                    BROWSE,
                    SUB,
                    JS,
                    FLOW_RUN,
                    FLOW_SAVE,
                    FLOW_LIST,
                    FLOW_AUTO,
                    CHAT_SEARCH,
                    CHAT_CONTEXT,
                    A2A,
                    LAN,
                    MI_DEVICES,
                    MI_SCAN,
                    MI_READ,
                    MI_WRITE,
                    MI_ACTION,
                    MUSIC_PLATS,
                    MUSIC_LOGIN,
                    MUSIC_CACHE,
                    REF_SCAN,
                    REF_REFS,
                    REF_DEPS,
                    REF_PLAN,
                    GIT,
                    TODO,
                    PLAN_CREATE,
                    PLAN_FIND,
                    PLAN_STATUS,
                    PLAN_CLOSE,
                    TIME,
                    CRON,
                    DIFF,
                    BACKUP,
                    PROJ,
                    CHOREO,
                    FX,
                    WORLD_TIME,
                    QQ_BOT,
                    MODEL3D,
                    PLC_DRAW,
                    VIEW,
                    HELP,
                    SETTING,
                    FEEDBACK,
                ),
            )
            if (b.ai.device.sys.mod.Mod.available()) l.add(MOD)
            if (Linux.installed()) {
                l.add(LINUX)
                l.addAll(SSH_ALL)
            }
            if (Search.selected != null) l.add(WEB_SEARCH)
            if (Mm.conn(MmKind.IMAGE) != null) l.add(GEN_IMAGE)
            if (Mm.conn(MmKind.VIDEO) != null) l.add(GEN_VIDEO)
            if (Mm.conn(MmKind.VOICE) != null) l.add(GEN_SPEECH)
            l.add(SKILL_READ)

            l.add(RENDER_MEDIA)
            SkillPacks.funcs.forEach { if (it.name !in l) l.add(it.name) }
            Js.tools.forEach { if (it.name !in l) l.add(it.name) }
            l.addAll(Mcp.tools.map { it.full })
            return l
        }

    internal val PLAN_OFF =
        setOf(
            WRITE,
            EDIT,
            MAKE_DIR,
            DELETE,
            MEMORY,
            MEMORY_DEL,
            LINUX,
            SCREEN,
            MOVE,
            ZIP,
            ARCHIVE,
            CLIP,
            OPEN,
            NOTI,
            JS,
            DEVICE,
            MEDIA_CONTROL,
            TERM_SEND,
            FLOW_RUN,
            FLOW_SAVE,
            FLOW_AUTO,
            A2A,
            LAN,
            SSH_CONNECT,
            SSH_WRITE,
            SSH_SUDO,
            SSH_EXEC,
            SSH_PUT,
            MI_WRITE,
            MI_ACTION,
            MUSIC_LOGIN,
            MUSIC_CACHE,
            GIT,
            TODO,
            CRON,
            BACKUP,
            PROJ,
            CHOREO,
            MOD,
            QQ_BOT,
            MODEL3D,
            PLC_DRAW,
            VIEW,
            RENDER_MEDIA,
            SETTING,
            FEEDBACK,
        )

    internal val MIN_SET = setOf(READ, WRITE, MAKE_DIR, DELETE, SHELL, HELP)

    internal val PLAN_WRITE =
        listOf(
            "rm ",
            "mv ",
            "cp ",
            "touch ",
            "mkdir ",
            "rmdir ",
            "tee ",
            "chmod ",
            "chown ",
            "ln ",
            "sed -i",
            "truncate ",
            "dd ",
            "git commit",
            "git checkout",
            "git reset",
            "git add",
        )

    internal val REDIRECT = Regex("""\d?>>?\s*([^\s;|&]+)""")

    @Volatile var modeSrc: () -> AgentMode = { Cfg.agentMode }

    fun modeNow(): AgentMode = modeSrc()

    fun allowed(name: String): Boolean =
        when (modeNow()) {
            AgentMode.PLAN -> name !in PLAN_OFF
            AgentMode.MINIMAL -> name in MIN_SET
            else -> true
        }

    fun label(name: String): String =
        when (name) {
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
            RENDER_MEDIA -> "代码生成媒体"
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
            ZIP -> "压缩/解压 zip"
            ARCHIVE -> "压缩/解压"
            GREP -> "搜文件内容"
            CLIP -> "剪贴板"
            DEVICE -> "设备控制"
            MEDIA_CONTROL -> "媒体控制"
            OPEN -> "打开/分享"
            NOTI -> "通知"
            HTTP -> "发 HTTP 请求"
            PING -> "测网络延迟"
            SPEED -> "网络测速"
            CURL -> "发 curl 请求"
            PAGE -> "抓网页正文"
            APKTOOL -> "看安装包"
            BROWSE -> "浏览网页"
            SUB -> "分智能体"
            FLOW_RUN -> "跑工作流"
            FLOW_SAVE -> "保存工作流"
            FLOW_AUTO -> "自动建工作流"
            CHAT_SEARCH -> "查聊天记录"
            CHAT_CONTEXT -> "看消息上下文"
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
            PLAN_CREATE -> "建计划"
            PLAN_FIND -> "查计划"
            PLAN_STATUS -> "改计划状态"
            PLAN_CLOSE -> "关闭计划"
            TIME -> "时间换算"
            FX -> "汇率换算"
            WORLD_TIME -> "时间获取"
            QQ_BOT -> "QQ 机器人"
            MODEL3D -> "3D 建模"
            PLC_DRAW -> "PLC 图纸绘制"
            VIEW -> "渲染并查看"
            CRON -> "定时任务"
            DIFF -> "文本对比"
            BACKUP -> "备份快照"
            PROJ -> "新建 Android 项目"
            CHOREO -> "启用编排"
            MOD -> "刷入模块"
            HELP -> "查工具用法"
            SETTING -> "应用设置"
            FEEDBACK -> "反馈给开发者"
            else ->
                SkillPacks.find(name)?.let { "${it.skill}·${it.name}" }
                    ?: if (Js.has(name)) "JS·$name" else mcpLabel(name)
        }

    private fun mcpLabel(name: String): String {
        if (!name.startsWith(MCP)) return name
        val t = Mcp.findTool(name) ?: return name
        return "MCP·" + t.server + "·" + t.name
    }

    // Risk of one tool call
    // Every tool can write a file, drive the shell or reach the network, so all of them are
    // at least HIGH and the dialog always warns. The root module flash writes into the system
    // partition and the credential replacement of app_setting overwrites a stored secret, so
    // those two are EXTREME. The level of app_setting only depends on action, which is why the
    // overload below takes the arguments; without arguments it stays at the safe default
    fun risk(name: String): ToolRisk = risk(name, null)
    fun risk(name: String, args: JSONObject?): ToolRisk =
        if (name == MOD || extremeCall(name, args)) ToolRisk.EXTREME else ToolRisk.HIGH
    // True when this very call is an extreme action, currently only the credential replacement
    private fun extremeCall(name: String, args: JSONObject?): Boolean =
        name == SETTING && args?.optString("action").orEmpty().trim().equals(SET_ACT_REPLACE_KEY, true)
    // Tools that own at least one extreme action, used by the per tool risk label in settings
    fun canBeExtreme(name: String): Boolean = name == MOD || name == SETTING
    // Extreme calls ignore a stored allow and ask again on every single call
    fun alwaysConfirm(name: String): Boolean = alwaysConfirm(name, null)
    fun alwaysConfirm(name: String, args: JSONObject?): Boolean = risk(name, args) == ToolRisk.EXTREME

    // Tool names injected as schema under the current injection mode
    fun injected(name: String): Boolean =
        when (Cfg.toolInjectMode) {
            Cfg.INJECT_ALL -> true
            Cfg.INJECT_NAMES -> name == HELP
            else -> Cfg.toolInjectSchema(name)
        }

    // True when the tool ships a name and a one line summary but no parameter table.
    // Only partial mode trims a tool down, names mode still drops everything but tool_help
    fun briefed(name: String): Boolean =
        Cfg.toolInjectMode == Cfg.INJECT_PARTIAL && !injected(name)

    // Longest one line summary kept on a trimmed definition
    private const val BRIEF_MAX = 60

    // First sentence of a full description, flattened into a single line
    private fun briefText(desc: String): String {
        val flat = desc.replace("\n", " ").replace(Regex("\\s+"), " ").trim()
        var cut = flat.length
        listOf("。", "；", ". ", "; ", "，", ", ").forEach { sep ->
            val i = flat.indexOf(sep)
            if (i > 0 && i < cut) cut = i
        }
        val head = flat.take(cut).trim()
        return if (head.length <= BRIEF_MAX) head else head.take(BRIEF_MAX) + "…"
    }

    // A trimmed definition: name and a one line summary with an empty parameter table. The
    // parameters block stays as an empty object because every wire format validates its shape,
    // and the model reads the real parameters with tool_help before calling one of these
    private fun briefDef(o: JSONObject, name: String): JSONObject {
        val fn = o.optJSONObject("function") ?: o
        val desc = briefText(fn.optString("description")) + "（参数用 tool_help 查）"
        return JSONObject()
            .put("type", "function")
            .put(
                "function",
                JSONObject()
                    .put("name", name)
                    .put("description", desc)
                    .put(
                        "parameters",
                        JSONObject().put("type", "object").put("properties", JSONObject()),
                    ),
            )
    }

    // Shapes one definition for the request under the current injection mode: the full entry
    // with the timeout knob, a trimmed entry with an empty table, or null when the tool must
    // not reach the model at all
    fun shape(o: JSONObject, name: String): JSONObject? =
        when {
            injected(name) -> withTimeoutKnob(o)
            briefed(name) -> briefDef(o, name)
            else -> null
        }


    // Full schema table, no injection filter. tool_help and sub agents read this one so a tool
    // that lost its schema in partial mode can still be looked up
    fun allDefinitions(): JSONArray = definitions(inject = false)

    // Schema table handed to the model, filtered by the injection preference
    fun definitions(): JSONArray = definitions(inject = true)

    private fun definitions(inject: Boolean): JSONArray {
        val arr = JSONArray()
        fsSchema(arr)
        archiveSchema(arr)
        shellSchema(arr)
        netSchema(arr)
        dataSchema(arr)
        flowSchema(arr)
        planSchema(arr)
        lookupSchema(arr)
        qqSchema(arr)
        model3dSchema(arr)
        plcSchema(arr)
        viewSchema(arr)
        ioTSchema(arr)
        if (b.ai.device.sys.mod.Mod.available()) modSchema(arr)
        mediaSchema(arr)
        mediaCtlSchema(arr)
        helpSchema(arr)
        appSettingSchema(arr)
        feedbackSchema(arr)

        SkillPacks.funcs.forEach { f ->
            val props = JSONObject()
            f.params.forEach { (k, re) ->
                props.put(k, str(if (re.isBlank()) "字符串" else "需匹配：$re"))
            }
            arr.put(
                fn(
                    f.name,
                    "[" + f.skill + "] " + f.desc,
                    JSONObject()
                        .put("type", "object")
                        .put("properties", props)
                        .put("required", JSONArray(f.params.keys.toList())),
                ),
            )
        }
        Js.tools.forEach { d ->
            val p = runCatching { JSONObject(d.parameters) }.getOrElse { JSONObject() }
            arr.put(fn(d.name, "[JS] " + d.description, p))
        }
        Mcp.tools.forEach { t ->
            val p = runCatching { JSONObject(t.schema) }.getOrElse { JSONObject() }
            arr.put(fn(t.full, "[MCP·" + t.server + "] " + t.desc, p))
        }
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
            if (!allowed(n)) continue
            // Trimming only applies to the table handed to the model, the lookup table stays whole
            val shaped = if (inject) shape(o, n) ?: continue else withTimeoutKnob(o)
            out.put(shaped)
        }
        return out
    }

    // Tools the model may call but which lost their parameter table this turn. Under partial
    // injection these still reach the model with a name and a summary, under names mode they do not
    fun nameOnly(): List<String> =
        all.filter { allowed(it) && !injected(it) }

    const val TIMEOUT_KEY = "timeout_sec"
    const val TIMEOUT_PIN_KEY = "timeout_pin"

    fun timeoutFor(args: JSONObject?): Int {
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
    }

    fun stripTimeout(args: JSONObject): JSONObject =
        if (!args.has(TIMEOUT_KEY) && !args.has(TIMEOUT_PIN_KEY)) args
        else
            JSONObject(args.toString()).apply {
                remove(TIMEOUT_KEY)
                remove(TIMEOUT_PIN_KEY)
            }

    private fun withTimeoutKnob(o: JSONObject): JSONObject {
        val props =
            o.optJSONObject("function")?.optJSONObject("parameters")?.optJSONObject("properties")
                ?: return o
        if (props.has(TIMEOUT_KEY)) return o
        props.put(
            TIMEOUT_KEY,
            JSONObject().put("type", "integer").put("description", "本次调用允许的最长执行秒数，不填则跟随设置里的默认值"),
        )
        return o
    }

    fun execute(name: String, args: JSONObject): ToolOutcome {
        Logs.i("Tool", name + " " + args.toString().take(400))
        return when (name) {
            READ -> {
                if (args.optString("mode").trim().lowercase() == "outline") {
                    FileOps.outline(args.optString("path")).toOutcome().governed()
                } else {
                    FileOps.read(
                            args.optString("path"),
                            args.optInt("page", 1),
                            args.optInt("lines", 400),
                            args.optInt("from", 0),
                            args.optInt("to", 0),
                            args.optInt("width", 0),
                        )
                        .toOutcome()
                        .governed()
                }
            }
            WRITE -> {
                val p = args.optString("path")
                if (args.optBoolean("append", false)) {
                    val before = FileOps.snapshot(p)
                    Backups.onEdit(p, before, before?.plus(args.optString("content")))
                }
                FileOps.write(p, args.optString("content"), args.optBoolean("append", false))
                    .toOutcome()
                    .governed()
            }
            EDIT -> {
                runCatching {
                    Backups.onEdit(
                        args.optString("path"),
                        FileOps.snapshot(args.optString("path")),
                        null,
                    )
                }
                val mode = args.optString("mode").trim().lowercase()
                if (mode == "insert" || mode == "delete") {
                    FileOps.editAt(
                            args.optString("path"),
                            mode,
                            args.optInt("line", 0),
                            args.optInt("count", 1),
                            args.optString("pos", "after").trim().lowercase() != "before",
                            args.optString("text"),
                        )
                        .toOutcome()
                        .governed()
                } else {
                    FileOps.edit(
                            args.optString("path"),
                            args.optString("old"),
                            args.optString("new"),
                        )
                        .toOutcome()
                        .governed()
                }
            }
            MAKE_DIR -> FileOps.mkdir(args.optString("path")).toOutcome().governed()
            DELETE -> {
                val p = args.optString("path")
                runCatching { Backups.onDelete(p, FileOps.snapshot(p)) }
                FileOps.delete(p).toOutcome().governed()
            }
            SHELL ->
                execShell(
                        args.optString("command"),
                        args.optString("path"),
                        args.optString("session"),
                        args.optString("keys"),
                        args.optInt("timeout", 120),
                        args.optString("env"),
                        args.optString("stdin"),
                    )
                    .governed()
            TERM_VIEW -> termView(args).governed()
            TERM_SEND -> termSend(args).governed()
            LINUX -> execLinux(args.optString("command")).governed()
            WEB_SEARCH -> search(args).governed()
            GEN_IMAGE -> genImage(args)
            GEN_VIDEO -> genVideo(args)
            GEN_SPEECH -> genSpeech(args)
            RENDER_MEDIA -> renderMedia(args).governed()
            RAIL -> rail(args).governed()
            MEMORY -> memorySave(args).governed()
            MEMORY_READ -> memorySearch(args).governed()
            MEMORY_DEL -> memoryDelete(args).governed()
            ASK -> ToolOutcome(false, "ask_user 需要界面交互，无法在后台执行", Route.SANDBOX)
            SCREEN -> screen(args).governed()
            LIST ->
                FileOps.list(
                        args.optString("path"),
                        args.optBoolean("recurse", false),
                        args.optInt("limit", 200),
                        args.optString("match"),
                        args.optBoolean("summarize", false),
                        args.optInt("depth", -1),
                    )
                    .toOutcome()
                    .governed()
            INFO -> FileOps.info(args.optString("path")).toOutcome().governed()
            MOVE ->
                FileOps.move(
                        args.optString("from"),
                        args.optString("to"),
                        args.optBoolean("copy", false),
                    )
                    .toOutcome()
                    .governed()
            ZIP -> zipOp(args).governed()
            ARCHIVE -> archiveOp(args).governed()
            GREP ->
                FileOps.grep(
                        args.optString("path"),
                        args.optString("pattern"),
                        args.optString("ext"),
                        args.optInt("max", 60),
                        args.optBoolean("ignore_case", true),
                        args.optBoolean("recurse", true),
                        args.optBoolean("summarize", false),
                        args.optInt("context", 0),
                        args.optInt("offset", 0),
                    )
                    .toOutcome()
                    .governed()
            CLIP -> clip(args).governed()
            DEVICE -> device(args).governed()
            MEDIA_CONTROL -> mediaControl(args).governed()
            OPEN -> openLink(args).governed()
            NOTI -> noti(args).governed()
            HTTP -> httpFetch(args).governed()
            PING -> netPing(args).governed()
            SPEED -> netSpeed(args).governed()
            CURL -> netCurl(args).governed()
            PAGE -> netPage(args).governed()
            APKTOOL -> apk(args).governed()
            BROWSE -> browse(args).governed()
            SKILL_READ -> skillRead(args.optString("name")).governed()
            SUB -> ToolOutcome(false, "subagent_run 需要主循环调度，不能在后台单独执行", Route.SANDBOX)
            FLOW_RUN -> ToolOutcome(false, "flow_run 需要主循环调度，不能在后台单独执行", Route.SANDBOX)
            FLOW_SAVE -> flowSave(args)
            FLOW_AUTO -> flowAuto(args)
            CHAT_SEARCH -> chatSearch(args)
            CHAT_CONTEXT -> chatContext(args)
            FLOW_LIST -> flowList()
            PLAN_CREATE -> planCreate(args).governed()
            PLAN_FIND -> planFind(args).governed()
            PLAN_STATUS -> planStatus(args).governed()
            PLAN_CLOSE -> planClose(args).governed()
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
            SSH_CONNECT,
            SSH_LS,
            SSH_READ,
            SSH_WRITE,
            SSH_SUDO,
            SSH_EXEC,
            SSH_GET,
            SSH_PUT -> sshTool(name, args).governed()
            JS -> jsRun(args).governed()
            REF_SCAN,
            REF_REFS,
            REF_DEPS,
            REF_PLAN -> refactorTool(name, args).governed()
            GIT,
            TODO,
            TIME,
            CRON,
            DIFF -> extra(name, args).governed()
            FX -> fxRate(args).governed()
            WORLD_TIME -> worldTime(args).governed()
            QQ_BOT -> qqRate(args).governed()
            MODEL3D -> model3d(args).governed()
            PLC_DRAW -> plcDraw(args).governed()
            VIEW -> viewTool(args).governed()
            BACKUP -> backup(args).governed()
            PROJ -> proj(args).governed()
            CHOREO -> {
                val r = Choreo.activate()
                ToolOutcome(r.ok, r.text, Route.SANDBOX)
            }
            MOD -> flashModule(args).governed()
            HELP -> toolHelp(args).governed()
            SETTING -> appSetting(args).governed()
            FEEDBACK -> feedback(args).governed()
            else ->
                SkillPacks.find(name)?.let { skillExec(it, args) }?.governed()
                    ?: jsTool(name, args)
                    ?: mcpCall(name, args).governed()
        }
    }
}