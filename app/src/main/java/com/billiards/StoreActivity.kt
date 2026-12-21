package com.billiards

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.*
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*
import java.util.concurrent.Executors

/** فروشگاه (خرید) و کمد من (انتخاب میز و چوب برای بازی). عکس‌ها با کد ساخته می‌شوند و ثابت‌اند. */
class StoreActivity : Activity() {
    private lateinit var col: LinearLayout
    private var inv = false
    private var tab = 0
    companion object {
        private val cache = HashMap<String, Bitmap>()
        private val exec = Executors.newFixedThreadPool(2)
    }

    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        Ui.fullscreen(this)
        inv = intent.getBooleanExtra("inv", false)
        tab = intent.getIntExtra("tab", if (inv) 0 else 1)
        val scroll = ScrollView(this)
        scroll.isFillViewport = true
        scroll.background = Ui.background()
        col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL
        col.layoutDirection = View.LAYOUT_DIRECTION_RTL
        col.setPadding(Ui.dp(this, 14), Ui.dp(this, 52), Ui.dp(this, 14), Ui.dp(this, 24))
        scroll.addView(col)
        setContentView(scroll)
        build()
    }

    override fun onResume() {
        super.onResume()
        if (::col.isInitialized) build()
    }

    private fun d(v: Int) = Ui.dp(this, v)

    private fun thumb(kind: String, id: String, big: Boolean): Bitmap {
        val key = "$kind$id$big"
        cache[key]?.let { return it }
        val b: Bitmap = if (kind == "tab") {
            TableArt.render(this, TableArt.styleOf(id), if (big) 0.36f else 0.17f)
        } else {
            val cue = CueArt.render(this, CueArt.styleOf(id))
            val w = if (big) 1000 else 560
            val hh = if (big) 360 else 200
            val out = Bitmap.createBitmap(w, hh, Bitmap.Config.ARGB_8888)
            val cv = Canvas(out)
            val pp = Paint(Paint.ANTI_ALIAS_FLAG); pp.isFilterBitmap = true
            cv.translate(w / 2f, hh / 2f)
            cv.rotate(-16f)
            val len = w * 0.96f
            val th = len * 0.075f
            cv.drawBitmap(cue, null, RectF(-len / 2, -th / 2, len / 2, th / 2), pp)
            out
        }
        cache[key] = b
        return b
    }

    private fun loadInto(iv: ImageView, kind: String, id: String, big: Boolean) {
        exec.execute {
            try {
                val b = thumb(kind, id, big)
                runOnUiThread { iv.setImageBitmap(b) }
            } catch (e: Throwable) { }
        }
    }

    private fun build() {
        col.removeAllViews()
        val prefs = getSharedPreferences("b", MODE_PRIVATE)
        col.addView(Ui.headerBlock(this, if (inv) "کمد من" else "فروشگاه", if (inv) "home" else "store"))
        val sub = TextView(this)
        sub.text = if (inv) "میز و چوبی را که می‌خواهی با آن بازی کنی انتخاب کن" else "سکه شما: ${Profile.wallet(prefs)}"
        sub.textSize = 16f
        sub.setTextColor(0xFFFFD54F.toInt())
        sub.gravity = Gravity.CENTER
        sub.setPadding(0, d(6), 0, d(10))
        col.addView(sub)

        val tabNames = if (inv) listOf("میزها", "چوب‌ها") else listOf("سکه", "میزها", "چوب‌ها")
        if (tab >= tabNames.size) tab = 0
        val tabs = LinearLayout(this)
        tabs.orientation = LinearLayout.HORIZONTAL
        for ((i, name) in tabNames.withIndex()) {
            val b = Ui.button(this, name,
                if (tab == i) 0xFF00B0FF.toInt() else 0xFF37474F.toInt(),
                if (tab == i) 0xFF2962FF.toInt() else 0xFF263238.toInt())
            b.setOnClickListener { tab = i; Sfx.play(Sfx.UI, 0.6f, 1f); build() }
            tabs.addView(b, LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(d(4), 0, d(4), 0) })
        }
        col.addView(tabs)
        val other = Ui.button(this, if (inv) "🛒  رفتن به فروشگاه" else "🎒  رفتن به کمد من", 0xFF546E7A.toInt(), 0xFF263238.toInt())
        other.textSize = 14f
        other.setOnClickListener {
            val i = Intent(this, StoreActivity::class.java)
            if (!inv) i.putExtra("inv", true)
            Ui.go(this, i); finish()
        }
        col.addView(other, LinearLayout.LayoutParams(-1, -2).apply { topMargin = d(8) })

        val kindName = tabNames[tab]
        if (kindName == "سکه") { coinPacks(prefs); addBack(); return }
        val kind = if (kindName == "میزها") "tab" else "cue"
        val items = if (kind == "tab") Profile.tables else Profile.cues
        val shown = if (inv) items.filter { Profile.owned(prefs, it.id) } else items
        val cur = prefs.getString(kind, items[0].id)
        var row: LinearLayout? = null
        for ((n, item) in shown.withIndex()) {
            if (n % 2 == 0) {
                row = LinearLayout(this)
                row.orientation = LinearLayout.HORIZONTAL
                col.addView(row, LinearLayout.LayoutParams(-1, -2).apply { topMargin = d(10) })
            }
            row!!.addView(card(item, kind, cur, prefs), LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(d(5), 0, d(5), 0) })
        }
        if (shown.size % 2 == 1) row!!.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))
        addBack()
    }

    private fun addBack() {
        val back = Ui.button(this, "بازگشت", 0xFF546E7A.toInt(), 0xFF263238.toInt())
        back.setOnClickListener { finish() }
        col.addView(back, LinearLayout.LayoutParams(-1, -2).apply { topMargin = d(18) })
    }

    private fun coinPacks(prefs: android.content.SharedPreferences) {
        val note = TextView(this)
        note.text = "🎉 پیشنهاد ویژه: همه بسته‌های سکه فعلاً رایگان است!"
        note.textSize = 15f
        note.setTextColor(0xFF69F0AE.toInt())
        note.gravity = Gravity.CENTER
        note.setPadding(0, d(8), 0, d(4))
        col.addView(note)
        val packs = listOf(100 to "بسته شروع", 300 to "بسته نقره‌ای", 1000 to "بسته طلایی", 3000 to "بسته الماس")
        for (pk in packs) {
            val row = LinearLayout(this)
            row.orientation = LinearLayout.HORIZONTAL
            row.gravity = Gravity.CENTER_VERTICAL
            row.setPadding(d(14), d(12), d(14), d(12))
            row.background = Ui.glass(this, 20, 0xFFFFC107.toInt())
            val icon = ImageView(this); icon.setImageBitmap(Assets.get(this, "coin"))
            row.addView(icon, LinearLayout.LayoutParams(d(56), d(56)))
            val tv = TextView(this)
            tv.text = "${pk.first} سکه\n${pk.second}   •   قیمت: رایگان"
            tv.setTextColor(Color.WHITE); tv.textSize = 15f
            tv.setPadding(d(12), 0, d(12), 0)
            row.addView(tv, LinearLayout.LayoutParams(0, -2, 1f))
            val b = Ui.button(this, "دریافت رایگان", 0xFF00E676.toInt(), 0xFF00A152.toInt())
            b.textSize = 14f
            b.setOnClickListener {
                prefs.edit().putInt("wallet", Profile.wallet(prefs) + pk.first).apply()
                Sfx.play(Sfx.WIN, 0.5f, 1.2f)
                Toast.makeText(this, "${pk.first} سکه به حساب تو اضافه شد", Toast.LENGTH_SHORT).show()
                build()
            }
            row.addView(b)
            col.addView(row, LinearLayout.LayoutParams(-1, -2).apply { topMargin = d(10) })
        }
    }

    private fun card(item: Profile.Item, kind: String, cur: String?, prefs: android.content.SharedPreferences): LinearLayout {
        val card = LinearLayout(this)
        card.orientation = LinearLayout.VERTICAL
        card.gravity = Gravity.CENTER_HORIZONTAL
        card.setPadding(d(8), d(8), d(8), d(10))
        card.background = Ui.glass(this, 18, if (item.id == cur) 0xFF00E676.toInt() else 0x6640C4FF)
        val iv = ImageView(this)
        iv.scaleType = ImageView.ScaleType.FIT_CENTER
        card.addView(iv, LinearLayout.LayoutParams(-1, d(if (kind == "tab") 100 else 84)))
        loadInto(iv, kind, item.id, false)
        val tv = TextView(this)
        tv.text = item.name
        tv.setTextColor(Color.WHITE)
        tv.textSize = 14f
        tv.gravity = Gravity.CENTER
        tv.setPadding(0, d(6), 0, d(2))
        card.addView(tv)
        val owned = Profile.owned(prefs, item.id)
        val label = when {
            item.id == cur -> "✓ انتخاب‌شده"
            owned -> "انتخاب"
            else -> "خرید  ${item.price} سکه"
        }
        val b = Ui.button(this, label,
            if (owned) 0xFF00C853.toInt() else 0xFFFFA000.toInt(),
            if (owned) 0xFF009624.toInt() else 0xFFE65100.toInt())
        b.textSize = 13f
        b.setPadding(d(8), d(6), d(8), d(6))
        b.isEnabled = item.id != cur
        b.setOnClickListener {
            val w = Profile.wallet(prefs)
            if (!owned) {
                if (w < item.price) { Toast.makeText(this, "سکه کافی نیست — از زبانه «سکه» رایگان بگیر", Toast.LENGTH_SHORT).show(); return@setOnClickListener }
                prefs.edit().putInt("wallet", w - item.price).putBoolean("own_" + item.id, true).apply()
                Sfx.play(Sfx.WIN, 0.5f, 1.3f)
            }
            prefs.edit().putString(kind, item.id).apply()
            build()
        }
        card.addView(b, LinearLayout.LayoutParams(-1, -2))
        card.setOnClickListener { detail(item, kind) }
        iv.setOnClickListener { detail(item, kind) }
        return card
    }

    /** پنجره جزئیات: عکس بزرگ ثابت + توضیح */
    private fun detail(item: Profile.Item, kind: String) {
        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        box.setPadding(d(14), d(10), d(14), d(6))
        val iv = ImageView(this)
        iv.scaleType = ImageView.ScaleType.FIT_CENTER
        box.addView(iv, LinearLayout.LayoutParams(-1, d(if (kind == "tab") 190 else 150)))
        loadInto(iv, kind, item.id, true)
        val tv = TextView(this)
        tv.text = item.tag
        tv.textSize = 15f
        tv.setPadding(0, d(8), 0, 0)
        box.addView(tv)
        AlertDialog.Builder(this).setTitle(item.name).setView(box).setPositiveButton("باشه", null).show()
    }
}
