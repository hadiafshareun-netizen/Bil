package com.billiards

import android.app.Activity
import android.app.Application
import android.app.Dialog
import android.content.Context
import android.graphics.*
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.WindowManager
import kotlin.math.min

/** حالت تعمیرات: صفحه‌ی شیشه‌ای با شمارش معکوس روی همه‌ی صفحه‌ها (جز بازیِ در جریان) */
object Maint : Application.ActivityLifecycleCallbacks {
    private var installed = false
    private var current: Activity? = null
    private var dialog: Dialog? = null
    private var on = false
    private var until = 0L
    private var msg = ""
    private var asked = 0L
    private val handler = Handler(Looper.getMainLooper())
    private val tick = object : Runnable {
        override fun run() { refresh(); handler.postDelayed(this, 1000) }
    }

    fun install(a: Activity) {
        if (installed) return
        installed = true
        val p = a.getSharedPreferences("b", Context.MODE_PRIVATE)
        on = p.getBoolean("mOn", false); until = p.getLong("mUntil", 0); msg = p.getString("mMsg", "").orEmpty()
        a.application.registerActivityLifecycleCallbacks(this)
    }

    private fun refresh() {
        val a = current ?: return
        if (on && until > 0 && System.currentTimeMillis() >= until) { on = false; asked = 0 }
        val now = System.nanoTime() / 1_000_000_000
        // هر دقیقه یک بار از سرور می‌پرسیم
        if (asked == 0L || now - asked >= 60) {
            asked = now
            Online.call("/status", null, null) { j, _ ->
                if (j == null) return@call
                on = j.optBoolean("maint")
                val left = j.optLong("left")
                until = if (left > 0) System.currentTimeMillis() + left else 0
                msg = j.optString("msg")
                a.getSharedPreferences("b", Context.MODE_PRIVATE).edit().putBoolean("mOn", on).putLong("mUntil", until).putString("mMsg", msg).apply()
            }
        }
        if (on && a !is GameActivity && !a.isFinishing) {
            if (dialog == null) show(a)
        } else hide()
    }

    private fun show(a: Activity) {
        val d = Dialog(a, android.R.style.Theme_Translucent_NoTitleBar)
        d.setContentView(Screen(a))
        d.setCancelable(false)
        d.window?.setLayout(-1, -1)
        if (Build.VERSION.SDK_INT >= 31) d.window?.let {
            it.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
            it.attributes = it.attributes.apply { blurBehindRadius = 60 }
        }
        d.show()
        dialog = d
    }

    private fun hide() { runCatching { dialog?.dismiss() }; dialog = null }

    private class Screen(c: Context) : View(c) {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }

        private fun line(c: Canvas, t: String, y: Float, size: Float, color: Int) {
            p.style = Paint.Style.FILL; p.color = color; p.textSize = size
            val max = width * 0.8f
            if (p.measureText(t) > max) p.textSize = size * max / p.measureText(t)
            c.drawText(t, width / 2f, y, p)
        }

        override fun onDraw(c: Canvas) {
            val w = width.toFloat(); val h = height.toFloat(); val u = min(w, h * 0.6f) / 20f
            val time = (System.nanoTime() / 1_000_000 % 100_000) / 1000f
            p.style = Paint.Style.FILL
            p.shader = LinearGradient(0f, 0f, w, h, intArrayOf(0xE6140F3C.toInt(), 0xE63D2A9A.toInt(), 0xE6082E3A.toInt()), null, Shader.TileMode.CLAMP)
            c.drawRect(0f, 0f, w, h, p)
            p.shader = null
            // توپ‌های نورانی شناور پشت شیشه
            for (i in 0..5) {
                p.color = intArrayOf(0x55FFD166, 0x555EE7FF, 0x55FF8FA3)[i % 3]
                c.drawCircle(w * (0.5f + 0.42f * kotlin.math.sin(time * 0.35f + i * 1.7f)), h * (0.5f + 0.42f * kotlin.math.cos(time * 0.27f + i * 2.3f)), u * (1.5f + i * 0.3f), p)
            }
            val card = RectF(w * 0.06f, h / 2f - u * 13f, w * 0.94f, h / 2f + u * 13f)
            p.color = 0x2EFFFFFF; c.drawRoundRect(card, u * 2, u * 2, p)
            p.style = Paint.Style.STROKE; p.strokeWidth = u * 0.12f; p.color = 0x66FFFFFF; c.drawRoundRect(card, u * 2, u * 2, p)
            val cy = h / 2f - u * 7f
            p.strokeWidth = u * 0.45f; p.strokeCap = Paint.Cap.ROUND
            p.color = 0xFFFFD166.toInt(); c.drawArc(w / 2 - u * 3.4f, cy - u * 3.4f, w / 2 + u * 3.4f, cy + u * 3.4f, time * 90f, 250f, false, p)
            p.color = 0xFF5EE7FF.toInt(); c.drawArc(w / 2 - u * 2.5f, cy - u * 2.5f, w / 2 + u * 2.5f, cy + u * 2.5f, -time * 140f, 200f, false, p)
            line(c, "🛠️", cy + u * 0.8f, u * 2.4f, -1)
            line(c, "در حال تعمیر و بهتر شدن", h / 2f - u * 1.2f, u * 1.5f, -1)
            val left = (until - System.currentTimeMillis()) / 1000
            if (left > 0) line(c, String.format("%02d:%02d:%02d", left / 3600, left / 60 % 60, left % 60), h / 2f + u * 3f, u * 3.2f, 0xFFFFD166.toInt())
            else line(c, "به‌زودی برمی‌گردیم", h / 2f + u * 2.6f, u * 1.8f, 0xFFFFD166.toInt())
            if (msg.isNotEmpty()) line(c, msg, h / 2f + u * 5.8f, u, 0xFF5EE7FF.toInt())
            line(c, "از این وقفه پوزش می‌خواهیم 🙏", h / 2f + u * 8.6f, u * 1.15f, -1)
            line(c, "از صبر و همراهی شما سپاسگزاریم 💛", h / 2f + u * 10.8f, u * 1.15f, -1)
            postInvalidateDelayed(33)
        }
    }

    override fun onActivityResumed(a: Activity) { current = a; handler.removeCallbacks(tick); handler.post(tick) }
    override fun onActivityPaused(a: Activity) { handler.removeCallbacks(tick); hide(); current = null }
    override fun onActivityCreated(a: Activity, b: Bundle?) {}
    override fun onActivityStarted(a: Activity) {}
    override fun onActivityStopped(a: Activity) {}
    override fun onActivitySaveInstanceState(a: Activity, b: Bundle) {}
    override fun onActivityDestroyed(a: Activity) {}
}
