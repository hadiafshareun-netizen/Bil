package com.billiards

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.View
import android.graphics.Color
import android.text.TextUtils
import android.view.Gravity
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private var pmOpen = false
    private lateinit var home: HomeView

    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        Ui.fullscreen(this)
        val prefs = getSharedPreferences("b", MODE_PRIVATE)
        Sfx.init(this)
        Assets.init(this)

        // ذخیره متن خطا برای نمایش در اجرای بعدی (اگر برنامه بسته شد)
        Maint.install(this)
        val old = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { t, e ->
            try { prefs.edit().putString("crash", Log.getStackTraceString(e)).commit() } catch (x: Exception) { }
            old?.uncaughtException(t, e)
        }

        home = HomeView(this, prefs, object : HomeView.Callbacks {
            override fun onRobot(level: Int) {
                if (!Ui.canPlay(this@MainActivity, "robot")) return
                settingsDialog("تنظیمات بازی با ربات", true) { Ui.go(this@MainActivity, Ui.gameIntent(this@MainActivity, 0, 0, prefs.getInt("level", 1))) }
            }
            override fun onBluetooth() {
                settingsDialog("تنظیمات بازی بلوتوثی", false) { Ui.go(this@MainActivity, Intent(this@MainActivity, ConnectActivity::class.java)) }
            }
            override fun onHub(tab: String) {
                if (tab == "invite") return Invite.show(this@MainActivity, prefs)
                Ui.go(this@MainActivity, Intent(this@MainActivity, HubActivity::class.java).putExtra("tab", tab))
            }
            override fun onOnline() {
                settingsDialog("تنظیمات بازی آنلاین", false, online = true) { Ui.go(this@MainActivity, Intent(this@MainActivity, OnlineActivity::class.java)) }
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

    private val ticker = android.os.Handler(android.os.Looper.getMainLooper())
    private companion object { var lastBeat = 0L; var lastCount: Int? = null }

    private val beat = object : Runnable {
        override fun run() {
            val wait = lastBeat + 600_000L - android.os.SystemClock.elapsedRealtime()
            if (lastBeat != 0L && wait > 0) {
                if (::home.isInitialized) home.onlineCount = lastCount
                ticker.postDelayed(this, wait)
                return
            }
            lastBeat = android.os.SystemClock.elapsedRealtime()
            Online.presence(getSharedPreferences("b", MODE_PRIVATE)) {
                lastCount = it
                if (it == null) lastBeat = 0L
                if (::home.isInitialized) home.onlineCount = it
                val prefs = getSharedPreferences("b", MODE_PRIVATE)
                val pm = prefs.getString("pm", null)
                if (pm != null && !isFinishing && !pmOpen) {
                    pmOpen = true
                    Pop.show(this@MainActivity, "📢 پیام مدیر", msg = pm, x = true) { pmOpen = false; prefs.edit().remove("pm").apply() }
                }
            }
            ticker.postDelayed(this, 600_000)
        }
    }

    override fun onPause() {
        super.onPause()
        ticker.removeCallbacks(beat)
    }

    override fun onResume() {
        super.onResume()
        Profile.refundPending(getSharedPreferences("b", MODE_PRIVATE))
        Update.check(this)
        if (::home.isInitialized) home.cups = Profile.cups(getSharedPreferences("b", MODE_PRIVATE))
        ticker.removeCallbacks(beat)
        ticker.post(beat)
        Online.cached("/news") { j ->
            val newest = j?.optJSONArray("news")?.optJSONObject(0)?.optLong("t") ?: return@cached
            if (::home.isInitialized) home.unread = newest > getSharedPreferences("b", MODE_PRIVATE).getLong("newsSeen", 0)
        }
        if (::home.isInitialized) home.invalidate()
    }

    private fun picker(items: List<Profile.Item>, kind: String, key: String): HorizontalScrollView {
        val prefs = getSharedPreferences("b", MODE_PRIVATE)
        val owned = items.filter { Profile.owned(prefs, it.id) }
        val hs = HorizontalScrollView(this)
        hs.isHorizontalScrollBarEnabled = false
        hs.layoutDirection = View.LAYOUT_DIRECTION_RTL
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.layoutDirection = View.LAYOUT_DIRECTION_RTL
        var cur = prefs.getString(key, items[0].id) ?: items[0].id
        if (owned.none { it.id == cur }) cur = owned[0].id
        val cards = ArrayList<Pair<String, LinearLayout>>()
        fun paint() {
            for ((id, cd) in cards) {
                val g = Glass.panel(this, 18, 0x44FFFFFF)
                if (id == cur) g.setStroke(Ui.dp(this, 2), 0xFF00E5FF.toInt())
                cd.background = g
            }
        }
        for (item in owned) {
            val cd = LinearLayout(this)
            cd.orientation = LinearLayout.VERTICAL
            cd.gravity = Gravity.CENTER_HORIZONTAL
            cd.setPadding(Ui.dp(this, 6), Ui.dp(this, 8), Ui.dp(this, 6), Ui.dp(this, 8))
            val iv = ImageView(this)
            iv.scaleType = ImageView.ScaleType.FIT_CENTER
            cd.addView(iv, LinearLayout.LayoutParams(Ui.dp(this, 96), Ui.dp(this, 54)))
            Thumbs.load(iv, kind, item.id, false)
            val tv = TextView(this)
            tv.text = item.name
            tv.textSize = 11f
            tv.setTextColor(Color.WHITE)
            tv.gravity = Gravity.CENTER
            tv.maxLines = 1
            tv.ellipsize = TextUtils.TruncateAt.END
            cd.addView(tv, LinearLayout.LayoutParams(Ui.dp(this, 96), -2))
            cd.setOnClickListener {
                cur = item.id
                prefs.edit().putString(key, item.id).apply()
                Sfx.play(Sfx.UI, 0.6f, 1f)
                paint()
            }
            Glass.press(cd)
            cards.add(Pair(item.id, cd))
            row.addView(cd, LinearLayout.LayoutParams(-2, -2).apply { setMargins(Ui.dp(this@MainActivity, 4), Ui.dp(this@MainActivity, 2), Ui.dp(this@MainActivity, 4), Ui.dp(this@MainActivity, 2)) })
        }
        paint()
        hs.addView(row)
        return hs
    }

    private fun settingsDialog(title: String, withLevel: Boolean, online: Boolean = false, go: () -> Unit) {
        val prefs = getSharedPreferences("b", MODE_PRIVATE)
        val col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL
        col.layoutDirection = View.LAYOUT_DIRECTION_RTL
        val times = intArrayOf(0, 5, 10, 15)
        if (withLevel) {
            col.addView(Glass.title(this, "سختی ربات"))
            col.addView(Glass.segmented(this, listOf("آسان", "متوسط", "حرفه‌ای"), (prefs.getInt("level", 1) - 1).coerceIn(0, 2)) { i ->
                prefs.edit().putInt("level", i + 1).apply()
            })
        }
        col.addView(Glass.title(this, "میز بازی (از کمد من)"))
        col.addView(picker(Profile.tables, "tab", "tab"))
        col.addView(Glass.title(this, "چوب بیلیارد (از کمد من)"))
        col.addView(picker(Profile.cues, "cue", "cue"))
        // بازی آنلاین برای همه یکسان است: حالت و زمان انتخابی ندارد
        if (!online) {
        col.addView(Glass.title(this, "حالت بازی"))
        col.addView(Glass.segmented(this, listOf("ساده", "حرفه‌ای"), if (prefs.getBoolean("pro", true)) 1 else 0) { i ->
            prefs.edit().putBoolean("pro", i == 1).apply()
        })
        val cap = TextView(this)
        cap.text = "حرفه‌ای: چرخش توپ سفید، انتخاب جیب توپ ۸ و قوانین کامل"
        cap.textSize = 12f
        cap.setTextColor(0xFF8FA3C8.toInt())
        cap.setPadding(Ui.dp(this, 4), Ui.dp(this, 6), Ui.dp(this, 4), 0)
        col.addView(cap)
        col.addView(Glass.title(this, "زمان کل مسابقه"))
        col.addView(Glass.segmented(this, listOf("نامحدود", "۵ دقیقه", "۱۰ دقیقه", "۱۵ دقیقه"),
            Math.max(0, times.indexOf(prefs.getInt("matchMin", 0)))) { i -> prefs.edit().putInt("matchMin", times[i]).apply() })
        }
        Glass.sheet(this, title, col, "شروع", { go() }, "لغو")
    }
}
