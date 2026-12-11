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
    var onOver: ((Int) -> Unit)? = null
    private var overSent = false

    private val STEP = 1f / 240f
    private var acc = 0f
    private var last = System.nanoTime()
    private var tAnim = 0f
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

    // چرخش توپ سفید (حالت حرفه‌ای)
    private var spinX = 0f
    private var spinY = 0f
    private var spinDrag = false
    private var consumed = false

    // حرکت زنده حریف
    private var rAim = false
    private var rDx = 1f
    private var rDy = 0f
    private var rPow = 0f
    private var lastSend = 0L
    private var hint = ""
    private var hintUntil = 0L

    private var scale = 1f
    private var ox = 0f
    private var oy = 0f
    private var top = 0f
    private val rail = 90f
    private val maxPull = 460f
    private var wgX = 0f
    private var wgY = 0f
    private var wgR = 0f

    // تنظیم دو مرحله‌ای: اول جهت چوب، بعد قدرت
    private var aAng = 0f
    private var dialOn = false
    private var dialPrev = 0f
    private var powerDrag = false
    private var aimReady = false
    private var pbX = 0f
    private var pbW = 0f
    private var pbT = 0f
    private var pbB = 0f
    private var lastAimMsg = ""
    var cueSkin: Profile.Item = Profile.cues[0]
    var tableSkin: Profile.Item = Profile.tables[0]
    var tableBmp: Bitmap? = null
    var tableCal: FloatArray? = null
    var cueBmp: Bitmap? = null
    // ابعاد تصویر میز در واحد منطقی (نسبت به گوشه جیب بالا-چپ)
    private var imgL = 0f
    private var imgT = 0f
    private var imgW = 0f
    private var imgH = 0f
    private var railL = 90f
    private var railT = 90f
    private var railR = 90f
    private var railB = 90f
    private var lastW = 0
    private var lastH = 0

    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.DEFAULT_BOLD
    }
    private val path = Path()
    private val dstR = RectF()

    private val COLORS = intArrayOf(
        0xFFF6F6F0.toInt(), 0xFFFFC107.toInt(), 0xFF1E5BD6.toInt(), 0xFFE53935.toInt(),
        0xFF7B1FA2.toInt(), 0xFFFF6F00.toInt(), 0xFF1B8E3E.toInt(), 0xFF8B1A1A.toInt(), 0xFF151515.toInt()
    )

    override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) {
        lastW = w; lastH = h
        relayout()
    }

    /** بعد از تعیین ظاهر میز هم صدا زده می‌شود */
    fun relayout() {
        val w = lastW
        val h = lastH
        if (w == 0 || h == 0) return
        val cal = tableCal
        if (tableBmp != null && cal != null) {
            imgW = T.W / (cal[2] - cal[0])
            imgH = T.H / (cal[3] - cal[1])
            imgL = -cal[0] * imgW
            imgT = -cal[1] * imgH
            railL = -imgL; railT = -imgT
            railR = imgW - railL - T.W; railB = imgH - railT - T.H
        } else {
            railL = rail; railT = rail; railR = rail; railB = rail
        }
        top = h * 0.16f
        val tw = T.W + railL + railR
        val th = T.H + railT + railB
        scale = min(w / tw, (h - top) / th)
        ox = (w - tw * scale) / 2 + railL * scale
        oy = top + ((h - top) - th * scale) / 2 + railT * scale
        val margin = w - (ox + (T.W + railR) * scale)
        wgR = min(h * 0.12f, margin * 0.42f).coerceAtLeast(36f)
        wgX = if (margin >= wgR * 2.2f) w - margin / 2f else w - wgR - 10f
        wgY = h * 0.64f
        pbW = max(w * 0.04f, 56f)
        pbX = max(w * 0.03f, 14f)
        pbT = top + h * 0.10f
        pbB = h - h * 0.10f
    }

    // ---------------- منطق ----------------

    private fun needsCall(): Boolean =
        game.pro && game.turn == local && game.group[local] != 0 &&
                game.remaining(game.group[local]) == 0 && game.balls[8].inPlay

    private fun authority() = mode == 0 || game.turn == local

    private fun update() {
        val now = System.nanoTime()
        var dt = (now - last) / 1e9f
        last = now
        if (dt > 0.05f) dt = 0.05f
        tAnim += dt
        game.tick(dt, waiting)

        if (game.shotActive) {
            acc += dt
            var moving = true
            while (acc >= STEP && moving) { moving = game.step(STEP); acc -= STEP }
            if (!moving) { acc = 0f; finishShot() }
        } else if (!game.over) {
            // پایان زمان مسابقه (میزبان/ربات تصمیم می‌گیرد)
            if (game.matchMax > 0 && game.matchLeft <= 0f && (mode == 0 || local == 0) && !waiting) {
                game.endByTime()
                if (mode == 1) BtLink.send("STATE|" + game.serialize())
            }
            // پایان زمان شلیک (نفری که نوبتش است تصمیم می‌گیرد)
            else if (game.shotMax > 0f && game.shotLeft <= 0f && !waiting && game.turn == local && robotShot == null) {
                game.timeoutFoul()
                aiming = false
                if (mode == 1) BtLink.send("STATE|" + game.serialize())
            } else if (mode == 0 && game.turn == 1) {
                robotThink(now)
            }
        }
        val myTurn = game.turn == local && !game.shotActive && !waiting && !game.over && robotShot == null
        if (myTurn && !game.inHand) {
            if (!aimReady) { initAim(); aimReady = true }
            aDx = cos(aAng); aDy = sin(aAng)
            if (mode == 1) {
                val msg = "AIM|$aDx|$aDy|$aPow"
                if (msg != lastAimMsg) { lastAimMsg = msg; sendThrottled(msg) }
            }
        } else {
            aimReady = false
        }
        if (game.over && !overSent) { overSent = true; onOver?.invoke(game.winner) }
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
            if (game.pro && sh.target == 8) game.calledPocket = sh.pocket
            robotShot = sh
            aDx = cos(sh.angle); aDy = sin(sh.angle); aPow = sh.power; aiming = true
            robotAt = now + 1_300_000_000L
        } else {
            robotShot = null; robotAt = 0L; aiming = false
            val sp = s.power * T.MAX_SPEED
            game.shoot(cos(s.angle) * sp, sin(s.angle) * sp)
            acc = 0f
        }
    }

    private fun fire(cue: Ball) {
        if (needsCall() && game.calledPocket == -1) {
            hint = "اول جیب توپ ۸ را انتخاب کن"
            hintUntil = System.nanoTime() + 2_500_000_000L
            aiming = false; aPow = 0f
            return
        }
        aDx = cos(aAng); aDy = sin(aAng)
        val sp = aPow * T.MAX_SPEED
        val vx = aDx * sp
        val vy = aDy * sp
        if (mode == 1) BtLink.send("SHOT|${cue.x}|${cue.y}|$vx|$vy|$spinX|$spinY")
        game.shoot(vx, vy, spinX, spinY)
        spinX = 0f; spinY = 0f
        aPow = 0f; aimReady = false
        acc = 0f
    }

    fun onMessage(line: String) {
        val parts = line.split("|")
        when (parts[0]) {
            "NAME" -> {
                names[1 - local] = parts.getOrElse(1) { "حریف" }
                if (local == 0) {
                    BtLink.send("CFG|${if (game.pro) 1 else 0}|${game.shotMax.toInt()}|${game.matchMax}")
                    BtLink.send("STATE|" + game.serialize())
                }
            }
            "CFG" -> game.configure(parts[1] == "1", parts[2].toInt(), parts[3].toInt())
            "AIM" -> { rAim = true; rDx = parts[1].toFloat(); rDy = parts[2].toFloat(); rPow = parts[3].toFloat() }
            "AIMOFF" -> rAim = false
            "PLACE" -> {
                val cue = game.balls[0]
                cue.x = parts[1].toFloat(); cue.y = parts[2].toFloat(); cue.inPlay = true
            }
            "CALL" -> game.calledPocket = parts[1].toInt()
            "SHOT" -> {
                rAim = false
                val cue = game.balls[0]
                cue.x = parts[1].toFloat(); cue.y = parts[2].toFloat(); cue.inPlay = true
                val sx = if (parts.size > 5) parts[5].toFloat() else 0f
                val sy = if (parts.size > 6) parts[6].toFloat() else 0f
                game.shoot(parts[3].toFloat(), parts[4].toFloat(), sx, sy)
                acc = 0f
            }
            "STATE" -> {
                rAim = false
                game.applyState(parts)
                waiting = false
                acc = 0f
            }
        }
    }

    // ---------------- ورودی ----------------

    private fun setSpin(x: Float, y: Float) {
        var sx = (x - wgX) / wgR
        var sy = -(y - wgY) / wgR
        val l = hypot(sx, sy)
        if (l > 0.9f) { sx *= 0.9f / l; sy *= 0.9f / l }
        spinX = sx; spinY = sy
    }

    private fun nearestPocket(tx: Float, ty: Float, thr: Float): Int {
        var best = -1
        var bd = thr
        for ((i, pk) in game.pockets.withIndex()) {
            val d = hypot(pk[0] - tx, pk[1] - ty)
            if (d < bd) { bd = d; best = i }
        }
        return best
    }

    /** جهت اولیه چوب: به سمت نزدیک‌ترین توپ هدف */
    private fun initAim() {
        val cue = game.balls[0]
        val grp = game.group[local]
        var best: Ball? = null
        var bd = 1e9f
        for (b in game.balls) {
            if (b.id == 0 || !b.inPlay) continue
            val ok = grp == 0 || game.typeOf(b.id) == grp || (b.id == 8 && game.remaining(grp) == 0)
            if (!ok) continue
            val d = hypot(b.x - cue.x, b.y - cue.y)
            if (d < bd) { bd = d; best = b }
        }
        val t = best
        aAng = if (t != null) atan2(t.y - cue.y, t.x - cue.x) else atan2(T.H / 2 - cue.y, T.W / 2 - cue.x)
        aPow = 0f
    }

    private fun sendThrottled(msg: String) {
        val now = System.nanoTime()
        if (now - lastSend > 60_000_000L) { lastSend = now; BtLink.send(msg) }
    }

    private fun inPowerZone(x: Float, y: Float) =
        x >= pbX - 30f && x <= pbX + pbW + 40f && y >= pbT - 40f && y <= pbB + 40f

    private fun setPower(y: Float) {
        aPow = ((y - pbT) / (pbB - pbT)).coerceIn(0f, 1f)
    }

    private fun placeAt(tx: Float, ty: Float) {
        val cue = game.balls[0]
        if (game.placeCue(tx, ty) && mode == 1) sendThrottled("PLACE|${cue.x}|${cue.y}")
    }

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
            MotionEvent.ACTION_DOWN -> {
                consumed = false; spinDrag = false; powerDrag = false; dialOn = false
                if (game.pro && !game.inHand && hypot(e.x - wgX, e.y - wgY) < wgR * 1.15f) {
                    spinDrag = true; setSpin(e.x, e.y)
                } else if (!game.inHand && inPowerZone(e.x, e.y)) {
                    powerDrag = true; setPower(e.y)
                } else if (needsCall() && nearestPocket(tx, ty, if (game.calledPocket == -1) 120f else 80f) >= 0) {
                    game.calledPocket = nearestPocket(tx, ty, 130f)
                    if (mode == 1) BtLink.send("CALL|${game.calledPocket}")
                    consumed = true
                } else if (game.inHand) {
                    placeAt(tx, ty)
                } else if (hypot(tx - cue.x, ty - cue.y) > 60f) {
                    dialOn = true
                    dialPrev = atan2(ty - cue.y, tx - cue.x)
                }
            }
            MotionEvent.ACTION_MOVE -> {
                if (spinDrag) setSpin(e.x, e.y)
                else if (powerDrag) setPower(e.y)
                else if (consumed) { }
                else if (game.inHand) placeAt(tx, ty)
                else if (dialOn) {
                    if (hypot(tx - cue.x, ty - cue.y) > 60f) {
                        val cur = atan2(ty - cue.y, tx - cue.x)
                        var d = cur - dialPrev
                        while (d > Math.PI) d -= (2 * Math.PI).toFloat()
                        while (d < -Math.PI) d += (2 * Math.PI).toFloat()
                        aAng += d
                        dialPrev = cur
                    }
                }
            }
            MotionEvent.ACTION_UP -> {
                if (spinDrag) spinDrag = false
                else if (powerDrag) {
                    powerDrag = false
                    if (aPow > 0.04f) fire(cue) else aPow = 0f
                } else if (!consumed && game.inHand) {
                    game.inHand = false
                    if (mode == 1) BtLink.send("PLACE|${cue.x}|${cue.y}")
                }
                dialOn = false; consumed = false
            }
            MotionEvent.ACTION_CANCEL -> {
                spinDrag = false; powerDrag = false; dialOn = false; consumed = false
                aPow = 0f
            }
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
        val humanAim = game.turn == local && !waiting && !game.shotActive && !game.over && !game.inHand && robotShot == null
        if (!game.shotActive && !game.over) {
            if (humanAim) drawAim(c, aDx, aDy, aPow, false)
            else if (mode == 0 && aiming && game.turn == 1) drawAim(c, aDx, aDy, aPow, false)
            else if (rAim && game.turn != local) drawAim(c, rDx, rDy, rPow, true)
        }
        c.restore()
        if (humanAim) drawPower(c)
        if (game.pro) drawSpinWidget(c)
        drawHud(c)
        if (game.over) drawOver(c)
        postInvalidateOnAnimation()
    }

    private fun drawBackdrop(c: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        p.reset(); p.isAntiAlias = true
        p.shader = LinearGradient(0f, 0f, 0f, h, intArrayOf(0xFF1A0A45.toInt(), 0xFF0A1740.toInt(), 0xFF050B1E.toInt()),
            floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, w, h, p)
        val cols = intArrayOf(0xFF7C4DFF.toInt(), 0xFF00B0FF.toInt(), 0xFFE040FB.toInt())
        for (k in 0..2) {
            val cx = w * (0.5f + 0.4f * sin(tAnim * 0.3f + k * 2.1f))
            val cy = h * (0.25f + 0.25f * k)
            p.reset(); p.isAntiAlias = true
            p.shader = RadialGradient(cx, cy, w * 0.45f, 0x44000000 or (cols[k] and 0xFFFFFF), cols[k] and 0xFFFFFF, Shader.TileMode.CLAMP)
            c.drawRect(0f, 0f, w, h, p)
        }
        p.shader = null
    }

    private fun drawTable(c: Canvas) {
        val tb = tableBmp
        if (tb != null) {
            p.reset(); p.isAntiAlias = true; p.isFilterBitmap = true
            dstR.set(imgL, imgT, imgL + imgW, imgT + imgH)
            c.drawBitmap(tb, null, dstR, p)
            // خط و نقطه‌های خیلی کم‌رنگ
            p.isFilterBitmap = false
            p.style = Paint.Style.STROKE; p.strokeWidth = 3f; p.color = 0x22FFFFFF
            c.drawLine(T.W * 0.25f, 40f, T.W * 0.25f, T.H - 40f, p)
            p.style = Paint.Style.FILL
            c.drawCircle(T.W * 0.25f, T.H / 2, 6f, p)
            c.drawCircle(T.W * 0.70f, T.H / 2, 6f, p)
            val pulse2 = 0.5f + 0.5f * sin(tAnim * 5f)
            for ((i, pk) in game.pockets.withIndex()) {
                if (i == game.calledPocket) {
                    p.style = Paint.Style.STROKE; p.strokeWidth = 10f
                    p.color = Color.argb((140 + 110 * pulse2).toInt(), 255, 214, 0)
                    c.drawCircle(pk[0], pk[1], T.PR * (1.05f + 0.25f * pulse2), p)
                } else if (needsCall() && game.calledPocket == -1) {
                    p.style = Paint.Style.STROKE; p.strokeWidth = 5f
                    p.color = Color.argb((60 + 90 * pulse2).toInt(), 255, 255, 255)
                    c.drawCircle(pk[0], pk[1], T.PR * 1.1f, p)
                }
            }
            return
        }
        p.reset(); p.isAntiAlias = true
        p.shader = LinearGradient(
            -rail, -rail, T.W + rail, T.H + rail,
            0xFF232A66.toInt(), 0xFF0B1030.toInt(), Shader.TileMode.CLAMP
        )
        c.drawRoundRect(-rail, -rail, T.W + rail, T.H + rail, 70f, 70f, p)
        p.shader = null
        p.style = Paint.Style.STROKE
        val neon = 0.6f + 0.4f * sin(tAnim * 2f)
        for (i in 4 downTo 1) {
            p.strokeWidth = i * 9f
            p.color = Color.argb((22 * neon).toInt(), 0, 229, 255)
            c.drawRoundRect(-rail, -rail, T.W + rail, T.H + rail, 70f, 70f, p)
        }
        p.strokeWidth = 5f; p.color = 0xFF40C4FF.toInt()
        c.drawRoundRect(-rail + 4, -rail + 4, T.W + rail - 4, T.H + rail - 4, 66f, 66f, p)
        p.reset(); p.isAntiAlias = true
        p.shader = RadialGradient(
            T.W / 2, T.H / 2, T.W * 0.62f,
            tableSkin.c1, tableSkin.c2, Shader.TileMode.CLAMP
        )
        c.drawRect(0f, 0f, T.W, T.H, p)
        p.shader = null
        p.style = Paint.Style.STROKE; p.strokeWidth = 30f; p.color = darker(tableSkin.c2)
        c.drawRect(15f, 15f, T.W - 15f, T.H - 15f, p)
        p.strokeWidth = 3f; p.color = 0x33FFFFFF
        c.drawLine(T.W * 0.25f, 30f, T.W * 0.25f, T.H - 30f, p)
        p.style = Paint.Style.FILL
        c.drawCircle(T.W * 0.25f, T.H / 2, 7f, p)
        c.drawCircle(T.W * 0.70f, T.H / 2, 7f, p)
        p.color = 0xFF9FE8FF.toInt()
        for (i in 1..7) if (i != 4) {
            val x = T.W * i / 8
            c.drawCircle(x, -rail / 2, 7f, p); c.drawCircle(x, T.H + rail / 2, 7f, p)
        }
        for (i in 1..3) {
            val y = T.H * i / 4
            c.drawCircle(-rail / 2, y, 7f, p); c.drawCircle(T.W + rail / 2, y, 7f, p)
        }
        val pulse = 0.5f + 0.5f * sin(tAnim * 5f)
        for ((i, pk) in game.pockets.withIndex()) {
            p.style = Paint.Style.FILL
            p.color = 0xFF000000.toInt()
            c.drawCircle(pk[0], pk[1], T.PR * 0.92f, p)
            p.style = Paint.Style.STROKE; p.strokeWidth = 7f; p.color = 0xFF40C4FF.toInt()
            c.drawCircle(pk[0], pk[1], T.PR * 0.92f, p)
            if (i == game.calledPocket) {
                p.strokeWidth = 10f
                p.color = Color.argb((140 + 110 * pulse).toInt(), 255, 214, 0)
                c.drawCircle(pk[0], pk[1], T.PR * (1.05f + 0.25f * pulse), p)
                p.strokeWidth = 5f; p.color = 0xFFFFD54F.toInt()
                c.drawCircle(pk[0], pk[1], T.PR * 0.92f, p)
            } else if (needsCall() && game.calledPocket == -1) {
                p.strokeWidth = 5f
                p.color = Color.argb((60 + 90 * pulse).toInt(), 255, 255, 255)
                c.drawCircle(pk[0], pk[1], T.PR * 1.1f, p)
            }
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

    /** خط هدف و چوب؛ remote = حرکت زنده حریف (رنگ نارنجی). */
    private fun drawAim(c: Canvas, dx: Float, dy: Float, pw: Float, remote: Boolean) {
        val cue = game.balls[0]
        if (!cue.inPlay) return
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
        val lineCol = if (remote) 0xCCFFB74D.toInt() else 0xCCFFFFFF.toInt()

        p.reset(); p.isAntiAlias = true
        p.style = Paint.Style.STROKE; p.strokeWidth = 5f; p.color = lineCol
        p.pathEffect = DashPathEffect(floatArrayOf(22f, 16f), -tAnim * 60f)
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
        val back = T.R + 16f + pw * 320f
        val sx = cue.x - dx * back
        val sy = cue.y - dy * back
        val cb = cueBmp
        if (!remote && cb != null) {
            val len = 1500f
            val cw = len * 0.042f
            c.save()
            c.translate(sx, sy)
            c.rotate(Math.toDegrees(atan2(dx, -dy).toDouble()).toFloat())
            dstR.set(-cw / 2, 0f, cw / 2, len)
            p.reset(); p.isAntiAlias = true; p.isFilterBitmap = true
            c.drawBitmap(cb, null, dstR, p)
            c.restore()
            return
        }
        p.reset(); p.isAntiAlias = true
        p.style = Paint.Style.STROKE; p.strokeCap = Paint.Cap.ROUND; p.strokeWidth = 18f
        p.color = if (remote) 0xFFB0BEC5.toInt() else cueSkin.c1
        c.drawLine(sx, sy, sx - dx * 1000f, sy - dy * 1000f, p)
        p.color = if (remote) 0xFFFF9800.toInt() else cueSkin.c2
        c.drawLine(sx, sy, sx - dx * 26f, sy - dy * 26f, p)
    }

    private fun drawPower(c: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        p.reset(); p.isAntiAlias = true
        p.color = 0x55FFFFFF
        c.drawRoundRect(pbX, pbT, pbX + pbW, pbB, pbW / 2, pbW / 2, p)
        val ky = pbT + (pbB - pbT) * aPow
        p.shader = LinearGradient(0f, pbT, 0f, pbB, 0xFF00E676.toInt(), 0xFFFF1744.toInt(), Shader.TileMode.CLAMP)
        c.drawRoundRect(pbX, pbT, pbX + pbW, max(ky, pbT + pbW / 2), pbW / 2, pbW / 2, p)
        p.shader = null
        p.style = Paint.Style.STROKE; p.strokeWidth = 3f; p.color = 0x88FFFFFF.toInt()
        for (i in 0..4) { val y = pbT + (pbB - pbT) * i / 4f; c.drawLine(pbX + pbW, y, pbX + pbW + 14f, y, p) }
        p.style = Paint.Style.FILL
        p.color = Color.WHITE
        c.drawCircle(pbX + pbW / 2, ky, pbW * 0.72f, p)
        p.color = if (powerDrag) 0xFFFF1744.toInt() else 0xFF00B0FF.toInt()
        c.drawCircle(pbX + pbW / 2, ky, pbW * 0.5f, p)
        fitText(c, "قدرت", pbX + pbW / 2, pbT - h * 0.05f, pbW * 2.4f, h * 0.04f, Color.WHITE)
        fitText(c, "بکش پایین", pbX + pbW / 2, pbB + h * 0.045f, pbW * 2.6f, h * 0.035f, 0xAAFFFFFF.toInt())
    }

    private fun drawSpinWidget(c: Canvas) {
        val mine = game.turn == local && !game.shotActive && !waiting
        p.reset(); p.isAntiAlias = true
        p.color = 0x33000000
        c.drawCircle(wgX + 4f, wgY + 6f, wgR, p)
        p.shader = RadialGradient(wgX - wgR * 0.3f, wgY - wgR * 0.3f, wgR * 1.4f,
            0xFFFFFFFF.toInt(), 0xFFBFC8D0.toInt(), Shader.TileMode.CLAMP)
        c.drawCircle(wgX, wgY, wgR, p)
        p.shader = null
        p.style = Paint.Style.STROKE
        p.strokeWidth = if (mine) 5f else 2f
        p.color = if (mine) 0xFF00E5FF.toInt() else 0x55FFFFFF
        c.drawCircle(wgX, wgY, wgR, p)
        p.strokeWidth = 2f; p.color = 0x55000000
        c.drawLine(wgX - wgR, wgY, wgX + wgR, wgY, p)
        c.drawLine(wgX, wgY - wgR, wgX, wgY + wgR, p)
        p.style = Paint.Style.FILL
        p.color = 0xFFE53935.toInt()
        c.drawCircle(wgX + spinX * wgR, wgY - spinY * wgR, wgR * 0.16f, p)
        fitText(c, "چرخش", wgX, wgY - wgR - height * 0.04f, wgR * 2f, height * 0.04f, Color.WHITE)
    }

    private fun darker(col: Int): Int {
        val r = (Color.red(col) * 0.75f).toInt()
        val g = (Color.green(col) * 0.75f).toInt()
        val b = (Color.blue(col) * 0.75f).toInt()
        return Color.rgb(r, g, b)
    }

    private fun fitText(c: Canvas, s: String, x: Float, y: Float, maxW: Float, size: Float, color: Int) {
        tp.color = color
        tp.textSize = size
        val w = tp.measureText(s)
        if (w > maxW) tp.textSize = size * maxW / w
        c.drawText(s, x, y + tp.textSize * 0.35f, tp)
    }

    private fun clockText(sec: Int): String {
        val s = max(0, sec)
        val r = s % 60
        return "${s / 60}:${if (r < 10) "0" else ""}$r"
    }

    private fun drawHud(c: Canvas) {
        val w = width.toFloat()
        val cw = w * 0.30f
        val ch = top * 0.80f
        val m = top * 0.10f
        val pulse = 0.5f + 0.5f * sin(tAnim * 6f)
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
            fitText(c, names[i], x + cw * 0.46f, m + ch * 0.32f, cw * 0.6f, ch * 0.30f, Color.WHITE)
            // ساعت شلیک
            if (act && game.shotMax > 0f) {
                val frac = (game.shotLeft / game.shotMax).coerceIn(0f, 1f)
                val urgent = game.shotLeft < 8f && !game.shotActive
                val col = when {
                    urgent -> Color.argb((150 + 105 * pulse).toInt(), 255, 82, 82)
                    frac < 0.5f -> 0xFFFFC107.toInt()
                    else -> 0xFF00E676.toInt()
                }
                fitText(c, ceil(game.shotLeft).toInt().toString(), x + cw * 0.86f, m + ch * 0.32f, cw * 0.18f, ch * 0.30f, col)
                p.reset(); p.isAntiAlias = true
                p.color = 0x33FFFFFF
                c.drawRoundRect(x + ch * 0.2f, m + ch * 0.93f - 7f, x + cw - ch * 0.2f, m + ch * 0.93f, 4f, 4f, p)
                p.color = col
                c.drawRoundRect(x + ch * 0.2f, m + ch * 0.93f - 7f, x + ch * 0.2f + (cw - ch * 0.4f) * frac, m + ch * 0.93f, 4f, 4f, p)
            }
            val g = game.group[i]
            if (g == 0) {
                fitText(c, "گروه: نامشخص", x + cw / 2, m + ch * 0.68f, cw * 0.88f, ch * 0.22f, 0xAAFFFFFF.toInt())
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
                    c.drawCircle(cx, m + ch * 0.68f, rr, p)
                    if (id > 8) {
                        p.style = Paint.Style.STROKE; p.strokeWidth = 3f; p.color = Color.WHITE
                        p.alpha = if (game.balls[id].inPlay) 255 else 60
                        c.drawCircle(cx, m + ch * 0.68f, rr, p)
                    }
                }
            }
        }
        // وسط: برچسب حالت + ساعت مسابقه + پیام
        val centerW = w - 2 * cw - 4 * m
        val tag = (if (game.pro) "حرفه‌ای" else "ساده") +
                (if (game.matchMax > 0) "  •  ${clockText(ceil(game.matchLeft).toInt())}" else "")
        fitText(c, tag, w / 2, top * 0.22f, centerW, top * 0.20f, if (game.pro) 0xFFFF80AB.toInt() else 0xFF80D8FF.toInt())

        var t = game.message
        val nowN = System.nanoTime()
        if (hint.isNotEmpty() && nowN < hintUntil) {
            t = hint
        } else if (!game.over && !game.shotActive) {
            val who = names[game.turn]
            val st = when {
                waiting -> "در انتظار حریف…"
                mode == 0 && game.turn == 1 -> "ربات فکر می‌کند…"
                needsCall() && game.calledPocket == -1 -> "جیب توپ ۸ را انتخاب کن"
                game.inHand && game.turn == local -> "توپ سفید را قرار بده"
                game.inHand -> "$who توپ در دست دارد"
                game.turn == local -> "جهت چوب را بچرخان، بعد قدرت را بکش پایین و رها کن"
                else -> "نوبت $who"
            }
            t = if (t.isNotEmpty()) "$t — $st" else st
        }
        if (t.isNotEmpty()) fitText(c, t, w / 2, top * 0.6f, centerW, top * 0.26f, 0xFFFFE082.toInt())
    }


    private fun drawOver(c: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        p.reset(); p.color = 0xBB000000.toInt()
        c.drawRect(0f, 0f, w, h, p)
        val title = if (game.winner in 0..1) "🏆 ${names[game.winner]} برنده شد!" else "مساوی شد"
        fitText(c, title, w / 2, h * 0.42f, w * 0.8f, h * 0.12f, 0xFFFFD54F.toInt())
        fitText(c, game.message, w / 2, h * 0.56f, w * 0.8f, h * 0.06f, Color.WHITE)
        fitText(c, "برای بازگشت لمس کنید", w / 2, h * 0.7f, w * 0.8f, h * 0.05f, 0xAAFFFFFF.toInt())
    }
}
