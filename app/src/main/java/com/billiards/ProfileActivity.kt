package com.billiards

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.InputFilter
import android.view.Gravity
import android.view.View
import android.widget.*

/** پروفایل با رابط شیشه‌ای: آواتار بزرگ + عکس از گالری، نام، سطح و تجربه، آمار و انتخاب آواتار. */
class ProfileActivity : Activity() {
    private lateinit var big: AvatarView
    private lateinit var aname: TextView
    private lateinit var name: EditText
    private val cells = ArrayList<Pair<Int, LinearLayout>>()
    private val REQ_PHOTO = 77

    private fun d(v: Int) = Ui.dp(this, v)

    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        Ui.fullscreen(this)
        Assets.init(this)
        val prefs = getSharedPreferences("b", MODE_PRIVATE)
        val scroll = ScrollView(this)
        scroll.isFillViewport = true
        scroll.background = Glass.backdrop()
        val col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL
        col.gravity = Gravity.CENTER_HORIZONTAL
        col.layoutDirection = View.LAYOUT_DIRECTION_RTL
        col.setPadding(d(16), d(54), d(16), d(26))
        scroll.addView(col)

        col.addView(Ui.headerBlock(this, "پروفایل", null))

        // ---------- کارت اصلی: آواتار + نام + سطح
        val hero = LinearLayout(this)
        hero.orientation = LinearLayout.VERTICAL
        hero.gravity = Gravity.CENTER_HORIZONTAL
        hero.background = Glass.panel(this, 30)
        hero.setPadding(d(16), d(18), d(16), d(18))

        val cur = Profile.avatar(prefs)
        val avBox = FrameLayout(this)
        big = AvatarView(this, cur, true)
        avBox.addView(big, FrameLayout.LayoutParams(d(190), d(190), Gravity.CENTER))
        val cam = TextView(this)
        cam.text = "📷"
        cam.textSize = 20f
        cam.gravity = Gravity.CENTER
        val cg = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(0xFF4FC3F7.toInt(), 0xFF3D5AFE.toInt()))
        cg.shape = GradientDrawable.OVAL
        cg.setStroke(d(2), 0xCCFFFFFF.toInt())
        cam.background = cg
        cam.setOnClickListener { pickPhoto() }
        Glass.press(cam)
        avBox.addView(cam, FrameLayout.LayoutParams(d(48), d(48), Gravity.BOTTOM or Gravity.END).apply { setMargins(d(6), d(6), d(6), d(6)) })
        hero.addView(avBox, LinearLayout.LayoutParams(d(210), d(200)))

        aname = TextView(this)
        aname.text = avatarName(cur)
        aname.setTextColor(0xFF80D8FF.toInt()); aname.textSize = 14f
        hero.addView(aname)

        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.layoutDirection = View.LAYOUT_DIRECTION_RTL
        name = EditText(this)
        name.setText(Profile.name(prefs))
        name.filters = arrayOf(InputFilter.LengthFilter(14))
        name.setTextColor(Color.WHITE); name.gravity = Gravity.CENTER
        name.textSize = 16f
        val ng = GradientDrawable()
        ng.cornerRadius = d(22).toFloat(); ng.setColor(0x33000000); ng.setStroke(d(1), 0x44FFFFFF)
        name.background = ng
        val save = Glass.button(this, "ذخیره", Glass.BTN_GREEN, 14f)
        save.setOnClickListener {
            val n = name.text.toString().replace("|", " ").trim()
            prefs.edit().putString("name", if (n.isEmpty()) "بازیکن" else n).apply()
            Sfx.play(Sfx.UI, 0.7f, 1f)
            Toast.makeText(this, "نام ذخیره شد", Toast.LENGTH_SHORT).show()
        }
        row.addView(name, LinearLayout.LayoutParams(0, d(48), 1f))
        row.addView(save, LinearLayout.LayoutParams(-2, d(48)).apply { marginStart = d(8) })
        hero.addView(row, LinearLayout.LayoutParams(-1, -2).apply { topMargin = d(12) })

        val info = Profile.info(prefs)
        val lv = TextView(this)
        lv.text = "سطح ${info.level}   •   ${info.cur} / ${info.need} XP"
        lv.setTextColor(Color.WHITE); lv.textSize = 15f; lv.typeface = Typeface.DEFAULT_BOLD
        lv.setPadding(0, d(14), 0, d(6))
        hero.addView(lv)
        hero.addView(Glass.Bar(this, info.cur.toFloat() / info.need.toFloat()), LinearLayout.LayoutParams(-1, d(14)))
        col.addView(hero, LinearLayout.LayoutParams(-1, -2).apply { topMargin = d(10) })

        // ---------- دکمه‌های عکس
        val photoRow = LinearLayout(this)
        photoRow.orientation = LinearLayout.HORIZONTAL
        photoRow.layoutDirection = View.LAYOUT_DIRECTION_RTL
        val addPhoto = Glass.button(this, "📷  افزودن عکس از گالری", Glass.BTN_BLUE, 14f)
        addPhoto.setOnClickListener { pickPhoto() }
        photoRow.addView(addPhoto, LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(d(3), 0, d(3), 0) })
        if (AvatarArt.photo != null) {
            val rm = Glass.button(this, "حذف عکس", Glass.BTN_GLASS, 14f)
            rm.setOnClickListener {
                java.io.File(filesDir, "profile_photo.png").delete()
                AvatarArt.photo = null
                prefs.edit().putInt("avatar", 0).apply()
                recreate()
            }
            photoRow.addView(rm, LinearLayout.LayoutParams(-2, -2).apply { setMargins(d(3), 0, d(3), 0) })
        }
        col.addView(photoRow, LinearLayout.LayoutParams(-1, -2).apply { topMargin = d(12) })

        // ---------- آمار
        val games = prefs.getInt("games", 0); val wins = prefs.getInt("wins", 0)
        val stats = listOf(
            Triple("🎮", "بازی‌ها", games.toString()),
            Triple("🏆", "برد", wins.toString()),
            Triple("💔", "باخت", (games - wins).coerceAtLeast(0).toString()),
            Triple("📈", "درصد برد", if (games > 0) "${wins * 100 / games}٪" else "—"),
            Triple("🥇", "جام‌ها", prefs.getInt("trophies", 0).toString()),
            Triple("🪙", "سکه", Profile.wallet(prefs).toString())
        )
        val grid = LinearLayout(this); grid.orientation = LinearLayout.VERTICAL
        for (r in 0..1) {
            val line = LinearLayout(this); line.orientation = LinearLayout.HORIZONTAL
            line.layoutDirection = View.LAYOUT_DIRECTION_RTL
            for (cI in 0..2) {
                val st = stats[r * 3 + cI]
                val cell = LinearLayout(this); cell.orientation = LinearLayout.VERTICAL; cell.gravity = Gravity.CENTER
                cell.background = Glass.panel(this, 20)
                cell.setPadding(d(6), d(10), d(6), d(10))
                val ic = TextView(this); ic.text = st.first; ic.textSize = 18f; ic.gravity = Gravity.CENTER
                val v = TextView(this); v.text = st.third; v.textSize = 20f; v.setTextColor(0xFFFFD54F.toInt()); v.typeface = Typeface.DEFAULT_BOLD; v.gravity = Gravity.CENTER
                val k = TextView(this); k.text = st.second; k.textSize = 11f; k.setTextColor(0xFFB0BEC5.toInt()); k.gravity = Gravity.CENTER
                cell.addView(ic); cell.addView(v); cell.addView(k)
                line.addView(cell, LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(d(4), d(4), d(4), d(4)) })
            }
            grid.addView(line)
        }
        col.addView(grid, LinearLayout.LayoutParams(-1, -2).apply { topMargin = d(10) })

        val del = Glass.button(this, "🧹  حذف یک باخت  •  ${Profile.LOSS_PRICE} سکه  •  +${Profile.LOSS_CUPS} جام", Glass.BTN_GOLD, 14f)
        del.setOnClickListener {
            val ok = Profile.removeLoss(prefs)
            val msg = if (ok) "یک باخت حذف شد و ${Profile.LOSS_CUPS} جام گرفتی" else if (Profile.losses(prefs) == 0) "باختی برای حذف نداری" else "سکه کافی نیست"
            android.widget.Toast.makeText(this, msg, android.widget.Toast.LENGTH_SHORT).show()
            if (ok) { Account.sync(prefs); recreate() }
        }
        col.addView(del, LinearLayout.LayoutParams(-1, -2).apply { topMargin = d(10) })

        // ---------- انتخاب آواتار (خانه‌ی اول: عکس من)
        col.addView(Glass.title(this, "آواتار خودت را انتخاب کن", 15f), LinearLayout.LayoutParams(-1, -2))
        val ids = ArrayList<Int>()
        ids.add(Profile.CUSTOM)
        for (i in 0 until AvatarArt.COUNT) ids.add(i)
        var line: LinearLayout? = null
        for ((n, id) in ids.withIndex()) {
            if (n % 4 == 0) {
                line = LinearLayout(this); line.orientation = LinearLayout.HORIZONTAL
                line.layoutDirection = View.LAYOUT_DIRECTION_RTL
                col.addView(line, LinearLayout.LayoutParams(-1, -2))
            }
            val cell = LinearLayout(this)
            cell.orientation = LinearLayout.VERTICAL
            cell.gravity = Gravity.CENTER
            cell.setPadding(d(4), d(6), d(4), d(6))
            if (id == Profile.CUSTOM && AvatarArt.photo == null) {
                val plus = TextView(this)
                plus.text = "＋"; plus.textSize = 30f; plus.gravity = Gravity.CENTER
                plus.setTextColor(0xFF80D8FF.toInt())
                cell.addView(plus, LinearLayout.LayoutParams(d(66), d(66)))
            } else {
                cell.addView(AvatarView(this, id), LinearLayout.LayoutParams(d(66), d(66)))
            }
            val nm = TextView(this); nm.text = avatarName(id); nm.textSize = 10f; nm.setTextColor(Color.WHITE); nm.gravity = Gravity.CENTER
            nm.maxLines = 1
            cell.addView(nm)
            style(cell, id == cur)
            cell.setOnClickListener {
                if (id == Profile.CUSTOM && AvatarArt.photo == null) { pickPhoto(); return@setOnClickListener }
                prefs.edit().putInt("avatar", id).apply()
                big.avatar = id; aname.text = avatarName(id)
                for ((j, cc) in cells) style(cc, j == id)
                Sfx.play(Sfx.UI, 0.7f, 1.2f)
            }
            Glass.press(cell)
            cells.add(Pair(id, cell))
            line!!.addView(cell, LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(d(3), d(3), d(3), d(3)) })
        }
        val rest = (4 - ids.size % 4) % 4
        for (i in 0 until rest) line!!.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f).apply { setMargins(d(3), d(3), d(3), d(3)) })

        val inv = Glass.button(this, "🎒  کمد من (میز و چوب‌هایم)", Glass.BTN_BLUE)
        inv.setOnClickListener { Ui.go(this, Intent(this, StoreActivity::class.java).putExtra("inv", true)) }
        col.addView(inv, LinearLayout.LayoutParams(-1, -2).apply { topMargin = d(18) })
        val back = Glass.button(this, "بازگشت", Glass.BTN_GLASS)
        back.setOnClickListener { finish() }
        col.addView(back, LinearLayout.LayoutParams(-1, -2).apply { topMargin = d(12) })
        setContentView(scroll)
        Ui.addNav(this)
    }

    private fun avatarName(id: Int) = if (id < 0) "عکس من" else AvatarArt.NAMES[id.coerceIn(0, AvatarArt.COUNT - 1)]

    private fun pickPhoto() {
        try {
            val it = Intent(Intent.ACTION_GET_CONTENT)
            it.type = "image/*"
            startActivityForResult(Intent.createChooser(it, "انتخاب عکس پروفایل"), REQ_PHOTO)
        } catch (e: Throwable) {
            Toast.makeText(this, "گالری پیدا نشد", Toast.LENGTH_SHORT).show()
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(req: Int, res: Int, data: Intent?) {
        super.onActivityResult(req, res, data)
        if (req == REQ_PHOTO && res == RESULT_OK && data?.data != null) {
            if (Profile.savePhoto(this, data.data!!)) {
                getSharedPreferences("b", MODE_PRIVATE).edit().putInt("avatar", Profile.CUSTOM).apply()
                Toast.makeText(this, "عکس پروفایل تنظیم شد", Toast.LENGTH_SHORT).show()
                recreate()
            } else Toast.makeText(this, "خواندن عکس ممکن نشد", Toast.LENGTH_SHORT).show()
        }
    }

    private fun style(cell: LinearLayout, sel: Boolean) {
        val g = Glass.panel(this, 18, 0x44FFFFFF)
        if (sel) g.setStroke(d(2), 0xFF00E676.toInt())
        cell.background = g
    }
}
