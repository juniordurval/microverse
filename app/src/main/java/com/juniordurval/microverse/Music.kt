package com.juniordurval.microverse

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Música generativa. Dos capas por region:
 *  - CALMA: piano suave sobre un colchon, notas sueltas y mucho silencio entre
 *    ellas. La referencia es la musica de Minecraft: acompaña sin pedir nada.
 *  - TENSION: el mismo acorde, mas grave y sin melodia, para la turbulencia.
 *
 * Se sintetiza en un hilo aparte y se guarda en bucle perfecto. Ni un archivo
 * de audio, ni un megabyte en el APK.
 */
class Music(private val prefs: Prefs) {

    private companion object {
        const val SR = 22050
        const val SECONDS = 24
        const val FRAMES = SR * SECONDS
    }

    /** Raiz de cada region, en hercios. De serena a inquietante. */
    private val roots = floatArrayOf(146.83f, 130.81f, 110.00f, 164.81f, 98.00f)

    /** Pentatonica mayor: suena bien se toque lo que se toque. */
    private val scale = floatArrayOf(1f, 9f / 8f, 5f / 4f, 3f / 2f, 5f / 3f, 2f, 9f / 4f, 5f / 2f, 3f)

    private class Layer(val track: AudioTrack)

    private val calmTracks = HashMap<Int, Layer>()
    private val tenseTracks = HashMap<Int, Layer>()

    @Volatile private var available = true
    @Volatile private var building = false
    @Volatile private var wantRegion = -1
    @Volatile private var wantCalm = true
    private var playingRegion = -1
    private var playingCalm = true
    private var worker: Thread? = null

    // ------------------------------------------------------------------
    // Sintesis
    // ------------------------------------------------------------------

    private fun lock(freq: Float): Double {
        val cycles = Math.round(freq * SECONDS).toDouble().coerceAtLeast(1.0)
        return cycles / SECONDS
    }

    /** Colchon: tres voces muy graves que respiran despacio. */
    private fun pad(buf: DoubleArray, root: Float, gain: Double) {
        val voices = doubleArrayOf(
            lock(root / 2f), lock(root * 3f / 4f), lock(root)
        )
        val breath = doubleArrayOf(lock(0.05f), lock(0.0833f), lock(0.0416f))
        for (i in 0 until FRAMES) {
            val t = i.toDouble() / SR
            var v = 0.0
            for (k in voices.indices) {
                val amp = 0.55 + 0.45 * sin(2 * PI * breath[k] * t)
                v += amp * sin(2 * PI * voices[k] * t)
            }
            buf[i] += v * gain
        }
    }

    /** Una nota de piano suave: ataque corto y cola larga. */
    private fun note(buf: DoubleArray, startSec: Double, freq: Double, dur: Double, gain: Double) {
        val start = (startSec * SR).toInt()
        val len = (dur * SR).toInt()
        for (n in 0 until len) {
            val idx = start + n
            if (idx >= FRAMES) break
            val t = n.toDouble() / SR
            val attack = (t / 0.035).coerceAtMost(1.0)
            val decay = exp(-t / (dur * 0.42))
            val env = attack * decay
            val v = sin(2 * PI * freq * t) * 0.78 +
                    sin(2 * PI * freq * 2 * t) * 0.16 +
                    sin(2 * PI * freq * 3 * t) * 0.05
            buf[idx] += v * env * gain
        }
    }

    private fun render(regionIndex: Int, calm: Boolean): ShortArray {
        val root = roots[regionIndex.coerceIn(0, roots.size - 1)]
        val buf = DoubleArray(FRAMES)
        val rnd = Random(regionIndex * 31L + if (calm) 7L else 13L)

        if (calm) {
            pad(buf, root, 0.30)
            // Melodia escasa: lo importante es el silencio entre notas
            var t = 0.8 + rnd.nextDouble() * 0.6
            while (t < SECONDS - 3.2) {
                val deg = scale[rnd.nextInt(scale.size)]
                val oct = if (rnd.nextFloat() < 0.3f) 2.0 else 1.0
                val freq = root.toDouble() * deg * oct
                val dur = 1.6 + rnd.nextDouble() * 1.4
                note(buf, t, freq, dur, 0.34)
                // A veces una tercera por debajo, muy floja
                if (rnd.nextFloat() < 0.35f) {
                    note(buf, t + 0.08, freq * 0.8, dur * 0.8, 0.16)
                }
                t += 1.1 + rnd.nextDouble() * 2.1
            }
            // Bajo de apoyo cada ocho segundos
            var b = 0.0
            while (b < SECONDS - 3.0) {
                note(buf, b, root.toDouble() / 2.0, 2.8, 0.22)
                b += 8.0
            }
        } else {
            pad(buf, root * 0.75f, 0.42)
        }

        // Normalizar y aplicar una cortina suave en los extremos del bucle
        var peak = 0.0
        for (v in buf) { val a = if (v < 0) -v else v; if (a > peak) peak = a }
        val norm = if (peak > 0.0) 0.85 / peak else 0.0
        val fade = (SR * 0.35).toInt()
        val out = ShortArray(FRAMES)
        for (i in 0 until FRAMES) {
            var v = buf[i] * norm
            if (i < fade) v *= i.toDouble() / fade
            if (i > FRAMES - fade) v *= (FRAMES - i).toDouble() / fade
            out[i] = (v * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun build(regionIndex: Int, calm: Boolean): Layer? {
        if (!available) return null
        return try {
            val data = render(regionIndex, calm)
            val t = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SR)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(data.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            t.write(data, 0, data.size)
            t.setLoopPoints(0, FRAMES, -1)
            t.setVolume(if (calm) 0.34f else 0.26f)
            Layer(t)
        } catch (e: Throwable) {
            available = false
            null
        }
    }

    // ------------------------------------------------------------------
    // Control
    // ------------------------------------------------------------------

    /** Pide una capa. Si no esta sintetizada, se genera en segundo plano. */
    fun setMood(regionIndex: Int, calm: Boolean) {
        if (!available || !prefs.musicOn) { stop(); return }
        val r = regionIndex.coerceIn(0, roots.size - 1)
        wantRegion = r
        wantCalm = calm
        if (r == playingRegion && calm == playingCalm) return

        val pool = if (calm) calmTracks else tenseTracks
        val ready = pool[r]
        if (ready != null) {
            swapTo(ready, r, calm)
            return
        }
        if (building) return
        building = true
        worker = Thread {
            val layer = build(r, calm)
            building = false
            if (layer != null) {
                synchronized(pool) { pool[r] = layer }
            }
        }
        worker?.isDaemon = true
        worker?.start()
    }

    private fun swapTo(layer: Layer, region: Int, calm: Boolean) {
        stopCurrent()
        try {
            layer.track.stop()
            layer.track.reloadStaticData()
            layer.track.setLoopPoints(0, FRAMES, -1)
            layer.track.play()
            playingRegion = region
            playingCalm = calm
        } catch (e: Throwable) {
        }
    }

    private fun stopCurrent() {
        val pool = if (playingCalm) calmTracks else tenseTracks
        val cur = pool[playingRegion]
        try { cur?.pause() } catch (e: Throwable) { }
    }

    private fun Layer.pause() {
        try { track.pause() } catch (e: Throwable) { }
    }

    fun stop() {
        stopCurrent()
        playingRegion = -1
    }

    fun release() {
        stop()
        for (m in listOf(calmTracks, tenseTracks)) {
            for (l in m.values) {
                try { l.track.release() } catch (e: Throwable) { }
            }
            m.clear()
        }
    }
}
