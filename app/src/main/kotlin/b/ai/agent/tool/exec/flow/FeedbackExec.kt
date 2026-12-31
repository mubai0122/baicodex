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
 * Executor of the feedback tool, which sends one message to the developer through the same
 * endpoint the in app feedback screen uses.
 *
 * The checks here mirror the server side rules: the category is a closed set, the body has a
 * length window and the contact address has to be a real mailbox because the developer replies
 * to it. Pure helpers stay top level so the rules can be asserted without touching the network.
 */
package b.ai.agent.tool.exec.flow
import b.ai.core.cfg.app.Cfg
import b.ai.core.model.chat.Route
import b.ai.net.api.site.Feedback
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import b.ai.agent.tool.ToolOutcome
// Shortest and longest body the server accepts, counted after trimming
internal const val FB_MIN_CHARS = 4
internal const val FB_MAX_CHARS = 2000
// Longest contact address the server keeps
internal const val FB_MAX_CONTACT = 128
// Kept in step with the mailbox check on the feedback screen
private val FB_EMAIL_RE = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")
// Normalises the category, unknown input falls back to other
internal fun fbCategory(raw: String): String =
    when (raw.trim().lowercase(Locale.ROOT)) {
        Feedback.BUG,
        "bug报告",
        "报告问题" -> Feedback.BUG
        Feedback.IDEA,
        "建议",
        "功能建议" -> Feedback.IDEA
        else -> Feedback.OTHER
    }
// Chinese label of a category, used in the outcome text and in the schema
internal fun fbCategoryLabel(category: String): String =
    when (category) {
        Feedback.BUG -> "问题反馈"
        Feedback.IDEA -> "功能建议"
        else -> "其它"
    }
// Returns null when the body is inside the accepted window, otherwise the reason it is not
internal fun fbContentError(body: String): String? {
    val n = body.trim().length
    if (n == 0) return "内容不能为空，至少写 $FB_MIN_CHARS 个字。"
    if (n < FB_MIN_CHARS) return "内容太短（$n 字），至少写 $FB_MIN_CHARS 个字。"
    if (n > FB_MAX_CHARS) return "内容太长（$n 字），最多 $FB_MAX_CHARS 个字。"
    return null
}
// Returns null when the address looks like a mailbox the developer can answer
internal fun fbContactError(mail: String): String? {
    val s = mail.trim()
    if (s.isEmpty()) return "缺少联系邮箱：开发者回复要发到这个地址。先用 ask_user 问用户要一个邮箱，再带上 contact 重试。"
    if (s.length > FB_MAX_CONTACT) return "联系邮箱太长（${s.length} 字），最多 $FB_MAX_CONTACT 个字。"
    if (!FB_EMAIL_RE.matches(s)) return "联系邮箱格式不对：「$s」不像一个邮箱地址。"
    return null
}
// Contact to send: the explicit argument wins, the stored address on the feedback screen is next
internal fun fbResolveContact(arg: String): String =
    arg.trim().ifEmpty { Cfg.fbEmail.trim() }
// Outcome text after the server accepted one submitted item
internal fun fbDoneText(id: Int, category: String): String =
    "已提交给开发者：编号 #$id（${fbCategoryLabel(category)}）。开发者回复后会显示在应用的反馈页。" +
        "不要反复提交同一条内容，同一台设备 60 秒内只能提交一条。"
// Outcome text when the submit failed, keeps the server message so the model can explain it
internal fun fbFailText(reason: String): String {
    val r = reason.trim().ifEmpty { "未知错误" }
    return if (r.contains("太快")) "提交失败：$r。等 60 秒以后再说，别立刻重试。"
    else "提交失败：$r"
}
internal fun feedback(a: JSONObject): ToolOutcome {
    val category = fbCategory(a.optString("category"))
    val body = a.optString("content").trim()
    fbContentError(body)?.let { return ToolOutcome(false, it, Route.SANDBOX) }
    val contact = fbResolveContact(a.optString("contact"))
    fbContactError(contact)?.let { return ToolOutcome(false, it, Route.SANDBOX) }
    // The endpoint is a blocking HTTP call, keep it off the caller thread the same way mmRun does
    val r =
        runCatching {
            runBlocking(Dispatchers.IO) { Feedback.submit(category, body, contact) }
        }
    return r.fold(
        onSuccess = { id ->
            if (id <= 0) ToolOutcome(false, fbFailText("服务端没有返回编号"), Route.SANDBOX)
            else ToolOutcome(true, fbDoneText(id, category), Route.SANDBOX)
        },
        onFailure = { e ->
            ToolOutcome(false, fbFailText(e.message ?: e.javaClass.simpleName), Route.SANDBOX)
        },
    )
}