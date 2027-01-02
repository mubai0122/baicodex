/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-21
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.agent.tool

import b.ai.App
import b.ai.R
import b.ai.core.data.io.store.Layout
import b.ai.core.model.chat.Route
import b.ai.device.model.Model3dConf
import java.io.File
import org.json.JSONArray
import org.json.JSONObject
import b.ai.agent.tool.exec.clip
import b.ai.agent.tool.exec.device.proj

internal enum class ToolTestState {
    IDLE,
    RUNNING,
    PASS,
    FAIL,
    SKIP,
}

internal data class ToolTestResult(val state: ToolTestState, val text: String = "")

internal enum class ToolTestGroup(val titleRes: Int) {
    BASE(R.string.se_tt_g_base),
    FILE(R.string.se_tt_g_file),
    SHELL(R.string.se_tt_g_shell),
    NET(R.string.se_tt_g_net),
    WEB(R.string.se_tt_g_web),
    MEDIA(R.string.se_tt_g_media),
    PLATFORM(R.string.se_tt_g_platform),
    REV(R.string.se_tt_g_rev),
    AGENT(R.string.se_tt_g_agent),
}

internal class ToolTestCase(
    val tool: String,
    val group: ToolTestGroup,
    val id: String = tool,
    val skipRes: Int = 0,
    val pre: (() -> Boolean)? = null,
    val setup: () -> Unit = {},
    val args: () -> JSONObject = { JSONObject() },
)

internal object ToolTestKit {

    private const val DIR = "tooltest"

    fun sandbox(): File = File(Layout.dir(App.self, Layout.CACHE), DIR)

    fun prepare() {
        val d = sandbox()
        runCatching { d.deleteRecursively() }
        d.mkdirs()
        runCatching {
            File(d, "seed.txt").writeText("tooltest seed\nsecond line\n")
            File(d, "edit.txt").writeText("alpha\nbeta\ngamma\n")
            File(d, "del.txt").writeText("delete me\n")
            File(d, "move.txt").writeText("move me\n")

            File(d, "Sample.kt")
                .writeText("package demo\n\nclass Sample {\n    fun hi(): Int = 1\n}\n")
            File(d, "Other.kt").writeText("package demo\n\nimport demo.Sample\n\nclass Other\n")
            // Tiny drawing used by the svg_view case, no external reference so it renders offline
            File(d, "view.svg")
                .writeText(
                    "<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"64\" height=\"64\">" +
                        "<rect width=\"64\" height=\"64\" fill=\"#1f6feb\"/></svg>",
                )
        }
    }

    private fun p(name: String): String = File(sandbox(), name).absolutePath

    private fun sandboxPath(): String = sandbox().absolutePath

    private fun selfApk(): String = runCatching {
        App.self.applicationInfo.sourceDir
    }
        .getOrDefault("")

    private fun warmTerm() {
        runCatching {
            Tools.execute(
                Tools.SHELL,
                JSONObject()
                    .put("command", "echo tooltest")
                    .put("session", "tooltest")
                    .put("timeout", 15),
            )
        }
    }

    private fun warmArgs(): JSONObject = JSONObject().put("session", "tooltest")

    val cases: List<ToolTestCase> = buildList {
        add(
            ToolTestCase(
                Tools.HELP,
                ToolTestGroup.BASE,
                args = { JSONObject().put("name", "read_file") },
            ),
        )
        add(
            ToolTestCase(
                Tools.TIME,
                ToolTestGroup.BASE,
                args = { JSONObject().put("action", "now") },
            ),
        )
        add(
            ToolTestCase(
                Tools.CLIP,
                ToolTestGroup.BASE,
                args = { JSONObject().put("action", "get") },
            ),
        )
        add(
            ToolTestCase(
                Tools.NOTI,
                ToolTestGroup.BASE,
                args = { JSONObject().put("action", "list").put("limit", 5) },
            ),
        )
        add(
            ToolTestCase(
                Tools.TODO,
                ToolTestGroup.BASE,
                args = { JSONObject().put("action", "list") },
            ),
        )
        add(
            ToolTestCase(
                Tools.CRON,
                ToolTestGroup.BASE,
                args = { JSONObject().put("action", "list") },
            ),
        )
        add(
            ToolTestCase(
                Tools.DIFF,
                ToolTestGroup.BASE,
                args = { JSONObject().put("a", "left\n").put("b", "right\n") },
            ),
        )
        add(
            ToolTestCase(
                Tools.BACKUP,
                ToolTestGroup.BASE,
                args = { JSONObject().put("action", "list").put("limit", 5) },
            ),
        )
        add(
            ToolTestCase(
                Tools.MEMORY_READ,
                ToolTestGroup.BASE,
                args = { JSONObject().put("query", "tooltest") },
            ),
        )
        add(
            ToolTestCase(
                Tools.CHAT_SEARCH,
                ToolTestGroup.BASE,
                args = { JSONObject().put("query", "tooltest") },
            ),
        )
        add(
            ToolTestCase(
                Tools.DEVICE,
                ToolTestGroup.BASE,
                id = "device_state",
                args = { JSONObject().put("action", "torch_state") },
            ),
        )
        add(
            ToolTestCase(
                Tools.PLAN_FIND,
                ToolTestGroup.BASE,
                args = { JSONObject().put("keyword", "") },
            ),
        )
        add(
            ToolTestCase(
                Tools.PLAN_CREATE,
                ToolTestGroup.BASE,
                skipRes = R.string.se_tt_skip_danger,
            ),
        )
        // Status and close mutate stored plans, so they stay on static skip like the memory writes
        add(
            ToolTestCase(
                Tools.PLAN_STATUS,
                ToolTestGroup.BASE,
                skipRes = R.string.se_tt_skip_danger,
            ),
        )
        add(
            ToolTestCase(
                Tools.PLAN_CLOSE,
                ToolTestGroup.BASE,
                skipRes = R.string.se_tt_skip_danger,
            ),
        )
        add(ToolTestCase(Tools.MEMORY, ToolTestGroup.BASE, skipRes = R.string.se_tt_skip_danger))
        add(
            ToolTestCase(
                Tools.MEMORY_DEL,
                ToolTestGroup.BASE,
                skipRes = R.string.se_tt_skip_danger,
            ),
        )

        add(
            ToolTestCase(
                Tools.READ,
                ToolTestGroup.FILE,
                args = { JSONObject().put("path", p("seed.txt")) },
            ),
        )
        add(
            ToolTestCase(
                Tools.WRITE,
                ToolTestGroup.FILE,
                args = {
                    JSONObject().put("path", p("write.txt")).put("content", "hello tooltest\n")
                },
            ),
        )
        add(
            ToolTestCase(
                Tools.EDIT,
                ToolTestGroup.FILE,
                args = {
                    JSONObject().put("path", p("edit.txt")).put("old", "beta").put("new", "BETA")
                },
            ),
        )
        add(
            ToolTestCase(
                Tools.MAKE_DIR,
                ToolTestGroup.FILE,
                args = { JSONObject().put("path", p("newdir")) },
            ),
        )
        add(
            ToolTestCase(
                Tools.LIST,
                ToolTestGroup.FILE,
                args = { JSONObject().put("path", sandboxPath()) },
            ),
        )
        add(
            ToolTestCase(
                Tools.INFO,
                ToolTestGroup.FILE,
                args = { JSONObject().put("path", p("seed.txt")) },
            ),
        )
        add(
            ToolTestCase(
                Tools.GREP,
                ToolTestGroup.FILE,
                args = { JSONObject().put("path", sandboxPath()).put("pattern", "tooltest") },
            ),
        )
        add(
            ToolTestCase(
                Tools.MOVE,
                ToolTestGroup.FILE,
                args = {
                    JSONObject()
                        .put("from", p("move.txt"))
                        .put("to", p("moved.txt"))
                        .put("copy", true)
                },
            ),
        )
        add(
            ToolTestCase(
                Tools.ZIP,
                ToolTestGroup.FILE,
                args = {
                    JSONObject()
                        .put("action", "zip")
                        .put("paths", p("seed.txt"))
                        .put("out", p("pack.zip"))
                },
            ),
        )
        add(
            ToolTestCase(
                Tools.ARCHIVE,
                ToolTestGroup.FILE,
                args = {
                    JSONObject()
                        .put("action", "create")
                        .put("paths", p("seed.txt"))
                        .put("out", p("pack7.zip"))
                },
            ),
        )
        add(
            ToolTestCase(
                Tools.DELETE,
                ToolTestGroup.FILE,
                args = { JSONObject().put("path", p("del.txt")) },
            ),
        )
        add(
            ToolTestCase(
                Tools.REF_SCAN,
                ToolTestGroup.FILE,
                args = { JSONObject().put("ws", sandboxPath()) },
            ),
        )
        add(
            ToolTestCase(
                Tools.REF_REFS,
                ToolTestGroup.FILE,
                args = { JSONObject().put("ws", sandboxPath()).put("target", "Sample.kt") },
            ),
        )
        add(
            ToolTestCase(
                Tools.REF_DEPS,
                ToolTestGroup.FILE,
                args = { JSONObject().put("ws", sandboxPath()).put("file", "Sample.kt") },
            ),
        )
        add(
            ToolTestCase(
                Tools.REF_PLAN,
                ToolTestGroup.FILE,
                args = { JSONObject().put("ws", sandboxPath()).put("mode", "lang") },
            ),
        )
        add(
            ToolTestCase(
                Tools.PROJ,
                ToolTestGroup.FILE,
                args = {
                    JSONObject()
                        .put("path", p("proj"))
                        .put("name", "ToolTest")
                        .put("package", "com.example.tooltest")
                        .put("mode", "kotlin")
                },
            ),
        )

        add(
            ToolTestCase(
                Tools.SHELL,
                ToolTestGroup.SHELL,
                args = { JSONObject().put("command", "echo tooltest").put("timeout", 15) },
            ),
        )
        add(
            ToolTestCase(
                Tools.TERM_VIEW,
                ToolTestGroup.SHELL,
                setup = { warmTerm() },
                args = { warmArgs().put("tail", 20) },
            ),
        )
        add(
            ToolTestCase(
                Tools.TERM_SEND,
                ToolTestGroup.SHELL,
                setup = { warmTerm() },
                args = { warmArgs().put("text", "echo tooltest").put("enter", true) },
            ),
        )
        add(
            ToolTestCase(
                Tools.LINUX,
                ToolTestGroup.SHELL,
                args = { JSONObject().put("command", "echo tooltest") },
            ),
        )
        add(
            ToolTestCase(
                Tools.GIT,
                ToolTestGroup.SHELL,
                args = { JSONObject().put("action", "status").put("path", sandboxPath()) },
            ),
        )
        add(
            ToolTestCase(
                Tools.JS,
                ToolTestGroup.SHELL,
                args = { JSONObject().put("script", "1 + 1") },
            ),
        )

        add(
            ToolTestCase(
                Tools.PING,
                ToolTestGroup.NET,
                args = {
                    JSONObject()
                        .put("host", "223.5.5.5")
                        .put("port", 443)
                        .put("count", 1)
                        .put("timeout", 2000)
                },
            ),
        )
        add(
            ToolTestCase(
                Tools.SPEED,
                ToolTestGroup.NET,
                args = {
                    JSONObject()
                        .put("action", "ping")
                        .put("host", "223.5.5.5")
                        .put("port", 443)
                        .put("count", 1)
                        .put("timeout", 2000)
                },
            ),
        )
        add(
            ToolTestCase(
                Tools.HTTP,
                ToolTestGroup.NET,
                args = { JSONObject().put("url", "https://example.com") },
            ),
        )
        add(
            ToolTestCase(
                Tools.CURL,
                ToolTestGroup.NET,
                args = {
                    JSONObject()
                        .put("method", "GET")
                        .put("url", "https://example.com")
                        .put("max", 1000)
                },
            ),
        )
        add(
            ToolTestCase(
                Tools.PAGE,
                ToolTestGroup.NET,
                args = {
                    JSONObject()
                        .put("url", "https://example.com")
                        .put("max", 1000)
                        .put("timeout", 10_000)
                },
            ),
        )
        add(
            ToolTestCase(
                Tools.FX,
                ToolTestGroup.NET,
                args = { JSONObject().put("from", "USD").put("to", "CNY") },
            ),
        )
        add(
            ToolTestCase(
                Tools.WORLD_TIME,
                ToolTestGroup.NET,
                args = { JSONObject().put("action", "now").put("zone", "Asia/Shanghai") },
            ),
        )
        add(
            ToolTestCase(
                Tools.WEB_SEARCH,
                ToolTestGroup.NET,
                args = { JSONObject().put("query", "tooltest") },
            ),
        )
        add(ToolTestCase(Tools.RAIL, ToolTestGroup.NET, skipRes = R.string.se_tt_skip_args))

        add(
            ToolTestCase(
                Tools.BROWSE,
                ToolTestGroup.WEB,
                args = {
                    JSONObject()
                        .put("action", "open")
                        .put("url", "https://example.com")
                        .put("limit", 500)
                },
            ),
        )
        add(
            ToolTestCase(
                Tools.SCREEN,
                ToolTestGroup.WEB,
                pre = { b.ai.device.sys.a11y.A11y.ready() },
                args = { JSONObject().put("action", "tree") },
            ),
        )
        add(ToolTestCase(Tools.OPEN, ToolTestGroup.WEB, skipRes = R.string.se_tt_skip_danger))

        add(
            ToolTestCase(
                Tools.RENDER_MEDIA,
                ToolTestGroup.MEDIA,
                args = {
                    JSONObject()
                        .put("format", "png")
                        .put("width", 64)
                        .put("height", 64)
                        .put("out", p("render.png"))
                        .put(
                            "ops",
                            JSONArray()
                                .put(JSONObject().put("op", "clear").put("color", "#1f6feb")),
                        )
                },
            ),
        )
        add(
            ToolTestCase(
                Tools.VIEW,
                ToolTestGroup.MEDIA,
                args = {
                    JSONObject()
                        .put("path", p("view.svg"))
                        .put("action", "svg")
                        .put("out", p("view.png"))
                },
            ),
        )
        add(
            ToolTestCase(
                Tools.MODEL3D,
                ToolTestGroup.MEDIA,
                pre = { Model3dConf.ready() },
                args = { JSONObject().put("action", "engines") },
            ),
        )
        add(
            ToolTestCase(
                Tools.MEDIA_CONTROL,
                ToolTestGroup.MEDIA,
                id = "media_control_state",
                args = { JSONObject().put("action", "state") },
            ),
        )
        add(ToolTestCase(Tools.GEN_IMAGE, ToolTestGroup.MEDIA, skipRes = R.string.se_tt_skip_cost))
        add(ToolTestCase(Tools.GEN_VIDEO, ToolTestGroup.MEDIA, skipRes = R.string.se_tt_skip_cost))
        add(ToolTestCase(Tools.GEN_SPEECH, ToolTestGroup.MEDIA, skipRes = R.string.se_tt_skip_cost))

        add(
            ToolTestCase(
                Tools.A2A,
                ToolTestGroup.PLATFORM,
                args = { JSONObject().put("action", "nodes") },
            ),
        )
        add(
            ToolTestCase(
                Tools.LAN,
                ToolTestGroup.PLATFORM,
                args = { JSONObject().put("action", "status") },
            ),
        )
        add(
            ToolTestCase(
                Tools.MI_DEVICES,
                ToolTestGroup.PLATFORM,
                args = { JSONObject().put("action", "list") },
            ),
        )
        add(
            ToolTestCase(
                Tools.MUSIC_PLATS,
                ToolTestGroup.PLATFORM,
                args = { JSONObject().put("action", "list") },
            ),
        )
        add(ToolTestCase(Tools.MI_SCAN, ToolTestGroup.PLATFORM, skipRes = R.string.se_tt_skip_args))
        add(ToolTestCase(Tools.MI_READ, ToolTestGroup.PLATFORM, skipRes = R.string.se_tt_skip_args))
        add(
            ToolTestCase(
                Tools.MI_WRITE,
                ToolTestGroup.PLATFORM,
                skipRes = R.string.se_tt_skip_danger,
            ),
        )
        add(
            ToolTestCase(
                Tools.MI_ACTION,
                ToolTestGroup.PLATFORM,
                skipRes = R.string.se_tt_skip_danger,
            ),
        )
        add(
            ToolTestCase(
                Tools.MUSIC_LOGIN,
                ToolTestGroup.PLATFORM,
                skipRes = R.string.se_tt_skip_args,
            ),
        )
        add(
            ToolTestCase(
                Tools.MUSIC_CACHE,
                ToolTestGroup.PLATFORM,
                skipRes = R.string.se_tt_skip_danger,
            ),
        )
        add(ToolTestCase(Tools.QQ_BOT, ToolTestGroup.PLATFORM, skipRes = R.string.se_tt_skip_args))

        add(
            ToolTestCase(
                Tools.APKTOOL,
                ToolTestGroup.REV,
                args = { JSONObject().put("action", "info").put("path", selfApk()) },
            ),
        )
        add(
            ToolTestCase(
                Tools.MOD,
                ToolTestGroup.REV,
                args = { JSONObject().put("action", "info") },
            ),
        )

        add(ToolTestCase(Tools.FLOW_LIST, ToolTestGroup.AGENT))
        add(
            ToolTestCase(
                Tools.CHAT_CONTEXT,
                ToolTestGroup.AGENT,
                skipRes = R.string.se_tt_skip_args,
            ),
        )
        add(ToolTestCase(Tools.SKILL_READ, ToolTestGroup.AGENT, skipRes = R.string.se_tt_skip_args))
        add(ToolTestCase(Tools.ASK, ToolTestGroup.AGENT, skipRes = R.string.se_tt_skip_bg))
        add(ToolTestCase(Tools.SUB, ToolTestGroup.AGENT, skipRes = R.string.se_tt_skip_bg))
        add(ToolTestCase(Tools.FLOW_RUN, ToolTestGroup.AGENT, skipRes = R.string.se_tt_skip_bg))
        add(
            ToolTestCase(
                Tools.FLOW_SAVE,
                ToolTestGroup.AGENT,
                skipRes = R.string.se_tt_skip_danger,
            ),
        )
        // The read only catalog action is safe to run, every write action stays on skip
        add(
            ToolTestCase(
                Tools.SETTING,
                ToolTestGroup.AGENT,
                args = { JSONObject().put("action", "list").put("limit", 1) },
            ),
        )
        // A real submission reaches the developer, so the page only shows it on skip
        add(
            ToolTestCase(
                Tools.FEEDBACK,
                ToolTestGroup.AGENT,
                skipRes = R.string.se_tt_skip_danger,
            ),
        )
        add(ToolTestCase(Tools.FLOW_AUTO, ToolTestGroup.AGENT, skipRes = R.string.se_tt_skip_cost))
        add(ToolTestCase(Tools.CHOREO, ToolTestGroup.AGENT, skipRes = R.string.se_tt_skip_danger))
        Tools.SSH_ALL.forEach { n ->
            add(ToolTestCase(n, ToolTestGroup.AGENT, skipRes = R.string.se_tt_skip_args))
        }
    }

    fun casesOf(group: ToolTestGroup): List<ToolTestCase> = cases.filter { it.group == group }

    private fun clip(text: String): String {
        val line = text.lineSequence().map { it.trim() }.firstOrNull { it.isNotEmpty() }.orEmpty()
        return if (line.length > 120) line.take(120) + "…" else line
    }

    fun run(c: ToolTestCase): ToolTestResult {
        if (c.skipRes != 0) return ToolTestResult(ToolTestState.SKIP, App.self.getString(c.skipRes))
        if (c.tool !in Tools.all)
            return ToolTestResult(ToolTestState.SKIP, App.self.getString(R.string.se_tt_skip_env))
        if (c.pre != null && !runCatching { c.pre.invoke() }.getOrDefault(false)) {
            return ToolTestResult(ToolTestState.SKIP, App.self.getString(R.string.se_tt_skip_pre))
        }
        prepare()
        val out = runCatching {
            c.setup()
            Tools.execute(c.tool, c.args())
        }
            .getOrElse { e ->
                ToolOutcome(false, "异常：" + (e.message ?: e.javaClass.simpleName), Route.SANDBOX)
            }
        val state = if (out.ok) ToolTestState.PASS else ToolTestState.FAIL
        return ToolTestResult(state, clip(out.text))
    }
}