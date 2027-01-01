package com.billiards

import android.content.Context
import android.graphics.*
import android.view.MotionEvent
import android.view.View
import kotlin.math.*

/**
 * صفحه بازی: میز برداری با کیفیت بالا، توپ‌های سه‌بعدی با چرخش واقعی، سایه نرم، چوب تصویری،
 * پیش‌نمایش مسیر حرفه‌ای، ساعت شلیک، آواتار بازیکن‌ها، افکت‌های ذره‌ای و صدا.
 */
class GameView(
    ctx: Context,
    private val mode: Int,        // 0 = ربات ، 1 = بلوتوث
    private val level: Int,
    private val local: Int,       // شماره بازیکن این گوشی
    private val names: Array<String>,
    private val avatars: IntArray
) : View(ctx) {

    val game = Game()
    var onExit: (() -> Unit)? = null
    var onFeedback: ((Int) -> Unit)? = null
    var onOver: ((Int) -> Unit)? = null
    var tableStyle: TableArt.Style = TableArt.styles[0]
    var cueStyle: CueArt.Style = CueArt.styles[0]
    var guideMode = 1            // 0 بدون نشانه‌گیری ، 1 راهنمای ضربه (سخت‌تر: کوتاه و بدون بازتاب)
    private var overSent = false

    private val STEP = 1f / 600f
    private var acc = 0f
    private var settle = 0f
    private var last = System.nanoTime()
    private var tAnim = 0f
    private var waiting = false
    private var aiming = false
    private var aDx = 1f
    private var aDy = 0f
    private var aPow = 0f
    private var aAng = 0f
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
    private var freeMove = false   // توپ سفید تا قبل از ضربه قابل جابجایی است
    private var moveDrag = false
    private var dialOn = false
    private var dialPrev = 0f
    private var powerDrag = false
    private var aimReady = false
    private var lastAimMsg = ""

    // ضربه در حال انجام (انیمیشن چوب)
    private var pend: FloatArray? = null
    private var pendT = 0f
    private var pendBack = 0f

    // حرکت زنده حریف
    private var rAim = false
    private var rDx = 1f
    private var rDy = 0f
    private var rPow = 0f
    private var lastSend = 0L
    private val aimOut = StringBuilder()
    private var aimSample = 0L
    private var aimFlush = 0L
    private val aimIn = ArrayDeque<FloatArray>()
    private var aimNext = 0L
    private var hint = ""
    private var hintUntil = 0L

    // چیدمان
    private var scale = 1f
    private var ox = 0f
    private var oy = 0f
    private var tLeft = 0f
    private var tTop = 0f
    private var top = 0f
    private var wgX = 0f
    private var wgY = 0f
    private var wgR = 0f
    private var pbX = 0f
    private var pbW = 0f
    private var pbT = 0f
    private var pbB = 0f
    private var lastW = 0
    private var lastH = 0
    private var bot = 0f
    private var full = ctx.getSharedPreferences("b", Context.MODE_PRIVATE).getBoolean("full", false)
    private var fsL = 0f
    private var fsT = 0f
    private var fsR = 0f
    private var talkU = 0f
    private var fsB = 0f
    private var fsDownIn = false

    // گفتگو (پیام سریع)
    private var chL = 0f
    private var chT = 0f
    private var chR = 0f
    private var chB = 0f
    private var chatOpen = false

    // چیدمان دلخواه: ۰ قدرت، ۱ چرخش، ۲ گفتگو، ۳ تمام صفحه
    var editHud = false
    private val hudStore = context.getSharedPreferences("b", 0)
    private val hud = HashMap<String, FloatArray>()
    private var sel = 2
    private var dragX = 0f
    private var dragY = 0f
    private var dragging = false
    private val editButtons = Array(5) { android.graphics.RectF() }
    private var chatDownIn = false
    private val chatMsg = arrayOf("", "")
    private val chatUntil = longArrayOf(0L, 0L)
    private var robotChatAt = 0L
    val phrases = arrayOf("سلام 👋", "بزن بریم!", "ضربه عالی 👏", "شانس آوردی 😅",
        "خسته نباشی", "عجله نکن ⏳", "ای بابا 😬", "بازی خوبی بود 🤝")
    private var artStarted = false

    // تماس و پیام دلخواه (فقط بازی دونفره)
    /** ۰ = خاموش ، ۱ = در حال زنگ زدن ، ۲ = وصل */
    var callState = 0
    var micMuted = false
    var deaf = false
    var voiceSec = 10
    var recAt = 0L
    var peerMuted = false
    @Volatile var recording = false
    var onTalk: ((Boolean) -> Unit)? = null
    private val talkRect = RectF()
    private var talking = false
    var onCallTap: (() -> Unit)? = null
    var onMuteTap: (() -> Unit)? = null
    var onTypeChat: (() -> Unit)? = null
    var onVoice: ((List<String>) -> Unit)? = null
    var hideOpp = false
    var onChatLine: ((Boolean, String) -> Unit)? = null
    var onExitTap: (() -> Unit)? = null
    private val exitRect = RectF()
    private val callRect = RectF()
    private val muteRect = RectF()
    private var callDown = 0

    // منابع گرافیکی
    @Volatile private var tableBmp: Bitmap? = null
    @Volatile private var cueBmp: Bitmap? = null
    @Volatile private var oppCueBmp: Bitmap? = null   // چوبی که حریف (بلوتوث) انتخاب کرده
    private var tickAcc = 0f
    @Volatile private var bgBmp: Bitmap? = null
    private val renderer = BallRenderer(72)
    private val sprites = Array(16) { renderer.newBitmap() }
    private val hudSprites = Array(16) { renderer.newBitmap() }
    private val shadowBmp: Bitmap = makeShadow()
    private val ident = floatArrayOf(1f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 1f)

    // رنگ و ابزار
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val bp = Paint(Paint.ANTI_ALIAS_FLAG).apply { isFilterBitmap = true }
    private val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; typeface = Typeface.DEFAULT_BOLD }
    private val rf = RectF()
    private val path = Path()

    // ذرات و بنر
    private class Pt(var x: Float, var y: Float, var vx: Float, var vy: Float, var life: Float, val max: Float, val col: Int, val sz: Float)
    private val pts = ArrayList<Pt>()
    private var lastMsg = ""
    private var bannerText = ""
    private var bannerT = 99f
    private var bannerBad = false

    init {
        for (i in 0..15) {
            renderer.render(i, game.balls[i].rot, sprites[i])
            renderer.render(i, ident, hudSprites[i])
        }
        Sfx.init(ctx)
    }

    private fun makeShadow(): Bitmap {
        val s = 64
        val b = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val c = Canvas(b)
        val pp = Paint(Paint.ANTI_ALIAS_FLAG)
        pp.shader = RadialGradient(s / 2f, s / 2f, s / 2f, intArrayOf(0xCC000000.toInt(), 0x77000000, 0x00000000),
            floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP)
        c.drawCircle(s / 2f, s / 2f, s / 2f, pp)
        return b
    }

    // ------------------------------------------------------------------ چیدمان
    override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) {
        lastW = w; lastH = h
        layout()
        if (!artStarted) { artStarted = true; buildArt() }
    }

    private fun toggleFull() {
        full = !full
        context.getSharedPreferences("b", Context.MODE_PRIVATE).edit().putBoolean("full", full).apply()
        layout()
        tableBmp = null
        buildArt()
        Sfx.play(Sfx.UI, 0.6f, 1.2f)
    }

    private fun layout() {
        val w = lastW; val h = lastH
        if (w <= 0 || h <= 0) return
        top = if (full) 0f else h * 0.14f
        bot = if (full) 0f else h * 0.155f
        val fr = TableArt.FR
        val tw = T.W + 2 * fr
        val th = T.H + 2 * fr
        val availH = h - top - bot
        scale = min((if (full) w * 0.98f else w * 0.84f) / tw, availH / th)
        tLeft = (w - tw * scale) / 2f
        tTop = top + (availH - th * scale) / 2f
        ox = tLeft + fr * scale
        oy = tTop + fr * scale
        val margin = tLeft
        wgR = min(h * 0.11f, max(margin * 0.42f, h * 0.06f)).coerceAtLeast(40f)
        wgX = if (margin >= wgR * 2.3f) w - margin / 2f else w - wgR * 1.3f - 12f
        wgY = top + availH * 0.04f + wgR * 1.35f
        chL = wgX - wgR; chR = wgX + wgR
        chT = wgY + wgR * 1.25f + wgR * 0.14f
        chB = chT + wgR * 1.1f
        pbW = min(max(w * 0.035f, 46f), 84f)
        pbX = if (tLeft >= pbW * 2.6f) tLeft / 2f - pbW / 2f else 12f
        pbT = top + h * 0.11f
        pbB = h - bot - h * 0.10f
        fsL = wgX - wgR * 1.25f; fsR = wgX + wgR * 1.25f
        talkU = min(wgR * 0.8f, (h - bot - chB) / 5.7f)
        fsT = chB + talkU * 0.15f; fsB = fsT + talkU * 1.45f
    }

    private fun buildArt() {
        val st = tableStyle; val cs = cueStyle; val sc = scale; val w = lastW; val h = lastH
        Thread {
            try {
                val tb = TableArt.render(context, st, sc)
                val cb = CueArt.render(context, cs)
                val bg = makeBackground(w, h)
                post { tableBmp = tb; cueBmp = cb; bgBmp = bg; invalidate() }
            } catch (e: Throwable) { }
        }.start()
    }

    private fun makeBackground(w: Int, h: Int): Bitmap {
        val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(b)
        val pp = Paint(Paint.ANTI_ALIAS_FLAG)
        val ar = Assets.get(context, "arena")
        if (ar != null) {
            val srcH = (ar.width * h.toFloat() / w).toInt().coerceIn(100, ar.height)
            val y0 = (ar.height * 0.07f).toInt().coerceAtMost(ar.height - srcH)
            pp.isFilterBitmap = true
            c.drawBitmap(ar, Rect(0, y0, ar.width, y0 + srcH), Rect(0, 0, w, h), pp)
            pp.shader = null
            pp.color = 0x99040A1C.toInt()
            c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), pp)
            pp.shader = RadialGradient(w / 2f, h * 0.55f, max(w, h) * 0.75f, 0x00000000, 0xAA000000.toInt(), Shader.TileMode.CLAMP)
            c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), pp)
            return b
        }
        pp.shader = LinearGradient(0f, 0f, 0f, h.toFloat(), intArrayOf(0xFF1A0A45.toInt(), 0xFF0A1740.toInt(), 0xFF040A1C.toInt()),
            floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), pp)
        val cols = intArrayOf(0xFF7C4DFF.toInt(), 0xFF00B0FF.toInt(), 0xFFE040FB.toInt(), 0xFF1DE9B6.toInt())
        val r = java.util.Random(21)
        for (i in 0 until 26) {
            val x = r.nextFloat() * w; val y = r.nextFloat() * h * 0.7f
            val rad = h * (0.04f + r.nextFloat() * 0.10f)
            val col = cols[r.nextInt(cols.size)]
            pp.shader = RadialGradient(x, y, rad, (col and 0xFFFFFF) or 0x40000000, col and 0xFFFFFF, Shader.TileMode.CLAMP)
            c.drawCircle(x, y, rad, pp)
        }
        pp.shader = RadialGradient(w / 2f, h * 0.55f, max(w, h) * 0.75f, 0x00000000, 0xAA000000.toInt(), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), pp)
        return b
    }

    // ------------------------------------------------------------------ منطق
    private fun needsCall(): Boolean =
        game.pro && game.turn == local && game.group[local] != 0 &&
                game.remaining(game.group[local]) == 0 && game.balls[8].inPlay

    /** تیک‌تاک ده ثانیه‌ی آخر (زمان مسابقه یا زمان ضربه): هر چه زمان کمتر شود تندتر و زیرتر می‌شود */
    private fun updateTick(dt: Float) {
        var left = -1f
        if (game.matchMax > 0 && game.matchLeft > 0f) left = game.matchLeft
        if (game.shotMax > 0f && game.shotLeft > 0f && game.turn == local && !game.shotActive) {
            left = if (left < 0f) game.shotLeft else min(left, game.shotLeft)
        }
        if (left <= 0f || left > 10f || game.over || waiting) { tickAcc = 0f; return }
        tickAcc -= dt
        if (tickAcc <= 0f) {
            val k = (left / 10f).coerceIn(0f, 1f)
            Sfx.play(Sfx.TICK, 0.45f + 0.5f * (1f - k), 0.9f + 0.55f * (1f - k))
            tickAcc = 0.22f + 0.78f * k
        }
    }

    /** توپ سفید قابل جابجایی است: شروع بازی (پشت خط) یا بعد از خطا، تا وقتی به توپ ضربه نزده‌ای */
    private fun canMoveCue(): Boolean = game.turn == local && !waiting && !(mode == 1 && Online.paused) && !game.shotActive && !game.over &&
            robotShot == null && pend == null && (game.breakShot || freeMove)

    private fun humanAim() = game.turn == local && !waiting && !(mode == 1 && Online.paused) && !game.shotActive && !game.over &&
            !game.inHand && robotShot == null && pend == null

    private fun burst(x: Float, y: Float, n: Int, col: Int, spd: Float, sz: Float) {
        for (i in 0 until n) {
            val a = rnd.nextFloat() * 6.283f
            val s = spd * (0.3f + rnd.nextFloat())
            pts.add(Pt(x, y, cos(a) * s, sin(a) * s, 0.5f + rnd.nextFloat() * 0.6f, 1.1f, col, sz * (0.5f + rnd.nextFloat())))
        }
    }

    /** وقتی برنامه در پس‌زمینه است، بازی آنلاین همچنان جلو می‌رود تا حریف منتظر نماند */
    fun pump() = update()

    private fun update() {
        val now = System.nanoTime()
        var dt = (now - last) / 1e9f
        last = now
        if (dt > 0.05f) dt = 0.05f
        tAnim += dt
        val frozen = mode == 1 && Online.paused
        game.tick(dt, waiting || frozen)
        if (game.turn != local || game.shotActive || game.over) freeMove = false
        else if (game.inHand) freeMove = true
        updateTick(dt)

        // ضربه در حال انجام: چوب به جلو می‌رود و بعد توپ حرکت می‌کند
        val pd = pend
        if (pd != null) {
            pendT += dt
            if (pendT >= 0.10f) {
                pend = null
                if (mode == 1) BtLink.send("SHOT|${game.balls[0].x}|${game.balls[0].y}|${pd[0]}|${pd[1]}|${pd[2]}|${pd[3]}")
                game.shoot(pd[0], pd[1], pd[2], pd[3])
                val cb = game.balls[0]
                burst(cb.x, cb.y, 10, 0xFF8FB8FF.toInt(), 140f, 4f)
                acc = 0f; settle = 0f
            }
        }

        if (game.shotActive) {
            acc += dt
            var moving = true
            while (acc >= STEP && moving) { moving = game.step(STEP); acc -= STEP }
            if (moving) settle = 0f
            else {
                settle += dt
                if (settle >= 0.35f) { acc = 0f; settle = 0f; finishShot() }
            }
        } else if (!game.over) {
            if (game.matchMax > 0 && game.matchLeft <= 0f && (mode == 0 || local == 0) && !waiting && !frozen) {
                game.endByTime()
                if (mode == 1) BtLink.send("STATE|" + game.serialize())
            } else if (game.shotMax > 0f && game.shotLeft <= 0f && !waiting && !frozen && game.turn == local && robotShot == null && pend == null) {
                game.timeoutFoul()
                if (mode == 1) BtLink.send("STATE|" + game.serialize())
            } else if (mode == 0 && game.turn == 1) {
                robotThink(now)
            }
        }

        // جهت اولیه و ارسال زنده هدف
        if (humanAim()) {
            if (!aimReady) { initAim(); aimReady = true }
            aDx = cos(aAng); aDy = sin(aAng)
            if (mode == 1) {
                val msg = "AIM|$aDx|$aDy|$aPow"
                if (BtLink.remote == null) {
                    if (msg != lastAimMsg) { lastAimMsg = msg; sendThrottled(msg) }
                } else {
                    val now = System.nanoTime()
                    if (msg != lastAimMsg && now - aimSample > 100_000_000L) {
                        aimSample = now; lastAimMsg = msg; aimOut.append("|$aDx|$aDy|$aPow")
                    }
                    if (aimOut.isNotEmpty() && now - aimFlush > 300_000_000L) {
                        aimFlush = now; BtLink.send("AIMS$aimOut"); aimOut.setLength(0)
                    }
                }
            }
        } else if (!(game.turn == local && !game.over && pend != null)) aimReady = false

        if (!humanAim()) aimOut.setLength(0)
        // پخش روانِ حرکت چوب حریف
        if (aimIn.isNotEmpty() && System.nanoTime() >= aimNext) {
            aimNext = System.nanoTime() + 100_000_000L
            val a = aimIn.removeFirst(); rAim = true; rDx = a[0]; rDy = a[1]; rPow = a[2]
        }

        // رویدادهای صوتی
        if (game.events.isNotEmpty()) {
            for (e in game.events) {
                when (e.type) {
                    0 -> Sfx.play(Sfx.CLICK, (e.mag / 3500f + 0.15f), 0.92f + rnd.nextFloat() * 0.16f)
                    1 -> Sfx.play(Sfx.RAIL, (e.mag / 3000f + 0.12f), 0.95f + rnd.nextFloat() * 0.1f)
                    2 -> Sfx.play(Sfx.POCKET, 0.9f, 1f)
                    3 -> Sfx.play(Sfx.CUE, (e.mag / 6500f + 0.3f), 0.95f + rnd.nextFloat() * 0.1f)
                }
            }
            game.events.clear()
        }
        // افتادن توپ‌ها در جیب
        for (b in game.balls) if (b.sinkT >= 0f) {
            b.sinkT += dt
            if (b.sinkT > 0.42f) b.sinkT = -2f
        }
        // ذرات
        val it = pts.iterator()
        while (it.hasNext()) {
            val q = it.next()
            q.life -= dt
            if (q.life <= 0f) { it.remove(); continue }
            q.x += q.vx * dt; q.y += q.vy * dt
            q.vx *= (1f - 2.2f * dt); q.vy *= (1f - 2.2f * dt)
        }
        if (game.pocketEvent != seenPocket) {
            seenPocket = game.pocketEvent; onFeedback?.invoke(1)
            for (b in game.balls) if (b.sinkT in 0f..0.05f && b.sinkPocket >= 0) {
                val pk = game.pockets[b.sinkPocket]
                burst(pk[0] * 0.6f + b.x * 0.4f, pk[1] * 0.6f + b.y * 0.4f, 16, 0xFFFFE082.toInt(), 260f, 5f)
            }
        }
        if (game.foulEvent != seenFoul) { seenFoul = game.foulEvent; onFeedback?.invoke(2); Sfx.play(Sfx.FOUL, 0.8f, 1f) }
        if (game.message != lastMsg) {
            lastMsg = game.message
            if (lastMsg.isNotEmpty()) { bannerText = lastMsg; bannerT = 0f; bannerBad = lastMsg.startsWith("خطا") || lastMsg.contains("غیرمجاز") }
        }
        bannerT += dt
        if (game.over && !overSent) {
            overSent = true; onOver?.invoke(game.winner)
            Sfx.play(Sfx.WIN, 0.9f, 1f)
            for (i in 0 until 5) burst(T.W * (0.2f + 0.15f * i), T.H * 0.4f, 24, intArrayOf(0xFFFFD54F.toInt(), 0xFFFF5252.toInt(), 0xFF40C4FF.toInt(), 0xFF69F0AE.toInt(), 0xFFE040FB.toInt())[i], 520f, 7f)
        }
        // به‌روزرسانی تصویر توپ‌های متحرک
        for (i in 0..15) {
            val b = game.balls[i]
            if ((b.inPlay && b.isMoving()) || b.sinkT >= 0f) renderer.render(i, b.rot, sprites[i])
        }
    }

    private fun finishShot() {
        val mine = mode == 0 || game.shooter == local
        if (mine) {
            game.resolve()
            if (mode == 1) BtLink.send("STATE|" + game.serialize())
        } else waiting = true
    }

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

    private fun robotThink(now: Long) {
        if (robotAt == 0L) { robotAt = now + 1_100_000_000L; return }
        if (now < robotAt) return
        val s = robotShot
        if (s == null) {
            val sh = Robot.choose(game, level, rnd)
            if (game.inHand) { game.placeCue(sh.cx, sh.cy); game.inHand = false }
            if (game.pro && sh.target == 8) game.calledPocket = sh.pocket
            robotShot = sh
            aAng = sh.angle; aDx = cos(sh.angle); aDy = sin(sh.angle); aPow = sh.power; aiming = true
            robotAt = now + 1_400_000_000L
        } else {
            robotShot = null; robotAt = 0L; aiming = false
            val sp = T.speedFor(s.power)
            pend = floatArrayOf(cos(s.angle) * sp, sin(s.angle) * sp, 0f, 0f)
            pendT = 0f; pendBack = T.R + 14f + s.power * 280f
        }
    }

    private fun fire(cue: Ball) {
        if (needsCall() && game.calledPocket == -1) {
            hint = "اول جیب توپ ۸ را انتخاب کن"
            hintUntil = System.nanoTime() + 2_500_000_000L
            aPow = 0f
            return
        }
        aDx = cos(aAng); aDy = sin(aAng)
        val sp = T.speedFor(aPow)
        pend = floatArrayOf(aDx * sp, aDy * sp, spinX * 0.6f, spinY * 0.6f)
        pendT = 0f; pendBack = T.R + 14f + aPow * 280f
        spinX = 0f; spinY = 0f
        aPow = 0f
    }

    fun onMessage(line: String) {
        val parts = line.split("|")
        when (parts[0]) {
            "LV" -> {
                val lv = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(1, 9999) ?: return
                names[1 - local] = names[1 - local].substringBefore(" • ") + " • سطح $lv"
            }
            "PIC" -> {
                val data = android.util.Base64.decode(parts.getOrElse(1) { "" }, android.util.Base64.DEFAULT)
                val o = android.graphics.BitmapFactory.Options()
                o.inJustDecodeBounds = true
                android.graphics.BitmapFactory.decodeByteArray(data, 0, data.size, o)
                if (o.outWidth !in 1..256 || o.outHeight !in 1..256) return
                o.inJustDecodeBounds = false
                AvatarArt.oppPhoto = android.graphics.BitmapFactory.decodeByteArray(data, 0, data.size, o) ?: return
                avatars[1 - local] = -2
            }
            "NAME" -> {
                names[1 - local] = parts.getOrElse(1) { "حریف" }
                if (parts.size > 2) avatars[1 - local] = (parts[2].toIntOrNull() ?: 0).coerceIn(0, AvatarArt.COUNT - 1)
                if (parts.size > 3) {
                    val cs = CueArt.styleOf(parts[3])
                    Thread {
                        try { val b = CueArt.render(context, cs); post { oppCueBmp = b; invalidate() } } catch (e: Throwable) { }
                    }.start()
                }
                if (local == 0) {
                    BtLink.send("CFG|${if (game.pro) 1 else 0}|${game.shotMax.toInt()}|${game.matchMax}")
                    BtLink.send("STATE|" + game.serialize())
                }
            }
            "CFG" -> game.configure(parts[1] == "1", parts[2].toInt(), parts[3].toInt())
            "AIM" -> { rAim = true; rDx = parts[1].toFloat(); rDy = parts[2].toFloat(); rPow = parts[3].toFloat() }
            "AIMOFF" -> { aimIn.clear(); rAim = false }
            "AIMS" -> {
                aimIn.clear()
                parts.drop(1).chunked(3).take(20).forEach { v ->
                    if (v.size == 3) aimIn.add(floatArrayOf(v[0].toFloat(), v[1].toFloat(), v[2].toFloat()))
                }
            }
            "PLACE" -> {
                val cue = game.balls[0]
                cue.x = parts[1].toFloat(); cue.y = parts[2].toFloat(); cue.inPlay = true; cue.sinkT = -1f
            }
            "CHAT" -> if (!hideOpp) showChat(1 - local, (parts.getOrNull(1)?.toIntOrNull() ?: 0).coerceIn(0, phrases.size - 1))
            "MSG" -> if (!hideOpp) {
                val t = Talk.clean(parts.drop(1).joinToString(" ").take(60), context.getSharedPreferences("b", Context.MODE_PRIVATE))
                showText(1 - local, t)
                onChatLine?.invoke(false, t)
            }
            "VOICE" -> onVoice?.invoke(parts)
            "CALL" -> game.calledPocket = parts[1].toInt()
            "SHOT" -> {
                aimIn.clear()
                rAim = false
                val cue = game.balls[0]
                cue.x = parts[1].toFloat(); cue.y = parts[2].toFloat(); cue.inPlay = true; cue.sinkT = -1f
                val a = if (parts.size > 5) parts[5].toFloat() else 0f
                val b = if (parts.size > 6) parts[6].toFloat() else 0f
                game.shoot(parts[3].toFloat(), parts[4].toFloat(), a, b)
                acc = 0f; settle = 0f
            }
            "STATE" -> {
                aimIn.clear()
                rAim = false
                game.applyState(parts)
                waiting = false
                acc = 0f; settle = 0f
            }
        }
    }

    // ------------------------------------------------------------------ ورودی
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

    private fun sendThrottled(msg: String) {
        val now = System.nanoTime()
        if (now - lastSend > 60_000_000L) { lastSend = now; BtLink.send(msg) }
    }

    private fun inPowerZone(x: Float, y: Float) =
        x >= pbX - 30f && x <= pbX + pbW + 40f && y >= pbT - 40f && y <= pbB + 40f

    private fun setPower(y: Float) { aPow = ((y - pbT) / (pbB - pbT)).coerceIn(0f, 1f) }

    private fun placeAt(tx: Float, ty: Float) {
        val cue = game.balls[0]
        val lx = if (game.breakShot && !game.inHand) min(tx, T.W * 0.25f) else tx
        if (game.placeCue(lx, ty) && mode == 1) sendThrottled("PLACE|${cue.x}|${cue.y}")
    }

    private fun hudKey(i: Int) = "hud" + (if (full) "F" else "N") + i

    // جابه‌جایی (نسبت به اندازه‌ی صفحه) و بزرگ‌نمایی
    private fun place(i: Int): FloatArray = hud.getOrPut(hudKey(i)) {
        val v = hudStore.getString(hudKey(i), null)?.split(",")?.mapNotNull { it.toFloatOrNull() }
        if (v != null && v.size == 3) v.toFloatArray() else floatArrayOf(0f, 0f, 1f)
    }

    private fun base(i: Int): android.graphics.RectF {
        val w = width.toFloat(); val h = height.toFloat()
        val cw = w * 0.30f; val m = top * 0.10f; val ph = top * 0.34f
        val center = w - 2 * cw - 6 * m; val pw = min(center * 0.46f, top * 2.2f)
        fun r(l: Float, t: Float, rr: Float, b: Float) = android.graphics.RectF(l, t, rr, b)
        return when (i) {
            0 -> r(pbX - pbW * 0.6f, pbT - h * 0.08f, pbX + pbW * 1.6f, pbB + h * 0.08f)
            1 -> r(wgX - wgR * 1.25f, wgY - wgR * 1.35f, wgX + wgR * 1.25f, wgY + wgR * 1.25f)
            2 -> r(chL, chT, chR, chB)
            3 -> r(fsL, fsT, fsR, fsB)
            4 -> r(m, m, m + cw, m + top * 0.8f)
            5 -> r(w - m - cw, m, w - m, m + top * 0.8f)
            6 -> if (full) { val fw = min(w * 0.5f, h * 1.1f); r((w - fw) / 2, h * 0.012f, (w + fw) / 2, h * 0.067f) }
                 else r((w - pw) / 2, m, (w + pw) / 2, m + ph)
            7 -> r(w / 2 - center * 0.49f, m * 1.6f + ph, w / 2 + center * 0.49f, m * 1.6f + ph * 2.05f)
            8 -> android.graphics.RectF(exitRect)
            9 -> r(w * 0.05f, h - bot * 0.96f, w * 0.95f, h - bot * 0.06f)
            else -> r(fsL, fsB + talkU * 0.15f, fsR, fsB + talkU * 2.5f)
        }
    }

    // در تمام صفحه کارت‌ها، متن وضعیت و نوار توپ‌ها وجود ندارند
    private fun present(i: Int) = (!full || i !in intArrayOf(4, 5, 7, 9)) && (i != 10 || mode == 1 || editHud)

    private fun shown(i: Int): android.graphics.RectF {
        val b = base(i); val p = place(i)
        val cx = b.centerX() + p[0] * width; val cy = b.centerY() + p[1] * height
        val hw = b.width() * p[2] / 2; val hh = b.height() * p[2] / 2
        return android.graphics.RectF(cx - hw, cy - hh, cx + hw, cy + hh)
    }

    // نقطه‌ی لمس را به مختصات اصلی دکمه برمی‌گرداند
    private fun mx(i: Int, x: Float) = base(i).centerX().let { it + (x - it - place(i)[0] * width) / place(i)[2] }
    private fun my(i: Int, y: Float) = base(i).centerY().let { it + (y - it - place(i)[1] * height) / place(i)[2] }

    private inline fun moved(c: Canvas, i: Int, draw: () -> Unit) {
        val b = base(i); val p = place(i)
        c.save()
        c.translate(p[0] * width, p[1] * height)
        c.scale(p[2], p[2], b.centerX(), b.centerY())
        draw()
        c.restore()
    }

    private fun save(i: Int) = hudStore.edit().putString(hudKey(i), place(i).joinToString(",")).apply()

    private fun editTouch(e: MotionEvent) {
        val x = e.x; val y = e.y
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                val button = editButtons.indexOfFirst { it.contains(x, y) }
                val p = place(sel)
                when (button) {
                    0 -> p[2] = (p[2] - 0.1f).coerceAtLeast(0.6f)
                    1 -> p[2] = (p[2] + 0.1f).coerceAtMost(1.8f)
                    2 -> for (i in 0..10) { place(i).let { it[0] = 0f; it[1] = 0f; it[2] = 1f }; save(i) }
                    3 -> toggleFull()
                    4 -> (context as? android.app.Activity)?.finish()
                    else -> {
                        // کوچک‌ترین بخشِ زیر انگشت انتخاب می‌شود
                        val hit = (0..10).filter { present(it) && shown(it).contains(x, y) }.minByOrNull { shown(it).width() * shown(it).height() } ?: return
                        sel = hit; dragging = true; dragX = x; dragY = y
                    }
                }
                if (button == 0 || button == 1) save(sel)
            }
            MotionEvent.ACTION_MOVE -> if (dragging) {
                val p = place(sel); val b = base(sel)
                p[0] = (p[0] + (x - dragX) / width).coerceIn(-b.centerX() / width, 1f - b.centerX() / width)
                p[1] = (p[1] + (y - dragY) / height).coerceIn(-b.centerY() / height, 1f - b.centerY() / height)
                dragX = x; dragY = y
            }
            else -> if (dragging) { dragging = false; save(sel) }
        }
    }

    private fun drawEditor(c: Canvas) {
        val w = width.toFloat(); val h = height.toFloat()
        val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        for (i in 0..10) {
            if (!present(i)) continue
            p.style = android.graphics.Paint.Style.STROKE
            p.strokeWidth = if (i == sel) 8f else 3f
            p.color = if (i == sel) 0xFFFFD54F.toInt() else 0xAAFFFFFF.toInt()
            c.drawRoundRect(shown(i), 20f, 20f, p)
        }
        fitText(c, "دکمه را بگیر و بکش؛ با ＋ و － اندازه را تغییر بده", w / 2, h * 0.36f, w * 0.5f, h * 0.045f, Color.WHITE)
        val names = arrayOf("－ کوچک‌تر", "＋ بزرگ‌تر", "پیش‌فرض", if (full) "چیدمان عادی" else "چیدمان تمام صفحه", "✔ تمام")
        val bw = w * 0.115f; val gap = w * 0.008f; var left = (w - 5 * bw - 4 * gap) / 2
        for (i in 0..4) {
            editButtons[i].set(left, h * 0.45f, left + bw, h * 0.56f)
            p.style = android.graphics.Paint.Style.FILL
            p.color = if (i == 4) 0xEE16A34A.toInt() else 0xEE1D4ED8.toInt()
            c.drawRoundRect(editButtons[i], 24f, 24f, p)
            fitText(c, names[i], left + bw / 2, h * 0.515f, bw * 0.9f, h * 0.04f, Color.WHITE)
            left += bw + gap
        }
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (editHud) { editTouch(e); invalidate(); return true }
        if (game.over) {
            if (e.actionMasked == MotionEvent.ACTION_UP) onExit?.invoke()
            return true
        }
        // گفتگو: همیشه فعال (حتی وقتی نوبت حریف است)
        if (chatOpen) {
            if (e.actionMasked == MotionEvent.ACTION_UP) {
                for (i in phrases.indices) if (chatCell(i).contains(e.x, e.y)) { sendChat(i); break }
                chatOpen = false
            } else if (e.actionMasked == MotionEvent.ACTION_CANCEL) chatOpen = false
            return true
        }
        if (mode == 1 && e.actionMasked == MotionEvent.ACTION_DOWN && talkRect.contains(mx(10, e.x), my(10, e.y))) {
            talking = true; onTalk?.invoke(true); return true
        }
        if (talking) {
            if (e.actionMasked == MotionEvent.ACTION_UP || e.actionMasked == MotionEvent.ACTION_CANCEL) { talking = false; onTalk?.invoke(false) }
            return true
        }
        if (e.actionMasked == MotionEvent.ACTION_DOWN) {
            callDown = when {
                callRect.contains(e.x, e.y) -> 1
                exitRect.contains(mx(8, e.x), my(8, e.y)) -> 3
                mode == 1 && muteRect.contains(mx(10, e.x), my(10, e.y)) -> 2
                else -> 0
            }
            if (callDown != 0) return true
        }
        if (callDown != 0) {
            if (e.actionMasked == MotionEvent.ACTION_UP) {
                if (callDown == 1 && callRect.contains(e.x, e.y)) onCallTap?.invoke()
                if (callDown == 2 && muteRect.contains(mx(10, e.x), my(10, e.y))) onMuteTap?.invoke()
                if (callDown == 3 && exitRect.contains(mx(8, e.x), my(8, e.y))) onExitTap?.invoke()
                callDown = 0
            } else if (e.actionMasked == MotionEvent.ACTION_CANCEL) callDown = 0
            return true
        }
        val inChat = base(2).contains(mx(2, e.x), my(2, e.y))
        if (e.actionMasked == MotionEvent.ACTION_DOWN && inChat) { chatDownIn = true; return true }
        if (chatDownIn) {
            if (e.actionMasked == MotionEvent.ACTION_UP) {
                chatDownIn = false
                if (inChat) { if (mode == 1) onTypeChat?.invoke() else chatOpen = true; Sfx.play(Sfx.UI, 0.6f, 1.2f) }
            } else if (e.actionMasked == MotionEvent.ACTION_CANCEL) chatDownIn = false
            return true
        }
        val inFs = mx(3, e.x) in fsL..fsR && my(3, e.y) in fsT..fsB
        if (e.actionMasked == MotionEvent.ACTION_DOWN && inFs) { fsDownIn = true; return true }
        if (fsDownIn) {
            if (e.actionMasked == MotionEvent.ACTION_UP) {
                fsDownIn = false
                if (inFs) toggleFull()
            } else if (e.actionMasked == MotionEvent.ACTION_CANCEL) fsDownIn = false
            return true
        }
        val can = !game.shotActive && !waiting && !(mode == 1 && Online.paused) && game.turn == local && robotShot == null && pend == null
        if (!can) return true
        val tx = (e.x - ox) / scale
        val ty = (e.y - oy) / scale
        val cue = game.balls[0]
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                consumed = false; spinDrag = false; powerDrag = false; dialOn = false
                if (game.pro && !game.inHand && hypot(mx(1, e.x) - wgX, my(1, e.y) - wgY) < wgR * 1.15f) {
                    spinDrag = true; setSpin(mx(1, e.x), my(1, e.y))
                } else if (!game.inHand && inPowerZone(mx(0, e.x), my(0, e.y))) {
                    powerDrag = true; setPower(my(0, e.y))
                } else if (needsCall() && nearestPocket(tx, ty, if (game.calledPocket == -1) 130f else 90f) >= 0) {
                    game.calledPocket = nearestPocket(tx, ty, 140f)
                    if (mode == 1) BtLink.send("CALL|${game.calledPocket}")
                    Sfx.play(Sfx.UI, 0.6f, 1.2f)
                    consumed = true
                } else if (game.inHand) {
                    placeAt(tx, ty)
                } else if (canMoveCue() && !game.inHand && hypot(tx - cue.x, ty - cue.y) < 75f) {
                    moveDrag = true
                } else if (hypot(tx - cue.x, ty - cue.y) > 60f) {
                    dialOn = true
                    dialPrev = atan2(ty - cue.y, tx - cue.x)
                }
            }
            MotionEvent.ACTION_MOVE -> {
                if (spinDrag) setSpin(mx(1, e.x), my(1, e.y))
                else if (powerDrag) setPower(my(0, e.y))
                else if (consumed) { }
                else if (moveDrag) placeAt(tx, ty)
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
                if (moveDrag) {
                    moveDrag = false
                    if (mode == 1) BtLink.send("PLACE|${cue.x}|${cue.y}")
                } else if (spinDrag) spinDrag = false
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
                spinDrag = false; powerDrag = false; dialOn = false; consumed = false; moveDrag = false
                aPow = 0f
            }
        }
        return true
    }

    // ------------------------------------------------------------------ رسم
    override fun onDraw(c: Canvas) {
        if (!editHud) update()
        val bg = bgBmp
        if (bg != null) c.drawBitmap(bg, 0f, 0f, null) else c.drawColor(0xFF080C20.toInt())
        val tb = tableBmp
        if (tb != null) c.drawBitmap(tb, ox - TableArt.PAD * scale, oy - TableArt.PAD * scale, bp)
        else fitText(c, "در حال آماده‌سازی میز…", width / 2f, height / 2f, width * 0.8f, height * 0.06f, 0xCCFFFFFF.toInt())

        c.save()
        c.translate(ox, oy)
        c.scale(scale, scale)
        if (tb != null) {
            drawPocketMarks(c)
            drawBalls(c)
            if (canMoveCue()) drawMoveHint(c)
            drawAimAndCue(c)
            drawParticles(c)
        }
        c.restore()

        if (editHud || humanAim()) moved(c, 0) { drawPower(c) }
        if (editHud || game.pro) moved(c, 1) { drawSpinWidget(c) }
        drawHud(c)
        drawBanner(c)
        if (chatOpen) drawChatPanel(c)
        if (game.over) drawOver(c)
        if (editHud) drawEditor(c)
        postInvalidateOnAnimation()
    }

    private fun drawMoveHint(c: Canvas) {
        val cue = game.balls[0]
        val pulse = 0.5f + 0.5f * sin(tAnim * 4f)
        if (game.breakShot && !game.inHand) {
            val x = T.W * 0.25f
            p.reset(); p.isAntiAlias = true; p.style = Paint.Style.STROKE; p.strokeWidth = 5f
            p.color = Color.argb(120, 255, 255, 255)
            p.pathEffect = DashPathEffect(floatArrayOf(26f, 20f), 0f)
            c.drawLine(x, 40f, x, T.H - 40f, p)
            p.pathEffect = null
        }
        p.reset(); p.isAntiAlias = true; p.style = Paint.Style.STROKE; p.strokeWidth = 6f
        p.color = Color.argb((110 + 120 * pulse).toInt(), 0, 229, 255)
        c.drawCircle(cue.x, cue.y, T.R * (1.55f + 0.25f * pulse), p)
    }

    private fun drawPocketMarks(c: Canvas) {
        val pulse = 0.5f + 0.5f * sin(tAnim * 5f)
        for ((i, pk) in game.pockets.withIndex()) {
            val cx = if (i == 1 || i == 4) pk[0] else (if (pk[0] < 0) 0f else T.W) + (if (pk[0] < 0) 36f else -36f)
            val cy = if (i < 3) (if (i == 1) 18f else 36f) else (if (i == 4) T.H - 18f else T.H - 36f)
            if (i == game.calledPocket) {
                p.reset(); p.isAntiAlias = true; p.style = Paint.Style.STROKE; p.strokeWidth = 9f
                p.color = Color.argb((140 + 110 * pulse).toInt(), 255, 214, 0)
                c.drawCircle(cx, cy, 62f * (1f + 0.22f * pulse), p)
                p.strokeWidth = 4f; p.color = 0xFFFFD54F.toInt(); c.drawCircle(cx, cy, 62f, p)
            } else if (needsCall() && game.calledPocket == -1) {
                p.reset(); p.isAntiAlias = true; p.style = Paint.Style.STROKE; p.strokeWidth = 5f
                p.color = Color.argb((50 + 100 * pulse).toInt(), 255, 255, 255)
                c.drawCircle(cx, cy, 66f, p)
            }
        }
    }

    private fun drawBalls(c: Canvas) {
        val R = T.R
        // سایه‌ها
        for (b in game.balls) if (b.inPlay) {
            rf.set(b.x - R * 1.15f + 7f, b.y - R * 1.15f + 10f, b.x + R * 1.15f + 7f, b.y + R * 1.15f + 10f)
            c.drawBitmap(shadowBmp, null, rf, bp)
        }
        // توپ‌ها
        for (b in game.balls) {
            if (b.inPlay) {
                rf.set(b.x - R, b.y - R, b.x + R, b.y + R)
                c.drawBitmap(sprites[b.id], null, rf, bp)
            } else if (b.sinkT >= 0f && b.sinkT < 0.42f) {
                val k = b.sinkT / 0.42f
                val pk = game.pockets[b.sinkPocket.coerceIn(0, 5)]
                val tx = b.x + (pk[0] - b.x) * k * k
                val ty = b.y + (pk[1] - b.y) * k * k
                val s = R * (1f - 0.55f * k)
                bp.colorFilter = PorterDuffColorFilter(Color.argb((190 * k).toInt(), 0, 0, 0), PorterDuff.Mode.SRC_ATOP)
                rf.set(tx - s, ty - s, tx + s, ty + s)
                c.drawBitmap(sprites[b.id], null, rf, bp)
                bp.colorFilter = null
            }
        }
    }

    private fun aimLines(c: Canvas, dx: Float, dy: Float, remote: Boolean) {
        if (guideMode == 0) return
        val cue = game.balls[0]
        if (!cue.inPlay) return
        var tHit = 1e9f
        var hit: Ball? = null
        val rr = 4f * T.R * T.R
        for (b in game.balls) {
            if (b.id == 0 || !b.inPlay) continue
            val fx = b.x - cue.x; val fy = b.y - cue.y
            val proj = fx * dx + fy * dy
            if (proj <= 0f) continue
            val d2 = fx * fx + fy * fy - proj * proj
            if (d2 >= rr) continue
            val t = proj - sqrt(rr - d2)
            if (t < tHit) { tHit = t; hit = b }
        }
        val tx = if (dx > 0.0001f) (T.W - T.R - cue.x) / dx else if (dx < -0.0001f) (T.R - cue.x) / dx else 1e9f
        val ty = if (dy > 0.0001f) (T.H - T.R - cue.y) / dy else if (dy < -0.0001f) (T.R - cue.y) / dy else 1e9f
        val tRail = min(tx, ty)
        val t = min(tHit, tRail).coerceAtLeast(0f)
        val col = if (remote) 0xCCFFB74D.toInt() else 0xDDFFFFFF.toInt()
        p.reset(); p.isAntiAlias = true; p.style = Paint.Style.STROKE; p.strokeWidth = 4f; p.color = col
        p.pathEffect = DashPathEffect(floatArrayOf(20f, 14f), -tAnim * 70f)
        // راهنمای سخت‌تر: خط هدف فقط تا فاصله‌ی محدود دیده می‌شود
        val maxL = 650f
        if (t > maxL) {
            c.drawLine(cue.x, cue.y, cue.x + dx * maxL, cue.y + dy * maxL, p)
            p.pathEffect = null
            return
        }
        val ex = cue.x + dx * t; val ey = cue.y + dy * t
        c.drawLine(cue.x, cue.y, ex, ey, p)
        p.pathEffect = null
        val h = hit
        if (h != null) {
            p.strokeWidth = 3f
            c.drawCircle(ex, ey, T.R, p)
            var nx = h.x - ex; var ny = h.y - ey
            val nl = hypot(nx, ny)
            if (nl > 0f) { nx /= nl; ny /= nl }
            // فقط یک خط کوتاه برای جهت توپ هدف؛ مسیر توپ سفید و بازتاب از دیواره نمایش داده نمی‌شود
            p.strokeCap = Paint.Cap.ROUND
            p.color = 0xFFFFD54F.toInt(); p.strokeWidth = 5f
            c.drawLine(h.x, h.y, h.x + nx * 130f, h.y + ny * 130f, p)
        }
    }

    private fun ca(col: Int, f: Float): Int {
        val a = ((col ushr 24) * f).toInt().coerceIn(0, 255)
        return (col and 0x00FFFFFF) or (a shl 24)
    }

    private fun drawCue(c: Canvas, dx: Float, dy: Float, back: Float, remote: Boolean) {
        val cue = game.balls[0]
        val cb = cueBmp
        val tipX = cue.x - dx * back
        val tipY = cue.y - dy * back
        c.save()
        c.translate(tipX, tipY)
        c.rotate(Math.toDegrees(atan2(-dy, -dx).toDouble()).toFloat())
        // سایه چوب
        p.reset(); p.isAntiAlias = true; p.color = 0x33000000
        rf.set(0f, -14f + 10f, CueArt.L.toFloat(), 14f + 10f)
        c.drawRect(rf, p)
        val shown = if (remote) oppCueBmp else cb
        if (shown != null) {
            rf.set(0f, -32f, CueArt.L.toFloat(), 32f)
            bp.alpha = 255
            c.drawBitmap(shown, null, rf, bp)
        } else {
            p.reset(); p.isAntiAlias = true; p.style = Paint.Style.STROKE; p.strokeCap = Paint.Cap.ROUND
            p.strokeWidth = 18f; p.color = if (remote) 0xFFB0BEC5.toInt() else 0xFFC8935A.toInt()
            c.drawLine(0f, 0f, CueArt.L - 100f, 0f, p)
            p.color = if (remote) 0xFFFF9800.toInt() else 0xFF4FC3F7.toInt()
            c.drawLine(0f, 0f, 26f, 0f, p)
        }
        c.restore()
    }

    private fun drawAimAndCue(c: Canvas) {
        if (game.over) return
        val cue = game.balls[0]
        if (!cue.inPlay) return
        val pd = pend
        if (pd != null) {
            // انیمیشن ضربه: چوب به توپ می‌رسد
            val k = (pendT / 0.10f).coerceIn(0f, 1f)
            val dx = pd[0]; val dy = pd[1]
            val l = hypot(dx, dy)
            val back = pendBack + (T.R + 2f - pendBack) * k * k
            drawCue(c, dx / l, dy / l, back, false)
            return
        }
        if (game.shotActive) return
        if (humanAim()) {
            aimLines(c, aDx, aDy, false)
            drawCue(c, aDx, aDy, T.R + 14f + aPow * 280f, false)
        } else if (mode == 0 && aiming && game.turn == 1) {
            aimLines(c, aDx, aDy, false)
            drawCue(c, aDx, aDy, T.R + 14f + aPow * 280f, false)
        } else if (rAim && game.turn != local) {
            aimLines(c, rDx, rDy, true)
            drawCue(c, rDx, rDy, T.R + 14f + rPow * 280f, true)
        }
    }

    private fun drawParticles(c: Canvas) {
        p.reset(); p.isAntiAlias = true
        for (q in pts) {
            val a = (q.life / q.max).coerceIn(0f, 1f)
            p.color = ca(q.col, a)
            c.drawCircle(q.x, q.y, q.sz * (0.5f + 0.5f * a), p)
        }
    }

    // ------------------------------------------------------------------ رابط
    private fun fitText(c: Canvas, s: String, x: Float, y: Float, maxW: Float, size: Float, color: Int) {
        tp.reset(); tp.isAntiAlias = true; tp.typeface = Typeface.DEFAULT_BOLD; tp.textAlign = Paint.Align.CENTER
        tp.color = color
        tp.textSize = size
        val w = tp.measureText(s)
        if (w > maxW) tp.textSize = size * maxW / w
        c.drawText(s, x, y + tp.textSize * 0.35f, tp)
    }

    private fun glass(c: Canvas, l: Float, t: Float, r: Float, b: Float, rad: Float, border: Int, fillA: Int = 0xCC0B1636.toInt()) {
        p.reset(); p.isAntiAlias = true
        p.shader = LinearGradient(0f, t, 0f, b, fillA, 0xDD050A1E.toInt(), Shader.TileMode.CLAMP)
        rf.set(l, t, r, b); c.drawRoundRect(rf, rad, rad, p)
        p.shader = null; p.style = Paint.Style.STROKE; p.strokeWidth = 3f; p.color = border
        c.drawRoundRect(rf, rad, rad, p)
        p.strokeWidth = 1.5f; p.color = 0x33FFFFFF
        rf.set(l + 3f, t + 3f, r - 3f, b - 3f); c.drawRoundRect(rf, rad - 3f, rad - 3f, p)
    }

    private fun drawPower(c: Canvas) {
        val h = height.toFloat()
        panel(c, pbX - pbW * 0.6f, pbT - h * 0.095f, pbX + pbW * 1.6f, pbB + h * 0.085f, pbW * 0.45f, 0xFF40C4FF.toInt())
        p.reset(); p.isAntiAlias = true
        p.color = 0x33FFFFFF
        rf.set(pbX, pbT, pbX + pbW, pbB); c.drawRoundRect(rf, pbW / 2, pbW / 2, p)
        val ky = pbT + (pbB - pbT) * aPow
        p.shader = LinearGradient(0f, pbT, 0f, pbB, intArrayOf(0xFF00E5FF.toInt(), 0xFF2979FF.toInt(), 0xFF7C4DFF.toInt()), floatArrayOf(0f, 0.6f, 1f), Shader.TileMode.CLAMP)
        rf.set(pbX, pbT, pbX + pbW, max(ky, pbT + pbW / 2)); c.drawRoundRect(rf, pbW / 2, pbW / 2, p)
        p.shader = null
        p.style = Paint.Style.STROKE; p.strokeWidth = 2.5f; p.color = 0x99FFFFFF.toInt()
        for (i in 0..10) { val y = pbT + (pbB - pbT) * i / 10f; c.drawLine(pbX + pbW + 3f, y, pbX + pbW + (if (i % 5 == 0) 14f else 8f), y, p) }
        p.style = Paint.Style.FILL; p.color = Color.WHITE
        c.drawCircle(pbX + pbW / 2, ky, pbW * 0.74f, p)
        p.color = if (powerDrag) 0xFFFF1744.toInt() else 0xFF00B0FF.toInt()
        c.drawCircle(pbX + pbW / 2, ky, pbW * 0.54f, p)
        fitText(c, "قدرت ضربه", pbX + pbW / 2, pbT - h * 0.055f, pbW * 2.4f, h * 0.04f, Color.WHITE)
        fitText(c, "${(aPow * 100).toInt()}٪", pbX + pbW / 2, ky, pbW * 0.9f, pbW * 0.42f, Color.WHITE)
        fitText(c, "بکش پایین", pbX + pbW / 2, pbB + h * 0.055f, pbW * 2.6f, h * 0.034f, 0xAAFFFFFF.toInt())
    }

    private fun drawSpinWidget(c: Canvas) {
        val mine = game.turn == local && !game.shotActive && !waiting
        val h = height.toFloat()
        panel(c, wgX - wgR * 1.25f, wgY - wgR * 1.35f, wgX + wgR * 1.25f, wgY + wgR * 1.25f, wgR * 0.28f,
            if (mine) 0xFF40C4FF.toInt() else 0x66FFFFFF)
        rf.set(wgX - wgR, wgY - wgR, wgX + wgR, wgY + wgR)
        c.drawBitmap(hudSprites[0], null, rf, bp)
        p.reset(); p.isAntiAlias = true; p.style = Paint.Style.STROKE; p.strokeWidth = 2f; p.color = 0x55000000
        c.drawLine(wgX - wgR, wgY, wgX + wgR, wgY, p); c.drawLine(wgX, wgY - wgR, wgX, wgY + wgR, p)
        p.color = 0x33000000; c.drawCircle(wgX, wgY, wgR * 0.6f, p)
        val dx = wgX + spinX * wgR; val dy = wgY - spinY * wgR
        p.style = Paint.Style.FILL; p.color = 0x55FF1744; c.drawCircle(dx, dy, wgR * 0.26f, p)
        p.color = 0xFFE53935.toInt(); c.drawCircle(dx, dy, wgR * 0.15f, p)
        p.color = 0xAAFFFFFF.toInt(); c.drawCircle(dx - wgR * 0.04f, dy - wgR * 0.05f, wgR * 0.05f, p)
        fitText(c, "چرخش توپ", wgX, wgY - wgR * 1.1f, wgR * 2.2f, h * 0.036f, Color.WHITE)
    }

    private fun clockText(sec: Int): String {
        val s = max(0, sec)
        val r = s % 60
        return "${s / 60}:${if (r < 10) "0" else ""}$r"
    }

    private fun pad2(v: Int) = if (v < 10) "0$v" else "$v"

    private fun chamfer(l: Float, t: Float, r: Float, b: Float, cut: Float) {
        path.reset()
        path.moveTo(l + cut, t); path.lineTo(r - cut, t); path.lineTo(r, t + cut)
        path.lineTo(r, b - cut); path.lineTo(r - cut, b); path.lineTo(l + cut, b)
        path.lineTo(l, b - cut); path.lineTo(l, t + cut); path.close()
    }

    /** قاب تزئینی با گوشه‌های بریده، حاشیه نئونی، خط طلایی داخلی و الماس‌های وسط. */
    private fun panel(c: Canvas, l: Float, t: Float, r: Float, b: Float, cut: Float, border: Int,
                      fillTop: Int = 0xEE0C1D45.toInt(), fillBot: Int = 0xEE050C26.toInt()) {
        chamfer(l, t, r, b, cut)
        p.reset(); p.isAntiAlias = true
        p.shader = LinearGradient(0f, t, 0f, b, fillTop, fillBot, Shader.TileMode.CLAMP)
        c.drawPath(path, p)
        p.shader = null; p.style = Paint.Style.STROKE; p.strokeWidth = 3f; p.color = border
        c.drawPath(path, p)
        chamfer(l + 6f, t + 6f, r - 6f, b - 6f, max(cut - 4f, 2f))
        p.strokeWidth = 1.5f; p.color = 0x55FFD54F
        c.drawPath(path, p)
        p.style = Paint.Style.FILL; p.color = border
        val cx = (l + r) / 2; val d = min(10f, (b - t) * 0.12f)
        for (yy in floatArrayOf(t, b)) {
            path.reset()
            path.moveTo(cx - d, yy); path.lineTo(cx, yy - d * 0.9f); path.lineTo(cx + d, yy); path.lineTo(cx, yy + d * 0.9f); path.close()
            c.drawPath(path, p)
        }
    }

    // ------------------------------------------------------------------ گفتگو
    private fun showChat(i: Int, idx: Int) {
        chatMsg[i] = phrases[idx]
        chatUntil[i] = System.nanoTime() + 4_000_000_000L
        Sfx.play(Sfx.UI, 0.5f, 1.4f)
    }

    private fun showText(i: Int, text: String) {
        val t = text.trim().take(60)
        if (t.isEmpty()) return
        chatMsg[i] = t
        chatUntil[i] = System.nanoTime() + 6_000_000_000L
        Sfx.play(Sfx.UI, 0.5f, 1.4f)
    }

    fun sendText(text: String) {
        val t = text.replace('|', ' ').replace('\n', ' ').trim().take(60)
        if (mode != 1 || t.isEmpty()) return
        showText(local, t)
        BtLink.send("MSG|$t")
    }

    private fun sendChat(idx: Int) {
        showChat(local, idx)
        if (mode == 1) BtLink.send("CHAT|$idx")
        else if (robotChatAt == 0L && rnd.nextInt(10) < 6) robotChatAt = System.nanoTime() + 1_500_000_000L
    }

    private fun chatCell(i: Int): RectF {
        val w = width.toFloat(); val h = height.toFloat()
        val pl = w * 0.22f; val pr = w * 0.78f
        val rows = 4
        val pt = h * 0.20f; val pb = h * 0.86f
        val gap = h * 0.022f
        val head = (pb - pt) * 0.16f
        val cw = ((pr - pl) - gap * 3) / 2f
        val chh = ((pb - pt) - head - gap * (rows + 1)) / rows
        val col = i % 2; val row = i / 2
        val x = pl + gap + col * (cw + gap)
        val y = pt + head + gap + row * (chh + gap)
        return RectF(x, y, x + cw, y + chh)
    }

    private fun drawChatPanel(c: Canvas) {
        val w = width.toFloat(); val h = height.toFloat()
        p.reset(); p.color = 0xAA000000.toInt(); c.drawRect(0f, 0f, w, h, p)
        val pt = h * 0.20f; val pb = h * 0.86f
        panel(c, w * 0.22f, pt, w * 0.78f, pb, h * 0.04f, 0xFFFFD54F.toInt())
        fitText(c, "پیام سریع", w / 2, pt + (pb - pt) * 0.085f, w * 0.4f, h * 0.05f, Color.WHITE)
        for (i in phrases.indices) {
            val r = chatCell(i)
            panel(c, r.left, r.top, r.right, r.bottom, r.height() * 0.22f, 0xFF40C4FF.toInt())
            fitText(c, phrases[i], r.centerX(), r.centerY(), r.width() * 0.9f, r.height() * 0.42f, Color.WHITE)
        }
    }

    private fun drawChatBox(c: Canvas) {
        val now = System.nanoTime()
        if (robotChatAt != 0L && now >= robotChatAt) {
            robotChatAt = 0L
            if (mode == 0) showChat(1 - local, intArrayOf(0, 1, 2, 4, 7)[rnd.nextInt(5)])
        }
        val bh = chB - chT
        val cx = (chL + chR) / 2
        panel(c, chL, chT, chR, chB, bh * 0.14f, if (chatOpen) 0xFFFFD54F.toInt() else 0xFF40C4FF.toInt())
        fitText(c, "گفتگو", cx, chT + bh * 0.17f, (chR - chL) * 0.8f, bh * 0.17f, Color.WHITE)
        val iw = bh * 0.42f; val ih = bh * 0.30f; val iy = chT + bh * 0.36f
        p.reset(); p.isAntiAlias = true; p.color = 0xFF29B6F6.toInt()
        rf.set(cx - iw / 2, iy, cx + iw / 2, iy + ih); c.drawRoundRect(rf, ih * 0.35f, ih * 0.35f, p)
        path.reset()
        path.moveTo(cx - iw * 0.25f, iy + ih - 1f); path.lineTo(cx - iw * 0.36f, iy + ih + ih * 0.38f); path.lineTo(cx - iw * 0.02f, iy + ih - 1f); path.close()
        c.drawPath(path, p)
        p.color = Color.WHITE
        for (k in -1..1) c.drawCircle(cx + k * iw * 0.22f, iy + ih * 0.5f, ih * 0.09f, p)
        fitText(c, if (mode == 1) "چت آزاد" else "پیام سریع", cx, chT + bh * 0.88f, (chR - chL) * 0.8f, bh * 0.12f, 0xAAB0BEC5.toInt())
    }

    private fun drawChatBubble(c: Canvas, i: Int, x: Float, y: Float, cw: Float, ch: Float) {
        val now = System.nanoTime()
        if (chatUntil[i] <= now) return
        val left = (i == 0)
        val txt = chatMsg[i]
        tp.reset(); tp.isAntiAlias = true; tp.typeface = Typeface.DEFAULT_BOLD; tp.textSize = ch * 0.30f
        var tw = tp.measureText(txt)
        val maxW = cw * 1.1f
        if (tw > maxW) { tp.textSize *= maxW / tw; tw = tp.measureText(txt) }
        val bw = tw + ch * 0.6f; val bh = ch * 0.62f
        val bx = if (left) x + ch * 0.3f else x + cw - ch * 0.3f - bw
        val by = y + ch + 10f
        val a = ((chatUntil[i] - now) / 400_000_000f).coerceIn(0f, 1f)
        p.reset(); p.isAntiAlias = true; p.color = ca(0xFFFFFFFF.toInt(), 0.95f * a)
        rf.set(bx, by, bx + bw, by + bh); c.drawRoundRect(rf, bh * 0.4f, bh * 0.4f, p)
        val tx = if (left) bx + ch * 0.45f else bx + bw - ch * 0.45f
        path.reset(); path.moveTo(tx - 10f, by + 1f); path.lineTo(tx, by - 13f); path.lineTo(tx + 10f, by + 1f); path.close()
        c.drawPath(path, p)
        tp.color = ca(0xFF10203F.toInt(), a); tp.textAlign = Paint.Align.CENTER
        c.drawText(txt, bx + bw / 2, by + bh * 0.5f + tp.textSize * 0.35f, tp)
    }

    // ------------------------------------------------------------------ کارت بازیکن‌ها
    private fun drawPlayerCard(c: Canvas, i: Int, x: Float, y: Float, cw: Float, ch: Float) {
        val act = game.turn == i && !game.over
        val pulse = 0.5f + 0.5f * sin(tAnim * 6f)
        panel(c, x, y, x + cw, y + ch, ch * 0.22f, if (act) 0xFF00E5FF.toInt() else 0x8840A9FF.toInt(),
            if (act) 0xEE0E3B5A.toInt() else 0xEE0C1D45.toInt())
        val ar = ch * 0.40f
        val ax = if (i == 0) x + ch * 0.52f else x + cw - ch * 0.52f
        val ay = y + ch * 0.5f
        AvatarArt.draw(c, avatars[i], ax, ay, ar, tAnim)
        // حلقه ساعت شلیک
        if (act && game.shotMax > 0f) {
            val frac = (game.shotLeft / game.shotMax).coerceIn(0f, 1f)
            val urgent = game.shotLeft < 8f && !game.shotActive
            val col = when {
                urgent -> Color.argb((150 + 105 * pulse).toInt(), 255, 82, 82)
                frac < 0.5f -> 0xFFFFC107.toInt()
                else -> 0xFF00E676.toInt()
            }
            p.reset(); p.isAntiAlias = true; p.style = Paint.Style.STROKE; p.strokeWidth = ar * 0.14f; p.strokeCap = Paint.Cap.ROUND
            p.color = 0x33FFFFFF
            c.drawCircle(ax, ay, ar + ar * 0.16f, p)
            p.color = col
            rf.set(ax - ar - ar * 0.16f, ay - ar - ar * 0.16f, ax + ar + ar * 0.16f, ay + ar + ar * 0.16f)
            c.drawArc(rf, -90f, 360f * frac, false, p)
            fitText(c, ceil(game.shotLeft).toInt().toString(), ax, ay + ar * 1.38f, ar, ar * 0.5f, col)
        }
        val tx = if (i == 0) x + ch * 1.08f else x + cw - ch * 1.08f
        val tw = cw - ch * 1.08f - 16f
        tp.reset(); tp.isAntiAlias = true; tp.typeface = Typeface.DEFAULT_BOLD; tp.textSize = ch * 0.28f; tp.color = Color.WHITE
        tp.textAlign = if (i == 0) Paint.Align.LEFT else Paint.Align.RIGHT
        val nm = names[i]
        val m = tp.measureText(nm)
        if (m > tw) tp.textSize = tp.textSize * tw / m
        c.drawText(nm, tx, y + ch * 0.43f, tp)
        val g = game.group[i]
        val gl = when (g) {
            1 -> "گروه: خالی  •  گل‌شده ${game.potted(1)}/7"
            2 -> "گروه: راه‌راه  •  گل‌شده ${game.potted(2)}/7"
            else -> "گروه: نامشخص"
        }
        tp.textSize = ch * 0.19f; tp.color = 0xFFB0BEC5.toInt()
        val m2 = tp.measureText(gl)
        if (m2 > tw) tp.textSize = tp.textSize * tw / m2
        c.drawText(gl, tx, y + ch * 0.76f, tp)
        drawChatBubble(c, i, x, y, cw, ch)
    }

    // ------------------------------------------------------------------ نوار توپ‌ها (پایین)
    private fun drawTray(c: Canvas, pi: Int, xa: Float, xb: Float, t: Float, b: Float, title: String) {
        val bh = b - t
        fitText(c, title, (xa + xb) / 2, t + bh * 0.17f, xb - xa, bh * 0.16f, 0xFFFFE082.toInt())
        val g = game.group[pi]
        val cwid = (xb - xa) / 7f
        val sz = min(cwid * 0.84f, bh * 0.36f)
        val cy = t + bh * 0.52f
        for (k in 0 until 7) {
            val cx = xa + cwid * (k + 0.5f)
            if (g == 0) {
                p.reset(); p.isAntiAlias = true; p.style = Paint.Style.STROKE; p.strokeWidth = 2f; p.color = 0x44FFFFFF
                c.drawCircle(cx, cy, sz / 2, p)
                continue
            }
            val id = if (g == 1) k + 1 else k + 9
            val potted = !game.balls[id].inPlay
            p.reset(); p.isAntiAlias = true; p.style = Paint.Style.STROKE; p.strokeWidth = 2.5f
            p.color = if (potted) 0x6600E676 else 0xCC40C4FF.toInt()
            c.drawCircle(cx, cy, sz * 0.58f, p)
            rf.set(cx - sz / 2, cy - sz / 2, cx + sz / 2, cy + sz / 2)
            bp.alpha = if (potted) 110 else 255
            c.drawBitmap(hudSprites[id], null, rf, bp)
            bp.alpha = 255
            fitText(c, if (potted) "✓ گل‌شده" else "باقی", cx, t + bh * 0.86f, cwid * 0.98f, bh * 0.12f,
                if (potted) 0xFF00E676.toInt() else 0xAAB0BEC5.toInt())
        }
        if (g == 0) fitText(c, "گروه هنوز مشخص نشده", (xa + xb) / 2, t + bh * 0.86f, xb - xa, bh * 0.12f, 0xAAB0BEC5.toInt())
    }

    private fun drawBallBar(c: Canvas) {
        val w = width.toFloat(); val h = height.toFloat()
        val bh = bot * 0.90f
        val l = w * 0.05f; val r = w * 0.95f
        val t = h - bh - bot * 0.06f; val b = t + bh
        panel(c, l, t, r, b, bh * 0.16f, 0xFF40A9FF.toInt())
        val tw = r - l
        val x1 = l + tw * 0.405f; val x2 = l + tw * 0.595f
        p.reset(); p.isAntiAlias = true; p.style = Paint.Style.STROKE; p.strokeWidth = 2f; p.color = 0x5540C4FF
        c.drawLine(x1, t + bh * 0.12f, x1, b - bh * 0.12f, p)
        c.drawLine(x2, t + bh * 0.12f, x2, b - bh * 0.12f, p)
        drawTray(c, local, l + tw * 0.015f, x1 - tw * 0.012f, t, b, "توپ‌های من")
        drawTray(c, 1 - local, x2 + tw * 0.012f, r - tw * 0.015f, t, b, "توپ‌های حریف")
        // توپ مشترک (۸)
        val cx = (x1 + x2) / 2
        fitText(c, "توپ‌های مشترک", cx, t + bh * 0.17f, x2 - x1, bh * 0.16f, 0xFFFFE082.toInt())
        val sz = min((x2 - x1) * 0.30f, bh * 0.36f)
        val cy = t + bh * 0.52f
        val potted = !game.balls[8].inPlay
        p.reset(); p.isAntiAlias = true; p.style = Paint.Style.STROKE; p.strokeWidth = 2.5f
        p.color = if (potted) 0x6600E676 else 0xCC40C4FF.toInt()
        c.drawCircle(cx, cy, sz * 0.58f, p)
        rf.set(cx - sz / 2, cy - sz / 2, cx + sz / 2, cy + sz / 2)
        bp.alpha = if (potted) 110 else 255
        c.drawBitmap(hudSprites[8], null, rf, bp)
        bp.alpha = 255
        fitText(c, if (potted) "✓ گل‌شده" else "باقی", cx, t + bh * 0.86f, x2 - x1, bh * 0.12f,
            if (potted) 0xFF00E676.toInt() else 0xAAB0BEC5.toInt())
    }

    private fun drawFsButton(c: Canvas) {
        val bh = fsB - fsT
        panel(c, fsL, fsT, fsR, fsB, bh * 0.3f, 0xFF40C4FF.toInt())
        // آیکن چهار گوشه
        val ix = fsL + bh * 0.8f; val iy = (fsT + fsB) / 2; val s0 = bh * 0.26f; val k = s0 * 0.55f
        p.reset(); p.isAntiAlias = true; p.style = Paint.Style.STROKE; p.strokeWidth = 3f; p.strokeCap = Paint.Cap.ROUND; p.color = Color.WHITE
        for (sx in intArrayOf(-1, 1)) for (sy in intArrayOf(-1, 1)) {
            val cx = ix + sx * s0; val cy = iy + sy * s0
            val d = if (full) -1f else 1f
            c.drawLine(cx, cy, cx - sx * k * d, cy, p)
            c.drawLine(cx, cy, cx, cy - sy * k * d, p)
        }
        fitText(c, if (full) "حالت عادی" else "تمام صفحه", (ix + fsR) / 2 + bh * 0.2f, iy, (fsR - ix) - bh * 0.7f, bh * 0.4f, Color.WHITE)
    }

    private fun drawTalk(c: Canvas) {
        val u = talkU; val cx = (fsL + fsR) / 2; val wd = (fsR - fsL) * 0.92f
        talkRect.set(fsL, fsB + u * 0.15f, fsR, fsB + u * 1.55f)
        val col = if (peerMuted) 0x55B0BEC5 else if (recording) 0xFFFF5252.toInt() else 0xFF69F0AE.toInt()
        panel(c, talkRect.left, talkRect.top, talkRect.right, talkRect.bottom, u * 0.35f, col)
        // شمارش معکوس؛ در پایان زمان، ویس خودش فرستاده می‌شود
        val leftMs = (voiceSec * 1000L - (android.os.SystemClock.elapsedRealtime() - recAt)).coerceAtLeast(0L)
        val left = String.format(java.util.Locale("fa"), "%d", (leftMs + 999) / 1000)
        if (recording) {
            p.reset(); p.color = Color.WHITE
            val half = (talkRect.width() - u * 0.5f) / 2 * leftMs / (voiceSec * 1000f)
            c.drawRect(cx - half, talkRect.bottom - u * 0.2f, cx + half, talkRect.bottom - u * 0.1f, p)
            postInvalidateDelayed(100)
        }
        fitText(c, if (peerMuted) "🎤 ویس بسته است" else if (recording) "⏺ $left ثانیه" else "🎤 نگه دار و بگو",
            cx, talkRect.centerY(), wd, u * 0.4f, if (peerMuted) 0x77FFFFFF else Color.WHITE)
        muteRect.set(fsL, talkRect.bottom + u * 0.12f, fsR, talkRect.bottom + u * 0.92f)
        panel(c, muteRect.left, muteRect.top, muteRect.right, muteRect.bottom, u * 0.25f, if (deaf) 0xFFFF5252.toInt() else 0xFF40C4FF.toInt())
        fitText(c, if (deaf) "🔇 بی‌صدا: روشن" else "🔊 بی‌صدا: خاموش", cx, muteRect.centerY(), wd, u * 0.3f, Color.WHITE)
        val tips = if (peerMuted) listOf("طرف مقابل نمی‌خواهد", "ویس دریافت کند") else listOf("نگه دار و حرف بزن", "رها کن یا ${voiceSec} ثانیه صبر کن", "بی‌صدا: ویس نمی‌گیری")
        for ((i, t) in tips.withIndex()) fitText(c, t, cx, muteRect.bottom + u * (0.3f + i * 0.33f), fsR - fsL, u * 0.24f, 0xDDFFFFFF.toInt())
    }

    private fun drawHud(c: Canvas) {
        val w = width.toFloat(); val h = height.toFloat()
        val cx = w / 2
        val timerTxt = when {
            game.matchMax > 0 -> { val s = max(0, ceil(game.matchLeft).toInt()); pad2(s / 60) + ":" + pad2(s % 60) }
            game.shotMax > 0f -> { val s = max(0, ceil(game.shotLeft).toInt()); pad2(s / 60) + ":" + pad2(s % 60) }
            else -> if (game.pro) "حرفه‌ای" else "ساده"
        }
        var t = ""
        val nowN = System.nanoTime()
        if (hint.isNotEmpty() && nowN < hintUntil) t = hint
        else if (!game.over && !game.shotActive) {
            val who = names[game.turn]
            t = when {
                mode == 1 && Online.paused -> "در حال اتصال دوباره…"
                waiting -> "در انتظار حریف…"
                mode == 0 && game.turn == 1 -> "ربات فکر می‌کند…"
                needsCall() && game.calledPocket == -1 -> "جیب توپ ۸ را انتخاب کن"
                game.inHand && game.turn == local -> "نوبت شماست  |  توپ سفید را قرار بده"
                game.inHand -> "$who توپ در دست دارد"
                game.turn == local && game.breakShot -> "نوبت شماست  |  توپ سفید را پشت خط جابجا کن، بعد بزن"
                game.turn == local && freeMove -> "نوبت شماست  |  توپ سفید را بکش و جابجا کن، بعد بزن"
                game.turn == local -> "نوبت شماست  |  جهت را بچرخان و قدرت را بکش"
                else -> "نوبت $who"
            }
        }
        if (full) {
            // حالت تمام صفحه: فقط یک نوار کوچک وضعیت روی لبه‌ی بالای میز
            val ph = h * 0.055f; val pw = min(w * 0.5f, h * 1.1f)
            val py = h * 0.012f
            moved(c, 6) {
                panel(c, cx - pw / 2, py, cx + pw / 2, py + ph, ph * 0.3f, 0xFF40C4FF.toInt(), 0xCC0C1D45.toInt(), 0xCC050C26.toInt())
                val line = if (t.isEmpty()) timerTxt else "$timerTxt  |  $t"
                fitText(c, line, cx, py + ph / 2, pw * 0.94f, ph * 0.5f, 0xFFFFE082.toInt())
            }
            val bch = h * 0.115f
            drawChatBubble(c, 0, cx - pw / 2, py + ph - bch, pw, bch)
            drawChatBubble(c, 1, cx - pw / 2, py + ph - bch, pw, bch)
            moved(c, 2) { drawChatBox(c) }
            moved(c, 3) { drawFsButton(c) }
            if (mode == 1 || editHud) moved(c, 10) { drawTalk(c) }
            drawCallButtons(c, cx - pw / 2, cx + pw / 2, py, ph, (w - pw) / 2)
            return
        }
        val cw = w * 0.30f
        val ch = top * 0.80f
        val m = top * 0.10f
        moved(c, 4) { drawPlayerCard(c, 0, m, m, cw, ch) }
        moved(c, 5) { drawPlayerCard(c, 1, w - m - cw, m, cw, ch) }
        val centerW = w - 2 * cw - 6 * m
        val ph = top * 0.34f
        val pw = min(centerW * 0.46f, top * 2.2f)
        moved(c, 6) {
            panel(c, cx - pw / 2, m, cx + pw / 2, m + ph, ph * 0.35f, 0xFF40C4FF.toInt())
            val ccx = cx - pw * 0.30f; val ccy = m + ph / 2; val cr = ph * 0.24f
            p.reset(); p.isAntiAlias = true; p.style = Paint.Style.STROKE; p.strokeWidth = 2.5f; p.color = 0xFFE0F7FA.toInt()
            c.drawCircle(ccx, ccy, cr, p)
            c.drawLine(ccx, ccy, ccx, ccy - cr * 0.65f, p); c.drawLine(ccx, ccy, ccx + cr * 0.5f, ccy, p)
            fitText(c, timerTxt, cx + pw * 0.08f, ccy, pw * 0.58f, ph * 0.5f, Color.WHITE)
        }
        moved(c, 7) {
            if (t.isNotEmpty()) {
                val my = m + ph + m * 0.6f
                val mh = ph * 1.05f
                val mw = centerW * 0.98f
                panel(c, cx - mw / 2, my, cx + mw / 2, my + mh, mh * 0.3f, 0xFF40C4FF.toInt())
                fitText(c, t, cx, my + mh / 2, mw * 0.92f, mh * 0.46f, 0xFFFFE082.toInt())
            }
        }
        moved(c, 9) { drawBallBar(c) }
        moved(c, 2) { drawChatBox(c) }
        moved(c, 3) { drawFsButton(c) }
            if (mode == 1 || editHud) moved(c, 10) { drawTalk(c) }
        drawCallButtons(c, cx - pw / 2, cx + pw / 2, m, ph, (centerW - pw) / 2)
    }

    /** دکمه‌ی تماس و میکروفون دو طرف نوار زمان */
    private fun drawCallButtons(c: Canvas, left: Float, right: Float, t: Float, bh: Float, room: Float) {
        val gap = bh * 0.3f
        exitRect.set(left - gap - bh, t, left - gap, t + bh)
        moved(c, 8) {
            panel(c, exitRect.left, t, exitRect.right, t + bh, bh * 0.35f, 0xFFFF5252.toInt())
            fitText(c, "✕", exitRect.centerX(), exitRect.centerY(), bh * 0.7f, bh * 0.55f, Color.WHITE)
        }
    }

    private fun drawBanner(c: Canvas) {
        if (bannerT > 2.8f || bannerText.isEmpty()) return
        val w = width.toFloat(); val h = height.toFloat()
        val inA = (bannerT / 0.28f).coerceIn(0f, 1f)
        val outA = ((2.8f - bannerT) / 0.45f).coerceIn(0f, 1f)
        val a = min(inA, outA)
        val y = top + h * (if (full) 0.13f else 0.06f) + (1f - inA) * -30f
        tp.reset(); tp.isAntiAlias = true; tp.typeface = Typeface.DEFAULT_BOLD; tp.textSize = h * 0.045f
        val tw = min(tp.measureText(bannerText), w * 0.8f)
        val col = if (bannerBad) 0xFFFF5252.toInt() else 0xFFFFD54F.toInt()
        p.reset(); p.isAntiAlias = true; p.color = ca(0xEE06102A.toInt(), a)
        rf.set(w / 2 - tw / 2 - 40f, y - h * 0.04f, w / 2 + tw / 2 + 40f, y + h * 0.04f)
        c.drawRoundRect(rf, h * 0.04f, h * 0.04f, p)
        p.style = Paint.Style.STROKE; p.strokeWidth = 3f; p.color = ca(col, a)
        c.drawRoundRect(rf, h * 0.04f, h * 0.04f, p)
        fitText(c, bannerText, w / 2, y, w * 0.8f, h * 0.045f, ca(Color.WHITE, a))
    }

    private fun drawOver(c: Canvas) {
        val w = width.toFloat(); val h = height.toFloat()
        p.reset(); p.color = 0xCC02040E.toInt()
        c.drawRect(0f, 0f, w, h, p)
        val title = if (game.winner in 0..1) "🏆 ${names[game.winner]} برنده شد!" else "مساوی شد"
        if (game.winner in 0..1) {
            val ar = h * 0.14f
            AvatarArt.draw(c, avatars[game.winner], w / 2, h * 0.30f, ar, tAnim)
        }
        fitText(c, title, w / 2, h * 0.52f, w * 0.8f, h * 0.10f, 0xFFFFD54F.toInt())
        fitText(c, game.message, w / 2, h * 0.64f, w * 0.8f, h * 0.05f, Color.WHITE)
        val a = 0.5f + 0.5f * sin(tAnim * 3f)
        fitText(c, "برای بازگشت لمس کنید", w / 2, h * 0.76f, w * 0.8f, h * 0.045f, ca(0xFFB0BEC5.toInt(), 0.5f + 0.5f * a))
        // ذرات روی همه چیز
        c.save(); c.translate(ox, oy); c.scale(scale, scale); drawParticles(c); c.restore()
    }
}
