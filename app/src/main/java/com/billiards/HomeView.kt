package com.billiards

import android.content.Context
import android.content.SharedPreferences
import android.graphics.*
import android.view.MotionEvent
import android.view.View
import kotlin.math.*

/**
 * صفحه اصلی: خود تصویر طراحی‌شده (home_bg.jpg) بدون هیچ تغییری نمایش داده می‌شود
 * و روی آن فقط لمس‌ها و افکت‌های زنده (درخشش، ذره، موج نور) اضافه شده است.
 */
class HomeView(ctx: Context, private val prefs: SharedPreferences, private val cb: HomeView.Callbacks) : View(ctx) {

    interface Callbacks {
        fun onRobot(level: Int)
        fun onBluetooth()
        fun onSoon(what: String)
        fun onProfile()
    }

    private val bmp: Bitmap = BitmapFactory.decodeResource(resources, R.drawable.home_bg)
    private val IW = 940f
    private val IH = 1672f

    private var w = 0f
    private var h = 0f
    private var s = 1f
    private var ox = 0f
    private var oy = 0f
    private var fillCol = 0xFF14083A.toInt()

    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Typeface.DEFAULT_BOLD; textAlign = Paint.Align.CENTER }
    private val src = Rect()
    private val dst = RectF()
    private val path = Path()
    private val t0 = System.nanoTime()
    private var lastT = 0f
    private var pressed: String? = null
    private var level = prefs.getInt("level", 1)

    // ناحیه‌های لمسی (مختصات خود تصویر ۹۴۰×۱۶۷۲)
    private val zones = linkedMapOf(
        "profile" to RectF(35f, 28f, 530f, 122f),
        "coins" to RectF(626f, 38f, 912f, 108f),
        "daily" to RectF(640f, 384f, 912f, 480f),
        "online" to RectF(32f, 878f, 318f, 1168f),
        "bt" to RectF(332f, 878f, 612f, 1168f),
        "robot" to RectF(628f, 878f, 910f, 1168f),
        "lvl1" to RectF(427f, 1219f, 573f, 1265f),
        "lvl2" to RectF(582f, 1219f, 726f, 1265f),
        "lvl3" to RectF(737f, 1219f, 884f, 1265f),
        "weekly" to RectF(32f, 1312f, 908f, 1492f),
        "nav0" to RectF(0f, 1520f, 235f, 1672f),
        "nav1" to RectF(235f, 1520f, 470f, 1672f),
        "nav2" to RectF(470f, 1520f, 705f, 1672f),
        "nav3" to RectF(705f, 1520f, 940f, 1672f)
    )

    private class Mote(val x: Float, var y: Float, val r: Float, val sp: Float, val ph: Float, val col: Int)
    private val motes = ArrayList<Mote>()

    private fun ca(col: Int, f: Float): Int {
        val a = ((col ushr 24) * f).toInt().coerceIn(0, 255)
        return (col and 0x00FFFFFF) or (a shl 24)
    }

    override fun onSizeChanged(nw: Int, nh: Int, ow: Int, oh: Int) {
        w = nw.toFloat(); h = nh.toFloat()
        s = min(w / IW, h / IH)
        ox = (w - IW * s) / 2f
        oy = h - IH * s            // تصویر به پایین می‌چسبد؛ بالا با پس‌زمینه زنده پر می‌شود
        try {
            val strip = Bitmap.createBitmap(bmp, 0, 0, bmp.width, 6)
            fillCol = Bitmap.createScaledBitmap(strip, 1, 1, true).getPixel(0, 0) or 0xFF000000.toInt()
        } catch (e: Exception) { }
        motes.clear()
        val r = java.util.Random(11)
        for (i in 0 until 70) {
            motes.add(Mote(r.nextFloat() * w, r.nextFloat() * h, w * (0.002f + r.nextFloat() * 0.004f),
                h * (0.01f + r.nextFloat() * 0.035f), r.nextFloat() * 6.28f,
                if (r.nextBoolean()) 0xFF80D8FF.toInt() else 0xFFE1BEE7.toInt()))
        }
    }

    private fun zr(key: String): RectF {
        val z = zones[key]!!
        return RectF(ox + z.left * s, oy + z.top * s, ox + z.right * s, oy + z.bottom * s)
    }

    private fun fresh() { p.reset(); p.isAntiAlias = true }

    override fun onDraw(c: Canvas) {
        if (w == 0f) return
        val t = (System.nanoTime() - t0) / 1e9f
        val dt = (t - lastT).coerceIn(0f, 0.05f)
        lastT = t

        // ۱) پس‌زمینه زنده برای فضای خالی (بالا / کنار) 
        fresh()
        p.shader = LinearGradient(0f, 0f, 0f, h, intArrayOf(0xFF050818.toInt(), fillCol, fillCol),
            floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, w, h, p)
        val cols = intArrayOf(0xFF7C4DFF.toInt(), 0xFF00B0FF.toInt(), 0xFFE040FB.toInt())
        for (k in 0..2) {
            val cx = w * (0.5f + 0.4f * sin(t * 0.3f + k * 2.1f))
            val cy = max(oy, h * 0.12f) * (0.35f + 0.25f * k)
            fresh()
            p.shader = RadialGradient(cx, cy + 1f, w * 0.7f, ca(cols[k], 0.28f), ca(cols[k], 0f), Shader.TileMode.CLAMP)
            c.drawRect(0f, 0f, w, max(oy + 40f, 1f), p)
        }

        // ۲) خود تصویر (بدون تغییر)
        src.set(0, 0, bmp.width, bmp.height)
        dst.set(ox, oy, ox + IW * s, oy + IH * s)
        fresh(); p.isFilterBitmap = true
        c.drawBitmap(bmp, src, dst, p)

        // محو شدن نرم لبه بالای تصویر در پس‌زمینه
        if (oy > 1f) {
            fresh()
            p.shader = LinearGradient(0f, oy - 2f, 0f, oy + h * 0.045f, fillCol, ca(fillCol, 0f), Shader.TileMode.CLAMP)
            c.drawRect(ox, oy - 2f, ox + IW * s, oy + h * 0.045f, p)
        }

        // ۳) افکت‌های زنده روی تصویر
        // موج نور روی عنوان
        val tz = RectF(ox + 180f * s, oy + 160f * s, ox + 760f * s, oy + 285f * s)
        val sweep = ((t * 0.4f) % 1.8f - 0.4f)
        val sx = tz.left + sweep * tz.width()
        fresh()
        p.xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD)
        p.shader = LinearGradient(sx - tz.width() * 0.12f, tz.top, sx + tz.width() * 0.12f, tz.bottom,
            intArrayOf(0x00FFFFFF, 0x66FFFFFF, 0x00FFFFFF), floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP)
        c.save(); c.clipRect(tz); c.drawRect(tz, p); c.restore()

        // درخشش ضرباندار دور کارت‌ها
        val glowCols = mapOf("online" to 0xFF29B6F6.toInt(), "bt" to 0xFFB388FF.toInt(), "robot" to 0xFFFFA726.toInt())
        var i = 0
        for ((k, col) in glowCols) {
            val r = zr(k)
            val pulse = 0.5f + 0.5f * sin(t * 2.6f + i * 1.4f)
            fresh(); p.style = Paint.Style.STROKE; p.xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD)
            for (j in 3 downTo 1) {
                p.strokeWidth = j * s * 5f
                p.color = ca(col, 0.07f + 0.10f * pulse)
                c.drawRoundRect(r, s * 48f, s * 48f, p)
            }
            i++
        }
        // نبض جیب (توپ ۸)
        val px = ox + 440f * s
        val py = oy + 722f * s
        val pk = 0.5f + 0.5f * sin(t * 3f)
        fresh(); p.xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD)
        p.shader = RadialGradient(px, py, s * 120f, ca(0xFF00E5FF.toInt(), 0.18f * pk), 0x0000E5FF, Shader.TileMode.CLAMP)
        c.drawCircle(px, py, s * 120f, p)
        // ستاره‌های تاج
        val tw = abs(sin(t * 2.3f))
        for ((idx, pt) in listOf(Pair(470f, 292f), Pair(395f, 345f), Pair(548f, 350f)).withIndex()) {
            val a = abs(sin(t * 2.3f + idx * 1.7f))
            val x = ox + pt.first * s
            val y = oy + pt.second * s
            fresh(); p.style = Paint.Style.STROKE; p.strokeCap = Paint.Cap.ROUND
            p.strokeWidth = s * 3f; p.color = ca(Color.WHITE, a)
            val l = s * 16f * a
            c.drawLine(x - l, y, x + l, y, p); c.drawLine(x, y - l, x, y + l, p)
        }
        // ذره‌های شناور (روی کل صفحه)
        for (m in motes) {
            m.y -= m.sp * dt
            if (m.y < -10f) m.y = h + 10f
            val a = 0.2f + 0.8f * abs(sin(t * 1.4f + m.ph))
            fresh(); p.xfermode = PorterDuffXfermode(PorterDuff.Mode.ADD)
            p.color = ca(m.col, a * 0.7f)
            c.drawCircle(m.x + sin(t * 0.5f + m.ph) * w * 0.012f, m.y, m.r, p)
        }

        // ۴) نشان سختی انتخاب‌شده ربات (فقط اگر پیش‌فرض نباشد روی تصویر می‌نشیند)
        if (level != 1) drawLevelOverlay(c)

        // ۵) بازخورد لمس
        pressed?.let { k ->
            val r = zr(k)
            fresh(); p.color = 0x33FFFFFF
            val rad = if (k.startsWith("lvl")) r.height() / 2 else s * 40f
            c.drawRoundRect(r, rad, rad, p)
        }

        // نسخه
        fresh()
        tp.reset(); tp.isAntiAlias = true; tp.typeface = Typeface.DEFAULT_BOLD
        tp.textAlign = Paint.Align.CENTER; tp.textSize = w * 0.03f; tp.color = 0x88FFFFFF.toInt()
        if (oy > h * 0.04f) c.drawText("نسخه " + Ui.version(context), w / 2, oy * 0.5f, tp)

        postInvalidateOnAnimation()
    }

    /** تکرار ظاهر چیپ‌های تصویر (سبز = انتخاب‌شده، خاکستری = بقیه) برای سطح‌های ۲ و ۳. */
    private fun drawLevelOverlay(c: Canvas) {
        val names = arrayOf("آسان", "متوسط", "حرفه‌ای")
        val stars = arrayOf("★", "★★", "★★★")
        for (i in 1..3) {
            val r = zr("lvl$i")
            val sel = level == i
            val rad = r.height() / 2
            fresh()
            if (sel) p.shader = LinearGradient(r.left, 0f, r.right, 0f, 0xFF009B86.toInt(), 0xFF02B396.toInt(), Shader.TileMode.CLAMP)
            else p.color = 0xFF2A3C5E.toInt()
            c.drawRoundRect(r, rad, rad, p)
            tp.reset(); tp.isAntiAlias = true; tp.typeface = Typeface.DEFAULT_BOLD
            tp.textAlign = Paint.Align.CENTER
            tp.textSize = r.height() * 0.42f
            tp.color = if (sel) Color.WHITE else 0xFFB8C4D8.toInt()
            c.drawText(names[i - 1] + " " + stars[i - 1], r.centerX(), r.centerY() + tp.textSize * 0.35f, tp)
        }
    }

    // ---------- لمس ----------
    private fun hit(x: Float, y: Float): String? {
        val ix = (x - ox) / s
        val iy = (y - oy) / s
        for ((k, z) in zones) if (z.contains(ix, iy)) return k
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
            "daily" -> cb.onSoon("مسابقه روز")
            "weekly" -> cb.onSoon("مسابقات هفتگی")
            "online" -> cb.onSoon("بازی آنلاین")
            "bt" -> cb.onBluetooth()
            "robot" -> cb.onRobot(level)
            "lvl1" -> setLevel(1)
            "lvl2" -> setLevel(2)
            "lvl3" -> setLevel(3)
            "nav1" -> cb.onSoon("رقابت")
            "nav2" -> cb.onSoon("دوستان")
        }
    }

    private fun setLevel(l: Int) {
        level = l
        prefs.edit().putInt("level", l).apply()
    }
}
