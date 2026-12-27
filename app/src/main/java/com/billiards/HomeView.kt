package com.billiards

import android.content.Context
import android.content.SharedPreferences
import android.graphics.*
import android.view.MotionEvent
import android.view.View
import kotlin.math.*

/**
 * صفحه اصلی با تصاویر طراحی‌شده‌ی خودت (سالن، نوار بالا، قاب عنوان، لوگوی تاج‌دار، میز، سه کارت، نوار پایین)
 * و فقط لایه‌های زنده روی آن‌ها: آواتار متحرک، نام، سطح، XP، سکه، برچسب کارت‌ها، درخشش و ذرات.
 */
class HomeView(ctx: Context, private val prefs: SharedPreferences, private val cb: HomeView.Callbacks) : View(ctx) {

    interface Callbacks {
        fun onRobot(level: Int)
        fun onBluetooth()
        fun onSoon(what: String)
        fun onOnline()
        fun onHub(tab: String)
        fun onProfile()
        fun onStore()
        fun onInventory()
        fun onCoins()
        fun onSettings()
    }

    private val arena = Assets.get(ctx, "arena")
    private val topbar = Assets.get(ctx, "topbar")
    private val titleBmp = Assets.get(ctx, "title")
    private val logo = Assets.get(ctx, "logo")
    private val table = Assets.get(ctx, "table")
    private val cardR = Assets.get(ctx, "card_robot")
    private val cardB = Assets.get(ctx, "card_bt")
    private val cardO = Assets.get(ctx, "card_online")
    private val navbar = Assets.get(ctx, "navbar")

    private var w = 0f
    private var h = 0f
    private var statusH = 0f
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val bp = Paint(Paint.ANTI_ALIAS_FLAG).apply { isFilterBitmap = true }
    private val tp = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()
    var unread = false
    var cups = 0
    var onlineCount: Int? = null   // null یعنی به سرور وصل نیست
    private val hubKeys = arrayOf("rank", "events", "news", "invite")
    private val rHub = Array(4) { RectF() }
    private val src = Rect()
    private val rTop = RectF()
    private val rTitle = RectF()
    private val rLogo = RectF()
    private val rTable = RectF()
    private val rCardR = RectF()
    private val rCardB = RectF()
    private val rCardO = RectF()
    private val rNav = RectF()
    private val zones = LinkedHashMap<String, RectF>()
    private var pressed: String? = null
    private val t0 = System.nanoTime()
    private var lastT = 0f

    private class Mote(val x: Float, var y: Float, val r: Float, val sp: Float, val ph: Float, val col: Int)
    private val motes = ArrayList<Mote>()

    private fun ca(col: Int, f: Float): Int {
        val a = ((col ushr 24) * f).toInt().coerceIn(0, 255)
        return (col and 0x00FFFFFF) or (a shl 24)
    }
    private fun fa(s: String): String {
        val sb = StringBuilder()
        for (ch in s) sb.append(if (ch in '0'..'9') ('۰' + (ch - '0')) else ch)
        return sb.toString()
    }
    private fun ease(x: Float): Float { val t = x.coerceIn(0f, 1f); return 1f - (1f - t) * (1f - t) * (1f - t) }
    private fun fresh() { p.reset(); p.isAntiAlias = true }

    private fun txt(c: Canvas, s: String, x: Float, y: Float, size: Float, color: Int, align: Paint.Align = Paint.Align.CENTER, maxW: Float = 0f) {
        tp.reset(); tp.isAntiAlias = true; tp.typeface = Typeface.DEFAULT_BOLD
        tp.textAlign = align; tp.textSize = size; tp.color = color
        if (maxW > 0f) { val m = tp.measureText(s); if (m > maxW) tp.textSize = size * maxW / m }
        c.drawText(s, x, y + tp.textSize * 0.35f, tp)
    }

    private fun fit(b: Bitmap?, width: Float, def: Float): Float = if (b == null) width * def else width * b.height / b.width

    // ------------------------------------------------------------------ چیدمان
    override fun onSizeChanged(nw: Int, nh: Int, ow: Int, oh: Int) {
        w = nw.toFloat(); h = nh.toFloat()
        val sid = resources.getIdentifier("status_bar_height", "dimen", "android")
        statusH = if (sid > 0) resources.getDimensionPixelSize(sid).toFloat() else h * 0.03f

        val topW = w * 0.97f; val topH = fit(topbar, topW, 0.18f)
        val y0 = statusH + h * 0.006f
        rTop.set((w - topW) / 2, y0, (w + topW) / 2, y0 + topH)
        val titleW = w * 0.98f; val titleH = fit(titleBmp, titleW, 0.25f)
        rTitle.set((w - titleW) / 2, rTop.bottom - topH * 0.10f, (w + titleW) / 2, rTop.bottom - topH * 0.10f + titleH)
        val logoW = w * 0.34f; val logoH = fit(logo, logoW, 1.1f)
        rLogo.set((w - logoW) / 2, rTitle.bottom - titleH * 0.10f, (w + logoW) / 2, rTitle.bottom - titleH * 0.10f + logoH)
        val navW = w * 0.97f; val navH = fit(navbar, navW, 0.18f)
        rNav.set((w - navW) / 2, h - navH - h * 0.014f, (w + navW) / 2, h - h * 0.014f)
        val cardW = w * 0.30f
        val cardH = fit(cardR, cardW, 1.4f)
        val cardsTop = rNav.top - cardH - h * 0.012f
        val gap = (w * 0.97f - 3 * cardW) / 2f
        val cx0 = w * 0.015f
        rCardR.set(cx0 + 2 * (cardW + gap), cardsTop, cx0 + 2 * (cardW + gap) + cardW, cardsTop + cardH)
        rCardB.set(cx0 + (cardW + gap), cardsTop, cx0 + (cardW + gap) + cardW, cardsTop + cardH)
        rCardO.set(cx0, cardsTop, cx0 + cardW, cardsTop + cardH)
        val tableW = w * 0.80f; val tableH = fit(table, tableW, 0.9f)
        val ty = max(cardsTop - tableH * 0.93f, rLogo.bottom - tableH * 0.12f)
        rTable.set((w - tableW) / 2, ty, (w + tableW) / 2, ty + tableH)

        val d = w * 0.155f
        val top = rLogo.top + rLogo.height() * 0.08f
        rHub[0].set(w * 0.06f, top, w * 0.06f + d, top + d)
        rHub[1].set(w * 0.06f, top + d * 1.4f, w * 0.06f + d, top + d * 2.4f)
        rHub[2].set(w * 0.94f - d, top, w * 0.94f, top + d)
        rHub[3].set(w * 0.94f - d, top + d * 2.35f, w * 0.94f, top + d * 3.35f)
        zones.clear()
        for (i in 0..3) zones[hubKeys[i]] = rHub[i]
        val bw = rTop.width(); val bh = rTop.height()
        zones["profile"] = RectF(rTop.left + bw * 0.06f, rTop.top, rTop.left + bw * 0.535f, rTop.bottom)
        zones["coins"] = RectF(rTop.left + bw * 0.56f, rTop.top, rTop.left + bw * 0.84f, rTop.bottom)
        zones["gear"] = RectF(rTop.left + bw * 0.84f, rTop.top, rTop.left + bw * 0.94f, rTop.bottom)
        zones["robot"] = RectF(rCardR)
        zones["bt"] = RectF(rCardB)
        zones["online"] = RectF(rCardO)
        for (i in 0..3) zones["nav$i"] = RectF(rNav.left + rNav.width() * (0.05f + 0.225f * i), rNav.top, rNav.left + rNav.width() * (0.05f + 0.225f * (i + 1)), rNav.bottom)

        motes.clear()
        val r = java.util.Random(11)
        for (i in 0 until 50) motes.add(Mote(r.nextFloat() * w, r.nextFloat() * h, w * (0.002f + r.nextFloat() * 0.004f),
            h * (0.01f + r.nextFloat() * 0.035f), r.nextFloat() * 6.28f, if (r.nextBoolean()) 0xFF80D8FF.toInt() else 0xFFE1BEE7.toInt()))
    }

    // ------------------------------------------------------------------ رسم
    private fun img(c: Canvas, b: Bitmap?, r: RectF, idx: Int, t: Float) {
        if (b == null) return
        val e = ease((t - 0.15f - idx * 0.11f) / 0.55f)
        if (e <= 0f) return
        bp.alpha = (255 * e).toInt()
        val dy = (1f - e) * h * 0.035f
        rect.set(r.left, r.top + dy, r.right, r.bottom + dy)
        c.drawBitmap(b, null, rect, bp)
        bp.alpha = 255
    }

    override fun onDraw(c: Canvas) {
        if (w == 0f) return
        val t = (System.nanoTime() - t0) / 1e9f
        val dt = (t - lastT).coerceIn(0f, 0.05f)
        lastT = t
        drawBackground(c, t, dt)
        img(c, table, rTable, 3, t)
        img(c, logo, rLogo, 2, t)
        drawLogoFx(c, t)
        img(c, titleBmp, rTitle, 1, t)
        drawTitle(c, t)
        img(c, topbar, rTop, 0, t)
        drawTopBar(c, t)
        drawCards(c, t)
        drawHub(c, t)
        img(c, navbar, rNav, 5, t)
        drawNav(c, t)
        pressed?.let { k ->
            val z = zones[k]
            if (z != null) { fresh(); p.color = 0x33FFFFFF; c.drawRoundRect(z, w * 0.03f, w * 0.03f, p) }
        }
        if (t < 0.8f) { fresh(); p.color = Color.argb(((1f - t / 0.8f) * 255).toInt(), 3, 6, 18); c.drawRect(0f, 0f, w, h, p) }
        postInvalidateDelayed(33)
    }

    private fun drawBackground(c: Canvas, t: Float, dt: Float) {
        val a = arena
        if (a != null) {
            val s = max(w / a.width, h / a.height)
            val bwid = a.width * s; val bhei = a.height * s
            rect.set((w - bwid) / 2, (h - bhei) / 2, (w + bwid) / 2, (h + bhei) / 2)
            c.drawBitmap(a, null, rect, bp)
        } else {
            fresh(); p.shader = LinearGradient(0f, 0f, 0f, h, 0xFF1A0A45.toInt(), 0xFF050B1E.toInt(), Shader.TileMode.CLAMP)
            c.drawRect(0f, 0f, w, h, p)
        }
        // پرتوهای نور متحرک
        val cols = intArrayOf(0xFF7C4DFF.toInt(), 0xFF00B0FF.toInt())
        for (k in 0..1) {
            val bx = w * (0.28f + 0.44f * k)
            val sway = sin(t * 0.6f + k * 1.7f) * w * 0.12f
            val path = Path()
            path.moveTo(bx - w * 0.02f, 0f); path.lineTo(bx + w * 0.02f, 0f)
            path.lineTo(bx + sway + w * 0.28f, h * 0.5f); path.lineTo(bx + sway - w * 0.28f, h * 0.5f); path.close()
            fresh(); p.xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD)
            p.shader = LinearGradient(0f, 0f, 0f, h * 0.5f, ca(cols[k], 0.16f), 0x00000000, Shader.TileMode.CLAMP)
            c.drawPath(path, p)
        }
        for (m in motes) {
            m.y -= m.sp * dt
            if (m.y < -h * 0.02f) m.y = h * 1.02f
            val a2 = 0.25f + 0.75f * abs(sin(t * 1.4f + m.ph))
            fresh(); p.xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD); p.color = ca(m.col, a2 * 0.7f)
            c.drawCircle(m.x + sin(t * 0.5f + m.ph) * w * 0.01f, m.y, m.r, p)
        }
    }

    private fun glowAround(c: Canvas, r: RectF, t: Float, col: Int, phase: Float, strength: Float) {
        val pulse = 0.5f + 0.5f * sin(t * 2.4f + phase)
        fresh(); p.style = Paint.Style.STROKE; p.xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD)
        val rad = w * 0.04f
        for (j in 3 downTo 1) {
            p.strokeWidth = j * w * 0.006f
            p.color = ca(col, (0.05f + 0.09f * pulse) * strength * 2f)
            c.drawRoundRect(r, rad, rad, p)
        }
    }

    private fun drawLogoFx(c: Canvas, t: Float) {
        val cx = rLogo.centerX(); val cy = rLogo.centerY()
        val pulse = 0.5f + 0.5f * sin(t * 2.2f)
        fresh(); p.xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD)
        p.shader = RadialGradient(cx, cy, rLogo.width() * 0.75f, ca(0xFF8A7CFF.toInt(), 0.20f + 0.15f * pulse), 0x008A7CFF, Shader.TileMode.CLAMP)
        c.drawCircle(cx, cy, rLogo.width() * 0.75f, p)
        for (i in 0 until 5) {
            val a = abs(sin(t * 2.1f + i * 1.3f))
            val x = cx + cos(i * 1.256f + t * 0.3f) * rLogo.width() * 0.42f
            val y = cy + sin(i * 1.256f + t * 0.3f) * rLogo.height() * 0.38f
            fresh(); p.xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD)
            p.style = Paint.Style.STROKE; p.strokeCap = Paint.Cap.ROUND; p.strokeWidth = w * 0.004f; p.color = ca(Color.WHITE, a)
            val l = w * 0.02f * a
            c.drawLine(x - l, y, x + l, y, p); c.drawLine(x, y - l, x, y + l, p)
        }
    }

    private fun drawTitle(c: Canvas, t: Float) {
        val s = "ضربه نهایی"
        val cx = rTitle.left + rTitle.width() * 0.501f
        val cy = rTitle.top + rTitle.height() * 0.629f + sin(t * 1.5f) * h * 0.002f
        var size = rTitle.height() * 0.40f
        tp.reset(); tp.isAntiAlias = true; tp.typeface = Typeface.DEFAULT_BOLD; tp.textAlign = Paint.Align.CENTER; tp.textSize = size
        val m = tp.measureText(s); val maxW = rTitle.width() * 0.60f
        if (m > maxW) size *= maxW / m
        tp.textSize = size
        tp.style = Paint.Style.FILL; tp.color = 0xFF1C1A6B.toInt()
        for (i in 6 downTo 1) c.drawText(s, cx, cy + size * 0.35f + i * h * 0.0012f, tp)
        tp.setShadowLayer(size * 0.3f, 0f, 0f, 0xFF7C4DFF.toInt())
        tp.style = Paint.Style.STROKE; tp.strokeWidth = size * 0.10f; tp.strokeJoin = Paint.Join.ROUND; tp.color = 0xFF0E1250.toInt()
        c.drawText(s, cx, cy + size * 0.35f, tp)
        tp.clearShadowLayer()
        tp.style = Paint.Style.FILL
        val sweep = rTitle.left + ((t * 0.45f) % 1.7f - 0.3f) * rTitle.width()
        tp.shader = LinearGradient(sweep - w * 0.15f, 0f, sweep + w * 0.15f, 0f,
            intArrayOf(0xFFB39DDB.toInt(), 0xFFFFFFFF.toInt(), 0xFF80D8FF.toInt(), 0xFFB39DDB.toInt()), floatArrayOf(0f, 0.45f, 0.6f, 1f), Shader.TileMode.CLAMP)
        c.drawText(s, cx, cy + size * 0.35f, tp)
        tp.shader = null
    }

    // ------------------------------------------------------------------ نوار بالا (لایه‌های زنده روی تصویر)
    private fun tx(f: Float) = rTop.left + rTop.width() * f
    private fun ty(f: Float) = rTop.top + rTop.height() * f

    private fun drawTopBar(c: Canvas, t: Float) {
        val bw = rTop.width(); val bh = rTop.height()
        // آواتار در دایره سمت چپ
        AvatarArt.draw(c, Profile.avatar(prefs), tx(0.125f), ty(0.498f), bw * 0.0485f, t)
        val info = Profile.info(prefs)
        // سطح در شش‌ضلعی
        val lx = tx(0.2288f); val ly = ty(0.498f); val lr = bw * 0.030f
        fresh(); p.shader = RadialGradient(lx, ly - lr * 0.4f, lr * 1.5f, 0xFF4FC3FF.toInt(), 0xFF5B2BD9.toInt(), Shader.TileMode.CLAMP)
        c.drawCircle(lx, ly, lr, p)
        fresh(); p.style = Paint.Style.STROKE; p.strokeWidth = lr * 0.14f; p.color = 0xFFFFD54F.toInt()
        c.drawCircle(lx, ly, lr, p)
        txt(c, fa(info.level.toString()), tx(0.2288f), ty(0.498f), bh * 0.20f, Color.WHITE)
        // نام و نوار تجربه در جای خالی بلند
        val sl = tx(0.250f); val sr = tx(0.510f)
        txt(c, Profile.name(prefs), (sl + sr) / 2, ty(0.40f), bh * 0.20f, Color.WHITE, Paint.Align.CENTER, (sr - sl) * 0.92f)
        val frac = (info.cur.toFloat() / info.need).coerceIn(0f, 1f)
        val by0 = ty(0.60f); val by1 = ty(0.68f)
        fresh(); p.color = 0x44FFFFFF; rect.set(sl, by0, sr, by1); c.drawRoundRect(rect, bh * 0.04f, bh * 0.04f, p)
        fresh(); p.shader = LinearGradient(sl, 0f, sr, 0f, 0xFF00E5FF.toInt(), 0xFF2979FF.toInt(), Shader.TileMode.CLAMP)
        rect.set(sl, by0, sl + max((sr - sl) * 0.05f, (sr - sl) * frac), by1); c.drawRoundRect(rect, bh * 0.04f, bh * 0.04f, p)
        // سکه
        txt(c, fa(Profile.wallet(prefs).toString()), tx(0.708f), ty(0.498f), bh * 0.24f, Color.WHITE, Paint.Align.CENTER, bw * 0.12f)
    }

    // ------------------------------------------------------------------ کارت‌ها
    private fun drawHub(c: Canvas, t: Float) {
        val icons = arrayOf("🏆", "📅", "🔔", "🎁")
        val labels = arrayOf("رتبه‌بندی", "رویدادها", "اعلان‌ها", "دعوت")
        for (i in 0..3) {
            val r = rHub[i]
            val cx = r.centerX(); val cy = r.centerY(); val rad = r.width() / 2
            fresh(); p.shader = RadialGradient(cx, cy - rad * 0.4f, rad * 1.5f, 0xFF25347A.toInt(), 0xFF080C26.toInt(), Shader.TileMode.CLAMP)
            c.drawCircle(cx, cy, rad, p)
            fresh(); p.style = Paint.Style.STROKE; p.strokeWidth = rad * 0.11f
            p.shader = LinearGradient(r.left, r.top, r.right, r.bottom, 0xFF40C4FF.toInt(), 0xFFB04CFF.toInt(), Shader.TileMode.CLAMP)
            c.drawCircle(cx, cy, rad, p)
            // وسط‌چینِ دقیق آیکون بر اساس اندازه‌ی واقعی آن
            tp.reset(); tp.isAntiAlias = true; tp.textSize = rad * 0.9f; tp.color = Color.WHITE; tp.textAlign = Paint.Align.CENTER
            val box = Rect(); tp.getTextBounds(icons[i], 0, icons[i].length, box)
            c.drawText(icons[i], cx, cy - box.exactCenterY(), tp)
            txt(c, labels[i], cx, r.bottom + rad * 0.45f, rad * 0.38f, Color.WHITE)
        }
        // نشان جام، زیر زنگوله
        val b = rHub[2]; val cy = b.bottom + b.width() * 0.85f
        fresh(); p.color = 0xCC080C26.toInt()
        rect.set(b.centerX() - b.width() * 0.6f, cy - b.width() * 0.22f, b.centerX() + b.width() * 0.6f, cy + b.width() * 0.22f)
        c.drawRoundRect(rect, rect.height() / 2, rect.height() / 2, p)
        txt(c, "🏆 ${fa(cups.toString())}", rect.centerX(), cy, rect.height() * 0.58f, 0xFFFFD54F.toInt())
        if (unread) { fresh(); p.color = 0xFFFF3D3D.toInt(); c.drawCircle(rHub[2].right - rHub[2].width() * 0.12f, rHub[2].top + rHub[2].width() * 0.12f, rHub[2].width() * 0.13f, p) }
    }

    private fun drawCards(c: Canvas, t: Float) {
        val defs = listOf(Triple(rCardR, cardR, "ربات"), Triple(rCardB, cardB, "بلوتوث"), Triple(rCardO, cardO, "آنلاین"))
        val cols = intArrayOf(0xFFFFA726.toInt(), 0xFFB388FF.toInt(), 0xFF29B6F6.toInt())
        for ((i, d) in defs.withIndex()) {
            val e = ease((t - 0.45f - i * 0.12f) / 0.55f)
            if (e <= 0f) continue
            val bob = sin(t * 1.6f + i * 1.3f) * h * 0.002f
            val key = when (i) { 0 -> "robot"; 1 -> "bt"; else -> "online" }
            val sc = if (pressed == key) 0.95f else 1f
            c.save()
            c.translate(0f, (1f - e) * h * 0.05f + bob)
            c.scale(sc, sc, d.first.centerX(), d.first.centerY())
            val b = d.second
            if (b != null) { bp.alpha = (255 * e).toInt(); c.drawBitmap(b, null, d.first, bp); bp.alpha = 255 }
            glowAround(c, d.first, t, cols[i], i * 1.1f, 0.8f)
            // برچسب روی جای خالی
            val r = d.first
            val px0 = r.left + r.width() * 0.15f; val px1 = r.left + r.width() * 0.84f
            val py0 = r.top + r.height() * (if (i == 2) 0.70f else 0.69f); val py1 = r.top + r.height() * (if (i == 2) 0.89f else 0.88f)
            tp.reset(); tp.isAntiAlias = true; tp.typeface = Typeface.DEFAULT_BOLD; tp.textAlign = Paint.Align.CENTER
            var size = (py1 - py0) * 0.46f
            tp.textSize = size
            val m = tp.measureText(d.third)
            if (m > (px1 - px0) * 0.86f) { size *= (px1 - px0) * 0.86f / m; tp.textSize = size }
            tp.setShadowLayer(size * 0.3f, 0f, 0f, cols[i])
            tp.color = Color.WHITE
            c.drawText(d.third, (px0 + px1) / 2, (py0 + py1) / 2 + size * 0.35f, tp)
            tp.clearShadowLayer()
            val count = onlineCount
            if (i == 2 && count != null) {
                val showCount = count >= 0
                // چراغ سبز روی چراغ قرمزِ تصویر کارت
                val dx = r.left + r.width() * 0.842f; val dy = r.top + r.height() * 0.102f
                fresh(); p.color = 0xFF00E676.toInt(); p.setShadowLayer(r.width() * 0.08f, 0f, 0f, 0xFF00E676.toInt())
                c.drawCircle(dx, dy, r.width() * 0.074f, p)
                if (showCount) {
                fresh(); p.color = 0xCC04102B.toInt()
                rect.set(r.centerX() - r.width() * 0.34f, r.top + r.height() * 0.58f, r.centerX() + r.width() * 0.34f, r.top + r.height() * 0.66f)
                c.drawRoundRect(rect, r.width() * 0.08f, r.width() * 0.08f, p)
                txt(c, "${fa(count.toString())} نفر آنلاین", r.centerX(), rect.centerY(), rect.height() * 0.62f, 0xFF69F0AE.toInt())
                }
            }
            c.restore()
        }
    }

    // ------------------------------------------------------------------ نوار پایین
    private fun drawNav(c: Canvas, t: Float) {
        // حلقه فعال روی «خانه»
        val cx = rNav.left + rNav.width() * 0.1897f; val cy = rNav.top + rNav.height() * 0.496f
        val r = rNav.width() * 0.052f
        val pulse = 0.5f + 0.5f * sin(t * 2.6f)
        fresh(); p.xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD); p.style = Paint.Style.STROKE
        p.strokeWidth = w * 0.006f; p.color = ca(0xFF40C4FF.toInt(), 0.35f + 0.5f * pulse)
        c.drawCircle(cx, cy, r + pulse * w * 0.006f, p)
        // درخشش روی سه آیکون دیگر هنگام لمس
        val labels = arrayOf("خانه", "فروشگاه", "دوستان", "پروفایل")
        val fx = floatArrayOf(0.1897f, 0.3954f, 0.6011f, 0.8068f)
        for (i in 0..3) txt(c, labels[i], rNav.left + rNav.width() * fx[i], rNav.bottom - rNav.height() * 0.07f, rNav.height() * 0.15f, if (i == 0) 0xFF80D8FF.toInt() else 0xAAB0BEC5.toInt())
    }

    // ------------------------------------------------------------------ لمس
    private fun hit(x: Float, y: Float): String? {
        for ((k, z) in zones) if (z.contains(x, y)) return k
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
            "profile", "nav3" -> cb.onProfile()
            "coins" -> cb.onCoins()
            "gear" -> cb.onSettings()
            "nav1" -> cb.onStore()
            "nav2" -> cb.onHub("friends")
            "online" -> cb.onOnline()
            "rank", "events", "news", "invite" -> cb.onHub(k)
            "bt" -> cb.onBluetooth()
            "robot" -> cb.onRobot(prefs.getInt("level", 1))
        }
    }
}
