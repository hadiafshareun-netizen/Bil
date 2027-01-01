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
        val contact = Glass.button(this, "📨 ارتباط با ما", Glass.BTN_BLUE, 16f)
        contact.setOnClickListener { Contact.open(this) }
        col.addView(contact)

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

        val cLayout = card("چیدمان دکمه‌های بازی")
        val edit = android.widget.Button(this)
        edit.text = "تغییر جا و اندازه‌ی دکمه‌ها"
        edit.setOnClickListener { startActivity(android.content.Intent(this, GameActivity::class.java).putExtra("editHud", true)) }
        cLayout.addView(edit, LinearLayout.LayoutParams(-1, d(52)))

        val c1b = card("صدای توپ‌ها")
        val packRow = LinearLayout(this)
        packRow.orientation = LinearLayout.VERTICAL
        packRow.layoutDirection = View.LAYOUT_DIRECTION_RTL
        val packViews = ArrayList<TextView>()
        var curPack = prefs.getInt("ballSnd", 0).coerceIn(0, Sfx.packs.size - 1)
        fun paintPacks() {
            for ((i, tv) in packViews.withIndex()) {
                val g = Glass.panel(this, 18, if (i == curPack) 0xFF00E5FF.toInt() else 0x44FFFFFF)
                if (i == curPack) g.setStroke(d(2), 0xFF00E5FF.toInt())
                tv.background = g
                tv.setTextColor(if (i == curPack) 0xFFFFFFFF.toInt() else 0xFFC5D2EE.toInt())
            }
        }
        for ((i, pk) in Sfx.packs.withIndex()) {
            val tv = TextView(this)
            tv.text = (if (i == curPack) "🔊  " else "🎱  ") + pk.name + "   (برای شنیدن بزن)"
            tv.textSize = 15f
            tv.typeface = Typeface.DEFAULT_BOLD
            tv.gravity = Gravity.CENTER_VERTICAL
            tv.setPadding(d(14), d(11), d(14), d(11))
            tv.setOnClickListener {
                curPack = i
                prefs.edit().putInt("ballSnd", i).apply()
                for ((j, v2) in packViews.withIndex()) v2.text = (if (j == i) "🔊  " else "🎱  ") + Sfx.packs[j].name + "   (برای شنیدن بزن)"
                paintPacks()
                Sfx.reloadAndPreview(this)
            }
            Glass.press(tv)
            packViews.add(tv)
            packRow.addView(tv, LinearLayout.LayoutParams(-1, -2).apply { topMargin = d(6) })
        }
        paintPacks()
        c1b.addView(packRow)

        val c2 = card("راهنمای مسیر ضربه")
        // 0 = بدون نشانه‌گیری ، 1 = راهنمای ضربه
        val cur = prefs.getInt("guide", 1)
        c2.addView(Glass.segmented(this, listOf("بدون نشانه‌گیری", "راهنمای ضربه"), if (cur >= 1) 1 else 0) { i ->
            prefs.edit().putInt("guide", i).apply()
        })
        label(c2, "بدون نشانه‌گیری: هیچ خطی دیده نمی‌شود   •   راهنما: خط هدف کوتاه و جهت توپ هدف (بدون بازتاب و مسیر توپ سفید)", 12f, 0xFF8FA3C8.toInt())

        val c3 = card("درباره")
        label(c3, "ضربه نهایی — نسخه ${Ui.version(this)}", 15f, 0xFFD0DAF0.toInt())
        label(c3, "بیلیارد ۸ توپ با فیزیک واقعی، میز و چوب‌های طراحی‌شده با کد، بازی بلوتوثی و ربات.", 13f, 0xFF90A4AE.toInt())

        col.addView(View(this), LinearLayout.LayoutParams(-1, d(8)))
        val back = Glass.button(this, "بازگشت", Glass.BTN_GLASS)
        back.setOnClickListener { finish() }
        col.addView(back, LinearLayout.LayoutParams(-1, -2).apply { topMargin = d(20) })
        setContentView(scroll)
        Ui.addNav(this)
    }
}
