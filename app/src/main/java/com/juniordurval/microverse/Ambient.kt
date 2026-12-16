package com.juniordurval.microverse

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.sin

/**
 * Fondo sonoro generativo: un bordon distinto por region, sintetizado al vuelo
 * y en bucle perfecto. Cero archivos de audio, cero megabytes en el APK.
 */
class Ambient(private val prefs: Prefs) {

    private companion object {
        const val SR = 22050
        const val SECONDS = 6
        const val FRAMES = SR * SECONDS
    }

    /** Acordes graves, uno por region: de sereno a inquietante. */
    private val chords = arrayOf(
        floatArrayOf(55f, 82.5f, 110f, 165f),
        floatArrayOf(49f, 73.5f, 98f, 146.8f),
        floatArrayOf(58.3f, 69.3f, 116.5f, 155.6f),
        floatArrayOf(65.4f, 98f, 130.8f, 196f),
        floatArrayOf(43.6f, 61.7f, 87.3f, 92.5f)
    )

    private val tracks = arrayOfNulls<AudioTrack>(chords.size)
    private var current = -1
    private var available = true

    /** Redondea a un numero entero de ciclos para que el bucle no chasquee. */
    private fun lock(freq: Float): Double {
        val cycles = Math.round(freq * SECONDS).toDouble().coerceAtLeast(1.0)
        return cycles / SECONDS
    }

    private fun build(index: Int): ShortArray {
        val chord = chords[index]
        val out = ShortArray(FRAMES)
        val freqs = DoubleArray(chord.size) { lock(chord[it]) }
        val lfo = DoubleArray(chord.size) { lock(0.08f + it * 0.05f) }
        val weights = doubleArrayOf(1.0, 0.62, 0.45, 0.3)
        var peak = 0.0
        val buf = DoubleArray(FRAMES)
        for (i in 0 until FRAMES) {
            val t = i.toDouble() / SR
            var v = 0.0
            for (k in freqs.indices) {
                val amp = weights[k % weights.size] * (0.62 + 0.38 * sin(2 * PI * lfo[k] * t))
                v += amp * sin(2 * PI * freqs[k] * t)
                // Un armonico tenue da cuerpo sin ensuciar
                v += amp * 0.12 * sin(2 * PI * freqs[k] * 2 * t)
            }
            buf[i] = v
            val a = if (v < 0) -v else v
            if (a > peak) peak = a
        }
        val norm = if (peak > 0.0) 0.78 / peak else 0.0
        for (i in 0 until FRAMES) {
            out[i] = (buf[i] * norm * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun track(index: Int): AudioTrack? {
        tracks[index]?.let { return it }
        if (!available) return null
        return try {
            val data = build(index)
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
            t.setVolume(0.26f)
            tracks[index] = t
            t
        } catch (e: Throwable) {
            available = false
            null
        }
    }

    /** Cambia el bordon al de la region indicada. */
    fun setRegion(index: Int) {
        if (!available || !prefs.soundOn) { stop(); return }
        val i = index.coerceIn(0, chords.size - 1)
        if (i == current) return
        stop()
        val t = track(i) ?: return
        try {
            t.stop()
            t.reloadStaticData()
            t.setLoopPoints(0, FRAMES, -1)
            t.play()
            current = i
        } catch (e: Throwable) {
        }
    }

    fun stop() {
        val i = current
        current = -1
        if (i < 0) return
        try { tracks[i]?.pause() } catch (e: Throwable) { }
    }

    fun release() {
        stop()
        for (i in tracks.indices) {
            try { tracks[i]?.release() } catch (e: Throwable) { }
            tracks[i] = null
        }
    }
}
