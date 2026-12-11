package com.billiards

import android.content.Context
import android.content.SharedPreferences
import android.graphics.*
import android.view.MotionEvent
import android.view.View
import kotlin.math.*

/**
 * صفحه اصلی تمام‌صفحه: تصویر طراحی‌شده در چند برش روی صفحه چیده می‌شود (بدون کشیدگی تصویر)،
 * فاصله‌ها با همان رنگ تصویر پر می‌شوند؛ نوار بالا، سکه، متن «ربات» و نوار پایین (با فروشگاه) زنده‌اند.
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
    }

    private val bmp: Bitmap = BitmapFactory.decodeResource(resources, R.drawable.home_bg)
    private val IW = 940f
    private val S1 = 1186f   // پایان کارت‌ها
    private val S2 = 1300f   // پایان چیپ‌ها
    private val S3 = 1503f   // پایان بنر

    private var w = 0f
    private var h = 0f
    private var s = 1f
    private var ox = 0f
    private var y0 = 0f      // بالای برش A
    private var yB = 0f      // بالای برش B
    private var yC = 0f      // بالای برش C
    private var gap1 = 0f
    private var gap2 = 0f
    private var navTop = 0f
    private var navH = 0f
    private var fillCol = 0xFF0A1030.toInt()

    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val tp = Paint(Paint.ANTI_ALIAS_FLAG)
    private val src = Rect()
    private val dst = RectF()
    private val path = Path()
    private val rect = RectF()
    private val t0 = System.nanoTime()
    private var lastT = 0f
    private var pressed: String? = null
    private var level = prefs.getInt("level", 1)

    private val imgZones = linkedMapOf(
        "profile" to RectF(35f, 28f, 530f, 122f),
        "coins" to RectF(626f, 38f, 912f, 108f),
        "daily" to RectF(640f, 384f, 912f, 480f),
        "online" to RectF(32f, 878f, 318f, 1168f),
        "bt" to RectF(332f, 878f, 612f, 1168f),
        "robot" to RectF(628f, 878f, 910f, 1168f),
        "lvl1" to RectF(427f, 1219f, 573f, 1265f),
        "lvl2" to RectF(582f, 1219f, 726f, 1265f),
        "lvl3" to RectF(737f, 1219f, 884f, 1265f),
        "weekly" to RectF(32f, 1312f, 908f, 1492f)
    )
    private val zones = LinkedHashMap<String, RectF>()
    private val navKeys = arrayOf("nav0", "nav1", "navStore", "nav3", "nav4")

    private class Mote(val x: Float, var y: Float, val r: Float, val sp: Float, val ph: Float, val col: Int)
    private val motes = ArrayList<Mote>()

    private fun ca(col: Int, f: Float): Int {
        val a = ((col ushr 24) * f).toInt().coerceIn(0, 255)
        return (col and 0x00FFFFFF) or (a shl 24)
    }

    private fun fa(str: String): String {
        val sb = StringBuilder()
        for (ch in str) sb.append(if (ch in '0'..'9') ('۰' + (ch - '0')) else ch)
        return sb.toString()
    }

    private fun fresh() { p.reset(); p.isAntiAlias = true }

    // ---------- چیدمان ----------
    override fun onSizeChanged(nw: Int, nh: Int, ow: Int, oh: Int) {
        w = nw.toFloat(); h = nh.toFloat()
        val sid = resources.getIdentifier("status_bar_height", "dimen", "android")
        val statusH = if (sid > 0) resources.getDimensionPixelSize(sid).toFloat() else h * 0.03f
        navH = max(h * 0.085f, 150f)
        navTop = h - navH
        y0 = statusH + h * 0.004f
        s = w / IW
        val avail = navTop - y0
        if (S3 * s > avail) s = avail / S3
        ox = (w - IW * s) / 2f
        val extra = max(0f, avail - S3 * s)
        gap1 = extra * 0.34f
        gap2 = extra * 0.30f
        // gap3 = باقی‌مانده تا نوار پایین
        yB = y0 + S1 * s + gap1
        yC = yB + (S2 - S1) * s + gap2

        zones.clear()
        for ((k, z) in imgZones) zones[k] = RectF(mx(z.left), my(z.top), mx(z.right), my(z.bottom))
        val cw = w / 5f
        for ((i, k) in navKeys.withIndex()) zones[k] = RectF(i * cw, navTop - (if (k == "navStore") h * 0.02f else 0f), (i + 1) * cw, h)

        try {
            val row = Bitmap.createBitmap(bmp, 0, 1186, bmp.width, 2)
            fillCol = Bitmap.createScaledBitmap(row, 1, 1, true).getPixel(0, 0) or 0xFF000000.toInt()
        } catch (e: Exception) { }
        motes.clear()
        val r = java.util.Random(11)
        for (i in 0 until 70) {
            motes.add(Mote(r.nextFloat() * w, r.nextFloat() * h, w * (0.002f + r.nextFloat() * 0.004f),
                h * (0.01f + r.nextFloat() * 0.035f), r.nextFloat() * 6.28f,
                if (r.nextBoolean()) 0xFF80D8FF.toInt() else 0xFFE1BEE7.toInt()))
        }
    }

    private fun mx(ix: Float) = ox + ix * s
    private fun my(iy: Float): Float = when {
        iy <= S1 -> y0 + iy * s
        iy <= S2 -> yB + (iy - S1) * s
        else -> yC + (iy - S2) * s
    }

    private fun zr(key: String): RectF = zones[key]!!

    /** نقاشی در «واحد تصویر» برای هر برش */
    private inline fun inImage(c: Canvas, secTop: Float, srcTop: Float, body: () -> Unit) {
        c.save()
        c.translate(ox, secTop - srcTop * s)
        c.scale(s, s)
        body()
        c.restore()
    }

    private fun section(c: Canvas, a: Float, b: Float, top: Float) {
        src.set(0, a.toInt(), bmp.width, b.toInt())
        dst.set(ox, top, ox + IW * s, top + (b - a) * s)
        fresh(); p.isFilterBitmap = true
        c.drawBitmap(bmp, src, dst, p)
    }

    private fun gapFill(c: Canvas, row: Int, top: Float, bottom: Float) {
        if (bottom <= top) return
        src.set(0, row, bmp.width, row + 1)
        dst.set(ox, top - 1f, ox + IW * s, bottom + 1f)
        fresh(); p.isFilterBitmap = true
        c.drawBitmap(bmp, src, dst, p)
    }

    /** پوشاندن یک ناحیه با نوار تمیز کنار آن (بازسازی ساده تصویر) — در واحد تصویر */
    private fun patch(c: Canvas, sx0: Int, sy0: Int, sx1: Int, sy1: Int, d: RectF) {
        src.set(sx0, sy0, sx1, sy1)
        fresh(); p.isFilterBitmap = true
        c.drawBitmap(bmp, src, d, p)
    }

    private fun text(c: Canvas, str: String, x: Float, y: Float, size: Float, color: Int,
                     align: Paint.Align = Paint.Align.CENTER, maxW: Float = 0f) {
        tp.reset(); tp.isAntiAlias = true
        tp.typeface = Typeface.DEFAULT_BOLD
        tp.textAlign = align
        tp.textSize = size
        tp.color = color
        if (maxW > 0f) { val m = tp.measureText(str); if (m > maxW) tp.textSize = size * maxW / m }
        c.drawText(str, x, y + tp.textSize * 0.35f, tp)
    }

    // ---------- رسم ----------
    override fun onDraw(c: Canvas) {
        if (w == 0f) return
        val t = (System.nanoTime() - t0) / 1e9f
        val dt = (t - lastT).coerceIn(0f, 0.05f)
        lastT = t

        // پس‌زمینه کامل
        fresh(); p.color = fillCol
        c.drawRect(0f, 0f, w, h, p)
        // ناحیه بالا (زیر نوار وضعیت): کشیدن ردیف بالای تصویر
        src.set(0, 0, bmp.width, 3)
        dst.set(ox, 0f, ox + IW * s, y0 + 2f)
        fresh(); p.isFilterBitmap = true
        c.drawBitmap(bmp, src, dst, p)
        fresh(); p.shader = LinearGradient(0f, 0f, 0f, y0 + 2f, 0xCC000010.toInt(), 0x00000010, Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, w, y0 + 2f, p)

        // برش‌ها و فاصله‌ها
        section(c, 0f, S1, y0)
        gapFill(c, 1186, y0 + S1 * s, yB)
        section(c, S1, S2, yB)
        gapFill(c, 1300, yB + (S2 - S1) * s, yC)
        section(c, S2, S3, yC)
        gapFill(c, 1503, yC + (S3 - S2) * s, navTop)

        // اصلاح متن «روبات» → «ربات» و «اتتخاب»
        inImage(c, y0, 0f) {
            patch(c, 672, 1060, 700, 1116, RectF(706f, 1060f, 836f, 1116f))
            text(c, "ربات", 770f, 1090f, 52f, Color.WHITE, Paint.Align.CENTER, 120f)
            drawHeader(c, t)
            drawCoins(c)
        }
        inImage(c, yB, S1) {
            patch(c, 134, 1216, 146, 1264, RectF(138f, 1216f, 390f, 1264f))
            text(c, "انتخاب سختی ربات", 262f, 1240f, 34f, Color.WHITE, Paint.Align.CENTER, 232f)
            if (level != 1) drawLevelOverlay(c)
        }

        drawEffects(c, t, dt)
        drawNav(c, t)

        pressed?.let { k ->
            val r = zr(k)
            fresh(); p.color = 0x33FFFFFF
            val rad = if (k.startsWith("lvl")) r.height() / 2 else s * 40f
            c.drawRoundRect(r, rad, rad, p)
        }
        postInvalidateOnAnimation()
    }

    private fun drawHeader(c: Canvas, t: Float) {
        val info = Profile.info(prefs)
        val name = prefs.getString("name", "بازیکن") ?: "بازیکن"
        // کپسول جدید
        rect.set(120f, 34f, 532f, 119f)
        fresh(); p.shader = LinearGradient(0f, 34f, 0f, 119f, 0xFF0E1E4F.toInt(), 0xFF060B26.toInt(), Shader.TileMode.CLAMP)
        c.drawRoundRect(rect, 42f, 42f, p)
        fresh(); p.style = Paint.Style.STROKE
        val pulse = 0.6f + 0.4f * sin(t * 2.2f)
        p.strokeWidth = 7f; p.color = ca(0xFF00E5FF.toInt(), 0.12f * pulse)
        c.drawRoundRect(rect, 42f, 42f, p)
        p.strokeWidth = 2.5f; p.color = 0xFF40C4FF.toInt()
        c.drawRoundRect(rect, 42f, 42f, p)
        // عکس بازیکن از تصویر اصلی
        c.save()
        path.reset(); path.addCircle(90f, 75f, 56f, Path.Direction.CW)
        c.clipPath(path)
        src.set(30, 16, 154, 134)
        dst.set(30f, 16f, 154f, 134f)
        fresh(); p.isFilterBitmap = true
        c.drawBitmap(bmp, src, dst, p)
        c.restore()
        fresh(); p.style = Paint.Style.STROKE; p.strokeWidth = 4f; p.color = 0xFF40C4FF.toInt()
        c.drawCircle(90f, 75f, 56f, p)
        // نام
        text(c, name, 162f, 60f, 27f, Color.WHITE, Paint.Align.LEFT, 235f)
        // نوار تجربه
        val frac = (info.cur.toFloat() / info.need).coerceIn(0f, 1f)
        fresh(); p.color = 0x33FFFFFF
        c.drawRoundRect(162f, 82f, 398f, 96f, 7f, 7f, p)
        fresh(); p.shader = LinearGradient(162f, 0f, 398f, 0f, 0xFF00E5FF.toInt(), 0xFF2979FF.toInt(), Shader.TileMode.CLAMP)
        c.drawRoundRect(162f, 82f, 162f + max(14f, 236f * frac), 96f, 7f, 7f, p)
        fresh(); p.color = ca(Color.WHITE, 0.35f + 0.25f * pulse)
        c.drawRoundRect(162f + max(14f, 236f * frac) - 16f, 83f, 162f + max(14f, 236f * frac) - 2f, 95f, 6f, 6f, p)
        text(c, "XP " + fa("${info.cur}/${info.need}"), 398f, 69f, 16f, 0xCCB3E5FC.toInt(), Paint.Align.RIGHT, 150f)
        // نشان سطح
        val cx = 466f; val cy = 76f; val rx = 46f; val ry = 31f
        path.reset()
        path.moveTo(cx - rx, cy); path.lineTo(cx - rx * 0.55f, cy - ry); path.lineTo(cx + rx * 0.55f, cy - ry)
        path.lineTo(cx + rx, cy); path.lineTo(cx + rx * 0.55f, cy + ry); path.lineTo(cx - rx * 0.55f, cy + ry); path.close()
        fresh(); p.shader = LinearGradient(cx - rx, cy - ry, cx + rx, cy + ry, 0xFF00E5FF.toInt(), 0xFF2962FF.toInt(), Shader.TileMode.CLAMP)
        c.drawPath(path, p)
        fresh(); p.style = Paint.Style.STROKE; p.strokeWidth = 2.5f; p.color = 0xFFB3E5FC.toInt()
        c.drawPath(path, p)
        text(c, "سطح", cx, cy - 14f, 15f, Color.WHITE)
        text(c, fa(info.level.toString()), cx, cy + 9f, 32f, Color.WHITE)
    }

    private fun drawCoins(c: Canvas) {
        patch(c, 696, 52, 707, 94, RectF(698f, 52f, 842f, 94f))
        text(c, fa(Profile.wallet(prefs).toString()), 770f, 73f, 36f, Color.WHITE, Paint.Align.CENTER, 120f)
    }

    private fun drawLevelOverlay(c: Canvas) {
        val names = arrayOf("آسان", "متوسط", "حرفه‌ای")
        val stars = arrayOf("★", "★★", "★★★")
        for (i in 1..3) {
            val z = imgZones["lvl$i"]!!
            val sel = level == i
            val rad = z.height() / 2
            fresh()
            if (sel) p.shader = LinearGradient(z.left, 0f, z.right, 0f, 0xFF009B86.toInt(), 0xFF02B396.toInt(), Shader.TileMode.CLAMP)
            else p.color = 0xFF2A3C5E.toInt()
            c.drawRoundRect(z, rad, rad, p)
            text(c, names[i - 1] + " " + stars[i - 1], z.centerX(), z.centerY(), z.height() * 0.42f,
                if (sel) Color.WHITE else 0xFFB8C4D8.toInt(), Paint.Align.CENTER, z.width() * 0.9f)
        }
    }

    private fun drawEffects(c: Canvas, t: Float, dt: Float) {
        val add = PorterDuffXfermode(PorterDuff.Mode.ADD)
        // موج نور روی عنوان
        val tz = RectF(mx(180f), my(160f), mx(760f), my(285f))
        val sweep = ((t * 0.4f) % 1.8f - 0.4f)
        val sx = tz.left + sweep * tz.width()
        fresh(); p.xfermode = add
        p.shader = LinearGradient(sx - tz.width() * 0.12f, tz.top, sx + tz.width() * 0.12f, tz.bottom,
            intArrayOf(0x00FFFFFF, 0x66FFFFFF, 0x00FFFFFF), floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP)
        c.save(); c.clipRect(tz); c.drawRect(tz, p); c.restore()
        // درخشش دور کارت‌ها
        val cols = arrayOf(Pair("online", 0xFF29B6F6.toInt()), Pair("bt", 0xFFB388FF.toInt()), Pair("robot", 0xFFFFA726.toInt()))
        for ((i, e) in cols.withIndex()) {
            val r = zr(e.first)
            val pulse = 0.5f + 0.5f * sin(t * 2.6f + i * 1.4f)
            fresh(); p.style = Paint.Style.STROKE; p.xfermode = add
            for (j in 3 downTo 1) {
                p.strokeWidth = j * s * 5f
                p.color = ca(e.second, 0.07f + 0.10f * pulse)
                c.drawRoundRect(r, s * 48f, s * 48f, p)
            }
        }
        // نبض جیب
        val px = mx(440f); val py = my(722f)
        val pk = 0.5f + 0.5f * sin(t * 3f)
        fresh(); p.xfermode = add
        p.shader = RadialGradient(px, py, s * 120f, ca(0xFF00E5FF.toInt(), 0.18f * pk), 0x0000E5FF, Shader.TileMode.CLAMP)
        c.drawCircle(px, py, s * 120f, p)
        // ستاره‌های تاج
        for ((idx, pt) in listOf(Pair(470f, 292f), Pair(395f, 345f), Pair(548f, 350f)).withIndex()) {
            val a = abs(sin(t * 2.3f + idx * 1.7f))
            val x = mx(pt.first); val y = my(pt.second)
            fresh(); p.style = Paint.Style.STROKE; p.strokeCap = Paint.Cap.ROUND
            p.strokeWidth = s * 3f; p.color = ca(Color.WHITE, a)
            val l = s * 16f * a
            c.drawLine(x - l, y, x + l, y, p); c.drawLine(x, y - l, x, y + l, p)
        }
        // ذره‌ها
        for (m in motes) {
            m.y -= m.sp * dt
            if (m.y < -10f) m.y = h + 10f
            val a = 0.2f + 0.8f * abs(sin(t * 1.4f + m.ph))
            fresh(); p.xfermode = add
            p.color = ca(m.col, a * 0.7f)
            c.drawCircle(m.x + sin(t * 0.5f + m.ph) * w * 0.012f, m.y, m.r, p)
        }
    }

    // ---------- نوار پایین با فروشگاه ----------
    private fun trophy(c: Canvas, cx: Float, cy: Float, sz: Float, col: Int) {
        fresh(); p.color = col
        path.reset()
        path.moveTo(cx - sz * 0.45f, cy - sz * 0.5f); path.lineTo(cx + sz * 0.45f, cy - sz * 0.5f)
        path.lineTo(cx + sz * 0.35f, cy + sz * 0.05f)
        path.quadTo(cx, cy + sz * 0.45f, cx - sz * 0.35f, cy + sz * 0.05f); path.close()
        c.drawPath(path, p)
        c.drawRect(cx - sz * 0.07f, cy + sz * 0.2f, cx + sz * 0.07f, cy + sz * 0.42f, p)
        c.drawRoundRect(cx - sz * 0.3f, cy + sz * 0.4f, cx + sz * 0.3f, cy + sz * 0.55f, sz * 0.05f, sz * 0.05f, p)
        p.style = Paint.Style.STROKE; p.strokeWidth = sz * 0.08f
        rect.set(cx - sz * 0.7f, cy - sz * 0.4f, cx - sz * 0.3f, cy - sz * 0.05f); c.drawArc(rect, 90f, 180f, false, p)
        rect.set(cx + sz * 0.3f, cy - sz * 0.4f, cx + sz * 0.7f, cy - sz * 0.05f); c.drawArc(rect, -90f, 180f, false, p)
    }

    private fun drawNav(c: Canvas, t: Float) {
        fresh(); p.shader = LinearGradient(0f, navTop, 0f, h, 0xF0101A44.toInt(), 0xFF050818.toInt(), Shader.TileMode.CLAMP)
        c.drawRect(0f, navTop, w, h, p)
        fresh(); p.color = 0xAA40C4FF.toInt(); p.strokeWidth = 3f
        c.drawLine(0f, navTop, w, navTop, p)
        val labels = arrayOf("خانه", "کمد من", "فروشگاه", "دوستان", "پروفایل")
        val cw = w / 5f
        for ((i, k) in navKeys.withIndex()) {
            val cx = i * cw + cw / 2
            val store = k == "navStore"
            val act = i == 0
            val col = if (act) 0xFF40C4FF.toInt() else 0xFF9FB3C8.toInt()
            val cy = navTop + navH * 0.38f
            val sz = navH * 0.20f
            if (store) {
                val bob = sin(t * 2.4f) * navH * 0.02f
                val R = navH * 0.34f
                val by = navTop - navH * 0.08f + bob
                fresh(); p.shader = RadialGradient(cx, by, R * 2.2f, ca(0xFFFFA726.toInt(), 0.45f), 0x00FFA726, Shader.TileMode.CLAMP)
                c.drawCircle(cx, by, R * 2.2f, p)
                fresh(); p.shader = LinearGradient(cx, by - R, cx, by + R, 0xFFFFD54F.toInt(), 0xFFFF6F00.toInt(), Shader.TileMode.CLAMP)
                c.drawCircle(cx, by, R, p)
                fresh(); p.style = Paint.Style.STROKE; p.strokeWidth = 4f; p.color = 0xFFFFF8E1.toInt()
                c.drawCircle(cx, by, R, p)
                // کیف خرید
                p.strokeWidth = sz * 0.14f; p.color = Color.WHITE; p.strokeCap = Paint.Cap.ROUND; p.strokeJoin = Paint.Join.ROUND
                rect.set(cx - sz * 0.62f, by - sz * 0.2f, cx + sz * 0.62f, by + sz * 0.68f)
                c.drawRoundRect(rect, sz * 0.12f, sz * 0.12f, p)
                rect.set(cx - sz * 0.3f, by - sz * 0.62f, cx + sz * 0.3f, by + sz * 0.1f)
                c.drawArc(rect, 180f, 180f, false, p)
                text(c, labels[i], cx, navTop + navH * 0.80f, navH * 0.17f, 0xFFFFD54F.toInt())
                continue
            }
            fresh(); p.color = col; p.strokeWidth = sz * 0.14f; p.style = Paint.Style.STROKE
            p.strokeCap = Paint.Cap.ROUND; p.strokeJoin = Paint.Join.ROUND
            when (i) {
                0 -> {
                    path.reset()
                    path.moveTo(cx - sz, cy); path.lineTo(cx, cy - sz * 0.9f); path.lineTo(cx + sz, cy)
                    path.lineTo(cx + sz * 0.75f, cy); path.lineTo(cx + sz * 0.75f, cy + sz * 0.9f); path.lineTo(cx - sz * 0.75f, cy + sz * 0.9f)
                    path.lineTo(cx - sz * 0.75f, cy); path.close()
                    p.style = Paint.Style.FILL; p.alpha = 170
                    c.drawPath(path, p)
                }
                1 -> {
                    // آیکون کمد / صندوق
                    rect.set(cx - sz * 0.95f, cy - sz * 0.1f, cx + sz * 0.95f, cy + sz * 0.95f)
                    c.drawRoundRect(rect, sz * 0.15f, sz * 0.15f, p)
                    rect.set(cx - sz * 1.05f, cy - sz * 0.75f, cx + sz * 1.05f, cy - sz * 0.1f)
                    c.drawRoundRect(rect, sz * 0.15f, sz * 0.15f, p)
                    c.drawLine(cx - sz * 0.25f, cy + sz * 0.25f, cx + sz * 0.25f, cy + sz * 0.25f, p)
                }
                3 -> {
                    c.drawCircle(cx - sz * 0.45f, cy - sz * 0.35f, sz * 0.38f, p)
                    c.drawCircle(cx + sz * 0.55f, cy - sz * 0.25f, sz * 0.3f, p)
                    rect.set(cx - sz * 1.0f, cy + sz * 0.15f, cx + sz * 0.1f, cy + sz * 1.2f); c.drawArc(rect, 180f, 180f, false, p)
                    rect.set(cx + sz * 0.1f, cy + sz * 0.2f, cx + sz * 1.0f, cy + sz * 1.1f); c.drawArc(rect, 180f, 180f, false, p)
                }
                else -> {
                    c.drawCircle(cx, cy - sz * 0.3f, sz * 0.45f, p)
                    rect.set(cx - sz * 0.9f, cy + sz * 0.25f, cx + sz * 0.9f, cy + sz * 1.5f); c.drawArc(rect, 180f, 180f, false, p)
                }
            }
            text(c, labels[i], cx, navTop + navH * 0.80f, navH * 0.17f, col)
            if (act) {
                fresh(); p.shader = LinearGradient(cx - cw * 0.4f, 0f, cx + cw * 0.4f, 0f, 0x0040C4FF, 0xFF40C4FF.toInt(), Shader.TileMode.MIRROR)
                c.drawRoundRect(cx - cw * 0.35f, navTop, cx + cw * 0.35f, navTop + navH * 0.04f, 4f, 4f, p)
            }
        }
    }

    // ---------- لمس ----------
    private fun hit(x: Float, y: Float): String? {
        // فروشگاه (دکمه برجسته) اولویت دارد
        zones["navStore"]?.let { if (it.contains(x, y)) return "navStore" }
        for ((k, z) in zones) if (z.contains(x, y)) return k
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
            "profile", "nav4" -> cb.onProfile()
            "coins" -> cb.onCoins()
            "navStore" -> cb.onStore()
            "daily" -> cb.onSoon("مسابقه روز")
            "weekly" -> cb.onSoon("مسابقات هفتگی")
            "online" -> cb.onSoon("بازی آنلاین")
            "bt" -> cb.onBluetooth()
            "robot" -> cb.onRobot(level)
            "lvl1" -> setLevel(1)
            "lvl2" -> setLevel(2)
            "lvl3" -> setLevel(3)
            "nav1" -> cb.onInventory()
            "nav3" -> cb.onSoon("دوستان")
        }
    }

    private fun setLevel(l: Int) {
        level = l
        prefs.edit().putInt("level", l).apply()
    }
}
