package com.billiards

import android.media.*
import android.util.Base64

/** پیام صوتی: دکمه را نگه دار، حرف بزن، رها کن (حداکثر ۱۰ ثانیه) */
class Voice(private val send: (String) -> Unit) {
    @Volatile private var recording = false
    private val got = StringBuilder()

    fun record(sec: Int, done: (Boolean) -> Unit) {
        if (recording) return
        val min = AudioRecord.getMinBufferSize(RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        if (min <= 0) return
        val rec = try {
            AudioRecord(MediaRecorder.AudioSource.VOICE_COMMUNICATION, RATE, AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT, maxOf(min, FRAME * 4)).also { it.startRecording() }
        } catch (e: Exception) { return }
        recording = true
        Thread {
            val codec = Adpcm()
            val packets = ArrayList<String>()
            val pcm = ShortArray(FRAME)
            while (recording && packets.size < sec * 5) {
                var n = 0
                while (n < FRAME) { val r = rec.read(pcm, n, FRAME - n); if (r <= 0) break; n += r }
                if (n < FRAME) break
                packets.add(Base64.encodeToString(codec.encode(pcm), Base64.NO_WRAP))
            }
            recording = false
            try { rec.stop() } catch (e: Exception) { }
            rec.release()
            // خیلی کوتاه‌ها فرستاده نمی‌شوند
            if (packets.size >= 2) {
                val parts = packets.chunked(6)   // سرور پیام بالای ۸۰۰۰ نویسه را قطع می‌کند
                for ((i, c) in parts.withIndex()) send("VOICE|M|${if (i == parts.lastIndex) 1 else 0}|" + c.joinToString(","))
            }
            done(packets.size >= 2)
        }.start()
    }

    fun stop() { recording = false }

    fun receive(last: Boolean, data: String, deaf: Boolean) {
        if (got.length < 80_000) { if (got.isNotEmpty()) got.append(','); got.append(data) }
        if (!last) return
        val all = got.toString()
        got.setLength(0)
        if (!deaf) play(all)
    }

    private fun play(data: String) = Thread {
        try {
            val frames = data.split(',').map { Adpcm.decode(Base64.decode(it, Base64.DEFAULT)) }
            val pcm = ShortArray(frames.sumOf { it.size })
            var at = 0
            for (f in frames) { f.copyInto(pcm, at); at += f.size }
            val track = AudioTrack.Builder()
                .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
                .setAudioFormat(AudioFormat.Builder().setSampleRate(RATE).setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT).build())
                .setTransferMode(AudioTrack.MODE_STATIC).setBufferSizeInBytes(pcm.size * 2).build()
            track.write(pcm, 0, pcm.size)
            track.play()
            Thread.sleep(pcm.size * 1000L / RATE + 200)
            track.release()
        } catch (e: Exception) { }
    }.start()

    private companion object { const val RATE = 8000; const val FRAME = 1600 }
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
