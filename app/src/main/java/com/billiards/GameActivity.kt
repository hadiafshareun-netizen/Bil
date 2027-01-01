package com.billiards

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.pm.PackageManager
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.text.InputFilter
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.Button
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.view.View
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.WindowManager
import android.widget.Toast

class GameActivity : Activity() {
    private var mode = 0
    private var vibrate = true
    private var view: GameView? = null
    private var voice: Voice? = null
    private var chatLog: TextView? = null
    private val history = ArrayList<String>()
    private var chatsInGame = 0
    private var chatDialog: android.app.Dialog? = null
    private val store by lazy { getSharedPreferences("b", MODE_PRIVATE) }
    private var afterMic: ((Boolean) -> Unit)? = null
    private val handler = Handler(Looper.getMainLooper())

    /** عکس کوچک‌شده تا در یک پیام جا شود */
    private fun encodePhoto(b: android.graphics.Bitmap): String {
        val small = android.graphics.Bitmap.createScaledBitmap(b, 96, 96, true)
        var q = 70
        while (true) {
            val out = java.io.ByteArrayOutputStream()
            small.compress(android.graphics.Bitmap.CompressFormat.JPEG, q, out)
            val text = android.util.Base64.encodeToString(out.toByteArray(), android.util.Base64.NO_WRAP)
            if (text.length < 7500 || q <= 20) return text
            q -= 10
        }
    }

    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        Ui.fullscreen(this)
        Assets.init(this)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        mode = intent.getIntExtra("mode", 0)
        val level = intent.getIntExtra("level", 2)
        val local = intent.getIntExtra("local", 0)
        if (s == null) Ui.countPlay(this, if (mode == 0) "robot" else if (BtLink.remote != null) "online" else "bt")
        val prefs = getSharedPreferences("b", MODE_PRIVATE)
        vibrate = prefs.getBoolean("vibe", true)
        val my = Profile.name(prefs).replace("|", " ")
        val myAvatar = Profile.avatar(prefs)
        val names = arrayOf("", "")
        val avatars = intArrayOf(0, 0)
        names[local] = my; avatars[local] = myAvatar
        names[1 - local] = if (mode == 0) "ربات" else "حریف"
        avatars[1 - local] = 0
        AvatarArt.oppPhoto = null
        val myLevel = Profile.info(prefs).level
        if (mode == 1) names[local] = "$my • سطح $myLevel"
        val v = GameView(this, mode, level, local, names, avatars)
        v.game.configure(
            intent.getBooleanExtra("pro", true),
            intent.getIntExtra("shotSec", 45),
            intent.getIntExtra("matchSec", 0)
        )
        v.tableStyle = Profile.equippedTable(prefs)
        v.cueStyle = Profile.equippedCue(prefs)
        v.guideMode = if (prefs.getInt("guide", 1) >= 1) 1 else 0
        v.onExit = { finish() }
        view = v
        v.onExitTap = { confirmExit() }
        v.editHud = intent.getBooleanExtra("editHud", false)
        v.onChatLine = { mine, t -> addLine(mine, t) }
        if (mode == 1) {
            voice = Voice { BtLink.send(it) }
            v.voiceSec = Talk.rules(store).sec
            v.onTalk = { onTalk(it) }
            v.onMuteTap = { deaf = !deaf; v.deaf = deaf; BtLink.send("VOICE|MUTE|" + if (deaf) 1 else 0) }
            v.onTypeChat = { typeChat() }
            v.onVoice = { onVoice(it) }
        }
        // ورودی فقط برای یک دست است؛ برنده جایزه را می‌گیرد، بازنده هیچ
        val fee = intent.getIntExtra("fee", 0)
        var settled = false
        val cupRisk = intent.getIntExtra("cupRisk", 0)
        fun cupResult(won: Boolean, draw: Boolean) {
            val friendly = intent.getBooleanExtra("friendly", false)
            val change = if (friendly) 0 else if (won) cupRisk + Profile.cupWin(fee) else if (draw) cupRisk else 0
            prefs.edit().putInt("trophies", Profile.cups(prefs) + change).apply()
            val text = if (friendly) "بازی دوستانه؛ بدون جام" else if (won) "+${Profile.cupWin(fee)} جام" else if (draw) "جام بدون تغییر" else "-$cupRisk جام"
            Toast.makeText(this, "🏆 $text", Toast.LENGTH_LONG).show()
        }
        v.onOver = { winner ->
            voice?.stop()
            if (fee > 0) Profile.clearPending(prefs)
            if (fee > 0 && winner != -1) BtLink.send("RESULT|" + if (winner == local) 1 else 0)
            val before = Profile.wallet(prefs)
            Profile.addResult(prefs, winner == local, winner == -1)
            if (fee > 0) {
                val pay = if (settled) 0 else if (winner == local) fee * (200 - cutPct()) / 100 else if (winner == -1) fee else 0
                if (!settled) cupResult(winner == local, winner == -1)
                settled = true
                Flow.add(prefs, "win", pay); Flow.add(prefs, "cut", fee * cutPct() / 100)
                prefs.edit().putInt("wallet", before + pay).apply()
            } else if (winner == local && !intent.getBooleanExtra("friendly", false) && (mode == 0 || BtLink.remote == null)) {
                val pay = prefs.getInt(if (mode == 0) "robotPay" else "btPay", 0)
                val day = (System.currentTimeMillis() / 86400000L).toString()
                val n = if (prefs.getString("payDay", "") == day) prefs.getInt("payN", 0) else 0
                if (pay > 0 && n < prefs.getInt("payCap", 0)) {
                    Flow.add(prefs, if (mode == 0) "robot" else "bt", pay)
                    prefs.edit().putInt("wallet", before + pay).putString("payDay", day).putInt("payN", n + 1).apply()
                    Toast.makeText(this, "پاداش برد: $pay سکه", Toast.LENGTH_LONG).show()
                }
            }
        }
        setContentView(v)
        if (mode == 1) {
            BtLink.onClosed = {
                if (fee > 0 && !settled && !Online.bothShot) {
                    settled = true
                    Profile.refundPending(prefs)
                    Toast.makeText(this, "بازی شروع نشده بود؛ سکه و جامی حساب نشد", Toast.LENGTH_LONG).show()
                } else if (fee > 0 && !settled && Online.opponentLeft) {
                    settled = true
                    Flow.add(prefs, "win", fee * (200 - cutPct()) / 100)
                    prefs.edit().putInt("wallet", Profile.wallet(prefs) + fee * (200 - cutPct()) / 100).apply()
                    cupResult(true, false)
                }
                Toast.makeText(this, "اتصال قطع شد", Toast.LENGTH_SHORT).show()
                finish()
            }
            Online.onLink = { t -> say(t) }
            BtLink.setListener { line -> v.onMessage(line) }
            BtLink.send("NAME|$my|${if (myAvatar < 0) 0 else myAvatar}|${v.cueStyle.id}")
            BtLink.send("LV|$myLevel")
            if (myAvatar == -1) AvatarArt.photo?.let { BtLink.send("PIC|${encodePhoto(it)}") }
        }
    }

    // ------------------------------------------------------------------ تماس و چت
    private fun say(t: String) = Toast.makeText(this, t, Toast.LENGTH_SHORT).show()

    /** سرور قدیمی با پیام ناشناخته اتصال را قطع می‌کند؛ پس اول مطمئن می‌شویم. بلوتوث سرور ندارد. */
    private fun canTalk(): Boolean {
        val ok = BtLink.remote == null || getSharedPreferences("b", MODE_PRIVATE).getBoolean("talk", false)
        if (!ok) say("برای ویس و چت آنلاین، سرور بازی باید به‌روز شود")
        return ok
    }


    private fun withMic(then: (Boolean) -> Unit) {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) then(true)
        else {
            afterMic = then
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 7)
        }
    }

    override fun onRequestPermissionsResult(code: Int, perms: Array<out String>, results: IntArray) {
        super.onRequestPermissionsResult(code, perms, results)
        if (code != 7) return
        val then = afterMic
        afterMic = null
        then?.invoke(results.firstOrNull() == PackageManager.PERMISSION_GRANTED)
    }

    private var voicesInGame = 0

    /** درصد کسر؛ بازی دوستانه درصد جدا دارد */
    private fun cutPct(): Int {
        val p = getSharedPreferences("b", MODE_PRIVATE)
        val cut = p.getInt("cut", 20)
        return if (intent.getBooleanExtra("friendly", false)) p.getInt("fcut", cut) else cut
    }
    private var deaf = false

    private fun onTalk(down: Boolean) {
        if (!down) { voice?.stop(); return }
        if (view?.game?.over == true || view?.peerMuted == true || !canTalk()) return
        val r = Talk.rules(store)
        if (!r.calls) { say("ویس فعلاً غیرفعال است"); return }
        if (r.callGame > 0 && voicesInGame >= r.callGame) { say("سقف ویس این بازی پر شد"); return }
        if (r.callDaily > 0 && Talk.used(store, "callsUsed") >= r.callDaily + Talk.used(store, "callsBought")) {
            offerExtra(r)
            return
        }
        if (checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            withMic { ok -> say(if (ok) "حالا دکمه را نگه دار و حرف بزن" else "بدون اجازه‌ی میکروفون ویس ممکن نیست") }
            return
        }
        view?.recAt = android.os.SystemClock.elapsedRealtime()
        view?.recording = true
        view?.voiceSec = r.sec
        voice?.record(r.sec) { sent ->
            runOnUiThread {
                if (sent) { voicesInGame++; Talk.add(store, "callsUsed") }
                val v = view ?: return@runOnUiThread
                v.recording = false
                if (android.os.SystemClock.elapsedRealtime() - v.recAt >= r.sec * 1000L - 300) say("زمان تمام شد؛ ویس فرستاده شد")
                v.invalidate()
            }
        }
    }


    private fun offerExtra(r: Talk.Rules) {
        if (!r.extra || Talk.used(store, "callPacks") >= r.extraMax) { say("ویس امروز شما تمام شده است"); return }
        val d = AlertDialog.Builder(this)
            .setTitle("ویس‌های رایگان امروز تمام شد")
            .setMessage("${r.voicePack} ویس دیگر با ${r.price} سکه؟ (موجودی: ${Profile.wallet(store)})")
            .setPositiveButton("خرید") { _, _ ->
                if (Profile.wallet(store) < r.price) say("سکه کافی نیست")
                else {
                    Flow.add(store, "shop", r.price)
                    store.edit().putInt("wallet", Profile.wallet(store) - r.price)
                        .putInt("callsBought", Talk.used(store, "callsBought") + r.voicePack).apply()
                    Talk.add(store, "callPacks")
                }
            }
            .setNegativeButton("نه", null)
            .create()
        d.setOnDismissListener { Ui.fullscreen(this) }
        d.show()
    }

    private fun onVoice(parts: List<String>) {
        when (parts.getOrNull(1)) {
            "M" -> voice?.receive(parts.getOrNull(2) == "1", parts.getOrElse(3) { "" }, deaf)
            "MUTE" -> view?.peerMuted = parts.getOrNull(2) == "1"
        }
    }


    private fun addLine(mine: Boolean, t: String) {
        history.add((if (mine) "شما: " else "حریف: ") + t)
        while (history.size > 50) history.removeAt(0)
        chatLog?.let { log ->
            log.text = history.joinToString("\n")
            (log.parent as? ScrollView)?.let { sc -> sc.post { sc.fullScroll(View.FOCUS_DOWN) } }
        }
    }

    private fun offerChat(r: Talk.Rules) {
        if (!r.chatExtra || Talk.used(store, "chatPacks") >= r.chatMax) return
        val d = AlertDialog.Builder(this)
            .setTitle("پیام‌های رایگان امروز تمام شد")
            .setMessage("${r.chatPack} پیام دیگر با ${r.chatPrice} سکه؟ (موجودی: ${Profile.wallet(store)})")
            .setPositiveButton("خرید") { _, _ ->
                if (Profile.wallet(store) < r.chatPrice) say("سکه کافی نیست")
                else {
                    Flow.add(store, "shop", r.chatPrice)
                    store.edit().putInt("wallet", Profile.wallet(store) - r.chatPrice)
                        .putInt("chatsBought", Talk.used(store, "chatsBought") + r.chatPack).apply()
                    Talk.add(store, "chatPacks")
                }
            }
            .setNegativeButton("نه", null)
            .create()
        d.setOnDismissListener { Ui.fullscreen(this) }
        d.show()
    }

    private fun sendChat(raw: String): Boolean {
        val v = view ?: return false
        if (raw.isBlank() || !canTalk()) return false
        val r = Talk.rules(store)
        val why = when {
            !r.chat -> "چت فعلاً غیرفعال است"
            r.chatGame > 0 && chatsInGame >= r.chatGame -> "سقف پیام این بازی پر شد"
            r.chatDaily > 0 && Talk.used(store, "chatsUsed") >= r.chatDaily + Talk.used(store, "chatsBought") -> { offerChat(r); "سقف پیام امروز پر شد" }
            else -> null
        }
        if (why != null) { say(why); return false }
        val t = Talk.clean(raw.replace('|', ' ').replace('\n', ' ').trim().take(60), store)
        chatsInGame++
        Talk.add(store, "chatsUsed")
        v.sendText(t)
        addLine(true, t)
        chatDialog?.dismiss()
        return true
    }

    /** چت آزاد: تاریخچه، پیام‌های آماده و کادر نوشتن */
    private fun typeChat() {
        val v = view ?: return
        val pad = Ui.dp(this, 12)
        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        box.layoutDirection = View.LAYOUT_DIRECTION_RTL
        box.setPadding(pad, pad, pad, pad)
        val log = TextView(this)
        log.textSize = 15f
        log.setTextColor(-1)
        val scroll = ScrollView(this)
        scroll.addView(log)
        box.addView(scroll, LinearLayout.LayoutParams(-1, Ui.dp(this, 96)))
        val rules = org.json.JSONObject(store.getString("rules", null) ?: "{}")
        fun strip(key: String, fallback: String, size: Float) {
            val a = rules.optJSONArray(key)
            val items = if (a == null) fallback.split("|") else (0 until a.length()).map { a.getString(it) }
            val row = LinearLayout(this)
            for (ph in items) {
                val b = TextView(this)
                b.text = ph
                b.textSize = size
                b.setTextColor(-1)
                b.background = Glass.panel(this, 18)
                b.setPadding(Ui.dp(this, 12), Ui.dp(this, 7), Ui.dp(this, 12), Ui.dp(this, 7))
                b.setOnClickListener { sendChat(ph) }
                row.addView(b, LinearLayout.LayoutParams(-2, -2).apply { setMargins(pad / 4, pad / 3, pad / 4, pad / 3) })
            }
            val h = HorizontalScrollView(this)
            h.addView(row)
            box.addView(h)
        }
        strip("emojis", "😀|😂|😍|😎|😅|😡|👏|👍|🔥|🎱", 22f)
        strip("quick", "سلام 👋|بزن بریم!|ضربه عالی 👏|شانس آوردی 😅|خسته نباشی", 15f)
        val line = LinearLayout(this)
        val input = EditText(this)
        input.setTextColor(-1)
        input.setHintTextColor(0x99FFFFFF.toInt())
        input.hint = "پیام خود را بنویسید"
        input.filters = arrayOf(InputFilter.LengthFilter(60))
        input.setSingleLine()
        input.imeOptions = EditorInfo.IME_FLAG_NO_EXTRACT_UI or EditorInfo.IME_ACTION_SEND
        val send = Button(this)
        send.text = "ارسال"
        fun push() { if (sendChat(input.text.toString())) input.setText("") }
        send.setOnClickListener { push() }
        input.setOnEditorActionListener { _, _, _ -> push(); true }
        line.addView(input, LinearLayout.LayoutParams(0, -2, 1f))
        line.addView(send)
        box.addView(line)
        val d = Pop.show(this, "💬 گفتگو", box, buttons = listOf(
            Triple(if (v.hideOpp) "نمایش پیام حریف" else "بی‌صدا کردن حریف", intArrayOf(0xEE60A5FA.toInt(), 0xEE1D4ED8.toInt()), { v.hideOpp = !v.hideOpp })), x = true)
        d.setOnDismissListener { chatLog = null; chatDialog = null; Ui.fullscreen(this) }
        chatDialog = d
        chatLog = log
        log.text = history.joinToString("\n")
        scroll.post { scroll.fullScroll(View.FOCUS_DOWN) }
    }

    private fun confirmExit() {
        if (view?.game?.over == true) { finish(); return }
        val d = AlertDialog.Builder(this)
            .setTitle("خروج از بازی؟")
            .setMessage(if (mode == 1) "اتصال قطع می‌شود و در بازی آنلاین ممکن است باخت حساب شود." else "بازی ناتمام می‌ماند.")
            .setPositiveButton("خروج") { _, _ -> finish() }
            .setNegativeButton("ادامه‌ی بازی", null)
            .create()
        d.setOnDismissListener { Ui.fullscreen(this) }
        d.show()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() = confirmExit()

    private val pumpHandler = android.os.Handler(android.os.Looper.getMainLooper())
    private val pump = object : Runnable {
        override fun run() {
            view?.pump()
            pumpHandler.postDelayed(this, 40)
        }
    }

    override fun onStart() {
        super.onStart()
        pumpHandler.removeCallbacks(pump)
    }

    override fun onStop() {
        super.onStop()
        voice?.stop()
        if (mode == 1 && !isFinishing) pumpHandler.post(pump)
    }

    @Suppress("DEPRECATION")
    private fun vib(ms: Long) {
        try {
            val v = getSystemService(Vibrator::class.java)
            if (Build.VERSION.SDK_INT >= 26) v.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
            else v.vibrate(ms)
        } catch (e: Exception) { }
    }

    companion object {
    }

    override fun onDestroy() {
        super.onDestroy()
        pumpHandler.removeCallbacks(pump)
        if (mode == 1) {
            Online.onLink = null
            BtLink.close()
            if (!Online.bothShot) Profile.refundPending(getSharedPreferences("b", MODE_PRIVATE))
        }
    }
}
