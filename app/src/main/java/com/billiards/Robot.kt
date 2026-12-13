package com.billiards

import kotlin.math.*

object Robot {
    class Shot(
        val cx: Float, val cy: Float, val angle: Float, val power: Float, val score: Float,
        val target: Int = -1, val pocket: Int = -1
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

    private fun bestShot(g: Game, cx: Float, cy: Float, ts: List<Ball>, strict: Boolean): Shot? {
        var best: Shot? = null
        for (b in ts) for ((pi, p) in g.pockets.withIndex()) {
            var dx = p[0] - b.x; var dy = p[1] - b.y
            val dp = hypot(dx, dy)
            if (dp < 1f) continue
            dx /= dp; dy /= dp
            val gx = b.x - dx * 2 * T.R
            val gy = b.y - dy * 2 * T.R
            if (gx < T.R || gx > T.W - T.R || gy < T.R || gy > T.H - T.R) continue
            var ax = gx - cx; var ay = gy - cy
            val dc = hypot(ax, ay)
            if (dc < 1f) continue
            ax /= dc; ay /= dc
            val dot = ax * dx + ay * dy
            if (dot < 0.2f) continue
            if (strict && (!clear(g, cx, cy, gx, gy, b.id) || !clear(g, b.x, b.y, p[0], p[1], b.id))) continue
            val cut = acos(dot.coerceIn(-1f, 1f))
            val score = dc + dp * 0.6f + cut * 350f
            val cur = best
            if (cur == null || score < cur.score) {
                val power = T.powerFor((800f + 1.2f * (dc + dp)).coerceIn(900f, 5200f))
                best = Shot(cx, cy, atan2(ay, ax), power, score, b.id, pi)
            }
        }
        return best
    }

    fun choose(g: Game, level: Int, rnd: java.util.Random): Shot {
        val me = g.turn
        val ts = targets(g, me)
        val cue = g.balls[0]
        var shot: Shot? = null
        if (g.inHand) {
            for (i in 0..10) for (j in 0..4) {
                val x = T.R * 2 + i * (T.W * 0.5f / 10)
                val y = T.R * 2 + j * ((T.H - 4 * T.R) / 4)
                if (!g.canPlace(x, y)) continue
                val s = bestShot(g, x, y, ts, true) ?: continue
                val cur = shot
                if (cur == null || s.score < cur.score) shot = s
            }
        } else {
            shot = bestShot(g, cue.x, cue.y, ts, true)
        }
        if (shot == null) shot = bestShot(g, cue.x, cue.y, ts, false)
        if (shot == null) {
            val t = ts.minByOrNull { hypot(it.x - cue.x, it.y - cue.y) }
            val ang = if (t != null) atan2(t.y - cue.y, t.x - cue.x) else atan2(T.H / 2 - cue.y, T.W / 2 - cue.x)
            shot = Shot(cue.x, cue.y, ang, 0.5f, 0f, t?.id ?: -1, -1)
        }
        val s = shot
        val err = when (level) { 1 -> 0.06f; 2 -> 0.025f; else -> 0.007f }
        val ang = s.angle + (rnd.nextGaussian() * err).toFloat()
        val pw = if (level == 1) (0.3f + rnd.nextFloat() * 0.4f)
        else (s.power * (1f + (rnd.nextGaussian() * 0.06f).toFloat())).coerceIn(0.2f, 0.9f)
        return Shot(s.cx, s.cy, ang, pw, s.score, s.target, s.pocket)
    }
}
