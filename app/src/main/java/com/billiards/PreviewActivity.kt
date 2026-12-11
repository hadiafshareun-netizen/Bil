package com.billiards

import android.app.Activity
import android.content.Intent
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*

/** پیش‌نمایش فیلم‌گونه + خرید / انتخاب میز یا چوب */
class PreviewActivity : Activity() {
    private lateinit var item: Profile.Item
    private var isCue = false
    private lateinit var pv: PreviewView
    private lateinit var again: Button

    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        Ui.fullscreen(this)
        isCue = intent.getStringExtra("kind") == "cue"
        val id = intent.getStringExtra("id") ?: ""
        val list = if (isCue) Profile.cues else Profile.tables
        item = list.firstOrNull { it.id == id } ?: list[0]
        render()
    }

    private fun d(v: Int) = Ui.dp(this, v)

    private fun bitmapFor(): Bitmap {
        val img = item.img
        if (img != null) {
            val rid = resources.getIdentifier(img, "drawable", packageName)
            if (rid != 0) {
                val b = BitmapFactory.decodeResource(resources, rid)
                if (b != null) return b
            }
        }
        return if (isCue) proceduralCue() else proceduralTable()
    }

    private fun proceduralTable(): Bitmap {
        val w = 1300; val h = 850
        val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(b)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), 0xFF232A66.toInt(), 0xFF0B1030.toInt(), Shader.TileMode.CLAMP)
        c.drawRoundRect(0f, 0f, w.toFloat(), h.toFloat(), 60f, 60f, p)
        p.shader = RadialGradient(w / 2f, h / 2f, w * 0.6f, item.c1, item.c2, Shader.TileMode.CLAMP)
        c.drawRect(70f, 70f, w - 70f, h - 70f, p)
        p.shader = null; p.color = Color.BLACK
        for (x in floatArrayOf(70f, w / 2f, w - 70f)) for (y in floatArrayOf(70f, h - 70f)) c.drawCircle(x, y, 42f, p)
        return b
    }

    private fun proceduralCue(): Bitmap {
        val w = 70; val h = 1500
        val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(b)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val path = Path()
        path.moveTo(w / 2f - 9f, 0f); path.lineTo(w / 2f + 9f, 0f)
        path.lineTo(w.toFloat() - 4f, h.toFloat()); path.lineTo(4f, h.toFloat()); path.close()
        p.color = item.c1
        c.drawPath(path, p)
        p.color = item.c2
        c.drawRect(w / 2f - 9f, 0f, w / 2f + 9f, 36f, p)
        return b
    }

    private fun render() {
        val prefs = getSharedPreferences("b", MODE_PRIVATE)
        val key = if (isCue) "cue" else "tab"
        val owned = Profile.owned(prefs, item.id)
        val cur = prefs.getString(key, (if (isCue) Profile.cues else Profile.tables)[0].id)

        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.layoutDirection = View.LAYOUT_DIRECTION_RTL
        root.background = Ui.background()

        pv = PreviewView(this, bitmapFor(), isCue)
        root.addView(pv, LinearLayout.LayoutParams(-1, 0, 1f))

        val panel = LinearLayout(this)
        panel.orientation = LinearLayout.VERTICAL
        panel.setPadding(d(18), d(12), d(18), d(18))
        val gd = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(0xFF0B1235.toInt(), 0xFF050818.toInt()))
        panel.background = gd

        val name = TextView(this)
        name.text = item.name
        name.textSize = 24f
        name.setTextColor(Color.WHITE)
        name.typeface = Typeface.DEFAULT_BOLD
        panel.addView(name)

        val badge = TextView(this)
        val newItem = item.img != null
        badge.text = (if (newItem) "✨ جدید  •  " else "") + "قابل استفاده در بازی ساده و حرفه‌ای"
        badge.textSize = 13f
        badge.setTextColor(0xFFFFD54F.toInt())
        badge.setPadding(0, d(2), 0, d(4))
        panel.addView(badge)

        val tag = TextView(this)
        tag.text = Profile.tagOf(item.id)
        tag.textSize = 15f
        tag.setTextColor(0xFFB3E5FC.toInt())
        panel.addView(tag)

        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        again = Ui.button(this, "▶ پخش دوباره", 0xFF546E7A.toInt(), 0xFF263238.toInt())
        again.textSize = 14f
        again.setOnClickListener { pv.replay() }
        row.addView(again, LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(d(4), 0, d(4), 0) })

        val wallet = Profile.wallet(prefs)
        val label = when {
            item.id == cur -> "✓ انتخاب‌شده"
            owned -> "انتخاب برای بازی"
            wallet >= item.price -> "خرید  ${item.price} سکه"
            else -> "سکه کم است (${item.price}) — سکه رایگان بگیر"
        }
        val act = Ui.button(this, label,
            if (owned || wallet >= item.price) 0xFF00C853.toInt() else 0xFFFFA000.toInt(),
            if (owned || wallet >= item.price) 0xFF009624.toInt() else 0xFFE65100.toInt())
        act.textSize = 14f
        act.isEnabled = item.id != cur
        act.setOnClickListener {
            if (!owned && wallet < item.price) {
                startActivity(Intent(this, StoreActivity::class.java).putExtra("tab", 0))
                finish()
                return@setOnClickListener
            }
            if (!owned) prefs.edit().putInt("wallet", wallet - item.price).putBoolean("own_" + item.id, true).apply()
            prefs.edit().putString(key, item.id).apply()
            Toast.makeText(this, "«${item.name}» برای بازی انتخاب شد", Toast.LENGTH_SHORT).show()
            finish()
        }
        row.addView(act, LinearLayout.LayoutParams(0, -2, 1.6f).apply { setMargins(d(4), 0, d(4), 0) })
        panel.addView(row, LinearLayout.LayoutParams(-1, -2).apply { topMargin = d(12) })

        val back = Ui.button(this, "بازگشت", 0xFF37474F.toInt(), 0xFF1C262B.toInt())
        back.textSize = 14f
        back.setOnClickListener { finish() }
        panel.addView(back, LinearLayout.LayoutParams(-1, -2).apply { topMargin = d(8) })
        root.addView(panel, LinearLayout.LayoutParams(-1, -2))
        setContentView(root)
    }
}
