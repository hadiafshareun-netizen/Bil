package com.billiards

import android.content.Context
import android.content.SharedPreferences
import android.graphics.*
import android.view.MotionEvent
import android.view.View
import kotlin.math.*

/** صفحه اصلی با انیمیشن زنده (همه‌چیز با Canvas کشیده می‌شود). */
class HomeView(ctx: Context, private val prefs: SharedPreferences, private val cb: HomeView.Callbacks) : View(ctx) {

    interface Callbacks {
        fun onRobot(level: Int)
        fun onBluetooth()
        fun onSoon(what: String)
        fun onProfile()
    }

    private var w = 0f
    private var h = 0f
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Typeface.DEFAULT_BOLD; textAlign = Paint.Align.CENTER }
    private val path = Path()
    private val rect = RectF()
    private val rects = HashMap<String, RectF>()
    private var pressed: String? = null
    private val t0 = System.nanoTime()
    private var lastT = 0f

    private var level = prefs.getInt("level", 2)
    private var pro = prefs.getBoolean("pro", false)
    private var matchMin = prefs.getInt("matchMin", 0)

    private class Mote(var x: Float, val y0: Float, val r: Float, val sp: Float, val ph: Float, val col: Int) { var y = y0 }
    private val motes = ArrayList<Mote>()

    private val BALLS = intArrayOf(
        0xFFFFC107.toInt(), 0xFF1E5BD6.toInt(), 0xFFE53935.toInt(), 0xFF7B1FA2.toInt(),
        0xFFFF6F00.toInt(), 0xFF1B8E3E.toInt(), 0xFF8B1A1A.toInt()
    )

    // ---------- کمکی‌ها ----------
    private fun ca(col: Int, f: Float): Int {
        val a = ((col ushr 24) * f).toInt().coerceIn(0, 255)
        return (col and 0x00FFFFFF) or (a shl 24)
    }

    private fun fa(s: String): String {
        val sb = StringBuilder()
        for (ch in s) sb.append(if (ch in '0'..'9') ('۰' + (ch - '0')) else ch)
        return sb.toString()
    }

    private fun txt(c: Canvas, s: String, x: Float, y: Float, size: Float, color: Int,
                    align: Paint.Align = Paint.Align.CENTER) {
        tp.reset(); tp.isAntiAlias = true
        tp.typeface = Typeface.DEFAULT_BOLD
        tp.textAlign = align
        tp.textSize = size
        tp.color = color
        c.drawText(s, x, y + size * 0.35f, tp)
    }

    private fun fresh() { p.reset(); p.isAntiAlias = true }

    private fun glowRR(c: Canvas, r: RectF, rad: Float, color: Int, pulse: Float) {
        fresh(); p.style = Paint.Style.STROKE
        for (i in 4 downTo 1) {
            p.strokeWidth = i * w * 0.007f
            p.color = ca(color, 0.10f * pulse)
            c.drawRoundRect(r, rad, rad, p)
        }
        p.strokeWidth = w * 0.004f
        p.color = ca(color, 0.95f)
        c.drawRoundRect(r, rad, rad, p)
    }

    private fun ball(c: Canvas, x: Float, y: Float, r: Float, col: Int, a: Float, number: Int = 0, stripe: Boolean = false) {
        fresh()
        p.color = ca(0x66000000, a)
        c.drawCircle(x + r * 0.18f, y + r * 0.25f, r, p)
        if (stripe) {
            p.color = ca(0xFFF6F6F0.toInt(), a)
            c.drawCircle(x, y, r, p)
            c.save(); path.reset(); path.addCircle(x, y, r, Path.Direction.CW); c.clipPath(path)
            p.color = ca(col, a)
            c.drawRect(x - r, y - r * 0.5f, x + r, y + r * 0.5f, p)
            c.restore()
        } else {
            p.color = ca(col, a)
            c.drawCircle(x, y, r, p)
        }
        if (number > 0) {
            p.color = ca(0xFFF6F6F0.toInt(), a)
            c.drawCircle(x, y, r * 0.46f, p)
            txt(c, number.toString(), x, y, r * 0.62f, ca(0xFF000000.toInt(), a))
        }
        fresh()
        p.shader = RadialGradient(x - r * 0.35f, y - r * 0.4f, r * 1.5f,
            intArrayOf(ca(0x88FFFFFF.toInt(), a), 0x00FFFFFF, ca(0x88000000.toInt(), a)),
            floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP)
        c.drawCircle(x, y, r, p)
    }

    // ---------- چیدمان ----------
    override fun onSizeChanged(nw: Int, nh: Int, ow: Int, oh: Int) {
        w = nw.toFloat(); h = nh.toFloat()
        rects.clear()
        rects["profile"] = RectF(w * 0.03f, h * 0.014f, w * 0.56f, h * 0.07f)
        rects["coins"] = RectF(w * 0.64f, h * 0.018f, w * 0.97f, h * 0.066f)
        rects["online"] = RectF(w * 0.04f, h * 0.545f, w * 0.34f, h * 0.70f)
        rects["bt"] = RectF(w * 0.355f, h * 0.545f, w * 0.645f, h * 0.70f)
        rects["robot"] = RectF(w * 0.66f, h * 0.545f, w * 0.96f, h * 0.70f)
        val gap = w * 0.012f
        fun row(key: String, y0: Float, y1: Float, n: Int) {
            val x0 = w * 0.32f
            val x1 = w * 0.955f
            val cw = (x1 - x0 - gap * (n - 1)) / n
            for (i in 0 until n) rects["$key$i"] = RectF(x0 + i * (cw + gap), y0, x0 + i * (cw + gap) + cw, y1)
            rects["${key}Panel"] = RectF(w * 0.04f, y0 - h * 0.006f, w * 0.96f, y1 + h * 0.006f)
        }
        row("lvl", h * 0.718f, h * 0.762f, 3)
        row("mode", h * 0.778f, h * 0.822f, 2)
        row("time", h * 0.838f, h * 0.882f, 4)
        for (i in 0..3) rects["nav$i"] = RectF(w * (0.02f + 0.24f * i), h * 0.915f, w * (0.26f + 0.24f * i), h * 0.995f)
        motes.clear()
        val r = java.util.Random(7)
        for (i in 0 until 55) {
            motes.add(Mote(r.nextFloat() * w, r.nextFloat() * h, w * (0.002f + r.nextFloat() * 0.005f),
                h * (0.01f + r.nextFloat() * 0.04f), r.nextFloat() * 6.28f,
                if (r.nextBoolean()) 0xFF80D8FF.toInt() else 0xFFE1BEE7.toInt()))
        }
    }

    // ---------- رسم ----------
    override fun onDraw(c: Canvas) {
        if (w == 0f) return
        val t = (System.nanoTime() - t0) / 1e9f
        val dt = (t - lastT).coerceIn(0f, 0.05f)
        lastT = t
        drawBackground(c, t, dt)
        drawScene(c, t)
        drawBadge(c, t)
        drawTitle(c, t)
        drawTopBar(c, t)
        drawButtons(c, t)
        drawSettings(c, t)
        drawNav(c, t)
        postInvalidateOnAnimation()
    }

    private fun drawBackground(c: Canvas, t: Float, dt: Float) {
        fresh()
        p.shader = LinearGradient(0f, 0f, 0f, h,
            intArrayOf(0xFF1A0A45.toInt(), 0xFF0A1740.toInt(), 0xFF050B1E.toInt()),
            floatArrayOf(0f, 0.45f, 1f), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, w, h, p)
        val cols = intArrayOf(0xFF7C4DFF.toInt(), 0xFF00B0FF.toInt(), 0xFFE040FB.toInt())
        for (k in 0..2) {
            val cx = w * (0.5f + 0.38f * sin(t * 0.25f + k * 2.1f))
            val cy = h * (0.20f + 0.22f * k) + h * 0.04f * cos(t * 0.35f + k)
            fresh()
            p.shader = RadialGradient(cx, cy, w * 0.75f, ca(cols[k], 0.30f), ca(cols[k], 0f), Shader.TileMode.CLAMP)
            c.drawRect(0f, 0f, w, h, p)
        }
        for (k in 0..1) {
            val bx = w * (0.28f + 0.44f * k)
            val sway = sin(t * 0.6f + k * 1.7f) * w * 0.12f
            path.reset()
            path.moveTo(bx - w * 0.02f, 0f); path.lineTo(bx + w * 0.02f, 0f)
            path.lineTo(bx + sway + w * 0.28f, h * 0.5f); path.lineTo(bx + sway - w * 0.28f, h * 0.5f)
            path.close()
            fresh()
            p.shader = LinearGradient(0f, 0f, 0f, h * 0.5f, ca(cols[k], 0.28f), 0x00000000, Shader.TileMode.CLAMP)
            c.drawPath(path, p)
        }
        for (m in motes) {
            m.y -= m.sp * dt
            if (m.y < -h * 0.02f) { m.y = h * 1.02f }
            val a = 0.25f + 0.75f * abs(sin(t * 1.4f + m.ph))
            fresh(); p.color = ca(m.col, a * 0.8f)
            c.drawCircle(m.x + sin(t * 0.5f + m.ph) * w * 0.01f, m.y, m.r, p)
        }
    }

    private fun drawTrophy(c: Canvas, cx: Float, cy: Float, s: Float, col: Int) {
        fresh(); p.color = col
        path.reset()
        path.moveTo(cx - s * 0.45f, cy - s * 0.5f); path.lineTo(cx + s * 0.45f, cy - s * 0.5f)
        path.lineTo(cx + s * 0.35f, cy + s * 0.05f)
        path.quadTo(cx, cy + s * 0.45f, cx - s * 0.35f, cy + s * 0.05f); path.close()
        c.drawPath(path, p)
        c.drawRect(cx - s * 0.07f, cy + s * 0.2f, cx + s * 0.07f, cy + s * 0.42f, p)
        c.drawRoundRect(cx - s * 0.3f, cy + s * 0.4f, cx + s * 0.3f, cy + s * 0.55f, s * 0.05f, s * 0.05f, p)
        p.style = Paint.Style.STROKE; p.strokeWidth = s * 0.08f
        rect.set(cx - s * 0.7f, cy - s * 0.4f, cx - s * 0.3f, cy - s * 0.05f); c.drawArc(rect, 90f, 180f, false, p)
        rect.set(cx + s * 0.3f, cy - s * 0.4f, cx + s * 0.7f, cy - s * 0.05f); c.drawArc(rect, -90f, 180f, false, p)
    }

    private fun drawTopBar(c: Canvas, t: Float) {
        val pr = rects["profile"]!!
        val ph = pr.height()
        fresh(); p.color = 0xAA0B1B38.toInt()
        c.drawRoundRect(pr, ph * 0.5f, ph * 0.5f, p)
        glowRR(c, pr, ph * 0.5f, 0xFF40C4FF.toInt(), 0.7f + 0.3f * sin(t * 2f))
        val av = ph * 0.46f
        val ax = pr.left + ph * 0.5f
        val ay = pr.centerY()
        fresh(); p.shader = RadialGradient(ax, ay, av, 0xFF7C4DFF.toInt(), 0xFF1A237E.toInt(), Shader.TileMode.CLAMP)
        c.drawCircle(ax, ay, av, p)
        fresh(); p.style = Paint.Style.STROKE; p.strokeWidth = ph * 0.05f; p.color = 0xFF80D8FF.toInt()
        c.drawCircle(ax, ay, av, p)
        val name = prefs.getString("name", "بازیکن") ?: "بازیکن"
        txt(c, name.take(1), ax, ay, ph * 0.5f, Color.WHITE)
        txt(c, name, pr.left + ph * 1.15f, pr.top + ph * 0.32f, ph * 0.30f, Color.WHITE, Paint.Align.LEFT)
        val barX = pr.left + ph * 1.15f
        val barW = pr.width() * 0.34f
        val wins = prefs.getInt("wins", 0)
        val xp = (wins % 5) / 5f
        fresh(); p.color = 0x33FFFFFF
        c.drawRoundRect(barX, pr.top + ph * 0.62f, barX + barW, pr.top + ph * 0.74f, ph * 0.06f, ph * 0.06f, p)
        fresh(); p.shader = LinearGradient(barX, 0f, barX + barW, 0f, 0xFF00E5FF.toInt(), 0xFF2979FF.toInt(), Shader.TileMode.CLAMP)
        c.drawRoundRect(barX, pr.top + ph * 0.62f, barX + barW * max(0.08f, xp), pr.top + ph * 0.74f, ph * 0.06f, ph * 0.06f, p)
        val tx = pr.right - ph * 1.5f
        drawTrophy(c, tx, pr.centerY(), ph * 0.5f, 0xFFFFC107.toInt())
        txt(c, fa(prefs.getInt("trophies", 0).toString()), pr.right - ph * 0.65f, pr.centerY(), ph * 0.36f, Color.WHITE)

        val cr = rects["coins"]!!
        val chh = cr.height()
        fresh(); p.color = 0xAA0B1B38.toInt()
        c.drawRoundRect(cr, chh * 0.5f, chh * 0.5f, p)
        glowRR(c, cr, chh * 0.5f, 0xFFFFC107.toInt(), 0.6f)
        val cx0 = cr.left + chh * 0.55f
        fresh(); p.shader = RadialGradient(cx0, cr.centerY(), chh * 0.45f, 0xFFFFE082.toInt(), 0xFFFF8F00.toInt(), Shader.TileMode.CLAMP)
        c.drawCircle(cx0, cr.centerY(), chh * 0.42f, p)
        txt(c, "★", cx0, cr.centerY(), chh * 0.42f, 0xFFFFF8E1.toInt())
        txt(c, fa(String.format("%,d", prefs.getInt("coins", 0))), cr.centerX() - chh * 0.1f, cr.centerY(), chh * 0.42f, Color.WHITE)
        val px = cr.right - chh * 0.55f
        fresh(); p.color = 0xFF00BFA5.toInt()
        c.drawCircle(px, cr.centerY(), chh * 0.42f, p)
        fresh(); p.color = Color.WHITE; p.strokeWidth = chh * 0.09f; p.strokeCap = Paint.Cap.ROUND
        c.drawLine(px - chh * 0.18f, cr.centerY(), px + chh * 0.18f, cr.centerY(), p)
        c.drawLine(px, cr.centerY() - chh * 0.18f, px, cr.centerY() + chh * 0.18f, p)
    }

    private fun drawTitle(c: Canvas, t: Float) {
        val s = "ضربه نهایی"
        val size = w * 0.15f
        val cx = w / 2
        val cy = h * 0.135f + sin(t * 1.5f) * h * 0.004f
        tp.reset(); tp.isAntiAlias = true; tp.typeface = Typeface.DEFAULT_BOLD
        tp.textAlign = Paint.Align.CENTER; tp.textSize = size
        tp.style = Paint.Style.FILL
        tp.color = 0xFF1C1A6B.toInt()
        for (i in 9 downTo 1) c.drawText(s, cx, cy + size * 0.35f + i * h * 0.0018f, tp)
        tp.setShadowLayer(w * 0.04f, 0f, 0f, 0xFF7C4DFF.toInt())
        tp.style = Paint.Style.STROKE; tp.strokeWidth = w * 0.014f; tp.strokeJoin = Paint.Join.ROUND
        tp.color = 0xFF0E1250.toInt()
        c.drawText(s, cx, cy + size * 0.35f, tp)
        tp.clearShadowLayer()
        tp.style = Paint.Style.FILL
        val sweep = ((t * 0.45f) % 1.6f - 0.3f) * w
        tp.shader = LinearGradient(sweep - w * 0.2f, cy - size * 0.5f, sweep + w * 0.2f, cy + size * 0.5f,
            intArrayOf(0xFFB39DDB.toInt(), 0xFFFFFFFF.toInt(), 0xFF80D8FF.toInt(), 0xFFB39DDB.toInt()),
            floatArrayOf(0f, 0.45f, 0.6f, 1f), Shader.TileMode.CLAMP)
        c.drawText(s, cx, cy + size * 0.35f, tp)
        tp.shader = null
    }

    private fun drawBadge(c: Canvas, t: Float) {
        val cx = w / 2
        val cy = h * 0.262f
        val s = w * 0.15f
        val pulse = 0.6f + 0.4f * sin(t * 2f)
        fresh()
        p.shader = RadialGradient(cx, cy, s * 2.2f, ca(0xFFFFC107.toInt(), 0.35f * pulse), 0x00FFC107, Shader.TileMode.CLAMP)
        c.drawCircle(cx, cy, s * 2.2f, p)
        // برگ‌های غار
        for (side in intArrayOf(-1, 1)) {
            for (k in 0..6) {
                val th = Math.toRadians((-35 + k * 24).toDouble())
                val lx = cx + side * (s * 1.02f * cos(th)).toFloat()
                val ly = cy + s * 0.1f + (s * 1.02f * sin(th)).toFloat()
                c.save()
                c.translate(lx, ly)
                c.rotate(side * (k * 24f - 35f + 90f))
                fresh()
                p.color = if (k % 2 == 0) 0xFFFFC107.toInt() else 0xFFFFA000.toInt()
                rect.set(-s * 0.09f, -s * 0.2f, s * 0.09f, s * 0.2f)
                c.drawOval(rect, p)
                c.restore()
            }
        }
        // سپر
        fun shield(k: Float) {
            path.reset()
            path.moveTo(cx - s * 0.8f * k, cy - s * 0.7f * k); path.lineTo(cx + s * 0.8f * k, cy - s * 0.7f * k)
            path.lineTo(cx + s * 0.8f * k, cy + s * 0.1f * k)
            path.quadTo(cx + s * 0.8f * k, cy + s * 0.75f * k, cx, cy + s * 1.0f * k)
            path.quadTo(cx - s * 0.8f * k, cy + s * 0.75f * k, cx - s * 0.8f * k, cy + s * 0.1f * k)
            path.close()
        }
        shield(1f)
        fresh(); p.shader = LinearGradient(cx - s, cy - s, cx + s, cy + s, 0xFFFFE082.toInt(), 0xFFB26A00.toInt(), Shader.TileMode.CLAMP)
        c.drawPath(path, p)
        shield(0.85f)
        fresh(); p.shader = LinearGradient(0f, cy - s, 0f, cy + s, 0xFF1A237E.toInt(), 0xFF0A0F3A.toInt(), Shader.TileMode.CLAMP)
        c.drawPath(path, p)
        ball(c, cx, cy - s * 0.02f, s * 0.52f, 0xFF111111.toInt(), 1f, 8)
        // تاج
        val by = cy - s * 0.78f
        path.reset()
        path.moveTo(cx - s * 0.5f, by); path.lineTo(cx - s * 0.58f, by - s * 0.5f); path.lineTo(cx - s * 0.25f, by - s * 0.25f)
        path.lineTo(cx, by - s * 0.62f); path.lineTo(cx + s * 0.25f, by - s * 0.25f); path.lineTo(cx + s * 0.58f, by - s * 0.5f)
        path.lineTo(cx + s * 0.5f, by); path.close()
        fresh(); p.shader = LinearGradient(0f, by - s * 0.6f, 0f, by, 0xFFFFF176.toInt(), 0xFFFF8F00.toInt(), Shader.TileMode.CLAMP)
        c.drawPath(path, p)
        fresh(); p.color = 0xFFFFF59D.toInt()
        c.drawCircle(cx, by - s * 0.66f, s * 0.07f, p)
        c.drawCircle(cx - s * 0.58f, by - s * 0.54f, s * 0.06f, p)
        c.drawCircle(cx + s * 0.58f, by - s * 0.54f, s * 0.06f, p)
        // روبان
        rect.set(cx - s * 1.0f, cy + s * 0.72f, cx + s * 1.0f, cy + s * 1.04f)
        fresh(); p.shader = LinearGradient(0f, rect.top, 0f, rect.bottom, 0xFF283593.toInt(), 0xFF0D1457.toInt(), Shader.TileMode.CLAMP)
        c.drawRoundRect(rect, s * 0.08f, s * 0.08f, p)
        fresh(); p.style = Paint.Style.STROKE; p.strokeWidth = s * 0.03f; p.color = 0xFFFFC107.toInt()
        c.drawRoundRect(rect, s * 0.08f, s * 0.08f, p)
        txt(c, "قهرمان", cx, rect.centerY(), s * 0.24f, 0xFFFFE082.toInt())
        // برق ستاره
        val a = abs(sin(t * 2.2f))
        val sx = cx + s * 0.75f
        val sy = cy - s * 0.55f
        fresh(); p.color = ca(Color.WHITE, a)
        p.strokeWidth = s * 0.03f; p.style = Paint.Style.STROKE
        c.drawLine(sx - s * 0.18f * a, sy, sx + s * 0.18f * a, sy, p)
        c.drawLine(sx, sy - s * 0.18f * a, sx, sy + s * 0.18f * a, p)
    }

    // نگاشت پرسپکتیو میز: u در [-1,1] ، v در [0,1] (بالا → پایین)
    private val sceneTop get() = h * 0.315f
    private val sceneBot get() = h * 0.535f
    private fun px(u: Float, v: Float): Float {
        val half = lerp(w * 0.36f, w * 0.52f, v)
        return w / 2 + u * half
    }
    private fun py(v: Float) = lerp(sceneTop, sceneBot, v)
    private fun pr(v: Float) = lerp(w * 0.022f, w * 0.058f, v)
    private fun lerp(a: Float, b: Float, t: Float) = a + (b - a) * t
    private fun ease(t: Float): Float { val x = t.coerceIn(0f, 1f); return 1f - (1f - x) * (1f - x) }
    private fun easeIO(t: Float): Float { val x = t.coerceIn(0f, 1f); return x * x * (3f - 2f * x) }

    private fun poly(u0: Float, v0: Float, u1: Float, v1: Float): Path {
        val pp = Path()
        pp.moveTo(px(-u0, v0), py(v0)); pp.lineTo(px(u0, v0), py(v0))
        pp.lineTo(px(u1, v1), py(v1)); pp.lineTo(px(-u1, v1), py(v1)); pp.close()
        return pp
    }

    private fun drawScene(c: Canvas, t: Float) {
        val pulse = 0.65f + 0.35f * sin(t * 2.4f)
        // قاب میز و نئون
        val outer = poly(1.06f, -0.04f, 1.08f, 1.02f)
        fresh(); p.shader = LinearGradient(0f, sceneTop, 0f, sceneBot, 0xFF1B1F4F.toInt(), 0xFF0B1030.toInt(), Shader.TileMode.CLAMP)
        c.drawPath(outer, p)
        fresh(); p.style = Paint.Style.STROKE
        for (i in 4 downTo 1) { p.strokeWidth = i * w * 0.007f; p.color = ca(0xFF00E5FF.toInt(), 0.10f * pulse); c.drawPath(outer, p) }
        p.strokeWidth = w * 0.004f; p.color = ca(0xFF40C4FF.toInt(), 0.95f); c.drawPath(outer, p)
        // نمد
        val felt = poly(0.98f, 0.02f, 1.0f, 0.97f)
        fresh(); p.shader = RadialGradient(w / 2, py(0.5f), w * 0.6f, 0xFF1C8A8A.toInt(), 0xFF0A3E52.toInt(), Shader.TileMode.CLAMP)
        c.drawPath(felt, p)
        // جیب‌های کناری
        for (side in intArrayOf(-1, 1)) {
            fresh(); p.color = 0xFF02060F.toInt()
            rect.set(px(side * 1.0f, 0.04f) - pr(0.2f), py(0.04f) - pr(0.2f) * 0.7f, px(side * 1.0f, 0.04f) + pr(0.2f), py(0.04f) + pr(0.2f) * 0.7f)
            c.drawOval(rect, p)
        }
        // مثلث توپ‌ها
        var idx = 0
        for (r in 0..4) for (k in 0..r) {
            val u = (k - r / 2f) * 0.075f
            val v = 0.10f + r * 0.05f
            val bob = sin(t * 1.3f + idx * 0.7f) * h * 0.0008f
            ball(c, px(u, v), py(v) + bob, pr(v) * 0.9f, if (idx == 4) 0xFF111111.toInt() else BALLS[idx % 7], 1f, if (idx == 4) 8 else (idx % 7) + 1, idx % 2 == 1)
            idx++
        }
        // جیب بزرگ پایین-چپ
        val pkU = -0.86f; val pkV = 0.80f
        fresh(); p.color = 0xFF010409.toInt()
        rect.set(px(pkU, pkV) - pr(pkV) * 1.5f, py(pkV) - pr(pkV) * 1.1f, px(pkU, pkV) + pr(pkV) * 1.5f, py(pkV) + pr(pkV) * 1.1f)
        c.drawOval(rect, p)

        // انیمیشن ضربه: چرخه ۷ ثانیه‌ای
        val s = t % 7f
        val cueU0 = 0.55f; val cueV0 = 0.60f
        val eU = -0.18f; val eV = 0.66f
        val hitU = eU + 0.16f; val hitV = eV - 0.03f
        var cu = cueU0; var cv = cueV0
        var ca1 = 1f
        if (s in 1.95f..2.8f) { val k = ease((s - 1.95f) / 0.85f); cu = lerp(cueU0, hitU, k); cv = lerp(cueV0, hitV, k) }
        else if (s > 2.8f) { val k = ease((s - 2.8f) / 1.2f); cu = lerp(hitU, hitU - 0.12f, k); cv = lerp(hitV, hitV + 0.06f, k) }
        var bu = eU; var bv = eV; var ba = 1f; var bs = 1f
        if (s in 2.8f..3.9f) { val k = easeIO((s - 2.8f) / 1.1f); bu = lerp(eU, pkU, k); bv = lerp(eV, pkV, k) }
        else if (s > 3.9f) { bu = pkU; bv = pkV; val k = ((s - 3.9f) / 0.5f).coerceIn(0f, 1f); bs = 1f - k; ba = 1f - k }
        if (s > 5.6f) { val k = ((s - 5.6f) / 1.2f).coerceIn(0f, 1f); ba = k; ca1 = k; bu = eU; bv = eV; bs = 1f; cu = cueU0; cv = cueV0 }
        // درخشش جیب
        if (s in 3.7f..4.7f) {
            val k = (s - 3.7f) / 1.0f
            fresh(); p.style = Paint.Style.STROKE; p.strokeWidth = w * 0.008f
            p.color = ca(0xFF00E5FF.toInt(), 1f - k)
            c.drawCircle(px(pkU, pkV), py(pkV), pr(pkV) * (1f + 2.5f * k), p)
        }
        // توپ ۸ و توپ سفید
        val rBig = w * 0.085f
        ball(c, px(bu, bv), py(bv), rBig * lerp(0.7f, 1f, bv) * bs, 0xFF111111.toInt(), ba, 8)
        val cueX = px(cu, cv); val cueY = py(cv); val rc = rBig * 0.62f * lerp(0.8f, 1f, cv)
        ball(c, cueX, cueY, rc, 0xFFF6F6F0.toInt(), ca1)
        // چوب
        var stickA = 1f
        var d = 0.4f + 0.04f * sin(t * 3f)
        if (s in 1.2f..1.95f) d = lerp(0.4f, 1.0f, easeIO((s - 1.2f) / 0.75f))
        else if (s in 1.95f..2.1f) d = lerp(1.0f, 0.05f, (s - 1.95f) / 0.15f)
        else if (s > 2.1f) { d = 0.05f; stickA = (1f - (s - 2.1f) / 0.5f).coerceIn(0f, 1f) }
        if (s > 5.6f) { stickA = ((s - 5.6f) / 1.2f).coerceIn(0f, 1f); d = 0.4f }
        val tx = px(hitU, hitV) - cueX
        val ty = py(hitV) - cueY
        val tl = hypot(tx, ty)
        val dx = tx / tl; val dy = ty / tl
        val tipX = cueX - dx * (rc + w * 0.03f + d * w * 0.12f)
        val tipY = cueY - dy * (rc + w * 0.03f + d * w * 0.12f)
        val len = w * 0.8f
        val bx2 = tipX - dx * len
        val by2 = tipY - dy * len
        val nx = -dy; val ny = dx
        path.reset()
        path.moveTo(tipX + nx * w * 0.006f, tipY + ny * w * 0.006f); path.lineTo(tipX - nx * w * 0.006f, tipY - ny * w * 0.006f)
        path.lineTo(bx2 - nx * w * 0.017f, by2 - ny * w * 0.017f); path.lineTo(bx2 + nx * w * 0.017f, by2 + ny * w * 0.017f)
        path.close()
        fresh()
        p.shader = LinearGradient(tipX, tipY, bx2, by2, intArrayOf(ca(0xFFFFE0B2.toInt(), stickA), ca(0xFFB57A45.toInt(), stickA), ca(0xFF2A1A12.toInt(), stickA)),
            floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP)
        c.drawPath(path, p)
        fresh(); p.color = ca(0xFF40C4FF.toInt(), stickA)
        c.drawCircle(tipX, tipY, w * 0.007f, p)
    }

    private fun drawButtons(c: Canvas, t: Float) {
        val defs = listOf(
            Triple("online", "آنلاین", 0xFF29B6F6.toInt()),
            Triple("bt", "بلوتوث", 0xFFB388FF.toInt()),
            Triple("robot", "روبات", 0xFFFFA726.toInt())
        )
        for ((i, d) in defs.withIndex()) {
            val r0 = rects[d.first]!!
            val bob = sin(t * 1.6f + i * 1.3f) * h * 0.003f
            val sc = if (pressed == d.first) 0.94f else 1f
            c.save()
            c.translate(0f, bob)
            c.scale(sc, sc, r0.centerX(), r0.centerY())
            val pulse = 0.6f + 0.4f * sin(t * 2.5f + i)
            fresh(); p.shader = LinearGradient(0f, r0.top, 0f, r0.bottom, ca(d.third, 0.28f), 0xCC0A1030.toInt(), Shader.TileMode.CLAMP)
            c.drawRoundRect(r0, w * 0.06f, w * 0.06f, p)
            glowRR(c, r0, w * 0.06f, d.third, pulse)
            val ix = r0.centerX()
            val iy = r0.top + r0.height() * 0.40f
            val ir = r0.width() * 0.26f
            when (i) {
                0 -> drawGlobe(c, ix, iy, ir, t)
                1 -> drawBtIcon(c, ix, iy, ir, t)
                else -> drawRobot(c, ix, iy, ir, t)
            }
            // برچسب
            val lr = RectF(r0.left + r0.width() * 0.08f, r0.bottom - r0.height() * 0.30f, r0.right - r0.width() * 0.08f, r0.bottom - r0.height() * 0.07f)
            fresh(); p.color = 0xDD070B22.toInt()
            c.drawRoundRect(lr, lr.height() * 0.4f, lr.height() * 0.4f, p)
            glowRR(c, lr, lr.height() * 0.4f, d.third, 0.5f)
            txt(c, d.second, lr.centerX(), lr.centerY(), lr.height() * 0.55f, Color.WHITE)
            if (i == 0) {
                fresh(); p.color = 0xFFFF5252.toInt()
                val tg = RectF(r0.right - r0.width() * 0.48f, r0.top + r0.height() * 0.02f, r0.right - r0.width() * 0.04f, r0.top + r0.height() * 0.14f)
                c.drawRoundRect(tg, tg.height() / 2, tg.height() / 2, p)
                txt(c, "به‌زودی", tg.centerX(), tg.centerY(), tg.height() * 0.62f, Color.WHITE)
            }
            c.restore()
        }
    }

    private fun drawGlobe(c: Canvas, x: Float, y: Float, r: Float, t: Float) {
        fresh(); p.shader = RadialGradient(x - r * 0.3f, y - r * 0.3f, r * 1.3f, 0xFF4FC3F7.toInt(), 0xFF0D2A6B.toInt(), Shader.TileMode.CLAMP)
        c.drawCircle(x, y, r, p)
        fresh(); p.style = Paint.Style.STROKE; p.strokeWidth = r * 0.05f; p.color = 0x88B3E5FC.toInt()
        for (k in 0..3) {
            val a = t * 0.9f + k * (Math.PI.toFloat() / 4f)
            rect.set(x - r * abs(cos(a)), y - r, x + r * abs(cos(a)), y + r)
            c.drawOval(rect, p)
        }
        for (k in -1..1) {
            val yy = y + k * r * 0.5f
            val half = sqrt(max(0f, r * r - (k * r * 0.5f) * (k * r * 0.5f)))
            c.drawLine(x - half, yy, x + half, yy, p)
        }
        fresh(); p.style = Paint.Style.STROKE; p.strokeWidth = r * 0.07f; p.color = 0xFF80D8FF.toInt()
        c.drawCircle(x, y, r, p)
        fresh(); p.color = ca(0xFF69F0AE.toInt(), 0.5f + 0.5f * sin(t * 4f))
        c.drawCircle(x + r * 1.05f, y - r * 0.95f, r * 0.1f, p)
    }

    private fun drawBtIcon(c: Canvas, x: Float, y: Float, r: Float, t: Float) {
        for (side in intArrayOf(-1, 1)) {
            c.save(); c.translate(x + side * r * 0.95f, y + r * 0.05f); c.rotate(side * 14f)
            fresh(); p.color = if (side < 0) 0xFF1565C0.toInt() else 0xFF8E24AA.toInt()
            rect.set(-r * 0.42f, -r * 0.8f, r * 0.42f, r * 0.8f)
            c.drawRoundRect(rect, r * 0.12f, r * 0.12f, p)
            fresh(); p.color = if (side < 0) 0xFF64B5F6.toInt() else 0xFFE1BEE7.toInt()
            rect.set(-r * 0.34f, -r * 0.7f, r * 0.34f, r * 0.7f)
            c.drawRoundRect(rect, r * 0.08f, r * 0.08f, p)
            c.restore()
        }
        val k = (t * 0.8f) % 1f
        fresh(); p.style = Paint.Style.STROKE; p.strokeWidth = r * 0.06f; p.color = ca(0xFF82B1FF.toInt(), 1f - k)
        c.drawCircle(x, y, r * (0.6f + 0.8f * k), p)
        fresh(); p.shader = RadialGradient(x, y, r * 0.65f, 0xFF448AFF.toInt(), 0xFF1A237E.toInt(), Shader.TileMode.CLAMP)
        c.drawCircle(x, y, r * 0.6f, p)
        fresh(); p.style = Paint.Style.STROKE; p.strokeWidth = r * 0.1f; p.color = Color.WHITE
        p.strokeCap = Paint.Cap.ROUND; p.strokeJoin = Paint.Join.ROUND
        path.reset()
        path.moveTo(x - r * 0.25f, y - r * 0.22f); path.lineTo(x + r * 0.25f, y + r * 0.22f); path.lineTo(x, y + r * 0.42f)
        path.lineTo(x, y - r * 0.42f); path.lineTo(x + r * 0.25f, y - r * 0.22f); path.lineTo(x - r * 0.25f, y + r * 0.22f)
        c.drawPath(path, p)
    }

    private fun drawRobot(c: Canvas, x: Float, y: Float, r: Float, t: Float) {
        // بدن
        fresh(); p.shader = LinearGradient(x, y, x, y + r * 1.2f, 0xFFECEFF1.toInt(), 0xFF78909C.toInt(), Shader.TileMode.CLAMP)
        rect.set(x - r * 0.62f, y + r * 0.35f, x + r * 0.62f, y + r * 1.15f)
        c.drawRoundRect(rect, r * 0.3f, r * 0.3f, p)
        ball(c, x + r * 0.05f, y + r * 0.78f, r * 0.26f, 0xFF111111.toInt(), 1f, 8)
        // گوش‌ها
        fresh(); p.color = 0xFF2979FF.toInt()
        c.drawCircle(x - r * 0.82f, y - r * 0.05f, r * 0.17f, p); c.drawCircle(x + r * 0.82f, y - r * 0.05f, r * 0.17f, p)
        // سر
        fresh(); p.shader = LinearGradient(x, y - r, x, y + r * 0.5f, 0xFFFFFFFF.toInt(), 0xFFB0BEC5.toInt(), Shader.TileMode.CLAMP)
        rect.set(x - r * 0.72f, y - r * 0.62f, x + r * 0.72f, y + r * 0.45f)
        c.drawRoundRect(rect, r * 0.42f, r * 0.42f, p)
        // آنتن
        fresh(); p.style = Paint.Style.STROKE; p.strokeWidth = r * 0.06f; p.color = 0xFFB0BEC5.toInt()
        c.drawLine(x, y - r * 0.62f, x, y - r * 0.9f, p)
        fresh(); p.color = ca(0xFFFF5252.toInt(), 0.5f + 0.5f * sin(t * 5f))
        c.drawCircle(x, y - r * 0.95f, r * 0.08f, p)
        // نقاب
        fresh(); p.color = 0xFF0B1030.toInt()
        rect.set(x - r * 0.58f, y - r * 0.40f, x + r * 0.58f, y + r * 0.22f)
        c.drawRoundRect(rect, r * 0.28f, r * 0.28f, p)
        val blink = if ((t % 3.2f) > 3.05f) 0.15f else 1f
        fresh(); p.shader = RadialGradient(x - r * 0.28f, y - r * 0.1f, r * 0.2f, 0xFF18FFFF.toInt(), 0x0018FFFF, Shader.TileMode.CLAMP)
        c.drawCircle(x - r * 0.28f, y - r * 0.1f, r * 0.2f, p)
        fresh(); p.shader = RadialGradient(x + r * 0.28f, y - r * 0.1f, r * 0.2f, 0xFF18FFFF.toInt(), 0x0018FFFF, Shader.TileMode.CLAMP)
        c.drawCircle(x + r * 0.28f, y - r * 0.1f, r * 0.2f, p)
        fresh(); p.color = Color.WHITE
        rect.set(x - r * 0.36f, y - r * 0.1f - r * 0.09f * blink, x - r * 0.2f, y - r * 0.1f + r * 0.09f * blink); c.drawOval(rect, p)
        rect.set(x + r * 0.2f, y - r * 0.1f - r * 0.09f * blink, x + r * 0.36f, y - r * 0.1f + r * 0.09f * blink); c.drawOval(rect, p)
    }

    private fun chip(c: Canvas, key: String, text: String, selected: Boolean, col: Int) {
        val r = rects[key] ?: return
        val sc = if (pressed == key) 0.94f else 1f
        c.save(); c.scale(sc, sc, r.centerX(), r.centerY())
        val rad = r.height() * 0.5f
        fresh()
        if (selected) p.shader = LinearGradient(r.left, 0f, r.right, 0f, col, ca(col, 0.6f), Shader.TileMode.CLAMP)
        else p.color = 0x55203050
        c.drawRoundRect(r, rad, rad, p)
        if (selected) glowRR(c, r, rad, col, 0.8f)
        txt(c, text, r.centerX(), r.centerY(), r.height() * 0.42f, if (selected) Color.WHITE else 0xAAB0BEC5.toInt())
        c.restore()
    }

    private fun drawSettings(c: Canvas, t: Float) {
        val rows = listOf(
            Triple("lvl", "سختی روبات", 0xFF40C4FF.toInt()),
            Triple("mode", "حالت بازی", 0xFFE040FB.toInt()),
            Triple("time", "زمان مسابقه", 0xFFFFCA28.toInt())
        )
        for (rw in rows) {
            val pnl = rects[rw.first + "Panel"]!!
            fresh(); p.color = 0xAA0A1230.toInt()
            c.drawRoundRect(pnl, pnl.height() * 0.4f, pnl.height() * 0.4f, p)
            glowRR(c, pnl, pnl.height() * 0.4f, rw.third, 0.4f)
            txt(c, rw.second, w * 0.17f, pnl.centerY(), pnl.height() * 0.33f, Color.WHITE)
        }
        chip(c, "lvl0", "آسان", level == 1, 0xFF00C853.toInt())
        chip(c, "lvl1", "متوسط", level == 2, 0xFF2979FF.toInt())
        chip(c, "lvl2", "حرفه‌ای", level == 3, 0xFFFF1744.toInt())
        chip(c, "mode0", "ساده", !pro, 0xFF00B0FF.toInt())
        chip(c, "mode1", "حرفه‌ای", pro, 0xFFE040FB.toInt())
        chip(c, "time0", "نامحدود", matchMin == 0, 0xFFFFA000.toInt())
        chip(c, "time1", fa("5") + " دقیقه", matchMin == 5, 0xFFFFA000.toInt())
        chip(c, "time2", fa("10") + " دقیقه", matchMin == 10, 0xFFFFA000.toInt())
        chip(c, "time3", fa("15") + " دقیقه", matchMin == 15, 0xFFFFA000.toInt())
    }

    private fun drawNav(c: Canvas, t: Float) {
        fresh(); p.color = 0xEE070B22.toInt()
        c.drawRect(0f, h * 0.905f, w, h, p)
        fresh(); p.color = 0x5540C4FF; p.strokeWidth = 2f
        c.drawLine(0f, h * 0.905f, w, h * 0.905f, p)
        val labels = arrayOf("خانه", "رقابت", "دوستان", "پروفایل")
        for (i in 0..3) {
            val r = rects["nav$i"]!!
            val act = i == 0
            val col = if (act) 0xFF40C4FF.toInt() else 0xFF9FB3C8.toInt()
            val cx = r.centerX()
            val cy = r.top + r.height() * 0.36f
            val s = r.height() * 0.30f
            fresh(); p.color = col; p.strokeWidth = s * 0.14f; p.style = Paint.Style.STROKE
            p.strokeCap = Paint.Cap.ROUND; p.strokeJoin = Paint.Join.ROUND
            when (i) {
                0 -> {
                    path.reset()
                    path.moveTo(cx - s, cy); path.lineTo(cx, cy - s * 0.9f); path.lineTo(cx + s, cy)
                    path.lineTo(cx + s * 0.75f, cy); path.lineTo(cx + s * 0.75f, cy + s * 0.9f); path.lineTo(cx - s * 0.75f, cy + s * 0.9f)
                    path.lineTo(cx - s * 0.75f, cy); path.close()
                    if (act) { p.style = Paint.Style.FILL; p.alpha = 160 }
                    c.drawPath(path, p)
                }
                1 -> drawTrophy(c, cx, cy, s * 1.5f, col)
                2 -> {
                    c.drawCircle(cx - s * 0.45f, cy - s * 0.35f, s * 0.38f, p)
                    c.drawCircle(cx + s * 0.55f, cy - s * 0.25f, s * 0.3f, p)
                    rect.set(cx - s * 1.0f, cy + s * 0.15f, cx + s * 0.1f, cy + s * 1.2f); c.drawArc(rect, 180f, 180f, false, p)
                    rect.set(cx + s * 0.1f, cy + s * 0.2f, cx + s * 1.0f, cy + s * 1.1f); c.drawArc(rect, 180f, 180f, false, p)
                }
                else -> {
                    c.drawCircle(cx, cy - s * 0.3f, s * 0.45f, p)
                    rect.set(cx - s * 0.9f, cy + s * 0.25f, cx + s * 0.9f, cy + s * 1.5f); c.drawArc(rect, 180f, 180f, false, p)
                }
            }
            txt(c, labels[i], cx, r.top + r.height() * 0.80f, r.height() * 0.2f, col)
            if (act) {
                fresh(); p.shader = LinearGradient(cx - w * 0.07f, 0f, cx + w * 0.07f, 0f, 0x0040C4FF, 0xFF40C4FF.toInt(), Shader.TileMode.MIRROR)
                c.drawRoundRect(cx - w * 0.09f, h * 0.905f, cx + w * 0.09f, h * 0.905f + h * 0.004f, 4f, 4f, p)
            }
        }
    }

    // ---------- لمس ----------
    private fun hit(x: Float, y: Float): String? {
        val order = listOf("profile", "coins", "online", "bt", "robot", "lvl0", "lvl1", "lvl2", "mode0", "mode1",
            "time0", "time1", "time2", "time3", "nav0", "nav1", "nav2", "nav3")
        for (k in order) if (rects[k]?.contains(x, y) == true) return k
        return null
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> pressed = hit(e.x, e.y)
            MotionEvent.ACTION_MOVE -> if (pressed != null && hit(e.x, e.y) != pressed) pressed = null
            MotionEvent.ACTION_UP -> {
                val k = pressed
                pressed = null
                if (k != null) act(k)
            }
            MotionEvent.ACTION_CANCEL -> pressed = null
        }
        return true
    }

    private fun act(k: String) {
        when (k) {
            "profile", "nav3" -> cb.onProfile()
            "coins" -> cb.onSoon("فروشگاه")
            "online" -> cb.onSoon("بازی آنلاین")
            "bt" -> cb.onBluetooth()
            "robot" -> cb.onRobot(level)
            "lvl0" -> { level = 1; prefs.edit().putInt("level", 1).apply() }
            "lvl1" -> { level = 2; prefs.edit().putInt("level", 2).apply() }
            "lvl2" -> { level = 3; prefs.edit().putInt("level", 3).apply() }
            "mode0" -> { pro = false; prefs.edit().putBoolean("pro", false).apply() }
            "mode1" -> { pro = true; prefs.edit().putBoolean("pro", true).apply() }
            "time0" -> { matchMin = 0; prefs.edit().putInt("matchMin", 0).apply() }
            "time1" -> { matchMin = 5; prefs.edit().putInt("matchMin", 5).apply() }
            "time2" -> { matchMin = 10; prefs.edit().putInt("matchMin", 10).apply() }
            "time3" -> { matchMin = 15; prefs.edit().putInt("matchMin", 15).apply() }
            "nav1" -> cb.onSoon("رقابت")
            "nav2" -> cb.onSoon("دوستان")
        }
    }
}
