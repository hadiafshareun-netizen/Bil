package com.billiards

import android.app.Activity
import android.graphics.BitmapFactory
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.WindowManager
import android.widget.Toast

class GameActivity : Activity() {
    private var mode = 0

    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        Ui.fullscreen(this)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        mode = intent.getIntExtra("mode", 0)
        val level = intent.getIntExtra("level", 2)
        val local = intent.getIntExtra("local", 0)
        val prefs = getSharedPreferences("b", MODE_PRIVATE)
        val my = (prefs.getString("name", "بازیکن") ?: "بازیکن").replace("|", " ")
        val names = arrayOf("", "")
        names[local] = my
        names[1 - local] = if (mode == 0) "ربات" else "حریف"
        val v = GameView(this, mode, level, local, names)
        v.game.configure(
            intent.getBooleanExtra("pro", false),
            intent.getIntExtra("shotSec", 45),
            intent.getIntExtra("matchSec", 0)
        )
        v.cueSkin = Profile.equippedCue(prefs)
        v.tableSkin = Profile.equippedTable(prefs)
        try {
            val ti = v.tableSkin.img
            if (ti != null) {
                val rid = resources.getIdentifier(ti, "drawable", packageName)
                if (rid != 0) { v.tableBmp = BitmapFactory.decodeResource(resources, rid); v.tableCal = v.tableSkin.cal }
            }
            val ci = v.cueSkin.img
            if (ci != null) {
                val rid = resources.getIdentifier(ci, "drawable", packageName)
                if (rid != 0) v.cueBmp = BitmapFactory.decodeResource(resources, rid)
            }
        } catch (e: Throwable) { v.tableBmp = null; v.tableCal = null; v.cueBmp = null }
        v.relayout()
        v.onExit = { finish() }
        v.onFeedback = { t -> vib(if (t == 1) 30L else 120L) }
        v.onOver = { winner -> Profile.addResult(prefs, winner == local, winner == -1) }
        setContentView(v)
        if (mode == 1) {
            BtLink.onClosed = {
                Toast.makeText(this, "اتصال قطع شد", Toast.LENGTH_SHORT).show()
                finish()
            }
            BtLink.setListener { line -> v.onMessage(line) }
            BtLink.send("NAME|$my")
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
