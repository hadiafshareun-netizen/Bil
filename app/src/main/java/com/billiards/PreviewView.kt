package com.billiards

import android.content.Context
import android.graphics.*
import android.view.View
import kotlin.math.*

/**
 * پیش‌نمایش سینمایی: دوربین دور میز یا چوب می‌چرخد و روی جزئیات زوم می‌کند،
 * بعد از چند ثانیه نمای کامل نشان داده می‌شود.
 */
class PreviewView(ctx: Context, private val bmp: Bitmap, private val cue: Boolean) : View(ctx) {

    private class Key(val t: Float, val rx: Float, val ry: Float, val rz: Float, val zoom: Float, val fx: Float, val fy: Float)

    private val cam = Camera()
    private val m = Matrix()
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Typeface.DEFAULT_BOLD; textAlign = Paint.Align.CENTER }
    private var t0 = System.nanoTime()
    var onFinished: (() -> Unit)? = null
    private var sent = false
    private val keys: List<Key>
    private val caps: List<Pair<Float, String>>
    val total: Float
    private var accent = 0xFF40C4FF.toInt()
    private val rnd = java.util.Random(5)
    private val sx = FloatArray(50) { rnd.nextFloat() }
    private val sy = FloatArray(50) { rnd.nextFloat() }
    private val sp = FloatArray(50) { rnd.nextFloat() * 6.28f }

    init {
        if (!cue) {
            keys = listOf(
                Key(0f, 62f, 0f, 0f, 0.80f, 0.5f, 0.5f),
                Key(1.3f, 54f, -20f, 0f, 1.0f, 0.5f, 0.5f),
                Key(2.6f, 40f, 22f, 0f, 2.0f, 0.10f, 0.16f),
                Key(4.0f, 46f, 0f, 0f, 1.9f, 0.5f, 0.10f),
                Key(5.4f, 40f, -22f, 0f, 2.0f, 0.90f, 0.86f),
                Key(6.8f, 22f, 0f, 0f, 1.25f, 0.5f, 0.5f),
                Key(7.8f, 0f, 0f, 0f, 1.0f, 0.5f, 0.5f)
            )
            caps = listOf(0.3f to "نمای کلی میز", 1.9f to "جزئیات جیب‌ها", 3.3f to "نقش‌های روی لبه",
                4.7f to "گوشه‌های پرکار", 6.4f to "✨ این هم نمای کامل")
            total = 7.8f
        } else {
            keys = listOf(
                Key(0f, 50f, -35f, -18f, 1.0f, 0.5f, 0.5f),
                Key(1.3f, 22f, 15f, -6f, 4.5f, 0.5f, 0.05f),
                Key(2.8f, 8f, -12f, 0f, 4.0f, 0.5f, 0.30f),
                Key(4.2f, 0f, 14f, 0f, 4.0f, 0.5f, 0.56f),
                Key(5.6f, 10f, -16f, 0f, 4.5f, 0.5f, 0.88f),
                Key(7.0f, 12f, 0f, -14f, 1.2f, 0.5f, 0.5f),
                Key(8.0f, 0f, 0f, -14f, 1.1f, 0.5f, 0.5f)
            )
            caps = listOf(0.3f to "نمای کلی چوب", 1.5f to "نوک و فرول", 3.0f to "بدنه نقش‌دار",
                4.4f to "دسته ضدلغزش", 5.8f to "انتهای تزئینی", 7.0f to "✨ این هم نمای کامل")
            total = 8.0f
        }
        try {
            val one = Bitmap.createScaledBitmap(bmp, 1, 1, true).getPixel(0, 0)
            val a = Color.alpha(one).coerceAtLeast(60)
            val r = (Color.red(one) * 255 / a).coerceIn(0, 255)
            val g = (Color.green(one) * 255 / a).coerceIn(0, 255)
            val b = (Color.blue(one) * 255 / a).coerceIn(0, 255)
            accent = Color.rgb((r + 255 * 0.3f).toInt().coerceAtMost(255), (g + 255 * 0.3f).toInt().coerceAtMost(255), (b + 255 * 0.3f).toInt().coerceAtMost(255))
        } catch (e: Exception) { }
    }

    fun replay() { t0 = System.nanoTime(); sent = false; invalidate() }

    private fun ease(x: Float) = x * x * (3f - 2f * x)
    private fun lerp(a: Float, b: Float, t: Float) = a + (b - a) * t

    private fun pose(t: Float): Key {
        if (t >= keys.last().t) return keys.last()
        var i = 0
        while (i < keys.size - 2 && t >= keys[i + 1].t) i++
        val a = keys[i]; val b = keys[i + 1]
        val u = ease(((t - a.t) / (b.t - a.t)).coerceIn(0f, 1f))
        return Key(t, lerp(a.rx, b.rx, u), lerp(a.ry, b.ry, u), lerp(a.rz, b.rz, u),
            lerp(a.zoom, b.zoom, u), lerp(a.fx, b.fx, u), lerp(a.fy, b.fy, u))
    }

    private fun ca(col: Int, f: Float): Int {
        val a = ((col ushr 24) * f).toInt().coerceIn(0, 255)
        return (col and 0x00FFFFFF) or (a shl 24)
    }

    override fun onDraw(c: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val t = (System.nanoTime() - t0) / 1e9f

        // صحنه
        p.reset(); p.isAntiAlias = true
        p.shader = LinearGradient(0f, 0f, 0f, h, 0xFF120A33.toInt(), 0xFF050B1E.toInt(), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, w, h, p)
        val glow = 0.75f + 0.25f * sin(t * 2f)
        p.reset(); p.isAntiAlias = true
        p.shader = RadialGradient(w / 2, h * 0.5f, max(w, h) * 0.65f, ca(accent, 0.38f * glow), ca(accent, 0f), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, w, h, p)
        for (i in sx.indices) {
            val a = abs(sin(t * 1.3f + sp[i]))
            p.reset(); p.isAntiAlias = true; p.color = ca(Color.WHITE, a * 0.7f)
            c.drawCircle(sx[i] * w, ((sy[i] * h) - t * 12f * (0.5f + sy[i]) + h * 3) % h, 1.5f + 2f * a, p)
        }

        val bw = bmp.width.toFloat()
        val bh = bmp.height.toFloat()
        val fit = if (cue) w * 0.9f / bh else min(w * 0.88f / bw, h * 0.66f / bh)
        val ps = pose(min(t, total))
        val breathe = if (t > total) 1f + 0.012f * sin((t - total) * 2.2f) else 1f

        c.save()
        c.translate(w / 2, h * 0.5f)
        cam.save()
        cam.setLocation(0f, 0f, -40f)
        cam.rotateX(ps.rx)
        cam.rotateY(ps.ry)
        cam.getMatrix(m)
        cam.restore()
        c.concat(m)
        c.rotate(ps.rz)
        c.scale(fit * ps.zoom * breathe, fit * ps.zoom * breathe)
        if (cue) c.rotate(-90f)
        c.translate(-(ps.fx - 0.5f) * bw, -(ps.fy - 0.5f) * bh)

        // سایه زیر جسم
        p.reset(); p.isAntiAlias = true
        val sw = if (cue) bw * 1.4f else bw * 0.55f
        p.shader = RadialGradient(0f, bh * 0.1f, if (cue) bh * 0.55f else bw * 0.62f, 0x66000000, 0x00000000, Shader.TileMode.CLAMP)
        c.save(); c.scale(1f, if (cue) 0.12f else 0.45f)
        c.drawCircle(0f, if (cue) 0f else bh * 0.9f, if (cue) bh * 0.55f else bw * 0.62f, p)
        c.restore()

        // خود جسم + برق متحرک
        val layer = c.saveLayer(-bw / 2, -bh / 2, bw / 2, bh / 2, null)
        p.reset(); p.isAntiAlias = true; p.isFilterBitmap = true
        c.drawBitmap(bmp, -bw / 2, -bh / 2, p)
        val band = ((t * 0.42f) % 1.9f - 0.45f)
        p.reset()
        p.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP)
        if (!cue) {
            val x = (band - 0.5f) * bw * 1.25f
            p.shader = LinearGradient(x - bw * 0.10f, -bh / 2, x + bw * 0.10f, bh / 2,
                intArrayOf(0x00FFFFFF, 0x88FFFFFF.toInt(), 0x00FFFFFF), floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP)
        } else {
            val y = (band - 0.5f) * bh * 1.25f
            p.shader = LinearGradient(-bw / 2, y - bh * 0.05f, bw / 2, y + bh * 0.05f,
                intArrayOf(0x00FFFFFF, 0xAAFFFFFF.toInt(), 0x00FFFFFF), floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP)
        }
        c.drawRect(-bw / 2, -bh / 2, bw / 2, bh / 2, p)
        c.restoreToCount(layer)
        c.restore()

        // نوارهای سینمایی که آخر فیلم کنار می‌روند
        val barH = h * 0.075f * (1f - ease(((t - (total - 0.7f)) / 0.7f).coerceIn(0f, 1f)))
        if (barH > 0.5f) {
            p.reset(); p.color = Color.BLACK
            c.drawRect(0f, 0f, w, barH, p); c.drawRect(0f, h - barH, w, h, p)
        }
        // نوار پیشرفت
        if (t < total) {
            p.reset(); p.color = accent
            c.drawRect(0f, barH, w * (t / total), barH + 4f, p)
        }
        // زیرنویس
        var ci = -1
        for ((i, e) in caps.withIndex()) if (t >= e.first) ci = i
        if (ci >= 0) {
            val e = caps[ci]
            val a = ease(((t - e.first) / 0.35f).coerceIn(0f, 1f))
            tp.textSize = h * 0.05f
            val tw = tp.measureText(e.second)
            val cy = h - h * 0.11f - barH * 0.2f
            p.reset(); p.isAntiAlias = true; p.color = ca(0xCC050B1E.toInt(), a)
            c.drawRoundRect(w / 2 - tw / 2 - 30f, cy - tp.textSize * 0.9f, w / 2 + tw / 2 + 30f, cy + tp.textSize * 0.55f, 40f, 40f, p)
            p.style = Paint.Style.STROKE; p.strokeWidth = 3f; p.color = ca(accent, a)
            c.drawRoundRect(w / 2 - tw / 2 - 30f, cy - tp.textSize * 0.9f, w / 2 + tw / 2 + 30f, cy + tp.textSize * 0.55f, 40f, 40f, p)
            tp.color = ca(Color.WHITE, a)
            c.drawText(e.second, w / 2, cy, tp)
        }
        if (t >= total && !sent) { sent = true; onFinished?.invoke() }
        postInvalidateOnAnimation()
    }
}
