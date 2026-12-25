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
import b.ai.core.plugin.skill.Providers
import b.ai.net.api.llm.LlmClient
import b.ai.net.api.llm.text
import java.io.ByteArrayOutputStream
import org.json.JSONArray
import org.json.JSONObject

object ApiProbe {

    data class R(val ok: Boolean, val ms: Long, val reply: String, val err: String)

    data class Out(val text: R, val vision: R?, val skipped: String)

    private val BLACK: String by lazy {
        val bmp = Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(Color.BLACK)
        val bos = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.PNG, 100, bos)
        bmp.recycle()
        "data:image/png;base64," + Base64.encodeToString(bos.toByteArray(), Base64.NO_WRAP)
    }

    fun test(
        providerId: String,
        baseUrl: String,
        apiKey: String,
        model: String,
        vision: Boolean,
        protocol: String = b.ai.core.cfg.app.Cfg.modelProtocol,
    ): Out {

        val bad =
            when {
                providerId == Providers.LOCAL -> "这条是本地模型，测连通性去「本地模型」页"
                baseUrl.isBlank() -> "base_url 还没填"
                model.isBlank() -> "模型名还没填"
                else -> ""
            }
        if (bad.isNotEmpty()) return Out(R(false, 0, "", bad), null, "配置不全，两轮都没跑")

        val cli =
            LlmClient(
                baseUrl,
                apiKey,
                Providers.byId(providerId).auth,
                forceRemote = true,
                protocol = protocol,
            )
        val text = runText(cli, model)

        if (!vision) return Out(text, null, "视觉输入开关是关的，跳过图片轮")
        return Out(text, runImage(cli, model), "")
    }

    private fun runText(cli: LlmClient, model: String): R {
        val t0 = System.currentTimeMillis()
        return try {
            val msgs = JSONArray().put(JSONObject().put("role", "user").put("content", "测试测试"))
            val msg = cli.chat(model, msgs, 0.0, think = false, tools = JSONArray())
            val ms = System.currentTimeMillis() - t0
            val body = msg.text("content").trim()
            if (body.isEmpty()) R(false, ms, "", "通了但没返回正文，可能内容都放进了思考字段")
            else R(true, ms, body.take(60), "")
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
