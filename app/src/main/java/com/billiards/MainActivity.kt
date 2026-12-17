package com.billiards

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private lateinit var home: HomeView

    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        Ui.fullscreen(this)
        val prefs = getSharedPreferences("b", MODE_PRIVATE)
        Sfx.init(this)
        Assets.init(this)

        // ذخیره متن خطا برای نمایش در اجرای بعدی (اگر برنامه بسته شد)
        val old = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { t, e ->
            try { prefs.edit().putString("crash", Log.getStackTraceString(e)).commit() } catch (x: Exception) { }
            old?.uncaughtException(t, e)
        }

        home = HomeView(this, prefs, object : HomeView.Callbacks {
            override fun onRobot(level: Int) {
                settingsDialog("تنظیمات بازی با ربات", true) { Ui.go(this@MainActivity, Ui.gameIntent(this@MainActivity, 0, 0, prefs.getInt("level", 1))) }
            }
            override fun onBluetooth() {
                settingsDialog("تنظیمات بازی بلوتوثی", false) { Ui.go(this@MainActivity, Intent(this@MainActivity, ConnectActivity::class.java)) }
            }
            override fun onSoon(what: String) {
                Toast.makeText(this@MainActivity, "$what: به‌زودی", Toast.LENGTH_SHORT).show()
            }
            override fun onProfile() { Ui.go(this@MainActivity, Intent(this@MainActivity, ProfileActivity::class.java)) }
            override fun onStore() { Ui.go(this@MainActivity, Intent(this@MainActivity, StoreActivity::class.java)) }
            override fun onInventory() { Ui.go(this@MainActivity, Intent(this@MainActivity, StoreActivity::class.java).putExtra("inv", true)) }
            override fun onCoins() { Ui.go(this@MainActivity, Intent(this@MainActivity, StoreActivity::class.java).putExtra("tab", 0)) }
            override fun onSettings() { Ui.go(this@MainActivity, Intent(this@MainActivity, SettingsActivity::class.java)) }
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

    override fun onResume() {
        super.onResume()
        if (::home.isInitialized) home.invalidate()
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
        for ((i, label) in items.withIndex()) {
            val rb = RadioButton(this)
            rb.id = View.generateViewId()
            rb.text = label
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
        sp.setSelection(Math.max(0, owned.indexOfFirst { it.id == cur }))
        sp.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(a: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                prefs.edit().putString(key, owned[pos].id).apply()
            }
            override fun onNothingSelected(a: AdapterView<*>?) { }
        }
        parent.addView(sp)
    }

    private fun settingsDialog(title: String, withLevel: Boolean, go: () -> Unit) {
        val prefs = getSharedPreferences("b", MODE_PRIVATE)
        val col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL
        col.layoutDirection = View.LAYOUT_DIRECTION_RTL
        col.setPadding(48, 8, 48, 8)
        val times = intArrayOf(0, 5, 10, 15)
        if (withLevel) radioGroup(col, "سختی ربات", listOf("آسان", "متوسط", "حرفه‌ای"),
            (prefs.getInt("level", 1) - 1).coerceIn(0, 2)) { i -> prefs.edit().putInt("level", i + 1).apply() }
        pickSpinner(col, "میز بازی (از کمد من)", Profile.tables, "tab")
        pickSpinner(col, "چوب بیلیارد (از کمد من)", Profile.cues, "cue")
        radioGroup(col, "حالت بازی", listOf("ساده", "حرفه‌ای (چرخش توپ، انتخاب جیب توپ ۸، قوانین کامل)"),
            if (prefs.getBoolean("pro", true)) 1 else 0) { i -> prefs.edit().putBoolean("pro", i == 1).apply() }
        radioGroup(col, "زمان کل مسابقه", listOf("نامحدود", "۵ دقیقه", "۱۰ دقیقه", "۱۵ دقیقه"),
            Math.max(0, times.indexOf(prefs.getInt("matchMin", 0)))) { i -> prefs.edit().putInt("matchMin", times[i]).apply() }
        AlertDialog.Builder(this)
            .setTitle(title)
            .setView(col)
            .setPositiveButton("شروع") { _, _ -> go() }
            .setNegativeButton("لغو", null)
            .show()
    }
}
