<p align="center"><img src="docs/logo.png" width="128" alt="BaiAgent logo"></p>

# Baicodex

<div align="center">

![Platform](https://img.shields.io/badge/Platform-Android%207.1%20--%2018-brightgreen?style=for-the-badge&logo=android)
![Language](https://img.shields.io/github/languages/top/mubai0122/baicodex?style=for-the-badge&logo=kotlin&logoColor=white)
![Release](https://img.shields.io/github/v/release/mubai0122/baicodex?style=for-the-badge&color=blue)
![Stars](https://img.shields.io/github/stars/mubai0122/baicodex?style=for-the-badge&logo=github)
![Downloads](https://img.shields.io/github/downloads/mubai0122/baicodex/total?style=for-the-badge&logo=android)
![Last Commit](https://img.shields.io/github/last-commit/mubai0122/baicodex?style=for-the-badge&color=brightgreen)
![License](https://img.shields.io/github/license/mubai0122/baicodex?style=for-the-badge&color=green)

</div>

**简体中文** · [English](README.en.md) · [Русский](README.ru.md) · [繁體中文](README.zh-TW.md) · [日本語](README.ja.md)

**一个全能的 Android Agent 智能体。** 它不只是聊天：你说「帮我做个软件并构建」「这个报错帮我定位」「写个脚本跑一下」，它会自己看屏幕、拆步骤、调工具、写代码、建模、编译构建，做完再把结果交回来。

**开源、便捷**：装上就能跑，不需要电脑陪跑，持续维护。

**隐私**：模型直连，对话、文件、密钥都留在本机，不经过任何中转服务器。

- 官网：<https://agent.ai.baiccb.cn>

---

## 亮点

1. **Android Agent，无需电脑即可跑**
  - 普通身份装完就能用
  - Shizuku 拿系统级能力
  - Root 彻底解锁
  - 三档不是互斥开关，同一张工具表下三条通道，工具内部自动选路。
   <sub>普通身份的零宽文件通道（读写任意 App 的 data），并非所有机型都支持，装机后在 App 内实测为准。</sub>

2. **内置Linux沙箱，能跑东西**
  - proot + 自解包 Ubuntu 24.04 rootfs
  - 装在应用私有目录，不动宿主机，跑坏了重置就是干净的。
  - 支持 apt 装依赖、gcc/node 直接编译，C/C++/Rust/Go都能跑；
  - Windows exe 也能跑。理论上可以跑Android Studio
  - 免root也能用。

3. **多智能体，可切换**
  - 多角色卡可换人设、场景、开场白、绑定模型
  - 换角色等于换一个人格和一套说话方式
  - 支持多Prompt和角色智能体切换。

4. **绝对的安全**
  - 凭据加密落盘，设备密钥由Android Keystore包裹，明文不出硬件；
  - 模型读不到密钥原文，出口统一脱敏，开启高强度加密够的`sk-`/`ghp_`/PEM/Bearer
  - 在写日志、回灌模型、导出诊断包前全部抹掉隐私信息。

5. **屏幕操作，无需 Root**
  - 无障碍服务直连：
  - dump节点树、点击、长按、滑动、输入、按键、开应用、列应用
  - 不需要 Shizuku和Root也能跑。

6. **MCP 可玩性高**
  - 标准MCP桥，termux-mcp等任何标准 MCP 服务直接连；
  - 反过来，别人也能把 baicodex 当 MCP 用。

7. **SSH / GitHub / Skill，扩展性拉满**
  - SSH 全套工具；GitHub 技能包全套工具；私有协议 skill（可玩性高）/ 通用协议 skill 均支持解析。

8. **上下文压缩，不降智不丢记忆**
  - 强制保留结论与文件路径等关键信息。
  - 自研压缩prompt与排序算法，确保多轮压缩不丢关键信息。
    
9. **长期记忆**
  - 模型判断长期记住的偏好与结论存进记忆

10. **米家、网易云音乐、局域网协作都是原生实现**
  - 米家互联
  - 操作小米智能家居，支持控制局域网、云端；
  - 网易云音乐登录后可与米家互联；
  - 同一 Wi-Fi 下的多台设备用配对码握手后可支持组建团队、互传文件。
    
11. **本地推理**
  - 原生`llama.cpp`本地推理模型，无需联网即可使用AI
  - GPU加速（部分设备）
  - 自定义gguf文件导入
  - 八核并发 推理速度增强

12. **设备接管**
  - 接入设备所有底层API，大模型可以调用所有系统底层接口
  - 手电筒、WiFi、闹钟/日程、蓝牙、NFC、亮度、音量等
  - 媒体控制器：音乐播放、控制启动音乐播放器并播放音乐

13. **网页端导入会话**
  - 从 DeepSeek 网页端导入会话，账号管理，并自动标记。
  - 从 Grok 网页端分享的链接导入会话，并自动标记。
  - 从 ChatGPT 网页端分享的链接导入会话，并自动标记。
  - 从 Gemini 网页端分享的链接导入会话，并自动标记。
    
14. **不只是写代码**
  - 专业的图表分析与渲染，例如柱状图、折线图等。
  - 故事渲染模式，写小说的角色渲染与旁白渲染。
  - 多引擎科学公式渲染。
    
15. **不只是文字**
  - 拥有完整的多模态支持，可填入多个多模态模型配置
  - 支持生成图片、视频
  - 支持生成语音、语音转文字模型
  - 支持生成音乐音轨
  - 支持决策模型做决策
    
16. **纯文本模型也可以：**
  - 创作图片
  - 创作视频
  - 创作音乐音轨
*此功能还处于实验性开发*
    
17. **3D 建模**    
  - 原生建模工具：Blender 与 BlenderPython，OpenSCAD / CadQuery，实测`0.13s`生成一个圆锥体建模并导出`.glb`，性能消耗CPU仅`15%`（16G运行内存）。
  - 支持原生预览`.glb`文件
  - 支持集成到 Unity

18. **工具集**
  - QQBot 操作包
  - Android 逆向包
    
19. **关于“你”**
  - 大模型可以记住你的所有并整理
  - 在更多的消息中找到你的记忆
  - 可以手动习题测试 指定你的性格特点
  
20. 支持配额共享
  - 内置 Codex 供应商 可使用 ChatGPT 登录并共享配额
  - 内置 ClaudeCode 供应商 可使用 Claude登录并共享配额
  - 内置 OpenCode 供应商 可使用 APIkey 获取并共享配额
    
**更多开发功能**
    我们还在进步，功能越来越多。

---

## 界面预览

**手机浅色**

<p align="center"><img src="docs/show/trio-light.png" alt="手机 浅色 三张"></p>

**手机深色**

<p align="center"><img src="docs/show/trio-dark.png" alt="手机 深色 三张"></p>

**3D 建模**

<p align="center"><img src="docs/show/model3d-show.png" alt="3D 建模 四张"></p>

---

## 完整能力

### 模型与对话

- 多模型配置切换：提供商 + BaseURL + Key + 模型 + 能力标记，OpenAI接口均兼容。
- 思考档位、最大模式、温度与附加参数；SSE 流式输出，思考段可折叠。
- 消息分支：重新生成 / 编辑重发都不删旧回答，可切换。
- 语音输入：说完直接发。
- 回答下方支持显示 token、tok/s、首响耗时、供应商与模型等
- 支持注入当前时间、电量、位置、通知、设备使用时长，更懂你。

### 编排

- DAG、步骤链模式编排
- 子智能体并发调用
- 多个子智能体、内置工具调用限制
- 复杂任务完成：速度快、准确率高

### 工具与执行

- 文件操作：读、写、局部改、建目录、删）
- 命令：exec_shell、linux_shell、屏幕操作、浏览器、网络、app逆向包、QuickJS、12306查票方案、定时任务
- SSH：连接、列目录、读取、写入、提权执行、执行命令、下载、上传。凭据可复用。
- GitHub：查仓库、issue、PR、读仓库文件、新建或更新单个文件、提交等。
- Web：多引擎搜索、网站内容查看、直发 HTTP
- 内置浏览器：BrowserWebView，读浏览器渲染好的页面，打开并回正文、取内容、列链接、按文字点按、填表、翻页，跑 JS，过验证。
- 工具权限设置：询问/允许/拒绝
- 计划模式：只读命令放行，不允许对文件做任何操作，允许输出计划审计。
- 自定义技能包：大模型帮你写技能包。
- 工作流：多步任务并行多流执行
- A2A：支持其它 Agent 互联

### 不只有默认，还能自己写

- 支持标准的js引擎语法，可以自己写工具，还可以让AI帮你写工具

### 米家与智能家居

- 支持原生米家互联，包括扫描与操作设备，局域网和云端均支持

### 音乐

- 支持网易云音乐账号登录与播放，可以与米家互联

*支持与米家共用工具：一句话里可以：放歌 → 写代码 → 把客厅空调调到 26 度*

### 局域网团队协作

- UDP 广播发现、配对码握手
- 已配对设备探活
- 局域网配置
- `lan` 工具：查状态、开接活服务、扫描、配对、解除、看对端能力、派任务与取消
- 同一 Wi-Fi 下多台设备互传文件，端口与并发可配置。

### 屏幕操作

- 无障碍服务直连，可接管屏幕。
- 多步任务时屏幕顶部常驻操作胶囊
- 视觉节点树双路：模型能看截图也能读控件文本和坐标

### 内置 Linux

- **虚拟沙箱**：非本机跑，不怕执行`rm /*`
- 与 Android 文件系统双向互通，允许额外审计确认。

### 界面与个性化

- **外观材质**：纯色 / 柔光渐变 / 点阵背景，自定义壁纸
- **液态玻璃**：卡片、输入框、悬浮底栏、弹窗支持液态玻璃
- **miuix全新支持**：Hyper4风格玻璃
- **版面与字号**：字体等均支持自定义
- **深色模式**：支持自定义主题与配色
- **桌宠**：大肥鱼ovo
- **悬浮聊天窗**：在别的 App 上层直接聊，支持配置样式
- **会话管理**：置顶、长按多选、改名、删除、跨会话收藏、每会话独立草稿
- **插件广场**：浏览、安装、上传、版本历史、评论
- **六语界面**：简体中文 / 繁體中文 / English / Русский / 日本語 / Français

### Deepseek Harness 内核

- 支持原生`Deepseek Harness`引擎，可以在 Baicodex 上跑 Deepseek Harness 且几乎无性能消耗
- 支持原生`Deepseek Harness`插件，他的插件我们也可以用

### 数据与发布

- 本地 SQLite 双库，正在开发端对端加密的云端备份
- 使用统计：总量、金额 + 日期方格图、统计图
- 整库备份与恢复：支持加密备份与恢复

### 界面渲染

- 科学、数学公式渲染
- 代码块语法高亮渲染（已支持15+常用语法）
- 故事、小说、情节、多角色扮演等模式渲染
- 图表、折线图、柱状图、引导图渲染
- 多模式横向、纵向、多维思维导图渲染

---

## 三种运行模式（Android）

| 模式 | 需要什么 | 能干什么 |
|---|---|---|
| 普通 App 身份 | 装完就能用 | 对话、文件读写、执行命令、屏幕操作、零宽读 data、联网工具等 |
| Shizuku | Shizuku 授权 | 系统级shell、`screencap`、后台应用管理、深读 data、Linux沙箱 |
| Root（su） | 设备已 root | 系统目录读写、pm 静默安装卸载、全局操作，工具内部优先走 su |

---

## 安全

最高三层密钥，凭据 AES-256-GCM 加密，API Key、账号、SSH 与 GitHub 凭据、技能密钥等均存密文；模型无法读取密钥，支持输出脱敏

---

## 开发者

<details>
<summary><b>开发者展开</b></summary>

### 帮助我们翻译

翻译只改资源文件，不用碰代码。全部字符串键与基准原文都整理在
[docs/contrib-i18n.md](docs/contrib-i18n.md)，左边是键名、右边是当前基准原文；
按语言的 `app/src/main/res/values-<语言>/strings.xml` 对照补译文。

- **文件引用**：`docs/contrib-i18n.md` 是对照表（由 `python3 tools/gen_i18n_doc.py` 生成，
  改了源码重新跑一遍，不要手改表格）；译文落在 `app/src/main/res/values-<语言>/strings.xml`。
- **如何提交**：改完在 `app/src/main/res` 下跑 `python3 ../../../../tools/check_placeholders.py`，
  输出 `total mismatches: 0` 才算通过；然后 fork 本仓、只动自己的 `values-*` 文件、提 PR。

**已支持语言**

| 语言 | 资源目录 | 说明 |
|---|---|---|
| 简体中文 | `values` | 基准语言 |
| 繁體中文 | `values-zh-rTW` | 全量 |
| English | `values-en` | 全量 |
| Français | `values-fr` | 全量 |
| 日本語 | `values-ja` | 全量 |
| Русский | `values-ru` | 全量 |

</details>

### 协议

GNU Affero General Public License v3.0（AGPL-3.0），全文见 LICENSE。

Copyright (C) 2026 沐白 (mubai0122)

> `app/src/main/assets/linux/` 下的 proot 与 Ubuntu rootfs 属第三方组件，按各自许可（GPL / LGPL 等）分发。

---

<details>
<summary><b>构建（开发者展开）</b></summary>

**Android**

JAVA 17以上、Android SDK 37以上

```bash
./gradlew assembleDebug # debug
./gradlew assembleRelease # release
./gradlew assembleDebugAndroidTest # AndroidTest
```

字符串加密的密钥与凭据从`local.properties`读，模板见 `local.properties.todo`

没配也能构建，支持自动退到占位串
`seed.lan.code`默认不进包，自用构建才加 `-PallowSeedCred=1` 注入。

</details>

## Star History

<a href="https://www.star-history.com/?repos=mubai0122%2Fbaicodex&type=date&legend=bottom-right">
 <picture>
   <source media="(prefers-color-scheme: dark)" srcset="https://api.star-history.com/chart?repos=mubai0122/baicodex&type=date&theme=dark&legend=bottom-right" />
   <source media="(prefers-color-scheme: light)" srcset="https://api.star-history.com/chart?repos=mubai0122/baicodex&type=date&legend=bottom-right" />
   <img alt="Star History Chart" src="https://api.star-history.com/chart?repos=mubai0122/baicodex&type=date&legend=bottom-right" />
 </picture>
</a>