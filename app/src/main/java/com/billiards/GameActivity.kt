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
    private var call = IDLE
    private var ringDialog: AlertDialog? = null
    private var afterMic: ((Boolean) -> Unit)? = null
    private val handler = Handler(Looper.getMainLooper())
    private val ringTimeout: Runnable = Runnable {
        if (call == CALLING || call == RINGING) {
            endCall(true)
            say("تماس پاسخ داده نشد")
        }
    }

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
        if (mode == 1) {
            voice = Voice(applicationContext) { BtLink.send(it) }
            v.onCallTap = { if (call == IDLE) startCall() else endCall(true) }
            v.onMuteTap = { voice?.let { it.muted = !it.muted; v.micMuted = it.muted } }
            v.onTypeChat = { typeChat() }
            v.onVoice = { onVoice(it) }
        }
        v.onFeedback = { t -> if (vibrate) vib(if (t == 1) 30L else 120L) }
        // ورودی فقط برای یک دست است؛ برنده جایزه را می‌گیرد، بازنده هیچ
        val fee = intent.getIntExtra("fee", 0)
        var settled = false
        val cupRisk = intent.getIntExtra("cupRisk", 0)
        fun cupResult(won: Boolean, draw: Boolean) {
            val change = if (won) cupRisk + Profile.cupWin(fee) else if (draw) cupRisk else 0
            prefs.edit().putInt("trophies", Profile.cups(prefs) + change).apply()
            val text = if (won) "+${Profile.cupWin(fee)} جام" else if (draw) "جام بدون تغییر" else "-$cupRisk جام"
            Toast.makeText(this, "🏆 $text", Toast.LENGTH_LONG).show()
        }
        v.onOver = { winner ->
            if (mode == 1) endCall(true)
            if (fee > 0) Profile.clearPending(prefs)
            if (fee > 0 && winner != -1) BtLink.send("RESULT|" + if (winner == local) 1 else 0)
            val before = Profile.wallet(prefs)
            Profile.addResult(prefs, winner == local, winner == -1)
            if (fee > 0) {
                val pay = if (settled) 0 else if (winner == local) fee * 9 / 5 else if (winner == -1) fee else 0
                if (!settled) cupResult(winner == local, winner == -1)
                settled = true
                prefs.edit().putInt("wallet", before + pay).apply()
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
                    prefs.edit().putInt("wallet", Profile.wallet(prefs) + fee * 9 / 5).apply()
                    cupResult(true, false)
                }
                Toast.makeText(this, "اتصال قطع شد", Toast.LENGTH_SHORT).show()
                finish()
            }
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
        if (!ok) say("برای تماس و چت آنلاین، سرور بازی باید به‌روز شود")
        return ok
    }

    private fun setCall(s: Int) {
        call = s
        view?.callState = if (s == ACTIVE) 2 else if (s == CALLING) 1 else 0
        view?.micMuted = voice?.muted == true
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

    private fun startCall() {
        if (view?.game?.over == true || !canTalk()) return
        withMic { ok ->
            if (!ok) say("بدون اجازه‌ی میکروفون تماس ممکن نیست")
            else if (call == IDLE) {
                setCall(CALLING)
                BtLink.send("VOICE|REQ")
                handler.postDelayed(ringTimeout, 30_000)
            }
        }
    }

    private fun onVoice(parts: List<String>) {
        when (parts.getOrNull(1)) {
            "D" -> if (call == ACTIVE) voice?.play(parts.getOrElse(2) { "" })
            "REQ" -> if (call == IDLE) ring() else if (call == CALLING) connect(true)
            "OK" -> if (call == CALLING) connect(false) else if (call == IDLE) BtLink.send("VOICE|END")
            "END" -> if (call != IDLE) {
                endCall(false)
                say("تماس پایان یافت")
            }
        }
    }

    private fun ring() {
        if (view?.game?.over == true || isFinishing) return
        setCall(RINGING)
        handler.postDelayed(ringTimeout, 30_000)
        ringDialog = AlertDialog.Builder(this)
            .setTitle("📞 تماس صوتی")
            .setMessage("حریف می‌خواهد با شما صحبت کند.")
            .setCancelable(false)
            .setPositiveButton("قبول") { _, _ ->
                withMic { ok ->
                    if (call == RINGING) {
                        if (ok) connect(true) else {
                            endCall(true)
                            say("بدون اجازه‌ی میکروفون تماس ممکن نیست")
                        }
                    }
                }
            }
            .setNegativeButton("رد") { _, _ -> endCall(true) }
            .create()
        ringDialog?.setOnDismissListener { Ui.fullscreen(this) }
        ringDialog?.show()
    }

    private fun connect(answer: Boolean) {
        handler.removeCallbacks(ringTimeout)
        if (voice?.start() != true) {
            endCall(true)
            say("میکروفون در دسترس نیست")
            return
        }
        setCall(ACTIVE)
        volumeControlStream = AudioManager.STREAM_VOICE_CALL
        if (answer) BtLink.send("VOICE|OK")
    }

    private fun endCall(tell: Boolean) {
        if (call == IDLE) return
        handler.removeCallbacks(ringTimeout)
        ringDialog?.dismiss()
        ringDialog = null
        voice?.stop()
        voice?.muted = false
        volumeControlStream = AudioManager.USE_DEFAULT_STREAM_TYPE
        setCall(IDLE)
        if (tell) BtLink.send("VOICE|END")
    }

    private fun typeChat() {
        if (!canTalk()) return
        val input = EditText(this)
        input.hint = "پیام شما (حداکثر ۶۰ حرف)"
        input.filters = arrayOf(InputFilter.LengthFilter(60))
        input.setSingleLine()
        input.imeOptions = EditorInfo.IME_FLAG_NO_EXTRACT_UI
        val d = AlertDialog.Builder(this)
            .setView(input)
            .setPositiveButton("ارسال") { _, _ -> view?.sendText(input.text.toString()) }
            .setNegativeButton("لغو", null)
            .create()
        d.setOnDismissListener { Ui.fullscreen(this) }
        d.window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE)
        d.show()
        input.requestFocus()
    }

    override fun onStop() {
        super.onStop()
        endCall(true)   // میکروفون در پس‌زمینه روشن نمی‌ماند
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
        private const val IDLE = 0
        private const val CALLING = 1
        private const val RINGING = 2
        private const val ACTIVE = 3
    }

    override fun onDestroy() {
        super.onDestroy()
        if (mode == 1) {
            BtLink.close()
            if (!Online.bothShot) Profile.refundPending(getSharedPreferences("b", MODE_PRIVATE))
        }
    }
}
