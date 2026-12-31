/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:23
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.screen.settings.core

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.App
import b.ai.R
import b.ai.agent.persona.Personas
import b.ai.agent.run.Agent
import b.ai.core.cfg.app.Cfg
import b.ai.core.plugin.skill.Skills
import b.ai.net.api.llm.think.ThinkRules
import b.ai.net.mcp.Mcp
import b.ai.net.search.agg.Search
import b.ai.ui.dialog.sheet.FlowSheet
import b.ai.ui.dialog.HostInOverlay
import b.ai.ui.dialog.sheet.PackDialog
import b.ai.ui.dialog.perm.PermAsk
import b.ai.ui.dialog.perm.PermAskDialog
import b.ai.ui.dialog.ScrimCard
import b.ai.ui.glass.fx.GlassPerf
import b.ai.ui.glass.panel.LocalGlassBtnBackdrop
import b.ai.ui.glass.fx.ProvideCardBackdrop
import b.ai.ui.glass.panel.backdropPageInset
import b.ai.ui.glass.panel.drawPageBg
import b.ai.ui.glass.fx.glassPageLayer
import b.ai.ui.glass.fx.liquidBg
import b.ai.ui.glass.panel.pageBg
import b.ai.ui.glass.fx.rememberPageBgBackdrop
import b.ai.ui.screen.settings.about.*
import b.ai.ui.screen.settings.about.cfg.*
import b.ai.ui.screen.settings.about.upd.*
import b.ai.ui.screen.settings.agent.*
import b.ai.ui.screen.settings.agent.dev.*
import b.ai.ui.screen.settings.agent.dsh.*
import b.ai.ui.screen.settings.agent.sec.*
import b.ai.ui.screen.settings.chat.*
import b.ai.ui.screen.settings.ia.*
import b.ai.ui.screen.settings.ia.hub.*
import b.ai.ui.screen.settings.ia.term.*
import b.ai.ui.screen.settings.kit.*
import b.ai.ui.screen.settings.kit.sec.*
import b.ai.ui.screen.settings.model.card.prov.*
import b.ai.ui.screen.settings.model.card.sec.*
import b.ai.ui.screen.settings.model.local.*
import b.ai.ui.screen.settings.model.local.dlg.*
import b.ai.ui.screen.settings.model.setup.*
import b.ai.ui.screen.settings.model.setup.pick.*
import b.ai.ui.screen.settings.perm.*
import b.ai.ui.screen.settings.perm.a11y.*
import b.ai.ui.screen.settings.ui.*
import b.ai.ui.screen.settings.ui.sec.*
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.AccentBlueSoft
import b.ai.ui.theme.BgGray
import b.ai.ui.theme.BorderGray
import b.ai.ui.theme.SurfaceMuted
import b.ai.ui.theme.SurfaceWhite
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.widget.kit.FloatTab
import b.ai.ui.widget.kit.FloatTabBar
import b.ai.ui.widget.base.PickSheet
import b.ai.ui.widget.kit.sheet.WsPurge
import b.ai.ui.widget.kit.sheet.WsPurgeDialog
import b.ai.ui.widget.base.tap
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.nav.core.NavDisplay
import top.yukonga.miuix.kmp.nav.core.NavDisplayEffects
import top.yukonga.miuix.kmp.nav.transition.NavTransitions
import b.ai.ui.screen.settings.core.se.SeHost
import b.ai.ui.screen.settings.core.se.SeSearch
import b.ai.ui.screen.settings.core.ui.SeNewBarExpanded
import b.ai.ui.screen.settings.core.ui.SeNewTopBar
import b.ai.ui.screen.settings.core.ui.captureSeBarBackdrop

internal val SettingsTabs =
    listOf(
        FloatTab(R.string.se_002) { c ->
            Icon(Icons.Filled.Email, null, tint = c, modifier = Modifier.size(18.dp))
        },
        FloatTab(R.string.se_001) { c ->
            Icon(Icons.Filled.Settings, null, tint = c, modifier = Modifier.size(18.dp))
        },
        FloatTab(R.string.se_003) { c ->
            Icon(Icons.Filled.Create, null, tint = c, modifier = Modifier.size(18.dp))
        },
        FloatTab(R.string.se_005) { c ->
            Icon(Icons.Filled.MoreVert, null, tint = c, modifier = Modifier.size(18.dp))
        },
        FloatTab(R.string.se_004) { c ->
            Icon(Icons.Filled.List, null, tint = c, modifier = Modifier.size(18.dp))
        },
        FloatTab(R.string.se_006) { c ->
            Icon(Icons.Filled.Info, null, tint = c, modifier = Modifier.size(18.dp))
        },
    )

internal val MD_PREVIEW
    get() = App.self.getString(R.string.md_preview_sample)

internal val TINT_NAMES =
    listOf(
        R.string.se_tint_0,
        R.string.se_tint_1,
        R.string.se_tint_2,
        R.string.se_tint_3,
        R.string.se_tint_4,
        R.string.se_tint_5,
        R.string.se_tint_6,
        R.string.se_tint_7,
    )

internal data class SettingEntry(
    val labelRes: Int,
    val tabRes: Int,
    val hintRes: Int = 0,
    val hintRaw: String = "",
    val pageId: String? = null,
)

internal val PageHints =
    mapOf(
        "model_cfg" to "提供商 APIKey 模型 能力 上下文窗口 窗口 最大模式 深度思考 切换 provider api key model capability context window max mode thinking switch",
        "model_param" to "温度 top_p token 参数 思考强度 temperature top_p token params thinking effort",
        "model_think" to
            "思考 思考规则 深度思考 reasoning 模型名匹配 下发字段 强度 预算 规则引擎 think thinking reasoning model match field effort budget rules",
        "model_orch" to
            "编排 任务分解 规划 拆解 DAG 步骤链 子任务 计划 并行 依赖 orchestration task planning dag steps subtask plan parallel deps",
        "model_subagent" to
            "子智能体 预设 分智能体 subagent 工具白名单 只读 subagent preset tools allowlist readonly",
        "model_mm" to
            "多模态 AI并发总结 并发总结 生图 文生图 图像生成 生视频 文生视频 生语音 语音合成 决策模型 联网检索 搜索平台 搜索引擎 百度 搜狗 360 DuckDuckGo Jina Exa Tavily Serper Brave 博查 SearXNG Bing Google multimodal concurrent summary imagegen text2img video voice tts decision model search platforms",
        "model_voice" to
            "TTS 朗读 音色 语速 语音识别 STT 麦克风 tts speak voice rate speech recognition stt microphone",
        "model_mem" to "记忆 长期记忆 偏好 自动整理 memory long term preference auto organize",
        "model_local" to "GGUF 本地模型 离线 量化 推理 gguf local model offline quant inference",
        "chat_ctx" to "上下文压缩 压缩 轮数 摘要 总结 用量 compaction summary rounds usage",
        "chat_prompt" to
            "提示词优化 四芒星 模型 保留原语言 优化方向 prompt optimize wand model keep language direction",
        "chat_inout" to
            "注入输入与输出 注入 时间 电池 位置 通知 用量 系统提示 回复信息 元信息 waifu 流式 草稿 输出偏好 文风 inject input output time battery location notification usage system prompt meta waifu streaming draft style",
        "chat_session" to
            "会话 历史 导出 收藏夹 工作区 启动时打开 启动 记住 上次 默认 新会话 归档 归档密码 修改归档密码 隐私会话 隐私 临时 落库 加密 永不落库 内存 保险库 session history export favorites workspace launch start open remember last default new chat archive password private privacy temp vault mem lock memory",
        "chat_perm" to
            "权限 工作方式 Shizuku Root 无障碍 悬浮窗 实验性 permission work mode shizuku root accessibility overlay experimental",
        "chat_star" to "收藏夹 收藏 星标 置顶 重要会话 归档 favorites star pinned important archive",
        "ui_look" to
            "语言 主题色 字号 背景 玻璃质感 卡片 圆角 输入框 字体 深色 搜索引用 来源角标 language accent font size background glass card radius input font dark search citation source",
        "ui_md" to
            "Markdown 行距 段间距 代码字号 留白 排版 公式 数学 LaTeX KaTeX JLaTeXMath 渲染引擎 3D 模型 glb gltf stl WebView OpenGL OpenES Vulkan 预览 markdown line spacing code size whitespace layout math latex katex renderer model preview engine",
        "ui_person" to "头像 气泡 胶囊 极简 开屏 avatar bubble capsule minimal splash",
        "ui_nav" to
            "悬浮聊天窗 手势 预测性返回 底栏 导航 floating chat gesture predictive back bottom bar navigation",
        "ui_emoji" to "表情 自定义 贴纸 分类 重置 emoji custom sticker category reset",
        "ui_charge" to
            "思考充能 滑块配置 手感 刻度点 粒子形状 配色 星尘 流星 微闪 最高档 星尘迸发 effort slider motion ticks particle shape palette stardust meteor twinkle burst",
        "ext_auto" to "自动化 定时任务 工作流 通知触发 automation schedule workflow trigger",
        "ext_agent" to "角色 人设 技能 系统提示 技能包 专区 persona skill system prompt pack zone",
        "ext_link" to
            "接入 MCP A2A 节点 服务 新增 添加 编辑 刷新 测试 mcp a2a node service add new edit refresh test",
        "ext_tool" to
            "工具 权限 注入 工具注入 参数表 全部注入 部分注入 只注入名称 开关 能力 路由 工具链 tool permission inject injection schema parameter switch capability route chain 汇率 汇率换算 货币 兑换 世界时间 时间获取 时区 fx_rate world_time exchange rate currency timezone",
        "ext_ws" to "工作区 目录 根目录 绑定 目录树 workspace directory root bind tree",
        "ext_linux" to
            "Linux Ubuntu 沙箱 终端 proot 镜像源 依赖 自检 测速 linux ubuntu sandbox terminal proot mirror dependency selftest speed",
        "ext_dsh" to
            "DeepSeek Harness 插件 引擎 广场 工具 技能 联网 MCP 开关 装载 cordis deepseek harness plugin engine market tool skill network mcp switch load cordis",
        "ext_hub" to "生态 专区 插件 广场 市场 ecosystem zone plugin market",
        "ext_toolset" to "工具集 平台 分组 第三方 机器人 toolset platform group bot",
        "ext_tooltest" to "工具测试 一键测试 自检 冒烟 沙盒 smoke tool test selftest sandbox",
        "ext_qqbot" to
            "QQ 机器人 官方 bot QQBot appId appSecret 群聊 单聊 频道 沙箱 qq bot official group c2c guild sandbox",
        "ext_qqbot_conf" to
            "QQ 机器人 配置 appId appSecret 密钥 沙箱 Markdown 超时 通道 qq bot config secret sandbox timeout channel",
        "ext_modeling" to
            "3D 建模 模型 引擎 blender openscad cadquery mesh STL OBJ 网格 modeling 3d model engine",
        "ext_modeling_conf" to
            "3D 建模 配置 默认引擎 镜像 安装 blender openscad cadquery 模型 导出 modeling config default engine mirror install",
        "ext_glb_conf" to
            "预览配置 3D 预览 GLB 底色 背景 抗锯齿 像素比 视场角 距离 抽屉 宽度 高度 轮询 自动播放 循环 glb preview config background antialias pixel ratio fov distance drawer width height polling autoplay loop",
        "ext_rev" to "逆向 反编译 反汇编 APK so jadx apktool radare2 工具 reverse decompile disasm",
        "ext_rev_conf" to
            "逆向 工具 配置 镜像 安装 下载 jadx apktool radare2 so 反汇编 reverse config mirror install jadx apktool radare2",
        "ext_mi" to "小米 米家 IoT 智能家居 设备 xiaomi mijia iot smart home device",
        "ext_mi_login" to "小米 登录 账号 授权 扫码 xiaomi login account auth scan",
        "ext_mi_dev" to "小米 设备 局域网 扫描 属性 台账 xiaomi device lan scan property ledger",
        "ext_mi_ch" to "小米 通道 区域 诊断 xiaomi channel region diagnose",
        "ext_music" to "音乐 网易云 QQ音乐 酷我 音质 music netease qq kuwo quality",
        "ext_lan" to "局域网 配对码 发现 传输 端口 lan pairing code discovery transfer port",
        "ext_box" to "盒子 目录 白名单 读写 越界 box directory allowlist read write scope",
        "ext_log" to
            "系统日志 日志开关 加密 保留天数 滚动覆盖 查看日志 清空日志 log switch encrypt retention rotate view clear",
        "stat" to "统计 用量 token 次数 分布 方格 stats usage token count distribution grid",
        "about" to "关于 版本 更新 开源许可 反馈 开发者模式 about version update license feedback developer mode",
    )

internal val pageEntries: List<SettingEntry> by lazy {
    val tabs =
        listOf(
            R.string.se_001,
            R.string.se_002,
            R.string.se_003,
            R.string.se_005,
            R.string.se_004,
            R.string.se_006,
        )
    SePages.map { p ->
        SettingEntry(
            labelRes = p.titleRes,
            tabRes = tabs.getOrElse(p.cat) { R.string.se_001 },
            hintRes = p.subRes,
            hintRaw = PageHints[p.id].orEmpty(),
            pageId = p.id,
        )
    }
}

internal val SettingIndex =
    pageEntries +
        listOf(
            SettingEntry(R.string.se_007, R.string.se_001, R.string.se_008, pageId = "model_cfg"),
            SettingEntry(R.string.se_009, R.string.se_001, R.string.se_010, pageId = "model_cfg"),
            SettingEntry(R.string.se_011, R.string.se_001, R.string.se_012, pageId = "model_cfg"),
            SettingEntry(R.string.se_013, R.string.se_001, R.string.se_014, pageId = "model_param"),
            SettingEntry(
                R.string.se_v_in_t,
                R.string.se_001,
                R.string.se_v_in_d,
                pageId = "model_voice",
            ),
            SettingEntry(
                R.string.se_v_out_t,
                R.string.se_001,
                R.string.se_v_out_d,
                pageId = "model_voice",
            ),
            SettingEntry(R.string.se_124, R.string.se_001, R.string.se_125, pageId = "model_voice"),
            SettingEntry(R.string.se_015, R.string.se_002, R.string.se_016, pageId = "chat_ctx"),
            SettingEntry(R.string.se_017, R.string.se_002, R.string.se_018, pageId = "chat_inout"),
            SettingEntry(R.string.se_019, R.string.se_002, R.string.se_020, pageId = "chat_inout"),
            SettingEntry(
                R.string.se_019,
                R.string.se_002,
                hintRaw = "草稿 图片 有效期 输入不丢 draft image expiry keep input",
                pageId = "chat_inout",
            ),
            SettingEntry(
                R.string.se_019,
                R.string.se_002,
                hintRaw = "输出偏好 文风 常驻提示 output style persistent prompt",
                pageId = "chat_inout",
            ),
            SettingEntry(
                R.string.se_021,
                R.string.se_002,
                R.string.se_022,
                pageId = "chat_session",
            ),
            SettingEntry(
                R.string.se_023,
                R.string.se_002,
                R.string.se_024,
                pageId = "chat_session",
            ),
            SettingEntry(R.string.se_025, R.string.se_002, R.string.se_026, pageId = "chat_perm"),
            SettingEntry(R.string.se_027, R.string.se_002, R.string.se_028, pageId = "chat_perm"),
            SettingEntry(R.string.se_029, R.string.se_002, hintRaw = "", pageId = "chat_perm"),
            SettingEntry(R.string.se_030, R.string.se_003, R.string.se_031, pageId = "ui_look"),
            SettingEntry(R.string.se_032, R.string.se_003, hintRaw = "", pageId = "ui_look"),
            SettingEntry(R.string.se_033, R.string.se_003, R.string.se_034, pageId = "ui_look"),
            SettingEntry(R.string.se_035, R.string.se_003, R.string.se_036, pageId = "ui_look"),
            SettingEntry(
                R.string.se_037,
                R.string.se_003,
                hintRaw = "预测性返回 手势 predictive back gesture",
                pageId = "ui_nav",
            ),
            SettingEntry(
                R.string.se_pg_ui_theme,
                R.string.se_003,
                hintRaw =
                    "卡片圆角 玻璃 背景 主题色 字号 输入框 回到底部按钮 card radius glass background accent font size input scroll to bottom",
                pageId = "ui_look",
            ),
            SettingEntry(
                R.string.se_pg_md,
                R.string.se_003,
                hintRaw =
                    "Markdown 行距 段间距 缩进 留白 代码字号 排版 预览 公式 数学 LaTeX KaTeX JLaTeXMath 渲染引擎 建模文件 3D 模型 glb gltf stl WebView OpenGL OpenES Vulkan 预览 markdown line height spacing indent whitespace code size layout preview math latex katex renderer model file engine",
                pageId = "ui_md",
            ),
            SettingEntry(
                R.string.se_032,
                R.string.se_003,
                hintRaw =
                    "字体 字体文件 气泡字体 导入 全局缩进 弹窗圆角 滑块 miuix 轨道 主题色 font file bubble import indent dialog radius slider track accent",
                pageId = "ui_look",
            ),
            SettingEntry(
                R.string.se_bal,
                R.string.se_003,
                hintRaw = "余额 余额通知 低余额提醒 阈值 DeepSeek 充值 balance notify low threshold recharge",
                pageId = "ui_person",
            ),
            SettingEntry(
                R.string.se_pg_chat_session,
                R.string.se_002,
                hintRaw =
                    "会话列表 重命名 删除 置顶 从 DeepSeek 导入历史 C 端 后缀 工作区 session list rename delete pin import history suffix workspace",
                pageId = "chat_session",
            ),
            SettingEntry(
                R.string.tx_star_page,
                R.string.se_002,
                hintRaw = "收藏夹 收藏 星标 favorites star",
                pageId = "chat_star",
            ),
            SettingEntry(R.string.se_038, R.string.se_004, R.string.se_039, pageId = "stat"),
            SettingEntry(R.string.se_040, R.string.se_004, R.string.se_041, pageId = "stat"),
            SettingEntry(R.string.se_042, R.string.se_004, R.string.se_043, pageId = "stat"),
            SettingEntry(R.string.se_044, R.string.se_005, R.string.se_045, pageId = "ext_auto"),
            SettingEntry(
                R.string.se_046,
                R.string.se_005,
                hintRaw = "web_search",
                pageId = "ext_link",
            ),
            SettingEntry(R.string.se_047, R.string.se_005, hintRaw = "", pageId = "ext_agent"),
            SettingEntry(R.string.se_048, R.string.se_005, hintRaw = "", pageId = "ext_agent"),
            SettingEntry(R.string.se_049, R.string.se_005, hintRaw = "", pageId = "ext_agent"),
            SettingEntry(
                R.string.mcp_title,
                R.string.se_005,
                R.string.mcp_sub,
                pageId = "ext_link",
            ),
            SettingEntry(R.string.se_050, R.string.se_005, hintRaw = "", pageId = "ext_tool"),
            SettingEntry(
                R.string.se_051,
                R.string.se_005,
                hintRaw = "JDK / gradle / Android SDK",
                pageId = "ext_tool",
            ),
            SettingEntry(R.string.se_052, R.string.se_005, R.string.se_053, pageId = "ext_linux"),
            SettingEntry(R.string.se_054, R.string.se_006, R.string.se_055, pageId = "about"),
            SettingEntry(
                R.string.se_pg_log,
                R.string.se_005,
                R.string.se_pg_log_sub,
                pageId = "ext_log",
            ),
            SettingEntry(
                R.string.se_hub_qq,
                R.string.se_005,
                R.string.se_pg_qq_sub,
                pageId = "ext_qqbot",
            ),
            SettingEntry(
                R.string.qqb_on,
                R.string.se_005,
                hintRaw = "QQ 机器人 启用 开关 bot enable switch",
                pageId = "ext_qqbot_conf",
            ),
            SettingEntry(
                R.string.qqb_appid,
                R.string.se_005,
                hintRaw = "QQ 机器人 AppID AppSecret 密钥 bot appid secret",
                pageId = "ext_qqbot_conf",
            ),
            SettingEntry(
                R.string.qqb_sandbox,
                R.string.se_005,
                hintRaw = "QQ 机器人 沙箱 Markdown 超时 通道 bot sandbox markdown timeout channel",
                pageId = "ext_qqbot_conf",
            ),
            SettingEntry(
                R.string.se_hub_model3d,
                R.string.se_005,
                R.string.se_pg_model3d_sub,
                pageId = "ext_modeling",
            ),
            SettingEntry(
                R.string.m3d_on,
                R.string.se_005,
                hintRaw = "3D 建模 启用 开关 model3d enable switch",
                pageId = "ext_modeling_conf",
            ),
            SettingEntry(
                R.string.m3d_def_engine,
                R.string.se_005,
                hintRaw = "3D 建模 默认引擎 mesh blender openscad cadquery default engine",
                pageId = "ext_modeling_conf",
            ),
            SettingEntry(
                R.string.m3d_engines,
                R.string.se_005,
                hintRaw = "3D 建模 引擎 安装 blender openscad cadquery 镜像 engine install mirror",
                pageId = "ext_modeling_conf",
            ),
            SettingEntry(
                R.string.glb_conf_title,
                R.string.se_005,
                hintRaw = "预览配置 3D 预览 GLB 底色 背景 抗锯齿 像素比 视场角 距离 抽屉 自动播放 循环 preview config background antialias fov drawer",
                pageId = "ext_glb_conf",
            ),
            SettingEntry(
                R.string.se_hub_rev,
                R.string.se_005,
                R.string.se_pg_rev_sub,
                pageId = "ext_rev",
            ),
            SettingEntry(
                R.string.rev_on,
                R.string.se_005,
                hintRaw = "逆向 工具 启用 开关 reverse enable switch",
                pageId = "ext_rev_conf",
            ),
            SettingEntry(
                R.string.rev_mirror,
                R.string.se_005,
                hintRaw = "逆向 工具 镜像 源 下载 mirror source download",
                pageId = "ext_rev_conf",
            ),
            SettingEntry(
                R.string.rev_deps,
                R.string.se_005,
                hintRaw = "逆向 工具 jadx apktool radare2 安装 卸载 下载 decompile disasm install",
                pageId = "ext_rev_conf",
            ),
            SettingEntry(
                R.string.se_gd_title,
                R.string.se_006,
                R.string.se_sec_sub,
                pageId = "about",
            ),
        )

internal fun tabIndex(res: Int): Int =
    SettingsTabs.indexOfFirst { it.labelRes == res }.coerceAtLeast(0)

@Composable
fun SettingsScreen(
    backProgress: Float = 0f,
    initialTab: Int = 0,
    onOpenFeedback: () -> Unit = {},
    onOpenPet: () -> Unit = {},
    onOpenStars: () -> Unit = {},
    onOpenMemory: () -> Unit = {},
    onOpenDsh: () -> Unit = {},
    onOpenChatMsg: (String, Long) -> Unit = { _, _ -> },
    onBack: () -> Unit,
) {
    val ctx = LocalContext.current
    android.util.Log.w("Boot", "settings enter")
    val host = remember { SeHost().also { it.tab = initialTab } }
    val view = androidx.compose.ui.platform.LocalView.current
    val searchHits =
        remember(host.fq, host.find) {
            if (host.find && host.fq.isNotBlank()) SeSearch.search(ctx, host.fq) else emptyList()
        }
    host.searchHits = searchHits
    remember {
        GlassPerf.switched()
        Unit
    }
    val seBarPadPx = if (Cfg.seNewUi) with(LocalDensity.current) { SeNewBarExpanded.toPx() } else 0f
    host.onBack = onBack
    host.onOpenFeedback = onOpenFeedback
    host.onOpenPet = onOpenPet
    host.onOpenStars = onOpenStars
    host.onOpenMemory = onOpenMemory
    host.onOpenDsh = onOpenDsh
    host.onOpenChatMsg = onOpenChatMsg
    LaunchedEffect(Agent.messages.size, Agent.sessionId) {
        host.stats = withContext(Dispatchers.IO) { Agent.stats() }
    }

    val (pageTop, pageBottom) = backdropPageInset()
    val bgDensity = LocalDensity.current
    val pageBackdrop = rememberLayerBackdrop {
        drawRect(BgGray)
        drawPageBg(bgDensity, offsetY = -pageTop, fullHeight = size.height + pageTop + pageBottom)
        drawContent()
    }
    val cardBackdrop = rememberLayerBackdrop {
        drawRect(BgGray)
        drawContent()
    }
    // The bar layer records the page background only, the buttons sampling it live inside the
    // subtree this node hosts, so recording drawContent would make the layer its own ancestor
    val barBackdrop: LayerBackdrop? = rememberPageBgBackdrop()

    // The buttons borrow the same miuix page layer the new top bar samples
    CompositionLocalProvider(LocalGlassBtnBackdrop provides barBackdrop) {
    ProvideCardBackdrop(cardBackdrop) {
        Box(
            Modifier.fillMaxSize().graphicsLayer {
                translationX = size.width * 0.22f * backProgress
                scaleX = 1f - 0.05f * backProgress
                scaleY = 1f - 0.05f * backProgress
                alpha = (1f - 0.55f * backProgress).coerceIn(0f, 1f)
            },
        ) {
            Box(Modifier.fillMaxSize().layerBackdrop(cardBackdrop).pageBg())
            Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                Column(
                    Modifier.fillMaxSize()
                        .glassPageLayer(pageBackdrop)
                        .captureSeBarBackdrop(barBackdrop),
                ) {
                    if (!Cfg.seNewUi) {
                        Row(
                            Modifier.fillMaxWidth()
                                .padding(start = 18.dp, end = 10.dp, top = 8.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                stringResource(R.string.se_056),
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                            )
                            Spacer(Modifier.weight(1f))
                            Box(
                                Modifier.liquidBg(
                                        RoundedCornerShape(9.dp),
                                        tint = if (host.find) AccentBlueSoft else SurfaceWhite,
                                        gate = 0.dp,
                                    )
                                    .tap {
                                        host.find = !host.find
                                        host.fq = ""
                                    }
                                    .padding(8.dp),
                            ) {
                                Icon(
                                    Icons.Filled.Search,
                                    contentDescription = stringResource(R.string.se_058),
                                    tint = AccentBlue,
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Row(
                                Modifier.liquidBg(
                                        RoundedCornerShape(9.dp),
                                        tint = AccentBlueSoft,
                                        gate = 0.dp,
                                    )
                                    .tap {
                                        ModelDraft.guard {
                                            if (SeNav.top != null) {
                                                GlassPerf.switched()
                                                SeNav.pop()
                                            } else {
                                                SeNav.clear()
                                                onBack()
                                            }
                                        }
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    Icons.Filled.ArrowBack,
                                    contentDescription = stringResource(R.string.se_059),
                                    tint = AccentBlue,
                                    modifier = Modifier.size(14.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    stringResource(R.string.se_059),
                                    fontSize = 11.sp,
                                    color = AccentBlue,
                                )
                            }
                        }
                    }

                    val focusSearch = remember { FocusRequester() }
                    AnimatedVisibility(
                        visible = host.find,
                        enter = expandVertically(tween(180)) + fadeIn(tween(180)),
                        exit = shrinkVertically(tween(150)) + fadeOut(tween(120)),
                    ) {
                        Row(
                            Modifier.fillMaxWidth()
                                .padding(top = if (Cfg.seNewUi) SeNewBarExpanded else 0.dp)
                                .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 6.dp)
                                .height(38.dp)
                                .background(SurfaceMuted, RoundedCornerShape(50))
                                .border(1.dp, BorderGray, RoundedCornerShape(50))
                                .padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                Icons.Filled.Search,
                                contentDescription = null,
                                tint = if (host.fq.isBlank()) TextSecondary else AccentBlue,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Box(Modifier.weight(1f)) {
                                if (host.fq.isEmpty()) {
                                    Text(
                                        stringResource(R.string.se_060),
                                        fontSize = 12.sp,
                                        color = TextSecondary,
                                    )
                                }
                                BasicTextField(
                                    value = host.fq,
                                    onValueChange = { host.fq = it },
                                    textStyle = TextStyle(fontSize = 12.sp, color = TextPrimary),
                                    singleLine = true,
                                    cursorBrush = SolidColor(AccentBlue),
                                    modifier = Modifier.fillMaxWidth().focusRequester(focusSearch),
                                )
                            }
                            if (host.fq.isNotEmpty()) {
                                Spacer(Modifier.width(6.dp))
                                Box(
                                    Modifier.size(18.dp).tap { host.fq = "" },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        Icons.Filled.Close,
                                        contentDescription = stringResource(R.string.se_061),
                                        tint = TextSecondary,
                                        modifier = Modifier.size(13.dp),
                                    )
                                }
                            }
                        }
                        LaunchedEffect(host.find) {
                            if (host.find) runCatching { focusSearch.requestFocus() }
                        }
                    }

                    NavDisplay(
                        backStack = SeNav.stack,
                        modifier = Modifier.fillMaxSize(),
                        onBack = {
                            ModelDraft.guard {
                                if (SeNav.depth > 0) {
                                    GlassPerf.switched()
                                    SeNav.pop()
                                } else {
                                    SeNav.clear()
                                    host.onBack()
                                }
                            }
                        },
                        transition = NavTransitions.MiuixDefault,
                        effects = NavDisplayEffects(enableCornerClip = false, dimAmount = 0f),
                    ) {
                        entry<SeHome> { SeBody(host, null) }
                        entry<SePage> { p -> SeBody(host, p) }
                    }
                }
                if (Cfg.seNewUi) {
                    val page = host.pageScroll
                    val collapsed by
                        remember(page) {
                            androidx.compose.runtime.derivedStateOf {
                                val s = page ?: return@derivedStateOf false
                                s.firstVisibleItemIndex > 0 || s.firstVisibleItemScrollOffset > 8
                            }
                        }
                    SeNewTopBar(
                        backdrop = barBackdrop,
                        collapsed = collapsed,
                        find = host.find,
                        onToggleFind = {
                            host.find = !host.find
                            host.fq = ""
                        },
                        onBack = {
                            ModelDraft.guard {
                                if (SeNav.depth > 0) {
                                    GlassPerf.switched()
                                    SeNav.pop()
                                } else {
                                    SeNav.clear()
                                    host.onBack()
                                }
                            }
                        },
                    )
                }
                FloatTabBar(
                    tabs = SettingsTabs,
                    selected = host.tab,
                    onSelect = {
                        GlassPerf.switched()
                        SeNav.clear()
                        host.tab = it
                    },
                    modifier = Modifier.align(Alignment.BottomCenter),
                    backdrop = pageBackdrop,
                )
            }
        }
    }
    }

    HostInOverlay(
        active =
            ModelDraft.asking ||
                host.draft != null ||
                host.personaDraft != null ||
                host.mcpDraft != null ||
                host.taskDraft ||
                host.flowDraft ||
                host.a2aDraft ||
                host.triggerDraft ||
                host.pick != null ||
                host.packDraft != null ||
                PermAsk.kind.value != null ||
                BgKeepAsk.kind.value != null ||
                WsPurge.open ||
                WorkspacePick.open ||
                ThinkEdit.rule != null ||
                host.rewardOpen ||
                host.dsImportOpen ||
                host.grokImportOpen ||
                host.shareImportOpen ||
                SessionDialogs.open ||
                PrefDraft.clearAsk ||
                ArchUi.open ||
                AgentDraft.opened,
    ) {
        if (ModelDraft.asking) {
            ScrimCard(onDismiss = { ModelDraft.cancel() }) {
                Text(
                    App.self.getString(R.string.b7_unsaved_title),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    App.self.getString(R.string.b7_unsaved_body),
                    fontSize = 12.sp,
                    color = TextSecondary,
                )
                Spacer(Modifier.height(14.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    Text(
                        App.self.getString(R.string.b7_keep_editing),
                        fontSize = 13.sp,
                        color = TextPrimary,
                        modifier =
                            Modifier.liquidBg(
                                    RoundedCornerShape(10.dp),
                                    tint = SurfaceMuted,
                                    gate = 0.dp,
                                )
                                .tap { ModelDraft.cancel() }
                                .padding(horizontal = 16.dp, vertical = 9.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        App.self.getString(R.string.b7_discard),
                        fontSize = 13.sp,
                        color = SurfaceWhite,
                        modifier =
                            Modifier.liquidBg(
                                    RoundedCornerShape(10.dp),
                                    tint = AccentBlue,
                                    gate = 0.dp,
                                )
                                .tap { ModelDraft.discard() }
                                .padding(horizontal = 16.dp, vertical = 9.dp),
                    )
                }
            }
            return@HostInOverlay
        }
        ThinkEdit.rule?.let { r ->
            ThinkRuleDialog(
                rule = r,
                fresh = ThinkEdit.fresh,
                onSave = { saved ->
                    val list = ThinkRules.list()
                    ThinkRules.save(
                        if (ThinkEdit.fresh) list + saved
                        else list.map { if (it.id == saved.id) saved else it },
                    )
                    ThinkEdit.rule = null
                },
                onDelete =
                    if (ThinkEdit.fresh) null
                    else {
                        {
                            ThinkRules.save(ThinkRules.list().filter { it.id != r.id })
                            ThinkEdit.rule = null
                        }
                    },
                onClose = { ThinkEdit.rule = null },
            )
        }
        PermAsk.kind.value?.let { k -> PermAskDialog(k) { PermAsk.kind.value = null } }

        BgKeepAskDialog()
        host.packDraft?.let { p -> PackDialog(p, onClose = { host.packDraft = null }) }
        host.draft?.let { s ->
            SkillDialog(
                skill = s,
                onSave = { n, d, b ->
                    if (s.id.isBlank()) Skills.add(n, d, b) else Skills.update(s.id, n, d, b)
                    host.draft = null
                    Skills.lastError
                        .takeIf { it.isNotEmpty() }
                        ?.let {
                            android.widget.Toast.makeText(ctx, it, android.widget.Toast.LENGTH_LONG)
                                .show()
                        }
                },
                onDelete = {
                    if (s.id.isNotBlank()) Skills.remove(s.id)
                    host.draft = null
                    Skills.lastError
                        .takeIf { it.isNotEmpty() }
                        ?.let {
                            android.widget.Toast.makeText(ctx, it, android.widget.Toast.LENGTH_LONG)
                                .show()
                        }
                },
                onClose = { host.draft = null },
            )
        }
        host.personaDraft?.let { p ->
            PersonaDialog(
                persona = p,
                onSave = { card ->
                    if (p.id.isBlank()) Personas.add(card) else Personas.update(card)
                    host.personaDraft = null
                },
                onDelete = {
                    if (p.id.isNotBlank()) Personas.remove(p.id)
                    host.personaDraft = null
                },
                onClose = { host.personaDraft = null },
            )
        }
        host.mcpDraft?.let { s ->
            McpDialog(
                server = s,
                onSave = { ns ->
                    if (ns.id.isBlank()) Mcp.add(ns.name, ns.url, ns.token, ns.kind)
                    else Mcp.upsert(ns)
                    host.mcpDraft = null
                },
                onDelete = {
                    if (s.id.isNotBlank()) Mcp.remove(s.id)
                    host.mcpDraft = null
                },
                onClose = { host.mcpDraft = null },
            )
        }
        if (host.taskDraft) TaskDialog(onClose = { host.taskDraft = false })
        if (host.flowDraft) FlowSheet(onClose = { host.flowDraft = false })
        if (AgentDraft.opened) AgentPresetSheet { AgentDraft.close() }
        if (host.a2aDraft) A2aPanel(onClose = { host.a2aDraft = false })
        if (host.triggerDraft) TriggerDialog(onClose = { host.triggerDraft = false })
        host.pick?.let { (t, l) -> PickSheet(t, l) { host.pick = null } }
        if (WsPurge.open) WsPurgeDialog { WsPurge.open = false }
        if (WorkspacePick.open) WorkspaceDialog { WorkspacePick.open = false }
        if (host.rewardOpen) RewardDialog { host.rewardOpen = false }
        if (host.dsImportOpen) DeepSeekImportDialog { host.dsImportOpen = false }
        if (host.grokImportOpen) GrokImportDialog { host.grokImportOpen = false }
        if (host.shareImportOpen) ShareImportDialog { host.shareImportOpen = false }
        if (PrefDraft.clearAsk) PrefClearDialog { PrefDraft.clearAsk = false }
        if (SessionDialogs.open) SessionDialogsHost()
        if (ArchUi.open) ArchDialogs()
    }
}