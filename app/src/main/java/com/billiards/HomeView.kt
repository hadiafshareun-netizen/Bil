package com.billiards

import android.content.Context
import android.content.SharedPreferences
import android.graphics.*
import android.view.MotionEvent
import android.view.View
import kotlin.math.*

/**
 * صفحه اصلی — همه‌چیز با کد طراحی شده (بدون عکس آماده):
 * سالن بازی، عنوان سه‌بعدی، نشان قهرمان با توپ ۸ سه‌بعدی چرخان، میز با پرسپکتیو و شکست زنده با موتور فیزیک واقعی،
 * سه کارت حالت بازی، انتخاب سختی/حالت/زمان، نوار پایین با فروشگاه و کمد.
 */
class HomeView(ctx: Context, private val prefs: SharedPreferences, private val cb: HomeView.Callbacks) : View(ctx) {

    interface Callbacks {
        fun onRobot(level: Int)
        fun onBluetooth()
        fun onSoon(what: String)
        fun onProfile()
        fun onStore()
        fun onInventory()
        fun onCoins()
        fun onSettings()
    }

    private var w = 0f
    private var h = 0f
    private var statusH = 0f
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val bp = Paint(Paint.ANTI_ALIAS_FLAG).apply { isFilterBitmap = true }
    private val tp = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()
    private val rect = RectF()
    private val rects = HashMap<String, RectF>()
    private var pressed: String? = null
    private val t0 = System.nanoTime()
    private var lastT = 0f

    private var level = prefs.getInt("level", 1)
    private var pro = prefs.getBoolean("pro", true)
    private var matchMin = prefs.getInt("matchMin", 0)

    // موتور فیزیک برای شکست زنده روی میز
    private val demo = Game()
    private val renderer = BallRenderer(72)
    private val sprites = Array(16) { renderer.newBitmap() }
    private val hero = BallRenderer(140)
    private val heroBmp = hero.newBitmap()
    private val heroRot = FloatArray(9)
    @Volatile private var tableBmp: Bitmap? = null
    @Volatile private var cueBmp: Bitmap? = null
    private var tableId = ""
    private var cueId = ""
    private var demoClock = 0f
    private var demoState = 0
    private var demoAcc = 0f
    private var idleT = 0f
    private val cam = Camera()
    private val mtx = Matrix()
    private val tot = Matrix()
    private val pt = FloatArray(2)
    private val pt2 = FloatArray(2)

    private class Mote(val x: Float, var y: Float, val r: Float, val sp: Float, val ph: Float, val col: Int)
    private val motes = ArrayList<Mote>()

    init {
        for (i in 0..15) renderer.render(i, demo.balls[i].rot, sprites[i])
        refresh()
    }

    fun refresh() {
        level = prefs.getInt("level", 1)
        pro = prefs.getBoolean("pro", true)
        matchMin = prefs.getInt("matchMin", 0)
        val ts = Profile.equippedTableId(prefs)
        val cs = Profile.equippedCueId(prefs)
        if (ts != tableId || cs != cueId) {
            tableId = ts; cueId = cs
            Thread {
                try {
                    val tb = TableArt.render(TableArt.styleOf(ts), 0.45f)
                    val cb2 = CueArt.render(CueArt.styleOf(cs))
                    post { tableBmp = tb; cueBmp = cb2; invalidate() }
                } catch (e: Throwable) { }
            }.start()
        }
    }

    private fun ca(col: Int, f: Float): Int {
        val a = ((col ushr 24) * f).toInt().coerceIn(0, 255)
        return (col and 0x00FFFFFF) or (a shl 24)
    }
    private fun fa(s: String): String {
        val sb = StringBuilder()
        for (ch in s) sb.append(if (ch in '0'..'9') ('۰' + (ch - '0')) else ch)
        return sb.toString()
    }
    private fun fresh() { p.reset(); p.isAntiAlias = true }
    private fun txt(c: Canvas, s: String, x: Float, y: Float, size: Float, color: Int, align: Paint.Align = Paint.Align.CENTER, maxW: Float = 0f) {
        tp.reset(); tp.isAntiAlias = true; tp.typeface = Typeface.DEFAULT_BOLD
        tp.textAlign = align; tp.textSize = size; tp.color = color
        if (maxW > 0f) { val m = tp.measureText(s); if (m > maxW) tp.textSize = size * maxW / m }
        c.drawText(s, x, y + tp.textSize * 0.35f, tp)
    }
    private fun glowRR(c: Canvas, r: RectF, rad: Float, color: Int, pulse: Float) {
        fresh(); p.style = Paint.Style.STROKE
        for (i in 4 downTo 1) { p.strokeWidth = i * w * 0.007f; p.color = ca(color, 0.10f * pulse); c.drawRoundRect(r, rad, rad, p) }
        p.strokeWidth = w * 0.004f; p.color = ca(color, 0.95f)
        c.drawRoundRect(r, rad, rad, p)
    }

    // ------------------------------------------------------------------ چیدمان
    override fun onSizeChanged(nw: Int, nh: Int, ow: Int, oh: Int) {
        w = nw.toFloat(); h = nh.toFloat()
        val sid = resources.getIdentifier("status_bar_height", "dimen", "android")
        statusH = if (sid > 0) resources.getDimensionPixelSize(sid).toFloat() else h * 0.03f
        rects.clear()
        val y0 = statusH + h * 0.006f
        val bh = h * 0.058f
        rects["profile"] = RectF(w * 0.03f, y0, w * 0.585f, y0 + bh)
        rects["coins"] = RectF(w * 0.605f, y0 + bh * 0.08f, w * 0.865f, y0 + bh * 0.92f)
        rects["gear"] = RectF(w * 0.885f, y0 + bh * 0.02f, w * 0.885f + bh * 0.96f, y0 + bh * 0.98f)
        rects["daily"] = RectF(w * 0.62f, h * 0.262f, w * 0.97f, h * 0.322f)
        val cy0 = h * 0.585f; val cy1 = h * 0.715f
        rects["online"] = RectF(w * 0.04f, cy0, w * 0.34f, cy1)
        rects["bt"] = RectF(w * 0.355f, cy0, w * 0.645f, cy1)
        rects["robot"] = RectF(w * 0.66f, cy0, w * 0.96f, cy1)
        val gap = w * 0.012f
        fun row(key: String, ya: Float, yb: Float, n: Int) {
            val x0 = w * 0.32f; val x1 = w * 0.955f
            val cw = (x1 - x0 - gap * (n - 1)) / n
            for (i in 0 until n) rects["$key$i"] = RectF(x0 + i * (cw + gap), ya, x0 + i * (cw + gap) + cw, yb)
            rects["${key}Panel"] = RectF(w * 0.04f, ya - h * 0.006f, w * 0.96f, yb + h * 0.006f)
        }
        row("lvl", h * 0.732f, h * 0.775f, 3)
        row("mode", h * 0.79f, h * 0.833f, 2)
        row("time", h * 0.848f, h * 0.891f, 4)
        val cw5 = w / 5f
        val navTop = h * 0.912f
        for (i in 0..4) rects["nav$i"] = RectF(i * cw5, navTop - (if (i == 2) h * 0.02f else 0f), (i + 1) * cw5, h)
        motes.clear()
        val r = java.util.Random(11)
        for (i in 0 until 60) motes.add(Mote(r.nextFloat() * w, r.nextFloat() * h, w * (0.002f + r.nextFloat() * 0.004f),
            h * (0.01f + r.nextFloat() * 0.035f), r.nextFloat() * 6.28f, if (r.nextBoolean()) 0xFF80D8FF.toInt() else 0xFFE1BEE7.toInt()))
    }

    // ------------------------------------------------------------------ رسم
    override fun onDraw(c: Canvas) {
        if (w == 0f) return
        val t = (System.nanoTime() - t0) / 1e9f
        val dt = (t - lastT).coerceIn(0f, 0.05f)
        lastT = t
        drawBackground(c, t, dt)
        drawTitle(c, t)
        drawBadge(c, t)
        drawDaily(c, t)
        drawScene(c, t, dt)
        drawButtons(c, t)
        drawSettings(c, t)
        drawNav(c, t)
        drawTopBar(c, t)
        if (t < 0.9f) { fresh(); p.color = Color.argb(((1f - t / 0.9f) * 255).toInt(), 3, 6, 18); c.drawRect(0f, 0f, w, h, p) }
        postInvalidateOnAnimation()
    }

    private fun drawBackground(c: Canvas, t: Float, dt: Float) {
        fresh()
        p.shader = LinearGradient(0f, 0f, 0f, h, intArrayOf(0xFF1A0A45.toInt(), 0xFF0A1740.toInt(), 0xFF050B1E.toInt()), floatArrayOf(0f, 0.45f, 1f), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, w, h, p)
        val cols = intArrayOf(0xFF7C4DFF.toInt(), 0xFF00B0FF.toInt(), 0xFFE040FB.toInt())
        for (k in 0..2) {
            val cx = w * (0.5f + 0.38f * sin(t * 0.25f + k * 2.1f))
            val cy = h * (0.20f + 0.22f * k) + h * 0.04f * cos(t * 0.35f + k)
            fresh(); p.shader = RadialGradient(cx, cy, w * 0.75f, ca(cols[k], 0.30f), ca(cols[k], 0f), Shader.TileMode.CLAMP)
            c.drawRect(0f, 0f, w, h, p)
        }
        // تماشاگران و چراغ‌های سالن
        val rr = java.util.Random(5)
        for (i in 0 until 46) {
            val x = rr.nextFloat() * w; val y = h * (0.20f + rr.nextFloat() * 0.13f)
            val rad = w * (0.012f + rr.nextFloat() * 0.02f)
            fresh(); p.color = 0x55080616; c.drawCircle(x, y + rad * 1.6f, rad * 1.3f, p)
            p.color = 0x66100A28; c.drawCircle(x, y, rad, p)
            val a = abs(sin(t * 1.3f + i))
            fresh(); p.color = ca(if (i % 3 == 0) 0xFFFFD54F.toInt() else 0xFF80D8FF.toInt(), 0.12f + 0.25f * a)
            c.drawCircle(x, y - rad * 2.4f, rad * 0.35f, p)
        }
        for (k in 0..1) {
            val bx = w * (0.28f + 0.44f * k)
            val sway = sin(t * 0.6f + k * 1.7f) * w * 0.12f
            path.reset()
            path.moveTo(bx - w * 0.02f, 0f); path.lineTo(bx + w * 0.02f, 0f)
            path.lineTo(bx + sway + w * 0.30f, h * 0.55f); path.lineTo(bx + sway - w * 0.30f, h * 0.55f); path.close()
            fresh(); p.shader = LinearGradient(0f, 0f, 0f, h * 0.55f, ca(cols[k], 0.28f), 0x00000000, Shader.TileMode.CLAMP)
            c.drawPath(path, p)
        }
        for (m in motes) {
            m.y -= m.sp * dt
            if (m.y < -h * 0.02f) m.y = h * 1.02f
            val a = 0.25f + 0.75f * abs(sin(t * 1.4f + m.ph))
            fresh(); p.color = ca(m.col, a * 0.8f)
            c.drawCircle(m.x + sin(t * 0.5f + m.ph) * w * 0.01f, m.y, m.r, p)
        }
    }

    private fun drawTitle(c: Canvas, t: Float) {
        val s = "ضربه نهایی"
        val size = w * 0.15f
        val cx = w / 2
        val cy = h * 0.172f + sin(t * 1.5f) * h * 0.004f
        tp.reset(); tp.isAntiAlias = true; tp.typeface = Typeface.DEFAULT_BOLD
        tp.textAlign = Paint.Align.CENTER; tp.textSize = size; tp.style = Paint.Style.FILL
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
            intArrayOf(0xFFB39DDB.toInt(), 0xFFFFFFFF.toInt(), 0xFF80D8FF.toInt(), 0xFFB39DDB.toInt()), floatArrayOf(0f, 0.45f, 0.6f, 1f), Shader.TileMode.CLAMP)
        c.drawText(s, cx, cy + size * 0.35f, tp)
        tp.shader = null
    }

    private fun rotXY(ax: Float, ay: Float) {
        val cx = cos(ax); val sx = sin(ax); val cy = cos(ay); val sy = sin(ay)
        // R = Ry * Rx
        heroRot[0] = cy; heroRot[1] = sy * sx; heroRot[2] = sy * cx
        heroRot[3] = 0f; heroRot[4] = cx; heroRot[5] = -sx
        heroRot[6] = -sy; heroRot[7] = cy * sx; heroRot[8] = cy * cx
    }

    private fun drawBadge(c: Canvas, t: Float) {
        val cx = w / 2
        val cy = h * 0.292f
        val s = w * 0.135f
        val pulse = 0.6f + 0.4f * sin(t * 2f)
        fresh(); p.shader = RadialGradient(cx, cy, s * 2.2f, ca(0xFFFFC107.toInt(), 0.35f * pulse), 0x00FFC107, Shader.TileMode.CLAMP)
        c.drawCircle(cx, cy, s * 2.2f, p)
        for (side in intArrayOf(-1, 1)) {
            for (k in 0..6) {
                val th = Math.toRadians((-35 + k * 24).toDouble())
                val lx = cx + side * (s * 1.02f * cos(th)).toFloat()
                val ly = cy + s * 0.1f + (s * 1.02f * sin(th)).toFloat()
                c.save(); c.translate(lx, ly); c.rotate(side * (k * 24f - 35f + 90f))
                fresh(); p.color = if (k % 2 == 0) 0xFFFFC107.toInt() else 0xFFFFA000.toInt()
                rect.set(-s * 0.09f, -s * 0.2f, s * 0.09f, s * 0.2f); c.drawOval(rect, p)
                c.restore()
            }
        }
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
        // توپ ۸ سه‌بعدی که تاب می‌خورد
        rotXY(0.35f * sin(t * 0.9f), 0.9f * sin(t * 1.1f))
        hero.render(8, heroRot, heroBmp)
        rect.set(cx - s * 0.52f, cy - s * 0.52f, cx + s * 0.52f, cy + s * 0.52f)
        c.drawBitmap(heroBmp, null, rect, bp)
        val by = cy - s * 0.78f
        path.reset()
        path.moveTo(cx - s * 0.5f, by); path.lineTo(cx - s * 0.58f, by - s * 0.5f); path.lineTo(cx - s * 0.25f, by - s * 0.25f)
        path.lineTo(cx, by - s * 0.62f); path.lineTo(cx + s * 0.25f, by - s * 0.25f); path.lineTo(cx + s * 0.58f, by - s * 0.5f)
        path.lineTo(cx + s * 0.5f, by); path.close()
        fresh(); p.shader = LinearGradient(0f, by - s * 0.6f, 0f, by, 0xFFFFF176.toInt(), 0xFFFF8F00.toInt(), Shader.TileMode.CLAMP)
        c.drawPath(path, p)
        fresh(); p.color = 0xFFFFF59D.toInt()
        c.drawCircle(cx, by - s * 0.66f, s * 0.07f, p); c.drawCircle(cx - s * 0.58f, by - s * 0.54f, s * 0.06f, p); c.drawCircle(cx + s * 0.58f, by - s * 0.54f, s * 0.06f, p)
        rect.set(cx - s * 1.0f, cy + s * 0.72f, cx + s * 1.0f, cy + s * 1.04f)
        fresh(); p.shader = LinearGradient(0f, rect.top, 0f, rect.bottom, 0xFF283593.toInt(), 0xFF0D1457.toInt(), Shader.TileMode.CLAMP)
        c.drawRoundRect(rect, s * 0.08f, s * 0.08f, p)
        fresh(); p.style = Paint.Style.STROKE; p.strokeWidth = s * 0.03f; p.color = 0xFFFFC107.toInt()
        c.drawRoundRect(rect, s * 0.08f, s * 0.08f, p)
        txt(c, "قهرمان", cx, rect.centerY(), s * 0.24f, 0xFFFFE082.toInt())
        val a = abs(sin(t * 2.2f))
        val sx = cx + s * 0.75f; val sy = cy - s * 0.55f
        fresh(); p.color = ca(Color.WHITE, a); p.strokeWidth = s * 0.03f; p.style = Paint.Style.STROKE
        c.drawLine(sx - s * 0.18f * a, sy, sx + s * 0.18f * a, sy, p); c.drawLine(sx, sy - s * 0.18f * a, sx, sy + s * 0.18f * a, p)
    }

    private fun drawDaily(c: Canvas, t: Float) {
        val r = rects["daily"]!!
        val sc = if (pressed == "daily") 0.95f else 1f
        c.save(); c.scale(sc, sc, r.centerX(), r.centerY())
        fresh(); p.shader = LinearGradient(r.left, 0f, r.right, 0f, 0xDD4A1068.toInt(), 0xDD1A0A44.toInt(), Shader.TileMode.CLAMP)
        c.drawRoundRect(r, r.height() * 0.3f, r.height() * 0.3f, p)
        glowRR(c, r, r.height() * 0.3f, 0xFFE040FB.toInt(), 0.6f + 0.4f * sin(t * 2.4f))
        txt(c, "مسابقه روز", r.right - r.height() * 0.35f, r.top + r.height() * 0.32f, r.height() * 0.30f, Color.WHITE, Paint.Align.RIGHT)
        txt(c, "جایزه: ۵۰٬۰۰۰ سکه", r.right - r.height() * 0.35f, r.top + r.height() * 0.72f, r.height() * 0.22f, 0xFFFFD54F.toInt(), Paint.Align.RIGHT, r.width() * 0.6f)
        val cx = r.left + r.height() * 0.55f; val cy = r.centerY()
        val s = r.height() * 0.30f
        fresh(); p.color = 0xFFE1BEE7.toInt()
        path.reset(); path.moveTo(cx - s, cy - s); path.lineTo(cx + s, cy - s); path.lineTo(cx + s * 0.7f, cy + s * 0.1f)
        path.quadTo(cx, cy + s * 0.9f, cx - s * 0.7f, cy + s * 0.1f); path.close(); c.drawPath(path, p)
        c.drawRect(cx - s * 0.12f, cy + s * 0.5f, cx + s * 0.12f, cy + s * 0.9f, p)
        c.drawRoundRect(cx - s * 0.6f, cy + s * 0.85f, cx + s * 0.6f, cy + s * 1.1f, s * 0.1f, s * 0.1f, p)
        c.restore()
    }

    // ------------------------------------------------------------------ میز با پرسپکتیو و شکست زنده
    private fun tabMap(x: Float, y: Float, bw: Float, bh: Float, ts: Float, out: FloatArray) {
        out[0] = (x + TableArt.FR) * ts - bw / 2f
        out[1] = (y + TableArt.FR) * ts - bh / 2f
        tot.mapPoints(out)
    }

    private fun drawScene(c: Canvas, t: Float, dt: Float) {
        val tb = tableBmp ?: return
        val bw = tb.width.toFloat(); val bh = tb.height.toFloat()
        val ts = 0.45f
        val sc = w * 0.98f / bw
        val cx = w / 2f
        val cy = h * 0.455f
        cam.save(); cam.setLocation(0f, 0f, -16f); cam.rotateX(50f); cam.getMatrix(mtx); cam.restore()
        tot.setScale(sc, sc); tot.postConcat(mtx); tot.postTranslate(cx, cy)

        // درخشش زیر میز
        fresh(); p.shader = RadialGradient(cx, cy + h * 0.03f, w * 0.65f, 0x5540C4FF, 0x0040C4FF, Shader.TileMode.CLAMP)
        c.drawOval(RectF(0f, cy - h * 0.12f, w, cy + h * 0.17f), p)
        c.save(); c.concat(tot)
        c.drawBitmap(tb, -bw / 2f, -bh / 2f, bp)
        c.restore()

        // ---- شکست زنده
        demoClock += dt
        for (e in demo.events) { }
        demo.events.clear()
        val R = T.R
        var back = R + 24f
        when (demoState) {
            0 -> {   // چوب عقب می‌رود
                val k = (demoClock / 1.6f).coerceIn(0f, 1f)
                back = R + 24f + 150f * (k * k * (3f - 2f * k))
                if (demoClock >= 1.9f) { demoState = 1; demoClock = 0f }
            }
            1 -> {   // ضربه
                val k = (demoClock / 0.11f).coerceIn(0f, 1f)
                back = R + 174f + (R + 2f - (R + 174f)) * k
                if (demoClock >= 0.11f) { demo.pro = false; demo.shoot(6200f, 140f, 0f, 0f); demoState = 2; demoClock = 0f; demoAcc = 0f }
            }
            2 -> {   // فیزیک واقعی
                demoAcc += dt
                var moving = true
                while (demoAcc >= 1f / 600f && moving) { moving = demo.step(1f / 600f); demoAcc -= 1f / 600f }
                demo.events.clear()
                if (!moving || demoClock > 12f) { demoState = 3; demoClock = 0f }
                back = -1f
            }
            else -> {
                back = -1f
                if (demoClock > 1.8f) { demo.rack(System.nanoTime()); for (i in 0..15) renderer.render(i, demo.balls[i].rot, sprites[i]); demoState = 0; demoClock = 0f }
            }
        }
        for (b in demo.balls) if (b.sinkT >= 0f) { b.sinkT += dt; if (b.sinkT > 0.42f) b.sinkT = -2f }
        for (i in 0..15) { val b = demo.balls[i]; if ((b.inPlay && b.isMoving()) || b.sinkT >= 0f) renderer.render(i, b.rot, sprites[i]) }

        // مرتب‌سازی از دور به نزدیک
        val order = demo.balls.filter { it.inPlay || (it.sinkT >= 0f && it.sinkT < 0.42f) }.sortedBy { it.y }
        for (b in order) {
            tabMap(b.x, b.y, bw, bh, ts, pt)
            tabMap(b.x + R, b.y, bw, bh, ts, pt2)
            var rs = hypot(pt2[0] - pt[0], pt2[1] - pt[1])
            var px = pt[0]; var py = pt[1]
            if (!b.inPlay) {
                val k = b.sinkT / 0.42f
                val pk = demo.pockets[b.sinkPocket.coerceIn(0, 5)]
                tabMap(pk[0], pk[1], bw, bh, ts, pt2)
                px += (pt2[0] - px) * k * k; py += (pt2[1] - py) * k * k; rs *= (1f - 0.5f * k)
            }
            fresh(); p.color = 0x66000000
            rect.set(px - rs * 1.1f, py + rs * 0.35f, px + rs * 1.1f, py + rs * 1.0f); c.drawOval(rect, p)
            rect.set(px - rs, py - rs, px + rs, py + rs)
            c.drawBitmap(sprites[b.id], null, rect, bp)
        }
        // چوب
        val cb = cueBmp
        if (cb != null && back > 0f) {
            val cue = demo.balls[0]
            tabMap(cue.x - back, cue.y, bw, bh, ts, pt)
            tabMap(cue.x - back - 1500f, cue.y, bw, bh, ts, pt2)
            val len = hypot(pt2[0] - pt[0], pt2[1] - pt[1])
            val ang = Math.toDegrees(atan2((pt2[1] - pt[1]).toDouble(), (pt2[0] - pt[0]).toDouble())).toFloat()
            val th = len / 1500f * 64f * 1.15f
            c.save(); c.translate(pt[0], pt[1]); c.rotate(ang)
            rect.set(0f, -th / 2, len, th / 2); c.drawBitmap(cb, null, rect, bp)
            c.restore()
        }
        // نور روی میز
        fresh(); p.xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD)
        p.shader = RadialGradient(cx + sin(t * 0.7f) * w * 0.25f, cy, w * 0.4f, 0x2AFFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP)
        c.drawOval(RectF(0f, cy - h * 0.1f, w, cy + h * 0.14f), p)
    }

    // ------------------------------------------------------------------ نوار بالا
    private fun drawTopBar(c: Canvas, t: Float) {
        val pr = rects["profile"]!!
        val ph = pr.height()
        fresh(); p.color = 0xCC0B1B38.toInt()
        c.drawRoundRect(pr, ph * 0.5f, ph * 0.5f, p)
        glowRR(c, pr, ph * 0.5f, 0xFF40C4FF.toInt(), 0.7f + 0.3f * sin(t * 2f))
        val ar = ph * 0.58f
        val ax = pr.left + ph * 0.5f; val ay = pr.centerY()
        AvatarArt.draw(c, Profile.avatar(prefs), ax, ay, ar, t)
        val info = Profile.info(prefs)
        val tx = pr.left + ph * 1.18f
        txt(c, Profile.name(prefs), tx, pr.top + ph * 0.30f, ph * 0.30f, Color.WHITE, Paint.Align.LEFT, pr.width() * 0.38f)
        val barW = pr.width() * 0.40f
        val frac = (info.cur.toFloat() / info.need).coerceIn(0f, 1f)
        fresh(); p.color = 0x33FFFFFF; rect.set(tx, pr.top + ph * 0.60f, tx + barW, pr.top + ph * 0.74f); c.drawRoundRect(rect, ph * 0.07f, ph * 0.07f, p)
        fresh(); p.shader = LinearGradient(tx, 0f, tx + barW, 0f, 0xFF00E5FF.toInt(), 0xFF2979FF.toInt(), Shader.TileMode.CLAMP)
        rect.set(tx, pr.top + ph * 0.60f, tx + max(barW * 0.06f, barW * frac), pr.top + ph * 0.74f); c.drawRoundRect(rect, ph * 0.07f, ph * 0.07f, p)
        txt(c, "XP " + fa("${info.cur}/${info.need}"), tx + barW, pr.top + ph * 0.86f, ph * 0.18f, 0xBBB3E5FC.toInt(), Paint.Align.RIGHT)
        // نشان سطح
        val hx = pr.right - ph * 0.85f; val hy = pr.centerY()
        val rx = ph * 0.58f; val ry = ph * 0.40f
        path.reset()
        path.moveTo(hx - rx, hy); path.lineTo(hx - rx * 0.55f, hy - ry); path.lineTo(hx + rx * 0.55f, hy - ry)
        path.lineTo(hx + rx, hy); path.lineTo(hx + rx * 0.55f, hy + ry); path.lineTo(hx - rx * 0.55f, hy + ry); path.close()
        fresh(); p.shader = LinearGradient(hx - rx, hy - ry, hx + rx, hy + ry, 0xFF00E5FF.toInt(), 0xFF2962FF.toInt(), Shader.TileMode.CLAMP)
        c.drawPath(path, p)
        txt(c, "سطح", hx, hy - ry * 0.45f, ph * 0.17f, Color.WHITE)
        txt(c, fa(info.level.toString()), hx, hy + ry * 0.32f, ph * 0.36f, Color.WHITE)

        val cr = rects["coins"]!!
        val chh = cr.height()
        fresh(); p.color = 0xCC0B1B38.toInt(); c.drawRoundRect(cr, chh * 0.5f, chh * 0.5f, p)
        glowRR(c, cr, chh * 0.5f, 0xFFFFC107.toInt(), 0.6f)
        val cx0 = cr.left + chh * 0.55f
        fresh(); p.shader = RadialGradient(cx0, cr.centerY(), chh * 0.45f, 0xFFFFE082.toInt(), 0xFFFF8F00.toInt(), Shader.TileMode.CLAMP)
        c.drawCircle(cx0, cr.centerY(), chh * 0.42f, p)
        txt(c, "★", cx0, cr.centerY(), chh * 0.42f, 0xFFFFF8E1.toInt())
        txt(c, fa(Profile.wallet(prefs).toString()), cr.centerX() + chh * 0.05f, cr.centerY(), chh * 0.44f, Color.WHITE, Paint.Align.CENTER, cr.width() * 0.46f)
        val px = cr.right - chh * 0.55f
        fresh(); p.color = 0xFF00BFA5.toInt(); c.drawCircle(px, cr.centerY(), chh * 0.42f, p)
        fresh(); p.color = Color.WHITE; p.strokeWidth = chh * 0.09f; p.strokeCap = Paint.Cap.ROUND
        c.drawLine(px - chh * 0.18f, cr.centerY(), px + chh * 0.18f, cr.centerY(), p); c.drawLine(px, cr.centerY() - chh * 0.18f, px, cr.centerY() + chh * 0.18f, p)

        // چرخ‌دنده تنظیمات
        val g = rects["gear"]!!
        fresh(); p.color = 0xCC0B1B38.toInt(); c.drawCircle(g.centerX(), g.centerY(), g.width() / 2, p)
        glowRR(c, g, g.width() / 2, 0xFF80D8FF.toInt(), 0.5f)
        c.save(); c.rotate(t * 20f, g.centerX(), g.centerY())
        fresh(); p.style = Paint.Style.STROKE; p.strokeWidth = g.width() * 0.13f; p.color = 0xFFB3E5FC.toInt(); p.strokeCap = Paint.Cap.ROUND
        c.drawCircle(g.centerX(), g.centerY(), g.width() * 0.2f, p)
        for (i in 0 until 8) {
            val a = Math.toRadians(i * 45.0).toFloat()
            c.drawLine(g.centerX() + cos(a) * g.width() * 0.27f, g.centerY() + sin(a) * g.width() * 0.27f, g.centerX() + cos(a) * g.width() * 0.36f, g.centerY() + sin(a) * g.width() * 0.36f, p)
        }
        c.restore()
    }

    // ------------------------------------------------------------------ کارت‌های حالت بازی
    private fun drawButtons(c: Canvas, t: Float) {
        val defs = listOf(Triple("online", "آنلاین", 0xFF29B6F6.toInt()), Triple("bt", "بلوتوث", 0xFFB388FF.toInt()), Triple("robot", "ربات", 0xFFFFA726.toInt()))
        for ((i, d) in defs.withIndex()) {
            val r0 = rects[d.first]!!
            val bob = sin(t * 1.6f + i * 1.3f) * h * 0.003f
            val sc = if (pressed == d.first) 0.94f else 1f
            c.save(); c.translate(0f, bob); c.scale(sc, sc, r0.centerX(), r0.centerY())
            val pulse = 0.6f + 0.4f * sin(t * 2.5f + i)
            fresh(); p.shader = LinearGradient(0f, r0.top, 0f, r0.bottom, ca(d.third, 0.30f), 0xDD0A1030.toInt(), Shader.TileMode.CLAMP)
            c.drawRoundRect(r0, w * 0.06f, w * 0.06f, p)
            glowRR(c, r0, w * 0.06f, d.third, pulse)
            val ix = r0.centerX(); val iy = r0.top + r0.height() * 0.40f; val ir = r0.width() * 0.26f
            when (i) { 0 -> drawGlobe(c, ix, iy, ir, t); 1 -> drawBtIcon(c, ix, iy, ir, t); else -> drawRobot(c, ix, iy, ir, t) }
            val lr = RectF(r0.left + r0.width() * 0.08f, r0.bottom - r0.height() * 0.30f, r0.right - r0.width() * 0.08f, r0.bottom - r0.height() * 0.07f)
            fresh(); p.color = 0xDD070B22.toInt(); c.drawRoundRect(lr, lr.height() * 0.4f, lr.height() * 0.4f, p)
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
        for (k in 0..3) { val a = t * 0.9f + k * (Math.PI.toFloat() / 4f); rect.set(x - r * abs(cos(a)), y - r, x + r * abs(cos(a)), y + r); c.drawOval(rect, p) }
        for (k in -1..1) { val yy = y + k * r * 0.5f; val half = sqrt(max(0f, r * r - (k * r * 0.5f) * (k * r * 0.5f))); c.drawLine(x - half, yy, x + half, yy, p) }
        fresh(); p.style = Paint.Style.STROKE; p.strokeWidth = r * 0.07f; p.color = 0xFF80D8FF.toInt(); c.drawCircle(x, y, r, p)
        fresh(); p.color = ca(0xFF69F0AE.toInt(), 0.5f + 0.5f * sin(t * 4f)); c.drawCircle(x + r * 1.05f, y - r * 0.95f, r * 0.1f, p)
    }

    private fun drawBtIcon(c: Canvas, x: Float, y: Float, r: Float, t: Float) {
        for (side in intArrayOf(-1, 1)) {
            c.save(); c.translate(x + side * r * 0.95f, y + r * 0.05f); c.rotate(side * 14f)
            fresh(); p.color = if (side < 0) 0xFF1565C0.toInt() else 0xFF8E24AA.toInt()
            rect.set(-r * 0.42f, -r * 0.8f, r * 0.42f, r * 0.8f); c.drawRoundRect(rect, r * 0.12f, r * 0.12f, p)
            fresh(); p.color = if (side < 0) 0xFF64B5F6.toInt() else 0xFFE1BEE7.toInt()
            rect.set(-r * 0.34f, -r * 0.7f, r * 0.34f, r * 0.7f); c.drawRoundRect(rect, r * 0.08f, r * 0.08f, p)
            c.restore()
        }
        val k = (t * 0.8f) % 1f
        fresh(); p.style = Paint.Style.STROKE; p.strokeWidth = r * 0.06f; p.color = ca(0xFF82B1FF.toInt(), 1f - k)
        c.drawCircle(x, y, r * (0.6f + 0.8f * k), p)
        fresh(); p.shader = RadialGradient(x, y, r * 0.65f, 0xFF448AFF.toInt(), 0xFF1A237E.toInt(), Shader.TileMode.CLAMP)
        c.drawCircle(x, y, r * 0.6f, p)
        fresh(); p.style = Paint.Style.STROKE; p.strokeWidth = r * 0.1f; p.color = Color.WHITE; p.strokeCap = Paint.Cap.ROUND; p.strokeJoin = Paint.Join.ROUND
        path.reset()
        path.moveTo(x - r * 0.25f, y - r * 0.22f); path.lineTo(x + r * 0.25f, y + r * 0.22f); path.lineTo(x, y + r * 0.42f)
        path.lineTo(x, y - r * 0.42f); path.lineTo(x + r * 0.25f, y - r * 0.22f); path.lineTo(x - r * 0.25f, y + r * 0.22f)
        c.drawPath(path, p)
    }

    private fun drawRobot(c: Canvas, x: Float, y: Float, r: Float, t: Float) {
        fresh(); p.shader = LinearGradient(x, y, x, y + r * 1.2f, 0xFFECEFF1.toInt(), 0xFF78909C.toInt(), Shader.TileMode.CLAMP)
        rect.set(x - r * 0.62f, y + r * 0.35f, x + r * 0.62f, y + r * 1.15f); c.drawRoundRect(rect, r * 0.3f, r * 0.3f, p)
        rect.set(x - r * 0.05f - r * 0.26f, y + r * 0.78f - r * 0.26f, x - r * 0.05f + r * 0.26f, y + r * 0.78f + r * 0.26f)
        c.drawBitmap(sprites[8], null, rect, bp)
        fresh(); p.color = 0xFF2979FF.toInt()
        c.drawCircle(x - r * 0.82f, y - r * 0.05f, r * 0.17f, p); c.drawCircle(x + r * 0.82f, y - r * 0.05f, r * 0.17f, p)
        fresh(); p.shader = LinearGradient(x, y - r, x, y + r * 0.5f, 0xFFFFFFFF.toInt(), 0xFFB0BEC5.toInt(), Shader.TileMode.CLAMP)
        rect.set(x - r * 0.72f, y - r * 0.62f, x + r * 0.72f, y + r * 0.45f); c.drawRoundRect(rect, r * 0.42f, r * 0.42f, p)
        fresh(); p.style = Paint.Style.STROKE; p.strokeWidth = r * 0.06f; p.color = 0xFFB0BEC5.toInt(); c.drawLine(x, y - r * 0.62f, x, y - r * 0.9f, p)
        fresh(); p.color = ca(0xFFFF5252.toInt(), 0.5f + 0.5f * sin(t * 5f)); c.drawCircle(x, y - r * 0.95f, r * 0.08f, p)
        fresh(); p.color = 0xFF0B1030.toInt()
        rect.set(x - r * 0.58f, y - r * 0.40f, x + r * 0.58f, y + r * 0.22f); c.drawRoundRect(rect, r * 0.28f, r * 0.28f, p)
        val blink = if ((t % 3.2f) > 3.05f) 0.15f else 1f
        for (s in intArrayOf(-1, 1)) {
            fresh(); p.shader = RadialGradient(x + s * r * 0.28f, y - r * 0.1f, r * 0.2f, 0xFF18FFFF.toInt(), 0x0018FFFF, Shader.TileMode.CLAMP)
            c.drawCircle(x + s * r * 0.28f, y - r * 0.1f, r * 0.2f, p)
            fresh(); p.color = Color.WHITE
            rect.set(x + s * r * 0.28f - r * 0.08f, y - r * 0.1f - r * 0.09f * blink, x + s * r * 0.28f + r * 0.08f, y - r * 0.1f + r * 0.09f * blink); c.drawOval(rect, p)
        }
    }

    // ------------------------------------------------------------------ تنظیمات روی صفحه
    private fun chip(c: Canvas, key: String, text: String, selected: Boolean, col: Int) {
        val r = rects[key] ?: return
        val sc = if (pressed == key) 0.94f else 1f
        c.save(); c.scale(sc, sc, r.centerX(), r.centerY())
        val rad = r.height() * 0.5f
        fresh()
        if (selected) p.shader = LinearGradient(r.left, 0f, r.right, 0f, col, ca(col, 0.6f), Shader.TileMode.CLAMP) else p.color = 0x55203050
        c.drawRoundRect(r, rad, rad, p)
        if (selected) glowRR(c, r, rad, col, 0.8f)
        txt(c, text, r.centerX(), r.centerY(), r.height() * 0.42f, if (selected) Color.WHITE else 0xAAB0BEC5.toInt(), Paint.Align.CENTER, r.width() * 0.92f)
        c.restore()
    }

    private fun drawSettings(c: Canvas, t: Float) {
        val rows = listOf(Triple("lvl", "سختی ربات", 0xFF40C4FF.toInt()), Triple("mode", "حالت بازی", 0xFFE040FB.toInt()), Triple("time", "زمان مسابقه", 0xFFFFCA28.toInt()))
        for (rw in rows) {
            val pnl = rects[rw.first + "Panel"]!!
            fresh(); p.color = 0xAA0A1230.toInt(); c.drawRoundRect(pnl, pnl.height() * 0.4f, pnl.height() * 0.4f, p)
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

    // ------------------------------------------------------------------ نوار پایین
    private fun drawNav(c: Canvas, t: Float) {
        val navTop = h * 0.912f
        val navH = h - navTop
        fresh(); p.shader = LinearGradient(0f, navTop, 0f, h, 0xF0101A44.toInt(), 0xFF050818.toInt(), Shader.TileMode.CLAMP)
        c.drawRect(0f, navTop, w, h, p)
        fresh(); p.color = 0xAA40C4FF.toInt(); p.strokeWidth = 3f; c.drawLine(0f, navTop, w, navTop, p)
        val labels = arrayOf("خانه", "کمد من", "فروشگاه", "دوستان", "پروفایل")
        val cw = w / 5f
        for (i in 0..4) {
            val cx = i * cw + cw / 2
            val act = i == 0
            val col = if (act) 0xFF40C4FF.toInt() else 0xFF9FB3C8.toInt()
            val cy = navTop + navH * 0.34f
            val sz = navH * 0.20f
            if (i == 2) {
                val bob = sin(t * 2.4f) * navH * 0.02f
                val R = navH * 0.30f
                val by = navTop - navH * 0.06f + bob
                fresh(); p.shader = RadialGradient(cx, by, R * 2.2f, ca(0xFFFFA726.toInt(), 0.45f), 0x00FFA726, Shader.TileMode.CLAMP)
                c.drawCircle(cx, by, R * 2.2f, p)
                fresh(); p.shader = LinearGradient(cx, by - R, cx, by + R, 0xFFFFD54F.toInt(), 0xFFFF6F00.toInt(), Shader.TileMode.CLAMP)
                c.drawCircle(cx, by, R, p)
                fresh(); p.style = Paint.Style.STROKE; p.strokeWidth = 4f; p.color = 0xFFFFF8E1.toInt(); c.drawCircle(cx, by, R, p)
                p.strokeWidth = sz * 0.14f; p.color = Color.WHITE; p.strokeCap = Paint.Cap.ROUND; p.strokeJoin = Paint.Join.ROUND
                rect.set(cx - sz * 0.62f, by - sz * 0.2f, cx + sz * 0.62f, by + sz * 0.68f); c.drawRoundRect(rect, sz * 0.12f, sz * 0.12f, p)
                rect.set(cx - sz * 0.3f, by - sz * 0.62f, cx + sz * 0.3f, by + sz * 0.1f); c.drawArc(rect, 180f, 180f, false, p)
                txt(c, labels[i], cx, navTop + navH * 0.80f, navH * 0.17f, 0xFFFFD54F.toInt())
                continue
            }
            fresh(); p.color = col; p.strokeWidth = sz * 0.14f; p.style = Paint.Style.STROKE; p.strokeCap = Paint.Cap.ROUND; p.strokeJoin = Paint.Join.ROUND
            when (i) {
                0 -> {
                    path.reset()
                    path.moveTo(cx - sz, cy); path.lineTo(cx, cy - sz * 0.9f); path.lineTo(cx + sz, cy)
                    path.lineTo(cx + sz * 0.75f, cy); path.lineTo(cx + sz * 0.75f, cy + sz * 0.9f); path.lineTo(cx - sz * 0.75f, cy + sz * 0.9f)
                    path.lineTo(cx - sz * 0.75f, cy); path.close()
                    p.style = Paint.Style.FILL; p.alpha = 170; c.drawPath(path, p)
                }
                1 -> {
                    rect.set(cx - sz * 0.95f, cy - sz * 0.1f, cx + sz * 0.95f, cy + sz * 0.95f); c.drawRoundRect(rect, sz * 0.15f, sz * 0.15f, p)
                    rect.set(cx - sz * 1.05f, cy - sz * 0.75f, cx + sz * 1.05f, cy - sz * 0.1f); c.drawRoundRect(rect, sz * 0.15f, sz * 0.15f, p)
                    c.drawLine(cx - sz * 0.25f, cy + sz * 0.25f, cx + sz * 0.25f, cy + sz * 0.25f, p)
                }
                3 -> {
                    c.drawCircle(cx - sz * 0.45f, cy - sz * 0.35f, sz * 0.38f, p); c.drawCircle(cx + sz * 0.55f, cy - sz * 0.25f, sz * 0.3f, p)
                    rect.set(cx - sz * 1.0f, cy + sz * 0.15f, cx + sz * 0.1f, cy + sz * 1.2f); c.drawArc(rect, 180f, 180f, false, p)
                    rect.set(cx + sz * 0.1f, cy + sz * 0.2f, cx + sz * 1.0f, cy + sz * 1.1f); c.drawArc(rect, 180f, 180f, false, p)
                }
                else -> {
                    c.drawCircle(cx, cy - sz * 0.3f, sz * 0.45f, p)
                    rect.set(cx - sz * 0.9f, cy + sz * 0.25f, cx + sz * 0.9f, cy + sz * 1.5f); c.drawArc(rect, 180f, 180f, false, p)
                }
            }
            txt(c, labels[i], cx, navTop + navH * 0.80f, navH * 0.17f, col)
            if (act) {
                fresh(); p.shader = LinearGradient(cx - cw * 0.4f, 0f, cx + cw * 0.4f, 0f, 0x0040C4FF, 0xFF40C4FF.toInt(), Shader.TileMode.MIRROR)
                c.drawRoundRect(cx - cw * 0.35f, navTop, cx + cw * 0.35f, navTop + navH * 0.04f, 4f, 4f, p)
            }
        }
    }

    // ------------------------------------------------------------------ لمس
    private fun hit(x: Float, y: Float): String? {
        rects["nav2"]?.let { if (it.contains(x, y)) return "nav2" }
        val order = listOf("profile", "coins", "gear", "daily", "online", "bt", "robot", "lvl0", "lvl1", "lvl2", "mode0", "mode1",
            "time0", "time1", "time2", "time3", "nav0", "nav1", "nav3", "nav4")
        for (k in order) if (rects[k]?.contains(x, y) == true) return k
        return null
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> pressed = hit(e.x, e.y)
            MotionEvent.ACTION_MOVE -> if (pressed != null && hit(e.x, e.y) != pressed) pressed = null
            MotionEvent.ACTION_UP -> { val k = pressed; pressed = null; if (k != null) act(k) }
            MotionEvent.ACTION_CANCEL -> pressed = null
        }
        return true
    }

    private fun act(k: String) {
        Sfx.play(Sfx.UI, 0.7f, 1f)
        when (k) {
            "profile", "nav4" -> cb.onProfile()
            "coins" -> cb.onCoins()
            "gear" -> cb.onSettings()
            "nav2" -> cb.onStore()
            "nav1" -> cb.onInventory()
            "nav3" -> cb.onSoon("دوستان")
            "daily" -> cb.onSoon("مسابقه روز")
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
        }
    }
}
