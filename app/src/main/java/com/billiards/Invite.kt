package com.billiards

import android.app.Activity
import android.content.Intent
import android.content.SharedPreferences
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.*
import org.json.JSONObject

/** پاداش دعوت دوستان؛ کد ثابت هر حساب و بررسی آن در سرور است. */
object Invite {
    fun show(a: Activity, p: SharedPreferences) {
        val session = p.getString("session", null)
        if (session == null) {
            Glass.sheet(a, "🎁 دعوت دوستان", text(a, "برای گرفتن کد دعوت، اول با جیمیل ثبت‌نام کن"), "ورود با جیمیل", {
                Account.signIn(a, p) { msg -> toast(a, msg); if (p.contains("session")) show(a, p) }
            }, "بعداً")
            return
        }
        call(a, p, session, null)
    }

    private fun call(a: Activity, p: SharedPreferences, session: String, use: String?) {
        val body = JSONObject().put("session", session)
        if (use != null) body.put("use", use)
        Online.call("/invite", null, body) { j, code ->
            if (a.isFinishing || a.isDestroyed) return@call
            if (j == null) return@call toast(a, if (code == 401) "دوباره با جیمیل وارد شو" else "اتصال برقرار نشد")
            val error = j.optString("error")
            if (error.isNotEmpty()) toast(a, error)
            else if (use != null) {
                toast(a, "کد ثبت شد؛ ${j.optInt("reward")} سکه جایزه گرفتی")
                Online.presence(p) { }
            } else dialog(a, p, session, j)
        }
    }

    private fun dialog(a: Activity, p: SharedPreferences, session: String, j: JSONObject) {
        if (!j.optBoolean("on")) return toast(a, "دعوت دوستان فعلاً غیرفعال است")
        val mine = j.optString("code")
        val box = LinearLayout(a)
        box.orientation = LinearLayout.VERTICAL
        box.addView(text(a, "کد دعوت تو"))
        box.addView(text(a, mine).apply { textSize = 30f; setTextColor(0xFFFFD54F.toInt()); setTextIsSelectable(true) })
        box.addView(text(a, "دوستت کد را وارد کند: او ${j.optInt("reward")} و تو ${j.optInt("inviter")} سکه می‌گیرید\nدعوت‌های تو: ${j.optInt("count")} از ${j.optInt("max")}"))
        val share = Glass.button(a, "📤 فرستادن کد", Glass.BTN_GREEN, 14f)
        share.setOnClickListener {
            val i = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, "بیا بیلیارد بازی کنیم! کد دعوت من: $mine\nدانلود بازی از بازار:\n${Update.link(a)}")
            a.startActivity(Intent.createChooser(i, "ارسال کد دعوت"))
        }
        box.addView(share)
        val used = j.optBoolean("used")
        val input = EditText(a)
        input.hint = "کد دعوت دوستت"
        input.inputType = InputType.TYPE_CLASS_NUMBER
        input.gravity = Gravity.CENTER
        input.setTextColor(-1)
        input.setHintTextColor(0x99FFFFFF.toInt())
        if (!used) box.addView(input)
        Glass.sheet(a, "🎁 دعوت دوستان", box, if (used) null else "ثبت کد", {
            // ارقام فارسی هم پذیرفته می‌شود
            val c = input.text.toString().map { Character.digit(it, 10) }.filter { it >= 0 }.joinToString("")
            if (c.isNotEmpty()) call(a, p, session, c)
        }, "بستن")
    }

    private fun text(a: Activity, s: String) = TextView(a).apply {
        text = s; textSize = 14f; setTextColor(-1); gravity = Gravity.CENTER
        setPadding(0, Ui.dp(a, 6), 0, Ui.dp(a, 6))
    }

    private fun toast(a: Activity, s: String) = Toast.makeText(a, s, Toast.LENGTH_LONG).show()
}
