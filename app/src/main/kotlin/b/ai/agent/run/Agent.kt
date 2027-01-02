/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:04
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.agent.run

import android.content.Context
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import b.ai.App
import b.ai.R
import b.ai.agent.flow.Flow
import b.ai.agent.flow.FlowRunner
import b.ai.agent.flow.Flows
import b.ai.agent.memory.Memory
import b.ai.agent.persona.Personas
import b.ai.agent.plan.PlanNotice
import b.ai.agent.plan.Plans
import b.ai.agent.sub.SubAgents
import b.ai.agent.sub.SubTask
import b.ai.agent.tool.PermPolicy
import b.ai.agent.tool.PermQuick
import b.ai.agent.tool.ToolOutcome
import b.ai.agent.tool.ToolRisk
import b.ai.agent.tool.Tools
import b.ai.core.cfg.app.AgentMode
import b.ai.core.cfg.app.Cfg
import b.ai.core.cfg.app.lang.PromptTags
import b.ai.core.cfg.emoji.Emojis
import b.ai.core.cfg.env.Env
import b.ai.core.cfg.io.AskDrafts
import b.ai.core.cfg.io.Drafts
import b.ai.core.data.db.LockHash
import b.ai.core.data.db.Repo
import b.ai.core.data.db.stat.Sums
import b.ai.core.data.profile.Profiles
import b.ai.core.dsh.sdk.DshChat
import b.ai.core.dsh.sdk.DshEv
import b.ai.core.misc.state.MainState
import b.ai.core.model.chat.ArchGate
import b.ai.core.model.chat.ChatMsg
import b.ai.core.model.chat.MsgMeta
import b.ai.core.model.chat.PinCode
import b.ai.core.model.chat.opt.PrivMode
import b.ai.core.model.chat.Route
import b.ai.core.model.chat.SessionRow
import b.ai.core.model.chat.aux.Sum
import b.ai.core.model.chat.ToolCall
import b.ai.core.model.chat.ToolCut
import b.ai.core.model.chat.WorkMode
import b.ai.core.model.voice.asr.Speak
import b.ai.core.perm.Perms
import b.ai.core.pet.say.pool.Suggests
import b.ai.core.pet.say.pool.Waifu
import b.ai.core.plugin.skill.Providers
import b.ai.core.plugin.skill.SkillPacks
import b.ai.core.plugin.skill.Workflows
import b.ai.device.fs.Workspace
import b.ai.device.sys.done.DoneNote
import b.ai.device.sys.done.doneNoteAllowed
import b.ai.device.sys.island.Island
import b.ai.device.sys.keep.Keep
import b.ai.device.sys.probe.Router
import b.ai.native.security.Mask
import b.ai.net.api.llm.LlmClient
import b.ai.net.api.llm.LlmException
import b.ai.net.api.llm.UsageParse
import b.ai.net.api.llm.text
import b.ai.net.mm.meta.MediaDesc
import b.ai.net.search.agg.Search
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import b.ai.agent.run.aux.MentionCatalog
import b.ai.agent.run.aux.RetryInfo
import b.ai.agent.run.aux.ask.AskDrop
import b.ai.agent.run.aux.ask.AskText
import b.ai.agent.run.aux.ask.AskView
import b.ai.agent.run.aux.ask.StartPick
import b.ai.agent.run.aux.ask.toView
import b.ai.agent.run.aux.keyShouldFreeze
import b.ai.agent.run.aux.mentionHint
import b.ai.agent.run.aux.nextLiveIdx
import b.ai.agent.run.aux.queueMoveBy
import b.ai.agent.run.prompt.PromptI18n
import b.ai.agent.run.prompt.PromptStore
import b.ai.agent.run.prompt.promptHead
import b.ai.agent.run.turn.Checkpoint
import b.ai.agent.run.turn.HistorySync
import b.ai.agent.run.turn.TurnSeq
import b.ai.agent.run.turn.regenAnchor

data class AskQuestion(
    val title: String,
    val options: List<String>,
    val multi: Boolean,
    val other: Boolean,
    val must: Boolean = false,
)

data class AskReq(
    val questions: List<AskQuestion>,
    val deferred: CompletableDeferred<List<String>>,
) {
    val id: String = java.util.UUID.randomUUID().toString()
}

sealed class PlanVerdict {
    data object Confirm : PlanVerdict()

    data class Revise(val note: String) : PlanVerdict()

    data object Dismiss : PlanVerdict()
}

data class PlanReq(val text: String, val deferred: CompletableDeferred<PlanVerdict>)

data class PendingTool(
    val call: ToolCall,
    val args: JSONObject,
    val route: Route,
    val risk: ToolRisk,
    val deferred: CompletableDeferred<Boolean>,
    val alwaysAsk: Boolean = false,
)

data class RunningTool(
    val seq: Long,
    val name: String,
    val args: String,
    val fromSub: Boolean = false,
    val callId: String = "",
    val argsLen: Int = 0,
    val percent: Int = -1,
    val speed: Long = 0L,
)

object Agent {
    const val ERR_MODEL = "model"
    const val ERR_PERM = "perm"
    const val ERR_ENV = "env"

    private const val COMPACT_CHUNK_CHARS = 24_000
    private const val COMPACT_MAX_PASS = 6
    var messages by MainState<List<ChatMsg>>(emptyList())
        private set

    var sessionId by MainState<String?>(null)
        private set

    var sessions by MainState<List<SessionRow>>(emptyList())
        private set

    var sessionTitle by MainState("")
        private set

    /** Privacy mode of the chat on screen; NORMAL means an ordinary stored chat */
    var privMode by MainState(PrivMode.NORMAL)
        private set

    var branchFlashId by MainState(-1L)
    var branchFlashTick by MainState(0)
    var branchFlashTaken by MainState(0)

    /** Session waiting for its password before any entry point may open it */
    var lockAskFor by MainState<String?>(null)

    /** Session whose manual unlock (lock removed) is waiting for its password */
    var lockDropFor by MainState<String?>(null)

    // One accepted password: the unlock stamp and the policy hours it was granted under
    private class Grant(val at: Long, val hours: Int)

    // Only kept in memory, so a process restart always asks for the password again
    private val lockGrants = HashMap<String, Grant>()

    // True while a verified password still covers this session under its own policy
    private fun lockGranted(id: String): Boolean {
        val g = lockGrants[id] ?: return false
        if (g.hours <= 0) return true
        return System.currentTimeMillis() - g.at <= g.hours * 3_600_000L
    }

    private fun grantLock(id: String, hours: Int) {
        lockGrants[id] = Grant(System.currentTimeMillis(), hours.coerceAtLeast(0))
    }

    private fun dropGrant(id: String) {
        lockGrants.remove(id)
    }

    /** Marker in [archAskFor] meaning the archive group itself wants to unfold */
    const val ArchGroupAsk = "#arch_group"

    /** Session id or [ArchGroupAsk] waiting for the archive password */
    var archAskFor by MainState<String?>(null)

    /** Bumped whenever the archive grant changes, so Compose observes it through MainState */
    var archGrantTick by MainState(0)
        private set

    /** Bumped when a grant lifts the group gate, the drawer unfolds by itself on a new tick */
    var archOpenTick by MainState(0)
        private set

    // Same shape as the session grant, the policy hours come from the archive setting
    private class ArchGrant(val at: Long, val hours: Int)

    // Only kept in memory, so a process restart always asks for the archive password again
    private var archGrant: ArchGrant? = null

    // Reading the tick makes Compose recompose when the grant is handed out or dropped
    private fun archGranted(): Boolean {
        // The delegated read is what subscribes Compose to grant changes
        archGrantTick
        val g = archGrant ?: return false
        return ArchGate.grantValid(g.at, g.hours, System.currentTimeMillis())
    }

    // The archive gate is only real once the switch is on and a hash was stored
    private fun archActiveNow(): Boolean = ArchGate.active(Cfg.archPwOn, Cfg.archPwHash)

    /** True while unfolding the archive group still needs the archive password */
    fun archGroupLocked(): Boolean = ArchGate.needsAsk(Cfg.archPwOn, Cfg.archPwHash, archGranted())

    /** Drawer request to unfold the protected archive group */
    fun askArchGroup() {
        if (archGroupLocked()) archAskFor = ArchGroupAsk
    }

    fun cancelArchAsk() {
        val ask = archAskFor
        archAskFor = null
        // Only the resume gate asks for the chat on screen; its content is masked until cancelled
        if (!ArchGate.cancelFallsBack(ask, sessionId, ArchGroupAsk)) return
        // The chat stays hidden behind its password, so the cancel falls back to a normal chat
        sessionId = null
        messages = emptyList()
        ensureSession()
    }

    /** Drops the archive grant; called when the switch is turned off */
    fun clearArchGrant() {
        if (archGrant == null) return
        archGrant = null
        archGrantTick = archGrantTick + 1
    }

    // Hands out the grant and runs the action the dialog was opened for
    private fun grantArch(policy: Int) {
        archGrant = ArchGrant(System.currentTimeMillis(), policy.coerceAtLeast(0))
        archGrantTick = archGrantTick + 1
        val ask = archAskFor
        archAskFor = null
        when {
            ask == ArchGroupAsk -> archOpenTick = archOpenTick + 1
            !ask.isNullOrEmpty() -> openSession(ask)
        }
    }

    /** Archive password check for the verify dialog; a correct one grants and runs the request */
    suspend fun acceptArch(password: String): Boolean {
        val ok = withContext(Dispatchers.IO) { LockHash.verify(password, Cfg.archPwHash) }
        if (!ok) return false
        grantArch(Cfg.archPwPolicy)
        return true
    }

    /** Biometric success on the archive dialog counts the same as a correct password */
    fun acceptArchBio() {
        grantArch(Cfg.archPwPolicy)
    }

    /** Turns the archive gate on and stores a freshly typed six digit password */
    fun setArchPassword(password: String) {
        if (!PinCode.accepts(password)) return
        Cfg.archPwHash = LockHash.make(password)
        Cfg.archPwOn = true
        // The password was just typed, so the group opens right away
        archGrant = ArchGrant(System.currentTimeMillis(), Cfg.archPwPolicy)
        archGrantTick = archGrantTick + 1
    }

    /** Replaces the stored archive password; the caller already verified the old one or biometry */
    fun changeArchPassword(password: String) {
        if (!PinCode.accepts(password)) return
        Cfg.archPwHash = LockHash.make(password)
        archGrant = ArchGrant(System.currentTimeMillis(), Cfg.archPwPolicy)
        archGrantTick = archGrantTick + 1
    }

    /** Turns the archive gate off, the stored hash is kept so turning it back on needs no reset */
    fun setArchEnabled(on: Boolean) {
        Cfg.archPwOn = on
        if (!on) {
            archAskFor = null
            clearArchGrant()
        }
    }

    /** Password check for the change dialog before a new archive password may be stored */
    suspend fun verifyArch(password: String): Boolean =
        withContext(Dispatchers.IO) { LockHash.verify(password, Cfg.archPwHash) }

    // True when this archived chat is still behind the archive password
    private suspend fun archBlocked(id: String): Boolean {
        if (!archActiveNow() || archGranted()) return false
        val row = withContext(Dispatchers.IO) { Repo.session(id) } ?: return false
        return row.archived
    }

    /** Called whenever the app leaves the foreground; drops grants for exit-policy locks */
    fun expireLocksOnExit() {
        lockGrants.keys.toList().forEach { id ->
            val g = lockGrants[id] ?: return@forEach
            if (g.hours <= 0) lockGrants.remove(id)
        }
        val g = archGrant
        if (g != null && g.hours <= 0) clearArchGrant()
    }

    /** Re-checks the chat on screen after a return to the foreground; masks it if it relocked */
    fun relockOnResume() {
        val sid = sessionId ?: return
        scope.launch {
            val hash = withContext(Dispatchers.IO) { Repo.lockHash(sid) }
            if (!hash.isNullOrEmpty() && !lockGranted(sid)) {
                // Hide the content behind the ask so returning to the app never leaks the chat
                messages = emptyList()
                lockAskFor = sid
                return@launch
            }
            // An archived chat falls back behind the archive password once its grant expired
            if (archBlocked(sid)) {
                messages = emptyList()
                archAskFor = sid
            }
        }
    }

    var newChatTick by MainState(0)

    private val runs = HashMap<String, Run>()

    private var curRun by MainState<Run?>(null)

    private fun runOf(id: String): Run = runs.getOrPut(id) { Run(id) }

    private fun bindRun(id: String?) {
        curRun = id?.let { runOf(it) }
        curRun?.restoreQueue()
        curRun?.restoreAsk()
    }

    internal fun uiMessages(): List<ChatMsg> = messages

    internal fun uiMessages(v: List<ChatMsg>) {
        messages = v
    }

    internal fun curSid(): String? = sessionId

    internal fun curTitle(): String = sessionTitle

    private val host: Context
        get() = App.self

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val busy: Boolean
        get() = curRun?.busy == true

    val busySince: Long
        get() = curRun?.busySince ?: 0L

    var status: String
        get() = curRun?.status ?: ""
        set(v) {
            curRun?.status = v
        }

    val streamText: String
        get() = curRun?.streamText ?: ""

    val streamReason: String
        get() = curRun?.streamReason ?: ""

    val streamThinkMs: Long
        get() = curRun?.streamThinkMs ?: 0L

    val typing: Boolean
        get() = curRun?.typing == true

    val pending: PendingTool?
        get() = curRun?.pending

    val runningTools: List<RunningTool>
        get() = curRun?.runningTools ?: emptyList()

    val ask: AskReq?
        get() = curRun?.ask

    val askPanel: AskView?
        get() = curRun?.askPanel

    val plan: PlanReq?
        get() = curRun?.plan

    val queue: List<QueuedMsg>
        get() = curRun?.queue ?: emptyList()

    val lastAppendId: Long
        get() = curRun?.lastAppendId ?: 0L

    val retry: RetryInfo?
        get() = curRun?.retry

    fun runningHere(): Boolean = curRun?.runningHere() ?: true

    fun stop() {
        curRun?.stop()
    }

    fun clearRetry() {
        curRun?.retry = null
    }

    fun cancelRetry() {
        curRun?.cancelRetry()
    }

    fun resolve(allow: Boolean, permanent: Boolean) {
        curRun?.resolve(allow, permanent)
    }

    fun answerAsk(answers: List<String>): AskDrop? {
        return curRun?.answerAsk(answers)
    }

    fun editAsk(page: Int, picked: List<List<Int>>, custom: List<String>, customOn: List<Boolean>) {
        curRun?.editAsk(page, picked, custom, customOn)
    }

    fun dropAsk() {
        curRun?.dropAsk()
    }

    fun answerPlan(v: PlanVerdict) {
        curRun?.answerPlan(v)
    }

    // /plan true and /plan false never reach the model, they only flip the rail visibility.
    // Typed before the cold start picked a chat they wait for that pick instead of being sent
    // as an ordinary message, which is what made the command look dead right after a launch.
    private fun planCmd(text: String): Boolean {
        val show = PlanNotice.parse(text) ?: return false
        val id = sessionId
        if (id != null) {
            PlanNotice.apply(host, show, id)
            return true
        }
        scope.launch {
            val s = withContext(Dispatchers.IO) { pickStartSession() }
            sessionId = s.id
            rememberPick(s.id)
            adopt(s)
            bindRun(s.id)
            PlanNotice.apply(host, show, s.id)
        }
        return true
    }

    fun send(raw: String, images: List<String> = emptyList(), files: List<String> = emptyList()) {
        val text = raw
        if (planCmd(text)) return
        val id = sessionId
        if (id != null) {
            runOf(id).send(text, images, files)
            return
        }
        scope.launch {
            val s = withContext(Dispatchers.IO) { pickStartSession() }
            sessionId = s.id
            rememberPick(s.id)
            adopt(s)
            uiMessages(withContext(Dispatchers.IO) { Repo.messages(s.id) })
            bindRun(s.id)
            runOf(s.id).send(text, images, files)
        }
    }

    fun enqueue(
        raw: String,
        images: List<String> = emptyList(),
        files: List<String> = emptyList(),
    ) {
        // The queue path reaches the model on a later tick, so it has to be filtered here too
        if (planCmd(raw)) return
        curRun?.enqueue(raw, images, files)
    }

    fun dropQueued(id: Long) {
        curRun?.dropQueued(id)
    }

    fun clearQueue() {
        curRun?.clearQueue()
    }

    fun pullQueued(id: Long): QueuedMsg? = curRun?.pullQueued(id)

    fun promoteQueued(id: Long) {
        curRun?.promoteQueued(id)
    }

    fun moveQueued(from: Int, to: Int) {
        curRun?.moveQueued(from, to)
    }

    fun editResend(
        msgId: Long,
        text: String,
        images: List<String> = emptyList(),
        files: List<String> = emptyList(),
    ) {
        // Editing a message into a plan command must not rewrite history either
        if (planCmd(text)) return
        curRun?.editResend(msgId, text, images, files)
    }

    fun regenerate(msgId: Long, note: String? = null) {
        curRun?.regenerate(msgId, note)
    }

    fun retryErr(msgId: Long) {
        curRun?.retryErr(msgId)
    }

    fun resendErr(msgId: Long) {
        curRun?.resendErr(msgId)
    }

    fun switchBranch(msgId: Long, dir: Int) {
        curRun?.switchBranch(msgId, dir)
    }

    fun compactNow() {
        curRun?.compactNow()
    }

    fun recompact(note: String? = null) {
        curRun?.recompact(note)
    }

    fun compressNow(): String = curRun?.compressNow() ?: host.getString(R.string.ag_compressing)

    fun clearCurrent() {
        curRun?.clearCurrent()
    }

    internal val ctxGate = kotlinx.coroutines.sync.Mutex()

    suspend fun exportCurrent(): String? = curRun?.exportCurrent()

    internal suspend fun beginTool(name: String, args: String, fromSub: Boolean = false): Long =
        owner()?.beginTool(name, args, fromSub) ?: 0L

    internal suspend fun endTool(seq: Long) {
        owner()?.endTool(seq)
    }

    internal suspend fun guardTool(
        name: String,
        args: JSONObject? = null,
        block: suspend () -> ToolOutcome,
    ): Result<ToolOutcome>? = owner()?.guardTool(name, args, block) ?: runCatching { block() }

    internal suspend fun confirmFromSub(name: String, args: JSONObject, callId: String): Boolean =
        owner()?.confirmFromSub(name, args, callId) ?: false

    private class RunKey(val run: Run) : kotlin.coroutines.AbstractCoroutineContextElement(RunKey) {
        companion object Key : kotlin.coroutines.CoroutineContext.Key<RunKey>
    }

    private suspend fun owner(): Run? = currentCoroutineContext()[RunKey]?.run ?: curRun

    internal data class SubBackend(
        val profileId: String = "",
        val providerId: String,
        val baseUrl: String,
        val protocol: String,
        val model: String,
        val key: String,
        val temperature: Float,
        val thinkEffort: String,
        val extraParams: String,
    )

    internal suspend fun subBackend(): SubBackend? = owner()?.forSub()

    data class QueuedMsg(
        val id: Long,
        val sid: String?,
        val text: String,
        val images: List<String>,
        val files: List<String>,
    )

    fun refreshSessions() {
        scope.launch { reloadSessions() }
    }

    fun ensureSession() {
        if (sessionId != null) return
        scope.launch {
            if (sessionId != null) return@launch
            val s = withContext(Dispatchers.IO) { pickStartSession() }
            // Cold start goes through the same lock gate as every other entry point
            val hash = withContext(Dispatchers.IO) { Repo.lockHash(s.id) }
            if (!hash.isNullOrEmpty() && !lockGranted(s.id)) {
                lockAskFor = s.id
                return@launch
            }
            // Cold start never asks for the archive password, the picked chat is always unarchived
            sessionId = s.id
            adopt(s)
            messages = withContext(Dispatchers.IO) { Repo.messages(s.id) }
            bindRun(s.id)
            reloadSessions()
        }
    }

    private fun pickStartSession(): SessionRow {
        val mode = StartPick.mode(Cfg.sessionStartMode)
        if (mode == StartPick.REMEMBER) {
            // A remembered chat that went into the archive is skipped, the start never asks for it
            val id =
                StartPick.remembered(mode, Cfg.lastSessionId) { key ->
                    val row = Repo.session(key)
                    row != null && StartPick.startable(row.archived, row.priv)
                }
            if (id != null) {
                Repo.session(id)?.let {
                    return it
                }
            }
            if (Cfg.lastSessionId.isNotEmpty()) Cfg.lastSessionId = ""
        }
        if (mode == StartPick.NEW) {
            return Repo.blankSession() ?: Repo.newSession()
        }
        return Repo.latestSession() ?: Repo.newSession()
    }

    private fun rememberPick(id: String) {
        if (id.isNotEmpty() && Cfg.lastSessionId != id) Cfg.lastSessionId = id
    }

    private suspend fun adopt(s: SessionRow) {
        privMode = PrivMode.of(s.priv)
        Cfg.personaId = s.persona
        Cfg.agentMode = AgentMode.of(s.mode.ifBlank { AgentMode.STANDARD.id })
        val perm = s.permQuick.ifBlank { "follow" }
        Cfg.permQuick = perm
        runOf(s.id).myPerm = perm
        Personas.current()
            ?.profileId
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?.let { Cfg.profileId = it }
        val bind = s.profile.trim()
        if (bind.isNotEmpty() && Profiles.byId(bind) != null) {
            runOf(s.id).sessionProfile = bind
            if (Cfg.profileId != bind) Profiles.select(bind)
        } else {
            runOf(s.id).sessionProfile = Cfg.profileId
            withContext(Dispatchers.IO) { Repo.setProfile(s.id, Cfg.profileId) }
        }
        Workspace.attachSession(s.id)
        var ws = s.workspace.trim()
        if (ws.isEmpty() && Cfg.autoBindWorkspace) {
            ws = withContext(Dispatchers.IO) { Workspace.newSessionWorkspace() }
            if (ws.isNotEmpty()) withContext(Dispatchers.IO) { Repo.setWorkspace(s.id, ws) }
        }
        Cfg.sessionWorkspace = ws
        Cfg.sessionWsManual = ws.isNotEmpty() && !Workspace.isAutoDir(ws)
        Workspace.invalidate()
    }

    fun setPersona(personaId: String) {
        Cfg.personaId = personaId
        val bound = Personas.current()?.profileId?.trim().orEmpty()
        if (bound.isNotEmpty()) Cfg.profileId = bound
        val sid = curRun?.runningSid ?: sessionId ?: return
        scope.launch { withContext(Dispatchers.IO) { Repo.setPersona(sid, personaId) } }
    }

    fun setAgentMode(m: AgentMode) {
        Cfg.agentMode = m
        val run = curRun
        val sid = run?.runningSid ?: sessionId ?: return
        if (run != null && run.sid == sid) run.myMode = m
        scope.launch { withContext(Dispatchers.IO) { Repo.setMode(sid, m.id) } }
    }

    fun setPermQuick(mode: String) {
        val v = PermQuick.of(mode).key
        Cfg.permQuick = v
        val run = curRun
        val sid = run?.runningSid ?: sessionId ?: return
        if (run != null && run.sid == sid) run.myPerm = v
        scope.launch { withContext(Dispatchers.IO) { Repo.setPermQuick(sid, v) } }
    }

    fun bindProfile(id: String) {
        val t = curRun?.runningSid ?: sessionId ?: return
        runOf(t).sessionProfile = id
        scope.launch { withContext(Dispatchers.IO) { Repo.setProfile(t, id) } }
    }

    fun setSessionWorkspace(path: String) {
        Cfg.sessionWorkspace = path
        Cfg.sessionWsManual = path.isNotBlank() && !Workspace.isAutoDir(path)
        Workspace.invalidate()
        val sid = curRun?.runningSid ?: sessionId ?: return
        scope.launch { withContext(Dispatchers.IO) { Repo.setWorkspace(sid, path) } }
    }

    fun newSession() {
        newChatTick++
        scope.launch {
            val blank = withContext(Dispatchers.IO) { Repo.blankSession() }
            if (blank != null) {
                if (blank.id != sessionId) openSession(blank.id) else status = ""
                return@launch
            }
            val s = withContext(Dispatchers.IO) { Repo.newSession() }
            privMode = PrivMode.NORMAL
            sessionId = s.id
            rememberPick(s.id)
            DshChat.reset(s.id)
            Workspace.attachSession(s.id)
            bindRun(s.id)
            runOf(s.id).sessionProfile = Cfg.profileId
            messages = emptyList()
            status = ""
            val ws =
                withContext(Dispatchers.IO) {
                    val dir = Workspace.newSessionWorkspace()
                    Repo.setWorkspace(s.id, dir)
                    Repo.setPersona(s.id, Cfg.personaId)
                    Repo.setProfile(s.id, Cfg.profileId)
                    Repo.setPermQuick(s.id, Cfg.permQuick)
                    dir
                }
            Cfg.sessionWorkspace = ws
            val open = Personas.opener()
            if (open.isNotEmpty()) {
                val hello =
                    withContext(Dispatchers.IO) {
                        Repo.append(s.id, ChatMsg(role = "assistant", content = open))
                    }
                messages = listOf(hello)
            }
            reloadSessions()
        }
    }

    /**
     * Flip the chat on screen between a normal chat and a temporary one. The top bar key enters
     * the temporary mode right away: no mode picker and no encryption step, the row is tagged as
     * temporary and purged on the next start, so it never lands in the session library.
     * Turning it on only works while the chat is still empty, so nothing already stored silently
     * changes status. Turning it off starts a fresh normal chat and leaves the temporary row to
     * its own fate.
     */
    fun togglePriv() {
        val sid = sessionId ?: return
        scope.launch {
            if (privMode != PrivMode.NORMAL) {
                newSession()
                return@launch
            }
            val count = withContext(Dispatchers.IO) { Repo.stats(sid).first }
            if (count > 0) return@launch
            applyPriv(sid, PrivMode.TEMP, null, 0)
        }
    }

    /** Session waiting for the privacy mode pick (temporary / vault / memory) */
    var privPickFor by MainState<String?>(null)

    /** Session waiting for the vault password and its access timing */
    var privVaultFor by MainState<String?>(null)

    fun cancelPrivPick() {
        privPickFor = null
    }

    fun cancelPrivVault() {
        privVaultFor = null
    }

    /** Picker answer: vault continues to the password step, the other two switch right away */
    fun pickPriv(mode: PrivMode) {
        val sid = privPickFor ?: return
        privPickFor = null
        if (mode == PrivMode.VAULT) {
            privVaultFor = sid
            return
        }
        applyPriv(sid, mode, null, 0)
    }

    /** Vault answer: the password is hashed into the lock row and the access timing into policy */
    fun confirmPrivVault(password: String, policy: Int) {
        val sid = privVaultFor ?: return
        privVaultFor = null
        if (password.isBlank()) return
        applyPriv(sid, PrivMode.VAULT, password, policy.coerceAtLeast(0))
    }

    /** Rewrite the chat on screen as a private one under [mode] */
    private fun applyPriv(sid: String, mode: PrivMode, password: String?, policy: Int) {
        scope.launch {
            val next =
                if (mode == PrivMode.MEM) {
                    val row = withContext(Dispatchers.IO) { Repo.newPrivateSession(mode) }
                    withContext(Dispatchers.IO) { Repo.deleteSession(sid) }
                    row
                } else {
                    withContext(Dispatchers.IO) {
                        Repo.setPriv(sid, mode)
                        if (mode == PrivMode.VAULT && password != null) {
                            Repo.setLock(sid, LockHash.make(password), policy)
                        }
                    }
                    if (mode == PrivMode.VAULT) grantLock(sid, policy)
                    withContext(Dispatchers.IO) { Repo.session(sid) }
                }
            if (next == null) return@launch
            privMode = mode
            if (next.id != sid) {
                sessionId = next.id
                rememberPick(next.id)
                bindRun(next.id)
                messages = emptyList()
            }
            reloadSessions()
        }
    }

    fun openSessionAt(id: String, msgId: Long) {
        focusBySession = id to msgId
        openSession(id)
    }

    private var focusBySession by MainState<Pair<String, Long>?>(null)

    val focusMsg: Long?
        get() = focusBySession?.takeIf { it.first == sessionId }?.second

    fun clearFocusMsg() {
        focusBySession = null
    }

    fun focusHere(msgId: Long) {
        val sid = sessionId ?: return
        focusBySession = sid to msgId
    }

    fun openSession(id: String) {
        scope.launch {
            // Read the lock off the main thread; a gated session never gets loaded
            val hash = withContext(Dispatchers.IO) { Repo.lockHash(id) }
            if (!hash.isNullOrEmpty() && !lockGranted(id)) {
                lockAskFor = id
                return@launch
            }
            // An archived chat waits for the archive password while the archive gate is on
            if (archBlocked(id)) {
                archAskFor = id
                return@launch
            }
            val list = withContext(Dispatchers.IO) { Repo.messages(id) }
            val row = withContext(Dispatchers.IO) { Repo.session(id) }
            sessionId = id
            rememberPick(id)
            bindRun(id)
            if (row != null) adopt(row) else Workspace.attachSession(id)
            messages = list
            reloadSessions()
            runOf(id).pump()
        }
    }

    /** Called by the verify dialog on a correct password; grants the unlock under its policy */
    suspend fun acceptLock(id: String) {
        val hours = withContext(Dispatchers.IO) { Repo.lockPolicyOf(id) }
        grantLock(id, hours)
        lockAskFor = null
    }

    /** Drops the lock after the password was accepted; the grant goes with it */
    fun acceptDropLock(id: String) {
        lockDropFor = null
        dropGrant(id)
        scope.launch {
            withContext(Dispatchers.IO) { Repo.setLock(id, null, 0) }
            reloadSessions()
        }
    }

    fun renameSession(id: String, title: String) {
        scope.launch {
            withContext(Dispatchers.IO) {
                Repo.renameSession(id, title.trim().ifBlank { host.getString(R.string.ag_unnamed) })
            }
            reloadSessions()
        }
    }

    fun pinSession(id: String, on: Boolean) {
        scope.launch {
            withContext(Dispatchers.IO) { Repo.setPinned(id, on) }
            reloadSessions()
        }
    }

    fun setArchived(id: String, on: Boolean) {
        scope.launch {
            withContext(Dispatchers.IO) { Repo.setArchived(id, on) }
            reloadSessions()
        }
    }

    fun lockSession(id: String, password: String, policy: Int) {
        val hash = LockHash.make(password)
        val hours = policy.coerceAtLeast(0)
        // The session stays open right now; the grant expires under the chosen policy
        grantLock(id, hours)
        scope.launch {
            withContext(Dispatchers.IO) { Repo.setLock(id, hash, hours) }
            reloadSessions()
        }
    }

    fun unlockSession(id: String) {
        scope.launch {
            withContext(Dispatchers.IO) { Repo.setLock(id, null, 0) }
            dropGrant(id)
            reloadSessions()
        }
    }

    /** Removing the lock always asks for the password first, even when the chat is open */
    fun requestDropLock(id: String) {
        lockDropFor = id
    }

    fun cancelLockAsk() {
        lockAskFor = null
    }

    fun cancelLockDrop() {
        lockDropFor = null
    }

    suspend fun verifyLock(id: String, password: String): Boolean =
        withContext(Dispatchers.IO) {
            LockHash.verify(password, Repo.lockHash(id))
        }

    fun toggleStar(m: ChatMsg, on: Boolean) {
        val sid = sessionId ?: return
        scope.launch {
            withContext(Dispatchers.IO) { Repo.setStarred(m.id, on) }
            messages = withContext(Dispatchers.IO) { Repo.messages(sid) }
        }
    }

    fun deleteMessage(m: ChatMsg) {
        val sid = sessionId ?: return
        scope.launch {
            withContext(Dispatchers.IO) { Repo.deleteMessage(sid, m.id) }
            messages = withContext(Dispatchers.IO) { Repo.messages(sid) }
            reloadSessions()
        }
    }

    fun deleteSession(id: String) {
        deleteSessions(setOf(id))
    }

    fun deleteSessions(ids: Set<String>) {
        if (ids.isEmpty()) return
        scope.launch {
            withContext(Dispatchers.IO) { ids.forEach { Repo.deleteSession(it) } }
            ids.forEach { id ->
                runs.remove(id)?.let { r ->
                    r.tearingDown = true
                    if (r.runningSid != null) r.stop()
                }
            }
            withContext(Dispatchers.IO) {
                ids.forEach { id ->
                    Drafts.clear(id)
                    Drafts.clearQueue(id)
                    AskDrafts.clear(id)
                }
            }
            if (sessionId in ids) {
                val next = withContext(Dispatchers.IO) { Repo.latestSession() }
                if (next == null) {
                    val s = withContext(Dispatchers.IO) { Repo.newSession() }
                    sessionId = s.id
                    rememberPick(s.id)
                    bindRun(s.id)
                    adopt(s)
                    messages = emptyList()
                } else {
                    // The fallback session may itself be locked, so it goes through the gate too
                    val hash = withContext(Dispatchers.IO) { Repo.lockHash(next.id) }
                    if (!hash.isNullOrEmpty() && !lockGranted(next.id)) {
                        sessionId = null
                        messages = emptyList()
                        lockAskFor = next.id
                    } else {
                        sessionId = next.id
                        rememberPick(next.id)
                        bindRun(next.id)
                        adopt(next)
                        messages = withContext(Dispatchers.IO) { Repo.messages(next.id) }
                    }
                }
            } else if (Cfg.lastSessionId in ids) {
                Cfg.lastSessionId = ""
            }
            reloadSessions()
        }
    }

    private suspend fun autoTitle(sid: String, first: String) {
        val pay =
            JSONArray().apply {
                put(JSONObject().put("role", "system").put("content", PromptStore.title))
                put(JSONObject().put("role", "user").put("content", first.take(800)))
            }
        val t0 = System.currentTimeMillis()
        val m = b.ai.core.model.chat.aux.FnModel.conn(b.ai.core.model.chat.aux.FnModel.TITLE)
        val resp =
            runCatching {
                withContext(Dispatchers.IO) {
                    LlmClient(
                            m[0],
                            m[1],
                            b.ai.core.model.chat.aux.FnModel.auth(b.ai.core.model.chat.aux.FnModel.TITLE),
                            protocol = m[4],
                        )
                        .chat(m[3], pay, temperature = 0.3)
                }
            }
                .getOrNull() ?: return
        withContext(Dispatchers.IO) {
            b.ai.core.data.usage.UsageLog.fromResp(
                resp,
                Providers.byId(m[2]).name,
                m[3],
                sid,
                "title",
                t0,
            )
        }
        val line = resp.text("content").lines().firstOrNull { it.isNotBlank() }?.trim().orEmpty()
        if (line.isBlank()) return
        val parts = line.split('|', limit = 2)
        val title = tidy(parts.getOrNull(0).orEmpty()).take(16)
        if (title.isBlank()) return
        val descr = tidy(parts.getOrNull(1).orEmpty()).take(40)
        withContext(Dispatchers.IO) { Repo.setTitleDescr(sid, title, descr) }
        reloadSessions()
    }

    private fun tidy(s: String): String =
        s.trim().trim('"', '“', '”', '*', '`', '#', '。', '，', ',', '.', '：', ':').trim()

    private suspend fun reloadSessions() {
        val all = withContext(Dispatchers.IO) { Repo.sessions() }
        sessions = all
        val sid = sessionId
        sessionTitle = all.firstOrNull { it.id == sid }?.title.orEmpty()
    }

    fun stats(): Pair<Int, Int> {
        val sid = sessionId ?: return 0 to 0
        return Repo.stats(sid)
    }

    private class Run(val sid: String) {
        var busy by MainState(false)
            private set

        var status by MainState("")
        var streamText by MainState("")
            private set

        var streamReason by MainState("")
            private set

        // Thinking span of the live turn, zero while the thinking phase is still running
        var streamThinkMs by MainState(0L)
            private set

        var busySince by MainState(0L)
            private set

        private val failSig = HashMap<String, Int>()
        @Volatile private var keepHeld = false

        private companion object {
            const val LOOP_LIMIT = 3
        }

        var typing by MainState(false)
            private set

        var pending by MainState<PendingTool?>(null)
            private set

        var retry by MainState<RetryInfo?>(null)
        @Volatile var retryAbort = false

        fun cancelRetry() {
            if (retry?.phase != RetryInfo.PHASE_RUNNING) return
            retryAbort = true
            retry = retry?.copy(phase = RetryInfo.PHASE_ABORT)
        }

        var runningTools by MainState<List<RunningTool>>(emptyList())
            private set

        var ask by MainState<AskReq?>(null)
            private set

        var askPanel by MainState<AskView?>(null)
            private set

        private var askSaveJob: Job? = null
        var plan by MainState<PlanReq?>(null)
            private set

        private suspend fun replyErr(text: String, kind: String) {
            runCatching {
                append(ChatMsg(role = "assistant", content = text, isError = true, errKind = kind))
            }
        }

        private fun errKindOf(e: Throwable): String {
            if (!(be?.ready ?: Cfg.ready)) return ERR_MODEL
            val m = e.message.orEmpty()
            val code = Regex("HTTP (\\d{3})").find(m)?.groupValues?.get(1)?.toIntOrNull()
            if (code == 401 || code == 403 || code == 404) return ERR_MODEL
            if (m.contains(host.getString(R.string.ag_err_kw_perm))) return ERR_PERM
            if (m.contains(host.getString(R.string.ag_err_kw_env))) return ERR_ENV
            return ""
        }

        private suspend fun fail(e: Exception) {
            status = ""
            replyErr(
                e.message?.takeIf { it.isNotBlank() } ?: host.getString(R.string.ag_err_unknown),
                errKindOf(e),
            )
        }

        fun retryErr(msgId: Long) {
            if (busy) return
            val sid = sessionId ?: return
            val i = messages.indexOfFirst { it.id == msgId }
            if (i <= 0) return
            val u = messages.subList(0, i).lastOrNull { it.role == "user" } ?: return
            busy = true
            val g = ++gen
            runGen = g
            job =
                scope.launch(RunKey(this@Run)) {
                    try {
                        runSid = sid
                        withContext(Dispatchers.IO) { Repo.headTo(sid, u.id) }
                        messages = withContext(Dispatchers.IO) { Repo.messages(sid) }
                        runHistory = messages
                        runLoop()
                    } catch (e: CancellationException) {
                        status = host.getString(R.string.ag_stopped)
                    } catch (e: Exception) {
                        fail(e)
                    } finally {
                        finish(g)
                    }
                }
        }

        fun resendErr(msgId: Long) {
            if (busy) return
            val i = messages.indexOfFirst { it.id == msgId }
            if (i <= 0) return
            val u = messages.subList(0, i).lastOrNull { it.role == "user" } ?: return
            send(u.content, u.images, u.files)
        }

        private fun lastUserId(): Long = messages.lastOrNull { it.role == "user" }?.id ?: -1L

        private val PARALLEL_TOOLS = 4

        var queue by MainState<List<QueuedMsg>>(emptyList())
            private set

        private var qid = 0L

        private val queueIo = Mutex()

        private fun commitQueue(v: List<QueuedMsg>) {
            queue = v
            val s = sid
            if (s.isBlank()) return
            scope.launch(Dispatchers.IO) {
                queueIo.withLock {
                    Drafts.saveQueue(
                        s,
                        queue.map { Drafts.QueuedRow(it.id, it.text, it.images, it.files) },
                    )
                }
            }
        }

        fun restoreQueue() {
            if (queue.isNotEmpty()) return
            scope.launch {
                val rows = withContext(Dispatchers.IO) { Drafts.loadQueue(sid) }
                if (rows.isEmpty() || queue.isNotEmpty()) return@launch
                qid = maxOf(qid, rows.maxOfOrNull { it.id } ?: 0L)
                queue = rows.map { QueuedMsg(it.id, sid, it.text, it.images, it.files) }
            }
        }

        private var job: Job? = null
        private val toolTasks = java.util.concurrent.CopyOnWriteArrayList<Job>()
        private var gen = 0L
        private var runGen = 0L
        internal var tearingDown = false
        @Volatile var lastAppendId = 0L
        private var runSid: String? = null
        private var runHistory: List<ChatMsg> = emptyList()
        private var budgetScale = 1f
        private var bgCompact: Job? = null
        private val compactLock = Mutex()
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        private val chunks = MutableStateFlow("" to "")
        private val sContent = StringBuilder()
        private val sReason = StringBuilder()

        init {
            scope.launch {
                chunks.collect { (t, r) ->
                    streamText = t
                    streamReason = r
                }
            }
        }

        private val sessionId: String
            get() = sid

        private fun isFront(): Boolean = sid == curSid()

        private var messages: List<ChatMsg>
            get() = if (sid == curSid()) uiMessages() else runHistory
            set(v) {
                if (sid == curSid()) uiMessages(v) else runHistory = v
            }

        private val host: Context
            get() = App.self

        private fun hist(): List<ChatMsg> = if (runHistory.isNotEmpty()) runHistory else messages

        fun runningHere(): Boolean = runSid == null || runSid == sid

        val runningSid: String?
            get() = runSid

        private var myWs: String? = null
        private var myManual = false
        private var myPersona = ""
        private var myProfile = ""

        internal var sessionProfile = ""

        internal var myMode: AgentMode = Cfg.agentMode

        internal var myPerm: String = Cfg.permQuick

        private var be: Backend? = null

        private data class Backend(
            val profileId: String,
            val providerId: String,
            val baseUrl: String,
            val protocol: String,
            val model: String,
            val apiKey: String,
            val auth: b.ai.core.model.chat.AuthStyle,
            val keys: List<String>,
            val vision: Boolean,
            val toolCall: Boolean,
            val maxTokens: Int,
            val think: Boolean,
            val thinkEffort: String,
            val extraParams: String,
            val noStream: Boolean,
            val temperature: Float,
            val localOk: Boolean,
            val rate: b.ai.net.api.llm.call.RateSpec = b.ai.net.api.llm.call.RateSpec.NONE,
        ) {
            fun key(i: Int): String {
                if (keys.isEmpty()) return apiKey
                return keys[i % keys.size]
            }

            val keyCount: Int
                get() = keys.size.coerceAtLeast(1)

            val ready: Boolean
                get() =
                    if (providerId == Providers.LOCAL) {
                        localOk && model.isNotBlank()
                    } else {
                        baseUrl.isNotBlank() &&
                            model.isNotBlank() &&
                            (keys.isNotEmpty() ||
                                apiKey.isNotBlank() ||
                                auth == b.ai.core.model.chat.AuthStyle.NONE ||
                                // A subscription vendor carries no key, its token lives in the vault
                                Providers.needsLogin(providerId))
                    }
        }

        internal fun forSub(): SubBackend? = be?.let {
            SubBackend(
                profileId = it.profileId,
                providerId = it.providerId,
                baseUrl = it.baseUrl,
                protocol = it.protocol,
                model = it.model,
                key = it.key(0),
                temperature = it.temperature,
                thinkEffort = it.thinkEffort,
                extraParams = it.extraParams,
            )
        }

        private fun toolTurnIn(payload: org.json.JSONArray): Boolean {
            for (i in 0 until payload.length()) {
                if (payload.optJSONObject(i)?.optString("role") == "tool") return true
            }
            return false
        }

        private fun decisionBackend(): Backend? {
            val d = b.ai.net.mm.Mm.chat() ?: return null
            val b =
                Backend(
                    profileId = "mm-decision",
                    providerId = "custom",
                    baseUrl = d.baseUrl,
                    protocol = b.ai.net.api.llm.LlmClient.protocolOf(d.proto),
                    model = d.model,
                    apiKey = d.apiKey,
                    auth = b.ai.core.model.chat.AuthStyle.of(d.auth),
                    keys = listOf(d.apiKey).filter { it.isNotBlank() },
                    vision = false,
                    toolCall = true,
                    maxTokens = Cfg.maxTokens,
                    think = Cfg.think,
                    thinkEffort = Cfg.thinkEffort,
                    extraParams = Cfg.extraParams,
                    noStream = Cfg.noStream,
                    temperature = Cfg.temperature,
                    localOk = true,
                )
            return if (b.ready) b else null
        }

        private fun backendNow(): Backend {
            val pid = sessionProfile.trim()
            val p = pid.takeIf { it.isNotEmpty() }?.let { Profiles.byId(it) }
            if (p != null) {
                return Backend(
                    profileId = p.id,
                    providerId = p.providerId,
                    baseUrl = p.baseUrl,
                    protocol = b.ai.net.api.llm.LlmClient.protocolOf(p.protocol),
                    model = p.model,
                    apiKey = p.apiKey,
                    auth = Providers.byId(p.providerId).auth,
                    keys =
                        Cfg.keyList(p.id).ifEmpty { listOf(p.apiKey) }.filter { it.isNotBlank() },
                    vision = p.vision,
                    toolCall = p.toolCall,
                    maxTokens = p.maxTokens,
                    think = Cfg.think,
                    thinkEffort = Cfg.thinkEffort,
                    extraParams = Cfg.extraParams,
                    noStream = Cfg.noStream,
                    temperature = Cfg.temperature,
                    localOk =
                        p.providerId != Providers.LOCAL ||
                            b.ai.core.llm.ModelHub.resolve(p.model) != null,
                    rate = b.ai.net.api.llm.call.RateSpec(on = p.rateOn, rpm = p.rpm, tpm = p.tpm),
                )
            }
            return Backend(
                profileId = Cfg.profileId,
                providerId = Cfg.providerId,
                baseUrl = Cfg.baseUrl,
                protocol = Cfg.modelProtocol,
                model = Cfg.model,
                apiKey = Cfg.apiKey,
                auth = Providers.byId(Cfg.providerId).auth,
                keys = keys(),
                vision = Cfg.modelVision,
                toolCall = Cfg.modelToolCall,
                maxTokens = Cfg.maxTokens,
                think = Cfg.think,
                thinkEffort = Cfg.thinkEffort,
                extraParams = Cfg.extraParams,
                noStream = Cfg.noStream,
                temperature = Cfg.temperature,
                localOk = Cfg.localReady,
                rate =
                    b.ai.net.api.llm.call.RateSpec(
                        on = Cfg.profRateOn,
                        rpm = Cfg.profRpm,
                        tpm = Cfg.profTpm,
                    ),
            )
        }

        private suspend fun applyCtx() {
            if (myWs == null) {
                val row = withContext(Dispatchers.IO) { Repo.session(sid) }
                myWs = row?.workspace.orEmpty()
                myManual = myWs!!.isNotEmpty() && !Workspace.isAutoDir(myWs!!)
                myPersona = row?.persona.orEmpty()
            }
            Workspace.attachSession(sid)
            Cfg.sessionWorkspace = myWs.orEmpty()
            Cfg.sessionWsManual = myManual
            Cfg.personaId = myPersona
            Personas.current()
                ?.profileId
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
                ?.let { Cfg.profileId = it }
            Workspace.invalidate()
        }

        private val CTX_LOCK_WAIT_MS = 90_000L

        private suspend fun <T> inCtx(block: suspend () -> T): T {
            if (withTimeoutOrNull(CTX_LOCK_WAIT_MS) { ctxGate.lock() } == null) {
                Tools.modeSrc = { myMode }
                Plans.sidSrc = { sid }
                try {
                    return block()
                } finally {
                    Tools.modeSrc = { Cfg.agentMode }
                    Plans.sidSrc = { curSid() }
                }
            }
            val pSid = Workspace.sid
            val pWs = Cfg.sessionWorkspace
            val pManual = Cfg.sessionWsManual
            val pPersona = Cfg.personaId
            val pProfile = Cfg.profileId
            try {
                applyCtx()
                Tools.modeSrc = { myMode }
                // Plan tools must see the session of this run, not whichever chat sits on screen
                Plans.sidSrc = { sid }
                return block()
            } finally {
                Tools.modeSrc = { Cfg.agentMode }
                Plans.sidSrc = { curSid() }
                Workspace.attachSession(pSid)
                Cfg.sessionWorkspace = pWs
                Cfg.sessionWsManual = pManual
                Cfg.personaId = pPersona
                Cfg.profileId = pProfile
                Workspace.invalidate()
                ctxGate.unlock()
            }
        }

        fun stop() {
            halt()
            commitQueue(emptyList())
        }

        // Halts the live turn only, the queue survives so a send-now can restart right after
        private fun halt() {
            val liveText = chunks.value.first
            val liveThink = chunks.value.second
            gen++
            job?.cancel()
            toolTasks.forEach { runCatching { it.cancel() } }
            toolTasks.clear()
            Speak.stop()
            pending?.let { if (!it.deferred.isCompleted) it.deferred.complete(false) }
            pending = null
            ask?.let { if (!it.deferred.isCompleted) it.deferred.complete(emptyList()) }
            dropAsk()
            plan?.let { if (!it.deferred.isCompleted) it.deferred.complete(PlanVerdict.Dismiss) }
            plan = null
            status = host.getString(R.string.ag_stopped)
            typing = false
            if (
                runSid != null && !tearingDown && (liveText.isNotBlank() || liveThink.isNotBlank())
            ) {
                appendLocalAsync(
                    ChatMsg(
                        role = "assistant",
                        content = Mask.text(liveText),
                        reasoning = Mask.text(liveThink),
                    ),
                )
            }
            sContent.setLength(0)
            sReason.setLength(0)
            chunks.value = "" to ""
            busy = false
            runSid = null
            be = null
            runHistory = emptyList()
            runCatching {
                val last = messages.lastOrNull { it.role == "assistant" }
                b.ai.core.task.alarm.PendingRun.collect(
                    last?.content.orEmpty(),
                    last?.isError != true,
                )
            }
            if (isFront()) b.ai.device.sys.host.Capsule.end()
            clearTools()
            if (isFront()) runCatching { Island.cancel() }
        }

        fun resolve(allow: Boolean, permanent: Boolean) {
            val p = pending ?: return
            if (permanent && !p.alwaysAsk)
                Cfg.setPolicy(p.call.name, if (allow) "allow" else "deny")
            pending = null
            if (!p.deferred.isCompleted) p.deferred.complete(allow)
        }

        fun send(
            text: String,
            images: List<String> = emptyList(),
            files: List<String> = emptyList(),
        ) {
            TurnSeq.bump()
            if (busy) {
                enqueue(text, images, files)
                return
            }
            myMode = Cfg.agentMode
            myPerm = Cfg.permQuick
            val pre = backendNow()
            if (!pre.ready) {
                val why =
                    when {
                        pre.providerId == Providers.LOCAL && Cfg.llmModel.isBlank() ->
                            host.getString(R.string.ag_no_local_pick)
                        pre.providerId == Providers.LOCAL ->
                            host.getString(R.string.ag_no_local_file)
                        else -> host.getString(R.string.ag_no_model)
                    }
                scope.launch {
                    appendLocal(
                        ChatMsg(role = "user", content = text, images = images, files = files),
                    )
                    appendLocal(
                        ChatMsg(
                            role = "assistant",
                            content = why,
                            isError = true,
                            errKind = ERR_MODEL,
                        ),
                    )
                }
                return
            }
            busy = true
            val g = ++gen
            runGen = g
            job =
                scope.launch(RunKey(this@Run)) {
                    try {
                        val sid = this@Run.sid
                        runSid = sid
                        be = backendNow()
                        runHistory = messages
                        if (messages.none { it.role == "user" }) {
                            withContext(Dispatchers.IO) { Repo.renameSession(sid, text.take(18)) }
                            reloadSessions()
                            scope.launch { runCatching { autoTitle(sid, text) } }
                        }
                        append(
                            ChatMsg(role = "user", content = text, images = images, files = files),
                        )
                        runLoop()
                    } catch (e: CancellationException) {
                        status = host.getString(R.string.ag_stopped)
                    } catch (e: Exception) {
                        fail(e)
                    } finally {
                        finish(g)
                    }
                }
        }

        fun enqueue(
            text: String,
            images: List<String> = emptyList(),
            files: List<String> = emptyList(),
        ) {
            commitQueue(queue + QueuedMsg(++qid, sessionId, text, images, files))
        }

        fun dropQueued(id: Long) {
            commitQueue(queue.filterNot { it.id == id })
        }

        fun clearQueue() {
            commitQueue(emptyList())
        }

        fun pullQueued(id: Long): QueuedMsg? {
            val n = queue.firstOrNull { it.id == id } ?: return null
            commitQueue(queue.filterNot { it.id == id })
            return n
        }

        // Send now interrupts the live turn instead of waiting for it to wrap up
        fun promoteQueued(id: Long) {
            val n = queue.firstOrNull { it.id == id } ?: return
            if (n.sid != sessionId) {
                status = host.getString(R.string.ag_queue_other)
                return
            }
            commitQueue(queue.filterNot { it.id == id })
            if (busy) halt()
            send(n.text, n.images, n.files)
        }

        // Reorders the queue behind the dragged row, the rest keeps its relative order
        fun moveQueued(from: Int, to: Int) {
            val next = queueMoveBy(queue, from, to)
            if (next !== queue) commitQueue(next)
        }

        private fun holdKeep(on: Boolean) {
            if (on == keepHeld) return
            keepHeld = on
            runCatching { if (on) Keep.acquire() else Keep.release() }
        }

        private fun finish(g: Long) {
            if (gen != g) return
            busy = false
            runSid = null
            be = null
            runHistory = emptyList()
            if (isFront()) b.ai.device.sys.host.Capsule.end()
            clearTools()
            if (isFront())
                runCatching { Island.taskDone(curTitle(), host.getString(R.string.island_done)) }
            // The shade reminder only fires when the app is not on screen, so a visible run stays quiet
            if (doneNoteAllowed(Cfg.doneNotify, App.visible)) {
                val doneSid = sid
                val known = if (isFront()) curTitle() else ""
                scope.launch {
                    val t =
                        known.ifBlank {
                            withContext(Dispatchers.IO) { Repo.session(doneSid)?.title.orEmpty() }
                        }
                    // The gate is re-read inside, a user coming back in time still wins
                    runCatching { DoneNote.taskDone(host, t, doneSid) }
                }
            }
            Checkpoint.clear(sid)
            holdKeep(false)
            pump()
        }

        internal fun pump() {
            if (busy || queue.isEmpty()) return
            val n = queue.firstOrNull { it.sid == sid } ?: return
            commitQueue(queue.filterNot { it.id == n.id })
            send(n.text, n.images, n.files)
        }

        fun editResend(
            msgId: Long,
            text: String,
            images: List<String> = emptyList(),
            files: List<String> = emptyList(),
        ) {
            val raw = text.trim()
            if (busy || (raw.isEmpty() && images.isEmpty() && files.isEmpty())) return
            val t =
                if (raw.isNotEmpty()) raw
                else if (images.isNotEmpty()) host.getString(R.string.cs_see_images)
                else host.getString(R.string.cs_see_files)
            val old = messages.firstOrNull { it.id == msgId }
            if (
                old != null && old.content.trim() == t && old.images == images && old.files == files
            ) {
                rerunReply(msgId)
                return
            }
            busy = true
            val g = ++gen
            runGen = g
            job =
                scope.launch(RunKey(this@Run)) {
                    try {
                        runSid = sessionId
                        runHistory = messages
                        rollbackTo(msgId)
                        append(ChatMsg(role = "user", content = t, images = images, files = files))
                        runLoop()
                    } catch (e: CancellationException) {
                        status = host.getString(R.string.ag_stopped)
                    } catch (e: Exception) {
                        fail(e)
                    } finally {
                        finish(g)
                    }
                }
        }

        private fun rerunReply(msgId: Long) {
            if (busy) return
            val sid = sessionId ?: return
            val i = messages.indexOfFirst { it.id == msgId }
            if (i >= 0) {
                val nxt = messages.getOrNull(i + 1)
                if (nxt != null && nxt.role == "assistant") {
                    regenerate(nxt.id)
                    return
                }
            }
            busy = true
            val g = ++gen
            runGen = g
            job =
                scope.launch(RunKey(this@Run)) {
                    try {
                        runSid = sid
                        withContext(Dispatchers.IO) { Repo.headTo(sid, msgId) }
                        messages = withContext(Dispatchers.IO) { Repo.messages(sid) }
                        runHistory = messages
                        runLoop()
                    } catch (e: CancellationException) {
                        status = host.getString(R.string.ag_stopped)
                    } catch (e: Exception) {
                        fail(e)
                    } finally {
                        finish(g)
                    }
                }
        }

        fun regenerate(msgId: Long, note: String? = null) {
            if (busy) return
            if (messages.none { it.id == msgId }) {
                status = host.getString(R.string.ag_no_regen)
                return
            }
            val anchor = regenAnchor(messages, msgId)
            busy = true
            runSid = sessionId
            runHistory = messages
            val g = ++gen
            runGen = g
            job =
                scope.launch(RunKey(this@Run)) {
                    try {
                        val tip = note?.trim()
                        if (tip.isNullOrEmpty()) {
                            if (anchor > 0L) rewindTo(anchor) else rollbackTo(msgId)
                        } else {
                            rollbackTo(anchor.takeIf { it > 0L } ?: msgId)
                        }
                        if (!tip.isNullOrEmpty()) append(ChatMsg(role = "user", content = tip))
                        if (messages.none { it.role == "user" }) {
                            status = host.getString(R.string.ag_no_user_msg)
                        } else {
                            runLoop()
                        }
                    } catch (e: CancellationException) {
                        status = host.getString(R.string.ag_stopped)
                    } catch (e: Exception) {
                        fail(e)
                    } finally {
                        finish(g)
                    }
                }
        }

        private suspend fun rollbackTo(msgId: Long) {
            val sid = this.sid
            withContext(Dispatchers.IO) { Repo.rollback(sid, msgId) }
            val list = withContext(Dispatchers.IO) { Repo.messages(sid) }
            val plan = HistorySync.afterRewrite(list, sid == curSid())
            runHistory = plan.body
            plan.visible?.let { messages = it }
            budgetScale = 1f
        }

        private suspend fun rewindTo(msgId: Long) {
            val sid = this.sid
            withContext(Dispatchers.IO) { Repo.headTo(sid, msgId) }
            val list = withContext(Dispatchers.IO) { Repo.messages(sid) }
            val plan = HistorySync.afterRewrite(list, sid == curSid())
            runHistory = plan.body
            plan.visible?.let { messages = it }
            budgetScale = 1f
        }

        fun switchBranch(msgId: Long, dir: Int) {
            val sid = sessionId ?: return
            scope.launch {
                val target =
                    withContext(Dispatchers.IO) {
                        val list = Repo.siblings(sid, msgId)
                        val i = list.indexOf(msgId)
                        if (i < 0 || list.size < 2) return@withContext -1L
                        val j = ((i + dir) % list.size + list.size) % list.size
                        Repo.switchTo(sid, list[j])
                        list[j]
                    }
                if (target <= 0L) {
                    status = host.getString(R.string.ag_br_fail)
                } else {
                    Agent.branchFlashId = target
                    Agent.branchFlashTick++
                }
                messages = withContext(Dispatchers.IO) { Repo.messages(sid) }
            }
        }

        private var keyIdx = 0

        private val runLock = Any()
        private var runSeq = 0L
        private val confirmGate = Mutex()

        private fun keys(): List<String> =
            Cfg.keyList(Cfg.profileId).ifEmpty { listOf(Cfg.apiKey) }.filter { it.isNotBlank() }

        private fun startKeyIdx(keys: List<String>, from: Int): Int {
            if (keys.isEmpty()) return 0
            if (!Cfg.keyRotate) return ((from % keys.size) + keys.size) % keys.size
            return nextLiveIdx(keys.map { Cfg.keyFrozenAt(it) != 0L }, from)
        }

        private fun freezeFailed(keys: List<String>, idx: Int) {
            if (!Cfg.keyRotate || !Cfg.keyFreeze || keys.size <= 1) return
            val k = keys.getOrNull(((idx % keys.size) + keys.size) % keys.size) ?: return
            Cfg.freezeKey(k)
        }

        private fun retryable(e: Throwable): Boolean {
            if (!Cfg.retryOn) return false
            val allowed = Cfg.retryAll
            val code = retryCodeOf(e)
            return code in allowed
        }

        private fun retryCodeOf(e: Throwable): Int {
            val msg = e.message ?: ""
            return Regex("HTTP\\s*(\\d{3})").find(msg)?.groupValues?.get(1)?.toIntOrNull()
                ?: Cfg.RETRY_NET
        }

        private fun retryDetailOf(e: Throwable): String {
            val msg = e.message.orEmpty().trim()
            return msg.ifEmpty { "请求失败" }.take(600)
        }

        private suspend fun runDshTurn() {
            val msg = messages.lastOrNull { it.role == "user" }
            val text = msg?.content.orEmpty().trim()
            if (text.isEmpty()) {
                status = host.getString(R.string.ag_no_user_msg)
                return
            }
            status = host.getString(R.string.ag_ask_model)
            busySince = System.currentTimeMillis()
            if (isFront())
                runCatching {
                    Island.taskStart(curTitle(), host.getString(R.string.island_running))
                }
            holdKeep(true)

            val prompt = buildString {
                append(text)
                val files = msg?.files.orEmpty()
                if (files.isNotEmpty()) {
                    append("\n\n[附件文件]\n")
                    files.forEach { append("- ").append(it).append('\n') }
                }
                val images = msg?.images.orEmpty()
                if (images.isNotEmpty()) {
                    append("\n[图片文件]\n")
                    images.forEach { append("- ").append(it).append('\n') }
                }
            }

            val acc = StringBuilder()
            val seqs = HashMap<String, Long>()
            val names = HashMap<String, String>()
            var errText = ""
            val cwd = Cfg.sessionWorkspace.trim()

            try {
                val err =
                    DshChat.run(sid, prompt, cwd) { ev ->
                        when (ev) {
                            is DshEv.Delta -> {
                                acc.append(ev.text)
                                chunks.value = acc.toString() to ""
                            }

                            is DshEv.Msg -> {
                                acc.setLength(0)
                                chunks.value = "" to ""
                                val calls =
                                    ev.calls.map {
                                        b.ai.core.model.chat.ToolCall(it.id, it.name, it.args)
                                    }
                                if (ev.text.isNotBlank() || calls.isNotEmpty()) {
                                    append(
                                        ChatMsg(
                                            role = "assistant",
                                            content = Mask.text(ev.text),
                                            toolCalls = calls,
                                        ),
                                    )
                                }
                            }

                            is DshEv.ToolBegin -> {
                                if (!seqs.containsKey(ev.callId)) {
                                    seqs[ev.callId] = beginTool(ev.name, ev.args)
                                    names[ev.callId] = ev.name
                                }
                            }

                            is DshEv.ToolDone -> {
                                append(
                                    ChatMsg(
                                        role = "tool",
                                        content = Mask.text(ev.text),
                                        toolCallId = ev.callId,
                                        toolName = ev.name.ifBlank { names[ev.callId].orEmpty() },
                                        isError = !ev.ok,
                                        toolMs = 0,
                                    ),
                                )
                                seqs.remove(ev.callId)?.let { endTool(it) }
                                names.remove(ev.callId)
                            }

                            is DshEv.State -> status = ev.text
                            is DshEv.Fail -> errText = ev.text
                            DshEv.Done -> Unit
                        }
                    }
                val fail = err ?: errText.takeIf { it.isNotBlank() }
                if (fail != null)
                    replyErr(
                        fail,
                        if (fail.contains("未安装") || fail.contains("Node")) ERR_ENV else "",
                    )
            } finally {
                chunks.value = "" to ""
                acc.setLength(0)
                seqs.values.forEach { runCatching { endTool(it) } }
                seqs.clear()
            }
        }

        private suspend fun runLoop() {
            if (Cfg.dshEngine) {
                runDshTurn()
                return
            }
            val ctx = currentCoroutineContext()
            if (Cfg.ctxResendLive) be = backendNow()
            val bk = be ?: backendNow().also { be = it }
            val temp = bk.temperature.takeIf { it >= 0f }?.toDouble()
            retry = null
            status = host.getString(R.string.ag_ask_model)
            busySince = System.currentTimeMillis()
            if (isFront())
                runCatching {
                    Island.taskStart(curTitle(), host.getString(R.string.island_running))
                }
            holdKeep(true)
            if (Cfg.ctxAuto) {
                if (Cfg.ctxBg) compactInBackground() else compact(false)
            }
            var turnMeta: MsgMeta? = null
            while (ctx.isActive) {
                if (gen != runGen) throw CancellationException("superseded")
                val payload = withContext(Dispatchers.IO) { inCtx { buildPayload() } }
                val t0 = System.currentTimeMillis()
                val firstAt = java.util.concurrent.atomic.AtomicLong(0L)
                // The thinking phase ends when the first body token arrives, its span is persisted
                val firstContentAt = java.util.concurrent.atomic.AtomicLong(0L)
                sContent.setLength(0)
                sReason.setLength(0)
                streamThinkMs = 0L
                chunks.value = "" to ""
                status = host.getString(R.string.ag_ask_model)
                busySince = System.currentTimeMillis()
                val emit: (String, String) -> Unit = { t, r ->
                    if (t.isNotEmpty() || r.isNotEmpty()) {
                        if (firstAt.get() == 0L) firstAt.set(System.currentTimeMillis())
                    }
                    if (t.isNotEmpty() && firstContentAt.get() == 0L) {
                        val now = System.currentTimeMillis()
                        firstContentAt.set(now)
                        // The thinking phase is over, publish its length for the live card
                        streamThinkMs = (now - t0).coerceAtLeast(0L)
                    }
                    val keepReason = bk.think && r.isNotEmpty()
                    if (t.isNotEmpty()) sContent.append(t)
                    if (keepReason) sReason.append(r)
                    chunks.value = sContent.toString() to sReason.toString()
                }
                val preSeqs = HashMap<String, Long>()
                val onToolEarly: (String, String) -> Unit = { id, name ->
                    val key = id.trim()
                    if (key.isNotEmpty() && name.isNotBlank() && !preSeqs.containsKey(key)) {
                        val seq = beginTool(name, "", callId = key)
                        if (seq > 0L) preSeqs[key] = seq
                    }
                }
                val onToolArgs: (String, Int) -> Unit = { id, len -> setToolLen(id, len) }
                val useBk = (if (toolTurnIn(payload)) decisionBackend() else null) ?: bk
                val bkKeys =
                    useBk.keys
                        .filter { it.isNotBlank() }
                        .ifEmpty { listOf(useBk.apiKey).filter { it.isNotBlank() } }
                val total = bkKeys.size.coerceAtLeast(1)
                val maxTry = if (Cfg.retryOn) Cfg.msgRetry.coerceIn(1, 10) else 0
                val gapMs = Cfg.retryGap.coerceIn(1, 15) * 1000L
                var attempt = 0
                retryAbort = false
                keyIdx = startKeyIdx(bkKeys, keyIdx)
                val rateKey = b.ai.net.api.llm.call.RateLimit.keyOf(useBk.profileId, useBk.model)
                var ratePermit = b.ai.net.api.llm.call.RateLimit.Permit.NONE
                var tA = 0L
                val resp =
                    try {
                        run {
                            while (true) {
                                if (useBk.rate.active)
                                    status = host.getString(R.string.ag_rate_wait)
                                ratePermit =
                                    b.ai.net.api.llm.call.RateLimit.await(
                                        rateKey,
                                        useBk.rate,
                                        b.ai.net.api.llm.call.RateLimit.estimate(payload),
                                    ) {
                                        retryAbort || !ctx.isActive
                                    }
                                if (!ctx.isActive) throw CancellationException("stopped")
                                if (useBk.rate.active)
                                    status = host.getString(R.string.ag_ask_model)
                                val useKey = bkKeys.getOrNull(keyIdx % total) ?: useBk.apiKey
                                val client =
                                    LlmClient(
                                        useBk.baseUrl,
                                        useKey,
                                        useBk.auth,
                                        protocol = useBk.protocol,
                                        sessionId = runSid ?: sessionId ?: "",
                                    )
                                tA = System.currentTimeMillis()
                                val got = runCatching {
                                    val streamed =
                                        withContext(Dispatchers.IO) {
                                            if (bk.noStream) {
                                                status = host.getString(R.string.ag_stream_off)
                                                client.chat(
                                                    useBk.model,
                                                    payload,
                                                    temp,
                                                    bk.think,
                                                    bk.thinkEffort,
                                                    bk.extraParams,
                                                )
                                            } else
                                                try {
                                                    client.chatStream(
                                                        useBk.model,
                                                        payload,
                                                        temp,
                                                        bk.think,
                                                        bk.thinkEffort,
                                                        bk.extraParams,
                                                        shouldStop = { !ctx.isActive },
                                                        onDelta = emit,
                                                        onTool = onToolEarly,
                                                        onToolArgs = onToolArgs,
                                                    )
                                                } catch (e: LlmException) {
                                                    if (sContent.isEmpty() && sReason.isEmpty())
                                                        null
                                                    else throw e
                                                }
                                        }
                                    streamed
                                        ?: run {
                                            status = host.getString(R.string.ag_stream_fallback)
                                            withContext(Dispatchers.IO) {
                                                client.chat(
                                                    useBk.model,
                                                    payload,
                                                    temp,
                                                    bk.think,
                                                    bk.thinkEffort,
                                                    bk.extraParams,
                                                )
                                            }
                                        }
                                }
                                val ok = got.getOrNull()
                                if (ok != null) {
                                    if (attempt > 0) retry = retry?.copy(phase = RetryInfo.PHASE_OK)
                                    keyIdx = (keyIdx + 1) % total
                                    return@run ok
                                }
                                val e = got.exceptionOrNull()
                                if (e != null && e !is CancellationException) {
                                    val fAt = System.currentTimeMillis()
                                    withContext(Dispatchers.IO) {
                                        Repo.recordUsage(
                                            fAt,
                                            Providers.byId(useBk.providerId).name,
                                            useBk.model,
                                            runSid ?: sessionId ?: "",
                                            0,
                                            0,
                                            0,
                                            ms = (fAt - tA).coerceAtLeast(0L),
                                            ok = false,
                                            code = if (e is LlmException) retryCodeOf(e) else 0,
                                            retry = attempt > 0,
                                            src = "chat",
                                        )
                                    }
                                }
                                b.ai.net.api.llm.call.RateLimit.settle(ratePermit, 0)
                                ratePermit = b.ai.net.api.llm.call.RateLimit.Permit.NONE
                                if (
                                    e is LlmException &&
                                        !retryAbort &&
                                        keyShouldFreeze(retryCodeOf(e))
                                ) {
                                    freezeFailed(bkKeys, keyIdx)
                                }
                                val empty = sContent.isEmpty() && sReason.isEmpty()
                                if (
                                    e is LlmException &&
                                        empty &&
                                        attempt < maxTry &&
                                        retryable(e) &&
                                        !retryAbort
                                ) {
                                    attempt++
                                    keyIdx = startKeyIdx(bkKeys, keyIdx + 1)
                                    retry =
                                        RetryInfo(
                                            code = retryCodeOf(e),
                                            detail = retryDetailOf(e),
                                            nth = attempt,
                                            total = maxTry,
                                            phase = RetryInfo.PHASE_RUNNING,
                                        )
                                    status = host.getString(R.string.ag_key_retry)
                                    sContent.setLength(0)
                                    sReason.setLength(0)
                                    chunks.value = "" to ""
                                    var waited = 0L
                                    while (waited < gapMs && !retryAbort) {
                                        delay(100L)
                                        waited += 100L
                                    }
                                    if (retryAbort) {
                                        retry =
                                            retry?.copy(
                                                phase = RetryInfo.PHASE_ABORT,
                                                nth = attempt,
                                            )
                                        throw e
                                    }
                                    continue
                                }
                                if (attempt > 0) {
                                    retry =
                                        retry?.copy(
                                            phase =
                                                if (retryAbort) RetryInfo.PHASE_ABORT
                                                else RetryInfo.PHASE_FAIL,
                                            detail = retryDetailOf(e ?: LlmException("请求失败")),
                                        )
                                }
                                throw e ?: LlmException("请求失败")
                            }
                            @Suppress("UNREACHABLE_CODE") throw LlmException("请求失败")
                        }
                    } catch (t: Throwable) {
                        b.ai.net.api.llm.call.RateLimit.settle(ratePermit, 0)
                        ratePermit = b.ai.net.api.llm.call.RateLimit.Permit.NONE
                        throw t
                    }
                val streamedReason = sReason.toString()
                chunks.value = "" to ""
                sContent.setLength(0)
                sReason.setLength(0)
                status = host.getString(R.string.ag_tidy)
                val content = resp.text("content")
                val reason =
                    resp
                        .text("reasoning_content")
                        .ifBlank { resp.text("reasoning") }
                        .ifBlank { streamedReason }
                val calls = parseCalls(resp)
                val t1 = System.currentTimeMillis()
                val doneAt = firstContentAt.get().let { if (it > 0L) it else t1 }
                val thinkMs = (doneAt - t0).coerceAtLeast(0L)
                val meta = metaOf(resp, payload, content, reason, t0, t1, firstAt.get(), thinkMs)
                b.ai.net.api.llm.call.RateLimit.settle(
                    ratePermit,
                    meta.promptTokens + meta.completionTokens,
                )
                turnMeta = turnMeta?.plus(meta) ?: meta
                val shown = Mask.text(content)
                val think = Mask.text(reason)
                val firstTry = firstAt.get().let { if (it >= tA) it - tA else 0L }
                withContext(Dispatchers.IO) {
                    Repo.recordUsage(
                        meta.at,
                        meta.provider,
                        meta.model,
                        runSid ?: sessionId ?: "",
                        meta.promptTokens,
                        meta.cachedTokens,
                        meta.completionTokens,
                        ms = (t1 - tA).coerceAtLeast(0L),
                        firstMs = firstTry,
                        retry = attempt > 0,
                        src = "chat",
                        cacheWrite = meta.cacheWriteTokens,
                    )
                }
                val parsed =
                    if (calls.isEmpty()) Suggests.parse(shown)
                    else Suggests.Parsed(shown, emptyList())
                val answer = parsed.body
                val suggests = if (Cfg.suggestOn) parsed.suggests else emptyList()
                val segs =
                    if (calls.isEmpty() && Cfg.waifuMode) {
                        Waifu.splitBy(Cfg.waifuSplit, answer)
                    } else listOf(answer)
                segs.forEachIndexed { n, seg ->
                    val head = n == 0
                    val tail = n == segs.lastIndex
                    if (!head) {
                        val gap = Waifu.gapMs(seg, Cfg.waifuTypeMs)
                        if (Cfg.waifuTyping && segs.size > 1) {
                            typing = true
                            try {
                                delay(gap)
                            } finally {
                                typing = false
                            }
                        } else {
                            delay(gap)
                        }
                    }
                    append(
                        ChatMsg(
                            role = "assistant",
                            content = seg,
                            toolCalls = if (head) calls else emptyList(),
                            reasoning = if (head) think else "",
                            meta = if (tail && calls.isEmpty()) (turnMeta ?: meta) else null,
                            suggests = if (tail && calls.isEmpty()) suggests else emptyList(),
                        ),
                    )
                    if (tail && calls.isEmpty()) {
                        runCatching {
                            val m = turnMeta ?: meta
                            b.ai.device.pet.Pet.turnSpent(
                                b.ai.core.data.usage.Price.now()
                                    .cost(
                                        m.promptTokens.toLong(),
                                        m.cachedTokens.toLong(),
                                        m.completionTokens.toLong(),
                                    ),
                                m.totalTokens.toLong(),
                            )
                        }
                    }
                }
                if (calls.isEmpty()) {
                    if (myMode == AgentMode.PLAN) {
                        when (val v = approvePlan(answer)) {
                            PlanVerdict.Confirm -> {
                                myMode = AgentMode.STANDARD
                                withContext(Dispatchers.IO) {
                                    Repo.setMode(sid, AgentMode.STANDARD.id)
                                }
                                if (isFront()) Cfg.agentMode = AgentMode.STANDARD
                                append(
                                    ChatMsg(
                                        role = "user",
                                        content = "计划已确认，已退出计划模式，按上面的计划开始执行。",
                                    ),
                                )
                                status = host.getString(R.string.ag_think_again)
                                busySince = System.currentTimeMillis()
                                continue
                            }
                            is PlanVerdict.Revise -> {
                                append(
                                    ChatMsg(
                                        role = "user",
                                        content = "这一版计划先不执行，按下面的意见调整后重新给一版完整计划：\n" + v.note,
                                    ),
                                )
                                status = host.getString(R.string.ag_think_again)
                                busySince = System.currentTimeMillis()
                                continue
                            }
                            PlanVerdict.Dismiss -> {
                                if (isFront()) Speak.say(answer)
                                break
                            }
                        }
                    }
                    if (isFront()) Speak.say(answer)
                    break
                }
                val seqs = calls.map { c ->
                    preSeqs.remove(c.id.trim())
                        ?: beginTool(c.name, c.arguments, callId = c.id.trim())
                }
                preSeqs.values.forEach { endTool(it) }
                preSeqs.clear()
                suspend fun one(i: Int) {
                    val c = calls[i]
                    val rs = seqs[i]
                    try {
                        if (!ctx.isActive) return
                        val args = parseArgs(c)
                        if (args == null) {
                            failArgs(c)
                            return
                        }
                        setToolArgs(rs, c.arguments)
                        if (c.name == Tools.ASK) {
                            status = host.getString(R.string.ag_ask_fmt, i + 1, calls.size)
                            busySince = System.currentTimeMillis()
                            appendToolMsg(c, askUser(args), Route.SANDBOX, false)
                            return
                        }
                        if (c.name == Tools.SUB) {
                            val qa = args
                            val tasks = subTasks(qa)
                            if (tasks.isEmpty()) {
                                appendToolMsg(c, "没有可执行的子任务（tasks 为空）。", Route.SANDBOX, true)
                                return
                            }
                            status = host.getString(R.string.ag_sub_start, tasks.size)
                            busySince = System.currentTimeMillis()
                            val tExec = System.currentTimeMillis()
                            val secSub = Tools.timeoutFor(args)
                            val gr =
                                guardTool(c.name, args) {
                                    inCtx {
                                        SubAgents.run(
                                            tasks,
                                            onStatus = { s -> status = s },
                                            confirm = { n, a, id -> confirmFromSub(n, a, id) },
                                        )
                                    }
                                }
                            status = host.getString(R.string.ag_think_again)
                            busySince = System.currentTimeMillis()
                            val subText =
                                gr?.getOrNull()
                                    ?: (gr?.exceptionOrNull()?.let {
                                        "子智能体执行异常：" + (it.message ?: "未知错误")
                                    } ?: timeoutText(c.name, secSub))
                            appendToolMsg(
                                c,
                                subText,
                                Route.SANDBOX,
                                gr?.getOrNull() == null,
                                System.currentTimeMillis() - tExec,
                            )
                            return
                        }
                        if (c.name == Tools.FLOW_RUN) {
                            val qa = args
                            val flow = flowOf(qa)
                            if (flow == null) {
                                appendToolMsg(
                                    c,
                                    "没有可执行的工作流：要么给 flow_id，要么给 name + steps。",
                                    Route.SANDBOX,
                                    true,
                                )
                                return
                            }
                            status = "工作流「" + flow.name + "」开始，共 " + flow.steps.size + " 步"
                            busySince = System.currentTimeMillis()
                            val tExec = System.currentTimeMillis()
                            val secFlow = Tools.timeoutFor(args)
                            val gRes =
                                guardTool(c.name, args) {
                                    inCtx {
                                        FlowRunner.run(
                                            flow,
                                            onStatus = { s -> status = s },
                                            confirm = { n, a, id -> confirmFromSub(n, a, id) },
                                        )
                                    }
                                }
                            val out = gRes?.getOrNull()
                            if (out == null) {
                                status = host.getString(R.string.ag_think_again)
                                busySince = System.currentTimeMillis()
                                val why =
                                    gRes?.exceptionOrNull()?.let {
                                        "工作流执行异常：" + (it.message ?: "未知错误")
                                    } ?: timeoutText(c.name, secFlow)
                                appendToolMsg(
                                    c,
                                    why,
                                    Route.SANDBOX,
                                    true,
                                    System.currentTimeMillis() - tExec,
                                )
                                return
                            }
                            if (flow.id.isNotBlank()) {
                                runCatching {
                                    b.ai.core.task.alarm.Runs.add(
                                        b.ai.core.task.alarm.Runs.FLOW,
                                        flow.id,
                                        out.ok,
                                        flow.name,
                                        out.text,
                                    )
                                }
                                Flows.mark(flow.id, out.ok, out.text)
                            }
                            status = host.getString(R.string.ag_think_again)
                            busySince = System.currentTimeMillis()
                            appendToolMsg(
                                c,
                                out.text,
                                Route.SANDBOX,
                                !out.ok,
                                System.currentTimeMillis() - tExec,
                            )
                            return
                        }
                        if (!Tools.allowed(c.name)) {
                            appendToolMsg(
                                c,
                                "当前运行模式不允许调用「" + Tools.label(c.name) + "」，本次没有执行。",
                                Route.SANDBOX,
                                true,
                            )
                            return
                        }
                        if (!Perms.ok(App.self)) {
                            val lack = Perms.missing(App.self).joinToString("、") { Perms.label(it) }
                            appendToolMsg(
                                c,
                                "缺少系统权限（$lack），已直接拒绝本次工具调用。请到系统设置 → 应用 → 权限里重新开启。",
                                Route.SANDBOX,
                                true,
                            )
                            return
                        }
                        status =
                            host.getString(
                                R.string.ag_wait_fmt,
                                Tools.label(c.name),
                                i + 1,
                                calls.size,
                            )
                        busySince = System.currentTimeMillis()
                        val allowed = decide(c)
                        if (!allowed) {
                            appendToolMsg(c, "用户拒绝执行该工具调用，未做任何改动。", Route.SANDBOX, true)
                            return
                        }
                        status =
                            host.getString(
                                R.string.ag_run_fmt,
                                Tools.label(c.name),
                                i + 1,
                                calls.size,
                            )
                        busySince = System.currentTimeMillis()
                        if (!quietCall(c.name, args) && Cfg.toolCapsule) {
                            if (isFront())
                                b.ai.device.sys.host.Capsule.show(
                                    host.getString(R.string.ag_capsule_fmt, Tools.label(c.name)),
                                )
                        }
                        val tTool = System.currentTimeMillis()
                        val secTool = Tools.timeoutFor(args)
                        val gr =
                            try {
                                guardTool(c.name, args) {
                                    inCtx {
                                        runInterruptible(Dispatchers.IO) {
                                            b.ai.core.misc.state.ToolProgress.scoped(
                                                { snap -> setToolProgress(seqs[i], snap.percent, snap.speed) },
                                            ) {
                                                Tools.execute(c.name, Tools.stripTimeout(args))
                                            }
                                        }
                                    }
                                }
                            } finally {
                                if (isFront()) b.ai.device.sys.host.Capsule.hide()
                            }
                        val out =
                            when {
                                gr == null ->
                                    ToolOutcome(
                                        false,
                                        timeoutText(c.name, secTool),
                                        Route.SANDBOX,
                                    )
                                gr.isSuccess -> gr.getOrThrow()
                                else ->
                                    ToolOutcome(
                                        false,
                                        "工具执行异常：" + (gr.exceptionOrNull()?.message ?: "未知错误"),
                                        Route.SANDBOX,
                                    )
                            }
                        appendToolMsg(
                            c,
                            out.text,
                            out.route,
                            !out.ok,
                            System.currentTimeMillis() - tTool,
                        )
                    } finally {
                        endTool(rs)
                    }
                }
                var ci = 0
                val sem = Semaphore(PARALLEL_TOOLS)
                while (ci < calls.size) {
                    if (serialOnly(calls[ci])) {
                        one(ci)
                        ci++
                        continue
                    }
                    val batch = ArrayList<Int>()
                    while (ci < calls.size && !serialOnly(calls[ci])) {
                        batch.add(ci)
                        ci++
                    }
                    if (batch.size == 1) {
                        one(batch[0])
                        continue
                    }
                    try {
                        val ready = ArrayList<Int>()
                        for (i in batch) {
                            val c = calls[i]
                            if (!ctx.isActive) break
                            if (!Tools.allowed(c.name)) {
                                appendToolMsg(
                                    c,
                                    "当前运行模式不允许调用「" + Tools.label(c.name) + "」，本次没有执行。",
                                    Route.SANDBOX,
                                    true,
                                )
                                continue
                            }
                            if (!Perms.ok(App.self)) {
                                val lack =
                                    Perms.missing(App.self).joinToString("、") { Perms.label(it) }
                                appendToolMsg(
                                    c,
                                    "缺少系统权限（$lack），已直接拒绝本次工具调用。请到系统设置 → 应用 → 权限里重新开启。",
                                    Route.SANDBOX,
                                    true,
                                )
                                continue
                            }
                            status =
                                host.getString(
                                    R.string.ag_wait_fmt,
                                    Tools.label(c.name),
                                    i + 1,
                                    calls.size,
                                )
                            busySince = System.currentTimeMillis()
                            if (!decide(c)) {
                                appendToolMsg(c, "用户拒绝执行该工具调用，未做任何改动。", Route.SANDBOX, true)
                                continue
                            }
                            setToolArgs(seqs[i], c.arguments)
                            ready.add(i)
                        }
                        if (ready.size == 1) {
                            val o = execOne(calls[ready[0]], seqs[ready[0]])
                            appendToolMsg(calls[ready[0]], o.text, o.route, !o.ok, o.ms)
                        } else if (ready.size > 1) {
                            status = host.getString(R.string.ag_par_fmt, ready.size)
                            busySince = System.currentTimeMillis()
                            val done = java.util.concurrent.atomic.AtomicInteger(0)
                            val outs = coroutineScope {
                                ready
                                    .map { i ->
                                        async {
                                            sem.withPermit {
                                                val o = execOne(calls[i], seqs[i])
                                                status =
                                                    host.getString(
                                                        R.string.ag_par_done,
                                                        done.incrementAndGet(),
                                                        ready.size,
                                                    )
                                                o
                                            }
                                        }
                                    }
                                    .awaitAll()
                            }
                            ready.forEachIndexed { k, i ->
                                appendToolMsg(
                                    calls[i],
                                    outs[k].text,
                                    outs[k].route,
                                    !outs[k].ok,
                                    outs[k].ms,
                                )
                            }
                        }
                    } finally {
                        batch.forEach { endTool(seqs[it]) }
                    }
                }
                status = host.getString(R.string.ag_think_again)
                busySince = System.currentTimeMillis()
            }
        }

        private fun serialOnly(c: ToolCall): Boolean =
            c.name == Tools.ASK ||
                c.name == Tools.SUB ||
                c.name == Tools.FLOW_RUN ||
                c.name == Tools.SCREEN ||
                c.name == Tools.LINUX

        private fun parseArgs(c: ToolCall): JSONObject? = runCatching {
            JSONObject(c.arguments)
        }
            .getOrNull()

        private fun badArgsText(c: ToolCall): String =
            b.ai.net.api.llm.call.CallGuard.badArgsText(c.name, c.arguments)

        private suspend fun failArgs(c: ToolCall) {
            appendToolMsg(c, badArgsText(c), Route.SANDBOX, true)
        }

        private data class ToolOut(
            val text: String,
            val route: Route,
            val ok: Boolean,
            val ms: Long,
        )

        private suspend fun execOne(c: ToolCall, seq: Long = 0L): ToolOut {
            val args = parseArgs(c) ?: return ToolOut(badArgsText(c), Route.SANDBOX, false, 0)
            val t0 = System.currentTimeMillis()
            val secOne = Tools.timeoutFor(args)
            val r =
                guardTool(c.name, args) {
                    inCtx {
                        runInterruptible(Dispatchers.IO) {
                            b.ai.core.misc.state.ToolProgress.scoped(
                                { snap -> setToolProgress(seq, snap.percent, snap.speed) },
                            ) {
                                Tools.execute(c.name, Tools.stripTimeout(args))
                            }
                        }
                    }
                }
            val ms = System.currentTimeMillis() - t0
            if (r == null) return ToolOut(timeoutText(c.name, secOne), Route.SANDBOX, false, ms)
            val o =
                r.getOrNull()
                    ?: return ToolOut(
                        "工具执行异常：" + (r.exceptionOrNull()?.message ?: "未知错误"),
                        Route.SANDBOX,
                        false,
                        ms,
                    )
            return ToolOut(o.text, o.route, o.ok, ms)
        }

        private fun flowOf(args: JSONObject): Flow? {
            val id = args.optString("flow_id").trim()
            if (id.isNotBlank()) return Flows.byId(id)
            val steps = Flows.stepsFrom(args.optJSONArray("steps"))
            if (steps.isEmpty()) return null
            return Flow(
                id = "",
                name = args.optString("name").trim().ifBlank { "临时工作流" },
                steps = steps,
            )
        }

        private fun subTasks(args: JSONObject): List<SubTask> {
            val arr = args.optJSONArray("tasks") ?: return emptyList()
            val out = ArrayList<SubTask>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i)
                if (o != null) {
                    val t = o.text("task").trim()
                    if (t.isNotEmpty()) {
                        val title = o.text("title").trim().ifBlank { "任务" + (i + 1) }
                        out.add(
                            SubTask(
                                title = title,
                                task = t,
                                priority = o.text("priority").trim().ifBlank { "normal" },
                                agent = o.text("agent").trim(),
                            ),
                        )
                    }
                } else {
                    val s = arr.optString(i).trim()
                    if (s.isNotEmpty()) out.add(SubTask("任务" + (i + 1), s))
                }
            }
            return out.take(SubAgents.MAX_TASKS)
        }

        private fun quietCall(name: String, args: JSONObject): Boolean {
            if (name != Tools.SCREEN) return false
            val a = args.optString("action").lowercase()
            return a == "quiet" || a == "stop" || a == "end"
        }

        private suspend fun approvePlan(text: String): PlanVerdict {
            val d = CompletableDeferred<PlanVerdict>()
            plan = PlanReq(text, d)
            if (Cfg.petSound && Cfg.petApproveSound) {
                b.ai.core.pet.sound.PetSound.event(
                    host,
                    b.ai.core.pet.sound.PetEvent.APPROVE,
                    Cfg.petSoundVol / 100f,
                )
            }
            status = host.getString(R.string.pl_wait)
            val v =
                try {
                    d.await()
                } finally {
                    plan = null
                }
            status = host.getString(R.string.ag_think_again)
            return v
        }

        fun answerAsk(answers: List<String>): AskDrop? {
            val v = askPanel ?: return null
            val live = ask?.takeIf { it.id == v.id }
            askPanel = null
            ask = null
            askSaveJob?.cancel()
            askSaveJob = null
            AskDrafts.clear(sid)
            if (live != null) {
                if (!live.deferred.isCompleted) live.deferred.complete(answers)
                return null
            }
            return AskDrop(v.id, v.questions, answers)
        }

        fun editAsk(
            page: Int,
            picked: List<List<Int>>,
            custom: List<String>,
            customOn: List<Boolean>,
        ) {
            val v = askPanel ?: return
            val next = v.copy(picked = picked, custom = custom, customOn = customOn, page = page)
            askPanel = next
            askSaveJob?.cancel()
            askSaveJob = scope.launch {
                delay(450)
                if (askPanel?.id != next.id) return@launch
                withContext(Dispatchers.IO) {
                    AskDrafts.save(
                        sid,
                        AskDrafts.Panel(
                            id = next.id,
                            questions =
                                next.questions.mapIndexed { i, q ->
                                    AskDrafts.Q(
                                        title = q.title,
                                        options = q.options,
                                        multi = q.multi,
                                        other = q.other,
                                        must = q.must,
                                        picked = picked.getOrElse(i) { emptyList() },
                                        custom = custom.getOrElse(i) { "" },
                                        customOn = customOn.getOrElse(i) { false },
                                    )
                                },
                            page = page,
                        ),
                    )
                }
            }
        }

        fun dropAsk() {
            askPanel = null
            ask = null
            askSaveJob?.cancel()
            askSaveJob = null
            AskDrafts.clear(sid)
        }

        internal fun restoreAsk() {
            if (askPanel != null) return
            scope.launch {
                val p = withContext(Dispatchers.IO) { AskDrafts.load(sid) } ?: return@launch
                if (askPanel != null) return@launch
                askPanel = p.toView()
            }
        }

        fun answerPlan(v: PlanVerdict) {
            val p = plan ?: return
            plan = null
            if (!p.deferred.isCompleted) p.deferred.complete(v)
        }

        private suspend fun askUser(args: JSONObject): String {
            val arr = args.optJSONArray("questions") ?: return "ask_user 需要 questions 数组"
            val qs = ArrayList<AskQuestion>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val title = o.optString("q").trim().ifBlank { o.optString("question").trim() }
                if (title.isBlank()) continue
                val opts = ArrayList<String>()
                o.optJSONArray("options")?.let { list ->
                    for (k in 0 until list.length()) {
                        val v = list.optString(k).trim()
                        if (v.isNotEmpty()) opts.add(v)
                    }
                }
                qs.add(
                    AskQuestion(
                        title,
                        opts,
                        o.optBoolean("multi", false),
                        o.optBoolean("other", true),
                        o.optBoolean("must", false),
                    ),
                )
            }
            if (qs.isEmpty()) return "ask_user 格式不对：questions 里每项要有 q 与 options"
            val d = CompletableDeferred<List<String>>()
            val req = AskReq(qs, d)
            ask = req
            if (Cfg.petSound && Cfg.petAskSound) {
                b.ai.core.pet.sound.PetSound.event(
                    host,
                    b.ai.core.pet.sound.PetEvent.ASK,
                    Cfg.petSoundVol / 100f,
                )
            }
            val panel =
                AskView(
                    id = req.id,
                    questions = qs,
                    picked = qs.map { emptyList() },
                    custom = qs.map { "" },
                    customOn = qs.map { false },
                    page = 0,
                )
            askPanel = panel
            withContext(Dispatchers.IO) {
                AskDrafts.save(
                    sid,
                    AskDrafts.Panel(
                        id = req.id,
                        questions =
                            qs.map {
                                AskDrafts.Q(it.title, it.options, it.multi, it.other, it.must)
                            },
                        page = 0,
                    ),
                )
            }
            val ans =
                try {
                    d.await()
                } finally {
                    ask = null
                    askPanel = null
                    askSaveJob?.cancel()
                    askSaveJob = null
                }
            if (ans.isEmpty()) return "用户跳过了提问，没有作答。"
            return AskText.of(qs, ans)
        }

        private fun metaOf(
            resp: JSONObject,
            payload: JSONArray,
            content: String,
            reason: String,
            t0: Long,
            t1: Long,
            firstAt: Long,
            thinkMs: Long = 0L,
        ): MsgMeta {
            val u = resp.optJSONObject("usage")
            val pTok = u?.optInt("prompt_tokens", 0) ?: 0
            val cTok = u?.optInt("completion_tokens", 0) ?: 0
            val cached =
                maxOf(
                    UsageParse.cachedOf(u),
                    resp.optJSONObject("usageMetadata")?.optInt("cachedContentTokenCount", 0) ?: 0,
                )
            val prompt = if (pTok > 0) pTok else (payload.toString().length / 1.8).toInt()
            val completion =
                if (cTok > 0) cTok else ((content.length + reason.length) / 1.8).toInt()
            return MsgMeta(
                at = t1,
                ms = t1 - t0,
                firstMs = if (firstAt > 0L) firstAt - t0 else 0L,
                thinkMs = thinkMs,
                promptTokens = prompt,
                completionTokens = completion,
                cachedTokens = cached.coerceIn(0, prompt),
                // Cache writes reported by the provider, clipped into the prompt budget
                cacheWriteTokens = UsageParse.cacheWriteOf(u).coerceIn(0, (prompt - cached).coerceAtLeast(0)),
                provider = Providers.byId(be?.providerId ?: Cfg.providerId).name,
                model = be?.model ?: Cfg.model,
            )
        }

        internal fun beginTool(
            name: String,
            args: String,
            fromSub: Boolean = false,
            callId: String = "",
        ): Long =
            synchronized(runLock) {
                runSeq++
                runningTools =
                    runningTools +
                        RunningTool(
                            seq = runSeq,
                            name = name,
                            args = args,
                            fromSub = fromSub,
                            callId = callId,
                            argsLen = args.length,
                        )
                runSeq
            }

        internal fun setToolLen(callId: String, len: Int) {
            val key = callId.trim()
            if (key.isEmpty()) return
            synchronized(runLock) {
                runningTools = runningTools.map {
                    if (it.callId == key) it.copy(argsLen = len) else it
                }
            }
        }

        internal fun endTool(seq: Long) {
            synchronized(runLock) { runningTools = runningTools.filterNot { it.seq == seq } }
        }

        // Live progress of one running tool, percent is -1 while the tool reports nothing
        internal fun setToolProgress(seq: Long, percent: Int, speed: Long) {
            if (seq <= 0L) return
            synchronized(runLock) {
                runningTools = runningTools.map {
                    if (it.seq == seq) it.copy(percent = percent, speed = speed) else it
                }
            }
        }

        internal fun setToolArgs(seq: Long, args: String) {
            if (seq <= 0L || args.isBlank()) return
            synchronized(runLock) {
                runningTools = runningTools.map {
                    if (it.seq == seq) it.copy(args = args, argsLen = args.length) else it
                }
            }
        }

        internal suspend fun <T> guardTool(
            tag: String,
            args: JSONObject? = null,
            block: suspend () -> T,
        ): Result<T>? {
            val sec = Tools.timeoutFor(args)
            if (sec <= 0) return runCatching { block() }
            val box = CompletableDeferred<Result<T>>()
            val job =
                CoroutineScope(Dispatchers.IO + SupervisorJob()).launch {
                    box.complete(runCatching { block() })
                }
            toolTasks.add(job)
            job.invokeOnCompletion { toolTasks.remove(job) }
            val out = withTimeoutOrNull(sec * 1000L) { box.await() }
            if (out == null) job.cancel()
            return out
        }

        internal fun timeoutText(name: String, sec: Int = Cfg.toolTimeoutSec): String =
            "工具执行超时：「" +
                Tools.label(name) +
                "」超过 " +
                sec +
                " 秒没有返回，已放弃等待并判为失败，本次没有产生任何结果。" +
                "如需长时间任务，可到 设置 → 扩展 → 工具权限 里调大「工具执行超时」后重试。"

        private fun clearTools() {
            synchronized(runLock) { runningTools = emptyList() }
        }

        internal suspend fun confirmFromSub(
            name: String,
            args: JSONObject,
            callId: String,
        ): Boolean {
            val quick = PermQuick.of(myPerm)
            // The risk of a sub agent call depends on its arguments, app_setting proves that
            val risk = Tools.risk(name, args)
            val always = risk == ToolRisk.EXTREME
            when (PermPolicy.decision(quick, Cfg.policyEff(name), always)) {
                PermPolicy.Decision.ALLOW -> return true
                PermPolicy.Decision.DENY -> return false
                PermPolicy.Decision.ASK -> {}
            }
            return confirmGate.withLock {
                val d = CompletableDeferred<Boolean>()
                pending =
                    PendingTool(
                        ToolCall(callId, name, args.toString()),
                        args,
                        routeOf(name, args),
                        risk,
                        d,
                        PermPolicy.alwaysAsk(quick, always),
                    )
                status = host.getString(R.string.ag_sub_ask, Tools.label(name))
                busySince = System.currentTimeMillis()
                try {
                    d.await()
                } finally {
                    pending = null
                }
            }
        }

        private suspend fun decide(c: ToolCall): Boolean {
            val quick = PermQuick.of(myPerm)
            // Arguments must be parsed before the risk lookup since some calls are extreme only for specific actions
            val args = parseArgs(c)
            val risk = Tools.risk(c.name, args)
            val always = risk == ToolRisk.EXTREME
            val p = Cfg.policyEff(c.name)
            if (quick == PermQuick.FOLLOW) {
                if (p == "allow" && !always) return true
                if (p == "deny") return false
            }
            if (args == null) return false
            when (PermPolicy.decision(quick, p, always)) {
                PermPolicy.Decision.ALLOW -> return true
                PermPolicy.Decision.DENY -> return false
                PermPolicy.Decision.ASK -> {}
            }
            val route = routeOf(c.name, args)
            val d = CompletableDeferred<Boolean>()
            pending =
                PendingTool(c, args, route, risk, d, PermPolicy.alwaysAsk(quick, always))
            return d.await()
        }

        fun routeOf(name: String, args: JSONObject): Route {
            return when (name) {
                Tools.READ,
                Tools.WRITE,
                Tools.EDIT,
                Tools.MAKE_DIR,
                Tools.DELETE -> Router.route(Workspace.resolve(args.optString("path")))
                Tools.RAIL,
                Tools.WEB_SEARCH,
                Tools.LINUX -> Route.SANDBOX
                Tools.FX,
                Tools.WORLD_TIME -> Route.SANDBOX
                Tools.QQ_BOT -> Route.SANDBOX
                Tools.MODEL3D -> Route.SANDBOX
                Tools.PLC_DRAW -> Route.SANDBOX
                // Rendering runs inside the app sandbox, the source path never needs root
                Tools.VIEW -> Route.SANDBOX
                Tools.DEVICE ->
                    if (b.ai.device.sys.hw.Hw.appLevel(args.optString("action").orEmpty()))
                        Route.SANDBOX
                    else
                        when (Cfg.workMode) {
                            WorkMode.ROOT -> Route.ROOT
                            WorkMode.SHIZUKU -> Route.SHIZUKU
                            WorkMode.NORMAL -> Route.SANDBOX
                        }
                Tools.MEDIA_CONTROL ->
                    if (b.ai.device.sys.hw.media.Media.appLevel(args.optString("action").orEmpty()))
                        Route.SANDBOX
                    else
                        when (Cfg.workMode) {
                            WorkMode.ROOT -> Route.ROOT
                            WorkMode.SHIZUKU -> Route.SHIZUKU
                            WorkMode.NORMAL -> Route.SANDBOX
                        }
                else ->
                    if (name.startsWith(Tools.MCP)) Route.SANDBOX
                    else
                        when (Cfg.workMode) {
                            WorkMode.ROOT -> Route.ROOT
                            WorkMode.SHIZUKU -> Route.SHIZUKU
                            WorkMode.NORMAL -> Route.SANDBOX
                        }
            }
        }

        private fun parseCalls(msg: JSONObject): List<ToolCall> {
            val arr = msg.optJSONArray("tool_calls") ?: return emptyList()
            val out = ArrayList<ToolCall>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val f = o.optJSONObject("function") ?: continue
                out.add(
                    ToolCall(
                        id = o.optString("id"),
                        name = f.optString("name"),
                        arguments = f.optString("arguments", "{}"),
                    ),
                )
            }
            return out
        }

        private fun systemPrompt(): String {
            val persona = Personas.prompt()
            val custom = Cfg.systemPrompt.trim()
            // Identity first, then the extra prompt and the persona card
            val head = promptHead(PromptStore.identity, persona, custom, Cfg.promptOrder)
            if (myMode.noInject) return head.trimEnd()
            val flow = Workflows.prompt(Cfg.workflow)
            val dev =
                "${Build.MANUFACTURER} ${Build.MODEL} / Android ${Build.VERSION.RELEASE}(SDK ${Build.VERSION.SDK_INT})"
            val mode = PromptI18n.pick("wmode." + Cfg.workMode.id)
            val tags = PromptTags.prompt()
            val emoji = Emojis.prompt()
            val searching = Search.selected != null
            val citeOn = Cfg.searchCite
            val tools = Tools.all.filter { Tools.allowed(it) }.joinToString(" / ")
            return buildString {
                append(head)
                if (tags.isNotBlank()) append(tags).append("\n\n")
                if (emoji.isNotBlank()) append(emoji).append("\n")
                append(flow).append("\n\n")
                append(modePrompt()).append("\n\n")
                if (Cfg.planFirst) append(planPrompt()).append("\n\n")
                if (Cfg.injectMem) {
                    val memo = Memory.prompt(Cfg.injectMemCount)
                    if (memo.isNotBlank()) append(memo).append("\n")
                }
                if (Cfg.injectDevice) {
                    append(PromptI18n.pick("label.device")).append(dev)
                    append(PromptI18n.pick("label.workmode")).append(mode)
                    append(PromptI18n.pick("label.datazone")).append(Router.dataZone(App.self))
                    if (Cfg.workMode == WorkMode.NORMAL) {
                        append(PromptI18n.pick("label.note"))
                    }
                    append(PromptI18n.pick("label.period"))
                    append("\n")
                }
                append(PromptI18n.pick("label.tool"))
                    .append(tools)
                    .append(PromptI18n.pick("label.period"))
                    .append(PromptStore.toolHint)
                // Partial injection trims part of the table to a name plus a summary, so say the
                // parameters of those tools need a lookup. Names mode drops everything and the
                // hint above already covers that case
                if (Cfg.toolInjectMode == Cfg.INJECT_PARTIAL && Tools.nameOnly().isNotEmpty()) {
                    append(PromptStore.toolNames)
                }
                if (Tools.allowed(Tools.SCREEN)) append(PromptStore.screenStep)
                if ((Cfg.injectNoti || Cfg.injectUsage) && !strictTone(persona, custom))
                    append(PromptStore.care)
                append(if (searching && citeOn) PromptStore.searchOn else PromptStore.searchOff)
                append("\n")
                val ws = workspacePart()
                if (ws.isNotBlank()) append(ws)
                if (!(be?.toolCall ?: Cfg.modelToolCall)) append(PromptStore.noTool).append("\n")
                if (!(be?.vision ?: Cfg.modelVision)) append(PromptStore.noVision).append("\n")
                append(if (Workspace.bound()) PromptStore.rulesBound else PromptStore.rulesAbs)
                if (Cfg.maskOut) append(PromptStore.ruleMask)
                append(PromptStore.diagramRule).append("\n")
                if (Cfg.suggestOn) append(PromptStore.suggestRule).append("\n")
                append(skillPart())
                append(Env.stable())
            }
        }

        private fun planPrompt(): String = buildString {
            val chain = Cfg.orchChainOn
            val dag = Cfg.orchDagOn
            if (!chain && !dag) return@buildString
            if (Cfg.planComplexOnly) append(PromptStore.planComplex)
            val full = Cfg.orchFull
            if (full && chain && dag) append(PromptStore.planFullBridge)
            if (chain) {
                append(PromptStore.planChain)
                if (!Cfg.chainShow) append(PromptStore.planSilent)
                if (!Cfg.chainRetry) append(PromptStore.planStop)
                append(PromptStore.planLimit(Cfg.chainMaxSteps))
                val extra = Cfg.chainExtra.trim()
                if (extra.isNotBlank()) append(PromptStore.planExtraLabel).append(extra).append("。")
            }
            if (dag) {
                append(PromptStore.planDag)
                if (!Cfg.dagParallel) append(PromptStore.planNoParallel)
                if (!Cfg.dagShow) append(PromptStore.planDagSilent)
                if (!Cfg.dagRetry) append(PromptStore.planStop)
                append(PromptStore.planLimit(Cfg.dagMaxNodes))
                val extra = Cfg.dagExtra.trim()
                if (extra.isNotBlank()) append(PromptStore.planExtraLabel).append(extra).append("。")
            }
            if (full) {
                if (Cfg.orchPlanMode) append(PromptStore.planFullConfirm)
                if (Cfg.orchDualPlan) append(PromptStore.planFullDual)
                if (Cfg.orchDualPlan && Cfg.orchBackupPlan) append(PromptStore.planFullBackup)
                if (Cfg.orchAutoPriority) append(PromptStore.planFullPriority)
            }
        }

        private val STRICT_TONE =
            listOf("严谨", "不废话", "简洁", "直接", "专业", "严肃", "公事公办", "少寒暄", "不要寒暄", "只回答")

        private fun strictTone(vararg texts: String): Boolean {
            val s = texts.joinToString(" ")
            return STRICT_TONE.any { s.contains(it) }
        }

        private fun modePrompt(): String =
            when (myMode) {
                AgentMode.PLAN -> PromptStore.modePlan
                AgentMode.STANDARD -> PromptStore.modeStandard
                AgentMode.CODE -> PromptStore.modeCode
                AgentMode.MINIMAL -> PromptStore.modeMinimal
                AgentMode.CREATOR -> PromptStore.modeCreator
                AgentMode.NONE -> ""
            }

        private fun workspacePart(): String {
            if (Workspace.path().isEmpty()) return PromptStore.wsNone + "\n"
            if (!Workspace.bound()) return ""
            return PromptStore.wsBound(Workspace.path(), Workspace.INDEX, runTree())
        }

        private fun skillPart(): String {
            val s = SkillPacks.prompt()
            return if (s.isBlank()) "" else "\n\n" + s
        }

        private fun buildPayload(): JSONArray {
            val list = hist()
            val arr = JSONArray()
            snapRun()
            val sys = systemPrompt()
            if (sys.isNotBlank()) arr.put(JSONObject().put("role", "system").put("content", sys))
            val bound = boundOf(list)
            val keepImgs =
                list
                    .asReversed()
                    .asSequence()
                    .filter { it.role == "user" && it.images.isNotEmpty() && it.id > bound }
                    .take(IMG_KEEP)
                    .map { it.id }
                    .toHashSet()
            val vision = be?.vision ?: Cfg.modelVision
            val descIds: Set<Long> =
                if (vision) emptySet()
                else
                    buildSet {
                        addAll(keepImgs)
                        list.lastOrNull { it.role == "user" && hasMedia(it) }?.let { add(it.id) }
                    }
            list
                .lastOrNull { it.role == "summary" }
                ?.let { s ->
                    val head = PromptI18n.pick("summary.prefix")
                    arr.put(
                        JSONObject()
                            .put("role", "user")
                            .put("content", head + stripMarker(s.content)),
                    )
                }
            val open = LinkedHashMap<String, String>()
            // Rendered pictures of the newest tool batch, sent as one synthetic user turn
            val shots = ArrayList<String>()
            fun flushShots() {
                if (shots.isEmpty()) return
                val paths = shots.toList()
                shots.clear()
                // A blind model gets nothing from the picture, the tool text already names the path
                if (!vision) return
                // Marks the turn as machine made so the model never reads it as the user speaking
                val note = "（以下不是用户发言，是刚才 svg_view 渲染出的图片，请据此判断画面）"
                val m = ChatMsg(role = "user", content = note, images = paths)
                arr.put(m.toApiJson(vision = vision))
            }
            fun flush(reason: String) {
                open.forEach { (id, name) ->
                    arr.put(
                        JSONObject()
                            .put("role", "tool")
                            .put("tool_call_id", id)
                            .put("name", name)
                            .put(
                                "content",
                                PromptI18n.render(
                                    PromptI18n.pick("body.missing"),
                                    mapOf("name" to name, "reason" to reason),
                                ),
                            ),
                    )
                }
                open.clear()
            }
            list.forEach { m ->
                if (m.role == "summary") return@forEach
                if (m.id <= bound) return@forEach
                when (m.role) {
                    "system" -> return@forEach
                    "assistant" -> {
                        if (m.isError) return@forEach
                        flush(PromptI18n.pick("body.reason"))
                        // The picture of the finished tool batch goes in before the next thought
                        flushShots()
                        arr.put(m.toApiJson())
                        m.toolCalls.forEach { open[it.id] = it.name }
                    }
                    "tool" -> {
                        val id = m.toolCallId
                        if (id != null && open.containsKey(id)) {
                            open.remove(id)
                            arr.put(clipTool(m))
                            // A rendered picture cannot ride inside a tool reply, so it is queued
                            if (!m.isError) shotPathOf(m)?.let { p ->
                                shots.add(p)
                                while (shots.size > IMG_KEEP) shots.removeAt(0)
                            }
                        }
                    }
                    else -> {
                        flush(PromptI18n.pick("body.reason"))
                        // An older turn keeps only its text, so pictures never pile up across rounds
                        shots.clear()
                        arr.put(userApi(m, keepImgs, m.id in descIds, vision))
                    }
                }
            }
            flush("对话历史已结束")
            flushShots()
            val pick =
                if (myMode.noInject) ""
                else
                    runCatching {
                            val lastUser = list.lastOrNull { it.role == "user" && !it.isError }
                            if (lastUser == null) ""
                            else mentionHint(lastUser.content, MentionCatalog.live())
                        }
                        .getOrDefault("")
            if (pick.isNotEmpty()) {
                mergeTrailingUser(arr, pick)
            }
            val resume = if (myMode.noInject) null else snapResume
            if (resume != null) {
                val hint = PromptI18n.pick("body.resume")
                mergeTrailingUser(arr, PromptI18n.render(hint, mapOf("stop" to resume)))
            }
            val live =
                if (myMode.noInject) ""
                else runCatching { Env.live(App.self) }.getOrDefault("").trim()
            if (live.isNotEmpty()) mergeTrailingUser(arr, live)
            return arr
        }

        private var snapGen: Long = -1L
        private var snapResume: String? = null
        private var snapTree: String = ""

        private fun snapRun() {
            if (snapGen == runGen) return
            snapGen = runGen
            snapResume = Checkpoint.read(sid)
            snapTree = Workspace.tree()
        }

        private fun runTree(): String {
            if (snapGen != runGen) snapRun()
            return snapTree
        }

        private fun mergeTrailingUser(arr: JSONArray, text: String) {
            val last = if (arr.length() > 0) arr.optJSONObject(arr.length() - 1) else null
            if (last != null && last.optString("role") == "user" && last.opt("content") is String) {
                val body = last.optString("content")
                last.put("content", if (body.isBlank()) text else body + "\n" + text)
            } else {
                arr.put(JSONObject().put("role", "user").put("content", text))
            }
        }

        private val TOOL_KEEP = 6000
        private val TOOL_HEAD = 4200
        private val TOOL_TAIL = 1200

        private val IMG_KEEP = 2

        // Line a rendered picture path lands on in the svg_view reply
        private val SHOT_LINE = "图片路径:"

        private fun clipTool(m: ChatMsg): JSONObject {
            val o = m.toApiJson()
            val raw = m.content
            if (raw.length <= TOOL_KEEP) return o
            val head = raw.substring(0, TOOL_HEAD)
            val tail = raw.substring(raw.length - TOOL_TAIL)
            val cut = raw.length - TOOL_HEAD - TOOL_TAIL
            val omit =
                PromptI18n.render(
                    PromptI18n.pick("body.omit"),
                    mapOf("n" to cut.toString()),
                )
            o.put(
                "content",
                head + "\n\n" + omit + "\n\n" + tail,
            )
            return o
        }

        // Pulls the rendered PNG back out of a svg_view reply, the tool prints it on its own line
        private fun shotPathOf(m: ChatMsg): String? {
            if (m.toolName != Tools.VIEW || m.role != "tool") return null
            val line =
                m.content.lineSequence().firstOrNull { it.startsWith(SHOT_LINE) }?.trim() ?: return null
            val path = line.removePrefix(SHOT_LINE).trim()
            if (path.isEmpty() || !File(path).isFile) return null
            return path
        }

        private fun hasMedia(m: ChatMsg): Boolean =
            m.images.isNotEmpty() || m.files.any { MediaDesc.kindOf(it) != MediaDesc.Kind.OTHER }

        private fun userApi(
            m: ChatMsg,
            keep: Set<Long>,
            describe: Boolean,
            vision: Boolean,
        ): JSONObject {
            val desc = if (describe) MediaDesc.describe(m.id, m.images, m.files) else null
            if (m.images.isEmpty()) {
                val o = m.toApiJson(vision = vision)
                if (desc.isNullOrBlank()) return o
                val body = m.content.trim()
                val note = "（当前模型不支持查看附件，以下是多模态模型对附件内容的描述）\n" + desc.trim()
                o.put("content", if (body.isBlank()) note else body + "\n" + note)
                return o
            }
            val o = m.toApiJson(desc, vision)
            if (m.id in keep) return o
            val note =
                PromptI18n.render(
                    PromptI18n.pick("body.imgs"),
                    mapOf("n" to m.images.size.toString()),
                ) + m.images.joinToString(PromptI18n.pick("sep.comma")) + PromptI18n.pick("sep.rp")
            val body = m.content.trim()
            o.put("content", if (body.isBlank()) note else body + "\n" + note)
            return o
        }

        private fun boundOf(list: List<ChatMsg>): Long {
            val s = list.lastOrNull { it.role == "summary" } ?: return 0L
            return Regex("""\[\[upto:(\d+)]]""")
                .find(s.content)
                ?.groupValues
                ?.get(1)
                ?.toLongOrNull() ?: 0L
        }

        private fun stripMarker(text: String): String =
            text.replace(Regex("""\[\[upto:\d+]]"""), "").trim()

        fun compactNow() {
            if (busy) return
            bgCompact?.cancel()
            bgCompact = null
            scope.launch {
                busy = true
                status = host.getString(R.string.ag_compress_run)
                val ok = runCatching { compact(true) }.getOrDefault(false)
                status =
                    host.getString(if (ok) R.string.ag_compress_done else R.string.ag_compress_skip)
                busy = false
                runSid = null
                be = null
                runHistory = emptyList()
            }
        }

        private fun compactInBackground() {
            if (bgCompact?.isActive == true) return
            bgCompact = scope.launch {
                runCatching { compact(false, quiet = true) }
            }
        }

        private suspend fun compact(
            force: Boolean,
            note: String? = null,
            quiet: Boolean = false,
        ): Boolean {
            val sid = runSid ?: sessionId ?: return false
            if (!force && !Cfg.ctxAuto) return false
            if (!compactLock.tryLock()) return false
            try {
                val list = withContext(Dispatchers.IO) { Repo.messages(sid) }
                if (list.isEmpty()) return false
                val bound = boundOf(list)
                val fresh = list.filter { it.role != "summary" && it.id > bound }
                if (fresh.size <= 2) return false
                val toks = fresh.sumOf { m ->
                    Cfg.estTokens(m.content) + m.toolCalls.sumOf { Cfg.estTokens(it.arguments) }
                }
                if (toks <= Cfg.ctxTokenBudget) budgetScale = 1f
                val tokLine = (Cfg.ctxTokenBudget * budgetScale).toInt().coerceAtMost(Cfg.ctxWin)
                val overToks = toks > tokLine
                val overCount =
                    !Cfg.ctxCountUnlimited && fresh.size > Cfg.ctxMsgCount && toks * 4 > tokLine
                val hit =
                    when (Cfg.ctxMode) {
                        Cfg.CTX_MODE_USAGE -> overToks
                        Cfg.CTX_MODE_COUNT -> overCount
                        else -> overToks || overCount
                    }
                if (!force && !hit) return false
                var cut = fresh.size - Cfg.ctxKeep.coerceAtLeast(2)
                if (cut <= 0) return false
                while (cut < fresh.size && fresh[cut].role == "tool") cut++
                if (cut >= fresh.size) return false
                val old = fresh.subList(0, cut)
                val prev = list.lastOrNull { it.role == "summary" }?.let { stripMarker(it.content) }
                val text = summarize(old, prev, note, statPart(old), quiet) ?: return false
                val marker = "[[upto:${old.last().id}]]"
                val saved = withContext(Dispatchers.IO) { Sums.put(sid, marker, text) }
                appendLocal(ChatMsg(role = "summary", content = saved))
                budgetScale = (budgetScale + 0.5f).coerceAtMost(3f)
                say(host.getString(R.string.ag_think_again), quiet)
                return true
            } finally {
                compactLock.unlock()
            }
        }

        private fun statPart(list: List<ChatMsg>): String {
            val calls = list.sumOf { it.toolCalls.size }
            if (calls <= 0) return ""
            val turns = list.count { it.toolCalls.isNotEmpty() }
            val cnt = LinkedHashMap<String, Int>()
            list.forEach { m -> m.toolCalls.forEach { c -> cnt[c.name] = (cnt[c.name] ?: 0) + 1 } }
            val top =
                cnt.entries
                    .sortedByDescending { it.value }
                    .take(6)
                    .joinToString("、") { "${it.key} ${it.value}次" }
            val ids =
                list
                    .flatMap { it.toolCalls }
                    .filter { it.name == Tools.SKILL_READ }
                    .mapNotNull { c ->
                        runCatching {
                            val o = JSONObject(c.arguments)
                            o.optString("id").ifBlank { o.optString("name") }
                        }
                            .getOrNull()
                    }
                    .filter { it.isNotBlank() }
            val skill =
                if (ids.isEmpty()) ""
                else
                    PromptI18n.render(
                        PromptI18n.pick("sum.skill"),
                        mapOf(
                            "n" to ids.size.toString(),
                            "names" to
                                ids.distinct().take(6).joinToString(PromptI18n.pick("sep.comma")),
                        ),
                    )
            return PromptI18n.render(
                PromptI18n.pick("sum.stat"),
                mapOf(
                    "turns" to turns.toString(),
                    "calls" to calls.toString(),
                    "top" to top,
                    "skill" to skill,
                ),
            )
        }

        private fun oneLine(m: ChatMsg, cap: Int): String =
            when (m.role) {
                "tool" -> "工具(${m.toolName ?: ""})结果: ${m.content.take(cap)}"
                "assistant" ->
                    "助手: ${m.content.take(cap)}" +
                        if (m.toolCalls.isEmpty()) ""
                        else
                            " / " +
                                m.toolCalls.joinToString("; ") {
                                    "调用 ${it.name}(${it.arguments.take(cap / 3)})"
                                }
                else -> "用户: ${m.content.take(cap)}"
            }

        private fun renderParts(list: List<ChatMsg>): List<String> {
            if (list.isEmpty()) return emptyList()
            val softMax = COMPACT_CHUNK_CHARS * COMPACT_MAX_PASS
            var lines = list.map { oneLine(it, 600) }
            if (lines.sumOf { it.length + 1 } > softMax) lines = list.map { oneLine(it, 300) }
            if (lines.sumOf { it.length + 1 } > softMax) lines = list.map { oneLine(it, 120) }
            val total = lines.sumOf { it.length + 1 }
            val n =
                ((total + COMPACT_CHUNK_CHARS - 1) / COMPACT_CHUNK_CHARS).coerceIn(
                    1,
                    COMPACT_MAX_PASS,
                )
            val per = (total + n - 1) / n
            val out = ArrayList<String>(n)
            val sb = StringBuilder()
            lines.forEach { l ->
                if (sb.length >= per && out.size < n - 1) {
                    out.add(sb.toString())
                    sb.clear()
                }
                sb.append(l).append('\n')
            }
            if (sb.isNotBlank()) out.add(sb.toString())
            return out
        }

        private fun mergeNote(i: Int, n: Int): String =
            PromptI18n.render(
                PromptI18n.pick("sum.merge"),
                mapOf("i" to i.toString(), "n" to n.toString()),
            )

        private fun say(t: String, quiet: Boolean) {
            if (quiet && busy) return
            status = t
        }

        private suspend fun summarize(
            body: List<ChatMsg>,
            prev: String?,
            note: String?,
            stat: String,
            quiet: Boolean = false,
        ): String? {
            val parts = renderParts(body)
            if (parts.isEmpty()) return null
            val sysBase = summaryText()
            val m = sumLlm()
            var roll: String? = prev
            var text = ""
            for ((i, part) in parts.withIndex()) {
                val isLast = i == parts.lastIndex
                say(
                    if (parts.size <= 1) host.getString(R.string.ag_compress_run)
                    else host.getString(R.string.ag_compress_run) + "（${i + 1}/${parts.size}）",
                    quiet,
                )
                val head = roll?.takeIf { it.isNotBlank() }?.let { "此前摘要：$it\n" }.orEmpty()
                val input =
                    if (isLast && stat.isNotBlank()) head + part + "\n\n" + stat else head + part
                val sys =
                    if (isLast) sysBase + extraBlock(note)
                    else sysBase + "\n\n" + mergeNote(i + 1, parts.size)
                val pay =
                    JSONArray().apply {
                        put(JSONObject().put("role", "system").put("content", sys))
                        put(JSONObject().put("role", "user").put("content", input))
                    }
                val resp =
                    runCatching {
                        withContext(Dispatchers.IO) {
                            LlmClient(m[0], m[1], Providers.byId(m[2]).auth, protocol = m[4])
                                .chat(m[3], pay)
                        }
                    }
                        .getOrNull() ?: return null
                val t = resp.text("content").trim()
                if (t.isBlank()) return null
                roll = t
                text = t
            }
            return text.ifBlank { null }
        }

        private fun summaryText(): String {
            val w = Cfg.summaryWords
            val extra = Cfg.summaryPrompt.trim()
            val base =
                if (extra.isEmpty()) PromptStore.summaryTpl
                else
                    PromptStore.summaryTpl +
                        PromptI18n.render(PromptI18n.pick("sum.userwrap"), mapOf("extra" to extra))
            val limit =
                if (w > 0) {
                    PromptI18n.render(
                        PromptI18n.pick("sum.limit.words"),
                        mapOf("w" to w.toString()),
                    )
                } else {
                    PromptI18n.pick("sum.limit.free")
                }
            return base
                .replace("{level}", b.ai.core.model.chat.aux.Sum.levelName(Cfg.summaryLevel))
                .replace("{words}", w.coerceAtLeast(0).toString())
                .replace("{limit}", limit)
                .replace("{keep}", Cfg.ctxKeep.toString())
                .replace("{budget}", Cfg.ctxTokenBudget.toString())
        }

        private fun sumLlm(): Array<String> = b.ai.core.model.chat.aux.Sum.llm()

        private fun extraBlock(note: String?): String {
            val t = note?.trim().orEmpty()
            return if (t.isEmpty()) ""
            else PromptI18n.render(PromptI18n.pick("sum.extra"), mapOf("extra" to t))
        }

        fun recompact(note: String? = null) {
            if (busy) {
                status = host.getString(R.string.ag_compress_busy)
                return
            }
            bgCompact?.cancel()
            bgCompact = null
            scope.launch {
                busy = true
                status = host.getString(R.string.ag_compress_run)
                val ok = runCatching { rebuildSummary(note) }.getOrDefault(false)
                status =
                    host.getString(if (ok) R.string.ag_compress_done else R.string.ag_compress_none)
                busy = false
                runSid = null
                be = null
                runHistory = emptyList()
            }
        }

        private suspend fun rebuildSummary(note: String?): Boolean {
            val sid = sessionId ?: return false
            val list = withContext(Dispatchers.IO) { Repo.messages(sid) }
            val last = list.lastOrNull { it.role == "summary" } ?: return compact(true, note)
            val upto =
                Regex("""\[\[upto:(\d+)]]""")
                    .find(last.content)
                    ?.groupValues
                    ?.get(1)
                    ?.toLongOrNull() ?: return false
            val part = list.filter { it.role != "summary" && it.id <= upto }
            if (part.isEmpty()) return false
            val prev =
                list
                    .lastOrNull { it.role == "summary" && it.id < last.id }
                    ?.let { stripMarker(it.content) }
            val text = summarize(part, prev, note, statPart(part)) ?: return false
            val marker = "[[upto:$upto]]"
            val saved = withContext(Dispatchers.IO) { Sums.put(sid, marker, text) }
            withContext(Dispatchers.IO) { Repo.updateSummary(last.id, saved) }
            messages = withContext(Dispatchers.IO) { Repo.messages(sid) }
            return true
        }

        fun compressNow(): String {
            if (busy) return host.getString(R.string.ag_compress_busy)
            compactNow()
            return host.getString(R.string.ag_compressing)
        }

        fun clearCurrent() {
            val sid = runSid ?: sessionId ?: return
            scope.launch {
                withContext(Dispatchers.IO) {
                    Repo.clearMessages(sid)
                    Repo.renameSession(sid, host.getString(R.string.ag_new_session))
                }
                DshChat.reset(sid)
                messages = emptyList()
                status = ""
                reloadSessions()
            }
        }

        // Export reads the whole history and writes a file, both stay off the main thread
        suspend fun exportCurrent(): String? {
            val sid = sessionId ?: return null
            val list = withContext(Dispatchers.IO) { Repo.messages(sid) }
            if (list.isEmpty()) return null
            val sb = StringBuilder()
            sb.append("# ")
                .append(sessionTitle.ifBlank { host.getString(R.string.ag_new_session) })
                .append("\n\n")
            list.forEach { m ->
                when (m.role) {
                    "user" ->
                        sb.append(host.getString(R.string.ag_ex_user))
                            .append("\n\n")
                            .append(m.content)
                            .append("\n\n")
                    "assistant" -> {
                        if (m.reasoning.isNotBlank()) {
                            sb.append("<details><summary>")
                                .append(host.getString(R.string.ag_ex_think))
                                .append("</summary>\n\n")
                                .append(m.reasoning)
                                .append("\n\n</details>\n\n")
                        }
                        if (m.content.isNotBlank())
                            sb.append(host.getString(R.string.ag_ex_assistant))
                                .append("\n\n")
                                .append(m.content)
                                .append("\n\n")
                        m.toolCalls.forEach {
                            sb.append("> 调用 `")
                                .append(it.name)
                                .append("` ")
                                .append(it.arguments.replace("\n", " "))
                                .append("\n\n")
                        }
                    }
                    "tool" ->
                        sb.append("> 结果 `")
                            .append(m.toolName ?: "")
                            .append("`\n\n```\n")
                            .append(m.content.take(6000))
                            .append("\n```\n\n")
                    "summary" ->
                        sb.append(host.getString(R.string.ag_ex_summary))
                            .append(stripMarker(m.content))
                            .append("\n\n")
                }
            }
            return withContext(Dispatchers.IO) {
                runCatching {
                        val dir = App.self.getExternalFilesDir(null) ?: App.self.filesDir
                        val f = File(dir, "bai-${System.currentTimeMillis()}.md")
                        f.writeText(sb.toString())
                        f.absolutePath
                    }
                    .getOrNull()
            }
        }

        private suspend fun append(m: ChatMsg) {
            if (runGen != 0L && gen != runGen) throw CancellationException("superseded")
            val sid = this.sid
            val saved = withContext(Dispatchers.IO) { Repo.append(sid, m) }
            lastAppendId = saved.id
            if (sid == curSid()) {
                messages = withContext(Dispatchers.IO) { Repo.messages(sid) }
                if (runSid != null) runHistory = messages
            } else {
                runHistory = runHistory + saved
            }
        }

        private suspend fun appendLocal(m: ChatMsg) {
            val sid = this.sid
            val saved = withContext(Dispatchers.IO) { Repo.append(sid, m) }
            if (sid == curSid()) {
                messages = withContext(Dispatchers.IO) { Repo.messages(sid) }
                if (runSid != null) runHistory = messages
            } else {
                runHistory = runHistory + saved
            }
        }

        private fun appendLocalAsync(m: ChatMsg) {
            scope.launch { appendLocal(m) }
        }

        private suspend fun appendToolMsg(
            c: ToolCall,
            text: String,
            route: Route,
            isError: Boolean,
            ms: Long = 0L,
        ) {
            var body = text
            if (ms > 0L) {
                val sig = c.name + "|" + c.arguments
                if (isError) {
                    val n = (failSig[sig] ?: 0) + 1
                    if (n >= LOOP_LIMIT) {
                        body =
                            body +
                                "\n\n" +
                                host.getString(
                                    R.string.ag_loop_stop,
                                    Tools.label(c.name),
                                    LOOP_LIMIT,
                                )
                        failSig[sig] = 0
                    } else {
                        failSig[sig] = n
                    }
                } else {
                    failSig.remove(sig)
                    Checkpoint.save(
                        sid,
                        "last successful step: " + c.name + " -> " + text.take(200),
                    )
                }
            }
            append(
                ChatMsg(
                    role = "tool",
                    content = Mask.text(body) + stampFor(ms),
                    toolCallId = c.id,
                    toolName = c.name,
                    isError = isError,
                    toolMs = ms.coerceAtLeast(0L),
                    truncated = ToolCut.marksCut(text),
                ),
            )
        }

        private fun stampFor(ms: Long): String {
            if (ms <= 0L) return ""
            val parts = ArrayList<String>(2)
            if (Cfg.toolStampTime) parts.add(PromptStore.toolStampTime(ms))
            if (Cfg.toolStampBattery) parts.add(PromptStore.toolStampBattery(App.self))
            return PromptStore.toolStamp(parts)
        }
    }
}