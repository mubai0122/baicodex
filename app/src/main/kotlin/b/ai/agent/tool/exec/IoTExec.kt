/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-15
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * LAN team, Mijia and music platform tools.
 *
 * These are the implementations behind the tool names. Every function is top level
 * internal so the facade can dispatch to them and helpers stay reachable across the
 * exec files without routing everything through the Tools object.
 */

package b.ai.agent.tool

import b.ai.core.cfg.app.Cfg
import b.ai.core.media.music.MusicCfg
import b.ai.core.model.chat.Route
import b.ai.net.api.a2a.A2aSrv
import b.ai.net.api.llm.text
import b.ai.net.lan.Lan
import b.ai.net.lan.LanCfg
import b.ai.net.lan.Team
import b.ai.net.mi.MiAuth
import b.ai.net.mi.MiHome
import b.ai.net.mi.MiStore
import b.ai.net.music.NeteaseLogin
import org.json.JSONArray
import org.json.JSONObject

/** 局域网团队协作：发现、配对、派活；peer 认名字/设备号/IP，台账里没有就现场扫一遍 */
internal fun lanTool(a: JSONObject): ToolOutcome {
    val act = a.optString("action").lowercase().trim().ifBlank { "status" }
    when (act) {
        "status", "peers" -> {
            val sb = StringBuilder(Team.self()).append('\n')
            val list = LanCfg.peers()
            if (list.isEmpty()) {
                sb.append("还没配对过设备：先 action=scan 找设备，再 action=pair 输对方配对码。")
            } else {
                sb.append("已配对 ").append(list.size).append(" 台：\n")
                list.forEach { sb.append(peerLine(it)).append('\n') }
            }
            return ToolOutcome(true, sb.toString().trim(), Route.SANDBOX)
        } //状态与台账
        "serve" -> {
            if (!a.optBoolean("on", true)) {
                Cfg.a2aOn = false
                A2aSrv.stop()
                return ToolOutcome(true, "本机已停止接活：对面再也派不进来了", Route.SANDBOX)
            }
            val port = a.optInt("port", 0).takeIf { it in 1024..65535 } ?: Cfg.a2aPort
            Cfg.a2aPort = port
            Cfg.a2aOn = true
            val msg = A2aSrv.start(port)
            if (!msg.startsWith("已监听")) {
                Cfg.a2aOn = false
                return ToolOutcome(false, "开不了接活服务：" + msg, Route.SANDBOX)
            }
            return ToolOutcome(true, "本机已在 " + A2aSrv.baseUrl() + " 接活；对面配对一次就能派活过来", Route.SANDBOX)
        } //开/关本机接活服务
        "scan" -> {
            val found = Lan.scan(a.optInt("ms", 2500))
            if (found.isEmpty()) {
                return ToolOutcome(
                    false,
                    "没扫到设备：确认两台在同一 Wi-Fi（或同一热点）、对方「允许被发现」开着；系统挡了局域网权限也会这样。",
                    Route.SANDBOX
                )
            }
            val paired = LanCfg.peers().map { it.id }.toSet()
            val sb = StringBuilder("扫到 ").append(found.size).append(" 台：\n")
            found.forEach {
                sb.append("- ").append(it.name.ifBlank { it.id }).append(' ').append(it.ip).append(':').append(it.port)
                sb.append(if (it.a2aPort > 0) " 可接活（协作端口 ${it.a2aPort}）" else " 没开协作")
                if (it.id in paired) sb.append(" 已配对")
                sb.append('\n')
            }
            sb.append("要配对就 action=pair peer=<名字或设备号> code=<对方 6 位码>")
            return ToolOutcome(true, sb.toString().trim(), Route.SANDBOX)
        } //扫同一 Wi-Fi
        "pair" -> {
            val code = a.optString("code").trim()
            if (code.isEmpty()) return ToolOutcome(false, "要对方 6 位配对码（在它「面对面团队协作」页上）", Route.SANDBOX)
            val hit = findPeer(a.optString("peer"))
                ?: return ToolOutcome(false, "扫不到「" + a.optString("peer") + "」：先 action=scan 看设备名", Route.SANDBOX)
            val err = Lan.pair(hit, code)
            if (err.isNotEmpty()) return ToolOutcome(false, err, Route.SANDBOX)
            Team.ensureServe()
            val p = LanCfg.peers().firstOrNull { it.id == hit.id } ?: hit
            return ToolOutcome(true, "配对成功：" + peerLine(p), Route.SANDBOX)
        } //配对：对端校验通过才算
        "unpair" -> {
            val p = Team.find(a.optString("peer"))
                ?: return ToolOutcome(false, "台账里没这台设备", Route.SANDBOX)
            LanCfg.removePeer(p.id)
            return ToolOutcome(true, "已解除配对：" + p.name.ifBlank { p.ip }, Route.SANDBOX)
        }
        "card" -> {
            val p = findPeer(a.optString("peer")) ?: return ToolOutcome(false, "找不到这台设备：先 action=scan", Route.SANDBOX)
            val r = Team.card(p)
            return ToolOutcome(r.ok, r.text, Route.SANDBOX)
        } //看对面能力
        "assign" -> {
            val task = a.optString("task").trim()
            if (task.isEmpty()) return ToolOutcome(false, "task 要写清楚让对面做什么，别只写「帮我看一下」", Route.SANDBOX)
            val p = findPeer(a.optString("peer")) ?: return ToolOutcome(false, "找不到这台设备：先 action=scan", Route.SANDBOX)
            Team.ensureServe()
            val r = Team.assign(p, task, a.optLong("wait", 120_000L).coerceIn(10_000L, 600_000L))
            return ToolOutcome(r.ok, r.text, Route.SANDBOX)
        } //派活并等对面大模型跑完
        "tasks" -> {
            val p = Team.find(a.optString("peer")) ?: return ToolOutcome(false, "台账里没这台设备", Route.SANDBOX)
            val r = Team.tasks(p)
            return ToolOutcome(r.ok, r.text, Route.SANDBOX)
        }
        "cancel" -> {
            val p = Team.find(a.optString("peer")) ?: return ToolOutcome(false, "台账里没这台设备", Route.SANDBOX)
            val r = Team.cancel(p, a.optString("task"))
            return ToolOutcome(r.ok, r.text, Route.SANDBOX)
        }
        else -> return ToolOutcome(
            false,
            "不认识的 action：$act（status / serve / scan / pair / peers / unpair / card / assign / tasks / cancel）",
            Route.SANDBOX
        )
    }
} //局域网协作

internal fun peerLine(p: LanCfg.Peer): String {
    val ago = p.lastSeen.takeIf { it > 0 }?.let {
        val m = (System.currentTimeMillis() - it) / 60_000
        if (m <= 0) "刚刚" else m.toString() + " 分钟前"
    } ?: "没探活过"
    val a2a = if (p.a2aPort > 0) "协作端口 " + p.a2aPort else "没开协作"
    return "- " + p.name.ifBlank { p.ip } + " " + p.ip + ":" + p.port + "，" + a2a + "，上次 " + ago + "（设备号 " + p.id + "）"
} //一行一台设备，给模型看也给人看

internal fun findPeer(key: String): LanCfg.Peer? {
    Team.find(key)?.let { return it }
    val k = key.trim()
    if (k.isEmpty()) return null
    return Lan.scan(2000).firstOrNull {
        it.id.equals(k, true) || it.name.equals(k, true) || it.ip == k || it.name.contains(k, true)
    }
} //先查台账，再现场扫

/** 米家台账：list 看本地、sync 拉云端、add 手工补（没有云端也能局域网直连） */
internal fun miDevices(a: JSONObject): ToolOutcome {
    val act = a.optString("action", "list").trim().lowercase()
    if (act == "sync") {
        val r = MiHome.sync()
        val ok = !r.startsWith("还没登录") && !r.contains("没拉到")
        return ToolOutcome(ok, r, Route.SANDBOX)
    }
    if (act == "add") {
        val did = a.optString("did").trim()
        val ip = a.optString("ip").trim()
        val tok = a.optString("token").trim()
        if (did.isEmpty() || ip.isEmpty() || tok.isEmpty()) {
            return ToolOutcome(false, "add 需要 did、ip、token 三个参数", Route.SANDBOX)
        }
        val err = MiHome.addManual(did, ip, tok, a.optString("name").trim())
        return ToolOutcome(err.isEmpty(), err.ifEmpty { "已加入台账：$did @ $ip" }, Route.SANDBOX)
    }
    val rows = MiStore.load()
    val sb = StringBuilder()
    sb.append("登录态：").append(if (MiAuth.logged()) "已登录" else "未登录（只能用手工补的带 token 设备）").append('\n')
    if (rows.isEmpty()) {
        sb.append("台账里没有设备。action=sync 拉云端，或 action=add 手工补一台。")
        return ToolOutcome(true, sb.toString(), Route.SANDBOX)
    }
    sb.append("共 ${rows.size} 台：\n")
    rows.forEach { r ->
        sb.append("- ").append(r.did).append(" · ").append(r.name.ifEmpty { "未命名" })
        if (r.model.isNotEmpty()) sb.append(" · ").append(r.model)
        sb.append(" · ").append(if (r.ip.isEmpty()) "IP 未知" else r.ip)
        sb.append(" · ").append(if (r.online) "在线" else "离线")
        sb.append(" · ").append(if (MiStore.token(r.did).isEmpty()) "无 token" else "有 token")
        if (r.roomName.isNotEmpty()) sb.append(" · ").append(r.roomName)
        sb.append('\n')
    }
    return ToolOutcome(true, sb.toString().trimEnd(), Route.SANDBOX)
} //米家台账

/** 局域网扫描：只回填 IP 与在线状态，协议细节全在 C++ 侧 */
internal fun miScan(a: JSONObject): ToolOutcome {
    val ms = a.optInt("timeout", 2500).coerceIn(500, 10_000)
    if (MiStore.load().isEmpty()) {
        return ToolOutcome(false, "台账里没有设备，先 mijia_devices 的 sync / add", Route.SANDBOX)
    }
    val hit = MiHome.lanScan(ms)
    val t = if (hit == 0) {
        "扫了 ${ms}ms，没有设备应答（不在同一网段，或设备没开局域网协议）"
    } else {
        "扫到 $hit 台，IP 已回填台账"
    }
    return ToolOutcome(true, t, Route.SANDBOX)
} //局域网扫描

/** 米家设备标识：优先 did；没给就用 name 去台账里找（模型常只记得设备名） */
internal fun miDidOf(a: JSONObject): String {
    val raw = a.optString("did").trim().ifEmpty { a.optString("name").trim() }
    if (raw.isEmpty()) return ""
    //长得像 did（纯数字 / 长十六进制）就直接用，不必查台账
    if (raw.matches(Regex("^-?[0-9]+$")) || raw.matches(Regex("^[0-9a-fA-F]{8,}$"))) return raw
    val rows = runCatching { MiStore.load() }.getOrElse { emptyList() }
    return rows.firstOrNull { it.did == raw }?.did
        ?: rows.firstOrNull { it.name.equals(raw, true) }?.did
        ?: rows.firstOrNull { it.name.isNotEmpty() && (it.name.contains(raw) || raw.contains(it.name)) }?.did
        ?: raw
} //设备标识

/** 读属性：局域网优先、云端兜底都是 MiHome 内部的事，这里只报结果 */
internal fun miRead(a: JSONObject): ToolOutcome {
    val did = miDidOf(a)
    if (did.isEmpty()) return ToolOutcome(false, "缺少 did（或 name），先调 mijia_devices 拿", Route.SANDBOX)
    val siid = a.optInt("siid", -1)
    val piid = a.optInt("piid", -1)
    if (siid < 0 || piid < 0) return ToolOutcome(false, "siid / piid 必须是非负整数", Route.SANDBOX)
    val v = MiHome.read(did, siid, piid)
        ?: return ToolOutcome(false, "读不到属性（设备离线、token 失效，或云端没登录）", Route.SANDBOX)
    return ToolOutcome(true, "did=$did siid=$siid piid=$piid → $v", Route.SANDBOX)
} //读属性

/** 写属性：会真改设备状态，计划模式下已被 Tools.PLAN_OFF 拦掉 */
internal fun miWrite(a: JSONObject): ToolOutcome {
    val did = miDidOf(a)
    if (did.isEmpty()) return ToolOutcome(false, "缺少 did（或 name），先调 mijia_devices 拿", Route.SANDBOX)
    val siid = a.optInt("siid", -1)
    val piid = a.optInt("piid", -1)
    if (siid < 0 || piid < 0) return ToolOutcome(false, "siid / piid 必须是非负整数", Route.SANDBOX)
    val v = valueOf(a.optString("value"))
    val err = MiHome.write(did, siid, piid, v)
    return ToolOutcome(err == null, err ?: "已写入：did=$did siid=$siid piid=$piid = $v", Route.SANDBOX)
} //写属性

/** 调动作：args 支持 JSON 数组与逗号分隔两种写法 */
internal fun miAction(a: JSONObject): ToolOutcome {
    val did = miDidOf(a)
    if (did.isEmpty()) return ToolOutcome(false, "缺少 did（或 name），先调 mijia_devices 拿", Route.SANDBOX)
    val siid = a.optInt("siid", -1)
    val aiid = a.optInt("aiid", -1)
    if (siid < 0 || aiid < 0) return ToolOutcome(false, "siid / aiid 必须是非负整数", Route.SANDBOX)
    val err = MiHome.action(did, siid, aiid, argsOf(a.optString("args")))
    return ToolOutcome(err == null, err ?: "动作已下发：did=$did siid=$siid aiid=$aiid", Route.SANDBOX)
} //调动作

/** 参数值按内容转类型：设备对 true / 数字 / 字符串是三种不同的东西，糊成字符串会被拒 */
internal fun valueOf(raw: String): Any {
    val s = raw.trim()
    s.lowercase().toBooleanStrictOrNull()?.let { return it }
    s.toLongOrNull()?.let { return it }
    s.toDoubleOrNull()?.let { return it }
    return s
} //值转型

/** 动作参数表：优先按 JSON 数组解析，否则按逗号切；空串给空表 */
internal fun argsOf(raw: String): List<Any> {
    val s = raw.trim()
    if (s.isEmpty()) return emptyList()
    if (s.startsWith("[")) {
        val arr = runCatching { JSONArray(s) }.getOrNull() ?: return emptyList()
        return (0 until arr.length()).map { i ->
            when (val v = arr.opt(i)) {
                is Number -> v
                is Boolean -> v
                null -> ""
                else -> v.toString()
            }
        }
    }
    return s.split(',').map { valueOf(it) }
} //动作参数表

/** 平台标识：认 id，也认中文名与网易 / qq / 酷我 这类简写 */
internal fun platOf(raw: String): String? {
    val s = raw.trim().lowercase()
    if (s.isEmpty()) return null
    MusicCfg.PLATS.keys.firstOrNull { it == s }?.let { return it }
    return MusicCfg.PLATS.keys.firstOrNull { id ->
        val name = MusicCfg.PLATS[id].orEmpty().lowercase()
        name.contains(s) || s.contains(id)
    }
} //平台标识

/** 音质档位：认全称，也认 128 / 192 / 320 / 无损 这种简写 */
internal fun qualityOf(raw: String): String? {
    val s = raw.trim().lowercase()
    if (s.isEmpty()) return null
    MusicCfg.QUALITIES.firstOrNull { it.lowercase().contains(s) }?.let { return it }
    return when {
        s.contains("无损") || s == "lossless" -> MusicCfg.QUALITIES[3]
        s.contains("320") -> MusicCfg.QUALITIES[2]
        s.contains("192") -> MusicCfg.QUALITIES[1]
        s.contains("128") -> MusicCfg.QUALITIES[0]
        else -> null
    }
} //音质档位

/** 平台现状：顺序即优先级，登录态只说有没有、不说内容 */
internal fun musicText(c: MusicCfg.Cfg): String {
    val sb = StringBuilder("音质：").append(c.quality).append('\n')
    sb.append("优先级与启用：\n")
    c.order.forEachIndexed { i, id ->
        val ck = if (MusicCfg.cookie(id).isEmpty()) "未登录" else "已登录"
        sb.append(i + 1).append(". ").append(MusicCfg.PLATS[id].orEmpty())
            .append(" · ").append(if (c.on[id] == true) "启用" else "关")
            .append(" · ").append(ck).append('\n')
    }
    sb.append("缓存：").append(MusicCfg.sizeText(MusicCfg.cacheSize()))
    return sb.toString().trimEnd()
} //平台现状

/** 音乐平台设置：一次只让一家说话，enable 直接把别的关掉 */
internal fun musicPlats(a: JSONObject): ToolOutcome {
    val act = a.optString("action", "list").trim().lowercase()
    val c = MusicCfg.load()
    if (act == "list" || act.isEmpty()) return ToolOutcome(true, musicText(c), Route.SANDBOX)
    if (act == "quality") {
        val q = qualityOf(a.optString("quality"))
            ?: return ToolOutcome(false, "音质只认：" + MusicCfg.QUALITIES.joinToString(" / "), Route.SANDBOX)
        val err = MusicCfg.save(MusicCfg.Cfg(c.order, c.on, q))
        return ToolOutcome(err.isEmpty(), err.ifEmpty { "音质改成 $q" }, Route.SANDBOX)
    }
    val id = platOf(a.optString("plat"))
    val keys = MusicCfg.PLATS.keys.joinToString(" / ")
    if (id == null) return ToolOutcome(false, "plat 只认 $keys，也可以写中文名", Route.SANDBOX)
    val name = MusicCfg.PLATS[id].orEmpty()
    if (act == "up") {
        val err = MusicCfg.moveUp(id)
        return ToolOutcome(err.isEmpty(), err.ifEmpty { "$name 已上移一位" }, Route.SANDBOX)
    }
    if (act == "disable") {
        if (c.on[id] != true) return ToolOutcome(true, "$name 本来就是关的", Route.SANDBOX)
        if (c.on.count { it.value } <= 1) {
            return ToolOutcome(false, "至少要留一个启用的平台", Route.SANDBOX)
        }
        val on = LinkedHashMap(c.on)
        on[id] = false
        val err = MusicCfg.save(MusicCfg.Cfg(c.order, on, c.quality))
        return ToolOutcome(err.isEmpty(), err.ifEmpty { "$name 已关闭" }, Route.SANDBOX)
    }
    if (act != "enable") return ToolOutcome(false, "action 只认 list / enable / disable / quality / up", Route.SANDBOX)
    val on = LinkedHashMap<String, Boolean>()
    MusicCfg.PLATS.keys.forEach { on[it] = it == id }
    val err = MusicCfg.save(MusicCfg.Cfg(c.order, on, c.quality))
    return ToolOutcome(err.isEmpty(), err.ifEmpty { "$name 已设为唯一启用" }, Route.SANDBOX)
} //平台设置

/** 登录态：网易云能真登录（验证码 / cookie 校验），其它平台先只存 cookie */
internal fun musicLogin(a: JSONObject): ToolOutcome {
    val act = a.optString("action", "status").trim().lowercase()
    val id = platOf(a.optString("plat"))
    if (id == null) {
        return ToolOutcome(
            false, "plat 只认 " + MusicCfg.PLATS.keys.joinToString(" / ") + "，也可以写中文名", Route.SANDBOX
        )
    }
    val name = MusicCfg.PLATS[id].orEmpty()
    val area = a.optString("area", "86").trim().ifEmpty { "86" }
    if (act == "sms" || act == "code") {
        if (id != "netease") {
            return ToolOutcome(false, "只有网易云支持验证码登录，$name 请用 set 粘 cookie", Route.SANDBOX)
        }
        if (act == "sms") {
            val r = NeteaseLogin.sendCaptcha(a.optString("phone"), area)
            return ToolOutcome(r.isEmpty(), r.ifEmpty { "验证码已发出，转给用户" }, Route.SANDBOX)
        }
        val r = NeteaseLogin.loginByCaptcha(a.optString("phone"), a.optString("code"), area)
        return ToolOutcome(r.startsWith("登录成功"), r, Route.SANDBOX)
    }
    if (act == "verify") {
        if (id != "netease") {
            return ToolOutcome(true, "$name：凭据已存（这家还没接账号校验）", Route.SANDBOX)
        }
        val r = NeteaseLogin.me()
        val ok = !r.startsWith("未登录") && !r.startsWith("网络")
        return ToolOutcome(ok, "$name：$r", Route.SANDBOX)
    }
    if (act == "clear") {
        MusicCfg.clearCookie(id)
        return ToolOutcome(true, "$name 的登录态已清除", Route.SANDBOX)
    }
    if (act == "set") {
        val err = MusicCfg.setCookie(id, a.optString("cookie"))
        val n = MusicCfg.cookie(id).length
        return ToolOutcome(err.isEmpty(), err.ifEmpty { "$name 登录态已存加密库（$n 字符）" }, Route.SANDBOX)
    }
    val ck = MusicCfg.cookie(id)
    return ToolOutcome(true, if (ck.isEmpty()) "$name：未登录" else "$name：已存凭据（${ck.length} 字符）", Route.SANDBOX)
} //登录态

/** 缓存：size 只看占用，clear 真删并回显释放多少 */
internal fun musicCache(a: JSONObject): ToolOutcome {
    val act = a.optString("action", "clear").trim().lowercase()
    if (act == "size") {
        return ToolOutcome(true, "缓存占用 " + MusicCfg.sizeText(MusicCfg.cacheSize()), Route.SANDBOX)
    }
    val freed = MusicCfg.clearCache()
    return ToolOutcome(true, "已清空缓存，释放 " + MusicCfg.sizeText(freed), Route.SANDBOX)
} //清缓存
