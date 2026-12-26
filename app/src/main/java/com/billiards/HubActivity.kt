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
        val title = when (tab) { "rank" -> "رتبه‌بندی"; "events" -> "رویدادها"; "friends" -> "دوستان"; else -> "اعلان‌ها" }
        add(col, Ui.headerBlock(this, title, null))
        list = LinearLayout(this)
        list.orientation = LinearLayout.VERTICAL
        if (tab == "rank" || tab == "friends") {
            val mine = TextView(this)
            mine.gravity = Gravity.CENTER
            mine.textSize = 17f
            mine.setTextColor(0xFFFFD54F.toInt())
            add(col, mine)
            myCode(mine)
        }
        when (tab) {
            "rank" -> { tabs(col); add(col, list); board("all") }
            "friends" -> { friendForm(col); add(col, list); friends() }
            else -> { add(col, list); news(tab) }
        }
    }

    private fun guest() = prefs.getString("guest", null)
        ?: java.util.UUID.randomUUID().toString().also { prefs.edit().putString("guest", it).apply() }

    private fun myCode(view: TextView) {
        view.text = "کد شما: ${prefs.getString("code", "…")}"
        val name = android.net.Uri.encode(Profile.name(prefs))
        Online.call("/me?guest=${guest()}&name=$name", null, null) { j, _ ->
            val code = j?.optString("code").orEmpty()
            if (code.isNotEmpty()) { prefs.edit().putString("code", code).apply(); view.text = "کد شما: $code" }
        }
    }

    /** نوار سه‌بخشی؛ امتیازها زیر آن نمایش داده می‌شوند */
    private fun tabs(col: LinearLayout) {
        val bar = LinearLayout(this)
        bar.setPadding(Ui.dp(this, 4), Ui.dp(this, 4), Ui.dp(this, 4), Ui.dp(this, 4))
        bar.background = pill(0x55000000)
        val items = listOf("all" to "کلی", "month" to "ماهانه", "week" to "هفتگی")
        val views = items.map { TextView(this) }
        fun select(n: Int) {
            views.forEachIndexed { k, v ->
                v.background = if (k == n) pill(0xFF3D6BFF.toInt()) else null
                v.setTextColor(if (k == n) -1 else 0x99FFFFFF.toInt())
            }
            board(items[n].first)
        }
        views.forEachIndexed { k, v ->
            v.text = items[k].second
            v.textSize = 15f
            v.gravity = Gravity.CENTER
            v.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 10))
            v.setOnClickListener { select(k) }
            bar.addView(v, LinearLayout.LayoutParams(0, -2, 1f))
        }
        add(col, bar)
        views[0].background = pill(0xFF3D6BFF.toInt())
        for (k in 1..2) views[k].setTextColor(0x99FFFFFF.toInt())
        views[0].setTextColor(-1)
    }

    private fun pill(color: Int) = android.graphics.drawable.GradientDrawable().apply {
        setColor(color); cornerRadius = Ui.dp(this@HubActivity, 24).toFloat()
    }

    private fun friendForm(col: LinearLayout) {
        val input = EditText(this)
        input.hint = "کد دوست (۶ رقم انگلیسی)"
        input.inputType = android.text.InputType.TYPE_CLASS_NUMBER
        input.setTextColor(-1)
        input.setHintTextColor(0x99FFFFFF.toInt())
        add(col, input)
        val b = Glass.button(this, "افزودن دوست", Glass.BTN_GREEN, 15f)
        b.setOnClickListener {
            val code = input.text.toString().filter { it in '0'..'9' }
            if (code.length != 6 || code == prefs.getString("code", "")) toast("کد معتبر نیست")
            else Online.call("/find?code=$code", null, null) { j, status ->
                if (j == null) toast(if (status == 404) "بازیکنی با این کد نیست" else "اتصال برقرار نشد")
                else {
                    val set = saved().filterNot { it.startsWith("$code|") }.toMutableSet()
                    set.add("$code|${j.optString("name")}")
                    prefs.edit().putStringSet("friends", set).apply()
                    input.setText("")
                    if (!isDestroyed) friends()
                }
            }
        }
        add(col, b)
    }

    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_SHORT).show()
    private fun saved(): Set<String> = prefs.getStringSet("friends", emptySet()) ?: emptySet()

    private fun friends() {
        list.removeAllViews()
        if (saved().isEmpty()) line("هنوز دوستی اضافه نکرده‌اید")
        for (item in saved().sorted()) {
            val code = item.substringBefore('|')
            line("${item.substringAfter('|')}  •  کد $code")
            val play = Glass.button(this, "بازی با این دوست", Glass.BTN_BLUE, 14f)
            play.setOnClickListener {
                val mine = prefs.getString("code", null)?.toLongOrNull()
                if (mine == null) { toast("ابتدا باید کد شما دریافت شود"); return@setOnClickListener }
                // هر دو دوست به یک شماره‌ی اتاق می‌رسند
                val other = code.toLong()
                val room = (minOf(mine, other) * 31 + maxOf(mine, other)) % 1000000
                startActivity(android.content.Intent(this, OnlineActivity::class.java).putExtra("room", room.toString()))
            }
            add(list, play)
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
                line("${r.getInt("rank")}.  ${r.getString("name")}  —  ${r.getInt("wins")} برد\nکد ${r.optString("code").ifEmpty { "—" }}", if (r.getBoolean("me")) 0xFFFFD54F.toInt() else -1)
            }
        }
    }

    /** قاب‌های حاضری هفت‌روزه */
    private fun attendance(j: JSONObject) {
        val a = j.optJSONObject("attend") ?: return
        val rewards = a.getJSONArray("rewards")
        val done = a.optInt("done")
        line("حاضری روزانه؛ هر روز وارد بازی شوید و سکه بگیرید", 0xFFFFD54F.toInt())
        val row = LinearLayout(this)
        for (i in 0 until rewards.length()) {
            val box = TextView(this)
            box.text = "${if (i < done) "✓" else "روز ${i + 1}"}\n${rewards.getInt(i)}"
            box.textSize = 12f
            box.gravity = Gravity.CENTER
            box.setTextColor(-1)
            box.setPadding(0, Ui.dp(this, 12), 0, Ui.dp(this, 12))
            box.background = pill(if (i < done) 0xFF0B8F5A.toInt() else 0x33FFFFFF)
            row.addView(box, LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(3, 0, 3, 0) })
        }
        add(list, row)
    }

    private fun challenges(j: JSONObject) {
        val a = j.optJSONArray("challenges") ?: return
        for (i in 0 until a.length()) {
            val c = a.getJSONObject(i)
            val have = c.getInt("have")
            val goal = c.getInt("goal")
            val state = if (have >= goal) "✅ انجام شد" else "$have از $goal برد آنلاین • ${c.getInt("left")} ساعت مانده"
            line("🏆 ${c.getString("title")}\nجایزه: ${c.getInt("reward")} سکه\n$state")
            val bar = android.widget.ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal)
            bar.max = goal
            bar.progress = have
            add(list, bar)
        }
    }

    private fun news(tab: String) {
        load("/news?guest=${guest()}") { j ->
            if (tab == "events") {
                attendance(j)
                challenges(j)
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
