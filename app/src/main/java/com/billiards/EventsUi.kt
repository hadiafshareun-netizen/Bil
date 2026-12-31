package com.billiards

import android.animation.ObjectAnimator
import android.animation.PropertyValuesHolder
import android.app.Activity
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import org.json.JSONObject

/** صفحه‌ی رویدادها: حاضری، چالش‌ها و رویدادها */
class EventsUi(private val a: Activity, private val list: LinearLayout) {
    private val gold = 0xFFFFD54F.toInt()
    private fun dp(v: Int) = Ui.dp(a, v)
    private fun fa(n: Int) = n.toString().map { if (it in '0'..'9') '۰' + (it - '0') else it }.joinToString("")

    private fun bg(vararg colors: Long, r: Int = 22, stroke: Long = 0x40FFFFFF) =
        GradientDrawable(GradientDrawable.Orientation.TL_BR, IntArray(colors.size) { colors[it].toInt() }).apply {
            cornerRadius = dp(r).toFloat()
            setStroke(dp(if (stroke == 0xFFFFD54F) 3 else 1), stroke.toInt())
        }

    private fun text(s: String, size: Float, color: Int = -1, bold: Boolean = false) = TextView(a).apply {
        text = s
        textSize = size
        gravity = Gravity.CENTER
        setTextColor(color)
        if (bold) typeface = Typeface.DEFAULT_BOLD
        setPadding(0, dp(3), 0, dp(3))
    }

    private fun card(vararg colors: Long): LinearLayout {
        val c = LinearLayout(a)
        c.orientation = LinearLayout.VERTICAL
        c.background = bg(*colors)
        c.elevation = dp(8).toFloat()
        c.setPadding(dp(14), dp(14), dp(14), dp(14))
        list.addView(c, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(14) })
        // ورود نرم کارت‌ها پشت سر هم
        c.alpha = 0f
        c.translationY = dp(30).toFloat()
        c.animate().alpha(1f).translationY(0f).setStartDelay(list.childCount * 90L).setDuration(350).start()
        return c
    }

    fun show(j: JSONObject) {
        j.optJSONObject("attend")?.let { attendance(it) }
        val races = j.optJSONArray("races")
        if (races != null) for (i in 0 until races.length()) race(races.getJSONObject(i))
        val ch = j.optJSONArray("challenges")
        if (ch != null) for (i in 0 until ch.length()) challenge(ch.getJSONObject(i))
        event("📅 رویداد هفتگی", j.optString("week"), j.optInt("weekLeft"), 0xFF1565C0, 0xFF00897B)
        event("🌙 رویداد ماهانه", j.optString("month"), j.optInt("monthLeft"), 0xFF6A1B9A, 0xFF283593)
    }

    private fun attendance(o: JSONObject) {
        val rewards = o.getJSONArray("rewards")
        val done = o.optInt("done")
        val claimed = o.optBoolean("today")
        val c = card(0xFF2A1F6E, 0xFF4A2A8A)
        c.addView(text("🎁 حاضری روزانه", 20f, gold, true))
        c.addView(text("هر روز وارد شوید؛ سکه خودکار واریز می‌شود", 12f, 0xCCFFFFFF.toInt()))
        var row = LinearLayout(a)
        for (i in 0 until 7) {
            if (i == 0 || i == 4) {
                row = LinearLayout(a)
                row.layoutDirection = View.LAYOUT_DIRECTION_RTL
                c.addView(row, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
            }
            val got = i < done
            val next = i == done && !claimed
            val box = LinearLayout(a)
            box.orientation = LinearLayout.VERTICAL
            box.background = when {
                got -> bg(0xFF1DBF73, 0xFF08704A, r = 16)
                next -> bg(0xFF7B4DFF, 0xFF3D2A9A, r = 16, stroke = 0xFFFFD54F)
                i == 6 -> bg(0xFFFFB300, 0xFFE65100, r = 16)
                else -> bg(0x33FFFFFF, 0x14FFFFFF, r = 16)
            }
            box.setPadding(0, dp(8), 0, dp(8))
            box.addView(text(if (next) "امروز" else "روز ${fa(i + 1)}", 12f, if (next) gold else -1, next))
            box.addView(text(if (got) "✅" else if (i == 6) "👑" else "🪙", if (i == 6) 28f else 22f))
            box.addView(text(fa(rewards.getInt(i)), 14f, -1, true))
            row.addView(box, LinearLayout.LayoutParams(0, -2, if (i == 6) 2.08f else 1f).apply { setMargins(dp(3), 0, dp(3), 0) })
            if (next) ObjectAnimator.ofPropertyValuesHolder(box, PropertyValuesHolder.ofFloat("scaleX", 1f, 1.07f), PropertyValuesHolder.ofFloat("scaleY", 1f, 1.07f)).apply {
                duration = 700
                repeatCount = ObjectAnimator.INFINITE
                repeatMode = ObjectAnimator.REVERSE
                start()
            }
        }
    }

    private fun challenge(o: JSONObject) {
        val goal = o.getInt("goal")
        val have = o.getInt("have")
        val left = o.getInt("left")
        val won = have >= goal
        val c = if (won) card(0xFF0B8F5A, 0xFF065F46) else card(0xFFC2185B, 0xFF5E35B1)
        c.addView(text("🏆", 40f))
        c.addView(text(o.getString("title"), 21f, -1, true))
        c.addView(text("", 17f, gold, true).apply {
            text = Cards.prize(a, o.getInt("reward"), o.optInt("cards"))
            background = bg(0x66000000, 0x66000000)
            setPadding(dp(18), dp(6), dp(18), dp(6))
        }, LinearLayout.LayoutParams(-2, -2).apply { gravity = Gravity.CENTER_HORIZONTAL; topMargin = dp(6) })
        val bar = ProgressBar(a, null, android.R.attr.progressBarStyleHorizontal)
        bar.layoutDirection = View.LAYOUT_DIRECTION_RTL
        bar.max = goal * 100
        bar.progressTintList = ColorStateList.valueOf(gold)
        bar.progressBackgroundTintList = ColorStateList.valueOf(-1)
        bar.scaleY = 3f
        c.addView(bar, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12); bottomMargin = dp(8) })
        ObjectAnimator.ofInt(bar, "progress", have * 100).setDuration(900).start()
        c.addView(text(if (won) "✅ چالش انجام شد" else "${fa(have)} از ${fa(goal)} ${if (o.optString("type") == "cups") "جام" else "برد آنلاین"}", 15f, -1, true))
        rules(c, o)
        val time = if (left >= 24) "${fa(left / 24)} روز و ${fa(left % 24)} ساعت" else "${fa(left)} ساعت"
        c.addView(text("⏳ $time مانده", 13f, 0xDDFFFFFF.toInt()))
    }

    private fun rules(c: LinearLayout, o: JSONObject) {
        val list = mutableListOf<String>()
        if (o.optInt("minFee") > 0) list.add("فقط بازی با ورودی ${fa(o.getInt("minFee"))} سکه یا بیشتر")
        if (o.optInt("cap") > 0) list.add("روزانه حداکثر ${fa(o.getInt("cap"))} برد حساب می‌شود")
        list.addAll(o.optString("rules").lines().filter { it.isNotBlank() })
        if (list.isNotEmpty()) c.addView(text(list.joinToString("\n") { "• $it" }, 13f, 0xEEFFFFFF.toInt()))
    }

    private fun race(o: JSONObject) {
        val c = card(0xFFE65100, 0xFFAD1457)
        val prizes = o.getJSONArray("prizes")
        val left = o.getInt("left")
        c.addView(text("🏁 ${o.getString("title")}", 21f, -1, true))
        val gifts = o.optJSONArray("cardPrizes")
        for (n in 0 until prizes.length()) {
            val line = android.text.SpannableStringBuilder("${listOf("🥇", "🥈", "🥉").getOrElse(n) { "نفر ${fa(n + 1)}:" }}  ")
            line.append(Cards.prize(a, prizes.getInt(n), gifts?.optInt(n) ?: 0))
            c.addView(text("", 17f, gold, true).apply { text = line })
        }
        if (o.optBoolean("join")) entry(c, o)
        c.addView(text("جام‌های شما در این رویداد: ${fa(o.getInt("have"))}", 15f))
        if (!o.optBoolean("wait")) c.addView(text("⏳ ${fa(left / 24)} روز و ${fa(left % 24)} ساعت مانده • جایزه خودکار واریز می‌شود", 12f, 0xDDFFFFFF.toInt()))
        rules(c, o)
    }

    private fun entry(c: android.widget.LinearLayout, o: JSONObject) {
        val coins = o.optInt("costCoins"); val gold = o.optInt("costCards"); val min = o.optInt("min")
        var info = "ورودی: " + if (coins == 0 && gold == 0) "رایگان" else "${fa(coins)} سکه و ${fa(gold)} کارت طلایی"
        info += "\nثبت‌نام: ${fa(o.optInt("count"))}" + if (min > 0) " از ${fa(min)} نفر" else " نفر"
        if (o.optInt("startIn") > 0) info += "\nشروع تا ${fa(o.getInt("startIn"))} ساعت دیگر"
        c.addView(text(info, 15f))
        val joined = o.optBoolean("joined")
        if (!joined && o.optBoolean("closed")) return
        val b = android.widget.Button(a)
        b.text = if (joined) "✅ ثبت‌نام شده‌اید" else "ثبت‌نام"
        b.isEnabled = !joined
        b.setOnClickListener {
            val p = a.getSharedPreferences("b", android.content.Context.MODE_PRIVATE)
            val guest = p.getString("guest", null) ?: return@setOnClickListener
            if (Profile.wallet(p) < coins) { android.widget.Toast.makeText(a, "سکه کافی نیست", android.widget.Toast.LENGTH_LONG).show(); return@setOnClickListener }
            b.isEnabled = false
            Cards.call(p, "op=sync") { _ ->
                Online.call("/join?guest=$guest&id=${o.getString("id")}", null, null) { j, _ ->
                    a.runOnUiThread {
                        val ok = j?.optBoolean("ok") == true
                        if (ok && j!!.optBoolean("fresh")) Flow.add(p, "event", j.optInt("coins"))
                        if (ok && j!!.optBoolean("fresh")) p.edit().putInt("wallet", Profile.wallet(p) - j.optInt("coins")).putInt("cards", j.optInt("cards")).apply()
                        b.isEnabled = !ok
                        if (ok) Online.forget()
                        b.text = if (ok) "✅ ثبت‌نام شده‌اید" else "انجام نشد (کارت کافی یا اینترنت)"
                    }
                }
            }
        }
        c.addView(b)
    }

    private fun event(title: String, body: String, days: Int, from: Long, to: Long) {
        val c = card(from, to)
        c.addView(text(title, 18f, gold, true))
        c.addView(text(body.ifEmpty { "به‌زودی… منتظر باشید ✨" }, 15f))
        c.addView(text("⏳ ${fa(days)} روز مانده", 12f, 0xCCFFFFFF.toInt()))
    }
}
