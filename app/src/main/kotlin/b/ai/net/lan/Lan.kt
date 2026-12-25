/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:17
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.net.lan

import android.util.Log
import b.ai.core.cfg.app.Cfg
import b.ai.native.security.MiCrypto
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.NetworkInterface
import org.json.JSONObject

object Lan {
    private const val TAG = "bai.lan"
    private const val VER = 1

    @Volatile private var running = false
    private var srv: DatagramSocket? = null
    private var th: Thread? = null

    fun isRunning(): Boolean = running

    private fun hello(withTok: Boolean = false): String {
        val c = LanCfg.load()
        val o =
            JSONObject()
                .put("v", VER)
                .put("id", LanCfg.selfId())
                .put("name", c.name)
                .put("port", c.port)
                .put("a2a", if (Cfg.a2aOn) Cfg.a2aPort else 0)
        if (withTok && Cfg.a2aOn && Cfg.a2aToken.isNotEmpty()) o.put("tok", Cfg.a2aToken)
        return o.toString()
    }

    fun start(): String {
        if (running) return ""
        val c = LanCfg.load()
        if (!c.on) return "发现开关是关着的，先打开"
        val s =
            runCatching {
                DatagramSocket(null).apply {
                    reuseAddress = true
                    broadcast = true
                    bind(InetSocketAddress(c.port))
                }
            }
                .getOrNull() ?: return "端口 ${c.port} 绑不上（可能被别的应用占着）"
        srv = s
        running = true
        th =
            Thread({ loop(s) }, "lan-serve").apply {
                isDaemon = true
                start()
            }
        return ""
    }

    fun stop() {
        running = false
        runCatching { srv?.close() }
        srv = null
        th = null
    }

    private fun loop(s: DatagramSocket) {
        s.soTimeout = 800
        val buf = ByteArray(2048)
        while (running && !s.isClosed) {
            val p = DatagramPacket(buf, buf.size)
            if (runCatching { s.receive(p) }.isFailure) continue
            val text = String(p.data, 0, p.length, Charsets.UTF_8).trim()
            val reply =
                when {
                    text.startsWith("DISCOVER/1") -> "HELLO/1 " + hello()
                    text.startsWith("PAIR/1 ") -> pairIn(text.substring(7), p)
                    text.startsWith("PING/1") -> "PONG/1"
                    else -> null
                }
            if (reply != null) {
                runCatching {
                    val out = reply.toByteArray(Charsets.UTF_8)
                    s.send(DatagramPacket(out, out.size, p.address, p.port))
                }
                    .onFailure { Log.w(TAG, "回包失败: ${it.message}") }
            }
        }
    }

    private fun sha1(s: String): String = MiCrypto.sha1Hex(s.toByteArray(Charsets.UTF_8))

    private fun pairIn(raw: String, from: DatagramPacket): String {
        val o = runCatching { JSONObject(raw) }.getOrNull() ?: return "NO/1"
        val id = o.optString("id")
        if (id.isEmpty() || id == LanCfg.selfId()) return "NO/1"
        val key = sha1(LanCfg.load().code + "|" + LanCfg.selfId() + "|" + id)
        if (o.optString("key") != key) {
            Log.w(TAG, "配对请求的摘要对不上：$id")
            return "NO/1"
        }
        LanCfg.addPeer(
            LanCfg.Peer(
                id = id,
                name = o.optString("name"),
                ip = from.address?.hostAddress.orEmpty(),
                port = o.optInt("port", 8388),
                lastSeen = System.currentTimeMillis(),
                a2aPort = o.optInt("a2a", 0),
            ),
        )
        val tok = o.optString("tok")
        if (tok.isNotEmpty()) LanCfg.putPeerToken(id, tok)
        return "OK/1 " + hello(true)
    }

    fun scan(ms: Int = 2000): List<LanCfg.Peer> {
        val c = LanCfg.load()
        val s =
            runCatching {
                DatagramSocket().apply {
                    broadcast = true
                    soTimeout = 500
                }
            }
                .getOrNull() ?: return emptyList()
        val found = LinkedHashMap<String, LanCfg.Peer>()
        val deadline = System.currentTimeMillis() + ms.coerceIn(500, 10_000)
        val msg = "DISCOVER/1".toByteArray(Charsets.UTF_8)
        try {
            broadcastAddrs().forEach { addr ->
                runCatching { s.send(DatagramPacket(msg, msg.size, addr, c.port)) }
            }
            while (System.currentTimeMillis() < deadline) {
                val buf = ByteArray(2048)
                val p = DatagramPacket(buf, buf.size)
                if (runCatching { s.receive(p) }.isFailure) continue
                val text = String(p.data, 0, p.length, Charsets.UTF_8).trim()
                if (!text.startsWith("HELLO/1 ")) continue
                val o = runCatching { JSONObject(text.substring(8)) }.getOrNull() ?: continue
                val id = o.optString("id")
                if (id.isEmpty() || id == LanCfg.selfId()) continue
                found[id] =
                    LanCfg.Peer(
                        id = id,
                        name = o.optString("name"),
                        ip = p.address?.hostAddress.orEmpty(),
                        port = o.optInt("port", c.port),
                        lastSeen = System.currentTimeMillis(),
                        a2aPort = o.optInt("a2a", 0),
                    )
            }
        } finally {
            runCatching { s.close() }
        }
        return found.values.toList()
    }

    private fun broadcastAddrs(): List<InetAddress> {
        val out = ArrayList<InetAddress>()
        runCatching { out.add(InetAddress.getByName("255.255.255.255")) }
        runCatching {
            NetworkInterface.getNetworkInterfaces().toList().forEach { ni ->
                if (!ni.isUp || ni.isLoopback) return@forEach
                ni.interfaceAddresses.forEach { ia -> ia.broadcast?.let { out.add(it) } }
            }
        }
        return out.distinctBy { it.hostAddress }
    }

    fun pair(target: LanCfg.Peer, code: String): String {
        val me = LanCfg.selfId()
        val c = LanCfg.load()
        val key = sha1(code.trim() + "|" + target.id + "|" + me)
        val o =
            JSONObject()
                .put("v", VER)
                .put("id", me)
                .put("name", c.name)
                .put("port", c.port)
                .put("key", key)
                .put("a2a", if (Cfg.a2aOn) Cfg.a2aPort else 0)
        if (Cfg.a2aOn && Cfg.a2aToken.isNotEmpty()) o.put("tok", Cfg.a2aToken)
        val s =
            runCatching { DatagramSocket().apply { soTimeout = 2500 } }.getOrNull()
                ?: return "本机拿不到端口"
        val msg = ("PAIR/1 " + o.toString()).toByteArray(Charsets.UTF_8)
        val sent = runCatching {
            s.send(DatagramPacket(msg, msg.size, InetAddress.getByName(target.ip), target.port))
        }
        if (sent.isFailure) {
            runCatching { s.close() }
            return "发不出去：${target.ip} 可能不在同一网段"
        }
        val buf = ByteArray(1024)
        val p = DatagramPacket(buf, buf.size)
        val got = runCatching { s.receive(p) }.getOrNull()
        runCatching { s.close() }
        if (got == null) return "对方没回应（码不对、或对面没开发现开关）"
        val text = String(p.data, 0, p.length, Charsets.UTF_8).trim()
        if (!text.startsWith("OK/1")) return "配对码不对，或对方拒绝"
        val back = runCatching { JSONObject(text.substring(5).trim()) }.getOrNull()
        target.lastSeen = System.currentTimeMillis()
        target.a2aPort = back?.optInt("a2a", 0) ?: 0
        val tok = back?.optString("tok").orEmpty()
        if (tok.isNotEmpty()) LanCfg.putPeerToken(target.id, tok)
        LanCfg.addPeer(target)
        return ""
    }

    fun ping(peer: LanCfg.Peer): Boolean {
        val s =
            runCatching { DatagramSocket().apply { soTimeout = 1200 } }.getOrNull() ?: return false
        val msg = ("PING/1 " + LanCfg.selfId()).toByteArray(Charsets.UTF_8)
        val ok = runCatching {
            s.send(DatagramPacket(msg, msg.size, InetAddress.getByName(peer.ip), peer.port))
            val buf = ByteArray(256)
            val p = DatagramPacket(buf, buf.size)
            s.receive(p)
            String(p.data, 0, p.length, Charsets.UTF_8).startsWith("PONG")
        }
            .getOrDefault(false)
        runCatching { s.close() }
        if (ok) {
            peer.lastSeen = System.currentTimeMillis()
            LanCfg.addPeer(peer)
        }
        return ok
    }
}
