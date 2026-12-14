# 多语言键值对照表

贡献者翻译用。这里是全部 Android 字符串资源的**基准原文**（绝大多数为中文），
在对应语言的 `values-<语言>/strings.xml` 里按下表逐个补上译文即可。

系统提示词属于项目自有文案，不参与翻译流程，因此不在本表内。

本文件由 `tools/gen_i18n_doc.py` 从 `app/src/main/res/values/*.xml` 生成，
改动源码后在仓库根目录跑
`python3 tools/gen_i18n_doc.py` 重新生成，不要手工编辑表格内容。

## 目录结构

| 目录 | 语言 | 说明 |
| --- | --- | --- |
| `values` | 默认（中文） | 基准文件，新增 key 一律先写这里 |
| `values-en` | English | 单文件 `strings.xml` |
| `values-ja` | 日本語 | 单文件 `strings.xml` |
| `values-fr` | Français | 按模块拆成 15 个 xml |
| `values-zh-rTW` | 繁體中文 | 单文件 `strings.xml` |
| `values-ru` | Русский | 单文件 `strings.xml`，已全量覆盖 |

## 翻译须知

1. 只改译文，不要改 `name` 属性、不要新增或删除 key。
2. 占位符必须原样保留：`%1$s`、`%d`、`%1$d` 之类一个都不能少，也不能改序号。
   表格最后一列列出了该条用到的占位符，可作为自检清单。
3. 英文里的撇号必须转义成 `\'`，否则 AAPT2 编译失败。
4. 换行写成 `\n`（字面反斜杠 + n），不要真的换行。
5. 每条译文都要写在一行里；长文本也不要折行。
6. `<string>` 里的 `<b>` / `<i>` 等标签要保留，位置可随语序调整。
7. 标了 `translatable="false"` 的条目不要翻译，它们会被原样沿用。
8. 部分 key 的基准值本身不含中文（例如 `new_ui_*` 系列，值就是英文原文，
   另有少量是 `%1$d dp`、`、` 之类的纯符号片段），表格里会额外标注
   `（基准无中文）`。这类条目各家译文照原文意思翻译即可，没有中文可参照。
9. 标注 `formatted="false"` 的条目正文按字面处理，表格里不列占位符。
10. 提交前在 `app/src/main/res` 下跑一次 `python3 ../../tools/check_placeholders.py`，
    输出 `total mismatches: 0` 才算通过。

## 各语言当前进度

只统计 `<string>` 条目数量，不含 `<plurals>`；与基准总量对比即可看出缺口。

| 目录 | 语言 | 条数 |
| --- | --- | --- |
| `values` | 默认（基准） | 7017 |
| `values-en` | English | 3742 |
| `values-ja` | 日本語 | 3737 |
| `values-fr` | Français | 5537 |
| `values-zh-rTW` | 繁體中文 | 3737 |
| `values-ru` | Русский | 7015 |

## strings.xml

### 字符串

| key | 基准原文 | 占位符 |
| --- | --- | --- |
| `app_name` | Baicodex（基准无中文） |  |
| `ob_sub` | 设备上的本地 AI Agent |  |
| `ob_step1` | 1/5 选择工作方式 |  |
| `ob_step2` | 2/5 检查权限 |  |
| `ob_step3` | 3/5 选择工作流 |  |
| `ob_step4` | 4/5 装运行环境 |  |
| `ob_step5` | 5/5 配置模型 |  |
| `ob_step_grant` | 3/6 授权与保活 |  |
| `ob_grant_note` | 把下面这些开齐，AI 才能稳定读写文件、后台跑任务、在别的应用上显示胶囊。现在不开启也能先用，之后可在设置 → 权限里随时补开。 |  |
| `ob_grant_files` | 全部文件访问 |  |
| `ob_grant_files_desc` | Android 11 起需要单独开启「所有文件访问」，否则工作区、备份、下载都写不进公共目录。 |  |
| `ob_grant_go` | 去开启 |  |
| `ob_grant_special` | 电池保活与悬浮窗：前者避免锁屏后任务被系统掐掉，后者让「正在进行 xx」的胶囊浮在其他应用上层。 |  |
| `ob_grant_runtime` | 麦克风、通知等运行权限：语音输入要麦克风，任务完成提醒要通知。系统弹窗里全部允许即可。 |  |
| `ob_grant_runtime_go` | 申请运行权限 |  |
| `ob_grant_on` | 已开启 |  |
| `ob_grant_off` | 未开启 |  |
| `ob_normal_msg` | 使用 App 自身沙箱权限；/sdcard 需存储权限 |  |
| `ob_shizuku_ok` | 已授权（Shizuku） |  |
| `ob_shizuku_deny` | 授权被拒绝，可再点一次申请 |  |
| `ob_zw_title` | 设备支持零宽路径 |  |
| `ob_zw_body` | 实测发现用零宽变换后的路径可以读到 Android/data 与 Android/obb。是否开启该拓展？\n\n命中方式：%1$s\n开启后普通用户模式也能读写其他 App 的数据目录；这属于系统漏洞利用，ROM 更新后可能失效。 | `%1$s` |
| `ob_zw_later` | 暂不开启 |  |
| `ob_zw_enable` | 开启零宽 |  |
| `ob_cur_mode` | 当前工作方式：%1$s | `%1$s` |
| `ob_detecting` | 检测中… |  |
| `ob_zw_probe` | 零宽路径检测：%1$s | `%1$s` |
| `ob_zw_yes` | 支持（%1$s） | `%1$s` |
| `ob_zw_no` | 不支持 |  |
| `ob_recheck` | 重新检测 |  |
| `ob_req_shizuku` | 申请 Shizuku 授权 |  |
| `ob_req_storage` | 申请存储权限 |  |
| `ob_wf_desc` | 只影响 system prompt 的侧重，不改工具集 |  |
| `ob_env_title` | 要装运行环境吗？ |  |
| `ob_env_body` | 内置 Ubuntu 24.04：apt 装依赖、编译、跑脚本都在里面，不依赖 Termux。约 29MB（装的时候自动从镜像节点下载），解包 1-3 分钟。不需要就点「下一步」跳过，之后随时能在 设置 → 扩展 → Linux 环境 里装。 |  |
| `ob_env_mode` | 当前是 %1$s 模式，内置 Ubuntu 只有 Root 模式能跑；要装先回上一步切成 Root。 | `%1$s` |
| `ob_env_ready` | 环境状态：已就绪 |  |
| `ob_env_missing` | 环境状态：未安装 |  |
| `ob_env_installing` | 安装中… |  |
| `ob_env_reinstall` | 重新安装 |  |
| `ob_env_install` | 安装内置 Ubuntu |  |
| `ob_env_self` | 自检 |  |
| `ob_prev` | 上一步 |  |
| `ob_skip` | 跳过 |  |
| `ob_next` | 下一步 |  |
| `ob_start` | 开始使用 |  |
| `sl_new` | 新会话 |  |
| `sl_new_d` | 开一个干净的新对话 |  |
| `sl_clear` | 清空 |  |
| `sl_clear_d` | 清掉当前会话的消息，会话本身保留 |  |
| `sl_comp` | 压缩 |  |
| `sl_comp_d` | 把前面的历史压成摘要，省上下文 |  |
| `sl_exp` | 导出 |  |
| `sl_exp_d` | 把当前会话导出成 Markdown，路径写进剪贴板 |  |
| `sl_stat` | 统计 |  |
| `sl_stat_d` | 跳到设置里的用量统计 |  |
| `sl_persona` | 角色 |  |
| `sl_persona_d` | 换智能体角色，下一句开始生效 |  |
| `sl_voice` | 语音 |  |
| `sl_voice_d` | 把草稿读出来再插入输入框 |  |
| `sl_title` | 快捷指令 |  |
| `sl_sub` | 点一条直接执行，不会发给模型 |  |
| `sl_cleared` | 已清空当前会话 |  |
| `sl_nothing` | 还没有内容可导出 |  |
| `sl_exported` | 已导出：%1$s | `%1$s` |
| `up_probe_fetch` | 拉取镜像清单… |  |
| `up_probe_start` | %1$d 个镜像节点，正在测速… | `%1$d` |
| `up_probe_one` | 测速 %1$d/%2$d · %3$s %4$s | `%1$d`, `%2$d`, `%3$s`, `%4$s` |
| `up_probe_fallback` | 镜像清单不可用（%1$s），改用直连 | `%1$s` |
| `up_probe_none` | 测速节点全部不可用，改用直链重试 |  |
| `up_no_mirror` | 拿不到下载节点：%1$s | `%1$s` |
| `up_node` | 从 %1$s 下载（%2$d/%3$d） | `%1$s`, `%2$d`, `%3$d` |
| `up_node_fail` | %1$s 下载失败：%2$s | `%1$s`, `%2$s` |
| `up_dl_title` | 下载 %1$s / %2$s · %3$s | `%1$s`, `%2$s`, `%3$s` |
| `up_btn_probe` | 测速中 %1$d%% | `%1$d` |
| `up_startdl` | 开始下载… |  |
| `up_done` | 下载完成（%1$dMB），正在打开安装器… | `%1$d` |
| `up_fail` | 下载失败：%1$s | `%1$s` |
| `up_new` | 发现新版本 |  |
| `up_ver` | 版本 %1$s | `%1$s` |
| `up_no_content` | 本次更新没有写说明 |  |
| `up_no_url_force` | 上游未返回下载地址，这个版本需要更新后才能使用；请从发布渠道获取安装包。 |  |
| `up_no_url` | 上游未返回下载地址，有新版本时可以到发布渠道获取安装包。 |  |
| `up_prep` | 准备下载… |  |
| `up_downloading` | 下载中 %1$d%% | `%1$d` |
| `up_installer` | 安装器已打开 |  |
| `up_reuse` | 复用已下载的安装包（%1$dMB），不重复下载 | `%1$d` |
| `up_bad_pkg` | 下载的安装包校验不通过，已删除，请重试 |  |
| `up_dl_install` | 下载并安装 |  |
| `up_open_page` | 打开下载页 |  |
| `up_exit` | 退出应用 |  |
| `up_page` | 下载页 |  |
| `up_later` | 稍后再说 |  |
| `up_hist` | 更新历史 |  |
| `up_hist_sub` | 共 %1$d 条，最新在上 | `%1$d` |
| `up_hist_empty` | 服务端还没有更新记录 |  |
| `up_ver2` | 版本 %1$s | `%1$s` |
| `up_close` | 关闭 |  |
| `mn_files` | 文件 |  |
| `mn_all` | @ 技能 / 工具 / 文件 |  |
| `mn_match` | 匹配「%1$s」 | `%1$s` |
| `mn_files_tip` | 点目录继续进，点文件填路径 |  |
| `mn_files_cmd` | @files 接路径 |  |
| `mn_loading` | 读取中… |  |
| `mn_empty_dir` | 这个路径下没有可列的内容 |  |
| `mn_dir` | 目录 |  |
| `mn_no_match` | 没有匹配「%1$s」的技能、工具或工作区文件，试试 @files 浏览目录 | `%1$s` |
| `mn_skills` | 技能 |  |
| `mn_no_skill` | 还没有技能：设置 → 扩展 → 技能专区 里添加 |  |
| `mn_off` | （未启用） |  |
| `mn_chars` | %1$d 字 | `%1$d` |
| `mn_tools` | 工具 |  |
| `mn_ws_files` | 工作区文件 |  |
| `mn_ws_empty` | 工作区里没有匹配「%1$s」的文件 | `%1$s` |
| `mn_files_desc` | 接路径浏览，起点是 |  |
| `mn_use_skill` | 用技能《%1$s》：\n | `%1$s` |
| `dh_trunc` | \n…（共 %1$d 字符） | `%1$d` |
| `dh_high` | 高危 |  |
| `dh_high_msg` | 高危操作：请确认命令/路径没有手滑（删库、覆盖系统文件不可恢复）。 |  |
| `dh_deny_forever` | 永久拒绝 |  |
| `dh_deny` | 拒绝 |  |
| `dh_allow_forever` | 永久同意 |  |
| `dh_allow` | 同意 |  |
| `dh_policy_tip` | 永久策略可在设置→工具权限里改回 |  |
| `dh_perm_title` | 还缺这些权限 |  |
| `dh_perm_body` | 这些权限没给，工具调用会被直接拒绝，读写文件、选图、语音输入都用不了。可以再去系统设置里重新开启。 |  |
| `dh_perm_later` | 先这样 |  |
| `dh_perm_again` | 重新申请 |  |
| `dh_perm_settings` | 去设置 |  |
| `dh_close` | 关闭 |  |
| `ms_name` | 配置名 |  |
| `ms_auto` | 用自动名 |  |
| `ms_showing` | 当前显示：「%1$s」 | `%1$s` |
| `ms_provider` | 厂商 |  |
| `ms_provider_sub` | 点开列表选，选完自动填 base_url，仍可手改 |  |
| `ms_need_base` | 需手填 base_url |  |
| `ms_pick` | 选择 › |  |
| `ms_keys_hint` | sk-…（多 Key 一行一个） |  |
| `ms_no_model` | 未选模型 |  |
| `ms_pull_first` | 先拉取模型，或直接在下面手填 |  |
| `ms_pulled` | 已拉取 %1$d 个，点开选 | `%1$d` |
| `ms_fetching` | 获取中… |  |
| `ms_fetch` | 获取模型 |  |
| `ms_no_models` | 接口没有返回模型，换个 BASEURL（一般要带 /v1）再试，或在下面手填模型名 |  |
| `ms_get_models_tip` | 走 GET {base_url}/models；拿到后弹窗里选，也可手动填 | `{base_url}` |
| `ms_model_name` | 模型名 |  |
| `ms_model_hint` | 手动填写，如 deepseek-chat |  |
| `ms_model_offline` | 已下线 |  |
| `ms_max_tok` | 单轮最大 token |  |
| `ms_default` | 默认 |  |
| `ms_max_tok_tip` | 0/默认表示不下发 max_tokens，跟随服务端；设太小会把长回答截断。 |  |
| `ms_save` | 保存到当前配置 |  |
| `ms_saved_to` | 写回「%1$s」 | `%1$s` |
| `ms_add` | 新增配置 |  |
| `ms_add_sub` | 复制当前配置再改，适合同厂商加第二个模型 |  |
| `ms_add_provider` | 新增供应商 |  |
| `ms_add_provider_sub` | 选完厂商再填 Key，然后勾选要用的模型 |  |
| `ms_add_model_hint` | 列表里没有？手打模型名，逗号分隔可加多个 |  |
| `ms_add_model_tip` | 多个模型用半角逗号「,」隔开，例如 a,b,c；回车或点「添加」直接加进列表 |  |
| `ms_add_ok` | 添加 |  |
| `ms_models_t` | 模型列表 |  |
| `ms_models_sub` | 勾上要用的模型，聊天页只在这几个里挑 |  |
| `ms_models_picked` | 已选 %1$d 个 | `%1$d` |
| `ms_models_none` | 还没勾选模型 |  |
| `ms_models_pick` | 选择模型 |  |
| `ms_select_all` | 全选 |  |
| `ms_clear_all` | 清空 |  |
| `ms_multi_ok` | 确定 |  |
| `ms_multi_cancel` | 取消 |  |
| `ms_multi_empty` | 这条配置还没勾模型，去设置里选一下 |  |
| `ms_multi_go` | 去设置里选模型 |  |
| `ms_multi_hint` | 只列设置里勾过的模型，换一批去设置里改 |  |
| `ms_edit_tip` | 改完点下面的「保存到当前配置」才生效，没保存的改动切走就丢。 |  |
| `ms_no_base` | 无 base_url |  |
| `ms_pick_provider` | 选择厂商 |  |
| `ms_pick_provider_sub` | 选完会自动把 base_url 填进表单，可以再改 |  |
| `ms_pick_model` | 选择模型 |  |
| `ms_model_count` | 共 %1$d 个，来自 {base_url}/models | `%1$d`, `{base_url}` |
| `ms_new_cfg` | 新配置 |  |
| `tk_title` | 定时任务 |  |
| `tk_close` | 关闭 |  |
| `tk_exact` | 精确闹钟 |  |
| `tk_grant` | 去授权 |  |
| `tk_battery` | 免电池优化 |  |
| `tk_to_settings` | 去设置 |  |
| `tk_notice` | 通知 |  |
| `tk_what` | 到点做什么 |  |
| `tk_what_hint` | 例：查一下今天杭州到上海的余票，汇总给我 |  |
| `tk_time` | 时间 HH:mm |  |
| `tk_date` | 日期（仅一次） |  |
| `tk_daily` | 每天重复 |  |
| `tk_once` | 仅一次 |  |
| `tk_auto` | 到点自动执行 |  |
| `tk_save` | 保存 |  |
| `tk_err_no_prompt` | 先写到点要做什么 |  |
| `tk_err_time` | 时间格式不对，要 HH:mm（如 08:30） |  |
| `tk_list` | 已排的任务 |  |
| `tk_empty` | 还没有任务 |  |
| `tk_ready` | 已就绪 |  |
| `tk_off` | 未开启 |  |
| `tk_del` | 删 |  |
| `tk_every` | 每天 |  |
| `tk_paused` | （已停） |  |
| `tk_note` | 说明：到点会发通知；勾了「自动执行」且应用进程活着、模型空闲时，会直接开一轮，需要确认的高危工具会留在应用里等你点同意。想在息屏也准点，务必给本应用开自启动白名单（各 ROM 在 设置 → 应用 → 自启动 里）。 |  |
| `dw_search` | 搜会话内容 |  |
| `dw_selected` | 已选 %1$d 条 | `%1$d` |
| `dw_all` | 全选 |  |
| `dw_cancel` | 取消 |  |
| `dw_empty` | 还没有会话，点底部「新对话」开始 |  |
| `dw_no_match` | 没有匹配的会话 |  |
| `dw_new` | 新对话 |  |
| `dw_export` | 导出 |  |
| `dw_settings` | 设置 |  |
| `dw_rename` | 改名 |  |
| `dw_save` | 保存 |  |
| `dw_pinned` | 已置顶 |  |
| `dw_unpin` | 取消置顶 |  |
| `dw_pin` | 置顶 |  |
| `dw_rename_menu` | 重命名 |  |
| `dw_del_confirm` | 确认删除 |  |
| `dw_del` | 删除 |  |
| `dw_none` | 当前会话为空，没导出 |  |
| `dw_exported` | 已导出：%1$s | `%1$s` |
| `dw_deleted` | 已删除 %1$d 条会话 | `%1$d` |
| `cs_hint` | 请输入问题 |  |
| `cs_attach` | 附件 |  |
| `cs_stopped` | 已停止 |  |
| `cs_stop` | 停止 |  |
| `cs_pick_model` | 选择模型 |  |
| `cs_see_images` | 看这些图片 |  |
| `cs_see_files` | 看这些附件文件 |  |
| `cs_edit_resend` | 编辑后重发 |  |
| `cs_regen_hint` | 带上提示重新生成 |  |
| `cs_edit_desc` | 改完发一条新的，原消息留在分支里，用 ‹ n/m › 切回 |  |
| `cs_regen_hint_desc` | 补充你想要的改动，再重新生成这条 |  |
| `cs_send` | 发送 |  |
| `cs_regen` | 重新生成 |  |
| `cs_default_persona` | 默认助手 |  |
| `cs_think` | 深度思考 |  |
| `cs_think_off` | 直接回答 |  |
| `cs_persona_title` | 智能体角色 |  |
| `cs_persona_sub` | 切换后从下一句开始生效，历史消息不动 |  |
| `cs_persona_none` | 不加载任何角色提示 |  |
| `cs_persona_unnamed` | 未命名角色 |  |
| `cs_persona_manage` | 管理角色 |  |
| `cs_persona_manage_sub` | 新增 / 改内容 / 删除在 设置 → 扩展 |  |
| `cs_greet_n1` | 夜深了，还有任务吗？ |  |
| `cs_greet_n2` | 夜深了，有什么安排？ |  |
| `cs_greet_n3` | 夜深了，还没睡觉吗？ |  |
| `cs_greet_a1` | 早，今天怎么样？ |  |
| `cs_greet_a2` | 早，睡得好吗？ |  |
| `cs_greet_g1` | 欢迎回来，今天有什么需要帮助的？ |  |
| `cs_greet_g2` | 欢迎回来，今天需要做什么？ |  |
| `cs_greet_g3` | 欢迎回来，今天有什么安排？ |  |
| `cs_greet_g4` | 你好，今天有什么需要帮助的？ |  |
| `cs_greet_g5` | 你好，今天需要做什么？ |  |
| `cs_greet_g6` | 你好，今天有什么安排？ |  |
| `cs_greet_g7` | 欢迎回来，今天怎么样？ |  |
| `cs_empty_tip` | 它会自己拆步骤、调工具、逐个问你确认。输入 @ 可插入技能 / 工具 / 文件。 |  |
| `cs_max` | 最大 |  |
| `cs_listening` | 识别中 |  |
| `cs_voice` | 语音 |  |
| `cs_voice_hold` | 长按说话 |  |
| `cs_voice_end` | 松开结束 |  |
| `cs_voice_cancel` | 松开取消 |  |
| `cs_keyboard` | 键盘 |  |
| `cs_config` | 配置 |  |
| `cs_fullscreen` | 全屏输入 |  |
| `cs_think_proc` | 思考过程 |  |
| `cs_collapse` | 收起 |  |
| `cs_expand` | 展开 |  |
| `cs_part_diff` | 部分修改 |  |
| `cs_no_output` | （无输出） |  |
| `cs_fail` | 失败 |  |
| `cs_tool_fold` | 调用了 %1$d 个工具 | `%1$d` |
| `cs_fail_count` | %1$d 个失败 | `%1$d` |
| `cs_done` | 完成 |  |
| `cs_detail` | 详情 › |  |
| `cs_op_read` | 读 |  |
| `cs_op_write` | 写 |  |
| `cs_op_create` | 建 |  |
| `cs_op_delete` | 删 |  |
| `cs_op_search` | 搜 |  |
| `cs_op_shell` | 令 |  |
| `cs_params` | 参数 |  |
| `cs_copied` | 已复制 |  |
| `cs_copy_output` | 复制输出 |  |
| `cs_close` | 关闭 |  |
| `cs_summary` | 上下文摘要 |  |
| `cs_summary_done` | 已压缩早期对话 |  |
| `cs_msg_ops` | 操作消息 |  |
| `cs_copy_all` | 复制全部内容 |  |
| `cs_this_msg` | 这条消息 |  |
| `cs_this_reply` | 这条回复 |  |
| `cs_no_content` | （无内容） |  |
| `cs_edit_resend_desc` | 改文字就存成另一个版本；文字没动就只重跑这条的回复 |  |
| `cs_regen_desc` | 从这条开始重新请求，后面已有的内容会被删掉 |  |
| `cs_regen_hint_desc2` | 先补一句要求，再重新生成这条 |  |
| `cs_copy_content` | 复制内容 |  |
| `cs_copy_content_desc` | 把这段文字放进剪贴板 |  |
| `cs_cancel` | 取消 |  |
| `cs_chars_unit` | %1$d 字 | `%1$d` |
| `cs_typing` | 对方正在输入 |  |
| `cs_think_effort` | 深度思考 · %1$s | `%1$s` |
| `cs_think_chars` | 思考中 · %1$d 字 | `%1$d` |
| `cs_reason_chars` | %1$d 字 · 展开 | `%1$d` |
| `cs_out_chars` | 输出 · %1$d 字 | `%1$d` |
| `cs_out_stat` | 输出 · %1$d 行 · %2$d 字 | `%1$d`, `%2$d` |
| `cs_elapsed` | 耗时\u0020 |  |
| `cs_first` | 首字\u0020 |  |
| `cs_regen_hint2` | 带提示重新生成 |  |
| `ip_title` | 添加内容 |  |
| `ip_camera` | 相机 |  |
| `ip_camera_d` | 拍一张直接加入，模型能看图 |  |
| `cs_cam_none` | 没有可用的相机应用 |  |
| `cs_cam_empty` | 相机没有返回照片，请重试 |  |
| `ip_img` | 图片 |  |
| `ip_img_d` | 进多模态，模型直接看图 |  |
| `ip_file` | 文件 |  |
| `ip_file_d` | 任意文档，路径插进输入框 |  |
| `ip_audio` | 音频 |  |
| `ip_audio_d` | 录音 / 语音文件 |  |
| `ip_video` | 视频 |  |
| `ip_video_d` | 视频文件，路径插进输入框 |  |
| `ip_music` | 音乐 |  |
| `ip_music_d` | 歌曲与音频素材 |  |
| `ip_skill` | 技能包 |  |
| `ip_skill_d` | 把内置技能带进这一轮 |  |
| `ip_off` | （未启用） |  |
| `ip_cfg` | 本轮配置 |  |
| `ip_model` | 模型 |  |
| `ip_think` | 深度思考 |  |
| `ip_think_off` | 直接回答 |  |
| `ip_strength` | 思考强度 |  |
| `ip_budget` | 工具结果预算 |  |
| `ip_budget_max` | max（不限） |  |
| `ip_lv_low` | 低 |  |
| `ip_lv_mid` | 中 |  |
| `ip_lv_high` | 高 |  |
| `ip_max` | 最大模式 |  |
| `ip_max_d` | 不下发 max_tokens，思考只由开关控制 |  |
| `ip_max_off` | 按配置的 max_tokens 走 |  |
| `ip_no_profile` | 还没有模型配置，先加一个再用 |  |
| `ip_no_model` | 未填模型名 |  |
| `ip_profile` | 模型配置 |  |
| `ip_profile_sub` | 厂商 / Key / 模型名 |  |
| `ss_title` | 会话历史 |  |
| `ss_close` | 关闭 |  |
| `ss_rename` | 重命名：%1$s | `%1$s` |
| `ss_cancel` | 取消 |  |
| `ss_save` | 保存 |  |
| `ss_empty` | 还没有会话 |  |
| `ss_current` | 当前 |  |
| `ss_count` | %1$d 条 | `%1$d` |
| `ss_draft_tag` | 草稿 |  |
| `ss_queued_tag` | 待发送 %1$d | `%1$d` |
| `ss_rename_btn` | 改名 |  |
| `ss_del_confirm` | 确认删除 |  |
| `ss_del` | 删除 |  |
| `ss_new` | 新会话 |  |
| `cm_pick_image` | 选图 |  |
| `cm_clear_avatar` | 清除头像 |  |
| `md_copied` | 已复制 |  |
| `md_copy` | 复制 |  |
| `md_preview` | 预览 |  |
| `md_code` | 代码 |  |
| `md_fullscreen` | 全屏 |  |
| `md_preview_close` | 关闭 |  |
| `th_image` | 图 |  |
| `th_long` | 长图 |  |
| `ch_title` | 添加内容 |  |
| `ch_sub` | 选一类塞进输入区，模型按路径自己读 |  |
| `ch_img` | 图片 |  |
| `ch_img_d` | 进多模态，模型直接看图 |  |
| `ch_file` | 文件 |  |
| `ch_file_d` | 任意文档，路径插进输入框 |  |
| `ch_audio` | 音频 |  |
| `ch_audio_d` | 录音 / 语音文件 |  |
| `ch_video` | 视频 |  |
| `ch_video_d` | 视频文件，路径插进输入框 |  |
| `ch_music` | 音乐 |  |
| `ch_music_d` | 歌曲与音频素材 |  |
| `ch_skill` | 技能包 |  |
| `ch_skill_d` | 内置技能带进本轮，让模型照步骤做 |  |
| `ch_skill_sub` | 点一条带进输入框，随本轮消息发给模型 |  |
| `ch_on` | （已启用） |  |
| `ch_skill_tip` | 技能内容在 设置 → 对话 → 技能专区 里增删改 |  |
| `ch_cfg` | 本轮配置 |  |
| `ch_cfg_sub` | 改完对下一轮请求立刻生效 |  |
| `ch_model` | 模型 |  |
| `ch_no_model` | 未选模型 |  |
| `ch_think` | 深度思考 |  |
| `ch_think_off` | 不思考，直接回答 |  |
| `ch_max` | 最大模式 |  |
| `ch_max_d` | 不下发 max_tokens，思考顶到 high |  |
| `ch_max_off` | 按配置的 max_tokens 走 |  |
| `ch_tip` | 增删模型配置去 设置 → 模型；压缩阈值在 设置 → 对话 |  |
| `ch_effort` | 下发 reasoning_effort=%1$s | `%1$s` |
| `ip_skill_pre` | 按这条技能做： |  |
| `st_total` | 总计 |  |
| `st_total_d` | 全部历史累计，口径是服务商回报的 prompt / completion |  |
| `st_total_tok` | 总 token |  |
| `st_in` | 输入 prompt |  |
| `st_in_cache` | 输入（缓存） |  |
| `st_out` | 输出 completion |  |
| `st_cache_rate` | 缓存命中率 %1$.1f%%（缓存部分已含在输入里，不另计） |  |
| `st_range` | 按范围统计 |  |
| `st_range_d` | 1 / 7 / 30 / 90 天，或自己填起止日期（yyyy-MM-dd） |  |
| `st_d1` | 1 天 |  |
| `st_d7` | 7 天 |  |
| `st_d30` | 30 天 |  |
| `st_d90` | 90 天 |  |
| `st_custom` | 自定义 |  |
| `st_from` | 开始 2025-10-01 |  |
| `st_to` | 结束 2025-10-31 |  |
| `st_grid` | 本月方格图 |  |
| `st_less` | 少 |  |
| `st_more` | 多 |  |
| `st_models` | 模型分类 |  |
| `st_models_d` | 按模型累计 token 与花费；点右侧「单独配价」给这个模型设输入 / 输出 / 缓存单价 |  |
| `st_empty` | 还没有用量记录，聊几句再来 |  |
| `st_month` | 月活跃 |  |
| `st_month_d` | 近 6 个月每月有记录的天数 |  |
| `st_no_data` | 这段时间没有数据 |  |
| `wp_title` | 工作区 |  |
| `wp_title_d` | 相对路径落在这里 |  |
| `wp_auto` | 新会话自动绑定工作区 |  |
| `wp_auto_d` | 开启后每个会话各开一个独立目录；关闭则所有会话共用一个默认工作区 |  |
| `wp_unbound` | 未绑定（空工作区） |  |
| `wp_none` | 现在不绑任何目录：相对路径不生效，模型只能用绝对路径；想绑定就填下面的路径再点「绑定」 |  |
| `wp_path` | 工作区路径 |  |
| `wp_bind` | 绑定 |  |
| `wp_bound_ok` | 已绑定，索引已生成 |  |
| `wp_bind_fail` | 绑定失败：路径为空、建不出目录，或选的是数据根 / 外部存储根 |  |
| `wp_reset` | 恢复默认 |  |
| `wp_reset_ok` | 已解绑，改回自动分配的目录 |  |
| `wp_reset_unbound` | 已解绑，当前是空工作区 |  |
| `wp_reindex` | 重建索引 |  |
| `wp_reindex_none` | 没有可索引的内容 |  |
| `wp_tree` | 目录树预览（每层前 40 项，进系统提示的就是这份） |  |
| `wp_scanning` | 扫描中… |  |
| `wp_tree_empty` | 目录是空的；把文件丢进来或让模型直接写相对路径 |  |
| `st_month_fmt` | %1$s 月 | `%1$s` |
| `st_rounds` | %1$d 轮 | `%1$d` |
| `st_active` | %1$d 天有记录 | `%1$d` |
| `st_tok_days` | token · %1$d 天 | `%1$d` |
| `st_split` | 输入 %1$s（缓存 %2$s） · 输出 %3$s | `%1$s`, `%2$s`, `%3$s` |
| `st_day_tip` | %1$s：%2$s token（输入 %3$s 含缓存 %4$s / 输出 %5$s） | `%1$s`, `%2$s`, `%3$s`, `%4$s`, `%5$s` |
| `st_grid_d` | 本月共 %1$d 天；方格越浓表示当天用得越多，没用的天是浅灰 | `%1$d` |
| `st_grid_note` | %1$d / %2$d 天有记录 | `%1$d`, `%2$d` |
| `wp_bound` | 已绑定：%1$s | `%1$s` |
| `wp_cur` | 本会话工作区：%1$s | `%1$s` |
| `wp_default` | 默认工作区：%1$s | `%1$s` |
| `wp_shared` | 全局默认工作区：%1$s | `%1$s` |
| `wp_stat` | %1$d 个文件 / %2$d 个目录 / %3$s | `%1$d`, `%2$d`, `%3$s` |
| `wp_reindex_ok` | 索引已重写为 %1$s（%2$d 条） | `%1$s`, `%2$d` |
| `wp_close` | 关闭 |  |
| `wp_browse` | 浏览目录… |  |
| `wp_pick_title` | 选择目录 |  |
| `wp_pick_up` | 上一级 |  |
| `wp_pick_dir` | 目录 |  |
| `wp_pick_empty` | 这个目录是空的 |  |
| `wp_pick_err` | 读不出这个目录：%1$s | `%1$s` |
| `wp_pick_here` | 选这个目录 |  |
| `wp_pick_cancel` | 返回 |  |
| `wp_pick_hint` | 只绑本会话 |  |
| `wp_rt_ws` | 默认工作区 |  |
| `wp_rt_app` | 应用目录 |  |
| `wp_rt_base` | 数据根 |  |
| `wp_rt_dl` | 下载 |  |
| `wp_rt_doc` | 文档 |  |
| `wp_rt_pic` | 图片 |  |
| `wp_rt_sd` | SD 卡 |  |
| `wp_hint_t` | 工作区 |  |
| `wp_hint_d` | 在对话页右上角 &lt;/&gt; 里绑定；绑定后相对路径都落在那个目录 |  |
| `ob2_mode_fmt` | 当前工作方式：%1$s | `%1$s` |
| `ob2_detecting` | 检测中… |  |
| `ob2_zero_pre` | 零宽路径检测： |  |
| `ob2_zero_yes` | 支持（%1$s） | `%1$s` |
| `ob2_zero_no` | 不支持 |  |
| `ob2_recheck` | 重新检测 |  |
| `ob2_shiz` | 申请 Shizuku 授权 |  |
| `ob2_storage` | 申请存储权限 |  |
| `ob2_mode_d` | 只影响 system prompt 的侧重，不改工具集 |  |
| `ob2_linux_q` | 要装运行环境吗？ |  |
| `ob2_env_ok` | 环境状态：已就绪 |  |
| `ob2_env_no` | 环境状态：未安装 |  |
| `ob2_installing` | 安装中… |  |
| `ob2_reinstall` | 重新安装 |  |
| `ob2_install` | 安装内置 Ubuntu |  |
| `ob2_mirror_src` | 镜像源 |  |
| `ob2_selftest` | 自检 |  |
| `dw_multi` | 多选 |  |
| `ob2_linux_d` | 内置 Ubuntu 24.04：apt 装依赖、编译、跑脚本都在里面，不依赖 Termux。约 29MB（装的时候自动从镜像节点下载），解包 1-3 分钟。不需要就点「下一步」跳过，之后随时能在 设置 → 扩展 → Linux 环境 里装。 |  |
| `ob2_linux_warn` | 当前是 %1$s 模式，内置 Ubuntu 只有 Root 模式能跑；要装先回上一步切成 Root。 | `%1$s` |
| `se_001` | 模型 |  |
| `se_002` | 对话 |  |
| `se_003` | 外观 |  |
| `se_004` | 统计 |  |
| `se_005` | 扩展 |  |
| `se_006` | 关于 |  |
| `se_007` | 模型配置 |  |
| `se_008` | 一条一套提供商 + Key + 模型 |  |
| `se_009` | 当前配置 |  |
| `se_010` | 整组切换 |  |
| `se_011` | 模型能力 |  |
| `se_012` | 模型真支持的能力 |  |
| `se_013` | 深度思考 |  |
| `se_014` | 先推理再回答 |  |
| `se_015` | 上下文压缩 |  |
| `se_016` | 早期对话压成摘要 |  |
| `se_017` | 注入 |  |
| `se_018` | 本机实时信息拼进系统提示 |  |
| `se_019` | 回复信息 |  |
| `se_020` | 回复下方那行小字 |  |
| `se_021` | 会话 |  |
| `se_022` | 切换与删除 |  |
| `se_023` | 工作区信息 |  |
| `se_024` | 所有工作区与未被绑定的目录 |  |
| `se_025` | 权限工作方式 |  |
| `se_026` | 自动选路 |  |
| `se_027` | 系统权限 |  |
| `se_028` | 重新申请 |  |
| `se_029` | 实验性功能 |  |
| `se_030` | 主题 |  |
| `se_031` | 深色模式 |  |
| `se_032` | 字体大小 |  |
| `se_033` | 输入框 |  |
| `se_034` | 悬浮模式 |  |
| `se_035` | 输入提示 |  |
| `se_036` | 占位文字 |  |
| `se_037` | 导航手势 |  |
| `se_038` | 用量统计 |  |
| `se_039` | 总 token / 柱状图 / 方格图 / 模型分类 / 月活跃 |  |
| `se_040` | 模型分类 |  |
| `se_041` | 各模型累计 token |  |
| `se_042` | 本月方格图 |  |
| `se_043` | 按天热力图 |  |
| `se_044` | 定时任务 |  |
| `se_045` | 到点通知与自动执行 |  |
| `se_046` | 搜索平台 |  |
| `se_047` | 智能体角色 |  |
| `se_048` | 自定义系统提示 |  |
| `se_049` | 技能专区 |  |
| `se_050` | 工具权限 |  |
| `se_051` | 编译工具链 |  |
| `se_052` | Linux 环境 |  |
| `se_053` | 内置 Ubuntu |  |
| `se_054` | 检查更新 |  |
| `se_055` | 版本号与更新历史 |  |
| `se_056` | 设置 |  |
| `se_057` | 搜索 |  |
| `se_058` | 搜索设置 |  |
| `se_059` | 返回 |  |
| `se_060` | 搜设置项，如 主题 / Linux / 工具链 |  |
| `se_061` | 清空搜索 |  |
| `se_063` | 输入关键词搜索设置项，例如「主题」「Linux」「工具链」 |  |
| `se_064` | 一条一套提供商 + Key + 模型，点一下整组切换 |  |
| `se_065` | 勾上模型真支持的能力；没勾的能力请求体里会自动去掉，不会把请求打成 400 |  |
| `se_066` | 图片输入（视觉） |  |
| `se_067` | 发图时按多模态数组上传 |  |
| `se_068` | 发图时降级为一行文字说明，模型看不到图 |  |
| `se_069` | 工具调用（function calling） |  |
| `se_070` | 请求体带 tools，模型能读写文件 / 执行命令 |  |
| `se_071` | 请求体不带 tools，模型只能纯文本回答 |  |
| `se_072` | 推理 / 思考参数 |  |
| `se_073` | 开思考时下发 reasoning_effort |  |
| `se_074` | 不下发 reasoning_effort，避免不认该字段的接口报错 |  |
| `se_075` | 开启后模型先推理再回答，思考过程会折叠显示在回复上方 |  |
| `se_386` | 原生联网搜索（服务端） |  |
| `se_387` | 请求体已声明厂商自带联网工具，检索由服务端执行并注入上下文 |  |
| `se_388` | 不下发联网声明，模型只能靠本地工具或自身知识回答 |  |
| `se_389` | 当前厂商未接入原生联网，勾选也不会下发 |  |
| `se_076` | 思考模式 |  |
| `se_077` | 请求会下发 reasoning_effort |  |
| `se_078` | 直接回答，不下发思考参数 |  |
| `se_079` | 思考强度 |  |
| `se_080` | 最大模式 |  |
| `se_081` | 不下发 max_tokens，思考强度顶到 high，回答尽量写满 |  |
| `se_082` | 按配置的 max_tokens 与思考强度走 |  |
| `se_083` | 采样温度 |  |
| `se_084` | 默认 |  |
| `se_085` | 温度越低越稳定、越高越发散；选「默认」表示不下发 temperature，跟随服务端。 |  |
| `se_086` | 附加请求参数（JSON） |  |
| `se_087` | 参数内容 |  |
| `se_088` | 有的中转站/厂商用私有字段开思考，这里直接拼到请求体顶层， |  |
| `se_089` | 例如 {"enable_thinking":true} 或 {"thinking":{"type":"enabled"}}。留空不加。 |  |
| `se_090` | 上下文与压缩 |  |
| `se_091` | 超出预算时把早期对话压成摘要，避免整段历史反复上送 |  |
| `se_092` | 自动压缩 |  |
| `se_ctx_bg` | 后台压缩 |  |
| `se_ctx_bg_note` | 压缩时照常对话：完成前用完整上下文，完成后自动切成摘要＋最近条数，不占用发送时间 |  |
| `se_094` | 模型窗口（总上下文 token） |  |
| `se_097` | 按总上下文窗口的百分比折算字符数触发压缩；调低压得更勤、更省 token，调高更保记忆。 |  |
| `se_098` | 压缩后保留最近条数 |  |
| `se_100` | 未压缩条数到多少触发（与字符预算先到先压） |  |
| `se_cmp_mode` | 压缩触发方式 |  |
| `se_cmp_both` | 多分支（默认） |  |
| `se_cmp_usage` | 仅看用量 |  |
| `se_cmp_count` | 仅看条数 |  |
| `se_cmp_mode_note` | 多分支＝用量到阈值、或条数超限且占用过 1/4 预算，任一成立就压；仅看用量只按上面的百分比压，条数不参与；仅看条数只按条数压，但占用不到 1/4 预算时仍不压，防止把短会话压碎。 |  |
| `se_cmp_cnt_label` | 未压缩条数阈值 |  |
| `se_cmp_nolimit` | 无限制 |  |
| `se_cmp_cnt_note` | 10～150 条，滑到最右为无限制（条数彻底不参与触发）；仅在「多分支」「仅看条数」下生效。 |  |
| `se_101` | 立即总结 |  |
| `se_102` | 任务进行中，结束后再试 |  |
| `se_103` | 手动把早期消息压成一条摘要 |  |
| `se_104` | 把本机实时信息拼进系统提示，模型不用反问你 |  |
| `se_105` | 注入当前时间 |  |
| `se_106` | 带上年月日、时分、星期 |  |
| `se_107` | 不注入时间 |  |
| `se_108` | 注入电量 |  |
| `se_109` | 带上电量百分比与是否充电 |  |
| `se_110` | 不注入电量 |  |
| `se_tab_jump` | 设置 → %1$s | `%1$s` |
| `se_111` | 注入位置 |  |
| `se_112` | 不注入位置 |  |
| `se_113` | 带上最后已知经纬度与精度 |  |
| `se_114` | 缺定位权限，打开开关会弹系统授权 |  |
| `se_115` | 每条回答下面那行小字显示什么 |  |
| `se_116` | 用量 |  |
| `se_117` | 总 token 与 tok/s |  |
| `se_118` | 不显示用量 |  |
| `se_119` | 请求信息 |  |
| `se_120` | 时间 / 供应商 / 模型 / 首响 / 总耗时 |  |
| `se_121` | 只显示正文 |  |
| `se_122` | 语音 |  |
| `se_123` | 说和听都用系统能力，不联网、不传云端 |  |
| `se_124` | 朗读回复 |  |
| `se_125` | 每轮最终回答用系统 TTS 念出来，点停止同时断声 |  |
| `se_126` | 只显示文字，不念 |  |
| `se_127` | 语音朗读已开启 |  |
| `se_128` | 语音输入在输入框左侧的麦克风按钮：点一下开始，说完自动填进输入框。首次使用会申请麦克风权限。 |  |
| `se_129` | 切换与删除都在左侧抽屉；关掉 App 重进落在最新会话 |  |
| `se_131` | 新建会话 |  |
| `se_132` | 每个会话一个独立目录；没被任何会话绑定的可以一键删掉 |  |
| `se_133` | 读取中… |  |
| `se_134` | 还没有工作区：发过消息、或绑定过目录之后才会出现 |  |
| `se_135` | （当前） |  |
| `se_137` | 未被会话绑定 |  |
| `se_140` | 确认删除 |  |
| `se_142` | 取消 |  |
| `se_143` | 删除 |  |
| `se_144` | 刷新 |  |
| `se_145` | 当前使用中的、还有会话绑定的目录不显示删除按钮，删不了 |  |
| `se_146` | 切换后工具会自动按新路径选路 |  |
| `se_147` | 缺权限时工具调用会被直接拒绝，可在这里重新申请或跳设置 |  |
| `se_148` | 运行期权限 |  |
| `se_149` | 已全部授予 |  |
| `se_150` | 缺： |  |
| `se_151` | 申请权限 |  |
| `se_152` | 系统设置页 |  |
| `se_153` | 所有文件访问（Android 11+ 特殊权限）： |  |
| `se_154` | 已开启 |  |
| `se_155` | 未开启 |  |
| `se_156` | 去开启全盘读写 |  |
| `se_157` | 零宽路径 |  |
| `se_159` | 可直接读写 |  |
| `se_160` | 开启后普通用户模式下会尝试用零宽变换路径读写 Android/data 与 Android/obb； |  |
| `se_161` | 属于系统漏洞利用，ROM 更新后可能失效，失败会直接报权限错误。 |  |
| `se_162` | 重新探测 |  |
| `se_163` | 小 |  |
| `se_164` | 标准 |  |
| `se_165` | 大 |  |
| `se_166` | 特大 |  |
| `se_167` | 语言 |  |
| `se_168` | 界面文字语言；跟随系统就用系统语言，切完立刻生效 |  |
| `se_169` | 个性化 |  |
| `se_170` | 聊天里显示头像；AI 头像可以跟角色卡，也可以单独指定一张 |  |
| `se_171` | 在聊天里显示头像 |  |
| `se_172` | 关掉就回到纯文字气泡，位置留给正文 |  |
| `se_173` | 消息强制高圆角 |  |
| `se_haptic_switch` | 开关触感反馈 |  |
| `se_haptic_switch_d` | 切换设置项开关时轻震一下 |  |
| `se_174` | 所有消息气泡用 16dp 大圆角，带一点方形，文字不顶弧线 |  |
| `se_175` | Waifu模式 |  |
| `se_wbounce_t` | 分句气泡动画增强 |  |
| `se_wbounce_d` | Waifu 模式下的每条小句弹出时带回弹，像苹果 Messages 那样一条条弹出来 |  |
| `se_wreal_t` | 使用更真实的分句引擎 |  |
| `se_wreal_d` | 分句更碎（逗号处也断），气泡宽度收到屏幕的 3/7，弹出动画换成淡入上浮的缓动，更像真人连发短消息 |  |
| `se_wtype_t` | 分句打字速度 |  |
| `se_wtype_v` | %1$d ms/字 | `%1$d` |
| `se_wtyping_t` | 模拟对方正在输入 |  |
| `se_wtyping_d` | 两条分句之间显示「正在输入…」提示，停留时长 = 本条字数 × 打字速度 |  |
| `se_176` | 启用后，AI 的回复将按标点分割逐句发送，营造更自然的对话体验 |  |
| `se_177` | 我的头像 |  |
| `se_178` | 用户消息右侧显示；没设置就是默认人形 |  |
| `se_179` | AI 头像 |  |
| `se_180` | 选「跟角色卡」就用角色自己的图，选「自定义」用下面这张 |  |
| `se_181` | 跟当前智能体角色 |  |
| `se_182` | 角色卡有图就用角色的，没有就用默认人形 |  |
| `se_183` | 用上面这张自定义图 |  |
| `se_184` | 还没选图，选了就切过来 |  |
| `se_186` | 所有角色共用这一张 |  |
| `se_185` | 深色模式跟随系统或手动固定，切换立刻生效 |  |
| `se_187` | 跟随系统 |  |
| `se_188` | 浅色 |  |
| `se_189` | 深色 |  |
| `se_190` | 固定浅色，系统切深色也不跟 |  |
| `se_191` | 固定深色，夜间不刺眼 |  |
| `se_192` | 跟系统设置走，系统深色时自动变深 |  |
| `se_193` | 整体缩放文字，dp 尺寸不变；点一下立刻生效，不用重启 |  |
| `se_195` | 悬浮模式只让输入框本体浮起来，四周留白，不铺整块背景 |  |
| `se_196` | 悬浮输入框 |  |
| `se_fullin_t` | 使用全新的全屏输入逻辑 |  |
| `se_fullin_on_t` | 启用全屏输入模式 |  |
| `se_fullin_on_d` | 关掉后聊天输入区不再出现全屏输入入口 |  |
| `se_fullin_th` | 入口出现阈值（字） |  |
| `se_fullin_th_v` | %1$d 字 | `%1$d` |
| `se_fullin_th_d` | 5 到 200 字，超过这个字数才会冒出全屏入口 |  |
| `se_paste_t` | 粘贴长文本转文件 |  |
| `se_paste_d` | 粘贴超过阈值的文字自动存成工作区文件，输入框只留一行说明 |  |
| `se_paste_limit` | 转存阈值（字） |  |
| `se_paste_limit_v` | %1$d 字 | `%1$d` |
| `se_paste_limit_d` | 500 到 20000 字，默认 3000 |  |
| `se_fullin_d` | 输入超过阈值字数时，输入框右上方出现全屏输入入口；关掉则入口常驻 |  |
| `cs_fullscreen_entry` | 全屏 |  |
| `cs_paste_file` | 「粘贴 %1$d 字，已转存为文件：%2$s」 | `%1$d`, `%2$s` |
| `cs_tool_sub` | 分智能体· |  |
| `cs_tool_doing` | 执行中 |  |
| `cs_tool_args_live` | 已接收 %1$s 字符 | `%1$s` |
| `cs_tool_args_pending` | 参数仍在生成… |  |
| `se_197` | 输入框和发送键单独浮起来、带投影，周围保持页面底色；关掉回到贴底样式 |  |
| `se_198` | 输入框空着时显示的文字；一行一条，多条就每次随机取一条 |  |
| `se_199` | 占位文字（每行一条） |  |
| `se_200` | 请输入问题 |  |
| `se_font_cur` | 当前 %1$d%% | `%1$d` |
| `se_226` | 例如：回答一律用中文，先给结论再给步骤 |  |
| `se_227` | 未填写：只用内置规则 |  |
| `se_229` | 把操作流程写成技能，启用后会拼进系统提示，模型照着执行 |  |
| `se_230` | 还没有技能 |  |
| `se_231` | 技能就是一份提示词：写清楚触发场景、要走的命令、判断条件。 |  |
| `se_232` | 启用后每次请求都会带给模型，不用每次重新解释。 |  |
| `se_233` | 新增技能 |  |
| `se_235` | 永久同意/拒绝与工具弹窗同步 |  |
| `se_tools_more` | 展开全部 %1$d 个工具 | `%1$d` |
| `se_238` | 每次确认 |  |
| `se_239` | 永久同意 |  |
| `se_240` | 永久拒绝 |  |
| `se_241` | 跑在本机的 AI Agent：模型直连，读写文件、执行命令都在设备上完成。 |  |
| `se_242` | 版本号 |  |
| `se_243` | 最新版本 |  |
| `se_244` | 点「检查更新」获取 |  |
| `se_245` | 检查中… |  |
| `se_250` | 更新历史 |  |
| `se_252` | 相关链接 |  |
| `se_253` | 官网 |  |
| `se_254` | 还没建库 |  |
| `se_256` | 编辑 |  |
| `se_257` | 编辑技能 |  |
| `se_258` | 名称 |  |
| `se_259` | 例如：装 APK 并抓日志 |  |
| `se_260` | 一句话说明 |  |
| `se_261` | 什么时候该用它 |  |
| `se_262` | 技能正文 |  |
| `se_263` | 按步骤写清楚命令、路径与判断条件 |  |
| `se_264` | 保存 |  |
| `se_265` | 未命名角色 |  |
| `se_267` | 已删配置 |  |
| `se_268` | 已选 |  |
| `se_269` | 编辑角色 |  |
| `se_270` | 角色卡决定模型的身份、口吻、开场白与示例风格；人设与后置指令会拼进系统提示最前面。 |  |
| `se_271` | 角色头像 |  |
| `se_272` | 没设置就用默认人形 |  |
| `se_273` | 聊天里显示这张 |  |
| `se_274` | 角色名 |  |
| `se_275` | 例如：命令行老手 |  |
| `se_276` | 一句话简介 |  |
| `se_277` | 列表里显示，一行说完 |  |
| `se_278` | 人设正文 |  |
| `se_279` | 写清楚身份、说话方式、优先做什么、禁止做什么 |  |
| `se_280` | 适用场景 |  |
| `se_281` | 什么情况下用这张卡，例如：线上排障、审方案 |  |
| `se_282` | 开场白 |  |
| `se_283` | 新建会话时自动发出的第一句 AI 消息，留空就没有 |  |
| `se_284` | 示例对话 |  |
| `se_285` | 一行一轮，例如：\n用户：xxx\n助手：yyy |  |
| `se_286` | 后置指令 |  |
| `se_287` | 放在系统提示最后，比人设更强势，例如：回答不超过 30 行 |  |
| `se_288` | 绑定模型： |  |
| `se_289` | 跟随当前 |  |
| `se_290` | 解绑 |  |
| `se_291` | 编译 APK 要 Termux 里的 JDK + gradle + Android SDK：这里只检测状态并给命令，不自动装 |  |
| `se_292` | 正在检测… |  |
| `se_293` | 检测失败 |  |
| `se_294` | 重新检测 |  |
| `se_295` | 复制装依赖命令 |  |
| `se_296` | 在 Termux 里按顺序执行（点右侧复制）： |  |
| `se_297` | 复制 |  |
| `se_298` | 开始装依赖… |  |
| `se_299` | 开始安装… |  |
| `se_300` | Linux 环境（内置 Ubuntu 24.04） |  |
| `se_301` | 自带 proot + Ubuntu 根文件系统，解包到应用私有目录：apt 装依赖、编译、跑脚本都在里面，不依赖 Termux |  |
| `se_302` | 已安装：Ubuntu 可以用了 |  |
| `se_303` | proot 已就位，Ubuntu 还没解包 |  |
| `se_304` | 未安装 |  |
| `se_305` | proot 已作为 native 库打进 APK，普通 / Shizuku / Root 三种模式都能跑，不再要求 Root。 |  |
| `se_307` | 安装中… |  |
| `se_308` | 重新解包 |  |
| `se_309` | 安装 Ubuntu |  |
| `se_310` | 装依赖中… |  |
| `se_311` | 重装依赖 |  |
| `se_312` | 一键装依赖 |  |
| `se_313` | 先装 Ubuntu 环境，再装依赖 |  |
| `se_314` | 自检 |  |
| `se_315` | 自检中… |  |
| `se_317` | 装好之后，让模型用 linux_shell 工具在里面跑命令，例如： |  |
| `se_318` | 宿主 Android 侧（pm / am / uiautomator）仍用 exec_shell； |  |
| `se_319` | /sdcard 在 Ubuntu 里是同一个路径，写出的文件两边都看得见。 |  |
| `se_316` | 失败(%1$d)：%2$s | `%1$d`, `%2$s` |
| `cd_t1` | 一键构建 |  |
| `cd_d1` | 编译并安装 APK |  |
| `cd_t2` | 逆向分析 |  |
| `cd_d2` | 看包名、权限、dex、硬编码 |  |
| `cd_t3` | 编译策划 |  |
| `cd_d3` | 一句话出完整开发计划 |  |
| `cd_t4` | 行程规划 |  |
| `cd_d4` | 12306 余票 + 中转 |  |
| `cd_t5` | 操作助手 |  |
| `cd_d5` | 看屏幕并点按应用 |  |
| `cd_t6` | 写代码 |  |
| `cd_d6` | 工作区里写并跑脚本 |  |
| `per_n1` | 代码搭子 |  |
| `per_d1` | 话少的资深工程师，只给代码和关键那一句 |  |
| `per_o1` | 要改哪个文件？贴代码或者给路径。 |  |
| `per_n2` | 严谨审阅 |  |
| `per_d2` | 先挑问题再给结论，每条都带依据 |  |
| `per_o2` | 把要审的东西贴上来，我先按严重程度列风险，再给结论。 |  |
| `per_n3` | 运维值班 |  |
| `per_d3` | 先给命令再说后果，破坏性操作先亮红牌 |  |
| `per_o3` | 什么现象？把报错和最近改动给我，我先给只读命令。 |  |
| `per_n4` | 文字打磨 |  |
| `per_d4` | 只给成品，不加点评 |  |
| `per_n5` | 口语翻译 |  |
| `per_d5` | 只给译文，专名首次出现带原文 |  |
| `per_brief_fmt` | %1$d 字人设 | `%1$d` |
| `per_empty` | 空角色卡 |  |
| `per_unnamed` | 未命名角色 |  |
| `wm_normal` | 普通用户 |  |
| `wm_normal_d` | App 沙箱权限，可选零宽路径拓展 |  |
| `wm_shizuku` | Shizuku（基准无中文） |  |
| `wm_shizuku_d` | Binder 桥接，得到 shell(UID 2000) 能力 |  |
| `wm_root` | Root（基准无中文） |  |
| `wm_root_d` | su -c 直接执行，无限制 |  |
| `wm_cur_fmt` | 当前：%1$s | `%1$s` |
| `rt_sandbox` | 沙箱 |  |
| `rt_all` | 全文件 |  |
| `rt_zero` | 零宽 |  |
| `rt_shizuku` | Shizuku（基准无中文） |  |
| `rt_root` | root（基准无中文） |  |
| `pr_mic` | 麦克风 |  |
| `pr_notify` | 通知 |  |
| `pr_images` | 图片 |  |
| `pr_videos` | 视频 |  |
| `pr_audio` | 音频 |  |
| `pr_audio_sel` | 部分图片 |  |
| `pr_read_store` | 读取存储 |  |
| `pr_write_store` | 写入存储 |  |
| `rz_orig` | 原路径 |  |
| `rz_dot` | 尾随点 |  |
| `rz_slash` | 双斜杠 |  |
| `rz_in` | 段内零宽 |  |
| `rz_tail` | 尾随零宽 |  |
| `rz_post` | 段后零宽 |  |
| `rz_unknown` | 未知 |  |
| `rz_unavail` | 不可用 |  |
| `dz_checking` | 检测中… |  |
| `dz_all` | 可直接读写（所有文件访问） |  |
| `dz_native` | 可直接读写（原路径） |  |
| `dz_zero` | 零宽路径（%1$s） | `%1$s` |
| `dz_unsupported` | 零宽已开启但本机不支持 |  |
| `dz_locked` | 不可访问（需要 Shizuku / root 或零宽） |  |
| `se_zone_cur` | 当前检测：%1$s | `%1$s` |
| `shiz_not_run` | 已安装 Shizuku，但服务未运行：先打开 Shizuku App 启动服务 |  |
| `shiz_not_installed` | 未安装 Shizuku：需先安装 Shizuku，再用 adb 或 root 启动服务 |  |
| `shiz_old` | Shizuku 服务版本过旧（v%1$d &lt; 11），请升级 Shizuku | `%1$d` |
| `shiz_back_root` | root 后端 |  |
| `shiz_back_adb` | adb 后端 |  |
| `shiz_ready` | 已授权（服务 v%1$d，UID %2$d · %3$s） | `%1$d`, `%2$d`, `%3$s` |
| `shiz_no_perm` | Shizuku 已运行但本应用未授权：点「申请 Shizuku 授权」 |  |
| `ag_new_session` | 新会话 |  |
| `ag_unnamed` | 未命名会话 |  |
| `ag_stopped` | 已停止 |  |
| `ag_err_fmt` | 出错了：%1$s | `%1$s` |
| `ag_no_model` | 还没配置模型：请到设置里填 base_url / API key / 模型。 |  |
| `ag_no_local_pick` | 还没选本地模型：到 设置 → 模型 → 本地模型 里导入或下载一个 GGUF，再在「模型配置」里选「本地模型」并勾上它。 |  |
| `ag_no_local_file` | 本地模型文件不见了（可能被删或挪走）：重新导入一个 GGUF，再在「模型配置」里选它。 |  |
| `ag_ask_model` | 正在请求模型… |  |
| `ag_stream_fallback` | 流式不可用，改走整包请求… |  |
| `ag_key_retry` | 换个 Key 重试… |  |
| `ag_tidy` | 整理回复… |  |
| `ag_think_again` | 继续推理… |  |
| `ag_compress_run` | 正在压缩上下文… |  |
| `ag_compress_done` | 已生成上下文摘要 |  |
| `ag_compress_skip` | 内容太少或模型未返回，未压缩 |  |
| `ag_compress_busy` | 正在跑，稍后再压 |  |
| `ag_compress_none` | 没有可压缩的内容 |  |
| `ag_compressing` | 正在压缩… |  |
| `ag_wait_fmt` | 等待确认 %1$s（%2$d/%3$d） | `%1$s`, `%2$d`, `%3$d` |
| `ag_run_fmt` | 执行 %1$s（%2$d/%3$d）… | `%1$s`, `%2$d`, `%3$d` |
| `ag_ask_fmt` | 等待作答（%1$d/%2$d） | `%1$d`, `%2$d` |
| `ag_sub_start` | 派 %1$d 个分智能体并行处理 | `%1$d` |
| `ag_sub_ask` | 分智能体等待确认 %1$s | `%1$s` |
| `ag_sub_run` | %1$d/%2$d 分智能体：%3$s | `%1$d`, `%2$d`, `%3$s` |
| `ag_sub_done` | 分智能体完成 %1$d/%2$d | `%1$d`, `%2$d` |
| `qa_title` | AI 向你提问 |  |
| `qa_multi` | 可多选 |  |
| `qa_must` | 必答 |  |
| `qa_need` | 这题必须作答才能提交 |  |
| `qa_other` | 自己填写 |  |
| `qa_hint` | 输入你的答案… |  |
| `qa_prev` | 上一题 |  |
| `qa_next` | 下一题 |  |
| `qa_submit` | 提交 |  |
| `qa_skip` | 跳过 |  |
| `mode_title` | 运行模式 |  |
| `mode_plan` | 计划 |  |
| `mode_plan_desc` | 只调研和出方案，不改文件；确认后再切执行模式 |  |
| `mode_standard` | 标准 |  |
| `mode_standard_desc` | 全工具日常执行：能读能改能跑命令 |  |
| `mode_code` | 代码 |  |
| `mode_code_desc` | 全工具，但把多步操作合并成脚本一次跑完，少来回 |  |
| `mode_minimal` | 极简 |  |
| `mode_minimal_desc` | 只留文件四件套加 exec_shell，剥掉搜索、记忆、MCP |  |
| `mode_creator` | 创造 |  |
| `mode_creator_desc` | 标准之上允许改自己的提示词、技能包与配置 |  |
| `pl_title` | 计划待确认 |  |
| `pl_desc` | 确认后退出计划模式，按这份计划开始执行 |  |
| `pl_note_hint` | 想改哪一步？写一句意见，模型会重出一版 |  |
| `pl_revise` | 继续确认 |  |
| `pl_confirm` | 确定执行 |  |
| `pl_cancel` | 先不执行 |  |
| `pl_blank_note` | 计划还不够细，先把细节补全再给一版完整的 |  |
| `pl_wait` | 等待确认计划 |  |
| `ag_no_regen` | 当前会话里没有这条回复，无法重新生成 |  |
| `ag_no_user_msg` | 没有可用的用户消息，无法重新生成 |  |
| `ag_ex_user` | **用户** |  |
| `ag_ex_assistant` | **助手** |  |
| `ag_ex_think` | 思考过程 |  |
| `ag_ex_summary` | &gt; 上下文摘要： |  |
| `se2_cur_msgs` | 当前会话 %1$d 条 / %2$d 字 | `%1$d`, `%2$d` |
| `se2_pct` | 压缩阈值 %1$d%% | `%1$d` |
| `se2_kchar` | 约 %1$dk 字 | `%1$d` |
| `se2_ktok` | 约 %1$dk token | `%1$d` |
| `ms_ctx_total` | 上下文窗口 |  |
| `ms_ctx_total_tip` | 这条配置自己的上下文窗口；选「默认」则跟随设置里的全局值。DeepSeek 1M、多数模型 128k |  |
| `se2_ctx_own` | 当前配置单独指定了窗口，改这里的全局值不生效；要改就到模型编辑页改「上下文窗口」 |  |
| `se_hub` | 生态与专区 |  |
| `se_hub_sub` | 米家、音乐、局域网互联、文件沙箱的入口都在这里 |  |
| `se_hub_soon` | 专区正在逐个接入，接好一个上线一个 |  |
| `se_hub_mi` | 米家设备 |  |
| `se_hub_music` | 音乐平台 |  |
| `se_hub_lan` | 局域网互联 |  |
| `se_hub_box` | 文件沙箱 |  |
| `se_hub_soon_tag` | 建设中 |  |
| `se2_n_items` | %1$d 条 | `%1$d` |
| `se2_rec` | %1$d 条记录 · %2$d 字 · 共 %3$d 个会话 | `%1$d`, `%2$d`, `%3$d` |
| `se2_ws_files` | %1$d 个文件 · %2$s · | `%1$d`, `%2$s` |
| `se2_ws_bound` | 绑定 |  |
| `se2_ws_more` | 等 %1$d 个会话 | `%1$d` |
| `se2_ws_deleted` | 已删除 %1$s | `%1$s` |
| `ws_mig_t` | 迁移到新目录 |  |
| `ws_mig_d` | 旧版工作区散落在 baicode/ 下，迁移会搬进 baicode/workspace/ 并同步会话里的路径 |  |
| `ws_mig_btn` | 一键迁移（%1$d 个） | `%1$d` |
| `ws_mig_step` | 正在迁移 %1$d/%2$d：%3$s（%4$d 个文件 · %5$s） | `%1$d`, `%2$d`, `%3$s`, `%4$d`, `%5$s` |
| `ws_mig_none` | 没有需要迁移的旧工作区 |  |
| `ws_mig_done` | 迁移完成：%1$d 个 | `%1$d` |
| `ws_mig_fail` | 迁移失败：%1$s（源目录已保留） | `%1$s` |
| `skp_t` | 技能包 |  |
| `skp_d` | baicode/skill 下一包一目录，改完点重新扫描 |  |
| `skp_count` | %1$d 个包 · %2$d 个函数 | `%1$d`, `%2$d` |
| `skp_rescan` | 重新扫描 |  |
| `skp_broken` | 以下函数校验没过，不会被调用： |  |
| `skp_secret_t` | 技能密钥 |  |
| `skp_secret_d` | 技能包里的 \$secret.xxx 从这里取值，明文存在数据根 |  |
| `skp_secret_none` | 还没有配密钥 |  |
| `skp_secret_del` | 删除 |  |
| `skp_secret_name` | 名字（如 gh） |  |
| `skp_secret_val` | 值（token / 密码） |  |
| `skp_secret_save` | 保存密钥 |  |
| `skp_secret_bad` | 名字只能用字母数字下划线，且不能数字开头 |  |
| `skp_secret_empty` | 值不能为空 |  |
| `skp_secret_saved` | 已保存 %1$s | `%1$s` |
| `se2_hint_none` | 当前：请输入问题 |  |
| `se2_hint_n` | 当前：%1$d 条里随机一条 | `%1$d` |
| `se2_back_sub` | 系统级 back-to-home、跨任务动画在 targetSdk 36+ 默认开启，应用侧关不掉；这里管的是应用内跟手动画 |  |
| `se2_back_title` | 预测性手势支持 |  |
| `se2_back_desc` | 开启后设置页跟着返回手势缩放淡出，滑过阈值才退回聊天、中途松手归位；关闭则直接切回 |  |
| `se_edge_swipe_t` | 全局侧滑返回 |  |
| `se_edge_swipe_d` | 系统不下发返回进度时（多数国产 ROM），由应用自己接管左边缘拖拽，所有二级页都能跟手侧滑；系统能正常给进度的设备无需打开 |  |
| `se_grad_blur_t` | 渐变式模糊 |  |
| `se_grad_blur_d` | 聊天顶栏用渐进模糊吃掉滚动内容；关闭后改成半透明实色，省掉逐帧重算，更省电更流畅 |  |
| `se_new_ui_t` | 使用新版的设置UI |  |
| `se2_task_sub` | 到点发通知；勾了「到点自动执行」且模型空闲时会自己跑一轮 |  |
| `se2_task_none` | 还没有任务 |  |
| `se2_task_n` | 已排 %1$d 条（启用 %2$d 条） | `%1$d`, `%2$d` |
| `se2_task_hint` | 定时让模型干一件事，比如每天 08:30 汇总余票 |  |
| `se2_task_off` | 任务都停用了，点管理里打开 |  |
| `se2_manage` | 管理 |  |
| `se2_search_sub` | 搜索是可选的技能：选了平台并填好 Key，才会把 web_search 下发给模型 |  |
| `se2_search_empty` | 平台清单待补充 |  |
| `se2_search_empty2` | 往 core/Search.kt 的 providers 里加一行、在 Tools.search 里加一个分支，这里就会出现平台选择和 Key 输入框。当前未选平台，模型拿不到 web_search。 |  |
| `se2_search_off` | 不使用 |  |
| `se2_search_needless` | %1$s 不需要配置，选中即可用 | `%1$s` |
| `se2_search_ok` | 已配置，模型可以自己调 web_search |  |
| `se2_search_miss` | 还缺 %1$s：调用会直接返回未配置提示 | `%1$s` |
| `se2_persona_sub` | 每个会话各自记角色；这里选中的是当前会话用的，切换会话会跟着换 |  |
| `se2_persona_none` | 默认助手 |  |
| `se2_persona_none_sub` | 不加载任何角色提示 |  |
| `se2_persona_add` | 新增角色 |  |
| `se2_prompt_sub` | 拼在角色之后、工作流之前；留空不加，默认留空 |  |
| `se2_prompt_label` | 系统提示 |  |
| `se2_prompt_len` | 已填写 %1$d 字，每次请求都会带上 | `%1$d` |
| `se2_skill_enabled` | 已启用 %1$d / %2$d | `%1$d`, `%2$d` |
| `se2_upd_off` | 服务端已关闭更新提示（最新 %1$s） | `%1$s` |
| `se2_upd_new` | 发现新版本 %1$s | `%1$s` |
| `se2_upd_latest` | 已是最新版本 %1$s | `%1$s` |
| `se2_upd_fail` | 检查失败：%1$s | `%1$s` |
| `se2_upd_hist_fail` | 读取更新历史失败：%1$s | `%1$s` |
| `se2_skill_len` | %1$d 字 | `%1$d` |
| `se2_bind_fmt` | · 绑 %1$s | `%1$s` |
| `se2_risk_high` | 高危 · %1$s | `%1$s` |
| `se2_risk_normal` | 普通 · %1$s | `%1$s` |
| `vo_no_service` | 系统没有可用的语音识别服务 |  |
| `vo_init_fail` | 语音识别初始化失败 |  |
| `vo_start_fail` | 启动语音识别失败 |  |
| `vo_audio` | 录音出错 |  |
| `vo_client` | 系统识别服务不可用（本机服务仅限系统应用） |  |
| `vo_fallback` | 本机系统识别不可用，已改用接口识别 |  |
| `vo_need_api` | 本机系统识别不可用，请到设置 → 模型 → 语音识别改为接口方式并填写接口 |  |
| `se_tint_t` | 色系 |  |
| `se_tint_d` | 深/浅色之下再选一套配色，带渐变的会顺带染背景 |  |
| `se_tint_0` | 默认蓝 |  |
| `se_tint_1` | 冰川（淡青→淡粉） |  |
| `se_tint_2` | 春野（淡绿→淡黄） |  |
| `se_tint_3` | 紫罗兰 |  |
| `se_tint_4` | 珊瑚橙 |  |
| `se_tint_5` | 石墨灰 |  |
| `se_tint_6` | 玫红 |  |
| `se_tint_7` | 青柠 |  |
| `se_glass_blur` | 模糊强度 |  |
| `se_glass_blur_d` | 玻璃底栏与底部面板共用，0 只留折射 |  |
| `se_glass_blur_v` | %1$d dp（基准无中文） | `%1$d` |
| `vo_perm` | 没有麦克风权限 |  |
| `vo_net` | 网络错误 |  |
| `vo_net_timeout` | 网络超时 |  |
| `vo_no_match` | 没听清，再说一次 |  |
| `vo_busy` | 识别器忙 |  |
| `vo_server` | 语音服务报错 |  |
| `vo_speech_timeout` | 没检测到说话 |  |
| `vo_fail_fmt` | 识别失败(%1$d) | `%1$d` |
| `tc_java` | JDK（java）（基准无中文） |  |
| `tc_javac` | 编译器（javac） |  |
| `tc_gradle` | gradle（基准无中文） |  |
| `tc_aapt2` | aapt2（资源打包） |  |
| `tc_apksigner` | apksigner（签名） |  |
| `tc_zipalign` | zipalign（对齐） |  |
| `tc_unzip` | unzip（解包） |  |
| `tc_curl` | curl（下载） |  |
| `tc_git` | git（基准无中文） |  |
| `tc_sdk` | Android SDK（platforms）（基准无中文） |  |
| `tc_project_fmt` | 工程目录 %1$s | `%1$s` |
| `tc_sep` | 、（基准无中文） |  |
| `tc_note_normal` | 当前是「普通用户」模式：读不到 Termux 私有目录。切到 Root 或 Shizuku 才能检测 |  |
| `tc_note_empty` | 探测没拿到结果（exit=%1$d）：%2$s | `%1$d`, `%2$s` |
| `tc_note_ok` | 工具链齐全，可以直接编译 |  |
| `tc_note_miss` | 缺 %1$s | `%1$s` |
| `sk_build` | 构建并安装本机应用 |  |
| `sk_build_d` | 用户说编译 / 打包 / 出 APK 时按这条走 |  |
| `sk_reverse` | APK 逆向速查 |  |
| `sk_reverse_d` | 分析别人 APK 的包名、权限、组件与硬编码 |  |
| `sk_ui` | 操作助手（点屏幕） |  |
| `sk_ui_d` | 按用户描述在界面上点、滑、输入 |  |
| `sk_rail` | 12306 查票 |  |
| `sk_rail_d` | 余票 / 中转 / 经停，一律用 rail_query |  |
| `sk_media` | 音视频处理（ffmpeg） |  |
| `sk_media_d` | 抽音轨 / 截取片段 / 转码 / 压缩，先探工具再动手 |  |
| `sk_doc` | 资料整理成文档 |  |
| `sk_doc_d` | 把散落的笔记 / 日志 / 网页内容收拢成一份 markdown |  |
| `sk_log` | 日志排错 |  |
| `sk_log_d` | 应用崩溃 / 脚本报错，按证据定位而不是靠猜 |  |
| `sk_unnamed` | 未命名技能 |  |
| `ws_del_root` | 这是数据根，不能删 |  |
| `ws_del_gone` | 目录已经不存在 |  |
| `ws_del_inuse` | 这是当前使用中的工作区，先换一个再删 |  |
| `ws_del_bound` | 还有会话绑定着它，先解绑再删 |  |
| `ws_del_fail` | 删除失败，可能没有写权限 |  |
| `ws_del_default` | 这是全局默认工作区，不能删 |  |
| `mcp_title` | MCP 服务 |  |
| `mcp_sub` | 连上本地或远程的 MCP 服务，把它的能力交给模型调用 |  |
| `mcp_none` | 还没有 MCP 服务 |  |
| `mcp_none_sub` | 点下面「新增服务」填地址；Termux 的原生 MCP 一般是 http://127.0.0.1:8081/mcp |  |
| `mcp_add` | 新增服务 |  |
| `mcp_count_all` | 共 %1$d 项能力 | `%1$d` |
| `mcp_row_sub` | %1$s · %2$s · %3$d 项能力 | `%1$s`, `%2$s`, `%3$d` |
| `mcp_refresh` | 刷新 |  |
| `mcp_testing` | 连接中… |  |
| `mcp_edit` | 编辑 |  |
| `mcp_ok` | 「%1$s」已拉到 %2$d 项能力 | `%1$s`, `%2$d` |
| `mcp_fail` | 「%1$s」连接失败：%2$s | `%1$s`, `%2$s` |
| `mcp_no_tool` | 服务没有返回任何能力 |  |
| `mcp_new_title` | 新增 MCP 服务 |  |
| `mcp_edit_title` | 编辑 MCP 服务 |  |
| `mcp_name` | 名称 |  |
| `mcp_name_ph` | Termux（基准无中文） |  |
| `mcp_url` | 地址 |  |
| `mcp_url_ph` | http://127.0.0.1:8081/mcp（基准无中文） |  |
| `mcp_kind` | 类型 |  |
| `mcp_kind_mcp` | MCP（基准无中文） |  |
| `mcp_kind_rest` | REST 桥 |  |
| `mcp_kind_hint` | MCP 走 JSON-RPC，端点一般以 /mcp 结尾；REST 桥是 termux-mcp 的 8080，能力清单来自 GET /tools |  |
| `mcp_token` | Token（可选） |  |
| `mcp_token_ph` | 非本机地址才需要 |  |
| `mcp_test` | 测试连接 |  |
| `mcp_test_ok` | 连接成功，%1$d 项能力 | `%1$d` |
| `mcp_test_fail` | 连接失败：%1$s | `%1$s` |
| `mcp_need_url` | 地址不能为空 |  |
| `mcp_group` | MCP 能力 |  |
| `mcp_use_pre` | 用 MCP 能力 %1$s（服务 %2$s）完成下面的任务： | `%1$s`, `%2$s` |
| `dw_stars` | 收藏 |  |
| `star_title` | 收藏夹 |  |
| `star_empty` | 还没有收藏的消息：长按任意消息，选「收藏」即可 |  |
| `star_untitled` | 未命名会话 |  |
| `star_unstar` | 取消收藏 |  |
| `cs_star` | 收藏 |  |
| `cs_star_desc` | 收进收藏夹，之后从侧边栏「收藏」翻回来 |  |
| `cs_star_off` | 取消收藏 |  |
| `cs_star_off_desc` | 把这条从收藏夹里移除 |  |
| `cs_speak` | 朗读 |  |
| `cs_speak_desc` | 用系统语音把这条念一遍 |  |
| `cs_del_msg` | 删除这条 |  |
| `cs_del_msg_desc` | 从当前会话里移除，不可恢复 |  |
| `cs_del_msg_confirm` | 再点一次确认删除 |  |
| `st_price` | 模型价格 |  |
| `st_price_d` | 元 / 百万 token；填 0 表示不计价，只统计 token |  |
| `st_price_in` | 输入 |  |
| `st_price_out` | 输出 |  |
| `st_price_cache` | 缓存命中 |  |
| `st_price_note` | 改完立即按新价格重算；缓存命中按缓存价算，不重复计输入价 |  |
| `st_cost_total` | 累计费用 %1$s | `%1$s` |
| `st_cost_range` | 本区间费用 %1$s | `%1$s` |
| `st_cost_off` | 未设置价格，费用不计 |  |
| `st_chart_bar` | 柱状 |  |
| `st_chart_line` | 折线 |  |
| `st_price_scope` | 没单独配价的模型按上面三项默认价算 |  |
| `st_cost_of` | 花费 %1$s | `%1$s` |
| `st_cost_none` | 该模型未计价（三项都是 0） |  |
| `st_model_price` | 单独配价 |  |
| `st_model_price_t` | 只对这个模型生效；输入 / 输出 / 缓存，元每百万 token |  |
| `st_price_save` | 保存 |  |
| `st_price_clear` | 清除 |  |
| `se_glass_t` | 质感与玻璃 |  |
| `se_glass_d` | 卡片、按钮、底栏的立体感与磨砂质感 |  |
| `se_glass_card` | 液态玻璃卡片 |  |
| `se_glass_card_d` | 卡片换成半透玻璃，手指按下的位置会浮出一团柔光 |  |
| `se_tactile` | 开启质感按钮 |  |
| `se_tactile_d` | 深度思考、最大、语音、发送改成带厚度的立体按钮 |  |
| `se_glass_bar` | 液态玻璃底栏 |  |
| `se_glass_bar_d` | 设置页底部那条悬浮胶囊换成玻璃质感 |  |
| `se_bg` | 页面背景 |  |
| `se_bg_d` | 聊天与设置页的底色样式 |  |
| `se_bg_plain` | 纯色 |  |
| `se_bg_grad` | 柔光渐变 |  |
| `se_bg_dots` | 点阵 |  |
| `se_bk` | 备份与恢复 |  |
| `se_bk_d` | 整库导出成一个加密备份，换机或清数据前先备一份 |  |
| `se_bk_doing` | 处理中… |  |
| `se_bk_ok` | 已导出到所选位置 |  |
| `se_bk_fail` | 导出失败，换个位置再试 |  |
| `se_bk_imported` | 已导入，重启 App 后生效 |  |
| `se_bk_bad` | 这个文件不是可用的备份（密钥不对或已损坏） |  |
| `se_bk_export` | 导出备份 |  |
| `se_bk_import` | 导入备份 |  |
| `se_bk_note` | 备份含数据库、全部设置、技能 / 角色 / 模型清单与头像；导出为加密的 .baicodex，导入时自动解密，密钥不在备份里；工作区文件与 Linux 环境不打包。导入只看文件内容，扩展名是 .bin / .zip 也能识别 |  |
| `se_bk_secrets` | 导出加密配置 |  |
| `se_bk_secrets_d` | 把 API Key / SSH / GitHub 令牌 / 技能密钥等加密配置一起打包，换机后可一并恢复；它们是密文，只有同版本的 Baicodex 能解开 |  |
| `se_bk_fail_x` | 导出失败：%1$s | `%1$s` |
| `se_bk_bad_x` | 导入失败：%1$s | `%1$s` |
| `dw_memory` | 记忆 |  |
| `mem_title` | 永久记忆 |  |
| `mem_hint` | 这些内容每轮都会随系统提示发给 AI；删掉就不再发送。 |  |
| `mem_empty` | 还没有记忆。在对话里让 AI「记住…」，它就会自己存进来。 |  |
| `mem_del` | 删除 |  |
| `mem_clear` | 清空全部 |  |
| `mem_clear_ok` | 确认清空 |  |
| `bg_img_t` | 背景图片 |  |
| `bg_img_d` | 从相册选一张图铺满页面，配合下面的模糊调到文字清楚 |  |
| `bg_blur` | 模糊 %1$d | `%1$d` |
| `bg_blur_t` | 背景模糊强度 |  |
| `bg_blur_d` | 0 为原图清晰，数值越大背景越模糊、文字越好读 |  |
| `bg_clear` | 清除 |  |
| `mig_ms_t` | 发现您出现了版本变更 |  |
| `mig_ms_d` | 是否迁移新版本工作区及数据库？迁移后才能继续使用。 |  |
| `mig_ms_ok` | 立即迁移 |  |
| `mig_ms_quit` | 暂不迁移（退出） |  |
| `mig_ms_bak` | 数据库已备份：%1$s | `%1$s` |
| `mig_mg_t` | 正在迁移 |  |
| `mig_mg_d` | 请保持应用在前台，退出会中断迁移。 |  |
| `mig_mg_total` | 待迁移 %1$d 个工作区 | `%1$d` |
| `mig_mg_step` | 正在迁移 %1$d/%2$d：%3$s（%4$d 个文件，%5$s） | `%1$d`, `%2$d`, `%3$s`, `%4$d`, `%5$s` |
| `mig_mg_done` | 迁移完成，共 %1$d 个工作区 | `%1$d` |
| `mig_mg_fail` | 迁移失败：%1$s | `%1$s` |
| `mig_mg_retry` | 重试 |  |
| `mig_mg_quit` | 退出应用 |  |
| `pk_readme` | 说明（README） |  |
| `pk_json` | skill.json（基准无中文） |  |
| `pk_save` | 保存 |  |
| `pk_saved` | 已保存 |  |
| `pk_bad` | 保存失败：%1$s | `%1$s` |
| `pk_fns` | 函数（%1$d） | `%1$d` |
| `pk_params` | 参数：%1$s | `%1$s` |
| `pk_no_param` | 无参数 |  |
| `pk_secret_need` | 需要的密钥 |  |
| `pk_secret_miss` | %1$s 未配置，调用会失败 | `%1$s` |
| `pk_tpl` | 模板 %1$s | `%1$s` |
| `pk_edit` | 编辑 |  |
| `pk_close` | 关闭 |  |
| `pk_ok` | 校验通过 |  |
| `pk_dir` | 目录：%1$s | `%1$s` |
| `pk_secret_save` | 保存密钥 |  |
| `a11y_label` | Baicodex 屏幕操作 |  |
| `a11y_desc` | 让 AI 读取当前屏幕的控件与截图，并代你点击、滑动、长按、输入文字。仅在你发起任务时使用。 |  |
| `ag_capsule_fmt` | 正在进行%1$s | `%1$s` |
| `shiz_manual` | Shizuku 里已经选过「拒绝且不再询问」，这里不会再弹窗：打开 Shizuku → 授权应用 → 找到 BaiAgent 打开开关 |  |
| `shiz_open_app` | 打开应用 |  |
| `shiz_no_service` | Shizuku 服务没在运行：先打开 Shizuku 把服务启动，再回来申请 |  |
| `shiz_timeout` | 等不到授权回应：确认 Shizuku 弹窗没被挡住，或去 Shizuku 里手动授权 |  |
| `shiz_denied` | 授权被拒绝：再点一次「申请授权」，或去 Shizuku 里手动打开开关 |  |
| `se_320` | 今日通知 |  |
| `se_321` | 关闭：不读通知 |  |
| `se_322` | 已开启，但缺通知使用权 |  |
| `se_323` | 已开启：今天 %1$d 条 | `%1$d` |
| `se_324` | 注入条数 |  |
| `se_325` | 无限 |  |
| `se_326` | 不限条数：今日全部给，超 8000 字自动截断 |  |
| `se_327` | 最近 %1$d 条 | `%1$d` |
| `se_328` | 设备使用时长 |  |
| `se_329` | 关闭：不读使用时长 |  |
| `se_330` | 已开启，但缺使用情况访问权 |  |
| `se_331` | 已开启：今天 %1$s | `%1$s` |
| `se_332` | 还需要通知使用权 |  |
| `se_333` | 开关已经打开，但系统还没给权限：AI 现在读不到通知。给权限后只会记下应用名和标题（正文不存，最多留 3 天），用来在收尾时顺带一句关心。 |  |
| `se_334` | 还需要使用情况访问权 |  |
| `se_335` | 开关已经打开，但系统还没给权限：AI 现在读不到使用时长。给权限后只会读今天各应用的前台时长，用来判断你是不是用太久了。 |  |
| `se_336` | 去开启 |  |
| `se_337` | Shizuku 自动补无障碍 |  |
| `se_338` | 关闭：无障碍丢了要手动点 |  |
| `se_339` | 已开启，但 Shizuku 没就绪，补不了 |  |
| `se_340` | 已开启：每次回到前台自动写回无障碍 |  |
| `se_346` | 检测到你有更高权限 |  |
| `se_347` | 可以用 Shizuku / Root 直接写入系统设置，一键开启无障碍，不用再进系统设置手点。 |  |
| `se_348` | 一键激活无障碍 |  |
| `se_349` | 高权限 |  |
| `se_350` | 确认激活无障碍权限？ |  |
| `se_351` | 将用 %1$s 身份把 BaiAgent 的屏幕操作服务写进系统无障碍设置，这一步不需要你手动点任何开关。 | `%1$s` |
| `se_352` | 以后每次进入应用时自动激活无障碍权限 |  |
| `se_353` | 开始激活 |  |
| `se_354` | 正在激活无障碍 |  |
| `se_355` | 正在尝试激活无障碍权限… |  |
| `se_356` | 正在激活无障碍权限… |  |
| `se_357` | 激活无障碍权限成功 |  |
| `se_358` | 后续将每次为您在进入 APP 的时候自动激活。 |  |
| `se_359` | 如果你希望不开启此功能，请前往设置里关闭。 |  |
| `se_360` | 这次只生效一次：想改成每次自动激活，请到设置里打开「Shizuku 自动补无障碍」。 |  |
| `se_361` | 完成 |  |
| `se_362` | 激活没成功 |  |
| `se_363` | 没有拿到具体原因，可以改用手动方式开启。 |  |
| `se_364` | 关闭 |  |
| `se_365` | 去系统设置手动开 |  |
| `se_366` | 精确位置注入 |  |
| `se_367` | 现取一次当前定位，比上次记录更准 |  |
| `se_368` | 关着：只用上次定位，不主动定位 |  |
| `se_369` | 自动转地名 |  |
| `se_370` | 把坐标转成城市与街区，结果加密后缓存在本机 |  |
| `se_371` | 关着：只给经纬度，不联网查地名 |  |
| `qq_title` | 加入我们 |  |
| `qq_sub` | 加入我们的 QQ 群组，获取更多更新信息，提出建议、反馈 bug |  |
| `qq_label` | QQ 群 |  |
| `qq_hint` | 如果无法跳转请点击复制 |  |
| `qq_join` | 立即加入 |  |
| `qq_later` | 下次再说 |  |
| `qq_never` | 永不提醒 |  |
| `qq_noremind` | 以后永不提醒 |  |
| `qq_copied` | 群号已复制 |  |
| `qq_fail` | 没找到可用的 QQ，群号已复制 |  |
| `halt_title` | 开发者已停止运营该项目 |  |
| `halt_body` | 该项目已停止运营，即将退出。感谢一路以来的支持。 |  |
| `halt_left` | %1$d 秒后自动退出 | `%1$d` |
| `halt_exit` | 立即退出 |  |
| `ob_step_lang` | 第一步：选择界面语言。默认跟随系统，选好再点下一步。 |  |
| `ob_lang_follow` | 跟随系统语言 |  |
| `ob_step_tos` | 最后一步：请阅读并同意用户协议。 |  |
| `tos_title` | 用户协议 |  |
| `tos_ver` | 版本 %1$d.0 | `%1$d` |
| `tos_read` | 我已阅读并了解使用协议 |  |
| `tos_agree` | 同意并进入 |  |
| `tos_loading` | 正在读取协议… |  |
| `rate_title` | 评价与调研 |  |
| `rate_title_d` | 应用里唯一的推广弹窗，可以彻底关掉 |  |
| `rate_off` | 不显示评价调研弹窗 |  |
| `rate_off_d` | 开启后不会再用满 2 小时邀请你去点 Star |  |
| `star_body` | 你已经用了 %1$d 小时。BaiAgent 全部开源、免费、无广告，如果它帮你省过时间，去 GitHub 点个 Star 就是最好的支持。 | `%1$d` |
| `star_off` | 不再显示评价调研弹窗 |  |
| `star_later` | 以后再说 |  |
| `star_go` | 去点 Star |  |
| `qq_joined` | 我已加入，下次不再提示 |  |
| `fb_back` | 返回 |  |
| `fb_title` | 意见反馈 |  |
| `fb_title_d` | 问题、想法、想骂人都可以，我们会逐条看 |  |
| `fb_cat` | 反馈类型 |  |
| `fb_cat_bug` | Bug 反馈 |  |
| `fb_cat_idea` | 功能建议 |  |
| `fb_cat_other` | 其他 |  |
| `fb_content` | 反馈内容 |  |
| `fb_content_ph` | 说说你遇到的情况：哪个版本、点了哪里、期望是什么 |  |
| `fb_contact` | 邮箱（必填） |  |
| `fb_contact_ph` | 留下邮箱，我们通过它回复你 |  |
| `fb_note` | 提交时会带上应用版本、Android 版本与机型，方便定位问题；不会上传任何聊天记录或文件 |  |
| `fb_submit` | 提交反馈 |  |
| `fb_sending` | 提交中… |  |
| `fb_ok` | 已收到，谢谢你的反馈 |  |
| `fb_fail` | 提交失败：%1$s | `%1$s` |
| `fb_entry` | 意见反馈 |  |
| `fb_entry_d` | 提 Bug、功能建议，或者直接说说你的想法 |  |
| `rate_sw` | 接受评价与调研邀请 |  |
| `rate_sw_d` | 开启后，用满 2 小时会邀请你去 GitHub 点 Star；关掉就不再打扰 |  |
| `rate_star_row` | 去 GitHub 点个 Star |  |
| `rate_star_row_d` | 觉得好用就点一个，这是对我们最大的支持 |  |
| `rate_star_title` | 您对我们的应用满意吗？ |  |
| `rate_star_body` | 如果满意的话，请前往我们的 GitHub 点一个宝贵的 star ❤️ |  |
| `rate_star_auto` | 评价与调研 |  |
| `fb_email_bad` | 邮箱格式不对 |  |
| `fb_mine` | 我的反馈 |  |
| `fb_mine_hint` | 处理进度和我的回复都在这里，点开可以继续补充 |  |
| `fb_mine_empty` | 还没有提交过反馈 |  |
| `fb_from_admin` | 开发者 |  |
| `fb_from_me` | 我 |  |
| `fb_st_pending` | 待处理 |  |
| `fb_st_processing` | 处理中 |  |
| `fb_st_done` | 处理完成 |  |
| `fb_st_closed` | 评价完成 |  |
| `fb_detail_title` | 反馈详情 |  |
| `fb_thread` | 对话记录 |  |
| `fb_reply_title` | 继续补充 |  |
| `fb_reply_ph` | 补充说明，会直接发给开发者 |  |
| `fb_reply_send` | 发送留言 |  |
| `fb_reply_ok` | 已发送 |  |
| `fb_closed_tip` | 这条反馈已经评价完成，不能再留言 |  |
| `fb_rate_q` | 这次处理满意吗？ |  |
| `fb_rate_ph` | 想说点什么（可选） |  |
| `fb_rate_send` | 提交评价 |  |
| `fb_rate_ok` | 谢谢你的评价 |  |
| `fb_rated` | 你的评价 |  |
| `fb_loading` | 正在加载… |  |
| `ntg_title` | 通知触发 |  |
| `ntg_sub` | 某个应用来了带关键词的通知，就自动让我跑一轮 |  |
| `ntg_none` | 还没有规则 |  |
| `ntg_hint` | 例：微信来了「老板」，就把消息整理成待办 |  |
| `ntg_manage` | 管理 |  |
| `ntg_count` | %1$d 条规则 · %2$d 条已开 | `%1$d`, `%2$d` |
| `ntg_offall` | 规则都关着 |  |
| `ntg_any` | 任意应用 |  |
| `ntg_allkw` | 任何通知 |  |
| `ntg_perm` | 通知使用权 |  |
| `ntg_open` | 去开启 |  |
| `ntg_app` | 应用（包名或名字） |  |
| `ntg_app_hint` | 微信 / com.tencent.mm，留空=任意应用 |  |
| `ntg_kw` | 关键词 |  |
| `ntg_kw_hint` | 老板 / 转账 / 验证码，留空=该应用任何通知 |  |
| `ntg_prompt` | 命中了要让我做什么 |  |
| `ntg_prompt_hint` | 把这条通知整理成待办，并提醒我 30 分钟内回复 |  |
| `ntg_save` | 保存规则 |  |
| `ntg_err_prompt` | 先写清要让我做什么 |  |
| `ntg_list` | 已有规则 |  |
| `ntg_empty` | 空着。上面填完点保存就多一条 |  |
| `ntg_never` | 还没触发过 |  |
| `ntg_last` | 上次触发 %1$s | `%1$s` |
| `ntg_note` | 同一条规则 60 秒内只触发一次；我正忙时来的通知直接丢掉，不排队。 |  |
| `ntg_del` | 删除 |  |
| `wsq_btn` | 一键清理未使用（%1$d） | `%1$d` |
| `wsq_t` | 清理未使用的工作区 |  |
| `wsq_d` | %1$d 个目录没被任何会话绑定，共 %2$s。 | `%1$d`, `%2$s` |
| `wsq_note` | 只清这些没人用的。当前正在用的、被会话绑定的、数据根目录都会跳过。删掉就找不回来。 |  |
| `wsq_keep` | 当前使用中的、被会话绑定的不会动 |  |
| `wsq_go` | 开始清理 |  |
| `wsq_cancel` | 取消 |  |
| `wsq_running` | 正在清理… |  |
| `wsq_step` | 第 %1$d/%2$d：%3$s | `%1$d`, `%2$d`, `%3$s` |
| `wsq_done` | 清理完成 %1$d 个，释放 %2$s | `%1$d`, `%2$s` |
| `wsq_fail` | %1$d 个没删掉（可能正被占用） | `%1$d` |
| `wsq_ok` | 好的 |  |
| `wsq_more` | …还有 %1$d 个 | `%1$d` |
| `cs_sum_menu_desc` | 早期对话压出来的摘要，可以重做一次 |  |
| `cs_sum_regen` | 重新总结 |  |
| `cs_sum_regen_desc` | 按原来覆盖的范围再压一遍，用当前提示词 |  |
| `cs_sum_note` | 加指令重总结 |  |
| `cs_sum_note_desc` | 补一句要求（更短 / 保留路径 / 只留结论）再压 |  |
| `cs_sum_note_hint` | 例如：保留所有文件路径和命令，其余压到 150 字内 |  |
| `cs_sum_note_confirm` | 重做 |  |
| `se_sum_prompt` | 总结补充要求 |  |
| `se_sum_prompt_hint` | 留空就不追加。内置的段落骨架（最重要 / 用户要什么 / 当前任务 / 进度 / 用户要求与约束 / 用户心理与情绪 / 关键事件时间线 / 已确认事实 / 决策与理由 / 代码与现场 / 命令与报错 / 待办 / 坑与教训 / 用量）始终生效，这里填的内容只往后追加当补充要求；单次输出硬上限 5 万 token，字数仍由上面「摘要档位」决定 |  |
| `se_sum_prompt_note` | 自动总结、立即总结、长按重总结都会带上这段，是加在内置提示词后面的补充，不会替换它。可用变量：{level} 档位名、{words} 目标字数、{limit} 字数短语（如 12000字以内）、{keep} 保留条数、{budget} 字符预算。历史太长时会自动分趟压缩（上一趟的摘要并入下一趟），不会截断后半段。 | `{level}`, `{words}`, `{limit}`, `{keep}`, `{budget}` |
| `ag_br_fail` | 这条没有可切换的分支 |  |
| `pet_t` | 桌宠 |  |
| `pet_in_app` | 只在应用内 |  |
| `pet_global` | 所有状态下都展示 |  |
| `pet_route_a11y` | 无障碍层：不需要额外权限 |  |
| `pet_route_manual` | 已授予悬浮窗权限 |  |
| `pet_route_none` | 还没有悬浮窗权限 |  |
| `pet_auto` | 自动授权（root / Shizuku） |  |
| `pet_open_setting` | 去系统里开 |  |
| `pet_grant_ok` | 已通过 %1$s 授权 | `%1$s` |
| `pet_grant_fail` | root 与 Shizuku 都不可用，得手动授权 |  |
| `pet_need_perm` | 还没有悬浮窗权限，先授权再开全局展示 |  |
| `pet_size` | 尺寸 %1$d dp | `%1$d` |
| `pet_peak` | 当前时段：高峰（工作日 9:00–12:00、14:00–18:00） |  |
| `pet_offpeak` | 当前时段：错峰（工作日高峰以外、午休、夜间、周末与节假日） |  |
| `pet_bal` | 查余额 |  |
| `pet_no_key` | 先在「模型」里填 API Key |  |
| `pet_lines` | 台词 %1$d 条 | `%1$d` |
| `pet_line_del` | 删 |  |
| `pet_line_new` | 新台词 |  |
| `pet_line_add` | 加一条 |  |
| `pet_import` | 从 Download/台词.txt 导入 |  |
| `pet_import_ok` | 已导入 %1$d 条 | `%1$d` |
| `pet_import_fail` | 没读到文件，或里面没有台词 |  |
| `pet_lines_path` | 台词文件：%1$s | `%1$s` |
| `pet_close` | 关闭 |  |
| `pet_done` | 好了 |  |
| `pet_keep_ch` | 桌宠 |  |
| `pet_keep_title` | 桌宠运行中 |  |
| `pet_keep_text` | 鲸鱼娘浮在屏幕上，点这里回到应用 |  |
| `pet_sec` | 桌宠 |  |
| `pet_sec_sub` | 一只跟着你的鲸鱼娘，点一下会说话 |  |
| `pet_enter` | 打开桌宠面板 |  |
| `pet_intro_t` | 新版本加了桌宠 |  |
| `pet_intro_body` | 一只鲸鱼娘已经跟着你了。点一下弹一下并说话，双击报 DeepSeek 余额；大小、动效、台词、音效都在桌宠设置里改。 |  |
| `pet_intro_later` | 以后再说 |  |
| `pet_intro_on` | 去设置里看看 |  |
| `pet_say_peak` | 高峰时段，Token 贵，省着点用 |  |
| `pet_say_offpeak` | 错峰时段，Token 便宜，使劲用 |  |
| `pet_bal_wait` | 等等，我看看钱包… |  |
| `pet_bal_fail` | 查不到余额，Key 或网络有问题 |  |
| `pet_bal_say` | 余额 %1$s | `%1$s` |
| `pet_pg_t` | 桌宠设置 |  |
| `pet_pg_search` | 搜索桌宠设置 |  |
| `pet_pg_search_sub` | 试试「缓动」「字号」「游泳」 |  |
| `pet_pg_none` | 没有匹配的桌宠设置项 |  |
| `pet_tab_look` | 外观 |  |
| `pet_tab_fx` | 动效 |  |
| `pet_tab_line` | 台词 |  |
| `pet_tab_act` | 行为 |  |
| `pet_tab_home` | 首页 |  |
| `pet_home_sub` | 总开关与当前展示位置 |  |
| `pet_master` | 桌宠开关 |  |
| `pet_master_on` | 已开启：点一下弹一下并说话 |  |
| `pet_master_off` | 已关闭：桌宠不再出现，设置保留 |  |
| `pet_state_hidden` | 当前不展示 |  |
| `pet_off_hint` | 桌宠总开关是关的，先在「首页」里打开 |  |
| `pet_tab_about` | 关于 |  |
| `pet_ab_what_t` | 这是什么 |  |
| `pet_ab_what_d` | 桌宠是一只浮在桌面上的鲸鱼娘。点一下会弹一下并说话，连点两下报 DeepSeek 余额，浮动、游泳、气泡与台词都在这个面板里设置。 |  |
| `pet_ab_libs_t` | 开源库与技术栈 |  |
| `pet_ab_links_t` | 链接 |  |
| `pet_tab_perm` | 权限 |  |
| `pet_look_sub` | 大小、透明度、镜像与气泡排版 |  |
| `pet_fx_sub` | 缓动、游泳与点击手感 |  |
| `pet_line_sub` | 说什么、说多久、多久说一次时段提示 |  |
| `pet_act_sub` | 展示方式、双击查余额与音效 |  |
| `pet_perm_sub` | 悬浮窗权限走哪条路，这里能一键给 |  |
| `pet_alpha` | 不透明度 %1$d%% | `%1$d` |
| `pet_flip` | 水平翻转 |  |
| `pet_shadow` | 投影 |  |
| `pet_card` | 白底卡片 |  |
| `pet_font` | 字号 %1$d sp | `%1$d` |
| `pet_font_bold` | 文字加粗 |  |
| `pet_bubble_w` | 气泡最大宽 %1$d dp | `%1$d` |
| `pet_bubble_r` | 气泡圆角 %1$d dp | `%1$d` |
| `pet_bubble_dark` | 气泡深色底 |  |
| `pet_float` | 上下缓动 |  |
| `pet_float_amp` | 缓动幅度 %1$d dp | `%1$d` |
| `pet_float_ms` | 缓动周期 %1$d ms | `%1$d` |
| `pet_swim` | 游泳状态 |  |
| `pet_swim_speed` | 游动速度 %1$d px/s | `%1$d` |
| `pet_swim_bounce` | 撞边反弹 |  |
| `pet_bounce` | 点击弹跳 |  |
| `pet_bounce_pct` | 弹跳幅度 %1$d%% | `%1$d` |
| `pet_talk` | 单击说话 |  |
| `pet_bubble_ms` | 气泡停留 %1$d ms | `%1$d` |
| `pet_timed` | 时段提示概率 %1$d%% | `%1$d` |
| `pet_dbl_bal` | 双击查余额 |  |
| `pet_dbl_bal_sub` | 连点两下播报 DeepSeek 余额 |  |
| `pet_sound` | Q 弹音效 |  |
| `pet_sound_sub` | 点一下桌宠就「啵」一声，双击报余额时也会响 |  |
| `pet_sound_vol` | 音效音量 %1$d%% | `%1$d` |
| `pet_perm_state` | 当前权限 |  |
| `pet_perm_auto` | 一键授权 |  |
| `pet_perm_go` | 去系统里开 |  |
| `pet_perm_fgs` | 前台服务常驻 |  |
| `pet_perm_fgs_sub` | 全局展示靠前台服务保活，通知栏会有常驻提示 |  |
| `pet_pos_reset` | 位置复位 |  |
| `pet_test` | 试一下 |  |
| `ctx_tip_title` | 上下文占用 |  |
| `ctx_tip_used` | 已用 %1$s，预算 %2$s token | `%1$s`, `%2$s` |
| `ctx_tip_total` | 本对话累计 %1$s token | `%1$s` |
| `ctx_tip_fresh` | 未压缩部分 %1$s token（%2$d 条） | `%1$s`, `%2$d` |
| `ctx_bal` | 余额 |  |
| `ctx_bal_loading` | 查询中… |  |
| `ctx_bal_cool` | %1$d 秒后可查 | `%1$d` |
| `ctx_bal_cd` | 冷却时间 |  |
| `ctx_bal_cd_v` | %1$d s（基准无中文） | `%1$d` |
| `ctx_bal_cd_ok` | 已就绪 |  |
| `ctx_bal_tap` | 点击查询 |  |
| `se_bal` | 余额通知 |  |
| `se_bal_sub` | 进 App 查一次余额，低于阈值提醒 |  |
| `se_bal_on` | 启用余额通知 |  |
| `se_bal_on_d` | 每次进入 App 自动查一次 DeepSeek 余额 |  |
| `se_bal_th` | 余额阈值 |  |
| `se_bal_th_v` | %1$d 元 | `%1$d` |
| `se_bal_th_d` | 余额低于阈值时发一条系统通知；只对人民币余额生效 |  |
| `se_bal_src` | 余额查询来源 |  |
| `se_bal_src_auto` | 自动（DeepSeek 优先） |  |
| `se_bal_src_d` | 余额接口只认 DeepSeek 官方 Key；自动 = 优先用 DeepSeek 那条配置，没有就用列表第一条 |  |
| `bal_ch_name` | 余额提醒 |  |
| `bal_ch_desc` | 余额低于阈值时的系统通知 |  |
| `bal_note_title` | 余额不足 |  |
| `bal_note_text` | 当前余额 %1$s，已低于阈值 %2$d 元，记得充值 | `%1$s`, `%2$d` |
| `rw_entry_t` | 赞赏作者 |  |
| `rw_entry_d` | 免费开源，你的支持是最大的动力 |  |
| `rw_body` | 这个项目一直免费开源地维护着，模型调用、打包构建、更新服务都是我自己在掏钱撑着，没有广告也没有付费墙。\n\n如果你觉得它帮到过你，愿意请我喝杯咖啡，我会很感激——但这完全是自愿的，不给也不影响任何功能。你的使用本身，就已经是对这个项目最大的支持了。 |  |
| `rw_qr_cd` | 微信赞赏码 |  |
| `rw_qr_scan` | 微信扫码 · 金额随意 |  |
| `rw_qr_fail` | 赞赏码加载失败，请重装应用后再试 |  |
| `rw_close` | 关闭 |  |
| `ws_badge_def` | · 默认 |  |
| `http_warn_title` | HTTP 明文连接 |  |
| `http_warn_body` | %1$s 不走加密传输，同一网络下的 API Key 和对话内容都可能被截获。 | `%1$s` |
| `http_warn_risk` | 中转站必须填 HTTP 时才选「仍然使用」；能走 HTTPS 就直接点左边。 |  |
| `http_warn_https` | 改成 HTTPS |  |
| `http_warn_use` | 仍然使用 HTTP |  |
| `http_warn_wait` | %1$d 秒后可确认 | `%1$d` |
| `model_intro_t` | 全新模型配置 |  |
| `model_intro_body` | 这一版把一条配置拆成「供应商 + BASEURL + Key」：设置里拉一次模型列表，勾上要用的几条存下来；聊天页点左下角，只在这批里挑。 |  |
| `model_intro_ok` | 知道了 |  |
| `ms_search` | 搜索模型 |  |
| `se_tab_voice` | 语音 |  |
| `se_v_in_t` | 语音识别 |  |
| `se_v_in_d` | 说话转文字，输入框的麦克风走这里 |  |
| `se_v_out_t` | 语音合成 |  |
| `se_v_out_d` | 把回复念出来；自动朗读开关也在这里 |  |
| `se_v_mode` | 方式 |  |
| `se_v_mode_sys` | 系统 |  |
| `se_v_mode_api` | 模型接口 |  |
| `se_v_base` | 接口地址 |  |
| `se_v_key` | 接口 Key |  |
| `se_v_key_ph` | 留空就用当前模型的 |  |
| `se_v_model` | 模型 |  |
| `se_v_lang` | 语种 |  |
| `se_v_voice` | 音色 |  |
| `se_v_tip` | 接口按 OpenAI 兼容协议：识别 POST /audio/transcriptions，合成 POST /audio/speech |  |
| `se_v_play` | 试听 |  |
| `fb_att` | 附件 |  |
| `fb_att_img` | 加图片 |  |
| `fb_att_log` | 加日志 |  |
| `fb_att_tip` | 图片单张 5MB 内、最多 3 张；日志 1 份、1MB 内，支持 txt / log / json / md |  |
| `fb_att_img_big` | 这张图片超过 5MB，换一张小点的 |  |
| `fb_att_log_big` | 日志超过 1MB，先裁剪再传 |  |
| `fb_att_log_bad` | 日志只支持 txt / log / json / md |  |
| `fb_att_img_max` | 图片最多 3 张 |  |
| `fb_att_read_fail` | 读取文件失败，换一个试试 |  |
| `fb_att_open` | 打开 |  |
| `fb_att_open_fail` | 没有能打开这个文件的应用 |  |
| `tos_changed` | 服务协议有变更，需要先重新阅读并同意 |  |
| `tos_scroll_hint` | 滑动到协议底部后才能勾选 |  |
| `ob_done_title` | 配置成功 |  |
| `ob_done_sub` | 欢迎使用 Baicodex |  |
| `ob_done_btn` | 进入 Baicodex |  |
| `dw_plugins` | 插件 |  |
| `plg_title` | 插件广场 |  |
| `plg_off_title` | 插件广场维护升级中… |  |
| `plg_off_body` | 服务器已停止注册、登录与上传，广场暂时不可用。已安装的插件照常运行，不受影响。 |  |
| `plg_off_back` | 返回 |  |
| `plg_tab_market` | 广场 |  |
| `plg_tab_installed` | 已装 |  |
| `plg_tab_create` | 创建 |  |
| `plg_tab_upload` | 上传 |  |
| `plg_tab_mine` | 我的 |  |
| `plg_search` | 搜插件名称、说明、作者 |  |
| `plg_sort_new` | 最新 |  |
| `plg_sort_hot` | 最热 |  |
| `plg_count` | 已显示 %1$d / 共 %2$d | `%1$d`, `%2$d` |
| `plg_empty` | 还没有插件，你可以传第一个 |  |
| `plg_no_match` | 没有匹配的插件，换个词试试 |  |
| `plg_loading` | 加载中… |  |
| `plg_load_more` | 加载更多 |  |
| `plg_download` | 下载 |  |
| `plg_downloading` | 下载 %1$d%% | `%1$d` |
| `plg_downloads` | 下载 %1$d | `%1$d` |
| `plg_installed` | 已装到 baicode/skill/%1$s，新开对话就能用 | `%1$s` |
| `plg_fail` | 失败了：%1$s | `%1$s` |
| `plg_upload_tip` | 选技能包目录就行，我们帮你压包；目录里要有 skill.json 或 SKILL.md，压完不超过 8MB |  |
| `plg_email` | 邮箱 |  |
| `plg_email_ph` | 用来收验证码和审核结果 |  |
| `plg_email_bad` | 邮箱格式不正确 |  |
| `plg_code_ph` | 6 位验证码 |  |
| `plg_send_code` | 发验证码 |  |
| `plg_sending` | 发送中… |  |
| `plg_resend` | %1$d 秒后重发 | `%1$d` |
| `plg_code_sent` | 验证码已发出，10 分钟内有效 |  |
| `plg_pick_zip` | 选目录 |  |
| `plg_no_zip` | 还没选目录 |  |
| `plg_name` | 插件名称 |  |
| `plg_descr` | 插件说明 |  |
| `plg_ver` | 版本 |  |
| `plg_author` | 作者 |  |
| `plg_tags` | 标签（逗号分隔） |  |
| `plg_note` | 上传后我们会抽查，违规会被下架；只放行纯技能目录结构，别塞可执行文件 |  |
| `plg_submit` | 提交 |  |
| `plg_submitting` | 上传中 %1$d%% | `%1$d` |
| `plg_submit_ok` | 已提交（编号 #%1$d），审核结果会发到你的邮箱 | `%1$d` |
| `plg_mine_hint` | 这里能看到每个作品的状态，被拒绝的原因也会显示 |  |
| `plg_mine_empty` | 这个邮箱还没提交过插件 |  |
| `plg_refresh` | 刷新 |  |
| `plg_state0` | 待审核 |  |
| `plg_state1` | 已上架 |  |
| `plg_state2` | 已拒绝 |  |
| `plg_note_reason` | 原因：%1$s | `%1$s` |
| `plg_mine_stat` | 下载 %1$d · 浏览 %2$d · 赞 %3$d · 收 %4$d | `%1$d`, `%2$d`, `%3$d`, `%4$d` |
| `plg_mine_edit` | 编辑 |  |
| `plg_mine_del` | 删除 |  |
| `plg_mine_del_c` | 确认删除 |  |
| `plg_upd_cancel` | 取消 |  |
| `plg_upd_title` | 已装插件 |  |
| `plg_upd_sub` | 装过的插件有新版本，这里会提示 |  |
| `plg_upd_check` | 检测更新 |  |
| `plg_upd_none` | 都是最新版 |  |
| `plg_upd_found` | 有 %1$d 个可以更新 | `%1$d` |
| `plg_upd_apply` | 更新 |  |
| `plg_upd_doing` | 更新中 %1$d%% | `%1$d` |
| `plg_upd_ok` | 已更新到 %1$s | `%1$s` |
| `plg_edit_title` | 正在编辑：%1$s | `%1$s` |
| `plg_edit_hint` | 改完资料直接保存；选了新目录就是换包，会重新过一次审核 |  |
| `plg_edit_ok` | 已保存 |  |
| `plg_save` | 保存 |  |
| `plg_edit_hint2` | 只改资料，不换包；要发新版本请用「更新」 |  |
| `plg_mine_newver` | 更新 |  |
| `plg_edited_at` | 已编辑于 %1$s | `%1$s` |
| `plg_ver_hist` | 版本历史 |  |
| `plg_ver_empty` | 还没有版本记录 |  |
| `plg_newver_title` | 发布新版本 |  |
| `plg_newver_hint` | 当前是 %1$s；换包会替换旧包，版本历史保留 | `%1$s` |
| `plg_newver_ok` | 新版本已提交，审核通过后上线 |  |
| `plg_newver_live` | 新版本已上架 |  |
| `plg_submit_live` | 已上架（编号 #%1$d），之后会抽查，违规会被下架 | `%1$d` |
| `plg_newver_submit` | 提交新版本 |  |
| `plg_changes` | 更新说明 |  |
| `plg_changes_ph` | 这一版改了什么，选填 |  |
| `plg_inst_local` | 本地 %1$s | `%1$s` |
| `plg_inst_ver` | 本地 %1$s · 最新 %2$s | `%1$s`, `%2$s` |
| `plg_inst_off` | 卸载 |  |
| `plg_inst_off_c` | 确认卸载 |  |
| `plg_inst_off_ok` | 已卸载，技能包已移除 |  |
| `plg_inst_empty` | 还没有装过插件 |  |
| `plg_edit_wait` | 已换包，审核通过后生效 |  |
| `plg_del_ok` | 已删除 |  |
| `se_gd_title` | 数据超强加密 |  |
| `se_gd_state_off` | 未开启 |  |
| `se_gd_state_bad` | 开关开着，但本机解不开密钥材料 |  |
| `se_gd_state_on` | 已开启 · 三层加密生效 |  |
| `se_gd_note` | 开启后凭据类数据（API Key / 账号 token / SSH 密码 / 技能密钥 / 地名缓存）改为三层密钥加密落盘，与设备深度绑定，不随备份迁移。 |  |
| `se_gd_tip_on` | 已开启：新写入的凭据都走三层密钥 |  |
| `se_gd_fail` | 开启失败：本机安全芯片不可用 |  |
| `se_gd_busy_title` | 正在加固 |  |
| `se_gd_busy` | 正在派生密钥并重写全部密文，请勿退出 |  |
| `se_gd_cleared_title` | 已清空 |  |
| `se_gd_cleared_body` | 凭据类数据已全部删除。应用需要重启才能回到干净状态。 |  |
| `se_gd_warn_title` | 开启时 App 要初始化盐、做多密钥组合运算，会短暂占用 CPU。按本机（%1$s）推算约 %2$s，期间界面可能卡一下。 | `%1$s`, `%2$s` |
| `se_gd_w1_t` | 开启后无法关闭 |  |
| `se_gd_w1_b` | 想关只能强制清空：已加密的 API Key、账号 token、Cookie、GitHub token 等会当场删除，找不回来。 |  |
| `se_gd_w2_t` | 数据跟着设备走 |  |
| `se_gd_w2_b` | 与设备底层标识深度绑定。换机、刷机、恢复出厂都会解不开，虽然技术上能做出迁移，但为安全风险考虑不提供。 |  |
| `se_gd_w3_t` | 后果自负 |  |
| `se_gd_w3_b` | 以上后果由使用者自行承担，请确认你确实需要这一层保护再开启。 |  |
| `se_gd_layers` | 作为交换，落盘的数据会经过三层加密： |  |
| `se_gd_l1_t` | 设备密钥 |  |
| `se_gd_l1_b` | 随机半密钥锁进本机安全芯片，不可导出 |  |
| `se_gd_l2_t` | 组合密钥 |  |
| `se_gd_l2_b` | 种子与设备因子派生另一半，异或成数据密钥 |  |
| `se_gd_l3_t` | 内容加密 |  |
| `se_gd_l3_b` | AES-256-GCM 整份文件加密，头换新版本 |  |
| `se_gd_off_title` | 强制关闭并清空 |  |
| `se_gd_off_body` | 关闭数据保障会立刻删除全部已加密数据，无法撤销，也没有回收站。 |  |
| `se_gd_off_i1` | API Key（模型 / 语音 / 搜索） |  |
| `se_gd_off_i2` | 账号登录态、反馈 token、GitHub token、Cookie |  |
| `se_gd_off_i3` | SSH 密码与技能包密钥 |  |
| `se_gd_off_i4` | 位置地名缓存 |  |
| `se_gd_off_note` | 清理后本机回到未加密状态，之前导出的旧备份同样解不开。 |  |
| `se_gd_cancel` | 取消 |  |
| `se_gd_keep` | 保留 |  |
| `se_gd_go` | 我已了解，开启 |  |
| `se_gd_go_wait` | 读完再开（%1$ds） | `%1$d` |
| `se_gd_wipe` | 我确认清空 |  |
| `se_gd_wipe_wait` | 确认清空（%1$ds） | `%1$d` |
| `se_sec_tab` | 隐私与安全 |  |
| `se_sec_sub` | 凭据与私密数据的保护开关，改动前请读完整段警告 |  |
| `se_pt_tab` | 新增保护 |  |
| `se_pt_sub` | 防注入与防泄漏的两层防线，默认全关，随时可关 |  |
| `se_pt_mask_t` | 数据输出脱敏 |  |
| `se_pt_mask_on` | 已开启 · 口令 / token 打成掩码 |  |
| `se_pt_mask_off` | 未开启 · 回复原样显示 |  |
| `se_pt_mask_note` | 回复正文、推理与工具输出里出现 password / token 这类字段时，把值打成掩码。规则从服务端拉取，本地只做匹配，尽力而为，不是绝对防护。 |  |
| `se_pt_mask_stream` | 开启时会自动关掉流式输出：逐字显示没法事后过滤。 |  |
| `se_pt_mask_rules` | 当前规则：%1$d 个键名、%2$d 个前缀 | `%1$d`, `%2$d` |
| `se_pt_mask_ok` | 规则已更新：从服务端取到最新一份 |  |
| `se_pt_mask_fail` | 规则更新失败：继续用本地兜底那一套 |  |
| `se_pt_shot_t` | 禁止截图与录屏 |  |
| `se_pt_shot_on` | 已开启 · 系统截不到聊天页画面 |  |
| `se_pt_shot_off` | 未开启 · 截屏与录屏正常 |  |
| `se_pt_shot_note` | 开启后聊天页加系统级防截取标记，截屏与录屏拿到的是黑屏，要截图得先把这个开关关掉。 |  |
| `se_pt_warn_title` | 开启数据输出脱敏 |  |
| `se_pt_warn_head` | 这是一层本地过滤，先把能做到与做不到的说清再开。 |  |
| `se_pt_w1_t` | 会做什么 |  |
| `se_pt_w1_b` | 正文、推理与工具输出在显示和落库前统一过一遍，键名与结构保留，值换成掩码。 |  |
| `se_pt_w2_t` | 防不住什么 |  |
| `se_pt_w2_b` | 被拆开、编码、换行拼出来的凭据仍可能漏出去；模型也可以选择不写凭据。它挡的是「被注入话术诱导后整段 dump」这种最常见的失手。 |  |
| `se_pt_w3_t` | 会一起改什么 |  |
| `se_pt_w3_b` | 流式输出自动关闭，回复改成整段一次性显示；要恢复逐字输出得自己把流式开关重新打开。 |  |
| `se_pt_warn_back` | 再说一遍：并不完全安全 |  |
| `se_pt_go` | 我已了解，开启 |  |
| `se_pt_go_wait` | 读完再开（%1$ds） | `%1$d` |
| `se_ns_t` | 关闭流式输出 |  |
| `se_ns_on` | 已关闭：等模型整段写完一次性显示，看不到逐字输出 |  |
| `se_ns_off` | 正常流式：边生成边逐字显示 |  |
| `se_retry_t` | 重试次数 |  |
| `se_retry_v` | %1$d 次 | `%1$d` |
| `se_retry_d` | 首次请求之外再重发几次，每次按上面的间隔等待并轮换 Key |  |
| `se_retry_entry_t` | 失败重试 |  |
| `se_pg_retry` | 重试 |  |
| `se_pg_retry_sub` | 失败后自动重发，聊天里显示进度卡片 |  |
| `se_retry_on_t` | 发送失败自动重试 |  |
| `se_retry_on_d` | 关着时状态码 / 次数 / 间隔都不生效 |  |
| `se_retry_codes_t` | 触发重试的状态码 |  |
| `se_retry_codes_d` | 全部勾选 = 只要请求失败就重试；网络错误指没有状态码的连接失败 / 超时 |  |
| `se_retry_all` | 全部 |  |
| `se_retry_net` | 网络错误 |  |
| `se_retry_custom_t` | 自定义状态码 |  |
| `se_retry_custom_d` | 预设里没有的码在这里补，运行时与勾选的预设码完全等价；上限 32 个 |  |
| `se_retry_custom_ph` | 填 100~599 |  |
| `se_retry_custom_add` | 添加 |  |
| `se_retry_custom_bad` | 状态码要在 100~599 之间 |  |
| `se_retry_custom_full` | 自定义状态码最多 32 个，先删一个再加 |  |
| `se_retry_gap_t` | 重试间隔 |  |
| `se_retry_gap_v` | %1$d 秒 | `%1$d` |
| `cs_retry_t` | 重试中 |  |
| `cs_retry_nth` | 正在进行第 %1$d 次重试（共 %2$d 次） | `%1$d`, `%2$d` |
| `cs_retry_ok` | 重试成功 |  |
| `cs_retry_fail` | 重试失败 |  |
| `cs_retry_code` | 状态码 %1$d | `%1$d` |
| `cs_retry_ok_n` | 第 %1$d 次重试成功 | `%1$d` |
| `cs_retry_fail_n` | 重试了 %1$d 次，仍然失败 | `%1$d` |
| `cs_retry_abort` | 已取消重试 |  |
| `cs_retry_abort_n` | 已重试 %1$d 次，随后取消重试 | `%1$d` |
| `cs_retry_net` | 网络错误 |  |
| `ag_stream_off` | 等待完整回复 |  |
| `se_gd_pg_title` | 正在开启数据超强加密 |  |
| `se_gd_pg_keep` | 处理期间关不掉这个窗口；这时强杀应用会留下半加密的数据 |  |
| `se_gd_pg1_t` | 生成密钥 |  |
| `se_gd_pg1_b` | 设备半密钥 R 交给 Keystore 包裹，组合密钥 K2 在原生层派生 |  |
| `se_gd_pg2_t` | 迁移旧数据 |  |
| `se_gd_pg2_b` | 历史明文键表与旧版密文先解进内存，统一到同一套密钥 |  |
| `se_gd_pg3_t` | 加密落盘 |  |
| `se_gd_pg3_b` | 每个凭据文件按三层密钥重新加密写回 |  |
| `se_gd_pg4_t` | 完成 |  |
| `se_gd_pg4_b` | 密钥与本机硬件绑定，换机与刷机都解不开 |  |
| `se_gd_covers` | 纳入加密：模型 / 语音 / 搜索 / MCP / A2A 密钥、账号与反馈 token、SSH 密码、技能包密钥、位置地名缓存 |  |
| `cs_max_on` | 最大 ·开 |  |
| `cs_queue_title` | 待发送队列 |  |
| `cs_more_rounds` | 展开更早的 %1$d 轮对话 | `%1$d` |
| `cs_queue_tip` | 发送中又敲的内容排在这里，本轮收工按序自动发 |  |
| `cs_draft_keep_edit` | 编辑时保存草稿 |  |
| `cs_draft_keep_edit_on` | 默认开启：切走再回来仍是编辑态，发送会改写原来那条 |  |
| `cs_draft_keep_edit_off` | 关闭：切走会话即退出编辑，再发出去是一条新的 |  |
| `ag_queue_next` | 已提到队首：本轮收工后立刻发送 |  |
| `ag_queue_other` | 这条属于别的会话，切回去才能发 |  |
| `ag_par_fmt` | 并行执行 %1$d 个工具 | `%1$d` |
| `ag_par_done` | 并行完成 %1$d/%2$d | `%1$d`, `%2$d` |
| `ag_loop_stop` | 检测到工具「%1$s」用相同参数连续失败 %2$d 次，已停止本轮执行，避免无效重试。请换个做法，或先处理失败原因。 | `%1$s`, `%2$d` |
| `se_pg_voice` | 语音 |  |
| `se_pg_voice_sub` | 语音识别、语音合成与朗读回复 |  |
| `se_pg_mem` | 记忆 |  |
| `se_pg_mem_sub` | 跨会话长期记忆，模型自己读写 |  |
| `se_pg_local` | 本地模型 |  |
| `se_pg_local_sub` | GGUF 离线推理，导入即用，不联网也能跑 |  |
| `se_pg_perm` | 权限 |  |
| `se_pg_perm_sub` | 工作方式、系统权限、Shizuku、实验性功能 |  |
| `se_pg_avatar` | 头像 |  |
| `se_pg_avatar_sub` | 自己与助手的头像 |  |
| `se_pg_float` | 悬浮聊天窗 |  |
| `se_pg_float_sub` | 在别的应用上面直接聊 |  |
| `se_pg_auto` | 自动化 |  |
| `se_pg_auto_sub` | 定时任务、工作流、通知触发 |  |
| `se_pg_agent` | 技能与角色 |  |
| `se_pg_agent_sub` | 角色、系统提示、技能专区与技能包 |  |
| `se_pg_link` | 接入 |  |
| `se_pg_link_sub` | MCP、A2A、搜索平台 |  |
| `se_pg_data` | 数据与安全 |  |
| `se_pg_data_sub` | 备份、加密、安全设置 |  |
| `se_pg_model_cfg` | 模型配置 |  |
| `se_pg_model_cfg_sub` | 模型、当前配置、能力、深度思考 |  |
| `se_pg_chat_ctx` | 上下文与压缩 |  |
| `se_pg_chat_ctx_sub` | 窗口、压缩阈值与用量 |  |
| `se_pg_chat_inject` | 注入 |  |
| `se_pg_chat_inject_sub` | 上下文注入与回复信息 |  |
| `se_pg_chat_session` | 会话与导出 |  |
| `se_pg_chat_session_sub` | 会话管理、收藏夹、导出 Markdown |  |
| `se_pg_chat_tags` | 提示词标签 |  |
| `se_pg_chat_tags_sub` | 可复用片段，插入输入框或全局启用 |  |
| `se_pg_emoji` | 自定义表情 |  |
| `se_pg_emoji_sub` | 表情分类、换图、重置，回复里按标记渲染 |  |
| `se_pg_ui_theme` | 外观 |  |
| `se_pg_ui_theme_sub` | 语言、主题色、字号、背景、玻璃质感、卡片外观与输入框 |  |
| `se_pg_md` | Markdown 排版 |  |
| `se_pg_md_sub` | 正文字号、行距、段间距、列表缩进、左右留白、代码字号，带实时预览 |  |
| `se_pg_ui_nav` | 悬浮与手势 |  |
| `se_pg_ui_nav_sub` | 悬浮聊天窗的权限、尺寸与位置，返回手势 |  |
| `se_pg_ui_input` | 输入 |  |
| `se_pg_ui_input_sub` | 输入框、提示词与头像 |  |
| `se_pg_ext_auto` | 自动化 |  |
| `se_pg_ext_auto_sub` | 定时任务、工作流、通知触发 |  |
| `se_pg_ext_link` | 接入 |  |
| `ns_custom_label` | 自定义联网声明（JSON，留空用内置规则） |  |
| `ns_custom_tip` | 三种写法可叠加：{"body":{...}} 合并进请求体 / {"tools":[...]} 追加工具 / {"type":"web_search",...} 单条工具；顶层 tool_choice 会一并写入 |  |
| `se_pg_ext_link_sub` | A2A 节点与 MCP 服务 |  |
| `se_pg_ext_ws` | 工作区 |  |
| `se_pg_ext_ws_sub` | 数据根目录、会话工作区绑定与目录树 |  |
| `se_pg_linux` | Linux 沙箱 |  |
| `se_pg_linux_sub` | Ubuntu 环境解包、依赖安装与自检 |  |
| `se_pg_dsh_engine` | DeepSeek Harness 引擎 |  |
| `se_pg_dsh_engine_sub` | 全屏 DeepSeek Harness 界面 |  |
| `se_pg_dsh_plug` | DeepSeek Harness 插件 |  |
| `se_pg_dsh_plug_sub` | 本机真实装载的插件，可开关 |  |
| `se_pg_mi_sub` | 扫码 / 手机号登录、设备台账与属性面板 |  |
| `se_pg_mi_login` | 登录与账号 |  |
| `se_pg_mi_login_sub` | 授权页取 code 换 token、登录态与退出 |  |
| `se_pg_mi_dev` | 设备 |  |
| `se_pg_mi_dev_sub` | 台账清单、局域网扫描、属性读写 |  |
| `se_pg_mi_ch` | 通道 |  |
| `se_pg_mi_ch_sub` | 区域、局域网优先与诊断 |  |
| `se_pg_music_sub` | 网易云 / QQ / 酷我登录与音质档位 |  |
| `se_pg_lan_sub` | 设备发现、配对码与传输端口 |  |
| `se_pg_box_sub` | 目录白名单、读写分级与越界拦截 |  |
| `se_pg_model_param` | 模型参数 |  |
| `se_pg_model_param_sub` | 深度思考、温度与额外请求参数 |  |
| `se_pg_ui_person` | 个性化 |  |
| `se_pg_ui_person_sub` | 头像与气泡胶囊 |  |
| `island_ch_name` | 任务进度 |  |
| `island_no_perm` | 通知权限未开启：系统会直接丢掉任务通知，点这里去开 |  |
| `island_ch_off` | 「任务进度」通知分类被关闭了：通知不会出现，点这里去开 |  |
| `island_stop` | 停止任务 |  |
| `island_task_title` | Baicodex 任务 |  |
| `island_running` | 正在执行任务… |  |
| `island_bg_keep` | 任务在后台继续运行 |  |
| `island_done` | 任务已完成 |  |
| `ag_err_unknown` | 发送失败，原因未知 |  |
| `cs_fail_title` | 发送失败 |  |
| `cs_fail_more` | 仍然发送 |  |
| `cs_fail_retry` | 重发 |  |
| `cs_fail_keep` | 这条消息已经留在会话里，可以直接在下方重发 |  |
| `cs_fail_again` | 仍然重发 |  |
| `cs_err_go_cfg` | 去配置 |  |
| `ag_err_kw_perm` | 权限 |  |
| `ag_err_kw_env` | 未安装 |  |
| `se_kernel_t` | Rust 内核 |  |
| `se_kernel_d` | 存储与加密走 Rust（原子写 + AES-256-GCM 信封），自检会在内核自己的临时桶里跑一遍写读删 |  |
| `se_kernel_run` | 跑一次自检 |  |
| `se_kernel_busy` | 自检中… |  |
| `se_kernel_ok` | 自检通过 |  |
| `se_kernel_fail` | 自检未通过 |  |
| `se_kernel_na` | 这个 ABI 没带 Rust 内核（只编 arm64-v8a） |  |
| `se_pg_prompt` | 提示词优化 |  |
| `se_pg_prompt_sub` | 优化用模型、保留语言与语种、永不询问、优化偏好 |  |
| `se_pg_inout` | 注入输入与输出 |  |
| `se_pg_inout_sub` | 本机实时信息注入、回复信息展示、流式输出、草稿保留与输出偏好文案 |  |
| `se_pg_orch` | 编排 |  |
| `se_pg_orch_sub` | 任务分解与规划、多步执行与按反馈调整 |  |
| `se_orch_plan_t` | 任务分解与规划 |  |
| `se_orch_plan_on` | 已开启：模糊目标先拆成子任务，再分步执行 |  |
| `se_orch_plan_off` | 已关闭：按当前提示直接执行 |  |
| `se_orch_shape` | 拆解形式 |  |
| `se_orch_chain` | 步骤链 |  |
| `se_orch_dag` | DAG（基准无中文） |  |
| `se_orch_chain_d` | 一条有序步骤清单：1 → 2 → 3 依次执行 |  |
| `se_orch_dag_d` | 带依赖边的节点图：互不依赖的分支可以并行推进 |  |
| `se_orch_parallel_t` | 允许并行分支 |  |
| `se_orch_parallel_d` | 关掉后即使节点互不依赖也按拓扑顺序串行执行 |  |
| `se_orch_both_none` | 两种拆解形式都关着，这一页当前的配置不会产生任何提示 |  |
| `se_orch_shape_d` | 步骤链 = 一条有序清单；DAG = 允许并行分支与依赖边 |  |
| `se_pg_subagent` | 子智能体 |  |
| `se_pg_subagent_sub` | 预设名字、一句话描述与可用工具，派活时按名字挑 |  |
| `se_sa_intro` | 每个预设是一组工具白名单：模型派子任务时填它的名字，子智能体就只拿这些工具。不填名字时子智能体拿到全部工具（除嵌套派活、提问、屏幕操作）。 |  |
| `se_sa_count` | 共 %1$d 个预设 | `%1$d` |
| `se_sa_empty` | 还没有预设，点「新建」加一个 |  |
| `se_sa_manage` | 管理 |  |
| `se_sa_new` | 新建 |  |
| `se_sa_reset` | 恢复内置 |  |
| `se_sa_edit` | 编辑 |  |
| `se_sa_edit_title` | 编辑预设 |  |
| `se_sa_copy` | 复制 |  |
| `se_sa_del` | 删除 |  |
| `se_sa_cancel` | 取消 |  |
| `se_sa_save` | 保存 |  |
| `se_sa_name` | 名字 |  |
| `se_sa_name_ph` | 例如：代码-基础修改 |  |
| `se_sa_desc` | 一句话描述 |  |
| `se_sa_desc_ph` | 例如：小范围补丁式改动，跟着现有风格改 |  |
| `se_sa_no_desc` | 无描述 |  |
| `se_sa_tools` | 可用工具 %1$d 个 | `%1$d` |
| `se_sa_tools_t` | 可用工具 |  |
| `se_sa_tools_d` | 只勾这个智能体需要的工具，勾得越少越安全 |  |
| `se_sa_readonly` | 只读 |  |
| `se_sa_readonly_t` | 只读预设 |  |
| `se_sa_readonly_d` | 打开后所有会落地改动的工具一律拒绝执行 |  |
| `se_sa_prompt` | 附加要求 |  |
| `se_sa_prompt_ph` | 例如：只改必要的行；改完列出改动清单 |  |
| `se_orch_note` | 开启后把「拆解、执行、按反馈调整」写进系统提示；只改变模型的规划方式，不放宽工具权限 |  |
| `se_orch_complex_t` | 只在复杂目标时拆解 |  |
| `se_orch_complex_d` | 一句话能做完的直接做，不为了拆解而拆解 |  |
| `se_orch_show_t` | 把计划展示给用户 |  |
| `se_orch_show_d` | 开：先列出子任务清单再执行；关：计划只在模型内部用 |  |
| `se_orch_retry_t` | 失败时自动调整后续计划 |  |
| `se_orch_retry_d` | 开：撞到失败先改计划再继续；关：停下来说明情况等你决定 |  |
| `se_orch_steps` | 子任务上限 |  |
| `se_orch_steps_d` | 超出上限时先在内部合并同类项，不靠缩小粒度凑数 |  |
| `se_orch_steps_none` | 不限 |  |
| `se_orch_steps_n` | 最多 %1$d 个 | `%1$d` |
| `se_orch_extra` | 额外规划要求 |  |
| `se_orch_extra_ph` | 例如：先列出风险点；每步附一条自检命令；拆解不超过两层 |  |
| `se_orch_extra_d` | 原样拼在编排段末尾，权重最高；留空表示不加额外要求 |  |
| `se_pg_think` | 思考配置 |  |
| `se_pg_think_sub` | 按模型名匹配，决定思考字段怎么写进请求；可增删改、可恢复内置 |  |
| `pm_top_p` | 核采样 |  |
| `pm_top_k` | 候选数 |  |
| `pm_presence` | 出现惩罚 |  |
| `pm_frequency` | 频率惩罚 |  |
| `pm_repeat` | 重复惩罚 |  |
| `pm_top_p_key` | top_p（基准无中文） |  |
| `pm_top_k_key` | top_k（基准无中文） |  |
| `pm_presence_key` | presence_penalty（基准无中文） |  |
| `pm_frequency_key` | frequency_penalty（基准无中文） |  |
| `pm_repeat_key` | repeat_penalty（基准无中文） |  |
| `tx_011d09ad` | 多档滑块 |  |
| `tx_02895542` | 定时任务与已排期的工作流按时间排的前三条 |  |
| `tx_03dc6b51` | ＋ 新增配置 |  |
| `tx_041b5d0d` | 收藏夹、以及把当前会话导成 Markdown |  |
| `tx_0450050c` | 工作区就是 AI 读写文件的地方；这一项没过，绑目录时会一直失败 |  |
| `tx_0556c32b` | 激活段与滑块描边跟主题色 |  |
| `tx_06972491` | 未授权，系统会把触发时间往后挪几分钟到几十分钟 |  |
| `tx_06d23d3f` | 角色在前（默认） |  |
| `tx_078ab933` | 匹配方式 |  |
| `tx_08b3859a` | 跨会话长期记忆：模型会自己读写，也可以在这里直接增删、合并整理 |  |
| `tx_090286ed` | 草稿有效期 |  |
| `tx_09e4e337` | 2–4秒 |  |
| `tx_0a60a66c` | 确认清除 |  |
| `tx_0b5342ec` | 全局字体 / 我方气泡 / AI 回复各设一份，导入后立刻生效 |  |
| `tx_0c1e4c99` | 去系统「手势导航」设置 |  |
| `tx_0c4316d9` | 单次最长录音 |  |
| `tx_0c47bf01` | 已授权，可以浮在别的应用上层 |  |
| `tx_0dd7ef22` | 超过有效期的草稿在下次切会话时自动删除；发送成功后草稿立刻清空。 |  |
| `tx_0e2af5f5` | 到点能不能跑起来 |  |
| `tx_0e48617f` | 输入框右侧四芒星按钮用的连接与写法；优化后可一键回滚原文 |  |
| `tx_110dd655` | 驻留时长 |  |
| `tx_112be922` | 跟随全局 |  |
| `tx_119c6296` | 未开启，工作区只能落在应用自己的私有目录里 |  |
| `tx_12c3b1d7` | 每轮任务开始发一条常驻通知；小米 / 华为主机会自动挂到岛上 |  |
| `tx_15ec4b98` | 精确闹钟 |  |
| `tx_16a79761` | 默认请求路径 |  |
| `tx_18c63459` | 默认 |  |
| `tx_19497c0b` | Deepgram 模型 |  |
| `tx_1a212ec6` | 档位顺序就是滑块从低到高；最多 5 档。写入值按 JSON 写：字符串带引号，数字与布尔直写。 |  |
| `tx_1b605a1e` | 0 = 边缘不做透镜变形；越大边缘弯曲越明显 |  |
| `tx_1bf1dcd4` | 开启 / 关闭时写入 |  |
| `tx_1bfaf093` | 匹配模型（完整型号，多个逗号分隔） |  |
| `tx_1cf2d4cf` | 自定义在前（预设优先） |  |
| `tx_1da7adbb` | %.1f秒 |  |
| `tx_1e4ab751` | 常驻拼在系统提示里，决定回复怎么写；与角色卡设定叠加，不覆盖 |  |
| `tx_214a7d7d` | 例如：先给结论再给依据；表格只用两列；代码块标注语言 |  |
| `tx_2280a03a` | 不看聊天里的思考开关，一律按开启值下发 |  |
| `tx_228526dc` | 工作流 |  |
| `tx_22b4334f` | 草稿 |  |
| `tx_231fdea9` | 打开 A2A |  |
| `tx_2474be5f` | 不在白名单，锁屏久了通知可能被系统清掉 |  |
| `tx_25b7fe70` | 含 encoder/decoder/joiner 与 tokens 的目录 |  |
| `tx_2604bcce` | STT 引擎 |  |
| `tx_2627160e` | 已授权，按设定的时刻触发 |  |
| `tx_2898cdb7` | 清除 Cookie 与网页缓存 |  |
| `tx_28d68b24` | 与角色提示的拼接顺序 |  |
| `tx_2911c1e5` | 后台保活 |  |
| `tx_2ac5cf31` | 跳过这条 |  |
| `tx_2ae34d78` | 占位符在拼系统提示时替换成真实值（时间 / 电量 / 当前模型等）；聊天输入框里的花括号保持原样。 |  |
| `tx_2ecb1bb9` | 悬浮聊天窗 |  |
| `tx_2f4aaddd` | 删除 |  |
| `tx_366d6528` | 弹窗与滑块 |  |
| `tx_3a605fa6` | 已在电池优化白名单，锁屏后通知不会被收走 |  |
| `tx_3ab3186c` | 三类自动化各自的启用情况；不想被打扰时可以一键全停，之后一键恢复 |  |
| `tx_3b4c7ed4` | 显示悬浮聊天窗 |  |
| `tx_3c70a377` | 标题生成用模型 |  |
| `tx_3ceeb66d` | 全部文件访问 |  |
| `tx_3df99821` | 本地两项 + 远程两项 |  |
| `tx_3fe3558b` | 按规则顺序匹配思考参数，首条命中生效 |  |
| `tx_4210b61b` | 弹窗圆角 |  |
| `tx_423b0645` | 操作审计日志 |  |
| `tx_42c4c7c5` | top_p 越低越保守，1.0 等于不裁剪；top_k 只在国内几家与本地推理生效，0 表示不发这个字段。 |  |
| `tx_44e4d7a3` | 记忆 |  |
| `tx_47aeba9f` | 100% 是原来的观感；调低会露出背景，文本可读性也随之下降 |  |
| `tx_4a61c29a` | 离线模式 |  |
| `tx_4d6e461d` | 还没有自定义字体：点左边导入 ttf / otf |  |
| `tx_4dc6270e` | 每条都随系统提示下发，删掉即失效 |  |
| `tx_4f3d139b` | 草稿保留图片 |  |
| `tx_4fa79f06` | 滑块档位 |  |
| `tx_4fcdbfe5` | 未通过 |  |
| `tx_520a162c` | 新建思考配置 |  |
| `tx_520e366b` | 始终开启思考 |  |
| `tx_52273aab` | %1$s 天 |  |
| `tx_529f8817` | 100% 完全不透明；调低能透出后面的内容，但字会更难认 |  |
| `tx_5489c494` | 这一段每轮都拼在角色人设与自定义提示后面，不覆盖角色卡里的设定。 |  |
| `tx_5660bcd2` | 通知 |  |
| `tx_5756d0e9` | 不过期 |  |
| `tx_582085bb` | 整理用模型 |  |
| `tx_59fee9a5` | 工作区前置检查 |  |
| `tx_5ac2011a` | 放弃 |  |
| `tx_5b921cf1` | 定时任务靠系统闹钟、通知、后台保活三件套，缺一样就会出现「设了没反应」 |  |
| `tx_5d94fa40` | 轨道加高时内部圆点跟着一起变大，比例保持不变 |  |
| `tx_5dc7fa2b` | 思考配置 |  |
| `tx_5e213ddb` | 去开启 |  |
| `tx_5e34a485` | 申请授权 |  |
| `tx_5e408cf7` | 只允许本地引擎：系统识别 / Sherpa NCNN |  |
| `tx_5f4766cc` | 立刻收起 |  |
| `tx_607c0a3b` | 整理记忆 |  |
| `tx_625fb26b` | 取消 |  |
| `tx_629de16a` | 拉取中… |  |
| `tx_637321f6` | 总结用模型 |  |
| `tx_645dbc55` | 预览 |  |
| `tx_653d2130` | 整理中… |  |
| `tx_65557288` | 例如：面向 Android + Kotlin，句子短、句子间用列表 |  |
| `tx_694297ce` | 写入路径（留空沿用默认路径） |  |
| `tx_69c6c8f3` | 重复控制参数 |  |
| `tx_6b8361f5` | 按请求路径写入固定值 |  |
| `tx_6e63dd3c` | A2A 1.0 接口：本机可当客户端调用其他节点，也可开服务端接收任务 |  |
| `tx_70607644` | 还没有排好的计划。上面点「管理」新建一条，或给工作流设个时间。 |  |
| `tx_707c976d` | 未配置，按厂商/型号自动推断 |  |
| `tx_709d84ce` | 任务通知与灵动岛 |  |
| `tx_70b562da` | 会话与导出 |  |
| `tx_70d093e2` | 留空则只用内置模板：代码模式围绕代码需求补全，其它模式围绕日常任务补全。 |  |
| `tx_720ab972` | 悬浮窗权限 |  |
| `tx_73d7e891` | 弹窗圆角、滑块配色 |  |
| `tx_74f960c9` | 还没有记忆 |  |
| `tx_75af6edf` | 正文离气泡边缘的距离；长文想留白就加，想贴边就归零 |  |
| `tx_7725233f` | 没有匹配的设置项：%1$s |  |
| `tx_79a86fd2` | 默认关闭：只保留文字与文件，图片不落盘 |  |
| `tx_79f09f89` | 服务商 |  |
| `tx_7b5ff17c` | 全局缩进 |  |
| `tx_7bb29de8` | 多步按顺序跑，每步一个分智能体；可定时、失败可重试或跳过 |  |
| `tx_7c138c54` | ＋ 添加档位 |  |
| `tx_7e382efd` | 开发者模式已解锁：看本页最下方 |  |
| `tx_7ec62ce2` | 允许模型按场景改写语言 |  |
| `tx_7fc624f8` | 特殊权限 |  |
| `tx_8000f187` | 模型 |  |
| `tx_81ef7ad6` | 按规则顺序匹配思考参数，首条命中生效；都没命中就走内置默认 |  |
| `tx_8280b5ae` | 任务通知 |  |
| `tx_8456bc40` | 字体 |  |
| `tx_846cdaf0` | 通知权限 |  |
| `tx_84defbe5` | 导入失败：只支持 ttf / otf / ttc |  |
| `tx_84e40c91` | 优化方向自定义 |  |
| `tx_85067db3` | 运行总览 |  |
| `tx_8508566e` | 已关闭，到点不会提醒你（自动执行仍然会跑） |  |
| `tx_8539beb4` | AI 回复的排版：字号、行距、段间距、列表缩进、左右留白与代码块字号；下面预览用的是聊天同一套渲染 |  |
| `tx_85624c8e` | 接口地址 |  |
| `tx_86454fc7` | 管理工作流 |  |
| `tx_865347b7` | 整理后（尚未应用） |  |
| `tx_8851751d` | 每深一层缩进多少；0 = 不缩进，只靠符号区分层级 |  |
| `tx_8c7432b9` | 0 秒 = 任务完成后立刻撤掉 |  |
| `tx_8d2bc55b` | 启用此配置 |  |
| `tx_8e1b47f0` | 已同时开启思考：DeepSeek 的联网搜索必须在思考模式下运行 |  |
| `tx_8e6ab923` | 显示名 |  |
| `tx_90d5ce80` | 不同机型入口名字不一样：可能是「所有文件的管理权限」「文件和媒体」或「存储权限」；跑 Root / Shizuku 模式时不依赖它。 |  |
| `tx_929ea71b` | 跟随当前聊天 |  |
| `tx_946262ed` | 已导入 |  |
| `tx_950a94dd` | 全部恢复只把已有的条目重新打开，不会新建或改时间 |  |
| `tx_9559ce64` | 默认（不发） |  |
| `tx_95e4a689` | 录音采样率 |  |
| `tx_96a5feb3` | 聊天页右下角那颗圆钮的底与图标配色 |  |
| `tx_99557469` | 全局字体 |  |
| `tx_9be9c76a` | 接口没返回模型，下面手填 |  |
| `tx_9bfd20b1` | 滑块继承主题色 |  |
| `tx_9c61a929` | 档位 |  |
| `tx_9ca1cb1f` | 确认清除网页登录态？ |  |
| `tx_9ec0f5da` | 关着：打开后在别的应用上层也能直接聊 |  |
| `tx_9f2e930a` | 接下来要跑 |  |
| `tx_9fcf1606` | 段落、标题、列表、代码块之间空多少 |  |
| `tx_a114c7a8` | 切走再回来，图片也挂在输入区 |  |
| `tx_a2d86e87` | 提示词优化 |  |
| `tx_a39e54aa` | 允许目录白名单，读写权限分级 |  |
| `tx_a3af3303` | 个： |  |
| `tx_a441b416` | 编辑思考配置 |  |
| `tx_a52f5c20` | 系统默认 |  |
| `tx_a5bccdfb` | 所有没单独指定字体的文字都跟它走 |  |
| `tx_a6a648c1` | 已开启，到点会弹通知 |  |
| `tx_a71af5ad` | 每轮任务挂一条常驻通知，小米 / 华为等机型自动上岛；缺权限就只剩「跑了但没动静」 |  |
| `tx_a75eff1a` | 恢复内置规则 |  |
| `tx_a83942eb` | 滑杆轨道高度 |  |
| `tx_abbb0ab4` | 开启时写入的值 |  |
| `tx_ac0cdee7` | 按当前模式分档：普通用户要无障碍 + 保活 + 悬浮窗，Root 只要悬浮窗 |  |
| `tx_adc2cb46` | 不在白名单，锁屏久了悬浮窗可能被系统收走 |  |
| `tx_ae27e4da` | 输出偏好 |  |
| `tx_ae6b6416` | Markdown 显示 |  |
| `tx_af29b0db` | 点上面这行直达系统通知设置；OPPO / 一加还要在「电池」里允许后台运行，否则锁屏后通知会被系统收走 |  |
| `tx_b0c9ab6f` | %1$s 秒 |  |
| `tx_b15d9127` | 关闭 |  |
| `tx_b324c1b6` | 已关闭，任务照常跑但看不到任何提示 |  |
| `tx_b472edb3` | 切会话不丢输入；每个会话一份 drafts/&lt;会话&gt;.prkcovs |  |
| `tx_b6f6ccf7` | 未授权，开关打开也不会显示 |  |
| `tx_b7a7dafe` | 完成后继续驻留 |  |
| `tx_b886dc73` | 优化时保留原语言 |  |
| `tx_b90dde67` | 不在白名单，锁屏 / 后台一段时间后可能被系统杀掉 |  |
| `tx_b972541e` | 滑块轨道浓度 |  |
| `tx_ba3f1876` | 压住背景保住文字可读，0% 完全透明 |  |
| `tx_bb007351` | 在别的应用上面直接聊：回复按 Markdown 渲染，宽度 / 高度 / 透明度 / 字号都能实时调 |  |
| `tx_bb3f978b` | 清掉内置浏览器、搜索工具与 WebView 里的登录态和缓存 |  |
| `tx_bd7451f2` | 用 shell / root 身份跑命令时走它；授权前要先在 Shizuku 里启动服务 |  |
| `tx_be5fbbe3` | 保存 |  |
| `tx_c0410c62` | 当前安装包未内置 sherpa-ncnn 运行时：选它会自动改用系统识别，并在输入框上方提示原因。 |  |
| `tx_c083b46f` | 输出偏好（常驻） |  |
| `tx_c0a99954` | 隐私与网页登录 |  |
| `tx_c2e48855` | 开发者 |  |
| `tx_c4da04aa` | 已开启，任务状态会实时出现在通知栏 / 岛上 |  |
| `tx_c4e93556` | 我方气泡字体 |  |
| `tx_c51ed4da` | 还没加对端 |  |
| `tx_c56fbda3` | 思考档位 |  |
| `tx_c7049188` | 提示词优化用模型 |  |
| `tx_c71ac55d` | 创造性参数 |  |
| `tx_c8b75cb0` | 档位 |  |
| `tx_c93d4306` | 前三档为负数时表示不写进请求，交给服务端默认；repeat_penalty 主要是本地推理与部分中转站在用，0 = 不发。 |  |
| `tx_cc49b1fd` | 已在电池优化白名单，锁屏后任务不会被掐掉 |  |
| `tx_ccd94af0` | 符号链接与越界读写拦截开关 |  |
| `tx_cd36e684` | 已在电池优化白名单，切到后台不会被掐掉 |  |
| `tx_cedb8821` | 对话里让模型「记住这件事」就会写进来 |  |
| `tx_cf2b2abc` | 参与匹配 |  |
| `tx_d28ecec9` | 保持用户原文语言，不翻译 |  |
| `tx_d3e52c96` | 写入值 |  |
| `tx_d742e670` | 已显示：拖标题栏换位置，点右上角 × 收起 |  |
| `tx_d822e614` | 控制台里创建，Token 鉴权 |  |
| `tx_d94fd817` | 导入字体文件 |  |
| `tx_d9524747` | 已开启 |  |
| `tx_daf51302` | 淡灰轨道 + 白色滑块 |  |
| `tx_df74b581` | 写好几步存下来，就能一键跑或按点跑 |  |
| `tx_e1b2f870` | 控件 |  |
| `tx_e2956683` | 关闭时写入的值（留空 = 不下发） |  |
| `tx_e5c4f1fc` | 全部暂停 |  |
| `tx_e70a40b7` | 从接口获取模型 |  |
| `tx_e796d32d` | Sherpa 模型目录 |  |
| `tx_e82c50b0` | 卡片上沿那道亮边的浓度，50% 是默认 |  |
| `tx_e90e4777` | 位置复位到右上角 |  |
| `tx_ea02bb1f` | 立刻显示 |  |
| `tx_ea9bc057` | 对端 |  |
| `tx_eb67ae08` | 留空表示「所有模型」，建议放在列表最后当兜底。 |  |
| `tx_ec691c16` | 思考与原生联网搜索互斥，请先关闭思考 |  |
| `tx_ec83af0d` | 0 = 直角，16dp 是默认，32dp 接近胶囊；白卡与玻璃卡一起变 |  |
| `tx_ecc33185` | 摘要档位 |  |
| `tx_ecfa64c1` | 已通过 |  |
| `tx_ed972708` | 所有模型 |  |
| `tx_edd7189b` | 任务跑完不立刻撤通知，先切成完成态在岛 / 通知栏留一会儿 |  |
| `tx_f0365c26` | 每档可单独写路径与值（例如 Claude 的 budget_tokens）；留空则沿用规则里的默认路径。 |  |
| `tx_f05a0996` | 插入参数 |  |
| `tx_f1153d97` | 模型（也能手填） |  |
| `tx_f2af02ae` | AI 回复字体 |  |
| `tx_f3b58907` | 已开启，可以读写共享存储里的任意目录 |  |
| `tx_f4590f7d` | 全部恢复 |  |
| `tx_f490eaaa` | 走 /v1/listen，裸音频 body + Token 头；语种取上面的「识别语种」。 |  |
| `tx_f515f8fb` | 重新检测 |  |
| `tx_f643dfa4` | 允许识别服务联网（本机模型不全时更准） |  |
| `tx_f778da7e` | 回到底部按钮 |  |
| `tx_fa9bac8d` | 100% = 贴着字高，密一点能多看几行；160% 上下读起来最松 |  |
| `tx_fdbc9a5f` | 离线模式：只允许本地引擎 |  |
| `tx_fe8fe0cc` | 代码块与行内代码的字号，等宽字体单独一档 |  |
| `tx_009fd879` | 刷新索引 |  |
| `tx_02c2d3ce` | 名称（可空） |  |
| `tx_02cd23ff` | 仅 arm64 生效，走 OpenCL（Adreno 750 / 8 系已验证）；驱动不支持时自动回退纯 CPU。改完要重新加载模型 |  |
| `tx_032fe963` | 已添加，点上面扫局域网可以确认在线 |  |
| `tx_03d448d3` | 配对码 |  |
| `tx_040a63aa` | 云端 API |  |
| `tx_04470007` | 当前用的是自定义图片 |  |
| `tx_047dd4ac` | 还没有导入任何 GGUF，先去「本地模型」里导入或下载一个 |  |
| `tx_04af1007` | 把上面这个地址填进别人的 A2A 客户端就能找到本机。 |  |
| `tx_051c3313` | 音质已切到 %1$s |  |
| `tx_07fa5f00` | 未注入：local.properties 里填 miot.client.id 后重新安装 |  |
| `tx_08b55fea` | 管理 |  |
| `tx_08df313c` | 当前值：%1$s |  |
| `tx_08e0d546` | 在「模型配置」里选「本地模型」就是本地推理，选别的厂商就是云端；这里不重复设开关 |  |
| `tx_095e938e` | 停止 |  |
| `tx_0976ccb2` | 单轮最多生成 |  |
| `tx_09a56bd3` | 已填 |  |
| `tx_0ac3aa0a` | 关掉后这张卡与入口一起收起，开关状态保留 |  |
| `tx_0b55c2a3` | （每轮多带这些字，别放太长的） |  |
| `tx_0b5961c7` | 已登录 |  |
| `tx_0d22d46a` | 本地模型 |  |
| `tx_0e3297f4` | 屏幕操作需要无障碍权限 |  |
| `tx_0eafe8f0` | 已打开系统热点设置 |  |
| `tx_0edf7a8b` | 探活 |  |
| `tx_0f7d8564` | 换取中… |  |
| `tx_0fa57e4a` | 当前状态：未开启 |  |
| `tx_10cee180` | 」全部通过 |  |
| `tx_12d11a6b` | 同步云端 |  |
| `tx_12eb255e` | 登录态 |  |
| `tx_13968e19` | （公共目录，可用文件管理器直接换模型） |  |
| `tx_1535fcfa` | 发送 |  |
| `tx_160f1630` | 保存名称 |  |
| `tx_1aed6ccf` | 设备 |  |
| `tx_1b6949f5` | 开发者选项 |  |
| `tx_1cdd6eaf` | 只走局域网：did + IP + 32 位十六进制 token |  |
| `tx_1ed34876` | 确认一下 |  |
| `tx_1f8dd094` | 镜像源 |  |
| `tx_20b2103b` | 所选模型 |  |
| `tx_20c5f916` | 打不开浏览器 |  |
| `tx_20d3e7ce` | 还没有导入 GGUF。先去「本地模型」分区导入或下载一个。 |  |
| `tx_2165b30a` | · 当前选中 |  |
| `tx_227355b0` | 给当前命令输入内容，回车发送 |  |
| `tx_230e1087` | 终端字体 |  |
| `tx_24c9853a` | 未备 |  |
| `tx_25b347e9` | 当前是内置字符 |  |
| `tx_25f61a7d` | 到点自动跑 |  |
| `tx_2603ac37` | 未配置 API Key |  |
| `tx_2733a243` | 复制全部 |  |
| `tx_27c2101a` | 导入… |  |
| `tx_288f0c40` | 清空 |  |
| `tx_293460b2` | 问点什么… |  |
| `tx_2a2bf781` | 无 token |  |
| `tx_2ab5016f` | 例如：每日巡检 |  |
| `tx_2b4607eb` | 调节 |  |
| `tx_2b822c64` | 自检失败：算法结果与标准向量不符 |  |
| `tx_2bd34d47` | 0 = 每次都给同一个答案；越高越发散 |  |
| `tx_2bf9e6b5` | 名称已保存 |  |
| `tx_2d5c2af2` | 已保存： |  |
| `tx_2e3dda27` | 登录完成后地址形如 …?code=xxxx |  |
| `tx_2ff33d1a` | 测试中… |  |
| `tx_3066b700` | 模型没有返回任何内容 |  |
| `tx_30f520b7` | 说点什么，回复按 Markdown 渲染 |  |
| `tx_315eacd1` | 上移 |  |
| `tx_31bf58fa` | 常用开发环境 |  |
| `tx_31ce34b3` | 多步按顺序跑，每步交给一个分智能体做完再进下一步。每步独立，拿不到上一步的结论，所以指令要写全。 |  |
| `tx_31ddf4f1` | 登录米家账号 |  |
| `tx_3244f52a` | 关闭（只当客户端） |  |
| `tx_330363df` | 成功 |  |
| `tx_333db261` | 这个目录是空的 |  |
| `tx_34a1a141` | 两个设备都不在同一个 Wi-Fi 时，用手机热点当传输通道：一台开热点，另一台连上再扫描 |  |
| `tx_34d391e0` | 这个模式下只差悬浮窗：开了才能在别的应用上看到「正在进行 xx」的胶囊。 |  |
| `tx_370ec32f` | ● 还没装 Ubuntu |  |
| `tx_3776a3b6` | 保存对端 |  |
| `tx_37cd8040` | 失败重试 |  |
| `tx_37e72ddf` | 允许被发现 |  |
| `tx_37f45cdf` | 自定义表情 |  |
| `tx_3a7b8b88` | 已开启，AI 现在可以读屏和代你操作。 |  |
| `tx_3a81b1ed` | 编辑片段 |  |
| `tx_3a8e52ef` | 扫描局域网 |  |
| `tx_3aed2c11` | 自动 |  |
| `tx_3b566354` | 上下文长度 |  |
| `tx_3bfac37e` | 安装环境 |  |
| `tx_3c10b78c` | 有 token |  |
| `tx_3cd4be58` | · 峰值 %.0f%% |  |
| `tx_3e424c4a` | （已全局启用） |  |
| `tx_3fea387c` | 」有步骤失败，详情见对话 |  |
| `tx_402d19e5` | 登录 |  |
| `tx_40f0918b` | 推荐模型 |  |
| `tx_41873cd0` | 测连通性 |  |
| `tx_41b17b34` | 重试后仍失败 |  |
| `tx_41b91d77` | 传输端口与并发 |  |
| `tx_42824410` | 试跑 |  |
| `tx_42ac4191` | 对面要在它那台也打开这个开关，再跟你配对一次——配对时两边会交换接活端口与凭据，之后模型就能互相派活。 |  |
| `tx_433fd817` | 当前没有加载模型 |  |
| `tx_43a45e02` | 重复惩罚 |  |
| `tx_4403fca0` | 清除 |  |
| `tx_44544558` | · 只提醒 |  |
| `tx_448f42da` | 客厅灯 |  |
| `tx_44eac452` | 对端名字 |  |
| `tx_44efd179` | 退出登录 |  |
| `tx_462400c7` | 导出选中 |  |
| `tx_473954cb` | 接入身份 |  |
| `tx_4793ea43` | 加载 |  |
| `tx_479c40df` | 回调地址里的 code |  |
| `tx_48c0b024` | + 再加一步 |  |
| `tx_4911d772` | %1$s 已上移 |  |
| `tx_49d52c8d` | 名字和配对码是给对方看的；配对码换了以后旧码立刻失效 |  |
| `tx_4a067930` | 新建片段 |  |
| `tx_4a8edc80` | 对方的配对码 |  |
| `tx_4bece587` | 保存端口 |  |
| `tx_4c9562fe` | 本机名称 |  |
| `tx_4d4c3fd6` | 卸载模型（释放内存） |  |
| `tx_4dfe7036` | 生成 |  |
| `tx_4e40d39b` | 对端地址 |  |
| `tx_4f487d11` | 一台派活、一台接活：两边的大模型都能调工具，配对后就能把任务交给对方跑 |  |
| `tx_4f8d48ef` | 刷新状态 |  |
| `tx_4ff1e74e` | 日期 |  |
| `tx_50d4a850` | 离线 |  |
| `tx_50e84fc2` | 属性读写 |  |
| `tx_5144e2e5` | 有工具等你确认：点这里回 App 处理 |  |
| `tx_5349b266` | 跑着… |  |
| `tx_53528c9d` | 本机身份 |  |
| `tx_53ace430` | 已启用 |  |
| `tx_53d28c51` | 对外提供 A2A 接口 |  |
| `tx_54763353` | 顺便把这两样也开了，不然锁屏后任务会被系统掐掉、胶囊也浮不出来。 |  |
| `tx_552daf03` | 每天 |  |
| `tx_55dc6ec0` | 未选 |  |
| `tx_56417f31` | 下载的音频与封面都落这个目录，换机器记得先清 |  |
| `tx_56ce38d7` | 点这里打开「所有文件访问」权限；开着「数据超强加密」时换成正确的备份密钥后重启即可恢复 |  |
| `tx_5765a580` | 重装环境 |  |
| `tx_57a3a77c` | 越长越吃内存，超过模型训练上下文会自动压回 |  |
| `tx_57d21753` | 允许对面派活进来 |  |
| `tx_58378f0d` | 正文 |  |
| `tx_58823c0a` | 比如：只回代码 |  |
| `tx_58a3ff82` | 终端字号 |  |
| `tx_597f1e0f` | 重置成内置表情？ |  |
| `tx_59e9353c` | 已注入（ |  |
| `tx_5ab380bd` | ^C 打断 |  |
| `tx_5b58f2bd` | 从相册换图 |  |
| `tx_5d029e5a` | 同一 Wi-Fi 下点扫描；对方也要把「允许被发现」打开 |  |
| `tx_5d81c648` | 还没加节点。下面填一条地址就能调用其他 A2A 节点。 |  |
| `tx_5d92b9b7` | 音质档位 |  |
| `tx_5dda83bb` | 到点能不能准时，取决于「设置 → 扩展 → 定时任务」里的精确闹钟 / 电池白名单 / 通知三项权限，状态在那边看。 |  |
| `tx_5e8eb212` | 连接中… |  |
| `tx_5ec38d72` | 请稍候… |  |
| `tx_5ee6e604` | 接入身份没注入：local.properties 填 miot.client.id 重装 |  |
| `tx_60dbc35c` | 要贴给模型的原文，比如：不要解释思路，只给最终代码 |  |
| `tx_6261755b` | 还没有配对过的设备 |  |
| `tx_631cd220` | 确认删除 |  |
| `tx_639b6f4b` | 下载这个链接 |  |
| `tx_63e85df1` | 未登录 |  |
| `tx_63edd678` | 手动添加 |  |
| `tx_64a0f3cc` | 重走激活流程 |  |
| `tx_64e125eb` | 区域已切到 %1$s，重新登录一次才会用新区域的接口 |  |
| `tx_65524e55` | AI 回复里写 [e:名字] 就渲染成表情；内置的也能换成自己的图 |  |
| `tx_65bfc2f8` | 输入命令，回车执行 |  |
| `tx_68905cf3` | 在线 |  |
| `tx_689fad20` | 名字 |  |
| `tx_68c15533` | 扫描中… |  |
| `tx_695609ba` | 未配置 base_url |  |
| `tx_69b0f684` | 已停用 |  |
| `tx_69dcc11d` | 回调地址： |  |
| `tx_6c38353d` | 终端配色 |  |
| `tx_6c90deb5` | 已监听 |  |
| `tx_6d489c3b` | 定时（留空就不定时） |  |
| `tx_6d83b132` | 执行中：%1$s |  |
| `tx_6d83b7fe` | 没开协作 |  |
| `tx_6d8aba37` | 自动（测速择优） |  |
| `tx_6f1c8d30` | 能力自检 |  |
| `tx_7190c3e1` | 名字（标记里用这个） |  |
| `tx_728c67c3` | 写入成功 |  |
| `tx_73a8747c` | （大小未知） |  |
| `tx_75b4235d` | 单次 |  |
| `tx_75cbe201` | 测卡 |  |
| `tx_769d88e4` | 完成 |  |
| `tx_76a9ffa3` | 还没有片段。新建一条后可以在聊天输入框的附件面板里点它插入。 |  |
| `tx_7765b216` | 测速中… |  |
| `tx_78623eae` | 每天 |  |
| `tx_792b0724` | 登录成功，token 已落加密库 |  |
| `tx_7970c992` | 对方配对时要输这一串 |  |
| `tx_79e1bb3f` | 清空缓存 |  |
| `tx_7b9962d9` | 输入包名，如 python3 / vim |  |
| `tx_7bf54e28` | 已选 |  |
| `tx_7e33ff66` | 编辑工作流 |  |
| `tx_7eb883d0` | 已保存对端 |  |
| `tx_7fae055f` | 仍然加载 |  |
| `tx_8098e2b4` | 手机号 |  |
| `tx_80cfc33c` | 确认重置 |  |
| `tx_8174c488` | 导入 GGUF 文件 |  |
| `tx_81824cff` | 卸载 |  |
| `tx_8190cc38` | 局域网优先 |  |
| `tx_8194ea1b` | 主源 ModelScope，失败自动换 hf-mirror；断点续传，中断后点下载会接着下 |  |
| `tx_825ff4d7` | 比如：自定义 /情绪 |  |
| `tx_841c2e0d` | 复制部分内容 |  |
| `tx_84d198e1` | 直接走云端 |  |
| `tx_84fac467` | 取消下载 |  |
| `tx_857abb80` | 客厅平板 |  |
| `tx_86048b4f` | 移除 |  |
| `tx_8624e553` | 打开后本机才应答别人的扫描；关掉只影响「被发现」，自己扫别人仍然可以 |  |
| `tx_86cd35c6` | 设备数字 id |  |
| `tx_86d74002` | 保存超时 |  |
| `tx_87d6084a` | 打开热点设置 |  |
| `tx_87e4d9ef` | 稍后再说 |  |
| `tx_8982c592` | 还没有片段。到 设置 → 对话 → 提示词标签 里先建一条。 |  |
| `tx_8a67e9a7` | 这台机器没有热点设置页，去系统设置里找「个人热点」 |  |
| `tx_8b920852` | 以后想重开或重走这个流程：设置 → 权限 → 特殊权限。 |  |
| `tx_8c8c9140` | 已在浏览器打开；登录后把地址栏里的 code 复制回来 |  |
| `tx_8d4d4b42` | 发现设备 |  |
| `tx_8d92c895` | 例如：家里电脑 |  |
| `tx_8eafe666` | 探活成功才算在线；点「协作」看对面能不能接活，能接活就能把任务派过去 |  |
| `tx_8fedcfe7` | 保存工作流 |  |
| `tx_904e740d` | 协作 |  |
| `tx_91382d9c` | 清屏 |  |
| `tx_92636e8c` | 跳过 |  |
| `tx_957dc19a` | 哪一步断了在这里看结果，不用翻日志 |  |
| `tx_95b351c8` | 编辑 |  |
| `tx_96bfbadc` | 已配对设备 |  |
| `tx_96ed536e` | 起服务时 token 为空会自动生成并填上去；改端口或 token 后服务开着就直接换新的。 |  |
| `tx_96f68a9d` | 写一次 |  |
| `tx_97ab69b3` | 设备号 |  |
| `tx_98260c63` | 打开开发者工具 |  |
| `tx_9873c205` | 跑一次 |  |
| `tx_99bdc9ec` | 授权码模式：浏览器里登录，把回调地址上的 code 粘回来 |  |
| `tx_9aaf0ba9` | 换取失败：看日志 bai.mi.auth（区域 / 回调地址要和平台登记一致） |  |
| `tx_9bc4c05a` | 搜索中 |  |
| `tx_9c4020f2` | 重置 token（已配对的设备要重新配对） |  |
| `tx_9c505d1e` | %1$s cookie 已存进加密库 |  |
| `tx_9d5bf2a1` | 已安装 |  |
| `tx_9db7a84f` | 已开启 |  |
| `tx_9e1fd27b` | 热点自建 |  |
| `tx_9ed74fb4` | 访问 token（自动生成，可改） |  |
| `tx_a06cda21` | 缺 token |  |
| `tx_a0b7f94f` | 停住 |  |
| `tx_a1122f98` | 验证码已发出，等短信 |  |
| `tx_a1451e0f` | …，共 |  |
| `tx_a1faddfd` | 随便问一句 |  |
| `tx_a20ab061` | 跑一次云端清单 |  |
| `tx_a25be09d` | 保存端口并重开 |  |
| `tx_a26d1460` | 先选一个已导入的 GGUF 模型 |  |
| `tx_a2830a88` | 重装失败：看上面日志，确认网络与镜像源后重试 |  |
| `tx_a6821857` | 未监听 |  |
| `tx_a72a9ed7` | 读一次 |  |
| `tx_a75f7665` | Linux 沙箱 |  |
| `tx_a83a428f` | ● 空闲 |  |
| `tx_a87595f9` | 6 位数字 |  |
| `tx_a8f37df4` | 自定义下载链接 |  |
| `tx_a9997318` | GGUF 放在公共目录 |  |
| `tx_a9fc6f2f` | 正在 |  |
| `tx_aa76a23a` | 模型偏大，加载后可能卡顿 |  |
| `tx_aadb83b2` | 线程数 |  |
| `tx_acb7ed5c` | 还没有。上面写几步保存下来，就能一键跑或定时跑。 |  |
| `tx_ae577ece` | （已停用） |  |
| `tx_aeadd7b2` | 字符（可不填，之后换成图片） |  |
| `tx_af1f045b` | · 没开协作 |  |
| `tx_b0bf14a8` | 已有工作流 |  |
| `tx_b152d341` | 换一个 |  |
| `tx_b26eb8c0` | 已存 cookie（ |  |
| `tx_b2b2c8e5` | · 达标 |  |
| `tx_b2f2364e` | 等宽默认 |  |
| `tx_b2f28a22` | ● 运行中 |  |
| `tx_b63585d6` | 重置为内置 |  |
| `tx_b736eacc` | 两项都绿才谈得上连设备 |  |
| `tx_b768f17f` | 长按正文选择片段，松手后可复制；整条复制点右上角。 |  |
| `tx_b7f18f1e` | 模型过大，加载后手机可能卡到没法用 |  |
| `tx_b9fbdeb2` | 要写入的值 |  |
| `tx_ba2a95b6` | 先加载模型 |  |
| `tx_ba769ad1` | ← 返回 |  |
| `tx_bad2f54e` | 开启步骤 |  |
| `tx_bc083719` | 纯 CPU |  |
| `tx_bc64a057` | 当前占用 |  |
| `tx_be58e065` | 还没开：开关没打开之前，屏幕类工具会跑不通。 |  |
| `tx_bebd3740` | 量化建议 Q4_K_M：7B 约 4.4GB 内存，3B 约 2GB，1.5B 约 1.2GB。手机建议 1.5B～3B。 |  |
| `tx_bec4568c` | GPU 层数 |  |
| `tx_bef6b130` | 执行中… |  |
| `tx_bf4a564e` | 把屏幕操作开起来 |  |
| `tx_bf6a1ea5` | 文件太多了，一个包最多 %1$s 个 |  |
| `tx_bf77571e` | 设备发现 |  |
| `tx_bf8b66f3` | 接活端口 |  |
| `tx_bfe68d58` | 链接 |  |
| `tx_c054d288` | 开热点那台记得把这里也设成同一个端口；连上以后扫描不到就先看是不是被系统挡了局域网访问权限。 |  |
| `tx_c15c91c7` | AES-128-CBC / MD5 / SHA-1 自检通过 |  |
| `tx_c1d8772d` | 采样中… |  |
| `tx_c2da1104` | 凭据库解不开（旧版本的密钥对不上）：重新填一次 API Key 并保存，会自动归档旧库并重建 |  |
| `tx_c46cea79` | 查账号 |  |
| `tx_c46e3a43` | 还没有 cookie |  |
| `tx_c4a9649c` | 已装 |  |
| `tx_c5575b3f` | 保存修改 |  |
| `tx_c6a97bb0` | 同步中… |  |
| `tx_c6c9da2b` | 测试结果 |  |
| `tx_c76cfefe` | 端口 |  |
| `tx_c8c4c57f` | [不支持]当前设备是 32 位（armeabi-v7a），内置 Ubuntu 沙箱只支持 arm64 设备 |  |
| `tx_c9bf0b88` | 温度 |  |
| `tx_ca160a43` | 通道设置 |  |
| `tx_ca4ec8a5` | 没收到应答 |  |
| `tx_cadff0ad` | 打开全文，长按选择要复制的片段 |  |
| `tx_cbb46593` | 取消编辑 |  |
| `tx_cca228c7` | 未接活 |  |
| `tx_cd08d0ab` | 自动 = 核心数减 2，最多 6；核越多数值越高越费电 |  |
| `tx_cd0b9aca` | 删除选中 |  |
| `tx_cdd9c35a` | 协作不通： |  |
| `tx_cde0ad30` | 复制结果 |  |
| `tx_cded648b` | 未注入 |  |
| `tx_ce26955a` | 知道了 |  |
| `tx_ce813e67` | 提示词标签 |  |
| `tx_cefac3f1` | 本体、终端会话、执行进程分开算，1.5 秒刷新一次 |  |
| `tx_cf7ceff5` | 普通用户模式下，AI 靠无障碍服务读屏、点屏：能看清当前页的控件和坐标，也能代你点、滑、长按、输入。 |  |
| `tx_d0771a42` | 分类 |  |
| `tx_d0ee51ab` | 包管理 |  |
| `tx_d11f8934` | 这一步要做什么、在哪做、要什么格式的结果 |  |
| `tx_d1849aef` | 当前状态：已开启 |  |
| `tx_d1e4a7e9` | 不可用 |  |
| `tx_d2406fdf` | 用手机上的 GGUF，不用填 base_url 与 Key |  |
| `tx_d37a76e7` | 没扫到设备（不同网段，或对面没开发现） |  |
| `tx_d3ce40d8` | 区域 |  |
| `tx_d424955f` | · 可接活 |  |
| `tx_d5bd674d` | 发验证码 |  |
| `tx_d70c841a` | （已关） |  |
| `tx_d741c7ad` | 本地模型不用填 base_url 与 API key：聊天时直接在手机上跑选的 GGUF |  |
| `tx_d765fbf8` | 端口要两台设备一致才能互相发现；并发是同时传输的任务数上限 |  |
| `tx_d7ec2d3f` | 名称 |  |
| `tx_d82daace` | 存进台账 |  |
| `tx_d8c3355e` | 设备清单 |  |
| `tx_d8f4952f` | 云端拉一次，再扫局域网把 IP 补上；离线也能用 IP + token 直连 |  |
| `tx_da59f6c4` | 按分类自检，每加一个功能就多一条测试 |  |
| `tx_da9de6ce` | 1.0 = 关闭；复读机现象明显时调到 1.1～1.2 |  |
| `tx_dae9a428` | 启用的片段每轮都拼进系统提示；插入只影响这一次发言 |  |
| `tx_db28b874` | 各家内部 code 不一样，这里只存统一档位，调用时由平台自己映射 |  |
| `tx_db75b769` | 仅一次 |  |
| `tx_dc7f3530` | 已开始监听 |  |
| `tx_dcc25a21` | 手机本地 GGUF，不用 base_url 与 Key |  |
| `tx_de027789` | 快捷命令 |  |
| `tx_dec42aa1` | 本机服务端 |  |
| `tx_def9e98b` | 收起 |  |
| `tx_e0423a8e` | 新建表情 |  |
| `tx_e2c0dc29` | （无） |  |
| `tx_e2df88e7` | 用 code 换 token |  |
| `tx_e33ff6aa` | 配对 |  |
| `tx_e4554821` | 刚才那一步没跑通，是因为无障碍服务没开：AI 拿不到控件坐标，也点不了屏幕。 |  |
| `tx_e4b51d5c` | 运行状态 |  |
| `tx_e5210db4` | 并发改成 %1$s 路 |  |
| `tx_e5f71fc3` | 搜索 |  |
| `tx_e655a410` | 安装 |  |
| `tx_e80c310e` | 缓存 |  |
| `tx_ea0844f0` | 端口改成 %1$s，重开开关后生效 |  |
| `tx_ea4a363d` | 未开启 |  |
| `tx_eb76c062` | 短信验证码 |  |
| `tx_ebfb5648` | 目录太大，处理上限 64MB |  |
| `tx_ec361222` | 跑着呢… |  |
| `tx_ecb7e8a2` | 改了立刻生效，不用重启 |  |
| `tx_ed22b17a` | 一键拓展环境 |  |
| `tx_ed275d6f` | 开发者工具 |  |
| `tx_eea76d6e` | 面对面团队协作 |  |
| `tx_eeb83a34` | 32 位十六进制 |  |
| `tx_eedbfbcf` | 非 PTY 会话：命令输出、打断、stdin 输入都可靠；Tab 补全与方向键在需要行编辑的程序里可能只作普通字符。 |  |
| `tx_eeeb0354` | 去开启无障碍 |  |
| `tx_ef121b59` | 重新测速 |  |
| `tx_ef29d483` | 重开终端 |  |
| `tx_f02de109` | 屏幕操作 |  |
| `tx_f0bd413c` | 内置 Ubuntu（proot）· 终端直连 · 一键装开发环境 |  |
| `tx_f147798d` | A2A 1.0 接口。两个方向：本机当客户端调用其他节点，本机当服务端接收任务。 |  |
| `tx_f182d08f` | 报文加解密 |  |
| `tx_f18fd725` | 没读到（设备离线 / token 不对 / 属性号错） |  |
| `tx_f26ef914` | 下载 |  |
| `tx_f28e75cf` | 成功 |  |
| `tx_f32ae05c` | 扫局域网 |  |
| `tx_f45c4e65` | 未安装 |  |
| `tx_f4c9c9c5` | 网易云支持手机验证码登录；其它平台把浏览器里登录后的 cookie 整行粘进来，都存加密库，不落明文 |  |
| `tx_f4eec2ab` | 正在查询 apt 索引… |  |
| `tx_f6135cae` | 自己加的条目和换过的图片都会删掉，内置那套恢复原样。 |  |
| `tx_f6c58938` | 只从累计概率前 p 的词里挑，越小越稳 |  |
| `tx_f729e121` | 对端 token（没有就留空） |  |
| `tx_f73d0c19` | 失败 |  |
| `tx_f745e83a` | 先走局域网（500ms 级），不通再回落云 |  |
| `tx_f7552158` | 打开授权页 |  |
| `tx_f79de08c` | 比如：摸鱼 |  |
| `tx_f7ba9c52` | 同时只让一个平台说话：开着且排在最前的那个才接活，上移就是换主平台 |  |
| `tx_f8f0ec92` | 台账还是空的：先登录同步，或手动加一台 |  |
| `tx_f91d273b` | 未知原因 |  |
| `tx_f98a8254` | 平台优先级 |  |
| `tx_fb085f04` | 填 GGUF 直链即可（ModelScope / hf-mirror / 自己的服务器都行），文件名取链接最后一段 |  |
| `tx_fb34db95` | 对端（本机当客户端） |  |
| `tx_fbb1d2ab` | 超时（毫秒） |  |
| `tx_fc36d633` | 已备 |  |
| `tx_fc8f9040` | （外部存储不可用，已退回私有目录） |  |
| `tx_fc960862` | 连通性测试（发「测试测试」） |  |
| `tx_fd4bef54` | 诊断 |  |
| `tx_fda7a982` | 复制部分消息 |  |
| `tx_fed34fcc` | 对话里每轮允许生成的上限；纯 CPU 时 1024 以上会明显慢，长文写作再调大 |  |
| `tx_3aaccc6e` | 当前机型识别：%1$s | `%1$s` |
| `tx_5cd47992` | %1$s 天 | `%1$s` |
| `tx_6adeb861` | 长期记忆 · %1$s 条 | `%1$s` |
| `tx_8bdbcde3` | %1$s 个档位，决定滑块长度 | `%1$s` |
| `tx_8cae3683` | 档位 %1$s | `%1$s` |
| `tx_935695b1` | 已识别 %1$s 个字体文件 | `%1$s` |
| `tx_9f8beb63` | 应用 %1$s 条 | `%1$s` |
| `tx_a6f0b1dc` | %1$s 秒 | `%1$s` |
| `tx_b4d10c2d` | %1$s dp/级 | `%1$s` |
| `tx_be10d0eb` | %1$s/${rules.size} 条启用%2$s |  |
| `tx_0117ace0` | %2$s 已%1$s |  |
| `tx_08fccf53` | 节点来源：%1$s |  |
| `tx_0d011d38` | 已加载：%1$s（$desc · 训练上下文 $nctx） | `%1$s` |
| `tx_12a1e1ea` | 保留原语言：%1$s\n | `%1$s` |
| `tx_136b30f6` | 应用内命令 code=%1$s： | `%1$s` |
| `tx_1488e82c` | 扫到 %1$s 台 | `%1$s` |
| `tx_19dd9c89` | 正在监听端口 %1$s | `%1$s` |
| `tx_1d4fae26` | 择优：%1$s |  |
| `tx_1f6f6b55` | 已把旧目录里的 %1$s 个模型迁到 ${ModelHu%2$s | `%1$s`, `%2$s` |
| `tx_215a9629` | 文件数：%1$s\n | `%1$s` |
| `tx_238b0ba6` | 输出偏好长度：%1$s 字 | `%1$s` |
| `tx_2408091c` | 当前厂商是否支持 = %1$s | `%1$s` |
| `tx_2a8058ac` | 可用空间：%1$s MB\n | `%1$s` |
| `tx_2b10449e` | 占位符：%2$s\n渲染结果：%1$s\n | `%2$s`, `%1$s` |
| `tx_2c4680a8` | 命中规则：%1$s |  |
| `tx_2cf379fe` | 已删除 %1$s 个会话 | `%1$s` |
| `tx_3108ce07` | · 内存 %1$s（可用 ${human(mem.ava%2$s | `%1$s`, `%2$s` |
| `tx_354d5f73` | 保留图片：%1$s / 有效期：${Cfg.draftDays%2$s | `%1$s`, `%2$s` |
| `tx_375ef055` | 应用目录：%1$s\n | `%1$s` |
| `tx_3c1c4b90` | GPU 层数已设为 %1$s，重新加载模型后生效 | `%1$s` |
| `tx_3ee9b024` | 节点 %1$s 个，开始测速… | `%1$s` |
| `tx_415d0129` | 手动节点：%1$s |  |
| `tx_430495aa` | 可用参数 %1$s 个： | `%1$s` |
| `tx_45b8d0ba` | 请先看完说明（%1$s） | `%1$s` |
| `tx_4850f530` | 每次确认 %1$s\n禁止 ${deny.%2$s.take(12)%3$s |  |
| `tx_52280f7d` | 优化失败：%1$s | `%1$s` |
| `tx_5319bcb2` | 配对成功：%1$s |  |
| `tx_5b7aa9d5` | 拉取失败：%1$s |  |
| `tx_642e64e8` | 已删除：%1$s | `%1$s` |
| `tx_651eb991` | 完成：%2$d token / %1$d ms（约 %3$d tok/s） | `%2$d`, `%1$d`, `%3$d` |
| `tx_66a69bbf` | 正在下载 %1$s： | `%1$s` |
| `tx_67957ccd` | 确认删除 %1$s？（${hum%2$s | `%1$s`, `%2$s` |
| `tx_68e55fc5` | 可接活 %1$s | `%1$s` |
| `tx_697e775f` | 将保存为：%1$s | `%1$s` |
| `tx_69d06c37` | 第 %1$s 步 | `%1$s` |
| `tx_70bc66d5` | 启用 %2$s 条 · 共 %1$s 条 | `%2$s`, `%1$s` |
| `tx_70e28d57` | 系统：Android %1$s / SDK ${android.os.Build.VERSION.SDK_%2$s | `%1$s`, `%2$s` |
| `tx_7186f7f8` | 当前模式不可用 %1$s：${off.t%2$s |  |
| `tx_7a43344e` | %2$s → 不可用（%1$s） | `%2$s`, `%1$s` |
| `tx_7a776792` | 合计 %1$s · ${s.procs} %2$s进程，进程级分不出插件单项 | `%1$s`, `%2$s` |
| `tx_7b15b077` | 优化用配置：%1$s |  |
| `tx_803ae150` | 当前开关：think=%1$s effort=${Cfg.th%2$sng=${Cfg.modelReasoning}%3$s | `%1$s`, `%2$s`, `%3$s` |
| `tx_8164359b` | 连通性测试通过：%1$s 收到 $%2$s字（$rc token，约 $tps tok/s）\n回复摘要：${txt.take%3$s | `%1$s`, `%2$s`, `%3$s` |
| `tx_829cb2a2` | %1$s 已选 | `%1$s` |
| `tx_82a30a52` | 达标阈值：TTFB ≤ %1$s | `%1$s` |
| `tx_852246ff` | API Key 没存进加密库：%1$s | `%1$s` |
| `tx_86c68249` | 当前会话 %5$s：空=%1$s 文字=${cur.text%2$sr.images.size} 附件=${%3$s%4$s | `%5$s`, `%1$s`, `%2$s`, `%3$s`, `%4$s` |
| `tx_89bde44d` | TTFB ≤ %1$s 视为达标，达标者取最快 | `%1$s` |
| `tx_89e93f24` | 并行测速中（%1$s/${nodes.si%2$s | `%1$s`, `%2$s` |
| `tx_8d19f09c` | ✓ %1$s · 模型认出纯黑 · ${v%2$s | `%1$s`, `%2$s` |
| `tx_8d5d7f2f` | 当前最优：%1$s |  |
| `tx_92db3dc3` | 当前目录是否自动目录 = %1$s |  |
| `tx_957699dd` | ，占本机总内存 %1$s 的 ${(ratio * 100)%2$s | `%1$s`, `%2$s` |
| `tx_960ae310` | 还没有模型文件。点上面导入，或用文件管理器把 .gguf 放进 %1$s/。 | `%1$s` |
| `tx_983d58f9` | 掉帧 %1$s scrolling=${%2$s | `%1$s`, `%2$s` |
| `tx_9e349f3d` | 接口：%1$s | `%1$s` |
| `tx_9fc79d7a` | 存储空间不足：可用 %1$s，至少要留 300MB | `%1$s` |
| `tx_a33a9bb0` | 设备：%1$s | `%1$s` |
| `tx_aab79711` | 当前是否用户自选 = %1$s | `%1$s` |
| `tx_ac635e14` | 步骤（最多 %1$s 步） | `%1$s` |
| `tx_b6e53767` | 存放位置：%1$s | `%1$s` |
| `tx_b7bdcde4` | }，共 %1$s 个 |  |
| `tx_b82d7fd4` | 文件：%1$s / ${m.meta.s%2$s6 ${m.meta.sha256.take%3$s | `%1$s`, `%2$s`, `%3$s` |
| `tx_b90649bb` | 确认删除 %1$s 个 | `%1$s` |
| `tx_bf3bd82d` | 数据根：%1$s |  |
| `tx_c10778e9` | 共 %1$s 个工具\n放行 ${allow%2$sw.take(12)%3$s |  |
| `tx_c3af4af2` | 模型 %1$s 通 / 耗时 ${cost}m%2$s{body.take%3$s | `%1$s`, `{cost}`, `%2$s`, `%3$s` |
| `tx_c6d082e2` | 不可用（%1$s） | `%1$s` |
| `tx_c83a29fe` | 设备：%1$s ${android.os.Build.MODEL}\n%2$s | `%1$s`, `%2$s` |
| `tx_c8ad176b` | 草稿目录：%1$s\n | `%1$s` |
| `tx_ca7131a5` | %1$s 在线 |  |
| `tx_cb625f26` | 当前 providerId = %1$s | `%1$s` |
| `tx_cbb1ac45` | 厂商：%1$s / 模型：$model\n | `%1$s` |
| `tx_cbdacbb2` | 已导入：%1$s（${hum%2$s | `%1$s`, `%2$s` |
| `tx_cf954d3a` | 自定义方向长度：%1$s 字\n | `%1$s` |
| `tx_cfddf3ec` | · 后端 %1$s |  |
| `tx_d1977545` | 包：%1$s / ${m.meta.s%2$s6 ${m.meta.sha256.take%3$s | `%1$s`, `%2$s`, `%3$s` |
| `tx_d8f20845` | 失败：%1$s | `%1$s` |
| `tx_d9366fc9` | 内置兜底节点 %1$s 个仍可用 | `%1$s` |
| `tx_de78e522` | 档位表：%1$s |  |
| `tx_e03b4047` | default 目录存在 = %1$s | `%1$s` |
| `tx_e486eabe` | 当前会话 path() = %1$s |  |
| `tx_e7f137f0` | ✓ %1$s · ${t%2$s· ${t.reply}%3$s（基准无中文） | `%1$s`, `%2$s`, `%3$s` |
| `tx_f0c678c7` | 删除失败：%1$s | `%1$s` |
| `tx_f8e3d0b7` | 内容太长（上限 %1$s 字），先精简再优化 | `%1$s` |
| `tx_f934698e` | 所选模型 %1$s | `%1$s` |
| `tx_fe42d9b6` | GPU 层 %1$s，驱动不支持时回退 CPU | `%1$s` |
| `tx_fee8e550` | 空间不足：需要 %1$s，可用 ${human(fr%2$s | `%1$s`, `%2$s` |
| `tx_6ef19d72` | 使用自定义模型目录 |  |
| `tx_13853b5a` | 段间距 |  |
| `tx_279a3789` | 代码字号 |  |
| `tx_3d86509a` | 卡片圆角 |  |
| `tx_48f369a7` | 回复字号 |  |
| `tx_5a3701e9` | 正文字号 |  |
| `tx_6ca4489d` | 行距 |  |
| `tx_713fd45a` | 折射强度 |  |
| `tx_b76fe1f2` | 左右内边距 |  |
| `tx_c73258a2` | 悬浮窗高度 |  |
| `tx_cae01fea` | 悬浮窗宽度 |  |
| `tx_cd758e7e` | 列表缩进 |  |
| `tx_d73f1ed6` | 高光强度 |  |
| `tx_e013ea26` | 整窗透明度 |  |
| `tx_fa5d97dd` | 卡片不透明度 |  |
| `tx_fd5f796f` | 乳白遮罩 |  |
| `tx_06e12adc` | 输出回调不可用（release 混淆），请升级 APK |  |
| `tx_0cac8c4c` | 链接要以 http:// 或 https:// 开头 |  |
| `tx_159a3a80` | 更新镜像 |  |
| `tx_2111ccbb` | 已取消 |  |
| `tx_2acb7b31` | 工作区模式 |  |
| `tx_2d455ce5` | 下载中 |  |
| `tx_2dc1a7bf` | ● 环境已就绪 |  |
| `tx_34b2bda9` | ● 32 位设备不支持内置 Ubuntu（仅 arm64） |  |
| `tx_38ce27d8` | 下一步 |  |
| `tx_4649c53d` | 有高权限，可一键激活 |  |
| `tx_4885f20e` | [包名不合法]只允许字母、数字与 . - + _ |  |
| `tx_4b72c2b7` | 0（纯 CPU） |  |
| `tx_5614002d` | 草稿存储 |  |
| `tx_5c362d71` | 原生搜索注入 |  |
| `tx_6e081357` | 思考规则 |  |
| `tx_73500eb7` | 跳过 · |  |
| `tx_76d88dfc` | 提示超出上下文 |  |
| `tx_7e50d092` | 工具权限 |  |
| `tx_9719fec8` | 已下载 |  |
| `tx_a46ee2bc` | [先装 Ubuntu 环境]点上面「安装环境」 |  |
| `tx_ac6913a4` | 无应答 |  |
| `tx_af0a9b8b` | ● 环境已装，终端待连接 |  |
| `tx_b52f2284` | 测试对话 |  |
| `tx_b967fdef` | 设备信息 |  |
| `tx_bd5451bc` | 镜像清单 |  |
| `tx_c4952839` | 花括号参数 |  |
| `tx_c5d9c84c` | 环境自检 |  |
| `tx_cb201444` | 一键卸载重装 |  |
| `tx_e22c257e` | 镜像测速 |  |
| `tx_ecfc4318` | 命令挂载 |  |
| `tx_efcc3f48` | 技能 @ 解析 |  |
| `tx_f348d6c3` | 聊天记录检索 |  |
| `tx_f47f7cb9` | 99（全部层） |  |
| `tx_f65125e4` | 记忆整理 |  |
| `tx_fc7d3267` | 未探活 |  |
| `tx_9f3c1a7e` | 提示词种子 |  |
| `ms_proto` | 接口协议 |  |
| `ms_proto_sub` | 部分服务商已停用 Chat Completions（报 chat_completions_disabled），需切到 Responses API。按每条配置独立保存 |  |
| `tx_2b7d4e10` | 接口协议 |  |
| `tx_star_page` | 收藏夹 |  |
| `tx_star_page_sub` | 收藏的会话与消息 |  |
| `dh_plug_title` | 插件 |  |
| `dh_plug_sub` | DeepSeek Harness 扩展 |  |
| `dh_back` | 返回 |  |
| `dh_cancel` | 取消 |  |
| `dh_need_restart` | 已有改动，重启 DeepSeek Harness 内核后生效（设置 → 扩展 → DeepSeek Harness 引擎） |  |
| `dh_confirm_install_title` | 确认安装 %1$s？ | `%1$s` |
| `dh_confirm_install_body` | 将执行：dsh plugin --profile sdk add -w %1$s\n插件是任意 node 代码，装进来就等于把它的能力交给 DeepSeek Harness 进程。安装失败会自动回滚。 | `%1$s` |
| `dh_confirm_install_ok` | 确认安装 |  |
| `dh_search_npm` | 搜索 npm（keywords:dsh-plugin） |  |
| `dh_search` | 搜索 |  |
| `dh_search_failed` | 搜索失败 |  |
| `dh_searching` | 搜索中… |  |
| `dh_results_count` | %1$d 个结果 | `%1$d` |
| `dh_market_url` | Market index URL（DeepSeek Harness format 1，一行一个） |  |
| `dh_read_index` | 读取索引 |  |
| `dh_index_required` | 先填至少一个索引地址 |  |
| `dh_index_hint` | 官方不提供默认索引，只能自己填（插件市场 README 原文） |  |
| `dh_install` | 安装 |  |
| `dh_install_with_ver` | 装 %1$s | `%1$s` |
| `dh_create_desc` | 生成一个本地骨架插件（package.json + cordis.patch.yml + index.js），并立刻装进 sdk profile。\n骨架默认什么都不做：工具注册要用 @deepseek-ai/dsh-tools（DeepSeek Harness 内部包，npm 上没有），所以不生成跑不起来的假工具。 |  |
| `dh_create_id` | 插件 id（loader 行 id，字母数字点横线） |  |
| `dh_create_title` | 展示名（写进 description） |  |
| `dh_create_pkg` | 包名（小写 npm 名，可留空自动生成） |  |
| `dh_create_confirm_title` | 确认创建并安装？ |  |
| `dh_create_confirm_body` | 会在 /root/.dsh/local-plugins/%1$s 下写 3 个文件，并用 file: 依赖装进 sdk profile。安装失败会回滚依赖，文件保留（可手动删）。 | `%1$s` |
| `dh_create_confirm_ok` | 确认创建 |  |
| `dh_busy` | 处理中… |  |
| `dh_create_btn` | 创建并安装 |  |
| `dh_log` | 日志 |  |
| `dh_clear` | 清空 |  |
| `dh_install_failed` | 安装失败 |  |
| `dh_done` | 已完成 |  |
| `dh_installing` | 正在安装… |  |
| `dh_ended` | 已结束 |  |
| `dh_reading` | 读取中… |  |
| `dh_not_started` | 未启动 |  |
| `dh_kind_tool` | 工具 |  |
| `dh_kind_skill` | 技能 |  |
| `dh_kind_web` | 联网 |  |
| `dh_kind_cmd` | 斜杠命令 |  |
| `dh_kind_office` | 办公 |  |
| `dh_kind_agent` | Agent 与子代理 |  |
| `dh_kind_core` | 内部服务 |  |
| `dh_plugins_title` | DeepSeek Harness 插件 |  |
| `dh_plugins_sub` | 本机真实插件（profile: %1$s） | `%1$s` |
| `dh_plugins_count` | 共 %1$d 项，启用 %2$d 项 | `%1$d`, `%2$d` |
| `dh_plugins_not_init` | DeepSeek Harness 还没初始化过：先在开发者工具里跑一次「DeepSeek Harness SDK 自检」 |  |
| `dh_init_failed` | 初始化失败 |  |
| `dh_init_done` | 初始化完成，插件列表已刷新 |  |
| `dh_init_running` | 初始化中，请保持前台 |  |
| `dh_init_btn` | 一键初始化 |  |
| `dh_init_body` | 初始化会装好 pnpm、DeepSeek Harness 本体与 sdk profile，全程联网，首次可能几分钟。装好后这里就是插件列表。 |  |
| `dh_init_title` | DeepSeek Harness 还没初始化 |  |
| `dh_need_restart_short` | 已有改动，重启内核后生效 |  |
| `dh_core_state` | 内核状态：%1$s | `%1$s` |
| `dh_core_running` | 运行中 |  |
| `dh_refresh` | 刷新 |  |
| `dh_restart_core` | 重启 DeepSeek Harness 内核以生效 |  |
| `dh_show_core` | 显示内部服务 |  |
| `dh_show_core_sub` | session / storage / otel 这类支撑行，一般不用动 |  |
| `dh_kind_count` | %1$d / %2$d 启用 | `%1$d`, `%2$d` |
| `dh_cond_prefix` | 按条件： |  |
| `dh_read_list_failed` | 读取插件清单失败 |  |
| `dh_write_failed` | 写入失败 |  |
| `dh_state_starting` | 启动中…（首次会自举 Node 24 并安装 DeepSeek Harness，可能需要几分钟） |  |
| `dh_state_running` | 运行中 · %1$s | `%1$s` |
| `dh_state_stopped` | 已停止 |  |
| `dh_state_start_failed` | 启动失败：%1$s | `%1$s` |
| `dh_state_entry` | 入口：%1$s | `%1$s` |
| `dh_page_load_failed` | 页面加载失败：%1$s | `%1$s` |
| `dh_loading` | 正在加载 dsh 页面… |  |
| `dh_start_failed_title` | dsh 没能启动 |  |
| `dh_not_started_title` | dsh 未运行 |  |
| `dh_page_script_error` | 页面脚本报错：%1$s | `%1$s` |
| `dh_unknown_reason` | 未知原因 |  |
| `dh_log_empty` | 还没有日志：%1$s 为空 | `%1$s` |
| `dh_log_read_failed` | 读取日志失败：%1$s | `%1$s` |
| `dh_back_arrow` | ← 返回 |  |
| `dh_running` | DeepSeek Harness 运行中 |  |
| `dh_not_running` | DeepSeek Harness 未运行 |  |
| `dh_start` | 启动 |  |
| `dh_stop` | 停止 |  |
| `dh_starting` | 启动中 |  |
| `dh_log_repo` | 日志仓 · 加载 %1$d%% | `%1$d` |
| `dh_reload` | 重载 |  |
| `dh_fit` | 撑满 |  |
| `dh_sample` | 抓样 |  |
| `dh_copy` | 复制 |  |
| `dh_engine_title` | DeepSeek Harness 引擎 |  |
| `dh_engine_sub` | 无界面运行时：工具 / 技能直接进我们自己的对话 |  |
| `dh_engine_desc` | 点下面的按钮进入 DeepSeek Harness 全屏界面。插件的安装、开关在抽屉的「插件」页里。 |  |
| `dh_engine_open` | 打开 DeepSeek Harness |  |
| `dh_engine_toggle` | 让对话跑在 DeepSeek Harness 引擎上 |  |
| `dh_engine_on` | 已开启：聊天里的每一轮都交给 DeepSeek Harness 的 agent 循环，装好的插件工具全部可用（我们自己的记忆 / 工作流 / 米家等工具不参与） |  |
| `dh_engine_off` | 已关闭：聊天走 Baicodex 自有循环，插件工具不参与 |  |
| `dh_chat_badge` | DeepSeek Harness 引擎 · 插件工具参与 |  |
| `dh_dev_selftest` | DeepSeek Harness 自检 |  |
| `dh_dev_sdk_selftest` | DeepSeek Harness SDK 自检 |  |
| `dh_dev_page` | DeepSeek Harness 测试页 |  |
| `dh_dev_back_to_items` | 返回测试项 |  |
| `dh_create_title_ph` | 我的工具 |  |
| `dh_cap_hint` | 这一行默认是否启用由 DeepSeek Harness 按平台判断，手动开关会覆盖它。 |  |
| `dh_prev` | 上一页 |  |
| `dh_next` | 下一页 |  |
| `se_card_style` | 聊天卡片样式 |  |
| `se_card_style_split` | 分式 |  |
| `se_card_style_split_d` | 每条消息一个气泡，用户靠右、AI 靠左 |  |
| `se_card_style_none` | 不使用聊天卡片 |  |
| `se_card_style_none_d` | 消息与工具调用不显示卡片背景，内容贴边排列；头像按头像开关显示 |  |
| `se_card_style_whole` | 整体式 |  |
| `se_card_style_whole_d` | 一轮对话（你的话 + 本轮所有回复、工具、附件、统计）收进同一张卡，点头部折叠收起 |  |
| `se_card_style_note` | 整体式下统计行、分支切换、附件与错误按钮都排在卡片内部底部 |  |
| `cs_card_round` | 这一轮 |  |
| `cs_card_img` | [图片] |  |
| `cs_card_file` | [附件] |  |
| `cs_card_n` | %1$d 条 | `%1$d` |
| `perm_all_t` | 全局权限开关 |  |
| `perm_all_d` | 此设置作为主控制，可以覆盖单个工具权限。 |  |
| `perm_all_allow` | 允许 |  |
| `perm_all_ask` | 询问 |  |
| `perm_all_deny` | 禁止 |  |
| `perm_all_over` | 已被全局主控覆盖为「%1$s」 | `%1$s` |
| `tx_5c1e0a71` | 已开启：请求会带 temperature / top_p / top_k |  |
| `tx_5c1e0a72` | 已关闭：这三个参数一律不下发（不认它们的厂商会直接 400） |  |
| `tx_5c1e0a73` | 已开启：请求会带 presence / frequency / repeat penalty |  |
| `tx_5c1e0a74` | 已关闭：这几类惩罚参数一律不下发（不认它们的厂商会直接 400） |  |
| `tx_5c1e0a75` | 本条配置已关闭「创造性参数」：下面 temperature / top_p / top_k 的取值只保存，不会下发 |  |
| `tx_5c1e0a76` | 本条配置已关闭「重复控制参数」：下面这几项只保存，不会下发 |  |
| `tx_icon_title` | 应用图标 |  |
| `tx_icon_sub` | 自定义桌面快捷方式图标 |  |
| `tx_icon_tip` | 从相册选一张图，会在桌面新建一个带该图标的快捷方式 |  |
| `tx_icon_pick` | 从相册选图 |  |
| `tx_icon_note` | 选完立即创建，桌面会弹「添加」确认 |  |
| `tx_icon_decodefail` | 这张图读不出来，换一张试试 |  |
| `tx_icon_unsupported` | 当前桌面不支持自定义图标快捷方式 |  |
| `tx_pic_view` | 查看 |  |
| `tx_pic_locate` | 路径 |  |
| `tx_pic_open` | 打开 |  |
| `tx_pic_copied` | 已复制图片路径 |  |
| `tx_pic_openfail` | 没有能打开这个文件的应用 |  |
| `tx_walltint_t` | 壁纸取色 |  |
| `tx_walltint_on` | 已开启：颜色跟随背景图 |  |
| `tx_walltint_off` | 已关闭：使用预设色系 |  |
| `tx_walltint_tip` | 已跟随背景图取色，手动色系暂不可选；换背景图会自动重新取色 |  |
| `tx_walltint_fail` | 这张背景图取不到主色，已切换回预设色系 |  |
| `vb_title` | Vbai 账号 |  |
| `vb_sub` | 设备码授权：全程不需要任何密钥，身份由你亲自在浏览器登录证明。Key 只存本机加密库，界面上只回显掩码。 |  |
| `vb_logged` | 已登录 |  |
| `vb_authorized` | 已授权 |  |
| `vb_plan` | %1$s 套餐 | `%1$s` |
| `vb_balance` | 余额 ¥%1$s | `%1$s` |
| `vb_key` | Key %1$s（基准无中文） | `%1$s` |
| `vb_fill_model` | 填入当前模型配置 |  |
| `vb_filled` | 已填入 base_url 与 API Key（%1$s） | `%1$s` |
| `vb_no_key` | 没有可用的 Key，请重新登录 |  |
| `vb_relogin` | 重新登录 |  |
| `vb_logout` | 退出 |  |
| `vb_logout_done` | 已退出（平台侧 Key 仍保留，换设备登录会拿到同一个 Key） |  |
| `vb_code_left` | 登录码 %1$ds 后过期 | `%1$d` |
| `vb_reopen` | 再次打开授权页 |  |
| `vb_copy_code` | 复制登录码 |  |
| `vb_cancel` | 取消 |  |
| `vb_copied` | 授权链接已复制 |  |
| `vb_step1` | ① 点击下方按钮领取登录码 |  |
| `vb_step2` | ② 浏览器里登录 Vbai 并点「确认授权」 |  |
| `vb_step3` | ③ 回到应用自动完成，无需复制粘贴 |  |
| `vb_start` | 开始登录 |  |
| `vb_note` | 说明：同一账号的 Key 全平台唯一，本应用不保存任何 app_secret；轮询间隔 2 秒，登录码 5 分钟内有效。 |  |
| `vb_inline_on` | Vbai 已登录 |  |
| `vb_inline_login` | Vbai 一键登录 |  |
| `vb_logging` | 正在登录… |  |
| `vb_inline_hint` | 点一下自动打开浏览器授权，Key 只存本机加密库 |  |
| `vb_fill_key` | 填入 Key |  |
| `vb_filled_key` | 已填入 base_url 与 API Key |  |
| `vb_cancel_login` | 取消登录 |  |
| `vb_oneclick` | 一键登录 |  |
| `vb_login_ok` | 登录成功，点「填入 Key」写进表单 |  |
| `vb_ask_title` | 是否使用开发者创立的中转站？ |  |
| `vb_ask_body` | Vbai 中转站由开发者自建：一个 Key 就能用多家模型，登录即用，不用逐家申请。 |  |
| `vb_ask_no` | 否，我自己填 |  |
| `vb_ask_yes` | 是，先看看 |  |
| `vb_name` | Vbai 中转站 |  |
| `vb_intro_1` | · 登录即用：设备码授权，不用自己找 Key |  |
| `vb_intro_2` | · 统一计费：套餐与余额在「Vbai 账号」卡里直接看 |  |
| `vb_intro_3` | · 兼容 OpenAI：base_url 就是 https://ai.baiccb.cn/v1，随时能切回别家 |  |
| `vb_cur_key` | 当前 Key |  |
| `vb_not_login` | 未登录 |  |
| `vb_go` | 已登录，继续 |  |
| `vb_login_btn` | 登录账号 |  |
| `vb_open_site` | 打开官网 |  |
| `vb_ok` | 登录成功 |  |
| `vb_no_browser` | 没有可用的浏览器 |  |
| `vb_saved` | 已新建配置：%1$s | `%1$s` |
| `vb_rec_title` | 推荐使用 Vbai 中转站 · 一键接入 |  |
| `vb_rec_body` | 开发者自建中转，一个 Key 走多家模型；登录即用，也可以随时换回自己的 Key。 |  |
| `vb_rec_btn` | 了解并登录 |  |
| `vb_s_starting` | 正在申请登录码… |  |
| `vb_s_nocode` | 平台没有返回登录码 |  |
| `vb_s_wait` | 已打开浏览器，请登录并在网页上点「确认授权」 |  |
| `vb_s_retry` | 网络不稳，正在重试…（剩余 %1$ds） | `%1$d` |
| `vb_s_ok` | 登录成功 |  |
| `vb_s_expired` | 登录码已过期，请重新发起登录 |  |
| `vb_s_waiting` | 等待授权…（剩余 %1$ds） | `%1$d` |
| `vb_s_fail` | 登录失败 |  |
| `vb_s_cancel` | 已取消 |  |
| `vb_s_guard` | 刚申请过，请稍等 %1$d 秒再试 | `%1$d` |
| `vb_s_429` | 请求太频繁，请稍后再试 |  |
| `vb_s_410` | 登录码已作废，请重新发起 |  |
| `vb_s_http` | 网络异常（HTTP %1$d） | `%1$d` |
| `vb_s_failhttp` | 请求失败（HTTP %1$d） | `%1$d` |
| `vb_s_net` | 网络异常：%1$s | `%1$s` |
| `md_math_title` | 数学公式渲染引擎 |  |
| `md_math_desc` | 识别 $…$ 与 \\(…\\) 行内公式、$$…$$ 与 \\[…\\] 块级公式，把 LaTeX 排成看得懂的公式 |  |
| `md_math_katex` | KaTeX（基准无中文） |  |
| `md_math_katex_sub` | 推荐：WebView 渲染，还原度最高，支持的命令最全 |  |
| `md_math_jlatex` | JLaTeXMath（基准无中文） |  |
| `md_math_jlatex_sub` | 原生位图渲染：快、省内存，个别冷门命令不支持 |  |
| `md_math_off` | 关闭 |  |
| `md_math_off_sub` | 不解析公式，原样显示 LaTeX 源码 |  |
| `md_mm_title` | 思维导图渲染 |  |
| `md_mm_desc` | 识别 '''mindmap 围栏代码块：# 表示层级、- 表示节点，直接在气泡里画出可折叠的导图 |  |
| `md_mm_font` | 节点字号 |  |
| `md_mm_gapx` | 同层横向间距 |  |
| `md_mm_gapy` | 层间纵向间距 |  |
| `md_mm_pad` | 节点内边距 |  |
| `md_mm_radius` | 节点圆角 |  |
| `md_mm_maxh` | 内联最大高度 |  |
| `md_mm_maxh_sub` | 超过这个高度自动切成全屏查看，避免长导图把聊天列表撑爆 |  |
| `md_mm_link_title` | 连线样式 |  |
| `md_mm_link_line` | 直线 |  |
| `md_mm_link_line_sub` | 父子节点中心直连，视觉噪音最小 |  |
| `md_mm_link_step` | 折线 |  |
| `md_mm_link_step_sub` | 横平竖直的正交拐角，层级关系最清楚 |  |
| `md_mm_link_curve` | 曲线 |  |
| `md_mm_link_curve_sub` | 推荐：贝塞尔平滑过渡，最接近主流导图工具 |  |
| `md_mm_layout_title` | 布局方向 |  |
| `md_mm_layout_tree` | 树形 |  |
| `md_mm_layout_tree_sub` | 根在上、子节点向下铺开，适合窄屏竖向阅读 |  |
| `md_mm_layout_lr` | 横向 |  |
| `md_mm_layout_lr_sub` | 根在左、子节点向右展开，适合层级少但分支多的内容 |  |
| `think_no_level` | 当前模型未提供推理强度档位（可在 模型配置 → 思考档位 里声明） |  |
| `se_tool_to` | 工具执行超时 |  |
| `se_tool_to_off` | 不限 |  |
| `se_tool_to_sec` | %1$d 秒 | `%1$d` |
| `se_tool_follow_ai` | 优先跟随 AI参数 |  |
| `se_tool_follow_ai_sub` | 开启后，AI 调用时自带超时就用它的，没带再用上面的默认值；选「不限」时永远跟随 AI。 |  |
| `se_tool_stamp` | 工具结果附加 |  |
| `se_tool_stamp_note` | 在每条真实工具结果末尾补一行元信息，让 AI 知道刚才耗了多久、当时剩多少电 |  |
| `se_tool_stamp_time` | 附加耗时 |  |
| `se_tool_stamp_time_sub` | 写入这次调用的实测耗时 |  |
| `se_tool_stamp_batt` | 附加电量 |  |
| `se_tool_stamp_batt_sub` | 写入调用时的电量百分比与充电状态 |  |
| `se_tool_to_note` | 到点仍未返回就判本次调用失败并放弃等待，避免一个卡死的工具把整轮对话拖住。写大文件、跑长脚本偶尔会超，按需调大。 |  |
| `se_min_t` | 极简外观 |  |
| `se_min_bar` | 极简标题栏 |  |
| `se_min_bar_d` | 参考了国外大厂的简约设计，开启后拥有更通透的体验，但操作可能需要适应：顶栏变透明并去掉副标题与角色胶囊，预算环移到输入框三条杠左边，工作区入口移到侧边栏抽屉 |  |
| `se_min_input` | 简约输入框 |  |
| `se_min_input_d` | 去掉「思考」「最大」两个按钮，五个运行模式收进模型面板，语音改成发送键旁的圆形键，输入框改为透明胶囊 |  |
| `se_min_note` | 各开关互相独立，可分别开启；改动立即生效，无需重启 |  |
| `se_min_home` | 极简开屏页 |  |
| `se_min_home_d` | 开启后新会话只保留居中标题，不显示打字机引导语与能力卡 |  |
| `cs_home_1a` | 欢迎回来 |  |
| `cs_home_1b` | 今天需要做些什么？ |  |
| `cs_home_2a` | 今天还好吗 |  |
| `cs_home_2b` | 需要做些什么？ |  |
| `cs_home_3a` | 很高兴再次见到你 |  |
| `cs_home_3b` | 有需要我帮助的吗？ |  |
| `cs_home_4a` | 又见面了 |  |
| `cs_home_4b` | 今天想聊点什么？ |  |
| `cs_home_5a` | 在的 |  |
| `cs_home_5b` | 有什么要交给我？ |  |
| `new_ui_conversation_stop_and_delete` | Stop task and delete（基准无中文） |  |
| `new_ui_conversation_stop_and_delete_message` | The task in this conversation will stop first. The conversation will be deleted after its results are saved.（基准无中文） |  |
| `new_ui_conversation_delete_save_failed` | Could not save or confirm the task results. The conversation has not been deleted.（基准无中文） |  |
| `new_ui_run_waiting_for_gui` | Waiting for phone control（基准无中文） |  |
| `new_ui_run_gui_user_paused` | User has control（基准无中文） |  |
| `new_ui_tool_release_gui` | Release phone control（基准无中文） |  |
| `new_ui_tool_release_gui_description` | Finish the current phone interaction and hand control to waiting tasks.（基准无中文） |  |
| `new_ui_tool_present_to_user` | Present to main screen（基准无中文） |  |
| `new_ui_tool_present_to_user_description` | Seamlessly hand off the prepared virtual display page to the physical main screen.（基准无中文） |  |
| `new_ui_settings_virtual_display_title` | Background virtual display（基准无中文） |  |
| `new_ui_overlay_virtual_canvas_auto` | Background canvas（基准无中文） |  |
| `new_ui_overlay_virtual_canvas_takeover` | Manual control（基准无中文） |  |
| `new_ui_overlay_virtual_takeover` | Take over（基准无中文） |  |
| `new_ui_overlay_virtual_continue` | Continue（基准无中文） |  |
| `new_ui_overlay_virtual_fullscreen` | Fullscreen（基准无中文） |  |
| `new_ui_overlay_virtual_collapse` | Collapse stage（基准无中文） |  |
| `new_ui_overlay_result_open_virtual_app` | Open screen（基准无中文） |  |
| `new_ui_permission_local_network_title` | Local network access（基准无中文） |  |
| `new_ui_permission_local_network_summary` | Allow models, MCP, the built-in browser and terminals to access your local network when needed. Internet access remains available without this permission.（基准无中文） |  |
| `new_ui_permission_local_network_denied` | Local network access was not granted. You can allow Nearby devices in the system app permission settings when you need a local service. Internet access remains available.（基准无中文） |  |
| `new_ui_permission_local_network_settings_unavailable` | Could not open settings. Open Baicodex’s app permissions in system settings to allow Nearby devices.（基准无中文） |  |
| `new_ui_settings_language` | Language（基准无中文） |  |
| `new_ui_settings_language_system` | Follow system（基准无中文） |  |
| `new_ui_app_name` | Baicodex（基准无中文） |  |
| `new_ui_xposed_description` | A system-level AI agent that enables Gemini and Circle to Search, and integrates browser, terminal, and device tools.（基准无中文） |  |
| `new_ui_agent_accessibility_label` | Baicodex Agent（基准无中文） |  |
| `new_ui_agent_accessibility_description` | Read screen content and perform taps, swipes, text input, and other actions to help the agent complete tasks.（基准无中文） |  |
| `new_ui_notification_history_service_label` | Baicodex notification history（基准无中文） |  |
| `new_ui_voice_interaction_service_label` | Baicodex（基准无中文） |  |
| `new_ui_recognition_service_label` | Baicodex speech recognition（基准无中文） |  |
| `new_ui_action_back` | Back（基准无中文） |  |
| `new_ui_action_cancel` | Cancel（基准无中文） |  |
| `new_ui_action_confirm` | Confirm（基准无中文） |  |
| `new_ui_action_close` | Close（基准无中文） |  |
| `new_ui_action_delete` | Delete（基准无中文） |  |
| `new_ui_action_save` | Save（基准无中文） |  |
| `new_ui_action_retry` | Retry（基准无中文） |  |
| `new_ui_action_continue` | Continue（基准无中文） |  |
| `new_ui_action_stop` | Stop（基准无中文） |  |
| `new_ui_action_edit` | Edit（基准无中文） |  |
| `new_ui_action_pin_conversation` | Pin（基准无中文） |  |
| `new_ui_action_unpin_conversation` | Unpin（基准无中文） |  |
| `new_ui_action_rename` | Rename（基准无中文） |  |
| `new_ui_action_export` | Export（基准无中文） |  |
| `new_ui_action_done` | Done（基准无中文） |  |
| `new_ui_action_add` | Add（基准无中文） |  |
| `new_ui_action_remove` | Remove（基准无中文） |  |
| `new_ui_action_open` | Open（基准无中文） |  |
| `new_ui_action_install` | Install（基准无中文） |  |
| `new_ui_action_import` | Import（基准无中文） |  |
| `new_ui_action_reinstall` | Reinstall（基准无中文） |  |
| `new_ui_action_regenerate` | Regenerate（基准无中文） |  |
| `new_ui_action_settings` | Settings（基准无中文） |  |
| `new_ui_action_new_conversation` | New conversation（基准无中文） |  |
| `new_ui_action_conversation_history` | Conversation history（基准无中文） |  |
| `new_ui_action_more` | More options（基准无中文） |  |
| `new_ui_action_open_terminal` | Open terminal（基准无中文） |  |
| `new_ui_action_open_browser` | Open browser（基准无中文） |  |
| `new_ui_route_tools` | Tools（基准无中文） |  |
| `new_ui_route_skills` | Skills（不翻译）（基准无中文） |  |
| `new_ui_route_permissions` | Permissions（基准无中文） |  |
| `new_ui_route_system_enhancements` | System enhancements（基准无中文） |  |
| `new_ui_route_settings` | Settings（基准无中文） |  |
| `new_ui_route_memory` | Memory（基准无中文） |  |
| `new_ui_route_linux_environment` | Linux environment（基准无中文） |  |
| `new_ui_route_terminal` | Terminal（基准无中文） |  |
| `new_ui_terminal_input_hint` | Enter a command（基准无中文） |  |
| `new_ui_terminal_input_running_hint` | Send input to the running command（基准无中文） |  |
| `new_ui_terminal_send` | Send（基准无中文） |  |
| `new_ui_terminal_stop` | Stop（基准无中文） |  |
| `new_ui_terminal_empty_hint` | Persistent shell session. Working directory and environment carry over between commands.（基准无中文） |  |
| `new_ui_terminal_copy_command` | Copy command（基准无中文） |  |
| `new_ui_terminal_copy_output` | Copy output（基准无中文） |  |
| `new_ui_terminal_reinput` | Reuse command（基准无中文） |  |
| `new_ui_terminal_session_restarted` | Session ended; reconnected（基准无中文） |  |
| `new_ui_terminal_session_closed` | Session exited（基准无中文） |  |
| `new_ui_terminal_reconnect` | Reconnect（基准无中文） |  |
| `new_ui_terminal_console_mode` | Console mode（基准无中文） |  |
| `new_ui_terminal_block_mode` | Simple mode（基准无中文） |  |
| `new_ui_terminal_key_paste` | Paste（基准无中文） |  |
| `new_ui_terminal_keyboard_show` | Show keyboard（基准无中文） |  |
| `new_ui_terminal_keyboard_hide` | Hide keyboard（基准无中文） |  |
| `new_ui_terminal_key_left` | Left（基准无中文） |  |
| `new_ui_terminal_key_up` | Up（基准无中文） |  |
| `new_ui_terminal_key_down` | Down（基准无中文） |  |
| `new_ui_terminal_key_right` | Right（基准无中文） |  |
| `new_ui_terminal_key_enter` | Enter（基准无中文） |  |
| `new_ui_terminal_interrupted` | Stopped（基准无中文） |  |
| `new_ui_terminal_env_switched` | Switched to %1$s（基准无中文） | `%1$s` |
| `new_ui_terminal_exit_code` | Exit code %1$d（基准无中文） | `%1$d` |
| `new_ui_terminal_running` | Running…（基准无中文） |  |
| `new_ui_terminal_output_truncated` | Output too long; truncated（基准无中文） |  |
| `new_ui_terminal_linux_not_ready` | Linux environment is not installed yet（基准无中文） |  |
| `new_ui_terminal_open_environment` | Install now（基准无中文） |  |
| `new_ui_terminal_daemon_tasks` | Background tasks（基准无中文） |  |
| `new_ui_terminal_daemon_empty` | No background tasks（基准无中文） |  |
| `new_ui_terminal_daemon_running` | Running（基准无中文） |  |
| `new_ui_terminal_daemon_exited` | Exited（基准无中文） |  |
| `new_ui_terminal_daemon_view_logs` | Logs（基准无中文） |  |
| `new_ui_terminal_daemon_hide_logs` | Hide logs（基准无中文） |  |
| `new_ui_terminal_daemon_logs_empty` | No log output yet（基准无中文） |  |
| `new_ui_terminal_sessions` | Sessions（基准无中文） |  |
| `new_ui_terminal_session_empty` | No sessions yet（基准无中文） |  |
| `new_ui_terminal_new_session` | New session（基准无中文） |  |
| `new_ui_terminal_restart_session` | Restart（基准无中文） |  |
| `new_ui_terminal_close_session` | Close（基准无中文） |  |
| `new_ui_terminal_session_current` | Current（基准无中文） |  |
| `new_ui_terminal_session_idle` | Idle（基准无中文） |  |
| `new_ui_terminal_session_exited` | Exited（基准无中文） |  |
| `new_ui_route_shared_folders` | Shared folders（基准无中文） |  |
| `new_ui_shared_folders_title` | Shared folders（基准无中文） |  |
| `new_ui_shared_folders_entry_title` | Shared folders（基准无中文） |  |
| `new_ui_shared_folders_entry_summary` | Mount Android directories at /workspace/mounts/ in the Linux environment（基准无中文） |  |
| `new_ui_shared_folders_empty` | No shared folders yet（基准无中文） |  |
| `new_ui_shared_folders_add` | Add shared folder（基准无中文） |  |
| `new_ui_shared_folders_mount_point` | Mount point: %1$s（基准无中文） | `%1$s` |
| `new_ui_shared_folders_source_missing` | Source directory missing（基准无中文） |  |
| `new_ui_shared_folders_remove_title` | Remove shared folder（基准无中文） |  |
| `new_ui_shared_folders_remove_message` | Remove “%1$s” (%2$s)? Files in the source directory are not deleted.（基准无中文） | `%1$s`, `%2$s` |
| `new_ui_shared_folders_picker_title` | Add shared folder（基准无中文） |  |
| `new_ui_shared_folders_path_label` | Directory（基准无中文） |  |
| `new_ui_shared_folders_name_label` | Mount name（基准无中文） |  |
| `new_ui_shared_folders_selected_source` | Mount: %1$s（基准无中文） | `%1$s` |
| `new_ui_shared_folders_browse_unavailable` | Cannot open this directory（基准无中文） |  |
| `new_ui_shared_folders_error_path_invalid` | Invalid directory path（基准无中文） |  |
| `new_ui_shared_folders_error_path_forbidden` | This directory cannot be shared（基准无中文） |  |
| `new_ui_shared_folders_error_path_duplicate` | This directory is already shared（基准无中文） |  |
| `new_ui_shared_folders_error_name_invalid` | Use 1–48 letters, digits, dots, underscores or hyphens（基准无中文） |  |
| `new_ui_shared_folders_error_name_duplicate` | Name already in use（基准无中文） |  |
| `new_ui_shared_folders_error_limit` | Up to %1$d shared folders（基准无中文） | `%1$d` |
| `new_ui_shared_folders_error_save` | Failed to save. Please try again（基准无中文） |  |
| `new_ui_shared_folders_footer` | Shared folders are mounted when a new Linux terminal session starts; changes apply to the next command or session. Emulated storage such as /sdcard does not support permission changes inside Linux.（基准无中文） |  |
| `new_ui_route_linux_files` | Linux files（基准无中文） |  |
| `new_ui_linux_files_title` | Linux files（基准无中文） |  |
| `new_ui_linux_files_entry_title` | File browser（基准无中文） |  |
| `new_ui_linux_files_entry_summary` | Browse files in the Linux environment (read-only)（基准无中文） |  |
| `new_ui_linux_files_not_installed` | Linux environment is not installed yet（基准无中文） |  |
| `new_ui_linux_files_invalid_distribution` | Unknown Linux distribution（基准无中文） |  |
| `new_ui_linux_files_empty` | This directory is empty（基准无中文） |  |
| `new_ui_linux_files_error_unreadable` | Cannot read this path（基准无中文） |  |
| `new_ui_linux_files_error_not_directory` | Not a directory（基准无中文） |  |
| `new_ui_linux_files_error_not_file` | Not a regular file（基准无中文） |  |
| `new_ui_linux_files_binary_hint` | Binary file, preview not available（基准无中文） |  |
| `new_ui_linux_files_truncated_hint` | Content too large, only the beginning is shown（基准无中文） |  |
| `new_ui_route_model_providers` | Model providers（基准无中文） |  |
| `new_ui_route_provider_details` | Provider details（基准无中文） |  |
| `new_ui_route_new_provider` | New provider（基准无中文） |  |
| `new_ui_settings_general` | General（基准无中文） |  |
| `new_ui_appearance_title` | Appearance &amp; Theme（基准无中文） |  |
| `new_ui_appearance_group_color` | Colors &amp; Theme（基准无中文） |  |
| `new_ui_appearance_group_interface` | Interface &amp; Effects（基准无中文） |  |
| `new_ui_appearance_theme_mode` | Theme mode（基准无中文） |  |
| `new_ui_appearance_theme_system` | Follow system（基准无中文） |  |
| `new_ui_appearance_theme_light` | Light（基准无中文） |  |
| `new_ui_appearance_theme_dark` | Dark（基准无中文） |  |
| `new_ui_appearance_monet` | Monet colors（基准无中文） |  |
| `new_ui_appearance_monet_summary` | Use system dynamic colors when available（基准无中文） |  |
| `new_ui_appearance_palette_style` | Color style（基准无中文） |  |
| `new_ui_appearance_palette_tonal_spot` | Tonal Spot（基准无中文） |  |
| `new_ui_appearance_palette_neutral` | Neutral（基准无中文） |  |
| `new_ui_appearance_palette_vibrant` | Vibrant（基准无中文） |  |
| `new_ui_appearance_palette_expressive` | Expressive（基准无中文） |  |
| `new_ui_appearance_palette_rainbow` | Rainbow（基准无中文） |  |
| `new_ui_appearance_palette_fruit_salad` | Fruit Salad（基准无中文） |  |
| `new_ui_appearance_palette_monochrome` | Monochrome（基准无中文） |  |
| `new_ui_appearance_palette_fidelity` | Fidelity（基准无中文） |  |
| `new_ui_appearance_palette_content` | Content（基准无中文） |  |
| `new_ui_appearance_palette_cmf` | CMF（基准无中文） |  |
| `new_ui_appearance_accent_color` | Accent color（基准无中文） |  |
| `new_ui_appearance_accent_system` | System colors（基准无中文） |  |
| `new_ui_appearance_accent_blue` | Blue（基准无中文） |  |
| `new_ui_appearance_accent_purple` | Purple（基准无中文） |  |
| `new_ui_appearance_accent_pink` | Pink（基准无中文） |  |
| `new_ui_appearance_accent_red` | Red（基准无中文） |  |
| `new_ui_appearance_accent_orange` | Orange（基准无中文） |  |
| `new_ui_appearance_accent_yellow` | Yellow（基准无中文） |  |
| `new_ui_appearance_accent_green` | Green（基准无中文） |  |
| `new_ui_appearance_accent_teal` | Teal（基准无中文） |  |
| `new_ui_appearance_pure_black` | Pure black background（基准无中文） |  |
| `new_ui_appearance_pure_black_summary` | Use a pure black background in dark mode（基准无中文） |  |
| `new_ui_appearance_blur` | Blur effects（基准无中文） |  |
| `new_ui_appearance_blur_summary` | Enable blur on top bars, the chat input surface, and similar areas（基准无中文） |  |
| `new_ui_appearance_blur_style` | Top bar blur style（基准无中文） |  |
| `new_ui_appearance_blur_style_gaussian` | Gradient band（基准无中文） |  |
| `new_ui_appearance_blur_style_progressive` | Progressive blur（基准无中文） |  |
| `new_ui_appearance_blur_style_gaussian_summary` | Fade top bar gently while keeping glass buttons（基准无中文） |  |
| `new_ui_appearance_blur_style_progressive_summary` | Increase blur progressively toward the top（基准无中文） |  |
| `new_ui_appearance_swipe_dismiss` | Full-screen swipe back（基准无中文） |  |
| `new_ui_appearance_swipe_dismiss_summary` | Swipe horizontally anywhere on a page to return（基准无中文） |  |
| `new_ui_appearance_predictive_back` | Predictive back gesture（基准无中文） |  |
| `new_ui_appearance_predictive_back_summary` | Enable predictive back animations（基准无中文） |  |
| `new_ui_appearance_progressive_blur` | Progressive blur（基准无中文） |  |
| `new_ui_appearance_progressive_blur_summary` | Disable for smoother performance（基准无中文） |  |
| `new_ui_conversation_unnamed` | New conversation（基准无中文） |  |
| `new_ui_conversation_loading` | Loading conversation…（基准无中文） |  |
| `new_ui_conversation_load_failed` | Failed to load conversation（基准无中文） |  |
| `new_ui_conversation_retry_earlier_messages` | Load failed. Tap to retry（基准无中文） |  |
| `new_ui_conversation_load_turn_start` | Scroll up to the user message that started this turn before continuing（基准无中文） |  |
| `new_ui_conversation_search_hint` | Search conversations（基准无中文） |  |
| `new_ui_conversation_empty` | No conversations yet（基准无中文） |  |
| `new_ui_conversation_no_results` | No matching conversations（基准无中文） |  |
| `new_ui_conversation_rename_title` | Rename conversation（基准无中文） |  |
| `new_ui_conversation_rename_hint` | Conversation name（基准无中文） |  |
| `new_ui_conversation_delete_title` | Delete conversation?（基准无中文） |  |
| `new_ui_conversation_delete_message` | This conversation and its messages will be permanently deleted.（基准无中文） |  |
| `new_ui_conversation_delete_message_title` | Delete message?（基准无中文） |  |
| `new_ui_conversation_delete_message_body` | This message will be deleted.（基准无中文） |  |
| `new_ui_conversation_regenerate_title` | Regenerate response?（基准无中文） |  |
| `new_ui_conversation_regenerate_current_turn` | The current turn will be replaced with a newly generated response.（基准无中文） |  |
| `new_ui_conversation_exported` | Exported（基准无中文） |  |
| `new_ui_conversation_export_failed` | Export failed（基准无中文） |  |
| `new_ui_conversation_export_user` | User（基准无中文） |  |
| `new_ui_conversation_export_assistant` | Assistant（基准无中文） |  |
| `new_ui_conversation_export_thinking` | Thinking（基准无中文） |  |
| `new_ui_conversation_export_tool_line` | Tool: %1$s (%2$s)（基准无中文） | `%1$s`, `%2$s` |
| `new_ui_conversation_export_tools_line` | Tools: %1$s（基准无中文） | `%1$s` |
| `new_ui_conversation_export_tool_arguments` | Arguments: %1$s（基准无中文） | `%1$s` |
| `new_ui_conversation_export_tool_result` | Result: %1$s（基准无中文） | `%1$s` |
| `new_ui_conversation_export_images` | Images: %1$d（基准无中文） | `%1$d` |
| `new_ui_conversation_export_default_name` | Conversation（基准无中文） |  |
| `new_ui_time_yesterday` | Yesterday（基准无中文） |  |
| `new_ui_time_recent` | Recent（基准无中文） |  |
| `new_ui_time_now` | Now（基准无中文） |  |
| `new_ui_conversation_section_pinned` | Pinned（基准无中文） |  |
| `new_ui_conversation_section_today` | Today（基准无中文） |  |
| `new_ui_conversation_dock_models` | Models（基准无中文） |  |
| `new_ui_conversation_preview_reasoning` | Baicodex is reasoning（基准无中文） |  |
| `new_ui_conversation_preview_tool_call` | Tool call: %1$s（基准无中文） | `%1$s` |
| `new_ui_conversation_preview_empty` | Ask anything. Baicodex can operate your device when needed（基准无中文） |  |
| `new_ui_overlay_reasoning` | Reasoning（基准无中文） |  |
| `new_ui_overlay_supplement_received` | Additional input received. Continuing（基准无中文） |  |
| `new_ui_overlay_hosted_tool_running` | Running %1$s（基准无中文） | `%1$s` |
| `new_ui_overlay_result_ready` | Result ready（基准无中文） |  |
| `new_ui_overlay_run_failed` | Request failed（基准无中文） |  |
| `new_ui_overlay_generating_answer` | Generating answer（基准无中文） |  |
| `new_ui_overlay_substatus_finished` | Completed（基准无中文） |  |
| `new_ui_overlay_substatus_failed` | Failed（基准无中文） |  |
| `new_ui_overlay_result_done` | Done（基准无中文） |  |
| `new_ui_overlay_result_open_eta` | Open Baicodex（基准无中文） |  |
| `new_ui_overlay_pause` | Pause（基准无中文） |  |
| `new_ui_overlay_resume` | Resume（基准无中文） |  |
| `new_ui_overlay_supplement` | Add input（基准无中文） |  |
| `new_ui_overlay_capsule_toggle` | %1$s. Tap to show controls（基准无中文） | `%1$s` |
| `new_ui_overlay_supplement_hint` | Add instructions; Baicodex continues the current task（基准无中文） |  |
| `new_ui_overlay_send` | Send（基准无中文） |  |
| `new_ui_overlay_stopping` | Stopping（基准无中文） |  |
| `new_ui_overlay_paused` | Paused（基准无中文） |  |
| `new_ui_overlay_continuing` | Continuing（基准无中文） |  |
| `new_ui_overlay_finishing` | Finishing up. Add input after the result appears（基准无中文） |  |
| `new_ui_overlay_continuation_unavailable` | Additional input not supported here（基准无中文） |  |
| `new_ui_overlay_stopped` | Stopped（基准无中文） |  |
| `new_ui_tool_observe_screen` | Observe screen（基准无中文） |  |
| `new_ui_tool_tap` | Tap（基准无中文） |  |
| `new_ui_tool_tap_element` | Tap element（基准无中文） |  |
| `new_ui_tool_long_press` | Long press（基准无中文） |  |
| `new_ui_tool_long_press_element` | Long-press element（基准无中文） |  |
| `new_ui_tool_swipe` | Swipe（基准无中文） |  |
| `new_ui_tool_scroll` | Scroll（基准无中文） |  |
| `new_ui_tool_scroll_element` | Scroll element（基准无中文） |  |
| `new_ui_tool_input_text` | Enter text（基准无中文） |  |
| `new_ui_tool_replace_text` | Replace text（基准无中文） |  |
| `new_ui_tool_clear_text` | Clear text（基准无中文） |  |
| `new_ui_tool_set_clipboard` | Set clipboard（基准无中文） |  |
| `new_ui_tool_get_clipboard` | Read clipboard（基准无中文） |  |
| `new_ui_tool_paste_text` | Paste text（基准无中文） |  |
| `new_ui_tool_press_key` | Press key（基准无中文） |  |
| `new_ui_tool_wait` | Wait（基准无中文） |  |
| `new_ui_tool_wait_for_text` | Wait for text（基准无中文） |  |
| `new_ui_tool_wait_for_package` | Wait for app（基准无中文） |  |
| `new_ui_tool_open_system_panel` | Open system panel（基准无中文） |  |
| `new_ui_tool_search_apps` | Search apps（基准无中文） |  |
| `new_ui_tool_launch_app` | Launch app（基准无中文） |  |
| `new_ui_tool_open_uri` | Open with app（基准无中文） |  |
| `new_ui_tool_browser_use` | Browse web（基准无中文） |  |
| `new_ui_tool_subagent` | Run subagent（基准无中文） |  |
| `new_ui_tool_subagent_profile` | Manage subagent（基准无中文） |  |
| `new_ui_tool_terminal` | Terminal（基准无中文） |  |
| `new_ui_tool_terminal_job` | 异步命令 |  |
| `new_ui_tool_terminal_job_description` | 启动、查看和停止后台命令；回复结束后继续运行，完成时通知 |  |
| `new_ui_tool_terminal_daemon` | 后台服务 |  |
| `new_ui_tool_terminal_daemon_description` | 启动、查看和停止可跨 Agent 任务运行的后台服务 |  |
| `new_ui_tool_run_command` | Run command（基准无中文） |  |
| `new_ui_tool_read_file` | Read file（基准无中文） |  |
| `new_ui_tool_write_file` | Write file（基准无中文） |  |
| `new_ui_tool_list_directory` | List directory（基准无中文） |  |
| `new_ui_system_notice_stopped` | Stopped（基准无中文） |  |
| `new_ui_system_notice_empty_result` | The run completed without a text response.（基准无中文） |  |
| `new_ui_system_notice_runtime_failed` | Runtime failed（基准无中文） |  |
| `new_ui_system_notice_model_retry` | Retrying model request（基准无中文） |  |
| `new_ui_conversation_persistence_failed` | Couldn’t save the conversation. Please try again.（基准无中文） |  |
| `new_ui_system_notice_interrupted` | The run was interrupted. Partial output is preserved; unfinished actions were not retried.（基准无中文） |  |
| `new_ui_system_notice_output_truncated` | This round hit the output limit; the reply was truncated. Increase the single-round output limit or ask to continue.（基准无中文） |  |
| `new_ui_tool_status_unknown` | Result unknown（基准无中文） |  |
| `new_ui_voice_listening` | Listening...（基准无中文） |  |
| `new_ui_voice_tap_to_speak` | Tap to speak（基准无中文） |  |
| `new_ui_voice_input_hint` | Message Baicodex…（基准无中文） |  |
| `new_ui_voice_send` | Send（基准无中文） |  |
| `new_ui_voice_handoff_pull` | Pull up to open Baicodex（基准无中文） |  |
| `new_ui_voice_handoff_release` | Release to open Baicodex（基准无中文） |  |
| `new_ui_ui_core_memory_user_name_long_term_preferences_aa6ff9` | # core memory - User name: - Long-term preferences:（基准无中文） |  |
| `new_ui_ui_apk_analysis_95ad17` | APK analysis（基准无中文） |  |
| `new_ui_ui_agent_and_local_tools_can_still_be_used_but_the_syst_b14479` | Agent and local tools remain available. System assistant takeover, Gemini, and Circle to Search settings cannot be changed right now.（基准无中文） |  |
| `new_ui_ui_endpoint_mode_3c8546` | Endpoint mode（基准无中文） |  |
| `new_ui_ui_eta_system_assistant_003e9b` | Digital assistant app（基准无中文） |  |
| `new_ui_ui_lsposed_service_is_not_connected_44734d` | LSPosed service is not connected（基准无中文） |  |
| `new_ui_ui_linux_tool_environment_314d22` | Linux tool environment（基准无中文） |  |
| `new_ui_ui_the_entire_contents_of_memory_md_will_be_deleted_and_83a8ac` | All saved memories will be deleted. This cannot be undone.（基准无中文） |  |
| `new_ui_ui_provider_does_not_exist_83cee6` | Provider not found（基准无中文） |  |
| `new_ui_ui_search_in_one_turn_179584` | Circle to Search（基准无中文） |  |
| `new_ui_ui_contextual_usage_d12810` | Context usage（基准无中文） |  |
| `new_ui_ui_context_length_tokens_227860` | Context window (tokens)（基准无中文） |  |
| `new_ui_ui_only_check_the_ranges_actually_supported_by_the_mode_2c343d` | Only pick levels the model or gateway supports.（基准无中文） |  |
| `new_ui_ui_preferences_and_strategies_2abd3c` | Settings（基准无中文） |  |
| `new_ui_ui_stop_a17f70` | stop（基准无中文） |  |
| `new_ui_ui_allow_sensitive_device_operation_3d42ea` | Allow sensitive device operation（基准无中文） |  |
| `new_ui_ui_allows_the_model_to_call_web_searches_provided_by_th_2f752f` | Allows the model to call web searches provided by the Provider（基准无中文） |  |
| `new_ui_ui_allow_reading_of_sensitive_device_information_feaec0` | Allow reading of sensitive device information（基准无中文） |  |
| `new_ui_ui_about_bed172` | about（基准无中文） |  |
| `new_ui_ui_after_closing_no_memory_will_be_injected_and_the_mod_db3d23` | Pauses reading and writing without deleting saved memories（基准无中文） |  |
| `new_ui_ui_built_in_09ceea` | built-in（基准无中文） |  |
| `new_ui_ui_built_in_skills_1ceedf` | Built-in（基准无中文） |  |
| `new_ui_ui_analyze_current_screen_ebf08f` | Analyze current screen（基准无中文） |  |
| `new_ui_ui_delete_3755f5` | delete（基准无中文） |  |
| `new_ui_ui_remove_provider_9f848f` | Remove provider（基准无中文） |  |
| `new_ui_ui_delete_model_cf24da` | Delete model（基准无中文） |  |
| `new_ui_ui_delete_user_skills_f319a9` | Delete Skill（基准无中文） |  |
| `new_ui_ui_delete_this_conversation_3f351b` | Delete this conversation（基准无中文） |  |
| `new_ui_ui_long_press_with_two_fingers_to_trigger_a_circle_sear_ab597a` | Touch and hold with two fingers to start Circle to Search（基准无中文） |  |
| `new_ui_ui_cancel_edit_c698df` | Cancel edit（基准无中文） |  |
| `new_ui_ui_available_capacity_743337` | Available capabilities（基准无中文） |  |
| `new_ui_ui_optional_tools_3097d6` | Optional tools（基准无中文） |  |
| `new_ui_ui_name_1be7ae` | name（基准无中文） |  |
| `new_ui_ui_enable_this_provider_683a76` | Enabled（基准无中文） |  |
| `new_ui_ui_enable_terminal_file_tools_18bb43` | Enable terminal/file tools（基准无中文） |  |
| `new_ui_ui_enable_web_browsing_tools_8b6b03` | Enable web search, reading and browser（基准无中文） |  |
| `new_ui_ui_enable_memory_4b69b7` | Enable memory（基准无中文） |  |
| `new_ui_ui_enable_device_direct_tools_e2d595` | Enable device direct tools（基准无中文） |  |
| `new_ui_ui_back_to_bottom_32282e` | back to bottom（基准无中文） |  |
| `new_ui_ui_copy_4edd1d` | copy（基准无中文） |  |
| `new_ui_ui_install_087db6` | Install（基准无中文） |  |
| `new_ui_ui_this_will_close_the_current_page_and_clear_eta_brows_1cd331` | This will close the current page and clear Baicodex Browser\'s cookies and site data. External browsers are not affected.（基准无中文） |  |
| `new_ui_ui_display_name_ed16be` | Display name（基准无中文） |  |
| `new_ui_ui_tool_a72ef1` | tool（基准无中文） |  |
| `new_ui_ui_tool_ability_9f0f80` | Tools（基准无中文） |  |
| `new_ui_ui_disabled_0fe5a9` | Disabled（基准无中文） |  |
| `new_ui_ui_removed_4e5c49` | Removed（基准无中文） |  |
| `new_ui_ui_edited_c36776` | Edited（基准无中文） |  |
| `new_ui_ui_enforce_accessibility_55e838` | Enforce accessibility（基准无中文） |  |
| `new_ui_ui_current_25e74d` | current（基准无中文） |  |
| `new_ui_ui_current_model_a0af8f` | current model（基准无中文） |  |
| `new_ui_ui_restore_automatic_8d4e1e` | Restore automatic（基准无中文） |  |
| `new_ui_ui_floating_window_permissions_076b77` | Floating window permissions（基准无中文） |  |
| `new_ui_ui_manually_fill_in_the_display_name_and_model_id_077a7b` | Manually fill in the display name and Model ID（基准无中文） |  |
| `new_ui_ui_long_press_on_the_gesture_bar_triggers_a_circle_to_s_b80117` | Touch and hold the gesture bar to start Circle to Search（基准无中文） |  |
| `new_ui_ui_open_current_browser_58358e` | Open current browser（基准无中文） |  |
| `new_ui_ui_open_wechat_6b2c28` | Open WeChat（基准无中文） |  |
| `new_ui_ui_search_provider_74e049` | Search provider（基准无中文） |  |
| `new_ui_ui_search_model_df5586` | Search model（基准无中文） |  |
| `new_ui_ui_support_anthropic_claude_official_or_compatible_api_de3f80` | Support Anthropic Claude official or compatible API（基准无中文） |  |
| `new_ui_ui_support_chatgpt_deepseek_kimi_glm_qwen_etc_b31d02` | Support ChatGPT, DeepSeek, Kimi, GLM, Qwen, etc.（基准无中文） |  |
| `new_ui_ui_supports_files_and_folders_under_internal_storage_or_520786` | Supports files and folders at any local absolute path（基准无中文） |  |
| `new_ui_ui_support_thinking_5b9e4c` | Supports reasoning（基准无中文） |  |
| `new_ui_ui_new_anthropic_db6098` | Add Anthropic provider（基准无中文） |  |
| `new_ui_ui_added_openai_compatible_6bd471` | Add OpenAI-compatible provider（基准无中文） |  |
| `new_ui_ui_add_new_provider_74df54` | Add new provider（基准无中文） |  |
| `new_ui_ui_accessibility_enhancement_tools_8fd257` | Accessibility service（基准无中文） |  |
| `new_ui_ui_no_skills_installed_yet_4e960f` | No Skills installed yet（基准无中文） |  |
| `new_ui_ui_replace_user_skills_250e98` | Replace Skill?（基准无中文） |  |
| `new_ui_ui_how_can_i_help_you_e75391` | How can I help you?（基准无中文） |  |
| `new_ui_ui_server_side_web_search_ddb8e0` | Provider-hosted web search（基准无中文） |  |
| `new_ui_ui_permissions_560165` | Permissions（基准无中文） |  |
| `new_ui_ui_permissions_and_status_35f368` | Permissions and status（基准无中文） |  |
| `new_ui_ui_permission_health_3048bb` | Permissions（基准无中文） |  |
| `new_ui_ui_check_memory_pressure_2d9600` | Check memory pressure（基准无中文） |  |
| `new_ui_ui_core_memory_injection_budget_48b5d5` | Auto-loaded memory limit（基准无中文） |  |
| `new_ui_ui_model_provider_e8c7f5` | Model providers（基准无中文） |  |
| `new_ui_ui_model_management_183414` | Model management（基准无中文） |  |
| `new_ui_ui_test_connection_10b7d8` | test connection（基准无中文） |  |
| `new_ui_ui_browse_the_web_da7afb` | Browse the web（基准无中文） |  |
| `new_ui_ui_add_custom_model_a5ddc0` | Add custom model（基准无中文） |  |
| `new_ui_ui_add_attachment_dba9e8` | Add attachment（基准无中文） |  |
| `new_ui_ui_clear_all_memory_a43bd3` | Clear all memory?（基准无中文） |  |
| `new_ui_ui_about_github_star_title` | Source Code（基准无中文） |  |
| `new_ui_ui_about_github_star_hint` | If Baicodex helps you, please star it on GitHub — it means a lot to us（基准无中文） |  |
| `new_ui_ui_about_version_title` | Version（基准无中文） |  |
| `new_ui_ui_about_update_title` | Check for updates（基准无中文） |  |
| `new_ui_ui_about_update_checking` | Checking…（基准无中文） |  |
| `new_ui_ui_about_feedback_title` | Feedback（基准无中文） |  |
| `new_ui_ui_update_already_latest` | Already on the latest version（基准无中文） |  |
| `new_ui_ui_update_check_failed` | Update check failed. Try again later（基准无中文） |  |
| `new_ui_ui_update_available_title` | Update available（基准无中文） |  |
| `new_ui_ui_update_available_message` | Latest version %1$s, current version %2$s（基准无中文） | `%1$s`, `%2$s` |
| `new_ui_ui_update_go_download` | Download（基准无中文） |  |
| `new_ui_ui_click_to_reinstall_dc60de` | Click to reinstall（基准无中文） |  |
| `new_ui_ui_environmental_status_5b32a1` | Environment status（基准无中文） |  |
| `new_ui_ui_user_skills_748e7f` | Installed by you（基准无中文） |  |
| `new_ui_ui_long_press_the_power_button_1958d0` | Long press the power button（基准无中文） |  |
| `new_ui_ui_leave_blank_to_use_the_default_mobile_agent_prompt_w_21e7c8` | Tell the AI how you\'d like it to communicate and what instructions to follow, or leave this blank. When using a character card, its prompt is used instead.（基准无中文） |  |
| `new_ui_ui_knew_cb63c6` | Got it（基准无中文） |  |
| `new_ui_ui_remove_image_089db3` | Remove image（基准无中文） |  |
| `new_ui_ui_remove_file_reference_04bbfc` | Remove file reference（基准无中文） |  |
| `new_ui_ui_system_assistant_takes_over_f46043` | System assistant takes over（基准无中文） |  |
| `new_ui_ui_system_enhancement_dcd4ad` | System enhancement（基准无中文） |  |
| `new_ui_ui_system_prompt_word_193981` | System prompt（基准无中文） |  |
| `new_ui_ui_absolute_path_9ac6fc` | absolute path（基准无中文） |  |
| `new_ui_ui_edit_a7f814` | edit（基准无中文） |  |
| `new_ui_ui_edit_model_parameters_ba4864` | Edit model parameters（基准无中文） |  |
| `new_ui_browser_search_or_address` | Search or enter address（基准无中文） |  |
| `new_ui_ui_automatically_set_default_assistant_f86963` | Automatically set default assistant（基准无中文） |  |
| `new_ui_ui_memory_b55ff5` | Memory（基准无中文） |  |
| `new_ui_ui_set_up_7debf9` | set up（基准无中文） |  |
| `new_ui_ui_input_file_path_36d474` | input file path（基准无中文） |  |
| `new_ui_ui_return_11d024` | return（基准无中文） |  |
| `new_ui_ui_connection_configuration_7d057b` | Connection（基准无中文） |  |
| `new_ui_ui_exit_multiple_selection_c194fd` | Exit multiple selection（基准无中文） |  |
| `new_ui_ui_regenerate_2e1905` | Regenerate（基准无中文） |  |
| `new_ui_ui_regenerate_reply_84a7d9` | Regenerate reply（基准无中文） |  |
| `new_ui_ui_reset_built_in_configuration_35b6ec` | Reset built-in settings（基准无中文） |  |
| `new_ui_ui_deep_thinking_enabled_by_default_c032d6` | Reasoning enabled by default（基准无中文） |  |
| `new_ui_settings_default_reasoning_effort` | Default reasoning effort（基准无中文） |  |
| `new_ui_settings_max_output_tokens_title` | Single-round output limit（基准无中文） |  |
| `new_ui_settings_max_output_tokens_summary` | Follow provider default when unset; a larger value makes truncation less likely but costs more tokens（基准无中文） |  |
| `new_ui_settings_max_output_tokens_default` | Provider default（基准无中文） |  |
| `new_ui_tool_tap_area` | Tap area（基准无中文） |  |
| `new_ui_tool_current_context` | Time and location（基准无中文） |  |
| `new_ui_tool_memory_get` | Read memory（基准无中文） |  |
| `new_ui_tool_memory_write` | Update memory（基准无中文） |  |
| `new_ui_tool_set_alarm` | Set alarm（基准无中文） |  |
| `new_ui_tool_set_timer` | Set timer（基准无中文） |  |
| `new_ui_tool_device_status` | Device status（基准无中文） |  |
| `new_ui_tool_network_info` | Network status（基准无中文） |  |
| `new_ui_tool_media_control` | Media controls（基准无中文） |  |
| `new_ui_tool_set_volume` | Set volume（基准无中文） |  |
| `new_ui_tool_top_memory_apps` | Memory usage（基准无中文） |  |
| `new_ui_tool_top_storage_apps` | Storage usage（基准无中文） |  |
| `new_ui_tool_read_sms_code` | Read verification code（基准无中文） |  |
| `new_ui_tool_recent_notifications` | Read notifications（基准无中文） |  |
| `new_ui_tool_wifi_credentials` | Read Wi-Fi password（基准无中文） |  |
| `new_ui_tool_get_setting` | Read system setting（基准无中文） |  |
| `new_ui_tool_set_setting` | Change system setting（基准无中文） |  |
| `new_ui_tool_set_device_state` | Device controls（基准无中文） |  |
| `new_ui_tool_app_state_control` | App controls（基准无中文） |  |
| `new_ui_tool_get_logcat` | Read system logs（基准无中文） |  |
| `new_ui_tool_status_running` | Running（基准无中文） |  |
| `new_ui_tool_status_success` | Completed（基准无中文） |  |
| `new_ui_tool_status_failed` | Failed（基准无中文） |  |
| `new_ui_tool_browser_loading` | Loading · %1$d%%（基准无中文） | `%1$d` |
| `new_ui_tool_browser_preview` | Page preview（基准无中文） |  |
| `new_ui_work_analyzing` | Analyzing task（基准无中文） |  |
| `new_ui_work_completed` | Analysis complete（基准无中文） |  |
| `new_ui_tool_elapsed_seconds` | %1$ds（基准无中文） | `%1$d` |
| `new_ui_work_collapse` | Collapse work details（基准无中文） |  |
| `new_ui_work_expand` | Expand work details（基准无中文） |  |
| `new_ui_markdown_code_block` | Code（基准无中文） |  |
| `new_ui_markdown_alert_note` | Note（基准无中文） |  |
| `new_ui_markdown_alert_tip` | Tip（基准无中文） |  |
| `new_ui_markdown_alert_important` | Important（基准无中文） |  |
| `new_ui_markdown_alert_warning` | Warning（基准无中文） |  |
| `new_ui_markdown_alert_caution` | Caution（基准无中文） |  |
| `new_ui_copy_copied` | Copied（基准无中文） |  |
| `new_ui_copy_answer` | Copy answer（基准无中文） |  |
| `new_ui_copy_code` | Copy code（基准无中文） |  |
| `new_ui_copy_command` | Copy command（基准无中文） |  |
| `new_ui_shell_command` | Shell command（基准无中文） |  |
| `new_ui_reasoning_in_progress` | Reasoning…（基准无中文） |  |
| `new_ui_reasoning_completed` | Reasoning completed（基准无中文） |  |
| `new_ui_reasoning_collapse` | Collapse reasoning（基准无中文） |  |
| `new_ui_reasoning_expand` | Expand reasoning（基准无中文） |  |
| `new_ui_state_hook_secondary_ability_95afe3` | Hook secondary ability（基准无中文） |  |
| `new_ui_state_root_permissions_958906` | Root permissions（基准无中文） |  |
| `new_ui_state_runtime_displays_a_status_pop_up_window_when_the_ser_54f285` | Runtime displays a status pop-up window when the service is running（基准无中文） |  |
| `new_ui_state_direct_access_to_personal_data_387d7b` | Personal context（基准无中文） |  |
| `new_ui_tool_personal_context` | Personal context（基准无中文） |  |
| `new_ui_tool_personal_context_description` | Search indexed photos, notes, memories, bills and travel by content or time; read details and calculate totals.（基准无中文） |  |
| `new_ui_state_location_permissions_b53f9c` | location permissions（基准无中文） |  |
| `new_ui_state_usage_access_20f1f8` | usage access（基准无中文） |  |
| `new_ui_state_the_built_in_skills_have_not_changed_please_try_agai_34e5e3` | The built-in skills have not changed, please try again later.（基准无中文） |  |
| `new_ui_state_deletion_is_not_complete_eta_will_try_to_recover_whe_c4297e` | Deletion is not complete. Baicodex will try to recover when refreshing the skill list, please confirm the status and try again.（基准无中文） |  |
| `new_ui_state_background_running_permission_dde21b` | Background running permission（基准无中文） |  |
| `new_ui_state_follow_up_ability_589688` | follow-up ability（基准无中文） |  |
| `new_ui_state_screens_and_controls_3f095b` | Screens and controls（基准无中文） |  |
| `new_ui_state_applications_and_systems_9624e6` | Applications and Systems（基准无中文） |  |
| `new_ui_state_application_list_reading_135f16` | Application list reading（基准无中文） |  |
| `new_ui_state_floating_window_permissions_076b77` | Floating window permissions（基准无中文） |  |
| `new_ui_state_the_skill_list_is_temporarily_unavailable_please_try_29b0be` | The skill list is temporarily unavailable, please try again later.（基准无中文） |  |
| `new_ui_state_skill_pack_is_no_longer_available_please_select_the__7cdfb4` | Skill pack is no longer available, please select the ZIP file again.（基准无中文） |  |
| `new_ui_state_skill_has_been_deleted_34c29b` | Skill has been deleted（基准无中文） |  |
| `new_ui_state_skill_installed_b07e54` | Skill installed（基准无中文） |  |
| `new_ui_state_the_skill_switch_has_not_changed_please_try_again_la_fa262f` | The skill switch has not changed, please try again later.（基准无中文） |  |
| `new_ui_state_sensitive_equipment_capabilities_fbdc4b` | Sensitive equipment capabilities（基准无中文） |  |
| `new_ui_state_document_vision_6a65a7` | Document vision（基准无中文） |  |
| `new_ui_state_text_and_clipboard_3a7340` | Text and clipboard（基准无中文） |  |
| `new_ui_state_unable_to_delete_skill_1583c9` | Unable to delete skill（基准无中文） |  |
| `new_ui_state_unable_to_install_skill_0ec70b` | Unable to install skill（基准无中文） |  |
| `new_ui_state_unable_to_restore_skills_6b3d23` | Unable to restore skills（基准无中文） |  |
| `new_ui_state_unable_to_update_skills_04e56c` | Unable to update skills（基准无中文） |  |
| `new_ui_state_unable_to_continue_installation_136d7c` | Unable to continue installation（基准无中文） |  |
| `new_ui_state_unable_to_read_skills_599082` | Unable to read skills（基准无中文） |  |
| `new_ui_state_unable_to_read_skill_pack_a53563` | Unable to read skill pack（基准无中文） |  |
| `new_ui_state_accessibility_permissions_f80103` | Accessibility permissions（基准无中文） |  |
| `new_ui_state_replacement_confirmation_has_expired_please_select_t_fce9f2` | Replacement confirmation has expired, please select the ZIP file again.（基准无中文） |  |
| `new_ui_state_core_memory_is_automatically_injected_and_detailed_c_07232b` | Core memory is automatically injected, and detailed content is retrieved by the model on demand.（基准无中文） |  |
| `new_ui_state_model_increments_tool_calls_and_final_results_are_sy_3f2321` | Model increments, tool calls, and final results are synced to the current session（基准无中文） |  |
| `new_ui_state_streaming_events_360e09` | streaming events（基准无中文） |  |
| `new_ui_state_used_to_read_recently_opened_applications_and_foregr_73e796` | Used to read recently opened applications and foreground usage time（基准无中文） |  |
| `new_ui_state_system_enhancement_capabilities_are_reserved_for_sub_0a8b21` | System enhancement capabilities are reserved for subsequent secondary functions（基准无中文） |  |
| `new_ui_state_terminal_and_files_ae7c54` | Terminal and files（基准无中文） |  |
| `new_ui_state_web_browsing_e56105` | Web tools（基准无中文） |  |
| `new_ui_state_memory_b55ff5` | memory（基准无中文） |  |
| `new_ui_state_memory_system_4903eb` | memory system（基准无中文） |  |
| `new_ui_state_direct_access_to_equipment_eda92c` | System and built-in apps（基准无中文） |  |
| `new_ui_state_please_select_the_zip_file_provided_by_the_system_fi_fea145` | Please select the ZIP file provided by the system file selector.（基准无中文） |  |
| `new_ui_state_run_floating_window_48af02` | Run floating window（基准无中文） |  |
| `new_ui_state_notice_of_use_rights_1ae29a` | Notice of use rights（基准无中文） |  |
| `new_ui_page_sdcard_is_available_cbb808` | /sdcard is available（基准无中文） |  |
| `new_ui_page_sdcard_is_currently_unavailable_8195de` | /sdcard is currently unavailable（基准无中文） |  |
| `new_ui_page_workspace_is_not_available_3db427` | /workspace is not available（基准无中文） |  |
| `new_ui_page_workspace_is_available_704a92` | /workspace is available（基准无中文） |  |
| `new_ui_page_apk_analysis_tools_are_ready_d45e3e` | APK analysis tools are ready（基准无中文） |  |
| `new_ui_page_agent_can_work_in_workspace_through_terminal_environ_9b7e2d` | Agent can work in /workspace through terminal environment=linux using the selected distribution（基准无中文） |  |
| `new_ui_page_agent_browser_a66bd5` | Agent browser（基准无中文） |  |
| `new_ui_page_jadx_apktool_smali_and_baksmali_are_installed_d7201c` | JADX, Apktool, smali and baksmali are installed（基准无中文） |  |
| `new_ui_page_jadx_apktool_smali_and_baksmali_are_ready_apktool_do_14eaf8` | JADX, Apktool, smali and baksmali are ready; Apktool does not support back compilation yet（基准无中文） |  |
| `new_ui_page_linux_tool_environment_is_ready_9b845b` | Linux tool environment is ready（基准无中文） |  |
| `new_ui_page_root_environment_is_missing_available_busybox_or_nec_76f454` | Root environment is missing available BusyBox or necessary applets（基准无中文） |  |
| `new_ui_page_ready_7cca0c` | } Ready（基准无中文） |  |
| `new_ui_page_context_unknown_b6ae7b` | context unknown（基准无中文） |  |
| `new_ui_page_download_the_alpine_base_environment_8433ea` | Download the Alpine base environment（基准无中文） |  |
| `new_ui_page_download_and_install_f4df99` | Download and install（基准无中文） |  |
| `new_ui_page_not_supported_ef8274` | Not supported（基准无中文） |  |
| `new_ui_page_import_from_zip_41cc5e` | Import from ZIP（基准无中文） |  |
| `new_ui_page_automatically_pull_from_remote_f883d0` | Automatically pull from remote（基准无中文） |  |
| `new_ui_page_you_are_taking_over_the_current_session_and_the_agen_2347ef` | You are taking over the current session and the Agent\'s web page operation has been stopped; you can let the Agent continue after returning.（基准无中文） |  |
| `new_ui_page_save_fadf24` | save（基准无中文） |  |
| `new_ui_page_saving_a032e8` | Saving（基准无中文） |  |
| `new_ui_page_saving_d70d42` | Saving...（基准无中文） |  |
| `new_ui_page_save_failed_40525a` | Save failed（基准无中文） |  |
| `new_ui_page_repair_590253` | repair（基准无中文） |  |
| `new_ui_page_stop_loading_c62fbc` | Stop loading（基准无中文） |  |
| `new_ui_page_select_none_ba20eb` | Select none（基准无中文） |  |
| `new_ui_page_select_all_3e44b2` | Select all（基准无中文） |  |
| `new_ui_page_delete_3755f5` | delete（基准无中文） |  |
| `new_ui_page_deleting_6f941d` | Deleting...（基准无中文） |  |
| `new_ui_page_refresh_38108e` | refresh（基准无中文） |  |
| `new_ui_page_go_ahead_320ffe` | go ahead（基准无中文） |  |
| `new_ui_page_upgrade_tools_be5a84` | Upgrade tools（基准无中文） |  |
| `new_ui_page_back_4cf4c1` | Back（基准无中文） |  |
| `new_ui_page_the_basic_environment_is_available_and_the_new_versi_594d27` | The basic environment is available, and the new version of Agent and Python tool set will be added after upgrade.（基准无中文） |  |
| `new_ui_page_the_basic_environment_is_ready_5d1426` | The basic environment is ready（基准无中文） |  |
| `new_ui_page_fail_3e3c80` | fail（基准无中文） |  |
| `new_ui_page_install_087db6` | Install（基准无中文） |  |
| `new_ui_page_install_openjdk_17_jadx_apktool_smali_and_baksmali_d_595960` | Install stable OpenJDK 25, JADX, Apktool, smali, and baksmali; reserve 768 MB of free space（基准无中文） |  |
| `new_ui_page_installing_411642` | Installing（基准无中文） |  |
| `new_ui_page_not_installed_yet_e9c3e3` | Not installed yet（基准无中文） |  |
| `new_ui_page_not_checked_yet_039989` | Not checked yet（基准无中文） |  |
| `new_ui_page_workspace_mount_exception_fc0ef2` | Workspace mount exception（基准无中文） |  |
| `new_ui_page_tool_a72ef1` | tool（基准无中文） |  |
| `new_ui_page_enabled_25d284` | Enabled（基准无中文） |  |
| `new_ui_page_installed_eb88ff` | Installed（基准无中文） |  |
| `new_ui_page_ready_f2afde` | Ready（基准无中文） |  |
| `new_ui_page_covered_model_automatic_capabilities_3fa7d4` | Covered model automatic capabilities（基准无中文） |  |
| `new_ui_page_exceeded_the_1_mib_limit_please_delete_120a63` | Exceeded the 1 MiB limit, please delete（基准无中文） |  |
| `new_ui_page_the_installation_of_common_tools_has_not_been_comple_d7f7c2` | The installation of common tools has not been completed, you can continue from the current progress（基准无中文） |  |
| `new_ui_page_the_current_root_environment_cannot_create_an_isolat_4ca00a` | The current Root environment cannot create an isolated mount namespace or chroot（基准无中文） |  |
| `new_ui_page_current_model_a0af8f` | default model（基准无中文） |  |
| `new_ui_page_busy_0212cc` | Busy（基准无中文） |  |
| `new_ui_page_retrieving_a880c9` | Retrieving...（基准无中文） |  |
| `new_ui_page_support_thinking_5b9e4c` | Supports Reasoning（基准无中文） |  |
| `new_ui_page_no_description_2070d9` | No description（基准无中文） |  |
| `new_ui_page_there_is_no_model_yet_please_pull_it_from_the_remote_ced865` | There is no model yet, please pull it from the remote end or add it manually.（基准无中文） |  |
| `new_ui_page_replace_855241` | replace（基准无中文） |  |
| `new_ui_page_unsaved_changes_376474` | Unsaved changes（基准无中文） |  |
| `new_ui_page_not_enabled_8bb38e` | Not enabled（基准无中文） |  |
| `new_ui_page_no_matching_model_found_ae7e96` | No matching model found（基准无中文） |  |
| `new_ui_page_root_permission_is_not_obtained_please_authorize_eta_fdb6ab` | Root permission is not obtained, please authorize Baicodex in Root Manager（基准无中文） |  |
| `new_ui_page_examine_40ffb3` | examine（基准无中文） |  |
| `new_ui_page_under_inspection_9908c9` | Under inspection（基准无中文） |  |
| `new_ui_page_check_core_commands_workspace_mounts_shared_storage__a8ce44` | Check core commands, workspace mounts, shared storage and remaining space（基准无中文） |  |
| `new_ui_page_opening_web_page_5f7c08` | Opening web page（基准无中文） |  |
| `new_ui_page_checking_skill_packs_42134c` | Checking skill packs（基准无中文） |  |
| `new_ui_page_verifying_and_installing_please_wait_6d7c8c` | Verifying and installing, please wait.（基准无中文） |  |
| `new_ui_page_no_application_can_open_the_current_webpage_faef56` | No application can open the current webpage（基准无中文） |  |
| `new_ui_page_add_model_532a64` | Add model（基准无中文） |  |
| `new_ui_page_clear_84fcd7` | Clear（基准无中文） |  |
| `new_ui_page_the_environment_is_normal_77b826` | The environment is normal（基准无中文） |  |
| `new_ui_page_environment_needs_to_be_checked_2a714a` | Environment needs to be checked（基准无中文） |  |
| `new_ui_page_open_with_external_application_ab3d4c` | Open with external application（基准无中文） |  |
| `new_ui_page_continue_installation_62da0c` | Continue installation（基准无中文） |  |
| `new_ui_page_edit_model_29e31e` | Edit model（基准无中文） |  |
| `new_ui_page_custom_model_25be0f` | custom model（基准无中文） |  |
| `new_ui_page_set_as_current_model_183d7d` | Set as default model（基准无中文） |  |
| `new_ui_page_please_complete_the_linux_basic_tool_installation_fi_2ab81b` | Please complete the Linux basic tool installation first（基准无中文） |  |
| `new_ui_page_the_remote_end_did_not_return_a_usable_conversation__781487` | The remote end did not return a usable conversation model, the existing model has been retained（基准无中文） |  |
| `new_ui_page_select_zip_skills_package_982a44` | Select ZIP skills package（基准无中文） |  |
| `new_ui_page_select_the_skill_pack_containing_skill_md_18af9d` | Select the skill pack containing SKILL.md（基准无中文） |  |
| `new_ui_page_reset_3d8134` | reset（基准无中文） |  |
| `new_ui_page_reset_session_911448` | Reset session（基准无中文） |  |
| `new_ui_page_requires_root_and_magisk_kernelsu_or_apatch_busybox_47166a` | Requires Root and Magisk, KernelSU or APatch BusyBox（基准无中文） |  |
| `new_ui_page_abnormal_5caf27` | abnormal（基准无中文） |  |
| `new_ui_page_accessibility_protection_request_was_denied_by_the_s_34c699` | Accessibility protection request was denied by the system（基准无中文） |  |
| `new_ui_page_add_to_94191c` | Add to（基准无中文） |  |
| `new_ui_page_authorized_284cc0` | Authorized（基准无中文） |  |
| `new_ui_page_base_url_must_be_a_valid_http_s_address_0e7d58` | Base URL must be a valid HTTP(S) address（基准无中文） |  |
| `new_ui_page_can_t_open_default_assistant_settings_02c66f` | Can\'t open default assistant settings（基准无中文） |  |
| `new_ui_page_configuration_d7d7ce` | Configuration（基准无中文） |  |
| `new_ui_page_configuration_write_failed_8c2554` | Configuration write failed（基准无中文） |  |
| `new_ui_page_create_fcbd09` | create（基准无中文） |  |
| `new_ui_page_create_new_provider_36cab9` | Create new provider（基准无中文） |  |
| `new_ui_page_created_62cfc5` | Created（基准无中文） |  |
| `new_ui_page_created_and_set_as_current_lsposed_service_is_not_co_baa03d` | Created and set as current, LSPosed service is not connected（基准无中文） |  |
| `new_ui_page_created_set_current_and_synced_a99010` | Created, set current and synced（基准无中文） |  |
| `new_ui_page_didn_t_get_root_permissions_23efb3` | Didn\'t get root permissions（基准无中文） |  |
| `new_ui_page_document_49deaf` | document（基准无中文） |  |
| `new_ui_page_enter_path_ec5f01` | Enter path（基准无中文） |  |
| `new_ui_page_eta_is_executing_032532` | Baicodex is executing…（基准无中文） |  |
| `new_ui_page_folder_46ecac` | folder（基准无中文） |  |
| `new_ui_page_google_app_is_already_a_system_priv_app_4f33b0` | Google App is already a system priv-app（基准无中文） |  |
| `new_ui_page_google_app_not_installed_2e3e55` | Google App not installed（基准无中文） |  |
| `new_ui_page_help_me_open_wechat_65c265` | Help me open WeChat（基准无中文） |  |
| `new_ui_page_hide_bb0e7e` | hide（基准无中文） |  |
| `new_ui_page_kernelsu_needs_to_enable_metamodule_support_first_5d29de` | KernelSU needs to enable metamodule support first（基准无中文） |  |
| `new_ui_page_leave_it_to_eta_to_finish_3d378f` | Leave it to Baicodex to finish.（基准无中文） |  |
| `new_ui_page_magisk_or_kernelsu_not_detected_ae18c5` | Magisk or KernelSU not detected（基准无中文） |  |
| `new_ui_page_missing_2fe9b7` | Missing（基准无中文） |  |
| `new_ui_page_model_98fd0c` | Model（基准无中文） |  |
| `new_ui_page_name_cannot_be_empty_ca8984` | Name cannot be empty（基准无中文） |  |
| `new_ui_page_no_matching_provider_found_be81e9` | No matching provider found（基准无中文） |  |
| `new_ui_page_normal_f78d03` | normal（基准无中文） |  |
| `new_ui_page_not_configured_63595e` | Not configured（基准无中文） |  |
| `new_ui_page_open_agent_browser_to_search_and_summarize_today_s_t_bbf6ba` | Open Agent Browser to search and summarize today’s technology news highlights（基准无中文） |  |
| `new_ui_page_picture_be8da6` | picture（基准无中文） |  |
| `new_ui_page_please_grant_eta_root_permissions_in_kernelsu_7b1bc8` | Please grant Baicodex root permissions in KernelSU（基准无中文） |  |
| `new_ui_page_please_grant_eta_root_permissions_in_magisk_298c7d` | Please grant Baicodex root permissions in Magisk（基准无中文） |  |
| `new_ui_page_processing_dde1db` | Processing...（基准无中文） |  |
| `new_ui_page_read_proc_meminfo_and_proc_pressure_focus_on_analyzi_43156d` | Read /proc/meminfo and /proc/pressure/, focus on analyzing PSI (Pressure Stall Information) indicators, and summarize the current memory pressure and system status（基准无中文） |  |
| `new_ui_page_remove_provider_9f848f` | Remove provider（基准无中文） |  |
| `new_ui_page_reset_a0cc65` | Reset（基准无中文） |  |
| `new_ui_page_reset_built_in_configuration_35b6ec` | Reset built-in configuration（基准无中文） |  |
| `new_ui_page_resetting_616090` | Resetting...（基准无中文） |  |
| `new_ui_page_save_configuration_817af1` | Save configuration（基准无中文） |  |
| `new_ui_page_saved_and_set_as_current_lsposed_service_not_connect_08da2c` | Saved and set as current, LSPosed service not connected（基准无中文） |  |
| `new_ui_page_saved_current_and_synced_95dac1` | Saved, current and synced（基准无中文） |  |
| `new_ui_page_saved_provider_not_enabled_7afa54` | Saved (disabled)（基准无中文） |  |
| `new_ui_page_selected_0a3020` | selected（基准无中文） |  |
| `new_ui_page_send_1214d6` | send（基准无中文） |  |
| `new_ui_page_set_as_current_df334e` | Set as current（基准无中文） |  |
| `new_ui_page_set_as_default_digital_assistant_dd2078` | Set as default digital assistant（基准无中文） |  |
| `new_ui_page_show_71b677` | show（基准无中文） |  |
| `new_ui_page_stop_a17f70` | stop（基准无中文） |  |
| `new_ui_page_sure_f526c8` | Sure（基准无中文） |  |
| `new_ui_page_system_default_assistant_576746` | System default assistant（基准无中文） |  |
| `new_ui_page_take_a_screenshot_and_describe_the_current_screen_555fbd` | Take a screenshot and describe the current screen（基准无中文） |  |
| `new_ui_page_testing_f43705` | Testing...（基准无中文） |  |
| `new_ui_page_the_accessibility_protection_backend_is_unavailable__e50b64` | The accessibility protection backend is unavailable, please confirm that the system scope is enabled and restart（基准无中文） |  |
| `new_ui_page_the_installation_is_complete_and_will_take_effect_af_82329a` | The installation is complete and will take effect after restarting.（基准无中文） |  |
| `new_ui_page_there_is_currently_no_model_provider_please_add_one_78ab6a` | There is currently no model provider, please add one.（基准无中文） |  |
| `new_ui_page_this_message_and_subsequent_content_will_be_replaced_086779` | This message and subsequent content will be replaced after sending（基准无中文） |  |
| `new_ui_page_this_message_will_be_replaced_after_sending_fb95e4` | This message will be replaced after sending（基准无中文） |  |
| `new_ui_page_unauthorized_86bddc` | Unauthorized（基准无中文） |  |
| `new_ui_page_use_standard_chat_completions_ee4b1a` | Uses the Chat Completions API（基准无中文） |  |
| `new_ui_page_using_typed_items_with_semantic_streaming_events_f9c906` | Uses the Responses API with typed Items and semantic streaming events（基准无中文） |  |
| `new_ui_tool_ui_agent_browser_a66bd5` | Agent browser（基准无中文） |  |
| `new_ui_tool_ui_coloros_notes_6c324c` | ColorOS Notes（基准无中文） |  |
| `new_ui_tool_ui_coloros_recording_a4e425` | ColorOS recording（基准无中文） |  |
| `new_ui_tool_ui_coloros_system_memory_eff961` | ColorOS system memory（基准无中文） |  |
| `new_ui_tool_ui_qq_chat_pictures_e21bf9` | QQ chat pictures（基准无中文） |  |
| `new_ui_tool_ui_wi_fi_password_80e9a4` | Wi‑Fi password（基准无中文） |  |
| `new_ui_tool_ui_user_root_shell_conversational_execution_and_asy_13c2ab` | 执行命令或复用持久 Shell 会话 |  |
| `new_ui_tool_ui_download_history_8494d7` | Download history（基准无中文） |  |
| `new_ui_tool_ui_personal_order_25e4c9` | Personal order（基准无中文） |  |
| `new_ui_tool_ui_retrieve_recording_files_from_system_media_libra_314c4d` | Retrieve recording files from system media library（基准无中文） |  |
| `new_ui_tool_ui_session_terminal_09c6e6` | session terminal（基准无中文） |  |
| `new_ui_tool_ui_save_location_c29782` | save location（基准无中文） |  |
| `new_ui_tool_ui_modify_system_settings_ae1f4c` | Modify system settings（基准无中文） |  |
| `new_ui_tool_ui_modify_android_settings_keys_91a37e` | Modify Android Settings keys（基准无中文） |  |
| `new_ui_tool_ui_stop_freeze_or_unfreeze_apps_a27438` | Stop, freeze or unfreeze apps（基准无中文） |  |
| `new_ui_tool_ui_health_summary_951c0b` | health summary（基准无中文） |  |
| `new_ui_tool_ui_share_files_a3b376` | Share files（基准无中文） |  |
| `new_ui_tool_ui_memory_ranking_408ca1` | Memory ranking（基准无中文） |  |
| `new_ui_tool_ui_write_or_overwrite_mobile_files_29fae4` | Write or overwrite mobile files（基准无中文） |  |
| `new_ui_tool_ui_write_file_e620fd` | write file（基准无中文） |  |
| `new_ui_tool_ui_paged_to_read_or_retrieve_long_term_memory_in_me_88afc4` | Paged to read or retrieve long-term memory in MEMORY.md（基准无中文） |  |
| `new_ui_tool_ui_list_directory_contents_feff30` | List directory contents（基准无中文） |  |
| `new_ui_tool_ui_list_directory_96e765` | list directory（基准无中文） |  |
| `new_ui_tool_ui_clipboard_history_b377bb` | Clipboard history（基准无中文） |  |
| `new_ui_tool_ui_only_extract_verification_codes_from_recent_sms__0fb8c1` | Only extract verification codes from recent SMS messages（基准无中文） |  |
| `new_ui_tool_ui_start_the_specified_package_name_or_application__beabff` | Start the specified package name or application name（基准无中文） |  |
| `new_ui_tool_ui_media_control_585edc` | media control（基准无中文） |  |
| `new_ui_tool_ui_storage_ranking_86a16c` | Storage ranking（基准无中文） |  |
| `new_ui_tool_ui_partially_update_append_or_clear_long_term_memor_c1bab6` | Partially update, append or clear long-term memory（基准无中文） |  |
| `new_ui_tool_ui_app_usage_statistics_ee20d3` | App usage statistics（基准无中文） |  |
| `new_ui_tool_ui_application_status_930ff0` | Application status（基准无中文） |  |
| `new_ui_tool_ui_current_location_b458ea` | Current location（基准无中文） |  |
| `new_ui_tool_ui_recording_summary_2fe550` | Recording summary（基准无中文） |  |
| `new_ui_tool_ui_wechat_chat_pictures_72b268` | WeChat chat pictures（基准无中文） |  |
| `new_ui_tool_ui_open_app_7c65e7` | Open App（基准无中文） |  |
| `new_ui_tool_ui_open_the_notification_bar_quick_settings_and_oth_5e51cf` | Open the notification bar, quick settings and other panels（基准无中文） |  |
| `new_ui_tool_ui_perform_up_down_left_and_right_swipe_gestures_3ef0de` | Perform up, down, left, and right swipe gestures（基准无中文） |  |
| `new_ui_tool_ui_execute_command_bf1627` | execute command（基准无中文） |  |
| `new_ui_tool_ui_give_the_current_web_page_viewport_to_the_visual_f62274` | Give the current web page viewport to the visual model（基准无中文） |  |
| `new_ui_tool_ui_explicitly_hand_over_links_or_deep_links_to_exte_35ff26` | Explicitly hand over links or deep links to external applications（基准无中文） |  |
| `new_ui_tool_ui_summarize_recent_app_usage_by_foreground_duratio_b346c8` | Summarize recent app usage by foreground duration（基准无中文） |  |
| `new_ui_tool_ui_search_text_messages_by_sender_or_text_keywords_e14363` | Search text messages by sender or text keywords（基准无中文） |  |
| `new_ui_tool_ui_retrieve_calls_by_number_or_contact_name_2ce431` | Retrieve calls by number or contact name（基准无中文） |  |
| `new_ui_tool_ui_query_installed_applications_by_name_or_package__32b004` | Query installed applications by name or package name（基准无中文） |  |
| `new_ui_tool_ui_click_by_coordinate_area_2ad961` | Click by coordinate area（基准无中文） |  |
| `new_ui_tool_ui_set_by_media_alarm_clock_ringtone_and_other_chan_3fcc3e` | Set by media, alarm clock, ringtone and other channels（基准无中文） |  |
| `new_ui_tool_ui_retrieve_pictures_by_file_name_or_album_path_c08236` | Retrieve pictures by file name or album path（基准无中文） |  |
| `new_ui_tool_ui_click_on_the_most_recently_observed_node_b4cf5a` | Click on the most recently observed node（基准无中文） |  |
| `new_ui_tool_ui_search_events_by_title_location_or_description_1afd77` | Search events by title, location or description（基准无中文） |  |
| `new_ui_tool_ui_search_audio_by_title_filename_or_author_82e20d` | Search audio by title, filename or author（基准无中文） |  |
| `new_ui_tool_ui_button_02eafa` | button（基准无中文） |  |
| `new_ui_tool_ui_extract_rendered_text_lists_and_links_8bdcdd` | Extract rendered text, lists and links（基准无中文） |  |
| `new_ui_tool_ui_search_apps_897fdf` | Search apps（基准无中文） |  |
| `new_ui_tool_ui_play_pause_and_switch_songs_without_operating_th_311cb8` | Play, pause, and switch songs without operating the interface（基准无中文） |  |
| `new_ui_tool_ui_organize_memory_2b08eb` | organize memory（基准无中文） |  |
| `new_ui_tool_ui_calendar_events_970349` | Calendar events（基准无中文） |  |
| `new_ui_tool_ui_time_and_location_693893` | time and location（基准无中文） |  |
| `new_ui_tool_ui_recently_applied_08f74c` | Recently applied（基准无中文） |  |
| `new_ui_tool_ui_bounded_reading_and_filtering_of_recent_logs_0a268a` | Bounded reading and filtering of recent logs（基准无中文） |  |
| `new_ui_tool_ui_find_click_and_enter_page_elements_8f102d` | Find, click and enter page elements（基准无中文） |  |
| `new_ui_tool_ui_check_application_data_and_cache_usage_837e9f` | Check application, data and cache usage（基准无中文） |  |
| `new_ui_tool_ui_view_the_currently_most_occupied_processes_8646c4` | View the currently most occupied processes（基准无中文） |  |
| `new_ui_tool_ui_view_recently_opened_apps_and_times_bf9d50` | View recently opened apps and times（基准无中文） |  |
| `new_ui_tool_ui_retrieve_recent_pictures_in_qq_chat_picture_cach_b8f009` | Retrieve recent pictures in QQ chat picture cache（基准无中文） |  |
| `new_ui_tool_ui_retrieve_notes_to_dos_and_text_content_e806d7` | Retrieve notes, to-dos and text content（基准无中文） |  |
| `new_ui_tool_ui_retrieve_takeout_shopping_express_delivery_ticke_f8d002` | Retrieve takeout, shopping, express delivery, tickets and travel orders（基准无中文） |  |
| `new_ui_tool_ui_retrieve_collected_information_and_its_structure_9c1c71` | Retrieve collected information and its structured associated content（基准无中文） |  |
| `new_ui_tool_ui_retrieve_transcribed_summaries_and_notes_associa_9cb00f` | Retrieve transcribed summaries and notes associated with recordings（基准无中文） |  |
| `new_ui_tool_ui_retrieve_recent_pictures_in_wechat_chat_picture__ab66f7` | Retrieve recent pictures in WeChat chat picture cache（基准无中文） |  |
| `new_ui_tool_ui_retrieve_the_last_7_days_of_notifications_saved__643e43` | Retrieve the last 7 days of notifications saved locally after authorization（基准无中文） |  |
| `new_ui_tool_ui_retrieve_documents_and_files_from_shared_storage_7d6193` | Retrieve documents and files from shared storage（基准无中文） |  |
| `new_ui_tool_ui_retrieve_normal_recordings_and_call_recordings_55c192` | Retrieve normal recordings and call recordings（基准无中文） |  |
| `new_ui_tool_ui_retrieve_system_download_tasks_and_files_3301b9` | Retrieve system download tasks and files（基准无中文） |  |
| `new_ui_tool_ui_retrieve_location_information_from_system_memory_52ea48` | Retrieve location information from system memory（基准无中文） |  |
| `new_ui_tool_ui_retrieve_clipboard_contents_saved_by_system_inpu_1dc9db` | Retrieve clipboard contents saved by system input method（基准无中文） |  |
| `new_ui_tool_ui_retrieve_contact_name_and_open_address_6dacc5` | Retrieve contact name and open address（基准无中文） |  |
| `new_ui_tool_ui_summarize_steps_sleep_exercise_and_body_metrics_6ff66f` | Summarize steps, sleep, exercise and body metrics（基准无中文） |  |
| `new_ui_tool_ui_activity_timer_36f107` | Activity timer（基准无中文） |  |
| `new_ui_tool_ui_slide_3723aa` | slide（基准无中文） |  |
| `new_ui_tool_ui_scroll_220e68` | scroll（基准无中文） |  |
| `new_ui_tool_ui_scroll_the_page_or_specify_a_node_83ab24` | Scroll the page or specify a node（基准无中文） |  |
| `new_ui_tool_ui_click_element_7a3d91` | click element（基准无中文） |  |
| `new_ui_tool_ui_click_area_cbaa08` | click area（基准无中文） |  |
| `new_ui_tool_ui_open_with_app_32c24e` | Open with app（基准无中文） |  |
| `new_ui_tool_ui_directly_create_system_timers_up_to_24_hours_87c476` | Directly create system timers up to 24 hours（基准无中文） |  |
| `new_ui_tool_ui_create_a_system_alarm_directly_and_open_the_cloc_9aa214` | Create a system alarm directly, and open the clock to confirm if it fails.（基准无中文） |  |
| `new_ui_tool_ui_directly_execute_a_single_shell_command_c40cef` | Directly execute a single shell command（基准无中文） |  |
| `new_ui_tool_ui_directly_control_wi_fi_or_bluetooth_4fa0b9` | Directly control Wi‑Fi or Bluetooth（基准无中文） |  |
| `new_ui_tool_ui_album_pictures_23bcc2` | Album pictures（基准无中文） |  |
| `new_ui_tool_ui_short_message_17e1a4` | Short message（基准无中文） |  |
| `new_ui_tool_ui_open_web_pages_off_screen_and_keep_a_takeover_br_72972e` | Open web pages off-screen and keep a takeover browsing session（基准无中文） |  |
| `new_ui_tool_ui_wait_for_the_specified_text_to_appear_on_the_scr_43f9b0` | Wait for the specified text to appear on the screen（基准无中文） |  |
| `new_ui_tool_ui_wait_for_text_9e9a54` | Wait for text（基准无中文） |  |
| `new_ui_tool_ui_system_recording_15eb19` | System recording（基准无中文） |  |
| `new_ui_tool_ui_system_log_096733` | System log（基准无中文） |  |
| `new_ui_tool_ui_system_panel_b0f7a3` | System panel（基准无中文） |  |
| `new_ui_tool_ui_network_switch_834347` | network switch（基准无中文） |  |
| `new_ui_tool_ui_network_status_6bd556` | network status（基准无中文） |  |
| `new_ui_tool_ui_web_page_interaction_331b3f` | Web page interaction（基准无中文） |  |
| `new_ui_tool_ui_watch_the_screen_e70f2a` | Watch the screen（基准无中文） |  |
| `new_ui_tool_ui_device_status_567a4c` | Device status（基准无中文） |  |
| `new_ui_tool_ui_equipment_environment_1026ec` | Equipment environment（基准无中文） |  |
| `new_ui_tool_ui_set_timer_aee60c` | Set timer（基准无中文） |  |
| `new_ui_tool_ui_set_alarm_25ca3c` | Set alarm（基准无中文） |  |
| `new_ui_tool_ui_set_volume_85a691` | Set volume（基准无中文） |  |
| `new_ui_tool_ui_read_pictures_ae993b` | Read pictures（基准无中文） |  |
| `new_ui_tool_ui_read_pictures_of_known_paths_and_hand_them_over__7f9569` | Read pictures of known paths and hand them over to the visual model for interpretation（基准无中文） |  |
| `new_ui_tool_ui_read_the_current_node_and_attach_the_original_im_df1fec` | Read the current node and attach the original image if necessary（基准无中文） |  |
| `new_ui_tool_ui_read_the_current_notification_title_and_text_0faee7` | Read the current notification title and text（基准无中文） |  |
| `new_ui_tool_ui_read_the_network_credentials_saved_by_the_phone_96d43a` | Read the network credentials saved by the phone（基准无中文） |  |
| `new_ui_tool_ui_read_the_contents_of_mobile_phone_files_bf3066` | Read the contents of mobile phone files（基准无中文） |  |
| `new_ui_tool_ui_read_the_specified_settings_key_496975` | Read the specified Settings key（基准无中文） |  |
| `new_ui_tool_ui_read_file_dc995c` | read file（基准无中文） |  |
| `new_ui_tool_ui_read_the_alarm_clock_that_has_been_created_in_th_2320d6` | Read the alarm clock that has been created in the clock（基准无中文） |  |
| `new_ui_tool_ui_read_running_or_paused_timers_3437c8` | Read running or paused timers（基准无中文） |  |
| `new_ui_tool_ui_read_power_memory_storage_and_system_version_c501d5` | Read power, memory, storage and system version（基准无中文） |  |
| `new_ui_tool_ui_read_the_closest_location_the_system_already_has_255a6c` | Read the closest location the system already has（基准无中文） |  |
| `new_ui_tool_ui_read_system_time_and_recent_location_b9f4ae` | Read system time and recent location（基准无中文） |  |
| `new_ui_tool_ui_read_system_settings_d455ce` | Read system settings（基准无中文） |  |
| `new_ui_tool_ui_read_networking_method_and_current_wi_fi_status_68016a` | Read networking method and current Wi‑Fi status（基准无中文） |  |
| `new_ui_tool_ui_read_memory_979135` | Read memory（基准无中文） |  |
| `new_ui_tool_ui_read_notification_7fdc09` | read notification（基准无中文） |  |
| `new_ui_tool_ui_read_lock_screen_do_not_disturb_audio_output_and_9260b8` | Read lock screen, do not disturb, audio output and external screen status（基准无中文） |  |
| `new_ui_tool_ui_read_verification_code_7d1121` | Read verification code（基准无中文） |  |
| `new_ui_tool_ui_enter_text_ae47ab` | Enter text（基准无中文） |  |
| `new_ui_tool_ui_type_text_summary` | Replace, append or clear text and optionally submit; the result is read back（基准无中文） |  |
| `new_ui_tool_ui_system_buttons_such_as_return_homepage_recent_ta_1b4cf0` | System buttons such as return, homepage, recent tasks, etc.（基准无中文） |  |
| `new_ui_tool_ui_notification_history_95d015` | Notification history（基准无中文） |  |
| `new_ui_tool_ui_address_book_9070cb` | Address book（基准无中文） |  |
| `new_ui_tool_ui_call_history_88e57b` | call history（基准无中文） |  |
| `new_ui_tool_ui_long_press_f7a417` | Long press（基准无中文） |  |
| `new_ui_tool_ui_long_press_on_coordinates_or_elements_796384` | Long press on coordinates or elements（基准无中文） |  |
| `new_ui_tool_ui_alarm_clock_schedule_acae32` | alarm clock schedule（基准无中文） |  |
| `new_ui_tool_ui_read_web_pages_4f0bb9` | read web pages（基准无中文） |  |
| `new_ui_tool_ui_audio_file_1ccf2e` | audio file（基准无中文） |  |
| `new_ui_tool_ui_page_screenshot_c823a2` | Page screenshot（基准无中文） |  |
| `new_ui_state_ui_root_is_not_available_and_the_path_cannot_be_ver_fc4c81` | Root is not available and the path cannot be verified.（基准无中文） |  |
| `new_ui_state_ui_skill_md_is_missing_required_information_or_is_i_debe6e` | SKILL.md is missing required information or is in an invalid format.（基准无中文） |  |
| `new_ui_state_ui_skill_md_not_found_in_zip_a57975` | SKILL.md not found in ZIP.（基准无中文） |  |
| `new_ui_state_ui_the_zip_content_has_changed_please_reselect_and__ab8b12` | The ZIP content has changed, please reselect and confirm the skill you want to replace.（基准无中文） |  |
| `new_ui_state_ui_only_read_when_the_agent_calls_the_tool_8cf77b` | Only read when the Agent calls the tool（基准无中文） |  |
| `new_ui_state_ui_only_supports_normal_files_and_folders_4adea0` | Only supports normal files and folders（基准无中文） |  |
| `new_ui_state_ui_to_open_13ec17` | to open（基准无中文） |  |
| `new_ui_state_ui_to_authorize_762ec4` | to authorize（基准无中文） |  |
| `new_ui_state_ui_go_to_settings_1f2998` | Go to settings（基准无中文） |  |
| `new_ui_state_ui_built_in_skills_with_the_same_name_are_protected_446ad3` | Built-in skills with the same name are protected and cannot be replaced by ZIP.（基准无中文） |  |
| `new_ui_state_ui_the_target_with_the_same_name_is_not_a_user_skil_00474b` | The target with the same name is not a user skill that can be safely replaced and existing files are not overwritten.（基准无中文） |  |
| `new_ui_state_ui_the_installation_failed_and_automatic_recovery_d_0d9e01` | The installation failed and automatic recovery did not complete completely. Baicodex has retained a recovery backup in the application private directory. Please check the skill list first and stop the installation.（基准无中文） |  |
| `new_ui_state_ui_conversation_switched_selected_path_not_added_5bf91e` | Conversation switched, selected path not added（基准无中文） |  |
| `new_ui_state_ui_the_selected_file_is_not_a_valid_zip_package_bff052` | The selected file is not a valid ZIP package.（基准无中文） |  |
| `new_ui_state_ui_the_selected_path_has_been_added_42b432` | The selected path has been added（基准无中文） |  |
| `new_ui_state_ui_the_skill_pack_contains_an_unsafe_file_path_and__d8cfc0` | The skill pack contains an unsafe file path and was not installed.（基准无中文） |  |
| `new_ui_state_ui_the_skill_pack_exceeds_the_safe_size_or_file_num_42e151` | The skill pack exceeds the safe size or file number limit.（基准无中文） |  |
| `new_ui_state_ui_start_logging_searchable_notification_history_af_b36af6` | Start logging searchable notification history after authorization（基准无中文） |  |
| `new_ui_state_ui_file_path_reference_requires_opening_the_termina_deca4c` | File path reference requires opening the terminal and file tools first（基准无中文） |  |
| `new_ui_state_ui_unable_to_save_skills_original_skills_have_been__9d4748` | Unable to save skills, original skills have been automatically restored.（基准无中文） |  |
| `new_ui_state_ui_unable_to_obtain_the_real_path_please_select_fro_32f367` | Unable to obtain the real path, please select from "Internal Storage" or enter the path manually（基准无中文） |  |
| `new_ui_state_ui_unable_to_open_selection_9f0004` | Unable to open selection（基准无中文） |  |
| `new_ui_state_ui_the_selected_file_cannot_be_read_please_select_a_7265b9` | The selected file cannot be read, please select again.（基准无中文） |  |
| `new_ui_state_ui_unable_to_read_this_image_please_try_again_or_us_d94978` | Unable to read this image, please try again or use another image（基准无中文） |  |
| `new_ui_state_ui_unnamed_skill_a58008` | Unnamed skill（基准无中文） |  |
| `new_ui_state_ui_the_local_zip_must_contain_only_one_skill_b89daf` | The local ZIP must contain only one skill.（基准无中文） |  |
| `new_ui_state_ui_natively_bounded_storage_of_last_7_days_of_notif_ca7f01` | Natively bounded storage of last 7 days of notifications, only read when the tool is called（基准无中文） |  |
| `new_ui_state_ui_model_switching_failed_please_try_again_later_4af439` | Model switching failed, please try again later（基准无中文） |  |
| `new_ui_state_ui_used_to_understand_the_location_of_mobile_phones_af52e9` | Used to understand the location of mobile phones on demand（基准无中文） |  |
| `new_ui_state_ui_system_location_service_is_turned_off_3902e7` | System location service is turned off（基准无中文） |  |
| `new_ui_state_ui_memory_save_failed_1f501e` | Memory save failed（基准无中文） |  |
| `new_ui_state_ui_memory_saved_a2c61c` | memory saved（基准无中文） |  |
| `new_ui_state_ui_memory_cleared_b415bb` | memory cleared（基准无中文） |  |
| `new_ui_state_ui_memory_switch_failed_to_save_83b5d6` | Memory switch failed to save（基准无中文） |  |
| `new_ui_state_ui_memory_clearing_failed_7f0aba` | Memory clearing failed（基准无中文） |  |
| `new_ui_state_ui_please_configure_the_model_provider_and_model_fi_a36e15` | Please configure the model provider and model first（基准无中文） |  |
| `new_ui_state_ui_please_enter_a_valid_absolute_path_6afeb4` | Please enter a valid absolute path（基准无中文） |  |
| `new_ui_state_ui_failed_to_read_memory_please_try_again_later_caeaa6` | Failed to read memory, please try again later（基准无中文） |  |
| `new_ui_state_ui_the_path_does_not_exist_or_is_no_longer_accessib_a9776e` | The path does not exist or is no longer accessible（基准无中文） |  |
| `new_ui_state_ui_path_verification_timed_out_please_try_again_703687` | Path verification timed out, please try again（基准无中文） |  |
| `new_ui_state_ui_the_earlier_context_has_been_compressed_and_will_cf6c86` | The earlier context has been compressed and will be restarted with this message（基准无中文） |  |
| `new_ui_state_ui_the_selected_project_type_does_not_match_3a5c49` | The selected project type does not match（基准无中文） |  |
| `new_ui_skill_deleted_message` | “%1$s” was removed from Baicodex.（基准无中文） | `%1$s` |
| `new_ui_skill_enabled_message` | “%1$s” is enabled and will be available from the next conversation turn.（基准无中文） | `%1$s` |
| `new_ui_settings_open_assistant_failed` | Couldn\'t open default assistant settings（基准无中文） |  |
| `new_ui_settings_model_not_selected` | No model selected（基准无中文） |  |
| `new_ui_settings_not_configured` | Not configured（基准无中文） |  |
| `new_ui_status_authorized` | Authorized（基准无中文） |  |
| `new_ui_status_unauthorized` | Not authorized（基准无中文） |  |
| `new_ui_status_enabled` | Enabled（基准无中文） |  |
| `new_ui_status_disabled` | Disabled（基准无中文） |  |
| `new_ui_accessibility_protection_unavailable` | The accessibility protection backend is unavailable. Enable the system scope and restart（基准无中文） |  |
| `new_ui_accessibility_protection_rejected` | The system rejected the accessibility protection request（基准无中文） |  |
| `new_ui_settings_write_failed` | Couldn\'t save settings（基准无中文） |  |
| `new_ui_status_processing` | Processing…（基准无中文） |  |
| `new_ui_power_assistant_system_default` | System default assistant（基准无中文） |  |
| `new_ui_provider_error` | Failed: %1$s（基准无中文） | `%1$s` |
| `new_ui_provider_save_failed` | Couldn\'t save provider（基准无中文） |  |
| `new_ui_provider_delete_failed` | Couldn\'t delete provider（基准无中文） |  |
| `new_ui_provider_reset_failed` | Couldn\'t reset provider（基准无中文） |  |
| `new_ui_provider_delete_summary` | “%1$s” will be permanently deleted.（基准无中文） | `%1$s` |
| `new_ui_provider_reset_summary` | Restore the default settings and official model catalog for “%1$s”. The API key will be kept.（基准无中文） | `%1$s` |
| `new_ui_provider_models_endpoint_summary` | Read the /models list from %1$s（基准无中文） | `%1$s` |
| `new_ui_provider_models_up_to_date` | Up to date, no new models（基准无中文） |  |
| `new_ui_provider_context_window_hint` | Pick a common size or type one; used to decide when to compact（基准无中文） |  |
| `new_ui_provider_context_window_invalid` | Enter a positive integer（基准无中文） |  |
| `new_ui_provider_context_window_value` | About %1$s tokens（基准无中文） | `%1$s` |
| `new_ui_provider_context_window_usage` | Conversations compact automatically as they approach this size（基准无中文） |  |
| `new_ui_remote_model_import_title` | Add models（基准无中文） |  |
| `new_ui_remote_model_import_summary` | %1$d new models available（基准无中文） | `%1$d` |
| `new_ui_remote_model_import_pick_hint` | Pick the models to add（基准无中文） |  |
| `new_ui_remote_model_import_confirm` | Add %1$d（基准无中文） | `%1$d` |
| `new_ui_provider_model_list_count` | Models (%1$d)（基准无中文） | `%1$d` |
| `new_ui_provider_model_list_matches` | Models (%1$d of %2$d match)（基准无中文） | `%1$d`, `%2$d` |
| `new_ui_provider_model_saved` | Saved: %1$s（基准无中文） | `%1$s` |
| `new_ui_provider_model_delete_summary` | “%1$s” will be permanently deleted.（基准无中文） | `%1$s` |
| `new_ui_provider_model_deleted` | Deleted: %1$s（基准无中文） | `%1$s` |
| `new_ui_provider_delete_models_pick_hint` | Pick models to delete（基准无中文） |  |
| `new_ui_provider_auto_reasoning_detected` | Detected automatically（基准无中文） |  |
| `new_ui_provider_auto_reasoning_unknown` | Auto: unsupported or unknown（基准无中文） |  |
| `new_ui_provider_context_tag` | %1$s context（基准无中文） | `%1$s` |
| `new_ui_provider_sync_failed` | Sync failed（基准无中文） |  |
| `new_ui_linux_installing` | Installing（基准无中文） |  |
| `new_ui_linux_ready` | Ready（基准无中文） |  |
| `new_ui_linux_distribution_title` | Linux distribution（基准无中文） |  |
| `new_ui_linux_distribution_alpine` | Alpine（基准无中文） |  |
| `new_ui_linux_distribution_alpine_summary` | Lightweight musl environment（基准无中文） |  |
| `new_ui_linux_distribution_debian` | Debian（基准无中文） |  |
| `new_ui_linux_distribution_debian_summary` | glibc environment with broader software compatibility（基准无中文） |  |
| `new_ui_linux_install_base` | Install base（基准无中文） |  |
| `new_ui_linux_install_base_tools` | Install base tools（基准无中文） |  |
| `new_ui_linux_upgrade_tools` | Upgrade tools（基准无中文） |  |
| `new_ui_linux_continue_installation` | Continue installation（基准无中文） |  |
| `new_ui_linux_download_install` | Download and install（基准无中文） |  |
| `new_ui_linux_not_checked` | Not checked（基准无中文） |  |
| `new_ui_linux_health_summary` | Check core commands, workspace mount, shared storage, and free space（基准无中文） |  |
| `new_ui_linux_busy` | Busy（基准无中文） |  |
| `new_ui_linux_checking` | Checking（基准无中文） |  |
| `new_ui_linux_repair` | Repair（基准无中文） |  |
| `new_ui_linux_check` | Check（基准无中文） |  |
| `new_ui_linux_apk_tools_ready` | JADX, Apktool, smali, and baksmali are ready. Apktool rebuilding is not yet supported（基准无中文） |  |
| `new_ui_linux_apk_tools_summary` | Install stable OpenJDK 25 and the latest stable JADX, Apktool, smali, and baksmali; requires 768 MB of free space（基准无中文） |  |
| `new_ui_linux_python_tools` | Python / uv environment（基准无中文） |  |
| `new_ui_linux_python_tools_summary` | Install the latest stable uv; uv downloads and manages Python versions and project environments as needed（基准无中文） |  |
| `new_ui_linux_python_tools_ready` | uv and the latest stable Python are ready（基准无中文） |  |
| `new_ui_linux_python_tools_summary_debian` | Install the latest stable uv; uv downloads and manages Python versions and project environments as needed（基准无中文） |  |
| `new_ui_linux_python_tools_ready_debian` | uv and the latest stable Python are ready（基准无中文） |  |
| `new_ui_linux_node_tools` | Node.js environment（基准无中文） |  |
| `new_ui_linux_node_tools_summary` | Install the latest stable Node.js and npm; prefer project-local dependencies and a user prefix for global tools（基准无中文） |  |
| `new_ui_linux_node_tools_ready` | Node.js and npm are ready（基准无中文） |  |
| `new_ui_linux_ssh_tools` | SSH remote access（基准无中文） |  |
| `new_ui_linux_ssh_tools_summary` | Install the full OpenSSH suite (sshd, ssh-keygen, ssh-agent, and sftp-server); the base environment already includes the ssh/scp/sftp client（基准无中文） |  |
| `new_ui_linux_ssh_tools_ready` | sshd, ssh-keygen, and ssh-agent are ready（基准无中文） |  |
| `new_ui_linux_profile_dependency_missing` | Install %1$s first（基准无中文） | `%1$s` |
| `new_ui_linux_profile_stage_checking` | Checking the Linux base environment（基准无中文） |  |
| `new_ui_linux_profile_stage_downloading` | Downloading %1$s（基准无中文） | `%1$s` |
| `new_ui_linux_profile_stage_downloading_percent` | Downloading %1$s · %2$d%%（基准无中文） | `%1$s`, `%2$d` |
| `new_ui_linux_profile_stage_installing` | Installing %1$s（基准无中文） | `%1$s` |
| `new_ui_linux_profile_stage_verifying` | Verifying %1$s（基准无中文） | `%1$s` |
| `new_ui_linux_profile_stage_complete` | Installation complete（基准无中文） |  |
| `new_ui_linux_profile_stage_failed` | %1$s failed. Try again later（基准无中文） | `%1$s` |
| `new_ui_linux_profile_installed` | %1$s installed（基准无中文） | `%1$s` |
| `new_ui_linux_profile_already_ready` | %1$s is already ready（基准无中文） | `%1$s` |
| `new_ui_linux_installed` | Installed（基准无中文） |  |
| `new_ui_linux_install` | Install（基准无中文） |  |
| `new_ui_linux_not_installed` | Not installed（基准无中文） |  |
| `new_ui_linux_base_ready` | Base environment ready（基准无中文） |  |
| `new_ui_linux_alpine_ready` | Alpine %1$s ready（基准无中文） | `%1$s` |
| `new_ui_linux_debian_not_installed` | Debian glibc environment is not installed（基准无中文） |  |
| `new_ui_linux_debian_base_ready` | Debian base environment ready（基准无中文） |  |
| `new_ui_linux_debian_ready` | Debian %1$s ready（基准无中文） | `%1$s` |
| `new_ui_linux_debian_requirements` | Requires Root and BusyBox from Magisk, KernelSU, or APatch（基准无中文） |  |
| `new_ui_linux_debian_tools_incomplete` | The Debian base is ready. Install common tools next（基准无中文） |  |
| `new_ui_linux_debian_agent_ready_summary` | Debian Trixie base tools are ready; Python, Node.js, and SSH can be installed separately as needed（基准无中文） |  |
| `new_ui_linux_requirements` | Requires Root and BusyBox from Magisk, KernelSU, or APatch（基准无中文） |  |
| `new_ui_linux_tools_incomplete` | The Alpine base is ready. Install common tools next（基准无中文） |  |
| `new_ui_linux_tools_upgrade_summary` | The base environment is available. Upgrade to add the latest Agent toolset（基准无中文） |  |
| `new_ui_linux_agent_ready_summary` | Basic tools such as rg, fd, Git, SSH, curl, jq and SQLite are installed; the Agent uses the selected Linux environment in /workspace（基准无中文） |  |
| `new_ui_linux_health_ok` | Environment healthy（基准无中文） |  |
| `new_ui_linux_workspace_error` | Workspace mount unavailable（基准无中文） |  |
| `new_ui_linux_health_needs_check` | Environment needs attention（基准无中文） |  |
| `new_ui_linux_missing_tools` | Missing %1$s（基准无中文） | `%1$s` |
| `new_ui_linux_workspace_available` | /workspace available（基准无中文） |  |
| `new_ui_linux_workspace_unavailable` | /workspace unavailable（基准无中文） |  |
| `new_ui_linux_sdcard_available` | /sdcard available（基准无中文） |  |
| `new_ui_linux_sdcard_unavailable` | /sdcard currently unavailable（基准无中文） |  |
| `new_ui_linux_space_remaining` | %1$s free（基准无中文） | `%1$s` |
| `new_ui_linux_progress_percent` | %1$s · %2$d%%（基准无中文） | `%1$s`, `%2$d` |
| `new_ui_linux_tool_progress_percent` | %1$s · %2$s %3$d%%（基准无中文） | `%1$s`, `%2$s`, `%3$d` |
| `new_ui_linux_tool` | Tool（基准无中文） |  |
| `new_ui_linux_already_ready` | The Linux tool environment is ready（基准无中文） |  |
| `new_ui_linux_base_install_complete` | Alpine %1$s base installed（基准无中文） | `%1$s` |
| `new_ui_linux_install_complete` | Alpine %1$s and common tools installed（基准无中文） | `%1$s` |
| `new_ui_linux_debian_already_ready` | The Debian glibc environment is already ready（基准无中文） |  |
| `new_ui_linux_debian_base_install_complete` | Debian %1$s base installed（基准无中文） | `%1$s` |
| `new_ui_linux_debian_install_complete` | Debian %1$s and common tools installed（基准无中文） | `%1$s` |
| `new_ui_linux_unsupported_abi` | Unsupported device architecture: %1$s（基准无中文） | `%1$s` |
| `new_ui_linux_root_unavailable` | Root access was not granted. Authorize Baicodex in your Root manager（基准无中文） |  |
| `new_ui_linux_busybox_unavailable` | No usable BusyBox or required applets were found in the Root environment（基准无中文） |  |
| `new_ui_linux_environment_unavailable` | The current Root environment cannot create an isolated mount namespace or chroot（基准无中文） |  |
| `new_ui_linux_stage_failed` | %1$s failed. Check the network or try again later（基准无中文） | `%1$s` |
| `new_ui_linux_apk_analysis_ready` | APK analysis tools are ready（基准无中文） |  |
| `new_ui_linux_base_required` | Install the selected Linux base environment first（基准无中文） |  |
| `new_ui_linux_insufficient_space` | Not enough space: %1$s required, %2$s available（基准无中文） | `%1$s`, `%2$s` |
| `new_ui_linux_apk_analysis_installed` | JADX, Apktool, smali, and baksmali installed（基准无中文） |  |
| `new_ui_linux_apk_stage_failed` | %1$s failed. Try again later（基准无中文） | `%1$s` |
| `new_ui_linux_stage_checking` | Checking Root and BusyBox（基准无中文） |  |
| `new_ui_linux_stage_downloading` | Downloading the Linux base environment（基准无中文） |  |
| `new_ui_linux_stage_extracting` | Extracting the base environment（基准无中文） |  |
| `new_ui_linux_stage_installing_tools` | Installing common tools（基准无中文） |  |
| `new_ui_linux_stage_complete` | Environment ready（基准无中文） |  |
| `new_ui_linux_apk_stage_checking` | Checking the Linux base environment（基准无中文） |  |
| `new_ui_linux_apk_stage_downloading` | Downloading APK analysis tools（基准无中文） |  |
| `new_ui_linux_apk_stage_preparing` | Preparing tool files（基准无中文） |  |
| `new_ui_linux_apk_stage_installing_java` | Installing OpenJDK 25（基准无中文） |  |
| `new_ui_linux_apk_stage_activating` | Activating APK analysis tools（基准无中文） |  |
| `new_ui_linux_apk_stage_verifying` | Verifying analysis commands（基准无中文） |  |
| `new_ui_linux_apk_stage_complete` | APK analysis tools ready（基准无中文） |  |
| `new_ui_status_cancelled` | Cancelled（基准无中文） |  |
| `new_ui_status_ready` | Ready（基准无中文） |  |
| `new_ui_status_needs_attention` | Needs attention（基准无中文） |  |
| `new_ui_provider_empty` | No model providers yet. Add one to get started（基准无中文） |  |
| `new_ui_provider_no_matches` | No matching providers（基准无中文） |  |
| `new_ui_provider_selected` | Selected（基准无中文） |  |
| `new_ui_provider_set_current` | Set as default（基准无中文） |  |
| `new_ui_skills_checking_package` | Checking skill package（基准无中文） |  |
| `new_ui_skills_import_zip` | Import from ZIP（基准无中文） |  |
| `new_ui_skills_installing_package` | Verifying and installing. Please wait（基准无中文） |  |
| `new_ui_skills_choose_package` | Choose a skill package containing SKILL.md（基准无中文） |  |
| `new_ui_skills_choose_zip` | Choose ZIP skill package（基准无中文） |  |
| `new_ui_skills_replace_summary` | A user skill named “%1$s” (%2$s) already exists. Replacing it will overwrite all of its current files.（基准无中文） | `%1$s`, `%2$s` |
| `new_ui_settings_context_extensions` | Context &amp; extensions（基准无中文） |  |
| `new_ui_settings_conversation_memory` | Chat &amp; memory（基准无中文） |  |
| `new_ui_settings_extensions` | Extensions（基准无中文） |  |
| `new_ui_settings_permissions_enhancements` | Permissions &amp; enhancements（基准无中文） |  |
| `new_ui_settings_llm_providers` | LLM providers（基准无中文） |  |
| `new_ui_skills_replace` | Replace（基准无中文） |  |
| `new_ui_skills_delete_summary` | After deleting “%1$s”, you will need to reinstall it to restore it.（基准无中文） | `%1$s` |
| `new_ui_skills_no_description` | No description（基准无中文） |  |
| `new_ui_browser_no_external_app` | No app can open this webpage（基准无中文） |  |
| `new_ui_browser_back` | Back（基准无中文） |  |
| `new_ui_browser_forward` | Forward（基准无中文） |  |
| `new_ui_browser_stop_loading` | Stop loading（基准无中文） |  |
| `new_ui_browser_refresh` | Refresh（基准无中文） |  |
| `new_ui_browser_open_external` | Open in another app（基准无中文） |  |
| `new_ui_browser_close_page` | Close page（基准无中文） |  |
| `new_ui_model_not_selected` | Not selected（基准无中文） |  |
| `new_ui_conversation_model_unavailable` | Model unavailable for this conversation. Using %1$s.（基准无中文） | `%1$s` |
| `new_ui_model_switch_current` | Switch model. Current: %1$s（基准无中文） | `%1$s` |
| `new_ui_model_picker_title` | Choose model（基准无中文） |  |
| `new_ui_model_picker_filter_all` | All（基准无中文） |  |
| `new_ui_context_no_previous_usage` | No usage data yet（基准无中文） |  |
| `new_ui_context_no_model_limit` | Context window unknown, so automatic compaction is off. You can still compact manually, or set the window in Settings → Model Providers.（基准无中文） |  |
| `new_ui_context_usage_after_response` | Measured after the first response（基准无中文） |  |
| `new_ui_context_usage_previous_response` | %1$s\nMeasured last turn（基准无中文） | `%1$s` |
| `new_ui_context_usage_description` | Context usage: %1$s（基准无中文） | `%1$s` |
| `new_ui_memory_budget_summary` | Automatically includes up to %1$s chars per turn; the rest is read on demand（基准无中文） | `%1$s` |
| `new_ui_memory_over_limit` | Over the 1 MiB limit. Remove some content（基准无中文） |  |
| `new_ui_memory_unsaved_changes` | Unsaved changes（基准无中文） |  |
| `new_ui_memory_saving` | Saving（基准无中文） |  |
| `new_ui_memory_save` | Save（基准无中文） |  |
| `new_ui_memory_clear` | Clear（基准无中文） |  |
| `new_ui_permission_health_ok` | All good（基准无中文） |  |
| `new_ui_permission_status_ok` | Available（基准无中文） |  |
| `new_ui_permission_status_missing` | Missing（基准无中文） |  |
| `new_ui_permission_status_warning` | Issue（基准无中文） |  |
| `new_ui_permission_status_disabled` | Not enabled（基准无中文） |  |
| `new_ui_chat_edit_replace_later` | Sending will replace this message and everything after it（基准无中文） |  |
| `new_ui_chat_edit_replace_message` | Sending will replace this message（基准无中文） |  |
| `new_ui_chat_eta_working` | Baicodex is working…（基准无中文） |  |
| `new_ui_chat_input_hint` | Ask Baicodex to do something（基准无中文） |  |
| `new_ui_chat_stop` | Stop（基准无中文） |  |
| `new_ui_chat_send` | Send（基准无中文） |  |
| `new_ui_chat_reasoning_effort` | Reasoning effort: %1$s（基准无中文） | `%1$s` |
| `new_ui_status_unsupported` | Unsupported（基准无中文） |  |
| `new_ui_attachment_image` | Image（基准无中文） |  |
| `new_ui_attachment_file` | File（基准无中文） |  |
| `new_ui_attachment_folder` | Folder（基准无中文） |  |
| `new_ui_attachment_enter_path` | Enter path（基准无中文） |  |
| `new_ui_attachment_add` | Add（基准无中文） |  |
| `new_ui_suggestion_analyze_screen_prompt` | Take a screenshot and describe the current screen（基准无中文） |  |
| `new_ui_suggestion_open_wechat_prompt` | Open WeChat（基准无中文） |  |
| `new_ui_suggestion_browse_web_prompt` | Open Agent Browser, then search for and summarize today’s top technology news（基准无中文） |  |
| `new_ui_suggestion_memory_pressure_prompt` | Read /proc/meminfo and /proc/pressure/, focus on PSI (Pressure Stall Information), and summarize current memory pressure and system status（基准无中文） |  |
| `new_ui_route_mcp_servers` | MCP servers（基准无中文） |  |
| `new_ui_route_mcp_server_detail` | MCP server（基准无中文） |  |
| `new_ui_mcp_add_server` | Add server（基准无中文） |  |
| `new_ui_mcp_configured_servers` | Servers · %1$d（基准无中文） | `%1$d` |
| `new_ui_mcp_empty_title` | No MCP servers（基准无中文） |  |
| `new_ui_mcp_empty_summary` | Tap to add a server（基准无中文） |  |
| `new_ui_mcp_server_row_summary` | %1$d of %2$d tools enabled（基准无中文） | `%1$d`, `%2$d` |
| `new_ui_mcp_server_row_summary_truncated` | %1$d of %2$d tools enabled (truncated)（基准无中文） | `%1$d`, `%2$d` |
| `new_ui_mcp_server_name` | Name（基准无中文） |  |
| `new_ui_mcp_server_url` | Server URL（基准无中文） |  |
| `new_ui_mcp_bearer_optional` | Bearer token (optional)（基准无中文） |  |
| `new_ui_mcp_connecting` | Connecting…（基准无中文） |  |
| `new_ui_mcp_name_required` | Enter a server name（基准无中文） |  |
| `new_ui_mcp_server_added` | Server added. %1$d tools discovered（基准无中文） | `%1$d` |
| `new_ui_mcp_server_added_truncated` | Server added. %1$d tools imported (catalog truncated)（基准无中文） | `%1$d` |
| `new_ui_mcp_connection_failed` | Could not connect to the MCP server（基准无中文） |  |
| `new_ui_mcp_refreshed` | Tool list refreshed · %1$d tools（基准无中文） | `%1$d` |
| `new_ui_mcp_refreshed_truncated` | Tool list refreshed · %1$d imported (truncated)（基准无中文） | `%1$d` |
| `new_ui_mcp_tools_truncated_title` | Tool list truncated (%1$d imported)（基准无中文） | `%1$d` |
| `new_ui_mcp_tools_truncated_tool_limit` | The server catalog exceeded the 2,048-tool per-server limit; remaining tools were not imported.（基准无中文） |  |
| `new_ui_mcp_tools_truncated_page_limit` | Pagination exceeded the 64-page limit; remaining tools were not imported.（基准无中文） |  |
| `new_ui_mcp_tools_truncated_size_limit` | The serialized tool catalog exceeded the safety size budget; remaining tools were not imported.（基准无中文） |  |
| `new_ui_mcp_tools_truncated_cursor_loop` | The server returned a duplicate pagination cursor; discovery stopped early.（基准无中文） |  |
| `new_ui_mcp_refresh_failed` | Could not refresh the tool list（基准无中文） |  |
| `new_ui_mcp_refresh_tools` | Refresh tools（基准无中文） |  |
| `new_ui_mcp_server_missing` | This MCP server no longer exists（基准无中文） |  |
| `new_ui_mcp_server_settings` | Server（基准无中文） |  |
| `new_ui_mcp_enable_server` | Enable server（基准无中文） |  |
| `new_ui_mcp_update_token` | Authentication（基准无中文） |  |
| `new_ui_mcp_token_configured` | Bearer token configured（基准无中文） |  |
| `new_ui_mcp_no_authentication` | No authentication（基准无中文） |  |
| `new_ui_mcp_tools_count` | Tools · %1$d（基准无中文） | `%1$d` |
| `new_ui_mcp_no_tools` | No compatible tools（基准无中文） |  |
| `new_ui_mcp_refresh_tools_hint` | Refresh after the server publishes tools（基准无中文） |  |
| `new_ui_mcp_delete_server` | Delete server（基准无中文） |  |
| `new_ui_mcp_delete_server_summary` | Remove this endpoint, its token, and tool settings（基准无中文） |  |
| `new_ui_mcp_enable_risky_tool` | Enable this tool?（基准无中文） |  |
| `new_ui_mcp_enable_risky_tool_summary` | %1$s on %2$s may modify data or interact with external services. Enable it only if you trust the server.（基准无中文） | `%1$s`, `%2$s` |
| `new_ui_mcp_enable_tool` | Enable（基准无中文） |  |
| `new_ui_mcp_update_token_summary` | Enter a new token, or leave it blank to remove authentication（基准无中文） |  |
| `new_ui_mcp_bearer_token` | Bearer token（基准无中文） |  |
| `new_ui_mcp_delete_confirm` | Delete %1$s? This cannot be undone.（基准无中文） | `%1$s` |
| `new_ui_mcp_read_only_tool` | Read-only tool（基准无中文） |  |
| `new_ui_mcp_may_modify_data` | May modify data or call an external service（基准无中文） |  |
| `new_ui_data_backup_title` | Data backup（基准无中文） |  |
| `new_ui_data_backup_actions` | Backup（基准无中文） |  |
| `new_ui_data_backup_warning_title` | Keep the backup file safe（基准无中文） |  |
| `new_ui_data_backup_warning_summary` | Includes chats, providers, and memories, along with API keys. Keep it safe.（基准无中文） |  |
| `new_ui_data_backup_export` | Export data（基准无中文） |  |
| `new_ui_data_backup_export_summary` | Save conversations, providers, and MEMORY.md to a JSON file（基准无中文） |  |
| `new_ui_data_backup_import` | Import data（基准无中文） |  |
| `new_ui_data_backup_import_summary` | Replace conversations, providers, and MEMORY.md from a backup file（基准无中文） |  |
| `new_ui_data_backup_import_confirm_title` | Import Baicodex data?（基准无中文） |  |
| `new_ui_data_backup_import_confirm_summary` | Replaces current chats, providers, and memories. This cannot be undone.（基准无中文） |  |
| `new_ui_data_backup_working` | Working…（基准无中文） |  |
| `new_ui_data_backup_exported` | Exported %1$d conversations and %2$d providers（基准无中文） | `%1$d`, `%2$d` |
| `new_ui_data_backup_imported` | Imported %1$d conversations and %2$d providers（基准无中文） | `%1$d`, `%2$d` |
| `new_ui_data_backup_failed` | Backup operation failed（基准无中文） |  |
| `new_ui_data_backup_file_open_failed` | Unable to open the selected file（基准无中文） |  |
| `new_ui_context_compaction` | Context compaction（基准无中文） |  |
| `new_ui_context_compact_action` | Compact context（基准无中文） |  |
| `new_ui_settings_auto_compaction` | Automatic context compaction（基准无中文） |  |
| `new_ui_voice_audio_permission` | 请在 Baicodex 应用权限中允许麦克风，然后重新唤醒；点击麦克风可打开设置 |  |
| `new_ui_voice_use_keyboard` | 切换键盘输入 |  |
| `new_ui_voice_finish_speech` | 结束录音并发送 |  |
| `new_ui_voice_recognizing` | Recognizing...（基准无中文） |  |
| `new_ui_speech_settings_title` | Speech（基准无中文） |  |
| `new_ui_speech_recognition_title` | Speech Recognition（基准无中文） |  |
| `new_ui_speech_synthesis_title` | Spoken Answers（基准无中文） |  |
| `new_ui_speech_oss_title` | Recording Storage（基准无中文） |  |
| `new_ui_speech_group_service` | Service（基准无中文） |  |
| `new_ui_speech_group_storage` | Storage（基准无中文） |  |
| `new_ui_speech_group_credentials` | Credentials（基准无中文） |  |
| `new_ui_speech_preview_loading` | Synthesizing…（基准无中文） |  |
| `new_ui_speech_group_assistant` | Assistant（基准无中文） |  |
| `new_ui_speech_group_connection` | Connection（基准无中文） |  |
| `new_ui_speech_group_voice` | Voice（基准无中文） |  |
| `new_ui_speech_auto_speak` | Speak answers automatically（基准无中文） |  |
| `new_ui_speech_auto_speak_summary` | Only speaks final answers to voice questions while the assistant overlay is visible（基准无中文） |  |
| `new_ui_speech_overview_note` | Tap mic to dictate, or hold to speak and release to send.（基准无中文） |  |
| `new_ui_speech_service_and_model` | Service &amp; model（基准无中文） |  |
| `new_ui_speech_asr_qwen_realtime` | Qwen · Realtime（基准无中文） |  |
| `new_ui_speech_asr_qwen_flash` | Qwen · Short audio（基准无中文） |  |
| `new_ui_speech_asr_qwen_file` | Qwen · File transcription（基准无中文） |  |
| `new_ui_speech_asr_doubao` | Doubao · Streaming 2.0（基准无中文） |  |
| `new_ui_speech_tts_none` | Off（基准无中文） |  |
| `new_ui_speech_tts_qwen` | Qwen（基准无中文） |  |
| `new_ui_speech_tts_doubao` | Doubao（基准无中文） |  |
| `new_ui_speech_asr_note_streaming` | Text appears as you speak. Tap Done to finish dictation in chat; the assistant overlay can submit automatically after a pause.（基准无中文） |  |
| `new_ui_speech_asr_note_flash` | Audio is uploaded for recognition after you finish recording; best for short input.（基准无中文） |  |
| `new_ui_speech_asr_note_file` | Recordings are uploaded to your own OSS bucket first, then transcribed asynchronously; takes longer.（基准无中文） |  |
| `new_ui_speech_region` | Region（基准无中文） |  |
| `new_ui_speech_region_beijing` | Beijing（基准无中文） |  |
| `new_ui_speech_region_singapore` | Singapore（基准无中文） |  |
| `new_ui_speech_access_token` | Access Token（基准无中文） |  |
| `new_ui_speech_api_key` | API Key（不翻译）（基准无中文） |  |
| `new_ui_speech_app_id` | App ID（基准无中文） |  |
| `new_ui_speech_base_url` | Base URL（基准无中文） |  |
| `new_ui_speech_qwen_base_url_hint` | Base URL (leave empty for the region default)（基准无中文） |  |
| `new_ui_speech_resource_id_hint` | Resource ID (leave empty for the default)（基准无中文） |  |
| `new_ui_speech_language_hint` | Recognition language (empty = auto, e.g. zh, en, yue)（基准无中文） |  |
| `new_ui_speech_group_result` | Recognition result（基准无中文） |  |
| `new_ui_speech_auto_send_title` | Auto-send after pause（基准无中文） |  |
| `new_ui_speech_auto_send_off` | Off（基准无中文） |  |
| `new_ui_speech_auto_send_seconds` | %1$s s（基准无中文） | `%1$s` |
| `new_ui_speech_auto_send_note` | Applies to the assistant overlay only. When you hold the microphone, it sends on release.（基准无中文） |  |
| `new_ui_speech_refine_title` | Smart correction（基准无中文） |  |
| `new_ui_speech_refine_summary` | Uses the current chat model to fix homophones and mixed Chinese–English terms. Adds a little latency and cost.（基准无中文） |  |
| `new_ui_voice_release_to_send` | Release to send, slide away to cancel（基准无中文） |  |
| `new_ui_speech_legacy_auth` | Use legacy authentication（基准无中文） |  |
| `new_ui_speech_advanced` | Advanced（基准无中文） |  |
| `new_ui_speech_expand` | Expand（基准无中文） |  |
| `new_ui_speech_collapse` | Collapse（基准无中文） |  |
| `new_ui_speech_qwen_base_url_note` | Enter the service root without /api/v1 or /compatible-mode/v1. The region must match the API Key.（基准无中文） |  |
| `new_ui_speech_doubao_asr_note` | Defaults to volc.seedasr.sauc.duration, billed by duration.（基准无中文） |  |
| `new_ui_speech_doubao_tts_note` | Defaults to seed-tts-2.0.（基准无中文） |  |
| `new_ui_speech_voice` | Voice（基准无中文） |  |
| `new_ui_speech_voice_custom` | Custom voice（基准无中文） |  |
| `new_ui_speech_voice_id` | Voice ID（基准无中文） |  |
| `new_ui_speech_voice_female` | Female（基准无中文） |  |
| `new_ui_speech_voice_male` | Male（基准无中文） |  |
| `new_ui_speech_voice_beijing_male` | Beijing dialect, male（基准无中文） |  |
| `new_ui_speech_voice_shanghai_female` | Shanghai dialect, female（基准无中文） |  |
| `new_ui_speech_voice_qwen_cherry` | Cherry（基准无中文） |  |
| `new_ui_speech_voice_qwen_serena` | Serena（基准无中文） |  |
| `new_ui_speech_voice_qwen_ethan` | Ethan（基准无中文） |  |
| `new_ui_speech_voice_qwen_chelsie` | Chelsie（基准无中文） |  |
| `new_ui_speech_voice_qwen_momo` | Momo（基准无中文） |  |
| `new_ui_speech_voice_qwen_vivian` | Vivian（基准无中文） |  |
| `new_ui_speech_voice_qwen_moon` | Moon（基准无中文） |  |
| `new_ui_speech_voice_qwen_maia` | Maia（基准无中文） |  |
| `new_ui_speech_voice_qwen_kai` | Kai（基准无中文） |  |
| `new_ui_speech_voice_qwen_nofish` | Nofish（基准无中文） |  |
| `new_ui_speech_voice_qwen_bella` | Bella（基准无中文） |  |
| `new_ui_speech_voice_qwen_katerina` | Katerina（基准无中文） |  |
| `new_ui_speech_voice_qwen_vincent` | Vincent（基准无中文） |  |
| `new_ui_speech_voice_qwen_neil` | Neil（基准无中文） |  |
| `new_ui_speech_voice_qwen_dylan` | Dylan（基准无中文） |  |
| `new_ui_speech_voice_qwen_jada` | Jada（基准无中文） |  |
| `new_ui_speech_voice_doubao_vv` | Vivi（基准无中文） |  |
| `new_ui_speech_voice_doubao_xiaohe` | Xiaohe（基准无中文） |  |
| `new_ui_speech_voice_doubao_yunzhou` | Yunzhou（基准无中文） |  |
| `new_ui_speech_voice_doubao_xiaotian` | Xiaotian（基准无中文） |  |
| `new_ui_speech_voice_doubao_liufei` | Liufei（基准无中文） |  |
| `new_ui_speech_voice_doubao_qingxin` | Fresh Voice（基准无中文） |  |
| `new_ui_speech_voice_doubao_cancan` | Cancan（基准无中文） |  |
| `new_ui_speech_voice_doubao_xiaoyuan` | Xiaoyuan（基准无中文） |  |
| `new_ui_speech_voice_doubao_taozi` | Taozi（基准无中文） |  |
| `new_ui_speech_voice_doubao_sisi` | Sisi（基准无中文） |  |
| `new_ui_speech_voice_doubao_linjia` | Girl Next Door（基准无中文） |  |
| `new_ui_speech_voice_doubao_zixin` | Zixin（基准无中文） |  |
| `new_ui_speech_voice_doubao_ahu` | Ahu（基准无中文） |  |
| `new_ui_speech_voice_doubao_yichen` | Yichen（基准无中文） |  |
| `new_ui_speech_voice_doubao_xiaoming` | Xiaoming（基准无中文） |  |
| `new_ui_speech_voice_doubao_podcast` | Late Night Podcast（基准无中文） |  |
| `new_ui_speech_qwen_voice_note` | Model: qwen3-tts-flash. The voice must support this model.（基准无中文） |  |
| `new_ui_speech_doubao_voice_note` | Model: Doubao Speech Synthesis 2.0.（基准无中文） |  |
| `new_ui_speech_test_recognition` | Test recognition（基准无中文） |  |
| `new_ui_speech_test_finish` | Finish recording（基准无中文） |  |
| `new_ui_speech_test_note` | Testing calls the selected service and may incur charges. It uses the current form values and does not save them.（基准无中文） |  |
| `new_ui_speech_preview_voice` | Preview voice（基准无中文） |  |
| `new_ui_speech_preview_stop` | Stop preview（基准无中文） |  |
| `new_ui_speech_preview_note` | The preview uses the current form values and does not save them.（基准无中文） |  |
| `new_ui_speech_save` | Save（基准无中文） |  |
| `new_ui_speech_saving` | Saving…（基准无中文） |  |
| `new_ui_speech_saved` | Saved（基准无中文） |  |
| `new_ui_speech_saved_with_pending` | Saved; some changes are still unsaved（基准无中文） |  |
| `new_ui_speech_save_failed` | Save failed: %1$s（基准无中文） | `%1$s` |
| `new_ui_speech_load_failed` | Could not read speech settings; go back and try again（基准无中文） |  |
| `new_ui_speech_oss_note` | Recordings are uploaded as private objects and deleted after transcription. Grant put, read and delete permission for this prefix, and add a one-day expiration lifecycle rule as a cleanup fallback.（基准无中文） |  |
| `new_ui_speech_oss_region` | Region（基准无中文） |  |
| `new_ui_speech_oss_prefix` | Directory prefix（基准无中文） |  |
| `new_ui_speech_oss_configure` | Configure your own OSS bucket（基准无中文） |  |
| `new_ui_speech_dictation` | Voice input（基准无中文） |  |
| `new_ui_speech_dictation_finish` | Finish dictation（基准无中文） |  |
| `new_ui_speech_hold_release_to_cancel` | Release to cancel（基准无中文） |  |
| `new_ui_speech_hold_recognizing_send` | Transcribing and sending…（基准无中文） |  |
| `new_ui_speech_read_aloud` | Read aloud（基准无中文） |  |
| `new_ui_speech_read_stop` | Stop reading（基准无中文） |  |
| `new_ui_speech_disable_auto_read` | Disable auto read-aloud（基准无中文） |  |
| `new_ui_speech_enable_auto_read` | Enable auto read-aloud（基准无中文） |  |
| `new_ui_read_aloud_channel` | Read aloud（基准无中文） |  |
| `new_ui_read_aloud_notification_title` | Baicodex is reading aloud（基准无中文） |  |
| `new_ui_speech_mic_permission` | Allow Baicodex to use the microphone（基准无中文） |  |
| `new_ui_speech_open_settings` | Speech settings（基准无中文） |  |
| `new_ui_speech_test_result` | Recognition result: %1$s（基准无中文） | `%1$s` |
| `new_ui_speech_credentials_lost` | Speech credentials could not be decrypted; enter and save them again（基准无中文） |  |
| `new_ui_speech_save_retry` | try again（基准无中文） |  |
| `new_ui_tool_inspect_app` | 检查应用 |  |
| `new_ui_tool_inspect_app_description` | 查看指定应用的版本、UID、安装信息、启用状态与权限。 |  |
| `new_ui_tool_edit_file` | 精确编辑文件 |  |
| `new_ui_tool_edit_file_description` | 使用旧文本定位片段，检查匹配和版本后替换。 |  |
| `new_ui_tool_stat_file` | 查看文件信息 |  |
| `new_ui_tool_stat_file_description` | 查询 Android 或 Linux 文件的类型、大小和版本。 |  |
| `new_ui_tool_glob_files` | 按路径查找文件 |  |
| `new_ui_tool_glob_files_description` | 使用路径模式递归查找文件，支持有界续查。 |  |
| `new_ui_tool_grep_files` | 搜索文件内容 |  |
| `new_ui_tool_grep_files_description` | 搜索 UTF-8 文本，返回匹配路径、行号与采集范围。 |  |
| `new_ui_tool_web_search` | 搜索网页 |  |
| `new_ui_tool_web_search_description` | 未使用 Provider 托管搜索时检索公开网页，返回标题、链接与摘要，可在网页工具服务中切换内置、DeepSeek 或自定义接口。 |  |
| `new_ui_tool_fetch_url` | 读取网页正文 |  |
| `new_ui_tool_fetch_url_description` | 读取网页正文并分页续读，支持内置静态抓取、DeepSeek 或自定义接口，失败时自动回退到本地静态抓取。 |  |
| `new_ui_chat_edit_character_reply` | Edit character reply（基准无中文） |  |
| `new_ui_chat_previous_candidate` | Previous candidate reply（基准无中文） |  |
| `new_ui_chat_next_candidate` | Next candidate reply（基准无中文） |  |
| `new_ui_chat_image_attachment` | Image attachment（基准无中文） |  |
| `new_ui_chat_view_image` | View image（基准无中文） |  |
| `new_ui_reasoning_chip_off` | Think（基准无中文） |  |
| `new_ui_reasoning_chip_default` | Deep Think（基准无中文） |  |
| `new_ui_chat_edit_preserve_following` | Saving updates this message in place and keeps the rest of the conversation（基准无中文） |  |
| `new_ui_chat_save_message` | Save message（基准无中文） |  |
| `new_ui_chat_character_story_start` | The story begins here（基准无中文） |  |
| `new_ui_tool_details_expand` | Expand tool details（基准无中文） |  |
| `new_ui_tool_details_collapse` | Collapse tool details（基准无中文） |  |
| `new_ui_shared_folders_picker_no_subfolders` | No subfolders here（基准无中文） |  |
| `new_ui_memory_empty_title` | No memories yet（基准无中文） |  |
| `new_ui_memory_mode_preview` | Preview（基准无中文） |  |
| `new_ui_memory_mode_edit` | Edit（基准无中文） |  |
| `new_ui_memory_discard` | Discard（基准无中文） |  |
| `new_ui_chat_character_input_hint` | Say something to %1$s…（基准无中文） | `%1$s` |
| `new_ui_chat_character_typing` | %1$s is replying…（基准无中文） | `%1$s` |
| `new_ui_speech_tts_gemini` | Gemini（基准无中文） |  |
| `new_ui_speech_asr_mimo` | MIMO · 语音识别 |  |
| `new_ui_speech_tts_mimo` | MIMO（基准无中文） |  |
| `new_ui_speech_asr_deepseek` | DeepSeek · 语音识别 |  |
| `new_ui_speech_tts_deepseek` | DeepSeek（基准无中文） |  |
| `new_ui_speech_asr_note_deepseek` | 录音结束后返回文字，不提供实时预览或停顿自动发送。单次最长 120 秒、最大 8 MiB，语种自动识别。 |  |
| `new_ui_speech_deepseek_asr_connection_note` | 填写 DeepSeek API Key，无需配置 OSS；若留空且已在模型提供商中配置 DeepSeek，将自动复用其凭据。 |  |
| `new_ui_speech_deepseek_asr_connection_note_with_provider` | 已检测到模型提供商中的 DeepSeek 凭据，API Key 留空将自动复用，也可填写独立 Key 覆盖；无需配置 OSS。 |  |
| `new_ui_speech_deepseek_tts_connection_note` | 填写 DeepSeek API Key，支持流式语音合成；若留空且已在模型提供商中配置 DeepSeek，将自动复用其凭据。 |  |
| `new_ui_speech_deepseek_tts_connection_note_with_provider` | 已检测到模型提供商中的 DeepSeek 凭据，API Key 留空将自动复用，也可填写独立 Key 覆盖。 |  |
| `new_ui_speech_deepseek_voice_note` | 支持海星（stella）和暗潮（tide）两种预设音色，语种根据文本自动识别。 |  |
| `new_ui_speech_voice_deepseek_stella` | 海星 |  |
| `new_ui_speech_voice_deepseek_tide` | 暗潮 |  |
| `new_ui_speech_filter_markdown` | 朗读前过滤 Markdown 格式 |  |
| `new_ui_speech_mimo_tts_connection_note` | 使用 MIMO 开放平台的 API Key，播报凭据独立保存。自定义地址填写包含 /v1 的 API 基础地址，不附加接口路径。 |  |
| `new_ui_speech_mimo_voice_note` | 默认音色随服务区域选择。朗读风格可填写“自然、温和，语速稍慢”，留空使用默认风格。手动填写须使用当前模型支持的预置音色 ID，不会创建或克隆音色。 |  |
| `new_ui_speech_voice_manual` | 手动填写音色 ID |  |
| `new_ui_speech_voice_mimo_default` | 默认 |  |
| `new_ui_speech_voice_mimo_bingtang` | 冰糖 |  |
| `new_ui_speech_voice_mimo_moli` | 茉莉 |  |
| `new_ui_speech_voice_mimo_suda` | 苏打 |  |
| `new_ui_speech_voice_mimo_baihua` | 白桦 |  |
| `new_ui_speech_voice_mimo_mia` | Mia（基准无中文） |  |
| `new_ui_speech_voice_mimo_chloe` | Chloe（基准无中文） |  |
| `new_ui_speech_voice_mimo_milo` | Milo（基准无中文） |  |
| `new_ui_speech_voice_mimo_dean` | Dean（基准无中文） |  |
| `new_ui_speech_voice_chinese_female` | 中文女声 |  |
| `new_ui_speech_voice_chinese_male` | 中文男声 |  |
| `new_ui_speech_voice_english_female` | 英文女声 |  |
| `new_ui_speech_voice_english_male` | 英文男声 |  |
| `new_ui_speech_asr_note_mimo` | 录音结束后返回文字，不提供实时预览或停顿自动发送。点击完成结束录音；按住说话时松手发送。 |  |
| `new_ui_speech_mimo_asr_connection_note` | 使用 MIMO 开放平台的 API Key。自定义地址填写包含 /v1 的 API 基础地址，不附加接口路径；无需配置 OSS。 |  |
| `new_ui_speech_recognition_language` | 识别语言 |  |
| `new_ui_speech_language_auto` | 自动识别 |  |
| `new_ui_speech_language_chinese` | 中文 |  |
| `new_ui_speech_language_english` | 英文 |  |
| `new_ui_speech_tts_minimax` | MiniMax（基准无中文） |  |
| `new_ui_speech_tts_service` | 播报服务 |  |
| `new_ui_speech_tts_model` | 语音模型 |  |
| `new_ui_speech_gemini_flash` | Gemini 3.8 Flash · 品质优先 |  |
| `new_ui_speech_gemini_flash_lite` | Gemini 3.8 Flash-Lite · 更低延迟 |  |
| `new_ui_speech_minimax_turbo` | Speech 2.8 Turbo · 响应更快 |  |
| `new_ui_speech_minimax_hd` | Speech 2.8 HD · 品质优先 |  |
| `new_ui_speech_gemini_connection_note` | 使用 Google AI Studio 的 API Key。自定义地址须支持 Gemini 语音接口，填写服务根地址。 |  |
| `new_ui_speech_minimax_connection_note` | 默认连接 MiniMax 中国站。海外账号请填写对应的服务根地址，API Key 须与站点匹配。 |  |
| `new_ui_speech_style` | 朗读风格（可选，最多 500 字） |  |
| `new_ui_speech_speed` | 语速 |  |
| `new_ui_speech_gemini_voice_note` | 音色可用于中文及其他支持的语言。朗读风格可填写“自然、温和，语速稍慢”；留空使用默认风格。也可填写账号已有的音色 ID。 |  |
| `new_ui_speech_minimax_voice_note` | 预设为普通话音色，也可填写账号已有的系统或自定义音色 ID。 |  |
| `new_ui_speech_preview_text` | 试听文本（最多 500 字） |  |
| `new_ui_speech_preview_default_text` | 你好，我是 Baicodex。今天下午三点半有一场会议，预计持续 45 分钟。我们也可以用中文聊聊 Android 和 AI。 |  |
| `new_ui_speech_voice_gemini_kore` | Kore（基准无中文） |  |
| `new_ui_speech_voice_gemini_puck` | Puck（基准无中文） |  |
| `new_ui_speech_voice_gemini_charon` | Charon（基准无中文） |  |
| `new_ui_speech_voice_gemini_aoede` | Aoede（基准无中文） |  |
| `new_ui_speech_voice_gemini_zephyr` | Zephyr（基准无中文） |  |
| `new_ui_speech_voice_gemini_leda` | Leda（基准无中文） |  |
| `new_ui_speech_voice_gemini_sulafat` | Sulafat（基准无中文） |  |
| `new_ui_speech_voice_gemini_achernar` | Achernar（基准无中文） |  |
| `new_ui_speech_voice_firm` | 坚定 |  |
| `new_ui_speech_voice_upbeat` | 轻快 |  |
| `new_ui_speech_voice_informative` | 解说 |  |
| `new_ui_speech_voice_breezy` | 轻松 |  |
| `new_ui_speech_voice_bright` | 明亮 |  |
| `new_ui_speech_voice_youthful` | 年轻 |  |
| `new_ui_speech_voice_warm` | 温暖 |  |
| `new_ui_speech_voice_soft` | 柔和 |  |
| `new_ui_speech_voice_minimax_mature` | 成熟女声 |  |
| `new_ui_speech_voice_minimax_sweet` | 甜美女声 |  |
| `new_ui_speech_voice_minimax_girl` | 少女音色 |  |
| `new_ui_speech_voice_minimax_yujie` | 御姐音色 |  |
| `new_ui_speech_voice_minimax_young` | 青涩青年 |  |
| `new_ui_speech_voice_minimax_elite` | 精英青年 |  |
| `new_ui_speech_voice_minimax_executive` | 沉稳高管 |  |
| `new_ui_speech_voice_minimax_news` | 新闻女声 |  |
| `new_ui_speech_recognition_enabled` | 启用语音识别 |  |
| `new_ui_speech_recognition_disabled` | 已关闭 |  |
| `new_ui_speech_recognition_disabled_note` | Hides the microphone button while keeping your settings.（基准无中文） |  |
| `new_ui_web_tools_settings_title` | 网页搜索与读取 |  |
| `new_ui_web_tools_configure_action` | 配置服务 |  |
| `new_ui_image_gen_settings_title` | AI 生图 |  |
| `new_ui_image_gen_gallery_title` | 已生成图片 |  |
| `new_ui_image_gen_configure_action` | 配置生图 |  |
| `new_ui_tool_generate_image` | AI 生图 |  |
| `new_ui_tool_generate_image_description` | 使用已配置的生图模型根据文字描述创作图片，或基于参考图进行图像编辑与风格迁移。 |  |
| `new_ui_web_tools_group_service` | 服务 |  |
| `new_ui_web_tools_search_service` | 网页搜索 |  |
| `new_ui_web_tools_fetch_service` | 网页读取 |  |
| `new_ui_web_tools_backend_builtin` | 内置默认 |  |
| `new_ui_web_tools_backend_deepseek` | DeepSeek（基准无中文） |  |
| `new_ui_web_tools_backend_custom` | 自定义接口 |  |
| `new_ui_web_tools_overview_builtin_note` | 内置方案免配置开箱即用；切换为 DeepSeek 或自定义接口可获得更佳的检索质量与 Markdown 正文提取。 |  |
| `new_ui_web_tools_overview_remote_note` | Falls back to local fetching if remote fetch fails.（基准无中文） |  |
| `new_ui_web_tools_deepseek_linked_note` | Linked to your DeepSeek provider API key. Leave blank to reuse it.（基准无中文） |  |
| `new_ui_web_tools_deepseek_note` | Leave blank to reuse your DeepSeek provider API key.（基准无中文） |  |
| `new_ui_web_tools_group_custom_search` | 自定义搜索 |  |
| `new_ui_web_tools_group_custom_fetch` | 自定义读取 |  |
| `new_ui_web_tools_http_method` | 请求方式 |  |
| `new_ui_web_tools_endpoint_url` | 接口地址 (URL) |  |
| `new_ui_web_tools_api_key_optional` | API Key（选填） |  |
| `new_ui_web_tools_mapping_and_template` | 请求模板与响应字段 |  |
| `new_ui_web_tools_body_template` | 请求体模板 (JSON) |  |
| `new_ui_web_tools_results_path` | 结果数组路径 |  |
| `new_ui_web_tools_title_field` | 标题字段 |  |
| `new_ui_web_tools_url_field` | 链接字段 |  |
| `new_ui_web_tools_snippet_field` | 摘要字段 |  |
| `new_ui_web_tools_content_field` | 正文字段路径（留空则直接取响应文本） |  |
| `new_ui_web_tools_custom_headers` | 自定义请求头（选填，每行 Header: Value） |  |
| `new_ui_web_tools_custom_search_note` | 支持 {{query}}、{{query_json}} 与 {{count}} 占位符；填写 API Key 时默认附加 Bearer 鉴权头。 | `{query}`, `{query_json}`, `{count}` |
| `new_ui_web_tools_custom_fetch_note` | 支持 {{url}}、{{raw_url}} 与 {{url_json}} 占位符；远端读取失败时自动回退到本地静态抓取。 | `{url}`, `{raw_url}`, `{url_json}` |
| `new_ui_web_tools_load_failed` | 无法读取网页工具设置，请返回重试 |  |
| `new_ui_web_tools_credentials_lost` | 网页工具凭据无法解密，请重新填写并保存 |  |
| `new_ui_chat_queue_status` | 排队中 |  |
| `new_ui_chat_queue_status_count` | 排队中 · %1$d | `%1$d` |
| `new_ui_chat_queue_interrupting` | 插话中 |  |
| `new_ui_chat_queue_steer_now` | 立即插话发送 |  |
| `new_ui_chat_queue_steer_images_deferred` | Messages with images will be sent next after the current task finishes（基准无中文） |  |
| `new_ui_chat_queue_remove` | 移除排队消息 |  |
| `new_ui_chat_queue_images_only` | [%1$d 张图片] | `%1$d` |
| `new_ui_chat_queue_files_only` | [%1$d 个文件] | `%1$d` |
| `new_ui_conversation_branch` | Branch into a new conversation（基准无中文） |  |
| `new_ui_conversation_branch_title` | %1$s · Branch（基准无中文） | `%1$s` |
| `new_ui_conversation_branch_unavailable` | Cannot branch here: only turns with complete context and finished tool calls are supported.（基准无中文） |  |
| `new_ui_conversation_branch_failed` | Could not create a branch. The original conversation has been kept. Please try again.（基准无中文） |  |
| `new_ui_conversation_dock_characters` | Characters（基准无中文） |  |
| `new_ui_conversation_empty_hint` | Tap the new chat button above to start（基准无中文） |  |
| `new_ui_conversation_model_unconfigured` | Not set（基准无中文） |  |
| `new_ui_conversation_permission_attention` | Permissions need attention（基准无中文） |  |
| `new_ui_conversation_title_settings_title` | Auto-generate titles（基准无中文） |  |
| `new_ui_conversation_title_settings_group` | General &amp; Model（基准无中文） |  |
| `new_ui_conversation_title_settings_enabled` | Enable auto-title（基准无中文） |  |
| `new_ui_conversation_title_settings_model` | Title generation model（基准无中文） |  |
| `new_ui_conversation_title_settings_follow_conversation` | Follow conversation model（基准无中文） |  |
| `new_ui_conversation_title_settings_follow_conversation_with_name` | Follow conversation model (%1$s)（基准无中文） | `%1$s` |
| `new_ui_conversation_title_settings_follow_conversation_hint` | Follows current chat（基准无中文） |  |
| `new_ui_conversation_title_settings_reasoning_effort` | Reasoning effort（基准无中文） |  |
| `new_ui_conversation_title_settings_reasoning_auto_minimal` | Auto (minimal)（基准无中文） |  |
| `new_ui_conversation_title_settings_reasoning_provider_default` | Model default（基准无中文） |  |
| `new_ui_conversation_title_settings_reasoning_unsupported` | Not supported by selected model（基准无中文） |  |
| `new_ui_conversation_title_settings_note` | Generated after the first reply. A lightweight model is recommended.（基准无中文） |  |
| `new_ui_conversation_title_settings_disabled` | Disabled（基准无中文） |  |
| `new_ui_assistant_overlay_settings_title` | Floating assistant（基准无中文） |  |
| `new_ui_assistant_overlay_settings_group` | Model &amp; Reasoning（基准无中文） |  |
| `new_ui_assistant_overlay_settings_model` | Assistant model（基准无中文） |  |
| `new_ui_assistant_overlay_settings_follow_primary` | Follow primary model（基准无中文） |  |
| `new_ui_assistant_overlay_settings_follow_primary_with_name` | Follow primary model (%1$s)（基准无中文） | `%1$s` |
| `new_ui_assistant_overlay_settings_follow_primary_hint` | Follows main chat model（基准无中文） |  |
| `new_ui_assistant_overlay_settings_reasoning_follow_default` | Follow default（基准无中文） |  |
| `new_ui_assistant_overlay_settings_note` | Applies only to the floating assistant, without affecting main chats.（基准无中文） |  |
| `new_ui_settings_keep_screen_on` | Keep screen on while running（基准无中文） |  |
| `new_ui_assistant_role_status_unset` | Not set（基准无中文） |  |
| `new_ui_assistant_role_status_other` | Other app（基准无中文） |  |
| `new_ui_subagent_status_running` | Running…（基准无中文） |  |
| `new_ui_subagent_status_stopped` | Stopped（基准无中文） |  |
| `new_ui_subagent_status_completed` | Completed（基准无中文） |  |
| `new_ui_subagent_status_incomplete` | Incomplete（基准无中文） |  |
| `new_ui_subagent_steps_executed` | %1$d steps completed（基准无中文） | `%1$d` |
| `new_ui_subagent_completed_with_tools` | Completed · %1$d tool calls（基准无中文） | `%1$d` |
| `new_ui_subagent_stopped_with_tools` | Stopped · %1$d tool calls（基准无中文） | `%1$d` |
| `new_ui_subagent_omitted_steps` | %1$d earlier steps folded（基准无中文） | `%1$d` |
| `new_ui_subagent_view_details` | Inspect Subagent details（基准无中文） |  |
| `new_ui_subagent_prompt_label` | Prompt（基准无中文） |  |
| `new_ui_subagent_prompt_resumed_label` | Prompt (Resumed)（基准无中文） |  |
| `new_ui_subagent_output_streaming_label` | Streaming（基准无中文） |  |
| `new_ui_subagent_output_summary_label` | Summary（基准无中文） |  |
| `new_ui_subagent_step_fallback` | Step（基准无中文） |  |
| `new_ui_subagent_usage_input` | In %1$s（基准无中文） | `%1$s` |
| `new_ui_subagent_usage_cached` | Cached %1$s（基准无中文） | `%1$s` |
| `new_ui_subagent_usage_output` | Out %1$s（基准无中文） | `%1$s` |
| `new_ui_subagent_settings_group_general` | General &amp; Model（基准无中文） |  |
| `new_ui_subagent_settings_enable` | Enable Subagent（基准无中文） |  |
| `new_ui_subagent_settings_model` | Subagent model（基准无中文） |  |
| `new_ui_subagent_settings_follow_primary` | Follow main model（基准无中文） |  |
| `new_ui_subagent_settings_follow_primary_named` | Follow main model (%1$s)（基准无中文） | `%1$s` |
| `new_ui_subagent_settings_follow_primary_current` | Current: %1$s（基准无中文） | `%1$s` |
| `new_ui_subagent_settings_follow_primary_hint` | Follows current chat model（基准无中文） |  |
| `new_ui_subagent_settings_reasoning` | Reasoning effort（基准无中文） |  |
| `new_ui_subagent_settings_reasoning_follow_default` | Follow model default（基准无中文） |  |
| `new_ui_subagent_settings_group_builtin` | Built-in Subagents（基准无中文） |  |
| `new_ui_subagent_settings_group_custom` | Custom Subagents（基准无中文） |  |
| `new_ui_subagent_settings_empty_title` | No custom Subagents（基准无中文） |  |
| `new_ui_subagent_settings_empty_summary` | Ask Baicodex in chat to create one, or tap + to add（基准无中文） |  |
| `new_ui_subagent_settings_create` | New Subagent（基准无中文） |  |
| `new_ui_subagent_settings_edit` | Edit Subagent（基准无中文） |  |
| `new_ui_subagent_settings_field_name` | Name (e.g. bill-analyzer)（基准无中文） |  |
| `new_ui_subagent_settings_field_description` | Description（基准无中文） |  |
| `new_ui_subagent_settings_field_when_to_use` | When to use (optional)（基准无中文） |  |
| `new_ui_subagent_settings_field_tools` | Allowed tools (optional, comma-separated)（基准无中文） |  |
| `new_ui_subagent_settings_field_prompt` | System instructions（基准无中文） |  |
| `new_ui_subagent_settings_tools_label` | Tools（基准无中文） |  |
| `new_ui_subagent_settings_save_failed` | Failed to save（基准无中文） |  |
| `new_ui_subagent_settings_name_exists` | A custom Subagent named “%1$s” already exists. Choose a different name.（基准无中文） | `%1$s` |
| `new_ui_subagent_settings_delete_title` | Delete Subagent（基准无中文） |  |
| `new_ui_subagent_settings_delete_confirm` | Delete custom Subagent “%1$s”? Its agents/%1$s.md file will be removed and cannot be undone.（基准无中文） | `%1$s` |
| `new_ui_route_scheduled_tasks` | Scheduled Tasks（基准无中文） |  |
| `new_ui_route_scheduled_task_detail` | Task Details（基准无中文） |  |
| `new_ui_route_scheduled_task_new` | New Scheduled Task（基准无中文） |  |
| `new_ui_route_scheduled_task_edit` | Edit Scheduled Task（基准无中文） |  |
| `new_ui_scheduled_notification_channel_results` | Scheduled task results（基准无中文） |  |
| `new_ui_scheduled_notification_channel_results_desc` | Summaries and updates delivered by Baicodex scheduled tasks（基准无中文） |  |
| `new_ui_scheduled_notification_channel_alerts` | Scheduled task alerts（基准无中文） |  |
| `new_ui_scheduled_notification_channel_alerts_desc` | Failures, auto-pause alerts, and actions awaiting unlock（基准无中文） |  |
| `new_ui_scheduled_notification_completed_fallback` | Scheduled task completed. Tap to view full conversation.（基准无中文） |  |
| `new_ui_scheduled_notification_failed_title` | Task failed: %1$s（基准无中文） | `%1$s` |
| `new_ui_scheduled_notification_auto_disabled_title` | Task paused: %1$s（基准无中文） | `%1$s` |
| `new_ui_scheduled_notification_failed_fallback` | Execution failed. Tap to inspect details.（基准无中文） |  |
| `new_ui_scheduled_notification_gui_ready_title` | Ready to run: %1$s（基准无中文） | `%1$s` |
| `new_ui_scheduled_action_run_now` | Run now（基准无中文） |  |
| `new_ui_scheduled_action_stop` | Stop（基准无中文） |  |
| `new_ui_multimodal_title` | 多模态 |  |
| `new_ui_multimodal_entry_summary` | 生图 / 生视频 / 生语音 / 决策模型 / 联网搜索 |  |
| `new_ui_multimodal_group_generation` | 生成能力 |  |
| `new_ui_multimodal_group_web` | 联网检索 |  |
| `new_ui_multimodal_image_title` | 模型生图 |  |
| `new_ui_multimodal_image_summary` | 选择供应商、接入 API Key，可设比例与清晰度，生成结果可自动发送并留档 |  |
| `new_ui_multimodal_video_title` | 模型生视频 |  |
| `new_ui_multimodal_video_summary` | 文生视频 / 首帧 / 首尾帧 / 参考主体，固定档位与模板，支持连接测试 |  |
| `new_ui_multimodal_voice_title` | 模型生语音 |  |
| `new_ui_multimodal_voice_summary` | 文本转语音，可选音色 / 语速 / 格式，生成后可试听与留档 |  |
| `new_ui_multimodal_decision_title` | 决策模型 |  |
| `new_ui_multimodal_decision_summary` | 负责多模态路由判定，可跟随当前选中模型或单独指定 |  |
| `new_ui_multimodal_web_summary` | 搜索与网页读取的后端选择（DuckDuckGo / DeepSeek / Tavily / 自定义） |  |
| `new_ui_multimodal_coming_soon` | 即将上线 |  |
| `new_ui_multimodal_video_placeholder` | 该页面正在实现：供应商选择、API Key 接入、固定档位与模板、连接测试。 |  |
| `new_ui_multimodal_voice_placeholder` | 该页面正在实现：供应商选择、API Key 接入、音色 / 语速 / 格式档位、连接测试与试听。 |  |
| `new_ui_multimodal_decision_placeholder` | 该页面正在实现：跟随当前选中模型 / 单独指定供应商与模型，用于多模态路由判定。 |  |
| `new_ui_web_tools_backend_tavily` | Tavily（旗舰检索） |  |
| `new_ui_web_tools_tavily_key_required` | 请填写 Tavily API Key |  |
| `new_ui_web_tools_tavily_url_invalid` | Tavily Base URL 须为合法的 HTTP(S) 地址 |  |
| `new_ui_web_tools_tavily_depth` | 检索深度 |  |
| `new_ui_web_tools_tavily_depth_basic` | 基础 |  |
| `new_ui_web_tools_tavily_depth_advanced` | 高级（旗舰） |  |
| `new_ui_web_tools_tavily_note` | Tavily 只提供检索，不提供网页正文读取；读取会自动退回本地直连。 |  |
| `new_ui_imagegen_auto_send_title` | 生成后直接发送 |  |
| `new_ui_imagegen_auto_send_summary` | 模型生图完成后自动把图片发到当前对话；关闭后只在工具结果里回文字 |  |
| `new_ui_imagegen_keep_history_title` | 留存到生成历史 |  |
| `new_ui_imagegen_keep_history_summary` | 生成的图片存入历史画廊，可随时回看、导出、删除；关闭后仅临时缓存在会话里 |  |
| `new_ui_multimodal_group_history` | 生成历史 |  |
| `new_ui_multimodal_history_title` | 图片生成历史 |  |
| `new_ui_multimodal_history_summary` | 查看已留存的生成图片，可回看、导出、删除；单张图片也可继续用于改图 |  |
| `se_pg_mm` | 多模态 |  |
| `se_pg_mm_sub` | 生图、生视频、生语音、决策模型与联网检索 |  |
| `se_mm_image` | 图像生成 |  |
| `se_mm_image_d` | 生图用的接口，独立填写，不占用对话模型的配置 |  |
| `se_mm_video` | 视频生成 |  |
| `se_mm_video_d` | 生视频用的接口，异步出片，一般要等几十秒到几分钟 |  |
| `se_mm_voice` | 语音生成 |  |
| `se_mm_voice_d` | 语音合成用的接口 |  |
| `se_mm_decision` | 决策模型 |  |
| `se_mm_decision_d` | 工具选择与意图判断走这条模型，留空则跟随当前对话模型 |  |
| `se_mm_none` | 不启用 |  |
| `se_mm_note` | 只写模型名不写厂商：各家生图 / 生视频接口路径不同，实际请求由适配层按厂商分发 |  |
| `se_mm_search_t` | 联网检索 |  |
| `se_mm_search_d` | 搜索工具使用的外部检索平台，密钥自行填写 |  |
| `se_mm_moved` | 搜索平台已移至：模型 →多模态 →联网检索 |  |
| `se_mm_proto` | 协议格式 |  |
| `se_mm_proto_d` | 不确定就选「自动」，会按厂商名与接口地址自动判断；选错会导致请求失败 |  |
| `se_mm_proto_auto` | 自动 |  |
| `se_mm_base` | 接口地址 |  |
| `se_mm_key` | 密钥 |  |
| `se_mm_model` | 模型名 |  |
| `se_mm_aspect` | 比例 |  |
| `se_mm_quality` | 清晰度 |  |
| `se_mm_quality_d` | 长边像素：1K 约 1024、2K 约 2048、4K 约 4096；越高越慢，部分厂商只支持到 2K |  |
| `se_mm_res` | 分辨率 |  |
| `se_mm_seconds` | 时长 |  |
| `se_mm_voicename` | 音色 |  |
| `se_mm_format` | 输出格式 |  |
| `se_mm_auth` | 鉴权方式 |  |
| `se_mm_preset` | 模型预设 |  |
| `se_mm_preset_custom` | 自定义（手动填写） |  |
| `se_no_avatar` | 不使用双方头像 |  |
| `se_no_avatar_d` | 消息列表里同时隐藏你的头像和 AI 头像；选中「不使用聊天卡片」时会自动勾上本项 |  |
| `se_pg_log` | 系统日志 |  |
| `se_pg_log_sub` | 工具调用与异常按天落盘，内容加密保存 |  |
| `se_tool_pref` | 工具偏好 |  |
| `se_tool_pref_sub` | 修改 / 删除文件前自动留存快照 |  |
| `se_backup_edit` | 修改文件自动备份 |  |
| `se_backup_edit_sub` | 每次编辑文件前保存一份快照，可随时恢复 |  |
| `se_backup_del` | 删除文件自动备份 |  |
| `se_backup_del_sub` | 删除前留存原文，之后仍能找回 |  |
| `se_backup_keep` | 有效期 |  |
| `se_backup_custom` | 自定义天数 |  |
| `se_backup_apply` | 应用 |  |
| `se_backup_view` | 已保存的备份 |  |
| `se_backup_show` | 展开 |  |
| `se_backup_hide` | 收起 |  |
| `se_backup_none` | 暂无备份 |  |
| `se_backup_restore` | 恢复 |  |
| `se_backup_fail` | 恢复失败 |  |
| `se_backup_forever` | 永久保存 |  |
| `se_backup_days` | %1$d 天 | `%1$d` |
| `se_backup_act_edit` | 修改 |  |
| `se_backup_act_del` | 删除 |  |
| `se_log_on` | 全局日志 |  |
| `se_log_on_sub` | 关闭后不再写入任何日志 |  |
| `se_log_keep` | 滚动覆盖天数 |  |
| `se_log_keep_sub` | 超过保留天数的日志文件会被自动清除 |  |
| `se_log_crypt` | 日志加密 |  |
| `se_log_crypt_on` | 已开启（不可关闭） |  |
| `se_log_crypt_sub` | 每行独立随机盐 + 流密码，拷到电脑也读不出明文 |  |
| `se_log_stat` | 日志占用 |  |
| `se_log_stat_none` | 暂无日志文件 |  |
| `se_log_stat_v` | %1$d 个文件 · %2$s | `%1$d`, `%2$s` |
| `se_log_view` | 查看今日日志 |  |
| `se_log_wipe` | 清空全部日志 |  |
| `se_log_wipe_ask_t` | 确认清空全部日志？ |  |
| `se_log_wipe_ask_d` | 清空后工具调用记录与异常堆栈全部消失。如遇问题可能无法辅助开发者排查原因。 |  |
| `se_log_wipe_wait` | 请等待 %1$d 秒 | `%1$d` |
| `se_log_wipe_now` | 确认清空 |  |
| `se_log_wipe_cancel` | 取消 |  |
| `se_log_share_today` | 转发当日日志 |  |
| `se_log_share_today_d` | 把今天的加密日志文件发到聊天、邮件或云盘 |  |
| `se_log_share_other` | 其他日志 |  |
| `se_log_share_other_d` | 按日期转发历史日志，或交给外部应用打开 |  |
| `se_log_open_dir` | 打开日志所在目录 |  |
| `se_log_open_dir_d` | 跳到 baicode/logs，自行整理或清理 |  |
| `se_log_act_share` | 转发 |  |
| `se_log_act_open` | 打开方式 |  |
| `se_log_none_today` | 当日还没有日志文件 |  |
| `se_log_fail` | 操作失败：%1$s | `%1$s` |
| `se_log_wipe_ok` | 已清空 %1$d 个日志文件 | `%1$d` |
| `se_log_none` | 今日暂无日志 |  |
| `se_backup_ok` | 已恢复 %1$s | `%1$s` |
| `se_custom` | 自定义 |  |
| `se_backup_unit` | 天 |  |
| `se_run_hist` | 执行历史 |  |
| `se_run_hist_sub` | 定时任务与工作流最近一次的结果 |  |
| `se_run_none` | 还没有执行记录 |  |
| `se_run_ok` | 成功 |  |
| `se_run_fail` | 失败 |  |
| `se_run_clear` | 清空历史 |  |
| `ui_avatar_size` | 头像大小 |  |
| `ui_avatar_size_d` | AI 与你自己两侧共用；关掉头像后不可调。 |  |
| `ui_bubble_pad_h` | 气泡左右内边距 |  |
| `ui_bubble_pad_v` | 气泡上下内边距 |  |
| `ui_bubble_radius` | 气泡圆角 |  |
| `ui_bubble_note` | 开「消息强制高圆角」时圆角自动 +2，内边距左右 +4、上下 −1。 |  |
| `ui_input_lines` | 输入框最大行数 |  |
| `ui_input_lines_v` | %1$d 行 | `%1$d` |
| `ui_input_max_h` | 浮窗输入最大高度 |  |
| `ui_input_note` | 行数控制输入栏能长多高，超出后在框内滚动；高度项作用于浮窗与展开输入区。 |  |
| `se_file_chip` | 文件显示偏好 |  |
| `se_file_chip_d` | 聊天正文里的路径改显示为「图标 + 文件名」小卡片，点击仍打开原来的打开方式面板 |  |
| `ms_key_rotate_t` | 使用 API key 轮换 |  |
| `ms_key_rotate_d` | 开启后你可以使用多个key并轮换，当某个key轮换失败的时候可以自动冻结并使用其他可用的key |  |
| `ms_keys_multi` | API key（可添加多个） |  |
| `ms_keys_add` | 添加 Key |  |
| `ms_keys_del` | 删除这个 Key |  |
| `ms_key_freeze_t` | key 失败时自动冻结 |  |
| `ms_key_freeze_d` | 某个 Key 请求失败就先冻起来，冻结期内轮换会跳过它 |  |
| `ms_key_freeze_time` | 冻结时长 |  |
| `ms_key_freeze_time_sub` | 到期后这把 Key 自动回到轮换队列 |  |
| `ms_freeze_10m` | 10 分钟 |  |
| `ms_freeze_30m` | 30 分钟 |  |
| `ms_freeze_1h` | 1 小时 |  |
| `ms_freeze_5h` | 5 小时 |  |
| `ms_freeze_10h` | 10 小时 |  |
| `ms_freeze_24h` | 24 小时 |  |
| `se_jump_t` | 上部消息跳转 |  |
| `se_jump_d` | 在回到底部键上方加一颗上键，点开可跳到历史任意一轮 |  |
| `se_jump_count` | 显示条数 |  |
| `se_jump_text` | 胶囊内容 |  |
| `se_jump_src_user` | 我发的话 |  |
| `se_jump_src_ai` | AI 第一句 |  |
| `se_jump_src_both` | 两者共同 |  |
| `se_jump_clip` | 截断显示 |  |
| `se_jump_clip_d` | 超出字数用省略号收尾 |  |
| `se_jump_chars` | 显示字数 |  |
| `se_jump_chars_v` | %1$d 字 | `%1$d` |
| `ctx_resend_t` | 压缩后重发模型 |  |
| `ctx_resend_note` | 默认继承本轮开始时的配置；实时则用三条杠上当前选中的配置 |  |
| `ctx_resend_inherit` | 默认（继承） |  |
| `ctx_resend_live` | 实时（当前配置） |  |
| `pe_a11y_t` | 屏幕操作 |  |
| `pe_a11y_d` | 让 AI 读屏、点屏。不开也能聊，只是屏幕类工具跑不通。 |  |
| `pe_overlay_t` | 悬浮窗 |  |
| `pe_overlay_d` | 让「正在进行」的胶囊浮在其他应用上层。 |  |
| `pe_battery_t` | 后台保活 |  |
| `pe_battery_d` | 加进电池优化白名单，锁屏后任务不会被系统掐掉。 |  |
| `pe_files_t` | 所有文件访问 |  |
| `pe_files_d` | 读写任意目录。不开也能用，读写文件时会退回应用私有目录。 |  |
| `pe_storage_t` | 存储读写 |  |
| `pe_storage_d` | Android 10 及以下需要它才能读写外部存储。 |  |
| `pe_mic_t` | 麦克风 |  |
| `pe_mic_d` | 语音输入用。不开就只能打字。 |  |
| `pe_notice_t` | 通知 |  |
| `pe_notice_d` | 任务完成、定时提醒靠它提示。 |  |
| `pe_alarm_t` | 精确闹钟 |  |
| `pe_alarm_d` | 定时任务要按点触发就得开，否则系统会往后推。 |  |
| `pre_title` | 个人偏好 |  |
| `pre_step_fmt` | 第 %1$d / %2$d 步 | `%1$d`, `%2$d` |
| `pre_next` | 下一步 |  |
| `pre_prev` | 上一步 |  |
| `pre_save` | 保存 |  |
| `pre_finish` | 开始使用 |  |
| `pre_model_t` | 用哪个模型出题 |  |
| `pre_model_d` | 测试题与总结都走这条配置，选「跟随当前」即可 |  |
| `pre_model_note` | 这条只用于出题和总结，不影响你聊天用的模型。 |  |
| `pre_model_follow` | 跟随当前 |  |
| `pre_model_empty` | 还没有模型配置，先在引导里配一条。 |  |
| `pre_mbti_t` | 你的 MBTI |  |
| `pre_mbti_d` | 知道就直接选，不知道可以让 AI 出一套题 |  |
| `pre_mbti_none` | 未选择 |  |
| `pre_quiz_start` | 生成测试题 |  |
| `pre_quiz_running` | 生成中… |  |
| `pre_quiz_note` | AI 会出十道二选一，按你的选择换算成类型，仅供粗略参考。 |  |
| `pre_quiz_progress` | 第 %1$d / %2$d 题 | `%1$d`, `%2$d` |
| `pre_quiz_short` | 答题太少，结果不可靠，先手动选一个吧。 |  |
| `pre_gen_fail` | 没拿到测试题，检查模型配置后再试，也可以直接手动选。 |  |
| `pre_use_t` | 你用 AI 做什么 |  |
| `pre_use_d` | 多选，决定默认的语气与详略 |  |
| `pre_use_note` | 选中的用途会写进系统提示，影响回答的默认取向。 |  |
| `pre_use_code` | 代码编写 |  |
| `pre_use_ops` | 系统运维 |  |
| `pre_use_rp` | 角色扮演 |  |
| `pre_use_write` | 写作 |  |
| `pre_use_study` | 学习咨询 |  |
| `pre_use_life` | 日常生活 |  |
| `pre_code_t` | 代码风格 |  |
| `pre_code_d` | 多选，注释怎么写、要不要解释 |  |
| `pre_code_none` | 注释少而准 |  |
| `pre_code_why` | 注释解释为什么 |  |
| `pre_code_doc` | 关键处写文档注释 |  |
| `pre_style_t` | 输出风格 |  |
| `pre_style_d` | 单选，决定回复的详略 |  |
| `pre_style_terse` | 精简，只给结论 |  |
| `pre_style_detail` | 详细，带解释 |  |
| `pre_style_step` | 分步骤，可照做 |  |
| `pre_ask_t` | 遇到歧义怎么办 |  |
| `pre_ask_d` | 单选，决定先问还是自己判断 |  |
| `pre_ask_always` | 先问我 |  |
| `pre_ask_self` | 自己判断 |  |
| `pre_ask_mix` | 小事自己判断，大事问我 |  |
| `pre_extra_t` | 还有什么要补充 |  |
| `pre_extra_d` | 选填，写清楚你的习惯与禁忌 |  |
| `pre_extra_ph` | 例如：回复不要加表情符号；讲代码时先给结论再解释；不要动我的系统目录。 |  |
| `pre_sum_t` | AI 总结 |  |
| `pre_sum_d` | 把上面的回答压成一段，直接喂给系统提示 |  |
| `pre_sum_none` | 还没生成，点下面按钮让 AI 总结一下。 |  |
| `pre_sum_gen` | 让 AI 总结 |  |
| `pre_sum_running` | 总结中… |  |
| `pre_sum_edit` | 改为手写 |  |
| `pre_sum_fail` | 总结失败，检查模型配置后再试，也可以手写。 |  |
| `pre_done_t` | 配置完成 |  |
| `pre_done_d` | 这些偏好已经写进系统提示，之后随时可以在设置 → 对话 → 个人偏好里改。 |  |
| `pre_ask_title` | 让 AI 更了解你 |  |
| `pre_ask_body` | 花两分钟填几道题：你用它做什么、代码怎么写、喜欢多详细、有歧义要不要先问。填完这些会写进系统提示，回答会更贴合你的习惯。 |  |
| `pre_ask_never` | 永久不再提示此消息 |  |
| `pre_ask_later` | 暂不需要 |  |
| `pre_ask_go` | 开始配置 |  |
| `pre_page_t` | 个人偏好 |  |
| `pre_page_d` | 这些内容会拼进系统提示 |  |
| `pre_inject_t` | 注入系统提示 |  |
| `pre_inject_d` | 关掉后画像不再发给模型，但内容仍保留 |  |
| `pre_edit` | 重新配置 |  |
| `pre_clear` | 清空画像 |  |
| `pre_empty` | 还没有配置偏好。点下面的按钮，两分钟填完就能让回答更贴合你。 |  |
| `pre_clear_t` | 清空个人偏好 |  |
| `pre_clear_d` | 清空后画像不再注入，下次进应用会重新询问。这条操作不可撤销。 |  |
| `pre_mbti_show` | MBTI（基准无中文） |  |
| `pre_use_show` | 主要用途 |  |
| `pre_sum_show` | 画像 |  |
| `upd_page_t` | 检查更新 |  |
| `upd_page_d` | 汇总概览、搜索历史版本，来源可在 GitHub 与官方接口之间切换 |  |
| `upd_ov_total` | 版本总数 |  |
| `upd_ov_latest` | 最新版本 |  |
| `upd_ov_oldest` | 最早版本 |  |
| `upd_ov_dl` | 累计下载 |  |
| `upd_ov_size` | 总体积 |  |
| `upd_src_t` | 更新来源 |  |
| `upd_src_d` | GitHub 提供完整的版本说明与历史，官方接口只返回最新一条 |  |
| `upd_src_gh` | GitHub（基准无中文） |  |
| `upd_src_gh_d` | 默认来源，完整的版本列表与更新日志 |  |
| `upd_src_off` | 官方接口 |  |
| `upd_src_off_d` | 只取最新版本，适合只关心是否更新的场景 |  |
| `upd_refresh` | 获取最新 |  |
| `upd_full` | 全量刷新 |  |
| `upd_loading` | 加载中… |  |
| `upd_err` | 请求失败：%1$s | `%1$s` |
| `upd_search` | 搜索 |  |
| `upd_search_h` | 输入版本号或关键词 |  |
| `upd_list_t` | 版本记录 |  |
| `upd_list_d` | 共 %1$d 个版本 | `%1$d` |
| `upd_empty` | 暂无记录，点上方按钮获取 |  |
| `upd_no_body` | 这个版本没有填写更新说明 |  |
| `upd_open_gh` | 在浏览器打开 |  |
| `upd_cur` | 当前 |  |
| `upd_pre` | 预发布 |  |
| `upd_dl_unit` | 次下载 |  |
| `upd_is_latest` | 当前版本已是最新 |  |
| `se_new_drawer_t` | 使用新版的侧边抽屉UI |  |
| `se_pg_pref` | 偏好 |  |
| `se_pg_pref_sub` | 触感、文件显示、桌宠与回车行为 |  |
| `se_enter_send` | 回车键发送 |  |
| `se_enter_send_on` | 回车直接发送，Shift+回车换行 |  |
| `se_enter_send_off` | 回车只换行，不发送 |  |
| `dw_grp_pin` | 置顶 |  |
| `dw_grp_today` | 今天 |  |
| `dw_grp_yday` | 昨天 |  |
| `dw_grp_week` | 近七天 |  |
| `dw_grp_month` | 近一个月 |  |
| `dw_grp_year` | 近一年 |  |
| `dw_grp_old` | 一年前 |  |
| `se_new_ui_d` | 对设置UI进行了全新优化，开启后拥有更舒适的样式与UI |  |
| `se_new_drawer_d` | 对侧边抽屉进行了全新优化，开启后拥有更舒适的样式与UI |  |
| `cs2_sum_name_key` | 当前摘要档位名：简明 / 详细 / 全面 |  |
| `cs2_sum_words_key` | 字数上限的数字，0 表示不限 |  |
| `cs2_sum_words_whole_key` | 整句写法：如「800字以内」，不限时是一句说明 |  |
| `cs2_sum_keep_key` | 保留最近 N 条消息，跟随「保留条数」 |  |
| `cs2_sum_ctx_key` | 上下文预算 token 数，跟随「上下文预算」 |  |
| `cs2_sum_extra_ph` | 补充总结要求，原要求不受影响 |  |
| `cs2_sum_vars` | 可用变量（点一下插入到上面输入框末尾） |  |
| `cs2_inj_time` | 时间 |  |
| `cs2_inj_batt` | 电量 |  |
| `cs2_inj_place` | 位置 |  |
| `cs2_inj_mem_n` | 记忆注入条数 |  |
| `cs2_inj_none` | 当前没有注入任何信息 |  |
| `cs2_inj_mem_free` | （记忆不限条数） |  |
| `cs2_star_sub` | 按会话归组；点「打开」跳到聊天并定位到那条消息 |  |
| `cs2_star_empty2` | 还没有收藏任何消息。聊天里长按消息可以收藏。 |  |
| `cs2_sec_input` | 输入 |  |
| `cs2_sec_output` | 输出 |  |
| `cs2_meta_title` | 附带请求信息 |  |
| `cs2_meta_sub` | 回复底部那行小字附带什么，逐项可关，默认全开 |  |
| `cs2_meta_speed` | 生成速度 |  |
| `cs2_meta_latency` | 耗时 |  |
| `cs2_meta_first` | 首字延迟 |  |
| `cs2_meta_time` | 时间 |  |
| `cs2_lv_min` | 极简 |  |
| `cs2_lv_full` | 全面 |  |
| `cs2_lv_detail` | 详细 |  |
| `cs2_sty_rigor` | 严谨 |  |
| `cs2_sty_draw` | 绘图 |  |
| `cs2_sty_sci` | 科学 |  |
| `cs2_po_on_sub` | 输入框显示魔法棒，可一键改写提示词 |  |
| `cs2_po_lang` | 默认语种 |  |
| `cs2_po_noask` | 永不询问优化方向 |  |
| `cs2_po_noask_sub` | 优化时不会反问，信息不够就按最短理解直接改；实在改不了就保留原话 |  |
| `cs2_po_pref` | 自定义优化偏好 |  |
| `cs2_po_pref_on` | 按下面的档位与风格改写 |  |
| `cs2_po_style` | 风格 |  |
| `cs2_po_extra` | 开启自定义补充优化 |  |
| `cs2_po_extra_sub` | 下面的「优化方向自定义」会追加到优化提示词末尾 |  |
| `cs2_inj_time_sub` | 日期进系统提示，时分随每条请求刷新 |  |
| `cs2_inj_batt_sub` | 当前电量百分数与是否在充电 |  |
| `cs2_inj_place_sub` | 大致位置，首次开启会申请定位权限 |  |
| `cs2_inj_noti_sub` | 最近几条通知的标题与正文，需要通知使用权 |  |
| `cs2_inj_usage_sub` | 今日各应用使用时长，需要使用情况访问权限 |  |
| `cs2_inj_dev_sub` | 屏幕分辨率、内存、ABI 与 CPU 核数 |  |
| `cs2_inj_mem_sub` | 长期记忆条目，条数可在下方调整 |  |
| `cs2_meta_speed_sub` | tok/s，流式才有 |  |
| `cs2_meta_req_sub` | 耗时、首字、时间、厂商、模型 |  |
| `cs2_meta_model_sub` | 具体模型名 |  |
| `cs2_meta_prov_sub` | 走的是哪家服务 |  |
| `cs2_meta_latency_sub` | 整轮生成用了多久 |  |
| `cs2_meta_first_sub` | 首个字出来的时间 |  |
| `cs2_meta_time_sub` | 这条回复的时间点 |  |
| `cs2_meta_usage_sub` | 本轮 token 数 |  |
| `cs2_po_off_sub` | 已关闭：输入框不显示魔法棒，下面的选项全部收起 |  |
| `cs2_po_keep_lang_b` | 关闭后按这里的语种统一输出，选「自动」则由模型按原文判断。 |  |
| `cs2_po_ask_on` | 信息不够时会输出「请先确认」让你补充 |  |
| `cs2_po_pref_off` | 关闭时由优化模型自己判断详略与写法 |  |
| `cs2_po_extra_off` | 关闭时不追加任何自定义写法要求 |  |
| `cs2_inj_mem_n_v` | （记忆 %1$d 条） | `%1$d` |
| `cs2_list_sep` | 、（基准无中文） |  |
| `cs2_star_count` | 收藏 %1$d 条 · | `%1$d` |
| `cs2_inj_done` | 已注入： |  |
| `cs2_po_keep_lang_a` | 开启保留原语言时：原文写的中文就还是中文，只改表达不翻译； |  |
| `cs2_lang_en` | 英文 |  |
| `cs2_lang_ja` | 日文 |  |
| `cs2_lang_ko` | 韩文 |  |
| `cs2_lang_fr` | 法文 |  |
| `cs2_lang_de` | 德文 |  |
| `cs2_lang_ru` | 俄文 |  |
| `cs2_lang_es` | 西班牙文 |  |
| `cs2_lang_pt` | 葡萄牙文 |  |
| `mdl_ds_import` | 从 DeepSeek 导入历史 |  |
| `mdl_ds_import_sub` | 粘贴导出链接，自动下载解析并绑定工作区 |  |
| `mdl_ds_need_url` | 先把导出链接粘贴进来 |  |
| `mdl_ds_parsing` | 下载完成，正在解析… |  |
| `mdl_ds_no_file` | 读不到这个文件 |  |
| `mdl_ds_title` | 导入 DeepSeek 历史 |  |
| `mdl_ds_step5` | 导入的会话会存成新会话，标题是否带后缀由下方「C 端」开关决定；导入后自动绑定当前工作区，图片附件放在工作区的 deepseek_import 目录下。 |  |
| `mdl_ds_url_ph` | 粘贴导出链接 https://…zip?… |  |
| `mdl_ds_csuffix` | C 端 |  |
| `mdl_ds_suffix_on` | 导入的会话标题自动带「（DeepSeek）」，和原有会话区分开 |  |
| `mdl_ds_suffix_off` | 已关闭：标题按原样导入，容易和原有会话混在一起 |  |
| `mdl_ds_suffix_warn` | 已关闭 C 端后缀：导入的会话不再带来源标记，容易和原有会话混在一起，找起来会乱。 |  |
| `mdl_ds_done` | 已导入 |  |
| `mdl_busy` | 处理中… |  |
| `mdl_ds_pick_zip` | 选本地 zip |  |
| `mdl_file_stream_fail` | 读不出文件流，可能是权限或文件已被移走 |  |
| `mdl_try_prompt` | 用一句话介绍你自己 |  |
| `mdl_loading` | 加载中…（首次加载大模型要十几秒） |  |
| `mdl_load_first` | 先加载一个模型 |  |
| `mdl_generating` | 生成中… |  |
| `mdl_load_first_test` | 先加载一个模型再测 |  |
| `mdl_conn_testing` | 连通性测试中… |  |
| `mdl_dl_busy` | 已有下载在进行，先等它下完或取消 |  |
| `mdl_importing` | 导入中… |  |
| `mdl_unloaded` | 已卸载模型，内存已释放 |  |
| `mdl_mirror_wait` | 等待测速… |  |
| `mdl_done` | 完成 |  |
| `mdl_stt_off` | 关闭（不使用语音输入） |  |
| `mdl_stt_sys` | 系统识别（本地，免费） |  |
| `mdl_stt_sherpa` | Sherpa NCNN（本地） |  |
| `mdl_stt_openai` | OpenAI STT（远程） |  |
| `mdl_stt_deepgram` | Deepgram STT（远程） |  |
| `mdl_stt_sys_fallback` | 系统识别（sherpa 运行时不可用） |  |
| `mdl_sherpa_dir_bad` | 目录不完整：需 7 个模型文件（encoder/decoder/joiner 的 param·bin + tokens.txt） |  |
| `mdl_sherpa_builtin` | 运行时与模型均已内置，目录留空即用内置模型 |  |
| `mdl_sherpa_no_model` | 包内没带模型，请下载或填一个模型目录 |  |
| `mdl_dl_url` | 模型下载地址 |  |
| `mdl_preparing` | 准备中… |  |
| `mdl_use_downloaded` | 用已下载的 |  |
| `mdl_none_downloaded` | 还没有下过模型 |  |
| `mdl_fetch_fail` | 拉取失败 |  |
| `mdl_unnamed` | 未命名 |  |
| `mdl_kind_bool` | 开关 |  |
| `mdl_rule_help_b` | 「值」按 JSON 写，字符串带引号、布尔写 true/false、数字直写。匹配模型可写多个，逗号分隔。 |  |
| `mdl_no_model` | 未选模型 |  |
| `mdl_pick_local` | 选本地模型 |  |
| `mdl_probe_text` | 文字轮： |  |
| `mdl_sa_need_name` | 名称不能为空 |  |
| `mdl_sa_need_tool` | 至少勾一个工具 |  |
| `mdl_ds_count` | 已导入 %1$d 个会话 · %2$d 条消息 · %3$d 个附件 | `%1$d`, `%2$d`, `%3$d` |
| `mdl_ds_progress` | 正在下载 %1$s MB%2$s | `%1$s`, `%2$s` |
| `mdl_ds_start` | 开始导入 |  |
| `mdl_unknown_reason` | 未知原因 |  |
| `mdl_load_fail` | 加载失败： |  |
| `mdl_gen_fail` | 生成失败(%1$d)： | `%1$d` |
| `mdl_conn_fail` | 连通性测试失败(%1$d)： | `%1$d` |
| `mdl_mirror_best` | 当前最优：%1$s | `%1$s` |
| `mdl_mirror_none` | 无可用节点 |  |
| `mdl_sherpa_no_abi` | 本包在 %1$s 上没有 sherpa 运行时，选它会改用系统识别 | `%1$s` |
| `mdl_sherpa_ext` | 使用外部模型：%1$s | `%1$s` |
| `mdl_dl_pct` | 下载中 %1$d%% | `%1$d` |
| `mdl_dl_start` | 下载模型 |  |
| `mdl_rules_on` | %1$d/%2$d 条启用 | `%1$d`, `%2$d` |
| `mdl_no_value` | 未填值 |  |
| `mdl_kind_enum` | 枚举 |  |
| `mdl_local_gguf` | · 本地 GGUF |  |
| `mdl_file_at` | 文件在 %1$s，可以用文件管理器直接放进来 | `%1$s` |
| `mdl_backend_switched` | 聊天后端已切到「%1$s」 | `%1$s` |
| `mdl_mem_risk_high` | 这个体积已经超过总内存的 90%：加载时会长时间无响应，之后后台应用会被系统杀掉、输入法与动画掉帧，最坏情况是 App 被 OOM 直接结束、手机短时间无法操作。  强烈建议改用 1.5B 或 3B 的 Q4_K_M 量化。 |  |
| `mdl_mem_risk_mid` | 超过总内存的 60%：加载后可用内存会明显减少，可能出现后台应用被杀、切换应用重载、输入法掉帧。  建议优先选更小的量化或更小的参数量。 |  |
| `mdl_dir_offline` | %1$s，断网也能用 | `%1$s` |
| `mdl_engine_ready` | 推理引擎：已就绪（llama.cpp · %1$s） | `%1$s` |
| `mdl_engine_down` | 推理引擎：不可用 · %1$s | `%1$s` |
| `mdl_abi_missing` | 当前 ABI 没编进来 |  |
| `mdl_backend_suffix` | · 后端 %1$s（%2$s） | `%1$s`, `%2$s` |
| `mdl_local_llama` | 本地 llama.cpp |  |
| `mdl_cloud_api` | 云端 API |  |
| `mdl_ds_fail` | 导入失败： |  |
| `mdl_import_fail` | 导入失败： |  |
| `mdl_backend` | 对话后端： |  |
| `mdl_ready` | 已就绪： |  |
| `mdl_dl_fail` | 下载失败： |  |
| `mdl_switched` | 已切换： |  |
| `mdl_rule_help_a` | 说明：「路径」是请求体里的位置，点号分层（thinking.type 表示 {\"thinking\":{\"type\":…}}）； |  |
| `mdl_ds_step1` | ① 打开 DeepSeek，左上角唤出侧边栏 → 个人信息 → 数据管理 |  |
| `mdl_ds_step2` | ② 点「导出所有历史对话」，导出完成后复制下载链接 |  |
| `mdl_ds_step3` | ③ 回到这里粘贴链接，点开始导入 |  |
| `mdl_ds_step4` | 链接是带签名的临时地址（约 7 天过期），过期了重新导出一次即可。 |  |
| `mdl_probe_image` | 图片轮： |  |
| `mdl_probe_text_body` | 测试测试 |  |
| `ia_lan_accept` | 接活 |  |
| `ia_lan_listening` | 已监听 |  |
| `ia_lan_stopped` | 已停止接活 |  |
| `ia_port_range` | 端口要 1024~65535 之间的数字 |  |
| `ia_done_prefix` | 已 |  |
| `ia_lan_stop_listen` | 已停止监听 |  |
| `ia_pair_refreshed` | 配对码已更新，旧码作废 |  |
| `ia_scanning` | 正在扫描… |  |
| `ia_pairing` | 正在配对… |  |
| `ia_probing` | 正在探活… |  |
| `ia_asking_peer` | 正在问对面… |  |
| `ia_unpaired` | 已解除配对 |  |
| `ia_lin_busy` | [安装已在进行中]等当前任务结束再点 |  |
| `ia_lin_need_env_left` | [先装 Ubuntu 环境]点左边「安装环境」 |  |
| `ia_lin_need_env_top` | [先装 Ubuntu 环境]点上面「安装环境」 |  |
| `ia_lin_apt_index` | · apt 索引 |  |
| `ia_lin_installed` | · 已装 |  |
| `ia_lin_sysinfo` | 系统信息 |  |
| `ia_lin_disk` | 磁盘占用 |  |
| `ia_lin_updates` | 待更新 |  |
| `ia_lin_clean` | 清缓存 |  |
| `ia_lin_ranking` | 占用排行 |  |
| `ia_lin_netdiag` | 网络诊断 |  |
| `ia_lin_first_install` | 首次装包会先更新 apt 索引（约 1-2 分钟，终端里有进度），之后秒开。 |  |
| `ia_lin_term_placeholder` | (终端输出会显示在这里) |  |
| `ia_mi_places` | 位） |  |
| `ia_mi_no_client` | 没注入 client_id，拼不出授权链接 |  |
| `ia_mi_need_code` | 先把 code 粘进来 |  |
| `ia_mi_signed_out` | 已退出，设备身份保留（换身份等于换一个客户端） |  |
| `ia_mi_signed_in` | 已在 |  |
| `ia_mi_device` | 设备 |  |
| `ia_mi_model_unknown` | 型号未知 |  |
| `ia_mi_need_number` | siid / piid 必须是数字 |  |
| `ia_mi_timeout_range` | 超时只接受 1000~20000 的整数（毫秒） |  |
| `ia_mi_login_state` | 登录态： |  |
| `ia_mi_identity` | 接入身份： |  |
| `ia_sess_no_file` | 读不到这个文件 |  |
| `ia_sess_list` | 会话列表 |  |
| `ia_sess_empty` | 还没有会话 |  |
| `ia_rename` | 重命名 |  |
| `ia_sess_summarize` | 触发总结（上下文压缩） |  |
| `ia_sess_compact_fail` | 压缩失败 |  |
| `ia_sess_mem_all` | 整理记忆（扫描全部会话） |  |
| `ia_sess_scan_start` | 开始扫描全部会话，可能要一会儿… |  |
| `ia_sess_mem_fail` | 整理失败 |  |
| `ia_sess_export` | 导出会话 |  |
| `ia_sess_delete_hard` | 删除会话（不可恢复） |  |
| `ia_working` | 正在处理… |  |
| `ia_sess_import` | 导入会话 |  |
| `ia_sess_import_sub` | 选本应用导出的 JSON 文件，会重建为新的会话 |  |
| `ia_pick_file` | 选择文件 |  |
| `ia_sess_rename` | 重命名会话 |  |
| `ia_cancel` | 取消 |  |
| `ia_save` | 保存 |  |
| `ia_sess_delete` | 删除会话 |  |
| `ia_delete` | 删除 |  |
| `ia_deleted` | 已删除 |  |
| `ia_current` | 当前 |  |
| `ia_pinned` | 置顶 |  |
| `ia_sess_actions` | 会话操作 |  |
| `ia_lan_running_at` | %1$s 接活 | `%1$s` |
| `ia_pair_ok` | 配对成功：%1$s | `%1$s` |
| `ia_peer_online` | %1$s 在线 | `%1$s` |
| `ia_port_changed` | 端口改成 %1$d，重开开关后生效 | `%1$d` |
| `ia_conc_changed` | 并发改成 %1$d 路 | `%1$d` |
| `ia_lin_bad_pkg` | [包名不合法] %1$s | `%1$s` |
| `ia_mi_ip_unknown` | IP 未知 |  |
| `ia_mi_lan_found` | 局域网探到 %1$d 台 | `%1$d` |
| `ia_mi_current_value` | 当前值：%1$s | `%1$s` |
| `ia_mi_region_changed` | 区域已切到 %1$s，重新登录一次才会用新区域的接口 | `%1$s` |
| `ia_mi_timeout_set` | 超时已改成 %1$d ms | `%1$d` |
| `ia_sess_total` | 共 %1$d 个 · 当前会话置顶 | `%1$d` |
| `ia_sess_switched` | 已切到「%1$s」 | `%1$s` |
| `ia_sess_export_fmt` | 导出格式 · |  |
| `ia_sess_actions_dot` | 会话操作 · |  |
| `ia_sess_show_more` | 展开更多（还有 %1$d 个） | `%1$d` |
| `ia_sess_delete_confirm` | 确定删除「%1$s」？里面 %2$d 条消息会一起删掉，删了找不回来。 | `%1$s`, `%2$d` |
| `ia_sess_count` | %1$d 条 | `%1$d` |
| `fl_name_ph` | 给这条流起个名字 |  |
| `fl_need_step` | 至少写清一步要做什么 |  |
| `fl_bad_time` | 时间格式不对，写成 08:30 这种 |  |
| `fl_step_suffix` | 步 |  |
| `fl_untimed` | · 未定时 |  |
| `gh_need_cookie` | 先把 cookie 粘进来 |  |
| `gh_signed_in_at` | 已登录：@$u |  |
| `gh_account` | GitHub 账号 |  |
| `gh_signed_in_saved` | 已登录 · cookie 已存本机 |  |
| `gh_relogin` | 重新登录 |  |
| `gh_sign_out` | 退出登录 |  |
| `gh_signed_out` | 已退出登录 |  |
| `gh_step_inapp` | ① 应用内登录（推荐）：登录完自动回写 |  |
| `gh_login_inapp` | 在应用内登录 GitHub |  |
| `gh_step_browser` | ② 外部浏览器登录：登录后把 cookie 粘回下面 |  |
| `gh_open_browser` | 用浏览器打开登录页 |  |
| `gh_paste_hint` | 登录完成后回到这里，把 github.com 的 cookie 粘到下面 |  |
| `gh_paste` | 粘贴 |  |
| `gh_clip_empty` | 剪贴板里没有文本 |  |
| `gh_verifying` | 正在核对… |  |
| `gh_cookie_note` | cookie 只存本机加密库，界面上不会回显；换账号直接重新登录即可。 |  |
| `gh_privacy_note` | 登录只用于本地身份显示（头像 + 用户名），cookie 存进本机加密库，不经过任何自有服务器。 |  |
| `gh_web_auto_return` | 登录后会自己回来，不用手动关页面 |  |
| `gh_web_got_cookie` | 拿到 cookie，正在核对账号… |  |
| `gh_web_title` | GitHub 登录 |  |
| `gh_web_sub` | 不经过任何自有服务器，登录后只把 cookie 存进本机加密库 |  |
| `gh_web_signed_in` | 已登录 |  |
| `gh_web_not` | 没 |  |
| `ps_share_fail` | 分享失败：无法生成共享链接 |  |
| `ps_share` | 分享文件 |  |
| `ps_share_none` | 没有可用的分享方式 |  |
| `ps_copy_all` | 复制全文 |  |
| `ps_copied_all` | 已复制全文 |  |
| `ps_open_with` | 用其他应用打开 |  |
| `ps_gone` | 文件不存在，可能已被移动或删除 |  |
| `ps_open_with_sub` | 交给 MT 管理器、浏览器、图片查看器等 |  |
| `ps_inline_preview` | 内置预览 |  |
| `ps_preview_page` | 在本应用里直接渲染页面 |  |
| `ps_preview_image` | 在本应用里直接查看图形 |  |
| `ps_preview_text` | 在本应用里直接阅读文本 |  |
| `ps_preview_unsupported` | 该类型不支持内置预览 |  |
| `ps_read_fail` | 读取失败，请用其他应用打开 |  |
| `ps_share_sub` | 发到聊天、邮件或云盘 |  |
| `ps_copy_path` | 复制路径 |  |
| `ps_copy_path_sub` | 把完整路径放进剪贴板 |  |
| `ps_path_copied` | 路径已复制 |  |
| `fl_steps` | 步骤 |  |
| `fl_last_run` | 上次 |  |
| `gh_web_verify_fail` | 核对失败： |  |
| `b4_width` | 宽度 |  |
| `b4_height` | 高度 |  |
| `b4_alpha` | 透明度 |  |
| `b4_font_size` | 字号 |  |
| `b4_ask_extra` | ；补充： |  |
| `b4_prompt_tags` | 提示词标签 |  |
| `b4_native_search_off` | 该配置未在模型能力里声明支持原生搜索，先到设置里勾上再开 |  |
| `b4_open_drawer` | 打开会话抽屉 |  |
| `b4_editing_cancel` | 正在编辑这条消息 · 点这里取消 |  |
| `b4_opt_empty_in` | 先写点内容再优化 |  |
| `b4_opt_no_model` | 还没配优化模型：设置 → 模型 → 提示词优化 |  |
| `b4_opt_empty_out` | 模型没返回内容，换个优化模型或稍后再试 |  |
| `b4_popup_log_b` | 弹窗打开(兜底) attach=$showAttach cfg=$showCfg model=$showModel sdk=${android.os.Build.VERSION.SDK_INT} |  |
| `b4_onboard_a11y` | 普通用户让 AI 代你操作屏幕，靠的就是这个开关。现在不开启也能先用，之后在设置 → 权限 里随时能开。 |  |
| `b4_emoji_dir` | 图片放在 |  |
| `b4_default_white` | 默认白 |  |
| `b4_locating` | 定位： |  |
| `b4_cpu_60s` | 近 60 秒合计 CPU |  |
| `b4_official_link` | 官方直链 |  |
| `b4_manifest_empty` | 清单为空 |  |
| `b4_pref_code` | 代码编写 |  |
| `b4_pref_ops` | 系统运维 |  |
| `b4_pref_role` | 角色扮演 |  |
| `b4_pref_write` | 写作 |  |
| `b4_pref_study` | 学习咨询 |  |
| `b4_pref_daily` | 日常生活 |  |
| `b4_a11y_step1` | 点下面「去开启」，跳到系统的无障碍页面 |  |
| `b4_a11y_step2` | 点「已下载的服务」→「Baicodex 屏幕操作」 |  |
| `b4_a11y_step3` | 打开开关，弹窗里选「允许」 |  |
| `b4_a11y_grey` | 开关是灰的：设置 → 应用 → Baicodex → 右上角 ⋮ → 允许受限设置，再回来开 |  |
| `b4_a11y_go1` | 点下面「去开启无障碍」，跳到系统的无障碍页面 |  |
| `b4_a11y_open` | 去开启 |  |
| `b4_checking` | 检测中… |  |
| `b4_failed` | 失败 |  |
| `b4_off_state` | 未开启 |  |
| `b4_auto_fill` | 留空则自动生成 |  |
| `b4_can_be_blank` | 可留空 |  |
| `b4_a2a_warn_a` | 注意：服务端跑在 App 进程里，进程被系统杀掉就断了；外部请求不会弹工具确认框， |  |
| `b4_a2a_warn_b` | 只有「工具策略 = 永久允许」的工具才会被执行，其余一律拒绝。 |  |
| `b4_days` | 天数 |  |
| `b4_no_plugin_rows` | 没有可显示的插件行。 |  |
| `b4_not_started` | 未启动 |  |
| `b4_dsh_booting` | 启动中…（首次会自举 Node 24 并安装 dsh，可能需要几分钟） |  |
| `b4_stopped` | 已停止 |  |
| `b4_entry` | 入口： |  |
| `b4_starting` | 启动中 |  |
| `b4_start_failed` | 启动失败： |  |
| `b4_local_service` | 本机服务： |  |
| `b4_persona_note_a` | 两段是叠加关系，不是二选一：角色卡里的提示与这里的预设都会进系统提示， |  |
| `b4_persona_note_b` | 这一段只决定谁在前面。角色提示写得强势时选「自定义在前」，把人设压不住的那部分放到前面。 |  |
| `b4_wipe_webview_a` | 会清掉 WebView 的 Cookie、WebStorage、缓存与表单记录，之后各网站都要重新登录。 |  |
| `b4_wipe_webview_b` | 音乐专区的登录态在加密库里，不受影响。 |  |
| `b4_wipe_webview_c` | 会清 WebView 的 Cookie、WebStorage、缓存与表单记录。清完各网站要重新登录； |  |
| `b4_wipe_webview_d` | 音乐专区的登录态存在加密库里，不受影响，要清请到对应平台卡片单独清。 |  |
| `b4_vbai_official` | Vbai 官方中转 |  |
| `b4_create_failed` | 创建失败 |  |
| `b4_katex_fallback` | （KaTeX 不可用，公式会退回 JLaTeXMath） |  |
| `b4_diff_path` | %1$s  － 原代码 | `%1$s` |
| `b4_task_suffix` | 任务： |  |
| `b5_snippet_sub` | 把常用片段插进输入框，只对这次发言生效 |  |
| `b5_emoji_note` | ，索引跟着配置一起存。删掉的那条模型再也调不出来，换图只影响显示。 |  |
| `b5_inherit_glass` | 继承液态玻璃 |  |
| `b5_moved_up` | %1$s 已上移 | `%1$s` |
| `b5_quality_switched` | 音质已切到 %1$s | `%1$s` |
| `b5_cleared` | 已清掉 |  |
| `b5_chars_close` | 字符） |  |
| `b5_sending_code` | 正在发验证码… |  |
| `b5_logging_in` | 正在登录… |  |
| `b5_login_ok` | 登录成功 |  |
| `b5_checking_account` | 正在查账号… |  |
| `b5_cookie_saved` | %1$s cookie 已存进加密库 | `%1$s` |
| `b5_cookie_cleared` | %1$s cookie 已清除 | `%1$s` |
| `b5_sched` | 定时任务 |  |
| `b5_flow` | · 工作流 |  |
| `b5_trigger` | · 通知触发 |  |
| `b5_total` | 共 |  |
| `b5_flow_dot` | 工作流 · |  |
| `b5_ext_browser` | 外链交给系统浏览器：%1$s | `%1$s` |
| `b5_loading_entry` | 装载入口 %1$s… | `%1$s` |
| `b5_running_at` | 运行中 · %1$s | `%1$s` |
| `b5_entry_url` | 入口：%1$s | `%1$s` |
| `b5_write_cookie` | 回写这串 cookie |  |
| `b5_signed_in_at` | 已登录：@%1$s | `%1$s` |
| `b5_invalid` | 无效 |  |
| `b6_created_ok` | —— 已创建并安装：%1$s | `%1$s` |
| `b6_create_failed` | —— 创建失败：%1$s | `%1$s` |
| `b6_inherit_accent` | 继承主题色 |  |
| `b6_count_enabled` | 条，启用 |  |
| `b6_running_dot` | 运行中 · |  |
| `b6_pkg_suffix` | %1$s 包 | `%1$s` |
| `b6_cannot_switch` | 切不到「%1$s」：%2$s | `%1$s`, `%2$s` |
| `b6_checking_channel` | 正在检查 %1$s 通道… | `%1$s` |
| `b6_check_done` | 检测完成：%1$s | `%1$s` |
| `b6_expired` | 过期 |  |
| `b6_page_of` | %1$d / %2$d（共 %3$d 个） | `%1$d`, `%2$d`, `%3$d` |
| `b6_path_with_dir` | 完整路径；所在文件夹：%1$s | `%1$s` |
| `b6_done_prefix` | 已 |  |
| `b6_enabled_named` | %1$s 已启用 | `%1$s` |
| `b6_disabled_named` | %1$s 已停用 | `%1$s` |
| `b7_unsaved_title` | 有未保存的改动 |  |
| `b7_unsaved_body` | 模型配置表单里还有没保存的内容，返回会丢掉。要保留就点「继续编辑」，再去点「保存到当前配置」。 |  |
| `b7_keep_editing` | 继续编辑 |  |
| `b7_discard` | 丢弃并返回 |  |
| `b9_flow_stat` | 共 %1$d 条，启用 %2$d | `%1$d`, `%2$d` |
| `md_preview_sample` | ## 小标题\n\n正文示例：这里有 '行内代码'、**加粗**和 *斜体*，行内公式如 \$a^2+b^2=c^2\$ 也是一行里的成员。\n\n- 一级列表项\n  - 二级列表项\n- 另一项\n\n> 引用的一行话\n\n$$\n\\int_0^1 x^2\\,dx=\\frac{1}{3}\n$$\n\n'''kotlin\nval hello = \"world\"\n'''\n\n'''mindmap\n# 思维导图\n## 语法\n- # 定层级\n- - 起节点\n## 渲染\n- 气泡内折叠展开\n- 超过高度切全屏\n''' |  |
| `se_orch_off` | 关闭 |  |
| `se_orch_none` | 已关闭拆解：这一页当前的配置不会产生任何提示 |  |
| `se_sa_model_t` | 模型 |  |
| `se_sa_model_d` | 子智能体用哪条模型跑。默认跟随会话，要换小模型提速时才改 |  |
| `se_sa_model_follow` | 跟随会话模型 |  |
| `se_sa_model_search` | 搜索配置名、供应商或模型 |  |
| `se_sa_model_empty` | 还没有任何模型配置，先去「模型」页加一条 |  |
| `se_sa_model_current` | 当前 |  |
| `se_sa_more_t` | 运行参数 |  |
| `se_sa_more_d` | 默认全部跟随会话；只有需要这个子智能体跑得不一样时才改 |  |
| `se_sa_follow` | 跟随 |  |
| `se_sa_rounds_t` | 轮次上限 |  |
| `se_sa_rounds_d` | 这个子智能体最多几轮工具调用；跟随表示用全局默认 |  |
| `se_sa_rounds_n` | %1$d 轮 | `%1$d` |
| `se_sa_temp_t` | 采样温度 |  |
| `se_sa_temp_d` | 检索与整理调到 0 更稳，写作与创意调高；跟随表示用会话当前值 |  |
| `se_sa_think_t` | 思考档位 |  |
| `se_sa_think_d` | 跟随表示用会话档位；并行跑一般关掉思考更快 |  |
| `se_sa_think_off` | 关闭思考 |  |
| `se_sa_timeout_t` | 工具超时 |  |
| `se_sa_timeout_d` | 这个子智能体每次调工具限几秒；跟随表示用全局设置或模型自己给的秒数 |  |
| `se_sa_timeout_n` | %1$d 秒 | `%1$d` |
| `se_sa_weight_t` | 并发权重 |  |
| `se_sa_weight_d` | 覆盖任务自带的优先级，但只在任务没显式指定时生效 |  |
| `se_sa_weight_high` | 高 |  |
| `se_sa_weight_low` | 低 |  |
| `se_sa_untitled` | 未命名 |  |
| `cg_trunc_title` | 工具调用被截断：本轮输出在上限处中断 |  |
| `cg_trunc_why` | （%1$s）（基准无中文） | `%1$s` |
| `cg_trunc_body` | ，共 %1$d 个工具调用，参数不完整。已强制失败，未执行任何工具。 | `%1$d` |
| `cg_trunc_hint` | 处理建议：调高「最大输出」，让模型把任务拆小，或换个更短的描述再试。 |  |
| `cg_bad_title` | 工具调用参数非法：模型给「%1$s」的 arguments 不是合法 JSON | `%1$s` |
| `cg_bad_body` | （疑似被截断或拼装出错）。已强制失败，未执行。参数片段：%1$s | `%1$s` |
| `cg_bad_args` | 工具调用失败：参数非法或不完整（模型输出疑似被截断/拼装出错），本次没有执行「%1$s」。 原始参数片段：%2$s | `%1$s`, `%2$s` |
| `mdl_ds_mode` | 导入方式 |  |
| `mdl_ds_mode_all` | 全部导入 |  |
| `mdl_ds_mode_pick` | 选择会话 |  |
| `mdl_ds_picked` | 已选 %1$d / %2$d | `%1$d`, `%2$d` |
| `mdl_ds_sel_all` | 全选 |  |
| `mdl_ds_sel_none` | 取消全选 |  |
| `mdl_ds_msgs` | %1$d 条 | `%1$d` |
| `mdl_ds_import_picked` | 导入所选（%1$d） | `%1$d` |
| `mdl_ds_count_skip` | 已导入 %1$d 个会话 · %2$d 条消息 · %3$d 个附件（跳过 %4$d 个会话） | `%1$d`, `%2$d`, `%3$d`, `%4$d` |
| `mdl_ds_scan_empty` | 包里没有可导入的会话 |  |
| `se_think_full_t` | 使用新版的思考展开样式 |  |
| `se_think_full_d` | 开启后思考内容可完整展开、不限高度；关闭沿用限高滚动 |  |
| `se_tool_fold_t` | 工具调用自动收起 |  |
| `se_tool_fold_v` | %1$d 个 | `%1$d` |
| `se_tool_fold_off` | 从不收起 |  |
| `se_tool_fold_d` | 连续工具调用超过这个数量就折叠成一行「调用了 N 个工具」，点开可展开；0 表示从不收起 |  |
| `crash_title` | 检测到应用在上次运行中发生了崩溃 |  |
| `crash_body` | 如已影响操作与使用，请将日志发送至开发者；日志只含崩溃堆栈与设备信息，不含聊天内容 |  |
| `crash_share` | 分享日志 |  |
| `crash_mail` | 邮件发送 |  |
| `crash_fb` | 应用内反馈 |  |
| `crash_ignore` | 忽略 |  |
| `crash_prefix` | 我遇到了一个崩溃错误，bug/ |  |
| `crash_fail` | 操作失败：%1$s | `%1$s` |

### 复数

| key | quantity | 基准原文 |
| --- | --- | --- |
| `new_ui_conversation_delete_later_turns` | `one` | This message and %d later turn will be deleted. |
| `new_ui_conversation_delete_later_turns` | `other` | This message and %d later turns will be deleted. |
| `new_ui_conversation_regenerate_later_turns` | `one` | This will delete %d later turn and regenerate from this message. |
| `new_ui_conversation_regenerate_later_turns` | `other` | This will delete %d later turns and regenerate from this message. |
| `new_ui_work_processing_step` | `one` | Working · step %d |
| `new_ui_work_processing_step` | `other` | Working · step %d |
| `new_ui_work_completed_steps` | `one` | Completed %d step |
| `new_ui_work_completed_steps` | `other` | Completed %d steps |
| `new_ui_tool_group_calls` | `one` | %d call |
| `new_ui_tool_group_calls` | `other` | %d calls |
| `new_ui_work_summary_thinking` | `one` | Thought %d time |
| `new_ui_work_summary_thinking` | `other` | Thought %d times |
| `new_ui_work_summary_tools` | `one` | %d tool call |
| `new_ui_work_summary_tools` | `other` | %d tool calls |
| `new_ui_work_summary_failed` | `one` | %d failed |
| `new_ui_work_summary_failed` | `other` | %d failed |
| `new_ui_reasoning_completed_seconds` | `one` | Reasoning completed · %d second |
| `new_ui_reasoning_completed_seconds` | `other` | Reasoning completed · %d seconds |
| `new_ui_file_references_added_with_failures` | `one` | Added %1$d item; %2$d item could not be referenced |
| `new_ui_file_references_added_with_failures` | `other` | Added %1$d items; %2$d items could not be referenced |
| `new_ui_provider_models_fetched` | `one` | Fetched %d model |
| `new_ui_provider_models_fetched` | `other` | Fetched %d models |
| `new_ui_provider_models_added` | `one` | Added %d model |
| `new_ui_provider_models_added` | `other` | Added %d models |
| `new_ui_provider_selected_delete_summary` | `one` | The selected model will be permanently deleted. |
| `new_ui_provider_selected_delete_summary` | `other` | The %d selected models will be permanently deleted. |
| `new_ui_provider_models_deleted` | `one` | Deleted %d model |
| `new_ui_provider_models_deleted` | `other` | Deleted %d models |
| `new_ui_provider_models_selected` | `one` | %d selected |
| `new_ui_provider_models_selected` | `other` | %d selected |
| `new_ui_provider_delete_models_action` | `one` | Delete %d model |
| `new_ui_provider_delete_models_action` | `other` | Delete %d models |
| `new_ui_linux_missing_core_commands` | `one` | Missing %d core command |
| `new_ui_linux_missing_core_commands` | `other` | Missing %d core commands |
| `new_ui_provider_configured_count` | `one` | Configured providers (%d) |
| `new_ui_provider_configured_count` | `other` | Configured providers (%d) |
| `new_ui_provider_models_count` | `one` | %d model |
| `new_ui_provider_models_count` | `other` | %d models |
| `new_ui_permission_health_issues` | `one` | %d item needs attention |
| `new_ui_permission_health_issues` | `other` | %d items need attention |

## browser_sessions.xml

### 字符串

| key | 基准原文 | 占位符 |
| --- | --- | --- |
| `new_ui_browser_clear_shared_data` | Clear all browser data（基准无中文） |  |
| `new_ui_browser_clear_shared_data_message` | All pages will close. Cookies, cache, and website data, including sign-in sessions, will be cleared.（基准无中文） |  |
| `new_ui_browser_user_action_failed` | The browser action could not be completed. Please try again.（基准无中文） |  |

## execution_service.xml

### 字符串

| key | 基准原文 | 占位符 |
| --- | --- | --- |
| `new_ui_execution_channel` | Running tasks（基准无中文） |  |
| `new_ui_execution_title` | Baicodex is running（基准无中文） |  |
| `new_ui_execution_stop` | Stop running tasks（基准无中文） |  |
| `new_ui_execution_action_open` | Open（基准无中文） |  |
| `new_ui_execution_action_stop` | Stop（基准无中文） |  |
| `new_ui_execution_chip_running` | Working（基准无中文） |  |
| `new_ui_execution_chip_answering` | Answering（基准无中文） |  |
| `new_ui_execution_bg_cmd_channel` | Background command results（基准无中文） |  |
| `new_ui_execution_bg_cmd_completed` | Background command completed（基准无中文） |  |
| `new_ui_execution_bg_cmd_timed_out` | Background command timed out（基准无中文） |  |
| `new_ui_execution_bg_cmd_stopped` | Background command stopped（基准无中文） |  |
| `new_ui_execution_bg_cmd_interrupted` | Background command interrupted（基准无中文） |  |
| `new_ui_execution_bg_cmd_failed` | Background command failed（基准无中文） |  |
| `new_ui_execution_bg_cmd_open_hint` | View status and logs under background tasks in Terminal（基准无中文） |  |
| `new_ui_execution_bg_cmd_exit_code` | Exit code %1$d（基准无中文） | `%1$d` |

### 复数

| key | quantity | 基准原文 |
| --- | --- | --- |
| `new_ui_execution_summary` | `one` | %1$d task is running. Return to Baicodex to check progress. |
| `new_ui_execution_summary` | `other` | %1$d tasks are running. Return to Baicodex to check progress. |

## linux_environment_ui.xml

### 字符串

| key | 基准原文 | 占位符 |
| --- | --- | --- |
| `new_ui_linux_environment_configuration` | Environment configuration（基准无中文） |  |
| `new_ui_linux_environment_files` | Files and directories（基准无中文） |  |
| `new_ui_linux_environment_base_ready` | Base environment ready; install the base tools next（基准无中文） |  |
| `new_ui_linux_environment_tools_ready` | Base tools ready; install extension tools as needed（基准无中文） |  |
| `new_ui_linux_environment_shared_folders_summary` | Mount Android directories in the Linux environment（基准无中文） |  |
| `new_ui_linux_debian_repair_failed` | Debian package checks or recovery did not complete. Ensure no other package manager task is running, then retry. If it still fails, run dpkg --configure -a and apt-get --fix-broken install in the Debian terminal to inspect the error.（基准无中文） |  |
| `new_ui_linux_debian_install_timeout` | Debian base tool installation timed out. Retry to check and recover unfinished package operations.（基准无中文） |  |
| `new_ui_linux_debian_install_failed` | Debian base tool installation failed. Check repositories, other package manager tasks, and available storage in the Debian terminal.（基准无中文） |  |

## root_capabilities.xml

### 字符串

| key | 基准原文 | 占位符 |
| --- | --- | --- |
| `new_ui_capability_current_device` | Current device（基准无中文） |  |
| `new_ui_capability_all` | All capabilities（基准无中文） |  |
| `new_ui_capability_enhancements` | Root and system enhancements（基准无中文） |  |
| `new_ui_capability_enhancements_summary` | Root authorization and framework status（基准无中文） |  |
| `new_ui_capability_root_checking` | Checking Root authorization…（基准无中文） |  |
| `new_ui_capability_root_granted` | Root access granted（基准无中文） |  |
| `new_ui_capability_root_unavailable` | Root not detected; standard features remain available（基准无中文） |  |
| `new_ui_capability_root_timeout` | Authorization timed out; retry manually（基准无中文） |  |
| `new_ui_capability_root_not_granted` | Root access not granted; using standard mode（基准无中文） |  |
| `new_ui_capability_root_request` | Authorize（基准无中文） |  |
| `new_ui_capability_root_refresh` | Check again（基准无中文） |  |
| `new_ui_capability_root_required` | Root access required（基准无中文） |  |
| `new_ui_capability_root_partial` | Using standard capabilities; Root enables additional actions（基准无中文） |  |
| `new_ui_capability_accessibility_required` | Available after enabling accessibility（基准无中文） |  |
| `new_ui_capability_xposed_service` | Framework connection（基准无中文） |  |
| `new_ui_capability_xposed_connected` | Framework service connected（基准无中文） |  |
| `new_ui_capability_xposed_disconnected` | Not connected; core features remain available（基准无中文） |  |
| `new_ui_capability_xposed_help` | Module activation and scope（基准无中文） |  |
| `new_ui_capability_root_features` | Root capabilities（基准无中文） |  |
| `new_ui_capability_system_features` | System assistant and enhancements（基准无中文） |  |
| `new_ui_capability_root_device` | App and system management（基准无中文） |  |
| `new_ui_capability_root_device_summary` | Freeze or stop apps, edit protected settings, and read system logs (Root)（基准无中文） |  |
| `new_ui_capability_root_data` | Protected data and files（基准无中文） |  |
| `new_ui_capability_root_data_summary` | Read protected data from other apps and the system (Root)（基准无中文） |  |
| `new_ui_capability_root_linux` | Linux and terminal enhancements（基准无中文） |  |
| `new_ui_capability_root_linux_summary` | Root supports chroot and daemon tasks; standard mode uses PRoot（基准无中文） |  |
| `new_ui_capability_hook_google` | Gemini and Circle to Search（基准无中文） |  |
| `new_ui_capability_hook_google_summary` | System assistant and Circle to Search integration on ColorOS and HyperOS (LSPosed)（基准无中文） |  |
| `new_ui_capability_hook_accessibility` | Accessibility protection（基准无中文） |  |
| `new_ui_capability_hook_accessibility_summary` | Keeps accessibility service enabled automatically (LSPosed)（基准无中文） |  |
| `new_ui_capability_optional_root` | Optional enhancement permissions（基准无中文） |  |
| `new_ui_capability_import_denied` | Cannot read this path. Import the file or authorize a shared directory.（基准无中文） |  |
| `new_ui_capability_import_failed` | File import failed. Try again.（基准无中文） |  |
| `new_ui_capability_import_insufficient_storage` | Not enough available storage space to import this file（基准无中文） |  |
| `new_ui_capability_provider_created` | Created and set as current provider（基准无中文） |  |
| `new_ui_capability_provider_saved` | Saved and set as current provider（基准无中文） |  |
| `new_ui_capability_linux_backend` | Execution mode（基准无中文） |  |
| `new_ui_capability_linux_proot` | Standard mode · PRoot（基准无中文） |  |
| `new_ui_capability_linux_proot_summary` | An independent private Linux environment without Root（基准无中文） |  |
| `new_ui_capability_linux_proot_requirements` | Uses an independent app-private directory; no Root or BusyBox required（基准无中文） |  |
| `new_ui_capability_linux_chroot` | Root mode · chroot（基准无中文） |  |
| `new_ui_capability_linux_chroot_summary` | Uses Root and a separate mount namespace while preserving the existing environment（基准无中文） |  |
| `new_ui_capability_linux_root_lost` | This environment uses chroot. Restore Root access, or choose PRoot to install an independent environment.（基准无中文） |  |
| `new_ui_capability_workspace` | Workspace and files（基准无中文） |  |
| `new_ui_capability_workspace_summary` | Import, export, and directory access（基准无中文） |  |
| `new_ui_capability_workspace_private` | Private workspace（基准无中文） |  |
| `new_ui_capability_workspace_private_summary` | Default file directory for the terminal and standard Linux environments; no storage permission required（基准无中文） |  |
| `new_ui_capability_workspace_import` | Import files（基准无中文） |  |
| `new_ui_capability_workspace_public` | Public directory access（基准无中文） |  |
| `new_ui_capability_workspace_public_summary` | Allow access to all files in system settings to use shared storage directories（基准无中文） |  |
| `new_ui_capability_workspace_imported` | Files imported into the workspace（基准无中文） |  |
| `new_ui_capability_workspace_exported` | File exported（基准无中文） |  |
| `new_ui_capability_workspace_empty` | No files（基准无中文） |  |
| `new_ui_capability_workspace_failed` | File operation failed. Check permissions and available space.（基准无中文） |  |
| `new_ui_capability_notifications_title` | Background task notifications（基准无中文） |  |
| `new_ui_capability_notifications_summary` | View and stop running terminal and Agent tasks from notifications（基准无中文） |  |
| `new_ui_capability_background_failed` | Cannot start the background task. Return to Baicodex and try again.（基准无中文） |  |
| `new_ui_capability_location_foreground` | Location is available while the app is in the foreground; background tasks require additional location authorization（基准无中文） |  |
| `new_ui_capability_xposed_help_summary` | Enable Baicodex in LSPosed and select the required scopes for hooks to take effect.（基准无中文） |  |
| `new_ui_capability_terminal_ordinary_summary` | Run commands and background tasks using standard Android Shell or a Linux environment without Root（基准无中文） |  |
| `new_ui_capability_notification_access_required` | Notification access required（基准无中文） |  |
| `new_ui_capability_usage_access_required` | Usage access required（基准无中文） |  |
| `new_ui_capability_location_access_required` | Location access required（基准无中文） |  |
| `new_ui_capability_coloros_required` | Available on ColorOS（基准无中文） |  |
| `new_ui_capability_workspace_public_granted` | Authorized; the terminal can access public directories（基准无中文） |  |
| `new_ui_capability_workspace_parent` | Parent directory（基准无中文） |  |
| `new_ui_capability_workspace_directory` | Folder（基准无中文） |  |
| `new_ui_capability_workspace_public_denied` | Public directory access is not authorized. Retry authorization or import the files through Workspace and files.（基准无中文） |  |
| `new_ui_capability_workspace_files` | Workspace files（基准无中文） |  |
| `new_ui_capability_workspace_empty_summary` | Import files or generate them through terminal tasks（基准无中文） |  |
| `new_ui_capability_workspace_file_export` | %1$s · Tap to export（基准无中文） | `%1$s` |
| `new_ui_settings_tools_list` | Tool list（基准无中文） |  |

### 复数

| key | quantity | 基准原文 |
| --- | --- | --- |
| `new_ui_capability_workspace_partial_import` | `one` | Imported %1$d file; the remaining files could not be read or exceeded 32 MiB |
| `new_ui_capability_workspace_partial_import` | `other` | Imported %1$d files; the remaining files could not be read or exceeded 32 MiB |

## strings_auth_mcp.xml

### 字符串

| key | 基准原文 | 占位符 |
| --- | --- | --- |
| `new_ui_auth_err_codex_callback_start` | Could not start Codex sign-in callback. Finish any other sign-in and retry.（基准无中文） |  |
| `new_ui_auth_err_code_expired` | Verification code expired. Please sign in again.（基准无中文） |  |
| `new_ui_auth_err_access_denied` | Sign-in was not authorized.（基准无中文） |  |
| `new_ui_auth_err_account_mismatch` | Signed-in account does not match the original account. Create a new provider connection.（基准无中文） |  |
| `new_ui_auth_err_account_context_mismatch` | Refreshed account context does not match. Please sign in again.（基准无中文） |  |
| `new_ui_auth_err_session_expired` | Sign-in session expired. Please sign in again.（基准无中文） |  |
| `new_ui_auth_err_client_rejected` | Authorization service did not accept this client.（基准无中文） |  |
| `new_ui_auth_err_request_failed` | Authorization request failed (HTTP %1$d). Please try again later.（基准无中文） | `%1$d` |
| `new_ui_auth_err_incomplete_response` | Authorization service returned incomplete data.（基准无中文） |  |
| `new_ui_auth_err_invalid_response` | Authorization service returned invalid data.（基准无中文） |  |
| `new_ui_auth_err_login_required` | Please sign in to this provider account first.（基准无中文） |  |
| `new_ui_auth_err_plan_permission_required` | Account credentials cannot be used for this subscription connection. Please sign in again.（基准无中文） |  |
| `new_ui_auth_err_provider_missing` | Provider connection does not exist.（基准无中文） |  |
| `new_ui_auth_err_session_changed` | Sign-in state changed. Please retry.（基准无中文） |  |
| `new_ui_auth_err_unsupported_auth_mode` | This connection does not support account sign-in.（基准无中文） |  |
| `new_ui_auth_err_response_too_large` | Authorization service returned too much data.（基准无中文） |  |
| `new_ui_auth_err_invalid_http_response` | Authorization service returned an invalid response (HTTP %1$d).（基准无中文） | `%1$d` |
| `new_ui_auth_err_network` | Could not connect to authorization service. Check your network and retry.（基准无中文） |  |
| `new_ui_auth_err_codex_account_missing` | Codex credentials are missing workspace info. Please sign in again.（基准无中文） |  |
| `new_ui_auth_err_key_unavailable` | Credential encryption key is unavailable. Sign out and sign in again.（基准无中文） |  |
| `new_ui_auth_err_storage_failed` | Could not read or write sign-in credentials. Sign out and sign in again.（基准无中文） |  |
| `new_ui_auth_callback_success_html` | Authorization received. Return to Baicodex to finish signing in.（基准无中文） |  |
| `new_ui_auth_callback_failed_html` | Authorization incomplete. Return to Baicodex and retry.（基准无中文） |  |
| `new_ui_auth_err_login_timeout` | Sign-in timed out. Please retry.（基准无中文） |  |
| `new_ui_auth_err_callback_unavailable` | Could not receive sign-in callback. Please retry.（基准无中文） |  |
| `new_ui_auth_err_callback_invalid` | Invalid sign-in callback.（基准无中文） |  |
| `new_ui_auth_err_oidc_keys_unavailable` | Could not verify account identity right now. Please try again later.（基准无中文） |  |
| `new_ui_auth_err_oidc_invalid_keys` | Authorization service returned invalid identity verification keys.（基准无中文） |  |
| `new_ui_auth_err_oidc_identity_invalid` | Could not verify signed-in account. Please sign in again.（基准无中文） |  |
| `new_ui_auth_err_oidc_token_invalid` | Authorization service returned invalid identity credentials.（基准无中文） |  |
| `new_ui_mcp_err_server_not_found` | MCP server does not exist.（基准无中文） |  |
| `new_ui_mcp_err_tool_empty` | MCP tool returned an empty response.（基准无中文） |  |
| `new_ui_mcp_err_init_empty` | MCP initialize returned an empty response.（基准无中文） |  |
| `new_ui_mcp_err_unsupported_protocol` | MCP server returned an unsupported protocol version.（基准无中文） |  |
| `new_ui_mcp_err_client_closed` | MCP client is closed.（基准无中文） |  |
| `new_ui_mcp_err_tools_list_empty` | MCP tools/list returned an empty response.（基准无中文） |  |
| `new_ui_mcp_err_tools_list_legacy` | MCP tools/list returned a legacy protocol result.（基准无中文） |  |
| `new_ui_mcp_err_tools_list_unsupported` | MCP tools/list returned an unsupported result type.（基准无中文） |  |
| `new_ui_mcp_err_client_busy` | MCP client is executing another request.（基准无中文） |  |
| `new_ui_mcp_err_body_empty` | MCP response body is empty.（基准无中文） |  |
| `new_ui_mcp_err_id_mismatch` | MCP response ID mismatch.（基准无中文） |  |
| `new_ui_mcp_err_missing_result` | MCP response is missing result.（基准无中文） |  |
| `new_ui_mcp_err_response_too_large` | MCP response exceeds size limit.（基准无中文） |  |
| `new_ui_mcp_err_http_status` | MCP request failed: HTTP %1$d %2$s（基准无中文） | `%1$d`, `%2$s` |
| `new_ui_mcp_err_protocol_code` | MCP protocol error: code=%1$d %2$s（基准无中文） | `%1$d`, `%2$s` |
| `new_ui_mcp_err_invalid_url` | Invalid MCP URL.（基准无中文） |  |

## strings_characters.xml

### 字符串

| key | 基准原文 | 占位符 |
| --- | --- | --- |
| `new_ui_character_library_title` | Characters（基准无中文） |  |
| `new_ui_character_library_search_hint` | Search by name or tag（基准无中文） |  |
| `new_ui_character_library_empty_title` | No characters yet（基准无中文） |  |
| `new_ui_character_library_empty_summary` | Create a character or import a PNG or JSON character card to start chatting（基准无中文） |  |
| `new_ui_character_library_no_results_title` | No matching characters（基准无中文） |  |
| `new_ui_character_library_no_results_summary` | Try another keyword — search matches names and tags（基准无中文） |  |
| `new_ui_character_library_section_mine` | Mine（基准无中文） |  |
| `new_ui_character_action_create` | Create character（基准无中文） |  |
| `new_ui_character_action_new` | New character（基准无中文） |  |
| `new_ui_character_action_edit` | Edit character（基准无中文） |  |
| `new_ui_character_action_save` | Save character（基准无中文） |  |
| `new_ui_character_action_import_card` | Import character card（基准无中文） |  |
| `new_ui_character_action_restore_default` | Restore default character（基准无中文） |  |
| `new_ui_character_action_change_avatar` | Change avatar（基准无中文） |  |
| `new_ui_character_action_favorite` | Favorite（基准无中文） |  |
| `new_ui_character_action_unfavorite` | Remove from favorites（基准无中文） |  |
| `new_ui_character_action_start_chat` | Start chat（基准无中文） |  |
| `new_ui_character_action_duplicate` | Duplicate character（基准无中文） |  |
| `new_ui_character_action_export_png` | Export PNG character card（基准无中文） |  |
| `new_ui_character_action_export_json` | Export JSON character card（基准无中文） |  |
| `new_ui_character_action_delete` | Delete character（基准无中文） |  |
| `new_ui_character_default_user_name` | User（基准无中文） |  |
| `new_ui_character_draft_default_name` | New character（基准无中文） |  |
| `new_ui_character_export_default_basename` | character（基准无中文） |  |
| `new_ui_character_duplicate_name` | %1$s Copy（基准无中文） | `%1$s` |
| `new_ui_character_detail_loading` | Loading character…（基准无中文） |  |
| `new_ui_character_detail_load_failed` | Could not load character. Go back and try again（基准无中文） |  |
| `new_ui_character_detail_creator_byline` | By %1$s（基准无中文） | `%1$s` |
| `new_ui_character_detail_use_persona` | Use my persona（基准无中文） |  |
| `new_ui_character_detail_edit_persona` | Edit my persona（基准无中文） |  |
| `new_ui_character_detail_section_manage` | Manage（基准无中文） |  |
| `new_ui_character_detail_memory_summary` | Story and relationship notes shared across chats with this character（基准无中文） |  |
| `new_ui_character_detail_compatibility_title` | Compatibility notes（基准无中文） |  |
| `new_ui_character_delete_confirm_message` | “%1$s” will be removed from the library along with its image and story memory. Existing conversations will be kept. This cannot be undone.（基准无中文） | `%1$s` |
| `new_ui_character_section_description` | Character profile（基准无中文） |  |
| `new_ui_character_section_greetings` | Greetings（基准无中文） |  |
| `new_ui_character_section_prompts` | Prompts（基准无中文） |  |
| `new_ui_character_section_credits` | Credits（基准无中文） |  |
| `new_ui_character_greeting_default` | Default greeting（基准无中文） |  |
| `new_ui_character_greeting_numbered` | Greeting %1$d（基准无中文） | `%1$d` |
| `new_ui_character_greeting_selected` | Selected（基准无中文） |  |
| `new_ui_character_greeting_empty` | No preset greeting — you start the conversation（基准无中文） |  |
| `new_ui_character_greeting_read_full` | Read full text（基准无中文） |  |
| `new_ui_character_greeting_remove` | Remove greeting（基准无中文） |  |
| `new_ui_character_greeting_add_alternate` | Add alternate greeting（基准无中文） |  |
| `new_ui_character_editor_loading` | Loading…（基准无中文） |  |
| `new_ui_character_editor_load_failed` | Could not load character. Go back and try again（基准无中文） |  |
| `new_ui_character_editor_processing` | Processing…（基准无中文） |  |
| `new_ui_character_editor_advanced_title` | Advanced settings（基准无中文） |  |
| `new_ui_character_editor_advanced_summary` | Personality, scenario, example dialogue, prompts, credits, and worldbook（基准无中文） |  |
| `new_ui_character_editor_compatibility_note` | Third-party scripts and extension UIs in character cards are not executed, and their data is preserved when exporting.（基准无中文） |  |
| `new_ui_character_field_name` | Name（基准无中文） |  |
| `new_ui_character_field_description_label` | Appearance, personality, and background（基准无中文） |  |
| `new_ui_character_field_personality` | Personality and speaking style（基准无中文） |  |
| `new_ui_character_field_scenario` | Scenario（基准无中文） |  |
| `new_ui_character_field_example_messages` | Example dialogue（基准无中文） |  |
| `new_ui_character_field_system_prompt` | System prompt（基准无中文） |  |
| `new_ui_character_field_post_history_instructions` | Post-history instructions（基准无中文） |  |
| `new_ui_character_field_creator_notes` | Creator notes（基准无中文） |  |
| `new_ui_character_field_tags` | Tags (one per line)（基准无中文） |  |
| `new_ui_character_field_creator` | Creator（基准无中文） |  |
| `new_ui_character_field_version` | Character version（基准无中文） |  |
| `new_ui_character_worldbook_section` | Worldbook（基准无中文） |  |
| `new_ui_character_worldbook_embedded` | Embedded worldbook（基准无中文） |  |
| `new_ui_character_worldbook_collapse` | Collapse（基准无中文） |  |
| `new_ui_character_worldbook_expand_edit` | Expand to edit（基准无中文） |  |
| `new_ui_character_worldbook_summary_format` | %1$s · %2$s（基准无中文） | `%1$s`, `%2$s` |
| `new_ui_character_worldbook_name_label` | Worldbook name（基准无中文） |  |
| `new_ui_character_worldbook_scan_depth_label` | Recent messages to scan (leave blank for default)（基准无中文） |  |
| `new_ui_character_worldbook_token_budget_label` | Token budget (leave blank for automatic)（基准无中文） |  |
| `new_ui_character_worldbook_recursive_title` | Recursive scanning（基准无中文） |  |
| `new_ui_character_worldbook_recursive_summary` | Scan matched entries to trigger additional related entries（基准无中文） |  |
| `new_ui_character_worldbook_entries_section` | Entries（基准无中文） |  |
| `new_ui_character_worldbook_entry_default_title` | Entry %1$d（基准无中文） | `%1$d` |
| `new_ui_character_worldbook_entry_disabled` | Disabled（基准无中文） |  |
| `new_ui_character_worldbook_entry_skipped` | Skipped: %1$s（基准无中文） | `%1$s` |
| `new_ui_character_worldbook_entry_always_in_context` | Always in context（基准无中文） |  |
| `new_ui_character_worldbook_entry_no_keys` | No trigger keywords set（基准无中文） |  |
| `new_ui_character_worldbook_add_entry` | Add entry（基准无中文） |  |
| `new_ui_character_worldbook_entry_unsupported_notice` | This entry is currently not used for matching: %1$s（基准无中文） | `%1$s` |
| `new_ui_character_worldbook_field_content` | Content（基准无中文） |  |
| `new_ui_character_worldbook_entry_title_label` | Entry title（基准无中文） |  |
| `new_ui_character_worldbook_group_trigger` | Trigger（基准无中文） |  |
| `new_ui_character_worldbook_primary_keys_label` | Primary keywords (one per line)（基准无中文） |  |
| `new_ui_character_worldbook_secondary_keys_label` | Secondary keywords (one per line)（基准无中文） |  |
| `new_ui_character_worldbook_selective_title` | Require secondary keywords（基准无中文） |  |
| `new_ui_character_worldbook_group_insertion` | Insertion（基准无中文） |  |
| `new_ui_character_worldbook_constant_title` | Always active（基准无中文） |  |
| `new_ui_character_worldbook_before_char_title` | Place before character definition（基准无中文） |  |
| `new_ui_character_worldbook_before_char_summary` | When off, placed after character definition（基准无中文） |  |
| `new_ui_character_worldbook_insertion_order_label` | Insertion order（基准无中文） |  |
| `new_ui_character_worldbook_remove_entry` | Remove entry（基准无中文） |  |
| `new_ui_character_list_separator_semicolon` | "; "（基准无中文） |  |
| `new_ui_character_list_separator_comma` | ", "（基准无中文） |  |
| `new_ui_character_persona_title` | My persona（基准无中文） |  |
| `new_ui_character_persona_entry_summary` | How characters address you and your role in the story（基准无中文） |  |
| `new_ui_character_persona_name_unset` | Name not set（基准无中文） |  |
| `new_ui_character_persona_description_hint` | Set your identity in the story. You can choose whether to use it when starting a chat; existing stories keep the persona they started with.（基准无中文） |  |
| `new_ui_character_persona_name_label` | Name（基准无中文） |  |
| `new_ui_character_persona_identity_label` | Identity and relationship（基准无中文） |  |
| `new_ui_character_persona_save` | Save persona（基准无中文） |  |
| `new_ui_character_memory_title` | Story memory（基准无中文） |  |
| `new_ui_character_memory_description_hint` | Record key events, relationships, and promises for this character. Shared across all chats with this character and governed by the global memory switch.（基准无中文） |  |
| `new_ui_character_memory_content_label` | Story and relationships（基准无中文） |  |
| `new_ui_character_memory_reload` | Reload（基准无中文） |  |
| `new_ui_character_memory_save` | Save memory（基准无中文） |  |
| `new_ui_character_error_load_library` | Failed to load character library. Please try again（基准无中文） |  |
| `new_ui_character_error_load_detail` | Failed to load character. Go back to the library and try again（基准无中文） |  |
| `new_ui_character_error_load_editor` | Failed to load character. Please try again（基准无中文） |  |
| `new_ui_character_error_invalid_worldbook` | Invalid worldbook settings. Check scan depth, token budget, and entry position（基准无中文） |  |
| `new_ui_character_error_import_generic` | Import failed. Make sure the file is a valid PNG or JSON character card within the size limit（基准无中文） |  |
| `new_ui_character_error_name_required` | Please enter a character name（基准无中文） |  |
| `new_ui_character_error_save` | Failed to save character. Please try again（基准无中文） |  |
| `new_ui_character_error_duplicate` | Failed to duplicate character. Please try again（基准无中文） |  |
| `new_ui_character_error_favorite` | Failed to update favorite status. Please try again（基准无中文） |  |
| `new_ui_character_error_change_avatar` | Failed to change avatar. Try another image（基准无中文） |  |
| `new_ui_character_error_restore_default` | Failed to restore default character. Please try again（基准无中文） |  |
| `new_ui_character_error_delete` | Failed to delete character. Please try again（基准无中文） |  |
| `new_ui_character_error_export` | Failed to export character card. Please try again（基准无中文） |  |
| `new_ui_character_notice_exported` | Character card exported（基准无中文） |  |
| `new_ui_character_error_start_conversation` | Failed to start conversation. Please try again（基准无中文） |  |
| `new_ui_character_error_load_persona` | Failed to load persona. Please try again（基准无中文） |  |
| `new_ui_character_error_save_persona` | Failed to save persona. Please try again（基准无中文） |  |
| `new_ui_character_error_load_memory` | Failed to load story memory. Please try again（基准无中文） |  |
| `new_ui_character_error_save_memory` | Failed to save story memory. Check the content length and try again（基准无中文） |  |
| `new_ui_character_notice_memory_saved` | Story memory saved（基准无中文） |  |
| `new_ui_character_notice_memory_conflict` | Story memory was updated by a conversation. Your draft is preserved — copy what you need, reload, then merge and save.（基准无中文） |  |
| `new_ui_character_import_error_v3_invalid` | The prioritized V3 character data in this PNG is corrupted and did not fall back to V2. Please redownload the original character card.（基准无中文） |  |
| `new_ui_character_import_error_metadata_missing` | This PNG contains no character card data. Choose the original character card image instead of a screenshot or compressed copy.（基准无中文） |  |
| `new_ui_character_import_error_invalid_json` | Invalid character card JSON format. Check that the file is complete.（基准无中文） |  |
| `new_ui_character_import_error_too_large` | Character card exceeds the size limit. Simplify the card or choose a smaller file.（基准无中文） |  |
| `new_ui_character_import_error_invalid_utf8` | Invalid text encoding. A UTF-8 encoded JSON file is required.（基准无中文） |  |
| `new_ui_character_import_error_unsupported_spec` | This character card format is not supported. Export it as a V2 or V3 character card and try again.（基准无中文） |  |
| `new_ui_character_import_error_invalid_png` | The PNG file is corrupted or incomplete. Please redownload the original character card.（基准无中文） |  |
| `new_ui_character_import_error_invalid_data` | Invalid character card fields. Check the name, text, greetings, and embedded worldbook data.（基准无中文） |  |
| `new_ui_character_rewrite_incomplete` | Regeneration did not complete; the original reply was kept.（基准无中文） |  |
| `new_ui_character_repo_not_found` | Character no longer exists（基准无中文） |  |
| `new_ui_character_repo_invalid_card_data` | Invalid character card data（基准无中文） |  |
| `new_ui_character_repo_persona_name_length` | Persona name must be 1 to 256 characters（基准无中文） |  |
| `new_ui_character_repo_persona_too_large` | Persona description exceeds the 1 MiB limit（基准无中文） |  |
| `new_ui_character_repo_invalid_avatar_path` | Invalid character image path（基准无中文） |  |
| `new_ui_character_repo_invalid_id` | Invalid character ID（基准无中文） |  |
| `new_ui_character_repo_avatar_must_be_png` | Character image must be a PNG（基准无中文） |  |
| `new_ui_character_repo_create_dir_failed` | Could not create character directory（基准无中文） |  |
| `new_ui_character_repo_avatar_too_large` | Image exceeds the 32 MiB limit（基准无中文） |  |
| `new_ui_character_repo_avatar_invalid_or_large` | Could not read image or dimensions are too large（基准无中文） |  |
| `new_ui_character_repo_avatar_unreadable` | Could not read image（基准无中文） |  |
| `new_ui_character_repo_name_length` | Character name must be 1 to 512 characters（基准无中文） |  |
| `new_ui_character_repo_card_too_large` | Character card file exceeds the 32 MiB limit（基准无中文） |  |
| `new_ui_character_backup_invalid_id` | Duplicate or invalid character ID in backup（基准无中文） |  |
| `new_ui_character_backup_name_too_long` | Character name in backup is too long（基准无中文） |  |
| `new_ui_character_backup_invalid_assets` | Invalid character assets in backup（基准无中文） |  |
| `new_ui_character_backup_memory_too_large` | Character story memory exceeds the 1 MiB limit（基准无中文） |  |
| `new_ui_character_backup_invalid_avatar` | Invalid character image in backup（基准无中文） |  |
| `new_ui_character_backup_invalid_persona` | Invalid user persona in backup（基准无中文） |  |
| `new_ui_character_backup_invalid_binding_id` | Invalid character conversation ID in backup（基准无中文） |  |
| `new_ui_character_backup_binding_persona_too_large` | Character persona data in backup is too large（基准无中文） |  |
| `new_ui_character_backup_invalid_link` | Invalid message link in backup（基准无中文） |  |
| `new_ui_character_backup_invalid_revision` | Invalid reply candidate or selection in backup（基准无中文） |  |
| `new_ui_character_backup_invalid_rewrite_target` | Invalid regeneration target in backup（基准无中文） |  |
| `new_ui_character_memory_invalid_id` | Invalid character memory ID（基准无中文） |  |

### 复数

| key | quantity | 基准原文 |
| --- | --- | --- |
| `new_ui_character_detail_compatibility_summary` | `one` | %1$d item handled within compatibility scope |
| `new_ui_character_detail_compatibility_summary` | `other` | %1$d items handled within compatibility scope |
| `new_ui_character_worldbook_entry_count` | `one` | %1$d entry |
| `new_ui_character_worldbook_entry_count` | `other` | %1$d entries |

## strings_data_skills.xml

### 字符串

| key | 基准原文 | 占位符 |
| --- | --- | --- |
| `new_ui_skill_i18n_skills_dir_parent_required` | The Skills directory must have a parent directory（基准无中文） |  |
| `new_ui_skill_i18n_zip_missing_skill_md` | SKILL.md was not found in the ZIP archive（基准无中文） |  |
| `new_ui_skill_i18n_local_zip_multiple_skills` | A local ZIP must contain only one Skill (found %1$d)（基准无中文） | `%1$d` |
| `new_ui_skill_i18n_replace_requires_confirmed_id` | A confirmed Skill ID is required when replacing a user Skill（基准无中文） |  |
| `new_ui_skill_i18n_reread_zip_skill_mismatch` | The re-read ZIP does not match the Skill confirmed for replacement（基准无中文） |  |
| `new_ui_skill_i18n_replace_requires_sha256` | A valid lowercase SHA-256 digest is required when replacing a user Skill（基准无中文） |  |
| `new_ui_skill_i18n_reread_zip_content_mismatch` | The re-read ZIP contents do not match the confirmed archive（基准无中文） |  |
| `new_ui_skill_i18n_replace_identity_only_when_replacing` | Replacement identity and archive digest may only be specified when replacing an existing user Skill（基准无中文） |  |
| `new_ui_skill_i18n_repo_zip_missing_skill_md` | SKILL.md was not found in the repository ZIP archive（基准无中文） |  |
| `new_ui_skill_i18n_select_at_least_one_path` | Select at least one Skill path（基准无中文） |  |
| `new_ui_skill_i18n_duplicate_selected_paths` | Selection contains duplicate Skill paths（基准无中文） |  |
| `new_ui_skill_i18n_invalid_selected_skill_root` | Selected path is not a valid Skill root directory: %1$s（基准无中文） | `%1$s` |
| `new_ui_skill_i18n_reread_repo_skills_mismatch` | The re-read repository Skills do not match the set confirmed for replacement（基准无中文） |  |
| `new_ui_skill_i18n_expected_replacement_ids_only_when_replacing` | expectedReplacementIds may only be specified when replacing existing user Skills（基准无中文） |  |
| `new_ui_skill_i18n_duplicate_skill_names` | Selected Skills have duplicate names: %1$s（基准无中文） | `%1$s` |
| `new_ui_skill_i18n_create_skills_dir_failed` | Unable to create the Skills directory（基准无中文） |  |
| `new_ui_skill_i18n_create_backup_dir_failed` | Unable to create the installation backup directory（基准无中文） |  |
| `new_ui_skill_i18n_commit_failed_restored` | Failed to commit Skill installation; previous Skills were restored（基准无中文） |  |
| `new_ui_skill_i18n_commit_failed_recovery_incomplete` | Failed to commit Skill installation, and automatic recovery did not complete（基准无中文） |  |
| `new_ui_skill_i18n_nested_skill_md` | Skill %1$s contains another SKILL.md: %2$s（基准无中文） | `%1$s`, `%2$s` |
| `new_ui_skill_i18n_skill_file_too_large` | %1$s exceeds the %2$d-byte limit（基准无中文） | `%1$s`, `%2$d` |
| `new_ui_skill_i18n_skill_md_utf8_required` | SKILL.md must be valid UTF-8 text（基准无中文） |  |
| `new_ui_skill_i18n_skill_md_frontmatter_required` | SKILL.md must include YAML frontmatter enclosed by ---（基准无中文） |  |
| `new_ui_skill_i18n_invalid_skill_name` | Skill name must be at most %1$d characters using lowercase letters, digits, and single hyphens（基准无中文） | `%1$d` |
| `new_ui_skill_i18n_invalid_skill_description` | Skill description is required and cannot exceed %1$d characters（基准无中文） | `%1$d` |
| `new_ui_skill_i18n_create_zip_staging_dir_failed` | Unable to create the ZIP staging directory（基准无中文） |  |
| `new_ui_skill_i18n_zip_too_many_entries` | ZIP archive exceeds %1$d entries（基准无中文） | `%1$d` |
| `new_ui_skill_i18n_zip_entry_path_too_deep` | ZIP entry path depth exceeds %1$d levels（基准无中文） | `%1$d` |
| `new_ui_skill_i18n_zip_duplicate_entry` | ZIP archive contains duplicate entry: %1$s（基准无中文） | `%1$s` |
| `new_ui_skill_i18n_zip_entry_file_dir_conflict` | ZIP entry has a file/directory conflict: %1$s（基准无中文） | `%1$s` |
| `new_ui_skill_i18n_create_zip_dir_failed` | Unable to create ZIP directory（基准无中文） |  |
| `new_ui_skill_i18n_zip_dir_entry_has_data` | ZIP directory entry contains data（基准无中文） |  |
| `new_ui_skill_i18n_zip_single_file_too_large` | A file in the ZIP exceeds the %1$d-byte limit（基准无中文） | `%1$d` |
| `new_ui_skill_i18n_create_zip_parent_dir_failed` | Unable to create parent directory for ZIP file（基准无中文） |  |
| `new_ui_skill_i18n_zip_extracted_too_large` | Extracted ZIP content exceeds the %1$d-byte limit（基准无中文） | `%1$d` |
| `new_ui_skill_i18n_zip_empty_or_invalid` | ZIP archive is empty or invalid（基准无中文） |  |
| `new_ui_skill_i18n_zip_archive_too_large` | ZIP archive exceeds the %1$d-byte limit（基准无中文） | `%1$d` |
| `new_ui_skill_i18n_zip_empty` | ZIP archive is empty（基准无中文） |  |
| `new_ui_skill_i18n_unsafe_relative_path` | Path is not a safe relative path（基准无中文） |  |
| `new_ui_skill_i18n_invalid_path_segment` | Path contains an invalid segment（基准无中文） |  |
| `new_ui_skill_i18n_zip_entry_escapes_staging` | ZIP entry attempts to write outside the staging directory（基准无中文） |  |
| `new_ui_skill_i18n_create_install_staging_failed` | Unable to create the Skill installation staging directory（基准无中文） |  |
| `new_ui_skill_i18n_pending_recovery_detected` | An incomplete Skill recovery was detected; installation stopped（基准无中文） |  |
| `new_ui_skill_i18n_zip_corrupted` | Invalid or corrupted ZIP archive（基准无中文） |  |
| `new_ui_skill_i18n_zip_read_or_stage_failed` | Failed to read or stage the ZIP archive（基准无中文） |  |
| `new_ui_skill_i18n_zip_permission_denied` | Permission denied to read this ZIP archive（基准无中文） |  |
| `new_ui_skill_i18n_create_inspection_staging_failed` | Unable to create the Skill inspection staging directory（基准无中文） |  |
| `new_ui_skill_i18n_install_cancelled` | Skill installation was cancelled（基准无中文） |  |
| `new_ui_skill_i18n_github_repo_empty` | GitHub repository cannot be empty（基准无中文） |  |
| `new_ui_skill_i18n_github_repo_too_long` | GitHub repository address is too long（基准无中文） |  |
| `new_ui_skill_i18n_github_ref_mismatch` | The ref in the URL does not match the ref parameter（基准无中文） |  |
| `new_ui_skill_i18n_github_path_mismatch` | The path in the URL does not match the path parameter（基准无中文） |  |
| `new_ui_skill_i18n_github_path_must_be_relative` | Skill path must be a relative path within the repository（基准无中文） |  |
| `new_ui_skill_i18n_github_path_invalid_segment` | Skill path contains an invalid segment（基准无中文） |  |
| `new_ui_skill_i18n_github_invalid_ref` | Invalid GitHub ref（基准无中文） |  |
| `new_ui_skill_i18n_github_invalid_url` | Invalid GitHub URL（基准无中文） |  |
| `new_ui_skill_i18n_github_https_only` | Only HTTPS GitHub URLs are supported（基准无中文） |  |
| `new_ui_skill_i18n_github_public_host_only` | Only public github.com repository URLs are supported（基准无中文） |  |
| `new_ui_skill_i18n_github_url_no_query_or_fragment` | GitHub URL cannot contain query parameters or fragments（基准无中文） |  |
| `new_ui_skill_i18n_github_invalid_url_path` | Invalid GitHub URL path（基准无中文） |  |
| `new_ui_skill_i18n_github_url_missing_owner_repo` | GitHub URL is missing owner/repository（基准无中文） |  |
| `new_ui_skill_i18n_github_url_type_unsupported` | Only GitHub repository, tree, or blob URLs are supported（基准无中文） |  |
| `new_ui_skill_i18n_github_invalid_slug` | Repository must be in owner/repository format or a github.com URL（基准无中文） |  |
| `new_ui_skill_i18n_github_invalid_owner` | Invalid GitHub owner（基准无中文） |  |
| `new_ui_skill_i18n_github_invalid_repository` | Invalid GitHub repository name（基准无中文） |  |
| `new_ui_skill_i18n_github_tree_too_large` | Repository tree is too large and GitHub returned truncated results; please specify an explicit Skill path（基准无中文） |  |
| `new_ui_skill_i18n_github_too_many_candidates` | More than %1$d candidate Skills found; please narrow the repository path（基准无中文） | `%1$d` |
| `new_ui_skill_i18n_github_commit_mismatch` | The commit returned by GitHub does not match the inspected version（基准无中文） |  |
| `new_ui_skill_i18n_github_missing_default_branch` | GitHub did not return a default branch（基准无中文） |  |
| `new_ui_skill_i18n_github_invalid_commit_sha` | GitHub did not return a valid commit/tree SHA（基准无中文） |  |
| `new_ui_skill_i18n_github_invalid_json` | GitHub returned invalid JSON（基准无中文） |  |
| `new_ui_skill_i18n_github_redirect_rejected` | GitHub download redirected; access to another host was rejected（基准无中文） |  |
| `new_ui_skill_i18n_github_rate_limited` | GitHub rate limit reached; please try again later（基准无中文） |  |
| `new_ui_skill_i18n_github_not_found` | Public GitHub repository, ref, or path was not found（基准无中文） |  |
| `new_ui_skill_i18n_github_request_failed` | GitHub request failed (HTTP %1$d)（基准无中文） | `%1$d` |
| `new_ui_skill_i18n_github_request_cancelled` | GitHub request was cancelled（基准无中文） |  |
| `new_ui_skill_i18n_github_network_error` | Unable to reach the public GitHub repository（基准无中文） |  |
| `new_ui_skill_i18n_cache_dir_unsafe` | Skill download cache directory is unsafe（基准无中文） |  |
| `new_ui_skill_i18n_cache_dir_create_failed` | Unable to create the Skill download cache（基准无中文） |  |
| `new_ui_skill_i18n_github_response_too_large` | GitHub response exceeded the safety size limit（基准无中文） |  |
| `new_ui_skill_i18n_github_archive_too_large` | GitHub repository archive exceeds the %1$d MiB limit（基准无中文） | `%1$d` |
| `new_ui_backup_err_empty_file` | Backup file is empty（基准无中文） |  |
| `new_ui_backup_err_duplicate_field` | Backup contains duplicate fields（基准无中文） |  |
| `new_ui_backup_err_invalid_record_list` | Invalid record list format in backup（基准无中文） |  |
| `new_ui_backup_err_trailing_content` | Backup file contains unexpected trailing content（基准无中文） |  |
| `new_ui_backup_err_invalid_format` | Invalid backup file format（基准无中文） |  |
| `new_ui_backup_err_size_limit_mib` | Backup file exceeds the %1$d MiB limit（基准无中文） | `%1$d` |
| `new_ui_backup_err_size_limit_bytes` | Backup file exceeds the %1$d-byte limit（基准无中文） | `%1$d` |
| `new_ui_backup_err_json_too_deep` | JSON nesting in backup is too deep（基准无中文） |  |
| `new_ui_backup_err_import_oauth_cleanup_incomplete` | Data was imported, but subscription login cleanup did not finish. Subscription connections remain disabled; please reselect the login method and sign in again.（基准无中文） |  |
| `new_ui_backup_err_import_default_model_incomplete` | Data was imported, but default model settings were not fully restored; please reselect your provider and model.（基准无中文） |  |
| `new_ui_backup_err_invalid_conversation_id` | Backup contains duplicate or invalid conversation IDs（基准无中文） |  |
| `new_ui_backup_err_selected_conversation_missing` | The selected conversation in the backup does not exist（基准无中文） |  |
| `new_ui_backup_err_message_missing_conversation` | A message in the backup references a missing conversation（基准无中文） |  |
| `new_ui_backup_err_duplicate_message_id` | Backup contains duplicate message IDs（基准无中文） |  |
| `new_ui_backup_err_duplicate_message_order` | Backup contains duplicate message sort order（基准无中文） |  |
| `new_ui_backup_err_checkpoint_missing_conversation` | A context checkpoint in the backup references a missing conversation（基准无中文） |  |
| `new_ui_backup_err_duplicate_checkpoint` | Backup contains duplicate context checkpoints（基准无中文） |  |
| `new_ui_backup_err_invalid_records_or_characters` | Backup contains invalid records or character data（基准无中文） |  |
| `new_ui_backup_err_not_eta_backup` | This is not an Baicodex backup file（基准无中文） |  |
| `new_ui_backup_err_unsupported_version` | Unsupported Baicodex backup version: %1$d（基准无中文） | `%1$d` |
| `new_ui_backup_err_invalid_catalog_revision` | Invalid model catalog version in backup（基准无中文） |  |
| `new_ui_backup_err_invalid_provider_id` | Backup contains duplicate or invalid provider IDs（基准无中文） |  |
| `new_ui_backup_err_unsupported_provider_auth` | Backup contains an unsupported provider authentication mode（基准无中文） |  |
| `new_ui_backup_err_invalid_model_id` | Backup contains duplicate or invalid model IDs（基准无中文） |  |
| `new_ui_backup_err_model_provider_mismatch` | A model in the backup does not match its provider（基准无中文） |  |
| `new_ui_backup_err_duplicate_model_id` | Backup contains duplicate model IDs（基准无中文） |  |
| `new_ui_backup_err_selected_provider_missing` | The selected provider in the backup does not exist（基准无中文） |  |
| `new_ui_backup_err_selected_model_missing` | The selected model in the backup does not exist（基准无中文） |  |
| `new_ui_backup_err_selected_model_provider_mismatch` | The selected model in the backup does not match the selected provider（基准无中文） |  |
| `new_ui_backup_err_invalid_conversation_state` | Invalid conversation state in backup（基准无中文） |  |
| `new_ui_backup_err_memory_too_large` | MEMORY.md exceeds the 1 MiB limit（基准无中文） |  |
| `new_ui_repo_err_catalog_update_http` | Catalog update failed: HTTP %1$d（基准无中文） | `%1$d` |
| `new_ui_repo_err_catalog_update_not_json` | Catalog update failed: response is not JSON（基准无中文） |  |
| `new_ui_repo_err_catalog_invalid_format` | Invalid catalog data format（基准无中文） |  |
| `new_ui_repo_err_catalog_select_model_required` | Please select at least one model（基准无中文） |  |
| `new_ui_repo_err_catalog_selected_model_missing` | Selected models are no longer in the catalog; please select again（基准无中文） |  |
| `new_ui_repo_err_catalog_size_limit` | Model catalog exceeded the size limit（基准无中文） |  |
| `new_ui_repo_err_grok_catalog_invalid_entry` | Grok model catalog contains an invalid model entry（基准无中文） |  |
| `new_ui_repo_err_grok_catalog_missing_model_id` | Grok model catalog entry is missing a model identifier（基准无中文） |  |
| `new_ui_repo_err_grok_catalog_unsupported_protocol` | The current subscription connection does not use the model protocol specified by the catalog, so these models cannot be imported（基准无中文） |  |
| `new_ui_repo_err_gemini_catalog_invalid_format` | Invalid Gemini model catalog format（基准无中文） |  |
| `new_ui_repo_err_gemini_catalog_invalid_json` | Gemini model catalog is not valid JSON（基准无中文） |  |
| `new_ui_repo_err_gemini_catalog_error` | Gemini returned a model catalog error（基准无中文） |  |
| `new_ui_repo_err_gemini_catalog_missing_models` | Gemini model catalog is missing the models list（基准无中文） |  |
| `new_ui_repo_err_gemini_catalog_invalid_entry` | Gemini model catalog contains an invalid model entry（基准无中文） |  |
| `new_ui_repo_err_gemini_catalog_missing_model_name` | Gemini model catalog entry is missing a model name（基准无中文） |  |
| `new_ui_repo_err_gemini_catalog_invalid_page_token` | Invalid pagination token format in Gemini model catalog（基准无中文） |  |
| `new_ui_repo_err_vertex_remote_fetch_unsupported` | Vertex AI API Key does not support fetching remote model lists. Use built-in presets or add models manually.（基准无中文） |  |
| `new_ui_repo_err_provider_catalog_size_limit` | Provider model catalog exceeded the size limit（基准无中文） |  |
| `new_ui_repo_err_gemini_catalog_duplicate_page_token` | Gemini model catalog returned a duplicate pagination token（基准无中文） |  |
| `new_ui_repo_err_api_key_required` | Please enter an API Key first（基准无中文） |  |
| `new_ui_repo_err_vertex_model_required` | Please save the connection and add or enable a Gemini 4 model for the current region first.（基准无中文） |  |
| `new_ui_repo_err_vertex_invalid_token_count` | Vertex AI returned an invalid token count response.（基准无中文） |  |
| `new_ui_repo_err_codex_catalog_invalid_entry` | Codex model catalog contains an invalid model entry（基准无中文） |  |
| `new_ui_repo_err_codex_catalog_invalid_visibility` | Codex model catalog entry is missing valid visibility information（基准无中文） |  |
| `new_ui_repo_err_codex_catalog_missing_model_id` | Codex model catalog entry is missing a model identifier（基准无中文） |  |
| `new_ui_repo_err_codex_catalog_invalid_reasoning_levels` | Codex model catalog contains invalid reasoning effort levels（基准无中文） |  |
| `new_ui_repo_err_codex_catalog_invalid_input_modalities` | Codex model catalog contains invalid input modalities（基准无中文） |  |
| `new_ui_repo_err_mcp_secret_save_failed` | Failed to save MCP credentials（基准无中文） |  |
| `new_ui_repo_err_mcp_secret_delete_failed` | Failed to delete MCP credentials（基准无中文） |  |
| `new_ui_repo_err_mcp_server_not_found` | MCP server not found（基准无中文） |  |
| `new_ui_repo_err_model_id_required` | Model ID cannot be empty（基准无中文） |  |
| `new_ui_repo_err_model_display_name_required` | Display name cannot be empty（基准无中文） |  |
| `new_ui_repo_err_model_context_window_positive` | Context length must be a positive integer（基准无中文） |  |
| `new_ui_repo_err_model_id_exists` | Model ID already exists（基准无中文） |  |
| `new_ui_repo_err_provider_not_found` | Provider not found（基准无中文） |  |
| `new_ui_repo_err_account_catalog_requires_session` | Account model catalog must be bound to the current sign-in session; please fetch again（基准无中文） |  |
| `new_ui_repo_err_provider_connection_changed` | Provider connection has changed; please fetch models again（基准无中文） |  |
| `new_ui_repo_err_oauth_session_changed_refetch` | Sign-in status has changed; please fetch models again（基准无中文） |  |
| `new_ui_repo_err_apikey_catalog_no_account_binding` | API Key model catalog cannot include an account binding（基准无中文） |  |
| `new_ui_repo_err_auth_service_not_ready` | Sign-in service is not ready yet; please reopen Baicodex（基准无中文） |  |
| `new_ui_repo_err_provider_copy_name` | %1$s Copy（基准无中文） | `%1$s` |
| `new_ui_repo_err_connection_test_cancelled` | Connection test cancelled（基准无中文） |  |
| `new_ui_repo_err_oauth_account_changed_refetch` | Signed-in account has changed; please fetch models again（基准无中文） |  |
| `new_ui_repo_err_catalog_fetch_cancelled` | Model catalog fetch cancelled（基准无中文） |  |
| `new_ui_repo_err_provider_catalog_invalid_entry` | Provider model catalog contains an invalid model entry（基准无中文） |  |
| `new_ui_repo_err_anthropic_catalog_invalid_entry` | Anthropic model catalog contains an invalid model entry（基准无中文） |  |
| `new_ui_repo_err_provider_catalog_invalid_json` | Provider model catalog is not valid JSON（基准无中文） |  |
| `new_ui_repo_err_provider_catalog_invalid_format` | Invalid provider model catalog format（基准无中文） |  |
| `new_ui_repo_err_provider_catalog_error` | Provider returned a model catalog error（基准无中文） |  |
| `new_ui_repo_err_provider_catalog_missing_list` | Provider model catalog is missing the %1$s list（基准无中文） | `%1$s` |
| `new_ui_repo_err_remote_model_missing_local_id` | Remote model is missing a local identifier（基准无中文） |  |
| `new_ui_repo_err_speech_credentials_save_failed` | Failed to save speech credentials（基准无中文） |  |
| `new_ui_repo_err_speech_credentials_unavailable` | Speech credentials could not be decrypted; please re-enter and save them（基准无中文） |  |
| `new_ui_repo_err_web_tools_credentials_save_failed` | Failed to save web tool credentials（基准无中文） |  |
| `new_ui_repo_err_web_tools_credentials_unavailable` | Web tool credentials could not be decrypted; please re-enter and save them（基准无中文） |  |
| `new_ui_repo_err_memory_read_failed` | Unable to read the memory file（基准无中文） |  |
| `new_ui_repo_err_memory_file_exceeds_limit` | Memory file exceeds the 1 MiB safety limit（基准无中文） |  |
| `new_ui_repo_err_memory_write_exceeds_limit` | Memory file cannot exceed 1 MiB of UTF-8 bytes（基准无中文） |  |
| `new_ui_repo_err_memory_dir_create_failed` | Unable to create the memory directory（基准无中文） |  |
| `new_ui_repo_err_memory_write_start_failed` | Unable to start writing the memory file（基准无中文） |  |
| `new_ui_repo_err_memory_save_failed` | Unable to save the memory file（基准无中文） |  |
| `new_ui_repo_err_memory_invalid_replace_range` | Invalid line replacement range; please read memory again and retry（基准无中文） |  |
| `new_ui_update_err_github_release_http` | GitHub Release request failed (HTTP %1$d)（基准无中文） | `%1$d` |
| `new_ui_update_err_github_release_invalid_json` | GitHub Release response is not valid JSON（基准无中文） |  |
| `new_ui_update_err_github_release_missing_fields` | GitHub Release response is missing tag_name/html_url（基准无中文） |  |

## strings_imagegen.xml

### 字符串

| key | 基准原文 | 占位符 |
| --- | --- | --- |
| `new_ui_imagegen_backend_gemini` | Google Gemini (Nano Banana)（基准无中文） |  |
| `new_ui_imagegen_backend_openai` | OpenAI &amp; compatible（基准无中文） |  |
| `new_ui_imagegen_backend_xai` | xAI (Grok Imagine)（基准无中文） |  |
| `new_ui_imagegen_backend_doubao` | Doubao (Volcengine Ark Seedream)（基准无中文） |  |
| `new_ui_imagegen_backend_qwen` | Qwen (Alibaba Cloud Bailian Qwen-Image)（基准无中文） |  |
| `new_ui_imagegen_backend_siliconflow` | SiliconFlow（基准无中文） |  |
| `new_ui_imagegen_backend_short_gemini` | Gemini（基准无中文） |  |
| `new_ui_imagegen_backend_short_openai` | OpenAI compatible（基准无中文） |  |
| `new_ui_imagegen_backend_short_xai` | xAI Grok（基准无中文） |  |
| `new_ui_imagegen_backend_short_doubao` | Doubao Seedream（基准无中文） |  |
| `new_ui_imagegen_backend_short_qwen` | Qwen-Image（基准无中文） |  |
| `new_ui_imagegen_backend_short_siliconflow` | SiliconFlow（基准无中文） |  |
| `new_ui_imagegen_aspect_ratio_auto` | Auto（基准无中文） |  |
| `new_ui_imagegen_aspect_ratio_1_1` | 1:1 Square（基准无中文） |  |
| `new_ui_imagegen_aspect_ratio_16_9` | 16:9 Landscape（基准无中文） |  |
| `new_ui_imagegen_aspect_ratio_9_16` | 9:16 Portrait（基准无中文） |  |
| `new_ui_imagegen_aspect_ratio_4_3` | 4:3 Horizontal（基准无中文） |  |
| `new_ui_imagegen_aspect_ratio_3_4` | 3:4 Vertical（基准无中文） |  |
| `new_ui_imagegen_aspect_ratio_3_2` | 3:2 Camera Landscape（基准无中文） |  |
| `new_ui_imagegen_aspect_ratio_2_3` | 2:3 Poster Portrait（基准无中文） |  |
| `new_ui_imagegen_resolution_1k` | 1K Standard（基准无中文） |  |
| `new_ui_imagegen_resolution_2k` | 2K HD（基准无中文） |  |
| `new_ui_imagegen_resolution_4k` | 4K Ultra HD（基准无中文） |  |
| `new_ui_imagegen_preset_custom_model` | Custom model ID（基准无中文） |  |
| `new_ui_imagegen_preset_label_kolors` | Kolors（基准无中文） |  |
| `new_ui_imagegen_preset_note_gemini_nano_banana_2_1` | Recommended · 1K/2K/4K &amp; multi-image consistency（基准无中文） |  |
| `new_ui_imagegen_preset_note_gemini_3_1_flash_lite` | Ultra-fast &amp; low-cost · 1K only（基准无中文） |  |
| `new_ui_imagegen_preset_note_gemini_3_1_flash` | 1K–4K &amp; multiple reference images（基准无中文） |  |
| `new_ui_imagegen_preset_note_gemini_3_pro` | Pro typography &amp; complex instruction reasoning（基准无中文） |  |
| `new_ui_imagegen_preset_note_gemini_2_5_flash` | Classic fixed-resolution model（基准无中文） |  |
| `new_ui_imagegen_preset_note_gpt_2_6_flare` | Fast, high-quality OpenAI generation（基准无中文） |  |
| `new_ui_imagegen_preset_note_gpt_2_6_sunburst` | Fine-grained editing &amp; high fidelity（基准无中文） |  |
| `new_ui_imagegen_preset_note_gpt_2_5_flare` | Fast OpenAI 2.5 workhorse（基准无中文） |  |
| `new_ui_imagegen_preset_note_gpt_2_5_sunburst` | Fine-grained OpenAI 2.5 editing（基准无中文） |  |
| `new_ui_imagegen_preset_note_gpt_1_5` | Widely compatible version（基准无中文） |  |
| `new_ui_imagegen_preset_note_xai_grok_2_0` | xAI generation &amp; editing with up to 5 references（基准无中文） |  |
| `new_ui_imagegen_preset_note_doubao_5_5` | Latest flagship · 1K/2K photorealism &amp; native transparency（基准无中文） |  |
| `new_ui_imagegen_preset_note_doubao_5_0_pro` | 1K/2K precise editing &amp; rich detail（基准无中文） |  |
| `new_ui_imagegen_preset_note_doubao_5_0_flash` | Fast 1K/2K generation（基准无中文） |  |
| `new_ui_imagegen_preset_note_doubao_5_0_lite` | Supports 2K/4K high-resolution output（基准无中文） |  |
| `new_ui_imagegen_preset_note_doubao_4_5` | Classic 2K/4K high quality（基准无中文） |  |
| `new_ui_imagegen_preset_note_qwen_2_0_pro` | Recommended · Strong Chinese typography &amp; realism（基准无中文） |  |
| `new_ui_imagegen_preset_note_qwen_2_0` | Fast edition · Balanced speed and quality（基准无中文） |  |
| `new_ui_imagegen_preset_note_sf_qwen_image` | SiliconFlow · Great all-round &amp; Chinese rendering（基准无中文） |  |
| `new_ui_imagegen_preset_note_sf_qwen_edit` | SiliconFlow · Supports image-to-image editing（基准无中文） |  |
| `new_ui_imagegen_preset_note_sf_kolors` | SiliconFlow · Cost-effective text-to-image（基准无中文） |  |
| `new_ui_imagegen_preset_note_sf_flux_schnell` | SiliconFlow · Ultra-fast text-to-image（基准无中文） |  |
| `new_ui_imagegen_enable_title` | Enable AI image generation（基准无中文） |  |
| `new_ui_imagegen_enable_summary` | When enabled, any chat model can automatically invoke image generation and editing tools, showing generated images directly in the conversation.（基准无中文） |  |
| `new_ui_imagegen_section_service` | Image service（基准无中文） |  |
| `new_ui_imagegen_provider_channel` | Provider（基准无中文） |  |
| `new_ui_imagegen_credential_source` | API key source（基准无中文） |  |
| `new_ui_imagegen_link_auto_match` | Auto-match existing provider（基准无中文） |  |
| `new_ui_imagegen_link_provider_no_key` | %1$s (No API key)（基准无中文） | `%1$s` |
| `new_ui_imagegen_link_standalone` | Enter standalone API key（基准无中文） |  |
| `new_ui_imagegen_model_presets` | Model presets（基准无中文） |  |
| `new_ui_imagegen_official_default` | Official default（基准无中文） |  |
| `new_ui_imagegen_linked_provider_footer_with_url` | Reusing the API key and endpoint (%2$s) from “%1$s”. To specify a different URL or region, switch “Credential source” to “Enter standalone API key”.（基准无中文） | `%2$s`, `%1$s` |
| `new_ui_imagegen_linked_provider_footer` | Using API key and URL from “%1$s”.（基准无中文） | `%1$s` |
| `new_ui_imagegen_section_connection` | Connection &amp; model（基准无中文） |  |
| `new_ui_imagegen_field_model_id` | Model ID（基准无中文） |  |
| `new_ui_imagegen_field_model_or_endpoint_id` | Model ID or Endpoint ID（基准无中文） |  |
| `new_ui_imagegen_gemini_platform` | Platform（基准无中文） |  |
| `new_ui_imagegen_gemini_endpoint_ai_studio` | Google AI Studio (Interactions API)（基准无中文） |  |
| `new_ui_imagegen_gemini_endpoint_vertex` | Google Cloud Vertex AI（基准无中文） |  |
| `new_ui_imagegen_field_base_url_optional` | Endpoint URL (leave blank for official default)（基准无中文） |  |
| `new_ui_imagegen_field_vertex_project` | Vertex Project (leave blank for Express mode)（基准无中文） |  |
| `new_ui_imagegen_field_vertex_project_placeholder` | Leave blank to use the official global Express endpoint（基准无中文） |  |
| `new_ui_imagegen_field_vertex_location` | Vertex Location（基准无中文） |  |
| `new_ui_imagegen_field_vertex_location_default` | Vertex Location (default: global)（基准无中文） |  |
| `new_ui_imagegen_field_openai_base_url` | Base URL (OpenAI or compatible relay)（基准无中文） |  |
| `new_ui_imagegen_field_xai_base_url` | xAI Base URL（基准无中文） |  |
| `new_ui_imagegen_field_doubao_base_url` | Volcengine Ark Base URL（基准无中文） |  |
| `new_ui_imagegen_qwen_region` | Bailian region（基准无中文） |  |
| `new_ui_imagegen_qwen_region_beijing` | China North 2 (Beijing)（基准无中文） |  |
| `new_ui_imagegen_qwen_region_singapore` | Singapore (International)（基准无中文） |  |
| `new_ui_imagegen_field_qwen_base_url` | Custom workspace domain (optional; leave blank for regional default)（基准无中文） |  |
| `new_ui_imagegen_field_siliconflow_base_url` | SiliconFlow Base URL（基准无中文） |  |
| `new_ui_imagegen_field_api_key` | API Key（基准无中文） |  |
| `new_ui_imagegen_toggle_api_key_visibility` | Toggle API key visibility（基准无中文） |  |
| `new_ui_imagegen_section_defaults` | Default preferences（基准无中文） |  |
| `new_ui_imagegen_default_aspect_ratio` | Aspect ratio（基准无中文） |  |
| `new_ui_imagegen_default_quality_tier` | Quality（基准无中文） |  |
| `new_ui_imagegen_default_resolution` | Resolution（基准无中文） |  |
| `new_ui_imagegen_quality_standard_auto` | Standard (Auto)（基准无中文） |  |
| `new_ui_imagegen_quality_high` | High quality (High)（基准无中文） |  |
| `new_ui_imagegen_resolution_fixed_by_model` | %1$s (fixed by model)（基准无中文） | `%1$s` |
| `new_ui_imagegen_doubao_watermark_title` | Add AI watermark（基准无中文） |  |
| `new_ui_imagegen_doubao_watermark_summary` | Adds a watermark to the bottom-right corner（基准无中文） |  |
| `new_ui_imagegen_qwen_prompt_extend_title` | Smart prompt enhancement（基准无中文） |  |
| `new_ui_imagegen_qwen_prompt_extend_summary` | Automatically enriches prompt details（基准无中文） |  |
| `new_ui_imagegen_qwen_watermark_title` | Add Qwen-Image watermark（基准无中文） |  |
| `new_ui_imagegen_default_off` | Off by default（基准无中文） |  |
| `new_ui_imagegen_action_test` | Test generation（基准无中文） |  |
| `new_ui_imagegen_action_testing` | Generating…（基准无中文） |  |
| `new_ui_imagegen_action_save_config` | Save settings（基准无中文） |  |
| `new_ui_imagegen_action_saving` | Saving…（基准无中文） |  |
| `new_ui_imagegen_section_local_images` | Local images（基准无中文） |  |
| `new_ui_imagegen_open_gallery` | Generated images（基准无中文） |  |
| `new_ui_imagegen_gallery_summary_empty` | No local images yet（基准无中文） |  |
| `new_ui_imagegen_test_preview_desc` | Test generation preview（基准无中文） |  |
| `new_ui_imagegen_test_preview_title` | Test succeeded, tap to view full image（基准无中文） |  |
| `new_ui_imagegen_test_saved_prompt` | Connectivity test · Orange cat wearing a blue scarf（基准无中文） |  |
| `new_ui_imagegen_status_saved_enabled` | Saved and enabled AI image generation（基准无中文） |  |
| `new_ui_imagegen_status_saved` | Settings saved（基准无中文） |  |
| `new_ui_imagegen_status_test_success` | Test succeeded (%1$d×%2$d)（基准无中文） | `%1$d`, `%2$d` |
| `new_ui_imagegen_error_decrypt_failed` | Could not decrypt saved standalone API keys. Re-enter and save if using standalone mode.（基准无中文） |  |
| `new_ui_imagegen_error_enable_requires_api_key` | Enter an API key or link an existing provider first（基准无中文） |  |
| `new_ui_imagegen_error_model_id_empty` | Model ID cannot be empty.（基准无中文） |  |
| `new_ui_imagegen_error_save_failed` | Failed to save.（基准无中文） |  |
| `new_ui_imagegen_error_test_requires_api_key` | Enter an API key or link an existing provider before testing（基准无中文） |  |
| `new_ui_imagegen_error_test_failed` | Test failed: %1$s（基准无中文） | `%1$s` |
| `new_ui_imagegen_action_clear` | Clear（基准无中文） |  |
| `new_ui_imagegen_gallery_clear_all_desc` | Clear all（基准无中文） |  |
| `new_ui_imagegen_gallery_clear_title` | Clear generated images（基准无中文） |  |
| `new_ui_imagegen_gallery_delete_title` | Delete this image（基准无中文） |  |
| `new_ui_imagegen_gallery_delete_message` | Once deleted, this local original image can no longer be loaded in chat history.（基准无中文） |  |
| `new_ui_imagegen_gallery_deleted` | Deleted（基准无中文） |  |
| `new_ui_imagegen_gallery_delete_failed` | Failed to delete. Please try again（基准无中文） |  |
| `new_ui_imagegen_gallery_nothing_to_clear` | No images to clear（基准无中文） |  |
| `new_ui_imagegen_gallery_empty_title` | No generated images yet（基准无中文） |  |
| `new_ui_imagegen_gallery_empty_summary` | Enable AI image generation and ask Baicodex to draw in chat to automatically save images here.（基准无中文） |  |
| `new_ui_imagegen_generated_image_desc` | AI-generated image（基准无中文） |  |
| `new_ui_imagegen_gallery_delete_image_desc` | Delete image（基准无中文） |  |
| `new_ui_imagegen_gallery_no_prompt` | No prompt recorded（基准无中文） |  |
| `new_ui_imagegen_card_completed` | Image generation completed（基准无中文） |  |
| `new_ui_imagegen_card_failed` | Image generation failed（基准无中文） |  |
| `new_ui_imagegen_card_generating` | Generating image（基准无中文） |  |
| `new_ui_imagegen_card_generating_multiple` | Generating %1$d images（基准无中文） | `%1$d` |
| `new_ui_imagegen_card_editing` | Editing image（基准无中文） |  |
| `new_ui_imagegen_card_editing_multiple` | Editing %1$d images（基准无中文） | `%1$d` |
| `new_ui_imagegen_card_elapsed_seconds` | Elapsed %1$ds（基准无中文） | `%1$d` |
| `new_ui_imagegen_card_please_wait` | Please wait…（基准无中文） |  |
| `new_ui_imagegen_card_saving` | Saving（基准无中文） |  |
| `new_ui_imagegen_card_save_all` | Save all（基准无中文） |  |
| `new_ui_imagegen_card_saved_single` | Saved to gallery (Pictures/Baicodex)（基准无中文） |  |
| `new_ui_imagegen_card_saved_multiple` | Saved %1$d images to gallery（基准无中文） | `%1$d` |
| `new_ui_imagegen_card_save_failed` | Failed to save. Please try again（基准无中文） |  |
| `new_ui_imagegen_card_action_share` | Share（基准无中文） |  |
| `new_ui_imagegen_card_share_failed` | Failed to share（基准无中文） |  |
| `new_ui_imagegen_card_action_edit` | Edit（基准无中文） |  |
| `new_ui_imagegen_card_edit_loaded_hint` | Attached to input. Describe the changes you want.（基准无中文） |  |
| `new_ui_imagegen_card_prompt_label` | Prompt（基准无中文） |  |
| `new_ui_imagegen_card_image_missing` | Local image was cleared（基准无中文） |  |
| `new_ui_imagegen_error_credentials_unavailable` | AI image generation credentials are temporarily unavailable. Please re-enter and save.（基准无中文） |  |
| `new_ui_imagegen_error_credentials_save_failed` | Failed to save AI image generation credentials（基准无中文） |  |
| `new_ui_imagegen_error_url_empty` | Endpoint URL cannot be empty（基准无中文） |  |
| `new_ui_imagegen_error_url_invalid` | Invalid endpoint URL format（基准无中文） |  |
| `new_ui_imagegen_error_url_missing_scheme` | Endpoint URL is missing a scheme (https://)（基准无中文） |  |
| `new_ui_imagegen_error_url_missing_host` | Endpoint URL is missing a valid hostname（基准无中文） |  |
| `new_ui_imagegen_error_url_https_required` | Public endpoints with an API key must use HTTPS（基准无中文） |  |
| `new_ui_imagegen_store_error_publish_failed` | Failed to atomically publish generated image: %1$s（基准无中文） | `%1$s` |
| `new_ui_imagegen_store_error_save_local_failed` | Failed to save generated image locally（基准无中文） |  |
| `new_ui_imagegen_store_error_read_image_failed` | Could not read image data（基准无中文） |  |
| `new_ui_imagegen_store_error_gallery_write_failed` | Could not write to system gallery（基准无中文） |  |
| `new_ui_imagegen_store_error_gallery_stream_failed` | Could not open gallery output stream（基准无中文） |  |
| `new_ui_imagegen_store_error_gallery_publish_failed` | Failed to update gallery publish status（基准无中文） |  |
| `new_ui_imagegen_store_error_share_prepare_failed` | Could not prepare image for sharing（基准无中文） |  |
| `new_ui_imagegen_share_chooser_title` | Share image（基准无中文） |  |
| `new_ui_imagegen_client_label_openai` | OpenAI Image（基准无中文） |  |
| `new_ui_imagegen_client_label_siliconflow` | SiliconFlow Image（基准无中文） |  |
| `new_ui_imagegen_client_label_doubao` | Doubao Seedream（基准无中文） |  |
| `new_ui_imagegen_client_label_qwen` | Qwen-Image（基准无中文） |  |
| `new_ui_imagegen_error_missing_api_key` | No image generation API key configured. Open Settings → Image Generation to set one or link a provider.（基准无中文） |  |
| `new_ui_imagegen_error_missing_model` | Image model ID is not configured. Check your model settings in Settings → AI Image Generation.（基准无中文） |  |
| `new_ui_imagegen_error_empty_prompt` | Image prompt cannot be empty（基准无中文） |  |
| `new_ui_imagegen_error_edit_unsupported` | The current model (%1$s) does not support image editing. Please switch to a model that supports editing.（基准无中文） | `%1$s` |
| `new_ui_imagegen_error_too_many_reference_images` | The current model (%1$s) supports up to %2$d reference images, but %3$d were provided.（基准无中文） | `%1$s`, `%2$d`, `%3$d` |
| `new_ui_imagegen_error_gemini_empty_output` | Gemini returned no image data. Check whether the model supports image generation or adjust your prompt.（基准无中文） |  |
| `new_ui_imagegen_error_missing_image_array` | Response did not include an image array (data / images)（基准无中文） |  |
| `new_ui_imagegen_error_empty_output` | Image API returned no valid images（基准无中文） |  |
| `new_ui_imagegen_error_qwen_failed` | Qwen image generation failed (%1$s)（基准无中文） | `%1$s` |
| `new_ui_imagegen_error_qwen_missing_choices` | Qwen API did not return output.choices（基准无中文） |  |
| `new_ui_imagegen_error_qwen_missing_image_url` | Qwen API did not return a valid image URL（基准无中文） |  |
| `new_ui_imagegen_error_redirect_blocked` | %1$s returned a redirect (HTTP %2$d), which was blocked for credential security. Check that your Base URL is accurate.（基准无中文） | `%1$s`, `%2$d` |
| `new_ui_imagegen_error_empty_body` | %1$s returned an empty response（基准无中文） | `%1$s` |
| `new_ui_imagegen_error_network` | %1$s request failed: network error or timeout（基准无中文） | `%1$s` |
| `new_ui_imagegen_error_download_http` | Failed to download generated image (HTTP %1$d)（基准无中文） | `%1$d` |
| `new_ui_imagegen_error_image_too_large` | Generated image is too large and exceeds the local cache limit（基准无中文） |  |
| `new_ui_imagegen_error_download_empty` | Downloaded image is empty（基准无中文） |  |
| `new_ui_imagegen_error_download_network` | Network error while downloading generated image（基准无中文） |  |
| `new_ui_imagegen_error_invalid_reference_image` | Reference file is not a valid image format and was rejected（基准无中文） |  |
| `new_ui_imagegen_error_reference_decode_failed` | Failed to decode reference image for editing（基准无中文） |  |
| `new_ui_imagegen_error_response_too_large` | Server response is too large and exceeds the local safety limit（基准无中文） |  |
| `new_ui_imagegen_error_batch_too_large` | Total size of generated images exceeds the safe memory budget. Reduce the count or resolution.（基准无中文） |  |
| `new_ui_imagegen_http_error_bad_request` | Request parameters, model specs, or prompt content are not supported（基准无中文） |  |
| `new_ui_imagegen_http_error_unauthorized` | Invalid or unauthorized API key（基准无中文） |  |
| `new_ui_imagegen_http_error_forbidden` | No permission to access this image model or insufficient account privileges（基准无中文） |  |
| `new_ui_imagegen_http_error_not_found` | Model ID or endpoint path not found（基准无中文） |  |
| `new_ui_imagegen_http_error_rate_limit` | Too many requests or quota exhausted. Please try again later（基准无中文） |  |
| `new_ui_imagegen_http_error_server` | Upstream image service is temporarily unavailable. Please try again later（基准无中文） |  |
| `new_ui_imagegen_http_error_generic` | Service returned an error（基准无中文） |  |
| `new_ui_imagegen_http_error_summary` | %1$s request failed (HTTP %2$d): %3$s（基准无中文） | `%1$s`, `%2$d`, `%3$s` |
| `new_ui_imagegen_http_error_summary_with_code` | %1$s request failed (HTTP %2$d / %3$s): %4$s（基准无中文） | `%1$s`, `%2$d`, `%3$s`, `%4$s` |
| `new_ui_imagegen_deprecation_gpt_image_1` | OpenAI has retired gpt-image-1. Switch to gpt-image-2.6-flare, gpt-image-2.5-flare, or gpt-image-1.5 instead.（基准无中文） |  |

### 复数

| key | quantity | 基准原文 |
| --- | --- | --- |
| `new_ui_imagegen_gallery_summary_count` | `one` | %1$d image · %2$s |
| `new_ui_imagegen_gallery_summary_count` | `other` | %1$d images · %2$s |
| `new_ui_imagegen_gallery_clear_message` | `one` | Delete %1$d locally cached image (about %2$s)? Images already saved to your system gallery will not be affected. |
| `new_ui_imagegen_gallery_clear_message` | `other` | Delete %1$d locally cached images (about %2$s)? Images already saved to your system gallery will not be affected. |
| `new_ui_imagegen_gallery_cleared` | `one` | Cleared %1$d local image |
| `new_ui_imagegen_gallery_cleared` | `other` | Cleared %1$d local images |
| `new_ui_imagegen_gallery_header_summary` | `one` | %1$d image · %2$s used (tap to view, save, or share) |
| `new_ui_imagegen_gallery_header_summary` | `other` | %1$d images · %2$s used (tap to view, save, or share) |

## strings_provider_errors.xml

### 字符串

| key | 基准原文 | 占位符 |
| --- | --- | --- |
| `new_ui_provider_url_vertex_invalid` | Invalid Vertex AI endpoint URL.（基准无中文） |  |
| `new_ui_provider_url_vertex_https` | Vertex AI endpoint must use HTTPS, except for local debug addresses.（基准无中文） |  |
| `new_ui_provider_url_vertex_clean` | Vertex AI endpoint URL cannot contain query parameters, fragments, or credentials.（基准无中文） |  |
| `new_ui_provider_url_vertex_project_invalid` | Invalid Vertex AI Project ID or project number.（基准无中文） |  |
| `new_ui_provider_url_vertex_location_invalid` | Invalid Vertex AI Location.（基准无中文） |  |
| `new_ui_provider_url_vertex_official_path` | Official Vertex AI endpoint must be the API root URL or a project and location path.（基准无中文） |  |
| `new_ui_provider_url_vertex_project_required` | Gemini 4 requires a standard Vertex AI project. Enter a Project ID or project number.（基准无中文） |  |
| `new_ui_provider_url_vertex_mismatch` | Project and location in the Vertex AI endpoint URL must match the configuration.（基准无中文） |  |
| `new_ui_provider_url_vertex_gemini4_only` | Vertex AI chat only supports Gemini 4 series models.（基准无中文） |  |
| `new_ui_provider_err_vertex_thinking_unsupported` | The current Vertex AI model does not support the selected reasoning effort. Choose Default or a supported effort.（基准无中文） |  |
| `new_ui_provider_err_vertex_tool_call_id_missing` | Vertex AI tool call is missing an Baicodex call ID.（基准无中文） |  |
| `new_ui_provider_err_vertex_input_type_unsupported` | Vertex AI Gemini does not support this input content type.（基准无中文） |  |
| `new_ui_provider_err_gemini_image_source` | Gemini image input must be a Base64 image or an accessible image URL.（基准无中文） |  |
| `new_ui_provider_err_gemini_image_http_source` | Gemini image input must be a Base64 image or an HTTP URL.（基准无中文） |  |
| `new_ui_provider_err_gemini_image_url_invalid` | Invalid Gemini image input URL.（基准无中文） |  |
| `new_ui_provider_err_gemini_image_mime_unknown` | Unable to identify the media type of the Gemini image URL.（基准无中文） |  |
| `new_ui_provider_err_gemini_input_type_unsupported` | Gemini does not support this input content type.（基准无中文） |  |
| `new_ui_provider_err_vertex_stream_failed` | Vertex AI Gemini streaming response failed.（基准无中文） |  |
| `new_ui_provider_err_vertex_blocked` | Vertex AI blocked this request or reply.（基准无中文） |  |
| `new_ui_provider_err_vertex_output_limit` | Vertex AI reached the single-response output limit before finishing. Narrow the task or lower reasoning effort and retry.（基准无中文） |  |
| `new_ui_provider_err_vertex_incomplete` | Vertex AI response ended early without a complete terminal state.（基准无中文） |  |
| `new_ui_provider_err_vertex_invalid_tool_call` | Vertex AI returned an incomplete or invalid tool call.（基准无中文） |  |
| `new_ui_provider_err_vertex_stream_invalid` | Vertex AI streaming response format is invalid or exceeds capacity limit.（基准无中文） |  |
| `new_ui_provider_err_gemini_thinking_off_unsupported` | The current Gemini model does not support disabling reasoning. Choose Default or a supported effort.（基准无中文） |  |
| `new_ui_provider_err_gemini_interactions_effort_unsupported` | Gemini Interactions protocol does not support the selected reasoning effort.（基准无中文） |  |
| `new_ui_provider_err_gemini_incomplete` | Gemini response ended early without a complete terminal state.（基准无中文） |  |
| `new_ui_provider_err_gemini_missing_completed` | Gemini response is missing the completion event.（基准无中文） |  |
| `new_ui_provider_err_gemini_stream_failed` | Gemini streaming response failed.（基准无中文） |  |
| `new_ui_provider_err_gemini_request_failed` | Gemini request did not complete successfully.（基准无中文） |  |
| `new_ui_provider_err_gemini_output_limit` | Gemini output was incomplete, likely reaching the output or execution budget. Adjust the output limit or reasoning effort and retry.（基准无中文） |  |
| `new_ui_provider_err_gemini_step_incomplete` | Gemini output steps did not finish completely.（基准无中文） |  |
| `new_ui_provider_err_gemini_tool_call_incomplete` | Gemini tool call is missing an executable terminal state.（基准无中文） |  |
| `new_ui_provider_err_gemini_search_incomplete` | Gemini search step did not finish completely.（基准无中文） |  |
| `new_ui_provider_err_gemini_unsupported_output` | Gemini returned an unsupported output type.（基准无中文） |  |
| `new_ui_provider_err_gemini_stream_invalid` | Gemini streaming response format is invalid or exceeds capacity limit.（基准无中文） |  |
| `new_ui_provider_err_not_responses_api` | Current provider is not configured for the Responses API.（基准无中文） |  |
| `new_ui_provider_err_not_chat_completions_api` | Current provider is not configured for the Chat Completions API.（基准无中文） |  |
| `new_ui_provider_err_no_response_stream` | Model API did not return a response stream.（基准无中文） |  |
| `new_ui_provider_err_codex_terminal_status` | Codex terminal event is missing a valid status.（基准无中文） |  |
| `new_ui_provider_err_no_sse_chunk` | Model API did not return any SSE data chunks.（基准无中文） |  |
| `new_ui_provider_err_responses_no_terminal` | Responses SSE stream is missing a valid terminal event.（基准无中文） |  |
| `new_ui_provider_err_sse_ended_error` | Model API SSE ended with an error.（基准无中文） |  |
| `new_ui_provider_err_sse_not_ended` | Model API SSE stream did not end normally.（基准无中文） |  |
| `new_ui_provider_err_no_error_message` | No error message provided（基准无中文） |  |
| `new_ui_provider_err_sse_error_detail` | Model API SSE error%1$s: %2$s（基准无中文） | `%1$s`, `%2$s` |
| `new_ui_provider_err_responses_failed` | Responses API request failed: %1$s（基准无中文） | `%1$s` |
| `new_ui_provider_hosted_tool_web_search` | Web search（基准无中文） |  |
| `new_ui_provider_hosted_tool_file_search` | File search（基准无中文） |  |
| `new_ui_provider_hosted_tool_code_interpreter` | Code execution（基准无中文） |  |
| `new_ui_provider_hosted_tool_computer` | Computer use（基准无中文） |  |
| `new_ui_provider_hosted_tool_image_generation` | Image generation（基准无中文） |  |
| `new_ui_provider_hosted_tool_mcp` | MCP tool（基准无中文） |  |
| `new_ui_provider_err_anthropic_stream_not_ended` | Anthropic SSE stream did not end normally.（基准无中文） |  |
| `new_ui_provider_err_anthropic_block_not_ended` | Anthropic SSE content block did not end normally.（基准无中文） |  |
| `new_ui_provider_err_anthropic_missing_signature` | Anthropic SSE tool turn is missing a thinking signature.（基准无中文） |  |
| `new_ui_provider_err_anthropic_sse_error` | Anthropic SSE returned an error.（基准无中文） |  |
| `new_ui_provider_param_field` | field %1$s（基准无中文） | `%1$s` |
| `new_ui_provider_param_custom_field` | &lt;custom field&gt;（基准无中文） |  |
| `new_ui_provider_param_separator` | ;（基准无中文） |  |

## strings_runtime_trace.xml

### 字符串

| key | 基准原文 | 占位符 |
| --- | --- | --- |
| `new_ui_trace_arg_web_search` | Search the web（基准无中文） |  |
| `new_ui_trace_arg_run_command_android` | Run command · Android（基准无中文） |  |
| `new_ui_trace_arg_write_file` | Write file（基准无中文） |  |
| `new_ui_trace_arg_read_file` | Read file（基准无中文） |  |
| `new_ui_trace_arg_list_directory` | List directory（基准无中文） |  |
| `new_ui_trace_arg_edit_file` | Edit file（基准无中文） |  |
| `new_ui_trace_arg_stat_file` | Inspect file info（基准无中文） |  |
| `new_ui_trace_arg_glob_files` | Find files by path（基准无中文） |  |
| `new_ui_trace_arg_grep_files` | Search file contents（基准无中文） |  |
| `new_ui_trace_arg_inspect_app` | Inspect app（基准无中文） |  |
| `new_ui_trace_arg_input_text` | Input text（基准无中文） |  |
| `new_ui_trace_arg_append_text` | Append text（基准无中文） |  |
| `new_ui_trace_arg_replace_text` | Replace text（基准无中文） |  |
| `new_ui_trace_arg_paste_text` | Paste text（基准无中文） |  |
| `new_ui_trace_arg_clear_text` | Clear text（基准无中文） |  |
| `new_ui_trace_arg_submit` | Submit（基准无中文） |  |
| `new_ui_trace_arg_get_clipboard` | Read clipboard（基准无中文） |  |
| `new_ui_trace_arg_search_apps` | Search apps（基准无中文） |  |
| `new_ui_trace_arg_launch_app` | Open app（基准无中文） |  |
| `new_ui_trace_arg_present_to_user` | Present to main screen（基准无中文） |  |
| `new_ui_trace_arg_get_current_context` | Read time &amp; location（基准无中文） |  |
| `new_ui_trace_arg_observe_screen` | Observe screen（基准无中文） |  |
| `new_ui_trace_arg_with_screenshot` | With screenshot（基准无中文） |  |
| `new_ui_trace_arg_with_ui_tree` | With UI tree（基准无中文） |  |
| `new_ui_trace_arg_tap` | Tap screen（基准无中文） |  |
| `new_ui_trace_arg_long_press` | Long-press screen（基准无中文） |  |
| `new_ui_trace_arg_tap_area` | Tap area（基准无中文） |  |
| `new_ui_trace_arg_tap_element` | Tap element（基准无中文） |  |
| `new_ui_trace_arg_long_press_element` | Long-press element（基准无中文） |  |
| `new_ui_trace_arg_swipe` | Swipe screen（基准无中文） |  |
| `new_ui_trace_arg_scroll` | Scroll screen（基准无中文） |  |
| `new_ui_trace_arg_scroll_element` | Scroll element（基准无中文） |  |
| `new_ui_trace_arg_press_key` | Press key（基准无中文） |  |
| `new_ui_trace_arg_wait` | Wait（基准无中文） |  |
| `new_ui_trace_arg_wait_for_text` | Wait for text（基准无中文） |  |
| `new_ui_trace_arg_wait_for_package` | Wait for app（基准无中文） |  |
| `new_ui_trace_arg_open_system_panel` | Open system panel（基准无中文） |  |
| `new_ui_trace_arg_read_image` | View image（基准无中文） |  |
| `new_ui_trace_arg_edit_image` | Edit image（基准无中文） |  |
| `new_ui_trace_arg_generate_image` | Generate image（基准无中文） |  |
| `new_ui_trace_arg_image_count` | %1$s · %2$d images（基准无中文） | `%1$s`, `%2$d` |
| `new_ui_trace_arg_open_uri` | Open in external app（基准无中文） |  |
| `new_ui_trace_arg_browser_action` | Browser action（基准无中文） |  |
| `new_ui_trace_arg_fetch_url` | Read webpage（基准无中文） |  |
| `new_ui_trace_arg_fetch_continue` | Continue reading webpage（基准无中文） |  |
| `new_ui_trace_arg_terminal_async` | Background（基准无中文） |  |
| `new_ui_trace_arg_read_history` | Read conversation history（基准无中文） |  |
| `new_ui_trace_arg_memory_fallback` | Memory（基准无中文） |  |
| `new_ui_trace_arg_skills_list` | List skills（基准无中文） |  |
| `new_ui_trace_arg_skills_read` | Read skill（基准无中文） |  |
| `new_ui_trace_arg_skills_read_resource` | Read skill resource（基准无中文） |  |
| `new_ui_trace_arg_skills_list_curated` | Browse curated skills（基准无中文） |  |
| `new_ui_trace_arg_skills_inspect_github` | Inspect skill details（基准无中文） |  |
| `new_ui_trace_arg_skills_install_from_github` | Install skill（基准无中文） |  |
| `new_ui_trace_arg_search_notes` | Search notes（基准无中文） |  |
| `new_ui_trace_arg_search_system_memories` | Search system memories（基准无中文） |  |
| `new_ui_trace_arg_read_personal_item` | Read item details（基准无中文） |  |
| `new_ui_trace_arg_summarize_bills` | Summarize bills（基准无中文） |  |
| `new_ui_trace_arg_preparing` | Preparing（基准无中文） |  |
| `new_ui_trace_arg_subagent_save` | Save subagent（基准无中文） |  |
| `new_ui_trace_arg_subagent_delete` | Delete subagent（基准无中文） |  |
| `new_ui_trace_arg_subagent_get` | Read subagent（基准无中文） |  |
| `new_ui_trace_arg_subagent_list` | List subagents（基准无中文） |  |
| `new_ui_trace_arg_subagent_manage` | Manage subagent（基准无中文） |  |
| `new_ui_trace_unit_seconds_text` | %1$s s（基准无中文） | `%1$s` |
| `new_ui_trace_unit_ms` | %1$d ms（基准无中文） | `%1$d` |
| `new_ui_trace_redacted` | &lt;redacted&gt;（基准无中文） |  |
| `new_ui_trace_act_set_alarm` | Set alarm（基准无中文） |  |
| `new_ui_trace_act_set_timer` | Set timer（基准无中文） |  |
| `new_ui_trace_act_device_status` | Check device status（基准无中文） |  |
| `new_ui_trace_act_network_info` | Check network info（基准无中文） |  |
| `new_ui_trace_act_top_memory_apps` | Check top memory apps（基准无中文） |  |
| `new_ui_trace_act_top_storage_apps` | Check top storage apps（基准无中文） |  |
| `new_ui_trace_act_media_control` | Control media playback（基准无中文） |  |
| `new_ui_trace_act_set_volume` | Adjust volume（基准无中文） |  |
| `new_ui_trace_act_get_setting` | Read system setting（基准无中文） |  |
| `new_ui_trace_act_wifi_credentials` | Read Wi-Fi passwords（基准无中文） |  |
| `new_ui_trace_act_recent_notifications` | Read recent notifications（基准无中文） |  |
| `new_ui_trace_act_search_notification_history` | Search notification history（基准无中文） |  |
| `new_ui_trace_act_recent_app_activity` | Check recent app activity（基准无中文） |  |
| `new_ui_trace_act_app_usage_summary` | Check app usage summary（基准无中文） |  |
| `new_ui_trace_act_get_current_location` | Get current location（基准无中文） |  |
| `new_ui_trace_act_get_device_environment` | Check device environment（基准无中文） |  |
| `new_ui_trace_act_list_alarms` | List alarms（基准无中文） |  |
| `new_ui_trace_act_list_active_timers` | Check active timers（基准无中文） |  |
| `new_ui_trace_act_search_clipboard_history` | Search clipboard history（基准无中文） |  |
| `new_ui_trace_act_get_health_summary` | Check health summary（基准无中文） |  |
| `new_ui_trace_act_read_sms_code` | Read SMS verification code（基准无中文） |  |
| `new_ui_trace_act_get_logcat` | Read system logs（基准无中文） |  |
| `new_ui_trace_act_search_media` | Search media files（基准无中文） |  |
| `new_ui_trace_act_search_audio` | Search audio（基准无中文） |  |
| `new_ui_trace_act_search_recordings` | Search recordings（基准无中文） |  |
| `new_ui_trace_act_search_files` | Search files（基准无中文） |  |
| `new_ui_trace_act_search_calendar_events` | Search calendar events（基准无中文） |  |
| `new_ui_trace_act_search_contacts` | Search contacts（基准无中文） |  |
| `new_ui_trace_act_search_call_history` | Search call history（基准无中文） |  |
| `new_ui_trace_act_search_messages` | Search messages（基准无中文） |  |
| `new_ui_trace_act_search_downloads` | Search downloads（基准无中文） |  |
| `new_ui_trace_act_search_coloros_notes` | Search notes（基准无中文） |  |
| `new_ui_trace_act_search_coloros_recordings` | Search recorder（基准无中文） |  |
| `new_ui_trace_act_search_recording_summaries` | Search recording summaries（基准无中文） |  |
| `new_ui_trace_act_search_coloros_memories` | Search Breeno memories（基准无中文） |  |
| `new_ui_trace_act_search_saved_places` | Search saved places（基准无中文） |  |
| `new_ui_trace_act_search_personal_orders` | Search personal orders（基准无中文） |  |
| `new_ui_trace_act_search_qq_chat_images` | Search QQ chat images（基准无中文） |  |
| `new_ui_trace_act_search_wechat_chat_images` | Search WeChat chat images（基准无中文） |  |
| `new_ui_trace_act_set_setting` | Modify system setting（基准无中文） |  |
| `new_ui_trace_act_set_device_state` | Change device state（基准无中文） |  |
| `new_ui_trace_act_app_state_control` | Manage app state（基准无中文） |  |
| `new_ui_trace_browser_act_navigate` | Open webpage（基准无中文） |  |
| `new_ui_trace_browser_act_get_readable` | Extract article（基准无中文） |  |
| `new_ui_trace_browser_act_get_text` | Read text（基准无中文） |  |
| `new_ui_trace_browser_act_find_elements` | Find elements（基准无中文） |  |
| `new_ui_trace_browser_act_click` | Click webpage（基准无中文） |  |
| `new_ui_trace_browser_act_type` | Enter content（基准无中文） |  |
| `new_ui_trace_browser_act_scroll` | Scroll webpage（基准无中文） |  |
| `new_ui_trace_browser_act_screenshot` | Take webpage screenshot（基准无中文） |  |
| `new_ui_trace_browser_act_get_page_info` | Inspect webpage info（基准无中文） |  |
| `new_ui_trace_browser_act_go_back` | Go back（基准无中文） |  |
| `new_ui_trace_browser_act_go_forward` | Go forward（基准无中文） |  |
| `new_ui_trace_browser_act_reload` | Reload webpage（基准无中文） |  |
| `new_ui_trace_browser_act_wait_for_selector` | Wait for webpage element（基准无中文） |  |
| `new_ui_trace_browser_res_navigate` | Opened（基准无中文） |  |
| `new_ui_trace_browser_res_get_readable` | Article extracted（基准无中文） |  |
| `new_ui_trace_browser_res_get_text` | Text read（基准无中文） |  |
| `new_ui_trace_browser_res_find_elements` | Elements found（基准无中文） |  |
| `new_ui_trace_browser_res_click` | Webpage clicked（基准无中文） |  |
| `new_ui_trace_browser_res_type` | Content entered（基准无中文） |  |
| `new_ui_trace_browser_res_scroll` | Webpage scrolled（基准无中文） |  |
| `new_ui_trace_browser_res_screenshot` | Screenshot captured（基准无中文） |  |
| `new_ui_trace_browser_res_get_page_info` | Page info read（基准无中文） |  |
| `new_ui_trace_browser_res_go_back` | Went back（基准无中文） |  |
| `new_ui_trace_browser_res_go_forward` | Went forward（基准无中文） |  |
| `new_ui_trace_browser_res_reload` | Reloaded（基准无中文） |  |
| `new_ui_trace_browser_res_wait_for_selector` | Target element appeared（基准无中文） |  |
| `new_ui_trace_browser_title` | \"%1$s\"（基准无中文） | `%1$s` |
| `new_ui_trace_browser_approx_chars` | ~%1$s（基准无中文） | `%1$s` |
| `new_ui_trace_dir_up` | Up（基准无中文） |  |
| `new_ui_trace_dir_down` | Down（基准无中文） |  |
| `new_ui_trace_dir_left` | Left（基准无中文） |  |
| `new_ui_trace_dir_right` | Right（基准无中文） |  |
| `new_ui_trace_key_back` | Back（基准无中文） |  |
| `new_ui_trace_key_home` | Home（基准无中文） |  |
| `new_ui_trace_key_recents` | Recents（基准无中文） |  |
| `new_ui_trace_key_notifications` | Notifications（基准无中文） |  |
| `new_ui_trace_key_quick_settings` | Quick settings（基准无中文） |  |
| `new_ui_trace_key_power` | Power（基准无中文） |  |
| `new_ui_trace_key_volume_up` | Volume up（基准无中文） |  |
| `new_ui_trace_key_volume_down` | Volume down（基准无中文） |  |
| `new_ui_trace_key_mute` | Mute（基准无中文） |  |
| `new_ui_trace_terminal_default` | Terminal（基准无中文） |  |
| `new_ui_trace_terminal_job` | Async command（基准无中文） |  |
| `new_ui_trace_terminal_daemon` | Background service（基准无中文） |  |
| `new_ui_trace_terminal_job_start` | Start command（基准无中文） |  |
| `new_ui_trace_terminal_job_list` | Job list（基准无中文） |  |
| `new_ui_trace_terminal_job_read` | Read output（基准无中文） |  |
| `new_ui_trace_terminal_job_wait` | Wait to finish（基准无中文） |  |
| `new_ui_trace_terminal_job_stop` | Stop command（基准无中文） |  |
| `new_ui_trace_terminal_job_other` | Job action（基准无中文） |  |
| `new_ui_trace_terminal_daemon_start` | Start service（基准无中文） |  |
| `new_ui_trace_terminal_daemon_list` | Service list（基准无中文） |  |
| `new_ui_trace_terminal_daemon_logs` | View logs（基准无中文） |  |
| `new_ui_trace_terminal_daemon_stop` | Stop service（基准无中文） |  |
| `new_ui_trace_terminal_daemon_other` | Service action（基准无中文） |  |
| `new_ui_trace_terminal_act_check_root` | Check root access（基准无中文） |  |
| `new_ui_trace_terminal_act_open` | Create session（基准无中文） |  |
| `new_ui_trace_terminal_act_exec` | Run command（基准无中文） |  |
| `new_ui_trace_terminal_act_open_and_exec` | One-shot run（基准无中文） |  |
| `new_ui_trace_terminal_act_read_async` | Read background output（基准无中文） |  |
| `new_ui_trace_terminal_act_close` | Close terminal（基准无中文） |  |
| `new_ui_trace_terminal_act_daemon_start` | Start daemon（基准无中文） |  |
| `new_ui_trace_terminal_act_daemon_list` | Daemon list（基准无中文） |  |
| `new_ui_trace_terminal_act_daemon_logs` | View daemon logs（基准无中文） |  |
| `new_ui_trace_terminal_act_daemon_stop` | Stop daemon（基准无中文） |  |
| `new_ui_trace_terminal_act_other` | Terminal action（基准无中文） |  |
| `new_ui_trace_res_unconfirmed` | Action submitted; result unconfirmed（基准无中文） |  |
| `new_ui_trace_res_browser_done` | Browser action completed（基准无中文） |  |
| `new_ui_trace_res_image_gen_done` | Image generation completed（基准无中文） |  |
| `new_ui_trace_res_done` | Done（基准无中文） |  |
| `new_ui_trace_res_failed` | Failed（基准无中文） |  |
| `new_ui_trace_res_saved` | Saved（基准无中文） |  |
| `new_ui_trace_res_deleted` | Deleted（基准无中文） |  |
| `new_ui_trace_res_opened` | Opened（基准无中文） |  |
| `new_ui_trace_res_presented` | Presented to main screen（基准无中文） |  |
| `new_ui_trace_res_history_read` | History page read（基准无中文） |  |
| `new_ui_trace_res_screen_captured` | Screen captured（基准无中文） |  |
| `new_ui_trace_res_ui_captured` | Current screen inspected（基准无中文） |  |
| `new_ui_trace_res_tapped` | Tapped（基准无中文） |  |
| `new_ui_trace_res_long_pressed` | Long-pressed（基准无中文） |  |
| `new_ui_trace_res_swiped` | Swiped（基准无中文） |  |
| `new_ui_trace_res_scrolled` | Scrolled（基准无中文） |  |
| `new_ui_trace_res_text_entered` | Text entered（基准无中文） |  |
| `new_ui_trace_res_text_cleared` | Text cleared（基准无中文） |  |
| `new_ui_trace_res_key_pressed` | Key pressed（基准无中文） |  |
| `new_ui_trace_res_wait_done` | Wait completed（基准无中文） |  |
| `new_ui_trace_res_text_appeared` | Target text appeared（基准无中文） |  |
| `new_ui_trace_res_app_ready` | App is ready（基准无中文） |  |
| `new_ui_trace_res_app_inspected` | App info retrieved（基准无中文） |  |
| `new_ui_trace_res_clipboard_read` | Clipboard read（基准无中文） |  |
| `new_ui_trace_res_clipboard_copied` | Copied to clipboard（基准无中文） |  |
| `new_ui_trace_res_web_search_failed` | Web search failed（基准无中文） |  |
| `new_ui_trace_res_web_fetch_failed` | Webpage fetch failed（基准无中文） |  |
| `new_ui_trace_res_no_results` | No relevant results found（基准无中文） |  |
| `new_ui_trace_res_read_prefix` | Read first %1$s（基准无中文） | `%1$s` |
| `new_ui_trace_res_read_amount` | Read %1$s（基准无中文） | `%1$s` |
| `new_ui_trace_res_available_next_turn` | Available next turn（基准无中文） |  |
| `new_ui_trace_res_executed_unconfirmed` | Executed; result unconfirmed（基准无中文） |  |
| `new_ui_trace_res_no_matches` | No matches found（基准无中文） |  |
| `new_ui_trace_res_no_entries` | No items（基准无中文） |  |
| `new_ui_trace_res_no_matching_apps` | No matching apps found（基准无中文） |  |
| `new_ui_trace_res_has_more` | More available（基准无中文） |  |
| `new_ui_trace_res_partial_scope` | Limited scope（基准无中文） |  |
| `new_ui_trace_res_truncated` | Truncated（基准无中文） |  |
| `new_ui_trace_res_launch_unconfirmed` | Launch requested; unconfirmed（基准无中文） |  |
| `new_ui_trace_res_virtual_display` | Virtual display（基准无中文） |  |
| `new_ui_trace_res_terminal_timeout` | Failed · Timed out（基准无中文） |  |
| `new_ui_trace_res_terminal_done` | Completed（基准无中文） |  |
| `new_ui_trace_res_terminal_exit_code` | Failed · Exit code %1$d（基准无中文） | `%1$d` |
| `new_ui_trace_list_separator` | ,（基准无中文） |  |
| `new_ui_trace_list_with_more` | %1$s, etc.（基准无中文） | `%1$s` |
| `new_ui_trace_char_count_large_unit` | k（基准无中文） |  |
| `new_ui_trace_char_count_thousands` | %1$sk chars（基准无中文） | `%1$s` |
| `new_ui_trace_char_count_ten_thousands` | %1$s0k chars（基准无中文） | `%1$s` |
| `new_ui_trace_dev_env_read` | Device environment read（基准无中文） |  |
| `new_ui_trace_dev_usage_read` | App usage summary read（基准无中文） |  |
| `new_ui_trace_dev_activity_read` | Recent app activity read（基准无中文） |  |
| `new_ui_trace_dev_flashlight` | Flashlight（基准无中文） |  |
| `new_ui_trace_dev_hotspot` | Personal hotspot（基准无中文） |  |
| `new_ui_trace_dev_sound_mode` | Sound mode（基准无中文） |  |
| `new_ui_trace_dev_dnd` | Do Not Disturb（基准无中文） |  |
| `new_ui_trace_dev_brightness` | Brightness（基准无中文） |  |
| `new_ui_trace_dev_screen_timeout` | Screen timeout（基准无中文） |  |
| `new_ui_trace_dev_kv` | %1$s: %2$s（基准无中文） | `%1$s`, `%2$s` |
| `new_ui_trace_dev_loc_perm` | Location permission required（基准无中文） |  |
| `new_ui_trace_dev_loc_bg_perm` | Background location permission required（基准无中文） |  |
| `new_ui_trace_dev_loc_disabled` | System location is off（基准无中文） |  |
| `new_ui_trace_dev_loc_none` | No recent location（基准无中文） |  |
| `new_ui_trace_dev_loc_unavailable` | Location unavailable（基准无中文） |  |
| `new_ui_trace_dev_recent_location` | Recent location: %1$s, %2$s（基准无中文） | `%1$s`, `%2$s` |
| `new_ui_trace_dev_recent_location_age` | Recent location: %1$s, %2$s (%3$s)（基准无中文） | `%1$s`, `%2$s`, `%3$s` |
| `new_ui_trace_dev_vol_media` | Media volume（基准无中文） |  |
| `new_ui_trace_dev_vol_alarm` | Alarm volume（基准无中文） |  |
| `new_ui_trace_dev_vol_ring` | Ring volume（基准无中文） |  |
| `new_ui_trace_dev_vol_notification` | Notification volume（基准无中文） |  |
| `new_ui_trace_dev_vol_call` | Call volume（基准无中文） |  |
| `new_ui_trace_dev_vol_system` | System volume（基准无中文） |  |
| `new_ui_trace_dev_vol_level` | Level %1$d（基准无中文） | `%1$d` |
| `new_ui_trace_dev_unit_min` | %1$s min（基准无中文） | `%1$s` |
| `new_ui_trace_dev_unit_sec` | %1$s s（基准无中文） | `%1$s` |
| `new_ui_trace_dev_app_kept_stopped` | App: Already stopped（基准无中文） |  |
| `new_ui_trace_dev_app_kept_stopped_pkg` | App %1$s: Already stopped（基准无中文） | `%1$s` |
| `new_ui_trace_dev_app_stopped` | Stopped app（基准无中文） |  |
| `new_ui_trace_dev_app_stopped_pkg` | Stopped app %1$s（基准无中文） | `%1$s` |
| `new_ui_trace_dev_app_not_stopped` | App: Not stopped（基准无中文） |  |
| `new_ui_trace_dev_app_not_stopped_pkg` | App %1$s: Not stopped（基准无中文） | `%1$s` |
| `new_ui_trace_dev_app_kept_frozen` | App: Already frozen（基准无中文） |  |
| `new_ui_trace_dev_app_kept_frozen_pkg` | App %1$s: Already frozen（基准无中文） | `%1$s` |
| `new_ui_trace_dev_app_frozen` | Froze app（基准无中文） |  |
| `new_ui_trace_dev_app_frozen_pkg` | Froze app %1$s（基准无中文） | `%1$s` |
| `new_ui_trace_dev_app_kept_enabled` | App: Remained enabled（基准无中文） |  |
| `new_ui_trace_dev_app_kept_enabled_pkg` | App %1$s: Remained enabled（基准无中文） | `%1$s` |
| `new_ui_trace_dev_app_unfrozen` | Unfroze app（基准无中文） |  |
| `new_ui_trace_dev_app_unfrozen_pkg` | Unfroze app %1$s（基准无中文） | `%1$s` |
| `new_ui_trace_dev_setting_unchanged` | System setting unchanged（基准无中文） |  |
| `new_ui_trace_dev_setting_changed` | System setting updated（基准无中文） |  |
| `new_ui_trace_dev_media_play` | Sent play command（基准无中文） |  |
| `new_ui_trace_dev_media_pause` | Sent pause command（基准无中文） |  |
| `new_ui_trace_dev_media_play_pause` | Sent play/pause toggle（基准无中文） |  |
| `new_ui_trace_dev_media_next` | Sent next track command（基准无中文） |  |
| `new_ui_trace_dev_media_previous` | Sent previous track command（基准无中文） |  |
| `new_ui_trace_dev_media_stop` | Sent stop playback command（基准无中文） |  |
| `new_ui_trace_dev_net_cellular` | Cellular（基准无中文） |  |
| `new_ui_trace_dev_net_ethernet` | Ethernet（基准无中文） |  |
| `new_ui_trace_dev_net_generic` | Network（基准无中文） |  |
| `new_ui_trace_dev_net_disconnected` | Network: Disconnected（基准无中文） |  |
| `new_ui_trace_dev_net_connected` | %1$s: Connected to internet（基准无中文） | `%1$s` |
| `new_ui_trace_dev_net_unvalidated` | %1$s: Connected (internet unvalidated)（基准无中文） | `%1$s` |
| `new_ui_trace_dev_battery_charging` | Battery %1$d%% · Charging（基准无中文） | `%1$d` |
| `new_ui_trace_dev_battery_discharging` | Battery %1$d%% · Not charging（基准无中文） | `%1$d` |
| `new_ui_trace_dev_change_arrow` | %1$s: %2$s → %3$s（基准无中文） | `%1$s`, `%2$s`, `%3$s` |
| `new_ui_trace_dev_change_kept` | %1$s: Unchanged (%2$s)（基准无中文） | `%1$s`, `%2$s` |
| `new_ui_trace_dev_change_kept_num` | %1$s: Unchanged (%2$s)（基准无中文） | `%1$s`, `%2$s` |
| `new_ui_trace_dev_change_bool_set` | %1$s: %2$s（基准无中文） | `%1$s`, `%2$s` |
| `new_ui_trace_dev_change_set` | %1$s: Set to %2$s（基准无中文） | `%1$s`, `%2$s` |
| `new_ui_trace_dev_change_set_num` | %1$s: Set to %2$s（基准无中文） | `%1$s`, `%2$s` |
| `new_ui_trace_dev_state_on` | On（基准无中文） |  |
| `new_ui_trace_dev_state_off` | Off（基准无中文） |  |
| `new_ui_trace_dev_label_bluetooth` | Bluetooth（基准无中文） |  |
| `new_ui_trace_dev_label_mobile_data` | Mobile data（基准无中文） |  |
| `new_ui_trace_dev_label_airplane_mode` | Airplane mode（基准无中文） |  |
| `new_ui_trace_dev_label_location` | Location（基准无中文） |  |
| `new_ui_trace_dev_label_battery_saver` | Battery saver（基准无中文） |  |
| `new_ui_trace_dev_label_auto_rotate` | Auto-rotate（基准无中文） |  |
| `new_ui_trace_dev_label_auto_brightness` | Auto-brightness（基准无中文） |  |
| `new_ui_trace_dev_label_dark_mode` | Dark mode（基准无中文） |  |
| `new_ui_trace_dev_label_night_light` | Night light（基准无中文） |  |
| `new_ui_trace_dev_sound_silent` | Silent（基准无中文） |  |
| `new_ui_trace_dev_sound_vibrate` | Vibrate（基准无中文） |  |
| `new_ui_trace_dev_sound_normal` | Normal（基准无中文） |  |
| `new_ui_trace_dev_dnd_priority` | Priority only（基准无中文） |  |
| `new_ui_trace_dev_dnd_silent` | Total silence（基准无中文） |  |
| `new_ui_trace_dev_dnd_alarms` | Alarms only（基准无中文） |  |
| `new_ui_trace_file_dir_empty` | Directory is empty（基准无中文） |  |
| `new_ui_trace_file_no_files` | No matching files found（基准无中文） |  |
| `new_ui_trace_file_appended` | Appended %1$s（基准无中文） | `%1$s` |
| `new_ui_trace_file_written` | Wrote %1$s（基准无中文） | `%1$s` |
| `new_ui_trace_file_line_not_reached_more` | Target line not reached yet · Can continue reading（基准无中文） |  |
| `new_ui_trace_file_line_not_reached_eof` | Target line not reached · End of file（基准无中文） |  |
| `new_ui_trace_file_line_not_reached` | Target line not reached yet（基准无中文） |  |
| `new_ui_trace_file_read` | Read %1$s（基准无中文） | `%1$s` |
| `new_ui_trace_file_kind_file_size` | File · %1$s（基准无中文） | `%1$s` |
| `new_ui_trace_file_kind_dir` | Directory（基准无中文） |  |
| `new_ui_trace_file_kind_symlink` | Symbolic link（基准无中文） |  |
| `new_ui_trace_file_kind_other` | Other file type（基准无中文） |  |
| `new_ui_trace_file_scan_limited` | Scan scope limited（基准无中文） |  |
| `new_ui_trace_personal_arg_search_memory` | Search memory（基准无中文） |  |
| `new_ui_trace_personal_arg_read_memory` | Read memory（基准无中文） |  |
| `new_ui_trace_personal_arg_append_memory` | Append memory（基准无中文） |  |
| `new_ui_trace_personal_arg_clear_memory` | Clear memory（基准无中文） |  |
| `new_ui_trace_personal_arg_update_memory` | Update memory（基准无中文） |  |
| `new_ui_trace_personal_arg_search_story_memory` | Search story memory（基准无中文） |  |
| `new_ui_trace_personal_arg_read_story_memory` | Read story memory（基准无中文） |  |
| `new_ui_trace_personal_arg_append_story_memory` | Append story memory（基准无中文） |  |
| `new_ui_trace_personal_arg_clear_story_memory` | Clear story memory（基准无中文） |  |
| `new_ui_trace_personal_arg_update_story_memory` | Update story memory（基准无中文） |  |
| `new_ui_trace_personal_sms_code_read` | Verification code read（基准无中文） |  |
| `new_ui_trace_personal_sms_code_empty` | No recent verification code found（基准无中文） |  |
| `new_ui_trace_personal_item_read` | Details read（基准无中文） |  |
| `new_ui_trace_personal_bills_summarized` | Bills summarized（基准无中文） |  |
| `new_ui_trace_personal_memory_empty` | No related memories found（基准无中文） |  |
| `new_ui_trace_personal_memory_read_prefix` | Read first part of memory（基准无中文） |  |
| `new_ui_trace_personal_memory_read` | Memory read（基准无中文） |  |
| `new_ui_trace_personal_story_empty` | No related story memories found（基准无中文） |  |
| `new_ui_trace_personal_story_read_prefix` | Read first part of story memory（基准无中文） |  |
| `new_ui_trace_personal_story_read` | Story memory read（基准无中文） |  |
| `new_ui_trace_personal_memory_cleared` | Memory cleared（基准无中文） |  |
| `new_ui_trace_personal_memory_saved` | Memory saved（基准无中文） |  |
| `new_ui_trace_personal_memory_updated` | Memory updated（基准无中文） |  |
| `new_ui_trace_personal_story_cleared` | Story memory cleared（基准无中文） |  |
| `new_ui_trace_personal_story_saved` | Story memory saved（基准无中文） |  |
| `new_ui_trace_personal_story_updated` | Story memory updated（基准无中文） |  |
| `new_ui_trace_personal_empty_system_memories` | No related system memories found（基准无中文） |  |
| `new_ui_trace_personal_empty_notes` | No related notes found（基准无中文） |  |
| `new_ui_trace_personal_empty_calendar_events` | No related calendar events found（基准无中文） |  |
| `new_ui_trace_personal_empty_contacts` | No matching contacts found（基准无中文） |  |
| `new_ui_trace_personal_empty_messages` | No related messages found（基准无中文） |  |
| `new_ui_trace_personal_empty_call_history` | No call records found（基准无中文） |  |
| `new_ui_trace_personal_empty_saved_places` | No related places found（基准无中文） |  |
| `new_ui_trace_personal_empty_personal_orders` | No related orders found（基准无中文） |  |
| `new_ui_trace_personal_empty_bills` | No bill records found（基准无中文） |  |
| `new_ui_trace_personal_empty_todos` | No to-dos found（基准无中文） |  |
| `new_ui_trace_personal_empty_flights` | No flight itineraries found（基准无中文） |  |
| `new_ui_trace_personal_empty_hotels` | No booking records found（基准无中文） |  |
| `new_ui_trace_personal_empty_trains` | No train itineraries found（基准无中文） |  |
| `new_ui_trace_personal_empty_daily_events` | No life events found（基准无中文） |  |
| `new_ui_trace_personal_empty_memory_collections` | No memory collections found（基准无中文） |  |
| `new_ui_trace_personal_empty_recordings` | No recordings found（基准无中文） |  |
| `new_ui_trace_personal_empty_recording_summaries` | No recording summaries found（基准无中文） |  |
| `new_ui_trace_personal_empty_notifications` | No notifications found（基准无中文） |  |
| `new_ui_trace_personal_empty_clipboard` | No clipboard entries found（基准无中文） |  |
| `new_ui_trace_personal_empty_downloads` | No downloads found（基准无中文） |  |
| `new_ui_trace_personal_empty_media` | No related media files found（基准无中文） |  |
| `new_ui_trace_personal_empty_audio` | No related audio files found（基准无中文） |  |
| `new_ui_trace_personal_empty_files` | No related files found（基准无中文） |  |
| `new_ui_trace_personal_empty_chat_images` | No chat images found（基准无中文） |  |
| `new_ui_trace_phone_note_read` | Note read（基准无中文） |  |
| `new_ui_trace_phone_event_read` | Calendar event read（基准无中文） |  |
| `new_ui_trace_phone_alarm_submitted` | Alarm request submitted（基准无中文） |  |
| `new_ui_trace_phone_timer_submitted` | Timer request submitted（基准无中文） |  |
| `new_ui_trace_phone_alarm_created` | Alarm created（基准无中文） |  |
| `new_ui_trace_phone_timer_set` | Timer set（基准无中文） |  |
| `new_ui_trace_phone_alarm_deleted` | Alarm deleted（基准无中文） |  |
| `new_ui_trace_phone_event_created` | Calendar event created（基准无中文） |  |
| `new_ui_trace_phone_event_deleted` | Calendar event deleted（基准无中文） |  |
| `new_ui_trace_phone_note_created` | Note created（基准无中文） |  |
| `new_ui_trace_phone_note_recycled` | Note moved to trash（基准无中文） |  |
| `new_ui_trace_phone_calendars_empty` | No writable calendars found（基准无中文） |  |
| `new_ui_trace_phone_alarms_empty` | No alarms（基准无中文） |  |
| `new_ui_trace_phone_timers_empty` | No active timers（基准无中文） |  |
| `new_ui_trace_phone_alarm_unchanged` | Alarm time unchanged · %1$s（基准无中文） | `%1$s` |
| `new_ui_trace_phone_alarm_changed` | Alarm time: %1$s → %2$s（基准无中文） | `%1$s`, `%2$s` |
| `new_ui_trace_phone_alarm_updated` | Alarm time updated（基准无中文） |  |
| `new_ui_trace_phone_alarm_disabled_suffix` | Disabled（基准无中文） |  |
| `new_ui_trace_phone_alarm_kept_on` | Alarm remained on（基准无中文） |  |
| `new_ui_trace_phone_alarm_kept_off` | Alarm remained off（基准无中文） |  |
| `new_ui_trace_phone_alarm_turned_on` | Alarm turned on（基准无中文） |  |
| `new_ui_trace_phone_alarm_turned_off` | Alarm turned off（基准无中文） |  |
| `new_ui_trace_phone_event_updated` | Calendar event updated（基准无中文） |  |
| `new_ui_trace_phone_event_unchanged` | Calendar event unchanged（基准无中文） |  |
| `new_ui_trace_phone_field_title` | Title（基准无中文） |  |
| `new_ui_trace_phone_field_time` | Time（基准无中文） |  |
| `new_ui_trace_phone_field_location` | Location（基准无中文） |  |
| `new_ui_trace_phone_field_description` | Description（基准无中文） |  |
| `new_ui_trace_phone_field_reminders` | Reminders（基准无中文） |  |
| `new_ui_tool_cat_get_flashlight_title` | Flashlight status（基准无中文） |  |
| `new_ui_tool_cat_get_flashlight_desc` | Check the current flashlight state and whether the camera is using it.（基准无中文） |  |
| `new_ui_tool_cat_set_flashlight_title` | Set flashlight（基准无中文） |  |
| `new_ui_tool_cat_set_flashlight_desc` | Turn the flashlight on or off and verify via system callback; skips toggling if already in the target state.（基准无中文） |  |
| `new_ui_tool_cat_get_device_state_title` | Query system toggle（基准无中文） |  |
| `new_ui_tool_cat_get_device_state_desc` | Query a specified system toggle without using the GUI.（基准无中文） |  |
| `new_ui_tool_cat_get_display_state_title` | Display status（基准无中文） |  |
| `new_ui_tool_cat_get_display_state_desc` | Query brightness, auto-brightness, rotation, and screen timeout.（基准无中文） |  |
| `new_ui_tool_cat_set_brightness_title` | Set brightness（基准无中文） |  |
| `new_ui_tool_cat_set_brightness_desc` | Set brightness by system slider percentage and verify by readback; fails clearly if no reliable percentage API is available.（基准无中文） |  |
| `new_ui_tool_cat_set_screen_timeout_title` | Set screen timeout（基准无中文） |  |
| `new_ui_tool_cat_set_screen_timeout_desc` | Set the auto screen-off timeout in seconds and verify by readback.（基准无中文） |  |
| `new_ui_tool_cat_get_sound_state_title` | Sound status（基准无中文） |  |
| `new_ui_tool_cat_get_sound_state_desc` | Read volume levels, ringer mode, and Do Not Disturb status.（基准无中文） |  |
| `new_ui_tool_cat_set_sound_mode_title` | Set sound mode（基准无中文） |  |
| `new_ui_tool_cat_set_sound_mode_desc` | Set normal, silent, or vibrate mode and verify; non-root usage may require Do Not Disturb access.（基准无中文） |  |
| `new_ui_tool_cat_set_do_not_disturb_title` | Set Do Not Disturb（基准无中文） |  |
| `new_ui_tool_cat_set_do_not_disturb_desc` | Set the Do Not Disturb policy directly and verify by readback.（基准无中文） |  |
| `new_ui_tool_cat_get_hotspot_title` | Hotspot status（基准无中文） |  |
| `new_ui_tool_cat_get_hotspot_desc` | Check whether the personal hotspot is enabled; requires a compatible system API.（基准无中文） |  |
| `new_ui_tool_cat_set_hotspot_title` | Set personal hotspot（基准无中文） |  |
| `new_ui_tool_cat_set_hotspot_desc` | Turn tethering on or off using the existing hotspot configuration without changing its name or password.（基准无中文） |  |
| `new_ui_tool_cat_list_calendars_title` | Writable calendars（基准无中文） |  |
| `new_ui_tool_cat_list_calendars_desc` | List writable calendar IDs and names for the current user.（基准无中文） |  |
| `new_ui_tool_cat_read_calendar_event_title` | Calendar event details（基准无中文） |  |
| `new_ui_tool_cat_read_calendar_event_desc` | Read live calendar event details and reminders by original event_id.（基准无中文） |  |
| `new_ui_tool_cat_create_calendar_event_title` | Create calendar event（基准无中文） |  |
| `new_ui_tool_cat_create_calendar_event_desc` | Create a calendar event with reminders directly and verify by readback.（基准无中文） |  |
| `new_ui_tool_cat_create_calendar_events_title` | Batch create events（基准无中文） |  |
| `new_ui_tool_cat_create_calendar_events_desc` | Create up to 30 calendar events and reminders in the same calendar in one transaction and verify each.（基准无中文） |  |
| `new_ui_tool_cat_update_calendar_event_title` | Update calendar event（基准无中文） |  |
| `new_ui_tool_cat_update_calendar_event_desc` | Modify calendar event fields and reminders by original event_id and verify by readback.（基准无中文） |  |
| `new_ui_tool_cat_delete_calendar_event_title` | Delete calendar event（基准无中文） |  |
| `new_ui_tool_cat_delete_calendar_event_desc` | Delete an event by exact original event_id.（基准无中文） |  |
| `new_ui_tool_cat_update_alarm_time_title` | Update alarm time（基准无中文） |  |
| `new_ui_tool_cat_update_alarm_time_desc` | Update an alarm\'s hour and minute by alarm_id while preserving its enabled state, then verify.（基准无中文） |  |
| `new_ui_tool_cat_set_alarm_enabled_title` | Toggle alarm（基准无中文） |  |
| `new_ui_tool_cat_set_alarm_enabled_desc` | Enable or disable an exact alarm_id and verify by readback.（基准无中文） |  |
| `new_ui_tool_cat_delete_alarm_title` | Delete alarm（基准无中文） |  |
| `new_ui_tool_cat_delete_alarm_desc` | Delete an exact alarm_id and verify.（基准无中文） |  |
| `new_ui_tool_cat_create_note_title` | Create note（基准无中文） |  |
| `new_ui_tool_cat_create_note_desc` | Create a system note directly, resolve its UUID, and verify by readback.（基准无中文） |  |
| `new_ui_tool_cat_read_note_title` | Note details（基准无中文） |  |
| `new_ui_tool_cat_read_note_desc` | Read note content by original note_id UUID.（基准无中文） |  |
| `new_ui_tool_cat_delete_note_title` | Recycle note（基准无中文） |  |
| `new_ui_tool_cat_delete_note_desc` | Move a note to the trash by original note_id UUID and verify, without permanent deletion.（基准无中文） |  |
| `new_ui_tool_cat_search_bills_title` | Search bills（基准无中文） |  |
| `new_ui_tool_cat_search_bills_desc` | Find bill records by merchant, content, and time.（基准无中文） |  |
| `new_ui_tool_cat_search_todos_title` | Search to-do leads（基准无中文） |  |
| `new_ui_tool_cat_search_todos_desc` | Search system-extracted to-do leads from personal data; undated entries cannot match time filters.（基准无中文） |  |
| `new_ui_tool_cat_search_calendar_todos_title` | Search calendar to-dos（基准无中文） |  |
| `new_ui_tool_cat_search_calendar_todos_desc` | Search calendar to-dos and their scheduled times.（基准无中文） |  |
| `new_ui_tool_cat_search_memory_collections_title` | Search memory collections（基准无中文） |  |
| `new_ui_tool_cat_search_memory_collections_desc` | Find saved memory collections (does not support time filtering).（基准无中文） |  |
| `new_ui_tool_cat_search_daily_events_title` | Search life events（基准无中文） |  |
| `new_ui_tool_cat_search_daily_events_desc` | Find system-recorded or inferred life events without treating inferences as confirmed facts.（基准无中文） |  |
| `new_ui_tool_cat_search_flights_title` | Search flights（基准无中文） |  |
| `new_ui_tool_cat_search_flights_desc` | Search flight itineraries by flight number, airport, and scheduled departure time.（基准无中文） |  |
| `new_ui_tool_cat_search_hotels_title` | Search hotel bookings（基准无中文） |  |
| `new_ui_tool_cat_search_hotels_desc` | Search bookings by hotel, address, order, and check-in time.（基准无中文） |  |
| `new_ui_tool_cat_search_trains_title` | Search train trips（基准无中文） |  |
| `new_ui_tool_cat_search_trains_desc` | Search train itineraries by train number, station, and departure time.（基准无中文） |  |
| `new_ui_loop_err_reply_rewrite_tool_call` | The model requested a tool while rewriting the reply. Stopped; the original reply is unchanged.（基准无中文） |  |
| `new_ui_loop_err_reply_rewrite_incomplete` | The model did not return a complete rewritten reply; the original reply is unchanged.（基准无中文） |  |
| `new_ui_loop_err_empty_response` | Model API returned an empty response on round %1$d（基准无中文） | `%1$d` |
| `new_ui_loop_err_empty_response_reason` | Model API returned an empty response on round %1$d: %2$s（基准无中文） | `%1$d`, `%2$s` |
| `new_ui_loop_err_content_filter` | The model provider blocked this reply and discarded incomplete output. Edit or delete the triggering request and retry, or switch models.（基准无中文） |  |
| `new_ui_loop_err_content_filter_detail` | The model provider blocked this reply and discarded incomplete output. Provider note: %1$s Edit or delete the triggering request and retry, or switch models.（基准无中文） | `%1$s` |
| `new_ui_loop_err_output_limit` | Model output limit was exhausted without generating text. Check the output limit or lower reasoning effort.（基准无中文） |  |
| `new_ui_loop_err_empty_model_response` | The model returned neither text nor tool calls. Check the provider status.（基准无中文） |  |
| `new_ui_model_err_base_url_required` | Please configure an API URL first（基准无中文） |  |
| `new_ui_model_err_api_key_required` | Please configure an API key first（基准无中文） |  |
| `new_ui_model_err_oauth_provider_required` | Account sign-in is missing a provider ID; please select a provider again（基准无中文） |  |
| `new_ui_model_err_oauth_api_key_forbidden` | Account sign-in configuration cannot include an API key（基准无中文） |  |
| `new_ui_model_err_auth_mode_unsupported` | Unsupported provider authentication mode（基准无中文） |  |
| `new_ui_model_err_model_required` | Please configure a model name first（基准无中文） |  |
| `new_ui_model_err_mandatory_thinking` | This model requires reasoning; Off or disabling reasoning is not allowed（基准无中文） |  |
| `new_ui_model_err_extra_body_invalid` | Invalid extra request body JSON: %1$s（基准无中文） | `%1$s` |
| `new_ui_model_err_context_overflow` | Model context exceeded the capacity limit.（基准无中文） |  |
| `new_ui_model_err_http_400_details` | Invalid model request parameters (HTTP 400; %1$s). Check the model configuration.（基准无中文） | `%1$s` |
| `new_ui_model_err_http_quota` | Model API quota or billing limit reached (HTTP %1$d). Check your provider account.（基准无中文） | `%1$d` |
| `new_ui_model_err_http_400` | Invalid model request parameters (HTTP 400). Check the model configuration.（基准无中文） |  |
| `new_ui_model_err_http_401` | Model API authentication failed (HTTP 401). Check your API key.（基准无中文） |  |
| `new_ui_model_err_http_403` | Model API access denied (HTTP 403). Check your account and model permissions.（基准无中文） |  |
| `new_ui_model_err_http_404` | Model API endpoint or model not found (HTTP 404). Check the API URL and model name.（基准无中文） |  |
| `new_ui_model_err_http_429` | Model API is temporarily rate-limited (HTTP 429).（基准无中文） |  |
| `new_ui_model_err_http_other` | Model API returned HTTP %1$d（基准无中文） | `%1$d` |
| `new_ui_model_err_timeout` | Model request timed out (connection/write timeout, or response wait exceeded %1$d min).（基准无中文） | `%1$d` |
| `new_ui_model_err_connection_failed` | Model connection was interrupted or could not be established. Check your network and provider status.（基准无中文） |  |
| `new_ui_model_err_auth_failed` | Model API authentication failed. Check your API key.（基准无中文） |  |
| `new_ui_compactor_err_no_complete_batch` | No complete history batch is available to compact safely.（基准无中文） |  |
| `new_ui_compactor_err_no_history` | No history content is available to compact.（基准无中文） |  |
| `new_ui_compactor_err_no_reduction` | The summary did not reduce context size; the original context was kept.（基准无中文） |  |
| `new_ui_summarizer_err_invalid_summary` | The model did not return a complete, bounded summary; the original context was kept.（基准无中文） |  |
| `new_ui_summarizer_err_tool_call` | The model attempted to call a tool while summarizing; the original context was kept.（基准无中文） |  |
| `new_ui_runtime_err_stopped` | Stopped（基准无中文） |  |
| `new_ui_runtime_err_service_stopped` | Agent Runtime service has stopped（基准无中文） |  |
| `new_ui_runtime_err_missing_body` | Agent Runtime request is missing its payload（基准无中文） |  |
| `new_ui_runtime_err_invalid_format` | Invalid Agent Runtime request format（基准无中文） |  |
| `new_ui_runtime_err_missing_input` | Agent Runtime request is missing runId or user input（基准无中文） |  |
| `new_ui_runtime_err_full_result_unavailable` | Full run result is unavailable（基准无中文） |  |
| `new_ui_runtime_err_read_image_failed` | Agent Runtime could not read the image（基准无中文） |  |
| `new_ui_runtime_err_no_model_configured` | Please configure an available model in Baicodex first（基准无中文） |  |
| `new_ui_runtime_err_prepare_failed` | Agent Runtime could not prepare the request（基准无中文） |  |
| `new_ui_runtime_err_finished_recover` | Task has finished; please restore the full result（基准无中文） |  |
| `new_ui_runtime_err_fgs_start_failed` | Unable to start the background execution service; return to Baicodex and try again（基准无中文） |  |
| `new_ui_runtime_err_result_transfer_failed` | Failed to transfer the full result. Saved history was not deleted; reopen the conversation to restore.（基准无中文） |  |
| `new_ui_runtime_detail_gui_paused` | Device control paused（基准无中文） |  |
| `new_ui_runtime_err_rewrite_roleplay_only` | Only character conversations can rewrite character replies（基准无中文） |  |
| `new_ui_runtime_err_rewrite_target_missing` | Missing a valid target reply to rewrite（基准无中文） |  |
| `new_ui_runtime_err_rewrite_target_not_found` | The target reply does not exist or does not belong to the current conversation（基准无中文） |  |
| `new_ui_runtime_err_bind_failed` | Failed to bind to Agent Runtime service（基准无中文） |  |
| `new_ui_runtime_err_disconnected` | Connection to Agent Runtime service was lost（基准无中文） |  |
| `new_ui_runtime_err_no_result` | Agent Runtime did not return a result（基准无中文） |  |
| `new_ui_runtime_err_wait_interrupted` | Waiting for Agent Runtime was interrupted（基准无中文） |  |
| `new_ui_runtime_err_send_failed` | Failed to send request to Agent Runtime (%1$s)（基准无中文） | `%1$s` |
| `new_ui_runtime_err_image_max_count` | Up to %1$d images are supported at once（基准无中文） | `%1$d` |
| `new_ui_runtime_err_image_cache_create` | Unable to create image transfer cache（基准无中文） |  |
| `new_ui_runtime_err_image_remote_url_long` | Remote image URL is too long（基准无中文） |  |
| `new_ui_runtime_err_image_single_too_large` | A single image cannot exceed %1$d MiB（基准无中文） | `%1$d` |
| `new_ui_runtime_err_image_empty` | Image content is empty（基准无中文） |  |
| `new_ui_runtime_err_image_total_too_large` | Total image size cannot exceed %1$d MiB（基准无中文） | `%1$d` |
| `new_ui_runtime_err_image_read_outgoing` | Unable to read the image to send（基准无中文） |  |
| `new_ui_runtime_err_image_fd_invalid_size` | Image file descriptor has no valid size（基准无中文） |  |
| `new_ui_runtime_err_image_incomplete` | Image transfer was incomplete（基准无中文） |  |
| `new_ui_runtime_err_image_inline_too_large` | Inline image data is too large（基准无中文） |  |
| `new_ui_runtime_err_image_legacy_unreadable` | Unable to read image from legacy protocol（基准无中文） |  |
| `new_ui_runtime_err_image_open_local` | Unable to open local image（基准无中文） |  |
| `new_ui_runtime_err_image_ref_unreadable` | Image reference is unreadable（基准无中文） |  |
| `new_ui_runtime_err_image_inline_unsupported` | Unsupported inline image format（基准无中文） |  |

### 复数

| key | quantity | 基准原文 |
| --- | --- | --- |
| `new_ui_trace_arg_char_count` | `one` | %1$d char |
| `new_ui_trace_arg_char_count` | `other` | %1$d chars |
| `new_ui_trace_browser_elements` | `one` | %1$d element |
| `new_ui_trace_browser_elements` | `other` | %1$d elements |
| `new_ui_trace_res_images_generated` | `one` | Generated %1$d image |
| `new_ui_trace_res_images_generated` | `other` | Generated %1$d images |
| `new_ui_trace_res_web_search_found` | `one` | Found %1$d search result |
| `new_ui_trace_res_web_search_found` | `other` | Found %1$d search results |
| `new_ui_trace_res_subagent_tool_calls` | `one` | Done · %1$d tool call |
| `new_ui_trace_res_subagent_tool_calls` | `other` | Done · %1$d tool calls |
| `new_ui_trace_res_subagent_count` | `one` | %1$d subagent |
| `new_ui_trace_res_subagent_count` | `other` | %1$d subagents |
| `new_ui_trace_res_skills_installed` | `one` | Installed %1$d skill |
| `new_ui_trace_res_skills_installed` | `other` | Installed %1$d skills |
| `new_ui_trace_res_skills_found` | `one` | Found %1$d skill |
| `new_ui_trace_res_skills_found` | `other` | Found %1$d skills |
| `new_ui_trace_res_skills_already_installed` | `one` | %1$d installed |
| `new_ui_trace_res_skills_already_installed` | `other` | %1$d installed |
| `new_ui_trace_res_found_results` | `one` | Found %1$d result |
| `new_ui_trace_res_found_results` | `other` | Found %1$d results |
| `new_ui_trace_res_found_matches` | `one` | Found %1$d match |
| `new_ui_trace_res_found_matches` | `other` | Found %1$d matches |
| `new_ui_trace_res_fetched_entries` | `one` | Retrieved %1$d item |
| `new_ui_trace_res_fetched_entries` | `other` | Retrieved %1$d items |
| `new_ui_trace_res_found_apps` | `one` | Found %1$d app |
| `new_ui_trace_res_found_apps` | `other` | Found %1$d apps |
| `new_ui_trace_res_search_apps_found` | `one` | Found %1$d app |
| `new_ui_trace_res_search_apps_found` | `other` | Found %1$d apps |
| `new_ui_trace_res_candidates` | `one` | %1$d candidate |
| `new_ui_trace_res_candidates` | `other` | %1$d candidates |
| `new_ui_trace_res_bytes_read` | `one` | Read %1$d byte |
| `new_ui_trace_res_bytes_read` | `other` | Read %1$d bytes |
| `new_ui_trace_res_replacements` | `one` | Replaced %1$d occurrence |
| `new_ui_trace_res_replacements` | `other` | Replaced %1$d occurrences |
| `new_ui_trace_res_image_count` | `one` | %1$d image |
| `new_ui_trace_res_image_count` | `other` | %1$d images |
| `new_ui_trace_char_count` | `one` | %1$d char |
| `new_ui_trace_char_count` | `other` | %1$d chars |
| `new_ui_trace_dev_age_seconds` | `one` | %1$d s ago |
| `new_ui_trace_dev_age_seconds` | `other` | %1$d s ago |
| `new_ui_trace_dev_age_minutes` | `one` | %1$d min ago |
| `new_ui_trace_dev_age_minutes` | `other` | %1$d min ago |
| `new_ui_trace_dev_age_hours` | `one` | %1$d hr ago |
| `new_ui_trace_dev_age_hours` | `other` | %1$d hrs ago |
| `new_ui_trace_dev_age_days` | `one` | %1$d day ago |
| `new_ui_trace_dev_age_days` | `other` | %1$d days ago |
| `new_ui_trace_file_dir_listed` | `one` | Listed %1$d item |
| `new_ui_trace_file_dir_listed` | `other` | Listed %1$d items |
| `new_ui_trace_file_found_files` | `one` | Found %1$d file |
| `new_ui_trace_file_found_files` | `other` | Found %1$d files |
| `new_ui_trace_unit_bytes` | `one` | %1$d byte |
| `new_ui_trace_unit_bytes` | `other` | %1$d bytes |
| `new_ui_trace_personal_memory_found` | `one` | Found %1$d related memory |
| `new_ui_trace_personal_memory_found` | `other` | Found %1$d related memories |
| `new_ui_trace_personal_story_found` | `one` | Found %1$d related story entry |
| `new_ui_trace_personal_story_found` | `other` | Found %1$d related story entries |
| `new_ui_trace_personal_found_system_memories` | `one` | Found %1$d system memory |
| `new_ui_trace_personal_found_system_memories` | `other` | Found %1$d system memories |
| `new_ui_trace_personal_found_notes` | `one` | Found %1$d note |
| `new_ui_trace_personal_found_notes` | `other` | Found %1$d notes |
| `new_ui_trace_personal_found_calendar_events` | `one` | Found %1$d calendar event |
| `new_ui_trace_personal_found_calendar_events` | `other` | Found %1$d calendar events |
| `new_ui_trace_personal_found_contacts` | `one` | Found %1$d contact |
| `new_ui_trace_personal_found_contacts` | `other` | Found %1$d contacts |
| `new_ui_trace_personal_found_messages` | `one` | Found %1$d message |
| `new_ui_trace_personal_found_messages` | `other` | Found %1$d messages |
| `new_ui_trace_personal_found_call_history` | `one` | Found %1$d call record |
| `new_ui_trace_personal_found_call_history` | `other` | Found %1$d call records |
| `new_ui_trace_personal_found_saved_places` | `one` | Found %1$d place |
| `new_ui_trace_personal_found_saved_places` | `other` | Found %1$d places |
| `new_ui_trace_personal_found_personal_orders` | `one` | Found %1$d order |
| `new_ui_trace_personal_found_personal_orders` | `other` | Found %1$d orders |
| `new_ui_trace_personal_found_bills` | `one` | Found %1$d bill |
| `new_ui_trace_personal_found_bills` | `other` | Found %1$d bills |
| `new_ui_trace_personal_found_todos` | `one` | Found %1$d to-do |
| `new_ui_trace_personal_found_todos` | `other` | Found %1$d to-dos |
| `new_ui_trace_personal_found_flights` | `one` | Found %1$d flight |
| `new_ui_trace_personal_found_flights` | `other` | Found %1$d flights |
| `new_ui_trace_personal_found_hotels` | `one` | Found %1$d hotel booking |
| `new_ui_trace_personal_found_hotels` | `other` | Found %1$d hotel bookings |
| `new_ui_trace_personal_found_trains` | `one` | Found %1$d train trip |
| `new_ui_trace_personal_found_trains` | `other` | Found %1$d train trips |
| `new_ui_trace_personal_found_daily_events` | `one` | Found %1$d life event |
| `new_ui_trace_personal_found_daily_events` | `other` | Found %1$d life events |
| `new_ui_trace_personal_found_memory_collections` | `one` | Found %1$d memory collection |
| `new_ui_trace_personal_found_memory_collections` | `other` | Found %1$d memory collections |
| `new_ui_trace_personal_found_recordings` | `one` | Found %1$d recording |
| `new_ui_trace_personal_found_recordings` | `other` | Found %1$d recordings |
| `new_ui_trace_personal_found_recording_summaries` | `one` | Found %1$d recording summary |
| `new_ui_trace_personal_found_recording_summaries` | `other` | Found %1$d recording summaries |
| `new_ui_trace_personal_found_notifications` | `one` | Found %1$d notification |
| `new_ui_trace_personal_found_notifications` | `other` | Found %1$d notifications |
| `new_ui_trace_personal_found_clipboard` | `one` | Found %1$d clipboard entry |
| `new_ui_trace_personal_found_clipboard` | `other` | Found %1$d clipboard entries |
| `new_ui_trace_personal_found_downloads` | `one` | Found %1$d download |
| `new_ui_trace_personal_found_downloads` | `other` | Found %1$d downloads |
| `new_ui_trace_personal_found_media` | `one` | Found %1$d media file |
| `new_ui_trace_personal_found_media` | `other` | Found %1$d media files |
| `new_ui_trace_personal_found_audio` | `one` | Found %1$d audio file |
| `new_ui_trace_personal_found_audio` | `other` | Found %1$d audio files |
| `new_ui_trace_personal_found_files` | `one` | Found %1$d file |
| `new_ui_trace_personal_found_files` | `other` | Found %1$d files |
| `new_ui_trace_personal_found_chat_images` | `one` | Found %1$d chat image |
| `new_ui_trace_personal_found_chat_images` | `other` | Found %1$d chat images |
| `new_ui_trace_phone_events_created` | `one` | Created %1$d calendar event |
| `new_ui_trace_phone_events_created` | `other` | Created %1$d calendar events |
| `new_ui_trace_phone_calendars_found` | `one` | Found %1$d writable calendar |
| `new_ui_trace_phone_calendars_found` | `other` | Found %1$d writable calendars |
| `new_ui_trace_phone_alarms_found` | `one` | Found %1$d alarm |
| `new_ui_trace_phone_alarms_found` | `other` | Found %1$d alarms |
| `new_ui_trace_phone_timers_found` | `one` | Found %1$d timer |
| `new_ui_trace_phone_timers_found` | `other` | Found %1$d timers |
| `new_ui_trace_phone_dur_hours` | `one` | %1$d hr |
| `new_ui_trace_phone_dur_hours` | `other` | %1$d hrs |
| `new_ui_trace_phone_dur_minutes` | `one` | %1$d min |
| `new_ui_trace_phone_dur_minutes` | `other` | %1$d min |
| `new_ui_trace_phone_dur_seconds` | `one` | %1$d s |
| `new_ui_trace_phone_dur_seconds` | `other` | %1$d s |

## strings_scheduled.xml

### 字符串

| key | 基准原文 | 占位符 |
| --- | --- | --- |
| `new_ui_scheduled_section_quick_start` | Quick start（基准无中文） |  |
| `new_ui_scheduled_empty_hint` | Scheduled tasks run silently in the background and only notify you when there is something worth your attention. You can also tell Baicodex directly in chat, e.g. \"Summarize today\'s important notifications every night at 10 PM.\"（基准无中文） |  |
| `new_ui_scheduled_section_all_tasks` | All tasks · %1$d/%2$d enabled（基准无中文） | `%1$d`, `%2$d` |
| `new_ui_scheduled_unnamed_task` | Untitled task（基准无中文） |  |
| `new_ui_scheduled_meta_next_run` | Next %1$s（基准无中文） | `%1$s` |
| `new_ui_scheduled_status_running_background` | Running in background…（基准无中文） |  |
| `new_ui_scheduled_status_awaiting_first_run` | Waiting for first run（基准无中文） |  |
| `new_ui_scheduled_status_paused` | Paused（基准无中文） |  |
| `new_ui_scheduled_status_currently_paused` | Currently paused（基准无中文） |  |
| `new_ui_scheduled_toast_toggle_failed` | Failed to update scheduled task switch（基准无中文） |  |
| `new_ui_scheduled_health_battery_title` | Allow unrestricted background battery（基准无中文） |  |
| `new_ui_scheduled_health_battery_summary` | Allow unrestricted background activity so system Doze does not interrupt tasks.（基准无中文） |  |
| `new_ui_scheduled_health_battery_action` | Open settings（基准无中文） |  |
| `new_ui_scheduled_health_exact_alarm_title` | Exact alarm permission not granted（基准无中文） |  |
| `new_ui_scheduled_health_exact_alarm_summary` | Grant for on-time runs; otherwise tasks may be delayed by several minutes.（基准无中文） |  |
| `new_ui_scheduled_health_exact_alarm_action` | Allow exact alarms（基准无中文） |  |
| `new_ui_scheduled_health_notification_title` | Notifications are turned off（基准无中文） |  |
| `new_ui_scheduled_health_notification_summary` | Scheduled tasks will still run in the background, but result summaries and failure alerts cannot be delivered.（基准无中文） |  |
| `new_ui_scheduled_health_notification_action` | Enable notifications（基准无中文） |  |
| `new_ui_scheduled_detail_missing` | This scheduled task no longer exists or has been deleted.（基准无中文） |  |
| `new_ui_scheduled_detail_section_config` | Prompt &amp; configuration（基准无中文） |  |
| `new_ui_scheduled_field_model` | Model（基准无中文） |  |
| `new_ui_scheduled_model_follow_default` | Follow global default model（基准无中文） |  |
| `new_ui_scheduled_model_unavailable_fallback` | Model unavailable (falling back to default)（基准无中文） |  |
| `new_ui_scheduled_model_current_default` | Current default: %1$s（基准无中文） | `%1$s` |
| `new_ui_scheduled_model_use_global_default` | Use the default model from global settings（基准无中文） |  |
| `new_ui_scheduled_model_follow_default_named` | Follow default (%1$s)（基准无中文） | `%1$s` |
| `new_ui_scheduled_detail_field_notify_session` | Notifications &amp; session（基准无中文） |  |
| `new_ui_scheduled_progress_badge_show` | Show progress（基准无中文） |  |
| `new_ui_scheduled_progress_badge_show_full` | Show run progress（基准无中文） |  |
| `new_ui_scheduled_progress_badge_silent` | Silent run（基准无中文） |  |
| `new_ui_scheduled_session_badge_dedicated` | Dedicated channel（基准无中文） |  |
| `new_ui_scheduled_session_badge_isolated` | Isolated archive（基准无中文） |  |
| `new_ui_scheduled_detail_field_capabilities` | Capabilities（基准无中文） |  |
| `new_ui_scheduled_detail_model_meta` | Model: %1$s · %2$s · %3$s（基准无中文） | `%1$s`, `%2$s`, `%3$s` |
| `new_ui_scheduled_detail_capabilities_meta` | Capabilities: %1$s（基准无中文） | `%1$s` |
| `new_ui_scheduled_detail_memo_title` | Task memo（基准无中文） |  |
| `new_ui_scheduled_detail_memo_title_with_hint` | Task memo (used for next-run comparison)（基准无中文） |  |
| `new_ui_scheduled_action_clear_memo` | Clear memo（基准无中文） |  |
| `new_ui_scheduled_action_clear` | Clear（基准无中文） |  |
| `new_ui_scheduled_detail_section_timeline` | Run timeline（基准无中文） |  |
| `new_ui_scheduled_detail_timeline_empty` | No runs yet. Tap \"Run now\" above to test this task.（基准无中文） |  |
| `new_ui_scheduled_action_delete_task` | Delete scheduled task（基准无中文） |  |
| `new_ui_scheduled_delete_dialog_message` | Delete \"%1$s\"? Future schedules will be cancelled and its run timeline cleared. Conversations already imported into main chat will be kept.（基准无中文） | `%1$s` |
| `new_ui_scheduled_clear_memo_dialog_title` | Clear task memo（基准无中文） |  |
| `new_ui_scheduled_clear_memo_dialog_message` | After clearing, the next scheduled run will no longer reference the previously recorded state or cursor.（基准无中文） |  |
| `new_ui_scheduled_next_run_prefix` | Next run: %1$s（基准无中文） | `%1$s` |
| `new_ui_scheduled_detail_enable_schedule_title` | Enable schedule（基准无中文） |  |
| `new_ui_scheduled_detail_enable_schedule_on_summary` | Automatically wakes and runs in the background on the schedule above（基准无中文） |  |
| `new_ui_scheduled_detail_enable_schedule_off_summary` | Automatic triggers paused; you can still run manually anytime（基准无中文） |  |
| `new_ui_scheduled_timeline_tap_live` | Tap to watch live progress（基准无中文） |  |
| `new_ui_scheduled_timeline_tap_conversation` | Tap to view full conversation and follow up（基准无中文） |  |
| `new_ui_scheduled_toast_stopping` | Stopping current run…（基准无中文） |  |
| `new_ui_scheduled_toast_manual_started` | Started background test run（基准无中文） |  |
| `new_ui_scheduled_toast_already_running` | This task is already running（基准无中文） |  |
| `new_ui_scheduled_toast_task_not_found` | Task not found（基准无中文） |  |
| `new_ui_scheduled_toast_memo_cleared` | Task memo cleared（基准无中文） |  |
| `new_ui_scheduled_toast_save_failed` | Failed to save scheduled task（基准无中文） |  |
| `new_ui_scheduled_cap_none` | Chat reasoning only（基准无中文） |  |
| `new_ui_scheduled_cap_short_browser` | Web &amp; browser（基准无中文） |  |
| `new_ui_scheduled_cap_short_terminal` | Terminal &amp; files（基准无中文） |  |
| `new_ui_scheduled_cap_short_gui` | App UI control（基准无中文） |  |
| `new_ui_scheduled_cap_browser_title` | Web search &amp; built-in browser（基准无中文） |  |
| `new_ui_scheduled_cap_browser_summary` | Fetch web pages with the shared logged-in WebView even while locked（基准无中文） |  |
| `new_ui_scheduled_cap_device_read_title` | Device info reading（基准无中文） |  |
| `new_ui_scheduled_cap_device_read_summary` | Notification history, calendar, app usage, system status, and personal records（基准无中文） |  |
| `new_ui_scheduled_cap_device_action_title` | Device controls（基准无中文） |  |
| `new_ui_scheduled_cap_device_action_summary` | Allow write actions such as system settings, volume, and alarms（基准无中文） |  |
| `new_ui_scheduled_cap_terminal_title` | Terminal, files &amp; Linux（基准无中文） |  |
| `new_ui_scheduled_cap_terminal_summary` | Run Android/Linux commands and read or write workspace files（基准无中文） |  |
| `new_ui_scheduled_cap_mcp_title` | MCP remote tools（基准无中文） |  |
| `new_ui_scheduled_cap_mcp_summary` | Call MCP server tools enabled in Baicodex（基准无中文） |  |
| `new_ui_scheduled_cap_gui_title` | App UI automation (GUI)（基准无中文） |  |
| `new_ui_scheduled_cap_gui_summary` | Off by default; runs silently on a virtual display when supported, otherwise sends a reminder to run after unlock（基准无中文） |  |
| `new_ui_scheduled_editor_section_content` | Task content（基准无中文） |  |
| `new_ui_scheduled_editor_name_label` | Task name（基准无中文） |  |
| `new_ui_scheduled_editor_name_placeholder` | e.g. Daily evening briefing（基准无中文） |  |
| `new_ui_scheduled_editor_name_label_with_example` | Task name (e.g. Daily evening briefing)（基准无中文） |  |
| `new_ui_scheduled_editor_prompt_label` | What should Baicodex do（基准无中文） |  |
| `new_ui_scheduled_editor_prompt_placeholder` | Describe the goal, data sources, and expected output format in natural language（基准无中文） |  |
| `new_ui_scheduled_editor_section_schedule` | Schedule（基准无中文） |  |
| `new_ui_scheduled_editor_trigger_time` | Trigger time（基准无中文） |  |
| `new_ui_scheduled_editor_interval_label` | Repeat interval（基准无中文） |  |
| `new_ui_scheduled_editor_once_delay_label` | Delay from now（基准无中文） |  |
| `new_ui_scheduled_editor_cron_label` | 5-field Cron expression (min hr dom mon dow)（基准无中文） |  |
| `new_ui_scheduled_editor_schedule_preview` | Schedule preview（基准无中文） |  |
| `new_ui_scheduled_editor_section_delivery` | Notifications（基准无中文） |  |
| `new_ui_scheduled_editor_result_notification` | Result notifications（基准无中文） |  |
| `new_ui_scheduled_editor_show_progress_title` | Show progress notification while running（基准无中文） |  |
| `new_ui_scheduled_editor_show_progress_summary` | When off, runs silently in the background without a status bar capsule and only delivers the result upon completion（基准无中文） |  |
| `new_ui_scheduled_editor_advanced_collapse` | Hide advanced settings（基准无中文） |  |
| `new_ui_scheduled_editor_advanced_expand` | Advanced settings (model, permissions, session &amp; quiet hours)（基准无中文） |  |
| `new_ui_scheduled_editor_advanced_summary` | Defaults are optimized for silent background execution while locked（基准无中文） |  |
| `new_ui_scheduled_editor_section_model` | Model &amp; reasoning（基准无中文） |  |
| `new_ui_scheduled_editor_reasoning_effort` | Reasoning effort（基准无中文） |  |
| `new_ui_scheduled_effort_follow_default` | Follow global default（基准无中文） |  |
| `new_ui_scheduled_effort_model_default` | Model default（基准无中文） |  |
| `new_ui_scheduled_editor_section_capabilities` | Per-task capabilities（基准无中文） |  |
| `new_ui_scheduled_editor_section_session_policy` | Session &amp; safeguards（基准无中文） |  |
| `new_ui_scheduled_editor_session_mode` | Result destination（基准无中文） |  |
| `new_ui_scheduled_editor_misfire_policy` | When missed（基准无中文） |  |
| `new_ui_scheduled_editor_quiet_hours_title` | Quiet hours (23:00 – 07:30)（基准无中文） |  |
| `new_ui_scheduled_editor_quiet_hours_summary` | Recurring triggers falling within quiet hours are skipped automatically（基准无中文） |  |
| `new_ui_scheduled_editor_timeout` | Max duration per run（基准无中文） |  |
| `new_ui_scheduled_trigger_daily` | Daily（基准无中文） |  |
| `new_ui_scheduled_trigger_weekdays` | Weekdays（基准无中文） |  |
| `new_ui_scheduled_trigger_weekly` | Weekly（基准无中文） |  |
| `new_ui_scheduled_trigger_interval` | Interval（基准无中文） |  |
| `new_ui_scheduled_trigger_once` | One-time（基准无中文） |  |
| `new_ui_scheduled_trigger_cron` | Cron（基准无中文） |  |
| `new_ui_scheduled_delivery_option_always` | Notify after every run（基准无中文） |  |
| `new_ui_scheduled_delivery_option_on_change` | Notify only when changes are found（基准无中文） |  |
| `new_ui_scheduled_delivery_option_silent` | Archive silently without notifications（基准无中文） |  |
| `new_ui_scheduled_session_option_isolated` | Isolated archive each run (keep main chat clean)（基准无中文） |  |
| `new_ui_scheduled_session_option_dedicated` | Dedicated channel (append chronologically)（基准无中文） |  |
| `new_ui_scheduled_misfire_option_catchup` | Catch up once within 3 hours（基准无中文） |  |
| `new_ui_scheduled_misfire_option_skip` | Skip if missed（基准无中文） |  |
| `new_ui_scheduled_timeout_2m` | 2 minutes（基准无中文） |  |
| `new_ui_scheduled_timeout_5m_recommended` | 5 minutes (Recommended)（基准无中文） |  |
| `new_ui_scheduled_timeout_10m` | 10 minutes（基准无中文） |  |
| `new_ui_scheduled_timeout_15m` | 15 minutes（基准无中文） |  |
| `new_ui_scheduled_weekday_narrow_mon` | Mo（基准无中文） |  |
| `new_ui_scheduled_weekday_narrow_tue` | Tu（基准无中文） |  |
| `new_ui_scheduled_weekday_narrow_wed` | We（基准无中文） |  |
| `new_ui_scheduled_weekday_narrow_thu` | Th（基准无中文） |  |
| `new_ui_scheduled_weekday_narrow_fri` | Fr（基准无中文） |  |
| `new_ui_scheduled_weekday_narrow_sat` | Sa（基准无中文） |  |
| `new_ui_scheduled_weekday_narrow_sun` | Su（基准无中文） |  |
| `new_ui_scheduled_delivery_badge_always` | Notify every run（基准无中文） |  |
| `new_ui_scheduled_delivery_badge_on_change` | On change only（基准无中文） |  |
| `new_ui_scheduled_delivery_badge_silent` | Silent archive（基准无中文） |  |
| `new_ui_scheduled_session_mode_isolated_label` | Isolated archive each run (off main chat)（基准无中文） |  |
| `new_ui_scheduled_session_mode_dedicated_label` | Dedicated conversation channel（基准无中文） |  |
| `new_ui_scheduled_status_running` | Running（基准无中文） |  |
| `new_ui_scheduled_status_delivered` | Delivered（基准无中文） |  |
| `new_ui_scheduled_status_no_change` | No change（基准无中文） |  |
| `new_ui_scheduled_status_skipped` | Skipped（基准无中文） |  |
| `new_ui_scheduled_status_failed` | Failed（基准无中文） |  |
| `new_ui_scheduled_status_timeout` | Timed out（基准无中文） |  |
| `new_ui_scheduled_status_cancelled` | Stopped（基准无中文） |  |
| `new_ui_scheduled_status_never_run` | Not run yet（基准无中文） |  |
| `new_ui_scheduled_trigger_source_schedule` | Scheduled（基准无中文） |  |
| `new_ui_scheduled_trigger_source_manual` | Manual run（基准无中文） |  |
| `new_ui_scheduled_trigger_source_misfire_catchup` | Catch-up（基准无中文） |  |
| `new_ui_scheduled_timestamp_today` | Today %1$s（基准无中文） | `%1$s` |
| `new_ui_scheduled_timestamp_yesterday` | Yesterday %1$s（基准无中文） | `%1$s` |
| `new_ui_scheduled_date_time_short` | %1$d/%2$d %3$s（基准无中文） | `%1$d`, `%2$d`, `%3$s` |
| `new_ui_scheduled_duration_under_1s` | &lt;1s（基准无中文） |  |
| `new_ui_scheduled_duration_seconds` | %1$ds（基准无中文） | `%1$d` |
| `new_ui_scheduled_duration_minutes_seconds` | %1$dm %2$ds（基准无中文） | `%1$d`, `%2$d` |
| `new_ui_scheduled_error_invalid_timezone` | Invalid timezone ID: %1$s（基准无中文） | `%1$s` |
| `new_ui_scheduled_error_once_time_required` | Please set a trigger time for the one-time task（基准无中文） |  |
| `new_ui_scheduled_error_once_time_in_past` | One-time trigger time must be in the future（基准无中文） |  |
| `new_ui_scheduled_error_time_out_of_range` | Time is out of valid range（基准无中文） |  |
| `new_ui_scheduled_error_weekly_days_required` | Please select at least one day of the week（基准无中文） |  |
| `new_ui_scheduled_error_interval_out_of_range` | Fixed interval must be between %1$d minutes and 7 days（基准无中文） | `%1$d` |
| `new_ui_scheduled_error_cron_invalid` | Invalid Cron expression. Use 5 fields (min hr dom mon dow), e.g. 0 9 * * 1-5（基准无中文） |  |
| `new_ui_scheduled_error_cron_no_future_run` | This Cron expression has no matching run time within the next 4 years（基准无中文） |  |
| `new_ui_scheduled_skip_quiet_hours` | Skipped during quiet hours（基准无中文） |  |
| `new_ui_scheduled_skip_misfire_policy` | Missed scheduled time; skipped per policy（基准无中文） |  |
| `new_ui_scheduled_skip_misfire_window_expired` | Missed scheduled time past the catch-up window; skipped（基准无中文） |  |
| `new_ui_scheduled_schedule_once_unset` | One-time task（基准无中文） |  |
| `new_ui_scheduled_schedule_daily` | Daily at %1$s（基准无中文） | `%1$s` |
| `new_ui_scheduled_schedule_weekdays` | Weekdays at %1$s（基准无中文） | `%1$s` |
| `new_ui_scheduled_schedule_weekends` | Weekends at %1$s（基准无中文） | `%1$s` |
| `new_ui_scheduled_schedule_weekly_generic` | Weekly at %1$s（基准无中文） | `%1$s` |
| `new_ui_scheduled_schedule_weekly_days` | Every %1$s at %2$s（基准无中文） | `%1$s`, `%2$s` |
| `new_ui_scheduled_day_list_separator` | ", "（基准无中文） |  |
| `new_ui_scheduled_schedule_cron` | Cron · %1$s（基准无中文） | `%1$s` |
| `new_ui_scheduled_cron_unset` | Not configured（基准无中文） |  |
| `new_ui_scheduled_weekday_short_mon` | Mon（基准无中文） |  |
| `new_ui_scheduled_weekday_short_tue` | Tue（基准无中文） |  |
| `new_ui_scheduled_weekday_short_wed` | Wed（基准无中文） |  |
| `new_ui_scheduled_weekday_short_thu` | Thu（基准无中文） |  |
| `new_ui_scheduled_weekday_short_fri` | Fri（基准无中文） |  |
| `new_ui_scheduled_weekday_short_sat` | Sat（基准无中文） |  |
| `new_ui_scheduled_weekday_short_sun` | Sun（基准无中文） |  |
| `new_ui_scheduled_next_run_unscheduled` | Not scheduled（基准无中文） |  |
| `new_ui_scheduled_next_run_soon` | Starting soon（基准无中文） |  |
| `new_ui_scheduled_next_run_today` | Today %1$s（基准无中文） | `%1$s` |
| `new_ui_scheduled_next_run_tomorrow` | Tomorrow %1$s（基准无中文） | `%1$s` |
| `new_ui_scheduled_next_run_day_after_tomorrow` | In 2 days, %1$s（基准无中文） | `%1$s` |
| `new_ui_scheduled_interval_hours_minutes` | Every %1$dh %2$dm（基准无中文） | `%1$d`, `%2$d` |
| `new_ui_scheduled_run_interrupted_process_exit` | App process exited during execution; task interrupted（基准无中文） |  |
| `new_ui_scheduled_skip_overlap_running` | Previous run is still in progress; skipped overlapping trigger（基准无中文） |  |
| `new_ui_scheduled_skip_locked_gui_deferred` | Device is locked without a background virtual display; sent a reminder so you can tap to run after unlocking（基准无中文） |  |
| `new_ui_scheduled_skip_fgs_denied` | System blocked starting the foreground service in the background. Please check exact alarm and unrestricted battery permissions（基准无中文） |  |
| `new_ui_scheduled_error_no_model_configured` | No usable model configured. Please set up a model in Model Providers and try again（基准无中文） |  |
| `new_ui_scheduled_run_timeout_summary` | Exceeded the %1$d-second limit; stopped automatically（基准无中文） | `%1$d` |
| `new_ui_scheduled_run_cancelled_summary` | Stopped manually（基准无中文） |  |
| `new_ui_scheduled_run_no_change_summary` | Checked, no notable changes（基准无中文） |  |
| `new_ui_scheduled_run_completed_summary` | Execution completed（基准无中文） |  |
| `new_ui_scheduled_preset_evening_briefing_title` | Daily evening briefing（基准无中文） |  |
| `new_ui_scheduled_preset_evening_briefing_subtitle` | Summarize missed important notifications, app usage, and tomorrow\'s schedule（基准无中文） |  |
| `new_ui_scheduled_preset_evening_briefing_name` | Daily evening briefing（基准无中文） |  |
| `new_ui_scheduled_preset_evening_briefing_prompt` | Prepare a concise evening briefing for today:\n1. Review today\'s important notifications and highlight items I may have missed that need follow-up (ignore ads and routine system prompts).\n2. Check tomorrow\'s calendar for key times and anything that needs preparation in advance.\n3. Briefly summarize today\'s app usage distribution (if permission is available).\nKeep the output concise enough to read on one screen, with key points first.（基准无中文） |  |
| `new_ui_scheduled_preset_morning_digest_title` | Weekday morning digest（基准无中文） |  |
| `new_ui_scheduled_preset_morning_digest_subtitle` | Morning highlights combining today\'s schedule, local weather, and tracked topics（基准无中文） |  |
| `new_ui_scheduled_preset_morning_digest_name` | Weekday morning digest（基准无中文） |  |
| `new_ui_scheduled_preset_morning_digest_prompt` | Prepare today\'s morning digest for me:\n1. Check today\'s calendar events and reminders.\n2. Look up today\'s weather for my current location or usual city, with clothing and commute tips.\n3. If my long-term memory lists ongoing projects or topics I\'m tracking, remind me of key updates.\nKeep the tone natural and concise, getting straight to the point.（基准无中文） |  |
| `new_ui_scheduled_preset_web_watcher_title` | Web change radar（基准无中文） |  |
| `new_ui_scheduled_preset_web_watcher_subtitle` | Check a web page on schedule; notify immediately on changes, stay silent otherwise（基准无中文） |  |
| `new_ui_scheduled_preset_web_watcher_name` | Web change radar（基准无中文） |  |
| `new_ui_scheduled_preset_web_watcher_prompt` | Monitor the latest updates on my target web page (replace this with the URL or topic you want to watch):\n- Read the current page content and compare it against the previous state saved in the task memo.\n- If there are no meaningful updates, call scheduled_task_report with no_change to stay silent.\n- If you spot new announcements, price changes, or status updates, update the memo and briefly report what changed.（基准无中文） |  |
| `new_ui_scheduled_preset_weekly_review_title` | Weekly phone &amp; habit review（基准无中文） |  |
| `new_ui_scheduled_preset_weekly_review_subtitle` | Sunday evening summary of weekly app time, storage usage, and memory cleanup（基准无中文） |  |
| `new_ui_scheduled_preset_weekly_review_name` | Weekly phone review（基准无中文） |  |
| `new_ui_scheduled_preset_weekly_review_prompt` | Create a lightweight weekly review for me:\n1. Summarize this week\'s app usage changes and top time-consuming apps.\n2. Check device storage space and notable large files or unusual usage (if permissions allow).\n3. Suggest 3 concrete, actionable improvements for next week.\nStick strictly to observed facts without speculation.（基准无中文） |  |

### 复数

| key | quantity | 基准原文 |
| --- | --- | --- |
| `new_ui_scheduled_delay_days` | `one` | In %1$d day |
| `new_ui_scheduled_delay_days` | `other` | In %1$d days |
| `new_ui_scheduled_delay_hours` | `one` | In %1$d hour |
| `new_ui_scheduled_delay_hours` | `other` | In %1$d hours |
| `new_ui_scheduled_delay_minutes` | `one` | In %1$d min |
| `new_ui_scheduled_delay_minutes` | `other` | In %1$d mins |
| `new_ui_scheduled_next_run_in_minutes` | `one` | In %1$d min (%2$s) |
| `new_ui_scheduled_next_run_in_minutes` | `other` | In %1$d mins (%2$s) |
| `new_ui_scheduled_interval_days` | `one` | Every %1$d day |
| `new_ui_scheduled_interval_days` | `other` | Every %1$d days |
| `new_ui_scheduled_interval_hours` | `one` | Every %1$d hour |
| `new_ui_scheduled_interval_hours` | `other` | Every %1$d hours |
| `new_ui_scheduled_interval_minutes` | `one` | Every %1$d min |
| `new_ui_scheduled_interval_minutes` | `other` | Every %1$d mins |
| `new_ui_scheduled_auto_disabled_consecutive_failures` | `one` | Failed %1$d time in a row; automatically paused to avoid repeated retries and battery drain |
| `new_ui_scheduled_auto_disabled_consecutive_failures` | `other` | Failed %1$d times in a row; automatically paused to avoid repeated retries and battery drain |

## strings_ui_misc.xml

### 字符串

| key | 基准原文 | 占位符 |
| --- | --- | --- |
| `new_ui_catalog_i18n_title` | Add from models.dev（基准无中文） |  |
| `new_ui_catalog_i18n_entry_summary` | Browse the models.dev community catalog and pick models（基准无中文） |  |
| `new_ui_catalog_i18n_refresh` | Refresh model catalog（基准无中文） |  |
| `new_ui_catalog_i18n_search_providers` | Search providers（基准无中文） |  |
| `new_ui_catalog_i18n_status_section` | Catalog status（基准无中文） |  |
| `new_ui_catalog_i18n_community_title` | models.dev community catalog（基准无中文） |  |
| `new_ui_catalog_i18n_community_privacy` | Reading the catalog never uploads your Baicodex API keys（基准无中文） |  |
| `new_ui_catalog_i18n_candidate_title` | Community candidate entries（基准无中文） |  |
| `new_ui_catalog_i18n_candidate_summary` | Availability depends on your provider account permissions and live API（基准无中文） |  |
| `new_ui_catalog_i18n_loading_local` | Reading local catalog（基准无中文） |  |
| `new_ui_catalog_i18n_unavailable` | Catalog unavailable（基准无中文） |  |
| `new_ui_catalog_i18n_updating_online` | Updating online catalog（基准无中文） |  |
| `new_ui_catalog_i18n_update_failed` | Online update failed（基准无中文） |  |
| `new_ui_catalog_i18n_update_failed_fallback` | %1$s; you can still use the current catalog（基准无中文） | `%1$s` |
| `new_ui_catalog_i18n_local_load_failed` | Failed to read local catalog（基准无中文） |  |
| `new_ui_catalog_i18n_local_load_failed_summary` | Please try again or check the app installation（基准无中文） |  |
| `new_ui_catalog_i18n_importable_providers` | Importable providers (%1$d)（基准无中文） | `%1$d` |
| `new_ui_catalog_i18n_empty_no_catalog` | No catalog available（基准无中文） |  |
| `new_ui_catalog_i18n_empty_no_match` | No matching providers found（基准无中文） |  |
| `new_ui_catalog_i18n_empty_no_catalog_summary` | Tap Refresh in the top right and try again（基准无中文） |  |
| `new_ui_catalog_i18n_empty_no_match_summary` | Try a different name or URL（基准无中文） |  |
| `new_ui_catalog_i18n_selection_expired` | Model selection expired. Please select again（基准无中文） |  |
| `new_ui_catalog_i18n_save_provider_failed` | Failed to save provider. Please try again（基准无中文） |  |
| `new_ui_catalog_i18n_select_models` | Select models（基准无中文） |  |
| `new_ui_catalog_i18n_import_count` | Import (%1$d)（基准无中文） | `%1$d` |
| `new_ui_catalog_i18n_provider_not_found` | Provider not found in catalog（基准无中文） |  |
| `new_ui_catalog_i18n_provider_not_found_summary` | The catalog may have been updated. Go back and select again（基准无中文） |  |
| `new_ui_catalog_i18n_provider_section` | Provider（基准无中文） |  |
| `new_ui_catalog_i18n_field_name` | Name（基准无中文） |  |
| `new_ui_catalog_i18n_search_models` | Search model name or ID（基准无中文） |  |
| `new_ui_catalog_i18n_models_count` | Models (%1$d)（基准无中文） | `%1$d` |
| `new_ui_catalog_i18n_models_selected` | Models (%1$d / %2$d selected)（基准无中文） | `%1$d`, `%2$d` |
| `new_ui_catalog_i18n_no_matching_models` | No matching models found（基准无中文） |  |
| `new_ui_catalog_i18n_context_tokens` | %1$s tokens context（基准无中文） | `%1$s` |
| `new_ui_catalog_i18n_source_snapshot` | Built-in catalog snapshot（基准无中文） |  |
| `new_ui_catalog_i18n_source_cache` | Local cached catalog（基准无中文） |  |
| `new_ui_catalog_i18n_source_online` | Online catalog（基准无中文） |  |
| `new_ui_catalog_i18n_updated_at` | Updated %1$s（基准无中文） | `%1$s` |
| `new_ui_catalog_i18n_import_in_progress` | Catalog import is already in progress（基准无中文） |  |
| `new_ui_catalog_i18n_error_http` | Catalog service returned HTTP %1$s（基准无中文） | `%1$s` |
| `new_ui_catalog_i18n_error_timeout` | Timed out connecting to catalog service（基准无中文） |  |
| `new_ui_catalog_i18n_error_host` | Unable to resolve catalog service host（基准无中文） |  |
| `new_ui_catalog_i18n_error_ssl` | Secure connection to catalog service failed（基准无中文） |  |
| `new_ui_catalog_i18n_error_too_large` | Catalog file exceeds size limit（基准无中文） |  |
| `new_ui_catalog_i18n_error_invalid_format` | Invalid catalog format（基准无中文） |  |
| `new_ui_catalog_i18n_error_io` | Network error or failed to write local cache（基准无中文） |  |
| `new_ui_catalog_i18n_error_generic` | Update failed. Please try again later（基准无中文） |  |
| `new_ui_provider_i18n_builtin_bailian` | Alibaba Bailian（基准无中文） |  |
| `new_ui_provider_i18n_builtin_siliconflow` | SiliconFlow（基准无中文） |  |
| `new_ui_provider_i18n_add_gemini` | Add Gemini（基准无中文） |  |
| `new_ui_provider_i18n_add_gemini_summary` | Supports Google AI Studio and Vertex AI（基准无中文） |  |
| `new_ui_provider_i18n_account_title` | %1$s account（基准无中文） | `%1$s` |
| `new_ui_provider_i18n_login_loading` | Checking sign-in status…（基准无中文） |  |
| `new_ui_provider_i18n_login_saving` | Saving configuration…（基准无中文） |  |
| `new_ui_provider_i18n_login_disconnecting` | Signing out…（基准无中文） |  |
| `new_ui_provider_i18n_login_preparing` | Preparing authorization…（基准无中文） |  |
| `new_ui_provider_i18n_login_browser_prompt` | Complete authorization in your browser（基准无中文） |  |
| `new_ui_provider_i18n_login_syncing_models` | Signed in. Fetching latest models…（基准无中文） |  |
| `new_ui_provider_i18n_login_chatgpt_hint` | Sign in to Codex with your ChatGPT account（基准无中文） |  |
| `new_ui_provider_i18n_login_grok_hint` | Sign in to use your Grok subscription quota（基准无中文） |  |
| `new_ui_provider_i18n_login_reauth` | Please sign in again（基准无中文） |  |
| `new_ui_provider_i18n_login_plan_disabled` | This account does not have model access yet（基准无中文） |  |
| `new_ui_provider_i18n_logged_in_codex` | Signed in to Codex（基准无中文） |  |
| `new_ui_provider_i18n_logged_in_grok` | Signed in to Grok（基准无中文） |  |
| `new_ui_provider_i18n_open_browser` | Open browser（基准无中文） |  |
| `new_ui_provider_i18n_reauthorize` | Reauthorize（基准无中文） |  |
| `new_ui_provider_i18n_sign_in_with` | Sign in with %1$s（基准无中文） | `%1$s` |
| `new_ui_provider_i18n_manage_usage` | Manage usage（基准无中文） |  |
| `new_ui_provider_i18n_sign_out` | Sign out（基准无中文） |  |
| `new_ui_provider_i18n_no_browser` | No available browser found（基准无中文） |  |
| `new_ui_provider_i18n_cannot_open_browser` | Could not open browser. Check system settings（基准无中文） |  |
| `new_ui_provider_i18n_custom_headers` | Custom headers（基准无中文） |  |
| `new_ui_provider_i18n_headers_unset` | Not set（基准无中文） |  |
| `new_ui_provider_i18n_headers_summary` | Can override User-Agent; authentication and transport headers are managed by the system.（基准无中文） |  |
| `new_ui_provider_i18n_add_header` | Add header（基准无中文） |  |
| `new_ui_provider_i18n_header_name` | Name（基准无中文） |  |
| `new_ui_provider_i18n_header_value` | Value（基准无中文） |  |
| `new_ui_provider_i18n_gemini_platform` | Platform（基准无中文） |  |
| `new_ui_provider_i18n_gemini_vertex_summary` | Standard Vertex AI endpoint (Gemini 4)（基准无中文） |  |
| `new_ui_provider_i18n_gemini_ai_studio_summary` | Native Interactions API (AI Studio API Key)（基准无中文） |  |
| `new_ui_provider_i18n_auth_method` | Authentication（基准无中文） |  |
| `new_ui_provider_i18n_auth_account_login` | Account sign-in（基准无中文） |  |
| `new_ui_provider_i18n_vertex_project_placeholder` | Google Cloud project required for official endpoint（基准无中文） |  |
| `new_ui_provider_i18n_login_interrupted` | Sign-in was interrupted. Please try again（基准无中文） |  |
| `new_ui_provider_i18n_logout_unconfirmed` | Signed out; remote revocation unconfirmed（基准无中文） |  |
| `new_ui_provider_i18n_logout_done` | Signed out（基准无中文） |  |
| `new_ui_provider_i18n_login_sync_failed` | Signed in, but model sync failed. Pull models again on the Models tab（基准无中文） |  |
| `new_ui_provider_i18n_login_load_failed` | Could not read sign-in status. Please try again（基准无中文） |  |
| `new_ui_provider_i18n_logout_failed` | Sign-out failed. Please try again（基准无中文） |  |
| `new_ui_provider_i18n_login_failed` | Sign-in failed. Please try again（基准无中文） |  |
| `new_ui_provider_i18n_connection_missing` | Provider connection does not exist（基准无中文） |  |
| `new_ui_provider_i18n_auth_mode_changed` | Provider authentication mode changed. Please pull models again（基准无中文） |  |
| `new_ui_provider_i18n_vertex_gemini4_only` | Vertex AI chat only supports Gemini 4 series models.（基准无中文） |  |
| `new_ui_provider_i18n_gemini_thinking_levels` | Configure reasoning levels（基准无中文） |  |
| `new_ui_provider_i18n_gemini_thinking_summary` | When off, only Default is used without sending a level parameter; does not disable the model’s own thinking.（基准无中文） |  |
| `new_ui_provider_i18n_vertex_effort_help` | Levels are provided per Gemini 4 model; Default is always available.（基准无中文） |  |
| `new_ui_provider_i18n_gemini_effort_help` | Pick levels manually; support is verified by the server. Default is always available.（基准无中文） |  |
| `new_ui_provider_i18n_vertex_test_ok` | Connected (verified model: %1$s)（基准无中文） | `%1$s` |
| `new_ui_provider_i18n_vertex_config_invalid` | Invalid Vertex AI connection configuration.（基准无中文） |  |
| `new_ui_stats_session_title` | Session stats（基准无中文） |  |
| `new_ui_stats_turns_steps_join` | %1$s · %2$s（基准无中文） | `%1$s`, `%2$s` |
| `new_ui_stats_llm_time` | Model time（基准无中文） |  |
| `new_ui_stats_tool_time` | Tool time（基准无中文） |  |
| `new_ui_stats_avg_ttft` | Avg. TTFT（基准无中文） |  |
| `new_ui_stats_output_speed` | Output speed (TPS)（基准无中文） |  |
| `new_ui_stats_token_usage` | Token usage（基准无中文） |  |
| `new_ui_stats_cache_hit` | Cache hit（基准无中文） |  |
| `new_ui_stats_cache_miss` | Uncached（基准无中文） |  |
| `new_ui_stats_cache_write` | Cache write（基准无中文） |  |
| `new_ui_stats_cache_read` | Cache read（基准无中文） |  |
| `new_ui_stats_last_compaction` | Last compaction（基准无中文） |  |
| `new_ui_stats_last_compaction_id` | Last compaction (%1$s)（基准无中文） | `%1$s` |
| `new_ui_stats_hit_percent` | %1$s%% hit（基准无中文） | `%1$s` |
| `new_ui_stats_compaction_total` | Compaction total（基准无中文） |  |
| `new_ui_stats_compaction_payback` | Compaction payback（基准无中文） |  |
| `new_ui_stats_payback_needed` | Needs %1$d turns (%2$d elapsed)（基准无中文） | `%1$d`, `%2$d` |
| `new_ui_stats_subagent_single` | Subagent（基准无中文） |  |
| `new_ui_stats_non_incremental_miss` | Non-incremental miss（基准无中文） |  |
| `new_ui_stats_output` | Output（基准无中文） |  |
| `new_ui_stats_output_reasoning_suffix` | " (incl. %1$s reasoning tok)"（基准无中文） | `%1$s` |
| `new_ui_stats_duration_seconds` | %1$ss（基准无中文） | `%1$s` |
| `new_ui_stats_duration_min_sec` | %1$dm %2$ds（基准无中文） | `%1$d`, `%2$d` |
| `new_ui_subagent_i18n_explore_summary` | Read-only exploration and multi-source search（基准无中文） |  |
| `new_ui_subagent_i18n_coder_summary` | Engineering tasks, file editing, and terminal execution（基准无中文） |  |
| `new_ui_subagent_i18n_plan_summary` | Read-only architecture analysis and step-by-step planning（基准无中文） |  |
| `new_ui_subagent_i18n_ephemeral_summary` | Temporary specialized Subagent（基准无中文） |  |
| `new_ui_subagent_i18n_reasoning_auto` | Auto（基准无中文） |  |
| `new_ui_subagent_i18n_action_thinking` | Thinking…（基准无中文） |  |
| `new_ui_subagent_i18n_action_thinking_round` | Thinking (round %1$d)…（基准无中文） | `%1$d` |
| `new_ui_subagent_i18n_step_thinking` | Thinking（基准无中文） |  |
| `new_ui_subagent_i18n_action_summarizing` | Summarizing report…（基准无中文） |  |
| `new_ui_subagent_i18n_action_analyzing` | Analyzing results…（基准无中文） |  |
| `new_ui_subagent_i18n_action_failed` | Execution failed（基准无中文） |  |
| `new_ui_workstep_failure_label` | Failed（基准无中文） |  |
| `new_ui_workstep_success_label` | Done（基准无中文） |  |
| `new_ui_workstep_exec_done_label` | Completed（基准无中文） |  |
| `new_ui_ui_misc_route_subagents` | Subagent（基准无中文） |  |
| `new_ui_ui_misc_route_character_detail` | Character details（基准无中文） |  |
| `new_ui_ui_misc_route_character_editor` | Edit character（基准无中文） |  |
| `new_ui_ui_misc_route_character_persona` | My persona（基准无中文） |  |
| `new_ui_ui_misc_route_character_memory` | Story memory（基准无中文） |  |
| `new_ui_ui_misc_backup_stop_active_runs` | Stop running agent tasks first（基准无中文） |  |
| `new_ui_ui_misc_backup_runtime_unavailable` | Could not verify Agent Runtime status. Please try again later（基准无中文） |  |
| `new_ui_ui_misc_backup_wait_persistence` | Wait for conversations to finish saving（基准无中文） |  |
| `new_ui_ui_misc_rewrite_interrupted` | Regeneration was interrupted. The original reply has been kept.（基准无中文） |  |
| `new_ui_ui_misc_compaction_interrupted` | Context compaction interrupted（基准无中文） |  |
| `new_ui_ui_misc_compaction_completed` | Context compaction completed（基准无中文） |  |
| `new_ui_ui_misc_compaction_stopped` | Context compaction stopped（基准无中文） |  |
| `new_ui_ui_misc_compaction_failed` | Context compaction failed（基准无中文） |  |
| `new_ui_ui_misc_scheduled_task_default_title` | Scheduled task（基准无中文） |  |
| `new_ui_ui_misc_character_save_failed` | Could not save character conversation settings（基准无中文） |  |
| `new_ui_ui_misc_character_prepare_failed` | Could not load or save character settings. Please try again.（基准无中文） |  |
| `new_ui_ui_misc_scheduled_run_no_conversation` | No conversation record available for this run（基准无中文） |  |
| `new_ui_ui_misc_got_it` | Got it（基准无中文） |  |
| `new_ui_ui_misc_tool_set_clipboard_desc` | Write text to the system clipboard for pasting long text or special characters.（基准无中文） |  |
| `new_ui_ui_misc_tool_get_clipboard_desc` | Read the current text from the system clipboard.（基准无中文） |  |
| `new_ui_ui_misc_tool_read_personal_item` | Read search item（基准无中文） |  |
| `new_ui_ui_misc_tool_read_personal_item_desc` | Read the full entry of a previous search result.（基准无中文） |  |
| `new_ui_ui_misc_tool_summarize_bills` | Summarize bills（基准无中文） |  |
| `new_ui_ui_misc_tool_summarize_bills_desc` | Accurately aggregate indexed bills by time range and keywords.（基准无中文） |  |
| `new_ui_ui_misc_tool_character_memory_get` | Read story memory（基准无中文） |  |
| `new_ui_ui_misc_tool_character_memory_get_desc` | Character chats only. Read long-term story events and relationships for the current character.（基准无中文） |  |
| `new_ui_ui_misc_tool_character_memory_write` | Update story memory（基准无中文） |  |
| `new_ui_ui_misc_tool_character_memory_write_desc` | Character chats only. Update the current character’s story memory without writing to MEMORY.md.（基准无中文） |  |
| `new_ui_ui_misc_perm_calendar_title` | Calendar access（基准无中文） |  |
| `new_ui_ui_misc_perm_calendar_summary` | Read schedules and create or edit events and reminders; falls back to Root channel only if Root is granted.（基准无中文） |  |
| `new_ui_ui_misc_perm_action_authorize` | Grant（基准无中文） |  |
| `new_ui_ui_misc_perm_dnd_title` | Do Not Disturb access（基准无中文） |  |
| `new_ui_ui_misc_perm_dnd_summary` | Allows switching between silent, vibrate, and ring modes without Root.（基准无中文） |  |
| `new_ui_ui_misc_not_enabled` | Off（基准无中文） |  |
| `new_ui_ui_misc_enabled_with_value` | On · %1$s（基准无中文） | `%1$s` |
| `new_ui_ui_misc_saving` | Saving…（基准无中文） |  |
| `new_ui_ui_misc_image_saved_gallery` | Saved to gallery Pictures/Baicodex（基准无中文） |  |
| `new_ui_ui_misc_save_failed_retry` | Save failed. Please try again（基准无中文） |  |
| `new_ui_ui_misc_share` | Share（基准无中文） |  |
| `new_ui_ui_misc_share_failed` | Share failed（基准无中文） |  |
| `new_ui_ui_misc_continue_editing` | Continue editing（基准无中文） |  |
| `new_ui_ui_misc_web_deepseek_key_required` | Enter a DeepSeek API Key, or configure DeepSeek in Model Providers first（基准无中文） |  |
| `new_ui_ui_misc_web_deepseek_url_invalid` | DeepSeek Base URL must be a valid HTTP(S) address（基准无中文） |  |
| `new_ui_ui_misc_web_custom_search_url_required` | Enter a custom search endpoint URL（基准无中文） |  |
| `new_ui_ui_misc_web_custom_search_url_invalid` | Custom search endpoint must be a valid HTTP(S) address（基准无中文） |  |
| `new_ui_ui_misc_web_custom_search_headers_invalid` | Invalid custom search header format（基准无中文） |  |
| `new_ui_ui_misc_web_custom_fetch_url_required` | Enter a custom fetch endpoint URL（基准无中文） |  |
| `new_ui_ui_misc_web_custom_fetch_url_invalid` | Custom fetch endpoint must be a valid HTTP(S) address（基准无中文） |  |
| `new_ui_ui_misc_web_custom_fetch_headers_invalid` | Invalid custom fetch header format（基准无中文） |  |
| `new_ui_ui_misc_filter_all` | All（基准无中文） |  |
| `new_ui_ui_misc_disable_all` | Disable all（基准无中文） |  |
| `new_ui_ui_misc_enable_all` | Enable all（基准无中文） |  |
| `new_ui_ui_misc_daemon_completed` | Completed（基准无中文） |  |
| `new_ui_ui_misc_daemon_failed` | Failed（基准无中文） |  |
| `new_ui_ui_misc_daemon_timed_out` | Timed out（基准无中文） |  |
| `new_ui_ui_misc_daemon_stopped` | Stopped（基准无中文） |  |
| `new_ui_ui_misc_daemon_interrupted` | Interrupted（基准无中文） |  |
| `new_ui_ui_misc_mcp_tools_enabled_header` | %1$s · %2$d enabled（基准无中文） | `%1$s`, `%2$d` |
| `new_ui_ui_misc_collapse_description` | Collapse（基准无中文） |  |
| `new_ui_ui_misc_expand_description` | Expand（基准无中文） |  |
| `new_ui_chat_sources_pill` | Sources · %1$d（基准无中文） | `%1$d` |
| `new_ui_chat_sources_sheet_title` | Sources (%1$d)（基准无中文） | `%1$d` |
| `new_ui_chat_sources_open_desc` | Open in browser（基准无中文） |  |
| `new_ui_chat_sources_open_failed` | Unable to open link（基准无中文） |  |

### 复数

| key | quantity | 基准原文 |
| --- | --- | --- |
| `new_ui_catalog_i18n_importable_models_count` | `one` | %d importable model |
| `new_ui_catalog_i18n_importable_models_count` | `other` | %d importable models |
| `new_ui_catalog_i18n_providers_count` | `one` | %d importable provider |
| `new_ui_catalog_i18n_providers_count` | `other` | %d importable providers |
| `new_ui_provider_i18n_headers_count` | `one` | %d header set |
| `new_ui_provider_i18n_headers_count` | `other` | %d headers set |
| `new_ui_provider_i18n_login_synced_models` | `one` | Signed in, synced %d remote model |
| `new_ui_provider_i18n_login_synced_models` | `other` | Signed in, synced %d remote models |
| `new_ui_provider_i18n_synced_remote_models` | `one` | Synced %d remote model |
| `new_ui_provider_i18n_synced_remote_models` | `other` | Synced %d remote models |
| `new_ui_stats_turns_count` | `one` | %d turn |
| `new_ui_stats_turns_count` | `other` | %d turns |
| `new_ui_stats_steps_count` | `one` | %d step |
| `new_ui_stats_steps_count` | `other` | %d steps |
| `new_ui_stats_compaction_requests` | `one` | Compaction (%d time) |
| `new_ui_stats_compaction_requests` | `other` | Compaction (%d times) |
| `new_ui_stats_payback_done` | `one` | Paid back (%d turn) |
| `new_ui_stats_payback_done` | `other` | Paid back (%d turns) |
| `new_ui_stats_subagent_count` | `one` | Subagent (%d run) |
| `new_ui_stats_subagent_count` | `other` | Subagent (%d runs) |

## strings_voice.xml

### 字符串

| key | 基准原文 | 占位符 |
| --- | --- | --- |
| `new_ui_voice_i18n_fg_listening` | Baicodex is listening（基准无中文） |  |
| `new_ui_voice_i18n_fg_speaking` | Baicodex is reading aloud（基准无中文） |  |
| `new_ui_voice_i18n_fg_channel_name` | Assistant voice（基准无中文） |  |
| `new_ui_voice_i18n_fg_content_text` | Active only while the assistant overlay is visible（基准无中文） |  |
| `new_ui_voice_i18n_fg_action_stop` | Stop（基准无中文） |  |
| `new_ui_voice_i18n_fg_permission_denied` | The system does not allow the overlay to use audio. Check microphone permission and default digital assistant settings.（基准无中文） |  |
| `new_ui_voice_i18n_suggestion_summarize_screen` | Summarize screen（基准无中文） |  |
| `new_ui_voice_i18n_suggestion_explain_page` | Explain this page（基准无中文） |  |
| `new_ui_voice_i18n_suggestion_extract_key_info` | Extract key info（基准无中文） |  |
| `new_ui_voice_i18n_progress_connecting` | Connecting（基准无中文） |  |
| `new_ui_voice_i18n_progress_hold_to_talk` | Release to send, slide away to cancel（基准无中文） |  |
| `new_ui_voice_i18n_progress_listening_tap_done` | Listening, tap Done to finish（基准无中文） |  |
| `new_ui_voice_i18n_progress_recognizing` | Recognizing（基准无中文） |  |
| `new_ui_voice_i18n_progress_recognizing_and_sending` | Recognizing and sending（基准无中文） |  |
| `new_ui_voice_i18n_progress_refining` | Proofreading（基准无中文） |  |
| `new_ui_voice_i18n_progress_uploading_audio` | Uploading recording（基准无中文） |  |
| `new_ui_voice_i18n_progress_waiting_file_transcription` | Waiting for file transcription, tap to cancel anytime（基准无中文） |  |
| `new_ui_voice_i18n_speech_text_ordered_item` | "Item %1$d: "（基准无中文） | `%1$d` |
| `new_ui_voice_i18n_speech_text_task_done` | "Completed: "（基准无中文） |  |
| `new_ui_voice_i18n_speech_text_task_todo` | "Incomplete: "（基准无中文） |  |
| `new_ui_voice_i18n_credentials_decrypt_failed` | Unable to decrypt speech credentials. Please re-enter and save them.（基准无中文） |  |
| `new_ui_voice_i18n_mic_permission_required` | Please allow Baicodex to use the microphone（基准无中文） |  |
| `new_ui_voice_i18n_service_timeout` | Speech service timed out. Please try again.（基准无中文） |  |
| `new_ui_voice_i18n_network_unavailable` | Unable to connect to the speech service. Check your network.（基准无中文） |  |
| `new_ui_voice_i18n_service_unreadable_data` | The speech service returned unreadable data（基准无中文） |  |
| `new_ui_voice_i18n_http_response_too_large` | Speech service response is too large（基准无中文） |  |
| `new_ui_voice_i18n_http_auth_failed` | Speech service authentication failed. Check your credentials and permissions.（基准无中文） |  |
| `new_ui_voice_i18n_http_rate_limited` | Too many requests to the speech service. Please try again later.（基准无中文） |  |
| `new_ui_voice_i18n_http_request_failed` | Speech service request failed (HTTP %1$d)（基准无中文） | `%1$d` |
| `new_ui_voice_i18n_audio_focus_unavailable` | Unable to acquire audio focus right now. Please try again later.（基准无中文） |  |
| `new_ui_voice_i18n_audio_playback_failed` | Audio playback failed（基准无中文） |  |
| `new_ui_voice_i18n_audio_format_or_length_invalid` | Invalid speech audio format or length（基准无中文） |  |
| `new_ui_voice_i18n_audio_incomplete` | Speech audio is incomplete. Please try again.（基准无中文） |  |
| `new_ui_voice_i18n_audio_chunk_too_large` | Speech audio chunk is too large（基准无中文） |  |
| `new_ui_voice_i18n_socket_receive_backpressure` | Speech data could not be processed in time. Please try again.（基准无中文） |  |
| `new_ui_voice_i18n_socket_send_backpressure` | Network upload fell behind. Check your network and try again.（基准无中文） |  |
| `new_ui_voice_i18n_upload_backpressure` | Network upload fell behind. Please try again.（基准无中文） |  |
| `new_ui_voice_i18n_recorder_format_unsupported` | This device does not support the required voice recording format（基准无中文） |  |
| `new_ui_voice_i18n_recorder_init_failed` | Unable to initialize the microphone（基准无中文） |  |
| `new_ui_voice_i18n_recorder_mic_busy` | Microphone is unavailable and may be in use by another app（基准无中文） |  |
| `new_ui_voice_i18n_recorder_read_failed` | Failed to read from the microphone（基准无中文） |  |
| `new_ui_voice_i18n_recording_too_long` | Recording exceeds the maximum length（基准无中文） |  |
| `new_ui_voice_i18n_no_audio_recorded` | No audio was recorded. Please try again.（基准无中文） |  |
| `new_ui_voice_i18n_no_speech_recognized` | No speech detected. Please try again.（基准无中文） |  |
| `new_ui_voice_i18n_playback_no_readable_text` | This message has no readable text（基准无中文） |  |
| `new_ui_voice_i18n_playback_text_too_long` | The text is too long. Choose a shorter answer to read aloud.（基准无中文） |  |
| `new_ui_voice_i18n_config_required_field` | Please configure %1$s first（基准无中文） | `%1$s` |
| `new_ui_voice_i18n_config_tts_required` | Please configure speech synthesis in Settings first（基准无中文） |  |
| `new_ui_voice_i18n_tts_provider_not_selected` | Please select a speech synthesis service first（基准无中文） |  |
| `new_ui_voice_i18n_tts_uses_segmented_streaming` | The current speech service uses segmented streaming synthesis（基准无中文） |  |
| `new_ui_voice_i18n_asr_requires_streaming` | The current speech service requires streaming recognition（基准无中文） |  |
| `new_ui_voice_i18n_config_style_too_long` | Keep the reading style within 500 characters（基准无中文） |  |
| `new_ui_voice_i18n_config_minimax_speed_range` | MiniMax speaking speed must be between 0.5x and 2x（基准无中文） |  |
| `new_ui_voice_i18n_config_oss_bucket_prefix_invalid` | Check your OSS bucket name and directory prefix（基准无中文） |  |
| `new_ui_voice_i18n_config_base_url_invalid` | Base URL must be an HTTPS URL without credentials or query parameters（基准无中文） |  |
| `new_ui_voice_i18n_oss_endpoint_invalid` | OSS endpoint must be a standard regional domain without a path or port（基准无中文） |  |
| `new_ui_voice_i18n_oss_pending_cleanup_limit` | Too many recordings are pending cleanup. Check OSS delete permissions and restart Baicodex.（基准无中文） |  |
| `new_ui_voice_i18n_oss_cleanup_record_failed` | Unable to record recording cleanup info（基准无中文） |  |
| `new_ui_voice_i18n_field_voice` | a voice（基准无中文） |  |
| `new_ui_voice_i18n_field_qwen_tts_api_key` | Qwen TTS API Key（基准无中文） |  |
| `new_ui_voice_i18n_field_doubao_tts_credentials` | Doubao TTS credentials（基准无中文） |  |
| `new_ui_voice_i18n_field_doubao_app_id` | Doubao App ID（基准无中文） |  |
| `new_ui_voice_i18n_field_gemini_tts_api_key` | Gemini TTS API Key（基准无中文） |  |
| `new_ui_voice_i18n_field_minimax_tts_api_key` | MiniMax TTS API Key（基准无中文） |  |
| `new_ui_voice_i18n_field_mimo_tts_api_key` | MiMo TTS API Key（基准无中文） |  |
| `new_ui_voice_i18n_field_deepseek_tts_api_key` | DeepSeek TTS API Key（基准无中文） |  |
| `new_ui_voice_i18n_field_mimo_asr_api_key` | MiMo recognition API Key（基准无中文） |  |
| `new_ui_voice_i18n_field_deepseek_asr_api_key` | DeepSeek recognition API Key（基准无中文） |  |
| `new_ui_voice_i18n_field_doubao_asr_credentials` | Doubao recognition credentials（基准无中文） |  |
| `new_ui_voice_i18n_field_qwen_asr_api_key` | Qwen recognition API Key（基准无中文） |  |
| `new_ui_voice_i18n_field_oss_bucket` | OSS Bucket（基准无中文） |  |
| `new_ui_voice_i18n_field_oss_region` | OSS region（基准无中文） |  |
| `new_ui_voice_i18n_field_oss_access_key_id` | OSS AccessKey ID（基准无中文） |  |
| `new_ui_voice_i18n_field_oss_access_key_secret` | OSS AccessKey Secret（基准无中文） |  |
| `new_ui_voice_i18n_refiner_chat_model_required` | Please configure a chat model first（基准无中文） |  |
| `new_ui_voice_i18n_refiner_returned_tool_call` | Proofreading model returned a tool call（基准无中文） |  |
| `new_ui_voice_i18n_refiner_incomplete_response` | Proofreading model returned an incomplete response（基准无中文） |  |
| `new_ui_voice_i18n_qwen_asr_failed` | Qwen recognition failed. Check model permissions and configuration.（基准无中文） |  |
| `new_ui_voice_i18n_qwen_asr_connection_ended_early` | Qwen recognition connection closed unexpectedly（基准无中文） |  |
| `new_ui_voice_i18n_file_transcription_invalid_task_id` | Invalid file transcription task ID（基准无中文） |  |
| `new_ui_voice_i18n_qwen_file_transcription_failed` | Qwen file transcription failed. Check service permissions.（基准无中文） |  |
| `new_ui_voice_i18n_file_transcription_unknown_status` | File transcription returned an unknown task status（基准无中文） |  |
| `new_ui_voice_i18n_qwen_tts_failed` | Qwen speech synthesis failed. Check your configuration.（基准无中文） |  |
| `new_ui_voice_i18n_qwen_tts_stream_failed` | Qwen speech synthesis failed. Check model permissions and configuration.（基准无中文） |  |
| `new_ui_voice_i18n_qwen_tts_connection_ended_early` | Qwen speech synthesis connection closed unexpectedly（基准无中文） |  |
| `new_ui_voice_i18n_doubao_asr_invalid_frame` | Doubao recognition returned an invalid audio protocol frame（基准无中文） |  |
| `new_ui_voice_i18n_doubao_asr_failed_code` | Doubao recognition failed (%1$d)（基准无中文） | `%1$d` |
| `new_ui_voice_i18n_doubao_asr_connection_ended_early` | Doubao recognition connection closed unexpectedly（基准无中文） |  |
| `new_ui_voice_i18n_doubao_tts_invalid_frame` | Doubao speech synthesis returned an invalid protocol frame（基准无中文） |  |
| `new_ui_voice_i18n_doubao_tts_failed_code` | Doubao speech synthesis failed (%1$d)（基准无中文） | `%1$d` |
| `new_ui_voice_i18n_doubao_tts_stream_failed` | Doubao speech synthesis failed. Check the voice and service configuration.（基准无中文） |  |
| `new_ui_voice_i18n_doubao_tts_connection_ended_early` | Doubao speech synthesis connection closed unexpectedly（基准无中文） |  |
| `new_ui_voice_i18n_deepseek_asr_size_limit` | Recording exceeds DeepSeek recognition 8 MiB limit（基准无中文） |  |
| `new_ui_voice_i18n_deepseek_asr_failed` | DeepSeek speech recognition failed. Check service permissions and configuration.（基准无中文） |  |
| `new_ui_voice_i18n_deepseek_asr_invalid_result` | DeepSeek did not return a valid recognition result（基准无中文） |  |
| `new_ui_voice_i18n_deepseek_tts_stream_char_limit` | Text exceeds the DeepSeek streaming session character limit（基准无中文） |  |
| `new_ui_voice_i18n_deepseek_tts_content_filter` | DeepSeek could not synthesize this text. Adjust it and try again.（基准无中文） |  |
| `new_ui_voice_i18n_deepseek_tts_invalid_input` | Invalid DeepSeek speech synthesis parameters or text（基准无中文） |  |
| `new_ui_voice_i18n_deepseek_tts_failed_code` | DeepSeek speech synthesis failed (%1$s)（基准无中文） | `%1$s` |
| `new_ui_voice_i18n_deepseek_tts_connection_ended_early` | DeepSeek speech synthesis connection closed unexpectedly（基准无中文） |  |
| `new_ui_voice_i18n_gemini_tts_unsupported_audio_format` | Gemini returned an unsupported audio format（基准无中文） |  |
| `new_ui_voice_i18n_gemini_tts_incomplete` | Gemini did not finish reading aloud. Shorten the text or adjust the style and try again.（基准无中文） |  |
| `new_ui_voice_i18n_gemini_tts_auth_failed` | Gemini authentication failed. Check your API Key, region, and model permissions.（基准无中文） |  |
| `new_ui_voice_i18n_gemini_tts_rate_limited` | Gemini quota exceeded or too many requests. Please try again later.（基准无中文） |  |
| `new_ui_voice_i18n_gemini_tts_failed` | Gemini speech synthesis failed. Check model permissions and configuration.（基准无中文） |  |
| `new_ui_voice_i18n_mimo_asr_size_limit` | Recording exceeds the MiMo recognition size limit（基准无中文） |  |
| `new_ui_voice_i18n_mimo_asr_failed` | MiMo speech recognition failed. Check service permissions and configuration.（基准无中文） |  |
| `new_ui_voice_i18n_mimo_asr_no_result` | MiMo did not return a recognition result（基准无中文） |  |
| `new_ui_voice_i18n_mimo_asr_incomplete` | MiMo recognition result is incomplete. Shorten the recording and try again.（基准无中文） |  |
| `new_ui_voice_i18n_mimo_asr_content_filter` | MiMo could not process this recording. Please try again.（基准无中文） |  |
| `new_ui_voice_i18n_mimo_asr_abnormal_finish` | MiMo did not complete speech recognition normally（基准无中文） |  |
| `new_ui_voice_i18n_mimo_asr_invalid_result` | MiMo returned an invalid recognition result（基准无中文） |  |
| `new_ui_voice_i18n_mimo_tts_failed` | MiMo speech synthesis failed. Check service permissions and configuration.（基准无中文） |  |
| `new_ui_voice_i18n_mimo_tts_no_audio_data` | MiMo did not return audio data（基准无中文） |  |
| `new_ui_voice_i18n_mimo_tts_invalid_audio_data` | MiMo returned invalid audio data（基准无中文） |  |
| `new_ui_voice_i18n_mimo_tts_incomplete` | MiMo speech synthesis is incomplete. Shorten the text and try again.（基准无中文） |  |
| `new_ui_voice_i18n_mimo_tts_content_filter` | MiMo could not synthesize this text. Adjust it and try again.（基准无中文） |  |
| `new_ui_voice_i18n_mimo_tts_unknown_status` | MiMo returned an unknown speech status（基准无中文） |  |
| `new_ui_voice_i18n_mimo_tts_invalid_encoding` | Invalid MiMo audio encoding（基准无中文） |  |
| `new_ui_voice_i18n_minimax_tts_invalid_status` | MiniMax returned an invalid audio status（基准无中文） |  |
| `new_ui_voice_i18n_minimax_tts_encoding_incomplete` | Incomplete MiniMax audio encoding（基准无中文） |  |
| `new_ui_voice_i18n_minimax_tts_encoding_invalid` | Invalid MiniMax audio encoding（基准无中文） |  |
| `new_ui_voice_i18n_minimax_tts_timeout` | MiniMax speech synthesis timed out. Please try again.（基准无中文） |  |
| `new_ui_voice_i18n_minimax_tts_rate_limited` | Too many MiniMax requests. Please try again later.（基准无中文） |  |
| `new_ui_voice_i18n_minimax_tts_auth_failed` | MiniMax authentication failed. Check your API Key.（基准无中文） |  |
| `new_ui_voice_i18n_minimax_tts_invalid_config` | MiniMax cannot process the current text or voice. Check your configuration.（基准无中文） |  |
| `new_ui_voice_i18n_minimax_tts_failed_code` | MiniMax speech synthesis failed (%1$d)（基准无中文） | `%1$d` |

## ui_list_details.xml

### 字符串

| key | 基准原文 | 占位符 |
| --- | --- | --- |
| `new_ui_ui_view_description` | View description（基准无中文） |  |
| `new_ui_ui_description_named` | View the description for %1$s（基准无中文） | `%1$s` |
| `new_ui_skills_more_named` | More actions for %1$s（基准无中文） | `%1$s` |
| `new_ui_tools_manage_permissions` | Manage permissions（基准无中文） |  |
| `new_ui_tools_view_enhancements` | View system enhancements（基准无中文） |  |

## 统计

- 字符串条目：`7017`
- 复数条目：`105` 个 key，展开共 `210` 行
