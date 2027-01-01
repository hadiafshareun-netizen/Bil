package com.billiards

import android.content.Context
import android.graphics.*
import android.view.View
import kotlin.math.*

/** آواتارهای انیمیشنی پروفایل (هشت شخصیت) — همه با کد کشیده می‌شوند. */
object AvatarArt {
    val NAMES = arrayOf("ربات", "سایه", "فضانورد", "روباه", "جغد دانا", "جادوگر", "فرمانده طلایی", "گیمر", "ملکه‌ی یخ", "ملکه‌ی جنگجو", "نگهبان ستاره", "بیگانه", "نقاب سرخ")
    const val COUNT = 13
    var res: android.content.res.Resources? = null
    private val cache = HashMap<Int, Bitmap>()
    var photo: Bitmap? = null   // عکس انتخابی بازیکن از گالری
    var oppPhoto: Bitmap? = null   // عکسی که حریف فرستاده
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()
    private val rf = RectF()

    private fun k(v: Long) = v.toInt()
    private fun ca(col: Int, f: Float): Int {
        val a = ((col ushr 24) * f).toInt().coerceIn(0, 255)
        return (col and 0x00FFFFFF) or (a shl 24)
    }
    private fun reset() { p.reset(); p.isAntiAlias = true }
    private fun fill(col: Int) { reset(); p.color = col }
    private fun rr(c: Canvas, l: Float, t: Float, r: Float, b: Float, rad: Float) { rf.set(l, t, r, b); c.drawRoundRect(rf, rad, rad, p) }
    private fun oval(c: Canvas, l: Float, t: Float, r: Float, b: Float) { rf.set(l, t, r, b); c.drawOval(rf, p) }
    private fun grad(y0: Float, y1: Float, a: Int, b: Int) { p.shader = LinearGradient(0f, y0, 0f, y1, a, b, Shader.TileMode.CLAMP) }
    private fun blink(t: Float, off: Float = 0f): Float { val m = (t + off) % 4.2f; return if (m > 4.05f) 0.12f else 1f }

    /** رسم آواتار id در دایره‌ای به مرکز (cx,cy) و شعاع r */
    fun draw(c: Canvas, id: Int, cx: Float, cy: Float, r: Float, t: Float) {
        c.save()
        c.translate(cx, cy)
        c.scale(r / 100f, r / 100f)
        path.reset(); path.addCircle(0f, 0f, 100f, Path.Direction.CW)
        c.clipPath(path)
        when (id) {
            -1 -> photoAv(c, t, photo)
            -2 -> photoAv(c, t, oppPhoto)
            else -> photoAv(c, t, builtin(id))
        }
        c.restore()
        // قاب
        reset(); p.style = Paint.Style.STROKE; p.strokeWidth = r * 0.07f
        p.shader = SweepGradient(cx, cy, intArrayOf(k(0xFF40C4FF), k(0xFF7C4DFF), k(0xFFE040FB), k(0xFF40C4FF)), null)
        c.drawCircle(cx, cy, r - r * 0.035f, p)
    }

    private fun bg(c: Canvas, a: Int, b: Int) {
        reset(); p.shader = RadialGradient(0f, -20f, 150f, a, b, Shader.TileMode.CLAMP)
        c.drawRect(-100f, -100f, 100f, 100f, p)
    }

    private fun sparkles(c: Canvas, t: Float, col: Int, n: Int) {
        for (i in 0 until n) {
            val a = t * 0.6f + i * 6.283f / n
            val rad = 78f + 10f * sin(t * 1.3f + i)
            val x = cos(a) * rad; val y = sin(a) * rad * 0.8f - 6f
            val s = 2.5f + 2.5f * abs(sin(t * 2f + i * 1.7f))
            reset(); p.color = ca(col, 0.5f + 0.5f * abs(sin(t * 2f + i)))
            c.drawCircle(x, y, s, p)
        }
    }

    private fun photoAv(c: Canvas, t: Float, src: Bitmap?) {
        bg(c, k(0xFF0B1F6B), k(0xFF040A28))
        val b = src ?: return
        reset(); p.isFilterBitmap = true
        rf.set(-100f, -100f, 100f, 100f)
        c.drawBitmap(b, null, rf, p)
    }

    private val ids = intArrayOf(R.drawable.av0, R.drawable.av1, R.drawable.av2, R.drawable.av3, R.drawable.av4, R.drawable.av5, R.drawable.av6, R.drawable.av7, R.drawable.av8, R.drawable.av9, R.drawable.av10, R.drawable.av11, R.drawable.av12)

    private fun builtin(id: Int): Bitmap? {
        val r = res ?: return null
        val i = id.coerceIn(0, COUNT - 1)
        return cache[i] ?: android.graphics.BitmapFactory.decodeResource(r, ids[i])?.also { cache[i] = it }
    }
}

/** نمایشگر آواتار انیمیشنی برای صفحه‌ها (لیست انتخاب و پروفایل) */
class AvatarView(ctx: Context, var avatar: Int, private val glow: Boolean = false) : View(ctx) {
    private val t0 = System.nanoTime()
    private val gp = Paint(Paint.ANTI_ALIAS_FLAG)
    override fun onDraw(c: Canvas) {
        val t = (System.nanoTime() - t0) / 1e9f
        val cx = width / 2f; val cy = height / 2f
        val r = min(cx, cy) - 4f
        if (glow) {
            gp.shader = RadialGradient(cx, cy, r * 1.4f, 0x6640C4FF, 0x0040C4FF, Shader.TileMode.CLAMP)
            c.drawCircle(cx, cy, r * 1.4f, gp)
        }
        AvatarArt.draw(c, avatar, cx, cy, r, t)
        postInvalidateDelayed(33)
    }
}
