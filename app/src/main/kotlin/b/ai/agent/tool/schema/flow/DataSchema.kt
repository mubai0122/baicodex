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

package b.ai.agent.tool.schema.flow

import org.json.JSONArray
import org.json.JSONObject
import b.ai.agent.tool.Tools
import b.ai.agent.tool.exec.apps
import b.ai.agent.tool.schema.fn
import b.ai.agent.tool.schema.num
import b.ai.agent.tool.schema.params
import b.ai.agent.tool.schema.str
import b.ai.agent.tool.schema.toolIn

internal fun dataSchema(arr: JSONArray) {

    arr.put(
        fn(
            Tools.MEMORY,
            "把值得长期记住的事实、结论或用户偏好存进永久记忆。用户删掉之前，它每轮都会随系统提示生效；普通寒暄、临时信息不要存。",
            JSONObject()
                .put("type", "object")
                .put(
                    "properties",
                    JSONObject()
                        .put(
                            "text",
                            str("要记住的一句话，写成能独立看懂的陈述句"),
                        ),
                )
                .put("required", JSONArray().put("text")),
        ),
    )

    val qItem =
        JSONObject()
            .put("type", "object")
            .put(
                "properties",
                JSONObject()
                    .put("q", str("问题正文，一句话说清要选什么"))
                    .put(
                        "options",
                        JSONObject()
                            .put("type", "array")
                            .put("description", "可选项，2-4 个，短句，不要带 A/B 前缀")
                            .put("items", JSONObject().put("type", "string")),
                    )
                    .put(
                        "multi",
                        JSONObject().put("type", "boolean").put("description", "是否可多选，默认 false"),
                    )
                    .put(
                        "other",
                        JSONObject()
                            .put("type", "boolean")
                            .put("description", "末尾是否给「自己填写」，默认 true"),
                    )
                    .put(
                        "must",
                        JSONObject()
                            .put("type", "boolean")
                            .put("description", "是否必答，默认 false。必答题用户不答就无法提交，只在确实缺它就没法继续时才置 true"),
                    ),
            )
            .put("required", JSONArray().put("q").put("options"))
    arr.put(
        fn(
            Tools.ASK,
            "向用户提问以便确认细节。一次可以问多个问题，界面会按页展示（‹ 1/3 ›），每题列出可选项，" + "用户还能自己填写。信息不足时先问，不要靠猜。",
            JSONObject()
                .put("type", "object")
                .put(
                    "properties",
                    JSONObject()
                        .put(
                            "questions",
                            JSONObject()
                                .put("type", "array")
                                .put("description", "要问的问题，1-6 个")
                                .put("items", qItem),
                        ),
                )
                .put("required", JSONArray().put("questions")),
        ),
    )

    arr.put(
        fn(
            Tools.MEMORY_READ,
            "在永久记忆里按关键词检索，返回命中的记忆条目（带 id）与总条数。记忆条数多时不一定全在提示里，" +
                "遇到像是以前告诉过你的事（地址、密码、偏好、结论）但当前上下文没有，先用它查一次，别直接问用户、也别猜。" +
                "查询用短关键词效果最好，可以空格分隔多个词。",
            JSONObject()
                .put("type", "object")
                .put(
                    "properties",
                    JSONObject()
                        .put("query", str("关键词，空格分隔多个，例如「服务器 密码」"))
                        .put(
                            "limit",
                            JSONObject()
                                .put("type", "integer")
                                .put("description", "最多返回几条，默认 20，上限 50"),
                        ),
                )
                .put("required", JSONArray().put("query")),
        ),
    )

    arr.put(
        fn(
            Tools.MEMORY_DEL,
            "删除永久记忆。传 id 删指定一条（id 从 memory_search 结果里拿）；只传 query 时，" +
                "命中唯一一条才直接删，命中多条会把候选列出来，需要你再按 id 逐条删。" +
                "动手前先跟用户确认要删哪条，删完把删掉的内容告诉用户。",
            toolIn(
                JSONObject().put("id", num("要删的记忆 id")).put("query", str("按关键词找要删的记忆，只在能唯一定位时才删")),
            ),
        ),
    )

    arr.put(
        fn(
            Tools.JS,
            "在内置 QuickJS 里执行一段 JS（ES2023，没有 Node 的文件系统 / 网络模块）。脚本里可用：" +
                "console.log / print 输出、bai.call(工具名, 参数对象) 同步调用任意工具并拿到它的输出（形如 \"OK\\n...\"）、" +
                "registerTool({name, description, parameters, run}) 注册新工具。适合循环、JSON 变换、批量拼命令这类 shell 写起来别扭的活。",
            params(
                "script" to str("要执行的 JS 源码"),
                "timeout" to
                    JSONObject()
                        .put("type", "integer")
                        .put("description", "超时毫秒，默认 15000，最多 300000"),
            ),
        ),
    )

    arr.put(
        fn(
            Tools.SCREEN,
            "操作当前手机屏幕（无障碍）。先用 see/tree 看清界面再动手：tree 给控件树与坐标，see 额外存一张截图。" +
                "动作：tap 点坐标、long 长按、swipe 滑动、text 往焦点输入框打字、key 系统键(back/home/recents/notifications/quick)、" +
                "launch 按包名启动 App、apps 列出可启动的 App。没开无障碍会失败并提示用户去开。" +
                "多步操作（连着几下点击/输入/滑动）第一步先 action=start 让顶部胶囊常驻，全部做完最后一步 action=quiet 收起，" +
                "中间每步不用再管胶囊。" +
                "用户开了「勿扰操作（实验性功能）」时，每次 tap/long/swipe 前后会自动比对前台窗口，界面在操作途中变了就中止并说明原因；" +
                "这种中止是保护而非故障，按提示重新 see/tree 取最新坐标再试，不要原样重试同一组坐标。",
            JSONObject()
                .put("type", "object")
                .put(
                    "properties",
                    JSONObject()
                        .put(
                            "action",
                            str(
                                "see 控件树+截图(默认) / tree / shot / tap / long / swipe / text / key / launch / apps / " +
                                    "start 胶囊常驻 / quiet 收起胶囊",
                            ),
                        )
                        .put(
                            "x",
                            JSONObject()
                                .put("type", "integer")
                                .put("description", "tap/long/swipe 起点 x"),
                        )
                        .put(
                            "y",
                            JSONObject()
                                .put("type", "integer")
                                .put("description", "tap/long/swipe 起点 y"),
                        )
                        .put(
                            "x2",
                            JSONObject().put("type", "integer").put("description", "swipe 终点 x"),
                        )
                        .put(
                            "y2",
                            JSONObject().put("type", "integer").put("description", "swipe 终点 y"),
                        )
                        .put(
                            "dur",
                            JSONObject().put("type", "integer").put("description", "长按 / 滑动时长毫秒"),
                        )
                        .put("text", str("text 动作要输入的文字；start 时可给一句「正在做什么」，会显示在胶囊上"))
                        .put("key", str("key 动作：back / home / recents / notifications / quick"))
                        .put("app", str("launch 用包名；不确定就先 action=apps"))
                        .put(
                            "all",
                            JSONObject()
                                .put("type", "boolean")
                                .put(
                                    "description",
                                    "tree / see 时是否连没有文字的空壳容器一起输出，默认 false；默认读不到控件时也会自动附一份诊断输出",
                                ),
                        ),
                )
                .put("required", JSONArray().put("action")),
        ),
    )

    arr.put(
        fn(
            Tools.CLIP,
            "读写剪贴板：action=get 读当前剪贴板文本；action=set 把 text 写进剪贴板。",
            JSONObject()
                .put("type", "object")
                .put(
                    "properties",
                    JSONObject()
                        .put("action", str("get（默认）或 set"))
                        .put("text", str("仅 set：要复制进剪贴板的文字")),
                )
                .put("required", JSONArray().put("action")),
        ),
    )

    arr.put(
        fn(
            Tools.DEVICE,
            "控制本机硬件与系统开关：手电筒、WiFi、移动数据、定位、蓝牙、飞行模式、WiFi 热点、NFC、" +
                "自动旋转 / 方向锁、亮度、音量与铃声模式、系统闹钟与倒计时、系统日程。用 action 选具体动作，其余参数按动作给。\n" +
                "可用 action：torch_on / torch_off / torch_state（手电筒，可带 strength 1..5）；" +
                "torch_bright（手电筒按百分比 0..100 调光，0 关闭；HAL 多档优先，否则写 LED 亮度节点）/" +
                "torch_dim（查本机是否支持调光、走哪条路径）；" +
                "wifi_on / wifi_off / wifi_state（需要 root 或 Shizuku）；" +
                "wifi_scan（扫周围 WiFi，带 limit 上限，返回 SSID / 信号 / 加密方式 / 频段 / BSSID）/" +
                "wifi_connect（带 ssid 与 password，可选 security：open / owe / wpa2 / wpa3 / wep，" +
                "不填按扫描结果推断，属高危）；" +
                "data_on / data_off / data_state（移动数据，会消耗流量，属高危）；" +
                "loc_on / loc_off / loc_state（系统定位总开关，走 location_mode，需要 root 或 Shizuku）；" +
                "bt_on / bt_off / bt_state（蓝牙开关，读 global.bluetooth_on）；" +
                "bt_scan（蓝牙扫描经典 + BLE，带 seconds 3..20，返回名称 / MAC / 信号 / 类型，结果缓存供连接用）/" +
                "bt_connect（带 target：MAC 或上次扫描到的名称，可选 mode：connect 默认 / pair 仅配对，属高危）；" +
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
            JSONObject()
                .put("type", "object")
                .put(
                    "properties",
                    JSONObject()
                        .put("action", str("要执行的动作，见工具说明里的清单"))
                        .put(
                            "strength",
                            JSONObject()
                                .put("type", "integer")
                                .put("description", "torch_on：亮度档 1..5，不填用系统默认"),
                        )
                        .put(
                            "enable",
                            JSONObject()
                                .put("type", "boolean")
                                .put(
                                    "description",
                                    "rotate_auto / bright_auto：true 开、false 关，不填按开处理",
                                ),
                        )
                        .put(
                            "degrees",
                            JSONObject()
                                .put("type", "integer")
                                .put("description", "rotate_lock：0 / 90 / 180 / 270"),
                        )
                        .put(
                            "percent",
                            JSONObject()
                                .put("type", "integer")
                                .put(
                                    "description",
                                    "bright / volume：0..100；torch_bright：0..100，0 表示关闭",
                                ),
                        )
                        .put(
                            "stream",
                            str("volume：music（默认）/ ring / alarm / notification / call / system"),
                        )
                        .put("ssid", str("spot_on：热点名称，留空用 Baicodex；wifi_connect：要连的 WiFi 名"))
                        .put(
                            "password",
                            str("spot_on / wifi_connect：密码；热点留空表示开放热点，WiFi 的 open / owe 必须留空"),
                        )
                        .put(
                            "security",
                            str("wifi_connect：open / owe / wpa2 / wpa3 / wep；不填按最近一次扫描结果推断"),
                        )
                        .put(
                            "limit",
                            JSONObject()
                                .put("type", "integer")
                                .put("description", "wifi_scan：最多列出几个，默认 12，上限 40"),
                        )
                        .put("target", str("bt_connect：MAC（AA:BB:CC:DD:EE:FF）或上次 bt_scan 里的设备名"))
                        .put("mode", str("bt_connect：connect（默认，配对并连接）/ pair（只配对）"))
                        .put(
                            "seconds",
                            JSONObject()
                                .put("type", "integer")
                                .put("description", "bt_scan：扫描秒数，3..20，默认 8"),
                        )
                        .put("mode", str("ringer：silent / vibrate / normal"))
                        .put(
                            "hour",
                            JSONObject()
                                .put("type", "integer")
                                .put("description", "alarm：小时 0..23"),
                        )
                        .put(
                            "minute",
                            JSONObject()
                                .put("type", "integer")
                                .put("description", "alarm：分钟 0..59"),
                        )
                        .put(
                            "days",
                            JSONObject()
                                .put("type", "array")
                                .put("description", "alarm：重复的星期，1=周一…7=周日；不填表示只响一次")
                                .put("items", JSONObject().put("type", "integer")),
                        )
                        .put(
                            "seconds",
                            JSONObject()
                                .put("type", "integer")
                                .put("description", "timer：倒计时秒数，1..86400"),
                        )
                        .put("label", str("alarm / timer：显示在闹钟上的文字"))
                        .put(
                            "skip_ui",
                            JSONObject()
                                .put("type", "boolean")
                                .put("description", "alarm / timer：true（默认）直接写入，不再让用户在时钟里确认"),
                        )
                        .put("title", str("calendar：日程标题"))
                        .put(
                            "begin",
                            JSONObject()
                                .put("type", "integer")
                                .put("description", "calendar：开始时间，epoch 毫秒"),
                        )
                        .put(
                            "end",
                            JSONObject()
                                .put("type", "integer")
                                .put("description", "calendar：结束时间，epoch 毫秒；不给就用 minutes"),
                        )
                        .put(
                            "minutes",
                            JSONObject()
                                .put("type", "integer")
                                .put("description", "calendar：持续多少分钟"),
                        )
                        .put(
                            "all_day",
                            JSONObject()
                                .put("type", "boolean")
                                .put("description", "calendar：true 表示全天事件"),
                        )
                        .put("rrule", str("calendar：重复规则，例如 FREQ=WEEKLY;BYDAY=MO；留空表示单次"))
                        .put("description", str("calendar：日程正文"))
                        .put("location", str("calendar：地点"))
                        .put(
                            "remind_minutes",
                            JSONObject()
                                .put("type", "integer")
                                .put("description", "calendar：提前多少分钟提醒，-1 表示不提醒"),
                        )
                        .put("timezone", str("calendar：时区 ID，留空跟随系统"))
                        .put(
                            "day",
                            str("calendar_open：要跳到的日期，yyyy-MM-dd 或 yyyy-MM-dd HH:mm；留空=今天"),
                        ),
                )
                .put("required", JSONArray().put("action")),
        ),
    )

    arr.put(
        fn(
            Tools.OPEN,
            "打开链接或分享文本：action=url 用浏览器打开网页；action=share 拉起系统分享面板把 text 发出去。",
            JSONObject()
                .put("type", "object")
                .put(
                    "properties",
                    JSONObject()
                        .put("action", str("url（默认）或 share"))
                        .put("url", str("仅 url：要打开的网址"))
                        .put("text", str("仅 share：要分享的文字")),
                )
                .put("required", JSONArray().put("action")),
        ),
    )

    arr.put(
        fn(
            Tools.NOTI,
            "通知：action=list 看今天收到的通知（app 可按应用名/包名筛）；action=send 给用户发一条本地通知。",
            JSONObject()
                .put("type", "object")
                .put(
                    "properties",
                    JSONObject()
                        .put("action", str("list（默认）或 send"))
                        .put("app", str("仅 list：只看这个应用的通知，留空=全部"))
                        .put(
                            "limit",
                            JSONObject()
                                .put("type", "integer")
                                .put("description", "仅 list：最多几条，默认 30"),
                        )
                        .put("title", str("仅 send：通知标题"))
                        .put("text", str("仅 send：通知正文")),
                )
                .put("required", JSONArray().put("action")),
        ),
    )

    arr.put(
        fn(
            Tools.PROJ,
            "新建 Android 项目：一条调用生成可直接构建的标准工程（Gradle KTS + version catalog）。\n" +
                "mode=java（Java + XML + ViewBinding）/ kotlin（Kotlin + XML + ViewBinding）/ compose（Kotlin + Compose，无 layout XML）/ " +
                "cpp（Kotlin + XML + NDK C++ 模块，CMake 构建）/ rust（Kotlin + XML + Rust cdylib 模块，cargo-ndk 构建）。\n" +
                "默认版本全部取当前最新：AGP 9.1.0 / Kotlin 2.5.0 / Gradle 9.3.1 / Compose BOM 2025.10.01 / compileSdk 37 / targetSdk 37 / NDK 28.2.13676358。\n" +
                "需要换版本就传 versions，格式 key=value 逗号分隔，可写 agp / kotlin / gradle / compose / core / appcompat / material / " +
                "constraintlayout / activitycompose / lifecycle / junit / testjunit / espresso / ndk / rustandroid / sdk / minsdk / targetsdk，未知键会被忽略。\n" +
                "gradle-wrapper 三件套（gradlew / gradlew.bat / gradle-wrapper.jar）由内置资源直接落盘，不需要再跑 gradle wrapper。\n" +
                "构建一律用内置的 linux_shell（Ubuntu proot，已装 JDK / Gradle / CMake），不要在 Termux 里另装工具链；" +
                "rust 模式先 cargo install cargo-ndk，再 ./gradlew cargoBuild assembleDebug。\n" +
                "目标目录已有 app/build.gradle.kts 时会拒绝执行，避免覆盖真实源码。",
            toolIn(
                JSONObject()
                    .put("path", str("项目建在哪个目录，必填"))
                    .put("name", str("项目名，留空用目录名"))
                    .put("package", str("包名，留空按项目名推导 com.example.xxx"))
                    .put("mode", str("java / kotlin / compose / cpp / rust，默认 kotlin"))
                    .put("versions", str("版本覆盖，key=value 逗号分隔，例如 kotlin=2.5.0,agp=9.1.0")),
                "path",
            ),
        ),
    )

    arr.put(
        fn(
            Tools.SKILL_READ,
            "取某个技能的完整用法（README）。第一次用一个技能前先调它，看清参数与示例再调具体函数。",
            params("name" to str("技能 id 或名字，见系统提示里的技能清单")),
        ),
    )
}
