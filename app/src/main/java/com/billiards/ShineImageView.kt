package com.billiards

import android.content.Context
import android.graphics.*
import android.widget.ImageView

/** تصویر کوچک با برق متحرک (برای کارت‌های فروشگاه) */
class ShineImageView(ctx: Context, private val seed: Float = 0f) : ImageView(ctx) {
    private val p = Paint()
    private val t0 = System.nanoTime()

    override fun onDraw(c: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val sc = c.saveLayer(0f, 0f, w, h, null)
        super.onDraw(c)
        val t = (System.nanoTime() - t0) / 1e9f
        val ph = ((t * 0.45f + seed) % 2.4f) - 0.7f
        val x = ph * w
        p.reset()
        p.shader = LinearGradient(x - w * 0.18f, 0f, x + w * 0.18f, h,
            intArrayOf(0x00FFFFFF, 0xAAFFFFFF.toInt(), 0x00FFFFFF), floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP)
        p.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP)
        c.drawRect(0f, 0f, w, h, p)
        c.restoreToCount(sc)
        postInvalidateDelayed(40)
    }
}
