package com.billiards

import kotlin.math.*

/**
 * ثابت‌های میز و فیزیک. زمین ۲۰۰۰×۱۰۰۰ واحد (نسبت ۲ به ۱ مثل میز واقعی) و توپ ۷۲ واحد (قطر).
 * توپ ≈ ۳٫۶٪ طول میز است (مثل طرح رابط کاربری)؛ دهانه جیب‌ها نسبت به توپ همان نسبت قانونی را دارند
 * (گوشه ≈ ۲ برابر قطر توپ، وسط ≈ ۲٫۳ برابر).
 * برای توپ ریزتر و میز بزرگ‌تر (۹ فوت: R=22.5 ، A=75 ، M=60 ، G=7724 ، MAX_V=9000) مقدارها را عوض کن.
 */
object T {
    const val W = 2000f          // طول سطح بازی
    const val H = 1000f          // عرض سطح بازی
    const val R = 36f            // شعاع توپ (قطر ۷۲ واحد ≈ ۳٫۶٪ طول میز)
    const val A = 108f           // دهانه جیب گوشه (روی دیواره)
    const val M = 88f            // نیم‌دهانه جیب وسط
    const val RJ = 6f            // گردی نوک فک جیب
    const val G = 12358f         // شتاب گرانش به واحد بازی (۹٫۸۱ ÷ ۰٫۰۰۰۷۹۴)
    const val FOOT = 0.75f       // جای نقطه‌ی پا (رک) و نقطه‌ی سر (۰٫۲۵) به نسبت طول میز
    const val MU_S = 0.20f       // اصطکاک لغزشی توپ و نمد
    const val MU_R = 0.016f      // مقاومت غلتشی
    const val E_BALL = 0.96f     // ضریب برگشت توپ به توپ
    const val E_RAIL = 0.80f     // ضریب برگشت دیواره
    const val MU_RAIL = 0.14f    // اصطکاک دیواره
    const val MU_BB = 0.05f      // اصطکاک توپ به توپ (باعث throw و انتقال اسپین)
    const val MAX_V = 11500f
    const val MIN_V = 320f

    fun speedFor(p: Float) = MIN_V + (MAX_V - MIN_V) * p.coerceIn(0f, 1f).pow(1.6f)
    fun powerFor(v: Float) = ((v - MIN_V) / (MAX_V - MIN_V)).coerceIn(0f, 1f).pow(1f / 1.6f)
}

class Ball(val id: Int) {
    var x = 0f
    var y = 0f
    var vx = 0f
    var vy = 0f          // سرعت در مختصات میز (y رو به پایین)
    var wx = 0f          // سرعت زاویه‌ای در دستگاه فیزیکی (x راست، y بالا، z به سمت بیننده)
    var wy = 0f
    var wz = 0f
    var inPlay = true
    var sinkT = -1f      // انیمیشن افتادن در جیب
    var sinkPocket = -1
    val rot = floatArrayOf(1f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 1f)   // جهت‌گیری توپ برای رندر سه‌بعدی

    fun isMoving() = hypot(vx, vy) > 0.5f || hypot(wx, wy) > 0.8f

    fun resetMotion() { vx = 0f; vy = 0f; wx = 0f; wy = 0f; wz = 0f }

    fun spinAbout(ax: Float, ay: Float, az: Float, th: Float) {
        val c = cos(th); val s = sin(th); val t = 1f - c
        val q00 = t * ax * ax + c; val q01 = t * ax * ay - s * az; val q02 = t * ax * az + s * ay
        val q10 = t * ax * ay + s * az; val q11 = t * ay * ay + c; val q12 = t * ay * az - s * ax
        val q20 = t * ax * az - s * ay; val q21 = t * ay * az + s * ax; val q22 = t * az * az + c
        val r = rot
        val a0 = r[0]; val a1 = r[1]; val a2 = r[2]
        val b0 = r[3]; val b1 = r[4]; val b2 = r[5]
        val c0 = r[6]; val c1 = r[7]; val c2 = r[8]
        r[0] = q00 * a0 + q01 * b0 + q02 * c0; r[1] = q00 * a1 + q01 * b1 + q02 * c1; r[2] = q00 * a2 + q01 * b2 + q02 * c2
        r[3] = q10 * a0 + q11 * b0 + q12 * c0; r[4] = q10 * a1 + q11 * b1 + q12 * c1; r[5] = q10 * a2 + q11 * b2 + q12 * c2
        r[6] = q20 * a0 + q21 * b0 + q22 * c0; r[7] = q20 * a1 + q21 * b1 + q22 * c1; r[8] = q20 * a2 + q21 * b2 + q22 * c2
    }
}

/** رویداد صوتی/جلوه: 0 توپ‌به‌توپ ، 1 دیواره ، 2 جیب ، 3 ضربه چوب ، 4 فک جیب */
class Ev(val type: Int, val mag: Float)

class Game {
    val balls = Array(16) { Ball(it) }
    var turn = 0
    val group = intArrayOf(0, 0) // 0 نامشخص، 1 تکرنگ، 2 راه‌راه
    var inHand = false
    var over = false
    var winner = -1
    var message = ""
    var shotActive = false
    var firstHit = -1
    val pocketed = ArrayList<Int>()
    var shooter = 0
    var clearedBefore = false
    var pocketEvent = 0
    var foulEvent = 0
    var breakShot = true
    val railBalls = HashSet<Int>()
    val events = ArrayList<Ev>()

    var pro = false
    var shotMax = 45f
    var shotLeft = 45f
    var matchMax = 0
    var matchLeft = 0f
    var calledPocket = -1
    var railHit = false
    var eightPocket = -1

    /** مرکز سوراخ جیب‌ها: بالا-چپ، بالا-وسط، بالا-راست، پایین-چپ، پایین-وسط، پایین-راست */
    val pockets = arrayOf(
        floatArrayOf(-12f, -12f), floatArrayOf(T.W / 2, -58f), floatArrayOf(T.W + 12f, -12f),
        floatArrayOf(-12f, T.H + 12f), floatArrayOf(T.W / 2, T.H + 58f), floatArrayOf(T.W + 12f, T.H + 12f)
    )

    /** نوک فک جیب‌ها (دایره‌های کوچک سخت) */
    private val tips = arrayOf(
        floatArrayOf(T.A, 0f), floatArrayOf(0f, T.A),
        floatArrayOf(T.W - T.A, 0f), floatArrayOf(T.W, T.A),
        floatArrayOf(0f, T.H - T.A), floatArrayOf(T.A, T.H),
        floatArrayOf(T.W - T.A, T.H), floatArrayOf(T.W, T.H - T.A),
        floatArrayOf(T.W / 2 - T.M, 0f), floatArrayOf(T.W / 2 + T.M, 0f),
        floatArrayOf(T.W / 2 - T.M, T.H), floatArrayOf(T.W / 2 + T.M, T.H)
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
        val dx = sqrt(3f) * T.R + 0.2f
        val dy = 2 * T.R + 0.2f
        var idx = 0
        for (r in 0..4) for (c in 0..r) {
            val b = balls[slots[idx++]]
            b.x = T.W * T.FOOT + r * dx
            b.y = T.H / 2 + (c - r / 2f) * dy
            b.inPlay = true; b.resetMotion(); b.sinkT = -1f
        }
        for (b in balls) {
            val th = rnd.nextFloat() * 6.2832f
            b.rot[0] = cos(th); b.rot[1] = -sin(th); b.rot[2] = 0f
            b.rot[3] = sin(th); b.rot[4] = cos(th); b.rot[5] = 0f
            b.rot[6] = 0f; b.rot[7] = 0f; b.rot[8] = 1f
        }
        val cue = balls[0]
        cue.x = T.W * 0.25f; cue.y = T.H / 2; cue.inPlay = true; cue.resetMotion(); cue.sinkT = -1f
        turn = 0; group[0] = 0; group[1] = 0; inHand = false; over = false
        winner = -1; message = ""; shotActive = false; calledPocket = -1; breakShot = true
        railBalls.clear(); events.clear()
    }

    // ------------------------------------------------------------ جایگذاری
    private fun pocketZone(x: Float, y: Float): Int {
        val W = T.W; val H = T.H; val A = T.A
        if (x + y < A) return 0
        if (W - x + y < A) return 2
        if (x + H - y < A) return 3
        if (W - x + H - y < A) return 5
        if (abs(x - W / 2) < T.M - 6f) {
            if (y < 6f) return 1
            if (y > H - 6f) return 4
        }
        return -1
    }

    fun canPlace(x: Float, y: Float): Boolean {
        if (x < T.R || x > T.W - T.R || y < T.R || y > T.H - T.R) return false
        if (pocketZone(x, y) >= 0) return false
        for (tp in tips) if (hypot(tp[0] - x, tp[1] - y) < T.R + T.RJ + 6f) return false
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
        c.x = cx; c.y = cy; c.resetMotion(); c.inPlay = true; c.sinkT = -1f
        return true
    }

    // ------------------------------------------------------------ ضربه
    /**
     * vx,vy: سرعت توپ سفید ؛ a: ضربه جانبی (راست مثبت) ؛ b: ضربه عمودی (بالا = جلو‌چرخ مثبت)
     * هر دو بر حسب کسری از شعاع توپ.
     */
    fun shoot(vx: Float, vy: Float, a: Float = 0f, b: Float = 0f) {
        val c = balls[0]
        c.inPlay = true; c.sinkT = -1f
        c.vx = vx; c.vy = vy
        val sp = hypot(vx, vy)
        if (pro && sp > 1f) {
            val dxu = vx / sp; val dyu = vy / sp
            val om = 2.5f * sp * b / T.R
            c.wx = dyu * om
            c.wy = dxu * om
            c.wz = 2.5f * sp * a / T.R
        } else { c.wx = 0f; c.wy = 0f; c.wz = 0f }
        shotActive = true; firstHit = -1; pocketed.clear(); railBalls.clear()
        shooter = turn; inHand = false; railHit = false; eightPocket = -1
        clearedBefore = group[turn] != 0 && remaining(group[turn]) == 0
        message = ""
        events.add(Ev(3, sp))
    }

    // ------------------------------------------------------------ فیزیک
    private fun rollStep(b: Ball, dt: Float) {
        val sp = hypot(b.vx, b.vy)
        val dec = T.MU_R * T.G * dt
        if (sp <= dec) { b.vx = 0f; b.vy = 0f; b.wx = 0f; b.wy = 0f }
        else {
            b.vx -= b.vx / sp * dec; b.vy -= b.vy / sp * dec
            b.wx = b.vy / T.R; b.wy = b.vx / T.R
        }
    }

    private fun integrate(b: Ball, dt: Float) {
        val r = T.R
        b.x += b.vx * dt; b.y += b.vy * dt
        val ux = b.vx - r * b.wy
        val uy = -b.vy + r * b.wx
        val us = hypot(ux, uy)
        val a = T.MU_S * T.G
        if (us > 2f) {
            val ts = us / (3.5f * a)
            val d = if (dt < ts) dt else ts
            val ex = ux / us; val ey = uy / us
            b.vx -= a * ex * d
            b.vy += a * ey * d
            b.wx -= 2.5f * a / r * ey * d
            b.wy += 2.5f * a / r * ex * d
            if (dt > ts) rollStep(b, dt - ts)
        } else rollStep(b, dt)
        if (b.wz != 0f) {
            val dz = 30f * dt
            b.wz = if (abs(b.wz) <= dz) 0f else b.wz - sign(b.wz) * dz
        }
        val wm = sqrt(b.wx * b.wx + b.wy * b.wy + b.wz * b.wz)
        if (wm > 0.05f) b.spinAbout(b.wx / wm, b.wy / wm, b.wz / wm, wm * dt)
    }

    /** برخورد با دیواره/فک: n جهت عمود (به سمت داخل میز) در مختصات میز */
    private fun bounce(b: Ball, nxT: Float, nyT: Float, e: Float, mu: Float) {
        val nx = nxT; val ny = -nyT
        var vx = b.vx; var vy = -b.vy
        val vn = vx * nx + vy * ny
        if (vn >= 0f) return
        val tx = -ny; val ty = nx
        val vt = vx * tx + vy * ty
        val ut = vt - T.R * b.wz
        val ee = if (-vn < 25f) 0f else e
        val jn = -(1f + ee) * vn
        val dvt = -sign(ut) * min(mu * jn, abs(ut) / 3.5f)
        vx += jn * nx + dvt * tx
        vy += jn * ny + dvt * ty
        b.wz -= 2.5f * dvt / T.R
        b.vx = vx; b.vy = -vy
        if (-vn > 40f) events.add(Ev(1, -vn))
        if (firstHit != -1) railHit = true
        if (b.id != 0) railBalls.add(b.id)
    }

    private fun cushions(b: Ball) {
        val r = T.R
        val midL = T.W / 2 - T.M
        val midR = T.W / 2 + T.M
        val inX = (b.x >= T.A && b.x <= midL) || (b.x >= midR && b.x <= T.W - T.A)
        val inY = b.y >= T.A && b.y <= T.H - T.A
        if (b.y < r && inX) { b.y = r; bounce(b, 0f, 1f, T.E_RAIL, T.MU_RAIL) }
        else if (b.y > T.H - r && inX) { b.y = T.H - r; bounce(b, 0f, -1f, T.E_RAIL, T.MU_RAIL) }
        if (b.x < r && inY) { b.x = r; bounce(b, 1f, 0f, T.E_RAIL, T.MU_RAIL) }
        else if (b.x > T.W - r && inY) { b.x = T.W - r; bounce(b, -1f, 0f, T.E_RAIL, T.MU_RAIL) }
        val rr = r + T.RJ
        for (tp in tips) {
            val dx = b.x - tp[0]; val dy = b.y - tp[1]
            val d2 = dx * dx + dy * dy
            if (d2 < rr * rr && d2 > 1e-6f) {
                val d = sqrt(d2)
                val nx = dx / d; val ny = dy / d
                b.x = tp[0] + nx * rr; b.y = tp[1] + ny * rr
                bounce(b, nx, ny, 0.62f, 0.05f)
            }
        }
    }

    private fun collide(a: Ball, b: Ball) {
        val dx = b.x - a.x; val dy = b.y - a.y
        val d2 = dx * dx + dy * dy
        val rr = 4f * T.R * T.R
        if (d2 >= rr || d2 == 0f) return
        val d = sqrt(d2)
        val nxT = dx / d; val nyT = dy / d
        val ov = (2 * T.R - d) / 2
        a.x -= nxT * ov; a.y -= nyT * ov; b.x += nxT * ov; b.y += nyT * ov
        val nx = nxT; val ny = -nyT
        var vax = a.vx; var vay = -a.vy
        var vbx = b.vx; var vby = -b.vy
        val vn = (vbx - vax) * nx + (vby - vay) * ny
        if (vn >= 0f) return
        val j = -(1f + T.E_BALL) * vn / 2f
        vax -= j * nx; vay -= j * ny
        vbx += j * nx; vby += j * ny
        val tx = -ny; val ty = nx
        val u = (vax - vbx) * tx + (vay - vby) * ty + T.R * (a.wz + b.wz)
        val lim = T.MU_BB * j
        val jt = (-u / 7f).coerceIn(-lim, lim)
        vax += jt * tx; vay += jt * ty
        vbx -= jt * tx; vby -= jt * ty
        a.wz += 2.5f * jt / T.R; b.wz += 2.5f * jt / T.R
        a.vx = vax; a.vy = -vay; b.vx = vbx; b.vy = -vby
        if (-vn > 30f) events.add(Ev(0, -vn))
        if (a.id == 0 && firstHit == -1) firstHit = b.id
    }

    /** یک گام فیزیک؛ اگر هنوز توپی در حرکت است true. */
    fun step(dt: Float): Boolean {
        for (b in balls) if (b.inPlay && b.isMoving()) integrate(b, dt)
        for (b in balls) {
            if (!b.inPlay || !b.isMoving()) continue
            val z = pocketZone(b.x, b.y)
            if (z >= 0) {
                b.inPlay = false; b.sinkT = 0f; b.sinkPocket = z
                b.resetMotion()
                pocketed.add(b.id); pocketEvent++
                if (b.id == 8) eightPocket = z
                events.add(Ev(2, 1f))
            }
        }
        for (b in balls) if (b.inPlay && b.isMoving()) cushions(b)
        for (i in 0 until 16) {
            val a = balls[i]
            if (!a.inPlay) continue
            for (j in i + 1 until 16) {
                val b = balls[j]
                if (!b.inPlay) continue
                if (!a.isMoving() && !b.isMoving()) continue
                collide(a, b)
            }
        }
        return balls.any { it.inPlay && it.isMoving() }
    }

    // ------------------------------------------------------------ قوانین
    private fun spotFree(x: Float, y: Float): Boolean {
        for (b in balls) if (b.inPlay && b.id != 8 && hypot(b.x - x, b.y - y) < 2 * T.R + 1f) return false
        return true
    }

    private fun respot8() {
        val b = balls[8]
        var i = 0
        while (i < 120) {
            val x = T.W * T.FOOT + i * 8f
            if (x < T.W - T.R && spotFree(x, T.H / 2)) { b.x = x; b.y = T.H / 2; b.inPlay = true; b.resetMotion(); b.sinkT = -1f; return }
            i++
        }
        b.x = T.W * T.FOOT; b.y = T.H / 2 + 120f; b.inPlay = true; b.resetMotion(); b.sinkT = -1f
    }

    fun timeoutFoul() {
        foulEvent++
        turn = 1 - turn; inHand = true; calledPocket = -1
        message = "خطا: زمان شلیک تمام شد"
        shotLeft = shotMax
    }

    fun endByTime() {
        over = true
        message = "زمان مسابقه تمام شد"
        val a = potted(group[0]); val b = potted(group[1])
        winner = if (a > b) 0 else if (b > a) 1 else -1
    }

    /** قوانین ۸ توپ (نزدیک به WPA) — فقط روی دستگاهی که ضربه زده اجرا می‌شود. */
    fun resolve() {
        shotActive = false
        val me = shooter
        val opp = 1 - me
        var foul = false
        var msg = ""
        val cue = balls[0]
        val cueIn = !cue.inPlay
        val wasBreak = breakShot
        breakShot = false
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
            } else if (pro && wasBreak && pocketed.none { it != 0 } && railBalls.size < 4) {
                foul = true; msg = "شکست غیرمجاز (کمتر از ۴ توپ به لبه خورد)"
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
            if (group[me] == 0 && !wasBreak) {
                val first = pocketed.firstOrNull { it != 8 && it != 0 }
                if (first != null) { group[me] = typeOf(first); group[opp] = 3 - group[me] }
            }
            scored = if (group[me] != 0) pocketed.any { typeOf(it) == group[me] }
            else pocketed.any { it != 0 && it != 8 }
        }
        if (foul) {
            foulEvent++
            turn = opp; inHand = true
            if (cueIn) {
                for (i in 0..200) if (placeCue(T.W * 0.25f - i * 5f, T.H / 2)) break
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
        sb.append("$turn|${group[0]}|${group[1]}|${if (inHand) 1 else 0}|${if (over) 1 else 0}|$winner|${message.replace("|", " ")}|${matchLeft.toInt()}|${if (breakShot) 1 else 0}|")
        for (b in balls) sb.append("${b.x},${b.y},${if (b.inPlay) 1 else 0};")
        return sb.toString()
    }

    fun applyState(p: List<String>) {
        turn = p[1].toInt(); group[0] = p[2].toInt(); group[1] = p[3].toInt()
        inHand = p[4] == "1"; over = p[5] == "1"; winner = p[6].toInt(); message = p[7]
        matchLeft = p[8].toFloat()
        breakShot = p[9] == "1"
        if (message.startsWith("خطا")) foulEvent++
        val bs = p[10].split(";").filter { it.isNotEmpty() }
        for ((i, s) in bs.withIndex()) {
            val f = s.split(",")
            val b = balls[i]
            b.x = f[0].toFloat(); b.y = f[1].toFloat()
            val was = b.inPlay
            b.inPlay = f[2] == "1"
            if (b.inPlay) b.sinkT = -1f
            else if (was) { b.sinkT = 0f; b.sinkPocket = 0 }
            b.resetMotion()
        }
        shotActive = false; calledPocket = -1; railHit = false
        shotLeft = shotMax
    }
}
