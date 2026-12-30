package com.billiards

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.media.audiofx.AcousticEchoCanceler
import android.media.audiofx.NoiseSuppressor
import android.os.Build
import android.util.Base64
import java.util.concurrent.LinkedBlockingDeque
import java.util.concurrent.TimeUnit

/**
 * صدای تماس داخل بازی. هر ۱۰۰ میلی‌ثانیه یک تکه‌ی فشرده (IMA ADPCM) می‌شود
 * و از همان مسیر پیام‌های بازی می‌رود؛ پس در بلوتوث به اینترنت و سرور نیاز ندارد.
 */
class Voice(private val ctx: Context, private val send: (String) -> Unit) {
    @Volatile var muted = false
    @Volatile private var running = false
    private val queue = LinkedBlockingDeque<ShortArray>()
    private val am = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    @SuppressLint("MissingPermission")
    fun start(): Boolean {
        if (running) return true
        val inMin = AudioRecord.getMinBufferSize(RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        val outMin = AudioTrack.getMinBufferSize(RATE, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)
        if (inMin <= 0 || outMin <= 0) return false
        var rec: AudioRecord? = null
        var track: AudioTrack? = null
        try {
            route(true)
            rec = AudioRecord(MediaRecorder.AudioSource.VOICE_COMMUNICATION, RATE,
                AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, maxOf(inMin, FRAME * 4))
            if (rec.state != AudioRecord.STATE_INITIALIZED) throw IllegalStateException()
            track = AudioTrack.Builder()
                .setAudioAttributes(AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
                .setAudioFormat(AudioFormat.Builder().setSampleRate(RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT).build())
                .setBufferSizeInBytes(maxOf(outMin, FRAME * 4))
                .build()
            rec.startRecording()
            if (rec.recordingState != AudioRecord.RECORDSTATE_RECORDING) throw IllegalStateException()
            track.play()
        } catch (e: Exception) {
            rec?.release()
            track?.release()
            route(false)
            return false
        }
        running = true
        queue.clear()
        capture(rec)
        playback(track)
        return true
    }

    private fun capture(rec: AudioRecord) = Thread {
        val echo = if (AcousticEchoCanceler.isAvailable()) AcousticEchoCanceler.create(rec.audioSessionId) else null
        val noise = if (NoiseSuppressor.isAvailable()) NoiseSuppressor.create(rec.audioSessionId) else null
        echo?.enabled = true
        noise?.enabled = true
        val pcm = ShortArray(FRAME)
        val codec = Adpcm()
        var hang = 0
        try {
            while (running) {
                var n = 0
                while (n < FRAME && running) {
                    val r = rec.read(pcm, n, FRAME - n)
                    if (r <= 0) break
                    n += r
                }
                if (n < FRAME) { Thread.sleep(20); continue }
                // سکوت فرستاده نمی‌شود تا حجم و مصرف سرور کم شود
                var sum = 0.0
                for (s in pcm) sum += s.toDouble() * s
                if (Math.sqrt(sum / FRAME) > SILENCE) hang = 3 else if (hang > 0) hang--
                if (!muted && hang > 0 && running)
                    send("VOICE|D|" + Base64.encodeToString(codec.encode(pcm), Base64.NO_WRAP))
            }
        } catch (e: Exception) {
        } finally {
            echo?.release()
            noise?.release()
            try { rec.stop() } catch (e: Exception) { }
            rec.release()
        }
    }.start()

    private fun playback(track: AudioTrack) = Thread {
        try {
            while (running) {
                val f = queue.poll(200, TimeUnit.MILLISECONDS) ?: continue
                track.write(f, 0, f.size)
            }
        } catch (e: Exception) {
        } finally {
            try { track.stop() } catch (e: Exception) { }
            track.release()
        }
    }.start()

    fun play(data: String) {
        if (!running || data.length > 2000) return
        val pcm = try { Adpcm.decode(Base64.decode(data, Base64.DEFAULT)) } catch (e: Exception) { return }
        queue.offer(pcm)
        while (queue.size > 6) queue.poll()   // تأخیر روی هم جمع نشود
    }

    fun stop() {
        if (!running) return
        running = false
        queue.clear()
        route(false)
    }

    /** بلندگو، مگر این‌که هدفون وصل باشد */
    @Suppress("DEPRECATION")
    private fun route(on: Boolean) {
        try {
            am.mode = if (on) AudioManager.MODE_IN_COMMUNICATION else AudioManager.MODE_NORMAL
            if (Build.VERSION.SDK_INT >= 31) {
                if (!on) { am.clearCommunicationDevice(); return }
                val list = am.availableCommunicationDevices
                val headset = list.firstOrNull {
                    it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET || it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                        it.type == AudioDeviceInfo.TYPE_USB_HEADSET
                }
                (headset ?: list.firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER })
                    ?.let { am.setCommunicationDevice(it) }
            } else {
                am.isSpeakerphoneOn = on && !am.isWiredHeadsetOn
            }
        } catch (e: Exception) { }
    }

    /** هر تکه: ۲ بایت مقدار آغازین، ۱ بایت گام، بعد ۴ بیت برای هر نمونه */
    class Adpcm {
        private var value = 0
        private var index = 0

        fun encode(pcm: ShortArray): ByteArray {
            val out = ByteArray(3 + pcm.size / 2)
            out[0] = (value shr 8).toByte()
            out[1] = value.toByte()
            out[2] = index.toByte()
            for (i in pcm.indices) {
                val step = STEPS[index]
                var diff = pcm[i] - value
                var code = 0
                if (diff < 0) { code = 8; diff = -diff }
                if (diff >= step) { code = code or 4; diff -= step }
                if (diff >= step shr 1) { code = code or 2; diff -= step shr 1 }
                if (diff >= step shr 2) code = code or 1
                value = next(value, code, step)
                index = (index + SHIFT[code and 7]).coerceIn(0, 88)
                val at = 3 + i / 2
                out[at] = (out[at].toInt() or (if (i % 2 == 0) code else code shl 4)).toByte()
            }
            return out
        }

        companion object {
            private val SHIFT = intArrayOf(-1, -1, -1, -1, 2, 4, 6, 8)
            private val STEPS = intArrayOf(
                7, 8, 9, 10, 11, 12, 13, 14, 16, 17, 19, 21, 23, 25, 28, 31, 34, 37, 41, 45, 50, 55, 60, 66, 73, 80, 88, 97,
                107, 118, 130, 143, 157, 173, 190, 209, 230, 253, 279, 307, 337, 371, 408, 449, 494, 544, 598, 658, 724, 796,
                876, 963, 1060, 1166, 1282, 1411, 1552, 1707, 1878, 2066, 2272, 2499, 2749, 3024, 3327, 3660, 4026, 4428, 4871,
                5358, 5894, 6484, 7132, 7845, 8630, 9493, 10442, 11487, 12635, 13899, 15289, 16818, 18500, 20350, 22385,
                24623, 27086, 29794, 32767)

            private fun next(value: Int, code: Int, step: Int): Int {
                var d = step shr 3
                if (code and 4 != 0) d += step
                if (code and 2 != 0) d += step shr 1
                if (code and 1 != 0) d += step shr 2
                return (if (code and 8 != 0) value - d else value + d).coerceIn(-32768, 32767)
            }

            fun decode(b: ByteArray): ShortArray {
                if (b.size < 4) return ShortArray(0)
                var value = ((b[0].toInt() shl 8) or (b[1].toInt() and 255)).toShort().toInt()
                var index = (b[2].toInt() and 255).coerceAtMost(88)
                val out = ShortArray((b.size - 3) * 2)
                for (i in out.indices) {
                    val x = b[3 + i / 2].toInt() and 255
                    val code = if (i % 2 == 0) x and 15 else x shr 4
                    value = next(value, code, STEPS[index])
                    index = (index + SHIFT[code and 7]).coerceIn(0, 88)
                    out[i] = value.toShort()
                }
                return out
            }
        }
    }

    companion object {
        private const val RATE = 8000
        private const val FRAME = 1600
        private const val SILENCE = 300.0
    }
}
