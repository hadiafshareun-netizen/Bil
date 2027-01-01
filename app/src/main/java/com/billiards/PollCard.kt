package com.billiards

import android.app.Activity
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.view.Gravity
import android.view.View
import android.widget.*
import org.json.JSONObject

/** کارت شیشه‌ای نظرسنجی: انتخاب، ثبت یک‌باره و نمایش نتایج */
class PollCard(private val a: Activity, private val guest: String) {
    private val box = LinearLayout(a)

    private fun shape(color: Int, stroke: Int = 0) = GradientDrawable().apply { setColor(color); cornerRadius = 32f; if (stroke != 0) setStroke(3, stroke) }

    private fun add(v: View, top: Int = 12, height: Int = -2) = box.addView(v, LinearLayout.LayoutParams(-1, height).apply { topMargin = top })

    private fun text(t: String, size: Float = 15f, color: Int = -1) = TextView(a).also { it.text = t; it.textSize = size; it.setTextColor(color) }

    private fun chip(t: String) = text(t).also { it.gravity = Gravity.CENTER; it.setPadding(24, 22, 24, 22); it.background = shape(0x22FFFFFF, 0x44FFFFFF) }

    private fun paint(v: View, on: Boolean) { v.background = if (on) shape(0x665EE7FF, 0xFF5EE7FF.toInt()) else shape(0x22FFFFFF, 0x44FFFFFF) }

    fun make(x: JSONObject): View {
        box.orientation = LinearLayout.VERTICAL
        box.layoutDirection = View.LAYOUT_DIRECTION_RTL
        box.setPadding(36, 28, 36, 32)
        box.background = shape(0x553D2A9A, 0x885EE7FF.toInt())
        draw(x)
        return box
    }

    private fun draw(x: JSONObject) {
        box.removeAllViews()
        val type = x.getString("type")
        val opts = x.getJSONArray("opts")
        val voted = x.getBoolean("voted")
        val ended = x.getBoolean("ended")
        val left = (x.optLong("end") - System.currentTimeMillis()) / 60000
        val time = when {
            ended -> "پایان‌یافته"
            x.optLong("end") == 0L -> "باز"
            left >= 60 -> "${left / 60} ساعت مانده"
            else -> "${left.coerceAtLeast(1)} دقیقه مانده"
        }
        add(text("📊 نظرسنجی  •  $time  •  ${x.getInt("n")} رأی", 12f, 0xFFFFD166.toInt()), 0)
        add(text(x.getString("q"), 18f))
        if (x.optString("desc").isNotEmpty()) add(text(x.getString("desc"), 13f, 0xCCFFFFFF.toInt()), 4)
        val mine = x.optString("mine").split(",")
        if (voted || ended) {
            results(x, type, mine)
            add(text(if (voted) "✅ رأی شما ثبت شده است" else "رأی‌گیری تمام شده", 13f, 0xFF5EE7FF.toInt()))
            return
        }
        if (x.getBoolean("results")) results(x, type, mine)
        val min = x.getInt("min")
        val max = x.getInt("max")
        val picked = LinkedHashSet<Int>()
        var answer: () -> String? = { picked.takeIf { it.size >= (if (type == "multi") min else 1) }?.joinToString(",") }
        when (type) {
            "text" -> {
                val input = EditText(a)
                input.setTextColor(-1)
                input.hint = "نظر شما (حداکثر ۳۰۰ حرف)"
                input.setHintTextColor(0x99FFFFFF.toInt())
                input.filters = arrayOf(android.text.InputFilter.LengthFilter(300))
                add(input)
                answer = { input.text.toString().trim().ifEmpty { null } }
            }
            "number" -> {
                val label = text("$min", 28f, 0xFFFFD166.toInt())
                label.gravity = Gravity.CENTER
                val bar = SeekBar(a)
                bar.max = max - min
                bar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(s: SeekBar, p: Int, user: Boolean) { label.text = "${min + p}" }
                    override fun onStartTrackingTouch(s: SeekBar) {}
                    override fun onStopTrackingTouch(s: SeekBar) {}
                })
                add(label)
                add(bar)
                answer = { "${min + bar.progress}" }
            }
            "stars" -> {
                val row = LinearLayout(a)
                row.layoutDirection = View.LAYOUT_DIRECTION_LTR
                val stars = (0 until opts.length()).map { text("☆", 30f, 0xFFFFD166.toInt()).also { s -> s.gravity = Gravity.CENTER } }
                stars.forEachIndexed { i, s ->
                    row.addView(s, LinearLayout.LayoutParams(0, -2, 1f))
                    s.setOnClickListener { picked.clear(); picked.add(i); stars.forEachIndexed { j, o -> o.text = if (j <= i) "★" else "☆" } }
                }
                add(row)
            }
            else -> {
                if (type == "multi") add(text("بین $min تا $max گزینه انتخاب کنید", 12f, 0xCCFFFFFF.toInt()))
                val chips = (0 until opts.length()).map { chip(opts.getString(it)) }
                chips.forEachIndexed { i, v ->
                    add(v)
                    v.setOnClickListener {
                        if (type != "multi") { picked.clear(); picked.add(i) }
                        else if (!picked.remove(i)) {
                            if (picked.size < max) picked.add(i) else toast("حداکثر $max گزینه")
                        }
                        chips.forEachIndexed { j, c -> paint(c, j in picked) }
                    }
                }
            }
        }
        val send = chip("🗳️ ثبت رأی (فقط یک بار)")
        send.background = shape(0xFF2979FF.toInt())
        add(send, 24)
        send.setOnClickListener {
            val value = answer() ?: return@setOnClickListener toast("اول انتخاب کنید")
            send.isEnabled = false
            Online.call("/vote?guest=$guest&id=${x.getString("id")}&a=${Uri.encode(value)}", null, null) { j, _ ->
                val poll = j?.optJSONObject("poll")
                if (poll != null) draw(poll)
                else { send.isEnabled = true; toast(j?.optString("error") ?: "ثبت نشد؛ اینترنت را بررسی کنید") }
            }
        }
    }

    private fun results(x: JSONObject, type: String, mine: List<String>) {
        if (!x.getBoolean("results")) return
        if (type == "number" || type == "stars") add(text("میانگین: ${String.format("%.1f", x.optDouble("avg"))}", 16f, 0xFFFFD166.toInt()))
        val opts = x.getJSONArray("opts")
        val counts = x.getJSONArray("counts")
        val n = x.getInt("n").coerceAtLeast(1)
        for (i in 0 until opts.length()) {
            val percent = counts.optInt(i) * 100 / n
            add(text("${if (i.toString() in mine) "✔ " else ""}${opts.getString(i)}  —  $percent٪"))
            val bar = LinearLayout(a)
            bar.background = shape(0x22FFFFFF)
            val fill = View(a)
            fill.background = shape(0xFF5EE7FF.toInt())
            bar.weightSum = 100f
            bar.addView(fill, LinearLayout.LayoutParams(0, -1, percent.toFloat()))
            add(bar, 6, 18)
        }
    }

    private fun toast(t: String) = Toast.makeText(a, t, Toast.LENGTH_SHORT).show()
}
