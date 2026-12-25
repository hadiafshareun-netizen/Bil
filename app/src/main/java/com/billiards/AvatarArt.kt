package com.billiards

import android.content.Context
import android.graphics.*
import android.view.View
import kotlin.math.*

/** آواتارهای انیمیشنی پروفایل (هشت شخصیت) — همه با کد کشیده می‌شوند. */
object AvatarArt {
    val NAMES = arrayOf("ربات", "نینجا", "فضانورد", "روباه", "گرگ شب", "جادوگر", "سلطان", "بازیکن حرفه‌ای", "قهرمان آبی")
    const val COUNT = 9
    var imgAvatar: Bitmap? = null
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
            0 -> robot(c, t); 1 -> ninja(c, t); 2 -> astro(c, t); 3 -> fox(c, t)
            4 -> wolf(c, t); 5 -> wizard(c, t); 6 -> king(c, t); 7 -> pro(c, t); else -> imgAv(c, t)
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

    private fun imgAv(c: Canvas, t: Float) {
        bg(c, k(0xFF0B1F6B), k(0xFF040A28))
        val b = imgAvatar ?: return
        val sc = 1f + 0.012f * sin(t * 1.6f)
        c.save(); c.scale(sc, sc)
        reset(); p.isFilterBitmap = true
        rf.set(-100f, -100f, 100f, 100f)
        c.drawBitmap(b, null, rf, p)
        c.restore()
        sparkles(c, t, k(0xFF80D8FF), 5)
    }

    // ---------------------------------------------------------------- 0 ربات
    private fun robot(c: Canvas, t: Float) {
        bg(c, k(0xFF2450C8), k(0xFF070C28))
        val bob = sin(t * 1.8f) * 2.5f
        fill(k(0xFF9AA6B8)); grad(56f, 110f, k(0xFFD7DEE8), k(0xFF5A6678)); rr(c, -74f, 60f, 74f, 130f, 30f)
        fill(k(0xFF40485A)); rr(c, -16f, 44f, 16f, 66f, 4f)
        c.save(); c.translate(0f, bob)
        for (s in intArrayOf(-1, 1)) {
            fill(k(0xFF2979FF)); c.drawCircle(s * 64f, -2f, 12f, p)
            fill(ca(k(0xFF80D8FF), 0.5f + 0.4f * sin(t * 3f))); c.drawCircle(s * 64f, -2f, 6f, p)
        }
        reset(); grad(-60f, 54f, k(0xFFFFFFFF), k(0xFF8896A8)); rr(c, -58f, -56f, 58f, 52f, 28f)
        fill(k(0xFF081028)); rr(c, -46f, -34f, 46f, 16f, 18f)
        val bl = blink(t)
        for (s in intArrayOf(-1, 1)) {
            reset(); p.shader = RadialGradient(s * 22f, -10f, 20f, k(0xFF7CF8FF), 0x0000E5FF, Shader.TileMode.CLAMP); c.drawCircle(s * 22f, -10f, 20f, p)
            fill(k(0xFFBFFBFF)); oval(c, s * 22f - 10f, -10f - 8f * bl, s * 22f + 10f, -10f + 8f * bl)
        }
        c.save(); path.reset(); rf.set(-46f, -34f, 46f, 16f); path.addRoundRect(rf, 18f, 18f, Path.Direction.CW); c.clipPath(path)
        val sx = ((t * 40f) % 140f) - 70f
        reset(); p.shader = LinearGradient(sx - 14f, 0f, sx + 14f, 0f, 0x00FFFFFF, 0x55FFFFFF, Shader.TileMode.CLAMP); c.drawRect(sx - 14f, -34f, sx + 14f, 16f, p)
        c.restore()
        fill(k(0xFF1A2236)); rr(c, -24f, 28f, 24f, 42f, 6f)
        reset(); p.color = k(0xFF5A6A88); p.strokeWidth = 2f
        for (i in -2..2) c.drawLine(i * 8f, 30f, i * 8f, 40f, p)
        reset(); p.color = k(0xFFB0BAC8); p.strokeWidth = 3f; c.drawLine(0f, -56f, 0f, -78f, p)
        fill(if (sin(t * 5f) > 0) k(0xFFFF4A4A) else k(0xFF40E0FF)); c.drawCircle(0f, -82f, 6f, p)
        c.restore()
    }

    // ---------------------------------------------------------------- 1 نینجا
    private fun ninja(c: Canvas, t: Float) {
        bg(c, k(0xFF8A1410), k(0xFF1A0404))
        fill(k(0xFF121214)); rr(c, -76f, 62f, 76f, 130f, 30f)
        fill(k(0xFFC0201A)); rr(c, -34f, 46f, 34f, 70f, 8f)
        val bob = sin(t * 1.6f) * 2f
        c.save(); c.translate(0f, bob)
        reset(); grad(-60f, 56f, k(0xFF2A2A30), k(0xFF050507)); c.drawCircle(0f, -4f, 58f, p)
        fill(k(0xFFE9B98C)); rr(c, -42f, -24f, 42f, 14f, 12f)
        val bl = blink(t, 1f)
        for (s in intArrayOf(-1, 1)) {
            fill(Color.WHITE); path.reset()
            path.moveTo(s * 8f, -6f); path.lineTo(s * 34f, -14f * bl - 2f); path.lineTo(s * 34f, 2f); path.lineTo(s * 10f, 4f); path.close()
            c.drawPath(path, p)
            fill(k(0xFF101018)); c.drawCircle(s * 22f, -4f, 5f * bl.coerceAtLeast(0.3f), p)
            fill(Color.WHITE); c.drawCircle(s * 20f, -6f, 1.8f, p)
            reset(); p.color = k(0xFF111111); p.strokeWidth = 4f; p.style = Paint.Style.STROKE
            c.drawLine(s * 6f, -14f, s * 38f, -26f, p)
        }
        fill(k(0xFFD0201A)); rr(c, -60f, -34f, 60f, -20f, 3f)
        fill(k(0xFFC8CCD4)); rr(c, -16f, -36f, 16f, -18f, 3f)
        reset(); p.color = k(0xFFD0201A); p.style = Paint.Style.STROKE; p.strokeWidth = 9f; p.strokeCap = Paint.Cap.ROUND
        for (i in 0..1) {
            path.reset(); path.moveTo(58f, -28f + i * 6f)
            path.cubicTo(78f, -26f + sin(t * 3f + i) * 8f, 90f, -10f + sin(t * 3f + i + 1f) * 10f, 96f, 6f + i * 8f + sin(t * 3f) * 6f)
            c.drawPath(path, p)
        }
        c.restore()
    }

    // ---------------------------------------------------------------- 2 فضانورد
    private fun astro(c: Canvas, t: Float) {
        bg(c, k(0xFF16165A), k(0xFF000008))
        val r = java.util.Random(4)
        for (i in 0 until 20) {
            fill(ca(Color.WHITE, 0.3f + 0.7f * abs(sin(t * 1.5f + i))))
            c.drawCircle(r.nextFloat() * 200f - 100f, r.nextFloat() * 200f - 100f, 1f + r.nextFloat() * 1.5f, p)
        }
        fill(k(0xFFDDE3EC)); rr(c, -74f, 62f, 74f, 130f, 30f)
        fill(k(0xFF8A94A4)); rr(c, -48f, 46f, 48f, 68f, 10f)
        fill(k(0xFFE53935)); c.drawCircle(-44f, 90f, 7f, p)
        val bob = sin(t * 1.4f) * 3f
        c.save(); c.translate(0f, bob)
        reset(); p.shader = RadialGradient(-20f, -30f, 90f, Color.WHITE, k(0xFFA8B6C8), Shader.TileMode.CLAMP); c.drawCircle(0f, -4f, 62f, p)
        for (s in intArrayOf(-1, 1)) { fill(k(0xFF8A94A4)); c.drawCircle(s * 62f, -4f, 10f, p) }
        reset(); grad(-36f, 34f, k(0xFFFFD27A), k(0xFF1A0E02)); oval(c, -44f, -36f, 44f, 34f)
        c.save(); path.reset(); rf.set(-44f, -36f, 44f, 34f); path.addOval(rf, Path.Direction.CW); c.clipPath(path)
        val sx = ((t * 25f) % 160f) - 80f
        reset(); p.color = ca(Color.WHITE, 0.28f); p.strokeWidth = 10f; p.style = Paint.Style.STROKE
        c.drawLine(sx - 30f, 40f, sx + 30f, -40f, p)
        fill(ca(k(0xFF40C4FF), 0.55f)); c.drawCircle(18f, -10f, 11f, p)
        fill(ca(Color.WHITE, 0.35f)); c.drawCircle(14f, -14f, 3.5f, p)
        c.restore()
        reset(); p.color = k(0xFF8A94A4); p.strokeWidth = 3f; c.drawLine(40f, -52f, 54f, -78f, p)
        fill(if (sin(t * 4f) > 0) k(0xFFFF4A4A) else k(0xFF552222)); c.drawCircle(56f, -82f, 5f, p)
        c.restore()
    }

    // ---------------------------------------------------------------- 3 روباه
    private fun fox(c: Canvas, t: Float) {
        bg(c, k(0xFFFFC36A), k(0xFFA8410A))
        val tw = sin(t * 3f) * 3f
        for (s in intArrayOf(-1, 1)) {
            fill(k(0xFFE8731A)); path.reset(); path.moveTo(s * 56f, -26f); path.lineTo(s * (36f + tw), -88f); path.lineTo(s * 8f, -44f); path.close(); c.drawPath(path, p)
            fill(k(0xFF3A1606)); path.reset(); path.moveTo(s * 46f, -34f); path.lineTo(s * (36f + tw), -72f); path.lineTo(s * 20f, -42f); path.close(); c.drawPath(path, p)
        }
        reset(); grad(-60f, 66f, k(0xFFFF9A3A), k(0xFFD85A0A))
        path.reset(); path.moveTo(-64f, -24f); path.quadTo(-64f, 34f, 0f, 68f); path.quadTo(64f, 34f, 64f, -24f); path.quadTo(0f, -58f, -64f, -24f); path.close()
        c.drawPath(path, p)
        fill(Color.WHITE)
        for (s in intArrayOf(-1, 1)) { path.reset(); path.moveTo(s * 64f, 4f); path.quadTo(s * 40f, 52f, 0f, 68f); path.quadTo(s * 30f, 30f, s * 10f, 30f); path.quadTo(s * 46f, 24f, s * 64f, 4f); path.close(); c.drawPath(path, p) }
        fill(k(0xFF14100E)); oval(c, -9f, 44f, 9f, 56f)
        val bl = blink(t, 0.5f)
        for (s in intArrayOf(-1, 1)) {
            fill(k(0xFFFFD54F)); oval(c, s * 26f - 11f, -4f - 9f * bl, s * 26f + 11f, -4f + 9f * bl)
            fill(Color.BLACK); oval(c, s * 26f - 2.5f, -4f - 8f * bl, s * 26f + 2.5f, -4f + 8f * bl)
            reset(); p.color = k(0xFF3A1606); p.strokeWidth = 3.5f; p.style = Paint.Style.STROKE
            c.drawLine(s * 12f, -20f, s * 40f, -26f, p)
        }
        reset(); p.color = ca(Color.WHITE, 0.8f); p.strokeWidth = 1.5f
        for (s in intArrayOf(-1, 1)) for (i in -1..1) c.drawLine(s * 34f, 40f + i * 4f, s * 70f, 36f + i * 9f, p)
    }

    // ---------------------------------------------------------------- 4 گرگ
    private fun wolf(c: Canvas, t: Float) {
        bg(c, k(0xFF14506E), k(0xFF02080E))
        fill(ca(k(0xFFFFF3B0), 0.25f)); c.drawCircle(52f, -50f, 30f + 3f * sin(t * 2f), p)
        fill(k(0xFFFFF3B0)); c.drawCircle(52f, -50f, 18f, p)
        val tw = sin(t * 2.4f) * 2.5f
        for (s in intArrayOf(-1, 1)) {
            fill(k(0xFF6A7482)); path.reset(); path.moveTo(s * 58f, -20f); path.lineTo(s * (46f + tw), -90f); path.lineTo(s * 12f, -42f); path.close(); c.drawPath(path, p)
            fill(k(0xFF2A303A)); path.reset(); path.moveTo(s * 48f, -30f); path.lineTo(s * (45f + tw), -74f); path.lineTo(s * 24f, -40f); path.close(); c.drawPath(path, p)
        }
        reset(); grad(-60f, 70f, k(0xFF9AA4B2), k(0xFF4A5362))
        path.reset(); path.moveTo(-60f, -26f); path.quadTo(-70f, 30f, -26f, 56f); path.lineTo(-14f, 84f); path.lineTo(14f, 84f); path.lineTo(26f, 56f); path.quadTo(70f, 30f, 60f, -26f); path.quadTo(0f, -56f, -60f, -26f); path.close()
        c.drawPath(path, p)
        fill(k(0xFFD5DAE2)); path.reset(); path.moveTo(-22f, 18f); path.quadTo(0f, 6f, 22f, 18f); path.lineTo(16f, 74f); path.lineTo(-16f, 74f); path.close(); c.drawPath(path, p)
        fill(k(0xFF0E0F12)); oval(c, -12f, 66f, 12f, 82f)
        val g = 0.6f + 0.4f * sin(t * 2f)
        for (s in intArrayOf(-1, 1)) {
            reset(); p.shader = RadialGradient(s * 28f, -4f, 22f, ca(k(0xFFFFE02E), g), 0x00FFE02E, Shader.TileMode.CLAMP); c.drawCircle(s * 28f, -4f, 22f, p)
            fill(k(0xFFFFE02E)); path.reset(); path.moveTo(s * 14f, -2f); path.lineTo(s * 40f, -12f * blink(t, 2f)); path.lineTo(s * 40f, 2f); path.close(); c.drawPath(path, p)
            fill(Color.BLACK); c.drawCircle(s * 30f, -3f, 2.6f, p)
        }
    }

    // ---------------------------------------------------------------- 5 جادوگر
    private fun wizard(c: Canvas, t: Float) {
        bg(c, k(0xFF5A2CB0), k(0xFF0A0420))
        sparkles(c, t, k(0xFFFFE27A), 8)
        fill(k(0xFF1F2A8A)); rr(c, -76f, 62f, 76f, 130f, 30f)
        reset(); grad(-30f, 70f, k(0xFFEBBE92), k(0xFFC98F62)); c.drawCircle(0f, 10f, 38f, p)
        fill(k(0xFFF4F4F8)); path.reset(); path.moveTo(-40f, 18f); path.quadTo(-44f, 58f, 0f, 92f); path.quadTo(44f, 58f, 40f, 18f)
        path.quadTo(24f, 40f, 0f, 36f); path.quadTo(-24f, 40f, -40f, 18f); path.close(); c.drawPath(path, p)
        val bl = blink(t, 1.5f)
        for (s in intArrayOf(-1, 1)) { fill(Color.WHITE); oval(c, s * 16f - 7f, 2f - 6f * bl, s * 16f + 7f, 2f + 6f * bl); fill(k(0xFF1A2A6A)); c.drawCircle(s * 16f, 2f, 3.2f, p)
            fill(Color.WHITE); path.reset(); path.moveTo(s * 6f, -10f); path.quadTo(s * 18f, -20f, s * 30f, -8f); path.lineTo(s * 28f, -4f); path.quadTo(s * 16f, -14f, s * 8f, -4f); path.close(); c.drawPath(path, p) }
        fill(k(0xFFD9A37A)); oval(c, -6f, 10f, 6f, 24f)
        val tip = sin(t * 2f) * 8f
        fill(k(0xFF14196A)); oval(c, -72f, -28f, 72f, -6f)
        reset(); grad(-110f, -14f, k(0xFF3A4CD8), k(0xFF1A2090))
        path.reset(); path.moveTo(-50f, -18f); path.quadTo(-20f, -60f, 14f + tip, -104f); path.quadTo(24f, -50f, 50f, -18f); path.close(); c.drawPath(path, p)
        for (i in 0..3) { fill(k(0xFFFFE27A)); c.drawCircle(-18f + i * 12f + tip * 0.2f, -34f - (i % 2) * 16f, 2.5f + (i % 2), p) }
        fill(k(0xFFFFD54F)); rr(c, -52f, -22f, 52f, -14f, 3f)
    }

    // ---------------------------------------------------------------- 6 سلطان
    private fun king(c: Canvas, t: Float) {
        bg(c, k(0xFFE8B83A), k(0xFF3A2504))
        fill(k(0xFFB0121C)); rr(c, -78f, 62f, 78f, 130f, 30f)
        fill(k(0xFFF8F8F8))
        for (i in -4..4) c.drawCircle(i * 17f, 64f, 11f, p)
        fill(k(0xFF2A1608)); path.reset(); path.moveTo(-40f, 16f); path.quadTo(-44f, 62f, 0f, 76f); path.quadTo(44f, 62f, 40f, 16f); path.quadTo(0f, 34f, -40f, 16f); path.close(); c.drawPath(path, p)
        reset(); grad(-30f, 56f, k(0xFFF0C298), k(0xFFC98C60)); c.drawCircle(0f, 6f, 40f, p)
        val bl = blink(t, 3f)
        for (s in intArrayOf(-1, 1)) { fill(Color.WHITE); oval(c, s * 16f - 7f, -4f - 5.5f * bl, s * 16f + 7f, -4f + 5.5f * bl); fill(k(0xFF3A2410)); c.drawCircle(s * 16f, -4f, 3.2f, p)
            reset(); p.color = k(0xFF2A1608); p.strokeWidth = 4f; p.style = Paint.Style.STROKE; c.drawLine(s * 6f, -15f, s * 28f, -17f, p) }
        reset(); p.color = k(0xFF2A1608); p.style = Paint.Style.STROKE; p.strokeWidth = 6f; p.strokeCap = Paint.Cap.ROUND
        path.reset(); path.moveTo(0f, 14f); path.cubicTo(-12f, 8f, -26f, 12f, -34f, 24f); c.drawPath(path, p)
        path.reset(); path.moveTo(0f, 14f); path.cubicTo(12f, 8f, 26f, 12f, 34f, 24f); c.drawPath(path, p)
        reset(); grad(-82f, -38f, k(0xFFFFE27A), k(0xFFB8821A))
        path.reset(); path.moveTo(-46f, -38f); path.lineTo(-48f, -74f); path.lineTo(-24f, -54f); path.lineTo(0f, -84f); path.lineTo(24f, -54f); path.lineTo(48f, -74f); path.lineTo(46f, -38f); path.close()
        c.drawPath(path, p)
        fill(k(0xFFE5232E)); c.drawCircle(0f, -56f, 6f, p)
        fill(k(0xFF2E86FF)); c.drawCircle(-28f, -50f, 5f, p); c.drawCircle(28f, -50f, 5f, p)
        val sp = abs(sin(t * 2.5f))
        reset(); p.color = ca(Color.WHITE, sp); p.strokeWidth = 2f; p.style = Paint.Style.STROKE
        c.drawLine(-6f, -64f, 6f, -64f, p); c.drawLine(0f, -70f, 0f, -58f, p)
    }

    // ---------------------------------------------------------------- 7 بازیکن حرفه‌ای
    private fun pro(c: Canvas, t: Float) {
        bg(c, k(0xFF22B06A), k(0xFF053018))
        fill(k(0xFF15151A)); rr(c, -76f, 62f, 76f, 130f, 30f)
        fill(k(0xFFF4F4F4)); rr(c, -6f, 62f, 6f, 130f, 2f)
        reset(); grad(-30f, 56f, k(0xFFEFBE94), k(0xFFC48A5E)); c.drawCircle(0f, 14f, 44f, p)
        reset(); p.color = k(0xFF8A4E28); p.style = Paint.Style.STROKE; p.strokeWidth = 4f; p.strokeCap = Paint.Cap.ROUND
        path.reset(); path.moveTo(-16f, 40f); path.quadTo(2f, 50f, 20f, 36f); c.drawPath(path, p)
        reset(); grad(-56f, -10f, k(0xFFE8362C), k(0xFFA81410))
        path.reset(); path.moveTo(-50f, -8f); path.cubicTo(-50f, -64f, 50f, -64f, 50f, -8f); path.close(); c.drawPath(path, p)
        fill(k(0xFFA81410)); path.reset(); path.moveTo(-54f, -8f); path.quadTo(0f, 8f, 70f, -4f); path.lineTo(66f, -14f); path.quadTo(0f, -10f, -54f, -16f); path.close(); c.drawPath(path, p)
        fill(k(0xFF141414)); c.drawCircle(0f, -34f, 11f, p)
        fill(Color.WHITE); c.drawCircle(0f, -34f, 6f, p); fill(k(0xFF141414)); c.drawCircle(0f, -34f, 3.4f, p)
        fill(k(0xFF0C0C10)); rr(c, -40f, 2f, -3f, 26f, 9f); rr(c, 3f, 2f, 40f, 26f, 9f)
        rr(c, -4f, 8f, 4f, 13f, 2f)
        val gx = ((t * 50f) % 120f) - 60f
        c.save(); path.reset(); rf.set(-40f, 2f, 40f, 26f); path.addRoundRect(rf, 9f, 9f, Path.Direction.CW); c.clipPath(path)
        reset(); p.color = ca(Color.WHITE, 0.5f); p.strokeWidth = 6f; p.style = Paint.Style.STROKE; c.drawLine(gx - 10f, 30f, gx + 8f, -2f, p)
        c.restore()
        val ang = t * 1.2f
        reset(); p.shader = RadialGradient(56f - 4f, 78f - 6f, 24f, k(0xFF5A5A62), k(0xFF050506), Shader.TileMode.CLAMP); c.drawCircle(56f, 78f, 20f, p)
        fill(Color.WHITE); c.drawCircle(56f + cos(ang) * 6f, 78f + sin(ang) * 4f, 7f, p)
        fill(Color.BLACK); c.drawCircle(56f + cos(ang) * 6f, 78f + sin(ang) * 4f, 3.2f, p)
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
