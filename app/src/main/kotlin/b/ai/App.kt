/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:03
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai

import android.app.ActivityManager
import android.app.Application
import android.app.Application.ActivityLifecycleCallbacks
import android.content.Context
import android.os.Build
import android.os.Process
import b.ai.agent.flow.Flows
import b.ai.agent.memory.Memory
import b.ai.agent.persona.Personas
import b.ai.core.cfg.app.Cfg
import b.ai.core.cfg.io.Paths
import b.ai.core.cfg.io.Prefs
import b.ai.core.cfg.secret.Secret
import b.ai.core.data.db.Repo
import b.ai.core.data.io.backup.Backup
import b.ai.core.data.io.store.Layout
import b.ai.core.data.io.store.Pastes
import b.ai.core.data.profile.Prices
import b.ai.core.data.profile.Profiles
import b.ai.core.media.wall.Wallpaper
import b.ai.core.model.chat.WorkMode
import b.ai.core.model.provider.Brands
import b.ai.core.plugin.skill.Providers
import b.ai.core.plugin.skill.SkillPacks
import b.ai.core.plugin.skill.Skills
import b.ai.core.task.alarm.Schedules
import b.ai.core.task.hook.Triggers
import b.ai.device.app.FChat
import b.ai.device.fs.Workspace
import b.ai.device.pet.Pet
import b.ai.device.pet.PetSvc
import b.ai.device.shell.root.Root
import b.ai.device.sys.alarm.Alarms
import b.ai.device.sys.host.Capsule
import b.ai.device.sys.probe.Router
import b.ai.native.script.Js
import b.ai.native.security.Guard
import b.ai.native.security.Mask
import b.ai.native.security.Vault
import b.ai.net.api.a2a.A2aNodes
import b.ai.net.api.a2a.A2aSrv
import b.ai.net.api.site.Usage
import b.ai.net.doc.MaskRules
import b.ai.net.mcp.Mcp
import b.ai.ui.glass.fx.GlassPerf
import b.ai.ui.overlay.ime.PerfProbe

class App : Application() {
    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(base)
        android.util.Log.w("Boot", "attachBaseContext")
        if (procName() != packageName) return
        if (runCatching { Backup.pending(base) }.getOrDefault(false)) return
        Thread(
                {
                    runCatching { Prefs.get(base) }
                },
                "cfg-warm",
            )
            .apply { isDaemon = true }
            .start()
    }

    override fun onCreate() {
        super.onCreate()
        val t0 = android.os.SystemClock.uptimeMillis()
        android.util.Log.w("Boot", "onCreate start")
        self = this
        runCatching { b.ai.core.data.io.store.Pastes.purge() }
        registerActivityLifecycleCallbacks(
            object : ActivityLifecycleCallbacks {
                override fun onActivityCreated(a: android.app.Activity, b: android.os.Bundle?) {}

                override fun onActivityStarted(a: android.app.Activity) {
                    activityStarted()
                }

                override fun onActivityResumed(a: android.app.Activity) {
                    act = a
                    runCatching { b.ai.core.data.profile.Profiles.retry() }
                }

                override fun onActivityPaused(a: android.app.Activity) {
                    runCatching { Prefs.flushAll() }
                }

                override fun onActivityStopped(a: android.app.Activity) {
                    activityStopped()
                }

                override fun onActivitySaveInstanceState(
                    a: android.app.Activity,
                    b: android.os.Bundle,
                ) {}

                override fun onActivityDestroyed(a: android.app.Activity) {
                    if (act === a) act = null
                }
            },
        )
        if (procName() != packageName) return
        runCatching { b.ai.core.data.crash.CrashReport.install() }
        applyPredictiveBack()
        b.ai.device.sys.host.Capsule.attachApp(this)
        b.ai.device.pet.Pet.attachApp(this)
        b.ai.device.app.FChat.attach(this)
        Paths.ensure()
        runCatching { b.ai.core.data.io.store.Layout.migrate(this) }
        runCatching { Backup.applyPending(this) }
        val guardOk = runCatching { b.ai.native.security.Guard.boot() }.getOrDefault(false)
        android.util.Log.w("Boot", "Guard.boot=" + guardOk + " on=" + b.ai.native.security.Guard.on)
        Cfg.init(this)
        android.util.Log.w(
            "Boot",
            "Cfg.init done +" + (android.os.SystemClock.uptimeMillis() - t0) + "ms",
        )
        runCatching { b.ai.core.media.wall.Wallpaper.warm(this, Cfg.bgImg, Cfg.bgBlur) }
        android.util.Log.w(
            "Boot",
            "Wallpaper done +" + (android.os.SystemClock.uptimeMillis() - t0) + "ms",
        )
        Profiles.init()
        android.util.Log.w(
            "Boot",
            "Profiles.init done +" + (android.os.SystemClock.uptimeMillis() - t0) + "ms",
        )
        runCatching { Repo.init(this) }
        // Temporary private chats never survive a restart: wipe the ones the last run left behind
        runCatching { Repo.purgeTemporary() }
        Root.init()
        Router.probeAsync()
        android.util.Log.w(
            "Boot",
            "Router done +" + (android.os.SystemClock.uptimeMillis() - t0) + "ms",
        )
        Thread(
                {
                    runCatching {
                        if (Cfg.petOn && Cfg.petGlobal && b.ai.device.pet.Pet.canShow(self))
                            b.ai.device.pet.PetSvc.start(self)
                    }
                    runCatching { b.ai.core.cfg.secret.Secret.migrate() }
                    runCatching {
                        if (b.ai.native.security.Guard.ready)
                            b.ai.native.security.Vault.rewriteAll()
                    }
                    runCatching { Skills.init(self) }
                    runCatching { Personas.init(self) }
                    runCatching { Schedules.init(self) }
                    runCatching { Flows.init(self) }
                    runCatching { b.ai.agent.plan.Plans.init(self) }
                    runCatching { b.ai.agent.sub.AgentPresets.init(self) }
                    runCatching { b.ai.net.api.a2a.A2aNodes.init(self) }
                    runCatching { b.ai.core.data.profile.Prices.init(self) }
                    runCatching { Triggers.init(self) }
                    runCatching { Mcp.init(self) }
                    runCatching { b.ai.core.cfg.seed.Seeds.apply() }
                    // The tint follows the wallpaper by default, so a fresh install needs its seed
                    runCatching {
                        if (Cfg.wallTint && Cfg.wallTintSeed == 0) {
                            b.ai.core.media.wall.TintPick.refresh(self)
                        }
                    }
                    if (Cfg.a2aOn) runCatching { A2aSrv.start(Cfg.a2aPort) }
                    runCatching {
                        val want = LinkedHashMap<String, String>()
                        Providers.builtin.forEach {
                            if (it.baseUrl.isNotBlank()) want[it.id] = it.baseUrl
                        }
                        Profiles.list.forEach {
                            if (it.baseUrl.isNotBlank()) want[it.providerId] = it.baseUrl
                        }
                        want.forEach { (id, url) -> runCatching { Brands.ensure(self, id, url) } }
                    }
                    runCatching { Repo.adoptUsage() }
                    runCatching { Memory.init() }
                    runCatching { SkillPacks.reload(this) }
                    runCatching { Js.loadScripts() }
                    runCatching { Workspace.warmIndex() }
                    runCatching { if (Cfg.workMode == WorkMode.ROOT) Root.warmUp() }
                    runCatching { Alarms.rescheduleAll(this) }
                    runCatching { Usage.reportOnce() }
                    runCatching { b.ai.native.security.Mask.boot() }
                    runCatching { if (Cfg.maskOut) b.ai.net.doc.MaskRules.sync() }
                    runCatching { if (b.ai.net.lan.LanCfg.load().on) b.ai.net.lan.Lan.start() }
                    runCatching { b.ai.core.data.log.Logs.start() }
                    runCatching {
                        b.ai.core.data.backup.Backups.purge(b.ai.core.data.backup.Backups.KIND_EDIT)
                        b.ai.core.data.backup.Backups.purge(b.ai.core.data.backup.Backups.KIND_DEL)
                    }
                    runCatching { b.ai.core.pet.balance.BalWatch.boot() }
                },
                "boot-init",
            )
            .apply { isDaemon = true }
            .start()
        b.ai.ui.overlay.ime.PerfProbe.install()
        android.util.Log.w(
            "Boot",
            "onCreate end +" + (android.os.SystemClock.uptimeMillis() - t0) + "ms",
        )
        Thread(
                {
                    runCatching {
                        Thread.sleep(1200)
                        b.ai.ui.glass.fx.GlassPerf.ready = true
                    }
                },
                "glass-ready",
            )
            .apply { isDaemon = true }
            .start()
    }

    private fun procName(): String = runCatching {
        if (Build.VERSION.SDK_INT >= 28) return@runCatching Application.getProcessName()
        val am = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        am.runningAppProcesses?.firstOrNull { it.pid == Process.myPid() }?.processName
            ?: packageName
    }
        .getOrDefault(packageName)

    companion object {
        lateinit var self: App
            private set

        var act: android.app.Activity? = null

        // True while some screen of the app is started, a finished run stays silent then
        var visible: Boolean = false
            private set

        // Guarded by the main thread, the lifecycle callbacks always arrive there
        private var startedCount = 0

        internal fun activityStarted() {
            startedCount++
            visible = true
        }

        internal fun activityStopped() {
            startedCount = (startedCount - 1).coerceAtLeast(0)
            visible = startedCount > 0
        }
    }

    private fun applyPredictiveBack() {
        if (Build.VERSION.SDK_INT < 34) return
        runCatching {
            val m =
                android.content.pm.ApplicationInfo::class
                    .java
                    .getDeclaredMethod(
                        "setEnableOnBackInvokedCallback",
                        Boolean::class.javaPrimitiveType,
                    )
            m.isAccessible = true
            m.invoke(applicationInfo, b.ai.core.cfg.app.Cfg.predictiveBack)
        }
    }
}