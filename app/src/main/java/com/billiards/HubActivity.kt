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
            "friends" -> { friendForm(col); add(col, list); friends(); syncFriends() }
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
            else friendCall("add", code) { input.setText("") }
        }
        add(col, b)
    }

    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_SHORT).show()
    private fun saved(): Set<String> = prefs.getStringSet("friends", emptySet()) ?: emptySet()

    /** درخواست‌های رسیده و دوستان تأییدشده را از سرور می‌گیرد */
    private fun syncFriends() {
        friendCall("list") { showFriends(it) }
    }

    private fun showFriends(j: JSONObject) {
        val set = HashSet<String>()
        val f = j.getJSONArray("friends")
        for (i in 0 until f.length()) f.getJSONObject(i).let { o ->
            set.add(o.getString("code") + "|" + o.getString("name"))
        }
        prefs.edit().putStringSet("friends", set).apply()
        friends()
        val q = j.getJSONArray("requests")
        for (i in 0 until q.length()) {
            val o = q.getJSONObject(i)
            line("درخواست دوستی از ${o.getString("name")}")
            for ((label, op) in listOf("✅ تأیید" to "accept", "❌ رد" to "reject")) {
                val b = Glass.button(this, label, if (op == "accept") Glass.BTN_GREEN else Glass.BTN_BLUE, 14f)
                b.setOnClickListener { friendCall(op, o.getString("code")) { showFriends(it) } }
                add(list, b)
            }
        }
    }

    private fun friends() {
        list.removeAllViews()
        if (saved().isEmpty()) line("هنوز دوستی اضافه نکرده‌اید")
        for (item in saved().sortedBy { it.substringAfter('|') }) friendCard(item.substringBefore('|'), item.substringAfter('|'))
    }

    private fun friendCard(code: String, name: String) {
        fun d(v: Int) = Ui.dp(this, v)
        fun label(t: String, size: Float, color: Int) = TextView(this).apply { text = t; textSize = size; setTextColor(color) }
        val card = LinearLayout(this)
        card.layoutDirection = View.LAYOUT_DIRECTION_RTL
        card.gravity = Gravity.CENTER_VERTICAL
        card.background = Glass.panel(this, 24)
        card.setPadding(d(12), d(10), d(12), d(10))
        val face = label(name.take(1), 20f, -1)
        face.gravity = Gravity.CENTER
        face.background = android.graphics.drawable.GradientDrawable().apply {
            shape = android.graphics.drawable.GradientDrawable.OVAL
            setColor(0xFF4C6FFF.toInt()); setStroke(d(2), 0xAAFFFFFF.toInt())
        }
        card.addView(face, LinearLayout.LayoutParams(d(46), d(46)))
        val info = LinearLayout(this)
        info.orientation = LinearLayout.VERTICAL
        info.setPadding(d(10), 0, d(10), 0)
        info.addView(label(name, 17f, -1))
        info.addView(label("کد $code", 12f, 0xBBFFFFFF.toInt()))
        card.addView(info, LinearLayout.LayoutParams(0, -2, 1f))
        val play = Glass.button(this, "🎱 بازی", Glass.BTN_BLUE, 14f)
        play.setOnClickListener { Duel.invite(this, code, name) }
        card.addView(play, LinearLayout.LayoutParams(d(84), -2))
        val del = Glass.button(this, "🗑", Glass.BTN_RED, 14f)
        del.setOnClickListener {
            Pop.show(this, "حذف دوستی", msg = "$name از دوستان شما حذف شود؟", buttons = listOf(
                Triple("حذف", Pop.RED, { friendCall("remove", code) { showFriends(it) } }),
                Triple("انصراف", Pop.GREEN, { })))
        }
        card.addView(del, LinearLayout.LayoutParams(d(52), -2).apply { marginStart = d(6) })
        add(list, card)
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

    /** کارت شیشه‌ای براق برای اعلان‌ها */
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
        t.background = Glass.panel(this, 30)
        add(list, t)
    }

    private fun load(path: String, show: (JSONObject) -> Unit) {
        val id = ++request
        list.removeAllViews()
        line("در حال دریافت…")
        Online.cached(path) { j ->
            if (isDestroyed || id != request) return@cached
            list.removeAllViews()
            if (j == null) line("دریافت نشد؛ اینترنت و VPN را بررسی کنید") else show(j)
        }
    }

    private fun board() {
        load("/board?guest=${prefs.getString("guest", "")}") { j -> show(j, j.optLong("at")) }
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
        val count = if (event == null) rows.size else maxOf(rows.size, prizes?.length() ?: 0)
        if (count == 0) line("هنوز جامی ثبت نشده است")
        for (i in 0 until count) {
            val r = rows.getOrNull(i)
            val rank = r?.getInt("rank") ?: (i + 1)
            row(rank, r, prizes?.optInt(rank - 1) ?: 0, event == null, event?.optJSONArray("cardPrizes")?.optInt(rank - 1) ?: 0)
        }
    }

    /** ستون‌ها عرض ثابت دارند تا همه‌ی ردیف‌ها زیر هم باشند */
    private fun row(rank: Int, r: JSONObject?, prize: Int, total: Boolean, gold: Int = 0) {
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
        if (!total) box.addView(cell("", 14f, Gravity.CENTER).apply { text = Cards.prize(this@HubActivity, prize, gold) }, LinearLayout.LayoutParams(Ui.dp(this, 68), -2))
        add(list, box)
    }

    private fun friendCall(op: String, code: String = "", done: (JSONObject) -> Unit = {}) {
        val guest = prefs.getString("guest", null) ?: return toast("ابتدا به اینترنت وصل شوید")
        Online.call("/friend?guest=$guest&op=$op&code=$code", null, null) { j, status ->
            if (j == null) toast(if (status == 404) "بازیکنی با این کد نیست" else "اتصال برقرار نشد")
            else if (!isDestroyed) {
                when (j.optString("note")) {
                    "sent" -> toast("درخواست دوستی ارسال شد")
                    "friends" -> toast("به دوستان اضافه شد")
                    "already" -> toast("از قبل دوست شماست")
                    "daily" -> toast("امروز به این بازیکن درخواست داده‌اید؛ فردا دوباره امتحان کنید")
                }
                done(j)
            }
        }
    }

    override fun onDestroy() {
        tick?.let { clock.removeCallbacks(it) }
        super.onDestroy()
    }

    private fun poll(x: org.json.JSONObject) {
        val box = android.widget.LinearLayout(this)
        box.orientation = android.widget.LinearLayout.VERTICAL
        box.layoutDirection = android.view.View.LAYOUT_DIRECTION_RTL
        box.setPadding(32, 24, 32, 24)
        box.background = android.graphics.drawable.GradientDrawable().apply { setColor(0x33FFFFFF); cornerRadius = 36f; setStroke(2, 0x66FFFFFF) }
        fun text(t: String) = android.widget.TextView(this).also { it.text = t; it.textSize = 16f; it.setTextColor(-1); box.addView(it) }
        fun button(t: String, run: () -> Unit) = android.widget.Button(this).also { it.text = t; it.isAllCaps = false; it.setOnClickListener { run() }; box.addView(it) }
        val type = x.getString("type")
        val opts = x.getJSONArray("opts")
        fun send(answer: String) {
            Online.call("/vote?guest=${guest()}&id=${x.getString("id")}&a=${android.net.Uri.encode(answer)}", null, null) { j, _ ->
                if (j == null) android.widget.Toast.makeText(this, "ثبت نشد؛ دوباره تلاش کن", android.widget.Toast.LENGTH_SHORT).show()
                else {
                    box.removeAllViews()
                    text("📊 " + x.getString("q"))
                    val counts = j.optJSONArray("counts")
                    if (counts != null && counts.length() > 0) for (i in 0 until opts.length()) text("${opts.getString(i)}  —  ${counts.optInt(i) * 100 / j.optInt("n").coerceAtLeast(1)}٪")
                    text("✅ رأی شما ثبت شد. سپاس!")
                }
            }
        }
        text("📊 " + x.getString("q"))
        if (x.getBoolean("voted")) {
            val counts = x.getJSONArray("counts")
            val n = x.getInt("n").coerceAtLeast(1)
            if (counts.length() > 0) for (i in 0 until opts.length()) text("${opts.getString(i)}  —  ${counts.optInt(i) * 100 / n}٪")
            text("✅ رأی داده‌ای")
        } else if (type == "text") {
            val input = android.widget.EditText(this)
            input.setTextColor(-1)
            input.hint = "نظر شما"
            input.setHintTextColor(0x99FFFFFF.toInt())
            box.addView(input)
            button("ارسال") { if (input.text.isNotBlank()) send(input.text.toString().take(300)) }
        } else if (type == "multi") {
            val checks = (0 until opts.length()).map { i -> android.widget.CheckBox(this).also { it.text = opts.getString(i); it.setTextColor(-1); box.addView(it) } }
            button("ثبت رأی") {
                val picked = checks.indices.filter { checks[it].isChecked }
                if (picked.isNotEmpty()) send(picked.joinToString(","))
            }
        } else for (i in 0 until opts.length()) button(opts.getString(i)) { send(i.toString()) }
        list.addView(box, android.widget.LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 24 })
    }

    private fun news(tab: String) {
        load("/news?guest=${guest()}") { j ->
            if (tab == "events") {
                EventsUi(this, list).show(j)
            } else {
                val a = j.getJSONArray("news")
                val polls = j.optJSONArray("polls")
                for (i in 0 until (polls?.length() ?: 0)) poll(polls!!.getJSONObject(i))
                if (a.length() == 0) line("اعلانی نیست")
                else prefs.edit().putLong("newsSeen", a.getJSONObject(0).getLong("t")).apply()
                for (i in 0 until a.length()) notice(a.getJSONObject(i).getString("text"))
            }
        }
    }
}
