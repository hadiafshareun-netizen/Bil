package com.billiards

import android.content.Context
import android.graphics.*
import android.view.View
import kotlin.math.*

/** سرتیتر تزئینی صفحه‌ها با قاب تاجدار (تصویر ui_title) و عنوان وسط آن. */
class HeaderView(ctx: Context, private val title: String) : View(ctx) {
    private val frame: Bitmap? = Assets.get(ctx, "title")
    private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { isFilterBitmap = true }
    private val tp = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()
    private val t0 = System.nanoTime()

    override fun onMeasure(wSpec: Int, hSpec: Int) {
        val w = MeasureSpec.getSize(wSpec)
        val f = frame
        val h = if (f != null) (w * f.height / f.width.toFloat()).toInt() else Ui.dp(context, 80)
        setMeasuredDimension(w, h)
    }

    override fun onDraw(c: Canvas) {
        val w = width.toFloat(); val h = height.toFloat()
        val t = (System.nanoTime() - t0) / 1e9f
        val f = frame
        if (f != null) { rect.set(0f, 0f, w, h); c.drawBitmap(f, null, rect, p) }
        val cx = w * 0.501f; val cy = h * 0.629f
        var size = h * 0.30f
        tp.reset(); tp.isAntiAlias = true; tp.typeface = Typeface.DEFAULT_BOLD; tp.textAlign = Paint.Align.CENTER; tp.textSize = size
        val m = tp.measureText(title)
        val maxW = w * 0.62f
        if (m > maxW) { size = size * maxW / m; tp.textSize = size }
        tp.color = 0xFF1C1A6B.toInt()
        for (i in 5 downTo 1) c.drawText(title, cx, cy + size * 0.35f + i * h * 0.006f, tp)
        tp.setShadowLayer(size * 0.35f, 0f, 0f, 0xFF7C4DFF.toInt())
        tp.color = 0xFFFFFFFF.toInt()
        c.drawText(title, cx, cy + size * 0.35f, tp)
        tp.clearShadowLayer()
        val sw = ((t * 0.5f) % 1.8f - 0.4f) * w
        tp.shader = LinearGradient(sw - w * 0.12f, 0f, sw + w * 0.12f, 0f, intArrayOf(0xFFB39DDB.toInt(), 0xFFFFFFFF.toInt(), 0xFF80D8FF.toInt()), floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP)
        c.drawText(title, cx, cy + size * 0.35f, tp)
        tp.shader = null
        postInvalidateDelayed(40)
    }
}
