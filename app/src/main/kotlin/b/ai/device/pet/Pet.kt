/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:11
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.device.pet

import android.animation.AnimatorListenerAdapter
import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import b.ai.R
import b.ai.core.cfg.app.Cfg
import b.ai.core.data.usage.Price
import b.ai.core.pet.cost.PetCost
import b.ai.core.pet.host.petDock
import b.ai.core.pet.host.petDockedLeft
import b.ai.core.pet.say.PetSay
import b.ai.core.pet.say.seq.PetSeq
import b.ai.core.pet.say.seq.PetSeqKind
import b.ai.core.pet.say.seq.bubbleSpot
import b.ai.core.pet.say.seq.petVisualRect
import b.ai.core.pet.sound.PetEvent
import b.ai.core.pet.sound.PetPack
import b.ai.core.pet.sound.PetSound
import b.ai.core.pet.store.PetShop
import b.ai.device.sys.host.SecureWin
import b.ai.net.api.llm.text
import b.ai.ui.widget.base.tap

object Pet {
    private val main = Handler(Looper.getMainLooper())

    private const val DRAG_SLOP = 12

    private const val TAP_MS = 300L

    private const val DEF_SIZE = 120

    private const val SWIM_TICK = 40L

    @Volatile private var a11yCtx: Context? = null

    private var appCtx: Context? = null

    private var host: WindowManager? = null
    private var petView: FrameLayout? = null
    private var petLp: WindowManager.LayoutParams? = null
    private var inner: FrameLayout? = null
    private var icon: ImageView? = null
    private var floatAnim: ObjectAnimator? = null
    private var animRotate: Runnable? = null
    private var lastApply = 0L
    private var applyPend: Runnable? = null

    private var padTop = 0

    private var swimRun: Runnable? = null
    private var swimVx = 1f
    private var swimVy = 1f

    private var bubbleView: View? = null
    private var bubbleLp: WindowManager.LayoutParams? = null
    private var bubbleHide: Runnable? = null
    private var bubbleTtlMs = 0L
    private val seq = PetSeq()
    private var waitTap: Runnable? = null
    private var snapAnim: ValueAnimator? = null
    private var menuView: View? = null
    private var menuLp: WindowManager.LayoutParams? = null
    private var menuHide: Runnable? = null
    private val longPressMs = 420L

    fun attachApp(c: Context) {
        appCtx = c.applicationContext
        PetSound.warm(appCtx!!)
    }

    fun attachA11y(c: Context) {
        a11yCtx = c
        if (Cfg.petOn && Cfg.petGlobal) main.post { rebuild() }
    }

    fun detachA11y() {
        a11yCtx = null
        if (Cfg.petOn && Cfg.petGlobal) main.post { rebuild() }
    }

    fun a11yActive(): Boolean = a11yCtx != null

    fun canShow(c: Context?): Boolean {
        if (a11yActive()) return true
        val cc = c ?: return false
        return runCatching { Settings.canDrawOverlays(cc) }.getOrDefault(false)
    }

    fun show() = main.post { render() }

    fun hide() = main.post { remove() }

    fun rebuildSoon() = main.post { if (Cfg.petOn && Cfg.petGlobal && petView != null) rebuild() }

    fun applyLive() {
        main.post {
            if (!Cfg.petOn || !Cfg.petGlobal || petView == null) return@post
            val wait = 120L - (System.currentTimeMillis() - lastApply)
            if (wait <= 0L) {
                lastApply = System.currentTimeMillis()
                rebuild()
                return@post
            }
            if (applyPend != null) return@post
            val r = Runnable {
                applyPend = null
                lastApply = System.currentTimeMillis()
                if (Cfg.petOn && Cfg.petGlobal && petView != null) rebuild()
            }
            applyPend = r
            main.postDelayed(r, wait)
        }
    }

    fun sayNow(c: Context) {
        bounce()
        if (Cfg.petRua && PetPack.shouldRua(Math.random())) {
            seq.mark(PetSeqKind.RUA)
            showRuaBubble(c)
        } else showBubble(c, PetSay.next(c), kind = PetSeqKind.LINE)
    }

    private fun rebuild() {
        val lp = petLp
        if (lp != null) {
            if (Cfg.petX != lp.x || Cfg.petY != lp.y) {
                Cfg.petX = lp.x
                Cfg.petY = lp.y
            }
        }
        remove()
        render()
    }

    private fun current(): Context? = a11yCtx ?: appCtx

    private fun windowType(): Int =
        when {
            a11yCtx != null -> WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY
            Build.VERSION.SDK_INT >= 26 -> WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else -> {
                @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE
            }
        }

    private fun render() {
        if (petView != null) return
        val c = current() ?: return
        if (!canShow(c)) return
        val wm = c.getSystemService(Context.WINDOW_SERVICE) as? WindowManager ?: return
        val size = dp(c, Cfg.petSize.coerceIn(60, 260))
        padTop = dp(c, maxOf(Cfg.petFloatAmp, Cfg.petBouncePct) + 4)
        val box = FrameLayout(c)

        if (Cfg.petCard) {
            box.background =
                GradientDrawable().apply {
                    cornerRadius = dp(c, 16).toFloat()
                    setColor(Color.WHITE)
                    setStroke(dp(c, 1), Color.parseColor("#E2E5E9"))
                }
        }
        if (Cfg.petShadow) {
            val sh = View(c)
            val shw = (size * 0.62f).toInt().coerceAtLeast(dp(c, 18))
            val shh = (size * 0.14f).toInt().coerceAtLeast(dp(c, 5))
            val gl = FrameLayout.LayoutParams(shw, shh)
            gl.gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            gl.bottomMargin = dp(c, 2)
            sh.background =
                GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(Color.parseColor("#29000000"))
                }
            box.addView(sh, gl)
        }

        val iv =
            ImageView(c).apply {
                val anim = runCatching { PetShop.pickAnim(c) }.getOrNull()
                val packAnim = anim?.let {
                    runCatching { PetShop.animDrawable(c, Cfg.petRoleId, it) }.getOrNull()
                }
                if (packAnim != null && anim != null) {
                    setImageDrawable(packAnim)
                    packAnim.start()
                    startAnimRotate(c, this, anim)
                } else {
                    setImageResource(roleRes(Cfg.petRoleKey))
                }
                scaleType = ImageView.ScaleType.FIT_CENTER
                alpha = Cfg.petAlpha / 100f
                scaleX = if (Cfg.petFlip) -1f else 1f
            }
        val wrap = FrameLayout(c)
        wrap.addView(iv, FrameLayout.LayoutParams(size, size))
        val wl = FrameLayout.LayoutParams(size, size)
        wl.gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
        wl.topMargin = padTop
        box.addView(wrap, wl)

        val lp =
            WindowManager.LayoutParams(
                    size,
                    size + padTop,
                    windowType(),
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                        WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
                    PixelFormat.TRANSLUCENT,
                )
                .apply {
                    gravity = Gravity.TOP or Gravity.START
                    x = Cfg.petX
                    y = Cfg.petY
                }
        if (Cfg.petX < 0 || Cfg.petY < 0) {
            val m = c.resources.displayMetrics
            lp.x = (m.widthPixels - size - dp(c, 8)).coerceAtLeast(0)
            lp.y = (m.heightPixels / 2).coerceAtLeast(0)
        }
        SecureWin.open(wm, box, lp)
        if (runCatching { wm.addView(box, lp) }.isFailure) return
        host = wm
        petView = box
        petLp = lp
        inner = wrap
        icon = iv
        box.setOnTouchListener(touch(c, wm, lp))
        applyFlip()
        startAnim(c)
    }

    private fun startAnim(c: Context) {
        startFloat(c)
        if (Cfg.petSwim) startSwim(c) else stopSwim()
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun touch(
        c: Context,
        wm: WindowManager,
        lp: WindowManager.LayoutParams,
    ): View.OnTouchListener {
        var downX = 0f
        var downY = 0f
        var x0 = 0
        var y0 = 0
        var moved = false
        var longFired = false
        var press: Runnable? = null
        return View.OnTouchListener { _, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = e.rawX
                    downY = e.rawY
                    x0 = lp.x
                    y0 = lp.y
                    moved = false
                    longFired = false

                    PetSound.press(c, Cfg.petSoundSet, soundVol())

                    press?.let { main.removeCallbacks(it) }
                    val pr = Runnable {
                        if (!moved) {
                            longFired = true
                            openMenu()
                        }
                    }
                    press = pr
                    main.postDelayed(pr, longPressMs)
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    val dx = e.rawX - downX
                    val dy = e.rawY - downY
                    if (
                        !moved &&
                            (kotlin.math.abs(dx) > DRAG_SLOP || kotlin.math.abs(dy) > DRAG_SLOP)
                    ) {
                        moved = true
                        press?.let { main.removeCallbacks(it) }
                        closeMenu()
                    }
                    if (moved) {
                        lp.x = x0 + dx.toInt()
                        lp.y = y0 + dy.toInt()
                        runCatching { wm.updateViewLayout(petView, lp) }
                        relocateBubble()
                    }
                    true
                }

                MotionEvent.ACTION_UP -> {
                    press?.let { main.removeCallbacks(it) }
                    press = null
                    PetSound.release(c, Cfg.petSoundSet, soundVol())
                    if (longFired) {
                        longFired = false
                    } else if (moved) {
                        snapAndSave(c, wm, lp)
                    } else if (menuView != null) {
                        closeMenu()
                    } else {
                        tap()
                    }
                    true
                }

                else -> false
            }
        }
    }

    private fun openMenu() {
        if (menuView != null) return
        val c = current() ?: return
        val wm = host ?: return
        val pl = petLp ?: return
        dismissBubble()
        val dark = Cfg.petBubbleDark
        val bgColor = if (dark) Color.parseColor("#F21B1F26") else Color.WHITE
        val fgColor = if (dark) Color.WHITE else Color.parseColor("#1B1F26")
        val items =
            listOf(
                R.string.pet_menu_say to { sayNow(c) },
                R.string.pet_menu_bal to
                    {
                        val (base, key) = b.ai.core.pet.balance.PetBalance.creds()
                        if (key.isBlank()) showBubble(c, c.getString(R.string.pet_no_key))
                        else showBubble(c, c.getString(R.string.pet_bal_wait))
                        if (key.isNotBlank()) PetSay.balance(c) { showBubble(c, it) }
                    },
                R.string.pet_menu_today to
                    {
                        showBubble(c, todayLine(c), kind = PetSeqKind.BALANCE)
                    },
                R.string.pet_menu_app to { openApp(c) },
                R.string.pet_menu_hide to
                    {
                        Cfg.petOn = false
                        remove()
                    },
            )
        val box =
            LinearLayout(c).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(c, 6), dp(c, 6), dp(c, 6), dp(c, 6))
                background =
                    GradientDrawable().apply {
                        cornerRadius = dp(c, 14).toFloat()
                        setColor(bgColor)
                        setStroke(
                            dp(c, 1),
                            if (dark) Color.argb(0x33, 255, 255, 255)
                            else Color.parseColor("#E2E5E9"),
                        )
                    }
            }
        for ((res, act) in items) {
            val row =
                TextView(c).apply {
                    text = c.getString(res)
                    textSize = 13f
                    setTextColor(fgColor)
                    setPadding(dp(c, 14), dp(c, 10), dp(c, 14), dp(c, 10))
                    setOnClickListener {
                        closeMenu()
                        runCatching { act() }
                    }
                }
            box.addView(row)
        }
        box.measure(
            View.MeasureSpec.makeMeasureSpec(dp(c, 180), View.MeasureSpec.AT_MOST),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
        )
        val m = c.resources.displayMetrics
        val spot =
            bubbleSpot(
                pl.x,
                pl.width,
                pl.y + padTop,
                pl.y + pl.height,
                box.measuredWidth,
                box.measuredHeight,
                m.widthPixels,
                m.heightPixels,
                dp(c, 6),
            )
        val lp =
            WindowManager.LayoutParams(
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    windowType(),
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                        WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
                    PixelFormat.TRANSLUCENT,
                )
                .apply {
                    gravity = Gravity.TOP or Gravity.START
                    x = spot.x
                    y = spot.y
                }
        SecureWin.open(wm, box, lp)
        if (runCatching { wm.addView(box, lp) }.isFailure) return
        menuView = box
        menuLp = lp
        box.alpha = 0f
        box.animate().alpha(1f).setDuration(120).start()
        val hide = Runnable { closeMenu() }
        menuHide = hide
        main.postDelayed(hide, 6000L)
    }

    private fun closeMenu() {
        menuHide?.let { main.removeCallbacks(it) }
        menuHide = null
        menuView?.let {
            runCatching { host?.removeView(it) }
            SecureWin.close(it)
        }
        menuView = null
        menuLp = null
    }

    private fun todayLine(c: Context): String {
        val today = PetCost.today()
        return if (Price.now().on) {
            c.getString(
                R.string.pet_today_line,
                PetCost.fmtMoney(today.spent),
                PetCost.fmtTokens(today.tokens),
            )
        } else {
            c.getString(R.string.pet_today_tok, PetCost.fmtTokens(today.tokens))
        }
    }

    private fun openApp(c: Context) {
        runCatching {
            val i = c.packageManager.getLaunchIntentForPackage(c.packageName) ?: return
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            c.startActivity(i)
        }
    }

    private fun tap() {
        val pending = waitTap
        if (pending != null) {
            main.removeCallbacks(pending)
            waitTap = null
            bounce()
            val c = current() ?: return
            if (Cfg.petDblBal) {
                askBalance(c)
            } else {
                idleSay(c)
            }
            return
        }
        val r = Runnable {
            waitTap = null
            bounce()
            val c = current() ?: return@Runnable
            idleSay(c)
        }
        waitTap = r
        main.postDelayed(r, TAP_MS)
    }

    private fun idleSay(c: Context) {
        if (!Cfg.petTalk) return
        val act = seq.charTap(Cfg.petTapAdvance)
        if (act.resetTtl) {
            resetBubbleTtl()
            return
        }
        if (act.hide) {
            fadeBubble()
            return
        }
        when (act.kind) {
            PetSeqKind.RUA -> showRuaBubble(c)
            PetSeqKind.LINE -> speak(c)
            PetSeqKind.BALANCE -> askBalance(c, markIt = false)
            else -> {}
        }
    }

    private fun speak(c: Context) {
        if (Cfg.petRua && PetPack.shouldRua(Math.random())) {
            seq.note(PetSeqKind.RUA)
            showRuaBubble(c)
            return
        }
        showBubble(c, PetSay.next(c))
    }

    private fun askBalance(c: Context, markIt: Boolean = true) {
        if (markIt) seq.mark(PetSeqKind.BALANCE)
        PetSay.balance(c) { showBubble(c, it) }
    }

    private fun onBubbleTap() {
        val c = current() ?: return
        val act = seq.bubbleTap()
        if (act.hide) {
            fadeBubble()
            return
        }
        when (act.kind) {
            PetSeqKind.RUA -> showRuaBubble(c)
            PetSeqKind.LINE -> speak(c)
            PetSeqKind.BALANCE -> askBalance(c, markIt = false)
            else -> {}
        }
    }

    private fun resetBubbleTtl() {
        val ms = bubbleTtlMs
        if (ms <= 0L) return
        bubbleHide?.let { main.removeCallbacks(it) }
        val r = Runnable { fadeBubble() }
        bubbleHide = r
        main.postDelayed(r, ms)
    }

    private fun bounce() {
        val v = icon ?: return
        if (Cfg.petBounce) {
            val c = v.context
            v.animate().cancel()
            v.animate()
                .translationY(-dp(c, Cfg.petBouncePct).toFloat())
                .setDuration(110)
                .setInterpolator(DecelerateInterpolator())
                .withEndAction {
                    v.animate()
                        .translationY(0f)
                        .setDuration(320)
                        .setInterpolator(OvershootInterpolator(2.4f))
                        .start()
                }
                .start()
        }
    }

    fun turnSpent(cost: Double, tokens: Long) {
        if (!Cfg.petOn || !Cfg.petCost) return
        main.post {
            if (!Cfg.petOn || !Cfg.petCost) return@post
            val today = PetCost.addTurn(cost, tokens)
            val c = current() ?: return@post

            if (Cfg.petSound) PetSound.event(c, PetEvent.COST, soundVol())
            if (petView == null) return@post
            val money = Price.now().on
            if (money && cost <= 0.0) return@post
            if (!money && tokens <= 0L) return@post
            showBubble(c, PetCost.turnText(c, cost, tokens, today, money), 1200L)
        }
    }

    private fun snapAndSave(c: Context, wm: WindowManager, lp: WindowManager.LayoutParams) {
        var tx = lp.x
        var ty = lp.y
        if (Cfg.petSnap) {
            val m = c.resources.displayMetrics
            val d = petDock(lp.x, lp.y, lp.width, lp.height, m.widthPixels, m.heightPixels)
            tx = d.x
            ty = d.y
        }
        Cfg.petX = tx
        Cfg.petY = ty
        if (tx != lp.x || ty != lp.y) dockAnim(wm, lp, tx, ty) else applyFlip()
    }

    private fun dockAnim(wm: WindowManager, lp: WindowManager.LayoutParams, tx: Int, ty: Int) {
        snapAnim?.cancel()
        val sx = lp.x
        val sy = lp.y
        snapAnim =
            ValueAnimator.ofFloat(0f, 1f).apply {
                duration = 220L
                interpolator = DecelerateInterpolator()
                addUpdateListener { a ->
                    val t = a.animatedValue as Float
                    lp.x = (sx + (tx - sx) * t).toInt()
                    lp.y = (sy + (ty - sy) * t).toInt()
                    runCatching { wm.updateViewLayout(petView, lp) }
                    relocateBubble()
                }
                addListener(
                    object : AnimatorListenerAdapter() {
                        override fun onAnimationEnd(animation: android.animation.Animator) {
                            applyFlip()
                        }
                    },
                )
                start()
            }
    }

    private fun applyFlip() {
        val iv = icon ?: return
        val lp = petLp ?: return
        val m = iv.context.resources.displayMetrics
        val dockedLeft = Cfg.petSnap && petDockedLeft(lp.x, lp.width, m.widthPixels)
        iv.scaleX = if (Cfg.petFlip xor dockedLeft) -1f else 1f
    }

    private fun showBubble(c: Context, text: String, extraMs: Long = 0L, kind: PetSeqKind? = null) {
        if (text.isBlank()) return
        val dark = Cfg.petBubbleDark

        val tailH = if (Cfg.petBubbleTail) dp(c, 7) else 0
        val tv =
            TextView(c).apply {
                this.text = text
                setTextColor(if (dark) Color.WHITE else Color.parseColor("#1B1F26"))
                textSize = Cfg.petFont.toFloat()
                if (Cfg.petFontBold) setTypeface(typeface, android.graphics.Typeface.BOLD)
                maxWidth = dp(c, Cfg.petBubbleW)
                setPadding(dp(c, 12), dp(c, 8) + tailH, dp(c, 12), dp(c, 8) + tailH)
            }
        attachBubble(c, tv, tailH, extraMs, kind)
    }

    private fun showRuaBubble(c: Context, extraMs: Long = 0L) {

        if (Build.VERSION.SDK_INT < 28) {
            if (Cfg.petTalk) showBubble(c, PetSay.next(c))
            return
        }
        val tailH = if (Cfg.petBubbleTail) dp(c, 7) else 0
        val cap = dp(c, Cfg.petBubbleW)
        val iv =
            ImageView(c).apply {
                setImageResource(R.drawable.pet_rua)
                scaleType = ImageView.ScaleType.FIT_CENTER
                adjustViewBounds = true
                maxWidth = cap
                maxHeight = cap
                setPadding(dp(c, 8), dp(c, 4) + tailH, dp(c, 8), dp(c, 4) + tailH)
            }
        attachBubble(c, iv, tailH, extraMs)
    }

    private fun attachBubble(
        c: Context,
        v: View,
        tailH: Int,
        extraMs: Long,
        kind: PetSeqKind? = null,
    ) {
        val wm = host ?: return

        dismissBubble(clearSeq = false)
        val dark = Cfg.petBubbleDark
        val lp =
            WindowManager.LayoutParams(
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    windowType(),
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                    PixelFormat.TRANSLUCENT,
                )
                .apply { gravity = Gravity.TOP or Gravity.START }
        v.alpha = 0f

        v.setOnClickListener { onBubbleTap() }
        val m = c.resources.displayMetrics
        val pl = petLp

        var tailTop = false
        if (pl != null) {
            v.measure(
                View.MeasureSpec.makeMeasureSpec(dp(c, Cfg.petBubbleW), View.MeasureSpec.AT_MOST),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
            )
            if (v.measuredWidth > 0 && v.measuredHeight > 0) {
                val anchor = iconAnchor(c, pl)
                val spot =
                    bubbleSpot(
                        anchor[0],
                        anchor[1],
                        anchor[2],
                        anchor[3],
                        v.measuredWidth,
                        v.measuredHeight,
                        m.widthPixels,
                        m.heightPixels,
                        dp(c, 6),
                    )
                lp.x = spot.x
                lp.y = spot.y
                tailTop = spot.below
            }
        }
        v.background = bubbleBg(c, dark, tailH, tailTop)
        SecureWin.open(wm, v, lp)
        if (runCatching { wm.addView(v, lp) }.isFailure) return
        bubbleView = v
        bubbleLp = lp
        if (kind != null) seq.mark(kind)
        bubbleTtlMs = Cfg.petBubbleMs.toLong() + extraMs
        v.post {
            relocateBubble()
            v.animate().alpha(1f).setDuration(140).start()
        }
        val r = Runnable { fadeBubble() }
        bubbleHide = r
        main.postDelayed(r, bubbleTtlMs)
    }

    private fun bubbleBg(c: Context, dark: Boolean, tailH: Int, tailTop: Boolean): BubbleBg {
        val fill = if (dark) Color.parseColor("#F21B1F26") else Color.WHITE
        val strokeW = if (Cfg.petBubbleStroke) dp(c, 1).toFloat() else 0f
        val stroke = if (dark) Color.argb(0x33, 255, 255, 255) else Color.parseColor("#E2E5E9")
        val tailW = if (tailH > 0) dp(c, 12).toFloat() else 0f
        return BubbleBg(
            radius = dp(c, Cfg.petBubbleR).toFloat(),
            fill = fill,
            strokeW = strokeW,
            stroke = stroke,
            tailW = tailW,
            tailH = tailH.toFloat(),
            tailTop = tailTop,
        )
    }

    private fun relocateBubble() {
        val v = bubbleView ?: return
        val lp = bubbleLp ?: return
        val pl = petLp ?: return
        val wm = host ?: return
        val c = v.context
        if (v.width <= 0 || v.height <= 0) return
        val m = c.resources.displayMetrics
        val anchor = iconAnchor(c, pl)
        val spot =
            bubbleSpot(
                anchor[0],
                anchor[1],
                anchor[2],
                anchor[3],
                v.width,
                v.height,
                m.widthPixels,
                m.heightPixels,
                dp(c, 6),
            )
        lp.x = spot.x
        lp.y = spot.y
        runCatching { wm.updateViewLayout(v, lp) }
    }

    private fun iconAnchor(c: Context, pl: WindowManager.LayoutParams): IntArray {
        val top = pl.y + padTop
        val id = Cfg.petRoleId
        if (id.isNotBlank()) {
            val anim = runCatching { PetShop.pickAnim(c) }.getOrNull()
            val box = anim?.let { runCatching { PetShop.spriteBounds(c, id, it) }.getOrNull() }
            if (anim != null && box != null) {
                val v =
                    petVisualRect(
                        pl.x,
                        top,
                        pl.width,
                        anim.fw,
                        anim.fh,
                        box[0],
                        box[1],
                        box[2],
                        box[3],
                    )
                return intArrayOf(v.x, v.w, v.top, v.bottom)
            }
        }
        return intArrayOf(pl.x, pl.width, top, pl.y + pl.height)
    }

    private class BubbleBg(
        private val radius: Float,
        private val fill: Int,
        private val strokeW: Float,
        private val stroke: Int,
        private val tailW: Float,
        private val tailH: Float,
        private val tailTop: Boolean,
    ) : Drawable() {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val path = Path()

        override fun draw(canvas: Canvas) {
            val w = bounds.width().toFloat()
            val h = bounds.height().toFloat()
            if (w <= 0f || h <= 0f) return
            val top = if (tailTop) tailH else 0f
            val bottom = if (tailTop) h else h - tailH
            path.reset()
            path.addRoundRect(RectF(0f, top, w, bottom), radius, radius, Path.Direction.CW)
            if (tailW > 0f && tailH > 0f) {
                val cx = w / 2f
                if (tailTop) {
                    path.moveTo(cx - tailW / 2f, top + 1f)
                    path.lineTo(cx, 0f)
                    path.lineTo(cx + tailW / 2f, top + 1f)
                } else {
                    path.moveTo(cx - tailW / 2f, bottom - 1f)
                    path.lineTo(cx, h)
                    path.lineTo(cx + tailW / 2f, bottom - 1f)
                }
                path.close()
            }
            paint.style = Paint.Style.FILL
            paint.color = fill
            canvas.drawPath(path, paint)
            if (strokeW > 0f) {
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = strokeW
                paint.color = stroke
                canvas.drawPath(path, paint)
            }
        }

        override fun setAlpha(alpha: Int) {
            paint.alpha = alpha
        }

        override fun setColorFilter(colorFilter: ColorFilter?) {
            paint.colorFilter = colorFilter
        }

        @Deprecated("Deprecated in Java") override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
    }

    private fun fadeBubble() {
        val v = bubbleView ?: return
        seq.closed()
        v.animate()
            .alpha(0f)
            .setDuration(220)
            .withEndAction { dismissBubble(clearSeq = true) }
            .start()
    }

    private fun dismissBubble(clearSeq: Boolean = true) {
        bubbleHide?.let { main.removeCallbacks(it) }
        bubbleHide = null
        bubbleView?.setOnClickListener(null)
        bubbleView?.let {
            runCatching { host?.removeView(it) }
            SecureWin.close(it)
        }
        bubbleView = null
        bubbleLp = null
        bubbleTtlMs = 0L
        if (clearSeq) seq.closed()
    }

    private fun startFloat(c: Context) {
        floatAnim?.cancel()
        floatAnim = null
        val v = inner ?: return
        val amp = dp(c, Cfg.petFloatAmp).toFloat()
        if (!Cfg.petFloat || amp <= 0f) {
            v.translationY = 0f
            return
        }
        floatAnim =
            ObjectAnimator.ofFloat(v, "translationY", 0f, -amp).apply {
                duration = Cfg.petFloatMs.toLong()
                repeatCount = ObjectAnimator.INFINITE
                repeatMode = ObjectAnimator.REVERSE
                interpolator = AccelerateDecelerateInterpolator()
                start()
            }
    }

    private fun startSwim(c: Context) {
        stopSwim()
        val wm = host ?: return
        val m = c.resources.displayMetrics
        swimVx = if (Math.random() < 0.5) -1f else 1f
        swimVy = if (Math.random() < 0.5) -1f else 1f
        val r =
            object : Runnable {
                var last = System.currentTimeMillis()

                override fun run() {
                    val p = petLp ?: return
                    val v = petView ?: return
                    val now = System.currentTimeMillis()
                    val dt = (now - last).coerceIn(0L, 120L) / 1000f
                    last = now
                    val speed = Cfg.petSwimSpeed.toFloat()
                    val maxX = (m.widthPixels - p.width).coerceAtLeast(0).toFloat()
                    val maxY = (m.heightPixels - p.height).coerceAtLeast(0).toFloat()
                    var nx = p.x + swimVx * speed * dt
                    var ny = p.y + swimVy * speed * dt
                    if (Cfg.petSwimBounce) {
                        if (nx <= 0f) {
                            nx = 0f
                            swimVx = -swimVx
                        } else if (nx >= maxX) {
                            nx = maxX
                            swimVx = -swimVx
                        }
                        if (ny <= 0f) {
                            ny = 0f
                            swimVy = -swimVy
                        } else if (ny >= maxY) {
                            ny = maxY
                            swimVy = -swimVy
                        }
                    } else {
                        if (nx <= 0f) nx = maxX else if (nx >= maxX) nx = 0f
                        if (ny <= 0f) ny = maxY else if (ny >= maxY) ny = 0f
                    }
                    p.x = nx.toInt()
                    p.y = ny.toInt()
                    runCatching { wm.updateViewLayout(v, p) }
                    applyFlip()
                    relocateBubble()
                    main.postDelayed(this, SWIM_TICK)
                }
            }
        swimRun = r
        main.postDelayed(r, SWIM_TICK)
    }

    private fun stopSwim() {
        swimRun?.let { main.removeCallbacks(it) }
        swimRun = null
    }

    private fun stopAnimRotate() {
        animRotate?.let { main.removeCallbacks(it) }
        animRotate = null
    }

    private fun startAnimRotate(c: Context, iv: ImageView, cur: PetShop.Anim) {
        stopAnimRotate()
        if (!Cfg.petAnimRandom) return
        val ms = (1000L * cur.frameCount / cur.fps).coerceIn(1200L, 60000L)
        val r =
            object : Runnable {
                override fun run() {
                    animRotate = null
                    if (icon !== iv || petView == null) return
                    val next =
                        runCatching { PetShop.pickAnim(c, avoid = cur.id) }.getOrNull() ?: return
                    val d =
                        runCatching { PetShop.animDrawable(c, Cfg.petRoleId, next) }.getOrNull()
                            ?: return
                    iv.setImageDrawable(d)
                    d.start()
                    startAnimRotate(c, iv, next)
                }
            }
        animRotate = r
        main.postDelayed(r, ms)
    }

    private fun remove() {
        waitTap?.let { main.removeCallbacks(it) }
        waitTap = null
        snapAnim?.cancel()
        snapAnim = null
        stopSwim()
        stopAnimRotate()
        floatAnim?.cancel()
        floatAnim = null
        dismissBubble()
        petView?.let {
            runCatching { host?.removeView(it) }
            SecureWin.close(it)
        }
        petView = null
        petLp = null
        inner = null
        icon = null
        host = null
    }

    private fun dp(c: Context, v: Int): Int = (c.resources.displayMetrics.density * v).toInt()

    private fun soundVol(): Float = if (Cfg.petSound) Cfg.petSoundVol / 100f else 0f

    private fun roleRes(key: String): Int =
        when (key) {
            Cfg.ROLE_DEFAULT -> R.drawable.whale
            Cfg.ROLE_2 -> R.drawable.pet_role_2
            else -> R.drawable.pet_role_1
        }
}
