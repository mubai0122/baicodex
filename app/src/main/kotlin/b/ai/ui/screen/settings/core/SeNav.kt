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

import androidx.compose.runtime.mutableStateListOf
import b.ai.R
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
import top.yukonga.miuix.kmp.nav.core.NavKey

data class SePage(
    val id: String,
    val titleRes: Int,
    val subRes: Int = 0,
    val cat: Int = 0,
    val direct: Boolean = false,
    val parent: String? = null,
) : NavKey

data object SeHome : NavKey

object SeNav {
    val stack = mutableStateListOf<NavKey>(SeHome)
    val top: SePage?
        get() = stack.lastOrNull() as? SePage

    val depth: Int
        get() = stack.size - 1

    fun push(p: SePage) {
        if (top?.id == p.id) return
        stack.add(p)
    }

    fun pop(): Boolean {
        if (stack.size <= 1) return false
        stack.removeAt(stack.lastIndex)
        return true
    }

    fun clear() {
        if (stack.size > 1) stack.subList(1, stack.size).clear()
    }
}

val SePages =
    listOf(
        SePage("model_cfg", R.string.se_pg_model_cfg, R.string.se_pg_model_cfg_sub, 1),
        SePage("model_param", R.string.se_pg_model_param, R.string.se_pg_model_param_sub, 1),
        SePage("model_think", R.string.se_pg_think, R.string.se_pg_think_sub, 1),
        SePage("model_orch", R.string.se_pg_orch, R.string.se_pg_orch_sub, 1),
        SePage("model_subagent", R.string.se_pg_subagent, R.string.se_pg_subagent_sub, 1),
        SePage("model_mm", R.string.se_pg_mm, R.string.se_pg_mm_sub, 1),
        SePage("model_voice", R.string.se_pg_voice, R.string.se_pg_voice_sub, 1),
        SePage("model_mem", R.string.se_pg_mem, R.string.se_pg_mem_sub, 1),
        SePage("model_local", R.string.se_pg_local, R.string.se_pg_local_sub, 1),
        SePage("chat_ctx", R.string.se_pg_chat_ctx, R.string.se_pg_chat_ctx_sub, 0),
        SePage("chat_prompt", R.string.se_pg_prompt, R.string.se_pg_prompt_sub, 0),
        SePage("chat_inout", R.string.se_pg_inout, R.string.se_pg_inout_sub, 0),
        SePage("chat_session", R.string.se_pg_chat_session, R.string.se_pg_chat_session_sub, 0),
        SePage("chat_perm", R.string.se_pg_perm, R.string.se_pg_perm_sub, 0),
        SePage("chat_star", R.string.tx_star_page, R.string.tx_star_page_sub, 0),
        SePage("ui_look", R.string.se_pg_ui_theme, R.string.se_pg_ui_theme_sub, 2),
        SePage("ui_md", R.string.se_pg_md, R.string.se_pg_md_sub, 2),
        SePage("ui_person", R.string.se_pg_ui_person, R.string.se_pg_ui_person_sub, 2),
        SePage("ui_nav", R.string.se_pg_ui_nav, R.string.se_pg_ui_nav_sub, 2),
        SePage("ui_emoji", R.string.se_pg_emoji, R.string.se_pg_emoji_sub, 2),
        SePage(
            "ui_charge",
            R.string.se_charge_cfg_t,
            R.string.se_charge_cfg_sub,
            2,
            parent = "ui_look",
        ),
        SePage("ext_auto", R.string.se_pg_ext_auto, R.string.se_pg_ext_auto_sub, 3),
        SePage("ext_agent", R.string.se_pg_agent, R.string.se_pg_agent_sub, 3),
        SePage("ext_link", R.string.se_pg_ext_link, R.string.se_pg_ext_link_sub, 3),
        SePage("ext_tool", R.string.se_050, R.string.se_235, 3),
        SePage("ext_ws", R.string.se_pg_ext_ws, R.string.se_pg_ext_ws_sub, 3),
        SePage("ext_linux", R.string.se_pg_linux, R.string.se_pg_linux_sub, 3),
        SePage("ext_dsh", R.string.se_pg_dsh_plug, R.string.se_pg_dsh_plug_sub, 3),
        SePage("ext_hub", R.string.se_hub, R.string.se_hub_sub, 3),
        SePage("ext_toolset", R.string.se_hub_tool, R.string.se_hub_tool_sub, 3),
        SePage("ext_qqbot", R.string.se_hub_qq, R.string.se_pg_qq_sub, 3, parent = "ext_toolset"),
        SePage(
            "ext_qqbot_conf",
            R.string.qqb_conf_title,
            R.string.se_pg_qq_sub,
            3,
            parent = "ext_qqbot",
        ),
        SePage(
            "ext_modeling",
            R.string.se_hub_model3d,
            R.string.se_pg_model3d_sub,
            3,
            parent = "ext_toolset",
        ),
        SePage(
            "ext_modeling_conf",
            R.string.m3d_conf_title,
            R.string.se_pg_model3d_sub,
            3,
            parent = "ext_modeling",
        ),
        SePage(
            "ext_glb_conf",
            R.string.glb_conf_title,
            R.string.glb_conf_sub,
            3,
            parent = "ext_modeling",
        ),
        SePage("ext_rev", R.string.se_hub_rev, R.string.se_pg_rev_sub, 3, parent = "ext_toolset"),
        SePage(
            "ext_rev_conf",
            R.string.rev_conf_title,
            R.string.se_pg_rev_sub,
            3,
            parent = "ext_rev",
        ),
        SePage("ext_tooltest", R.string.se_tt_title, R.string.se_tt_sub, 3, parent = "ext_toolset"),
        SePage("ext_log", R.string.se_pg_log, R.string.se_pg_log_sub, 3),
        SePage("ext_mi", R.string.se_hub_mi, R.string.se_pg_mi_sub, 3, parent = "ext_hub"),
        SePage(
            "ext_mi_login",
            R.string.se_pg_mi_login,
            R.string.se_pg_mi_login_sub,
            3,
            parent = "ext_mi",
        ),
        SePage(
            "ext_mi_dev",
            R.string.se_pg_mi_dev,
            R.string.se_pg_mi_dev_sub,
            3,
            parent = "ext_mi",
        ),
        SePage("ext_mi_ch", R.string.se_pg_mi_ch, R.string.se_pg_mi_ch_sub, 3, parent = "ext_mi"),
        SePage("ext_music", R.string.se_hub_music, R.string.se_pg_music_sub, 3, parent = "ext_hub"),
        SePage("ext_lan", R.string.se_hub_lan, R.string.se_pg_lan_sub, 3, parent = "ext_hub"),
        SePage("ext_box", R.string.se_hub_box, R.string.se_pg_box_sub, 3, parent = "ext_hub"),
        SePage("stat", R.string.se_004, 0, 4, direct = true),
        SePage("about", R.string.se_006, 0, 5, direct = true),
        SePage("about_upd", R.string.se_054, R.string.upd_page_d, 5, parent = "about"),
        SePage("about_reset", R.string.rs_title, R.string.rs_sub, 5, parent = "about"),
    )

fun sePagesOf(cat: Int): List<SePage> = SePages.filter { it.cat == cat && it.parent == null }

fun seChildren(id: String): List<SePage> = SePages.filter { it.parent == id }

fun sePage(id: String): SePage? = SePages.firstOrNull { it.id == id }

fun seDefaultPage(cat: Int): SePage? = sePagesOf(cat).firstOrNull()

fun seCatOf(id: String): Int = sePage(id)?.cat ?: 0

val seDefaultKeyByCat = mapOf(0 to "chat_ctx", 1 to "model_cfg", 2 to "ui_look", 3 to "ext_auto")