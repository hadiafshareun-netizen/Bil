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
        v.onOver = { winner -> Profile.addResult(prefs, winner == local, winner == -1) }
        setContentView(v)
        if (mode == 1) {
            BtLink.onClosed = {
                Toast.makeText(this, "اتصال قطع شد", Toast.LENGTH_SHORT).show()
                finish()
            }
            BtLink.setListener { line -> v.onMessage(line) }
            BtLink.send("NAME|$my|${if (myAvatar < 0) 0 else myAvatar}|${v.cueStyle.id}")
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
        if (mode == 1) BtLink.close()
    }
}
