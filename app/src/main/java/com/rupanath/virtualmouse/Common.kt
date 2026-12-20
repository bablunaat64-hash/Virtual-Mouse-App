package com.rupanath.virtualmouse

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.widget.ImageView
import androidx.core.graphics.PathParser
import kotlin.math.min

val ORANGE: Int = 0xFFFF8A00.toInt()
val RED: Int = 0xFFC62828.toInt()
val WHITE: Int = 0xFFFFFFFF.toInt()

fun Context.dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

object Prefs {
    private fun sp(c: Context) = c.getSharedPreferences("vm", Context.MODE_PRIVATE)
    fun int(c: Context, k: String, d: Int): Int = sp(c).getInt(k, d)
    fun setInt(c: Context, k: String, v: Int) = sp(c).edit().putInt(k, v).apply()
    fun bool(c: Context, k: String, d: Boolean): Boolean = sp(c).getBoolean(k, d)
    fun setBool(c: Context, k: String, v: Boolean) = sp(c).edit().putBoolean(k, v).apply()

    const val SPEED = "speed"
    const val SIZE = "size"
    const val ALPHA = "alpha"
    const val GLOW = "glow"
    const val LEFTY = "lefty"
    const val SOUND = "sound"
    const val VIBRATE = "vibrate"
    const val AUTOHIDE = "autohide"
    const val SNAP = "snap"
    const val BATTERY = "battery"
    const val GAMING = "gaming"
    const val CURSOR = "cursor"
    const val KBSIZE = "kbsize"
    const val KBALPHA = "kbalpha"
    const val RUNNING = "running"
}

object Icons {
    val P = mapOf(
        "power" to "M18.36 6.64a9 9 0 1 1 -12.73 0 M12 2v10",
        "settings" to "M12 9a3 3 0 1 0 0 6a3 3 0 1 0 0 -6 M12 2v3 M12 19v3 M2 12h3 M19 12h3 M4.9 4.9l2.1 2.1 M17 17l2.1 2.1 M4.9 19.1L7 17 M17 7l2.1 -2.1",
        "eye" to "M1 12s4 -8 11 -8 11 8 11 8 -4 8 -11 8 -11 -8 -11 -8z M12 9a3 3 0 1 0 0 6a3 3 0 1 0 0 -6",
        "keyboard" to "M3 6h18v12H3z M7 10h1 M11 10h1 M15 10h1 M7 14h10",
        "mouse" to "M12 2a6 6 0 0 0 -6 6v8a6 6 0 0 0 12 0V8a6 6 0 0 0 -6 -6z M12 2v7 M6 9h12",
        "left" to "M12 2a6 6 0 0 0 -6 6v8a6 6 0 0 0 12 0V8a6 6 0 0 0 -6 -6z M12 2v7 M6 9h12 M9 4v3",
        "right" to "M12 2a6 6 0 0 0 -6 6v8a6 6 0 0 0 12 0V8a6 6 0 0 0 -6 -6z M12 2v7 M6 9h12 M15 4v3",
        "battery" to "M2 8h17v8H2z M22 11v2 M5 11v2",
        "up" to "M12 19V5 M5 12l7 -7 7 7",
        "down" to "M12 5v14 M19 12l-7 7 -7 -7",
        "minimize" to "M5 12h14",
        "close" to "M6 6l12 12 M18 6L6 18",
        "sound" to "M3 9v6h4l5 4V5L7 9z M16 9a4 4 0 0 1 0 6",
        "vibrate" to "M7 4h10v16H7z M3 9v6 M21 9v6",
        "game" to "M6 8h12a4 4 0 0 1 4 4v1a3 3 0 0 1 -5 2l-1 -1H8l-1 1a3 3 0 0 1 -5 -2v-1a4 4 0 0 1 4 -4z M8 10v3 M6.5 11.5h3",
        "emoji" to "M12 3a9 9 0 1 0 0 18a9 9 0 1 0 0 -18 M8 14a5 5 0 0 0 8 0 M9 9h.01 M15 9h.01",
        "mic" to "M12 2a3 3 0 0 0 -3 3v6a3 3 0 0 0 6 0V5a3 3 0 0 0 -3 -3z M19 11a7 7 0 0 1 -14 0 M12 18v4",
        "backspace" to "M21 5H9l-6 7 6 7h12z M12 9l6 6 M18 9l-6 6",
        "enter" to "M20 5v8H6 M10 9l-4 4 4 4",
        "shift" to "M12 4l8 9h-5v7H9v-7H4z",
        "lock" to "M5 11h14v10H5z M8 11V7a4 4 0 0 1 8 0v4"
    )
}

class SvgIcon(d: String, private val color: Int) : Drawable() {
    private val path = PathParser.createPathFromPathData(d)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2f
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    override fun draw(canvas: Canvas) {
        val b = bounds
        val s = min(b.width(), b.height()) / 24f
        paint.color = color
        canvas.save()
        canvas.translate(b.left.toFloat(), b.top.toFloat())
        canvas.scale(s, s)
        canvas.drawPath(path, paint)
        canvas.restore()
    }

    override fun setAlpha(alpha: Int) { paint.alpha = alpha }
    override fun setColorFilter(cf: ColorFilter?) { paint.colorFilter = cf }
    @Suppress("OVERRIDE_DEPRECATION")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}

fun icon(c: Context, key: String, sizeDp: Int, color: Int = WHITE): ImageView {
    val v = ImageView(c)
    v.setImageDrawable(SvgIcon(Icons.P[key] ?: Icons.P["mouse"]!!, color))
    val px = c.dp(sizeDp)
    v.layoutParams = android.view.ViewGroup.LayoutParams(px, px)
    return v
}

fun glass(radius: Float, alpha: Int, stroke: Int): GradientDrawable {
    val g = GradientDrawable(
        GradientDrawable.Orientation.TOP_BOTTOM,
        intArrayOf(Color.argb(alpha, 70, 45, 40), Color.argb(alpha, 12, 12, 12))
    )
    g.cornerRadius = radius
    g.setStroke(3, stroke)
    return g
}
