package com.billiards

import kotlin.math.*

object T {
    const val W = 2000f
    const val H = 1000f
    const val R = 28f
    const val PR = 58f
    const val MAX_SPEED = 3400f
}

class Ball(val id: Int) {
    var x = 0f
    var y = 0f
    var vx = 0f
    var vy = 0f
    var inPlay = true
    fun isMoving() = vx != 0f || vy != 0f
}

class Game {
    val balls = Array(16) { Ball(it) }
    var turn = 0
    val group = intArrayOf(0, 0) // 0 نامشخص، 1 تکرنگ، 2 راه‌راه
    var inHand = false
    var over = false
    var winner = -1              // -1 = مساوی / هنوز تمام نشده
    var message = ""
    var shotActive = false
    var firstHit = -1
    val pocketed = ArrayList<Int>()
    var shooter = 0
    var clearedBefore = false
    var pocketEvent = 0
    var foulEvent = 0

    // حالت حرفه‌ای و زمان
    var pro = false
    var shotMax = 45f
    var shotLeft = 45f
    var matchMax = 0
    var matchLeft = 0f
    var calledPocket = -1
    var railHit = false
    var eightPocket = -1
    var spinX = 0f
    var spinY = 0f

    val pockets = arrayOf(
        floatArrayOf(0f, 0f), floatArrayOf(T.W / 2, 0f), floatArrayOf(T.W, 0f),
        floatArrayOf(0f, T.H), floatArrayOf(T.W / 2, T.H), floatArrayOf(T.W, T.H)
    )

    init { rack(System.nanoTime()) }

    fun configure(pro: Boolean, shotSec: Int, matchSec: Int) {
        this.pro = pro
        shotMax = shotSec.toFloat(); shotLeft = shotMax
        matchMax = matchSec; matchLeft = matchSec.toFloat()
    }

    fun tick(dt: Float, paused: Boolean) {
        if (over) return
        if (matchMax > 0 && matchLeft > 0f) matchLeft = max(0f, matchLeft - dt)
        if (shotMax > 0f && !shotActive && !paused && shotLeft > 0f) shotLeft = max(0f, shotLeft - dt)
    }

    fun typeOf(id: Int) = when (id) { in 1..7 -> 1; in 9..15 -> 2; else -> 0 }

    fun remaining(g: Int) = (1..15).count { it != 8 && typeOf(it) == g && balls[it].inPlay }

    fun potted(g: Int) = if (g == 0) 0 else 7 - remaining(g)

    fun rack(seed: Long) {
        val rnd = java.util.Random(seed)
        val solids = (1..7).toMutableList(); solids.shuffle(rnd)
        val stripes = (9..15).toMutableList(); stripes.shuffle(rnd)
        val slots = IntArray(15)
        slots[4] = 8
        slots[10] = solids.removeAt(0)
        slots[14] = stripes.removeAt(0)
        val rest = (solids + stripes).toMutableList(); rest.shuffle(rnd)
        var k = 0
        for (i in 0 until 15) if (slots[i] == 0) slots[i] = rest[k++]
        val dx = sqrt(3f) * T.R + 0.6f
        val dy = 2 * T.R + 0.6f
        var idx = 0
        for (r in 0..4) for (c in 0..r) {
            val b = balls[slots[idx++]]
            b.x = T.W * 0.70f + r * dx
            b.y = T.H / 2 + (c - r / 2f) * dy
            b.inPlay = true; b.vx = 0f; b.vy = 0f
        }
        val cue = balls[0]
        cue.x = T.W * 0.25f; cue.y = T.H / 2; cue.inPlay = true; cue.vx = 0f; cue.vy = 0f
        turn = 0; group[0] = 0; group[1] = 0; inHand = false; over = false
        winner = -1; message = ""; shotActive = false; calledPocket = -1
    }

    fun canPlace(x: Float, y: Float): Boolean {
        if (x < T.R || x > T.W - T.R || y < T.R || y > T.H - T.R) return false
        for (p in pockets) if (hypot(p[0] - x, p[1] - y) < T.PR + T.R) return false
        for (i in 1..15) {
            val b = balls[i]
            if (b.inPlay && hypot(b.x - x, b.y - y) < 2 * T.R + 1f) return false
        }
        return true
    }

    fun placeCue(x: Float, y: Float): Boolean {
        val cx = x.coerceIn(T.R, T.W - T.R)
        val cy = y.coerceIn(T.R, T.H - T.R)
        if (!canPlace(cx, cy)) return false
        val c = balls[0]
        c.x = cx; c.y = cy; c.vx = 0f; c.vy = 0f; c.inPlay = true
        return true
    }

    fun shoot(vx: Float, vy: Float, sx: Float = 0f, sy: Float = 0f) {
        val c = balls[0]
        c.inPlay = true; c.vx = vx; c.vy = vy
        shotActive = true; firstHit = -1; pocketed.clear()
        shooter = turn; inHand = false; railHit = false; eightPocket = -1
        spinX = if (pro) sx else 0f
        spinY = if (pro) sy else 0f
        clearedBefore = group[turn] != 0 && remaining(group[turn]) == 0
        message = ""
    }

    /** یک گام فیزیک. اگر هنوز توپی در حرکت است true برمی‌گرداند. */
    fun step(dt: Float): Boolean {
        for (b in balls) {
            if (!b.inPlay || !b.isMoving()) continue
            b.x += b.vx * dt; b.y += b.vy * dt
            val old = hypot(b.vx, b.vy)
            val s = old * (1f - 0.9f * dt) - 25f * dt
            if (s < 12f) { b.vx = 0f; b.vy = 0f } else { val k = s / old; b.vx *= k; b.vy *= k }
        }
        for (b in balls) {
            if (!b.inPlay || !b.isMoving()) continue
            for ((pi, p) in pockets.withIndex()) {
                if (hypot(b.x - p[0], b.y - p[1]) < T.PR) {
                    b.inPlay = false; b.vx = 0f; b.vy = 0f
                    pocketed.add(b.id); pocketEvent++
                    if (b.id == 8) eightPocket = pi
                    break
                }
            }
        }
        for (b in balls) {
            if (!b.inPlay || !b.isMoving()) continue
            var hit = false
            if (b.x < T.R) { b.x = T.R; b.vx = abs(b.vx) * 0.8f; hit = true }
            else if (b.x > T.W - T.R) { b.x = T.W - T.R; b.vx = -abs(b.vx) * 0.8f; hit = true }
            if (b.y < T.R) { b.y = T.R; b.vy = abs(b.vy) * 0.8f; hit = true }
            else if (b.y > T.H - T.R) { b.y = T.H - T.R; b.vy = -abs(b.vy) * 0.8f; hit = true }
            if (hit) {
                if (firstHit != -1) railHit = true
                if (b.id == 0 && spinX != 0f) {
                    val s = hypot(b.vx, b.vy)
                    if (s > 1f) {
                        val hx = b.vx / s; val hy = b.vy / s
                        b.vx += -hy * spinX * 0.22f * s
                        b.vy += hx * spinX * 0.22f * s
                    }
                    spinX = 0f
                }
            }
        }
        val rr = 4f * T.R * T.R
        for (i in 0 until 16) {
            val a = balls[i]
            if (!a.inPlay) continue
            for (j in i + 1 until 16) {
                val b = balls[j]
                if (!b.inPlay) continue
                if (!a.isMoving() && !b.isMoving()) continue
                val dx = b.x - a.x; val dy = b.y - a.y
                val d2 = dx * dx + dy * dy
                if (d2 >= rr || d2 == 0f) continue
                val d = sqrt(d2)
                val nx = dx / d; val ny = dy / d
                val ov = (2 * T.R - d) / 2
                a.x -= nx * ov; a.y -= ny * ov; b.x += nx * ov; b.y += ny * ov
                val vn = (b.vx - a.vx) * nx + (b.vy - a.vy) * ny
                if (vn < 0f) {
                    val preVx = a.vx; val preVy = a.vy
                    val imp = -(1f + 0.96f) * vn / 2f
                    a.vx -= imp * nx; a.vy -= imp * ny
                    b.vx += imp * nx; b.vy += imp * ny
                    if (i == 0 && firstHit == -1) {
                        firstHit = j
                        // اسپین جلو/عقب توپ سفید بعد از برخورد اول
                        val s = hypot(preVx, preVy)
                        if (s > 1f && spinY != 0f) {
                            a.vx += preVx / s * spinY * 0.55f * s
                            a.vy += preVy / s * spinY * 0.55f * s
                        }
                        spinY = 0f
                    }
                }
            }
        }
        return balls.any { it.inPlay && it.isMoving() }
    }

    private fun spotFree(x: Float, y: Float): Boolean {
        for (b in balls) if (b.inPlay && b.id != 8 && hypot(b.x - x, b.y - y) < 2 * T.R + 1f) return false
        return true
    }

    private fun respot8() {
        val b = balls[8]
        var i = 0
        while (i < 120) {
            val x = T.W * 0.70f + i * 8f
            if (x < T.W - T.R && spotFree(x, T.H / 2)) { b.x = x; b.y = T.H / 2; b.inPlay = true; b.vx = 0f; b.vy = 0f; return }
            i++
        }
        b.x = T.W * 0.70f; b.y = T.H / 2 + 120f; b.inPlay = true; b.vx = 0f; b.vy = 0f
    }

    /** زمان شلیک تمام شد: خطا و توپ در دست حریف. */
    fun timeoutFoul() {
        foulEvent++
        turn = 1 - turn; inHand = true; calledPocket = -1
        message = "خطا: زمان شلیک تمام شد"
        shotLeft = shotMax
    }

    /** پایان زمان مسابقه: برنده بر اساس تعداد توپ‌های وارد شده. */
    fun endByTime() {
        over = true
        message = "زمان مسابقه تمام شد"
        val a = potted(group[0]); val b = potted(group[1])
        winner = if (a > b) 0 else if (b > a) 1 else -1
    }

    /** قوانین ۸ توپ — فقط روی دستگاهی که ضربه زده اجرا می‌شود. */
    fun resolve() {
        shotActive = false
        val me = shooter
        val opp = 1 - me
        var foul = false
        var msg = ""
        val cue = balls[0]
        val cueIn = !cue.inPlay
        // توپ ۸ در شکست (میز باز) دوباره روی نقطه می‌نشیند
        if (pocketed.contains(8) && group[me] == 0) {
            respot8()
            pocketed.removeAll { it == 8 }
        }
        if (cueIn) { foul = true; msg = "توپ سفید داخل رفت" }
        else if (firstHit == -1) { foul = true; msg = "به هیچ توپی نخورد" }
        else {
            val ok = if (group[me] == 0) firstHit != 8
            else (typeOf(firstHit) == group[me] || (clearedBefore && firstHit == 8))
            if (!ok) { foul = true; msg = "اول به توپ اشتباه خورد" }
            else if (pro && !railHit && pocketed.none { it != 0 }) {
                foul = true; msg = "بعد از برخورد هیچ توپی به لبه نخورد"
            }
        }
        if (pocketed.contains(8)) {
            over = true
            val legal = !foul && group[me] != 0 && clearedBefore
            if (legal && (!pro || calledPocket == eightPocket)) { winner = me; message = "توپ ۸ داخل رفت" }
            else if (legal) { winner = opp; message = "توپ ۸ در جیب اعلام‌شده نرفت" }
            else { winner = opp; message = "توپ ۸ زودهنگام یا با خطا داخل رفت" }
            calledPocket = -1
            return
        }
        var scored = false
        if (!foul) {
            if (group[me] == 0) {
                val first = pocketed.firstOrNull { it != 8 && it != 0 }
                if (first != null) { group[me] = typeOf(first); group[opp] = 3 - group[me] }
            }
            if (group[me] != 0) scored = pocketed.any { typeOf(it) == group[me] }
        }
        if (foul) {
            foulEvent++
            turn = opp; inHand = true
            if (cueIn) {
                for (i in 0..150) if (placeCue(T.W * 0.25f - i * 5f, T.H / 2)) break
            }
            message = "خطا: $msg"
        } else if (scored) {
            message = "ادامه نوبت"
        } else {
            turn = opp; message = ""
        }
        calledPocket = -1
        shotLeft = shotMax
    }

    fun serialize(): String {
        val sb = StringBuilder()
        sb.append("$turn|${group[0]}|${group[1]}|${if (inHand) 1 else 0}|${if (over) 1 else 0}|$winner|${message.replace("|", " ")}|${matchLeft.toInt()}|")
        for (b in balls) sb.append("${b.x},${b.y},${if (b.inPlay) 1 else 0};")
        return sb.toString()
    }

    /** p = خط پیام جدا شده با | ؛ p[0] == "STATE" */
    fun applyState(p: List<String>) {
        turn = p[1].toInt(); group[0] = p[2].toInt(); group[1] = p[3].toInt()
        inHand = p[4] == "1"; over = p[5] == "1"; winner = p[6].toInt(); message = p[7]
        matchLeft = p[8].toFloat()
        if (message.startsWith("خطا")) foulEvent++
        val bs = p[9].split(";").filter { it.isNotEmpty() }
        for ((i, s) in bs.withIndex()) {
            val f = s.split(",")
            val b = balls[i]
            b.x = f[0].toFloat(); b.y = f[1].toFloat(); b.inPlay = f[2] == "1"
            b.vx = 0f; b.vy = 0f
        }
        shotActive = false; calledPocket = -1; railHit = false
        shotLeft = shotMax
    }
}
