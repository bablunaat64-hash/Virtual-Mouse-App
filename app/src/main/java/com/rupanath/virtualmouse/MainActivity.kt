package com.rupanath.virtualmouse

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {

    private lateinit var startStopText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val scroll = ScrollView(this)
        scroll.setBackgroundColor(Color.rgb(10, 8, 8))
        val col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL
        col.setPadding(dp(16), dp(32), dp(16), dp(32))
        scroll.addView(col)
        setContentView(scroll)

        col.addView(text("3D Virtual Mouse", 26f, ORANGE))
        col.addView(text("कंप्यूटर माउस जैसा कंट्रोल", 14f, WHITE))

        col.addView(space())
        col.addView(button("power", "Start / Stop") { toggleMouse() }.also {
            startStopText = (it as LinearLayout).getChildAt(1) as TextView
        })
        col.addView(button("settings", "1) Accessibility चालू करें") {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        })
        col.addView(button("keyboard", "2) कीबोर्ड चालू करें") {
            startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
        })
        col.addView(button("keyboard", "3) कीबोर्ड चुनें") {
            val m = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
            m.showInputMethodPicker()
        })

        col.addView(space())
        col.addView(text("माउस", 18f, ORANGE))
        col.addView(slider("mouse", "Mouse Speed", Prefs.SPEED, 1, 10, 5))
        col.addView(slider("mouse", "Mouse Size", Prefs.SIZE, 80, 200, 120))
        col.addView(slider("eye", "Transparency", Prefs.ALPHA, 30, 100, 90))
        col.addView(slider("power", "Glow Intensity", Prefs.GLOW, 0, 100, 60))

        col.addView(space())
        col.addView(text("कीबोर्ड", 18f, ORANGE))
        col.addView(slider("keyboard", "Keyboard Size", Prefs.KBSIZE, 70, 130, 100))
        col.addView(slider("eye", "Keyboard Transparency", Prefs.KBALPHA, 30, 100, 85))

        col.addView(space())
        col.addView(text("बाकी सेटिंग्स", 18f, ORANGE))
        col.addView(toggle("left", "Left-Handed Mode", Prefs.LEFTY, false))
        col.addView(toggle("sound", "Click Sound", Prefs.SOUND, true))
        col.addView(toggle("vibrate", "Vibration", Prefs.VIBRATE, true))
        col.addView(toggle("eye", "Auto Hide", Prefs.AUTOHIDE, false))
        col.addView(toggle("mouse", "Edge Snap", Prefs.SNAP, true))
        col.addView(toggle("battery", "Battery Saver", Prefs.BATTERY, false))
        col.addView(toggle("game", "Gaming Mode", Prefs.GAMING, false))

        col.addView(space())
        col.addView(text("Cursor Style", 18f, ORANGE))
        col.addView(toggle("mouse", "सिर्फ साधारण तीर (Smart Cursor बंद)", Prefs.CURSOR, false, true))

        updateStartStop()
    }

    override fun onResume() {
        super.onResume()
        updateStartStop()
    }

    private fun running(): Boolean = Prefs.bool(this, Prefs.RUNNING, true)

    private fun updateStartStop() {
        if (!::startStopText.isInitialized) return
        startStopText.text = if (running()) "माउस बंद करें (Stop)" else "माउस चालू करें (Start)"
    }

    private fun toggleMouse() {
        val s = MouseService.instance
        if (s == null) {
            Toast.makeText(this, "पहले Accessibility चालू करें", Toast.LENGTH_LONG).show()
            return
        }
        if (running()) s.stop() else s.start()
        updateStartStop()
    }

    private fun text(t: String, size: Float, color: Int): TextView {
        val v = TextView(this)
        v.text = t
        v.setTextColor(color)
        v.setTextSize(TypedValue.COMPLEX_UNIT_SP, size)
        v.setPadding(0, dp(4), 0, dp(4))
        return v
    }

    private fun space(): View {
        val v = View(this)
        v.layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(14))
        return v
    }

    private fun row(): LinearLayout {
        val r = LinearLayout(this)
        r.orientation = LinearLayout.HORIZONTAL
        r.gravity = Gravity.CENTER_VERTICAL
        r.background = glass(dp(14).toFloat(), 200, ORANGE)
        r.setPadding(dp(14), dp(10), dp(14), dp(10))
        val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        lp.setMargins(0, dp(5), 0, dp(5))
        r.layoutParams = lp
        return r
    }

    private fun button(iconKey: String, label: String, onClick: () -> Unit): View {
        val r = row()
        r.addView(icon(this, iconKey, 26, ORANGE))
        val t = text(label, 16f, WHITE)
        t.setPadding(dp(14), 0, 0, 0)
        r.addView(t)
        r.setOnClickListener { onClick() }
        return r
    }

    private fun toggle(iconKey: String, label: String, key: String, def: Boolean, storeAsInt: Boolean = false): View {
        val r = row()
        r.addView(icon(this, iconKey, 24, ORANGE))
        val sw = Switch(this)
        sw.text = label
        sw.setTextColor(WHITE)
        sw.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
        sw.setPadding(dp(14), 0, 0, 0)
        sw.isChecked = if (storeAsInt) Prefs.int(this, key, 0) == 1 else Prefs.bool(this, key, def)
        sw.setOnCheckedChangeListener { _, b ->
            if (storeAsInt) Prefs.setInt(this, key, if (b) 1 else 0) else Prefs.setBool(this, key, b)
            MouseService.instance?.applyLook()
        }
        r.addView(sw, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        return r
    }

    private fun slider(iconKey: String, label: String, key: String, min: Int, max: Int, def: Int): View {
        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        box.background = glass(dp(14).toFloat(), 200, ORANGE)
        box.setPadding(dp(14), dp(10), dp(14), dp(10))
        val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        lp.setMargins(0, dp(5), 0, dp(5))
        box.layoutParams = lp

        val top = LinearLayout(this)
        top.orientation = LinearLayout.HORIZONTAL
        top.gravity = Gravity.CENTER_VERTICAL
        top.addView(icon(this, iconKey, 22, ORANGE))
        val cur = Prefs.int(this, key, def)
        val t = text("$label: $cur", 15f, WHITE)
        t.setPadding(dp(12), 0, 0, 0)
        top.addView(t)
        box.addView(top)

        val sb = SeekBar(this)
        sb.max = max - min
        sb.progress = cur - min
        sb.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar?, p: Int, fromUser: Boolean) {
                val v = p + min
                t.text = "$label: $v"
                if (fromUser) {
                    Prefs.setInt(this@MainActivity, key, v)
                    MouseService.instance?.applyLook()
                }
            }
            override fun onStartTrackingTouch(s: SeekBar?) {}
            override fun onStopTrackingTouch(s: SeekBar?) {}
        })
        box.addView(sb)
        return box
    }
}
