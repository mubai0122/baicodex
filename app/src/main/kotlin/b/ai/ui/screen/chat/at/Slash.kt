/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:21
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.screen.chat.at

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.R
import b.ai.agent.run.Agent
import b.ai.ui.glass.panel.panelGlass
import b.ai.ui.screen.chat.dialog.*
import b.ai.ui.screen.chat.list.*
import b.ai.ui.screen.chat.list.diff.*
import b.ai.ui.screen.chat.list.fold.*
import b.ai.ui.screen.chat.main.*
import b.ai.ui.screen.chat.main.bar.*
import b.ai.ui.screen.chat.main.input.*
import b.ai.ui.screen.chat.main.menu.*
import b.ai.ui.screen.chat.sheet.*
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.TextSecondary
import b.ai.ui.widget.base.SectionTitle
import b.ai.ui.widget.base.tap
import top.yukonga.miuix.kmp.blur.Backdrop

data class SlashCmd(val id: String, val name: String, val desc: String)

fun slashCmds(ctx: Context) =
    listOf(
        SlashCmd("new", ctx.getString(R.string.sl_new), ctx.getString(R.string.sl_new_d)),
        SlashCmd("clear", ctx.getString(R.string.sl_clear), ctx.getString(R.string.sl_clear_d)),
        SlashCmd("comp", ctx.getString(R.string.sl_comp), ctx.getString(R.string.sl_comp_d)),
        SlashCmd("export", ctx.getString(R.string.sl_exp), ctx.getString(R.string.sl_exp_d)),
        SlashCmd("stat", ctx.getString(R.string.sl_stat), ctx.getString(R.string.sl_stat_d)),
        SlashCmd(
            "persona",
            ctx.getString(R.string.sl_persona),
            ctx.getString(R.string.sl_persona_d),
        ),
        SlashCmd("voice", ctx.getString(R.string.sl_voice), ctx.getString(R.string.sl_voice_d)),
    )

fun slashToken(input: String): String? {
    // Leading whitespace is skipped by index, trimStart would copy a huge draft on every keystroke
    var at = 0
    while (at < input.length && input[at].isWhitespace()) at++
    if (at >= input.length || input[at] != '/') return null
    // The token may not run past 40 chars, bail out before touching the rest of the draft
    if (input.length - at > 40) return null
    for (i in at until input.length) {
        val c = input[i]
        if (c == ' ' || c == '\n') return null
    }
    return input.substring(at)
}

data class SlashPick(val name: String, val label: String, val desc: String, val insert: String)

fun slashPicks(
    token: String,
    toolLabels: Map<String, String>,
    skills: List<Pair<String, String>>,
): List<SlashPick> {
    val q = token.removePrefix("/").trim()
    val hit = { s: String -> q.isEmpty() || s.contains(q, true) }
    val tools =
        toolLabels.entries
            .filter { hit(it.key) || hit(it.value) }
            .take(24)
            .map { (name, label) -> SlashPick(name, label, name, "@$name ") }
    val sk =
        skills
            .filter { hit(it.first) || hit(it.second) }
            .take(12)
            .map { (name, id) -> SlashPick(name, name, id, "@$name ") }
    return tools + sk
}

@Composable
fun SlashPanel(
    token: String,
    backdrop: Backdrop? = null,
    onPick: (SlashCmd) -> Unit,
    onPickMention: ((String) -> Unit)? = null,
) {
    val ctx = LocalContext.current
    val cmds = slashCmds(ctx)
    val q = token.removePrefix("/")
    val rows = cmds.filter { q.isEmpty() || it.name.contains(q, true) }

    val picks =
        if (onPickMention == null) emptyList()
        else
            runCatching {
                    val labels =
                        b.ai.agent.tool.Tools.all.associateWith { b.ai.agent.tool.Tools.label(it) }
                    val skills =
                        b.ai.core.plugin.skill.SkillPacks.packs.map {
                            it.name.ifBlank { it.id } to it.id
                        }
                    slashPicks(token, labels, skills)
                }
                .getOrDefault(emptyList())
    if (rows.isEmpty() && picks.isEmpty()) return

    Column(Modifier.fillMaxWidth().panelGlass(backdrop, PANEL_RADIUS)) {
        Column(Modifier.padding(horizontal = 16.dp)) {
            SectionTitle(stringResource(R.string.sl_title), stringResource(R.string.sl_sub))
            rows.forEach { c ->
                Row(
                    Modifier.fillMaxWidth().tap { onPick(c) }.padding(vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "/" + c.name,
                        fontSize = 13.sp,
                        color = AccentBlue,
                        fontWeight = FontWeight.Medium,
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(c.desc, fontSize = 11.sp, color = TextSecondary, maxLines = 1)
                }
            }
            Spacer(Modifier.height(6.dp))
        }
        if (picks.isNotEmpty()) {
            GroupTitle(stringResource(R.string.sl_picks), picks.size)
            Column(Modifier.heightIn(max = 190.dp).verticalScroll(rememberScrollState())) {
                picks.forEach { p ->
                    MentionRow(p.label, "@" + p.name) { onPickMention?.invoke(p.insert) }
                }
            }
        }
        Spacer(Modifier.height(4.dp))
    }
}

suspend fun execSlash(
    cmd: SlashCmd,
    ctx: Context,
    openTab: (Int) -> Unit,
    speak: (() -> Unit)? = null,
    persona: (() -> Unit)? = null,
): String {
    return when (cmd.id) {
        "new" -> {
            Agent.newSession()
            ""
        }
        "clear" -> {
            Agent.clearCurrent()
            ctx.getString(R.string.sl_cleared)
        }
        "comp" -> Agent.compressNow()
        "export" -> {
            val p = Agent.exportCurrent()
            if (p == null) {
                ctx.getString(R.string.sl_nothing)
            } else {
                (ctx.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager)
                    ?.setPrimaryClip(ClipData.newPlainText("bai", p))
                ctx.getString(R.string.sl_exported, p)
            }
        }
        "stat" -> {
            openTab(4)
            ""
        }
        "voice" -> {
            speak?.invoke()
            ""
        }
        "persona" -> {
            persona?.invoke()
            ""
        }
        else -> ""
    }
}