package com.billiards

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.text.InputFilter
import android.util.Log
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.Spinner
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
            override fun onCoins() {
                startActivity(Intent(this@MainActivity, StoreActivity::class.java).putExtra("tab", 0))
            }
            override fun onInventory() {
                startActivity(Intent(this@MainActivity, StoreActivity::class.java).putExtra("inv", true))
            }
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

    private fun pickSpinner(parent: LinearLayout, label: String, items: List<Profile.Item>, key: String) {
        val prefs = getSharedPreferences("b", MODE_PRIVATE)
        val owned = items.filter { Profile.owned(prefs, it.id) }
        val tv = TextView(this)
        tv.text = label
        tv.textSize = 16f
        tv.setPadding(0, 24, 0, 8)
        parent.addView(tv)
        val sp = Spinner(this)
        sp.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, owned.map { it.name })
        val cur = prefs.getString(key, items[0].id)
        sp.setSelection(max(0, owned.indexOfFirst { it.id == cur }))
        sp.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(a: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                prefs.edit().putString(key, owned[pos].id).apply()
            }
            override fun onNothingSelected(a: AdapterView<*>?) { }
        }
        parent.addView(sp)
    }

    private fun settingsDialog(title: String, go: () -> Unit) {
        val prefs = getSharedPreferences("b", MODE_PRIVATE)
        val col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL
        col.layoutDirection = View.LAYOUT_DIRECTION_RTL
        col.setPadding(48, 8, 48, 8)
        pickSpinner(col, "میز بازی (از کمد من)", Profile.tables, "tab")
        pickSpinner(col, "چوب بیلیارد (از کمد من)", Profile.cues, "cue")
        val times = intArrayOf(0, 5, 10, 15)
        radioGroup(col, "حالت بازی", listOf("ساده", "حرفه‌ای (چرخش توپ، انتخاب جیب توپ ۸، قوانین کامل)"),
            if (prefs.getBoolean("pro", true)) 1 else 0) { i ->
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
