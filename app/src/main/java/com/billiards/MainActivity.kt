package com.billiards

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.InputFilter
import android.view.Gravity
import android.view.View
import android.widget.*

class MainActivity : Activity() {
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
        col.gravity = Gravity.CENTER
        col.setPadding(d(24), d(12), d(24), d(12))
        scroll.addView(col, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT))

        // توپ‌های تزئینی
        val dots = LinearLayout(this)
        dots.orientation = LinearLayout.HORIZONTAL
        dots.gravity = Gravity.CENTER
        val cs = intArrayOf(0xFFFFC107.toInt(), 0xFF1E5BD6.toInt(), 0xFFE53935.toInt(), 0xFF7B1FA2.toInt(),
            0xFFFF6F00.toInt(), 0xFF1B8E3E.toInt(), 0xFF8B1A1A.toInt(), 0xFF151515.toInt())
        for (cc in cs) {
            val v = View(this)
            val g = GradientDrawable()
            g.shape = GradientDrawable.OVAL
            g.setColor(cc)
            g.setStroke(d(2), 0x66FFFFFF)
            v.background = g
            val lp = LinearLayout.LayoutParams(d(26), d(26))
            lp.setMargins(d(5), 0, d(5), 0)
            dots.addView(v, lp)
        }
        col.addView(dots)

        val title = TextView(this)
        title.text = "بیلیارد"
        title.textSize = 54f
        title.setTextColor(Color.WHITE)
        title.typeface = Typeface.DEFAULT_BOLD
        title.gravity = Gravity.CENTER
        title.setShadowLayer(18f, 0f, 4f, 0xFF00E5FF.toInt())
        col.addView(title)

        val ver = TextView(this)
        ver.text = "نسخه " + Ui.version(this)
        ver.setTextColor(0xAAFFFFFF.toInt())
        ver.gravity = Gravity.CENTER
        col.addView(ver)

        val name = EditText(this)
        name.hint = "نام شما"
        name.setText(prefs.getString("name", "بازیکن"))
        name.setTextColor(Color.WHITE)
        name.setHintTextColor(0x88FFFFFF.toInt())
        name.gravity = Gravity.CENTER
        name.filters = arrayOf(InputFilter.LengthFilter(14))
        val nb = GradientDrawable()
        nb.setColor(0x33FFFFFF)
        nb.cornerRadius = d(22).toFloat()
        name.background = nb
        val nlp = LinearLayout.LayoutParams(d(320), LinearLayout.LayoutParams.WRAP_CONTENT)
        nlp.topMargin = d(14)
        col.addView(name, nlp)

        fun saveName() {
            val n = name.text.toString().replace("|", " ").trim()
            prefs.edit().putString("name", if (n.isEmpty()) "بازیکن" else n).apply()
        }

        val robot = Ui.button(this, "🤖  بازی با ربات", 0xFF00B0FF.toInt(), 0xFF2962FF.toInt())
        robot.setOnClickListener {
            saveName()
            AlertDialog.Builder(this)
                .setTitle("سطح ربات")
                .setItems(arrayOf("آسان", "متوسط", "سخت")) { _, i ->
                    val it = Intent(this, GameActivity::class.java)
                    it.putExtra("mode", 0)
                    it.putExtra("level", i + 1)
                    it.putExtra("local", 0)
                    startActivity(it)
                }.show()
        }
        val bt = Ui.button(this, "📶  بازی بلوتوثی (دو گوشی)", 0xFF00E676.toInt(), 0xFF00A152.toInt())
        bt.setOnClickListener {
            saveName()
            startActivity(Intent(this, ConnectActivity::class.java))
        }
        for (b in arrayOf(robot, bt)) {
            val lp = LinearLayout.LayoutParams(d(320), LinearLayout.LayoutParams.WRAP_CONTENT)
            lp.topMargin = d(12)
            col.addView(b, lp)
        }
        setContentView(scroll)
    }
}
