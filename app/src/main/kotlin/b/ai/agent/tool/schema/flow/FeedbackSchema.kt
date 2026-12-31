/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-31 00:00:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */
/**
 * Schema of the feedback tool.
 *
 * The parameter table mirrors the server side validation, so a call that passes these rules is
 * accepted unless the device is still inside the sixty second window.
 */
package b.ai.agent.tool.schema.flow
import org.json.JSONArray
import org.json.JSONObject
import b.ai.agent.tool.Tools
import b.ai.agent.tool.exec.flow.FB_MAX_CHARS
import b.ai.agent.tool.exec.flow.FB_MIN_CHARS
import b.ai.agent.tool.schema.fn
import b.ai.agent.tool.schema.str
internal fun feedbackSchema(arr: JSONArray) {
    arr.put(
        fn(
            Tools.FEEDBACK,
            "把一条反馈直接提交给 Baicodex 开发者，和用户在应用内「反馈」页提交的是同一条通道。\n\n" +
                "什么时候用：用户说要反馈问题、提建议、报告 bug、联系开发者，或让你把某个问题转达给作者时。" +
                "用户没有明确要求就不要主动提交。\n\n" +
                "提交前先把要说的写清楚：现象、复现步骤、机型或版本这类关键信息，别只写一句「有 bug」。" +
                "contact 是开发者回复用的邮箱，服务端必填；用户没说邮箱时先用 ask_user 问，别自己编一个。" +
                "content 会原样发给开发者，不要写 API Key、密码、token 之类的敏感信息。\n\n" +
                "同一台设备 60 秒内只能提交一条，被拒时把原因如实告诉用户，等一会儿再试，不要立刻连着重试。" +
                "提交成功后把返回的编号告诉用户，回复会出现在应用的反馈页。",
            JSONObject()
                .put("type", "object")
                .put(
                    "properties",
                    JSONObject()
                        .put(
                            "content",
                            str(
                                "反馈正文，$FB_MIN_CHARS-$FB_MAX_CHARS 字。写清现象、复现步骤和影响，" +
                                    "不要包含密钥、密码等敏感信息"
                            ),
                        )
                        .put(
                            "category",
                            JSONObject()
                                .put("type", "string")
                                .put("description", "反馈类型：bug 报问题、idea 提建议、other 其它")
                                .put(
                                    "enum",
                                    JSONArray()
                                        .put(b.ai.net.api.site.Feedback.BUG)
                                        .put(b.ai.net.api.site.Feedback.IDEA)
                                        .put(b.ai.net.api.site.Feedback.OTHER),
                                ),
                        )
                        .put(
                            "contact",
                            str(
                                "开发者回复用的邮箱地址，必填且要合法。用户已经给过就照抄，" +
                                    "没给过先用 ask_user 问用户，不要自己编"
                            ),
                        ),
                )
                .put("required", JSONArray().put("content")),
        ),
    )
}