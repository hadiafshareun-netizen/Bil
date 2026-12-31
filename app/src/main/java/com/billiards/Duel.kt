package com.billiards

import android.app.Activity
import android.app.Application
import android.app.Dialog
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.widget.*
import org.json.JSONObject

/** پنجره‌ی شیشه‌ای نیمه‌شفاف */
object Pop {
    val GREEN = intArrayOf(0xEE4ADE80.toInt(), 0xEE15803D.toInt())
    val RED = intArrayOf(0xEEFF6B6B.toInt(), 0xEEB91C1C.toInt())

    fun show(a: Activity, title: String, body: View? = null, msg: String = "", buttons: List<Triple<String, IntArray, () -> Unit>> = emptyList(), x: Boolean = false, onX: () -> Unit = {}): Dialog {
        fun d(v: Int) = Ui.dp(a, v)
        val dlg = Dialog(a, android.R.style.Theme_Translucent_NoTitleBar)
        dlg.setCancelable(false)
        val box = LinearLayout(a)
        box.orientation = LinearLayout.VERTICAL
        box.layoutDirection = View.LAYOUT_DIRECTION_RTL
        box.setPadding(d(16), d(12), d(16), d(14))
        box.background = Glass.Shine(a, android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(0xB83447A8.toInt(), 0xB80B1030.toInt()), 28)
        fun label(s: String, size: Float) = TextView(a).apply { text = s; textSize = size; setTextColor(-1); gravity = Gravity.CENTER; setPadding(0, d(5), 0, d(5)) }
        fun chip(s: String, c: IntArray, run: () -> Unit) = label(s, 16f).apply {
            background = Glass.Shine(a, android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM, c, 20)
            setPadding(d(16), d(9), d(16), d(9))
            setOnClickListener { run() }
        }
        val head = LinearLayout(a)
        head.addView(label(title, 18f), LinearLayout.LayoutParams(0, -2, 1f))
        if (x) head.addView(chip("✕", RED) { dlg.dismiss(); onX() })
        box.addView(head)
        if (msg.isNotEmpty()) box.addView(label(msg, 16f))
        if (body != null) box.addView(body)
        val row = LinearLayout(a)
        for ((t, c, run) in buttons) row.addView(chip(t, c) { dlg.dismiss(); run() }, LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(d(5), d(8), d(5), 0) })
        box.addView(row)
        val root = FrameLayout(a)
        root.setBackgroundColor(0x55000000)
        val scroll = ScrollView(a)
        scroll.addView(box)
        val width = minOf(a.resources.displayMetrics.widthPixels - d(32), d(440))
        root.addView(scroll, FrameLayout.LayoutParams(width, -2, Gravity.CENTER))
        dlg.setContentView(root)
        dlg.show()
        return dlg
    }
}

/** درخواست بازی آنلاین بین دوستان؛ بیرون از بازی هر چند ثانیه از سرور پرسیده می‌شود */
object Duel {
    private val main = Handler(Looper.getMainLooper())
    private var host: Activity? = null
    private var incoming: Dialog? = null
    private var waiting: Dialog? = null
    private var waitText: TextView? = null
    private var pending = false

    private val tick = object : Runnable {
        override fun run() {
            poll()
            if (waiting != null) main.postDelayed(this, 5_000)
        }
    }

    private var endAt = 0L

    /** شمارش معکوس هر ثانیه؛ با تمام شدن وقت، پنجره خودکار بسته می‌شود */
    private val count = object : Runnable {
        override fun run() {
            val a = host ?: return
            if (waiting == null) return
            val left = ((endAt - android.os.SystemClock.elapsedRealtime() + 999) / 1000).toInt()
            if (left > 0) {
                waitText?.text = clock(left)
                main.postDelayed(this, 1_000)
            } else {
                waiting?.dismiss(); waiting = null; pending = false
                call(a, "op=cancel") { }
                toast(a, "وقت تمام شد؛ دوستت جواب نداد")
            }
        }
    }

    fun resume(a: Activity) {
        host = a
        main.removeCallbacks(tick)
        main.removeCallbacks(hangUp)
        if (hot) main.post(tick)
        if (bell != null) return
        val guest = a.getSharedPreferences("b", Context.MODE_PRIVATE).getString("guest", null) ?: return
        bell = Online.bell(guest, { main.post { hot = true; main.removeCallbacks(tick); main.post(tick) } },
            { s -> main.post { if (bell === s) bell = null } })
    }

    private var bell: okhttp3.WebSocket? = null
    private var hot = false
    private val hangUp = Runnable { bell?.close(1000, null); bell = null }

    fun pause(a: Activity) {
        if (host !== a) return
        stopLink(null)
        main.removeCallbacks(tick)
        main.postDelayed(hangUp, 5_000)
        incoming?.dismiss(); incoming = null
        waiting?.dismiss(); waiting = null
        host = null
    }

    private fun toast(a: Context, s: String) = Toast.makeText(a, s, Toast.LENGTH_LONG).show()

    private fun call(a: Activity, query: String, done: (JSONObject?) -> Unit) {
        val guest = a.getSharedPreferences("b", Context.MODE_PRIVATE).getString("guest", null) ?: return
        Online.call("/friend?guest=$guest&$query", null, null) { j, _ -> if (host === a && !a.isFinishing) done(j) }
    }

    private var linking: Dialog? = null
    private val giveUp = Runnable { stopLink("اتصال به دوستت برقرار نشد") }
    private val seen = HashSet<String>()

    private fun stopLink(msg: String?) {
        val box = linking ?: return
        linking = null
        main.removeCallbacks(giveUp)
        box.dismiss()
        Online.leave()
        val a = host ?: return
        if (msg != null) toast(a, msg)
    }

    private fun start(a: Activity, fee: Int, room: String) {
        val p = a.getSharedPreferences("b", Context.MODE_PRIVATE)
        val guest = p.getString("guest", null) ?: return
        if (!Ui.canPlay(a, "online")) return
        if (Profile.wallet(p) < fee) return toast(a, "سکه کافی نیست")
        linking = Pop.show(a, "🎱 در حال شروع بازی", msg = "چند لحظه صبر کنید…", x = true) { stopLink(null) }
        main.postDelayed(giveUp, 30_000)
        Online.play(guest, "$fee-$room", { local ->
            linking?.dismiss(); linking = null
            main.removeCallbacks(giveUp)
            Flow.add(p, "fee", fee)
            p.edit().putInt("wallet", Profile.wallet(p) - fee).putInt("pendFee", fee).putInt("pendRisk", 0).apply()
            Online.onBothShot = { Profile.clearPending(p) }
            a.startActivity(Ui.gameIntent(a, 1, local, 2).putExtra("fee", fee).putExtra("cupRisk", 0).putExtra("friendly", true)
                .putExtra("pro", true).putExtra("shotSec", 30).putExtra("matchSec", 0))
        }, { stopLink("اتصال برقرار نشد؛ اینترنت و VPN را بررسی کنید") })
    }

    /** بازی با دوست فقط با ورود جیمیل؛ یک بار ورود کافی است */
    private fun signedIn(a: Activity): Boolean {
        val p = a.getSharedPreferences("b", Context.MODE_PRIVATE)
        if (!Account.ENABLED || p.getString("gid", "").orEmpty().isEmpty() || p.contains("session")) return true
        Account.signIn(a, p) { msg -> toast(a, msg) }
        return false
    }

    fun invite(a: Activity, code: String, name: String) {
        if (!signedIn(a)) return
        val p = a.getSharedPreferences("b", Context.MODE_PRIVATE)
        val fees = (p.getString("fees", null) ?: "250,500,1000").split(",").mapNotNull { it.toIntOrNull() }
        val list = LinearLayout(a)
        list.orientation = LinearLayout.VERTICAL
        var dlg: Dialog? = null
        for (fee in fees) {
            val b = Glass.button(a, "🪙 ورودی $fee", Glass.BTN_BLUE, 15f)
            b.setOnClickListener {
                dlg?.dismiss()
                if (Profile.wallet(p) < fee) toast(a, "سکه کافی نیست")
                else call(a, "op=invite&code=$code&fee=$fee") { j ->
                    val note = j?.optString("note")
                    when (note) {
                        "sent" -> { pending = true; showWait(a, name, 300) }
                        "busy" -> toast(a, "$name الان در بازی است یا در برنامه نیست")
                        "wait" -> toast(a, "${(j?.optInt("left") ?: 0) / 60 + 1} دقیقه‌ی دیگر می‌توانید دوباره درخواست بدهید")
                        else -> toast(a, "ارسال نشد")
                    }
                }
            }
            list.addView(b, LinearLayout.LayoutParams(-1, -2).apply { topMargin = Ui.dp(a, 8) })
        }
        dlg = Pop.show(a, "🎱 بازی با $name", list, "ورودی را انتخاب کن", x = true)
    }

    private fun showWait(a: Activity, name: String, left: Int) {
        val t = TextView(a).apply { textSize = 30f; setTextColor(0xFFFFD54F.toInt()); gravity = Gravity.CENTER }
        waitText = t
        t.text = clock(left)
        endAt = android.os.SystemClock.elapsedRealtime() + left * 1000L
        waiting = Pop.show(a, "⏳ در حال اتصال به $name", t, "منتظر تأیید دوستت هستیم…", listOf(Triple("لغو درخواست", Pop.RED, {
            pending = false
            waiting = null
            call(a, "op=cancel") { }
        })))
        main.removeCallbacks(count)
        main.post(count)
        main.removeCallbacks(tick)
        main.postDelayed(tick, 5_000)
    }

    private fun clock(s: Int) = "%d:%02d".format(s / 60, s % 60)

    private fun poll() {
        val a = host ?: return
        call(a, "op=poll") { j ->
            if (j == null) return@call
            hot = !j.isNull("in") || !j.isNull("req")
            val out = j.optJSONObject("out")
            if (out != null) {
                val name = out.optString("name")
                when (out.optString("state")) {
                    "wait" -> if (waiting == null) { pending = true; showWait(a, name, out.optInt("left")) }
                    "yes" -> { waiting?.dismiss(); waiting = null; pending = false; start(a, out.optInt("fee"), out.optString("room")) }
                    "no" -> { waiting?.dismiss(); waiting = null; pending = false; Pop.show(a, "❌ درخواست رد شد", msg = "$name بازی شما را رد کرد و نخواست بازی کند", x = true) }
                }
            } else if (pending) {
                waiting?.dismiss(); waiting = null; pending = false
                Pop.show(a, "⌛ پاسخی نرسید", msg = "دوستت در ۵ دقیقه جواب نداد", x = true)
            }
            val req = j.optJSONObject("req")
            if (req != null && incoming == null && waiting == null && linking == null && seen.add(req.optString("code"))) {
                val from = req.optString("code")
                Pop.show(a, "👥 درخواست دوستی", msg = "${req.optString("name")} می‌خواهد با شما دوست شود", x = true, buttons = listOf(
                    Triple("✅ قبول", Pop.GREEN, { call(a, "op=accept&code=$from") { toast(a, "به دوستان اضافه شد") } }),
                    Triple("رد", Pop.RED, { call(a, "op=reject&code=$from") { } })))
            }
            val inc = j.optJSONObject("in")
            if (inc == null) { incoming?.dismiss(); incoming = null }
            else if (incoming == null) {
                val fee = inc.optInt("fee")
                incoming = Pop.show(a, "🎱 درخواست بازی", msg = "${inc.optString("name")} می‌خواهد با شما بازی کند\nورودی: $fee سکه", buttons = listOf(
                    Triple("✅ قبول", Pop.GREEN, q@{
                        incoming = null
                        if (!signedIn(a)) { call(a, "op=no") { }; return@q }
                        val wallet = Profile.wallet(a.getSharedPreferences("b", Context.MODE_PRIVATE))
                        if (wallet < fee) { toast(a, "سکه کافی نیست"); call(a, "op=no") { } }
                        else call(a, "op=yes") { r -> if (r?.optString("note") == "ok") start(a, fee, r?.optString("room").orEmpty()) else toast(a, "درخواست منقضی شده است") }
                    }),
                    Triple("رد", Pop.RED, { incoming = null; call(a, "op=no") { } })))
            }
        }
    }
}

class App : Application(), Application.ActivityLifecycleCallbacks {
    override fun onCreate() {
        super.onCreate()
        registerActivityLifecycleCallbacks(this)
    }

    override fun onActivityResumed(a: Activity) {
        if (a !is GameActivity && a !is OnlineActivity) Duel.resume(a)
    }

    override fun onActivityPaused(a: Activity) = Duel.pause(a)
    override fun onActivityCreated(a: Activity, s: Bundle?) {}
    override fun onActivityStarted(a: Activity) {}
    override fun onActivityStopped(a: Activity) {}
    override fun onActivitySaveInstanceState(a: Activity, s: Bundle) {}
    override fun onActivityDestroyed(a: Activity) {}
}
