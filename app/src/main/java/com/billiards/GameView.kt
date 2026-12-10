package com.billiards

import android.content.Context
import android.graphics.*
import android.view.MotionEvent
import android.view.View
import kotlin.math.*

class GameView(
    ctx: Context,
    private val mode: Int,        // 0 = ربات ، 1 = بلوتوث
    private val level: Int,
    private val local: Int,       // شماره بازیکن این گوشی
    private val names: Array<String>
) : View(ctx) {

    val game = Game()
    var onExit: (() -> Unit)? = null
    var onFeedback: ((Int) -> Unit)? = null

    private val STEP = 1f / 240f
    private var acc = 0f
    private var last = System.nanoTime()
    private var waiting = false
    private var aiming = false
    private var aDx = 1f
    private var aDy = 0f
    private var aPow = 0f
    private var seenPocket = 0
    private var seenFoul = 0
    private var robotAt = 0L
    private var robotShot: Robot.Shot? = null
    private val rnd = java.util.Random()

    private var scale = 1f
    private var ox = 0f
    private var oy = 0f
    private var top = 0f
    private val rail = 90f
    private val maxPull = 460f

    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.DEFAULT_BOLD
    }
    private val path = Path()

    private val COLORS = intArrayOf(
        0xFFF6F6F0.toInt(), 0xFFFFC107.toInt(), 0xFF1E5BD6.toInt(), 0xFFE53935.toInt(),
        0xFF7B1FA2.toInt(), 0xFFFF6F00.toInt(), 0xFF1B8E3E.toInt(), 0xFF8B1A1A.toInt(), 0xFF151515.toInt()
    )

    override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) {
        top = h * 0.16f
        val tw = T.W + 2 * rail
        val th = T.H + 2 * rail
        scale = min(w / tw, (h - top) / th)
        ox = (w - tw * scale) / 2 + rail * scale
        oy = top + ((h - top) - th * scale) / 2 + rail * scale
    }

    // ---------------- منطق ----------------

    private fun update() {
        val now = System.nanoTime()
        var dt = (now - last) / 1e9f
        last = now
        if (dt > 0.05f) dt = 0.05f
        if (game.shotActive) {
            acc += dt
            var moving = true
            while (acc >= STEP && moving) { moving = game.step(STEP); acc -= STEP }
            if (!moving) { acc = 0f; finishShot() }
        } else if (mode == 0 && game.turn == 1 && !game.over) {
            robotThink(now)
        }
        if (game.pocketEvent != seenPocket) { seenPocket = game.pocketEvent; onFeedback?.invoke(1) }
        if (game.foulEvent != seenFoul) { seenFoul = game.foulEvent; onFeedback?.invoke(2) }
    }

    private fun finishShot() {
        val mine = mode == 0 || game.shooter == local
        if (mine) {
            game.resolve()
            if (mode == 1) BtLink.send("STATE|" + game.serialize())
        } else {
            waiting = true
        }
    }

    private fun robotThink(now: Long) {
        if (robotAt == 0L) { robotAt = now + 1_000_000_000L; return }
        if (now < robotAt) return
        val s = robotShot
        if (s == null) {
            val sh = Robot.choose(game, level, rnd)
            if (game.inHand) { game.placeCue(sh.cx, sh.cy); game.inHand = false }
            robotShot = sh
            aDx = cos(sh.angle); aDy = sin(sh.angle); aPow = sh.power; aiming = true
            robotAt = now + 1_100_000_000L
        } else {
            robotShot = null; robotAt = 0L; aiming = false
            val sp = s.power * T.MAX_SPEED
            game.shoot(cos(s.angle) * sp, sin(s.angle) * sp)
            acc = 0f
        }
    }

    private fun fire(cue: Ball) {
        val sp = aPow * T.MAX_SPEED
        val vx = aDx * sp
        val vy = aDy * sp
        if (mode == 1) BtLink.send("SHOT|${cue.x}|${cue.y}|$vx|$vy")
        game.shoot(vx, vy)
        acc = 0f
    }

    fun onMessage(line: String) {
        val parts = line.split("|")
        when (parts[0]) {
            "NAME" -> {
                names[1 - local] = parts.getOrElse(1) { "حریف" }
                if (local == 0) BtLink.send("STATE|" + game.serialize())
            }
            "SHOT" -> {
                val cue = game.balls[0]
                cue.x = parts[1].toFloat(); cue.y = parts[2].toFloat(); cue.inPlay = true
                game.shoot(parts[3].toFloat(), parts[4].toFloat())
                acc = 0f
            }
            "STATE" -> {
                game.applyState(parts)
                waiting = false
                acc = 0f
            }
        }
    }

    // ---------------- ورودی ----------------

    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (game.over) {
            if (e.actionMasked == MotionEvent.ACTION_UP) onExit?.invoke()
            return true
        }
        val can = !game.shotActive && !waiting && game.turn == local && robotShot == null
        if (!can) return true
        val tx = (e.x - ox) / scale
        val ty = (e.y - oy) / scale
        val cue = game.balls[0]
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                if (game.inHand) {
                    game.placeCue(tx, ty)
                    aiming = false
                } else {
                    val dx = cue.x - tx
                    val dy = cue.y - ty
                    val d = hypot(dx, dy)
                    if (d > 50f) {
                        aiming = true
                        aDx = dx / d; aDy = dy / d
                        aPow = ((d - 50f) / maxPull).coerceIn(0f, 1f)
                    } else aiming = false
                }
            }
            MotionEvent.ACTION_UP -> {
                if (game.inHand) game.inHand = false
                else if (aiming && aPow > 0.03f) fire(cue)
                aiming = false
            }
            MotionEvent.ACTION_CANCEL -> aiming = false
        }
        return true
    }

    // ---------------- رسم ----------------

    override fun onDraw(c: Canvas) {
        update()
        c.drawColor(0xFF07121F.toInt())
        drawBackdrop(c)
        c.save()
        c.translate(ox, oy)
        c.scale(scale, scale)
        drawTable(c)
        for (b in game.balls) if (b.inPlay) drawBall(c, b)
        if (aiming && !game.shotActive) drawAim(c)
        c.restore()
        if (aiming && !game.shotActive) drawPower(c)
        drawHud(c)
        if (game.over) drawOver(c)
        postInvalidateOnAnimation()
    }

    private fun drawBackdrop(c: Canvas) {
        p.reset(); p.isAntiAlias = true
        p.shader = RadialGradient(
            width / 2f, height * 0.6f, width * 0.7f,
            0xFF12365A.toInt(), 0xFF050C16.toInt(), Shader.TileMode.CLAMP
        )
        c.drawRect(0f, 0f, width.toFloat(), height.toFloat(), p)
        p.shader = null
    }

    private fun drawTable(c: Canvas) {
        p.reset(); p.isAntiAlias = true
        // قاب چوبی
        p.shader = LinearGradient(
            -rail, -rail, T.W + rail, T.H + rail,
            0xFF7A4B2A.toInt(), 0xFF3A2213.toInt(), Shader.TileMode.CLAMP
        )
        c.drawRoundRect(-rail, -rail, T.W + rail, T.H + rail, 70f, 70f, p)
        p.shader = null
        p.style = Paint.Style.STROKE; p.strokeWidth = 6f; p.color = 0x55FFD9A0
        c.drawRoundRect(-rail + 6, -rail + 6, T.W + rail - 6, T.H + rail - 6, 66f, 66f, p)
        // نمد
        p.reset(); p.isAntiAlias = true
        p.shader = RadialGradient(
            T.W / 2, T.H / 2, T.W * 0.62f,
            0xFF22B06A.toInt(), 0xFF0B6B3C.toInt(), Shader.TileMode.CLAMP
        )
        c.drawRect(0f, 0f, T.W, T.H, p)
        p.shader = null
        // لبه‌ها
        p.style = Paint.Style.STROKE; p.strokeWidth = 30f; p.color = 0xFF0A5A33.toInt()
        c.drawRect(15f, 15f, T.W - 15f, T.H - 15f, p)
        // خط و نقطه‌ها
        p.strokeWidth = 3f; p.color = 0x33FFFFFF
        c.drawLine(T.W * 0.25f, 30f, T.W * 0.25f, T.H - 30f, p)
        p.style = Paint.Style.FILL
        c.drawCircle(T.W * 0.25f, T.H / 2, 7f, p)
        c.drawCircle(T.W * 0.70f, T.H / 2, 7f, p)
        // الماس‌های کنار میز
        p.color = 0xFFFFE9B8.toInt()
        for (i in 1..7) if (i != 4) {
            val x = T.W * i / 8
            c.drawCircle(x, -rail / 2, 7f, p); c.drawCircle(x, T.H + rail / 2, 7f, p)
        }
        for (i in 1..3) {
            val y = T.H * i / 4
            c.drawCircle(-rail / 2, y, 7f, p); c.drawCircle(T.W + rail / 2, y, 7f, p)
        }
        // جیب‌ها
        for (pk in game.pockets) {
            p.color = 0xFF000000.toInt()
            c.drawCircle(pk[0], pk[1], T.PR * 0.92f, p)
            p.style = Paint.Style.STROKE; p.strokeWidth = 7f; p.color = 0xFFB8860B.toInt()
            c.drawCircle(pk[0], pk[1], T.PR * 0.92f, p)
            p.style = Paint.Style.FILL
        }
    }

    private fun drawBall(c: Canvas, b: Ball) {
        val r = T.R
        p.reset(); p.isAntiAlias = true
        p.color = 0x55000000
        c.drawCircle(b.x + 7f, b.y + 9f, r, p)
        val white = 0xFFF6F6F0.toInt()
        val base = COLORS[if (b.id > 8) b.id - 8 else b.id]
        if (b.id in 9..15) {
            p.color = white
            c.drawCircle(b.x, b.y, r, p)
            c.save()
            path.reset(); path.addCircle(b.x, b.y, r, Path.Direction.CW)
            c.clipPath(path)
            p.color = base
            c.drawRect(b.x - r, b.y - r * 0.52f, b.x + r, b.y + r * 0.52f, p)
            c.restore()
        } else {
            p.color = base
            c.drawCircle(b.x, b.y, r, p)
        }
        if (b.id != 0) {
            p.color = white
            c.drawCircle(b.x, b.y, r * 0.46f, p)
            tp.color = Color.BLACK; tp.textSize = r * 0.62f
            c.drawText(b.id.toString(), b.x, b.y + r * 0.22f, tp)
        }
        p.shader = RadialGradient(
            b.x - r * 0.35f, b.y - r * 0.4f, r * 1.5f,
            intArrayOf(0x66FFFFFF, 0x00FFFFFF, 0x77000000),
            floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP
        )
        c.drawCircle(b.x, b.y, r, p)
        p.shader = null
    }

    private fun drawAim(c: Canvas) {
        val cue = game.balls[0]
        if (!cue.inPlay) return
        val dx = aDx
        val dy = aDy
        var tHit = 1e9f
        var hit: Ball? = null
        val rr = 4f * T.R * T.R
        for (b in game.balls) {
            if (b.id == 0 || !b.inPlay) continue
            val fx = b.x - cue.x
            val fy = b.y - cue.y
            val proj = fx * dx + fy * dy
            if (proj <= 0f) continue
            val d2 = fx * fx + fy * fy - proj * proj
            if (d2 >= rr) continue
            val t = proj - sqrt(rr - d2)
            if (t < tHit) { tHit = t; hit = b }
        }
        val tx = if (dx > 0.0001f) (T.W - T.R - cue.x) / dx else if (dx < -0.0001f) (T.R - cue.x) / dx else 1e9f
        val ty = if (dy > 0.0001f) (T.H - T.R - cue.y) / dy else if (dy < -0.0001f) (T.R - cue.y) / dy else 1e9f
        val t = min(tHit, min(tx, ty)).coerceAtLeast(0f)
        val ex = cue.x + dx * t
        val ey = cue.y + dy * t

        p.reset(); p.isAntiAlias = true
        p.style = Paint.Style.STROKE; p.strokeWidth = 5f; p.color = 0xCCFFFFFF.toInt()
        p.pathEffect = DashPathEffect(floatArrayOf(22f, 16f), 0f)
        c.drawLine(cue.x, cue.y, ex, ey, p)
        p.pathEffect = null; p.strokeWidth = 4f
        c.drawCircle(ex, ey, T.R, p)
        val h = hit
        if (h != null) {
            var nx = h.x - ex
            var ny = h.y - ey
            val nl = hypot(nx, ny)
            if (nl > 0f) { nx /= nl; ny /= nl }
            p.color = 0xFFFFD54F.toInt(); p.strokeWidth = 6f
            c.drawLine(h.x, h.y, h.x + nx * 240f, h.y + ny * 240f, p)
        }
        // چوب
        val back = T.R + 16f + aPow * 320f
        val sx = cue.x - dx * back
        val sy = cue.y - dy * back
        p.reset(); p.isAntiAlias = true
        p.style = Paint.Style.STROKE; p.strokeCap = Paint.Cap.ROUND; p.strokeWidth = 18f
        p.color = 0xFFC8935A.toInt()
        c.drawLine(sx, sy, sx - dx * 1000f, sy - dy * 1000f, p)
        p.color = 0xFF4FC3F7.toInt()
        c.drawLine(sx, sy, sx - dx * 26f, sy - dy * 26f, p)
    }

    private fun drawPower(c: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val bw = w * 0.03f
        val x = w * 0.04f
        val y0 = top + h * 0.08f
        val y1 = h - h * 0.08f
        p.reset(); p.isAntiAlias = true
        p.color = 0x55FFFFFF
        c.drawRoundRect(x, y0, x + bw, y1, bw / 2, bw / 2, p)
        val fy = y1 - (y1 - y0) * aPow
        p.shader = LinearGradient(0f, y1, 0f, y0, 0xFF00E676.toInt(), 0xFFFF1744.toInt(), Shader.TileMode.CLAMP)
        c.drawRoundRect(x, fy, x + bw, y1, bw / 2, bw / 2, p)
        p.shader = null
        fitText(c, "قدرت", x + bw / 2, y0 - h * 0.035f, w * 0.1f, h * 0.04f, Color.WHITE)
    }

    private fun fitText(c: Canvas, s: String, x: Float, y: Float, maxW: Float, size: Float, color: Int) {
        tp.color = color
        tp.textSize = size
        val w = tp.measureText(s)
        if (w > maxW) tp.textSize = size * maxW / w
        c.drawText(s, x, y + tp.textSize * 0.35f, tp)
    }

    private fun drawHud(c: Canvas) {
        val w = width.toFloat()
        val cw = w * 0.30f
        val ch = top * 0.80f
        val m = top * 0.10f
        for (i in 0..1) {
            val x = if (i == 0) m else w - m - cw
            val act = game.turn == i && !game.over
            p.reset(); p.isAntiAlias = true
            p.color = if (act) 0xDD0E3B5A.toInt() else 0xAA0B1B2E.toInt()
            c.drawRoundRect(x, m, x + cw, m + ch, ch * 0.3f, ch * 0.3f, p)
            p.style = Paint.Style.STROKE
            p.strokeWidth = if (act) 5f else 2f
            p.color = if (act) 0xFF00E5FF.toInt() else 0x44FFFFFF
            c.drawRoundRect(x, m, x + cw, m + ch, ch * 0.3f, ch * 0.3f, p)
            fitText(c, names[i], x + cw / 2, m + ch * 0.32f, cw * 0.88f, ch * 0.30f, Color.WHITE)
            val g = game.group[i]
            if (g == 0) {
                fitText(c, "گروه: نامشخص", x + cw / 2, m + ch * 0.74f, cw * 0.88f, ch * 0.22f, 0xAAFFFFFF.toInt())
            } else {
                val ids = if (g == 1) 1..7 else 9..15
                val rr = ch * 0.10f
                var k = 0
                for (id in ids) {
                    val cx = x + cw * (0.12f + 0.76f * k / 6f)
                    k++
                    p.reset(); p.isAntiAlias = true
                    p.color = COLORS[if (id > 8) id - 8 else id]
                    p.alpha = if (game.balls[id].inPlay) 255 else 60
                    c.drawCircle(cx, m + ch * 0.74f, rr, p)
                    if (id > 8) {
                        p.style = Paint.Style.STROKE; p.strokeWidth = 3f; p.color = Color.WHITE
                        p.alpha = if (game.balls[id].inPlay) 255 else 60
                        c.drawCircle(cx, m + ch * 0.74f, rr, p)
                    }
                }
            }
        }
        // پیام وسط
        var t = game.message
        if (!game.over && !game.shotActive) {
            val who = names[game.turn]
            val st = when {
                waiting -> "در انتظار حریف…"
                mode == 0 && game.turn == 1 -> "ربات فکر می‌کند…"
                game.inHand && game.turn == local -> "توپ سفید را قرار بده"
                game.inHand -> "$who توپ در دست دارد"
                game.turn == local -> "نوبت توست"
                else -> "نوبت $who"
            }
            t = if (t.isNotEmpty()) "$t — $st" else st
        }
        if (t.isNotEmpty()) fitText(c, t, w / 2, top * 0.5f, w - 2 * cw - 4 * m, top * 0.26f, 0xFFFFE082.toInt())
    }

    private fun drawOver(c: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        p.reset(); p.color = 0xBB000000.toInt()
        c.drawRect(0f, 0f, w, h, p)
        val win = if (game.winner in 0..1) names[game.winner] else ""
        fitText(c, "🏆 $win برنده شد!", w / 2, h * 0.42f, w * 0.8f, h * 0.12f, 0xFFFFD54F.toInt())
        fitText(c, game.message, w / 2, h * 0.56f, w * 0.8f, h * 0.06f, Color.WHITE)
        fitText(c, "برای بازگشت لمس کنید", w / 2, h * 0.7f, w * 0.8f, h * 0.05f, 0xAAFFFFFF.toInt())
    }
}
