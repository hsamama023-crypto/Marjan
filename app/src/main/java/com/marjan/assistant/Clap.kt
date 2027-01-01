package com.marjan.assistant

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlin.math.abs
import kotlin.math.max

/** Taali pehchanna. Awaaz kahin save ya bheji nahi jati, sirf phone ke andar dekhi jati hai. */
object Clap {
    private const val RATE = 16000
    private const val FRAME = 320 // 20 ms
    private var thread: Thread? = null
    @Volatile private var generation = 0

    /** true = sun raha hai. onClaps(kitni taaliyan) aur onDead background thread se aate hain. */
    @SuppressLint("MissingPermission") // resume() pehle hi ijazat dekh leta hai
    fun start(onClaps: (Int) -> Unit, onDead: () -> Unit): Boolean {
        if (thread?.isAlive == true) return true
        val min = AudioRecord.getMinBufferSize(RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        if (min <= 0) return false
        val mic = try {
            AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION, RATE, AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT, max(min, FRAME * 10))
        } catch (_: Exception) { return false }
        if (mic.state != AudioRecord.STATE_INITIALIZED) { mic.release(); return false }
        try { mic.startRecording() } catch (_: Exception) { mic.release(); return false }
        val mine = ++generation
        thread = Thread {
            val buffer = ShortArray(FRAME)
            val detector = Detector()
            var dead = false
            while (mine == generation) {
                val n = mic.read(buffer, 0, FRAME)
                if (n <= 0) { dead = true; break }
                val claps = detector.feed(buffer, n)
                if (claps >= 2 && mine == generation) onClaps(claps)
            }
            runCatching { mic.stop() }
            mic.release()
            if (dead && mine == generation) onDead()
        }.also { it.start() }
        return true
    }

    fun stop() {
        generation++
        runCatching { thread?.join(200) }
        thread = null
    }

    /** taali = achanak tez aur teekhi awaaz jo foran dab jati hai */
    private class Detector {
        private var frame = 0
        private var floor = 500f
        private var onset = 0
        private var age = 0
        private var count = 0
        private var last = -100

        /** silsila khatam hone par taaliyon ki ginti, warna 0 */
        fun feed(data: ShortArray, n: Int): Int {
            frame++
            var peak = 0
            var crossings = 0
            for (i in 0 until n) {
                peak = max(peak, abs(data[i].toInt()))
                if (i > 0 && (data[i] >= 0) != (data[i - 1] >= 0)) crossings++
            }
            if (onset > 0) {
                age++
                if (peak < onset * 0.4f) { count++; last = frame; onset = 0 }
                else if (age > 8) { onset = 0; count = 0 } // lambi awaaz: taali nahi
            } else if (peak > 9000 && peak > floor * 5 && crossings > n / 10 && frame - last >= 7) {
                onset = peak
                age = 0
            } else floor = floor * 0.95f + peak * 0.05f
            if (count > 0 && onset == 0 && frame - last > 35) { // 0.7 sec khamoshi
                val total = count
                count = 0
                return total
            }
            return 0
        }
    }
}
