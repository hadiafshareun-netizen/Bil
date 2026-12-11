package com.billiards

import android.app.Activity
import android.content.Intent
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
    private var tab = 0   // شماره زبانه در فهرست زبانه‌ها

    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        Ui.fullscreen(this)
        inv = intent.getBooleanExtra("inv", false)
        // فروشگاه: ۰=سکه ۱=میزها ۲=چوب‌ها ؛ کمد: ۰=میزها ۱=چوب‌ها
        tab = intent.getIntExtra("tab", if (inv) 0 else 1)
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
        val tabNames = if (inv) listOf("میزها", "چوب‌ها") else listOf("سکه", "میزها", "چوب‌ها")
        for ((i, name) in tabNames.withIndex()) {
            val b = Ui.button(this, name,
                if (tab == i) 0xFF00B0FF.toInt() else 0xFF37474F.toInt(),
                if (tab == i) 0xFF2962FF.toInt() else 0xFF263238.toInt())
            b.setOnClickListener { tab = i; build() }
            tabs.addView(b, LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(d(4), 0, d(4), 0) })
        }
        col.addView(tabs)

        val kind = tabNames[tab]
        if (kind == "سکه") { coinPacks(prefs); addBack(); return }
        val items = if (kind == "میزها") Profile.tables else Profile.cues
        val key = if (kind == "میزها") "tab" else "cue"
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

        addBack()
    }

    override fun onResume() {
        super.onResume()
        if (::col.isInitialized) build()
    }

    private fun addBack() {
        val back = Ui.button(this, "بازگشت", 0xFF546E7A.toInt(), 0xFF263238.toInt())
        back.setOnClickListener { finish() }
        col.addView(back, LinearLayout.LayoutParams(-1, -2).apply { topMargin = d(18) })
    }

    /** بسته‌های سکه — فعلاً کاملاً رایگان */
    private fun coinPacks(prefs: android.content.SharedPreferences) {
        val note = TextView(this)
        note.text = "🎉 پیشنهاد ویژه: همه بسته‌های سکه فعلاً رایگان است!"
        note.textSize = 15f
        note.setTextColor(0xFF69F0AE.toInt())
        note.gravity = Gravity.CENTER
        note.setPadding(0, d(8), 0, d(4))
        col.addView(note)
        val packs = listOf(100 to "بسته شروع", 300 to "بسته نقره‌ای", 1000 to "بسته طلایی", 3000 to "بسته الماس")
        for ((n, p) in packs.withIndex()) {
            val row = LinearLayout(this)
            row.orientation = LinearLayout.HORIZONTAL
            row.gravity = Gravity.CENTER_VERTICAL
            row.setPadding(d(14), d(12), d(14), d(12))
            val g = GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, intArrayOf(0x66FFA000, 0x66101E3A))
            g.cornerRadius = d(20).toFloat()
            g.setStroke(d(2), 0xFFFFC107.toInt())
            row.background = g
            val icon = TextView(this)
            icon.text = "🪙"
            icon.textSize = 34f
            row.addView(icon)
            val tv = TextView(this)
            tv.text = "${p.first} سکه\n${p.second}   •   قیمت: ۰ تومان (رایگان)"
            tv.setTextColor(Color.WHITE)
            tv.textSize = 15f
            tv.setPadding(d(12), 0, d(12), 0)
            row.addView(tv, LinearLayout.LayoutParams(0, -2, 1f))
            val b = Ui.button(this, "دریافت رایگان", 0xFF00E676.toInt(), 0xFF00A152.toInt())
            b.textSize = 14f
            b.setOnClickListener {
                prefs.edit().putInt("wallet", Profile.wallet(prefs) + p.first).apply()
                Toast.makeText(this, "${p.first} سکه به حساب تو اضافه شد", Toast.LENGTH_SHORT).show()
                build()
            }
            row.addView(b)
            col.addView(row, LinearLayout.LayoutParams(-1, -2).apply { topMargin = d(10) })
            if (n == 3) { }
        }
    }

    private fun card(it0: Profile.Item, key: String, cur: String?, prefs: android.content.SharedPreferences): LinearLayout {
        val it = it0
        val card = LinearLayout(this)
        card.orientation = LinearLayout.VERTICAL
        card.gravity = Gravity.CENTER_HORIZONTAL
        card.setPadding(d(8), d(8), d(8), d(10))
        val g = GradientDrawable()
        g.setColor(0x66101E3A)
        g.cornerRadius = d(18).toFloat()
        g.setStroke(d(2), if (it.id == cur) 0xFF00E676.toInt() else 0x6640C4FF)
        card.background = g

        val iv = ShineImageView(this, (it.id.hashCode() % 7) * 0.3f)
        iv.scaleType = ImageView.ScaleType.FIT_CENTER
        if (it.img != null) {
            val rid = resources.getIdentifier(it.img + "_t", "drawable", packageName)
            if (rid != 0) iv.setImageResource(rid)
        } else {
            val sg = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(it.c1, it.c2))
            sg.cornerRadius = d(10).toFloat()
            iv.setImageDrawable(sg)
        }
        card.addView(iv, LinearLayout.LayoutParams(-1, d(if (key == "tab") 110 else 90)))
        val open = View.OnClickListener {
            startActivity(Intent(this, PreviewActivity::class.java)
                .putExtra("kind", if (key == "cue") "cue" else "tab").putExtra("id", it0.id))
        }
        iv.setOnClickListener(open)

        val tv = TextView(this)
        tv.text = it.name
        tv.setTextColor(Color.WHITE)
        tv.textSize = 14f
        tv.gravity = Gravity.CENTER
        tv.setPadding(0, d(6), 0, d(2))
        card.addView(tv)
        val hint = TextView(this)
        hint.text = "▶ پیش‌نمایش"
        hint.textSize = 11f
        hint.setTextColor(0xFF80D8FF.toInt())
        hint.gravity = Gravity.CENTER
        hint.setPadding(0, 0, 0, d(4))
        hint.setOnClickListener(open)
        card.addView(hint)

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
