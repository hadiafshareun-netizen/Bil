package com.billiards

import android.content.Context
import android.graphics.*
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import kotlin.math.*

/** پرده‌ی متحرک جستجوی حریف */
class SearchView(ctx: Context, private val info: String, private val onCancel: () -> Unit) : View(ctx) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val start = SystemClock.elapsedRealtime()
    private val button = RectF()
    private val colors = intArrayOf(0xFFFFC107.toInt(), 0xFF2962FF.toInt(), 0xFFE53935.toInt(), 0xFF7B1FA2.toInt(), 0xFFFF6D00.toInt(), 0xFF00A152.toInt())

    private fun text(c: Canvas, s: String, x: Float, y: Float, size: Float, color: Int) {
        p.style = Paint.Style.FILL; p.color = color; p.textSize = size
        p.textAlign = Paint.Align.CENTER; p.typeface = Typeface.DEFAULT_BOLD
        c.drawText(s, x, y, p)
    }

    private fun ball(c: Canvas, x: Float, y: Float, r: Float, color: Int, label: String) {
        p.style = Paint.Style.FILL; p.color = color; c.drawCircle(x, y, r, p)
        p.color = Color.WHITE; c.drawCircle(x, y, r * 0.52f, p)
        text(c, label, x, y + r * 0.24f, r * 0.68f, Color.BLACK)
        p.color = 0x66FFFFFF; c.drawCircle(x - r * 0.42f, y - r * 0.45f, r * 0.18f, p)
    }

    override fun onDraw(c: Canvas) {
        val w = width.toFloat(); val h = height.toFloat()
        val t = (SystemClock.elapsedRealtime() - start) / 1000f
        c.drawColor(0xF2060B22.toInt())
        val cx = w / 2; val cy = h * 0.42f; val rad = w * 0.36f
        // موج‌های رادار
        p.style = Paint.Style.STROKE; p.strokeWidth = w * 0.006f
        for (k in 0..2) {
            val f = (t * 0.5f + k / 3f) % 1f
            p.color = 0xFF40C4FF.toInt(); p.alpha = ((1f - f) * 200).toInt()
            c.drawCircle(cx, cy, rad * (0.25f + f), p)
        }
        p.alpha = 255; p.style = Paint.Style.FILL
        p.shader = SweepGradient(cx, cy, intArrayOf(0x0040C4FF, 0x8840C4FF.toInt()), null)
        c.save(); c.rotate(t * 150f, cx, cy); c.drawCircle(cx, cy, rad, p); c.restore()
        p.shader = null
        for (i in colors.indices) {
            val a = t * 1.6f + i * (2 * PI.toFloat() / colors.size)
            ball(c, cx + cos(a) * rad * 0.82f, cy + sin(a) * rad * 0.82f, w * 0.045f, colors[i], "${i + 1}")
        }
        ball(c, cx, cy, w * 0.13f * (1f + 0.06f * sin(t * 4f)), 0xFF111318.toInt(), "8")
        text(c, "در جستجوی حریف" + ".".repeat((t * 2).toInt() % 4), cx, h * 0.68f, w * 0.062f, Color.WHITE)
        val s = t.toInt()
        text(c, "%d:%02d".format(s / 60, s % 60), cx, h * 0.73f, w * 0.05f, 0xFFFFE082.toInt())
        text(c, info, cx, h * 0.775f, w * 0.04f, 0xFFB0BEC5.toInt())
        button.set(w * 0.25f, h * 0.83f, w * 0.75f, h * 0.83f + w * 0.13f)
        p.style = Paint.Style.FILL; p.color = 0xFFC62828.toInt()
        c.drawRoundRect(button, button.height() / 2, button.height() / 2, p)
        text(c, "✕  لغو جستجو", cx, button.centerY() + w * 0.016f, w * 0.045f, Color.WHITE)
        postInvalidateOnAnimation()
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (e.actionMasked == MotionEvent.ACTION_UP && button.contains(e.x, e.y)) onCancel()
        return true   // لمس به صفحه‌ی زیرین نمی‌رسد
    }
}
