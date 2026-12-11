package com.billiards

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.text.InputFilter
import android.util.Log
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private lateinit var home: HomeView

    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        Ui.fullscreen(this)
        val prefs = getSharedPreferences("b", MODE_PRIVATE)

        // ذخیره متن خطا برای نمایش در اجرای بعدی (اگر برنامه بسته شد)
        val old = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { t, e ->
            try { prefs.edit().putString("crash", Log.getStackTraceString(e)).commit() } catch (x: Exception) { }
            old?.uncaughtException(t, e)
        }

        home = HomeView(this, prefs, object : HomeView.Callbacks {
            override fun onRobot(level: Int) {
                settingsDialog("تنظیمات بازی با ربات") {
                    startActivity(Ui.gameIntent(this@MainActivity, 0, 0, level))
                }
            }
            override fun onBluetooth() {
                settingsDialog("تنظیمات بازی بلوتوثی") {
                    startActivity(Intent(this@MainActivity, ConnectActivity::class.java))
                }
            }
            override fun onSoon(what: String) {
                Toast.makeText(this@MainActivity, "$what: به‌زودی", Toast.LENGTH_SHORT).show()
            }
            override fun onProfile() { askName() }
            override fun onStore() { startActivity(Intent(this@MainActivity, StoreActivity::class.java)) }
        })
        setContentView(home)

        val crash = prefs.getString("crash", null)
        if (crash != null) {
            prefs.edit().remove("crash").apply()
            AlertDialog.Builder(this)
                .setTitle("برنامه بار قبل بسته شد")
                .setMessage(crash.take(1800))
                .setPositiveButton("باشه", null)
                .show()
        }
    }

    private fun radioGroup(parent: LinearLayout, title: String, items: List<String>, sel: Int, onSel: (Int) -> Unit) {
        val tv = TextView(this)
        tv.text = title
        tv.textSize = 16f
        tv.setPadding(0, 24, 0, 8)
        parent.addView(tv)
        val rg = RadioGroup(this)
        rg.orientation = RadioGroup.VERTICAL
        val ids = ArrayList<Int>()
        for ((i, it) in items.withIndex()) {
            val rb = RadioButton(this)
            rb.id = View.generateViewId()
            rb.text = it
            rg.addView(rb)
            ids.add(rb.id)
            if (i == sel) rb.isChecked = true
        }
        rg.setOnCheckedChangeListener { _, id -> onSel(ids.indexOf(id)) }
        parent.addView(rg)
    }

    private fun settingsDialog(title: String, go: () -> Unit) {
        val prefs = getSharedPreferences("b", MODE_PRIVATE)
        val col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL
        col.layoutDirection = View.LAYOUT_DIRECTION_RTL
        col.setPadding(48, 8, 48, 8)
        val times = intArrayOf(0, 5, 10, 15)
        radioGroup(col, "حالت بازی", listOf("ساده", "حرفه‌ای (چرخش توپ، انتخاب جیب توپ ۸، قوانین کامل)"),
            if (prefs.getBoolean("pro", false)) 1 else 0) { i ->
            prefs.edit().putBoolean("pro", i == 1).apply()
        }
        radioGroup(col, "زمان کل مسابقه", listOf("نامحدود", "۵ دقیقه", "۱۰ دقیقه", "۱۵ دقیقه"),
            max(0, times.indexOf(prefs.getInt("matchMin", 0)))) { i ->
            prefs.edit().putInt("matchMin", times[i]).apply()
        }
        AlertDialog.Builder(this)
            .setTitle(title)
            .setView(col)
            .setPositiveButton("شروع") { _, _ -> go() }
            .setNegativeButton("لغو", null)
            .show()
    }

    private fun max(a: Int, b: Int) = if (a > b) a else b

    private fun askName() {
        val prefs = getSharedPreferences("b", MODE_PRIVATE)
        val et = EditText(this)
        et.setText(prefs.getString("name", "بازیکن"))
        et.filters = arrayOf(InputFilter.LengthFilter(14))
        val info = Profile.info(prefs)
        AlertDialog.Builder(this)
            .setTitle("نام بازیکن  •  سطح ${info.level}  (${info.cur}/${info.need} XP)")
            .setView(et)
            .setPositiveButton("ذخیره") { _, _ ->
                val n = et.text.toString().replace("|", " ").trim()
                prefs.edit().putString("name", if (n.isEmpty()) "بازیکن" else n).apply()
            }
            .setNegativeButton("لغو", null)
            .show()
    }
}
