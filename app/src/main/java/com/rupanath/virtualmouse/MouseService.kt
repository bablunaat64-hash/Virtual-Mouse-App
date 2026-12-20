package com.rupanath.virtualmouse

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.Gravity
import android.view.MotionEvent
import android.view.SoundEffectConstants
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import kotlin.math.abs
import kotlin.math.hypot

class CursorView(c: Context) : View(c) {
    private var type = 0
    private val fillP = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL; color = WHITE }
    private val lineP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.5f
        color = ORANGE
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
    }

    fun setType(t: Int) {
        if (t != type) { type = t; invalidate() }
    }

    override fun onDraw(canvas: Canvas) {
        canvas.translate(width / 2f, height / 2f)
        val s = width / 40f
        canvas.scale(s, s)
        when (type) {
            1 -> {
                val finger = RectF(-2.5f, -10f, 2.5f, 4f)
                val palm = RectF(-8f, 2f, 8f, 13f)
                canvas.drawRoundRect(palm, 3f, 3f, fillP)
                canvas.drawRoundRect(palm, 3f, 3f, lineP)
                canvas.drawRoundRect(finger, 2.5f, 2.5f, fillP)
                canvas.drawRoundRect(finger, 2.5f, 2.5f, lineP)
            }
            2 -> {
                val p = Path()
                p.moveTo(0f, -9f); p.lineTo(0f, 9f)
                p.moveTo(-4f, -9f); p.lineTo(4f, -9f)
                p.moveTo(-4f, 9f); p.lineTo(4f, 9f)
                lineP.strokeWidth = 5f
                canvas.drawPath(p, lineP)
                lineP.strokeWidth = 2.5f
                val old = lineP.color
                lineP.color = WHITE
                canvas.drawPath(p, lineP)
                lineP.color = old
            }
            else -> {
                val p = Path()
                p.moveTo(0f, 0f); p.lineTo(0f, 18f); p.lineTo(5f, 13.5f)
                p.lineTo(9f, 20f); p.lineTo(12f, 18.5f); p.lineTo(8f, 12f)
                p.lineTo(14f, 12f); p.close()
                canvas.drawPath(p, fillP)
                canvas.drawPath(p, lineP)
            }
        }
    }
}

class MouseView(private val ctx: Context, private val svc: MouseService) : View(ctx) {
    var locked = false
    var glow = 60
    private var pressed = -1
    private var vz = -1
    private var lx = 0f
    private var ly = 0f
    private var sx = 0f
    private var sy = 0f
    private var moved = false
    private var held = false
    private var movingWidget = false
    private var acc = 0f
    private val slop = ViewConfiguration.get(ctx).scaledTouchSlop
    private val hh = Handler(Looper.getMainLooper())

    private val body = Paint(Paint.ANTI_ALIAS_FLAG)
    private val edge = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 5f }
    private val fillP = Paint(Paint.ANTI_ALIAS_FLAG)
    private val lineP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3f
        color = Color.argb(150, 255, 255, 255)
    }

    private val holdRun = Runnable {
        held = true
        if (vz == 3) movingWidget = true
        else if (act(vz) == 0) svc.toggleDrag()
        svc.feedback()
        invalidate()
    }

    init { setLayerType(LAYER_TYPE_SOFTWARE, null) }

    private fun act(v: Int): Int {
        if (!Prefs.bool(ctx, Prefs.LEFTY, false)) return v
        return when (v) { 0 -> 2; 2 -> 0; else -> v }
    }

    private fun zoneAt(x: Float, y: Float): Int {
        if (y > height * 0.45f) return 3
        if (x < width * 0.38f) return 0
        if (x > width * 0.62f) return 2
        return 1
    }

    override fun onDraw(c: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val pad = w * 0.08f
        val r = RectF(pad, pad, w - pad, h - pad)
        val rad = w * 0.45f
        val y1 = h * 0.45f

        body.shader = LinearGradient(
            0f, 0f, 0f, h,
            Color.argb(170, 95, 60, 52), Color.argb(150, 12, 12, 12),
            Shader.TileMode.CLAMP
        )
        edge.color = if (locked) RED else ORANGE
        if (Prefs.bool(ctx, Prefs.BATTERY, false)) edge.clearShadowLayer()
        else edge.setShadowLayer(2f + glow / 100f * pad * 2.5f, 0f, 0f, ORANGE)

        c.drawRoundRect(r, rad, rad, body)

        c.save()
        val clip = Path()
        clip.addRoundRect(r, rad, rad, Path.Direction.CW)
        c.clipPath(clip)
        fillP.color = Color.argb(110, 255, 138, 0)
        when (pressed) {
            0 -> c.drawRect(r.left, r.top, w * 0.38f, y1, fillP)
            2 -> c.drawRect(w * 0.62f, r.top, r.right, y1, fillP)
        }
        c.restore()

        c.drawLine(w * 0.38f, r.top + 4f, w * 0.38f, y1, lineP)
        c.drawLine(w * 0.62f, r.top + 4f, w * 0.62f, y1, lineP)
        c.drawLine(r.left + 6f, y1, r.right - 6f, y1, lineP)

        fillP.color = if (pressed == 1) WHITE else ORANGE
        fillP.setShadowLayer(8f, 0f, 0f, ORANGE)
        c.drawRoundRect(RectF(w * 0.43f, h * 0.10f, w * 0.57f, h * 0.30f), w * 0.07f, w * 0.07f, fillP)
        fillP.clearShadowLayer()

        c.drawRoundRect(r, rad, rad, edge)
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                vz = zoneAt(e.x, e.y)
                pressed = vz
                sx = e.rawX; sy = e.rawY; lx = sx; ly = sy
                moved = false; held = false; movingWidget = false; acc = 0f
                svc.wake()
                if (vz != 1) hh.postDelayed(holdRun, 500)
                invalidate()
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = e.rawX - lx
                val dy = e.rawY - ly
                lx = e.rawX; ly = e.rawY
                if (!moved && hypot(e.rawX - sx, e.rawY - sy) > slop) {
                    moved = true
                    if (!movingWidget) hh.removeCallbacks(holdRun)
                }
                if (moved) {
                    when (act(vz)) {
                        3 -> if (movingWidget) svc.moveWidget(dx, dy)
                             else svc.moveCursor(dx * svc.speedMult(), dy * svc.speedMult())
                        1 -> {
                            acc += dy
                            if (abs(acc) > ctx.dp(22)) {
                                svc.scroll(if (acc < 0) 1 else -1)
                                acc = 0f
                            }
                        }
                    }
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                hh.removeCallbacks(holdRun)
                if (e.actionMasked == MotionEvent.ACTION_UP && !moved && !held) {
                    when (act(vz)) {
                        0 -> svc.leftTap()
                        1 -> svc.middleTap()
                        2 -> svc.rightTap()
                    }
                }
                if (movingWidget) svc.snap()
                pressed = -1
                movingWidget = false
                invalidate()
            }
        }
        return true
    }
}

class MouseService : AccessibilityService() {

    companion object {
        var instance: MouseService? = null
    }

    private lateinit var wm: WindowManager
    private lateinit var mp: WindowManager.LayoutParams
    private lateinit var cp: WindowManager.LayoutParams
    private var mouse: MouseView? = null
    private var cursor: CursorView? = null
    private var cx = 0f
    private var cy = 0f
    private var dragLock = false
    private var dragPath: Path? = null
    private var lastLook = 0L
    private val h = Handler(Looper.getMainLooper())
    private val fade = Runnable { mouse?.alpha = 0.2f }

    override fun onServiceConnected() {
        instance = this
        wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        if (Prefs.bool(this, Prefs.RUNNING, true)) show()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}

    override fun onInterrupt() {}

    override fun onUnbind(intent: Intent?): Boolean {
        hide()
        instance = null
        return super.onUnbind(intent)
    }

    fun start() { Prefs.setBool(this, Prefs.RUNNING, true); show() }

    fun stop() { Prefs.setBool(this, Prefs.RUNNING, false); hide() }

    private fun show() {
        if (mouse != null) return
        val dm = resources.displayMetrics
        cx = dm.widthPixels / 2f
        cy = dm.heightPixels / 3f

        val cs = dp(40)
        cp = WindowManager.LayoutParams(
            cs, cs, WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        )
        cp.gravity = Gravity.TOP or Gravity.START
        cp.x = (cx - cs / 2f).toInt()
        cp.y = (cy - cs / 2f).toInt()
        val cv = CursorView(this)
        wm.addView(cv, cp)
        cursor = cv

        val sz = dp(Prefs.int(this, Prefs.SIZE, 120))
        mp = WindowManager.LayoutParams(
            (sz * 0.64f).toInt(), sz, WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        )
        mp.gravity = Gravity.TOP or Gravity.START
        mp.x = dm.widthPixels - mp.width - dp(12)
        mp.y = dm.heightPixels / 2
        val mv = MouseView(this, this)
        wm.addView(mv, mp)
        mouse = mv
        applyLook()
    }

    private fun hide() {
        if (!::wm.isInitialized) return
        h.removeCallbacks(fade)
        mouse?.let { wm.removeView(it) }
        cursor?.let { wm.removeView(it) }
        mouse = null
        cursor = null
        dragLock = false
    }

    fun applyLook() {
        val m = mouse ?: return
        val sz = dp(Prefs.int(this, Prefs.SIZE, 120))
        mp.width = (sz * 0.64f).toInt()
        mp.height = sz
        wm.updateViewLayout(m, mp)
        m.glow = Prefs.int(this, Prefs.GLOW, 60)
        m.invalidate()
        wake()
    }

    fun wake() {
        h.removeCallbacks(fade)
        mouse?.alpha = Prefs.int(this, Prefs.ALPHA, 90) / 100f
        if (Prefs.bool(this, Prefs.AUTOHIDE, false)) h.postDelayed(fade, 4000)
    }

    fun speedMult(): Float = 0.4f + Prefs.int(this, Prefs.SPEED, 5) * 0.2f

    @Suppress("DEPRECATION")
    fun feedback() {
        if (Prefs.bool(this, Prefs.SOUND, true)) mouse?.playSoundEffect(SoundEffectConstants.CLICK)
        if (Prefs.bool(this, Prefs.VIBRATE, true)) {
            val v = getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            if (Build.VERSION.SDK_INT >= 26) {
                v.vibrate(VibrationEffect.createOneShot(20, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                v.vibrate(20)
            }
        }
    }

    fun moveWidget(dx: Float, dy: Float) {
        val m = mouse ?: return
        val dm = resources.displayMetrics
        mp.x = (mp.x + dx).toInt().coerceIn(0, dm.widthPixels - mp.width)
        mp.y = (mp.y + dy).toInt().coerceIn(0, dm.heightPixels - mp.height)
        wm.updateViewLayout(m, mp)
    }

    fun snap() {
        val m = mouse ?: return
        if (!Prefs.bool(this, Prefs.SNAP, true)) return
        val sw = resources.displayMetrics.widthPixels
        mp.x = if (mp.x + mp.width / 2 < sw / 2) 0 else sw - mp.width
        wm.updateViewLayout(m, mp)
    }

    fun moveCursor(dx: Float, dy: Float) {
        val cv = cursor ?: return
        val dm = resources.displayMetrics
        cx = (cx + dx).coerceIn(0f, dm.widthPixels - 1f)
        cy = (cy + dy).coerceIn(0f, dm.heightPixels - 1f)
        cp.x = (cx - cp.width / 2f).toInt()
        cp.y = (cy - cp.height / 2f).toInt()
        wm.updateViewLayout(cv, cp)
        dragPath?.lineTo(cx, cy)
        look()
    }

    private fun look() {
        val cv = cursor ?: return
        if (Prefs.int(this, Prefs.CURSOR, 0) == 1 ||
            Prefs.bool(this, Prefs.GAMING, false) ||
            Prefs.bool(this, Prefs.BATTERY, false)
        ) {
            cv.setType(0)
            return
        }
        val now = System.currentTimeMillis()
        if (now - lastLook < 120) return
        lastLook = now
        val root = rootInActiveWindow
        if (root == null) { cv.setType(0); return }
        val t = find(root, cx.toInt(), cy.toInt())
        cv.setType(if (t < 0) 0 else t)
    }

    private fun find(n: AccessibilityNodeInfo, x: Int, y: Int): Int {
        val r = Rect()
        n.getBoundsInScreen(r)
        if (!r.contains(x, y)) return -1
        var res = if (n.isEditable) 2 else if (n.isClickable) 1 else 0
        for (i in 0 until n.childCount) {
            val c = n.getChild(i) ?: continue
            val t = find(c, x, y)
            if (t > 0) res = t
        }
        return res
    }

    private fun stroke(p: Path, dur: Long) {
        val g = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(p, 0, dur))
            .build()
        dispatchGesture(g, null, null)
    }

    private fun tapAt(dur: Long) {
        val p = Path()
        p.moveTo(cx, cy)
        stroke(p, dur)
    }

    fun leftTap() {
        feedback()
        if (dragLock) { endDrag(); return }
        tapAt(50)
    }

    fun rightTap() {
        feedback()
        tapAt(700)
    }

    fun middleTap() {
        feedback()
        performGlobalAction(GLOBAL_ACTION_BACK)
    }

    fun toggleDrag() {
        if (dragLock) endDrag() else {
            dragLock = true
            dragPath = Path().apply { moveTo(cx, cy) }
            mouse?.locked = true
            mouse?.invalidate()
        }
    }

    private fun endDrag() {
        val p = dragPath
        dragLock = false
        dragPath = null
        mouse?.locked = false
        mouse?.invalidate()
        if (p != null) stroke(p, 600)
    }

    fun scroll(dir: Int) {
        val dm = resources.displayMetrics
        val len = dp(160).toFloat()
        val p = Path()
        p.moveTo(cx, (cy - dir * len / 2).coerceIn(1f, dm.heightPixels - 1f))
        p.lineTo(cx, (cy + dir * len / 2).coerceIn(1f, dm.heightPixels - 1f))
        stroke(p, 250)
    }
}
