package com.billiards

import android.content.Context
import android.graphics.*
import android.view.View
import kotlin.math.*

/**
 * پیش‌نمایش زنده‌ی میز یا چوب قبل از خرید: میز واقعی با چیدمان توپ‌ها، چوب در حال نشانه‌گیری،
 * نوار درخشان شیشه‌ای و شناور شدن آرام. میز و چوب فعلی بازیکن برای مقایسه استفاده می‌شود.
 */
class PreviewView(ctx: Context, private val table: TableArt.Style, private val cue: CueArt.Style) : View(ctx) {
    private var tbl: Bitmap? = null
    private var cueBmp: Bitmap? = null
    private var balls: Array<Bitmap>? = null
    private val t0 = System.nanoTime()
    private val bp = Paint(Paint.ANTI_ALIAS_FLAG).apply { isFilterBitmap = true }
    private val sh = Paint(Paint.ANTI_ALIAS_FLAG)
    private val shine = Paint(Paint.ANTI_ALIAS_FLAG)
    private val mx = Matrix()
    private var shineShader: LinearGradient? = null
    private var started = false
    private val rf = RectF()

    private val rackOrder = intArrayOf(1, 9, 2, 10, 8, 3, 11, 4, 12, 5, 13, 6, 14, 7, 15)

    override fun onMeasure(wSpec: Int, hSpec: Int) {
        val w = MeasureSpec.getSize(wSpec)
        val h = (w * (T.H + 2 * TableArt.PAD) / (T.W + 2 * TableArt.PAD)).toInt()
        setMeasuredDimension(w, h)
    }

    override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) {
        if (started || w < 10) return
        started = true
        val app = context.applicationContext
        val scale = w / (T.W + 2 * TableArt.PAD)
        shineShader = LinearGradient(0f, 0f, w * 0.35f, 0f,
            intArrayOf(0x00FFFFFF, 0x55FFFFFF, 0x00FFFFFF), null, Shader.TileMode.CLAMP)
        shine.shader = shineShader
        shine.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP)
        Thumbs.run(Runnable {
            try {
                val tb = TableArt.render(app, table, scale)
                val cb = CueArt.render(app, cue)
                val br = BallRenderer(64)
                val rot = floatArrayOf(1f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 1f)
                val arr = Array(16) { id -> val b = br.newBitmap(); br.render(id, rot, b); b }
                post { tbl = tb; cueBmp = cb; balls = arr; invalidate() }
            } catch (e: Throwable) { }
        })
    }

    override fun onDraw(c: Canvas) {
        val tb = tbl
        val bl = balls
        postInvalidateOnAnimation()
        if (tb == null || bl == null) return
        val t = (System.nanoTime() - t0) / 1e9f
        val w = width.toFloat(); val h = height.toFloat()
        val sc = w / (T.W + 2 * TableArt.PAD)
        c.save()
        c.translate(0f, sin(t * 1.3f) * 3f)

        // میز + نوار درخشان که روی آن می‌گذرد
        c.saveLayer(0f, 0f, w, h, null)
        c.drawBitmap(tb, 0f, 0f, bp)
        val phase = ((t * 0.35f) % 1.6f) - 0.3f
        mx.setTranslate(phase * w, 0f)
        shineShader?.setLocalMatrix(mx)
        c.drawRect(0f, 0f, w, h, shine)
        c.restore()

        c.translate(TableArt.PAD * sc, TableArt.PAD * sc)
        c.scale(sc, sc)
        val R = T.R

        fun ball(id: Int, x: Float, y: Float) {
            sh.color = 0x55000000
            rf.set(x - R + 6f, y - R + 12f, x + R + 10f, y + R + 10f)
            c.drawOval(rf, sh)
            rf.set(x - R, y - R, x + R, y + R)
            c.drawBitmap(bl[id], null, rf, bp)
        }

        // چیدمان مثلثی توپ‌ها
        val apexX = T.W * 0.70f; val apexY = T.H / 2f
        var n = 0
        for (row in 0..4) {
            for (j in 0..row) {
                val x = apexX + row * (R * 1.732f + 0.6f)
                val y = apexY + (j - row / 2f) * (2 * R + 0.8f)
                ball(rackOrder[n++], x, y)
            }
        }
        val cx = T.W * 0.25f; val cy = T.H / 2f
        ball(0, cx, cy)

        // چوب در حال نشانه‌گیری (حرکت رفت و برگشتی)
        val cb = cueBmp
        if (cb != null) {
            val pull = 50f + 90f * (0.5f + 0.5f * sin(t * 2.0f))
            val tipX = cx - R - 14f - pull
            c.save()
            c.translate(tipX, cy)
            c.rotate(180f + 1.2f * sin(t * 0.7f))
            sh.color = 0x33000000
            rf.set(0f, -14f + 10f, CueArt.L.toFloat(), 14f + 10f)
            c.drawRect(rf, sh)
            rf.set(0f, -32f, CueArt.L.toFloat(), 32f)
            c.drawBitmap(cb, null, rf, bp)
            c.restore()
        }
        c.restore()
    }
}
