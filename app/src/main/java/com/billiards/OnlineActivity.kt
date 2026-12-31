package com.billiards

import android.app.Activity
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.*
import java.util.UUID

class OnlineActivity : Activity() {
    private lateinit var status: TextView
    private lateinit var col: LinearLayout
    private var matched = false
    private var search: SearchView? = null

    private fun showSearch(info: String) {
        hideSearch()
        val v = SearchView(this, info) { Online.leave(); hideSearch(); status.text = "لغو شد" }
        addContentView(v, android.view.ViewGroup.LayoutParams(-1, -1))
        search = v
    }

    private fun hideSearch() {
        search?.let { (it.parent as? android.view.ViewGroup)?.removeView(it) }
        search = null
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (search == null) { @Suppress("DEPRECATION") super.onBackPressed(); return }
        Online.leave(); hideSearch(); status.text = "لغو شد"
    }
    private val prefs by lazy { getSharedPreferences("b", MODE_PRIVATE) }

    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        Ui.fullscreen(this)
        // هدیه‌ی یک‌باره تا بازیکن جدید بتواند وارد بازی آنلاین شود
        if (!prefs.getBoolean("onlineGift", false)) {
            Flow.add(prefs, "bonus", 1000)
            prefs.edit().putBoolean("onlineGift", true).putInt("wallet", Profile.wallet(prefs) + 1000).apply()
        }
        col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL
        col.layoutDirection = View.LAYOUT_DIRECTION_RTL
        col.setPadding(Ui.dp(this, 18), Ui.dp(this, 44), Ui.dp(this, 18), Ui.dp(this, 26))
        val scroll = ScrollView(this)
        scroll.background = Glass.backdrop()
        scroll.addView(col)
        setContentView(scroll)
        Ui.addNav(this)

        add(Ui.headerBlock(this, "بازی آنلاین", null))
        status = TextView(this)
        status.gravity = Gravity.CENTER
        status.setTextColor(0xFFFFE082.toInt())
        status.text = "سکه‌ی شما: ${Profile.wallet(prefs)}  •  🏆 ${Profile.cups(prefs)} جام"
        add(status)
        val live = TextView(this)
        live.gravity = Gravity.CENTER
        live.textSize = 16f
        add(live)
        Online.presence(prefs) { n ->
            live.text = if (n == null) "🔴 آفلاین" else if (n < 0) "🟢 متصل" else "🟢 $n نفر آنلاین"
            live.setTextColor(if (n == null) 0xFFFF8A80.toInt() else 0xFF69F0AE.toInt())
        }
        val login = Glass.button(this, prefs.getString("email", null)?.let { "✅ $it" } ?: "ورود / ثبت‌نام با جیمیل", Glass.BTN_BLUE, 15f)
        if (!Account.ENABLED) login.visibility = android.view.View.GONE
        login.setOnClickListener { if (!prefs.contains("session")) Account.signIn(this, prefs) { msg -> toast(msg); if (prefs.contains("session")) recreate() } }
        add(login)
        val code = EditText(this)
        code.hint = "کد اتاق دوستانه (اختیاری)"
        code.inputType = InputType.TYPE_CLASS_NUMBER
        code.setTextColor(-1)
        code.setHintTextColor(0x99FFFFFF.toInt())
        for (fee in prefs.getString("fees", "250,500,1000")!!.split(",").map { it.toInt() }) {
            val b = Glass.button(this, "ورودی $fee  •  جایزه‌ی برنده ${fee * (200 - prefs.getInt("cut", 20)) / 100}  •  🏆 ${Profile.cupWin(fee)}  •  دوستانه ${fee * (200 - prefs.getInt("fcut", prefs.getInt("cut", 20))) / 100}", Glass.BTN_GREEN, 16f)
            b.setOnClickListener { play(fee, code.text.toString().filter { it in '0'..'9' }.take(6)) }
            add(b)
        }
        code.setText(intent.getStringExtra("room") ?: "")
    }

    private fun add(v: View) {
        col.addView(v, LinearLayout.LayoutParams(-1, -2).apply { topMargin = Ui.dp(this@OnlineActivity, 12) })
    }

    private fun toast(s: String) = android.widget.Toast.makeText(this, s, android.widget.Toast.LENGTH_LONG).show()

    private fun play(fee: Int, code: String) {
        if (!Ui.canPlay(this, "online")) return
        if (Account.ENABLED && prefs.getString("gid", "").orEmpty().isNotEmpty() && !prefs.contains("session")) {
            status.text = "برای بازی آنلاین اول با جیمیل وارد شوید"
            return
        }
        if (Profile.wallet(prefs) < fee) {
            status.text = "سکه کافی نیست (موجودی: ${Profile.wallet(prefs)})"
            return
        }
        val guest = prefs.getString("guest", null)
            ?: UUID.randomUUID().toString().also { prefs.edit().putString("guest", it).apply() }
        status.text = "منتظر حریف…"
        val room = if (code.isEmpty()) "$fee" else "$fee-$code"
        showSearch("ورودی $fee سکه")
        Online.play(guest, room, { local ->
            matched = true
            // باخت از همین حالا کم می‌شود تا خروج وسط بازی فرار از کسر نباشد؛ با برد یا مساوی برمی‌گردد
            val friendly = code.isNotEmpty()
            val risk = if (friendly) 0 else Profile.cupLoss(Profile.cups(prefs), fee)
            Flow.add(prefs, "fee", fee)
            prefs.edit().putInt("wallet", Profile.wallet(prefs) - fee).putInt("trophies", Profile.cups(prefs) - risk)
                .putInt("pendFee", fee).putInt("pendRisk", risk).apply()
            Online.onBothShot = { Profile.clearPending(prefs) }
            startActivity(Ui.gameIntent(this, 1, local, 2).putExtra("fee", fee).putExtra("cupRisk", risk).putExtra("friendly", friendly)
                .putExtra("pro", true).putExtra("shotSec", 30).putExtra("matchSec", 0))
            finish()
        }, { hideSearch(); status.text = "اتصال برقرار نشد؛ اینترنت و VPN را بررسی کنید (یا حساب مسدود شده است)" })
    }

    override fun onDestroy() {
        super.onDestroy()
        if (!matched) Online.leave()
    }
}
