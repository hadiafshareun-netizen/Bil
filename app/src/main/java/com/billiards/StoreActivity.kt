package com.billiards

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*

class StoreActivity : Activity() {
    private lateinit var col: LinearLayout
    private lateinit var wallet: TextView

    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        Ui.fullscreen(this)
        val scroll = ScrollView(this)
        scroll.isFillViewport = true
        scroll.background = Ui.background()
        col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL
        col.layoutDirection = View.LAYOUT_DIRECTION_RTL
        col.setPadding(Ui.dp(this, 18), Ui.dp(this, 48), Ui.dp(this, 18), Ui.dp(this, 24))
        scroll.addView(col)
        setContentView(scroll)
        build()
    }

    private fun build() {
        col.removeAllViews()
        val prefs = getSharedPreferences("b", MODE_PRIVATE)
        val title = TextView(this)
        title.text = "🛒  فروشگاه"
        title.textSize = 30f
        title.setTextColor(Color.WHITE)
        title.typeface = Typeface.DEFAULT_BOLD
        title.gravity = Gravity.CENTER
        col.addView(title)
        wallet = TextView(this)
        wallet.text = "سکه شما: ${Profile.wallet(prefs)}"
        wallet.textSize = 18f
        wallet.setTextColor(0xFFFFD54F.toInt())
        wallet.gravity = Gravity.CENTER
        wallet.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 10))
        col.addView(wallet)
        section("چوب بیلیارد", Profile.cues, "cue")
        section("رنگ میز", Profile.tables, "tab")
        val back = Ui.button(this, "بازگشت", 0xFF546E7A.toInt(), 0xFF263238.toInt())
        back.setOnClickListener { finish() }
        col.addView(back, LinearLayout.LayoutParams(-1, -2).apply { topMargin = Ui.dp(this@StoreActivity, 14) })
    }

    private fun section(name: String, items: List<Profile.Item>, key: String) {
        val prefs = getSharedPreferences("b", MODE_PRIVATE)
        val h = TextView(this)
        h.text = name
        h.textSize = 20f
        h.setTextColor(0xFF80D8FF.toInt())
        h.typeface = Typeface.DEFAULT_BOLD
        h.setPadding(0, Ui.dp(this, 14), 0, Ui.dp(this, 6))
        col.addView(h)
        val cur = prefs.getString(key, items[0].id)
        for (it in items) {
            val row = LinearLayout(this)
            row.orientation = LinearLayout.HORIZONTAL
            row.gravity = Gravity.CENTER_VERTICAL
            row.setPadding(Ui.dp(this, 14), Ui.dp(this, 10), Ui.dp(this, 14), Ui.dp(this, 10))
            val g = GradientDrawable()
            g.setColor(0x66101E3A)
            g.cornerRadius = Ui.dp(this, 20).toFloat()
            g.setStroke(Ui.dp(this, 2), if (it.id == cur) 0xFF00E676.toInt() else 0x6640C4FF)
            row.background = g
            val sw = View(this)
            val sg = GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, intArrayOf(it.c1, it.c2))
            sg.cornerRadius = Ui.dp(this, 10).toFloat()
            sw.background = sg
            row.addView(sw, LinearLayout.LayoutParams(Ui.dp(this, 64), Ui.dp(this, 28)))
            val tv = TextView(this)
            tv.text = it.name + if (it.price > 0 && !Profile.owned(prefs, it.id)) "\n${it.price} سکه" else ""
            tv.setTextColor(Color.WHITE)
            tv.textSize = 16f
            tv.setPadding(Ui.dp(this, 12), 0, Ui.dp(this, 12), 0)
            row.addView(tv, LinearLayout.LayoutParams(0, -2, 1f))
            val owned = Profile.owned(prefs, it.id)
            val label = if (it.id == cur) "انتخاب‌شده" else if (owned) "استفاده" else "خرید"
            val b = Ui.button(this, label, 0xFF00B0FF.toInt(), 0xFF2962FF.toInt())
            b.textSize = 14f
            b.isEnabled = it.id != cur
            b.setOnClickListener { _ ->
                val w = Profile.wallet(prefs)
                if (!owned) {
                    if (w < it.price) { Toast.makeText(this, "سکه کافی نیست", Toast.LENGTH_SHORT).show(); return@setOnClickListener }
                    prefs.edit().putInt("wallet", w - it.price).putBoolean("own_" + it.id, true).apply()
                }
                prefs.edit().putString(key, it.id).apply()
                build()
            }
            row.addView(b)
            col.addView(row, LinearLayout.LayoutParams(-1, -2).apply { topMargin = Ui.dp(this@StoreActivity, 8) })
        }
    }
}
