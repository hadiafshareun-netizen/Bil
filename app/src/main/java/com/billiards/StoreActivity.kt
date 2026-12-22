package com.billiards

import android.app.Activity
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*

/** فروشگاه و کمد من با رابط شیشه‌ای؛ پیش‌نمایش زنده‌ی میز و چوب قبل از خرید. */
class StoreActivity : Activity() {
    private lateinit var col: LinearLayout
    private var inv = false
    private var tab = 0
    private var animIdx = 0

    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        Ui.fullscreen(this)
        Assets.init(this)
        inv = intent.getBooleanExtra("inv", false)
        tab = intent.getIntExtra("tab", if (inv) 0 else 1)
        val scroll = ScrollView(this)
        scroll.isFillViewport = true
        scroll.background = Glass.backdrop()
        col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL
        col.layoutDirection = View.LAYOUT_DIRECTION_RTL
        col.setPadding(d(14), d(52), d(14), d(24))
        scroll.addView(col)
        setContentView(scroll)
        build()
    }

    override fun onResume() {
        super.onResume()
        if (::col.isInitialized) build()
    }

    private fun d(v: Int) = Ui.dp(this, v)

    private fun rarity(price: Int): Pair<String, Int> = when {
        price <= 0 -> Pair("پایه", 0xFF78909C.toInt())
        price <= 90 -> Pair("معمولی", 0xFF29B6F6.toInt())
        price <= 140 -> Pair("کمیاب", 0xFF66BB6A.toInt())
        price <= 200 -> Pair("حماسی", 0xFFAB47BC.toInt())
        else -> Pair("افسانه‌ای", 0xFFFF7043.toInt())
    }

    private fun badge(text: String, color: Int): TextView {
        val b = TextView(this)
        b.text = text
        b.textSize = 10f
        b.setTextColor(Color.WHITE)
        b.typeface = Typeface.DEFAULT_BOLD
        b.setPadding(d(8), d(2), d(8), d(2))
        val g = GradientDrawable()
        g.cornerRadius = d(10).toFloat()
        g.setColor(color)
        g.setStroke(d(1), 0x88FFFFFF.toInt())
        b.background = g
        return b
    }

    private fun coinIcon(size: Int): ImageView {
        val iv = ImageView(this)
        iv.setImageBitmap(Assets.get(this, "coin"))
        iv.layoutParams = LinearLayout.LayoutParams(d(size), d(size))
        return iv
    }

    private fun build() {
        col.removeAllViews()
        animIdx = 0
        val prefs = getSharedPreferences("b", MODE_PRIVATE)
        col.addView(Ui.headerBlock(this, if (inv) "کمد من" else "فروشگاه", if (inv) "home" else "store"))

        if (inv) {
            val sub = TextView(this)
            sub.text = "میز و چوبی را که می‌خواهی با آن بازی کنی انتخاب کن"
            sub.textSize = 14f
            sub.setTextColor(0xFFB0C4E8.toInt())
            sub.gravity = Gravity.CENTER
            sub.setPadding(0, d(6), 0, d(8))
            col.addView(sub)
        } else {
            // کیف پول شیشه‌ای
            val wal = LinearLayout(this)
            wal.orientation = LinearLayout.HORIZONTAL
            wal.gravity = Gravity.CENTER
            wal.layoutDirection = View.LAYOUT_DIRECTION_RTL
            wal.background = Glass.panel(this, 24, 0x88FFD54F.toInt())
            wal.setPadding(d(16), d(8), d(16), d(8))
            wal.addView(coinIcon(34))
            val num = TextView(this)
            num.text = "${Profile.wallet(prefs)}"
            num.textSize = 24f
            num.setTextColor(0xFFFFD54F.toInt())
            num.typeface = Typeface.DEFAULT_BOLD
            num.setPadding(d(10), 0, d(6), 0)
            wal.addView(num)
            val lab = TextView(this)
            lab.text = "سکه‌ی شما"
            lab.textSize = 13f
            lab.setTextColor(0xFFD0DAF0.toInt())
            wal.addView(lab)
            col.addView(wal, LinearLayout.LayoutParams(-2, -2).apply { gravity = Gravity.CENTER_HORIZONTAL; topMargin = d(8); bottomMargin = d(10) })
        }

        val tabNames = if (inv) listOf("میزها", "چوب‌ها") else listOf("سکه", "میزها", "چوب‌ها")
        if (tab >= tabNames.size) tab = 0
        col.addView(Glass.segmented(this, tabNames, tab) { i -> tab = i; build() })
        val other = Glass.button(this, if (inv) "🛒  رفتن به فروشگاه" else "🎒  رفتن به کمد من", Glass.BTN_GLASS, 14f)
        other.setOnClickListener {
            val i = Intent(this, StoreActivity::class.java)
            if (!inv) i.putExtra("inv", true)
            Ui.go(this, i); finish()
        }
        col.addView(other, LinearLayout.LayoutParams(-1, -2).apply { topMargin = d(10) })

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
                row.layoutDirection = View.LAYOUT_DIRECTION_RTL
                col.addView(row, LinearLayout.LayoutParams(-1, -2).apply { topMargin = d(12) })
            }
            row!!.addView(card(item, kind, cur, prefs), LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(d(5), 0, d(5), 0) })
        }
        if (shown.size % 2 == 1) row!!.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f).apply { setMargins(d(5), 0, d(5), 0) })
        addBack()
    }

    private fun addBack() {
        val back = Glass.button(this, "بازگشت", Glass.BTN_GLASS)
        back.setOnClickListener { finish() }
        col.addView(back, LinearLayout.LayoutParams(-1, -2).apply { topMargin = d(20) })
    }

    private fun coinPacks(prefs: SharedPreferences) {
        val note = TextView(this)
        note.text = "🎉 پیشنهاد ویژه: همه بسته‌های سکه فعلاً رایگان است!"
        note.textSize = 14f
        note.setTextColor(0xFF69F0AE.toInt())
        note.gravity = Gravity.CENTER
        note.setPadding(0, d(12), 0, d(2))
        col.addView(note)
        val packs = listOf(100 to "بسته شروع", 300 to "بسته نقره‌ای", 1000 to "بسته طلایی", 3000 to "بسته الماس")
        for (pk in packs) {
            val row = LinearLayout(this)
            row.orientation = LinearLayout.HORIZONTAL
            row.layoutDirection = View.LAYOUT_DIRECTION_RTL
            row.gravity = Gravity.CENTER_VERTICAL
            row.setPadding(d(14), d(12), d(14), d(12))
            row.background = Glass.panel(this, 26, 0x99FFC107.toInt())
            val icon = coinIcon(52)
            row.addView(icon)
            val tv = TextView(this)
            tv.text = "${pk.first} سکه\n${pk.second}   •   رایگان"
            tv.setTextColor(Color.WHITE); tv.textSize = 15f
            tv.setPadding(d(12), 0, d(12), 0)
            row.addView(tv, LinearLayout.LayoutParams(0, -2, 1f))
            val b = Glass.button(this, "دریافت", Glass.BTN_GREEN, 14f)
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

    private fun card(item: Profile.Item, kind: String, cur: String?, prefs: SharedPreferences): LinearLayout {
        val owned = Profile.owned(prefs, item.id)
        val equipped = item.id == cur
        val rar = rarity(item.price)
        val card = LinearLayout(this)
        card.orientation = LinearLayout.VERTICAL
        card.gravity = Gravity.CENTER_HORIZONTAL
        card.setPadding(d(8), d(8), d(8), d(10))
        card.background = Glass.panel(this, 24, if (equipped) 0xFF00E676.toInt() else 0x66FFFFFF)

        val top = FrameLayout(this)
        val glow = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(0x33000000, 0x66000000))
        glow.cornerRadius = d(18).toFloat()
        top.background = glow
        val iv = ImageView(this)
        iv.scaleType = ImageView.ScaleType.FIT_CENTER
        iv.setPadding(d(4), d(6), d(4), d(6))
        top.addView(iv, FrameLayout.LayoutParams(-1, -1))
        Thumbs.load(iv, kind, item.id, false)
        top.addView(badge(rar.first, rar.second), FrameLayout.LayoutParams(-2, -2, Gravity.TOP or Gravity.START).apply { setMargins(d(6), d(6), d(6), 0) })
        if (equipped) top.addView(badge("✓ فعال", 0xFF00A152.toInt()), FrameLayout.LayoutParams(-2, -2, Gravity.TOP or Gravity.END).apply { setMargins(d(6), d(6), d(6), 0) })
        card.addView(top, LinearLayout.LayoutParams(-1, d(if (kind == "tab") 96 else 84)))

        val tv = TextView(this)
        tv.text = item.name
        tv.setTextColor(Color.WHITE)
        tv.textSize = 14f
        tv.typeface = Typeface.DEFAULT_BOLD
        tv.gravity = Gravity.CENTER
        tv.setPadding(0, d(8), 0, d(2))
        card.addView(tv)

        val priceRow = LinearLayout(this)
        priceRow.orientation = LinearLayout.HORIZONTAL
        priceRow.gravity = Gravity.CENTER
        priceRow.layoutDirection = View.LAYOUT_DIRECTION_RTL
        if (owned) {
            val o = TextView(this); o.text = if (item.price == 0) "رایگان" else "✓ مالک هستی"; o.textSize = 12f
            o.setTextColor(0xFF69F0AE.toInt()); priceRow.addView(o)
        } else {
            priceRow.addView(coinIcon(18))
            val pr = TextView(this); pr.text = " ${item.price}"; pr.textSize = 14f
            pr.setTextColor(0xFFFFD54F.toInt()); pr.typeface = Typeface.DEFAULT_BOLD; priceRow.addView(pr)
        }
        card.addView(priceRow, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = d(6) })

        val label = when {
            equipped -> "✓ فعال"
            owned -> "انتخاب"
            else -> "👁  مشاهده و خرید"
        }
        val b = Glass.button(this, label, if (equipped) Glass.BTN_GLASS else if (owned) Glass.BTN_GREEN else Glass.BTN_GOLD, 13f)
        b.setPadding(d(6), d(8), d(6), d(8))
        b.alpha = if (equipped) 0.7f else 1f
        b.setOnClickListener {
            if (equipped) return@setOnClickListener
            if (owned) {
                prefs.edit().putString(kind, item.id).apply()
                Sfx.play(Sfx.UI, 0.6f, 1.1f)
                build()
            } else preview(item, kind)
        }
        card.addView(b, LinearLayout.LayoutParams(-1, -2))
        val open = View.OnClickListener { preview(item, kind) }
        top.setOnClickListener(open)
        iv.setOnClickListener(open)
        Glass.press(card)

        // ورود آرام کارت‌ها
        card.alpha = 0f
        card.translationY = d(26).toFloat()
        card.animate().alpha(1f).translationY(0f).setStartDelay((animIdx++ * 45L).coerceAtMost(500L)).setDuration(280).start()
        return card
    }

    /** پیش‌نمایش زنده قبل از خرید: میز یا چوب روی میز/چوب فعلی بازیکن دیده می‌شود. */
    private fun preview(item: Profile.Item, kind: String) {
        val prefs = getSharedPreferences("b", MODE_PRIVATE)
        val owned = Profile.owned(prefs, item.id)
        val equipped = prefs.getString(kind, if (kind == "tab") "tbl0" else "cue0") == item.id
        val rar = rarity(item.price)
        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        box.layoutDirection = View.LAYOUT_DIRECTION_RTL
        val ts = if (kind == "tab") TableArt.styleOf(item.id) else Profile.equippedTable(prefs)
        val cs = if (kind == "tab") Profile.equippedCue(prefs) else CueArt.styleOf(item.id)
        if (kind == "cue") {
            // نمای بزرگ و شفاف چوب
            val bigFrame = FrameLayout(this)
            val bg2 = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(0x55223366, 0x88000000.toInt()))
            bg2.cornerRadius = d(22).toFloat()
            bg2.setStroke(d(1), 0x55FFFFFF)
            bigFrame.background = bg2
            val big = ImageView(this)
            big.scaleType = ImageView.ScaleType.FIT_CENTER
            big.setPadding(d(4), d(4), d(4), d(4))
            bigFrame.addView(big, FrameLayout.LayoutParams(-1, -1))
            Thumbs.load(big, "cue", item.id, true)
            bigFrame.addView(badge(rar.first, rar.second), FrameLayout.LayoutParams(-2, -2, Gravity.TOP or Gravity.START).apply { setMargins(d(12), d(12), 0, 0) })
            box.addView(bigFrame, LinearLayout.LayoutParams(-1, d(190)).apply { bottomMargin = d(8) })
        }
        val frame = FrameLayout(this)
        val fg = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(0x44000000, 0x77000000))
        fg.cornerRadius = d(22).toFloat()
        fg.setStroke(d(1), 0x55FFFFFF)
        frame.background = fg
        frame.setPadding(d(6), d(6), d(6), d(6))
        frame.addView(PreviewView(this, ts, cs), FrameLayout.LayoutParams(-1, -2))
        if (kind != "cue") frame.addView(badge(rar.first, rar.second), FrameLayout.LayoutParams(-2, -2, Gravity.TOP or Gravity.START).apply { setMargins(d(12), d(12), 0, 0) })
        box.addView(frame, LinearLayout.LayoutParams(-1, -2))

        val note = TextView(this)
        note.text = if (kind == "tab") "پیش‌نمایش زنده با چوب فعلی تو" else "پیش‌نمایش زنده روی میز فعلی تو"
        note.textSize = 11f
        note.setTextColor(0xFF8FA3C8.toInt())
        note.gravity = Gravity.CENTER
        note.setPadding(0, d(6), 0, d(2))
        box.addView(note)

        val tag = TextView(this)
        tag.text = item.tag
        tag.textSize = 14f
        tag.setTextColor(0xFFE0E8FA.toInt())
        tag.gravity = Gravity.CENTER
        tag.setPadding(d(4), d(6), d(4), d(4))
        box.addView(tag)

        val st = TextView(this)
        st.textSize = 14f
        st.gravity = Gravity.CENTER
        st.setPadding(0, d(4), 0, d(2))
        val w = Profile.wallet(prefs)
        when {
            equipped -> { st.text = "✓ این مورد الان فعال است"; st.setTextColor(0xFF69F0AE.toInt()) }
            owned -> { st.text = "✓ مالک آن هستی"; st.setTextColor(0xFF69F0AE.toInt()) }
            w >= item.price -> { st.text = "قیمت: ${item.price} سکه   •   موجودی تو: $w"; st.setTextColor(0xFFFFD54F.toInt()) }
            else -> { st.text = "قیمت: ${item.price} سکه   •   موجودی تو: $w (کم است — از زبانه «سکه» رایگان بگیر)"; st.setTextColor(0xFFFF8A80.toInt()) }
        }
        box.addView(st)

        val okText = when {
            equipped -> null
            owned -> "انتخاب"
            else -> "خرید  ${item.price} سکه"
        }
        Glass.sheet(this, item.name, box, okText, {
            if (!owned) {
                val wl = Profile.wallet(prefs)
                if (wl < item.price) {
                    Toast.makeText(this, "سکه کافی نیست — از زبانه «سکه» رایگان بگیر", Toast.LENGTH_SHORT).show()
                    return@sheet
                }
                prefs.edit().putInt("wallet", wl - item.price).putBoolean("own_" + item.id, true).apply()
                Sfx.play(Sfx.WIN, 0.5f, 1.3f)
            }
            prefs.edit().putString(kind, item.id).apply()
            build()
        }, if (okText == null) "بستن" else "بعداً")
    }
}
