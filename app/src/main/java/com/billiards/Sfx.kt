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

    private var pool: SoundPool? = null
    private val ids = IntArray(8)
    var enabled = true
    private const val SR = 22050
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

    private fun gen(ms: Int, f: (Float) -> Float): ShortArray {
        val n = SR * ms / 1000
        val d = ShortArray(n)
        for (i in 0 until n) d[i] = (f(i / SR.toFloat()).coerceIn(-1f, 1f) * 30000f).toInt().toShort()
        return d
    }

    private val rnd = java.util.Random(3)
    private fun noise() = rnd.nextFloat() * 2f - 1f

    fun init(ctx: Context) {
        if (ready) return
        val prefs = ctx.getSharedPreferences("b", Context.MODE_PRIVATE)
        enabled = prefs.getBoolean("sound", true)
        try {
            val dir = ctx.cacheDir
            val files = Array(8) { File(dir, "sfx$it.wav") }
            wav(files[CLICK], gen(110) { t -> val e = exp(-t * 55f); (sin(2 * PI.toFloat() * 2600f * t) * 0.6f + sin(2 * PI.toFloat() * 4100f * t) * 0.35f + noise() * 0.15f * exp(-t * 400f)) * e })
            wav(files[RAIL], gen(160) { t -> val e = exp(-t * 28f); (sin(2 * PI.toFloat() * 150f * t) * 0.8f + noise() * 0.25f * exp(-t * 120f)) * e })
            wav(files[POCKET], gen(420) { t -> (sin(2 * PI.toFloat() * (120f - t * 120f) * t) * 0.7f * exp(-t * 7f) + noise() * 0.22f * exp(-t * 14f) + (if (t > 0.17f && t < 0.28f) sin(2 * PI.toFloat() * 900f * t) * 0.35f * exp(-(t - 0.17f) * 40f) else 0f)) })
            wav(files[CUE], gen(90) { t -> val e = exp(-t * 60f); (sin(2 * PI.toFloat() * 520f * t) * 0.5f + noise() * 0.6f * exp(-t * 300f)) * e })
            wav(files[UI], gen(60) { t -> sin(2 * PI.toFloat() * 1100f * t) * exp(-t * 70f) * 0.6f })
            wav(files[FOUL], gen(380) { t -> sin(2 * PI.toFloat() * (300f - t * 280f) * t) * 0.6f * (1f - t / 0.38f) })
            wav(files[WIN], gen(700) { t ->
                val f = when { t < 0.15f -> 523f; t < 0.3f -> 659f; t < 0.45f -> 784f; else -> 1047f }
                sin(2 * PI.toFloat() * f * t) * 0.5f * exp(-(t % 0.15f) * 6f)
            })
            wav(files[JAW], gen(80) { t -> val e = exp(-t * 70f); (sin(2 * PI.toFloat() * 1800f * t) * 0.5f + noise() * 0.2f) * e })
            val attrs = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
            val sp = SoundPool.Builder().setMaxStreams(10).setAudioAttributes(attrs).build()
            for (i in 0 until 8) ids[i] = sp.load(files[i].absolutePath, 1)
            pool = sp
            ready = true
        } catch (e: Throwable) { ready = false }
    }

    fun play(type: Int, vol: Float = 1f, rate: Float = 1f) {
        if (!enabled || !ready) return
        val v = vol.coerceIn(0.05f, 1f)
        pool?.play(ids[type], v, v, 1, 0, rate.coerceIn(0.5f, 2f))
    }
}
