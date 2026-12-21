package com.billiards

import android.app.Activity
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*

/** تنظیمات با رابط شیشه‌ای: صدا، ویبره، راهنمای مسیر، بازنشانی. */
class SettingsActivity : Activity() {
    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        Ui.fullscreen(this)
        val prefs = getSharedPreferences("b", MODE_PRIVATE)
        fun d(v: Int) = Ui.dp(this, v)
        val scroll = ScrollView(this)
        scroll.isFillViewport = true
        scroll.background = Glass.backdrop()
        val col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL
        col.layoutDirection = View.LAYOUT_DIRECTION_RTL
        col.setPadding(d(16), d(54), d(16), d(26))
        scroll.addView(col)

        col.addView(Ui.headerBlock(this, "تنظیمات", "gear"))

        fun card(title: String): LinearLayout {
            val c = LinearLayout(this); c.orientation = LinearLayout.VERTICAL
            c.background = Glass.panel(this, 26); c.setPadding(d(16), d(8), d(16), d(14))
            c.addView(Glass.title(this, title, 14f))
            col.addView(c, LinearLayout.LayoutParams(-1, -2).apply { topMargin = d(14) })
            return c
        }
        fun label(c: LinearLayout, t: String, size: Float, color: Int) {
            val v = TextView(this); v.text = t; v.textSize = size; v.setTextColor(color); c.addView(v)
        }
        fun toggle(text: String, on: Boolean, change: (Boolean) -> Unit): Switch {
            val sw = Switch(this)
            sw.text = text
            sw.textSize = 16f
            sw.setTextColor(Color.WHITE)
            sw.isChecked = on
            sw.thumbTintList = ColorStateList(arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
                intArrayOf(0xFFFFFFFF.toInt(), 0xFFCFD8DC.toInt()))
            sw.trackTintList = ColorStateList(arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
                intArrayOf(0xFF30D158.toInt(), 0x66FFFFFF))
            sw.setOnCheckedChangeListener { _, v -> change(v) }
            return sw
        }

        val c1 = card("صدا و لرزش")
        c1.addView(toggle("افکت‌های صوتی", prefs.getBoolean("sound", true)) { on ->
            prefs.edit().putBoolean("sound", on).apply(); Sfx.enabled = on; Sfx.play(Sfx.CLICK, 0.8f, 1f)
        }, LinearLayout.LayoutParams(-1, d(52)))
        c1.addView(toggle("لرزش (ویبره)", prefs.getBoolean("vibe", true)) { on ->
            prefs.edit().putBoolean("vibe", on).apply()
        }, LinearLayout.LayoutParams(-1, d(52)))

        val c2 = card("راهنمای مسیر ضربه")
        // 2 = کامل ، 1 = کوتاه ، 0 = خاموش
        val values = intArrayOf(2, 1, 0)
        val cur = prefs.getInt("guide", 2)
        c2.addView(Glass.segmented(this, listOf("کامل", "کوتاه", "خاموش"), Math.max(0, values.indexOf(cur))) { i ->
            prefs.edit().putInt("guide", values[i]).apply()
        })
        label(c2, "کامل: مسیر + بازتاب از دیواره   •   خاموش: مخصوص حرفه‌ای‌ها", 12f, 0xFF8FA3C8.toInt())

        val c3 = card("درباره")
        label(c3, "ضربه نهایی — نسخه ${Ui.version(this)}", 15f, 0xFFD0DAF0.toInt())
        label(c3, "بیلیارد ۸ توپ با فیزیک واقعی، میز و چوب‌های طراحی‌شده با کد، بازی بلوتوثی و ربات.", 13f, 0xFF90A4AE.toInt())

        val reset = Glass.button(this, "بازنشانی آمار و سکه", Glass.BTN_RED)
        reset.setOnClickListener {
            val msg = TextView(this)
            msg.text = "سطح، آمار، سکه و خریدها پاک می‌شود."
            msg.textSize = 15f; msg.setTextColor(0xFFD0DAF0.toInt()); msg.gravity = Gravity.CENTER
            msg.setPadding(d(8), d(10), d(8), d(10))
            Glass.sheet(this, "مطمئنی؟", msg, "بله، پاک کن", {
                val keep = prefs.getString("name", "بازیکن")
                prefs.edit().clear().putString("name", keep).apply()
                Toast.makeText(this, "انجام شد", Toast.LENGTH_SHORT).show()
            }, "لغو")
        }
        col.addView(reset, LinearLayout.LayoutParams(-1, -2).apply { topMargin = d(20) })
        val back = Glass.button(this, "بازگشت", Glass.BTN_GLASS)
        back.setOnClickListener { finish() }
        col.addView(back, LinearLayout.LayoutParams(-1, -2).apply { topMargin = d(12) })
        setContentView(scroll)
    }
}
