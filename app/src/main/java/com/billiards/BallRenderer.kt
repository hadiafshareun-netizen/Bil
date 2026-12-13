package com.billiards

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import kotlin.math.*

/**
 * رندر نرم‌افزاری سه‌بعدی توپ بیلیارد: کره واقعی با بافت (رنگ، نوار، دایره شماره)،
 * نورپردازی (پخش + براقیت + لبه تاریک) و چرخش واقعی بر اساس ماتریس جهت‌گیری.
 */
class BallRenderer(val S: Int) {
    private val n = S * S
    private val nx = FloatArray(n)
    private val ny = FloatArray(n)
    private val nz = FloatArray(n)
    private val lit = FloatArray(n)
    private val spec = FloatArray(n)
    private val alpha = IntArray(n)
    private val out = IntArray(n)
    private val G = 44
    private val glyph = Array(16) { ByteArray(G * G) }

    companion object {
        val COLORS = intArrayOf(
            0xFFF4F4EE.toInt(), 0xFFFFC107.toInt(), 0xFF1E56D6.toInt(), 0xFFE53935.toInt(),
            0xFF6A1B9A.toInt(), 0xFFFF6F00.toInt(), 0xFF1B8E3E.toInt(), 0xFF8B1A1A.toInt(), 0xFF141414.toInt()
        )
        fun colorOf(id: Int) = COLORS[if (id > 8) id - 8 else id]
    }

    init {
        val c = (S - 1) / 2f
        val rad = S / 2f - 0.5f
        var lx = -0.42f; var ly = 0.55f; var lz = 0.72f
        val ll = sqrt(lx * lx + ly * ly + lz * lz); lx /= ll; ly /= ll; lz /= ll
        var hx = lx; var hy = ly; var hz = lz + 1f
        val hl = sqrt(hx * hx + hy * hy + hz * hz); hx /= hl; hy /= hl; hz /= hl
        for (j in 0 until S) for (i in 0 until S) {
            val idx = j * S + i
            val dx = (i - c) / rad
            val dy = -(j - c) / rad
            val d2 = dx * dx + dy * dy
            if (d2 > 1.12f) { alpha[idx] = 0; continue }
            val dd = sqrt(d2)
            val z = if (d2 >= 1f) 0f else sqrt(1f - d2)
            val ddn = if (dd > 1f) 1f / dd else 1f
            val ex = dx * ddn; val ey = dy * ddn
            nx[idx] = if (d2 >= 1f) ex else dx
            ny[idx] = if (d2 >= 1f) ey else dy
            nz[idx] = z
            val dif = max(0f, nx[idx] * lx + ny[idx] * ly + z * lz)
            val fill = max(0f, -nx[idx] * 0.3f - ny[idx] * 0.4f + z * 0.5f)
            var l = 0.26f + 0.80f * dif + 0.14f * fill
            l *= (0.58f + 0.42f * z.pow(0.55f))
            lit[idx] = l
            val nh = max(0f, nx[idx] * hx + ny[idx] * hy + z * hz)
            spec[idx] = nh.pow(80f) * 0.95f + nh.pow(14f) * 0.10f
            val edge = (1f - dd) * rad
            alpha[idx] = (edge * 1.4f + 0.5f).coerceIn(0f, 1f).times(255f).toInt()
        }
        val bmp = Bitmap.createBitmap(G, G, Bitmap.Config.ARGB_8888)
        val cv = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.typeface = Typeface.DEFAULT_BOLD
        p.color = Color.BLACK
        p.textAlign = Paint.Align.CENTER
        val px = IntArray(G * G)
        for (id in 1..15) {
            bmp.eraseColor(0)
            p.textSize = if (id >= 10) G * 0.66f else G * 0.82f
            cv.drawText(id.toString(), G / 2f, G / 2f + p.textSize * 0.35f, p)
            bmp.getPixels(px, 0, G, 0, 0, G, G)
            val g = glyph[id]
            for (k in px.indices) g[k] = ((px[k] ushr 24) and 0xFF).toByte()
            if (id == 6 || id == 9) {   // خط زیر ۶ و ۹
                for (k in (G - 6) until (G - 4)) for (q in (G * 0.30f).toInt() until (G * 0.70f).toInt()) g[k * G + q] = 0xFF.toByte()
            }
        }
        bmp.recycle()
    }

    private fun glyphAt(id: Int, u: Float, v: Float): Float {
        val gx = ((u * 0.5f + 0.5f) * (G - 1)).toInt()
        val gy = ((0.5f - v * 0.5f) * (G - 1)).toInt()
        if (gx < 0 || gy < 0 || gx >= G || gy >= G) return 0f
        return ((glyph[id][gy * G + gx].toInt() and 0xFF) / 255f)
    }

    /** رندر توپ id با ماتریس جهت‌گیری rot (۳×۳ سطری: بدنه→جهان) داخل bmp (اندازه S×S) */
    fun render(id: Int, rot: FloatArray, dst: Bitmap) {
        val base = colorOf(id)
        val br = Color.red(base); val bg = Color.green(base); val bb = Color.blue(base)
        val r0 = rot[0]; val r1 = rot[1]; val r2 = rot[2]
        val r3 = rot[3]; val r4 = rot[4]; val r5 = rot[5]
        val r6 = rot[6]; val r7 = rot[7]; val r8 = rot[8]
        for (idx in 0 until n) {
            val a = alpha[idx]
            if (a == 0) { out[idx] = 0; continue }
            val x = nx[idx]; val y = ny[idx]; val z = nz[idx]
            val bx = r0 * x + r3 * y + r6 * z
            val by = r1 * x + r4 * y + r7 * z
            val bz = r2 * x + r5 * y + r8 * z
            var cr: Int; var cg: Int; var cb: Int
            if (id == 0) {
                val m = max(abs(bx), max(abs(by), abs(bz)))
                if (m > 0.987f) { cr = 214; cg = 40; cb = 40 } else { cr = 244; cg = 244; cb = 238 }
            } else {
                val az = abs(bz)
                if (az > 0.905f) {
                    val u = if (bz > 0f) bx / 0.42f else -bx / 0.42f
                    val v = by / 0.42f
                    val ga = glyphAt(id, u, v)
                    val w = 1f - ga
                    cr = (245 * w + 15 * ga).toInt(); cg = (245 * w + 15 * ga).toInt(); cb = (240 * w + 15 * ga).toInt()
                } else if (id > 8) {
                    if (abs(by) < 0.50f) { cr = br; cg = bg; cb = bb } else { cr = 244; cg = 244; cb = 238 }
                } else { cr = br; cg = bg; cb = bb }
            }
            val l = lit[idx]
            val s = spec[idx] * 255f
            cr = min(255, (cr * l + s).toInt())
            cg = min(255, (cg * l + s).toInt())
            cb = min(255, (cb * l + s).toInt())
            out[idx] = (a shl 24) or (cr shl 16) or (cg shl 8) or cb
        }
        dst.setPixels(out, 0, S, 0, 0, S, S)
    }

    fun newBitmap(): Bitmap = Bitmap.createBitmap(S, S, Bitmap.Config.ARGB_8888)
}
