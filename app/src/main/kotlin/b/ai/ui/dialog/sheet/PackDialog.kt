/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:19
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.dialog.sheet

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.R
import b.ai.core.cfg.secret.Secret
import b.ai.core.plugin.skill.SkillFn
import b.ai.core.plugin.skill.SkillPack
import b.ai.core.plugin.skill.SkillPacks
import b.ai.native.script.Dsl
import b.ai.net.api.llm.text
import b.ai.ui.glass.fx.glassScrollState
import b.ai.ui.glass.fx.liquidBg
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.DangerRed
import b.ai.ui.theme.SurfaceMuted
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.widget.base.Field
import b.ai.ui.widget.base.GhostButton
import b.ai.ui.widget.base.tap
import java.io.File
import org.json.JSONArray
import org.json.JSONObject
import b.ai.ui.dialog.ScrimCard

@Composable
fun PackDialog(pack: SkillPack, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val dir = pack.dir
    var readme by remember(pack.id) { mutableStateOf(pack.readme) }
    var json by
        remember(pack.id) {
            mutableStateOf(runCatching { File(dir, "skill.json").readText() }.getOrDefault(""))
        }
    var tplOf by remember { mutableStateOf("") }
    var tpl by remember { mutableStateOf("") }
    var tip by remember { mutableStateOf("") }
    var secrets by remember { mutableStateOf(Secret.all()) }

    val need = remember(pack.id) { pack.funcs.flatMap { SkillPacks.secretsOf(it.body) }.distinct() }

    fun save(f: File, text: String) {
        tip =
            runCatching {
                f.parentFile?.mkdirs()
                f.writeText(text)
                SkillPacks.reload(ctx)
                ctx.getString(R.string.pk_saved)
            }
                .getOrElse { ctx.getString(R.string.pk_bad, it.message ?: "?") }
    }

    ScrimCard(onDismiss = onClose) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                pack.name.ifBlank { pack.id },
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary,
            )
            Spacer(Modifier.width(8.dp))
            Text(
                pack.id,
                fontSize = 10.sp,
                color = TextSecondary,
                fontFamily = FontFamily.Monospace,
            )
            Spacer(Modifier.weight(1f))
            Text(
                stringResource(R.string.pk_close),
                fontSize = 11.sp,
                color = TextSecondary,
                modifier =
                    Modifier.liquidBg(RoundedCornerShape(8.dp), tint = SurfaceMuted)
                        .tap { onClose() }
                        .padding(horizontal = 10.dp, vertical = 5.dp),
            )
        }
        Text(
            stringResource(R.string.pk_dir, dir.ifBlank { "-" }),
            fontSize = 9.sp,
            color = TextSecondary,
            maxLines = 1,
        )
        if (tip.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(tip, fontSize = 10.sp, color = TextSecondary)
        }
        Spacer(Modifier.height(8.dp))
        Box(
            Modifier.fillMaxWidth()
                .weight(1f, fill = false)
                .heightIn(max = 430.dp)
                .verticalScroll(glassScrollState()),
        ) {
            Column {
                Text(
                    stringResource(R.string.pk_fns, pack.funcs.size),
                    fontSize = 12.sp,
                    color = TextPrimary,
                )
                pack.funcs.forEach { f ->
                    FnBlock(
                        f = f,
                        editing = tplOf == f.name,
                        tpl = tpl,
                        onTpl = { tpl = it },
                        onEdit = {
                            if (tplOf == f.name) {
                                tplOf = ""
                            } else {
                                tplOf = f.name
                                tpl = f.body
                            }
                        },
                        onSave = {
                            val err = Dsl.lint(tpl, f.kind, f.params)
                            if (err != null) tip = ctx.getString(R.string.pk_bad, err)
                            else save(File(File(dir, "function"), f.file), tpl)
                        },
                    )
                }

                if (need.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        stringResource(R.string.pk_secret_need),
                        fontSize = 12.sp,
                        color = TextPrimary,
                    )
                    need.forEach { n ->
                        SecretRow(n, secrets[n].orEmpty()) { v ->
                            Secret.put(n, v)
                            secrets = Secret.all()
                            tip = ctx.getString(R.string.pk_saved)
                        }
                    }
                }

                if (dir.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Field(
                        stringResource(R.string.pk_readme),
                        readme,
                        { readme = it },
                        singleLine = false,
                        minLines = 5,
                    )
                    GhostButton(stringResource(R.string.pk_save), Modifier.height(32.dp)) {
                        save(File(dir, "README.md"), readme)
                    }
                    Spacer(Modifier.height(8.dp))
                    Field(
                        stringResource(R.string.pk_json),
                        json,
                        { json = it },
                        singleLine = false,
                        minLines = 6,
                    )
                    GhostButton(stringResource(R.string.pk_save), Modifier.height(32.dp)) {
                        val err = checkJson(dir, json)
                        if (err != null) tip = ctx.getString(R.string.pk_bad, err)
                        else save(File(dir, "skill.json"), json)
                    }
                }
            }
        }
    }
}

@Composable
private fun FnBlock(
    f: SkillFn,
    editing: Boolean,
    tpl: String,
    onTpl: (String) -> Unit,
    onEdit: () -> Unit,
    onSave: () -> Unit,
) {
    Column(
        Modifier.fillMaxWidth()
            .padding(top = 8.dp)
            .liquidBg(RoundedCornerShape(10.dp), tint = SurfaceMuted)
            .padding(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(f.name, fontSize = 12.sp, color = TextPrimary, fontFamily = FontFamily.Monospace)
            Spacer(Modifier.width(6.dp))
            Text(f.kind, fontSize = 9.sp, color = TextSecondary)
            Spacer(Modifier.weight(1f))
            Text(
                stringResource(R.string.pk_edit),
                fontSize = 10.sp,
                color = AccentBlue,
                modifier =
                    Modifier.liquidBg(RoundedCornerShape(8.dp), tint = SurfaceMuted)
                        .tap { onEdit() }
                        .padding(horizontal = 8.dp, vertical = 3.dp),
            )
        }
        Text(
            if (f.params.isEmpty()) stringResource(R.string.pk_no_param)
            else stringResource(R.string.pk_params, f.params.entries.joinToString("、") { it.key }),
            fontSize = 9.sp,
            color = TextSecondary,
            maxLines = 2,
        )
        if (f.bad.isNotEmpty()) Text(f.bad, fontSize = 9.sp, color = DangerRed)
        if (editing) {
            Spacer(Modifier.height(6.dp))
            Field(
                stringResource(R.string.pk_tpl, f.file),
                tpl,
                onTpl,
                singleLine = false,
                minLines = 6,
            )
            GhostButton(stringResource(R.string.pk_save), Modifier.height(30.dp)) { onSave() }
        }
    }
}

@Composable
private fun SecretRow(name: String, value: String, onSave: (String) -> Unit) {
    var v by remember(name, value) { mutableStateOf("") }
    Column {
        Field(
            if (value.isEmpty()) name else "$name（••••${value.takeLast(4)}）",
            v,
            { v = it },
            secret = true,
        )
        if (value.isEmpty()) {
            Text(stringResource(R.string.pk_secret_miss, name), fontSize = 9.sp, color = DangerRed)
        }
        GhostButton(stringResource(R.string.pk_secret_save), Modifier.height(30.dp)) { onSave(v) }
    }
}

private fun checkJson(dir: String, text: String): String? = runCatching {
    val o = JSONObject(text)
    val arr = o.optJSONArray("funcs") ?: JSONArray()
    for (i in 0 until arr.length()) {
        val f = arr.optJSONObject(i) ?: continue
        val name = f.optString("name").trim()
        if (name.isEmpty()) continue
        val kind = f.optString("kind").trim().ifEmpty { "cmd" }
        val file = f.optString("file").trim().ifEmpty { "$name.js" }
        val ps = LinkedHashMap<String, String>()
        f.optJSONObject("params")?.let { p -> p.keys().forEach { k -> ps[k] = p.optString(k) } }
        val body =
            runCatching { File(File(dir, "function"), file).readText() }.getOrNull()
                ?: throw IllegalStateException("缺 function/$file")
        Dsl.lint(body, kind, ps)?.let { throw IllegalStateException("$name: $it") }
    }
    null
}
    .getOrElse { it.message ?: "?" }
