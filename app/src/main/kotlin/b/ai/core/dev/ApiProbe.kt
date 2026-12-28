/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:07
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.core.dev

import android.graphics.Bitmap
import android.graphics.Color
import android.util.Base64
import b.ai.agent.tool.Tools
import b.ai.core.cfg.app.Cfg
import b.ai.core.plugin.skill.Providers
import b.ai.net.api.llm.LlmClient
import b.ai.net.api.llm.text
import java.io.ByteArrayOutputStream
import org.json.JSONArray
import org.json.JSONObject

object ApiProbe {

    // Round keys reported through onRound so the panel can tick each segment by name
    const val ROUND_TEXT = "text"

    const val ROUND_TOOL = "tool"

    const val ROUND_PARAM = "param"

    const val ROUND_IMAGE = "image"

    data class R(val ok: Boolean, val ms: Long, val reply: String, val err: String)

    data class Out(
        val text: R,
        val vision: R?,
        val skipped: String,
        val tools: R? = null,
        val params: R? = null,
    )

    private val BLACK: String by lazy {
        val bmp = Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(Color.BLACK)
        val bos = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.PNG, 100, bos)
        bmp.recycle()
        "data:image/png;base64," + Base64.encodeToString(bos.toByteArray(), Base64.NO_WRAP)
    }

    /**
     * Runs the checked probe rounds against one config. Rounds run in a fixed order and each
     * one reports through [onRound] before it starts, the text round also reports through
     * [onGen] on the first streamed delta so the panel can swap 发送中 to 生成中.
     */
    fun test(
        providerId: String,
        baseUrl: String,
        apiKey: String,
        model: String,
        vision: Boolean,
        protocol: String = Cfg.modelProtocol,
        tool: Boolean = false,
        params: Boolean = false,
        onRound: (String) -> Unit = {},
        onGen: (String) -> Unit = {},
        onRoundDone: (String, R) -> Unit = { _, _ -> },
    ): Out {

        val bad =
            when {
                providerId == Providers.LOCAL -> "这条是本地模型，测连通性去「本地模型」页"
                baseUrl.isBlank() -> "base_url 还没填"
                model.isBlank() -> "模型名还没填"
                else -> ""
            }
        if (bad.isNotEmpty()) return Out(R(false, 0, "", bad), null, "配置不全，一轮都没跑")

        val cli =
            LlmClient(
                baseUrl,
                apiKey,
                Providers.byId(providerId).auth,
                forceRemote = true,
                protocol = protocol,
            )

        onRound(ROUND_TEXT)
        val text = runText(cli, model) { onGen(ROUND_TEXT) }
        onRoundDone(ROUND_TEXT, text)
        val toolOut =
            if (tool) {
                onRound(ROUND_TOOL)
                runTools(cli, model).also { onRoundDone(ROUND_TOOL, it) }
            } else null
        val prmOut =
            if (params) {
                onRound(ROUND_PARAM)
                runParams(cli, model).also { onRoundDone(ROUND_PARAM, it) }
            } else null
        val visionOut =
            if (vision) {
                onRound(ROUND_IMAGE)
                runImage(cli, model).also { onRoundDone(ROUND_IMAGE, it) }
            } else null
        return Out(
            text,
            visionOut,
            if (vision) "" else "视觉输入开关是关的，跳过图片轮",
            toolOut,
            prmOut,
        )
    }

    // The text round streams so the panel can switch from 发送中 to 生成中 on the first delta
    private fun runText(cli: LlmClient, model: String, onGen: () -> Unit): R {
        val t0 = System.currentTimeMillis()
        return try {
            val msgs = JSONArray().put(JSONObject().put("role", "user").put("content", "测试测试"))
            var started = false
            val msg =
                cli.chatStream(
                    model,
                    msgs,
                    0.0,
                    think = false,
                    tools = JSONArray(),
                    onDelta = { _, _ ->
                        if (!started) {
                            started = true
                            runCatching { onGen() }
                        }
                    },
                )
            val ms = System.currentTimeMillis() - t0
            val body = msg.text("content").trim()
            if (body.isEmpty()) R(false, ms, "", "通了但没返回正文，可能内容都放进了思考字段")
            else R(true, ms, body.take(60), "")
        } catch (e: Exception) {
            R(false, System.currentTimeMillis() - t0, "", e.message ?: e.javaClass.simpleName)
        }
    }

    // The tool round ships the real tool definitions and expects the model to answer with a call
    private fun runTools(cli: LlmClient, model: String): R {
        if (!Cfg.modelToolCall) return R(false, 0, "", "工具调用开关是关的，请求里已经不带工具定义")
        val t0 = System.currentTimeMillis()
        return try {
            val msgs =
                JSONArray()
                    .put(
                        JSONObject()
                            .put("role", "user")
                            .put("content", "请调用 exec_shell 执行 echo baicodex，只调用工具，不要自己回答"),
                    )
            val msg = cli.chat(model, msgs, 0.0, think = false, tools = Tools.definitions())
            val ms = System.currentTimeMillis() - t0
            val calls = msg.optJSONArray("tool_calls") ?: JSONArray()
            if (calls.length() <= 0) {
                R(false, ms, msg.text("content").trim().take(60), "有回包但没走工具调用，模型可能不支持 function calling")
            } else {
                val name = calls.optJSONObject(0)?.optJSONObject("function")?.text("name").orEmpty()
                R(
                    true,
                    ms,
                    (if (name.isBlank()) "tool_calls" else name) + " × " + calls.length(),
                    "",
                )
            }
        } catch (e: Exception) {
            R(false, System.currentTimeMillis() - t0, "", e.message ?: e.javaClass.simpleName)
        }
    }

    // The param round replays the saved sampling knobs and the thinking switch, then wants a body
    private fun runParams(cli: LlmClient, model: String): R {
        val t0 = System.currentTimeMillis()
        return try {
            val msgs =
                JSONArray()
                    .put(JSONObject().put("role", "user").put("content", "1+1 等于几？只回答数字"))
            val temp = Cfg.temperature.takeIf { it >= 0f }?.toDouble()
            val extra = Cfg.extraParams.trim().ifBlank { null }
            val msg = cli.chat(model, msgs, temp, think = Cfg.modelReasoning, extraParams = extra)
            val ms = System.currentTimeMillis() - t0
            val body = msg.text("content").trim()
            val reason = msg.text("reasoning_content").trim()
            when {
                body.isEmpty() -> R(false, ms, "", "有回包但没有正文")
                Cfg.modelReasoning && reason.isEmpty() ->
                    R(false, ms, body.take(60), "参数被接受，但没返回 reasoning_content，推理通道可能没生效")
                else ->
                    R(
                        true,
                        ms,
                        body.take(60) + if (reason.isNotEmpty()) " · 思考 " + reason.length + " 字" else "",
                        "",
                    )
            }
        } catch (e: Exception) {
            R(false, System.currentTimeMillis() - t0, "", e.message ?: e.javaClass.simpleName)
        }
    }

    private fun runImage(cli: LlmClient, model: String): R {
        val t0 = System.currentTimeMillis()
        return try {
            val parts =
                JSONArray()
                    .put(JSONObject().put("type", "text").put("text", "这张图片是什么颜色？只回答颜色"))
                    .put(
                        JSONObject()
                            .put("type", "image_url")
                            .put("image_url", JSONObject().put("url", BLACK)),
                    )
            val msgs = JSONArray().put(JSONObject().put("role", "user").put("content", parts))
            val msg = cli.chat(model, msgs, 0.0, think = false, tools = JSONArray())
            val ms = System.currentTimeMillis() - t0
            val body = msg.text("content").trim()
            when {
                body.isEmpty() -> R(false, ms, "", "有回包但没有正文")
                body.contains("黑") || body.contains("black", true) -> R(true, ms, body.take(60), "")
                else -> R(false, ms, body.take(60), "有回复但没认出纯黑，视觉通道可能没生效")
            }
        } catch (e: Exception) {
            R(false, System.currentTimeMillis() - t0, "", e.message ?: e.javaClass.simpleName)
        }
    }
}