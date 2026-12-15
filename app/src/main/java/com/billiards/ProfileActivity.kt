package com.billiards

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.InputFilter
import android.view.Gravity
import android.view.View
import android.widget.*

/** پروفایل: آواتار متحرک بزرگ، نام، سطح و تجربه، آمار و انتخاب آواتار از هشت شخصیت انیمیشنی. */
class ProfileActivity : Activity() {
    private lateinit var big: AvatarView
    private lateinit var name: EditText
    private val cells = ArrayList<LinearLayout>()

    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        Ui.fullscreen(this)
        Assets.init(this)
        val prefs = getSharedPreferences("b", MODE_PRIVATE)
        fun d(v: Int) = Ui.dp(this, v)
        val scroll = ScrollView(this)
        scroll.isFillViewport = true
        scroll.background = Ui.background()
        val col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL
        col.gravity = Gravity.CENTER_HORIZONTAL
        col.layoutDirection = View.LAYOUT_DIRECTION_RTL
        col.setPadding(d(18), d(54), d(18), d(26))
        scroll.addView(col)

        col.addView(Ui.headerBlock(this, "پروفایل", null))

        big = AvatarView(this, Profile.avatar(prefs), true)
        col.addView(big, LinearLayout.LayoutParams(d(210), d(210)).apply { topMargin = d(10) })
        val aname = TextView(this)
        aname.text = AvatarArt.NAMES[Profile.avatar(prefs)]
        aname.setTextColor(0xFF80D8FF.toInt()); aname.textSize = 15f
        col.addView(aname)

        // نام
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        name = EditText(this)
        name.setText(Profile.name(prefs))
        name.filters = arrayOf(InputFilter.LengthFilter(14))
        name.setTextColor(Color.WHITE); name.gravity = Gravity.CENTER
        name.background = Ui.glass(this, 24)
        val save = Ui.button(this, "ذخیره نام", 0xFF00E676.toInt(), 0xFF00A152.toInt())
        save.textSize = 14f
        save.setOnClickListener {
            val n = name.text.toString().replace("|", " ").trim()
            prefs.edit().putString("name", if (n.isEmpty()) "بازیکن" else n).apply()
            Sfx.play(Sfx.UI, 0.7f, 1f)
            Toast.makeText(this, "نام ذخیره شد", Toast.LENGTH_SHORT).show()
        }
        row.addView(name, LinearLayout.LayoutParams(0, d(52), 1f))
        row.addView(save, LinearLayout.LayoutParams(-2, d(52)).apply { marginStart = d(8) })
        col.addView(row, LinearLayout.LayoutParams(-1, -2).apply { topMargin = d(14) })

        // سطح
        val info = Profile.info(prefs)
        val lv = TextView(this)
        lv.text = "سطح ${info.level}   •   ${info.cur} / ${info.need} XP"
        lv.setTextColor(Color.WHITE); lv.textSize = 17f; lv.typeface = Typeface.DEFAULT_BOLD
        lv.setPadding(0, d(16), 0, d(6))
        col.addView(lv)
        val pb = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal)
        pb.max = info.need; pb.progress = info.cur
        pb.progressDrawable.setColorFilter(0xFF00E5FF.toInt(), android.graphics.PorterDuff.Mode.SRC_IN)
        col.addView(pb, LinearLayout.LayoutParams(-1, d(14)))

        // آمار
        val games = prefs.getInt("games", 0); val wins = prefs.getInt("wins", 0)
        val stats = listOf("بازی‌ها" to games.toString(), "برد" to wins.toString(), "باخت" to (games - wins).coerceAtLeast(0).toString(),
            "درصد برد" to (if (games > 0) "${wins * 100 / games}٪" else "—"), "جام‌ها" to prefs.getInt("trophies", 0).toString(), "سکه" to Profile.wallet(prefs).toString())
        val grid = LinearLayout(this); grid.orientation = LinearLayout.VERTICAL
        for (r in 0..1) {
            val line = LinearLayout(this); line.orientation = LinearLayout.HORIZONTAL
            for (cI in 0..2) {
                val st = stats[r * 3 + cI]
                val cell = LinearLayout(this); cell.orientation = LinearLayout.VERTICAL; cell.gravity = Gravity.CENTER
                cell.background = Ui.glass(this, 16)
                cell.setPadding(d(6), d(10), d(6), d(10))
                val v = TextView(this); v.text = st.second; v.textSize = 22f; v.setTextColor(0xFFFFD54F.toInt()); v.typeface = Typeface.DEFAULT_BOLD; v.gravity = Gravity.CENTER
                val k = TextView(this); k.text = st.first; k.textSize = 12f; k.setTextColor(0xFFB0BEC5.toInt()); k.gravity = Gravity.CENTER
                cell.addView(v); cell.addView(k)
                line.addView(cell, LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(d(4), d(4), d(4), d(4)) })
            }
            grid.addView(line)
        }
        col.addView(grid, LinearLayout.LayoutParams(-1, -2).apply { topMargin = d(14) })

        // انتخاب آواتار
        val h = TextView(this)
        h.text = "آواتار خودت را انتخاب کن"
        h.textSize = 18f; h.setTextColor(0xFF80D8FF.toInt()); h.typeface = Typeface.DEFAULT_BOLD
        h.setPadding(0, d(20), 0, d(8))
        col.addView(h)
        val pick = Profile.avatar(prefs)
        var line: LinearLayout? = null
        for (i in 0 until AvatarArt.COUNT) {
            if (i % 4 == 0) {
                line = LinearLayout(this); line.orientation = LinearLayout.HORIZONTAL
                col.addView(line, LinearLayout.LayoutParams(-1, -2))
            }
            val cell = LinearLayout(this)
            cell.orientation = LinearLayout.VERTICAL
            cell.gravity = Gravity.CENTER
            cell.setPadding(d(4), d(4), d(4), d(4))
            val av = AvatarView(this, i)
            cell.addView(av, LinearLayout.LayoutParams(d(72), d(72)))
            val nm = TextView(this); nm.text = AvatarArt.NAMES[i]; nm.textSize = 11f; nm.setTextColor(Color.WHITE); nm.gravity = Gravity.CENTER
            cell.addView(nm)
            style(cell, i == pick)
            cell.setOnClickListener {
                prefs.edit().putInt("avatar", i).apply()
                big.avatar = i; aname.text = AvatarArt.NAMES[i]
                for ((j, cc) in cells.withIndex()) style(cc, j == i)
                Sfx.play(Sfx.UI, 0.7f, 1.2f)
            }
            cells.add(cell)
            line!!.addView(cell, LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(d(3), d(3), d(3), d(3)) })
        }

        val inv = Ui.button(this, "🎒  کمد من (میز و چوب‌هایم)", 0xFF00B0FF.toInt(), 0xFF2962FF.toInt())
        inv.setOnClickListener { Ui.go(this, android.content.Intent(this, StoreActivity::class.java).putExtra("inv", true)) }
        col.addView(inv, LinearLayout.LayoutParams(-1, -2).apply { topMargin = d(20) })
        val back = Ui.button(this, "بازگشت", 0xFF546E7A.toInt(), 0xFF263238.toInt())
        back.setOnClickListener { finish() }
        col.addView(back, LinearLayout.LayoutParams(-1, -2).apply { topMargin = d(20) })
        setContentView(scroll)
    }

    private fun style(cell: LinearLayout, sel: Boolean) {
        cell.background = Ui.glass(this, 16, if (sel) 0xFF00E676.toInt() else 0x3340C4FF)
    }
}
