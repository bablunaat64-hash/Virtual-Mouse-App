package com.rupanath.virtualmouse

import android.inputmethodservice.InputMethodService
import android.text.InputType
import android.util.TypedValue
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.SoundEffectConstants
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView

class KeyboardService : InputMethodService() {

    private var mode = 0
    private var shift = false
    private var mini = false

    override fun onCreateInputView(): View = build()

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        setInputView(build())
    }

    private fun refresh() {
        setInputView(build())
    }

    private fun rows(): List<List<String>> {
        val nums = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
        val out = ArrayList<List<String>>()
        out.add(nums)
        when (mode) {
            0 -> {
                out.add("qwertyuiop".map { it.toString() })
                out.add("asdfghjkl".map { it.toString() })
                out.add(listOf("SHIFT") + "zxcvbnm".map { it.toString() } + listOf("BACK"))
            }
            1 -> {
                if (!shift) {
                    out.add(listOf("ौ", "ै", "ा", "ी", "ू", "ब", "ह", "ग", "द", "ज"))
                    out.add(listOf("ो", "े", "्", "ि", "ु", "प", "र", "क", "त", "च"))
                    out.add(listOf("SHIFT", "ं", "म", "न", "व", "ल", "स", "य", "BACK"))
                } else {
                    out.add(listOf("औ", "ऐ", "आ", "ई", "ऊ", "भ", "ङ", "घ", "ध", "झ"))
                    out.add(listOf("ओ", "ए", "अ", "इ", "उ", "फ", "ऱ", "ख", "थ", "छ"))
                    out.add(listOf("SHIFT", "ँ", "ण", "ञ", "श", "ष", "ळ", "ट", "BACK"))
                }
            }
            2 -> {
                out.add(listOf("@", "#", "$", "%", "&", "*", "-", "+", "(", ")"))
                out.add(listOf("!", "\"", "'", ":", ";", "/", "?", ",", "_", "="))
                out.add(listOf("<", ">", "{", "}", "[", "]", "|", "~", "BACK"))
            }
            else -> {
                out.add(listOf("😀", "😂", "😍", "😊", "😎", "😢", "😡", "👍"))
                out.add(listOf("🙏", "👏", "🔥", "❤", "💯", "🎉", "😴", "🤔"))
                out.add(listOf("😅", "😭", "🙌", "👌", "✌", "💪", "🌹", "BACK"))
            }
        }
        out.add(listOf("SYM", "LANG", "EMOJI", "SPACE", ".", "ENTER", "MODE"))
        return out
    }

    private fun weight(k: String): Float = when (k) {
        "SPACE" -> 3.5f
        "SHIFT", "BACK", "ENTER" -> 1.5f
        "SYM", "LANG", "MODE", "EMOJI" -> 1.2f
        else -> 1f
    }

    private fun build(): View {
        val sizePct = Prefs.int(this, Prefs.KBSIZE, 100)
        val a = Prefs.int(this, Prefs.KBALPHA, 85)
        var kh = dp(46) * sizePct / 100
        var ts = 18f * sizePct / 100
        if (mini) {
            kh = kh * 72 / 100
            ts = ts * 0.8f
        }
        val sw = resources.displayMetrics.widthPixels
        val w = if (mini) (sw * 0.78f).toInt() else FrameLayout.LayoutParams.MATCH_PARENT

        val root = FrameLayout(this)
        val col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL
        col.background = glass(dp(18).toFloat(), a * 255 / 100, ORANGE)
        col.setPadding(dp(5), dp(5), dp(5), dp(5))
        root.addView(col, FrameLayout.LayoutParams(w, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER_HORIZONTAL))

        for (r in rows()) {
            val line = LinearLayout(this)
            line.orientation = LinearLayout.HORIZONTAL
            for (k in r) {
                val kv = keyView(k, ts)
                val lp = LinearLayout.LayoutParams(0, kh, weight(k))
                lp.setMargins(dp(2), dp(2), dp(2), dp(2))
                line.addView(kv, lp)
            }
            col.addView(line, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        }
        return root
    }

    private fun keyView(k: String, ts: Float): View {
        val special = k in listOf("SHIFT", "BACK", "ENTER", "SYM", "LANG", "EMOJI", "MODE")
        val f = FrameLayout(this)
        f.background = glass(dp(10).toFloat(), 170, if (special) RED else ORANGE)

        val iconKey = when (k) {
            "SHIFT" -> "shift"
            "BACK" -> "backspace"
            "ENTER" -> "enter"
            "EMOJI" -> "emoji"
            "MODE" -> "minimize"
            else -> null
        }
        if (iconKey != null) {
            val iv = icon(this, iconKey, 22, if (k == "SHIFT" && shift) ORANGE else WHITE)
            iv.layoutParams = FrameLayout.LayoutParams(dp(22), dp(22), Gravity.CENTER)
            f.addView(iv)
        } else {
            val t = TextView(this)
            t.text = when (k) {
                "SYM" -> if (mode == 2) "ABC" else "?123"
                "LANG" -> if (mode == 1) "EN" else "हि"
                "SPACE" -> "Space"
                else -> if (shift && mode == 0) k.uppercase() else k
            }
            t.setTextColor(WHITE)
            t.setTextSize(TypedValue.COMPLEX_UNIT_SP, ts)
            t.gravity = Gravity.CENTER
            t.setShadowLayer(10f, 0f, 0f, ORANGE)
            f.addView(t, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        }

        f.setOnTouchListener { v, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> v.animate().scaleX(0.9f).scaleY(0.9f).setDuration(60).start()
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL ->
                    v.animate().scaleX(1f).scaleY(1f).setDuration(80).start()
            }
            false
        }
        f.setOnClickListener { press(k, it) }
        return f
    }

    private fun press(k: String, v: View) {
        if (Prefs.bool(this, Prefs.SOUND, true)) v.playSoundEffect(SoundEffectConstants.CLICK)
        if (Prefs.bool(this, Prefs.VIBRATE, true)) v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        when (k) {
            "SHIFT" -> { shift = !shift; refresh() }
            "BACK" -> sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL)
            "ENTER" -> enter()
            "SPACE" -> currentInputConnection?.commitText(" ", 1)
            "SYM" -> { mode = if (mode == 2) 0 else 2; shift = false; refresh() }
            "LANG" -> { mode = if (mode == 0) 1 else 0; shift = false; refresh() }
            "EMOJI" -> { mode = if (mode == 3) 0 else 3; shift = false; refresh() }
            "MODE" -> { mini = !mini; refresh() }
            else -> {
                val s = if (shift && mode == 0) k.uppercase() else k
                currentInputConnection?.commitText(s, 1)
                if (shift) { shift = false; refresh() }
            }
        }
    }

    private fun enter() {
        val ei = currentInputEditorInfo
        val act = ei.imeOptions and EditorInfo.IME_MASK_ACTION
        val multi = (ei.inputType and InputType.TYPE_TEXT_FLAG_MULTI_LINE) != 0
        if (!multi && act != EditorInfo.IME_ACTION_NONE && act != EditorInfo.IME_ACTION_UNSPECIFIED) {
            currentInputConnection?.performEditorAction(act)
        } else {
            sendDownUpKeyEvents(KeyEvent.KEYCODE_ENTER)
        }
    }
}
