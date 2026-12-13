package com.billiards

import android.app.Activity
import android.app.AlertDialog
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*

/** تنظیمات: صدا، ویبره، راهنمای مسیر، بازنشانی. */
class SettingsActivity : Activity() {
    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        Ui.fullscreen(this)
        val prefs = getSharedPreferences("b", MODE_PRIVATE)
        fun d(v: Int) = Ui.dp(this, v)
        val scroll = ScrollView(this)
        scroll.isFillViewport = true
        scroll.background = Ui.background()
        val col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL
        col.layoutDirection = View.LAYOUT_DIRECTION_RTL
        col.setPadding(d(18), d(54), d(18), d(26))
        scroll.addView(col)

        val title = TextView(this)
        title.text = "⚙️  تنظیمات"
        title.textSize = 28f; title.setTextColor(Color.WHITE); title.typeface = Typeface.DEFAULT_BOLD
        title.gravity = Gravity.CENTER
        col.addView(title)

        fun card(): LinearLayout {
            val c = LinearLayout(this); c.orientation = LinearLayout.VERTICAL
            c.background = Ui.glass(this, 20); c.setPadding(d(16), d(12), d(16), d(14))
            col.addView(c, LinearLayout.LayoutParams(-1, -2).apply { topMargin = d(14) })
            return c
        }
        fun label(c: LinearLayout, t: String, size: Float = 17f, color: Int = Color.WHITE) {
            val v = TextView(this); v.text = t; v.textSize = size; v.setTextColor(color); c.addView(v)
        }

        val c1 = card()
        label(c1, "صدا و لرزش", 19f, 0xFF80D8FF.toInt())
        val snd = Switch(this); snd.text = "افکت‌های صوتی"; snd.setTextColor(Color.WHITE); snd.isChecked = prefs.getBoolean("sound", true)
        snd.setOnCheckedChangeListener { _, on -> prefs.edit().putBoolean("sound", on).apply(); Sfx.enabled = on; Sfx.play(Sfx.CLICK, 0.8f, 1f) }
        c1.addView(snd, LinearLayout.LayoutParams(-1, d(52)))
        val vib = Switch(this); vib.text = "لرزش (ویبره)"; vib.setTextColor(Color.WHITE); vib.isChecked = prefs.getBoolean("vibe", true)
        vib.setOnCheckedChangeListener { _, on -> prefs.edit().putBoolean("vibe", on).apply() }
        c1.addView(vib, LinearLayout.LayoutParams(-1, d(52)))

        val c2 = card()
        label(c2, "راهنمای مسیر ضربه", 19f, 0xFF80D8FF.toInt())
        val rg = RadioGroup(this)
        val names = listOf("کامل (مسیر + بازتاب از دیواره)", "کوتاه", "خاموش (حرفه‌ای‌ها)")
        val ids = ArrayList<Int>()
        val cur = prefs.getInt("guide", 2)
        // 2 = کامل ، 1 = کوتاه ، 0 = خاموش
        val values = intArrayOf(2, 1, 0)
        for ((i, n) in names.withIndex()) {
            val rb = RadioButton(this); rb.id = View.generateViewId(); rb.text = n; rb.setTextColor(Color.WHITE)
            rg.addView(rb); ids.add(rb.id)
            if (values[i] == cur) rb.isChecked = true
        }
        rg.setOnCheckedChangeListener { _, id -> prefs.edit().putInt("guide", values[ids.indexOf(id)]).apply() }
        c2.addView(rg)

        val c3 = card()
        label(c3, "درباره", 19f, 0xFF80D8FF.toInt())
        label(c3, "ضربه نهایی — نسخه ${Ui.version(this)}", 15f, 0xFFB0BEC5.toInt())
        label(c3, "بیلیارد ۸ توپ با فیزیک واقعی، میز و چوب‌های طراحی‌شده با کد، بازی بلوتوثی و ربات.", 13f, 0xFF90A4AE.toInt())

        val reset = Ui.button(this, "بازنشانی آمار و سکه", 0xFFE53935.toInt(), 0xFF8E0000.toInt())
        reset.setOnClickListener {
            AlertDialog.Builder(this).setTitle("مطمئنی؟").setMessage("سطح، آمار، سکه و خریدها پاک می‌شود.")
                .setPositiveButton("بله، پاک کن") { _, _ ->
                    val keep = prefs.getString("name", "بازیکن")
                    prefs.edit().clear().putString("name", keep).apply()
                    Toast.makeText(this, "انجام شد", Toast.LENGTH_SHORT).show()
                }.setNegativeButton("لغو", null).show()
        }
        col.addView(reset, LinearLayout.LayoutParams(-1, -2).apply { topMargin = d(20) })
        val back = Ui.button(this, "بازگشت", 0xFF546E7A.toInt(), 0xFF263238.toInt())
        back.setOnClickListener { finish() }
        col.addView(back, LinearLayout.LayoutParams(-1, -2).apply { topMargin = d(10) })
        setContentView(scroll)
    }
}
