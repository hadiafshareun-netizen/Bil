package com.billiards

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool

/** افکت‌های صوتی ساخته‌شده با کد (بدون فایل صوتی): برخورد توپ، دیواره، جیب، ضربه چوب، کلیک و ... */
object Sfx {
    const val CLICK = 0      // توپ به توپ
    const val RAIL = 1
    const val POCKET = 2
    const val CUE = 3
    const val UI = 4
    const val FOUL = 5
    const val WIN = 6
    const val JAW = 7
    const val TICK = 8       // تیک‌تاک ده ثانیه‌ی آخر

    /** بسته‌های صدای توپ: نام، توپ به توپ (f1,f2,افت,نویز)، دیواره (f,افت,نویز)، چوب (f) */
    class Pack(val name: String)
    val packs = arrayOf(Pack("کلاسیک"), Pack("چوبی"), Pack("شیشه‌ای"), Pack("نرم"), Pack("تیز"))

    private var pool: SoundPool? = null
    private val ids = IntArray(9)
    var enabled = true
    private var settings: android.content.SharedPreferences? = null
    private var vibrator: android.os.Vibrator? = null
    private var ready = false

    fun init(ctx: Context) {
        vibrator = ctx.applicationContext.getSystemService(Context.VIBRATOR_SERVICE) as? android.os.Vibrator
        settings = ctx.applicationContext.getSharedPreferences("b", Context.MODE_PRIVATE)
        if (ready) return
        val prefs = ctx.getSharedPreferences("b", Context.MODE_PRIVATE)
        enabled = prefs.getBoolean("sound", true)
        try {
            val k = prefs.getInt("ballSnd", 0).coerceIn(0, packs.size - 1)
            // ترتیب باید با شماره‌ی صداها (CLICK ... TICK) یکی باشد
            val files = arrayOf("click$k", "rail$k", "pocket", "cue$k", "ui", "foul", "win", "jaw", "tick")
            val attrs = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
            val sp = SoundPool.Builder().setMaxStreams(10).setAudioAttributes(attrs).build()
            for (i in 0 until 9) ctx.assets.openFd("sfx/${files[i]}.wav").use { ids[i] = sp.load(it, 1) }
            pool = sp
            ready = true
        } catch (e: Throwable) { ready = false }
    }

    /** بعد از تغییر بسته‌ی صدا در تنظیمات: دوباره می‌سازد و یک نمونه پخش می‌کند */
    fun reloadAndPreview(ctx: Context) {
        try { pool?.release() } catch (e: Throwable) { }
        pool = null
        ready = false
        init(ctx)
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({ play(CLICK, 1f, 1f) }, 400)
    }

    // لرزش کوتاه برای ضربه، جیب، خطا، برد و ثانیه‌های آخر
    private fun buzz(type: Int, vol: Float) {
        if (settings?.getBoolean("vibe", true) != true) return
        val ms = when (type) { CUE -> 12L + (vol * 25).toLong(); POCKET -> 45L; FOUL -> 180L; WIN -> 350L; TICK -> 15L; else -> return }
        val game = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).build()
        @Suppress("DEPRECATION")
        runCatching {
            if (android.os.Build.VERSION.SDK_INT >= 26) vibrator?.vibrate(android.os.VibrationEffect.createOneShot(ms, 255), game)
            else vibrator?.vibrate(ms)
        }
    }

    fun play(type: Int, vol: Float = 1f, rate: Float = 1f) {
        buzz(type, vol.coerceIn(0f, 1f))
        if (!enabled || !ready) return
        val v = vol.coerceIn(0.05f, 1f)
        pool?.play(ids[type], v, v, 1, 0, rate.coerceIn(0.5f, 2f))
    }
}
