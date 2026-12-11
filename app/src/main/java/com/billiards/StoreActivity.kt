package com.billiards

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*

/** فروشگاه (خرید) و کمد من (انتخاب میز و چوب برای بازی). */
class StoreActivity : Activity() {
    private lateinit var col: LinearLayout
    private var inv = false
    private var tab = 0   // 0 = میزها ، 1 = چوب‌ها

    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        Ui.fullscreen(this)
        inv = intent.getBooleanExtra("inv", false)
        val scroll = ScrollView(this)
        scroll.isFillViewport = true
        scroll.background = Ui.background()
        col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL
        col.layoutDirection = View.LAYOUT_DIRECTION_RTL
        col.setPadding(Ui.dp(this, 14), Ui.dp(this, 48), Ui.dp(this, 14), Ui.dp(this, 24))
        scroll.addView(col)
        setContentView(scroll)
        build()
    }

    private fun d(v: Int) = Ui.dp(this, v)

    private fun build() {
        col.removeAllViews()
        val prefs = getSharedPreferences("b", MODE_PRIVATE)
        val title = TextView(this)
        title.text = if (inv) "🎒  کمد من" else "🛒  فروشگاه"
        title.textSize = 28f
        title.setTextColor(Color.WHITE)
        title.typeface = Typeface.DEFAULT_BOLD
        title.gravity = Gravity.CENTER
        col.addView(title)
        val sub = TextView(this)
        sub.text = if (inv) "میز و چوبی را که می‌خواهی با آن بازی کنی انتخاب کن"
        else "سکه شما: ${Profile.wallet(prefs)}"
        sub.textSize = 16f
        sub.setTextColor(0xFFFFD54F.toInt())
        sub.gravity = Gravity.CENTER
        sub.setPadding(0, d(6), 0, d(10))
        col.addView(sub)

        // زبانه‌ها
        val tabs = LinearLayout(this)
        tabs.orientation = LinearLayout.HORIZONTAL
        for ((i, name) in listOf("میزها", "چوب‌ها").withIndex()) {
            val b = Ui.button(this, name,
                if (tab == i) 0xFF00B0FF.toInt() else 0xFF37474F.toInt(),
                if (tab == i) 0xFF2962FF.toInt() else 0xFF263238.toInt())
            b.setOnClickListener { tab = i; build() }
            tabs.addView(b, LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(d(4), 0, d(4), 0) })
        }
        col.addView(tabs)

        val items = if (tab == 0) Profile.tables else Profile.cues
        val key = if (tab == 0) "tab" else "cue"
        val shown = if (inv) items.filter { Profile.owned(prefs, it.id) } else items
        val cur = prefs.getString(key, items[0].id)
        var row: LinearLayout? = null
        for ((n, it) in shown.withIndex()) {
            if (n % 2 == 0) {
                row = LinearLayout(this)
                row.orientation = LinearLayout.HORIZONTAL
                col.addView(row, LinearLayout.LayoutParams(-1, -2).apply { topMargin = d(10) })
            }
            row!!.addView(card(it, key, cur, prefs), LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(d(5), 0, d(5), 0) })
        }
        if (shown.size % 2 == 1) row!!.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))

        val back = Ui.button(this, "بازگشت", 0xFF546E7A.toInt(), 0xFF263238.toInt())
        back.setOnClickListener { finish() }
        col.addView(back, LinearLayout.LayoutParams(-1, -2).apply { topMargin = d(18) })
    }

    private fun card(it: Profile.Item, key: String, cur: String?, prefs: android.content.SharedPreferences): LinearLayout {
        val card = LinearLayout(this)
        card.orientation = LinearLayout.VERTICAL
        card.gravity = Gravity.CENTER_HORIZONTAL
        card.setPadding(d(8), d(8), d(8), d(10))
        val g = GradientDrawable()
        g.setColor(0x66101E3A)
        g.cornerRadius = d(18).toFloat()
        g.setStroke(d(2), if (it.id == cur) 0xFF00E676.toInt() else 0x6640C4FF)
        card.background = g

        val iv = ImageView(this)
        iv.scaleType = ImageView.ScaleType.FIT_CENTER
        if (it.img != null) {
            val rid = resources.getIdentifier(it.img + "_t", "drawable", packageName)
            if (rid != 0) iv.setImageResource(rid)
        } else {
            val sg = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(it.c1, it.c2))
            sg.cornerRadius = d(10).toFloat()
            iv.setImageDrawable(sg)
        }
        card.addView(iv, LinearLayout.LayoutParams(-1, d(if (tab == 0) 110 else 90)))

        val tv = TextView(this)
        tv.text = it.name
        tv.setTextColor(Color.WHITE)
        tv.textSize = 14f
        tv.gravity = Gravity.CENTER
        tv.setPadding(0, d(6), 0, d(4))
        card.addView(tv)

        val owned = Profile.owned(prefs, it.id)
        val label = when {
            it.id == cur -> "✓ انتخاب‌شده"
            owned -> "انتخاب"
            else -> "خرید  ${it.price} سکه"
        }
        val b = Ui.button(this, label,
            if (owned) 0xFF00C853.toInt() else 0xFFFFA000.toInt(),
            if (owned) 0xFF009624.toInt() else 0xFFE65100.toInt())
        b.textSize = 13f
        b.setPadding(d(8), d(6), d(8), d(6))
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
        card.addView(b, LinearLayout.LayoutParams(-1, -2))
        return card
    }
}
