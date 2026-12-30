package com.billiards

import android.app.Activity
import android.app.Dialog
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.*
import org.json.JSONObject

/** ارتباط با ما: پیام به مدیریت (با جیمیل، روزی یک بار) و لینک‌هایی که مدیر در پنل می‌گذارد */
object Contact {
    private val names = linkedMapOf("telegram" to "✈️ تلگرام", "instagram" to "📸 اینستاگرام", "youtube" to "▶️ یوتیوب",
        "whatsapp" to "💬 واتساپ", "eitaa" to "🟠 ایتا", "rubika" to "🟣 روبیکا", "bale" to "🟢 بله", "soroush" to "🔵 سروش", "site" to "🌐 وب‌سایت")

    private fun toast(a: Activity, s: String) = Toast.makeText(a, s, Toast.LENGTH_LONG).show()

    fun open(a: Activity) {
        val list = LinearLayout(a)
        list.orientation = LinearLayout.VERTICAL
        fun add(label: String, kind: Int, run: () -> Unit) {
            val b = Glass.button(a, label, kind, 15f)
            b.setOnClickListener { run() }
            list.addView(b, LinearLayout.LayoutParams(-1, -2).apply { topMargin = Ui.dp(a, 8) })
        }
        add("📨 پیام به مدیریت", Glass.BTN_GREEN) { write(a) }
        Pop.show(a, "ارتباط با ما", list, x = true)
        Online.call("/contact", null, null) { j, _ ->
            val links = j?.optJSONObject("links") ?: return@call
            for ((key, label) in names) {
                val url = links.optString(key)
                if (url.startsWith("https://")) add(label, Glass.BTN_BLUE) {
                    try { a.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                    catch (e: android.content.ActivityNotFoundException) { toast(a, "برنامه‌ای برای باز کردن لینک نیست") }
                }
            }
        }
    }

    private fun write(a: Activity) {
        val session = a.getSharedPreferences("b", Context.MODE_PRIVATE).getString("session", null)
            ?: return toast(a, "برای ارسال پیام، اول از بخش بازی آنلاین با جیمیل وارد شوید")
        val input = EditText(a)
        input.hint = "پیام خود را بنویسید"
        input.setTextColor(-1)
        input.setHintTextColor(0x99FFFFFF.toInt())
        input.minLines = 3
        input.filters = arrayOf(android.text.InputFilter.LengthFilter(500))
        var dlg: Dialog? = null
        val send = Glass.button(a, "ارسال", Glass.BTN_GREEN, 15f)
        send.setOnClickListener {
            val text = input.text.toString().trim()
            if (text.isEmpty()) return@setOnClickListener
            send.isEnabled = false
            Online.call("/contact", null, JSONObject().put("session", session).put("text", text)) { _, code ->
                send.isEnabled = true
                when (code) {
                    200 -> { dlg?.dismiss(); toast(a, "پیام شما ارسال شد") }
                    429 -> toast(a, "امروز یک پیام فرستاده‌اید؛ فردا دوباره امتحان کنید")
                    401 -> toast(a, "دوباره با جیمیل وارد شوید")
                    else -> toast(a, "ارسال نشد؛ اینترنت را بررسی کنید")
                }
            }
        }
        val box = LinearLayout(a)
        box.orientation = LinearLayout.VERTICAL
        box.addView(input)
        box.addView(send)
        dlg = Pop.show(a, "📨 پیام به مدیریت", box, "روزی یک پیام", x = true)
    }
}
