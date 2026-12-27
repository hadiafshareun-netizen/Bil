package com.billiards

import android.app.Activity
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.WindowManager
import android.widget.Toast

class GameActivity : Activity() {
    private var mode = 0
    private var vibrate = true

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

    @Suppress("DEPRECATION")
    private fun vib(ms: Long) {
        try {
            val v = getSystemService(Vibrator::class.java)
            if (Build.VERSION.SDK_INT >= 26) v.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
            else v.vibrate(ms)
        } catch (e: Exception) { }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (mode == 1) {
            BtLink.close()
            if (!Online.bothShot) Profile.refundPending(getSharedPreferences("b", MODE_PRIVATE))
        }
    }
}
