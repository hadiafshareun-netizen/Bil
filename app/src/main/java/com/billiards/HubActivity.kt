package com.billiards

import android.app.Activity
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*
import org.json.JSONObject

/** رتبه‌بندی، رویدادها و اعلان‌ها */
class HubActivity : Activity() {
    private lateinit var list: LinearLayout
    private val prefs by lazy { getSharedPreferences("b", MODE_PRIVATE) }
    private var request = 0

    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        Ui.fullscreen(this)
        val tab = intent.getStringExtra("tab") ?: "rank"
        val col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL
        col.layoutDirection = View.LAYOUT_DIRECTION_RTL
        col.setPadding(Ui.dp(this, 18), Ui.dp(this, 44), Ui.dp(this, 18), Ui.dp(this, 26))
        val scroll = ScrollView(this)
        scroll.background = Glass.backdrop()
        scroll.addView(col)
        setContentView(scroll)
        val title = when (tab) { "rank" -> "رتبه‌بندی"; "events" -> "رویدادها"; else -> "اعلان‌ها" }
        add(col, Ui.headerBlock(this, title, null))
        list = LinearLayout(this)
        list.orientation = LinearLayout.VERTICAL
        if (tab == "rank") {
            for ((key, name) in listOf("all" to "رتبه کلی", "month" to "رتبه ماهانه", "week" to "رتبه هفتگی")) {
                val b = Glass.button(this, name, Glass.BTN_BLUE, 15f)
                b.setOnClickListener { board(key) }
                add(col, b)
            }
            add(col, list)
            board("all")
        } else {
            add(col, list)
            news(tab)
        }
    }

    private fun add(parent: LinearLayout, v: View) {
        parent.addView(v, LinearLayout.LayoutParams(-1, -2).apply { topMargin = Ui.dp(this@HubActivity, 10) })
    }

    private fun line(text: String, color: Int = -1) {
        val t = TextView(this)
        t.text = text
        t.textSize = 16f
        t.gravity = Gravity.CENTER
        t.setTextColor(color)
        t.setPadding(Ui.dp(this, 12), Ui.dp(this, 12), Ui.dp(this, 12), Ui.dp(this, 12))
        t.setBackgroundColor(0x22FFFFFF)
        add(list, t)
    }

    private fun load(path: String, show: (JSONObject) -> Unit) {
        val id = ++request
        list.removeAllViews()
        line("در حال دریافت…")
        Online.call(path, null, null) { j, _ ->
            if (isDestroyed || id != request) return@call
            list.removeAllViews()
            if (j == null) line("دریافت نشد؛ اینترنت و VPN را بررسی کنید") else show(j)
        }
    }

    private fun board(period: String) {
        load("/board?period=$period&guest=${prefs.getString("guest", "")}") { j ->
            val rows = j.getJSONArray("rows")
            if (rows.length() == 0) line("هنوز بردی ثبت نشده است")
            for (i in 0 until rows.length()) {
                val r = rows.getJSONObject(i)
                line("${r.getInt("rank")}.  ${r.getString("name")}  —  ${r.getInt("wins")} برد", if (r.getBoolean("me")) 0xFFFFD54F.toInt() else -1)
            }
        }
    }

    private fun news(tab: String) {
        load("/news") { j ->
            if (tab == "events") {
                line("رویداد هفتگی (${j.optInt("weekLeft")} روز مانده)\n${j.optString("week").ifEmpty { "فعلاً رویدادی نیست" }}")
                line("رویداد ماهانه (${j.optInt("monthLeft")} روز مانده)\n${j.optString("month").ifEmpty { "فعلاً رویدادی نیست" }}")
            } else {
                val a = j.getJSONArray("news")
                if (a.length() == 0) line("اعلانی نیست")
                else prefs.edit().putLong("newsSeen", a.getJSONObject(0).getLong("t")).apply()
                for (i in 0 until a.length()) line(a.getJSONObject(i).getString("text"))
            }
        }
    }
}
