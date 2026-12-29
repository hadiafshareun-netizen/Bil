package com.billiards

import android.app.Activity
import android.app.Dialog
import android.content.Context
import android.graphics.*
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.*
import java.util.concurrent.Executors

/**
 * رابط کاربری «شیشه‌ای» به سبک آیفون (iOS): پنل‌های نیمه‌شفاف با لبه‌ی روشن، دکمه‌های گرد،
 * کنترل بخش‌بندی‌شده (Segmented)، پنجره‌های شناور با تاری پس‌زمینه و پس‌زمینه‌ی نورانی.
 */
object Glass {
    private fun dp(c: Context, v: Int) = Ui.dp(c, v)

    const val BTN_GLASS = 0
    const val BTN_GREEN = 1
    const val BTN_GOLD = 2
    const val BTN_RED = 3
    const val BTN_BLUE = 4

    /** پس‌زمینه‌ی نورانی با سه لکه‌ی نور رنگی */
    class Backdrop : Drawable() {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG)
        override fun draw(cv: Canvas) {
            val w = bounds.width().toFloat()
            val h = bounds.height().toFloat()
            p.shader = LinearGradient(0f, 0f, w * 0.6f, h,
                intArrayOf(0xFF070D26.toInt(), 0xFF170F4A.toInt(), 0xFF082A48.toInt()), null, Shader.TileMode.CLAMP)
            cv.drawRect(0f, 0f, w, h, p)
            glow(cv, w * 0.12f, h * 0.10f, w * 0.75f, 0x667C4DFF)
            glow(cv, w * 0.98f, h * 0.45f, w * 0.85f, 0x5540C4FF)
            glow(cv, w * 0.15f, h * 0.90f, w * 0.85f, 0x55E040FB)
        }
        private fun glow(cv: Canvas, x: Float, y: Float, r: Float, col: Int) {
            p.shader = RadialGradient(x, y, r, col, col and 0x00FFFFFF, Shader.TileMode.CLAMP)
            cv.drawCircle(x, y, r, p)
        }
        override fun setAlpha(alpha: Int) { }
        override fun setColorFilter(cf: ColorFilter?) { }
        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = PixelFormat.OPAQUE
    }

    fun backdrop(): Drawable = Backdrop()

    /** شیشه‌ی براق: بازتاب نور بالا، لبه‌ی درخشان و جرقه‌های کوچک نور */
    class Shine(c: Context, o: GradientDrawable.Orientation, cols: IntArray, radius: Int) : GradientDrawable(o, cols) {
        private val u = c.resources.displayMetrics.density
        private val rad = radius * u
        private val p = Paint(Paint.ANTI_ALIAS_FLAG)

        init { cornerRadius = rad }

        override fun draw(cv: Canvas) {
            super.draw(cv)
            val r = RectF(bounds)
            r.inset(u, u)
            val round = minOf(rad, r.height() / 2f, r.width() / 2f)

            // بازتاب نور در نیمه‌ی بالا
            val g = RectF(r.left + round * 0.35f, r.top + 3 * u, r.right - round * 0.35f, r.top + minOf(r.height() * 0.45f, 44 * u))
            p.style = Paint.Style.FILL
            p.shader = LinearGradient(0f, g.top, 0f, g.bottom, 0x66FFFFFF, 0x08FFFFFF, Shader.TileMode.CLAMP)
            cv.drawRoundRect(g, g.height() / 2f, g.height() / 2f, p)

            // لبه‌ی شیشه با ته‌رنگ گرم در سمت چپ
            p.style = Paint.Style.STROKE
            p.strokeWidth = 1.5f * u
            p.shader = LinearGradient(r.left, r.top, r.right, r.bottom,
                intArrayOf(0xCCFFD9A0.toInt(), 0x55FFFFFF, 0x22FFFFFF, 0xCCFFFFFF.toInt()), null, Shader.TileMode.CLAMP)
            cv.drawRoundRect(r, round, round, p)

            spark(cv, r.left + r.width() * 0.33f, r.top)
            spark(cv, r.right - r.width() * 0.14f, r.bottom)
        }

        private fun spark(cv: Canvas, x: Float, y: Float) {
            p.style = Paint.Style.FILL
            p.shader = RadialGradient(x, y, 9 * u, 0xEEFFFFFF.toInt(), 0x00FFFFFF, Shader.TileMode.CLAMP)
            cv.drawOval(x - 9 * u, y - 2.5f * u, x + 9 * u, y + 2.5f * u, p)
        }
    }

    /** پنل شیشه‌ای: شیب سفید نیمه‌شفاف + لبه‌ی روشن */
    fun panel(c: Context, radius: Int = 26, border: Int = 0x66FFFFFF): GradientDrawable {
        val g = Shine(c, GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(0x3DFFFFFF, 0x12FFFFFF), radius)
        g.setStroke(dp(c, 1), border)
        return g
    }

    /** افکت فشردن دکمه (کمی کوچک شدن) */
    fun press(v: View) {
        v.setOnTouchListener { x, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> x.animate().scaleX(0.96f).scaleY(0.96f).setDuration(80).start()
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> x.animate().scaleX(1f).scaleY(1f).setDuration(140).start()
            }
            false
        }
    }

    fun setKind(t: TextView, kind: Int) {
        val c = t.context
        val cols = when (kind) {
            BTN_GREEN -> intArrayOf(0xFF38E889.toInt(), 0xFF0E9B52.toInt())
            BTN_GOLD -> intArrayOf(0xFFFFD54F.toInt(), 0xFFFF8F00.toInt())
            BTN_RED -> intArrayOf(0xFFFF6B6B.toInt(), 0xFFB71C1C.toInt())
            BTN_BLUE -> intArrayOf(0xFF4FC3F7.toInt(), 0xFF3D5AFE.toInt())
            else -> intArrayOf(0x40FFFFFF, 0x16FFFFFF)
        }
        val g = Shine(c, GradientDrawable.Orientation.TOP_BOTTOM, cols, 22)
        g.setStroke(dp(c, 1), if (kind == BTN_GLASS) 0x66FFFFFF else 0x66FFFFFF)
        t.background = g
    }

    fun button(c: Context, text: String, kind: Int = BTN_GLASS, size: Float = 16f): TextView {
        val t = TextView(c)
        t.text = text
        t.textSize = size
        t.setTextColor(Color.WHITE)
        t.typeface = Typeface.DEFAULT_BOLD
        t.gravity = Gravity.CENTER
        t.setPadding(dp(c, 18), dp(c, 12), dp(c, 18), dp(c, 12))
        setKind(t, kind)
        press(t)
        return t
    }

    fun title(c: Context, text: String, size: Float = 13f): TextView {
        val t = TextView(c)
        t.text = text
        t.textSize = size
        t.setTextColor(0xFF9FB6E0.toInt())
        t.typeface = Typeface.DEFAULT_BOLD
        t.setPadding(dp(c, 4), dp(c, 14), dp(c, 4), dp(c, 6))
        return t
    }

    /** کنترل بخش‌بندی‌شده‌ی iOS */
    fun segmented(c: Context, options: List<String>, sel: Int, onSel: (Int) -> Unit): LinearLayout {
        val row = LinearLayout(c)
        row.orientation = LinearLayout.HORIZONTAL
        row.layoutDirection = View.LAYOUT_DIRECTION_RTL
        val track = GradientDrawable()
        track.cornerRadius = dp(c, 16).toFloat()
        track.setColor(0x33000000)
        track.setStroke(dp(c, 1), 0x33FFFFFF)
        row.background = track
        row.setPadding(dp(c, 3), dp(c, 3), dp(c, 3), dp(c, 3))
        val items = ArrayList<TextView>()
        fun paint(i: Int) {
            for ((j, t) in items.withIndex()) {
                if (j == i) {
                    val g = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(0xFF5AD1FF.toInt(), 0xFF3D7BFF.toInt()))
                    g.cornerRadius = dp(c, 13).toFloat()
                    t.background = g
                    t.setTextColor(Color.WHITE)
                } else {
                    t.background = null
                    t.setTextColor(0xFFB8C4E0.toInt())
                }
            }
        }
        for ((i, o) in options.withIndex()) {
            val t = TextView(c)
            t.text = o
            t.gravity = Gravity.CENTER
            t.textSize = 14f
            t.typeface = Typeface.DEFAULT_BOLD
            t.setPadding(dp(c, 6), dp(c, 10), dp(c, 6), dp(c, 10))
            t.setOnClickListener { paint(i); onSel(i); Sfx.play(Sfx.UI, 0.6f, 1f) }
            items.add(t)
            row.addView(t, LinearLayout.LayoutParams(0, -2, 1f))
        }
        paint(sel)
        return row
    }

    /** نوار پیشرفت شیشه‌ای */
    class Bar(ctx: Context, var frac: Float) : View(ctx) {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG)
        private val r = RectF()
        override fun onDraw(c: Canvas) {
            val w = width.toFloat(); val h = height.toFloat()
            val rad = h / 2f
            p.shader = null
            p.color = 0x33000000
            r.set(0f, 0f, w, h); c.drawRoundRect(r, rad, rad, p)
            val fw = (w * frac.coerceIn(0f, 1f)).coerceAtLeast(if (frac > 0f) h else 0f)
            if (fw > 0f) {
                p.shader = LinearGradient(0f, 0f, fw, 0f, intArrayOf(0xFF40C4FF.toInt(), 0xFF7C4DFF.toInt(), 0xFFE040FB.toInt()), null, Shader.TileMode.CLAMP)
                r.set(0f, 0f, fw, h); c.drawRoundRect(r, rad, rad, p)
                p.shader = LinearGradient(0f, 0f, 0f, h, 0x66FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP)
                r.set(h * 0.2f, h * 0.1f, fw - h * 0.2f, h * 0.5f); c.drawRoundRect(r, rad, rad, p)
                p.shader = null
            }
            p.style = Paint.Style.STROKE; p.strokeWidth = 2f; p.color = 0x44FFFFFF
            r.set(1f, 1f, w - 1f, h - 1f); c.drawRoundRect(r, rad, rad, p)
            p.style = Paint.Style.FILL
        }
    }

    private class CappedLinear(c: Context, val maxH: Int) : LinearLayout(c) {
        override fun onMeasure(w: Int, h: Int) {
            super.onMeasure(w, MeasureSpec.makeMeasureSpec(maxH, MeasureSpec.AT_MOST))
        }
    }

    /** پنجره‌ی شناور شیشه‌ای (جایگزین AlertDialog) با تاری پس‌زمینه */
    fun sheet(act: Activity, titleText: String, content: View, okText: String?, onOk: (() -> Unit)?, cancelText: String? = "لغو"): Dialog {
        val dlg = Dialog(act, android.R.style.Theme_Translucent_NoTitleBar)
        val root = FrameLayout(act)
        root.setBackgroundColor(0x99050818.toInt())
        root.setOnClickListener { dlg.dismiss() }
        val maxH = (act.resources.displayMetrics.heightPixels * 0.88f).toInt()
        val box = CappedLinear(act, maxH)
        box.orientation = LinearLayout.VERTICAL
        box.layoutDirection = View.LAYOUT_DIRECTION_RTL
        val bg = Shine(act, GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(0xEE1E2A5C.toInt(), 0xEE0B1030.toInt()), 30)
        bg.setStroke(dp(act, 1), 0x77FFFFFF)
        box.background = bg
        box.setPadding(dp(act, 18), dp(act, 18), dp(act, 18), dp(act, 14))
        box.isClickable = true

        val tt = TextView(act)
        tt.text = titleText
        tt.textSize = 21f
        tt.setTextColor(Color.WHITE)
        tt.typeface = Typeface.DEFAULT_BOLD
        tt.gravity = Gravity.CENTER
        tt.setPadding(0, 0, 0, dp(act, 6))
        box.addView(tt, LinearLayout.LayoutParams(-1, -2))

        val sc = ScrollView(act)
        sc.isVerticalScrollBarEnabled = false
        sc.addView(content)
        box.addView(sc, LinearLayout.LayoutParams(-1, 0, 1f))

        val row = LinearLayout(act)
        row.orientation = LinearLayout.HORIZONTAL
        row.layoutDirection = View.LAYOUT_DIRECTION_RTL
        if (okText != null) {
            val ok = button(act, okText, BTN_BLUE, 16f)
            ok.setOnClickListener { dlg.dismiss(); onOk?.invoke() }
            row.addView(ok, LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(dp(act, 4), 0, dp(act, 4), 0) })
        }
        if (cancelText != null) {
            val cn = button(act, cancelText, BTN_GLASS, 16f)
            cn.setOnClickListener { dlg.dismiss() }
            row.addView(cn, LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(dp(act, 4), 0, dp(act, 4), 0) })
        }
        box.addView(row, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(act, 12) })

        root.addView(box, FrameLayout.LayoutParams(-1, -2, Gravity.CENTER).apply {
            setMargins(dp(act, 14), dp(act, 20), dp(act, 14), dp(act, 20))
        })
        dlg.setContentView(root)
        dlg.setOnShowListener {
            box.alpha = 0f; box.scaleX = 0.92f; box.scaleY = 0.92f
            box.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(200).start()
        }
        try {
            val w = dlg.window
            if (w != null) {
                w.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT)
                w.addFlags(WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or WindowManager.LayoutParams.FLAG_FULLSCREEN)
                if (Build.VERSION.SDK_INT >= 31) {
                    w.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                    val lp = w.attributes
                    lp.blurBehindRadius = 40
                    w.attributes = lp
                }
            }
        } catch (e: Throwable) { }
        dlg.show()
        return dlg
    }
}

/** تصویر کوچک میز و چوب (با حافظه نهان) برای فروشگاه و انتخاب‌گرها */
object Thumbs {
    private val cache = HashMap<String, Bitmap>()
    private val exec = Executors.newFixedThreadPool(2)

    fun make(ctx: Context, kind: String, id: String, big: Boolean): Bitmap {
        val key = "$kind$id$big"
        synchronized(cache) { cache[key]?.let { return it } }
        val b: Bitmap = if (kind == "tab") {
            TableArt.render(ctx, TableArt.styleOf(id), if (big) 0.36f else 0.17f)
        } else {
            val cue = CueArt.render(ctx, CueArt.styleOf(id))
            val w = if (big) 1200 else 560
            val hh = if (big) 420 else 200
            val out = Bitmap.createBitmap(w, hh, Bitmap.Config.ARGB_8888)
            val cv = Canvas(out)
            val pp = Paint(Paint.ANTI_ALIAS_FLAG)
            pp.isFilterBitmap = true
            cv.translate(w / 2f, hh / 2f)
            cv.rotate(if (big) -14f else -16f)
            val len = w * (if (big) 0.97f else 0.96f)
            val th = len * 0.075f
            cv.drawBitmap(cue, null, RectF(-len / 2, -th / 2, len / 2, th / 2), pp)
            out
        }
        synchronized(cache) { cache[key] = b }
        return b
    }

    fun load(iv: ImageView, kind: String, id: String, big: Boolean) {
        val ctx = iv.context.applicationContext
        exec.execute {
            try {
                val b = make(ctx, kind, id, big)
                iv.post { iv.setImageBitmap(b) }
            } catch (e: Throwable) { }
        }
    }

    fun run(r: Runnable) { exec.execute(r) }
}
