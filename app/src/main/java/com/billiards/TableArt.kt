package com.billiards

import android.graphics.*
import kotlin.math.*

/**
 * طراحی برداری همه میزها. همه میزها یک «قانون هندسی» مشترک دارند:
 * همان سطح بازی ۲۰۰۰×۱۰۰۰، همان جیب‌ها (دهانه، فک‌ها و سوراخ)، همان کوشن‌ها و همان قاب ۱۵۰.
 * فقط جنس و تزئین قاب، رنگ نمد و حلقه جیب فرق می‌کند.
 */
object TableArt {
    const val FR = 150f      // پهنای قاب
    const val CD = 46f       // عمق کوشن

    class Style(
        val id: String, val name: String, val price: Int, val tag: String,
        val frameA: Int, val frameB: Int, val grain: Int,
        val feltA: Int, val feltB: Int,
        val ringA: Int, val ringB: Int, val ringType: Int,
        val accent: Int, val accent2: Int, val motif: Int,
        val glow: Int = 0, val nebula: Boolean = false
    )

    private fun k(v: Long) = v.toInt()

    val styles: List<Style> = listOf(
        Style("tab0", "کلاسیک سبز", 0, "نمد سبز سنتی با چوب قهوه‌ای؛ ساده و حرفه‌ای",
            k(0xFF6B3A1F), k(0xFF3B1E0E), 1, k(0xFF1A8A4A), k(0xFF0B5A2E), k(0xFFE8B84A), k(0xFF8A5A10), 0, k(0xFFE8C060), k(0xFFFFF2C0), 15),
        Style("tab1", "واحه خورشید", 60, "برگ‌های نخل و خورشید طلایی روی لبه‌ای آتشین؛ نمد فیروزه‌ای",
            k(0xFFE0502E), k(0xFFA82A14), 0, k(0xFF14909C), k(0xFF08586A), k(0xFFFFC857), k(0xFF9A5A10), 0, k(0xFFFFC857), k(0xFFFFE9A8), 1),
        Style("tab2", "شهاب‌سنگ", 90, "لبه سنگ شهاب‌سنگی با سیاره‌های ریز و جیب‌های کریستالی",
            k(0xFF8A8D96), k(0xFF40434E), 2, k(0xFF3A1A55), k(0xFF1C0B2E), k(0xFFB06AE8), k(0xFF5AC8E8), 1, k(0xFFD8D8F0), k(0xFFB08AF0), 2),
        Style("tab3", "کریستال", 100, "الماس‌های رنگین‌کمانی و لبه صورتی-فیروزه‌ای؛ درخشان مثل جواهر",
            k(0xFF45D0E8), k(0xFFE23FA8), 0, k(0xFF2447D0), k(0xFF132A90), k(0xFFF6D6F0), k(0xFFC070D8), 1, k(0xFFF2D7C0), k(0xFFD070F0), 3),
        Style("tab4", "آرت‌دکو سلطنتی", 120, "طلای براق و مشکی با نمد شرابی؛ ظاهر کازینوهای لوکس",
            k(0xFF1E1E22), k(0xFF050506), 3, k(0xFF7A0E1A), k(0xFF420610), k(0xFFE6B54A), k(0xFF8A5A10), 0, k(0xFFE6B54A), k(0xFFFFF4D6), 4),
        Style("tab5", "گدازه", 100, "رگه‌های گدازه داغ و جیب‌های مسی؛ برای بازیکن‌های آتشین",
            k(0xFF2E2E32), k(0xFF0E0E10), 5, k(0xFF222224), k(0xFF0C0C0E), k(0xFFD98A55), k(0xFF6A3418), 4, k(0xFFFF7A1A), k(0xFFFFD27A), 5, k(0xFFFF6A00)),
        Style("tab6", "جنگل زمرد", 80, "چوب گردو با برگ‌های طلایی و زمرد؛ آرامش جنگل",
            k(0xFF7A3418), k(0xFF3E1708), 1, k(0xFF0E5A34), k(0xFF063A20), k(0xFF2FD07A), k(0xFF0A6A3A), 1, k(0xFFD9B456), k(0xFF35E08A), 6),
        Style("tab7", "یخ‌زده", 90, "کریستال‌های یخی و فلز سرد؛ نمد آبی عمیق",
            k(0xFF4A5868), k(0xFF1A222C), 4, k(0xFF1E48B0), k(0xFF102A70), k(0xFFBFE8FF), k(0xFF5A9ED8), 1, k(0xFF9FE2FF), k(0xFFFFFFFF), 7, k(0xFF60C8FF)),
        Style("tab8", "ستاره‌های طلایی", 110, "صورت‌های فلکی و سیاره‌ها با قاب طلایی؛ شب بنفش",
            k(0xFF2A1458), k(0xFF120828), 0, k(0xFF3C1C84), k(0xFF1E0E4E), k(0xFFE8B84A), k(0xFF9A6A18), 0, k(0xFFFFD66A), k(0xFFC89BFF), 8),
        Style("tab9", "شکوفه ساکورا", 120, "شکوفه‌های صورتی و امواج نئونی؛ سبک ژاپنی",
            k(0xFF141418), k(0xFF050507), 0, k(0xFF182A78), k(0xFF0C1544), k(0xFFE0383E), k(0xFF7A1018), 0, k(0xFFFF9EC4), k(0xFF42B6FF), 9, k(0xFFFF2E5A)),
        Style("tab10", "مروارید دریا", 100, "صدف‌ها و مرواریدهای درخشان؛ دنیای زیر دریا",
            k(0xFF2C6A7C), k(0xFF123848), 2, k(0xFF136E8C), k(0xFF0A4258), k(0xFFF4EEE6), k(0xFFB8AEA6), 2, k(0xFF4EE6E6), k(0xFFFFF6E8), 10),
        Style("tab11", "سایبر", 90, "مدار نئونی سبز و فیروزه‌ای؛ آینده‌نگرانه",
            k(0xFF3A3E46), k(0xFF14161A), 3, k(0xFF1C1C1F), k(0xFF0A0A0B), k(0xFFD8DCE4), k(0xFF60666E), 3, k(0xFF30E8E0), k(0xFF9CFF2E), 11, k(0xFF9CFF2E)),
        Style("tab12", "ققنوس", 130, "بال‌های آتشین ققنوس روی نمد سرخ",
            k(0xFF8A1A10), k(0xFF3A0804), 0, k(0xFF7A0C0C), k(0xFF3E0505), k(0xFFFFB02E), k(0xFFD0360E), 0, k(0xFFFFB92E), k(0xFFFFE27A), 12, k(0xFFFF7A1A)),
        Style("tab13", "سحابی", 140, "کهکشان و سحابی روی نمد؛ ستاره‌ها زیر توپ‌های تو",
            k(0xFF3A2C9A), k(0xFF140C48), 0, k(0xFF0E0E3C), k(0xFF05051E), k(0xFF7A6AFF), k(0xFF3AC8FF), 1, k(0xFF7FE0FF), k(0xFFD0A8FF), 13, k(0xFF5A8CFF), true),
        Style("tab14", "صحرا", 30, "رنگ‌های گرم کویر با نگین‌های فیروزه",
            k(0xFFD0642E), k(0xFF9A3C18), 2, k(0xFFDDB27A), k(0xFFB88A52), k(0xFFD0A060), k(0xFF7A5020), 4, k(0xFF2CC8CF), k(0xFFFFD9A0), 14),
        Style("tab15", "کلاسیک قرمز", 20, "چوب مهوگنی و نمد قرمز؛ همان میز اصیل بیلیارد",
            k(0xFF5A1A14), k(0xFF2A0806), 1, k(0xFF9A1024), k(0xFF5E0814), k(0xFFE8C060), k(0xFF8A5A10), 0, k(0xFFE8C060), k(0xFFFFF0C8), 15),
        Style("tab16", "نئون مدرن", 50, "خطوط نئونی صورتی و آبی؛ مدرن و تمیز",
            k(0xFF10162A), k(0xFF04060E), 0, k(0xFF1450B8), k(0xFF0A2A74), k(0xFF2A3354), k(0xFF080C18), 3, k(0xFFFF2EA0), k(0xFF2EE6FF), 16, k(0xFF2EE6FF))
    )

    fun styleOf(id: String): Style = styles.firstOrNull { it.id == id } ?: styles[0]

    // ------------------------------------------------------------------ ابزارها
    private fun ca(col: Int, f: Float): Int {
        val a = ((col ushr 24) * f).toInt().coerceIn(0, 255)
        return (col and 0x00FFFFFF) or (a shl 24)
    }
    private fun lighten(c: Int, f: Float): Int = Color.rgb(
        (Color.red(c) + (255 - Color.red(c)) * f).toInt(), (Color.green(c) + (255 - Color.green(c)) * f).toInt(), (Color.blue(c) + (255 - Color.blue(c)) * f).toInt())
    private fun darken(c: Int, f: Float): Int = Color.rgb(
        (Color.red(c) * (1 - f)).toInt(), (Color.green(c) * (1 - f)).toInt(), (Color.blue(c) * (1 - f)).toInt())
    private fun mix(a: Int, b: Int, t: Float): Int = Color.rgb(
        (Color.red(a) + (Color.red(b) - Color.red(a)) * t).toInt(), (Color.green(a) + (Color.green(b) - Color.green(a)) * t).toInt(),
        (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * t).toInt())

    private var noiseBmp: Bitmap? = null
    private fun noise(): Bitmap {
        val n = noiseBmp
        if (n != null) return n
        val b = Bitmap.createBitmap(160, 160, Bitmap.Config.ARGB_8888)
        val r = java.util.Random(99)
        val px = IntArray(160 * 160)
        for (i in px.indices) { val g = r.nextInt(255); px[i] = Color.argb(10 + r.nextInt(50), g, g, g) }
        b.setPixels(px, 0, 160, 0, 0, 160, 160)
        noiseBmp = b
        return b
    }

    fun render(st: Style, scale: Float): Bitmap {
        val w = ((T.W + 2 * FR) * scale).toInt()
        val h = ((T.H + 2 * FR) * scale).toInt()
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.scale(scale, scale)
        c.translate(FR, FR)
        draw(c, st)
        return bmp
    }

    // ------------------------------------------------------------------ نقاشی اصلی
    private fun draw(c: Canvas, st: Style) {
        val W = T.W; val H = T.H
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val frame = RectF(-FR, -FR, W + FR, H + FR)
        // قاب
        p.shader = LinearGradient(-FR, -FR, W + FR, H + FR, st.frameA, st.frameB, Shader.TileMode.CLAMP)
        c.drawRoundRect(frame, 90f, 90f, p)
        p.shader = null
        grain(c, st)
        p.style = Paint.Style.STROKE
        p.strokeWidth = 7f; p.color = ca(Color.WHITE, 0.30f)
        c.drawRoundRect(RectF(-FR + 5, -FR + 5, W + FR - 5, H + FR - 5), 86f, 86f, p)
        p.strokeWidth = 4f; p.color = ca(Color.BLACK, 0.45f)
        c.drawRoundRect(RectF(-FR + 14, -FR + 14, W + FR - 14, H + FR - 14), 78f, 78f, p)
        p.style = Paint.Style.FILL

        // نمد
        val felt = RectF(-CD, -CD, W + CD, H + CD)
        p.shader = RadialGradient(W / 2, H / 2, W * 0.62f, st.feltA, st.feltB, Shader.TileMode.CLAMP)
        c.drawRect(felt, p)
        p.shader = BitmapShader(noise(), Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
        p.alpha = 70
        c.drawRect(felt, p)
        p.shader = null; p.alpha = 255
        if (st.nebula) nebula(c, st)
        // سایه کوشن روی نمد
        val sh = 70f
        p.shader = LinearGradient(0f, 0f, 0f, sh, ca(Color.BLACK, 0.55f), 0x00000000, Shader.TileMode.CLAMP)
        c.drawRect(-CD, 0f, W + CD, sh, p)
        p.shader = LinearGradient(0f, H, 0f, H - sh, ca(Color.BLACK, 0.55f), 0x00000000, Shader.TileMode.CLAMP)
        c.drawRect(-CD, H - sh, W + CD, H, p)
        p.shader = LinearGradient(0f, 0f, sh, 0f, ca(Color.BLACK, 0.55f), 0x00000000, Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, sh, H, p)
        p.shader = LinearGradient(W, 0f, W - sh, 0f, ca(Color.BLACK, 0.55f), 0x00000000, Shader.TileMode.CLAMP)
        c.drawRect(W - sh, 0f, W, H, p)
        p.shader = null
        // خط‌ها و نقطه‌های نمد
        p.style = Paint.Style.STROKE; p.strokeWidth = 3f; p.color = ca(Color.WHITE, 0.10f)
        c.drawLine(W * 0.25f, 12f, W * 0.25f, H - 12f, p)
        p.style = Paint.Style.FILL
        p.color = ca(Color.WHITE, 0.22f)
        c.drawCircle(W * 0.25f, H / 2, 7f, p); c.drawCircle(W * 0.70f, H / 2, 7f, p); c.drawCircle(W / 2, H / 2, 5f, p)

        // کوشن‌ها
        val midL = W / 2 - T.M; val midR = W / 2 + T.M; val A = T.A
        val cush = mix(st.feltA, st.feltB, 0.40f)
        cushion(c, A, 0f, midL, 0f, 0f, -1f, cush)
        cushion(c, midR, 0f, W - A, 0f, 0f, -1f, cush)
        cushion(c, A, H, midL, H, 0f, 1f, cush)
        cushion(c, midR, H, W - A, H, 0f, 1f, cush)
        cushion(c, 0f, A, 0f, H - A, -1f, 0f, cush)
        cushion(c, W, A, W, H - A, 1f, 0f, cush)

        // جیب‌ها
        for ((x0, y0, sx, sy) in listOf(Quad(0f, 0f, 1f, 1f), Quad(W, 0f, -1f, 1f), Quad(0f, H, 1f, -1f), Quad(W, H, -1f, -1f))) {
            c.save(); c.translate(x0, y0); c.scale(sx, sy); cornerPocket(c, st); c.restore()
        }
        c.save(); c.translate(W / 2, 0f); midPocket(c, st); c.restore()
        c.save(); c.translate(W / 2, H); c.scale(1f, -1f); midPocket(c, st); c.restore()

        // تزئینات
        val cy = -(FR + CD) / 2 - 2f
        val cxL = (A + midL) / 2; val cxR = (midR + W - A) / 2
        for (x in floatArrayOf(cxL, cxR)) {
            c.save(); c.translate(x, cy); motif(c, st, 1f); c.restore()
            c.save(); c.translate(x, H - cy); c.rotate(180f); motif(c, st, 1f); c.restore()
        }
        c.save(); c.translate(cy, H / 2); c.rotate(-90f); motif(c, st, 0.9f); c.restore()
        c.save(); c.translate(W - cy, H / 2); c.rotate(90f); motif(c, st, 0.9f); c.restore()

        // نشانه‌های الماس (دیاموند) روی قاب
        p.style = Paint.Style.FILL
        for (i in 1..7) if (i != 4) {
            sight(c, st, W * i / 8, -CD - 12f); sight(c, st, W * i / 8, H + CD + 12f)
        }
        for (j in 1..3) { sight(c, st, -CD - 12f, H * j / 4); sight(c, st, W + CD + 12f, H * j / 4) }

        // نئون
        if (st.glow != 0) {
            p.style = Paint.Style.STROKE
            for (i in 4 downTo 1) {
                p.strokeWidth = i * 7f; p.color = ca(st.glow, 0.10f)
                c.drawRect(-CD, -CD, W + CD, H + CD, p)
            }
            p.strokeWidth = 3f; p.color = ca(st.glow, 0.95f)
            c.drawRect(-CD - 1, -CD - 1, W + CD + 1, H + CD + 1, p)
            p.style = Paint.Style.FILL
        }
        // نور کلی (حس سه‌بعدی): مرکز روشن‌تر، لبه تاریک‌تر
        p.shader = RadialGradient(W / 2, H * 0.38f, W * 0.95f, 0x1CFFFFFF, 0x50000000, Shader.TileMode.CLAMP)
        c.drawRoundRect(frame, 90f, 90f, p)
        p.shader = null
    }

    private data class Quad(val a: Float, val b: Float, val c: Float, val d: Float)

    // ------------------------------------------------------------------ بافت قاب
    private fun grain(c: Canvas, st: Style) {
        if (st.grain == 0) return
        val W = T.W; val H = T.H
        val rnd = java.util.Random(st.id.hashCode().toLong())
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.style = Paint.Style.STROKE
        val ring = Path()
        ring.fillType = Path.FillType.EVEN_ODD
        ring.addRoundRect(RectF(-FR, -FR, W + FR, H + FR), 90f, 90f, Path.Direction.CW)
        ring.addRect(-CD, -CD, W + CD, H + CD, Path.Direction.CW)
        c.save()
        c.clipPath(ring)
        val strips = arrayOf(
            RectF(-FR, -FR, W + FR, -CD), RectF(-FR, H + CD, W + FR, H + FR),
            RectF(-FR, -CD, -CD, H + CD), RectF(W + CD, -CD, W + FR, H + CD)
        )
        for ((si, s) in strips.withIndex()) {
            val horiz = si < 2
            c.save(); c.clipRect(s)
            when (st.grain) {
                1 -> for (i in 0..70) {
                    p.strokeWidth = 0.8f + rnd.nextFloat() * 2.4f
                    p.color = if (rnd.nextInt(3) == 0) ca(Color.WHITE, 0.07f) else ca(Color.BLACK, 0.10f + rnd.nextFloat() * 0.12f)
                    if (horiz) { val y = s.top + rnd.nextFloat() * s.height(); c.drawLine(s.left, y, s.right, y + (rnd.nextFloat() - 0.5f) * 8f, p) }
                    else { val x = s.left + rnd.nextFloat() * s.width(); c.drawLine(x, s.top, x + (rnd.nextFloat() - 0.5f) * 8f, s.bottom, p) }
                }
                2, 5 -> {
                    p.style = Paint.Style.FILL
                    for (i in 0..260) {
                        val x = s.left + rnd.nextFloat() * s.width(); val y = s.top + rnd.nextFloat() * s.height()
                        val r = 1.5f + rnd.nextFloat() * (if (st.grain == 2) 7f else 4f)
                        p.color = if (rnd.nextBoolean()) ca(Color.BLACK, 0.14f) else ca(Color.WHITE, 0.08f)
                        c.drawCircle(x, y, r, p)
                        if (st.grain == 2 && r > 5f) { p.color = ca(Color.WHITE, 0.10f); c.drawCircle(x - 1.5f, y - 1.5f, r * 0.7f, p) }
                    }
                    p.style = Paint.Style.STROKE
                    if (st.grain == 5) for (i in 0..16) {   // رگه‌های گدازه
                        var x = s.left + rnd.nextFloat() * s.width(); var y = s.top + rnd.nextFloat() * s.height()
                        val path = Path(); path.moveTo(x, y)
                        for (q in 0..5) { x += (rnd.nextFloat() - 0.3f) * 40f; y += (rnd.nextFloat() - 0.5f) * 40f; path.lineTo(x, y) }
                        p.strokeWidth = 6f; p.color = ca(st.accent, 0.20f); c.drawPath(path, p)
                        p.strokeWidth = 2f; p.color = ca(st.accent2, 0.85f); c.drawPath(path, p)
                    }
                }
                3 -> for (i in 0..50) {
                    p.strokeWidth = 1f
                    p.color = ca(Color.WHITE, 0.05f + rnd.nextFloat() * 0.07f)
                    if (horiz) { val y = s.top + rnd.nextFloat() * s.height(); c.drawLine(s.left, y, s.right, y, p) }
                    else { val x = s.left + rnd.nextFloat() * s.width(); c.drawLine(x, s.top, x, s.bottom, p) }
                }
                4 -> for (i in 0..24) {
                    p.strokeWidth = 1.5f; p.color = ca(Color.WHITE, 0.16f)
                    val x = s.left + rnd.nextFloat() * s.width(); val y = s.top + rnd.nextFloat() * s.height()
                    c.drawLine(x, y, x + (rnd.nextFloat() - 0.5f) * 90f, y + (rnd.nextFloat() - 0.5f) * 90f, p)
                }
            }
            c.restore()
        }
        c.restore()
    }

    private fun nebula(c: Canvas, st: Style) {
        val W = T.W; val H = T.H
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val cols = intArrayOf(k(0xFF8A4CFF), k(0xFF2E9CFF), k(0xFF8A4CFF), k(0xFF2E9CFF))
        val pts = arrayOf(floatArrayOf(160f, 140f), floatArrayOf(W - 160f, 140f), floatArrayOf(160f, H - 140f), floatArrayOf(W - 160f, H - 140f))
        for ((i, q) in pts.withIndex()) {
            p.shader = RadialGradient(q[0], q[1], 420f, ca(cols[i], 0.42f), 0x00000000, Shader.TileMode.CLAMP)
            c.drawRect(-CD, -CD, W + CD, H + CD, p)
        }
        p.shader = null
        val r = java.util.Random(7)
        p.color = Color.WHITE
        for (i in 0..120) { p.alpha = 60 + r.nextInt(180); c.drawCircle(r.nextFloat() * W, r.nextFloat() * H, 1f + r.nextFloat() * 2f, p) }
    }

    // ------------------------------------------------------------------ کوشن
    private fun cushion(c: Canvas, ax: Float, ay: Float, bx: Float, by: Float, nx: Float, ny: Float, col: Int) {
        val dx = bx - ax; val dy = by - ay
        val l = hypot(dx, dy)
        val ux = dx / l; val uy = dy / l
        val path = Path()
        path.moveTo(ax, ay); path.lineTo(bx, by)
        path.lineTo(bx + ux * CD + nx * CD, by + uy * CD + ny * CD)
        path.lineTo(ax - ux * CD + nx * CD, ay - uy * CD + ny * CD)
        path.close()
        val mx = (ax + bx) / 2; val my = (ay + by) / 2
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.shader = LinearGradient(mx, my, mx + nx * CD, my + ny * CD, lighten(col, 0.20f), darken(col, 0.30f), Shader.TileMode.CLAMP)
        c.drawPath(path, p)
        p.shader = null
        p.style = Paint.Style.STROKE
        p.strokeCap = Paint.Cap.ROUND
        p.strokeWidth = 5f; p.color = ca(Color.WHITE, 0.40f)
        c.drawLine(ax, ay, bx, by, p)
        p.strokeWidth = 6f; p.color = ca(Color.BLACK, 0.30f)
        c.drawLine(ax - nx * 4f, ay - ny * 4f, bx - nx * 4f, by - ny * 4f, p)
        p.strokeWidth = 3f; p.color = ca(Color.BLACK, 0.40f)
        c.drawPath(path, p)
    }

    // ------------------------------------------------------------------ جیب‌ها
    private fun cornerPocket(c: Canvas, st: Style) {
        val A = T.A
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val f = Path()
        f.moveTo(A, 0f); f.lineTo(A - CD, -CD); f.lineTo(-CD, A - CD); f.lineTo(0f, A); f.close()
        p.shader = LinearGradient(A / 2, A / 2, -CD / 2, -CD / 2, 0xFF1A1A1E.toInt(), 0xFF000000.toInt(), Shader.TileMode.CLAMP)
        c.drawPath(f, p)
        p.shader = null
        val cx = -18f; val cy = -18f; val r = 62f
        p.shader = RadialGradient(cx, cy, r, 0xFF000000.toInt(), 0xFF101014.toInt(), Shader.TileMode.CLAMP)
        c.drawCircle(cx, cy, r, p)
        p.shader = null
        ring(c, st, cx, cy, r)
    }

    private fun midPocket(c: Canvas, st: Style) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val f = Path()
        f.moveTo(-T.M, 0f); f.lineTo(T.M, 0f); f.lineTo(T.M - CD, -CD); f.lineTo(-(T.M - CD), -CD); f.close()
        p.shader = LinearGradient(0f, 0f, 0f, -CD, 0xFF1A1A1E.toInt(), 0xFF000000.toInt(), Shader.TileMode.CLAMP)
        c.drawPath(f, p)
        p.shader = null
        val cy = -52f; val r = 50f
        p.shader = RadialGradient(0f, cy, r, 0xFF000000.toInt(), 0xFF101014.toInt(), Shader.TileMode.CLAMP)
        c.drawCircle(0f, cy, r, p)
        p.shader = null
        ring(c, st, 0f, cy, r)
    }

    private fun ring(c: Canvas, st: Style, cx: Float, cy: Float, r: Float) {
        val rw = 28f
        val rm = r + rw / 2
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.style = Paint.Style.STROKE
        when (st.ringType) {
            1 -> {
                p.style = Paint.Style.FILL
                for (i in 0 until 16) {
                    val a0 = Math.toRadians(i * 22.5).toFloat(); val a1 = Math.toRadians((i + 1) * 22.5).toFloat()
                    val path = Path()
                    path.moveTo(cx + r * cos(a0), cy + r * sin(a0)); path.lineTo(cx + (r + rw) * cos(a0), cy + (r + rw) * sin(a0))
                    path.lineTo(cx + (r + rw) * cos(a1), cy + (r + rw) * sin(a1)); path.lineTo(cx + r * cos(a1), cy + r * sin(a1)); path.close()
                    p.color = when (i % 4) { 0 -> st.ringA; 1 -> lighten(st.ringA, 0.4f); 2 -> st.ringB; else -> lighten(st.ringB, 0.35f) }
                    c.drawPath(path, p)
                    p.style = Paint.Style.STROKE; p.strokeWidth = 1.5f; p.color = ca(Color.WHITE, 0.45f)
                    c.drawPath(path, p); p.style = Paint.Style.FILL
                }
                p.style = Paint.Style.STROKE
            }
            2 -> {
                p.strokeWidth = rw
                p.shader = SweepGradient(cx, cy, intArrayOf(st.ringA, st.ringB, st.ringA, st.ringB, st.ringA), null)
                c.drawCircle(cx, cy, rm, p)
                p.shader = null; p.style = Paint.Style.FILL
                for (i in 0 until 12) {
                    val a = Math.toRadians(i * 30.0).toFloat()
                    val px = cx + rm * cos(a); val py = cy + rm * sin(a)
                    p.shader = RadialGradient(px - 3f, py - 3f, 12f, 0xFFFFFFFF.toInt(), 0xFFC9BFB6.toInt(), Shader.TileMode.CLAMP)
                    c.drawCircle(px, py, 10f, p)
                }
                p.shader = null; p.style = Paint.Style.STROKE
            }
            3 -> {
                p.strokeWidth = 22f
                p.shader = SweepGradient(cx, cy, intArrayOf(st.ringA, st.ringB, st.ringA, st.ringB, st.ringA), null)
                c.drawCircle(cx, cy, r + 11f, p)
                p.shader = null
                val g = if (st.glow != 0) st.glow else st.accent
                for (i in 3 downTo 1) { p.strokeWidth = 4f + i * 5f; p.color = ca(g, 0.12f); c.drawCircle(cx, cy, r + 2f, p) }
                p.strokeWidth = 3f; p.color = ca(g, 0.95f); c.drawCircle(cx, cy, r + 2f, p)
            }
            else -> {
                p.strokeWidth = rw
                p.shader = SweepGradient(cx, cy, intArrayOf(st.ringA, st.ringB, st.ringA, st.ringB, st.ringA), null)
                c.drawCircle(cx, cy, rm, p)
                p.shader = null
                if (st.ringType == 4) {
                    p.style = Paint.Style.FILL; p.color = st.accent
                    for (i in 0 until 8) {
                        val a = Math.toRadians(i * 45.0 + 22.5).toFloat()
                        c.drawCircle(cx + rm * cos(a), cy + rm * sin(a), 5f, p)
                    }
                    p.style = Paint.Style.STROKE
                }
            }
        }
        p.shader = null
        p.strokeWidth = 7f; p.color = ca(Color.BLACK, 0.65f)
        c.drawCircle(cx, cy, r + 3f, p)
        p.strokeWidth = 3f; p.color = ca(Color.WHITE, 0.45f)
        c.drawCircle(cx, cy, r + rw - 1f, p)
        p.strokeWidth = 2f; p.color = ca(Color.BLACK, 0.5f)
        c.drawCircle(cx, cy, r + rw + 1f, p)
    }

    private fun sight(c: Canvas, st: Style, x: Float, y: Float) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val path = Path()
        path.moveTo(x, y - 9f); path.lineTo(x + 6f, y); path.lineTo(x, y + 9f); path.lineTo(x - 6f, y); path.close()
        p.color = ca(Color.BLACK, 0.5f)
        c.save(); c.translate(1.5f, 2f); c.drawPath(path, p); c.restore()
        p.color = st.accent2
        c.drawPath(path, p)
        p.style = Paint.Style.STROKE; p.strokeWidth = 1.5f; p.color = ca(Color.BLACK, 0.5f)
        c.drawPath(path, p)
    }

    // ------------------------------------------------------------------ نقش‌های قاب (حول مبدأ، راستای +x)
    private fun gem(c: Canvas, cx: Float, cy: Float, s: Float, a: Int, b: Int, d: Int, rim: Int) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val top = floatArrayOf(cx, cy - s); val right = floatArrayOf(cx + s * 0.75f, cy)
        val bot = floatArrayOf(cx, cy + s); val left = floatArrayOf(cx - s * 0.75f, cy)
        fun tri(p1: FloatArray, p2: FloatArray, col: Int) {
            val path = Path(); path.moveTo(p1[0], p1[1]); path.lineTo(p2[0], p2[1]); path.lineTo(cx, cy); path.close()
            p.style = Paint.Style.FILL; p.color = col; c.drawPath(path, p)
        }
        tri(top, left, lighten(a, 0.45f)); tri(top, right, a); tri(right, bot, b); tri(bot, left, d)
        val o = Path(); o.moveTo(top[0], top[1]); o.lineTo(right[0], right[1]); o.lineTo(bot[0], bot[1]); o.lineTo(left[0], left[1]); o.close()
        p.style = Paint.Style.STROKE; p.strokeWidth = 3f; p.color = rim; c.drawPath(o, p)
        p.strokeWidth = 1.5f; p.color = ca(Color.WHITE, 0.6f)
        c.drawLine(top[0], top[1], bot[0], bot[1], p); c.drawLine(left[0], left[1], right[0], right[1], p)
    }

    private fun branch(c: Canvas, x0: Float, y0: Float, x1: Float, y1: Float, bend: Float, n: Int, col: Int, col2: Int, leaf: Float) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val qx = (x0 + x1) / 2; val qy = (y0 + y1) / 2 + bend
        val path = Path(); path.moveTo(x0, y0); path.quadTo(qx, qy, x1, y1)
        p.style = Paint.Style.STROKE; p.strokeWidth = 3f; p.strokeCap = Paint.Cap.ROUND; p.color = col
        c.drawPath(path, p)
        for (i in 1..n) {
            val t = i / (n + 1f)
            val px = (1 - t) * (1 - t) * x0 + 2 * (1 - t) * t * qx + t * t * x1
            val py = (1 - t) * (1 - t) * y0 + 2 * (1 - t) * t * qy + t * t * y1
            val tx = 2 * (1 - t) * (qx - x0) + 2 * t * (x1 - qx)
            val ty = 2 * (1 - t) * (qy - y0) + 2 * t * (y1 - qy)
            val l = hypot(tx, ty)
            val ux = tx / l; val uy = ty / l
            val ll = leaf * (1.1f - t * 0.6f)
            p.strokeWidth = 2.6f; p.color = if (i % 2 == 0) col else col2
            c.drawLine(px, py, px + (ux * 0.6f - uy * 0.8f) * ll, py + (uy * 0.6f + ux * 0.8f) * ll, p)
            c.drawLine(px, py, px + (ux * 0.6f + uy * 0.8f) * ll, py + (uy * 0.6f - ux * 0.8f) * ll, p)
        }
    }

    private fun glowLine(c: Canvas, path: Path, col: Int, w: Float) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.style = Paint.Style.STROKE; p.strokeCap = Paint.Cap.ROUND; p.strokeJoin = Paint.Join.ROUND
        p.strokeWidth = w * 3.5f; p.color = ca(col, 0.18f); c.drawPath(path, p)
        p.strokeWidth = w * 1.8f; p.color = ca(col, 0.35f); c.drawPath(path, p)
        p.strokeWidth = w; p.color = lighten(col, 0.35f); c.drawPath(path, p)
    }

    private fun motif(c: Canvas, st: Style, sc: Float) {
        c.save(); c.scale(sc, sc)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.strokeCap = Paint.Cap.ROUND; p.strokeJoin = Paint.Join.ROUND
        when (st.motif) {
            1 -> {   // نخل و خورشید
                p.shader = RadialGradient(0f, 0f, 30f, st.accent2, st.accent, Shader.TileMode.CLAMP)
                c.drawCircle(0f, 0f, 24f, p); p.shader = null
                p.style = Paint.Style.STROKE; p.strokeWidth = 3f; p.color = st.accent
                for (i in 0 until 16) { val a = Math.toRadians(i * 22.5).toFloat(); c.drawLine(cos(a) * 30f, sin(a) * 30f, cos(a) * (if (i % 2 == 0) 48f else 40f), sin(a) * (if (i % 2 == 0) 48f else 40f), p) }
                for (s in intArrayOf(-1, 1)) {
                    branch(c, s * 54f, 2f, s * 180f, -8f, -34f, 9, st.accent, st.accent2, 16f)
                    branch(c, s * 54f, 10f, s * 160f, 26f, 22f, 7, st.accent, st.accent2, 13f)
                }
            }
            2 -> {   // سیاره و دهانه
                p.shader = RadialGradient(-6f, -6f, 26f, 0xFFF4F4FF.toInt(), 0xFF6A6C80.toInt(), Shader.TileMode.CLAMP)
                c.drawCircle(0f, 0f, 20f, p); p.shader = null
                c.save(); c.rotate(-16f)
                p.style = Paint.Style.STROKE; p.strokeWidth = 4f; p.color = st.accent2
                c.drawOval(RectF(-46f, -11f, 46f, 11f), p)
                c.restore()
                for (s in intArrayOf(-1, 1)) {
                    val path = Path(); path.moveTo(s * 58f, 0f); path.cubicTo(s * 90f, -30f, s * 120f, 30f, s * 170f, -4f)
                    p.strokeWidth = 2.5f; p.color = st.accent; c.drawPath(path, p)
                    p.style = Paint.Style.FILL
                    p.shader = RadialGradient(s * 110f - 2f, -2f, 10f, 0xFFFFFFFF.toInt(), st.accent2, Shader.TileMode.CLAMP)
                    c.drawCircle(s * 110f, 4f, 8f, p); p.shader = null
                    c.drawCircle(s * 150f, -10f, 4f, p)
                    p.style = Paint.Style.STROKE
                }
            }
            3 -> {   // جواهر و پیچک
                gem(c, 0f, 0f, 38f, k(0xFFE8B0F8), k(0xFF7ADCF0), k(0xFFE05AB8), st.accent)
                for (s in intArrayOf(-1, 1)) {
                    p.style = Paint.Style.STROKE; p.strokeWidth = 3f; p.color = st.accent
                    val path = Path(); path.moveTo(s * 40f, 0f); path.cubicTo(s * 70f, -28f, s * 100f, 28f, s * 140f, 0f)
                    path.cubicTo(s * 155f, -12f, s * 170f, -4f, s * 162f, 8f)
                    c.drawPath(path, p)
                    p.style = Paint.Style.FILL; p.color = st.accent2
                    c.drawCircle(s * 100f, 0f, 5f, p)
                }
            }
            4 -> {   // آرت‌دکو
                p.style = Paint.Style.STROKE; p.strokeWidth = 3f; p.color = st.accent
                for (s in intArrayOf(-1, 1)) {
                    val path = Path()
                    path.moveTo(s * 50f, -14f); path.lineTo(s * 96f, -14f); path.lineTo(s * 96f, -28f); path.lineTo(s * 176f, -28f)
                    path.moveTo(s * 50f, 14f); path.lineTo(s * 96f, 14f); path.lineTo(s * 96f, 28f); path.lineTo(s * 176f, 28f)
                    path.moveTo(s * 50f, 0f); path.lineTo(s * 150f, 0f)
                    c.drawPath(path, p)
                    p.style = Paint.Style.FILL
                    c.drawRect(min(s * 110f, s * 130f), -4f, max(s * 110f, s * 130f), 4f, p)
                    p.style = Paint.Style.STROKE
                }
                val d = Path(); d.moveTo(0f, -38f); d.lineTo(32f, 0f); d.lineTo(0f, 38f); d.lineTo(-32f, 0f); d.close()
                p.style = Paint.Style.FILL; p.color = 0xFF0A0A0A.toInt(); c.drawPath(d, p)
                p.style = Paint.Style.STROKE; p.strokeWidth = 4f; p.color = st.accent; c.drawPath(d, p)
                gem(c, 0f, 0f, 24f, st.accent2, lighten(st.accent2, 0.3f), darken(st.accent2, 0.25f), st.accent)
            }
            5 -> {   // گدازه
                for (s in intArrayOf(-1, 1)) for (i in 0..3) {
                    val x = s * (70f + i * 26f)
                    val path = Path(); path.moveTo(x - s * 12f, -20f); path.lineTo(x + s * 8f, 0f); path.lineTo(x - s * 12f, 20f)
                    glowLine(c, path, st.accent, 3f)
                }
                gem(c, 0f, 0f, 32f, k(0xFFFFB347), k(0xFFFF5A1A), k(0xFFC02A0A), k(0xFFD98A55))
            }
            6 -> {   // زمرد و برگ
                gem(c, 0f, 0f, 36f, k(0xFF5BF0A0), k(0xFF12A860), k(0xFF0A6A3A), st.accent)
                for (s in intArrayOf(-1, 1)) {
                    branch(c, s * 44f, 0f, s * 176f, -6f, -26f, 8, st.accent, st.accent2, 17f)
                    p.style = Paint.Style.FILL; p.color = st.accent2
                    c.drawCircle(s * 176f, -6f, 5f, p)
                }
            }
            7 -> {   // یخ
                gem(c, 0f, 0f, 36f, k(0xFFDDF4FF), k(0xFF66C0F0), k(0xFF3A78C0), k(0xFFE8F6FF))
                p.style = Paint.Style.STROKE; p.strokeWidth = 3f; p.color = st.accent
                for (s in intArrayOf(-1, 1)) {
                    c.drawLine(s * 48f, 0f, s * 178f, 0f, p)
                    for (i in 0..4) {
                        val x = s * (70f + i * 22f)
                        c.drawLine(x, 0f, x + s * 12f, -14f + i, p); c.drawLine(x, 0f, x + s * 12f, 14f - i, p)
                    }
                    c.drawLine(s * 178f, 0f, s * 164f, -10f, p); c.drawLine(s * 178f, 0f, s * 164f, 10f, p)
                }
            }
            8 -> {   // صورت فلکی
                val pts = arrayOf(floatArrayOf(-150f, 6f), floatArrayOf(-104f, -14f), floatArrayOf(-60f, 10f), floatArrayOf(60f, -10f), floatArrayOf(108f, 12f), floatArrayOf(152f, -8f))
                p.style = Paint.Style.STROKE; p.strokeWidth = 1.8f; p.color = ca(st.accent, 0.7f)
                for (i in 0 until pts.size - 1) if (i != 2) c.drawLine(pts[i][0], pts[i][1], pts[i + 1][0], pts[i + 1][1], p)
                for (q in pts) {
                    val path = Path(); val s = 9f
                    path.moveTo(q[0], q[1] - s); path.lineTo(q[0] + 2.5f, q[1] - 2.5f); path.lineTo(q[0] + s, q[1]); path.lineTo(q[0] + 2.5f, q[1] + 2.5f)
                    path.lineTo(q[0], q[1] + s); path.lineTo(q[0] - 2.5f, q[1] + 2.5f); path.lineTo(q[0] - s, q[1]); path.lineTo(q[0] - 2.5f, q[1] - 2.5f); path.close()
                    p.style = Paint.Style.FILL; p.color = st.accent; c.drawPath(path, p)
                }
                p.shader = RadialGradient(-4f, -4f, 22f, 0xFFF0E0FF.toInt(), 0xFF7A4CC0.toInt(), Shader.TileMode.CLAMP)
                p.style = Paint.Style.FILL; c.drawCircle(0f, 0f, 18f, p); p.shader = null
                p.style = Paint.Style.STROKE; p.strokeWidth = 3f; p.color = st.accent
                c.save(); c.rotate(-18f); c.drawOval(RectF(-34f, -8f, 34f, 8f), p); c.restore()
            }
            9 -> {   // ساکورا و موج
                val wave = Path(); wave.moveTo(-176f, 24f)
                for (i in 1..14) wave.quadTo(-176f + i * 25f - 12f, 24f + (if (i % 2 == 0) 12f else -12f), -176f + i * 25f, 24f)
                glowLine(c, wave, st.accent2, 3f)
                for (s in intArrayOf(-1, 1)) {
                    val br = Path(); br.moveTo(s * 40f, 6f); br.quadTo(s * 100f, -34f, s * 176f, -4f)
                    p.style = Paint.Style.STROKE; p.strokeWidth = 3f; p.color = 0xFF8A2A38.toInt(); c.drawPath(br, p)
                    for ((i, fx) in floatArrayOf(60f, 110f, 156f).withIndex()) {
                        val fy = if (i == 1) -14f else -6f
                        for (q in 0 until 5) {
                            val a = Math.toRadians(q * 72.0 - 90).toFloat()
                            p.style = Paint.Style.FILL; p.color = st.accent
                            c.drawCircle(s * fx + cos(a) * 8f, fy + sin(a) * 8f, 6.5f, p)
                        }
                        p.color = 0xFFFFE27A.toInt(); c.drawCircle(s * fx, fy, 3.5f, p)
                    }
                }
            }
            10 -> {  // صدف و مروارید
                val shell = Path(); shell.moveTo(-34f, 18f); shell.cubicTo(-40f, -34f, 40f, -34f, 34f, 18f); shell.close()
                p.shader = LinearGradient(0f, -30f, 0f, 20f, 0xFFFFFFFF.toInt(), 0xFFD8CBBE.toInt(), Shader.TileMode.CLAMP)
                p.style = Paint.Style.FILL; c.drawPath(shell, p); p.shader = null
                p.style = Paint.Style.STROKE; p.strokeWidth = 2f; p.color = ca(0xFF8A7A6A.toInt(), 0.8f)
                for (i in -3..3) c.drawLine(i * 4f, 16f, i * 12f, -24f + abs(i) * 4f, p)
                p.style = Paint.Style.FILL
                p.shader = RadialGradient(-3f, 12f, 16f, 0xFFFFFFFF.toInt(), 0xFFCFC4BA.toInt(), Shader.TileMode.CLAMP)
                c.drawCircle(0f, 18f, 13f, p); p.shader = null
                for (s in intArrayOf(-1, 1)) {
                    val sw = Path(); sw.moveTo(s * 44f, 6f); sw.cubicTo(s * 80f, -30f, s * 120f, 30f, s * 168f, -6f)
                    p.style = Paint.Style.STROKE; p.strokeWidth = 9f; p.color = st.accent; c.drawPath(sw, p)
                    p.strokeWidth = 2.5f; p.color = 0xFFE8D090.toInt(); c.drawPath(sw, p)
                    p.style = Paint.Style.FILL; p.color = st.accent2; c.drawCircle(s * 120f, 12f, 6f, p)
                }
            }
            11 -> {  // مدار
                for (s in intArrayOf(-1, 1)) {
                    val path = Path()
                    path.moveTo(s * 176f, 0f); path.lineTo(s * 120f, 0f); path.lineTo(s * 100f, -16f); path.lineTo(s * 40f, -16f)
                    path.moveTo(s * 176f, 14f); path.lineTo(s * 150f, 14f); path.lineTo(s * 134f, 28f); path.lineTo(s * 70f, 28f)
                    glowLine(c, path, st.accent, 2.5f)
                    p.style = Paint.Style.FILL; p.color = st.accent
                    c.drawCircle(s * 40f, -16f, 5f, p); c.drawCircle(s * 70f, 28f, 5f, p)
                    for (i in 0..2) {
                        val sl = Path(); sl.moveTo(s * (80f + i * 12f), 4f); sl.lineTo(s * (88f + i * 12f), -12f)
                        glowLine(c, sl, st.accent2, 3f)
                    }
                }
            }
            12 -> {  // ققنوس
                for (s in intArrayOf(-1, 1)) for (i in 0..5) {
                    c.save(); c.translate(s * 34f, 0f)
                    c.rotate(s * (-52f + i * 18f))
                    val len = 130f - i * 6f
                    val f = Path(); f.moveTo(0f, 0f); f.quadTo(len * 0.5f, -16f, len * s * 1f / s, 0f); f.quadTo(len * 0.5f, 16f, 0f, 0f)
                    p.shader = LinearGradient(0f, 0f, len, 0f, st.accent2, st.accent, Shader.TileMode.CLAMP)
                    p.style = Paint.Style.FILL; c.drawPath(f, p); p.shader = null
                    p.style = Paint.Style.STROKE; p.strokeWidth = 1.8f; p.color = darken(st.accent, 0.4f); c.drawPath(f, p)
                    c.restore()
                }
                gem(c, 0f, 0f, 28f, k(0xFFFFE27A), k(0xFFFF8A1A), k(0xFFC0300A), st.accent2)
            }
            13 -> {  // سحابی / قطب‌نما
                val star = Path()
                val R1 = 46f; val R2 = 14f
                for (i in 0 until 16) {
                    val rr = if (i % 2 == 0) (if (i % 4 == 0) R1 else R1 * 0.62f) else R2
                    val a = Math.toRadians(i * 22.5 - 90).toFloat()
                    if (i == 0) star.moveTo(cos(a) * rr, sin(a) * rr) else star.lineTo(cos(a) * rr, sin(a) * rr)
                }
                star.close()
                p.shader = RadialGradient(0f, 0f, 48f, 0xFFFFFFFF.toInt(), st.accent, Shader.TileMode.CLAMP)
                p.style = Paint.Style.FILL; c.drawPath(star, p); p.shader = null
                p.style = Paint.Style.STROKE; p.strokeWidth = 2.5f; p.color = st.accent2; c.drawCircle(0f, 0f, 30f, p)
                for (s in intArrayOf(-1, 1)) {
                    c.drawOval(RectF(min(s * 60f, s * 176f), -13f, max(s * 60f, s * 176f), 13f), p)
                    p.style = Paint.Style.FILL; p.color = st.accent
                    c.drawCircle(s * 118f, 0f, 4f, p); c.drawCircle(s * 70f, 0f, 3f, p)
                    p.style = Paint.Style.STROKE
                }
            }
            14 -> {  // صحرا
                for (s in intArrayOf(-1, 1)) {
                    val d = Path(); d.moveTo(s * 20f, 0f); d.lineTo(s * 96f, -20f); d.lineTo(s * 176f, 0f); d.lineTo(s * 96f, 20f); d.close()
                    p.shader = LinearGradient(0f, -20f, 0f, 20f, lighten(st.accent, 0.3f), darken(st.accent, 0.25f), Shader.TileMode.CLAMP)
                    p.style = Paint.Style.FILL; c.drawPath(d, p); p.shader = null
                    p.style = Paint.Style.STROKE; p.strokeWidth = 3f; p.color = st.accent2; c.drawPath(d, p)
                }
                gem(c, 0f, 0f, 24f, k(0xFF5CE8EE), k(0xFF1AA8B4), k(0xFF0A6E78), st.accent2)
            }
            15 -> {  // کلاسیک
                p.style = Paint.Style.STROKE; p.strokeWidth = 2f; p.color = ca(st.accent, 0.85f)
                c.drawLine(-170f, 0f, -26f, 0f, p); c.drawLine(26f, 0f, 170f, 0f, p)
                for (x in floatArrayOf(-110f, 110f)) {
                    val d = Path(); d.moveTo(x, -9f); d.lineTo(x + 7f, 0f); d.lineTo(x, 9f); d.lineTo(x - 7f, 0f); d.close()
                    p.style = Paint.Style.FILL; p.color = st.accent; c.drawPath(d, p)
                }
                gem(c, 0f, 0f, 16f, st.accent2, lighten(st.accent2, 0.2f), darken(st.accent2, 0.2f), st.accent)
            }
            16 -> {  // نئون
                val l = Path(); l.moveTo(-176f, 0f); l.lineTo(-40f, 0f); l.lineTo(-24f, -14f); l.lineTo(-10f, -14f)
                glowLine(c, l, st.accent, 3.5f)
                val r = Path(); r.moveTo(176f, 0f); r.lineTo(40f, 0f); r.lineTo(24f, 14f); r.lineTo(10f, 14f)
                glowLine(c, r, st.accent2, 3.5f)
            }
        }
        c.restore()
    }
}
