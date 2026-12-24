package com.billiards

import android.app.Activity
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.credentials.*
import androidx.credentials.exceptions.GetCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import org.json.JSONObject
import java.util.concurrent.Executor

class OnlineActivity : Activity() {
    private lateinit var status: TextView
    private lateinit var col: LinearLayout
    private var matched = false
    private val prefs by lazy { getSharedPreferences("b", MODE_PRIVATE) }
    private val token get() = prefs.getString("token", null)

    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        Ui.fullscreen(this)
        col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL
        col.layoutDirection = View.LAYOUT_DIRECTION_RTL
        col.setPadding(Ui.dp(this, 18), Ui.dp(this, 44), Ui.dp(this, 18), Ui.dp(this, 26))
        val scroll = ScrollView(this)
        scroll.background = Glass.backdrop()
        scroll.addView(col)
        setContentView(scroll)
        show()
        token?.let { t -> Online.sync(prefs, t) { code -> if (code == 401) logout() } }
    }

    private fun add(v: View) {
        col.addView(v, LinearLayout.LayoutParams(-1, -2).apply { topMargin = Ui.dp(this@OnlineActivity, 12) })
    }

    private fun show() {
        col.removeAllViews()
        add(Ui.headerBlock(this, "بازی آنلاین", null))
        status = TextView(this)
        status.gravity = Gravity.CENTER
        status.setTextColor(0xFFFFE082.toInt())
        add(status)
        if (token == null) {
            val g = Glass.button(this, "ورود / ثبت‌نام با گوگل", Glass.BTN_GREEN, 16f)
            g.setOnClickListener { signIn() }
            add(g)
        } else {
            status.text = "شناسه بازیکن: ${prefs.getInt("pid", 0)}"
            val quick = Glass.button(this, "پیدا کردن حریف", Glass.BTN_GREEN, 16f)
            quick.setOnClickListener { play("") }
            add(quick)
            val code = EditText(this)
            code.hint = "کد اتاق دوستانه (عدد دلخواه مشترک)"
            code.inputType = InputType.TYPE_CLASS_NUMBER
            code.setTextColor(-1)
            code.setHintTextColor(0x99FFFFFF.toInt())
            add(code)
            val room = Glass.button(this, "ورود به اتاق دوستانه", Glass.BTN_BLUE, 16f)
            room.setOnClickListener {
                val c = code.text.toString().filter { it in '0'..'9' }
                if (c.isEmpty()) status.text = "کد اتاق را با اعداد انگلیسی وارد کنید" else play(c.take(12))
            }
            add(room)
            val stop = Glass.button(this, "لغو جستجو", Glass.BTN_GLASS, 15f)
            stop.setOnClickListener { Online.leave(); status.text = "لغو شد" }
            add(stop)
            val out = Glass.button(this, "خروج از حساب", Glass.BTN_GLASS, 14f)
            out.setOnClickListener { logout() }
            add(out)
        }
    }

    private fun logout() {
        Online.leave()
        prefs.edit().remove("token").apply()
        if (!isDestroyed) show()
    }

    private fun signIn() {
        status.text = "در حال اتصال به سرور…"
        Online.call("/config", null, null) { j, _ ->
            val id = j?.optString("clientId").orEmpty()
            if (isDestroyed) return@call
            if (id.isEmpty()) { status.text = "سرور در دسترس نیست یا تنظیم نشده است"; return@call }
            val req = GetCredentialRequest.Builder()
                .addCredentialOption(GetSignInWithGoogleOption.Builder(id).build()).build()
            CredentialManager.create(this).getCredentialAsync(this, req, null, Executor { runOnUiThread(it) },
                object : CredentialManagerCallback<GetCredentialResponse, GetCredentialException> {
                    override fun onResult(result: GetCredentialResponse) {
                        val c = result.credential
                        if (c is CustomCredential && c.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL)
                            login(GoogleIdTokenCredential.createFrom(c.data).idToken)
                        else status.text = "ورود ناموفق بود"
                    }
                    override fun onError(e: GetCredentialException) { status.text = "ورود ناموفق: ${e.message}" }
                })
        }
    }

    private fun login(idToken: String) {
        Online.call("/login", null, JSONObject().put("idToken", idToken)) { j, code ->
            if (j == null) status.text = "ورود ناموفق (خطای $code)"
            else {
                // اگر پیشرفتِ ذخیره‌شده روی حساب بیشتر از این گوشی است، برگردانده می‌شود
                val st = j.optJSONObject("stats")
                if (st != null && st.optInt("xp") > prefs.getInt("xp", 0))
                    prefs.edit().putInt("xp", st.optInt("xp")).putInt("wallet", st.optInt("wallet")).apply()
                prefs.edit().putString("token", j.getString("token")).putInt("pid", j.optInt("pid")).apply()
                token?.let { Online.sync(prefs, it) { } }
                if (!isDestroyed) show()
            }
        }
    }

    private fun play(room: String) {
        status.text = "منتظر حریف…"
        Online.play(token ?: return, room, { local ->
            matched = true
            startActivity(Ui.gameIntent(this, 1, local, 2))
            finish()
        }, { status.text = "اتصال برقرار نشد؛ اینترنت را بررسی کنید یا دوباره وارد شوید" })
    }

    override fun onDestroy() {
        super.onDestroy()
        if (!matched) Online.leave()
    }
}
