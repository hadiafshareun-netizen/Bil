package com.billiards

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.text.InputFilter
import android.widget.EditText
import android.widget.Toast

class MainActivity : Activity() {
    private lateinit var home: HomeView

    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        Ui.fullscreen(this)
        val prefs = getSharedPreferences("b", MODE_PRIVATE)
        home = HomeView(this, prefs, object : HomeView.Callbacks {
            override fun onRobot(level: Int) {
                startActivity(Ui.gameIntent(this@MainActivity, 0, 0, level))
            }
            override fun onBluetooth() {
                startActivity(Intent(this@MainActivity, ConnectActivity::class.java))
            }
            override fun onSoon(what: String) {
                Toast.makeText(this@MainActivity, "$what: به‌زودی", Toast.LENGTH_SHORT).show()
            }
            override fun onProfile() { askName() }
        })
        setContentView(home)
    }

    private fun askName() {
        val prefs = getSharedPreferences("b", MODE_PRIVATE)
        val et = EditText(this)
        et.setText(prefs.getString("name", "بازیکن"))
        et.filters = arrayOf(InputFilter.LengthFilter(14))
        AlertDialog.Builder(this)
            .setTitle("نام بازیکن")
            .setView(et)
            .setPositiveButton("ذخیره") { _, _ ->
                val n = et.text.toString().replace("|", " ").trim()
                prefs.edit().putString("name", if (n.isEmpty()) "بازیکن" else n).apply()
            }
            .setNegativeButton("لغو", null)
            .show()
    }
}
