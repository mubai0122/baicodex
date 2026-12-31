/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-29 19:40:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Icon prefix table for the settings section titles.
 *
 * Every level one heading in the settings tree owns a stock material icon so the prefix switch can
 * turn a plain heading into an icon plus text row. The table is keyed by the heading string
 * resource, which is stable across locales, and the two brand headings that are typed as literals
 * get their own table.
 */
package b.ai.ui.widget.base.set

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddModerator
import androidx.compose.material.icons.filled.AddReaction
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AltRoute
import androidx.compose.material.icons.filled.Api
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Article
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoAwesomeMotion
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.BatterySaver
import androidx.compose.material.icons.filled.BlurOn
import androidx.compose.material.icons.filled.Brightness4
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.Compress
import androidx.compose.material.icons.filled.CropSquare
import androidx.compose.material.icons.filled.DataObject
import androidx.compose.material.icons.filled.DeveloperBoard
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.FontDownload
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Gesture
import androidx.compose.material.icons.filled.GppGood
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Handyman
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Input
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Label
import androidx.compose.material.icons.filled.Lan
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.ListAlt
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.ManageSearch
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.OnDeviceTraining
import androidx.compose.material.icons.filled.Output
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PrecisionManufacturing
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShortText
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.TextSnippet
import androidx.compose.material.icons.filled.TipsAndUpdates
import androidx.compose.material.icons.filled.Troubleshoot
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.UnfoldLess
import androidx.compose.material.icons.filled.Upcoming
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material.icons.filled.ViewSidebar
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material.icons.filled.Webhook
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material.icons.filled.WifiFind
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.ui.graphics.vector.ImageVector
import b.ai.R

// Heading string resource to icon, one entry per level one settings heading
internal val SeSecIcons: Map<Int, ImageVector> =
    mapOf(
        R.string.se_001 to Icons.Filled.Memory,
        R.string.se_002 to Icons.Filled.Chat,
        R.string.se_003 to Icons.Filled.Palette,
        R.string.se_004 to Icons.Filled.BarChart,
        R.string.se_005 to Icons.Filled.Extension,
        R.string.se_006 to Icons.Filled.Info,
        R.string.se_007 to Icons.Filled.Tune,
        R.string.se_011 to Icons.Filled.AutoAwesome,
        R.string.se_013 to Icons.Filled.Psychology,
        R.string.se_017 to Icons.Filled.Input,
        R.string.se_021 to Icons.Filled.Forum,
        R.string.se_023 to Icons.Filled.Folder,
        R.string.se_025 to Icons.Filled.GppGood,
        R.string.se_027 to Icons.Filled.Security,
        R.string.se_029 to Icons.Filled.Science,
        R.string.se_030 to Icons.Filled.Brightness4,
        R.string.se_032 to Icons.Filled.FontDownload,
        R.string.se_033 to Icons.Filled.TextFields,
        R.string.se_035 to Icons.Filled.ShortText,
        R.string.se_037 to Icons.Filled.Gesture,
        R.string.se_044 to Icons.Filled.Schedule,
        R.string.se_047 to Icons.Filled.SmartToy,
        R.string.se_048 to Icons.Filled.EditNote,
        R.string.se_049 to Icons.Filled.Extension,
        R.string.se_050 to Icons.Filled.Handyman,
        R.string.se_090 to Icons.Filled.Compress,
        R.string.se_167 to Icons.Filled.Language,
        R.string.se_169 to Icons.Filled.Face,
        R.string.se_252 to Icons.Filled.Link,
        R.string.se_bg to Icons.Filled.Wallpaper,
        R.string.se_bk to Icons.Filled.Backup,
        R.string.se_bal to Icons.Filled.AccountBalanceWallet,
        R.string.se_glass_t to Icons.Filled.BlurOn,
        R.string.se_hub to Icons.Filled.Hub,
        R.string.se_hub_box to Icons.Filled.Folder,
        R.string.se_hub_mi to Icons.Filled.Sensors,
        R.string.se_hub_model3d to Icons.Filled.ViewInAr,
        R.string.se_hub_music to Icons.Filled.MusicNote,
        R.string.se_hub_qq to Icons.Filled.SmartToy,
        R.string.se_hub_rev to Icons.Filled.Handyman,
        R.string.se_hub_tool to Icons.Filled.Widgets,
        R.string.se_hw_perm to Icons.Filled.Devices,
        R.string.se_kernel_t to Icons.Filled.Memory,
        R.string.se_min_t to Icons.Filled.PictureInPictureAlt,
        R.string.se_new_style_t to Icons.Filled.NewReleases,
        R.string.se_pg_log to Icons.Filled.Article,
        R.string.se_pg_orch to Icons.Filled.AccountTree,
        R.string.se_pg_pref to Icons.Filled.TipsAndUpdates,
        R.string.se_pg_retry to Icons.Filled.Replay,
        R.string.se_pg_subagent to Icons.Filled.Groups,
        R.string.se_pg_mm to Icons.Filled.Category,
        R.string.se_pt_tab to Icons.Filled.AddModerator,
        R.string.se_run_hist to Icons.Filled.History,
        R.string.se_sec_tab to Icons.Filled.Security,
        R.string.se_tint_t to Icons.Filled.ColorLens,
        R.string.se_tool_fold_t to Icons.Filled.UnfoldLess,
        R.string.se_tool_inject to Icons.Filled.DataObject,
        R.string.se_tool_pref to Icons.Filled.Tune,
        R.string.se_tool_stamp to Icons.Filled.Label,
        R.string.se_tool_to to Icons.Filled.AccessTime,
        R.string.se_tt_title to Icons.Filled.Science,
        R.string.se_v_in_t to Icons.Filled.Mic,
        R.string.se_v_out_t to Icons.Filled.GraphicEq,
        R.string.se_aisum_t to Icons.Filled.AutoAwesomeMotion,
        R.string.se_mm_decision to Icons.Filled.Psychology,
        R.string.se_mm_search_t to Icons.Filled.ManageSearch,
        R.string.se_mm_video to Icons.Filled.Videocam,
        R.string.se_mm_voice to Icons.Filled.GraphicEq,
        R.string.se_charge_fx_t to Icons.Filled.AutoAwesome,
        R.string.skp_t to Icons.Filled.Inventory2,
        R.string.ntg_title to Icons.Filled.NotificationsActive,
        R.string.mcp_title to Icons.Filled.Api,
        R.string.upd_page_t to Icons.Filled.SystemUpdate,
        R.string.upd_list_t to Icons.Filled.History,
        R.string.rate_title to Icons.Filled.RateReview,
        R.string.wp_title to Icons.Filled.FolderOpen,
        R.string.wp_path to Icons.Filled.Folder,
        R.string.wp_tree to Icons.Filled.AccountTree,
        R.string.pre_page_t to Icons.Filled.Person,
        R.string.priv_sec_title to Icons.Filled.Lock,
        R.string.star_title to Icons.Filled.Star,
        R.string.cs2_sec_input to Icons.Filled.Input,
        R.string.cs2_sec_output to Icons.Filled.Output,
        R.string.arch_pw_switch to Icons.Filled.Lock,
        R.string.ia_sess_list to Icons.Filled.ListAlt,
        R.string.bgkeep_title to Icons.Filled.BatterySaver,
        R.string.qb_title to Icons.Filled.Speed,
        R.string.ms_provider to Icons.Filled.Business,
        R.string.ms_models_t to Icons.Filled.ListAlt,
        R.string.ms_new_cfg to Icons.Filled.Add,
        R.string.se_009 to Icons.Filled.Settings,
        R.string.qqb_ch to Icons.Filled.AltRoute,
        R.string.rev_deps to Icons.Filled.Inventory2,
        R.string.tx_0d22d46a to Icons.Filled.OnDeviceTraining,
        R.string.tx_2ecb1bb9 to Icons.Filled.PictureInPictureAlt,
        R.string.tx_366d6528 to Icons.Filled.CropSquare,
        R.string.tx_37f45cdf to Icons.Filled.AddReaction,
        R.string.tx_44e4d7a3 to Icons.Filled.Memory,
        R.string.tx_50e84fc2 to Icons.Filled.DataObject,
        R.string.tx_53528c9d to Icons.Filled.Badge,
        R.string.tx_59fee9a5 to Icons.Filled.FactCheck,
        R.string.tx_5d92b9b7 to Icons.Filled.HighQuality,
        R.string.tx_5dc7fa2b to Icons.Filled.Tune,
        R.string.tx_63edd678 to Icons.Filled.Add,
        R.string.tx_6f1c8d30 to Icons.Filled.Troubleshoot,
        R.string.tx_709d84ce to Icons.Filled.Campaign,
        R.string.tx_8456bc40 to Icons.Filled.TextFields,
        R.string.tx_85067db3 to Icons.Filled.Assessment,
        R.string.tx_8d4d4b42 to Icons.Filled.Devices,
        R.string.tx_96bfbadc to Icons.Filled.Sensors,
        R.string.tx_9e1fd27b to Icons.Filled.WifiTethering,
        R.string.tx_9f2e930a to Icons.Filled.Upcoming,
        R.string.tx_a2d86e87 to Icons.Filled.AutoFixHigh,
        R.string.tx_a75f7665 to Icons.Filled.Terminal,
        R.string.tx_ae6b6416 to Icons.Filled.TextSnippet,
        R.string.tx_bd7451f2 to Icons.Filled.Terminal,
        R.string.tx_bf77571e to Icons.Filled.WifiFind,
        R.string.tx_c0a99954 to Icons.Filled.PrivacyTip,
        R.string.tx_c2e48855 to Icons.Filled.DeveloperBoard,
        R.string.tx_ca160a43 to Icons.Filled.Settings,
        R.string.tx_d8c3355e to Icons.Filled.ListAlt,
        R.string.tx_e80c310e to Icons.Filled.Storage,
        R.string.tx_eea76d6e to Icons.Filled.Groups,
        R.string.tx_f98a8254 to Icons.Filled.MusicNote,
        R.string.tx_fd4bef54 to Icons.Filled.MonitorHeart,
        R.string.dh_engine_title to Icons.Filled.PrecisionManufacturing,
        R.string.dh_plugins_title to Icons.Filled.Extension,
        R.string.glb_conf_title to Icons.Filled.ViewInAr,
        R.string.glb_conf_sec_look to Icons.Filled.Image,
        R.string.glb_conf_sec_drawer to Icons.Filled.ViewSidebar,
        R.string.glb_conf_sec_tools to Icons.Filled.Widgets,
        R.string.m3d_engines to Icons.Filled.PrecisionManufacturing,
        R.string.md_weight_title to Icons.Filled.FormatSize,
        R.string.md_ink_title to Icons.Filled.Palette,
        R.string.md_math_title to Icons.Filled.Calculate,
        R.string.md_mm_title to Icons.Filled.Hub,
        R.string.md_chart_title to Icons.Filled.BarChart,
        R.string.md_md_blocks to Icons.Filled.ViewAgenda,
        R.string.tx_228526dc to Icons.Filled.AccountTree,
        R.string.tx_0e2af5f5 to Icons.Filled.Alarm,
        R.string.tx_41b91d77 to Icons.Filled.Lan,
        R.string.tx_31ddf4f1 to Icons.Filled.Login,
        R.string.tx_icon_title to Icons.Filled.Apps,
        R.string.tx_12eb255e to Icons.Filled.Login,
        R.string.tx_6e63dd3c to Icons.Filled.Webhook,
    )

// Two brand headings are typed as literals instead of string resources
internal val SeSecIconsText: Map<String, ImageVector> =
    mapOf(
        "A2A" to Icons.Filled.Api,
        "Shizuku" to Icons.Filled.Terminal,
    )

// Plugin group headings are named by their kind id instead of a string resource
internal val SeSecIconsKind: Map<String, ImageVector> =
    mapOf(
        "tool" to Icons.Filled.Widgets,
        "skill" to Icons.Filled.TipsAndUpdates,
        "web" to Icons.Filled.Language,
        "mcp" to Icons.Filled.Api,
        "cmd" to Icons.Filled.Terminal,
        "office" to Icons.Filled.Article,
        "agent" to Icons.Filled.SmartToy,
        "core" to Icons.Filled.Category,
    )

// The prefix switch off, or an unknown kind, keeps the plain text heading
internal fun seSecIconOfKind(switchOn: Boolean, kind: String): ImageVector? =
    if (switchOn) SeSecIconsKind[kind] else null

// The prefix switch off, or an unknown heading, keeps the plain text heading
internal fun seSecIconOn(switchOn: Boolean, textRes: Int): ImageVector? =
    if (switchOn) SeSecIcons[textRes] else null

internal fun seSecIconOfText(switchOn: Boolean, text: String): ImageVector? =
    if (switchOn) SeSecIconsText[text] else null