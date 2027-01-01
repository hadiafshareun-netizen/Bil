package com.billiards

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import kotlin.math.*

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
    class Pack(val name: String, val f1: Float, val f2: Float, val dec: Float, val nz: Float,
               val rf: Float, val rdec: Float, val rnz: Float, val cf: Float)
    val packs = arrayOf(
        Pack("کلاسیک", 2100f, 3350f, 230f, 0.12f, 130f, 45f, 0.12f, 620f),
        Pack("چوبی", 1150f, 1900f, 200f, 0.08f, 105f, 40f, 0.10f, 430f),
        Pack("شیشه‌ای", 2900f, 4300f, 130f, 0.03f, 190f, 38f, 0.06f, 850f),
        Pack("نرم", 850f, 1350f, 190f, 0.03f, 85f, 42f, 0.05f, 330f),
        Pack("تیز", 2600f, 4700f, 280f, 0.20f, 160f, 50f, 0.20f, 750f)
    )

    private var pool: SoundPool? = null
    private val ids = IntArray(9)
    var enabled = true
    private var settings: android.content.SharedPreferences? = null
    private var vibrator: android.os.Vibrator? = null
    private const val SR = 44100
    private var ready = false

    private fun wav(file: File, data: ShortArray) {
        val out: OutputStream = FileOutputStream(file)
        val n = data.size * 2
        fun i32(v: Int) { out.write(v and 255); out.write((v shr 8) and 255); out.write((v shr 16) and 255); out.write((v shr 24) and 255) }
        fun i16(v: Int) { out.write(v and 255); out.write((v shr 8) and 255) }
        out.write("RIFF".toByteArray()); i32(36 + n); out.write("WAVE".toByteArray())
        out.write("fmt ".toByteArray()); i32(16); i16(1); i16(1); i32(SR); i32(SR * 2); i16(2); i16(16)
        out.write("data".toByteArray()); i32(n)
        for (s in data) i16(s.toInt())
        out.close()
    }

    // ورود و خروج نرم و حذف زیرهای تیز تا گوش اذیت نشود
    private fun gen(ms: Int, f: (Float) -> Float): ShortArray {
        val n = SR * ms / 1000
        val d = ShortArray(n)
        var low = 0f
        for (i in 0 until n) {
            low += 0.5f * (f(i / SR.toFloat()) - low)
            val edge = minOf(1f, i / (SR * 0.0008f), (n - i) / (SR * 0.008f))
            d[i] = ((low * edge).coerceIn(-1f, 1f) * 24000f).toInt().toShort()
        }
        return d
    }

    private val rnd = java.util.Random(3)
    private fun noise() = rnd.nextFloat() * 2f - 1f

    fun init(ctx: Context) {
        vibrator = ctx.applicationContext.getSystemService(Context.VIBRATOR_SERVICE) as? android.os.Vibrator
        settings = ctx.applicationContext.getSharedPreferences("b", Context.MODE_PRIVATE)
        if (ready) return
        val prefs = ctx.getSharedPreferences("b", Context.MODE_PRIVATE)
        enabled = prefs.getBoolean("sound", true)
        try {
            val dir = ctx.cacheDir
            val files = Array(9) { File(dir, "sfx$it.wav") }
            val pk = packs[prefs.getInt("ballSnd", 0).coerceIn(0, packs.size - 1)]
            val tau = 2 * PI.toFloat()
            fun tone(f: Float, t: Float) = sin(tau * f * t)
            wav(files[CLICK], gen(70) { t -> (tone(pk.f1, t) * 0.55f + tone(pk.f2, t) * 0.25f * exp(-t * 150f) + tone(pk.f1 * 0.42f, t) * 0.2f) * exp(-t * pk.dec) + noise() * pk.nz * exp(-t * 900f) })
            wav(files[RAIL], gen(140) { t -> (tone(pk.rf, t) * 0.65f + tone(pk.rf * 2.3f, t) * 0.18f * exp(-t * 60f)) * exp(-t * pk.rdec) + noise() * pk.rnz * exp(-t * 220f) })
            var roll = 0f
            wav(files[POCKET], gen(450) { t ->
                roll += 0.08f * (noise() - roll)
                tone(110f, t) * 0.6f * exp(-t * 22f) + roll * 1.4f * exp(-t * 7f) + (if (t > 0.16f) tone(240f, t) * 0.3f * exp(-(t - 0.16f) * 35f) else 0f)
            })
            wav(files[CUE], gen(90) { t -> (tone(pk.cf, t) * 0.5f + tone(pk.cf * 2.7f, t) * 0.2f * exp(-t * 90f)) * exp(-t * 75f) + noise() * 0.25f * exp(-t * 600f) })
            wav(files[UI], gen(45) { t -> tone(660f, t) * 0.35f * exp(-t * 90f) })
            wav(files[FOUL], gen(320) { t -> tone(220f - t * 120f, t) * 0.4f * exp(-t * 6f) })
            fun bell(f: Float, t: Float) = if (t < 0f) 0f else (tone(f, t) + 0.25f * tone(f * 2f, t)) * exp(-t * 7f)
            wav(files[WIN], gen(900) { t -> (bell(523f, t) + bell(659f, t - 0.13f) + bell(784f, t - 0.26f) + bell(1047f, t - 0.39f)) * 0.22f })
            wav(files[JAW], gen(70) { t -> tone(780f, t) * 0.4f * exp(-t * 90f) + noise() * 0.1f * exp(-t * 500f) })
            wav(files[TICK], gen(50) { t -> tone(950f, t) * 0.4f * exp(-t * 110f) })
            val attrs = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
            val sp = SoundPool.Builder().setMaxStreams(10).setAudioAttributes(attrs).build()
            for (i in 0 until 9) ids[i] = sp.load(files[i].absolutePath, 1)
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
