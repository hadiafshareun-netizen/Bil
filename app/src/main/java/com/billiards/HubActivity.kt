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
    private val tabBar by lazy { HorizontalScrollView(this).apply { isFillViewport = true; isHorizontalScrollBarEnabled = false; layoutDirection = View.LAYOUT_DIRECTION_RTL } }
    private var selected = ""
    private val clock = android.os.Handler(android.os.Looper.getMainLooper())
    private var tick: Runnable? = null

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
        Ui.addNav(this)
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
            "rank" -> { add(col, tabBar); add(col, list); board() }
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

    /** کارت شیشه‌ای برجسته با حباب برای اعلان‌ها */
    private fun notice(text: String) {
        fun d(v: Int) = Ui.dp(this, v).toFloat()
        val t = TextView(this)
        t.text = text
        t.textSize = 17f
        t.gravity = Gravity.CENTER
        t.setTextColor(-1)
        t.typeface = android.graphics.Typeface.DEFAULT_BOLD
        t.setLineSpacing(d(6), 1f)
        t.setShadowLayer(d(2), 0f, d(1), 0x99000000.toInt())
        t.setPadding(d(28).toInt(), d(24).toInt(), d(28).toInt(), d(24).toInt())
        t.background = object : android.graphics.drawable.Drawable() {
            private val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
            private fun box() = android.graphics.RectF(bounds).apply { inset(d(2), d(2)) }
            private fun shade(top: Float, bottom: Float, vararg c: Int) =
                android.graphics.LinearGradient(0f, top, 0f, bottom, c, null, android.graphics.Shader.TileMode.CLAMP)
            private fun bubble(c: android.graphics.Canvas, x: Float, y: Float, r: Float) {
                p.style = android.graphics.Paint.Style.FILL
                p.shader = android.graphics.RadialGradient(x - r / 3, y - r / 3, r * 1.4f, 0xAAFFFFFF.toInt(), 0x223A8DFF, android.graphics.Shader.TileMode.CLAMP)
                c.drawCircle(x, y, r, p)
                p.shader = null; p.color = -1
                c.drawCircle(x - r * .35f, y - r * .4f, r * .18f, p)
            }
            override fun draw(c: android.graphics.Canvas) {
                val r = box()
                p.style = android.graphics.Paint.Style.FILL
                p.shader = shade(r.top, r.bottom, 0xF23C5FC0.toInt(), 0xF21B2C78.toInt(), 0xF22D4AA8.toInt())
                c.drawRoundRect(r, d(24), d(24), p)
                p.shader = shade(r.top, r.top + d(28), 0x55FFFFFF, 0x00FFFFFF)
                c.drawRoundRect(r.left + d(6), r.top + d(3), r.right - d(6), r.top + d(30), d(18), d(18), p)
                p.style = android.graphics.Paint.Style.STROKE
                p.strokeWidth = d(2)
                p.shader = shade(r.top, r.bottom, 0xFFE8F4FF.toInt(), 0x4466AAFF, 0xFFBFE3FF.toInt())
                c.drawRoundRect(r, d(24), d(24), p)
                bubble(c, r.left + d(20), r.top + d(18), d(10))
                bubble(c, r.right - d(20), r.bottom - d(18), d(9))
            }
            override fun getOutline(o: android.graphics.Outline) = o.setRoundRect(bounds, d(24))
            override fun setAlpha(alpha: Int) {}
            override fun setColorFilter(f: android.graphics.ColorFilter?) {}
            @Deprecated("") override fun getOpacity() = android.graphics.PixelFormat.TRANSLUCENT
        }
        t.elevation = d(10)
        list.clipToPadding = false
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

    private fun board() {
        load("/board?guest=${prefs.getString("guest", "")}") { j -> show(j, android.os.SystemClock.elapsedRealtime()) }
    }

    /** زبانه‌ی «کلی» به‌علاوه‌ی یک زبانه برای هر رویداد */
    private fun show(j: JSONObject, at: Long) {
        val events = j.optJSONArray("events") ?: org.json.JSONArray()
        val all = (0 until events.length()).map { events.getJSONObject(it) }
        val event = all.firstOrNull { it.getString("id") == selected }
        val bar = LinearLayout(this)
        bar.layoutDirection = View.LAYOUT_DIRECTION_RTL
        bar.setPadding(Ui.dp(this, 4), Ui.dp(this, 4), Ui.dp(this, 4), Ui.dp(this, 4))
        bar.background = pill(0x55000000)
        for ((id, name) in listOf("" to "کلی") + all.map { it.getString("id") to it.getString("title").ifEmpty { "رویداد" } }) {
            val on = id == (event?.getString("id") ?: "")
            val v = TextView(this)
            v.text = name
            v.textSize = 15f
            v.gravity = Gravity.CENTER
            v.setTextColor(if (on) -1 else 0x99FFFFFF.toInt())
            v.background = if (on) pill(0xFF3D6BFF.toInt()) else null
            v.setPadding(Ui.dp(this, 16), Ui.dp(this, 10), Ui.dp(this, 16), Ui.dp(this, 10))
            v.setOnClickListener { selected = id; list.removeAllViews(); show(j, at) }
            bar.addView(v, LinearLayout.LayoutParams(-2, -2, 1f))
        }
        tabBar.removeAllViews()
        tabBar.addView(bar)
        list.removeAllViews()
        tick?.let { clock.removeCallbacks(it) }

        val prizes = event?.getJSONArray("prizes")
        if (event != null) {
            line("")
            val timer = list.getChildAt(list.childCount - 1) as TextView
            val run = object : Runnable {
                override fun run() {
                    val s = event.getLong("left") - (android.os.SystemClock.elapsedRealtime() - at) / 1000
                    timer.text = if (s <= 0) "🏁 رویداد پایان یافت" else
                        "⏳ ${s / 86400} روز و " + String.format("%02d:%02d:%02d", s / 3600 % 24, s / 60 % 60, s % 60)
                    if (s > 0) clock.postDelayed(this, 1000)
                }
            }
            tick = run
            run.run()
        }
        val a = if (event == null) j.getJSONArray("rows") else event.getJSONArray("rows")
        val rows = (0 until a.length()).map { a.getJSONObject(it) }
        // سه رتبه‌ی اول رویداد همیشه با جایزه‌شان دیده می‌شوند
        val count = if (event == null) rows.size else maxOf(rows.size, 3)
        if (count == 0) line("هنوز جامی ثبت نشده است")
        for (i in 0 until count) {
            val r = rows.getOrNull(i)
            val rank = r?.getInt("rank") ?: (i + 1)
            row(rank, r, if (rank <= 3) prizes?.optInt(rank - 1) ?: 0 else 0, event == null)
        }
    }

    /** ستون‌ها عرض ثابت دارند تا همه‌ی ردیف‌ها زیر هم باشند */
    private fun row(rank: Int, r: JSONObject?, prize: Int, total: Boolean) {
        val box = LinearLayout(this)
        box.layoutDirection = View.LAYOUT_DIRECTION_RTL
        box.gravity = Gravity.CENTER_VERTICAL
        box.setPadding(Ui.dp(this, 10), Ui.dp(this, 10), Ui.dp(this, 10), Ui.dp(this, 10))
        box.background = pill(if (rank <= 3) 0x33FFC107 else 0x22FFFFFF).apply {
            if (rank <= 3) setStroke(Ui.dp(this@HubActivity, 2), 0xFFFFD54F.toInt())
        }
        val color = if (r?.getBoolean("me") == true) 0xFFFFD54F.toInt() else -1
        fun cell(text: String, size: Float, align: Int) = TextView(this).also {
            it.text = text; it.textSize = size; it.gravity = align; it.setTextColor(color)
        }
        val mark = when (rank) { 1 -> "🥇"; 2 -> "🥈"; 3 -> "🥉"; else -> "$rank" }
        box.addView(cell(mark, 18f, Gravity.CENTER), LinearLayout.LayoutParams(Ui.dp(this, 38), -2))
        val name = if (r == null) "—" else "${r.getString("name")}\nکد ${r.optString("code").ifEmpty { "—" }}"
        box.addView(cell(name, 15f, Gravity.START), LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = Ui.dp(this@HubActivity, 8) })
        val score = if (r == null) "" else "🏆 ${r.getInt("cups")}" + if (total) "\n${r.getInt("wins")} برد" else ""
        box.addView(cell(score, 14f, Gravity.CENTER), LinearLayout.LayoutParams(Ui.dp(this, 76), -2))
        if (!total) box.addView(cell(if (prize > 0) "🎁 $prize\nسکه" else "", 14f, Gravity.CENTER), LinearLayout.LayoutParams(Ui.dp(this, 68), -2))
        add(list, box)
    }

    override fun onDestroy() {
        tick?.let { clock.removeCallbacks(it) }
        super.onDestroy()
    }

    private fun news(tab: String) {
        load("/news?guest=${guest()}") { j ->
            if (tab == "events") {
                EventsUi(this, list).show(j)
            } else {
                val a = j.getJSONArray("news")
                if (a.length() == 0) line("اعلانی نیست")
                else prefs.edit().putLong("newsSeen", a.getJSONObject(0).getLong("t")).apply()
                for (i in 0 until a.length()) notice(a.getJSONObject(i).getString("text"))
            }
        }
    }
}
