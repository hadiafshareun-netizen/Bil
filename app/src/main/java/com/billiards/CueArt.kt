package com.billiards

import android.graphics.*
import kotlin.math.*

/** طراحی برداری چوب‌های بیلیارد: نوک چپ، پایه راست؛ ۱۵۰۰ واحد طول. */
object CueArt {
    const val L = 1500
    const val HH = 64

    class Style(
        val id: String, val name: String, val price: Int, val tag: String,
        val shaft: Int, val foreA: Int, val foreB: Int,
        val grip: Int, val gripPat: Int, val butt: Int, val butt2: Int,
        val trim: Int, val deco: Int, val glow: Int = 0
    )

    private fun k(v: Long) = v.toInt()

    val styles: List<Style> = listOf(
        Style("cue0", "چوب کلاسیک افرا", 0, "چوب افرای ساده با نگین‌های عاج؛ دقیق و متعادل",
            k(0xFFE9D3A8), k(0xFF2A1A12), k(0xFF120A06), k(0xFF1A1A1C), 1, k(0xFF2A1A12), k(0xFF120A06), k(0xFFC8CCD4), 0),
        Style("cue1", "چوب طلایی", 20, "حلقه‌های طلای براق روی مشکی؛ ظاهر لوکس",
            k(0xFFEBD8B0), k(0xFF121214), k(0xFF050506), k(0xFF1A1A1C), 1, k(0xFFD8A83A), k(0xFF7A5210), k(0xFFE8C060), 4),
        Style("cue2", "چوب آتشین", 30, "زبانه‌های آتش روی قرمز تیره؛ برای ضربه‌های قدرتی",
            k(0xFFE6CCA0), k(0xFF8A1208), k(0xFF2A0402), k(0xFF1A1212), 1, k(0xFF7A1008), k(0xFF260402), k(0xFFFF9A2E), 5, k(0xFFFF6A00)),
        Style("cue3", "چوب بنفش نئون", 40, "خطوط نئونی بنفش درخشان روی بدنه تیره",
            k(0xFFE8D4F4), k(0xFF1C1030), k(0xFF08040F), k(0xFF120A22), 1, k(0xFF2A1450), k(0xFF0A0418), k(0xFFC070FF), 6, k(0xFFB05AFF)),
        Style("cue4", "چوب ماهی کوی", 60, "ماهی‌های کوی قرمز و سفید با دسته چرم مشکی؛ هنر ژاپنی",
            k(0xFFEAD6AC), k(0xFFC41E1A), k(0xFF1A0808), k(0xFF121214), 1, k(0xFF16100E), k(0xFF050404), k(0xFFE8B840), 1),
        Style("cue5", "چوب کریستال یخی", 80, "بدنه یخ‌زده با دانه‌برف و انتهای کریستالی",
            k(0xFFEAF6FF), k(0xFF7CD0F4), k(0xFFE8F8FF), k(0xFF12306A), 1, k(0xFF9FDCFF), k(0xFF3A86C8), k(0xFFD0DCE8), 2, k(0xFF60C8FF)),
        Style("cue6", "چوب سایبر", 100, "مدارهای نئونی سبز و صورتی روی دسته پوست‌ماری",
            k(0xFFD8D8DC), k(0xFF121316), k(0xFF040405), k(0xFF1C1E22), 2, k(0xFF2A2C32), k(0xFF0A0B0D), k(0xFFB8BCC6), 3, k(0xFF9CFF2E))
    )

    fun styleOf(id: String): Style = styles.firstOrNull { it.id == id } ?: styles[0]

    private fun ca(col: Int, f: Float): Int {
        val a = ((col ushr 24) * f).toInt().coerceIn(0, 255)
        return (col and 0x00FFFFFF) or (a shl 24)
    }
    private fun lighten(c: Int, f: Float): Int = Color.rgb(
        (Color.red(c) + (255 - Color.red(c)) * f).toInt(), (Color.green(c) + (255 - Color.green(c)) * f).toInt(), (Color.blue(c) + (255 - Color.blue(c)) * f).toInt())
    private fun darken(c: Int, f: Float): Int = Color.rgb(
        (Color.red(c) * (1 - f)).toInt(), (Color.green(c) * (1 - f)).toInt(), (Color.blue(c) * (1 - f)).toInt())

    private fun tubePath(x0: Float, x1: Float, w0: Float, w1: Float): Path {
        val cy = HH / 2f
        val p = Path()
        p.moveTo(x0, cy - w0 / 2); p.lineTo(x1, cy - w1 / 2); p.lineTo(x1, cy + w1 / 2); p.lineTo(x0, cy + w0 / 2); p.close()
        return p
    }

    /** استوانه با نورپردازی: تیره-پایه-روشن-پایه-تیره */
    private fun tube(c: Canvas, x0: Float, x1: Float, w0: Float, w1: Float, base: Int): Path {
        val cy = HH / 2f
        val wm = max(w0, w1)
        val path = tubePath(x0, x1, w0, w1)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.shader = LinearGradient(0f, cy - wm / 2, 0f, cy + wm / 2,
            intArrayOf(darken(base, 0.45f), base, lighten(base, 0.38f), base, darken(base, 0.5f)),
            floatArrayOf(0f, 0.25f, 0.42f, 0.72f, 1f), Shader.TileMode.CLAMP)
        c.drawPath(path, p)
        return path
    }

    private fun widthAt(x: Float): Float {
        val t = x / L
        return when {
            t < 0.03f -> 13f
            t < 0.54f -> 13f + (24f - 13f) * (t - 0.03f) / 0.51f
            t < 0.72f -> 25f + (30f - 25f) * (t - 0.54f) / 0.18f
            t < 0.885f -> 30f + (34f - 30f) * (t - 0.72f) / 0.165f
            else -> 34f + (40f - 34f) * (t - 0.885f) / 0.115f
        }
    }

    fun render(st: Style): Bitmap {
        val bmp = Bitmap.createBitmap(L, HH, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val cy = HH / 2f
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val lf = L.toFloat()
        // نوک و فرول
        tube(c, 0f, 0.010f * lf, 13f, 13f, k(0xFF2A4A7A))
        tube(c, 0.010f * lf, 0.030f * lf, 13f, 13f, k(0xFFF4EEDF))
        // بدنه اصلی (شفت)
        tube(c, 0.030f * lf, 0.54f * lf, 13f, 24f, st.shaft)
        // حلقه اتصال
        tube(c, 0.54f * lf, 0.565f * lf, 24.5f, 25f, st.trim)
        // ساعد
        val fore = tube(c, 0.565f * lf, 0.72f * lf, 25f, 30f, st.foreA)
        // دسته
        val grip = tube(c, 0.72f * lf, 0.885f * lf, 30f, 34f, st.grip)
        // پایه
        val butt = tube(c, 0.885f * lf, 0.98f * lf, 34f, 40f, st.butt)
        // لاستیک انتهایی
        tube(c, 0.98f * lf, lf, 40f, 38f, k(0xFF1A1A1A))
        // حلقه‌های تزئینی
        for (x in floatArrayOf(0.72f, 0.885f)) tube(c, x * lf - 6f, x * lf + 6f, widthAt(x * lf) + 1.5f, widthAt(x * lf) + 1.5f, st.trim)

        // ---- دسته: بافت
        c.save(); c.clipPath(grip)
        p.style = Paint.Style.STROKE; p.strokeWidth = 1.2f
        val gx0 = 0.72f * lf; val gx1 = 0.885f * lf
        if (st.gripPat == 1) {          // بافت چرمی / کتان
            var x = gx0 - 40f
            while (x < gx1 + 40f) {
                p.color = ca(Color.BLACK, 0.35f); c.drawLine(x, 0f, x + 64f, HH.toFloat(), p)
                p.color = ca(Color.WHITE, 0.10f); c.drawLine(x + 64f, 0f, x, HH.toFloat(), p)
                x += 7f
            }
        } else if (st.gripPat == 2) {   // پوست ماری
            p.style = Paint.Style.FILL
            var row = 0
            var y = cy - 18f
            while (y < cy + 20f) {
                var x = gx0 + (if (row % 2 == 0) 0f else 6f)
                while (x < gx1) {
                    p.color = ca(Color.WHITE, 0.07f); c.drawArc(RectF(x, y, x + 12f, y + 10f), 0f, 180f, true, p)
                    p.color = ca(Color.BLACK, 0.4f); c.drawArc(RectF(x, y, x + 12f, y + 10f), 180f, 180f, true, p)
                    x += 12f
                }
                y += 5f; row++
            }
        }
        c.restore()

        // ---- تزئینات ساعد و پایه
        c.save(); c.clipPath(fore); decorate(c, st, 0.565f * lf, 0.72f * lf, 0); c.restore()
        c.save(); c.clipPath(butt); decorate(c, st, 0.885f * lf, 0.98f * lf, 1); c.restore()

        // ---- براقی بالای کل چوب
        p.reset(); p.isAntiAlias = true
        p.style = Paint.Style.STROKE; p.strokeWidth = 1.6f; p.color = ca(Color.WHITE, 0.30f)
        val gl = Path(); gl.moveTo(0.04f * lf, cy - 3f); gl.lineTo(0.54f * lf, cy - 6.5f)
        c.drawPath(gl, p)
        return bmp
    }

    private fun decorate(c: Canvas, st: Style, x0: Float, x1: Float, part: Int) {
        val cy = HH / 2f
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val w = x1 - x0
        p.strokeCap = Paint.Cap.ROUND; p.strokeJoin = Paint.Join.ROUND
        when (st.deco) {
            0 -> {   // نگین‌های عاج
                for (i in 0 until (if (part == 0) 3 else 2)) {
                    val x = x0 + w * (0.2f + 0.3f * i)
                    val d = Path(); d.moveTo(x, cy - 7f); d.lineTo(x + 6f, cy); d.lineTo(x, cy + 7f); d.lineTo(x - 6f, cy); d.close()
                    p.style = Paint.Style.FILL; p.color = 0xFFF4EBD6.toInt(); c.drawPath(d, p)
                    p.style = Paint.Style.STROKE; p.strokeWidth = 1f; p.color = ca(Color.BLACK, 0.5f); c.drawPath(d, p)
                }
            }
            1 -> {   // کوی
                p.style = Paint.Style.STROKE; p.strokeWidth = 1.4f; p.color = ca(0xFFE8B840.toInt(), 0.8f)
                for (i in 0..2) {
                    val path = Path(); path.moveTo(x0, cy + 12f - i * 10f)
                    var x = x0
                    while (x < x1) { path.quadTo(x + 7f, cy + 6f - i * 10f, x + 14f, cy + 12f - i * 10f); x += 14f }
                    c.drawPath(path, p)
                }
                val n = if (part == 0) 1 else 1
                for (i in 0 until n) fish(c, x0 + w * 0.12f, cy + (if (part == 0) 0f else 1f), w * 0.78f)
            }
            2 -> {   // یخ
                p.style = Paint.Style.STROKE
                for (i in 0..3) {
                    val path = Path(); path.moveTo(x0, cy - 12f + i * 7f)
                    var x = x0
                    while (x < x1) { path.quadTo(x + 12f, cy - 22f + i * 7f + (if (i % 2 == 0) 10f else -6f), x + 24f, cy - 12f + i * 7f); x += 24f }
                    p.strokeWidth = 2f; p.color = ca(Color.WHITE, 0.45f); c.drawPath(path, p)
                }
                if (part == 0) snowflake(c, x0 + w * 0.5f, cy, 12f)
                else {
                    p.style = Paint.Style.FILL
                    for (i in 0..3) {
                        val x = x0 + w * (0.12f + i * 0.24f)
                        val d = Path(); d.moveTo(x, cy - 16f); d.lineTo(x + 10f, cy); d.lineTo(x, cy + 16f); d.lineTo(x - 10f, cy); d.close()
                        p.color = ca(if (i % 2 == 0) 0xFFFFFFFF.toInt() else 0xFF6AC8F8.toInt(), 0.7f); c.drawPath(d, p)
                        p.style = Paint.Style.STROKE; p.strokeWidth = 1f; p.color = ca(Color.WHITE, 0.9f); c.drawPath(d, p); p.style = Paint.Style.FILL
                    }
                }
            }
            3 -> {   // سایبر
                val traces = arrayOf(intArrayOf(0xFFFF2EA0.toInt(), -10), intArrayOf(0xFF9CFF2E.toInt(), 8))
                for (tr in traces) {
                    val path = Path()
                    path.moveTo(x0, cy + tr[1])
                    var x = x0; var dir = 1
                    while (x < x1) {
                        x += 26f; path.lineTo(x, cy + tr[1] + dir * 0f)
                        path.lineTo(x + 8f, cy + tr[1] - dir * 9f); x += 8f; dir = -dir
                        path.lineTo(x + 14f, cy + tr[1] - dir * 9f); x += 14f
                    }
                    for ((i, wd) in floatArrayOf(7f, 3.4f, 1.6f).withIndex()) {
                        p.style = Paint.Style.STROKE; p.strokeWidth = wd
                        p.color = if (i == 2) lighten(tr[0], 0.5f) else ca(tr[0], if (i == 0) 0.18f else 0.40f)
                        c.drawPath(path, p)
                    }
                }
                p.style = Paint.Style.FILL
                for (i in 0..3) {
                    val x = x0 + w * (0.14f + 0.24f * i)
                    p.color = ca(0xFF30E8F0.toInt(), 0.3f); c.drawCircle(x, cy, 6f, p)
                    p.color = 0xFF30E8F0.toInt(); c.drawCircle(x, cy, 3f, p)
                }
                if (part == 1) {   // نوک تیز پایه
                    p.color = 0xFFB8BCC6.toInt()
                    val sp = Path(); sp.moveTo(x1 - 22f, cy - 16f); sp.lineTo(x1, cy); sp.lineTo(x1 - 22f, cy + 16f); sp.close()
                    c.drawPath(sp, p)
                }
            }
            4 -> {   // طلایی: حلقه‌ها
                for (i in 0..4) {
                    val x = x0 + w * (0.10f + 0.2f * i)
                    p.style = Paint.Style.FILL
                    p.shader = LinearGradient(0f, cy - 18f, 0f, cy + 18f, 0xFFFFF0B0.toInt(), 0xFFA8761A.toInt(), Shader.TileMode.CLAMP)
                    c.drawRect(x - 3f, 0f, x + 3f, HH.toFloat(), p); p.shader = null
                }
                for (i in 0..1) {
                    val x = x0 + w * (0.30f + 0.4f * i)
                    val d = Path(); d.moveTo(x, cy - 10f); d.lineTo(x + 8f, cy); d.lineTo(x, cy + 10f); d.lineTo(x - 8f, cy); d.close()
                    p.style = Paint.Style.FILL; p.color = 0xFFE8C060.toInt(); c.drawPath(d, p)
                    p.style = Paint.Style.STROKE; p.strokeWidth = 1f; p.color = ca(Color.BLACK, 0.6f); c.drawPath(d, p)
                }
            }
            5 -> {   // آتش
                p.style = Paint.Style.FILL
                for (i in 0..6) {
                    val x = x0 + w * (0.05f + 0.14f * i)
                    val fl = Path(); fl.moveTo(x - 8f, HH.toFloat()); fl.quadTo(x - 5f, cy, x, cy - 14f - (i % 3) * 5f); fl.quadTo(x + 4f, cy, x + 8f, HH.toFloat()); fl.close()
                    p.shader = LinearGradient(0f, HH.toFloat(), 0f, cy - 20f, 0xFFFFE27A.toInt(), 0xFFFF4A0A.toInt(), Shader.TileMode.CLAMP)
                    c.drawPath(fl, p); p.shader = null
                }
            }
            6 -> {   // نئون بنفش
                for (i in -1..1) {
                    val path = Path(); path.moveTo(x0, cy + i * 8f); path.lineTo(x1, cy + i * 8f)
                    for ((j, wd) in floatArrayOf(7f, 3.4f, 1.6f).withIndex()) {
                        p.style = Paint.Style.STROKE; p.strokeWidth = wd
                        p.color = if (j == 2) 0xFFF0D4FF.toInt() else ca(st.glow, if (j == 0) 0.2f else 0.45f)
                        c.drawPath(path, p)
                    }
                }
            }
        }
    }

    private fun fish(c: Canvas, x: Float, y: Float, len: Float) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        c.save(); c.translate(x, y)
        val s = len * 0.5f
        val tail = Path(); tail.moveTo(s * 1.9f, 0f); tail.lineTo(s * 2.4f, -s * 0.45f); tail.quadTo(s * 2.15f, 0f, s * 2.4f, s * 0.45f); tail.close()
        p.style = Paint.Style.FILL; p.color = 0xFFFF7A2A.toInt(); c.drawPath(tail, p)
        val body = Path(); body.moveTo(0f, 0f)
        body.cubicTo(s * 0.4f, -s * 0.5f, s * 1.5f, -s * 0.45f, s * 1.95f, 0f)
        body.cubicTo(s * 1.5f, s * 0.45f, s * 0.4f, s * 0.5f, 0f, 0f)
        p.color = 0xFFFFFFFF.toInt(); c.drawPath(body, p)
        p.color = 0xFFE6281E.toInt()
        c.drawOval(RectF(s * 0.1f, -s * 0.32f, s * 0.7f, s * 0.2f), p)
        p.color = 0xFFFF7A2A.toInt(); c.drawOval(RectF(s * 0.9f, -s * 0.3f, s * 1.4f, s * 0.05f), p)
        p.color = Color.BLACK; c.drawCircle(s * 0.12f, -s * 0.08f, 1.6f, p)
        c.restore()
    }

    private fun snowflake(c: Canvas, x: Float, y: Float, r: Float) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.style = Paint.Style.STROKE; p.strokeWidth = 1.6f; p.color = Color.WHITE; p.strokeCap = Paint.Cap.ROUND
        for (i in 0 until 6) {
            val a = Math.toRadians(i * 60.0).toFloat()
            val ex = x + cos(a) * r; val ey = y + sin(a) * r
            c.drawLine(x, y, ex, ey, p)
            val mx = x + cos(a) * r * 0.6f; val my = y + sin(a) * r * 0.6f
            c.drawLine(mx, my, mx + cos(a + 0.8f) * r * 0.35f, my + sin(a + 0.8f) * r * 0.35f, p)
            c.drawLine(mx, my, mx + cos(a - 0.8f) * r * 0.35f, my + sin(a - 0.8f) * r * 0.35f, p)
        }
    }
}
