package com.billiards

import android.app.Activity
import android.content.SharedPreferences
import android.graphics.BitmapFactory
import android.widget.*
import org.json.JSONObject

/** کارت طلایی: با سکه خریده می‌شود یا جایزه است و می‌شود با آن میز و چوب گرفت */
object Cards {
    fun count(p: SharedPreferences) = p.getInt("cards", 0)
    private fun cfg(p: SharedPreferences) = JSONObject(p.getString("cardcfg", null) ?: "{}")
    fun cost(p: SharedPreferences, id: String) = cfg(p).optJSONObject("items")?.optInt(id) ?: 0

    /** «۱۰۰ 🪙» و اگر کارت داشت «۲ [تصویر کارت]»؛ بخش صفر نشان داده نمی‌شود */
    fun prize(a: Activity, coins: Int, cards: Int): CharSequence {
        val out = android.text.SpannableStringBuilder()
        if (coins > 0) out.append("\u200F$coins 🪙")
        if (cards > 0) {
            if (out.isNotEmpty()) out.append("  +  ")
            out.append("\u200F$cards  ")
            val icon = a.assets.open("goldcard.webp").use { android.graphics.drawable.BitmapDrawable(a.resources, BitmapFactory.decodeStream(it)) }
            icon.setBounds(0, 0, Ui.dp(a, 17), Ui.dp(a, 23))
            out.append("▮", android.text.style.ImageSpan(icon), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        return out
    }

    /** موجودی از سرور؛ op یکی از sync ،buy ،use */
    fun call(p: SharedPreferences, query: String, done: (Boolean) -> Unit = {}) {
        val guest = p.getString("guest", null) ?: return done(false)
        Online.call("/card?guest=$guest&have=${count(p)}&$query", null, null) { j, _ ->
            if (j != null) p.edit().putInt("cards", j.optInt("cards")).apply()
            done(j?.optBoolean("ok") == true)
        }
    }

    private fun fail(a: Activity) = Toast.makeText(a, "انجام نشد؛ اینترنت را بررسی کنید", Toast.LENGTH_LONG).show()

    private fun image(a: Activity) = ImageView(a).apply {
        a.assets.open("goldcard.webp").use { setImageBitmap(BitmapFactory.decodeStream(it)) }
        adjustViewBounds = true
    }

    /** نوار موجودی کارت و دکمه‌ی خرید کارت با سکه */
    fun bar(a: Activity, p: SharedPreferences, done: () -> Unit): LinearLayout {
        val row = LinearLayout(a)
        row.gravity = android.view.Gravity.CENTER_VERTICAL
        row.layoutDirection = android.view.View.LAYOUT_DIRECTION_RTL
        row.background = Glass.panel(a, 22)
        row.setPadding(Ui.dp(a, 12), Ui.dp(a, 8), Ui.dp(a, 12), Ui.dp(a, 8))
        row.addView(image(a), LinearLayout.LayoutParams(Ui.dp(a, 40), Ui.dp(a, 54)))
        val t = TextView(a).apply { text = "کارت طلایی: ${count(p)}"; textSize = 16f; setTextColor(0xFFFFD54F.toInt()); setPadding(Ui.dp(a, 10), 0, Ui.dp(a, 10), 0) }
        row.addView(t, LinearLayout.LayoutParams(0, -2, 1f))
        val n = cfg(p).optInt("n")
        val coins = cfg(p).optInt("coins")
        if (n > 0 && coins > 0) {
            val b = Glass.button(a, "خرید $n کارت\n$coins سکه", Glass.BTN_GOLD, 12f)
            b.setOnClickListener {
                Pop.show(a, "خرید کارت طلایی", msg = "$n کارت با $coins سکه بخرید؟", buttons = listOf(
                    Triple("خرید", Pop.GREEN, {
                        if (Profile.wallet(p) < coins) Toast.makeText(a, "سکه کافی نیست", Toast.LENGTH_LONG).show()
                        else call(p, "op=buy") { ok ->
                            if (ok) { Flow.add(p, "card", coins); p.edit().putInt("wallet", Profile.wallet(p) - coins).apply(); done() } else fail(a)
                        }
                    }),
                    Triple("انصراف", Pop.RED, { })))
            }
            row.addView(b)
        }
        return row
    }

    fun buy(a: Activity, p: SharedPreferences, id: String, done: () -> Unit) {
        val need = cost(p, id)
        Pop.show(a, "دریافت با کارت طلایی", msg = "این وسیله $need کارت می‌خواهد. کارت‌های شما: ${count(p)}", buttons = listOf(
            Triple("دریافت", Pop.GREEN, {
                if (count(p) < need) Toast.makeText(a, "کارت کافی نیست", Toast.LENGTH_LONG).show()
                else call(p, "op=use&item=$id") { ok ->
                    if (ok) { p.edit().putBoolean("own_$id", true).apply(); done() } else fail(a)
                }
            }),
            Triple("انصراف", Pop.RED, { })))
    }
}
