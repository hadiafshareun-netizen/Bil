package com.billiards

import kotlin.math.*

/**
 * ربات هوشمند: انتخاب ضربه با بررسی مسیر آزاد، زاویه‌ی ورود به جیب، میزان برش،
 * پیش‌بینی جای توپ سفید بعد از ضربه (خطر افتادن توپ سفید در جیب)، آسانیِ ضربه‌ی بعدی (کنترل موقعیت)،
 * شکست قوی در شروع بازی و ضربه‌ی دفاعی ملایم وقتی ضربه‌ی مستقیم وجود ندارد.
 */
object Robot {
    class Shot(
        val cx: Float, val cy: Float, val angle: Float, val power: Float, val score: Float,
        val target: Int = -1, val pocket: Int = -1,
        val gx: Float = 0f, val gy: Float = 0f, val cut: Float = 0f, val dist: Float = 0f
    )

    private fun segDist(px: Float, py: Float, x1: Float, y1: Float, x2: Float, y2: Float): Float {
        val dx = x2 - x1; val dy = y2 - y1
        val l2 = dx * dx + dy * dy
        var t = if (l2 == 0f) 0f else ((px - x1) * dx + (py - y1) * dy) / l2
        t = t.coerceIn(0f, 1f)
        return hypot(px - (x1 + t * dx), py - (y1 + t * dy))
    }

    private fun clear(g: Game, x1: Float, y1: Float, x2: Float, y2: Float, ig: Int): Boolean {
        for (b in g.balls) {
            if (!b.inPlay || b.id == 0 || b.id == ig) continue
            if (segDist(b.x, b.y, x1, y1, x2, y2) < 2 * T.R - 2f) return false
        }
        return true
    }

    private fun targets(g: Game, me: Int): List<Ball> {
        val grp = g.group[me]
        val l = g.balls.filter { it.inPlay && it.id != 0 && it.id != 8 && (grp == 0 || g.typeOf(it.id) == grp) }
        return if (grp != 0 && l.isEmpty()) g.balls.filter { it.id == 8 && it.inPlay } else l
    }

    /** آیا جهت حرکت توپ (dx,dy) با دهانه‌ی جیب جور است؟ (جیب‌های گوشه قطری، جیب‌های وسط عمود بر ضلع) */
    private fun mouthOk(g: Game, pi: Int, dx: Float, dy: Float): Boolean {
        val p = g.pockets[pi]
        val sx = if (p[0] < T.W / 2f) -1f else 1f
        val sy = if (p[1] < T.H / 2f) -1f else 1f
        return if (pi == 1 || pi == 4) dy * sy >= 0.6f
        else (dx * sx + dy * sy) / 1.4142f >= 0.5f
    }

    private fun candidates(g: Game, cx: Float, cy: Float, ts: List<Ball>, strict: Boolean): List<Shot> {
        val out = ArrayList<Shot>()
        for (b in ts) for ((pi, p) in g.pockets.withIndex()) {
            var dx = p[0] - b.x; var dy = p[1] - b.y
            val dp = hypot(dx, dy)
            if (dp < 1f) continue
            dx /= dp; dy /= dp
            if (strict && !mouthOk(g, pi, dx, dy)) continue
            val gx = b.x - dx * 2 * T.R
            val gy = b.y - dy * 2 * T.R
            if (gx < T.R || gx > T.W - T.R || gy < T.R || gy > T.H - T.R) continue
            var ax = gx - cx; var ay = gy - cy
            val dc = hypot(ax, ay)
            if (dc < 1f) continue
            ax /= dc; ay /= dc
            val dot = ax * dx + ay * dy
            if (dot < (if (strict) 0.3f else 0.2f)) continue
            if (strict && (!clear(g, cx, cy, gx, gy, b.id) || !clear(g, b.x, b.y, p[0], p[1], b.id))) continue
            val cut = acos(dot.coerceIn(-1f, 1f))
            val score = dc + dp * 0.6f + cut * 350f
            val power = T.powerFor((800f + 1.2f * (dc + dp)).coerceIn(900f, 5200f))
            out.add(Shot(cx, cy, atan2(ay, ax), power, score, b.id, pi, gx, gy, cut, dc + dp))
        }
        out.sortBy { it.score }
        return out
    }

    /** هزینه‌ی بعد از ضربه: خطر افتادن توپ سفید + سختیِ ضربه‌ی بعدی از جای تقریبیِ توقف توپ سفید */
    private fun followUp(g: Game, s: Shot): Float {
        val tb = g.balls.firstOrNull { it.id == s.target } ?: return 0f
        var ox = tb.x - s.gx; var oy = tb.y - s.gy
        val ol = hypot(ox, oy)
        if (ol < 1f) return 0f
        ox /= ol; oy /= ol
        val ix = cos(s.angle); val iy = sin(s.angle)
        val d = ix * ox + iy * oy
        var tx = ix - d * ox; var ty = iy - d * oy
        val tl = hypot(tx, ty)
        val run = if (tl < 0.02f) 0f else (350f + 0.45f * s.dist) * tl * tl
        if (tl > 0.02f) { tx /= tl; ty /= tl }
        val ex = (s.gx + tx * run).coerceIn(T.R * 1.5f, T.W - T.R * 1.5f)
        val ey = (s.gy + ty * run).coerceIn(T.R * 1.5f, T.H - T.R * 1.5f)
        var pen = 0f
        for (p in g.pockets) if (segDist(p[0], p[1], s.gx, s.gy, ex, ey) < T.R * 2.6f) pen += 900f
        if (tb.id == 8) return pen
        val tp = g.typeOf(tb.id)
        var rem = g.balls.filter { it.inPlay && it.id != 0 && it.id != 8 && it.id != tb.id && g.typeOf(it.id) == tp }
        if (rem.isEmpty()) rem = g.balls.filter { it.id == 8 && it.inPlay }
        val nx = candidates(g, ex, ey, rem, true).firstOrNull()
        return pen + (nx?.score ?: 1800f)
    }

    private fun evaluate(g: Game, cx: Float, cy: Float, ts: List<Ball>, strict: Boolean, wNext: Float): Shot? {
        val cs = candidates(g, cx, cy, ts, strict)
        if (cs.isEmpty()) return null
        if (wNext <= 0f) return cs[0]
        var best: Shot? = null
        var bestV = 1e9f
        for (s in cs.take(5)) {
            val v = s.score + wNext * followUp(g, s)
            if (v < bestV) { bestV = v; best = s }
        }
        val b = best ?: return cs[0]
        return Shot(b.cx, b.cy, b.angle, b.power, bestV, b.target, b.pocket, b.gx, b.gy, b.cut, b.dist)
    }

    /** وقتی ضربه‌ی مستقیم نیست: ملایم به نزدیک‌ترین توپ مجاز بزن تا خطا نشود و توپ‌ها به‌هم نریزند */
    private fun safety(g: Game, cx: Float, cy: Float, ts: List<Ball>): Shot? {
        var best: Ball? = null
        var bd = 1e9f
        for (b in ts) {
            if (!clear(g, cx, cy, b.x, b.y, b.id)) continue
            val dd = hypot(b.x - cx, b.y - cy)
            if (dd < bd) { bd = dd; best = b }
        }
        val b = best ?: return null
        return Shot(cx, cy, atan2(b.y - cy, b.x - cx), 0.38f, 0f, b.id, -1)
    }

    fun choose(g: Game, level: Int, rnd: java.util.Random): Shot {
        val me = g.turn
        val ts = targets(g, me)
        val cue = g.balls[0]
        val wNext = when (level) { 1 -> 0f; 2 -> 0.2f; else -> 0.45f }

        // شکست اول بازی: ضربه‌ی قوی و مستقیم به توپ جلوی مثلث
        if (!g.inHand && g.breakShot && level >= 2) {
            val apex = g.balls.filter { it.inPlay && it.id != 0 }.minByOrNull { hypot(it.x - cue.x, it.y - cue.y) }
            if (apex != null) {
                val a = atan2(apex.y - cue.y, apex.x - cue.x) + (rnd.nextGaussian() * 0.004).toFloat()
                return Shot(cue.x, cue.y, a, 0.92f, 0f, apex.id, -1)
            }
        }

        var shot: Shot? = null
        if (g.inHand) {
            for (i in 0..10) for (j in 0..4) {
                val x = T.R * 2 + i * (T.W * 0.5f / 10)
                val y = T.R * 2 + j * ((T.H - 4 * T.R) / 4)
                if (!g.canPlace(x, y)) continue
                val s = evaluate(g, x, y, ts, true, wNext) ?: continue
                val cur = shot
                if (cur == null || s.score < cur.score) shot = s
            }
        } else {
            shot = evaluate(g, cue.x, cue.y, ts, true, wNext)
        }
        if (shot == null && level >= 2) shot = safety(g, cue.x, cue.y, ts)
        if (shot == null) shot = evaluate(g, cue.x, cue.y, ts, false, 0f)
        if (shot == null) {
            val t = ts.minByOrNull { hypot(it.x - cue.x, it.y - cue.y) }
            val ang = if (t != null) atan2(t.y - cue.y, t.x - cue.x) else atan2(T.H / 2 - cue.y, T.W / 2 - cue.x)
            shot = Shot(cue.x, cue.y, ang, 0.5f, 0f, t?.id ?: -1, -1)
        }
        val s = shot
        val err = when (level) { 1 -> 0.05f; 2 -> 0.02f; else -> 0.004f }
        val ang = s.angle + (rnd.nextGaussian() * err).toFloat()
        val pw = if (level == 1) (0.3f + rnd.nextFloat() * 0.4f)
        else (s.power * (1f + (rnd.nextGaussian() * 0.05f).toFloat())).coerceIn(0.2f, 0.92f)
        return Shot(s.cx, s.cy, ang, pw, s.score, s.target, s.pocket)
    }
}
